# Day 1 中文精读手册：框架全景、环境部署与官方资料拆解

> [!NOTE]
> 本手册对应 28 天计划的 **Day 1**，专为中文母语的 Java 开发工程师编写，涵盖：**① 市面主流框架选型解惑**、**② DeepSeek + 本地 Ollama 部署指南**、**③ 两份英文官方资料的深度中文拆解**，以及 **④ 今日代码实操与自测验收**。

---

## 一、市面上 Agent 框架全景：Spring AI、LangChain、Quarkus 到底有什么区别？

很多 Java 工程师刚入门会被一堆名字绕晕，核心原因在于把**不同层级**和**不同语言生态**的东西混在了一起。先把账算清楚：

### 1.1 一张表看懂核心区别

| 框架 / 技术 | 所属语言与定位 | 核心特点与定位 | 在企业里的常见用法 |
| :--- | :--- | :--- | :--- |
| **Spring AI** | **Java**（Spring 官方 AI 抽象层） | 对标 Spring Data / Spring Security 的设计哲学：统一 `ChatClient`、`VectorStore`、`@Tool`、`Advisors`（AOP 拦截链）、MCP、Observability。**与 Spring Boot 3.x 无缝融合**。 | 国内及海外 **Spring Boot 团队首选**，上手成本最低，企业级可观测性、配置管理和安全体系天然复用。 |
| **Spring AI Alibaba** | **Java**（阿里基于 Spring AI 开源扩展） | 在 Spring AI 之上补齐了**有状态图编排（`StateGraph`）**、Checkpointing 持久化、人工审批中断（HITL）与国内模型深度适配（对标 Python 的 LangGraph）。 | 国内大厂与中大型 Java 企业做**复杂多智能体 / 长流程审批工作流**的主力选择。 |
| **LangChain / LangGraph** | **Python**（JS/TS 也有版本） | AI 圈最早爆发的 Python 编排框架。早期 LangChain 封装过重口碑分化，目前行业核心已转向 **LangGraph**（有状态图编排）。 | 算法工程师、Python 后端、AI 原生创业公司用得多；**Java 工程师无需转 Python 写它，但要懂它的图编排思想**。 |
| **LangChain4j** | **Java**（独立社区开源项目，**并非 LangChain 官方移植**） | 面向 Java 的声明式 AI 开发库（核心是 `AiServices` 接口代理 + `@Tool` + `langchain4j-mcp` + `langchain4j-agentic`），不强绑定 Spring，轻量灵活、社区迭代非常快。 | **非 Spring 项目**、追求声明式接口风格（类似 Feign/MyBatis Mapper）或使用 Quarkus 的 Java 团队首选。 |
| **Quarkus** | **Java 云原生应用框架**（不是 AI 框架！） | 它的定位是 **Spring Boot 的竞争对手**（红帽主导，主打极速启动、低内存、GraalVM 原生编译）。它在 AI 领域的官方拍档是 **`quarkus-langchain4j`** 扩展。 | 欧美云原生/K8s/Serverless 场景用得多；国内招聘与企业存量项目 80%+ 仍是 Spring Boot。 |
| **Google ADK (Java) / MCP / A2A** | **跨语言协议 & 多语言 SDK** | **MCP** 解决“Agent 连工具/数据”的标准；**A2A** 解决“跨框架 Agent 之间互相通信”的标准；**ADK** 是 Google 开源的多语言 Agent 开发套件（含 Java 版）。 | 代表未来**协议标准化**方向——框架会变，但 MCP/A2A 这类开放协议生命周期极长。 |

### 1.2 给你的明确学习建议（怎么学最划算？）

既然你目前是**个人自学、团队尚未定型**，最优策略是遵循 **“协议第一性原理 → Spring AI 主线 → 图编排与 MCP 协议 → 横向对比 LangChain4j”**：

