# FastestAI · LiquidHarness for Android

> 一个跑在 Android 上的 **API-first Agent Harness**。模型在云端，能力在本地：
> 工具循环、审批闸门、Skill、MCP、上下文压缩、运行账本全部在设备侧完成。

- **包名**：`com.rickeal.liquidharness`
- **平台**：Android 12+（minSdk 31），Kotlin + Jetpack Compose
- **模型**：任意 OpenAI 兼容端点（OpenAI / DeepSeek / Ollama / vLLM / SiliconFlow / 自建），
  规划中支持 Anthropic 与 Gemini 原生协议
- **不含**：本地推理引擎、模型权重、模型下载器。本仓不跑模型，只驱动模型。

## 为什么另起一个仓

上一代 [LiquidAgent](https://github.com/Rickeal-Boss) 是端侧优先（LiteRT-LM，数据不出设备），
它把「模型在哪跑」和「harness 怎么组织一次任务」这两件事绑在了一起。结果是：

- 引擎版本锁（litertlm 0.17.1）牵制了整个仓的升级节奏；
- 1–4B 模型的指令遵循与工具调用能力成为能力天花板，调优解决不了；
- 为了适配端侧，内核里长出了大量「无网络、低延迟、单会话」的隐含假设。

本仓把这两件事拆开：**harness 是主体，模型是可插拔后端**。端侧积累的判据（断路器、审批、
压缩、账本）只保留在 API 路径下**仍然可触发**的部分，其余删除 —— 空转的判据比没有判据更危险。

## 现在能做什么（W152 / v1.0.0）

- [x] 配置多个 API 端点（OpenAI 兼容），密钥 AES-256-GCM 加密落盘（Keystore 信封）
- [x] 流式对话（SSE），增量/累积双协议、usage 与上下文占用可见
- [x] 工具循环（内置工具 + 参数级审批 + 会话级授权缓存 + 运行账本）
- [x] Skill 加载（`SKILL.md` + `@`/`/` 引用面板 + 三级渐进披露）
- [x] MCP Client（Streamable HTTP）
- [x] 上下文压缩（手动压缩 / 自动压缩 / 分层结构化摘要 / 预算三把尺）
- [x] 会话管理（分支 / 回到父对话 / 导入导出 / 诊断导出）
- [x] 液态玻璃设计系统（效果合成缓存 / 打字路径隔离 / 帧耗时优化）

> 现役状态以 `docs/06-deferred-ledger.md` 与 `docs/handoff-*.md` 为准；`docs/02-roadmap.md` 的 W1–W8 表止于原规划，仅作历史参照。

## 下载

正式版 APK / AAB 见 [Releases](https://github.com/Rickeal-Boss/FastestAI_LiquidAgent-Harness-Android/releases)。
仓库 Git 对象格式为 **SHA-256**（全新独立历史，无历史迁移数据）。

```bash
git clone https://github.com/Rickeal-Boss/FastestAI_LiquidAgent-Harness-Android.git
```

## 构建

```bash
./scripts/localbuild.sh                 # :app:assembleDebug
./scripts/localbuild.sh test            # 全量 JVM 单测
./scripts/fulltest.sh                   # 单测 + 汇总 tests/failures/errors/skipped
```

CI 见 `.github/workflows/`：`build.yml` 零密钥可跑；`release.yml` 走 tag + 签名。

## 文档

| 文件 | 内容 |
|---|---|
| `docs/00-brief.md` | 定位、非目标、与上一代的关系、裁决清单 |
| `docs/01-architecture.md` | 模块图、依赖拓扑、关键接口、数据流 |
| `docs/02-roadmap.md` | W1–W8 原规划与验收判据（时点快照，现行状态见台账） |
| `docs/03-contracts.md` | 核心数据契约 |
| `docs/04-risk-register.md` | 风险登记与缓解 |
| `AGENTS.md` | **给 agent 的作业契约**（构建、边界、纪律） |

## 许可

Apache-2.0。见 `LICENSE` / `NOTICE`。
