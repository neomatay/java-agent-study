# Day 3 中文精读手册：手写 ReAct 循环 —— 150 行纯 Java Agent

> [!NOTE]
> **今日目标（第一性原理）**：昨天你已经手动做了「一次工具往返」。今天要把它变成一个**循环**：模型自己决定「想 → 做 → 看结果 → 再想」，直到它认为信息够了才停止。
> 学完今天，`while (step < maxSteps)` 这个 5 行循环，就是 LangChain、Spring AI、AutoGPT 全家桶的**同一颗心脏**。

---

## 一、官方资料① 中文精读：ReAct 奠基论文（arXiv:2210.03629）

- **官方原文**：[ReAct: Synergizing Reasoning and Acting in Language Models](https://arxiv.org/abs/2210.03629)（Yao et al., ICLR 2023）
- **精读范围**：Abstract + Section 2–3 + Figure 1

### 1. 论文要解决的两个「偏科」问题

| 路线 | 代表 | 强在哪 | 致命短板 |
| :--- | :--- | :--- | :--- |
| 只**推理** | Chain-of-Thought (CoT) | 会分解问题、会自我解释 | **闭卷考试**：没有外部信息通道，知识过时或缺失时只能**编**（hallucination），一步错则步步错（error propagation） |
| 只**行动** | 纯动作规划（action-only） | 能调工具、能改变环境 | **无脑执行**：不会在动作之间做计划、跟踪进度、异常时换策略 |

ReAct 的解法一句话：**让 reasoning trace 和 action 交替出现，互为燃料**。

- 推理轨迹帮模型「规划、追踪、更新计划、处理异常」；
- 动作让模型「接口外部世界（知识库 / 环境）」拿回新信息。

论文原文的表述：

> "reasoning traces help the model induce, track, and update action plans as well as handle exceptions, while actions allow it to interface with external sources... to gather additional information."

### 2. Figure 1 的三元组：Thought / Action / Observation

```
Thought 1: 我需要先搜索「xxx 的作者」，才能回答他的出生地。
Action 1: search["xxx 的作者"]
Observation 1: 搜索结果文本……
Thought 2: 作者是 Y，接下来查 Y 的出生地。
Action 2: search["Y 的出生地"]
Observation 2: ……（信息够了）
Thought 3: 我现在可以回答了。
Action 3: finish["最终答案"]
```

> [!IMPORTANT]
> **关键认知**：论文里 ReAct 是**纯 Prompt 技巧**（few-shot，6–10 个示例），模型本身没有任何改动。
> 而今天你要写的 `MiniReActAgent` 是它的**工程化落地**：`Thought` 对应 assistant 消息的 `content`，`Action` 对应 `tool_calls`，`Observation` 对应 `role: "tool"` 消息，`finish` 对应 `finish_reason="stop"`。
> **同一个协议，两种实现层次**——这是面试时能拉开差距的理解深度。

### 3. 论文的实证结果（记住这组数字，面试常问）

- **HotpotQA / FEVER**：ReAct 通过一个简单的 Wikipedia API 交互，克服了 CoT 的幻觉与错误传播，且轨迹**更可解释、更可信**。
- **ALFWorld**（文本家务环境）：比模仿学习/强化学习方法**绝对成功率 +34%**。
- **WebShop**（购物环境）：**绝对成功率 +10%**。
- 而且只需要 **1–2 个 in-context 示例**——说明「思考-行动」的交替结构本身就是强先验。

### 4. ReAct 的已知失败模式（这才是工程重点）

论文自己承认：
1. **推理-行动死循环**：模型反复执行同一个动作（比如反复搜同一个词），上下文越滚越长。
2. **不会从连续失败中恢复**：Observation 连续报错，模型仍照原样重试。
3. 因此论文提出 **ReAct + CoT-SC（self-consistency）** 混合：让 ReAct 与纯 CoT 各自出答案，再投票。

> 你的 `maxSteps` 熔断 + `Error-as-Observation`（把错误当观察结果喂回去，并附「如何修复」的提示），正是对付上面 1 和 2 的工程手段。这不是「加个 try-catch」，而是**给模型一条可学习的错误反馈通道**。

---

## 二、官方资料② 中文精读：Anthropic《Writing Effective Tools for AI Agents》

- **官方原文**：[Writing effective tools for AI agents](https://www.anthropic.com/engineering/writing-tools-for-agents)（2025-09）

### 1. 工具的重新定义（最重要的一句）

> "Tools are a new kind of software which reflects a **contract between deterministic systems and non-deterministic agents**."

- 传统软件：确定性 ↔ 确定性之间的契约（`getWeather("NYC")` 永远一个行为）。
- 工具：**确定性代码 ↔ 非确定性模型**之间的契约。你无法保证模型**一定会**正确调用它——所以工具必须**对「被误解」有容错力**。

**Java 类比**：这就是你熟悉的「**防腐层（Anti-Corruption Layer）**」。对下游的 RPC 你不能假设对方永远传对参数，所以要做参数校验、降级、幂等；对 LLM 这个「非确定性调用方」，同理，甚至更甚。

### 2. 五条可直接落地的原则

| 原则 | 具体做法 | 反例 → 正例 |
| :--- | :--- | :--- |
| **选对工具，而非包装 API** | 按「人怎么解决这个任务」来切分，而不是按后端接口切分 | `list_contacts`（返回全表） → `search_contacts`（只返回相关的） |
| **工具应该被合并** | 把高频串联的多步操作合进一个工具 | `get_user` + `list_orders` + `list_notes` → `get_customer_context` |
| **命名空间（Namespacing）** | 用前缀划分边界，降低选错工具的概率 | `asana_search` / `jira_search` |
| **只返回高信号信息** | 别把 `uuid`、`mime_type` 一股脑塞回去；能转成自然语言标识就转 | 返回 500 行原始日志 → 返回 Top 20 异常行 + 计数 |
| **Token 效率** | 分页、过滤、截断，**并给出默认值**；截断时明确告诉模型「被截断了，如何缩小范围」 | `logs[0..499]` → `{"total":12480,"returned":20,"hint":"用 level=ERROR 过滤"}` |

### 3. 错误信息是「提示词工程」，不是「异常堆栈」

Anthropic 明确说：工具报错时，**错误响应本身要可操作（actionable）**，而不是返回不透明的错误码或裸的 stack trace。
- ❌ `{"error":"E4001"}`
- ✅ `{"error":"INVALID_SERVICE_NAME","message":"服务名必须是 kebab-case，例如 order-service；你传的是 OrderService。","knownServices":["order-service","payment-gateway"]}`

**Java 类比**：这就是把 `throw new IllegalArgumentException(...)` 换成带 `code / message / hint` 的 **Problem Details (RFC 9457)** 响应体——只不过消费方是模型，不是前端。

### 4. 评估驱动（EDD）与「不要过度拟合」

> "Even small refinements to tool descriptions can yield dramatic improvements."

- 先写几十条真实任务做评测集 → 观察失败轨迹 → 改描述 / 改返回结构 → 用 **held-out test set** 验证没有过拟合。
- 这和你写 Controller 之前先定接口契约、再用 Postman 跑用例是一个心智模型。

---

## 三、把 ReAct 映射成 Java 工程师的熟悉结构

```
while (step < maxSteps) {                        // ← 事件循环 / 状态机 tick
    响应 = callLlm(messages, tools);              // ← RPC 调用（无状态，全量传上下文）
    if (finish_reason == "stop") return 响应;     // ← 终止条件（唯一的正常出口）
    messages.add(assistant含tool_calls);          // ← 落状态，保证幂等可重放
    for (call : tool_calls) {
        try  { obs = 分发器.execute(call); }      // ← 策略模式 Map<String, Handler>
        catch (e) { obs = 结构化错误(可操作提示); } // ← Error-as-Observation
        messages.add({role:"tool", tool_call_id, obs});
    }
}                                                 // ← 循环超限 = 熔断，返回部分结论
```

| ReAct 概念 | Java 后端对应物 |
| :--- | :--- |
| `messages[]` 全量回传 | 无状态服务 + 每次带全量 Session，服务端不存状态 |
| `maxSteps` | Sentinel / Resilience4j 的**熔断与超时**（防雪崩） |
| `Thought`（content） | 分布式链路里的 **trace 日志**，人类可读 |
| `Observation` | 调用下游后的 **响应 DTO**（含错误码） |
| `Error-as-Observation` | 把 `Exception` 转成 `Result.fail(code,msg,hint)` 而不是往上抛 |
| Tool 分发 `switch` | **策略模式 / Command 模式**，Day 5 会被 `@Tool` 注解取代 |

---

## 四、多步 ReAct 执行时序图（今日必交付之一）

```mermaid
sequenceDiagram
    autonumber
    participant U as 用户
    participant A as MiniReActAgent (while 循环)
    participant L as LLM API
    participant T as 工具层(3个模拟运维工具)

    U->>A: "order-service 今早大量 500，帮我定位根因"
    loop step = 1..maxSteps
        A->>L: messages[] + tools[]
        alt finish_reason == "tool_calls"
            L-->>A: assistant(content=Thought) + tool_calls[]
            A->>T: execute(name, args)
            alt 工具正常
                T-->>A: Observation(高信号 JSON)
            else 工具抛异常
                T--xA: Exception
                A->>A: 转成 {error,message,hint} 结构化错误
            end
            A->>A: append assistant + role:tool（带 tool_call_id）
        else finish_reason == "stop"
            L-->>A: 最终诊断结论
            A-->>U: 返回答案 + step 数 + 完整 trace
        end
    end
    Note over A: 超过 maxSteps → 熔断，返回部分结论 + 提示
```

---

## 五、今日动手实战

**工程位置**：`day1-raw-llm-client`（沿用，不新建工程）

```bash
cd /Users/neoma/antigravity/day1-raw-llm-client
mvn -q compile
mvn -q exec:java -Dexec.mainClass=com.opspilot.day3.MiniReActAgent
```

**参考实现**：`src/main/java/com/opspilot/day3/MiniReActAgent.java`（全量 365 行，其中注释与模拟数据占大头；**真正的 Agent 循环逻辑只有约 50 行**——这就是 syllabus 说的「150 行 Agent」的本体）

### 三个模拟运维工具（注意它们对「Agent 友好」的设计）

| 工具 | 参数 | 设计要点 |
| :--- | :--- | :--- |
| `queryServiceMetrics` | `serviceName`, `windowMinutes` | 返回聚合指标，不返回时序全量点 |
| `searchLogs` | `serviceName`, `level`, `keyword`, `limit` | **只返回匹配行 + 总数**，天然防 Token 爆炸 |
| `queryChangeRecords` | `serviceName`, `sinceHours` | 查最近变更，用于「根因 = 变更」的关联推理 |

### 刻意练习 A：Error-as-Observation 自愈

把 `FORCE_TOOL_EXCEPTION` 开关打开（或传入不存在的服务名），观察：
1. `queryChangeRecords` 内部抛 `IllegalStateException`（模拟 CMDB 超时）；
2. 你的 catch 把它转成 `{"status":"TOOL_ERROR","errorType":"CMDB_TIMEOUT","hint":"请改用 queryServiceMetrics 或稍后重试"}`；
3. **模型下一轮会换策略**（去查指标而不是死磕变更记录）。

> 对比实验：把 catch 里改成 `throw e;`（直接中断进程），再跑一次，感受「异常冒泡 vs 异常当观察」对任务完成率的影响。

### 刻意练习 B：循环超限熔断

把 `maxSteps` 改成 `1`，或者故意把某个工具的 `description` 写得含糊（比如「查东西」），观察模型反复调同一个工具、上下文膨胀。记录：
- 打了几个 step 才收敛 / 是否触发熔断；
- 总输入 Token 粗略估算（可用 `response.usage`）。

### 交付物

1. `MiniReActAgent.java`（能跑通多步循环 + 3 工具 + 错误自愈 + 熔断）；
2. 上方 **ReAct 执行时序图**（画进这篇 guide 或你自己的笔记里）；
3. 一次「异常注入」的完整原始 trace 截图/日志。

---

## 六、主动回忆自测题（结课时闭卷作答）

1. **ReAct 相比纯 CoT 解决了什么本质痛点？**（提示：从「信息通道」和「错误传播」两个词展开）
2. **工具执行报错时，应该直接抛异常中断整个循环，还是作为 Observation 喂回给 LLM？** 分别在什么场景下是对的？
3. **`maxSteps` 为什么必须有？** 没有它，ReAct 的哪种已知失败模式会直接把你的服务打挂？用 Java 后端的语言（熔断 / 雪崩）解释一遍。

---

## 七、一句总结（先别背，做完实验再回来看）

> **CoT 是「闭卷思考」，Tool Calling 是「开卷查资料」，ReAct 是「边查边想、查不到就换招，并且必须有人管住他不许无限查下去」。**
> 150 行代码写的就是这条「思考-行动-观察」的反馈回路——后面所有框架都只是给这条回路加上了观测、重试、并发和持久化。