1. **Day 1–3 先不用任何框架**：直接用 Java 21 原生 `HttpClient` 调接口。因为不管 Spring AI 还是 LangChain4j，底层发出去的都是同一套 JSON HTTP 报文！看透底层后，任何框架对你来说只是语法糖。
2. **Week 1–3 以 Spring AI + MCP + Spring AI Alibaba Graph 为主线**：贴合国内绝大多数 Java 岗位与企业存量架构，学完即可直接落地和写进简历。
3. **Week 3 Day 20 花半天用 LangChain4j 复刻一遍**：有了底层原理，从 Spring AI 切到 LangChain4j 只需要 1–2 天。至于 **Quarkus**，现阶段完全不需要专门学，知道它配合 `quarkus-langchain4j` 即可。

---

## 二、DeepSeek API 与 Mac 本地 Ollama 部署指南

最棒的一点是：**DeepSeek 云端 API 和 Ollama 本地服务都原生兼容 OpenAI Chat Completions 协议**。也就是说，你写的同一份 Java 代码，只需改 3 个环境变量（`LLM_BASE_URL`、`LLM_API_KEY`、`LLM_MODEL`），就能在 DeepSeek 和本地 Ollama 之间零代码切换！

### 2.1 方案 A：DeepSeek 云端 API（推荐用于 Day 2–28 复杂 Agent 与工具调用）

