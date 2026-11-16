package com.campus.lostfound.utils;

import com.campus.lostfound.config.AiProperties;
import com.campus.lostfound.dto.ScoredCandidate;
import com.campus.lostfound.entity.ItemFound;
import com.campus.lostfound.entity.ItemLost;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * DeepSeek 语义匹配封装。
 *
 * <p>调用失败（无 Key / 超时 / 限流 / 返回格式异常）时返回 Optional.empty()，
 * 由上层自动降级为规则匹配，保证系统在答辩演示时不会被外网状况卡住。</p>
 */
@Slf4j
@Component
public class AiMatchUtils {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final AiProperties props;
    private final ObjectMapper mapper;
    private final RestClient restClient;

    public AiMatchUtils(AiProperties props, ObjectMapper mapper) {
        this.props = props;
        this.mapper = mapper;

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(Math.max(5, props.getDeepseek().getTimeoutSeconds()) * 1000);

        this.restClient = RestClient.builder()
                .baseUrl(props.getDeepseek().getBaseUrl())
                .requestFactory(factory)
                .defaultHeader("Authorization", "Bearer " + props.getDeepseek().getApiKey())
                .build();
    }

    /** 是否具备调用条件（配置了 API Key 且开关打开） */
    public boolean available() {
        String key = props.getDeepseek().getApiKey();
        return key != null && !key.isBlank();
    }

    /** 以失物为主体，在拾物候选中打分 */
    public Optional<List<ScoredCandidate>> matchLost(ItemLost lost, List<ItemFound> candidates) {
        if (!available() || candidates.isEmpty()) {
            return Optional.empty();
        }
        String subject = describeLost(lost);
        List<String> candidateLines = new ArrayList<>();
        for (ItemFound f : candidates) {
            candidateLines.add(describeFound(f));
        }
        return call(subject, candidateLines);
    }

    /** 以拾物为主体，在失物候选中打分 */
    public Optional<List<ScoredCandidate>> matchFound(ItemFound found, List<ItemLost> candidates) {
        if (!available() || candidates.isEmpty()) {
            return Optional.empty();
        }
        String subject = describeFound(found);
        List<String> candidateLines = new ArrayList<>();
        for (ItemLost l : candidates) {
            candidateLines.add(describeLost(l));
        }
        return call(subject, candidateLines);
    }

    // ==================== 模型调用 ====================

    private Optional<List<ScoredCandidate>> call(String subject, List<String> candidateLines) {
        long start = System.currentTimeMillis();
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", props.getDeepseek().getModel());
            body.put("temperature", 0.1);
            body.put("max_tokens", 800);
            body.put("stream", false);
            body.put("response_format", Map.of("type", "json_object"));
            body.put("messages", List.of(
                    Map.of("role", "system", "content", SYSTEM_PROMPT),
                    Map.of("role", "user", "content", buildUserPrompt(subject, candidateLines))
            ));

            String response = restClient.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);

            List<ScoredCandidate> result = parseResponse(response);
            log.info("DeepSeek 匹配完成，候选 {} 条，命中 {} 条，耗时 {} ms",
                    candidateLines.size(), result.size(), System.currentTimeMillis() - start);
            return Optional.of(result);
        } catch (Exception e) {
            log.warn("DeepSeek 匹配失败，降级规则匹配：{}", e.getMessage());
            return Optional.empty();
        }
    }

    @SuppressWarnings("unchecked")
    private List<ScoredCandidate> parseResponse(String response) throws Exception {
        if (response == null || response.isBlank()) {
            return List.of();
        }
        JsonNode root = mapper.readTree(response);
        String content = root.path("choices").path(0).path("message").path("content").asText("");
        if (content.isBlank()) {
            return List.of();
        }
        // 兼容模型偶尔包裹 ```json ``` 的情况
        content = content.trim();
        if (content.startsWith("```")) {
            int start = content.indexOf('{');
            int end = content.lastIndexOf('}');
            if (start >= 0 && end > start) {
                content = content.substring(start, end + 1);
            }
        }

        JsonNode matches = mapper.readTree(content).path("matches");
        List<ScoredCandidate> list = new ArrayList<>();
        if (!matches.isArray()) {
            return list;
        }
        for (JsonNode node : matches) {
            long candidateId = node.path("candidate_id").asLong(0);
            double score = node.path("score").asDouble(0);
            String reason = node.path("reason").asText("");
            if (candidateId <= 0) {
                continue;
            }
            score = Math.max(0, Math.min(1, score));
            list.add(new ScoredCandidate(candidateId, round2(score), trim(reason, 200)));
        }
        return list;
    }

    // ==================== Prompt ====================

    private static final String SYSTEM_PROMPT = """
            你是校园失物招领系统的智能匹配助手。给定一条目标物品信息，以及若干候选物品，判断哪些候选与目标是同一件物品。
            只输出 JSON 对象，不要输出任何多余文字，格式如下：
            {"matches":[{"candidate_id":12,"score":0.93,"reason":"类别一致，均为黑色雨伞，地点都在图书馆，时间相差不到一天"}]}
            要求：
            1. score 为 0~1 的置信度，保留两位小数；
            2. 只输出 score >= 0.6 的候选，最多 3 条，按 score 从高到低；
            3. reason 使用中文，不超过 60 字，说明判断依据（类别、名称、颜色、地点、时间、描述等）；
            4. 没有可信候选时输出 {"matches":[]}；
            5. candidate_id 必须来自给定候选列表，不得编造。
            """;

    private String buildUserPrompt(String subject, List<String> candidateLines) {
        StringBuilder sb = new StringBuilder();
        sb.append("【目标物品】\n").append(subject).append('\n');
        sb.append("\n【候选物品】\n");
        for (String line : candidateLines) {
            sb.append(line).append('\n');
        }
        sb.append("\n请判断哪些候选与目标物品是同一件，按要求输出 JSON。");
        return sb.toString();
    }

    private String describeLost(ItemLost l) {
        return "id=" + l.getId() + " | 标题: " + safe(l.getTitle())
                + " | 类别: " + safe(l.getCategory())
                + " | 描述: " + safe(l.getDescription())
                + " | 地点: " + safe(l.getLocation())
                + " | 丢失时间: " + fmt(l.getLostTime());
    }

    private String describeFound(ItemFound f) {
        return "id=" + f.getId() + " | 标题: " + safe(f.getTitle())
                + " | 类别: " + safe(f.getCategory())
                + " | 描述: " + safe(f.getDescription())
                + " | 地点: " + safe(f.getLocation())
                + " | 拾取时间: " + fmt(f.getFoundTime());
    }

    private String fmt(java.time.LocalDateTime time) {
        return time == null ? "未知" : time.format(TIME_FMT);
    }

    private String safe(String s) {
        return s == null || s.isBlank() ? "无" : s;
    }

    private String trim(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max);
    }

    private double round2(double v) {
        return Math.round(v * 100) / 100.0;
    }
}
