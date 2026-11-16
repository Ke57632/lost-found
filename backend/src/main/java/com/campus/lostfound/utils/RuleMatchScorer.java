package com.campus.lostfound.utils;

import com.campus.lostfound.dto.ScoredCandidate;
import com.campus.lostfound.entity.ItemFound;
import com.campus.lostfound.entity.ItemLost;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 规则兜底评分器：不依赖大模型，保证离线 / 无 API Key 时系统仍能产生匹配结果。
 *
 * <p>评分维度：类别（0.30）、标题相似度（0.30）、描述相似度（0.15）、
 * 地点（0.15）、时间距离（0.25），合计后截断到 0.99。</p>
 */
@Component
public class RuleMatchScorer {

    public List<ScoredCandidate> score(ItemLost lost, List<ItemFound> candidates) {
        List<ScoredCandidate> list = new ArrayList<>();
        for (ItemFound found : candidates) {
            ItemScore s = compute(lost.getTitle(), lost.getCategory(), lost.getDescription(), lost.getLocation(), lost.getLostTime(),
                    found.getTitle(), found.getCategory(), found.getDescription(), found.getLocation(), found.getFoundTime());
            list.add(new ScoredCandidate(found.getId(), s.score, s.reason));
        }
        return list;
    }

    public List<ScoredCandidate> score(ItemFound found, List<ItemLost> candidates) {
        List<ScoredCandidate> list = new ArrayList<>();
        for (ItemLost lost : candidates) {
            ItemScore s = compute(found.getTitle(), found.getCategory(), found.getDescription(), found.getLocation(), found.getFoundTime(),
                    lost.getTitle(), lost.getCategory(), lost.getDescription(), lost.getLocation(), lost.getLostTime());
            list.add(new ScoredCandidate(lost.getId(), s.score, s.reason));
        }
        return list;
    }

    // ==================== 打分 ====================

    private ItemScore compute(String titleA, String catA, String descA, String locA, LocalDateTime timeA,
                              String titleB, String catB, String descB, String locB, LocalDateTime timeB) {
        double score = 0;
        List<String> reasons = new ArrayList<>();

        // 1. 类别
        if (catA != null && !catA.isBlank() && catA.equals(catB)) {
            score += 0.30;
            reasons.add("类别一致（" + catA + "）");
        } else if ("其他".equals(catA) || "其他".equals(catB)) {
            score += 0.08;
        }

        // 2. 标题
        double titleSim = similarity(titleA, titleB);
        score += titleSim * 0.30;
        if (titleSim >= 0.5) {
            reasons.add("名称高度相似");
        } else if (titleSim >= 0.25) {
            reasons.add("名称部分相似");
        }

        // 3. 描述
        double descSim = similarity(descA, descB);
        score += descSim * 0.15;
        if (descSim >= 0.3) {
            reasons.add("描述特征重合");
        }

        // 4. 地点
        if (locA != null && !locA.isBlank() && locA.equals(locB)) {
            score += 0.15;
            reasons.add("地点相同（" + locA + "）");
        } else if (contains(locA, locB) || contains(locB, locA)) {
            score += 0.10;
            reasons.add("地点相近");
        }

        // 5. 时间距离
        if (timeA != null && timeB != null) {
            long hours = Math.abs(Duration.between(timeA, timeB).toHours());
            if (hours <= 12) {
                score += 0.25;
                reasons.add("时间相差 " + hours + " 小时");
            } else if (hours <= 24) {
                score += 0.20;
                reasons.add("时间相差 1 天内");
            } else if (hours <= 72) {
                score += 0.12;
                reasons.add("时间相差 " + (hours / 24) + " 天");
            } else if (hours <= 168) {
                score += 0.06;
                reasons.add("时间相差 1 周内");
            }
        }

        score = Math.min(0.99, score);
        score = Math.round(score * 100) / 100.0;

        String reason = reasons.isEmpty() ? "名称、类别、地点等特征部分吻合" : String.join("；", reasons);
        return new ItemScore(score, reason);
    }

    // ==================== 文本相似度（字符 2-gram Jaccard）====================

    private double similarity(String a, String b) {
        Set<String> ga = grams(a);
        Set<String> gb = grams(b);
        if (ga.isEmpty() || gb.isEmpty()) {
            return 0;
        }
        Set<String> inter = new HashSet<>(ga);
        inter.retainAll(gb);
        Set<String> union = new HashSet<>(ga);
        union.addAll(gb);
        return union.isEmpty() ? 0 : (double) inter.size() / union.size();
    }

    private Set<String> grams(String text) {
        Set<String> set = new HashSet<>();
        if (text == null) {
            return set;
        }
        String s = text.toLowerCase().replaceAll("[\\p{Punct}\\s，。、；：！？（）【】《》“”‘’·…—]+", "");
        if (s.isEmpty()) {
            return set;
        }
        if (s.length() == 1) {
            set.add(s);
            return set;
        }
        for (int i = 0; i < s.length() - 1; i++) {
            set.add(s.substring(i, i + 2));
        }
        return set;
    }

    private boolean contains(String a, String b) {
        if (a == null || b == null || a.isBlank() || b.isBlank()) {
            return false;
        }
        return a.contains(b) || b.contains(a);
    }

    private record ItemScore(double score, String reason) {
    }
}
