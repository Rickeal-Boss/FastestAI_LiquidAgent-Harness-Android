# W174 证据包

- wave = w174
- head = ed582e6c0eda165566f8b6e279fb7c8fc489ba598d56eb78e8f359d7a11946ec（发布准备批 / tag 锚点；代码终态 3e8fb69 = 主批 d02d84a + 精简批；BASE = e75cd70）
- at = 2026-12-24T10:38:38Z
- dirty = 0（干净树取证；debug 包 e0ce0f3f… 由代码提交构建并装机回读一致）

| 文件 | 内容 |
|---|---|
| g1_guard_w174.txt | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；全仓 48654/49999 |
| g2_mutations_w174.txt | 非等价变异 32/32 必红 + sha256 还原（另如实记录 1 条等价死条件探针并据此精简） |
| g3_fulltest_w174.txt | fulltest 1474/0/0/0（21 模块出 XML，判据 +16） |
| g4_apk_w174.txt | debug APK 70533444 B sha256 e0ce0f3f…（构建与装机回读一致） |
| g5_device_w174.txt | 抽屉停顿/快扫双控、弹窗与 IME、坞返回、模糊开关 A/B、工具与即时发送、打字/流式帧率、单次日志与 75 对 journal、FATAL=0 |
| aux_gates_w174.txt | verify / w46 三路 / w46 符号门 / scripts 203 / w55 / lint / G10 终值 |
| ci_runs_w174.txt | 契约㉒ W173 tip 双 run + 本波 main 推送 Build/Secret 双绿 + tag Release 绿 run |
| release_v1.0.14.txt | 正式版 v1.0.14 CI Release 元数据、资产 sha256 回读、v3 签名与包名版本核验 |
| index.md | 本索引 |
| MANIFEST_w174.txt | 逐件 sha256/字节清单（gen-manifest + verify-manifests） |

正式版 v1.0.14（versionCode 15）已由 CI release.yml tag 轨签名发布：Release run 51568807136 success，APK 3,913,618 B sha256 26ff8a15…（v3 Verifies）。

final_evidence_tree = 见本波收尾批（最终 tip 不硬写自指 sha）
