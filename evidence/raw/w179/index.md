# w179 证据索引

wave = w179
BASE = 30210e4（W178 追加）
代码提交：主批 4ba506e + 修正批 cc6a905（最后代码提交）
主题：secret scanning 告警根治（测试夹具去明文密钥形态）+ 防回归判据（含判据自身缺陷的变异修复）

| 纸 | 内容 | 终值 |
|---|---|---|
| g1_guard_w179.txt | arch-guard 29 条 | PASS ok=28 vacuous=1 violation=0 fault=0；G10 48790/49999（持平，零生产代码） |
| g2_mutations_w179.txt | 变异 1 组（含首跑抓缺陷） | 1/1 必红 + sha256 还原一致；首跑 GREEN-BAD 如实登记（扫描面缩水 → parents[2] 修复） |
| g3_fulltest_w179.txt | fulltest 21 模块 | 1501/0/0/0（零 @Test 增删，持平） |
| g4_apk_w179.txt | debug 包构建与装机回读 | 71,025,872 B；sha256 ec8b4a03… 双端一致，且与 W178 产物逐字节一致 |
| g5_device_w179.txt | 真机实测 | 冷启 COLD 1325ms；777*13→10101（94.2% cached）；journal 86/86；FATAL=0/ANR=0；流畅度沿用 W178（APK 同字节） |
| aux_gates_w179.txt | 轻量门禁终值 | w46 scanned=1356 / w55 OK / 台账符号 refs=75/126 / scripts 205 / lint 59w2h / verify 终值见收尾批更新行 |
| ci_runs_w179.txt | CI run 四字段 | 主批/修正批双绿；证据批 run 由收尾批补登；本波 tip run 由 W180 首笔补登 |

修复面：五处密钥夹具改拼接构造（SecretRedactorTest ×3、EventReducerTest ×3、
ToolResultCommitTest ×1、test_register_late_anchor.py ×1——运行期逐位等价，既有判据全绿为正控）；
新增 `scripts/tests/test_scannable_secret_fixtures.py` 2 条（正控 + 全仓 .kt 与 scripts/*.py 扫描）。
变异首跑抓出判据扫描面缩水（REPO parents[1]→scripts/），修正批 parents[2] 修复后 1/1 必红。

根因与告警：GitHub secret scanning 告警（Google API Key，publicly leaked）= W177 主批
EventReducerTest 整串 AIza 形态夹具被伙伴模式命中；全历史取证仅此一处、无真实凭据；
告警由主理人手动关闭，本波目标是未来不再触发（判据钉住 + 夹具全量改造）。

本波无版本批无 Release（不打 tag、不跑 release.yml、versionCode 15 / 1.0.14 冻结）。
契约㉒：W178 tip 双 run 已在本波主批补登（见 w178/ci_runs_w178.txt 补登段）；本波 tip run 由 W180 首笔补登。
