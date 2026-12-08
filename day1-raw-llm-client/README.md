# Day 1 实战：纯 Java 无框架直连 LLM（DeepSeek / 本地 Ollama）

## 方式一：使用本地 Ollama 运行（免费离线）

```bash
# 1. 安装并启动 Ollama（首次需要）
brew install ollama
ollama serve

# 2. 新终端拉取支持中文与工具调用的模型（16GB Mac 推荐）
ollama pull qwen2.5:7b

# 3. 进入项目运行（默认就是连本地 Ollama + qwen2.5:7b）
cd /Users/neoma/antigravity/day1-raw-llm-client
mvn compile exec:java
```

## 方式二：使用 DeepSeek 云端 API 运行

```bash
cd /Users/neoma/antigravity/day1-raw-llm-client
export LLM_BASE_URL="https://api.deepseek.com/v1"
export LLM_API_KEY="你的_DEEPSEEK_API_KEY"
export LLM_MODEL="deepseek-chat"
mvn compile exec:java
```

> 也可以直接在 **IntelliJ IDEA** 中打开 `day1-raw-llm-client` 目录，在 Run Configuration 里填入上述环境变量并运行 `RawLlmClient.main()`。
