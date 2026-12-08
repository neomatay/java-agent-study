#!/usr/bin/env bash
# 将当前学习状态一键打包为单文件 handoff.md，用于无缝迁移到无本地文件权限的网页端 Agent（如 ChatGPT / Claude.ai / Gemini 网页版）

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
STUDY_DIR="$(cd "${SCRIPT_DIR}/.." && pwd)"
OUT_FILE="${1:-${STUDY_DIR}/handoff.md}"

{
  echo "# 学习环境交接包（Portable Study Handoff）"
  echo ""
  echo "> 生成时间：$(date '+%Y-%m-%d %H:%M:%S %z')"
  echo "> 使用方式：将本文件全文粘贴给任意 AI Agent，并说“请按交接包内容接管我的学习，开始今天的学习”。"
  echo ""
  echo "---"
  echo ""
  echo "## Part 1: 学习管理协议（AGENTS.md）"
  echo ""
  cat "${STUDY_DIR}/AGENTS.md"
  echo ""
  echo "---"
  echo ""
  echo "## Part 2: 当前进度快照（state.yaml）"
  echo ""
  echo '```yaml'
  cat "${STUDY_DIR}/state.yaml"
  echo '```'
  echo ""
  echo "---"
  echo ""
  echo "## Part 3: 学习画像与间隔复习队列（feedback.md）"
  echo ""
  cat "${STUDY_DIR}/feedback.md"
  echo ""
  echo "---"
  echo ""
  echo "## Part 4: 网页端 Agent 结课回写说明"
  echo ""
  echo "由于当前会话若无本地文件写入权限，每次学习结束时，请直接输出："
  echo "1. 更新后的完整 \`state.yaml\` 代码块；"
  echo "2. 需要更新/追加到 \`feedback.md\` 的内容；"
  echo "3. 今日复盘日志（Markdown，供我保存到 \`journal/\`）。"
} > "${OUT_FILE}"

echo "✅ 已生成跨 Agent 交接包：${OUT_FILE}"
