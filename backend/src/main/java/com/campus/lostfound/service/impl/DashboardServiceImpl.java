package com.campus.lostfound.service.impl;

import com.campus.lostfound.dto.NameValueVO;
import com.campus.lostfound.dto.OverviewVO;
import com.campus.lostfound.dto.RecentMatchVO;
import com.campus.lostfound.dto.TrendVO;
import com.campus.lostfound.entity.ItemFound;
import com.campus.lostfound.entity.ItemLost;
import com.campus.lostfound.entity.MatchRecord;
import com.campus.lostfound.repository.ClaimRecordRepository;
import com.campus.lostfound.repository.ItemFoundRepository;
import com.campus.lostfound.repository.ItemLostRepository;
import com.campus.lostfound.repository.MatchRecordRepository;
import com.campus.lostfound.service.DashboardService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private static final String OVERVIEW_KEY = "dashboard:overview";
    private static final DateTimeFormatter MM_DD = DateTimeFormatter.ofPattern("MM-dd");

    private final ItemLostRepository lostRepo;
    private final ItemFoundRepository foundRepo;
    private final MatchRecordRepository matchRepo;
    private final ClaimRecordRepository claimRepo;
    private final StringRedisTemplate redis;
    private final ObjectMapper mapper;

    // ==================== 概览（Redis 缓存 30 秒）====================

    @Override
    public OverviewVO overview() {
        try {
            String cache = redis.opsForValue().get(OVERVIEW_KEY);
            if (cache != null) {
                return mapper.readValue(cache, OverviewVO.class);
            }
        } catch (Exception e) {
            log.warn("读取概览缓存失败，回退查库: {}", e.getMessage());
        }

        OverviewVO vo = buildOverview();

        try {
            redis.opsForValue().set(OVERVIEW_KEY, mapper.writeValueAsString(vo), Duration.ofSeconds(30));
        } catch (Exception e) {
            log.warn("写入概览缓存失败: {}", e.getMessage());
        }
        return vo;
    }

    private OverviewVO buildOverview() {
        long totalLost = lostRepo.count();
        long totalFound = foundRepo.count();
        long matchCount = matchRepo.count();
        long confirmed = matchRepo.countByStatus(1);

        OverviewVO vo = new OverviewVO();
        vo.setTotalLost(totalLost);
        vo.setTotalFound(totalFound);
        vo.setMatchCount(matchCount);
        vo.setSuccessRate(totalLost == 0
                ? 0
                : Math.round(confirmed * 1000.0 / totalLost) / 10.0);
        vo.setTodayNew(lostRepo.countByCreateTimeAfter(LocalDate.now().atStartOfDay())
                + foundRepo.countByCreateTimeAfter(LocalDate.now().atStartOfDay()));
        vo.setPendingLost(lostRepo.countByStatus(0));
        vo.setPendingFound(foundRepo.countByStatus(0));
        Double avg = claimRepo.avgRecoveryHours();
        vo.setAvgRecoveryHours(avg == null ? 0 : Math.round(avg * 10.0) / 10.0);
        return vo;
    }

    @Override
    public void evictCache() {
        try {
            redis.delete(OVERVIEW_KEY);
        } catch (Exception e) {
            log.warn("清除概览缓存失败: {}", e.getMessage());
        }
    }

    // ==================== 趋势 ====================

    @Override
    public List<TrendVO> trend(int days) {
        int n = Math.max(1, Math.min(days, 30));

        Map<String, Long> lostMap = toDayMap(lostRepo.countByDay(n - 1));
        Map<String, Long> foundMap = toDayMap(foundRepo.countByDay(n - 1));

        List<TrendVO> list = new ArrayList<>();
        for (int i = n - 1; i >= 0; i--) {
            LocalDate d = LocalDate.now().minusDays(i);
            String key = d.toString();
            list.add(new TrendVO(
                    d.format(MM_DD),
                    lostMap.getOrDefault(key, 0L),
                    foundMap.getOrDefault(key, 0L)));
        }
        return list;
    }

    private Map<String, Long> toDayMap(List<Object[]> rows) {
        Map<String, Long> map = new LinkedHashMap<>();
        for (Object[] row : rows) {
            if (row == null || row.length < 2 || row[0] == null) {
                continue;
            }
            map.put(String.valueOf(row[0]), ((Number) row[1]).longValue());
        }
        return map;
    }

    // ==================== 类别 / 区域 ====================

    @Override
    public List<NameValueVO> category() {
        return mergeNameValue(lostRepo.countByCategory(), foundRepo.countByCategory(), 0);
    }

    @Override
    public List<NameValueVO> location(int limit) {
        int n = Math.max(1, Math.min(limit, 20));
        return mergeNameValue(lostRepo.countByLocation(n), foundRepo.countByLocation(n), n);
    }

    /**
     * 合并失物 / 拾物两组统计，按数量倒序
     */
    private List<NameValueVO> mergeNameValue(List<Object[]> a, List<Object[]> b, int limit) {
        Map<String, Long> merged = new LinkedHashMap<>();
        for (Object[] row : a) {
            addTo(merged, row);
        }
        for (Object[] row : b) {
            addTo(merged, row);
        }
        long max = limit > 0 ? limit : Long.MAX_VALUE;
        return merged.entrySet().stream()
                .map(e -> new NameValueVO(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingLong(NameValueVO::getValue).reversed())
                .limit(max)
                .collect(Collectors.toList());
    }

    private void addTo(Map<String, Long> map, Object[] row) {
        if (row == null || row.length < 2 || row[0] == null) {
            return;
        }
        String name = String.valueOf(row[0]);
        if (name.isBlank()) {
            name = "其他";
        }
        map.merge(name, ((Number) row[1]).longValue(), Long::sum);
    }

    // ==================== 最近匹配 ====================

    @Override
    public List<RecentMatchVO> recent(int limit) {
        int n = Math.max(1, Math.min(limit, 20));
        List<MatchRecord> records = matchRepo.findTop10ByOrderByCreateTimeDesc();
        if (records.size() > n) {
            records = records.subList(0, n);
        }
        if (records.isEmpty()) {
            return List.of();
        }

        List<Long> lostIds = records.stream().map(MatchRecord::getLostId).distinct().toList();
        List<Long> foundIds = records.stream().map(MatchRecord::getFoundId).distinct().toList();

        Map<Long, String> lostTitles = lostRepo.findAllById(lostIds).stream()
                .collect(Collectors.toMap(ItemLost::getId, i -> safe(i.getTitle()), (x, y) -> x));
        Map<Long, String> foundTitles = foundRepo.findAllById(foundIds).stream()
                .collect(Collectors.toMap(ItemFound::getId, i -> safe(i.getTitle()), (x, y) -> x));

        return records.stream().map(r -> {
            RecentMatchVO vo = new RecentMatchVO();
            vo.setId(r.getId());
            vo.setLostId(r.getLostId());
            vo.setLostTitle(lostTitles.getOrDefault(r.getLostId(), "已删除"));
            vo.setFoundId(r.getFoundId());
            vo.setFoundTitle(foundTitles.getOrDefault(r.getFoundId(), "已删除"));
            vo.setScore(r.getAiScore());
            vo.setReason(r.getAiReason());
            vo.setMatchType(r.getMatchType());
            vo.setStatus(r.getStatus());
            vo.setCostMs(r.getCostMs());
            vo.setCreateTime(r.getCreateTime());
            return vo;
        }).collect(Collectors.toList());
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }
}
