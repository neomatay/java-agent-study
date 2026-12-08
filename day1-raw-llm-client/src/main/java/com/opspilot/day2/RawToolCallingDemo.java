package com.opspilot.day2;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.opspilot.common.Constants.*;

/**
 * Day 2 实验二：纯 Java 手写 Function Calling（工具调用）底层双跳协议。
 *
 * 重点观察：
 * 1. HTTP #1：我们把 tools[] (JSON Schema) 发给模型，模型返回 finish_reason="tool_calls"。
 * 2. 本地执行：Java 代码解析 tool_calls[].function.name 与 arguments，在 JVM 内真实执行业务方法。
 * 3. HTTP #2：将上轮 assistant 消息 + role="tool" (带原样 tool_call_id) 喂回模型，模型生成最终答复。
 *
 * 刻意练习：
 * 尝试把下面的 userQuestion 改成查询 "unknown-xyz-service"，观察工具返回错误 JSON 时模型如何优雅处理！
 */
public class RawToolCallingDemo {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT);

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    public static void main(String[] args) throws Exception {
        // 实验 A（正常场景）：模型通常会一次性并行触发或选择调用下面的两个工具
        String userQuestion = "帮我查一下 order-service 现在的运行状态，并看看它最近有没有 ERROR 日志。";
//        String userQuestion = "unknown-xyz-service";
        // 实验 B（刻意练习 - 取消下面这行注释测试异常入参）：
        // String userQuestion = "帮我查一下 unknown-xyz-service 的运行状态。";

        List<Object> messages = new ArrayList<>();
        messages.add(Map.of(
                "role", "system",
                "content", "你是企业运维排障助手。当需要了解微服务实时状态或日志时，必须调用提供的工具，禁止凭空编造数据。"
        ));
        messages.add(Map.of("role", "user", "content", userQuestion));

        List<Map<String, Object>> tools = buildToolSchemas();

        // ==================== HTTP #1：带 tools 发起首次请求 ====================
        System.out.println("================ [HTTP #1] 发送问题与工具清单 ================");
        JsonNode firstResponse = callLlm(messages, tools);
        System.out.println(MAPPER.writeValueAsString(firstResponse));

        JsonNode firstChoice = firstResponse.path("choices").get(0);
        String finishReason = firstChoice.path("finish_reason").asText();
        JsonNode assistantMsgNode = firstChoice.path("message");

        System.out.println("\n>>> HTTP #1 finish_reason = " + finishReason);

        if (!"tool_calls".equals(finishReason) && !assistantMsgNode.has("tool_calls")) {
            System.out.println("模型未调用工具，直接回复：\n" + assistantMsgNode.path("content").asText());
            return;
        }

        // 关键步骤 1：把模型返回的整条 assistant 消息（含 tool_calls）原样追加到历史消息中！
        messages.add(MAPPER.convertValue(assistantMsgNode, Map.class));

        // 关键步骤 2：遍历 tool_calls 数组（模型可能一次要求调用多个工具！）
        JsonNode toolCalls = assistantMsgNode.path("tool_calls");
        for (JsonNode toolCall : toolCalls) {
            String toolCallId = toolCall.path("id").asText();
            String functionName = toolCall.path("function").path("name").asText();
            JsonNode rawArgsNode = toolCall.path("function").path("arguments");

            // 兼容细节：OpenAI/DeepSeek 的 arguments 是 JSON 字符串，部分本地模型可能直接给对象
            JsonNode parsedArgs = rawArgsNode.isTextual()
                    ? MAPPER.readTree(rawArgsNode.asText())
                    : rawArgsNode;

            System.out.printf("\n>>> [本地 JVM 执行工具] id=%s, name=%s, args=%s%n",
                    toolCallId, functionName, parsedArgs);

            // 在本地 Java 进程中真正执行方法！
            String toolResultJson = executeLocalTool(functionName, parsedArgs);
            System.out.println(">>> [本地工具返回结果] " + toolResultJson);

            // 关键步骤 3：构造 role="tool" 消息，必须原样带回 tool_call_id！
            Map<String, Object> toolResultMsg = new LinkedHashMap<>();
            toolResultMsg.put("role", "tool");
            toolResultMsg.put("tool_call_id", toolCallId);
            toolResultMsg.put("content", toolResultJson);
            messages.add(toolResultMsg);
        }

        // ==================== HTTP #2：将工具执行结果喂回模型 ====================
        System.out.println("\n================ [HTTP #2] 回传工具结果，等待最终诊断 ================");
        JsonNode secondResponse = callLlm(messages, tools);
        System.out.println(MAPPER.writeValueAsString(secondResponse));

        JsonNode secondChoice = secondResponse.path("choices").get(0);
        System.out.println("\n================ [最终诊断回复] ================");
        System.out.println("finish_reason : " + secondChoice.path("finish_reason").asText());
        System.out.println(secondChoice.path("message").path("content").asText());
    }

    /**
     * 模拟本地业务工具分发器（Day 4 迁移到 Spring AI 后，这里会被 @Tool 注解自动接管）
     */
    private static String executeLocalTool(String name, JsonNode args) throws Exception {
        return switch (name) {
            case "queryServiceStatus" -> {
                String serviceName = args.path("serviceName").asText("");
                if ("order-service".equals(serviceName)) {
                    yield MAPPER.writeValueAsString(Map.of(
                            "serviceName", "order-service",
                            "status", "DEGRADED",
                            "cpuUsage", "94.2%",
                            "activeThreads", "198/200",
                            "errorRate5m", "12.6%"
                    ));
                }
                // 刻意练习：查不到时不抛未捕获异常，而是返回结构化错误信息让 LLM 理解并处理
                yield MAPPER.writeValueAsString(Map.of(
                        "error", "SERVICE_NOT_FOUND",
                        "message", "未找到名为 '" + serviceName + "' 的微服务，已知服务仅有: order-service, payment-gateway"
                ));
            }
            case "readAppLog" -> {
                String serviceName = args.path("serviceName").asText("");
                String level = args.path("level").asText("ERROR");
                if ("order-service".equals(serviceName)) {
                    yield MAPPER.writeValueAsString(Map.of(
                            "serviceName", serviceName,
                            "level", level,
                            "recentLogs", List.of(
                                    "2026-12-04 06:51:12 ERROR [OrderController] RedisConnectionTimeoutException: unable to connect to redis-cluster:6379",
                                    "2026-12-04 06:51:15 ERROR [OrderService] Fallback triggered for getOrderDetail, orderId=99821"
                            )
                    ));
                }
                yield MAPPER.writeValueAsString(Map.of("error", "NO_LOGS_FOUND", "serviceName", serviceName));
            }
            default -> MAPPER.writeValueAsString(Map.of("error", "UNKNOWN_TOOL", "toolName", name));
        };
    }

    /**
     * 手工定义符合 OpenAI Function Calling 规范的 tools[] JSON Schema
     */
    private static List<Map<String, Object>> buildToolSchemas() {
        Map<String, Object> queryStatusTool = Map.of(
                "type", "function",
                "function", Map.of(
                        "name", "queryServiceStatus",
                        "description", "查询指定微服务的实时健康状态、CPU、线程池和错误率指标。",
                        "parameters", Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "serviceName", Map.of(
                                                "type", "string",
                                                "description", "微服务名称，小写中划线格式，例如 order-service"
                                        )
                                ),
                                "required", List.of("serviceName")
                        )
                )
        );

        Map<String, Object> readLogTool = Map.of(
                "type", "function",
                "function", Map.of(
                        "name", "readAppLog",
                        "description", "查询指定微服务最近 5 分钟的应用日志，用于定位报错堆栈。",
                        "parameters", Map.of(
                                "type", "object",
                                "properties", Map.of(
                                        "serviceName", Map.of(
                                                "type", "string",
                                                "description", "微服务名称，例如 order-service"
                                        ),
                                        "level", Map.of(
                                                "type", "string",
                                                "enum", List.of("ERROR", "WARN", "INFO"),
                                                "description", "日志级别过滤"
                                        )
                                ),
                                "required", List.of("serviceName")
                        )
                )
        );

        return List.of(queryStatusTool, readLogTool);
    }

    private static JsonNode callLlm(List<Object> messages, List<Map<String, Object>> tools) throws Exception {
        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("model", MODEL);
        requestBody.put("messages", messages);
        requestBody.put("tools", tools);
        requestBody.put("temperature", 0.1);
        requestBody.put("stream", false);

        String endpoint = BASE_URL.endsWith("/")
                ? BASE_URL + "chat/completions"
                : BASE_URL + "/chat/completions";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofSeconds(120))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + API_KEY)
                .POST(HttpRequest.BodyPublishers.ofString(MAPPER.writeValueAsString(requestBody)))
                .build();

        HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new RuntimeException("LLM API 调用失败! HTTP " + response.statusCode() + ": " + response.body());
        }
        return MAPPER.readTree(response.body());
    }

}
