# FastestAI · LiquidHarness for Android

> 一个跑在 Android 上的 **API-first Agent Harness**。模型在云端，能力在本地：
> 工具循环、审批闸门、Skill、MCP、上下文压缩、运行账本全部在设备侧完成。

- **包名**：`com.rickeal.liquidharness`（debug 变体带 `.debug` 后缀，与旧包同机共存）
- **平台**：Android 12+（minSdk 31），targetSdk 36，Kotlin + Jetpack Compose
- **模型**：任意 OpenAI 兼容端点（OpenAI / DeepSeek / Ollama / vLLM / SiliconFlow / 自建等）；
  Anthropic / Gemini 原生协议在 `ProviderAdapter` 中预留了扩展位，目前仅实现 OpenAI 兼容族
- **不含**：本地推理引擎、模型权重、模型下载器。本仓不跑模型，只驱动模型
- **现状**：v1.0.14（W191；后续自审修复波不发版），27 个 Gradle 模块，1769 条 JVM 单测，29 条架构守卫，三套 GitHub Actions 流水线

## 为什么另起一个仓

上一代 LiquidAgent 是端侧优先（LiteRT-LM，数据不出设备），它把「模型在哪跑」和「harness 怎么组织一次任务」
绑在了一起。结果是引擎版本锁牵制整个仓的升级节奏、1–4B 模型的指令遵循能力成为能力天花板、
内核里长出大量「无网络、低延迟、单会话」的隐含假设。

本仓把这两件事拆开：**harness 是主体，模型是可插拔后端**。端侧积累的判据（断路器、审批、压缩、账本）
只保留在 API 路径下**仍然可触发**的部分，其余删除 —— 空转的判据比没有判据更危险。

## 现在能做什么

- **多端点管理**：端点列表 / 编辑 / 连通性探测；API Key 用 Android Keystore 信封 + AES-256-GCM 加密落盘，
  清单 JSON 里永远没有明文；保存时做 URL 安全校验（SSRF 防护，明文稿放行仅限本机模拟器回环）
- **流式对话**：SSE 字节级分帧、增量/累积双协议、思考过程块、usage 与上下文占用可见、
  截断终帧识别、首字节看门狗与可取消退避重试
- **工具循环**：内置工具（`calculator` / `datetime` / `file_read` / `file_write` / `file_list` / `clipboard`）、
  计划工具（`plan_set` / `plan_update`）、记忆工具、技能工具；参数级审批 + 会话级授权缓存 +
  运行账本（`run-journal.jsonl`）与重启恢复
- **会话模式**：Ask（只读）/ Plan（只读 + 计划工具）/ Agent（全部工具），按模式裁剪工具面
- **Skill 系统**：`SKILL.md` 解析、三级渐进披露、`@` / `/` 引用面板、用户技能导入与校验
- **MCP Client**：Streamable HTTP、双 era 握手、`tools/list` / `tools/call`、命名空间桥接
- **上下文压缩**：手动压缩（可撤销）/ 自动压缩 / 分层结构化摘要 / 上下文预算三把尺
- **会话管理**：会话身份落盘 + 崩溃恢复卡（仅补标记，正文不落盘）、分支 / 回到父对话、JSONL / Markdown 会话导入、诊断日志导出与系统分享
- **多模态输入**：图片（需端点声明支持视觉，32MB 源图上限 + 重编码到 1.5MB）与文本 / Markdown 附件
- **液态玻璃设计系统**：效果合成缓存、打字层隔离、帧耗时优化、三档玻璃材质预设、自定义壁纸（EXIF 方向感知）
- **沙箱与工具页**：会话沙箱文件浏览 / 分享（FileProvider 登记 `sandboxes/` / `workspace/` / `diagnostics/` 三棵子树，生产只从 workspace 层取文件分享）

## 架构

27 个模块，单向依赖，行数闸门 + 模块边界守卫机械校验：

| 层 | 模块 |
|---|---|
| 契约 | `core-model` |
| 传输 / 引擎 | `core-net`（OkHttp、SSE 分帧、SSRF 校验）、`core-engine`（OpenAI 兼容适配器、重试、取消） |
| 内核 | `core-kernel`、`core-log`、`core-context`、`core-agent`（工具契约 / 审批 / prompt）、`core-agent-loop`（TurnLoop / 生成轮 / 上下文预算 / 门面）、`core-agent-run`（run 载体 / 工具执行管线） |
| 能力 | `core-skills`、`core-mcp` |
| 持久化 | `core-data`（AppContainer 手写 DI、端点 / 密钥 / 会话 / 日志 / 运行账本） |
| 设计系统 | `core-design`（Glass 组件 + 轻量 Markdown 文本渲染）、`core-design-liquid`（渲染内核）、`core-design-interactive`（交互动效）、`core-overlay` |
| 会话状态 | `core-chat`（UI 状态 + 事件归约）、`core-chat-history`、`core-chat-state`（ViewModel / 会话操作） |
| 界面 | `feature-chat`、`feature-settings`、`core-settings-extras`（MCP / 记忆附加域）、`core-diagnostics`（诊断域）、`feature-tools`、`feature-skills`、`app-ui`（壳 UI 层：导航 / 脚手架 / 路由 / 转场）、`app`（壳 / DI 装配） |

