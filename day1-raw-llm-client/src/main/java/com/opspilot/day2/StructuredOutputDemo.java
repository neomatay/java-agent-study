package com.opspilot.day2;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.opspilot.common.Constants.*;

/**
 * Day 2 实验一：Structured Outputs（结构化输出）底层原理。
 *
 * 目标：将一段非结构化的线上故障报警文本，强制转为强类型 Java Record 对象。
 * 对比体验：通过 response_format = {"type": "json_object"} 约束模型输出合法 JSON。
 */
public class StructuredOutputDemo {


    private static final ObjectMapper MAPPER = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT);

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    // 目标强类型 Java DTO：期望模型严格按此结构返回
    public record IncidentSummary(
            String serviceName,
            String severity,          // P0 / P1 / P2
            String suspectedRootCause,
            List<String> suggestedActions
    ) {}

    public static void main(String[] args) throws Exception {
        String messyAlertText = """
                【凌晨告警】华东节点 payment-gateway 过去 5 分钟 502 错误率飙升到 18.4%，
                监控显示 HikariCP 连接池活跃连接数已打满（100/100），大量请求等待连接超时（Connection is not available）。
                同时 DBA 反馈主库有一条未走索引的慢查询正在全表扫描订单流水表，锁等待严重。请值班同学尽快处理！
                """;

        String systemPrompt = """
                你是一名资深 SRE 告警分析助手。请从报警文本中提取关键信息，并严格以 JSON 格式输出，字段必须完全匹配：
                {
                  "serviceName": "受影响的微服务名",
                  "severity": "P0 或 P1 或 P2",
                  "suspectedRootCause": "一句话概括疑似根因",
                  "suggestedActions": ["排查或止血建议1", "排查或止血建议2"]
                }
                """;

        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("model", MODEL);
        requestBody.put("temperature", 0.0); // 结构化提取任务温度设为 0，最大化确定性
        requestBody.put("response_format", Map.of("type", "json_object"));
        requestBody.put("messages", List.of(
                Map.of("role", "system", "content", systemPrompt),
                Map.of("role", "user", "content", messyAlertText)
        ));

        String requestJson = MAPPER.writeValueAsString(requestBody);
        String endpoint = BASE_URL.endsWith("/")
                ? BASE_URL + "chat/completions"
                : BASE_URL + "/chat/completions";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofSeconds(60))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + API_KEY)
                .POST(HttpRequest.BodyPublishers.ofString(requestJson))
                .build();

        HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            System.err.println("请求失败: HTTP " + response.statusCode() + "\n" + response.body());
            return;
        }

        JsonNode root = MAPPER.readTree(response.body());
        String rawContent = root.path("choices").get(0).path("message").path("content").asText();

        System.out.println("--- 模型返回的原始 JSON 文本 ---");
        System.out.println(rawContent);

        // 直接反序列化为强类型 Java Record！
        IncidentSummary summary = MAPPER.readValue(rawContent, IncidentSummary.class);
        System.out.println("\n--- Jackson 反序列化后的强类型 Java 对象 ---");
        System.out.println("服务名   : " + summary.serviceName());
        System.out.println("故障等级 : " + summary.severity());
        System.out.println("疑似根因 : " + summary.suspectedRootCause());
        System.out.println("建议动作 : " + summary.suggestedActions());
    }


}
