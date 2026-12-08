# Workspace Study Entry

本工作区包含个人 AI Agent 学习管理系统，完整配置与状态均位于 `study/` 目录中。

当用户开启学习会话（例如说“开始学习”、“继续学习”、“开始 Day X”、“查看进度”、“中途存档”、“结束学习”）时，请严格遵循 [study/AGENTS.md](./study/AGENTS.md) 中的协议：
1. 优先读取 `study/state.yaml` 与 `study/feedback.md`（切勿一次性读取 `study/journal/` 全部历史文件）。
2. 按 `study/.agents/skills/study-start/SKILL.md` 执行开课流程，按 `study/.agents/skills/study-wrap/SKILL.md` 执行结课或中途存档流程。
3. 所有新增的中文精读手册必须写入 `study/guides/`，复盘日志写入 `study/journal/`，配套代码写入 `study/state.yaml` 指定的项目目录。
