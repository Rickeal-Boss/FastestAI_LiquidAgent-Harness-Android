# W177 证据索引（2026-12-25）

wave = w177
BASE = `739f8a5`（W176 追加批）
主批 = `df232d0`（12 文件 +260/−36）
定性 = 自主审查修复波（Failed message 上屏脱敏 / 附件超限可见错误 / 压缩计算移出主线程）
发布 = 无（无版本批、无 tag、无 release.yml 运行）

| 件 | 内容 |
|---|---|
| g1_guard_w177.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；G10 全仓 48785/49999 |
| g2_mutations_w177.txt | 变异 4/4 必红（sha256 还原一致） |
| g3_fulltest_w177.txt | fulltest 1500/0/0/0（21 模块，EXPECTED_TESTS=1500 对账） |
| g4_apk_w177.txt | debug 71,025,872 B sha256 4f13059d… 装机回读一致 |
| g5_device_w177.txt | 冷启 3023ms / 主链 10101 / 失败轨迹卡回归 / journal 84/84 / FATAL=0 |
| aux_gates_w177.txt | verify / w46=1338 / w55 / scripts 203 / lint 59w2h / G10 明细 |
| ci_runs_w177.txt | 契约㉒ 补登 W176 tip + 主批双 run |
| MANIFEST_w177.txt | gen-manifest 177 生成，verify-manifests 复核 |

判据：1495→1500（+5）。变异 id 前缀 m-w177-*。
