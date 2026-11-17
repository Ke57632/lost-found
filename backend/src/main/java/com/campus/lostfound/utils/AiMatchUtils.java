package com.campus.lostfound.utils;

import com.campus.lostfound.config.AiProperties;
import com.campus.lostfound.dto.AiAskAnswer;
import com.campus.lostfound.dto.AiPick;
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
import java.util.Locale;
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

    // ==================== 首页 AI 问答 ====================

    /**
     * 用自然语言提问，在失物 / 拾物候选中做语义匹配。
     *
     * @return 调用失败（无 Key / 网络异常 / 返回格式异常）时返回 empty，由上层降级为关键词匹配
     */
    public Optional<AiAskAnswer> ask(String question, List<ItemLost> losts, List<ItemFound> founds) {
        if (!available()) {
            return Optional.empty();
        }
        List<String> candidateLines = new ArrayList<>();
        for (ItemLost l : losts) {
            candidateLines.add("type=lost | " + describeLost(l));
        }
        for (ItemFound f : founds) {
            candidateLines.add("type=found | " + describeFound(f));
        }
        if (candidateLines.isEmpty()) {
            return Optional.of(new AiAskAnswer("当前平台还没有待处理的失物或拾物记录，可以先发布一条。", List.of()));
        }

        long start = System.currentTimeMillis();
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", props.getDeepseek().getModel());
            body.put("temperature", 0.2);
            body.put("max_tokens", 900);
            body.put("stream", false);
            body.put("response_format", Map.of("type", "json_object"));
            body.put("messages", List.of(
                    Map.of("role", "system", "content", ASK_SYSTEM_PROMPT),
                    Map.of("role", "user", "content", buildAskPrompt(question, candidateLines))
            ));

            String response = restClient.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);

            AiAskAnswer answer = parseAskResponse(response);
            log.info("DeepSeek 问答完成，候选 {} 条，命中 {} 条，耗时 {} ms",
                    candidateLines.size(), answer.picks().size(), System.currentTimeMillis() - start);
            return Optional.of(answer);
        } catch (Exception e) {
            log.warn("DeepSeek 问答失败，降级关键词匹配：{}", e.getMessage());
            return Optional.empty();
        }
    }

    private AiAskAnswer parseAskResponse(String response) throws Exception {
        if (response == null || response.isBlank()) {
            return new AiAskAnswer("AI 暂时没有返回结果，请稍后再试。", List.of());
        }
        JsonNode root = mapper.readTree(response);
        String content = root.path("choices").path(0).path("message").path("content").asText("");
        if (content.isBlank()) {
            return new AiAskAnswer("AI 暂时没有返回结果，请稍后再试。", List.of());
        }
        content = stripFence(content);

        JsonNode node = mapper.readTree(content);
        String reply = node.path("reply").asText("");
        List<AiPick> picks = new ArrayList<>();
        JsonNode matches = node.path("matches");
        if (matches.isArray()) {
            for (JsonNode item : matches) {
                String type = item.path("type").asText("").toLowerCase(Locale.ROOT);
                long id = item.path("id").asLong(0);
                double score = item.path("score").asDouble(0);
                String reason = item.path("reason").asText("");
                if (!"lost".equals(type) && !"found".equals(type)) {
                    continue;
                }
                if (id <= 0) {
                    continue;
                }
                score = Math.max(0, Math.min(1, score));
                picks.add(new AiPick(type, id, round2(score), trim(reason, 120)));
                if (picks.size() >= 5) {
                    break;
                }
            }
        }
        if (reply.isBlank()) {
            reply = picks.isEmpty()
                    ? "没有找到相似的记录，换个描述试试，或者直接发布一条失物/拾物信息。"
                    : "根据你的描述，找到 " + picks.size() + " 条相似记录。";
        }
        return new AiAskAnswer(trim(reply, 300), picks);
    }

    private String buildAskPrompt(String question, List<String> candidateLines) {
        StringBuilder sb = new StringBuilder();
        sb.append("【用户描述】\n").append(question).append('\n');
        sb.append("\n【待处理记录】\n");
        for (String line : candidateLines) {
            sb.append(line).append('\n');
        }
        sb.append("\n请按要求输出 JSON。");
        return sb.toString();
    }

    private String stripFence(String content) {
        String text = content.trim();
        if (text.startsWith("```")) {
            int start = text.indexOf('{');
            int end = text.lastIndexOf('}');
            if (start >= 0 && end > start) {
                return text.substring(start, end + 1);
            }
        }
        return text;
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

    private static final String ASK_SYSTEM_PROMPT = """
            你是校园失物招领平台的 AI 找物助手。用户会用自然语言描述自己丢失或捡到的物品，
            请从给定的待处理记录中找出最可能是同一件物品的记录。
            只输出 JSON 对象，不要输出任何多余文字，格式如下：
            {"reply":"根据你的描述，为你找到 2 条可能在图书馆丢失记录","matches":[{"type":"found","id":3,"score":0.92,"reason":"都是白色无线耳机，地点都在体育馆，时间接近"}]}
            要求：
            1. score 为 0~1 的置信度，只输出 score >= 0.5 的候选，最多 5 条，按 score 从高到低；
            2. type 只能是 lost 或 found，id 必须来自给定记录，不得编造；
            3. 用户说“丢了/找不到”时，优先匹配 type=found（别人捡到的）；用户说“捡到/捡了”时，优先匹配 type=lost（别人丢失的）；
            4. 没有可信候选时输出 {"reply":"没有找到相似记录，建议换个描述或直接发布","matches":[]}；
            5. reply 控制在 60 字内，reason 使用中文且不超过 50 字，说明类别、名称、颜色、地点、时间等依据。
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
