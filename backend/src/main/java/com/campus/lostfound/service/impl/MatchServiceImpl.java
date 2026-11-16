package com.campus.lostfound.service.impl;

import com.campus.lostfound.config.AiProperties;
import com.campus.lostfound.dto.ScoredCandidate;
import com.campus.lostfound.entity.ItemFound;
import com.campus.lostfound.entity.ItemLost;
import com.campus.lostfound.repository.ItemFoundRepository;
import com.campus.lostfound.repository.ItemLostRepository;
import com.campus.lostfound.repository.MatchRecordRepository;
import com.campus.lostfound.service.DashboardService;
import com.campus.lostfound.service.MatchService;
import com.campus.lostfound.utils.AiMatchUtils;
import com.campus.lostfound.utils.RuleMatchScorer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 匹配主流程：候选召回 → AI 打分（失败降级规则打分）→ 阈值过滤 → 幂等落库 → 大屏缓存失效
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MatchServiceImpl implements MatchService {

    /** 单条失物最多保留的匹配记录数，避免刷屏 */
    private static final int MAX_RECORDS_PER_ITEM = 3;
    /** 全量扫描单批处理数量 */
    private static final int SCAN_BATCH = 200;

    private final ItemLostRepository lostRepo;
    private final ItemFoundRepository foundRepo;
    private final MatchRecordRepository matchRepo;
    private final DashboardService dashboardService;
    private final AiMatchUtils aiMatchUtils;
    private final RuleMatchScorer ruleMatchScorer;
    private final AiProperties props;

    // ==================== 失物 → 拾物 ====================

    @Override
    public int matchForLost(Long lostId) {
        if (!props.getMatch().isEnabled()) {
            return 0;
        }
        ItemLost lost = lostRepo.findById(lostId).orElse(null);
        if (lost == null) {
            log.warn("匹配跳过：失物不存在 id={}", lostId);
            return 0;
        }
        if (lost.getStatus() != null && lost.getStatus() != 0) {
            log.debug("匹配跳过：失物 id={} 状态={} 不是待寻找", lostId, lost.getStatus());
            return 0;
        }

        LocalDateTime base = lost.getLostTime() != null ? lost.getLostTime() : lost.getCreateTime();
        if (base == null) {
            base = LocalDateTime.now();
        }
        String category = blankToOther(lost.getCategory());
        int window = Math.max(1, props.getMatch().getDayWindow());
        int limit = Math.max(1, props.getMatch().getCandidateLimit());

        List<ItemFound> candidates = foundRepo.findCandidates(
                category, base.minusDays(window), base.plusDays(window), base, limit);
        if (candidates.isEmpty()) {
            log.debug("匹配跳过：失物 id={} 无候选", lostId);
            return 0;
        }

        long start = System.currentTimeMillis();
        Optional<List<ScoredCandidate>> aiResult =
                aiMatchUtils.available() ? aiMatchUtils.matchLost(lost, candidates) : Optional.empty();

        List<ScoredCandidate> scored;
        int matchType;
        if (aiResult.isPresent()) {
            scored = aiResult.get();
            matchType = 1;
        } else {
            scored = ruleMatchScorer.score(lost, candidates);
            matchType = 2;
        }

        int inserted = saveMatches(lost.getId(), candidates.stream().map(ItemFound::getId).collect(Collectors.toSet()),
                scored, matchType, start);
        log.info("失物匹配完成 id={}, 类别={}, 候选={}, 方式={}, 新增记录={}",
                lostId, category, candidates.size(), matchType == 1 ? "AI" : "规则", inserted);
        return inserted;
    }

    // ==================== 拾物 → 失物 ====================

    @Override
    public int matchForFound(Long foundId) {
        if (!props.getMatch().isEnabled()) {
            return 0;
        }
        ItemFound found = foundRepo.findById(foundId).orElse(null);
        if (found == null) {
            log.warn("匹配跳过：拾物不存在 id={}", foundId);
            return 0;
        }
        if (found.getStatus() != null && found.getStatus() != 0) {
            log.debug("匹配跳过：拾物 id={} 状态={} 不是待认领", foundId, found.getStatus());
            return 0;
        }

        LocalDateTime base = found.getFoundTime() != null ? found.getFoundTime() : found.getCreateTime();
        if (base == null) {
            base = LocalDateTime.now();
        }
        String category = blankToOther(found.getCategory());
        int window = Math.max(1, props.getMatch().getDayWindow());
        int limit = Math.max(1, props.getMatch().getCandidateLimit());

        List<ItemLost> candidates = lostRepo.findCandidates(
                category, base.minusDays(window), base.plusDays(window), base, limit);
        if (candidates.isEmpty()) {
            log.debug("匹配跳过：拾物 id={} 无候选", foundId);
            return 0;
        }

        long start = System.currentTimeMillis();
        Optional<List<ScoredCandidate>> aiResult =
                aiMatchUtils.available() ? aiMatchUtils.matchFound(found, candidates) : Optional.empty();

        List<ScoredCandidate> scored;
        int matchType;
        if (aiResult.isPresent()) {
            scored = aiResult.get();
            matchType = 1;
        } else {
            scored = ruleMatchScorer.score(found, candidates);
            matchType = 2;
        }

        Set<Long> validIds = candidates.stream().map(ItemLost::getId).collect(Collectors.toSet());
        int inserted = 0;
        int costMs = (int) (System.currentTimeMillis() - start);
        for (ScoredCandidate c : filter(scored, validIds)) {
            inserted += matchRepo.insertIgnore(c.candidateId(), found.getId(), c.score(), c.reason(), matchType, costMs);
        }
        if (inserted > 0) {
            dashboardService.evictCache();
        }
        log.info("拾物匹配完成 id={}, 类别={}, 候选={}, 方式={}, 新增记录={}",
                foundId, category, candidates.size(), matchType == 1 ? "AI" : "规则", inserted);
        return inserted;
    }

    // ==================== 全量扫描 ====================

    @Override
    public int scanAll() {
        if (!props.getMatch().isEnabled()) {
            return 0;
        }
        List<ItemLost> pending = lostRepo.findByStatus(0, PageRequest.of(0, SCAN_BATCH)).getContent();
        int total = 0;
        for (ItemLost lost : pending) {
            try {
                total += matchForLost(lost.getId());
            } catch (Exception e) {
                log.warn("全量匹配单条失败 id={}: {}", lost.getId(), e.getMessage());
            }
        }
        log.info("全量匹配扫描结束：待处理失物 {} 条，新增匹配记录 {} 条", pending.size(), total);
        return total;
    }

    // ==================== 异步入口 ====================

    @Async("matchExecutor")
    @Override
    public void matchForLostAsync(Long lostId) {
        try {
            matchForLost(lostId);
        } catch (Exception e) {
            log.error("异步匹配失物失败 id={}", lostId, e);
        }
    }

    @Async("matchExecutor")
    @Override
    public void matchForFoundAsync(Long foundId) {
        try {
            matchForFound(foundId);
        } catch (Exception e) {
            log.error("异步匹配拾物失败 id={}", foundId, e);
        }
    }

    @Async("matchExecutor")
    @Override
    public void scanAllAsync() {
        try {
            scanAll();
        } catch (Exception e) {
            log.error("异步全量匹配失败", e);
        }
    }

    // ==================== 私有方法 ====================

    /**
     * 过滤：候选必须真实存在、分数达到阈值，按分数倒序取前 N 条
     */
    private List<ScoredCandidate> filter(List<ScoredCandidate> scored, Set<Long> validIds) {
        if (scored == null || scored.isEmpty()) {
            return List.of();
        }
        double minScore = props.getMatch().getMinScore();
        Set<Long> seen = new HashSet<>();
        return scored.stream()
                .filter(c -> c != null && c.candidateId() != null)
                .filter(c -> validIds.contains(c.candidateId()))
                .filter(c -> c.score() >= minScore)
                .filter(c -> seen.add(c.candidateId()))
                .sorted(Comparator.comparingDouble(ScoredCandidate::score).reversed())
                .limit(MAX_RECORDS_PER_ITEM)
                .toList();
    }

    private int saveMatches(Long lostId, Set<Long> validIds, List<ScoredCandidate> scored, int matchType, long start) {
        int inserted = 0;
        int costMs = (int) (System.currentTimeMillis() - start);
        for (ScoredCandidate c : filter(scored, validIds)) {
            inserted += matchRepo.insertIgnore(lostId, c.candidateId(), c.score(), c.reason(), matchType, costMs);
        }
        if (inserted > 0) {
            dashboardService.evictCache();
        }
        return inserted;
    }

    private String blankToOther(String category) {
        return category == null || category.isBlank() ? "其他" : category;
    }
}
