package com.campus.lostfound.service;

import com.campus.lostfound.dto.AiAskAnswer;
import com.campus.lostfound.dto.AiAskDTO;
import com.campus.lostfound.dto.AiAskItemVO;
import com.campus.lostfound.dto.AiAskVO;
import com.campus.lostfound.dto.AiPick;
import com.campus.lostfound.entity.ItemFound;
import com.campus.lostfound.entity.ItemLost;
import com.campus.lostfound.repository.ItemFoundRepository;
import com.campus.lostfound.repository.ItemLostRepository;
import com.campus.lostfound.utils.AiMatchUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * 首页「AI 帮你找物」：优先调用大模型做语义比对，失败时降级为关键词打分。
 * 只检索待处理（status=0）的失物与拾物。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiAskService {

    private static final int CANDIDATE_LIMIT = 40;
    private static final int RESULT_LIMIT = 5;
    private static final double MIN_SCORE = 0.3;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static final String STOP_CHARS = "我的了在是有个一把只和与丢找不到昨天今帮忙请问想大概好像这里";

    private final ItemLostRepository lostRepo;
    private final ItemFoundRepository foundRepo;
    private final AiMatchUtils aiMatchUtils;

    public AiAskVO ask(AiAskDTO dto) {
        String query = dto.getQuery().trim();
        List<ItemLost> losts = lostRepo
                .findByStatus(0, PageRequest.of(0, CANDIDATE_LIMIT, Sort.by(Sort.Direction.DESC, "createTime")))
                .getContent();
        List<ItemFound> founds = foundRepo
                .findByStatus(0, PageRequest.of(0, CANDIDATE_LIMIT, Sort.by(Sort.Direction.DESC, "createTime")))
                .getContent();

        Optional<AiAskAnswer> answer = aiMatchUtils.ask(query, losts, founds);
        if (answer.isPresent()) {
            return fromAi(answer.get(), losts, founds);
        }
        return ruleFallback(query, losts, founds);
    }

    // ==================== 大模型结果 ====================

    private AiAskVO fromAi(AiAskAnswer answer, List<ItemLost> losts, List<ItemFound> founds) {
        List<AiAskItemVO> items = new ArrayList<>();
        for (AiPick pick : answer.picks()) {
            AiAskItemVO item = "lost".equals(pick.type())
                    ? findLost(losts, pick.id())
                    : findFound(founds, pick.id());
            if (item == null) {
                continue;
            }
            item.setScore(pick.score());
            item.setReason(pick.reason());
            items.add(item);
        }
        items.sort(Comparator.comparing(AiAskItemVO::getScore).reversed());
        if (items.size() > RESULT_LIMIT) {
            items = new ArrayList<>(items.subList(0, RESULT_LIMIT));
        }

        AiAskVO vo = new AiAskVO();
        vo.setReply(answer.reply());
        vo.setSource("ai");
        vo.setItems(items);
        return vo;
    }

    private AiAskItemVO findLost(List<ItemLost> list, Long id) {
        for (ItemLost l : list) {
            if (l.getId().equals(id)) {
                AiAskItemVO vo = base(l.getId(), "lost", l.getTitle(), l.getCategory(), l.getDescription(),
                        l.getLocation(), l.getLostTime(), l.getImageUrl(), l.getStatus());
                return vo;
            }
        }
        return null;
    }

    private AiAskItemVO findFound(List<ItemFound> list, Long id) {
        for (ItemFound f : list) {
            if (f.getId().equals(id)) {
                return base(f.getId(), "found", f.getTitle(), f.getCategory(), f.getDescription(),
                        f.getLocation(), f.getFoundTime(), f.getImageUrl(), f.getStatus());
            }
        }
        return null;
    }

    // ==================== 关键词兜底 ====================

    private AiAskVO ruleFallback(String query, List<ItemLost> losts, List<ItemFound> founds) {
        List<AiAskItemVO> items = new ArrayList<>();

        for (ItemLost l : losts) {
            double score = score(query, l.getTitle(), l.getCategory(), l.getDescription(), l.getLocation());
            if (score >= MIN_SCORE) {
                AiAskItemVO vo = base(l.getId(), "lost", l.getTitle(), l.getCategory(), l.getDescription(),
                        l.getLocation(), l.getLostTime(), l.getImageUrl(), l.getStatus());
                vo.setScore(round2(score));
                vo.setReason(reasonOf(query, l.getTitle(), l.getCategory(), l.getLocation()));
                items.add(vo);
            }
        }
        for (ItemFound f : founds) {
            double score = score(query, f.getTitle(), f.getCategory(), f.getDescription(), f.getLocation());
            if (score >= MIN_SCORE) {
                AiAskItemVO vo = base(f.getId(), "found", f.getTitle(), f.getCategory(), f.getDescription(),
                        f.getLocation(), f.getFoundTime(), f.getImageUrl(), f.getStatus());
                vo.setScore(round2(score));
                vo.setReason(reasonOf(query, f.getTitle(), f.getCategory(), f.getLocation()));
                items.add(vo);
            }
        }

        items.sort(Comparator.comparing(AiAskItemVO::getScore).reversed());
        if (items.size() > RESULT_LIMIT) {
            items = new ArrayList<>(items.subList(0, RESULT_LIMIT));
        }

        AiAskVO vo = new AiAskVO();
        vo.setSource("rule");
        vo.setItems(items);
        vo.setReply(items.isEmpty()
                ? "暂时没有找到相似记录，建议换个关键词，或直接发布一条失物/拾物信息。"
                : "AI 服务暂不可用，已按关键词为你找到 " + items.size() + " 条相似记录。");
        return vo;
    }

    private double score(String query, String title, String category, String description, String location) {
        double score = 0;
        if (category != null && !category.isBlank() && query.contains(category)) {
            score += 0.25;
        }
        String t = title == null ? "" : title;
        if (!t.isBlank() && query.contains(t)) {
            score += 0.30;
        }
        score += 0.35 * overlap(query, t);
        score += 0.25 * overlap(query, description);
        score += 0.15 * overlap(query, location);
        return Math.min(0.99, score);
    }

    /** 中文字符重合度，过滤常见虚词，避免“我/的/了”把分数抬高 */
    private double overlap(String query, String text) {
        if (text == null || text.isBlank()) {
            return 0;
        }
        Set<Character> q = meaningfulChars(query);
        if (q.isEmpty()) {
            return 0;
        }
        Set<Character> c = meaningfulChars(text);
        int hit = 0;
        for (Character ch : q) {
            if (c.contains(ch)) {
                hit++;
            }
        }
        return (double) hit / q.size();
    }

    private Set<Character> meaningfulChars(String text) {
        Set<Character> set = new HashSet<>();
        if (text == null) {
            return set;
        }
        for (char ch : text.toCharArray()) {
            if (ch >= 0x4E00 && ch <= 0x9FFF && STOP_CHARS.indexOf(ch) < 0) {
                set.add(ch);
            }
        }
        return set;
    }

    private String reasonOf(String query, String title, String category, String location) {
        List<String> parts = new ArrayList<>();
        if (category != null && query.contains(category)) {
            parts.add("类别一致（" + category + "）");
        }
        if (title != null && !title.isBlank() && query.contains(title)) {
            parts.add("名称包含「" + title + "」");
        }
        if (location != null && !location.isBlank() && query.contains(location)) {
            parts.add("地点匹配「" + location + "」");
        }
        return parts.isEmpty() ? "描述中有相似的关键词" : String.join("，", parts);
    }

    // ==================== 公共方法 ====================

    private AiAskItemVO base(Long id, String type, String title, String category, String description,
                             String location, LocalDateTime time, String imageUrl, Integer status) {
        AiAskItemVO vo = new AiAskItemVO();
        vo.setId(id);
        vo.setType(type);
        vo.setTitle(title);
        vo.setCategory(category);
        vo.setDescription(description);
        vo.setLocation(location);
        vo.setTime(time == null ? null : time.format(TIME_FMT));
        vo.setImageUrl(imageUrl);
        vo.setStatus(status);
        return vo;
    }

    private double round2(double v) {
        return Math.round(v * 100) / 100.0;
    }
}
