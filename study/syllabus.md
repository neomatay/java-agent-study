# Java 工程师 AI Agent 应用开发 28 天可执行学习计划

> [!IMPORTANT]
> **计划定位**：专为具备 Spring Boot 经验的 Java 开发工程师设计的 **4 周（28 天）紧凑冲刺计划**。总有效投入约 **56–65 小时**（工作日 1.5–2 小时/天，周末 3–4 小时/天），拒绝拖泥带水，目标是从零构建并交付一个**可观测、可评估、带 MCP 与人机协同的生产级 Java Agent 服务**。

---

## 一、全景规划与认知锚点

### 1.1 Java 工程师的认知迁移地图（用已知锚定未知）

Java 工程师转入 Agent 应用开发并不需要从零学起——Agent 工程本质上仍是**分布式系统 + 状态机 + 协议集成 + 工程质量保障**，只是内核多了一个非确定性的推理引擎（LLM）。

| AI Agent 核心概念 | Java 后端工程等价心智模型 | 关键工程差异 |
| :--- | :--- | :--- |
| **System Prompt / 指令** | 接口契约 + 策略配置 | 非确定性执行，需版本化管理与回归评估 |
| **Structured Output (JSON Schema)** | Jackson DTO 反序列化 + Bean Validation | 依赖模型约束解码，仍需防御性校验与重试 |
| **Tool Calling / Function Calling** | RPC / 反射分发 | 模型只输出“方法名 + JSON 参数”，**JVM 负责真实执行** |
| **ReAct / Agent Loop** | 有限状态机 `while (!done && step < maxSteps)` | 必须设置最大步数、超时与死循环熔断 |
| **Spring AI Advisors API** | Spring AOP / Servlet Filter 责任链 | 拦截请求/响应，统一编织记忆、RAG、脱敏、审计 |
| **Chat Memory + RAG** | Redis Session + ES/pgvector 检索 | 受限于 Context Window 与注意力衰减（Context Rot） |
| **MCP (Model Context Protocol)** | AI 世界的 **JDBC / USB-C** | 标准化工具、资源与提示词接入，解耦 Host 与工具提供方 |
| **StateGraph / Multi-Agent** | 工作流引擎（DAG/状态机）+ 微服务协同 | 状态需可持久化（Checkpointing），支持中断与人工审批 |
| **OpenTelemetry + Langfuse** | Micrometer Tracing / SkyWalking | 除延迟与报错外，还需追踪每步 Prompt、Tool 轨迹与 Token 成本 |
| **Eval-Driven Development (EDD)** | 针对非确定性系统的 **JUnit + 回归测试** | 从“布尔断言”扩展到“规则断言 + LLM-as-a-Judge 评分” |

### 1.2 四周全景路线图与项目演进

```mermaid
flowchart LR
    subgraph W1["Stage 1 (Week 1): 破除黑盒与最小闭环"]
        D1["Day 1-3: 纯 Java 裸写\nLLM HTTP + Tool Loop"]
        D2["Day 4-7: Spring AI 迁移\nChatClient + @Tool + 源码断点"]
        D1 --> D2
    end

    subgraph W2["Stage 2 (Week 2): 可控性与上下文工程"]
        D3["Day 8-10: Workflow 5大模式\nRouting/Parallel/Evaluator"]
        D4["Day 11-14: 上下文预算 + 记忆\npgvector 混合/上下文增强 RAG"]
        D3 --> D4
    end

    subgraph W3["Stage 3 (Week 3): 协议标准与多智能体"]
        D5["Day 15-17: MCP 协议规范\nJava MCP Client & Server"]
        D6["Day 18-21: StateGraph 状态图\nMulti-Agent + HITL + 横向对比"]
        D5 --> D6
    end

    subgraph W4["Stage 4 (Week 4): 生产级工程化与交付"]
        D7["Day 22-24: OTel + Langfuse\nEDD 黄金评测集 + 回归测试"]
        D8["Day 25-28: OWASP 安全护栏\n限流降级 + 毕业交付与费曼总结"]
        D7 --> D8
    end

    W1 -->|"里程碑 M1: 单 Agent CLI/API"| W2
    W2 -->|"里程碑 M2: 带记忆与高精 RAG"| W3
    W3 -->|"里程碑 M3: MCP + HITL 多智能体"| W4
    W4 -->|"最终交付: 生产级 OpsPilot-Java"| END(["可上线 / 可写进简历的\n企业级 Java Agent 系统"])
```

