# Java 工程师 AI Agent 学习管理系统

本目录是一个**会话无状态、状态全落盘、跨 Agent 零锁定可迁移**的个人学习管理系统。

## 目录结构

```text
study/
├── AGENTS.md                     # 核心跨 Agent 协议（唯一真理源）
├── GEMINI.md                     # Antigravity / Gemini CLI 入口
├── CLAUDE.md                     # Claude Code 入口
├── .cursor/rules/study.mdc       # Cursor 入口
├── .agents/skills/
│   ├── study-start/SKILL.md      # 开课技能
│   └── study-wrap/SKILL.md       # 结课 / 中途存档技能
├── state.yaml                    # 【热记忆】当前进度快照（每次新会话必读）
├── feedback.md                   # 【热记忆】学习画像、薄弱点与间隔重复队列
├── syllabus.md                   # 【温记忆】28 天完整学习大纲与一手出处
├── guides/                       # 每日中文精读手册
├── journal/                      # 【冷记忆】每日学习复盘日志（按需查阅）
├── notes/                        # 专题笔记与架构图沉淀
└── scripts/
    └── export_handoff.sh         # 一键生成网页端 Agent 交接包（handoff.md）
```

## 日常使用方式（只需 3 句口令）

1. **新开一个干净会话**，说：**“开始今天的学习”**
   - Agent 自动读取 `state.yaml` 和 `feedback.md`，汇报进度、做 2 分钟间隔复习、开启今日内容。
2. **如果单次对话变长或临时有事**，说：**“中途存档”**
   - Agent 自动把当前断点写入 `state.yaml`，之后可以直接关闭旧会话，下次新开会话无缝续学。
3. **学完当天内容**，说：**“结束学习 / 验收复盘”**
   - Agent 自动完成费曼自测点评、写入 `journal/`、更新 `state.yaml` 与 `feedback.md`。

## 如何迁移到其他 Agent？

- **支持本地文件的 Agent**（Antigravity / Claude Code / Cursor / Codex / Gemini CLI）：
  直接将本目录（或整个仓库）复制 / `git clone` 后用新 Agent 打开，各工具会自动识别对应的 `AGENTS.md` / `CLAUDE.md` / `GEMINI.md` / `.cursor/rules/study.mdc` 并无缝续学。
- **无本地文件权限的网页端 Agent**（ChatGPT / Claude.ai / Gemini 网页版）：
  运行以下命令生成交接包，将生成的 `handoff.md` 全文粘贴给新 Agent 即可：
  ```bash
  ./scripts/export_handoff.sh
  ```
