---
name: study-start
description: Start or resume a study session by loading current progress from state.yaml and feedback.md, running quick spaced-repetition review, and preparing today's Chinese study guide and hands-on tasks. Use when the user says "开始学习", "继续学习", "开始 Day X", or asks to resume their study plan.
---

# Study Start Skill（开课流程）

## 目标
以**最低上下文开销（冷热分离）**启动一次全新的学习会话，快速对齐整体进度、复习到期薄弱点，并切入今日核心任务。

## 执行步骤

1. **定位学习目录**：
   - 若当前目录存在 `state.yaml`，则学习根目录 `STUDY_DIR=.`；
   - 否则若存在 `study/state.yaml`，则 `STUDY_DIR=study`。
2. **仅读取热记忆（严格控 Token）**：
   - 读取 `${STUDY_DIR}/state.yaml`
   - 读取 `${STUDY_DIR}/feedback.md`
   - **禁止**遍历读取 `${STUDY_DIR}/journal/` 下的所有历史日志（仅在 `state.yaml` 的 `checkpoint` 明确指明需要参考某篇日志时才读那一篇）。
3. **输出简洁进度面板**：
   - 展示：当前阶段、已完成天数 / 总天数、上一次完成内容、以及是否有未完结的 `checkpoint`。
4. **执行 2 分钟间隔复习（SRS）**：
   - 检查 `${STUDY_DIR}/feedback.md` 中的“SRS 间隔复习队列”，挑出 `下次复习日 <= 今天`（或优先级最高）的 1–2 个知识点，出简短口头自测题（或提示用户可选择“跳过复习直接开新课”）。
5. **拉起今日学习内容**：
   - 若 `state.yaml` 中存在活跃 `checkpoint`：直接从断点继续。
   - 否则读取 `${STUDY_DIR}/syllabus.md` 中对应 `next_day` 的章节（仅读相关行）。
   - 检查 `${STUDY_DIR}/guides/dayXX_study_guide.md` 是否已存在：
     - 若不存在，用**中文**编写今日精读手册并写入 `${STUDY_DIR}/guides/dayXX_study_guide.md`（保留一手英文官方出处与关键术语，结合 Java 工程心智模型类比，末尾附 2–3 道费曼自测题）。
   - 若今日需要配套代码骨架，在 `state.yaml` 指定的 `workspace.code_projects` 中创建或更新。
6. **更新热状态**：
   - 将 `${STUDY_DIR}/state.yaml` 中的 `current_session.status` 更新为 `in_progress`，记录 `current_session.day` 与 `last_updated`。
