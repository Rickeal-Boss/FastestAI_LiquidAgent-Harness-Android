# w152 证据索引（SHA-256 新仓 · W152 开荒首波）

wave = w152
repo = FastestAI_LiquidAgent-Harness-Android（SHA-256）
base = da00c266a9216d9ca8f36cc08d09ef3fcec19731ef6b2005c52e6a24fde2d5f0
code_tree = c3db73c360cf598e32a47b18454558a8aaf18be31e14e5bafb92c52f7518cef9
final_evidence_tree = c3db73c360cf598e32a47b18454558a8aaf18be31e14e5bafb92c52f7518cef9
prev_final_evidence_tree = da00c266a9216d9ca8f36cc08d09ef3fcec19731ef6b2005c52e6a24fde2d5f0

## 纸清单

| 纸 | 内容 | 结果 |
|---|---|---|
| g1_guard.txt | arch-guard 全量实跑（29 守卫 + 变异自证壳） | PASS ok=28 vacuous=1 violation=0 fault=0；48058/49999（余 1941） |
| g3_fulltest.txt | fulltest 全量 JVM 测试 | 1401/0/0/0 |
| g4_apk.txt | debug APK 产物 | 69533498 B；sha256 2c01ddfd…；装机回读同值 |
| g5_device.txt | 真机行使（F1 草稿重置 / 发送清空 / 回复渲染 / 打字帧耗时） | 闭环通过；p90 25ms |
| ci_runs_w152.txt | 新仓 CI run 登记（Build / Secret scan） | 主批双绿 |
| release_v1.0.0.txt | 正式版 v1.0.0 发布记录（资产摘要 / 签名 / 真机冒烟） | Release run success |
| MANIFEST_w152.txt | 本波证据清单 | 见文件 |

## 说明

- 新仓对象格式 SHA-256（64 位对象哈希）；旧仓 40 位 SHA-1 交付锚与跨仓 run 登记链不适用，已随开荒从 CI 简化移除（保留 MANIFEST 复算 + scripts 单测 + 全量单测 + arch-guard + lint + 密钥扫描）。
- 主批代码树已回填：`code_tree` = `c3db73c3…`（本仓主批提交；证据批为文档/证据提交）。
- **W153 受控回改（外审 P3-2）**：本波 `g1_guard.txt` / `g3_fulltest.txt` 原纸由旧仓 40 位 SHA-1 工作树生成（`head = 6ca10a37…`，与 `code_tree` 不一致）；W153 在新仓 `c3db73c` 全新 clone（`.git` 直连、SHA-256 HEAD）重跑并替换：`head = c3db73c…`，判定与计数逐项不变（`PASS ok=28 vacuous=1` / `1401/0/0/0`）。原件见本仓 `1e3d152` 提交历史；`MANIFEST_w152.txt` 同步重生成。