依赖规则：DI 只走 `AppContainer`；禁止 KSP / Room / Retrofit / Coil / JitPack / 注解处理器；
`core-agent` 不依赖网络或持久化；`core-design` 零业务依赖；`core-model` 零 Android 依赖。
完整拓扑与行数预算见 [`docs/01-architecture.md`](docs/01-architecture.md)。

## 下载

正式签名版 APK / AAB / mapping 见 [Releases](https://github.com/Rickeal-Boss/FastestAI_LiquidAgent-Harness-Android/releases)。
仓库 Git 对象格式为 **SHA-256**（全新独立历史，无旧仓历史迁移数据）。

```bash
git clone https://github.com/Rickeal-Boss/FastestAI_LiquidAgent-Harness-Android.git
```

## 构建与验证

本地入口会按需注入 JDK 21 / Android SDK / Gradle 缓存（不写系统环境变量、不落 `local.properties`）：

```bash
./scripts/localbuild.sh                        # :app:assembleDebug
./scripts/localbuild.sh test                   # 全量 JVM 单测
./scripts/localbuild.sh :app:lintDebug         # lint
./scripts/fulltest.sh                          # 单测 + 解析 TEST-*.xml 汇总（tests/failures/errors/skipped）
bash scripts/arch-guard.sh                     # 29 条架构 / 边界 / 行数 / 隐私守卫
bash scripts/w55-probe-form-sync.sh            # 生产写点形态自检
bash scripts/w46-local-secret-gate.sh          # 本地路径 / 设备标识 / 凭据自扫
python3 scripts/verify-manifests.py            # 证据清单逐件复算
python3 -m unittest discover -s scripts/tests -p 'test_*.py'   # 判据脚本自身单测
```

CI 见 `.github/workflows/`：

| 工作流 | 触发 | 内容 |
|---|---|---|
| `build.yml` | push main / PR / dispatch | 五 job：Assemble Debug（JDK 21）· Unit tests（`EXPECTED_TESTS` 精确对账 + 证据清单复算 + 脚本单测）· Arch guard（29 守卫 + 变异自证）· Lint 基线门禁 · Secret scan |
| `secret-scan.yml` | push / PR / dispatch | gitleaks + trufflehog（filesystem）+ 本地路径 / 设备标识三路扫描 |
| `release.yml` | tag `v*` / dispatch | R8 + 签名 APK / AAB / mapping 并创建 GitHub Release；tag 缺签名密钥硬失败，分支 dispatch 降级 debug 并显式 notice |

## 文档

| 文件 | 内容 |
|---|---|
| [`docs/00-brief.md`](docs/00-brief.md) | 定位、非目标、与上一代的关系、裁决清单 |
| [`docs/01-architecture.md`](docs/01-architecture.md) | 模块图、依赖拓扑、行数预算、关键接口、数据流 |
| [`docs/02-roadmap.md`](docs/02-roadmap.md) | W1–W8 原规划（时点快照，现行状态见台账与各波 handoff） |
| [`docs/03-contracts.md`](docs/03-contracts.md) | 核心数据契约与迁移触发矩阵 |
| [`docs/04-risk-register.md`](docs/04-risk-register.md) | 风险登记与缓解动作 |
| [`docs/05-port-manifest.md`](docs/05-port-manifest.md) | 旧仓逐文件搬迁清单（照搬 / 改造 / 拆分 / 丢弃） |
| [`docs/06-deferred-ledger.md`](docs/06-deferred-ledger.md) | 挂账台账（逐波登记与收口状态） |
| `docs/handoff-*.md` | 逐波交接（每波的修复面、判据、真机证据、CI 实况） |
| `evidence/raw/w*/` | 逐波原始证据（闸门 / 单测 / 真机 / CI 登记，含 MANIFEST） |
| [`AGENTS.md`](AGENTS.md) | 给 agent 的作业契约（构建、边界、纪律） |

> W161 起仓库工作树只保留现行波次的 handoff 与证据；更早的 94 个历史证据包（含其中 341 张图片，所有入仓图片已清零）、
> 150 份历史 handoff、134 份 docs/analysis 验收件与 2 份旧 output 验收件已从工作树移除（未重写历史，仍可从 git 历史查阅）。

## 安全与隐私

- API Key 不落明文：Keystore 派生密钥 + AES-GCM 密文落盘；不随云备份 / 换机迁移（`allowBackup=false` + 数据提取规则）
- 明文 HTTP 显式关闭，仅白名单 `10.0.2.2` / `127.0.0.1` / `localhost`（模拟器 / 本机 Ollama）
- 日志出口先脱敏再落盘 / 判 400；FileProvider 登记 `sandboxes/` / `workspace/` / `diagnostics/` 三棵子树（生产只从 workspace 层取文件分享）
- 仓库 CI 三路密钥扫描（gitleaks / trufflehog / 本仓 3b-ext 路径与设备标识扫描）

## 许可

Apache-2.0。见 [`LICENSE`](LICENSE) / [`NOTICE`](NOTICE)。