### 1.3 技术栈选择与贯穿实战项目

- **技术主线**：`Java 17/21` + `Spring Boot 3.x` + **`Spring AI`**（主线深度掌握）+ **`MCP Java SDK`**（协议层）+ **`Spring AI Alibaba Graph`**（有状态图编排/Checkpointing）+ `PostgreSQL (pgvector)` + `OpenTelemetry / Langfuse`。
- **横向视野**：第 3 周对比 **`LangChain4j`** 与 **`Google ADK for Java / A2A 协议`**，避免单一框架锁定；全周期以 OpenAI-Compatible API 标准接入模型（无缝支持 OpenAI / Claude / DeepSeek / 通义千问等）。
- **贯穿 28 天的唯一主线项目 —— `OpsPilot-Java`（企业级研发运维与故障排查 Agent）**：
  - 覆盖 Tool Calling、RAG、长期/短期记忆、MCP 解耦、多智能体分工、人工审批 HITL、安全防注入、可观测与评估。

---

## 二、科学编程学习法执行引擎（嵌入每日行动）

| 方法标签 | 科学来源 / 权威出处 | 在本计划中的可执行动作 |
| :--- | :--- | :--- |
| **`[第一性原理]`** | Richard Feynman *"What I cannot create, I do not understand"* | Week 1 前 3 天**禁用一切 AI 框架**，用纯 Java `HttpClient` + `Jackson` 手写完整的 ReAct 循环与 Tool 调用。 |
| **`[费曼学习法]`** | Feynman Technique（参见 Scott Young *Ultralearning*） | 每日 10 分钟写“大白话总结”；**每周日强制产出 1 篇技术复盘/5 分钟口述讲解**。 |
| **`[刻意练习]`** | Anders Ericsson *Peak* | 针对**单一故障模式**做破坏性实验：Tool 死循环、错误 JSON 参数、Context 窗口污染、Prompt 注入攻击并亲手修复。 |
| **`[源码断点法]`** | Debugging-Driven Learning | 在 IntelliJ IDEA 中对 Spring AI `ChatClient`、`ToolCallingManager`、`AdvisorChain`、`McpSyncClient` 打断点单步跟踪。 |
| **`[主动回忆/间隔重复]`** | Roediger & McDaniel *Make It Stick* | 每日学习前闭卷回答 SRS 复习题；在 **Day 7 / 14 / 21 / 28** 进行螺旋式间隔复盘。 |
| **`[双编码/架构图]`** | Allan Paivio Dual Coding Theory | 每掌握一个核心机制，亲手绘制一张时序图或状态流转图。 |
| **`[评估驱动 EDD]`** | Anthropic *Demystifying Evals for AI Agents* | 先建黄金评测集与指标，再做 Prompt/RAG/架构优化，用量化数据验证收益。 |

---

## 三、分阶段目标与 28 天逐日执行计划

### Stage 1（Week 1 / Day 1–7）：破除黑盒 —— LLM 协议、第一性原理与单 Agent 最小闭环

#### 阶段量化验收标准（Definition of Done）
- [ ] 纯 Java 版 Mini-Agent 能稳定完成“查异常日志 → 提取错误码 → 查知识字典 → 生成结构化故障摘要”的 **3 步连续工具调用**，且具备最大步数防死循环保护。
- [ ] Spring Boot 项目 `OpsPilot-Java` 骨架搭建完成，集成 Spring AI 实现流式输出（SSE）+ 结构化报告 + 至少 3 个真实可用 `@Tool`。
- [ ] 完成 **费曼复盘 #1**：脱离文档用 5 分钟向他人讲清“LLM 本身不会执行代码，Tool Calling 的完整时序究竟是怎么跑通的”。

#### 逐日计划（Day 1 – Day 7）

