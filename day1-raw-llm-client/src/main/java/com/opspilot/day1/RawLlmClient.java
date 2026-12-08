package com.opspilot.day1;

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
import java.util.Scanner;

import static com.opspilot.common.Constants.*;

/**
 * Day 1 实战：纯 Java 21 原生 HttpClient 直连 OpenAI-Compatible LLM API。
 *
 * 学习目标（第一性原理）：
 * 1. 破除黑盒：亲眼看到发往大模型的完整 Request JSON 与返回的 Response JSON。
 * 2. 理解无状态：体验服务端不保存对话状态，每次都必须由客户端把历史 messages[] 完整回传。
 * 3. 观察核心字段：关注 usage (prompt_tokens / completion_tokens) 与 finish_reason。
 * 4. 协议通用性：同一套代码通过环境变量无缝切换 DeepSeek 云端 API 与本地 Ollama。
 */
public class RawLlmClient {

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT);

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    public static void main(String[] args) throws Exception {
        System.out.println("========================================");
        System.out.println("Day 1: 纯 Java 无框架直连 LLM 实验台");
        System.out.println("Base URL : " + BASE_URL);
        System.out.println("Model    : " + MODEL);
        System.out.println("输入内容开始多轮对话，输入 exit 退出");
        System.out.println("========================================\n");

        // 关键心智模型：LLM 服务端是无状态的！
        // 所谓“多轮对话记忆”，本质就是客户端维护这个 List，每一轮都全量发给服务端。
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of(
                "role", "system",
                "content", "你是一位资深 Java 架构师兼 AI 导师，回答简洁清晰、直击本质。"
        ));

        Scanner scanner = new Scanner(System.in);
        int turn = 1;

        while (true) {
            System.out.print("\n[第 " + turn + " 轮] 你 > ");
            if (!scanner.hasNextLine()) {
                break;
            }
            String userInput = scanner.nextLine().trim();
            if (userInput.isEmpty()) {
                continue;
            }
            if ("exit".equalsIgnoreCase(userInput) || "quit".equalsIgnoreCase(userInput)) {
                System.out.println("实验结束！");
                break;
            }

            // 1. 将本轮用户输入追加到 messages 历史中
            messages.add(Map.of("role", "user", "content", userInput));

            // 2. 构造符合 OpenAI Chat Completions 规范的请求体
            Map<String, Object> requestBody = new LinkedHashMap<>();
            requestBody.put("model", MODEL);
            requestBody.put("messages", messages);
            requestBody.put("temperature", 0.3);
            requestBody.put("stream", false);

            String requestJson = MAPPER.writeValueAsString(requestBody);
            System.out.println("\n--- [HTTP Request JSON] (当前携带消息条数: " + messages.size() + ") ---");
            System.out.println(requestJson);

            // 3. 发送同步 HTTP POST 请求
            String endpoint = BASE_URL.endsWith("/")
                    ? BASE_URL + "chat/completions"
                    : BASE_URL + "/chat/completions";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(endpoint))
                    .timeout(Duration.ofSeconds(120))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + API_KEY)
                    .POST(HttpRequest.BodyPublishers.ofString(requestJson))
                    .build();

            long startMs = System.currentTimeMillis();
            HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            long costMs = System.currentTimeMillis() - startMs;

            if (response.statusCode() != 200) {
                System.err.println("请求失败! HTTP Status = " + response.statusCode());
                System.err.println(response.body());
                // 失败时回滚刚刚追加的 user 消息，避免污染历史
                messages.removeLast();
                continue;
            }

            // 4. 解析并完整打印 Response JSON，观察 usage 与 finish_reason
            JsonNode root = MAPPER.readTree(response.body());
            System.out.println("\n--- [HTTP Response JSON] (耗时: " + costMs + " ms) ---");
            System.out.println(MAPPER.writeValueAsString(root));

            JsonNode firstChoice = root.path("choices").get(0);
            String assistantContent = firstChoice.path("message").path("content").asText();
            String finishReason = firstChoice.path("finish_reason").asText();

            JsonNode usage = root.path("usage");
            int promptTokens = usage.path("prompt_tokens").asInt(-1);
            int completionTokens = usage.path("completion_tokens").asInt(-1);
            int totalTokens = usage.path("total_tokens").asInt(-1);

            System.out.println("\n================ [核心观测面板] ================");
            System.out.println("finish_reason     : " + finishReason);
            System.out.printf("Token 消耗        : prompt=%d, completion=%d, total=%d%n",
                    promptTokens, completionTokens, totalTokens);
            System.out.println("助手回复          :\n" + assistantContent);
            System.out.println("================================================");

            // 5. 关键一步：把模型回复也追加进 messages，下一轮才能记住上下文！
            messages.add(Map.of("role", "assistant", "content", assistantContent));
            turn++;
        }
    }

}