1. 访问 [DeepSeek 开放平台](https://platform.deepseek.com/) 注册并创建 API Key（充值几块钱就够学完整个 28 天计划）。
2. 核心接口信息（官方兼容 OpenAI 规范）：
   - **Base URL**：`https://api.deepseek.com/v1`（完整对话接口：`https://api.deepseek.com/v1/chat/completions`）
   - **推荐模型**：
     - `deepseek-chat`（DeepSeek-V3 系列，**原生支持 Function Calling / JSON Output，速度快、极便宜，学习 Agent 首选**）
     - `deepseek-reasoner`（DeepSeek-R1 深度推理模型，适合复杂规划对比实验）

### 2.2 方案 B：macOS 本地部署 Ollama（免费、离线、隐私可控，适合练手和体验本地推理）

```bash
# 1. 安装 Ollama（二选一：命令行 Homebrew 或直接去 https://ollama.com 下载 macOS 客户端）
brew install ollama

# 2. 启动 Ollama 后台服务（如果下载的是桌面 App，打开 App 即自动在 11434 端口运行）
ollama serve

# 3. 新开一个终端窗口，拉取并测试模型（根据你的 Mac 内存选择！）
# 16GB 内存推荐：qwen2.5:7b 或 qwen3:8b（原生支持中文与 Tool Calling！）
ollama pull qwen2.5:7b

# 4. 命令行快速验证对话（输入 /bye 退出）
ollama run qwen2.5:7b
```

> [!WARNING]
> **本地 Ollama 学 Agent 的关键避坑点**：
> - **选对模型**：如果你拉取 `deepseek-r1:7b/8b` 蒸馏版，它擅长纯文本推理，但**原生 Tool Calling 支持较弱**；做 Day 2–3 的工具调用实验时，本地模型优先选 **`qwen2.5:7b`**、**`qwen3:8b`** 或 **`llama3.1:8b`**；复杂多步 Agent 建议切到云端 `deepseek-chat`。
> - **Ollama 的 OpenAI 兼容地址**：`http://localhost:11434/v1`（完整地址 `http://localhost:11434/v1/chat/completions`），`API Key` 随便填 `"ollama"` 即可。

---

## 三、Day 1 官方资料中文精读导读

今天的两份英文资料是整个 AI Agent 工程领域公认的**“双圣经”**。下面我按章节为你提炼成结构化中文精读，并补充 Java 后端视角的对应理解。

---

### 资料①：Anthropic《Building Effective Agents》（前半部分精读）
- **官方原文**：[https://www.anthropic.com/news/building-effective-agents](https://www.anthropic.com/news/building-effective-agents)
- **写作背景**：Anthropic 团队在与数十个不同行业客户落地 Agent 的过程中发现——**最成功的生产级 Agent 往往不是靠复杂炫酷的框架堆出来的，而是用简单、可组合的工程模式搭建出来的。**

#### 1. 核心定义：Workflow（工作流）vs Agent（智能体）
Anthropic 提出了一个极其关键的架构区分（原文统称二者为 *Agentic Systems*）：
- **Workflow（工作流）**：大语言模型（LLM）和工具是通过**事先写好的确定性代码路径**来编排的。
  - *Java 视角*：就像你写一个 `Service` 方法，第 1 步调 LLM 分类，`if/else` 走分支，第 2 步调数据库，第 3 步调 LLM 总结。控制流握在 Java 代码手里。
- **Agent（自主智能体）**：由 **LLM 自己动态决定**下一步执行什么流程、调用哪个工具、什么时候重试、什么时候结束。
  - *Java 视角*：你只给它一个 `while` 循环、目标指令和工具箱，每一步分支由 LLM 的输出动态驱动。

#### 2. 什么时候该用 Agent，什么时候坚决不用？

```mermaid
flowchart TD
    Q1{"你的业务需求需要\nLLM 参与吗？"}
    Q1 -->|"否（纯确定性规则）"| A1["直接写传统 Java 代码\n不要硬上 LLM"]
    Q1 -->|"是"| Q2{"单次 LLM 调用\n（+ 简单检索/示例）\n能解决吗？"}
    Q2 -->|"能"| A2["单次调用搞定！\n成本最低、延迟最小、最稳"]
    Q2 -->|"不能（需多步处理）"| Q3{"任务步骤和分支\n能提前预测写死吗？"}
    Q3 -->|"能预测"| A3["用 Workflow（工作流）\n确定性高、可控、易排查"]
    Q3 -->|"步骤不可预测\n需根据环境反馈动态试错"| A4["用 Agent（自主智能体）\n容忍更高延迟与 Token 成本\n必须配沙箱 + 最大步数 + 评估"]
```

- **核心工程铁律**：始终寻找**能解决问题的最简单方案**，只有在确实能显著提升效果时才增加复杂度。Agent 用**更高的延迟和更高的 Token 成本**，换取面对开放复杂任务时的**灵活性**。

#### 3. 关于框架的忠告（为什么我们前 3 天要裸写）
Anthropic 明确指出：市面上的 Agent 框架确实能让你快速上手，但它们**经常引入多余的抽象层，掩盖了底层的 Prompt 和真实响应**，导致出 Bug 时极难调试，还会诱导开发者过度设计。
- **建议**：**先直接调用底层 LLM API 开始写**——绝大多数模式几十行代码就能写完。如果你后续决定使用框架（如 Spring AI），**务必搞清楚框架底层究竟在干什么**（这正是我们计划里安排“纯 Java 裸写 + IDEA 源码断点”的根本原因）。

#### 4. 一切系统的最小基石：Augmented LLM（增强型大语言模型）
所有 Workflow 和 Agent 的基本构建块，都是一个被三种能力“增强”了的 LLM：
1. **Retrieval（检索）**：主动搜索外部知识库/文档（RAG）。
2. **Tools（工具）**：调用外部 API、查数据库、执行代码。
3. **Memory（记忆）**：跨轮次、跨会话保存和提取上下文信息。

---

### 资料②：OpenAI《A Practical Guide to Building Agents》（第 1–9 页精读）
- **官方原文 PDF**：[https://cdn.openai.com/business-guides-and-resources/a-practical-guide-to-building-agents.pdf](https://cdn.openai.com/business-guides-and-resources/a-practical-guide-to-building-agents.pdf)

#### 1. 什么是 Agent？（第 4–5 页）
OpenAI 给出了一个非常务实的企业定义：
> **Agent 是能够代表用户独立完成多步骤工作流的系统。**
- 传统软件自动化（如固定规则的脚本、简单聊天机器人、单次文本分类）**不是** Agent，因为它们无法自主控制整个工作流的执行。
- 真正的 Agent 具备两个核心特征：
  1. 利用 LLM 管理工作流执行与决策，**知道任务何时完成**，出错时能主动纠错或交还控制权给人类。
  2. 能根据当前状态**动态选择合适的工具**并与外部系统交互，同时受限于明确的安全护栏（Guardrails）。

#### 2. 什么时候应该构建 Agent？（第 6 页：三大黄金场景）
当传统确定性规则引擎（大量 `if-else`）开始崩溃时，就是 Agent 登场的最佳时机：
1. **复杂决策**：需要结合上下文做细微判断（例如：客服退款审批、线上故障根因定位）。
2. **难以维护的规则集**：规则极其庞大且经常变化，人工维护代码成本极高（例如：合规/安全审查）。
3. **重度依赖非结构化数据**：需要理解自然语言、日志、邮件、PDF 合同并跨系统流转（例如：理赔处理、研发运维排障）。

#### 3. Agent 的核心设计三要素（第 7–9 页）
任何单 Agent 都由以下三大件构成：

| 核心要素 | 作用 | OpenAI 给出的落地最佳实践 |
| :--- | :--- | :--- |
| **1. Model（模型）** | 推理大脑 | **先用最强的模型跑通 Baseline（验证上限与可行性）**，等评估指标达标后，再逐步把简单环节（意图分类、摘要）替换成更便宜、更快的轻量模型来降本提速。 |
| **2. Tools（工具）** | 感知与行动的手脚 | 分为三类：① **Data 工具**（查库、搜文档、查日志）；② **Action 工具**（发邮件、改数据库、创建工单）；③ **Orchestration 工具**（把另一个子 Agent 封装成工具供调用）。 |
| **3. Instructions（指令）** | 行为准则与 SOP | ① 直接复用企业现有 SOP/运维手册改写成清晰步骤；② 把复杂大任务拆成清晰的小动作；③ **明确定义每一步的边界与异常兜底**（例如缺参数时怎么追问、报错时怎么办）；④ 善用大模型自身帮自己润色与检查指令歧义。 |

---

### 两份指南的“一分钟高维对比”
- **高度共识**：别盲目迷恋“全自主 Agent”，优先从简单可靠的方案起步；模型 + 工具 + 清晰指令 + 护栏是核心底座；**先用强模型跑通、靠评估驱动优化**。
- **互补视角**：Anthropic 更偏**架构权衡与底层透明**（Workflow vs Agent、别被框架黑盒蒙蔽）；OpenAI 更偏**企业落地清单**（3 类适用场景、3 类工具划分、SOP 转指令方法）。

---

## 四、Day 1 动手实战与验收自测

纯 Java 21 无框架起步项目位于 `day1-raw-llm-client`（仅依赖 `jackson-databind`，零 AI 框架）：
- `day1-raw-llm-client/pom.xml`
- `day1-raw-llm-client/src/main/java/com/opspilot/day1/RawLlmClient.java`
- `day1-raw-llm-client/README.md`

### 今日实验动作
1. **跑通多轮对话**：用 DeepSeek 或本地 Ollama 启动 `RawLlmClient`，连续问 3 轮相关问题。
2. **肉眼观察原始报文**：注意 `messages[]` 数组长度变化、`usage.prompt_tokens` 增长、`finish_reason` 值。

### Day 1 主动回忆自测题
1. **为什么说 LLM HTTP API 本身是“无状态”的？** 多轮对话之所以能“记住”你刚才说的话，底层到底是谁在记？这为什么会导致对话越长、费用越贵？
2. **结合你日常 Java 开发的业务，举 1 个“适合用 Workflow”的例子，和 1 个“真正需要用 Agent”的例子**，并说明理由。