| 天数 | 主题与耗时 | 方法标签 | 指定学习资料（明确出处） | 动手实战与实验任务 | 主动回忆自测 & 今日交付物 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Day 1** | **建立全景心智与直连 LLM 协议**<br>*(1.5h)* | `[第一性原理]`<br>`[双编码]` | 1. [Anthropic: Building Effective Agents](https://www.anthropic.com/news/building-effective-agents)（前半部分）<br>2. [OpenAI: A Practical Guide to Building Agents (PDF)](https://cdn.openai.com/business-guides-and-resources/a-practical-guide-to-building-agents.pdf)（第 1–9 页） | 用纯 Java 17+ `HttpClient` + `Jackson` 直连 `/v1/chat/completions`，打印完整 Request/Response JSON；实现多轮命令行对话。 | **交付**：`RawLlmClient.java` + 决策树认知。（✅ 已完成） |
| **Day 2** | **Structured Output 与 Function Calling 协议底层**<br>*(2h)* | `[第一性原理]`<br>`[刻意练习]` | 1. [OpenAI Docs: Structured Outputs](https://platform.openai.com/docs/guides/structured-outputs)<br>2. [OpenAI Docs: Function Calling](https://platform.openai.com/docs/guides/function-calling) | 手动传入 `tools` 与 `response_format`；本地执行方法并构造 `role: "tool"` 回传；实验不存在服务名错误处理。 | **交付**：`StructuredOutputDemo.java` + `RawToolCallingDemo.java`。（✅ 已完成） |
| **Day 3** | **手写 ReAct 循环：打造 150 行纯 Java Agent**<br>*(2h)* | `[第一性原理]`<br>`[双编码]`<br>`[刻意练习]` | 1. 奠基论文：[ReAct (arXiv:2210.03629)](https://arxiv.org/abs/2210.03629)（Abstract、Section 2–3、Figure 1）<br>2. [Anthropic: Writing Effective Tools for AI Agents](https://www.anthropic.com/research/writing-effective-tools-for-ai-agents) | 基于 Day 2 代码写出核心 `while (step < maxSteps)` Agent 循环，支持多步连续调用工具直到 `finish_reason="stop"`；接入 3 个模拟运维工具（查日志、查指标、查变更记录）。<br>**刻意练习**：制造“工具抛异常”和“循环超限”场景，设计 Error-as-Observation 反馈给模型自愈。 | **自测**：ReAct 相比纯 CoT 解决了什么本质痛点？工具报错应直接抛异常中断还是作为观察结果喂回给 LLM？<br>**交付**：纯 Java `MiniReActAgent.java` + ReAct 执行时序图。 |
| **Day 4** | **迁移至 Spring AI：ChatClient 与结构化输出**<br>*(1.5h)* | `[主动回忆]`<br>`[源码断点法]` | 1. [Spring AI Reference: ChatClient API](https://docs.spring.io/spring-ai/reference/api/chatclient.html)<br>2. [Spring AI Reference: Structured Output Converter](https://docs.spring.io/spring-ai/reference/api/structured-output-converter.html) | 初始化主线项目 **`OpsPilot-Java`**（Spring Boot 3.x + Spring AI）；配置 `ChatClient`，用 Java `record IncidentReport(...)` 实现 `.entity(IncidentReport.class)` 及 `Flux<String>` SSE 流式接口；断点步进 `BeanOutputConverter`。 | **自测**：Spring AI 的 `BeanOutputConverter` 和大模型原生 Structured Outputs 有何区别与互补？<br>**交付**：`OpsPilot-Java` 仓库初始化 + 流式/结构化双端点。 |
| **Day 5** | **Spring AI Tool Calling 深度实战与工具设计美学**<br>*(2h)* | `[源码断点法]`<br>`[刻意练习]` | 1. [Spring AI Reference: Tool Calling](https://docs.spring.io/spring-ai/reference/api/tools.html)<br>2. 复读 [Anthropic: Writing Effective Tools](https://www.anthropic.com/research/writing-effective-tools-for-ai-agents) | 将 Day 3 的 3 个运维工具改造为 `@Tool` + `@ToolParam` 挂载至 `OpsPilot-Java`；断点跟踪 `ToolCallingManager` 自动循环与手动接管模式（`internalToolExecutionEnabled(false)`）。<br>**刻意练习**：对比“返回 500 行原始日志”与“聚合 Top 20 异常行”对 Token 与准确率的影响。 | **自测**：什么时候必须关闭自动工具循环改为自己接管执行？<br>**交付**：`OpsTools.java` + 源码调用链笔记。 |
| **Day 6** | **周末项目集成：Advisors 拦截链与单 Agent 垂直切片**<br>*(3.5h)* | `[刻意练习]`<br>`[源码断点法]` | 1. [Spring AI Reference: Advisors API](https://docs.spring.io/spring-ai/reference/api/advisors.html)<br>2. [Spring AI Official Examples](https://github.com/spring-projects/spring-ai-examples) | 自定义 2 个 `CallAdvisor`/`StreamAdvisor`：① **日志与 Token 审计 Advisor**；② **敏感信息脱敏 Advisor**。打通 `OpsPilot-Java` V1.0 端到端接口。 | **自测**：Advisor 的执行顺序（`getOrder()`）像洋葱模型吗？<br>**交付**：`OpsPilot-Java` **里程碑 M1** (`v0.1-single-agent`)。 |
| **Day 7** | **周日复盘：费曼输出 #1 + 间隔复习**<br>*(3h)* | `[费曼学习法]`<br>`[主动回忆]` | 回顾本周一手出处与笔记。 | 闭卷重测 Day 1–6 自测题；产出费曼复盘 #1《从 150 行纯 Java 代码到 Spring AI：彻底讲透 AI Agent 的底层运行机制》。 | **交付**：费曼复盘 #1 + Stage 1 验收通过。 |

---

### Stage 2（Week 2 / Day 8–14）：可控性与上下文工程 —— Workflow 编排、记忆管理与高精 RAG

#### 阶段量化验收标准（Definition of Done）
- [ ] 在 `OpsPilot-Java` 中落地至少 3 种编排模式（Routing + Parallel + Evaluator-Optimizer）。
- [ ] 接入 PostgreSQL + `pgvector`，导入 ≥ 50 份模拟企业故障 Runbook/SOP 文档，实现元数据过滤 + Contextual Retrieval 混合 RAG 并记录 Top-K 召回率对比数据。
- [ ] 实现基于 `conversationId` 隔离的数据库持久化会话记忆 + 超长上下文自动摘要压缩，完成 **费曼复盘 #2**。

#### 逐日计划（Day 8 – Day 14）

| 天数 | 主题与耗时 | 方法标签 | 指定学习资料（明确出处） | 动手实战与实验任务 | 主动回忆自测 & 今日交付物 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Day 8** | **Workflow 五大模式（上）：链式、路由与并行化**<br>*(2h)* | `[双编码]`<br>`[源码断点法]` | 1. [Spring Blog: Building Effective Agents with Spring AI (Part 1)](https://spring.io/blog/2025/01/21/building-effective-agents-with-spring-ai-part-1)<br>2. [spring-ai-examples](https://github.com/spring-projects/spring-ai-examples) | 基于 Spring AI + `CompletableFuture`/虚拟线程实现 **Routing** 与 **Parallelization** 编排。 | **交付**：`RoutingWorkflow.java` + `ParallelDiagnosticsWorkflow.java`。 |
| **Day 9** | **Workflow 五大模式（下）：Orchestrator-Workers 与反思优化**<br>*(2h)* | `[第一性原理]`<br>`[刻意练习]` | 1. [Anthropic: Building Effective Agents](https://www.anthropic.com/news/building-effective-agents)<br>2. [Reflexion (arXiv:2303.11366)](https://arxiv.org/abs/2303.11366) | 实现 **Evaluator-Optimizer 循环**（最多迭代 2 轮），对比开启/关闭反思循环对质量与成本的影响。 | **交付**：反思编排服务 + 耗时/质量对比表。 |
| **Day 10** | **Context Engineering：上下文窗口预算与防腐烂**<br>*(1.5h)* | `[刻意练习]`<br>`[双编码]` | 1. [Anthropic: Effective Context Engineering](https://www.anthropic.com/research/effective-context-engineering-for-ai-agents)<br>2. [12-Factor Agents](https://github.com/humanlayer/12-factor-agents)（Factor 3/5/6） | 绘制 Context Window 预算分配图；编写 `ContextCompactionService` 自动折叠压缩旧工具输出。 | **交付**：上下文预算图 + 工具结果压缩组件。 |
| **Day 11** | **会话记忆管理：持久化、会话隔离与长期记忆设计**<br>*(2h)* | `[源码断点法]`<br>`[刻意练习]` | 1. [Spring AI Reference: Chat Memory](https://docs.spring.io/spring-ai/reference/api/chat-memory.html)<br>2. [Anthropic: Effective Context Engineering](https://www.anthropic.com/research/effective-context-engineering-for-ai-agents) | 用 JDBC/PostgreSQL 持久化替代内存 `ChatMemory`，通过 `CONVERSATION_ID` 做隔离；设计跨会话长期偏好记忆表。 | **交付**：PostgreSQL 持久化 `ChatMemory` + 长期偏好记忆模块。 |
| **Day 12** | **企业级 RAG 底座：pgvector 与分块/向量入库管道**<br>*(2h)* | `[刻意练习]`<br>`[双编码]` | 1. [Spring AI Reference: RAG](https://docs.spring.io/spring-ai/reference/api/retrieval-augmented-generation.html)<br>2. [pgvector GitHub](https://github.com/pgvector/pgvector) | Docker 启动 PostgreSQL + `pgvector`，导入 50 篇模拟 Runbook，搭建 ETL Pipeline + Metadata Filter + `QuestionAnswerAdvisor`。 | **交付**：Docker Compose + Runbook 入库管道 + 基础 RAG 接口。 |
| **Day 13** | **周末进阶实战：Contextual Retrieval + Agentic RAG 升级**<br>*(3.5h)* | `[评估驱动 EDD]`<br>`[刻意练习]` | 1. [Anthropic: Contextual Retrieval](https://www.anthropic.com/news/contextual-retrieval)<br>2. [Spring AI Reference: Modular RAG](https://docs.spring.io/spring-ai/reference/api/retrieval-augmented-generation.html) | 建 15 题微型检索集测 Baseline；升级 Contextual Chunking + 混合检索 + `@Tool("searchRunbook")` Agentic RAG，对比命中率提升。 | **交付**：**里程碑 M2** (`v0.2-context-rag`) + 15 题对比实验报告。 |
| **Day 14** | **周日复盘：费曼输出 #2 + 螺旋间隔复习**<br>*(3h)* | `[费曼学习法]`<br>`[主动回忆/间隔重复]` | 回顾 Week 1 高难卡片 + Week 2 资料。 | 闭卷间隔复习 + 费曼输出 #2《Java 工程师视角的 Context Engineering 指南》。 | **交付**：费曼复盘 #2 + Stage 2 验收通过。 |

---

### Stage 3（Week 3 / Day 15–21）：协议标准化与多智能体 —— MCP 生态、状态图编排与人机协同（HITL）

#### 阶段量化验收标准（Definition of Done）
- [ ] 将运维工具拆分为独立 **Java MCP Server**，并用 `OpsPilot-Java`（MCP Client）动态发现和调用 Tool 与 Resource。
- [ ] 使用 `Spring AI Alibaba Graph` 实现包含**多角色协同 + 高危操作人工审批中断/恢复（HITL）**的持久化工作流。
- [ ] 完成《Java Agent 主流技术栈横向选型对比备忘录》及 **费曼复盘 #3**。

#### 逐日计划（Day 15 – Day 21）

| 天数 | 主题与耗时 | 方法标签 | 指定学习资料（明确出处） | 动手实战与实验任务 | 主动回忆自测 & 今日交付物 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Day 15** | **MCP 协议第一性原理：架构、原语与传输层**<br>*(1.5h)* | `[双编码]`<br>`[第一性原理]` | 1. [MCP Official Docs](https://modelcontextprotocol.io)<br>2. [MCP Java SDK](https://github.com/modelcontextprotocol/java-sdk) & [Docs](https://java.sdk.modelcontextprotocol.io/) | 精读 JSON-RPC 2.0 机制，绘制 Host–Client–Server 时序图；用 Java MCP Client 接入现成开源 MCP Server 并观察 `tools/list` / `tools/call`。 | **交付**：MCP 时序图 + 外部 Server 跑通日志。 |
| **Day 16** | **用 Java 开发企业级 MCP Server 并实现动态工具发现**<br>*(2h)* | `[刻意练习]`<br>`[源码断点法]` | 1. [Spring AI MCP Reference](https://docs.spring.io/spring-ai/reference/api/mcp/index.html)<br>2. [Spring AI Tool Search](https://docs.spring.io/spring-ai/reference/api/tools.html) | 剥离独立微服务 `ops-mcp-server`（Streamable HTTP），主服务动态挂载；模拟 30+ 工具实验 Progressive Disclosure。 | **交付**：独立 `ops-mcp-server` 模块 + Client 联调成功。 |
| **Day 17** | **Multi-Agent 架构模式：何时拆分？如何避免失控？**<br>*(1.5h)* | `[双编码]`<br>`[主动回忆]` | 1. [Anthropic: Multi-Agent Research System](https://www.anthropic.com/engineering/multi-agent-research-system)<br>2. [OpenAI Agents Guide PDF](https://cdn.openai.com/business-guides-and-resources/a-practical-guide-to-building-agents.pdf) | 为 `OpsPilot-Java` 设计 3 角色协作架构：Supervisor + LogAnalyst + RemediationAgent。 | **交付**：Multi-Agent 架构与职责边界文档。 |
| **Day 18** | **有状态图编排（StateGraph）：超越简单线性链路**<br>*(2h)* | `[源码断点法]`<br>`[双编码]` | 1. [Spring AI Alibaba Docs](https://java2ai.com) & [GitHub](https://github.com/alibaba/spring-ai-alibaba) | 引入 `spring-ai-alibaba-graph` 构建排障状态图，断点观察 `OverAllState` 节点合并与流转。 | **交付**：排障 `StateGraph` 代码与状态流转图。 |
| **Day 19** | **人机协同（HITL）与持久化 Checkpointing**<br>*(2h)* | `[刻意练习]`<br>`[第一性原理]` | 1. [12-Factor Agents](https://github.com/humanlayer/12-factor-agents)（Factor 6 & 7）<br>2. [Spring AI Alibaba Checkpointing](https://github.com/alibaba/spring-ai-alibaba) | 在写操作节点前设 Interrupt 中断点并持久化至 DB/Redis；开发 `/api/approvals/{threadId}` 审批恢复接口；验证重启进程不丢状态。 | **交付**：可跨重启恢复的 HITL 审批流。 |
| **Day 20** | **周末横向拓展：LangChain4j 与 Google ADK / A2A 协议实战对比**<br>*(3.5h)* | `[刻意练习]`<br>`[双编码]` | 1. [LangChain4j Tutorials](https://docs.langchain4j.dev/tutorials/)<br>2. [Google ADK Java](https://adk.dev/java/) & [A2A Protocol](https://a2aprotocol.ai/) & [a2a-java](https://github.com/a2aproject/a2a-java) | 用 LangChain4j `AiServices` + `McpToolProvider` 复刻 Day 16；精读 A2A 协议理清与 MCP 互补关系；集成里程碑 M3。 | **交付**：**里程碑 M3** (`v0.3-mcp-hitl-graph`) + 一页框架选型对比表。 |
| **Day 21** | **周日复盘：费曼输出 #3 + 螺旋间隔复习**<br>*(3h)* | `[费曼学习法]`<br>`[主动回忆/间隔重复]` | 回顾 Week 1–3 资料。 | 间隔复习 + 费曼输出 #3《从单体 Tool 到 MCP 与可中断 Multi-Agent》。 | **交付**：费曼复盘 #3 + Stage 3 验收通过。 |

---

### Stage 4（Week 4 / Day 22–28）：生产级工程化 —— 可观测性、评估驱动开发（EDD）、安全护栏与毕业交付

#### 阶段量化验收标准（Definition of Done）
- [ ] 每一次请求在 Langfuse / OTel 看板呈现完整 Trace 树与 Token/成本统计。
- [ ] 建立 ≥ 20 条自动化回归评测集（任务完成率 ≥ 85%，安全红队拦截率 100%）。
- [ ] 完成生产级韧性与安全加固，交付 `OpsPilot-Java v1.0.0` 与 **最终费曼总结 #4**。

#### 逐日计划（Day 22 – Day 28）

| 天数 | 主题与耗时 | 方法标签 | 指定学习资料（明确出处） | 动手实战与实验任务 | 主动回忆自测 & 今日交付物 |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Day 22** | **可观测性：OpenTelemetry GenAI 规范与 Langfuse 接入**<br>*(2h)* | `[源码断点法]`<br>`[刻意练习]` | 1. [Spring AI Observability](https://docs.spring.io/spring-ai/reference/observability/index.html)<br>2. [OTel GenAI Semantic Conventions](https://github.com/open-telemetry/semantic-conventions-genai)<br>3. [Langfuse OTel Docs](https://langfuse.com/docs/integrations/opentelemetry) | 启动 Langfuse，配置 Micrometer Tracing + OTLP 上报 `gen_ai.*` Span，定位最慢节点与最耗 Token 步骤。 | **交付**：Langfuse 全链路 Trace 跑通 + 单次排障成本核算表。 |
| **Day 23** | **评估驱动开发（EDD）：构建 Agent 黄金测试集**<br>*(2h)* | `[评估驱动 EDD]`<br>`[刻意练习]` | 1. [Anthropic: Demystifying Evals](https://www.anthropic.com/research/demystifying-evals-for-ai-agents)<br>2. [Spring AI Evaluation](https://docs.spring.io/spring-ai/reference/testing/evaluation/index.html) | 设计 20 条黄金评测集，结合确定性代码断言、轨迹断言与 LLM-as-a-Judge 编写 JUnit 5 Eval 套件。 | **交付**：`eval-dataset.json` + JUnit 5 Eval 套件初版。 |
| **Day 24** | **自动化回归与红队评估（Promptfoo / CI 流水线）**<br>*(2h)* | `[评估驱动 EDD]`<br>`[刻意练习]` | 1. [Promptfoo Docs](https://www.promptfoo.dev/) & [GitHub](https://github.com/promptfoo/promptfoo) | 跑出 Baseline 分数，基于 Trace 定位最低分 3 条用例，单变量优化后重跑验证无回归。 | **交付**：Baseline vs v2 量化评测对比报表。 |
| **Day 25** | **Agent 安全攻防：OWASP Top 10 与输入/输出护栏**<br>*(2h)* | `[刻意练习]`<br>`[第一性原理]` | 1. [OWASP GenAI Security](https://genai.owasp.org/) & [LLM Top 10](https://genai.owasp.org/llm-top-10/)<br>2. [OpenAI Agents Guide PDF](https://cdn.openai.com/business-guides-and-resources/a-practical-guide-to-building-agents.pdf) | 模拟直接与间接提示词注入攻击；编写 `SecurityGuardrailAdvisor` + RBAC 最小权限校验，红队拦截率达 100%。 | **交付**：`SecurityGuardrailAdvisor.java` + 5 条红队安全测试用例。 |
| **Day 26** | **高可用、成本控制与 Java 生产级韧性工程**<br>*(2h)* | `[刻意练习]`<br>`[双编码]` | 1. [12-Factor Agents](https://github.com/humanlayer/12-factor-agents)<br>2. [Spring AI ChatClient](https://docs.spring.io/spring-ai/reference/api/chatclient.html) | 实现模型分层路由、Resilience4j/Retry 超时降级与 Token 预算熔断。 | **交付**：模型分层路由 + 熔断降级配置 + 成本优化测算。 |
| **Day 27** | **周末总装与生产交付：文档、容器化与全套验收测试**<br>*(3.5h)* | `[评估驱动 EDD]`<br>`[双编码]` | 回顾 [12-Factor Agents](https://github.com/humanlayer/12-factor-agents)。 | 整理 `docker-compose.yml`、企业级 `README.md`，全量通过单元测试 + 20 条 Eval + 5 条红队测试。 | **交付**：`OpsPilot-Java v1.0.0`。 |
| **Day 28** | **毕业大考：终极费曼公开课 + 28 天间隔总复盘**<br>*(3h)* | `[费曼学习法]`<br>`[主动回忆/间隔重复]` | 个人 28 天笔记与报表。 | 随机抽测 15 道高难母题 + 15 分钟脱离稿件完整架构宣讲。 | **交付**：终极架构复盘 + 28 天圆满结业。 |

---

## 四、间隔重复核心母题库（Day 7 / 14 / 21 / 28 必抽检）

1. **协议层**：手绘一次包含 2 轮 Tool Calling 的完整 HTTP 报文交互；说明模型如何知道工具调用失败？
2. **架构边界**：给一个真实需求（例如“自动审批报销单并同步财务系统”），拆解哪些是确定性 Workflow，哪些交给 Agent，哪些设 HITL？
3. **上下文工程**：为什么长对话或大量 RAG 文档会导致 Context Rot？列出 4 种工程缓解手段。
4. **RAG 诊断**：用户问某错误码查不到，从分块、Embedding、检索方式、Query 改写、Rerank 5 个环节如何逐层排查？
5. **协议定位**：用 3 句话讲清 Function Calling、MCP、A2A 三者的层级与边界。
6. **状态与容错**：执行到第 4 步等待人工审批时服务重启，Java 架构如何保证状态不丢且工具不被重复执行？
7. **评估与安全**：如何用自动化测试证明换了 Prompt/模型后整体无退化，且能防住日志里的间接提示词注入？

---

## 五、权威资料总索引（全部一手出处）

### A. 架构方法论与奠基论文
1. **ReAct 论文** — [arXiv:2210.03629](https://arxiv.org/abs/2210.03629)
2. **Reflexion 论文** — [arXiv:2303.11366](https://arxiv.org/abs/2303.11366)
3. **Anthropic — Agent 架构圣经** — [Building Effective Agents](https://www.anthropic.com/news/building-effective-agents)
4. **Anthropic — 工具设计指南** — [Writing Effective Tools for AI Agents](https://www.anthropic.com/research/writing-effective-tools-for-ai-agents)
5. **Anthropic — 上下文工程** — [Effective Context Engineering for AI Agents](https://www.anthropic.com/research/effective-context-engineering-for-ai-agents)
6. **Anthropic — 检索增强进阶** — [Contextual Retrieval](https://www.anthropic.com/news/contextual-retrieval)
7. **Anthropic — 多智能体实战** — [How we built our multi-agent research system](https://www.anthropic.com/engineering/multi-agent-research-system)
8. **Anthropic — Agent 评估体系** — [Demystifying Evals for AI Agents](https://www.anthropic.com/research/demystifying-evals-for-ai-agents)
9. **OpenAI Agent 实践白皮书** — [A Practical Guide to Building Agents (PDF)](https://cdn.openai.com/business-guides-and-resources/a-practical-guide-to-building-agents.pdf)
10. **OpenAI API 协议规范** — [Function Calling](https://platform.openai.com/docs/guides/function-calling) ｜ [Structured Outputs](https://platform.openai.com/docs/guides/structured-outputs) ｜ [Chat Completions Reference](https://platform.openai.com/docs/api-reference/chat/create)
11. **DeepSeek 中文 API 文档** — [api-docs.deepseek.com](https://api-docs.deepseek.com/)
12. **生产级 Agent 十二要素** — [HumanLayer: 12-Factor Agents](https://github.com/humanlayer/12-factor-agents)

### B. Java 生态框架与开放协议
13. **Spring AI 官方参考文档** — [Spring AI Reference](https://docs.spring.io/spring-ai/reference/)
14. **Spring 官方 Agent 模式博文与示例库** — [Building Effective Agents with Spring AI (Part 1)](https://spring.io/blog/2025/01/21/building-effective-agents-with-spring-ai-part-1) ｜ [spring-projects/spring-ai-examples](https://github.com/spring-projects/spring-ai-examples)
15. **Spring AI Alibaba** — [java2ai.com](https://java2ai.com) ｜ [alibaba/spring-ai-alibaba](https://github.com/alibaba/spring-ai-alibaba)
16. **LangChain4j** — [LangChain4j Official Tutorials](https://docs.langchain4j.dev/tutorials/)
17. **Model Context Protocol (MCP) & Java SDK** — [modelcontextprotocol.io](https://modelcontextprotocol.io) ｜ [modelcontextprotocol/java-sdk](https://github.com/modelcontextprotocol/java-sdk) ｜ [Java MCP SDK Docs](https://java.sdk.modelcontextprotocol.io/)
18. **Google ADK for Java & A2A** — [ADK for Java](https://adk.dev/java/) ｜ [A2A Protocol](https://a2aprotocol.ai/) ｜ [a2aproject/a2a-java](https://github.com/a2aproject/a2a-java)

### C. 存储、可观测、评估与安全
19. **pgvector** — [pgvector/pgvector](https://github.com/pgvector/pgvector)
20. **OpenTelemetry GenAI** — [open-telemetry/semantic-conventions-genai](https://github.com/open-telemetry/semantic-conventions-genai) ｜ [OpenTelemetry Docs](https://opentelemetry.io/docs/)
21. **Langfuse OTel** — [Langfuse OpenTelemetry Integration](https://langfuse.com/docs/integrations/opentelemetry)
22. **OWASP GenAI Security** — [genai.owasp.org](https://genai.owasp.org/) ｜ [LLM Top 10](https://genai.owasp.org/llm-top-10/)
23. **Promptfoo** — [Promptfoo Docs](https://www.promptfoo.dev/) ｜ [promptfoo/promptfoo](https://github.com/promptfoo/promptfoo)
