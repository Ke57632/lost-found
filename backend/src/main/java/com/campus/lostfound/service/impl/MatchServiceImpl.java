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
import com.campus.lostfound.service.NotificationService;
import com.campus.lostfound.utils.AiMatchUtils;
import com.campus.lostfound.utils.RuleMatchScorer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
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
    private final NotificationService notificationService;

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

        List<ScoredCandidate> inserted = saveMatches(lost.getId(),
                candidates.stream().map(ItemFound::getId).collect(Collectors.toSet()),
                scored, matchType, start);

        if (!inserted.isEmpty()) {
            notifyLostSide(lost, candidates, inserted);
        }
        log.info("失物匹配完成 id={}, 类别={}, 候选={}, 方式={}, 新增记录={}",
                lostId, category, candidates.size(), matchType == 1 ? "AI" : "规则", inserted.size());
        return inserted.size();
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
        List<ScoredCandidate> inserted = new ArrayList<>();
        int costMs = (int) (System.currentTimeMillis() - start);
        for (ScoredCandidate c : filter(scored, validIds)) {
            if (matchRepo.insertIgnore(c.candidateId(), found.getId(), c.score(), c.reason(), matchType, costMs) > 0) {
                inserted.add(c);
            }
        }
        if (!inserted.isEmpty()) {
            dashboardService.evictCache();
            notifyFoundSide(found, candidates, inserted);
        }
        log.info("拾物匹配完成 id={}, 类别={}, 候选={}, 方式={}, 新增记录={}",
                foundId, category, candidates.size(), matchType == 1 ? "AI" : "规则", inserted.size());
        return inserted.size();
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

    private List<ScoredCandidate> saveMatches(Long lostId, Set<Long> validIds,
                                              List<ScoredCandidate> scored, int matchType, long start) {
        List<ScoredCandidate> inserted = new ArrayList<>();
        int costMs = (int) (System.currentTimeMillis() - start);
        for (ScoredCandidate c : filter(scored, validIds)) {
            if (matchRepo.insertIgnore(lostId, c.candidateId(), c.score(), c.reason(), matchType, costMs) > 0) {
                inserted.add(c);
            }
        }
        if (!inserted.isEmpty()) {
            dashboardService.evictCache();
        }
        return inserted;
    }

    private void notifyLostSide(ItemLost lost, List<ItemFound> candidates, List<ScoredCandidate> inserted) {
        Map<Long, ItemFound> byId = candidates.stream()
                .collect(Collectors.toMap(ItemFound::getId, x -> x, (a, b) -> a));
        String titles = inserted.stream()
                .map(c -> titleOf(byId.get(c.candidateId())))
                .distinct()
                .limit(2)
                .collect(Collectors.joining("》《", "《", "》"));
        double top = inserted.stream().mapToDouble(ScoredCandidate::score).max().orElse(0);
        notificationService.notify(lost.getUserId(), "match", "AI 为你找到疑似拾物",
                "失物《" + lost.getTitle() + "》匹配到" + titles
                        + "，最高相似度 " + Math.round(top * 100) + "%，请到「我的」页面查看并发起认领",
                "lost", lost.getId());

        for (ScoredCandidate c : inserted) {
            ItemFound f = byId.get(c.candidateId());
            if (f != null && !f.getUserId().equals(lost.getUserId())) {
                notificationService.notify(f.getUserId(), "match", "你的拾物可能匹配到失主",
                        "拾物《" + f.getTitle() + "》与失物《" + lost.getTitle() + "》相似度 "
                                + Math.round(c.score() * 100) + "%，等待失主发起认领",
                        "found", f.getId());
            }
        }
    }

    private void notifyFoundSide(ItemFound found, List<ItemLost> candidates, List<ScoredCandidate> inserted) {
        Map<Long, ItemLost> byId = candidates.stream()
                .collect(Collectors.toMap(ItemLost::getId, x -> x, (a, b) -> a));
        String titles = inserted.stream()
                .map(c -> titleOf(byId.get(c.candidateId())))
                .distinct()
                .limit(2)
                .collect(Collectors.joining("》《", "《", "》"));
        notificationService.notify(found.getUserId(), "match", "你的拾物已进入智能匹配",
                "拾物《" + found.getTitle() + "》匹配到失物" + titles + "，失主发起认领后会通知你审核",
                "found", found.getId());

        for (ScoredCandidate c : inserted) {
            ItemLost l = byId.get(c.candidateId());
            if (l != null && !l.getUserId().equals(found.getUserId())) {
                notificationService.notify(l.getUserId(), "match", "AI 为你找到疑似拾物",
                        "失物《" + l.getTitle() + "》与拾物《" + found.getTitle() + "》相似度 "
                                + Math.round(c.score() * 100) + "%，请到「我的」页面查看并发起认领",
                        "lost", l.getId());
            }
        }
    }

    private String titleOf(ItemFound item) {
        return item == null || item.getTitle() == null ? "物品" : item.getTitle();
    }

    private String titleOf(ItemLost item) {
        return item == null || item.getTitle() == null ? "物品" : item.getTitle();
    }

    private String blankToOther(String category) {
        return category == null || category.isBlank() ? "其他" : category;
    }
}
