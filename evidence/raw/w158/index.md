wave = w158
base = 56577f07d12303aee6374fb55c5ffe70a7022afa850e8869371138cfb47a490a
code_tree = 56577f07d12303aee6374fb55c5ffe70a7022afa850e8869371138cfb47a490a（本波无代码改动）
final_evidence_tree = ea85fd2d75da0358909b6614f8a24e9e41cdf8bfb7e0facdeaf1d5e078385554（测量批；本波 tip run 由下一波首笔补登记）
prev_final_evidence_tree = 56577f07d12303aee6374fb55c5ffe70a7022afa850e8869371138cfb47a490a

## W158 — 全链深读零缺陷 + 冷启动基线首测

本波为「审查 + 基线」波：40 文件深读 + 安全配置复核 + 模式扫描全部干净（零修复面，
不伪造改动）；真机首次建立冷启动基线。单测量批提交，无 tag / 无 Release（v1.0.5 仍最新）。

| 文件 | 内容 | 备注 |
|---|---|---|
| g5_device.txt | 冷启动 Displayed 中位 ≈1.0s（5 取样）/ 打字 p90 30ms / calculator 27ms / FATAL=0 | 见文件；序列号已脱敏 |
| ci_runs_w158.txt | W157 tip run 补登记 + 本测量批 run | 见文件（批后回填本批 run 号） |

## 审查面清单（零缺陷）

core-agent-loop 16 文件全读（RunState / GenerationRound / ContextBudget / TurnLoop /
ToolCallExecutor / ToolApprovalFlow / ToolResultCommit / TurnContext / PreStepBudget /
RunTermination / RoundHeadGate / EngineBackedSummarizer / CalibrationPolicy /
UsageEstimation / RoundDiagnostics / RoundOutcome）；core-context 压缩两件 +
SessionImportParser；core-engine OpenAiCompatibleAdapter + RemoteLlmEngine 全文；
UI 8 文件（ModelEndpointSheet / SandboxFilesScreen / McpServerListScreen / SettingsScreen /
ChatTopBar / ChatContextMeter / AppScaffold / AppNavHost）；渲染 3 文件（LiquidGlassModifier /
DampedDragAnimation / DrawBackdropModifier）。模式扫描与安全配置复核见台账 W158 段。

## 闸门

无代码改动 ⇒ 沿用 W157 终值（arch-guard PASS 28 ok / fulltest 1416/0/0/0 /
w46 scanned=2645 / verify 100 份 1293 行 rc=0），本波不重复跑。
