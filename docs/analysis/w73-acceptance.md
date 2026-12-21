# W73 验收物 — 三份 W72 外审裁决 / MANIFEST 机械复核 / W24-01 协作用例行为级

## 步 1 · 分歧裁决（对应 `docs/w73-dispatch.md` 12 条）

| # | 分歧 | 裁决 | 依据 | 落地 |
|---|---|---|---|---|
| 1 | 报告①/② 共同 P1：MANIFEST_w72 深色 PNG 行失准 | **成立；按 blob 原始字节订正；机制采报告①** | 声明值 = 流内 6 个 CRLF 折 LF 后的不存在字节串（逐字节复现）；报告②的「重存截图」不成立 | `MANIFEST_w72.txt`：PNG 行 → `ad846888…/343243`，口径头双轨，10 行不动，尾留订正记录 |
| 2 | 报告① 自纠：W71 归档注记基于其自身实验污染 | **成立；注记订正，主列不动** | 红态脚本 `main()` 无条件 `img.save()` 重写合成 PNG；两个归档源与 blob 逐字节一致 | `MANIFEST_w71.txt` 尾部注记改写（保留历史误判留痕）；16 件零改动 |
| 3 | 报告② P3：g3_selftest_w72 含 57 NUL | **成立；同状态干净重跑替换** | NUL 全在 offset 323；去 NUL 后 31/31 完整 | 重跑 309s → 31/31、0 NUL、2861 B；清单行 → `de13117e…/2861` |
| 4 | 报告①：MANIFEST 机械守卫 | **采纳为独立收尾工具（M3 冻结净 0，不占 G 编号）** | `check-row-annotations.sh` 先例；修复前真实抓 2 件 | `scripts/verify-manifests.py`；222/222 OK rc=0（15 份）；输出入仓 |
| 5 | 报告③ P1-1：证据头 HEAD/UTC 自检 | **采纳（g2/g3/g4 落地）** | W70 39733 / W71 终值两次同型；此前只有人的纪律 | arch-guard / fulltest 头行；selftest 副本如实标 `<non-git-tree>` |
| 6 | 报告③ 执行侧 5：W24-01 协作用例行为级 | **采纳（W50 裁决条件第二项）** | 旧形态 indexOf+File（W43 判判别力有限） | 单点决策 `lensApplyPlan` + 3 行为用例 + 1 钉子；@Test 3→4 |
| 7 | 报告② P3：luminance 脚本 RED 仍 rc=0 | **w72 件不改（W29）；W73 新脚本恢复 rc 必红** | 恢复 W69 裁 6c；避免改历史证据件 | `luminance_strip_w73.py`：RED ⇒ rc=1（实测 1/0 双向），CLI 量测框 |
| 8 | 报告① P2-1：journal_pair_w72 第一对时点 | **登记，不改 W72 件** | 第 1 对 = W71 窗口历史正控（16:16:04Z）；W29 | 本验收物 + dispatch 裁 8；W73 自有件已带时点标注 |
| 9 | 报告① P2-2：check-row 红态无留档 | **采纳；W73 自然先红后绿** | 段先行、行注记后补 | 首轮 rc=1（2 ID）留档 → 补 2 行注记 → rc=0 |
| 10 | 报告① P2-3/4/6：措辞类 | **W73 新文档用精确表述，W72 件不回改** | 本波代码有改动 ⇒ DET 真实双编；锚即唯一代码提交 | 见 handoff §六/§七；`device_probe_w73` 标注「整理摘要件」 |
| 11 | doze / MCP / 1M | **维持**（⛔vacuous / 理论推演 / 永久不得写通过） | 用户本轮指令 + W70 路径 (b) | 见探针 §7 |
| 12 | 7 条用户字面 | **维持待字面，不代裁** | M1 分层；泛授权非逐条字面 | handoff §八 |

## 步 2 · P1 修复的三方复算（可复核）

| 来源 | 字节 | sha256 前 12 |
|---|---|---|
| W72 原声明 | 343237 | `ea9cecdc…`（= 流内 6 个 CRLF 折 LF 后的假想态） |
| 入仓 blob / 工作树 / 本次独立复算 | **343243** | **`ad846888c963…`** |
| 复算命令 | `git show HEAD:evidence/raw/w72/dev_w72_dark_thinking_masked.png \| sha256sum` | 与工作树 `sha256sum` 一致 |

## 步 3 · 代码与计数

- 代码面只动 W24-01 责任面：`Lens.kt`（+18 行，单点决策 `lensApplyPlan`；`lens()` 消费点在 `obtainRuntimeShader` 之前）、`LensCanvasGuardTest.kt`（-1 文本用例 +3 行为用例 +1 调用点钉子）。
- `EXPECTED_TESTS` **928→929**（同提交对账；受控新增态第 5 次行使，归因行在 build.yml）。
- 全仓 **39752**/42500（g2 实跑）、`core-design` 12583/12600、16 模块；`LINE_CAPS` / `TOTAL_LINE_CAP` / `VACUOUS_BASELINE` 未动。
- 台账 216 行 / **52 CLOSED / 154 OPEN / 10 CARRIED**（本波不动）；段数 47→**48**；零 `W73-` 行；`check-row 73` 首轮 rc=1 → 两行注记 → rc=0。

