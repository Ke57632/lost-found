package com.campus.lostfound.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * AI 匹配相关配置，对应 application.yml 中的 ai.* 节点
 */
@Data
@ConfigurationProperties(prefix = "ai")
public class AiProperties {

    private Deepseek deepseek = new Deepseek();
    private Match match = new Match();

    @Data
    public static class Deepseek {
        /** 接口地址，官方为 https://api.deepseek.com */
        private String baseUrl = "https://api.deepseek.com";
        /** 未配置时为空串，此时自动降级为规则匹配 */
        private String apiKey = "";
        private String model = "deepseek-chat";
        private int timeoutSeconds = 20;
    }

    @Data
    public static class Match {
        /** 置信度门槛，低于该分数的候选不写入 match_record */
        private double minScore = 0.6;
        /** 单次匹配送入模型的候选数量上限 */
        private int candidateLimit = 20;
        /** 时间窗口（天）：只在该范围内寻找候选 */
        private int dayWindow = 30;
        /** 是否启用自动匹配 */
        private boolean enabled = true;
    }
}
