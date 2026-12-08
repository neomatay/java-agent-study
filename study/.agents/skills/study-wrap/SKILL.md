---
name: study-wrap
description: Wrap up a study session or save a mid-session checkpoint by running Feynman self-test review, distilling session journal notes, updating state.yaml and feedback.md (including SRS spaced repetition), and optionally committing to Git. Use when the user says "结束学习", "复盘", "验收", "中途存档", or "Checkpoint".
---

# Study Wrap & Checkpoint Skill（结课与中途存档流程）

## 模式判断
- **模式 A：结课验收（Wrap-up）** — 用户完成了当天学习或提交了自测题回答。
- **模式 B：中途存档（Checkpoint）** — 会话变长或用户临时中断，准备新开会话续学。

## 执行步骤

### 1. 定位学习目录
- 若当前目录存在 `state.yaml`，则 `STUDY_DIR=.`；否则 `STUDY_DIR=study`。

### 2. 模式 B（中途存档）执行流程
1. 更新 `${STUDY_DIR}/state.yaml`：
   - 保持 `current_session.status: in_progress`
   - 填充 `checkpoint`：写清已完成到哪一步、未完成的实验/自测题、当前卡壳点、以及下次新会话应该从哪里接续。
2. 若本轮有新发现的薄弱点或顿悟，精简追加到 `${STUDY_DIR}/feedback.md`。
3. 回复用户：**已安全存档至 `state.yaml`，现在可以放心关闭本会话，下次新开会话说“继续学习”即可无缝接上。**

### 3. 模式 A（结课验收）执行流程
1. **费曼自测点评**：
   - 若用户尚未作答今日自测题，先给出 2–3 道核心自测题请用户闭卷作答，待回复后再执行后续归档；
   - 若用户已作答，逐点给出精准点评、肯定亮点、补齐盲区与生产级工程细节。
2. **蒸馏归档今日日志**：
   - 在 `${STUDY_DIR}/journal/YYYY-MM-DD-dayXX.md` 写入高密度复盘，包含：
     - 今日主题与核心收获（3–5 条）
     - 实战代码与产物路径
     - 提问与顿悟记录
     - 费曼自测点评与待巩固项
3. **更新 `${STUDY_DIR}/feedback.md`**：
   - 在“能力与认知演进”中记录新掌握的亮点；
   - 将今日卡壳点、易错细节或生产铁律加入 **SRS 间隔复习队列**（默认排期：`+1天 / +3天 / +7天 / +14天`）；
   - 将本次复习已彻底掌握的旧 SRS 条目标记为完成或推进下一复习周期。
4. **更新 `${STUDY_DIR}/state.yaml`**（保持 ≤ 60 行）：
   - 将今日加入 `completed_days`；
   - `next_day` 加 1，更新 `current_stage`、`progress_percent`、`next_session_focus`；
   - 将 `current_session.status` 设为 `ready`，清空 `checkpoint`；
   - 更新 `last_updated`。
5. **Git 提交（可选）**：
   - 若工作区已初始化 Git 仓库，提示用户或协助执行 `git add` & `git commit -m "study: complete dayXX <topic>"`。
6. **结束提示**：
   - 告诉用户进度已落盘，建议下一节新开一个干净会话直接说“开始学习”。