## 步 4 · 六条必红变异（一个行为一条必红，全部实测）

| 变异 | 改动 | 必红用例 | 实测 |
|---|---|---|---|
| m1 | 删 `lensApplyPlan` 的画布安全条款 | `zeroAndNonFiniteSizesAreRejected`（0f 样本） | rc=1 ✅ |
| m2 | `lensCanvasIsSafe` 边界收紧 `> 0f` → `> 1f` | `finitePositiveSizeIsAccepted`（1f = Size(w,1)） | rc=1 ✅ |
| m3 | 删 `isFinite`（`inf > 0` 仍真） | `zeroAndNonFiniteSizesAreRejected`（+∞ 样本） | rc=1 ✅ |
| m4 | 参数守卫 `>` → `>=`（h=0 被放行） | `nonPositiveRefractionParamsAreRejected` | rc=1 ✅ |
| m5 | 删 `lens()` 的 `lensApplyPlan` 消费行 | `lensConsumesPlanBeforeShaderConstruction`（plan<0） | rc=1 ✅ |
| m6 | 把消费行挪到 shader 构造之后 | 同上（plan>shader） | rc=1 ✅ |

六次还原后 `sha256` 与备份逐字节相同（`RESTORE-OK ×6`）；证据 `evidence/raw/w73/mutation_lens_guard_w73.txt`。

## 步 5 · 四闸门 + DET

| 闸 | 结果 | 证据 |
|---|---|---|
| 0 `3b-ext` 三路 | route1(tracked)=0 / route2(untracked)=0 / route3(ignored)=0 | `evidence/raw/w73/g0_secret_gate.txt` |
| 1 DET | DET-1 删 APK 双编同 hash `b5e4ee24…`（68,525,278 B）；DET-2 设备侧 base.apk 同 hash | `g1_assemble_deterministic.txt` |
| 2 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`（39752；头行 `head = 06ca881… at = 11:46:43Z`） | `g2_arch_guard_w73.txt` |
| 3 selftest | **31/31 PASS**（320s；0 NUL / 0 CRLF） | `g3_selftest_w73.txt` |
| 4 fulltest | **929 / 0 / 0 / 0** | `g4_fulltest_w73.txt` |

## 步 6 · 真机（唤醒三步法，Android 13，有线 adb）

| 格 | 形态 | 判定 | 证据 |
|---|---|---|---|
| D1 | 装机字节一致（DET-2） | ✅ | `device_probe_w73.txt` §1：base.apk sha256 = `b5e4ee24…` |
| D2 | 回声 ping→思考→pong | ✅ | UI dump `pong`、`1.8k in / 129 out`；§2 |
| D3 | journal started/settled 配对 | ✅ | `journal_pair_w73.txt`（runId=abfe267e…、frozenMs=0、11:27:12Z→14Z） |
| D4 | 抽屉开/关双通 | ✅ | §4 + `dev_w73_drawer_masked.png` |
| D5 | 深色思考面板展开（W24-01 判据级复核） | ✅ 未复现 | `dev_w73_dark_thinking_masked.png` + `luminance_dark_w73_result.txt`（P50=37/C=146 ⇒ PASS，rc=0；黑样本必 RED/rc=1） |
| D6 | 底部折射带 smoke（Lens 改动回归） | ✅ smoke | `dev_w73_light_main_masked.png` + `luminance_lens_w73_result.txt`（P50=233/C=92 ⇒ PASS，rc=0） |
| D7 | MCP 端到端 | ⛔vacuous | 用户本轮「仅理论推演」 |
| D8 | 1M 满窗真压 | ⛔vacuous | R4 永久不得写通过 |
| D9 | doze 强杀恢复 | ⛔vacuous | W70 路径 (b) 关账 |

脱敏：应用栏 y125..330 全宽打码（标记 `[header redacted]` 灰字）；端点一律「端点 A」；未打码原图仅存仓外临时目录。设备型号 / 序列号 / 本机路径不入仓。

## 步 7 · 收尾计数

一次性终止口径：交付判据 = 含代码终态 `06ca881c39b3` 的那组双 run（**Secret scan `46414936078` success / Build `46414936006` success（`head_sha` = `06ca881c39b3`，公开 API 四字段实取）**），不逐号累计、不宣称某个提交是 tip。三处同值（本节 / W73 段 / handoff §九）。证据+文档批与回填批（含 verify 输出与清单行同步）按 W29 只声明存在、不作交付锚。

## 步 8 · 机械复核（收尾契约步骤④）

`python scripts/verify-manifests.py`：**15 份清单 / 222 行 / 222 OK / 0 BAD / rc=0**（w73 清单入仓前为 14 份 / 204 行；同一工具修复前实测抓 2 件：W72 PNG 哈希 + g3 57 NUL）。输出入 `evidence/raw/w73/verify_manifests_w73.txt`（修复前红态件 `verify_manifests_w73_redcatch.txt` 同批在册）。**W74 订正**（W75 补原件 git 历史指路 `68692387`/`dcbe61d5`）：该入仓纸末行实为 `rc=1`（自指，`actual=e3b0c442…/0`），222 是「可解析行」口径；物理覆盖为 234 行（含 w73）/ 216 行（不含），W74 修复后终态 16 份 / 250 行 / 249 可校验 / 1 自指 / rc=0。
