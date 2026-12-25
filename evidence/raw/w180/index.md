# w180 证据索引

wave = w180
BASE = 861ef39（W179 收尾批）
代码提交：主批 93089702（最后代码提交）
主题：P2-1 新对话落盘失败恢复代次门 + 切换窗口禁发 + 前门令牌收口 + P3-1 尾*** 脱敏收窄 + P3-2 判据收紧 + P3-3 README + P3-4 附件 chip 代理对

| 纸 | 内容 | 终值 |
|---|---|---|
| g1_guard_w180.txt | arch-guard 29 条 | PASS ok=28 vacuous=1 violation=0 fault=0；G10 48791/49999（+1 = ChatInputBar import；模块 core-chat-state 1497/1500、feature-chat 3517/3520） |
| g2_mutations_w180.txt | 变异 7 组 | 7/7 必红 + sha256 全部还原一致（m-w180-1..7） |
| g3_fulltest_w180.txt | fulltest 21 模块 | 1506/0/0/0（+5 @Test = 1501→1506，与 EXPECTED_TESTS 对账） |
| g4_apk_w180.txt | debug 包构建与装机回读 | 71,773,536 B；sha256 21a2bd39… 双端一致 |
| g5_device_w180.txt | 真机实测 | 冷启 COLD 1378ms；777*13→10101；新对话→88*3→264；journal 88/88 配平；FATAL=0/ANR=0；打字 gfxinfo 2 样本如实记录 |
| aux_gates_w180.txt | 轻量门禁终值 | w46 scanned=1367 / w55 OK / 台账符号 refs=75/126 / scripts 205 / lint 59w2h / verify 终值见收尾批更新行 |
| ci_runs_w180.txt | CI run 四字段 | 主批 Build/Secret 实查登记；证据批 run 由收尾批补登；本波 tip run 由 W181 首笔补登 |

修复面：P2-1 newConversation 失败恢复加 isCurrent 代次门 + send 在切换在途（isSwitching）拒绝 +
BranchReturnOps 前门早退收口 token；P3-1 SecretRedactor 仅放行 sk-ant-*** 幂等锚点；
P3-2 IdentitySwitchJoinTest / McpSyncIoDispatchTest 两处判据收紧；P3-3 README 现状行；
P3-4 ChatInputBar 附件 chip 名走 safeCutChars。判据 +5 @Test；变异 7/7 必红。

本波无版本批无 Release（不打 tag、不跑 release.yml、versionCode 15 / 1.0.14 冻结）。
契约㉒：W179 收尾批 861ef39 双 run（Build 51745376803 / Secret 51745376782）已在本波主批补登进
evidence/raw/w179/ci_runs_w179.txt 并重算 w179 MANIFEST（8 行 rc=0）；本波 tip run 由 W181 首笔补登。
