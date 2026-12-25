# w183 证据索引

wave = w183
BASE = ba1a8ff（W183 首笔，W182 补登；W182 收尾批 = ac5c811）
代码提交：订正批 7f5a8a5（最后代码提交；主批 9dd2db1 + 订正 1 文件）
主题：外审 W182 P2/P3 全量收口（端点删除原子性、deleting 生命周期、活跃 id 自愈、状态行优先级、判据缺口 n1–n4、assertNotNull(Int) 残留）

| 纸 | 内容 | 终值 |
|---|---|---|
| g1_guard_w183.txt | arch-guard 29 条 | PASS ok=28 vacuous=1 violation=0 fault=0；G10 48941/49999（余 1058；feature-chat 3520/3520、feature-settings 3496/3500、core-chat-state 1499/1500、core-data 4085/4500） |
| g2_mutations_w183.txt | 变异 15 组 | 15/15 必红 + sha256 全部还原一致（m-w183-1..15；含 n1–n4 守卫/顺序/吞噬钉与删除原子性行为测） |
| g3_fulltest_w183.txt | fulltest 21 模块 | 1529/0/0/0（+8 @Test = 1521→1529，与 EXPECTED_TESTS 对账） |
| g4_apk_w183.txt | debug 包构建与装机回读 | 70,591,132 B；sha256 71b6d6cd… 双端一致 |
| g5_device_w183.txt | 真机实测 | 冷启 WaitTime ≈3020ms×4（ROM 只回 WaitTime，口径差异如实登记）；**带密钥临时端点两条删除主链真删实走**（列表页 + 编辑页；密钥文件从存在到消失，闭合 W182 P3-2 射程）；777*13→10101；新对话→88*3→264；journal 94/94 配平；FATAL=0/ANR=0；打字 gfxinfo 92 帧 p90 31ms |
| aux_gates_w183.txt | 轻量门禁终值 | w46 scanned=1402 / w55 OK / 台账符号 refs=77/126 / scripts 205 / lint 59w2h / verify 终值见收尾批更新行 |
| ci_runs_w183.txt | CI run 四字段 | 首笔 + 主批（含如实红 run 一条：主批 Build 51810943564 测试编译缺陷）+ 订正批实查登记；证据批/收尾批 tip run 由下一波首笔补登 |

修复面：F1 端点删除原子性（EndpointSecretStore.readCiphertext/restoreCiphertext + EndpointOps.delete
备份→删密钥→清单写失败回写→SECRET_RESTORE_FAILED + 活跃端点 first() 读纳入 best-effort try +
deleteErrorRes 三分类文案 + 枚举新增 SECRET_RESTORE_FAILED + SettingsContractTest 契约清单同步）；
F2 deleting 生命周期（finally 统一收口 + refresh 在途早退 + load 悬空活跃 id 自愈）；
F3 状态行切换态优先（ChatScreen + ChatUiState KDoc）；F4 判据收紧（n1 顺序钉 / n2 吞噬钉 /
n3/n4 守卫形态钉 / assertNotNull(Int) 残留 2 处 / branch+returnToParent 全局切换在途早退 /
SandboxFiles 取消键 acted / toggleMcp 读失败走 generic）。
判据 +8 @Test；变异 15/15 必红。

本波无版本批无 Release（不打 tag、不跑 release.yml、versionCode 15 / 1.0.14 冻结）。
契约㉒：W182 收尾批 tip ac5c811 双 run（Build 51804587431 / Secret 51804587450）已在 W183 首笔
ba1a8ff 补登进 evidence/raw/w182/ci_runs_w182.txt 并重算 w182 MANIFEST（8 行 rc=0）；
本波 tip run 由 W184 首笔补登。
