package com.opspilot.day3;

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
 * Day 3 核心交付：手写 ReAct 循环（Reason + Act），纯 Java，无任何 AI 框架。
 *
 * <pre>
 *   while (step &lt; maxSteps) {
 *       resp = callLlm(messages, tools);
 *       if (finish_reason == "stop") return 最终答案;        // 唯一正常出口
 *       messages += assistant(含 tool_calls);               // 落状态，可重放
 *       for (call : tool_calls) {
 *           observation = try { execute(call) } catch (e) { 结构化错误(e) };  // Error-as-Observation
 *           messages += {role:"tool", tool_call_id, observation};
 *       }
 *   }
 *   // 循环超限 = 熔断
 * </pre>
 *
 * 今日三个刻意练习开关（见下方常量）：
 * 1. FORCE_TOOL_EXCEPTION：让 CMDB 工具抛异常，观察模型基于错误 Observation 自愈换策略；
 * 2. MAX_STEPS：改小（如 1）观察熔断；
 * 3. 改 tools 里某个 description 为含糊描述，观察模型反复调错工具。
 */
public class MiniReActAgent {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT);

    /** 工具返回值统一用紧凑 JSON：Observation 是喂给模型的上下文，越省 Token 越好。 */
    private static final ObjectMapper COMPACT = new ObjectMapper();

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    /** 熔断阈值：防止 ReAct 死循环把上下文和 Token 打爆（论文已知失败模式之一）。 */
    private static final int MAX_STEPS = 6;

    /** 刻意练习开关：true 时 queryChangeRecords 抛异常，用于验证 Error-as-Observation 自愈。 */
    private static final boolean FORCE_TOOL_EXCEPTION = true;

    /** 服务目录：错误信息里回传它，让模型知道正确的取值范围（Anthropic：错误要可操作）。 */
    private static final List<String> KNOWN_SERVICES = List.of("order-service", "payment-gateway", "user-service");

    public static void main(String[] args) throws Exception {
        String question = "order-service 今天早上开始大量 500，帮我定位根因，并给出一句话处置建议。";
        // 刻意练习：换成不存在的服务，观察模型如何基于错误 Observation 纠正自己
        // String question = "OrderService 今天早上开始大量 500，帮我定位根因。";

        AgentRun run = run(question, MAX_STEPS);

        System.out.println("\n================ [ReAct 循环结束] ================");
        System.out.printf("总步数: %d | 是否触发熔断: %s | 消息条数: %d%n",
                run.steps(), run.hitStepLimit(), run.messages().size());
        System.out.println("\n---------------- [最终结论] ----------------\n" + run.answer());
    }

    // =========================================================================
    // 核心：ReAct 主循环
    // =========================================================================

    public static AgentRun run(String userQuestion, int maxSteps) throws Exception {
        List<Object> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", """
                你是企业 SRE 排障 Agent，工作方式是 ReAct：先简短思考（Thought），再调用一个工具（Action），
                拿到观察结果（Observation）后继续思考，直到信息足够再给出结论。
                规则：
                1. 每次调用工具前，先用一两句中文说明你为什么要调它、期望得到什么；
                2. 同一工具不要用相同参数重复调用；已有结论就立即停止，不要凑步骤；
                3. 只依据工具返回的数据下结论，禁止编造日志、指标或变更记录；
                4. 工具返回 status=TOOL_ERROR 时，必须读 hint 并调整策略，而不是原样重试。
                """));
        messages.add(Map.of("role", "user", "content", userQuestion));

        List<Map<String, Object>> tools = buildToolSchemas();
        int step = 0;
        String answer = null;

        while (step < maxSteps) {
            step++;
            System.out.printf("%n=============== [Step %d / %d] ===============%n", step, maxSteps);

            JsonNode response = callLlm(messages, tools);
            JsonNode choice = response.path("choices").get(0);
            JsonNode assistantMsg = choice.path("message");
            String finishReason = choice.path("finish_reason").asText();
            String thought = assistantMsg.path("content").asText("");

            if (!thought.isBlank()) {
                System.out.println("[Thought] " + thought.strip());
            }

            // ---------- 终止条件：模型认为信息足够，正常退出 ----------
            JsonNode toolCalls = assistantMsg.path("tool_calls");
            boolean wantsTools = "tool_calls".equals(finishReason) || !toolCalls.isEmpty();
            if (!wantsTools) {
                answer = thought.isBlank() ? "(模型返回空内容)" : thought;
                return new AgentRun(messages, step, answer, false);
            }

            // ---------- 关键步骤 1：assistant 消息（含 tool_calls）必须原样入历史 ----------
            messages.add(MAPPER.convertValue(assistantMsg, Map.class));

            // ---------- 关键步骤 2：逐个执行工具（可能并行返回多个） ----------
            for (JsonNode toolCall : toolCalls) {
                String toolCallId = toolCall.path("id").asText();
                String toolName = toolCall.path("function").path("name").asText();
                JsonNode rawArgs = toolCall.path("function").path("arguments");
                JsonNode args = rawArgs.isTextual() ? MAPPER.readTree(rawArgs.asText()) : rawArgs;

                System.out.printf("[Action] %s(%s)%n", toolName, args.toString().replace("\n", ""));

                // ---------- 关键步骤 3：Error-as-Observation ----------
                String observation;
                boolean isError = false;
                try {
                    observation = ToolRegistry.execute(toolName, args);
                } catch (Exception e) {
                    isError = true;
                    // 注意：这里绝不 rethrow！异常要变成模型能读懂的「观察结果」
                    observation = errorJson(
                            "TOOL_ERROR",
                            e.getClass().getSimpleName(),
                            "工具 " + toolName + " 执行失败：" + e.getMessage(),
                            "该工具当前不可用，请改用其他工具获取等价信息（如 queryServiceMetrics / searchLogs），不要原样重试。",
                            Map.of());
                }

                if (!isError) {
                    String preview = observation.length() > 240 ? observation.substring(0, 240) + "..." : observation;
                    System.out.println("[Observation] " + preview);
                } else {
                    System.out.println("[Observation] (异常已转为可操作错误，喂回模型) " + observation);
                }

                // ---------- 关键步骤 4：role=tool 消息必须带原样 tool_call_id ----------
                Map<String, Object> toolMsg = new LinkedHashMap<>();
                toolMsg.put("role", "tool");
                toolMsg.put("tool_call_id", toolCallId);
                toolMsg.put("content", observation);
                messages.add(toolMsg);
            }
        }

        // ---------- 熔断出口：达到 maxSteps 仍无结论 ----------
        answer = """
                已达到最大推理步数（%d 步）仍未收敛，为防止死循环已熔断。
                已收集到的信息见上述 Observation，建议人工接管或提高 MAX_STEPS。
                """.formatted(maxSteps);
        return new AgentRun(messages, step, answer.strip(), true);
    }

    /** 一次 ReAct 运行的产物：便于 Day 6 之后接持久化与可观测性。 */
    public record AgentRun(List<Object> messages, int steps, String answer, boolean hitStepLimit) {
    }

    // =========================================================================
    // 工具注册表：策略模式（Day 5 会被 Spring AI 的 @Tool 注解接管）
    // =========================================================================

    static class ToolRegistry {

        static String execute(String name, JsonNode args) throws Exception {
            return switch (name) {
                case "queryServiceMetrics" -> queryServiceMetrics(args);
                case "searchLogs" -> searchLogs(args);
                case "queryChangeRecords" -> queryChangeRecords(args);
                default -> errorJson("UNKNOWN_TOOL", "NoSuchTool",
                        "未注册的工具: " + name, "请从 tools 列表中选择已注册的工具。", Map.of());
            };
        }

        /** 工具 1：聚合指标（只返回聚合值，不返回时序全量点 → Token 友好）。 */
        private static String queryServiceMetrics(JsonNode args) throws Exception {
            String service = args.path("serviceName").asText("");
            int window = args.path("windowMinutes").asInt(30);

            if (!KNOWN_SERVICES.contains(service)) {
                return errorJson("INVALID_ARGUMENT", "UnknownService",
                        "未知服务: " + service,
                        "serviceName 必须是 kebab-case 且存在于服务目录中。",
                        Map.of("knownServices", KNOWN_SERVICES));
            }
            if (!"order-service".equals(service)) {
                return COMPACT.writeValueAsString(Map.of(
                        "serviceName", service, "windowMinutes", window,
                        "status", "HEALTHY", "errorRate", "0.02%", "p99LatencyMs", 118));
            }
            return COMPACT.writeValueAsString(Map.of(
                    "serviceName", service,
                    "windowMinutes", window,
                    "status", "DEGRADED",
                    "errorRate", "12.6%",
                    "p99LatencyMs", 4820,
                    "cpuUsage", "94.2%",
                    "threadPool", "198/200 (ACTIVE)",
                    "signal", "线程池耗尽，请求堆积在 Web 容器层，而非业务逻辑层"));
        }

        /** 工具 2：日志检索（只返回匹配行 + 总数，并显式声明截断 → 防上下文爆炸）。 */
        private static String searchLogs(JsonNode args) throws Exception {
            String service = args.path("serviceName").asText("");
            String level = args.path("level").asText("ERROR");
            int limit = Math.max(1, Math.min(args.path("limit").asInt(5), 20));

            if (!KNOWN_SERVICES.contains(service)) {
                return errorJson("INVALID_ARGUMENT", "UnknownService",
                        "未知服务: " + service, "请使用服务目录中的名字。",
                        Map.of("knownServices", KNOWN_SERVICES));
            }
            if ("payment-gateway".equals(service)) {
                return COMPACT.writeValueAsString(Map.of("serviceName", service, "level", level, "total", 0, "returned", 0));
            }

            // 故意让 ERROR/WARN 分开：模型按 level 过滤才能看到「连接池耗尽」这条 WARN 线索
            Map<String, List<String>> byLevel = Map.of(
                    "ERROR", List.of(
                            "06:51:12.104 ERROR [http-nio-8080-exec-87] c.o.order.OrderService - RedisConnectionTimeoutException: Could not get a resource from the pool (maxTotal=20)",
                            "06:51:12.219 ERROR [http-nio-8080-exec-91] c.o.order.OrderService - Fallback triggered for getOrderDetail, orderId=99821",
                            "06:51:18.402 ERROR [http-nio-8080-exec-103] c.o.order.OrderController - 500 Internal Server Error, costs=3041ms"),
                    "WARN", List.of(
                            "06:51:14.887 WARN  [lettuce-nioEventLoop-4-1] i.l.c.p.ConnectionPool - Connection pool exhausted: 20/20 active, 143 waiting"),
                    "INFO", List.of(
                            "06:50:02.011 INFO  [lettuce-nioEventLoop-4-1] i.l.c.p.ConnectionPool - Redis connection pool initialized, maxTotal=20, maxIdle=20"));

            List<String> all = byLevel.getOrDefault(level, byLevel.get("ERROR"));
            List<String> returned = all.subList(0, Math.min(limit, all.size()));
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("serviceName", service);
            body.put("level", level);
            body.put("total", "ERROR".equals(level) ? 12480 : 143);
            body.put("returned", returned.size());
            body.put("logs", returned);
            if (returned.size() < (int) body.get("total")) {
                body.put("truncated", true);
                body.put("hint", "结果已截断。请用 level=ERROR 或更具体的关键词（如 Redis）缩小范围，不要直接拉全量。");
            }
            return MAPPER.writeValueAsString(body);
        }

        /** 工具 3：变更记录（刻意练习：内部会抛异常，验证 Error-as-Observation）。 */
        private static String queryChangeRecords(JsonNode args) throws Exception {
            String service = args.path("serviceName").asText("");
            int sinceHours = args.path("sinceHours").asInt(12);

            if (FORCE_TOOL_EXCEPTION) {
                throw new IllegalStateException("CMDB 查询超时（连接池等待 3000ms）");
            }
            if (!KNOWN_SERVICES.contains(service)) {
                return errorJson("INVALID_ARGUMENT", "UnknownService",
                        "未知服务: " + service, "请使用服务目录中的名字。",
                        Map.of("knownServices", KNOWN_SERVICES));
            }
            if (!"order-service".equals(service)) {
                return COMPACT.writeValueAsString(Map.of("serviceName", service, "sinceHours", sinceHours, "records", List.of()));
            }
            return COMPACT.writeValueAsString(Map.of(
                    "serviceName", service,
                    "sinceHours", sinceHours,
                    "records", List.of(
                            Map.of("at", "2026-12-09 06:12:03", "type", "DEPLOY", "by", "zhangsan",
                                    "detail", "order-service v2.3.1 发布：Redis 连接池 maxTotal 200 -> 20（为降低内存占用）"),
                            Map.of("at", "2026-12-09 06:20:41", "type", "CONFIG", "by", "ops-bot",
                                    "detail", "JVM -Xmx 4g -> 2g"))));
        }
    }

    // =========================================================================
    // 工具声明：JSON Schema（工具的「说明书」= 写给新同事看的文档）
    // =========================================================================

    private static List<Map<String, Object>> buildToolSchemas() {
        Map<String, Object> metrics = tool("queryServiceMetrics",
                "查询微服务在最近 N 分钟内的聚合指标：错误率、P99 延迟、CPU、线程池使用率。返回聚合值，不含原始时序点。",
                Map.of(
                        "serviceName", Map.of("type", "string", "description", "服务名，kebab-case，例如 order-service"),
                        "windowMinutes", Map.of("type", "integer", "description", "统计窗口（分钟），默认 30，最大 240")),
                List.of("serviceName"));

        Map<String, Object> logs = tool("searchLogs",
                "按服务名和级别检索日志，只返回匹配行与总条数（自动截断）。排查异常堆栈、超时、连接池耗尽时使用。",
                Map.of(
                        "serviceName", Map.of("type", "string", "description", "服务名，kebab-case"),
                        "level", Map.of("type", "string", "enum", List.of("ERROR", "WARN", "INFO"), "description", "日志级别"),
                        "limit", Map.of("type", "integer", "description", "返回条数上限（1-20，默认 5）")),
                List.of("serviceName"));

        Map<String, Object> changes = tool("queryChangeRecords",
                "查询微服务最近 N 小时内的发布、配置变更、扩缩容记录。用于判断故障是否由变更引起。",
                Map.of(
                        "serviceName", Map.of("type", "string", "description", "服务名，kebab-case"),
                        "sinceHours", Map.of("type", "integer", "description", "回溯小时数，默认 12")),
                List.of("serviceName"));

        return List.of(metrics, logs, changes);
    }

    private static Map<String, Object> tool(String name, String description,
                                            Map<String, Object> properties, List<String> required) {
        return Map.of("type", "function", "function", Map.of(
                "name", name,
                "description", description,
                "parameters", Map.of("type", "object", "properties", properties, "required", required)));
    }

    private static String errorJson(String status, String errorType, String message,
                                    String hint, Map<String, Object> extra) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", status);
        body.put("errorType", errorType);
        body.put("message", message);
        body.put("hint", hint);
        body.putAll(extra);
        try {
            return COMPACT.writeValueAsString(body);
        } catch (Exception e) {
            return "{\"status\":\"" + status + "\",\"message\":\"serialization failed\"}";
        }
    }

    // =========================================================================
    // 裸 HTTP 调用（Day 4 这里会变成 ChatClient）
    // =========================================================================

    private static JsonNode callLlm(List<Object> messages, List<Map<String, Object>> tools) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", MODEL);
        body.put("messages", messages);
        body.put("tools", tools);
        body.put("tool_choice", "auto");
        body.put("temperature", 0.1);
        body.put("stream", false);

        String endpoint = BASE_URL.endsWith("/") ? BASE_URL + "chat/completions" : BASE_URL + "/chat/completions";
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofSeconds(120))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + API_KEY)
                .POST(HttpRequest.BodyPublishers.ofString(MAPPER.writeValueAsString(body)))
                .build();

        HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new RuntimeException("LLM API 调用失败! HTTP " + response.statusCode() + ": " + response.body());
        }
        return MAPPER.readTree(response.body());
    }
}
