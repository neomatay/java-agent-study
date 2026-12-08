# 学习者画像、反馈与间隔重复队列（热记忆，每次新会话必读）

## 1. 学习者画像与教学偏好
- **技术背景**：Java 后端开发工程师，熟悉 Spring Boot、Maven、Jackson、IntelliJ IDEA，本机环境为 macOS + Java 21.0.7 LTS。
- **语言偏好**：母语中文。官方英文文档/论文没问题，但**需要同步提供结构化中文精读手册**（保留关键英文术语与一手出处链接）。
- **学习风格**：
  - **第一性原理驱动，实战先于概念**：纯文字看框架对比理解不深，更适合先写裸代码、看原始 HTTP/JSON 报文，再切入框架（Day 4 后再回看框架差异）。
  - **系统架构直觉很强**：能主动从底层原理推演边界问题与生产风险（如混合编排、弱模型 JSON Schema 漂移、LLM 无手脚本质）。

---

## 2. 已验证掌握与认知亮点
- **Day 1（2026-12-04 通过）**：
  - 准确理解 LLM API 无状态本质与客户端内存维护 `messages[]` 全量回传机制。
  - **亮点**：精准提炼企业级混合架构——“线上排障适合 Agent 动态规划；研发全流程外层用确定性 Workflow，内部高自由度节点嵌入 Agent”。
- **Day 2（2026-12-07 通过）**：
  - 透彻理解 OpenAI `/v1/chat/completions` 事实标准字段（`id/object/created/model/choices/finish_reason/temperature/response_format`）。
  - 透彻理解 `response_format: json_object` 底层是服务端推理引擎的约束解码（Constrained Decoding），且主动推导出弱模型仍可能 key 拼错的问题。
  - **亮点**：一针见血悟透 Function Calling 第一性原理——“LLM 只是大脑没有手脚；纯 Chat 是人当手脚，Function Calling 是 Java 代码自动当手脚”。

---

## 3. SRS 间隔重复复习队列（开课时挑 1–2 题抽查）

| ID | 知识点 | 来源 | 掌握度 | 下次复习日 | 抽查提示（闭卷） |
| :--- | :--- | :--- | :---: | :---: | :--- |
| SRS-01 | `function.arguments` 为何需要二次 JSON 解析？ | Day 2 | 🟡 需巩固 | 2026-12-09 | 在 `RawToolCallingDemo.java` 中为何不能直接 `rawArgsNode.path("serviceName")`？OpenAI 为何把它设计成字符串？ |
| SRS-02 | 并行多工具调用时的 `messages[]` 回传顺序 | Day 2 | 🟡 需巩固 | 2026-12-09 | 模型一轮同时返回 2 个 `tool_calls` 时，下一轮 `messages[]` 必须按什么顺序拼接？漏掉一个会怎样？ |
| SRS-03 | `tenantId`/`operatorId` 为何绝不能放进 Tool Schema | Day 2 | 🟢 较稳 | 2026-12-10 | 除了敏感信息，最致命的生产安全风险是什么？Java 侧应如何注入？ |
| SRS-04 | 多轮对话 $O(N^2)$ Token 增长与多实例内存丢失 | Day 1 | 🟡 待 Week 2 实操 | 2026-12-14 | 为什么聊得越久输入 Token 平方级增长？多 Pod 部署下内存存历史有什么问题？ |
| SRS-05 | Spring AI / Spring AI Alibaba / LangChain4j 区别 | Day 1 | 🔴 暂缓（待实操） | Day 4 & Day 20 | 动手写完裸循环并上手 Spring AI 后，再回头对照框架定位。 |

---

## 4. 历史反馈与调优记录
- **2026-12-09**：用户提出长会话上下文膨胀问题，已迁移至 `study/` 独立可迁移管理体系，后续严格按“一 Day 一新会话”执行，所有精读手册直接落盘到 `study/guides/`。
