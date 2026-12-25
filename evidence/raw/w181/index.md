# w181 证据索引

wave = w181
BASE = 3f3f3d0（W180 收尾补登后的 tip；W180 收尾批 = e23d268）
代码提交：主批 918081a（最后代码提交）
主题：端点删除失败兜底（捕获+上屏+成功才退栈）+ 列表/编辑删除二次确认（共享 GlassConfirmDialog）+ Extras 写失败 error 契约 + 沙箱预览 resolve 入 IO

| 纸 | 内容 | 终值 |
|---|---|---|
| g1_guard_w181.txt | arch-guard 29 条 | PASS ok=28 vacuous=1 violation=0 fault=0；G10 48837/49999（+46 = GlassConfirmDialog.kt +49 / feature-tools +1 / feature-settings 净 −4；feature-settings 3490/3500） |
| g2_mutations_w181.txt | 变异 9 组 | 9/9 必红 + sha256 全部还原一致（m-w181-1..9） |
| g3_fulltest_w181.txt | fulltest 21 模块 | 1513/0/0/0（+7 @Test = 1506→1513，与 EXPECTED_TESTS 对账） |
| g4_apk_w181.txt | debug 包构建与装机回读 | 71,773,536 B；sha256 40c23db7… 双端一致 |
| g5_device_w181.txt | 真机实测 | 冷启 COLD 1330ms；777*13→10101；新对话→88*3→264；端点删除确认弹窗（列表+编辑）观测并可取消；journal 90/90 配平；FATAL=0/ANR=0；打字 gfxinfo 2 样本如实记录 |
| aux_gates_w181.txt | 轻量门禁终值 | w46 scanned=1380 / w55 OK / 台账符号 refs=75/126 / scripts 205 / lint 59w2h / verify 终值见本文件更新行 |
| ci_runs_w181.txt | CI run 四字段 | 首笔 + 主批 + 证据批实查登记（证据批 Build 51789468499 / Secret 51789468569 双绿）；收尾批 tip run 由 W182 首笔补登 |

修复面：F1 端点删除异常兜底（`SettingsViewModel.delete` 捕获 EndpointSaveException/IOException →
`deleteError` 上屏；成功才执行 onDone；编辑页经完成回调退栈，列表页显示删除失败文案）；
F2 列表页与编辑页删除二次确认（共享 `core-design/GlassConfirmDialog`：Danger 确认键 + acted 守卫 +
先 dismiss 再 onConfirm；GlassTintCallSitesTest 钉 Danger 计数）；
F3 `ExtrasViewModel` 写失败契约（deleteMcp/toggleMcp/deleteMemory/updateMemory 改 suspendResultOf，
失败写 `error` 且不误下线工具；MemoryScreen 渲染 error）；
F4 `SandboxFilesViewModel.onPreview` 的 resolve(canonicalFile) 移入 `ioOrNull` IO 段。
判据 +7 @Test；变异 9/9 必红。

本波无版本批无 Release（不打 tag、不跑 release.yml、versionCode 15 / 1.0.14 冻结）。
契约㉒：W180 收尾批 tip e23d268 双 run（Build 51779946675 / Secret 51779946625）已在 W181 首笔
3f3f3d0 补登进 evidence/raw/w180/ci_runs_w180.txt 并重算 w180 MANIFEST（8 行 rc=0）；本波 tip run 由 W182 首笔补登。
