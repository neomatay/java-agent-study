# AI Agent 学习管理系统协议（Cross-Agent Study Protocol）

本文件是整个学习环境的**唯一核心协议**，适用于所有 AI Agent（Antigravity、Claude Code、Cursor、Codex、Gemini CLI、网页端大模型等）。

---

## 1. 核心原则：会话无状态，状态全落盘

- **一主题 / 一天一会话**：每个学习单元尽量在独立的新会话中完成，防止上下文膨胀导致注意力稀释。
- **冷热记忆分离（严格控制 Token）**：
  - **热记忆（每次新会话必读）**：`state.yaml` + `feedback.md`
  - **温记忆（按需读取对应章节）**：`syllabus.md`（仅查阅当前 Day/Stage 相关行）、当天对应的 `guides/dayXX_study_guide.md`
  - **冷记忆（默认不读，仅显式回溯时读）**：`journal/` 历史日志、`notes/` 历史笔记
- **中文教学，一手英文出处**：学习者母语为中文，所有概念讲解、精读手册、复盘点评一律用**中文**输出，但必须保留一手英文官方文档/论文的准确出处与关键英文术语。
- **Java 工程师认知锚定**：善用 Java 后端熟悉的心智模型（如 `HttpClient`、Jackson DTO、AOP/Filter 责任链、状态机、JDBC、RPC、Micrometer/OTel）类比解释 Agent 概念。

---

## 2. 路径定位规则

- 若当前工作目录就是 `study/`（独立迁移场景）：所有相对路径如 `state.yaml`、`feedback.md`、`syllabus.md` 均位于当前目录下。
- 若当前工作目录是父工作区（如 `/Users/neoma/antigravity/`）：学习管理目录位于 `study/` 下（即 `study/state.yaml` 等），配套实验代码项目位于同级目录（路径记录在 `state.yaml` 的 `workspace.code_projects` 中）。

---

## 3. 自动化学习闭环（标准操作流程）

### 3.1 开课流程（当用户说“开始学习 / 继续学习 / 开始 Day X”时触发）
> 详细步骤见 `.agents/skills/study-start/SKILL.md`

1. 读取 `state.yaml` 与 `feedback.md`（**不读**全部 `journal/`）。
2. 向用户汇报简洁的**进度面板**（当前阶段、已完成天数、整体百分比、今日主题）。
3. **主动回忆与间隔复习（2–5 分钟）**：检查 `feedback.md` 中的 `SRS 间隔复习队列`，若存在到期复习项，先出 1–2 道简短闭卷题巩固。
4. 查阅 `syllabus.md` 中今日（`next_day`）的目标、资料出处与实战任务。
5. 若今日尚未生成中文精读手册，直接在 `guides/dayXX_study_guide.md` 生成（**务必写入本地 `guides/`，不要只存在私有临时目录**），并在代码工程中准备配套骨架代码。
6. 更新 `state.yaml` 中当前状态为 `in_progress`，引导用户按“精读 → 动手实验 → 费曼自测”节奏推进。

### 3.2 学习中（随时响应提问与中途存档）
- 遇到用户的深度追问或顿悟，直接结合底层原理与代码行号解答。
- 若单次会话变长或用户说 **“中途存档 / Checkpoint / 暂停”**：
  - 将当前进度、未完成实验、当前疑问与下一步起点立即写入 `state.yaml` 的 `checkpoint` 字段；
  - 将新发现的薄弱点或顿悟追加到 `feedback.md`；
  - 告知用户“已安全存档，随时可以关闭本会话，下次新开会话继续”。

### 3.3 结课流程（当用户说“结束学习 / 复盘 / 验收 Day X”时触发）
> 详细步骤见 `.agents/skills/study-wrap/SKILL.md`

1. **费曼验收**：若用户尚未完成今日自测题，先出 2–3 道核心自测题让用户用大白话作答并逐点纠偏。
2. **蒸馏日志**：在 `journal/YYYY-MM-DD-dayXX.md` 写入高密度学习复盘（学了什么、做了什么实验、提问与顿悟、自测点评、产出代码路径）。
3. **更新 `feedback.md`**：
   - 更新已掌握技能与理解亮点；
   - 将今日卡壳点或易错细节加入 **SRS 间隔重复队列**（按 +1 / +3 / +7 / +14 天排期）；
   - 记录学习偏好变化。
4. **更新 `state.yaml`**：
   - 将当日标记为 `completed`，递增 `next_day`，清空临时 `checkpoint`；
   - 更新 `last_updated`、`progress_summary` 与 `next_session_focus`。
5. **版本记录（若已初始化 Git）**：提示或协助执行一次简洁的 `git commit`（如 `study: complete day03 react loop`）。

---

## 4. 文件维护规范

- **`state.yaml` 必须保持精简（≤ 60 行）**：只存当前状态快照，不堆砌历史详情。
- **`feedback.md` 保持结构化与可扫描**：已彻底掌握（连续 2 次间隔复习通过）的条目移入“已巩固”或精简归档，避免无限膨胀。
- **所有学习产出必须落盘到本地目录**：手册放 `guides/`，日志放 `journal/`，专题笔记放 `notes/`，代码放指定代码目录——绝不依赖单一 Agent 的私有缓存目录。
