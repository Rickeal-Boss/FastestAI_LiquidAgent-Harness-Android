# w182 证据索引

wave = w182
BASE = 932b29d（W182 首笔，W181 补登；W181 收尾批 = 831d235）
代码提交：主批 d64287b（最后代码提交）
主题：外审 W180-W181 P3 全量收口（切换窗口可见反馈/重入/成功代次门、端点删除真值链、Extras 错误码本地化、判据假绿修复）

| 纸 | 内容 | 终值 |
|---|---|---|
| g1_guard_w182.txt | arch-guard 29 条 | PASS ok=28 vacuous=1 violation=0 fault=0；G10 48867/49999（余 1132；feature-chat 3518/3520、feature-settings 3498/3500、core-chat-state 1495/1500） |
| g2_mutations_w182.txt | 变异 17 组 | 17/17 必红 + sha256 全部还原一致（m-w182-1..17） |
| g3_fulltest_w182.txt | fulltest 21 模块 | 1521/0/0/0（+8 @Test = 1513→1521，与 EXPECTED_TESTS 对账） |
| g4_apk_w182.txt | debug 包构建与装机回读 | 71,240,028 B；sha256 83522400… 双端一致 |
| g5_device_w182.txt | 真机实测 | 冷启 COLD 1323/1328ms；端点删除两条主链真删（列表+编辑，临时端点 w182a/w182b）+ 磁盘回读；777*13→10101；新对话→88*3→264；journal 92/92 配平；FATAL=0/ANR=0；打字 gfxinfo 100 帧 p90 27.4ms |
| aux_gates_w182.txt | 轻量门禁终值 | w46 scanned=1390 / w55 OK / 台账符号 refs=77/126 / scripts 205 / lint 59w2h / verify 终值见收尾批更新行 |
| ci_runs_w182.txt | CI run 四字段 | 首笔 + 主批实查登记；证据批/收尾批 tip run 由下一波首笔补登 |

修复面：F1 切换在途可见态（ChatUiState.identitySwitching + ChatStatus.SWITCHING_IDENTITY + 发送键禁用/状态行）+
`newConversation` 重入早退与成功块代次门；F2 端点删除真值链（EndpointSecretStore 非法 id no-op / EndpointOps 先删密钥 +
remove=false 必抛 + 活跃端点 best-effort；SettingsViewModel deleting 互斥 + remaining 先上屏 + 刷新失败不改写删除结论 +
refresh/保存成功清 deleteError；EndpointListScreen 错误条移出 LazyColumn；EndpointDeleteConfirm 不提前清 pendingDelete；
GlassConfirmDialog 取消键 acted + remember(title,message) 键化；Memory/Mcp 内联弹窗取消 acted）；
F3 Extras 错误码本地化映射（extrasErrorRes + 3 字符串 + toggleMcp 读失败写 error）；
F4 判据假绿修复（assertNotNull(Int)→assertTrue(>=0)、块内调用全量断言、acted=true/onDone 次数/错误赋值顺序/超时 return 硬钉）。
判据 +8 @Test；变异 17/17 必红。

本波无版本批无 Release（不打 tag、不跑 release.yml、versionCode 15 / 1.0.14 冻结）。
契约㉒：W181 收尾批 tip 831d235 双 run（Build 51789977801 / Secret 51789977840）已在 W182 首笔 932b29d
补登进 evidence/raw/w181/ci_runs_w181.txt 并重算 w181 MANIFEST（8 行 rc=0）；本波 tip run 由 W183 首笔补登。
