# W213 证据索引

wave = w213
head = d305a944e61456510801e88e295cd7008b25d4327e624f633f4928fa88abfb8e（BASE = W212 收尾批 tip；W213 修复批提交 sha 见台账/handoff，批1 落笔后干净树复核）
at = 2026-12-30T16:45Z（统一 UTC）
dirty = 0

| 件 | 内容 |
|---|---|
| g1_guard_w213.txt | arch-guard 全量输出（PASS ok=28 vacuous=1；G10 26 模块 48296/49999） |
| g2_mutations_w213.txt | 变异必红 4/4（m1–m4；注入 → 实跑 → 原字节还原 before=restored 一致） |
| g3_fulltest_w213.txt | fulltest 终值（1719/0/0/0，235 XML 汇总） |
| g4_apk_w213.txt | 终态 APK（72379848 B，sha256 987f8160…；装机三步法 session 1299770969） |
| g5_device_w213.txt | 真机全链（冷启 / 顶栏玻璃化视觉 / 清除链取消+确认 / usage 记账回归 / journal 142:142 / 导航异常登记） |
| aux_gates_w213.txt | w55 / w46 / verify_contract_status / scripts 单测 230 / row-annotations 213 / verify-manifests 指路 |
| ci_runs_w213.txt | 契约㉒补登 W212 终态 tip d305a944 双 run（Build 52736940006 / Secret 52736940074） |
| MANIFEST_w213.txt | 清单（finalize-evidence 生成并复算） |

无 release_vX（不发正式版）。
