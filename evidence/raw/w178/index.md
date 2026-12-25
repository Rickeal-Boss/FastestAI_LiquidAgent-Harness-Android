# w178 证据索引

wave = w178
BASE = 48ca409（W177 收尾订正）
主题：日志环形缓冲驱逐热路径性能修复（dropOneFor → removeAt 等价替换）+ 顺序保真判据 + 真机流畅度实测

| 纸 | 内容 | 终值 |
|---|---|---|
| g1_guard_w178.txt | arch-guard 29 条 | PASS ok=28 vacuous=1 violation=0 fault=0；G10 48790/49999 |
| g2_mutations_w178.txt | 变异 2 组 | 2/2 必红 + sha256 还原一致 |
| g3_fulltest_w178.txt | fulltest 21 模块 | 1501/0/0/0（+1 判据） |
| g4_apk_w178.txt | debug 包构建与装机回读 | 71,025,872 B；sha256 ec8b4a03… 双端一致 |
| g5_device_w178.txt | 真机实测 | 冷启 3017ms；777*13→10101；滚动 p90=17ms/janky 6.23%；打字 p90=23ms；journal 85/85；FATAL=0/ANR=0 |
| aux_gates_w178.txt | 轻量门禁终值 | verify rc=0 / w46 scanned=1351 / w55 OK / 台账符号 refs=75/126 / scripts 203 / lint 59w2h |
| ci_runs_w178.txt | CI run 四字段 | （证据批后回填） |

修复面：`AgentLogStore.dropOneFor` 满缓冲驱逐 O(3n) 全量重建 → `ArrayDeque.removeAt(victim)`
（单次移动、零分配、语义逐位等价）；判据 `AgentLogStoreTest.infoEvictionPreservesRelativeOrder`（+1）。
审查面：30 个核心文件全读，核心链路无新增缺陷；主动不动候选逐条理由见 handoff §3。

本波无版本批无 Release（不打 tag、不跑 release.yml、versionCode 15 / 1.0.14 冻结）。
契约㉒：W177 tip 双 run 已在本波首笔补登（见 w177/ci_runs_w177.txt 收尾订正段）；本波 tip run 由 W179 首笔补登。
