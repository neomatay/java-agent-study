# Day 2 中文精读手册：Structured Output 与 Function Calling 协议底层

> [!NOTE]
> **今日目标（第一性原理）**：不借助任何 AI 框架，彻底看懂大模型是如何**稳定输出强类型 JSON**，以及如何通过 **Function Calling 协议** 与本地 Java 方法协作的。今天看懂这两件事，明天 Day 3 你就能亲手写出完整的 ReAct Agent！

---

## 一、官方资料① 中文精读：Structured Outputs（结构化输出）

- **官方原文**：[OpenAI Docs: Structured Outputs](https://platform.openai.com/docs/guides/structured-outputs)

### 1. 为什么不能只靠 Prompt 说“请返回 JSON”？
在早期开发中，大家习惯在 Prompt 里写：“*请严格返回 JSON，不要带 markdown 代码块和多余解释*”。但在生产环境中，这种纯靠“嘴上叮嘱”的方式极不稳定：
- 模型经常手滑加上 ```` ```json ... ``` ```` 包装，导致 `Jackson` 解析直接抛 `JsonParseException`；
- 偶尔会漏掉必填字段、编造不存在的枚举值，或者把 `int` 写成 `"100ms"` 字符串。

### 2. Structured Outputs 的本质：约束解码（Constrained Decoding）
OpenAI 推出的 **Structured Outputs** 在模型推理采样层（Token 生成阶段）直接用你提供的 **JSON Schema** 做语法掩码约束：
- 模型在生成每一个 Token 时，**不符合 Schema 语法的 Token 概率会被直接置为 0**。
- **Java 工程师类比**：以前靠 Prompt 叮嘱就像“口头约定接口文档”，而 Structured Outputs 就像“**编译期强类型契约 + Jackson DTO 校验**”。

### 3. 两种常见协议写法与 DeepSeek / Ollama 兼容实情

| 模式 | 请求体 `response_format` 写法 | 特点与兼容性 |
| :--- | :--- | :--- |
| **JSON Mode（基础版）** | `{"type": "json_object"}` | 保证输出一定是合法 JSON（**Prompt 中必须明确提及 JSON 及字段说明**）。**DeepSeek (`deepseek-chat`) 与 Ollama 均稳定支持**。 |
| **JSON Schema（严格版）** | `{"type": "json_schema", "json_schema": { "name": "...", "strict": true, "schema": { ... } }}` | 严格按 Schema 约束字段名、类型、必填项与枚举值。OpenAI / 新版 Ollama（如 `qwen2.5`）支持；部分国产 API 仅支持 `json_object`，因此**工程上通常“JSON Mode/Schema + Java 侧 Jackson 校验 + 失败重试”双保险**。 |

---

## 二、官方资料② 中文精读：Function Calling（工具调用协议）

- **官方原文**：[OpenAI Docs: Function Calling](https://platform.openai.com/docs/guides/function-calling)

### 1. 先破除一个最大的误区！
> [!IMPORTANT]
> **大模型永远不会亲自执行你的 Java 代码、查数据库或调接口！**
> 所谓 Function Calling，本质上是**“模型产出调用意图（方法名 + JSON 参数），你的 Java 程序负责真正执行，再把执行结果当成新消息喂回给模型”**的**两次（或多次）HTTP 往返协议**。

### 2. 完整双跳 HTTP 时序图（双编码核心图）

```mermaid
sequenceDiagram
    autonumber
    participant User as 用户
    participant Java as 你的 Java 程序 (Host)
    participant LLM as 大模型 API (DeepSeek / Ollama)
    participant Tool as 本地 Java 方法 (查日志/查状态)

    User->>Java: "order-service 现在状态正常吗？顺便查下报错日志"
    Java->>LLM: HTTP #1: messages + tools[] (JSON Schema 清单)
    LLM-->>Java: HTTP #1 响应: finish_reason="tool_calls"<br/>tool_calls=[{id:"call_1", name:"queryServiceStatus", args:"..."}]
    Note over Java: Java 代码解析 tool_calls，决定在本地执行！
    Java->>Tool: 调用 queryServiceStatus("order-service")
    Tool-->>Java: 返回结果: {"status":"DEGRADED", "cpu":"96%"}
    Java->>LLM: HTTP #2: 历史 messages + 上轮 assistant(tool_calls)<br/>+ 新消息 {role:"tool", tool_call_id:"call_1", content:"结果JSON"}
    LLM-->>Java: HTTP #2 响应: finish_reason="stop"<br/>content="order-service 当前处于降级状态，CPU 飙升至 96%..."
    Java-->>User: 返回最终诊断结论
```

### 3. 协议报文里最核心的 5 个字段

1. **请求中的 `tools[]`**：告诉模型“我手里有哪些工具可用”。每个工具包含 `name`、`description`、`parameters`（JSON Schema）。
2. **响应中的 `finish_reason`**：`"stop"`（直接回答结束）或 `"tool_calls"`（请求你先执行工具）。
3. **响应中的 `message.tool_calls[]`**：数组（支持并行工具调用），每项含 `id`、`function.name`、`function.arguments`（**注意：OpenAI 协议里这是一个序列化后的 JSON 字符串，需 Jackson 二次 `readTree` 解析**）。
4. **第 2 轮请求必须保留 `assistant` 的 `tool_calls` 消息**：原样追加后再追加 `role: "tool"` 消息。
5. **回传消息中的 `tool_call_id`**：必须与第 1 轮响应中 `tool_calls[i].id` 一一严格对应。

### 4. Tool 定义最佳实践（来自 OpenAI 官方指南）
- **描述写给“同事”看**：写清楚适用条件和参数格式。
- **善用 `enum` 枚举**：固定可选值写死 `"enum"`，大幅减少模型幻觉。
- **把内部上下文从 Schema 剔除**：像 `userId`、`tenantId` 这种登录态上下文，由 Java 代码在执行工具时隐式注入，**绝对不要暴露在工具 Schema 里让模型填**（防越权 + 省 Token）。

---

## 三、Day 2 动手实战任务

实验代码位于 `day1-raw-llm-client` 的 `com.opspilot.day2` 包：
1. **实验一（结构化输出）**：`day1-raw-llm-client/src/main/java/com/opspilot/day2/StructuredOutputDemo.java`
2. **实验二（纯 Java 手写 Function Calling 双跳协议）**：`day1-raw-llm-client/src/main/java/com/opspilot/day2/RawToolCallingDemo.java`
   - 实验 A：正常双跳查询 `order-service`
   - 实验 B：查询不存在的服务名 `unknown-xyz-service`，观察错误回传与模型优雅处理

---

## 四、Day 2 主动回忆自测题

1. 当 `finish_reason="tool_calls"` 时，模型到底返回了什么？为什么 `function.arguments` 需要做二次 JSON 解析？
2. 回传工具执行结果给模型时，为什么必须原样带回 `tool_call_id`？如果模型一轮同时返回了 2 个 `tool_calls`，你的 Java 代码应该怎么构造下一轮的 `messages[]`？
3. 在 Java 生产开发中，为什么像 `tenantId`（租户 ID）或 `operatorId`（当前操作人）这类参数**不应该**写进 Tool 的 JSON Schema 让大模型填写？
