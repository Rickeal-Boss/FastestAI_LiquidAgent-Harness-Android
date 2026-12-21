# W73 交接 — 三份 W72 外审裁决 / MANIFEST 机械复核 / W24-01 协作用例行为级

## 一、本波做了什么（一段话）

按用户「继续按前面的裁决计划执行、深度裁决分歧及方向、先本地+真机测试再推仓 CI、不要零改动循环」推进。三份 W72 外审逐条裁决（12 条，见 `docs/w73-dispatch.md`）：报告①/②共同点名的 P1「MANIFEST_w72 深色截图行对 `*.png binary` 误用 LF 归一」经本仓逐字节复现成立、按入仓 blob 原始字节订正；报告①自纠的「W71 归档注记基于外审实验自污染」成立、注记订正为真实机制；报告②指出的 g3 57 NUL 成立、同状态干净重跑替换；报告③的执行侧三件（证据头 HEAD 自检 / W24-01 协作用例行为级 / 收尾复算数字化）全部落地。代码面**只动 W24-01 责任面**：W41 两条折射前置守卫收敛为单点决策 `lensApplyPlan`，协作用例从源码文本形态升级为数值样本直接驱动生产决策的行为用例 + 调用点钉子（@Test 3→4、EXPECTED_TESTS 928→929 同提交对账）。新增 `scripts/verify-manifests.py` 机械复核工具（修复前实测抓 2 件、修复后 204/204，最终含 w73 清单 15 份 222 行全 OK），arch-guard / fulltest 输出头加 `head=<sha> at=<UTC>` 取证时点自检。真机：装机字节一致、回声 pong、journal 配对、抽屉、深色思考面板判据级复核、底部折射带 smoke 全通过。四闸门全绿、交付锚 = 唯一代码提交双 run。

## 二、分歧裁决（12 条，逐条给值）

完整表见 `docs/w73-dispatch.md` 与 `docs/analysis/w73-acceptance.md` 步 1。要点：

1. **MANIFEST_w72 深色 PNG 行失准成立**：声明 `ea9cecdc…/343237` = 该 PNG 流内 6 个 CRLF 折 LF 后的「不存在字节串」；blob 实算 `ad846888…/343243`。机制采报告①（生成算法对二进制误用 LF 归一），**报告②的「重存截图」说不成立**（重存不会恰好等价于 CRLF 归一）。
2. **W72 归档注记撤回**：所谓「codeload 归档差异」= 外审席本机先跑红态脚本重写 3 张合成 PNG 的自污染；两个归档源与 git blob 逐字节一致。注记订正、主列 16 件零改动。
3. **g3 57 NUL 成立**：同状态（HEAD=`6ac9f98`）干净重跑替换（31/31、0 NUL、2861 B），清单行同步，原件保留于 git 历史。
4. **机械复核工具化**：`scripts/verify-manifests.py`（M3 冻结净 0 ⇒ 不占 G 编号；`check-row-annotations.sh` 同款先例），全仓清单主列（w73 入仓前 14 份 204 行 → 最终 15 份 222 行）；修复前真实抓 2 件、修复后 222/222 OK。
5. **证据头 HEAD/UTC 自检**：arch-guard / fulltest 输出头新增 `head = <sha>  at = <UTC>`；selftest 副本树无 `.git` ⇒ 如实标 `<non-git-tree>`。
6. **W24-01 行为级升级**：单点决策 `lensApplyPlan` + 3 行为用例 + 1 调用点钉子；6 条独立必红变异逐条实测、六次还原逐字节 OK；JVM 边界如实（平台门读 SDK_INT ⇒ 不写「JVM 复现 shader 路径」）。
7. **报告③ luminance rc 纪律**：w72 件不改（W29），W73 新脚本 `luminance_strip_w73.py` 恢复「RED ⇒ rc=1」并支持 CLI 量测框。
8. **7 条用户字面**：维持待字面，不代裁（第 5 波递出；本波改动不依赖其中任何「已确认」）。

## 三、代码（W24-01 责任面 + 收尾工具）

- `core-design/.../effects/Lens.kt`：新增 `lensApplyPlan(refractionHeight, refractionAmount, minDimension)` 作为**唯一判定实现**（合并 W41 参数守卫与画布守卫）；`lens()` 消费它且在 `obtainRuntimeShader` 之前 return。模块 12583/12600（+18 行，余 17）。
- `core-design/.../effects/LensCanvasGuardTest.kt`：删源码文本用例（`indexOf` + `java.io.File`），改 3 条行为用例（`Size(0,0)` / `Size(w,1)` / NaN / ±∞ / 负值 / 参数 0 与负）+ 1 条调用点钉子（双候选路径解析，抓删行与挪序）。
- `.github/workflows/build.yml`：`EXPECTED_TESTS` 928→**929**（同提交对账 + 增量归因行；受控新增态第 5 次行使）。
- `scripts/verify-manifests.py`（新）、`scripts/arch-guard.sh` / `scripts/fulltest.sh`（头行 +11/+9 行）。
- **未动**：`LINE_CAPS` / `TOTAL_LINE_CAP`（42500）/ `VACUOUS_BASELINE` / 模块数 16 / G 编号（仍 28 条）。

## 四、账本与守恒

- 测试 **929** = W72 928 + 1（删 1 条源码文本用例、新增 3 条行为用例 + 1 条调用点钉子；原 2 条改写为 3 条，净 +1）。**W74 订正**（W75 补原件 git 历史指路 `68692387`/`dcbe61d5`）：原文此处算式写成 `928 − 1 + 4`，把「改写原有 2 条」误算成「新增 4 条」，数字结论 929 不变。
- 行数：全仓 **39752**/42500（g2 实跑），16 模块；`core-design` 12583/12600、`G12` 199/200。
- 台账 **216 / 52 CLOSED / 154 OPEN / 10 CARRIED**（本波不动），段数 47→**48**，零 `W73-` 行。
- 2 行补 W73 行内留痕：`W24-01`（**W50 裁决条件第二项已满足**、余项四件未动、销账二选一待用户）、`W16-03`（未触碰责任面、维持 `OPEN`）——行级留痕 ≠ 销账。
- `check-row-annotations.sh 73`：首轮 **rc=1**（正确判红「段级宣称行级留痕未落地」，2 ID）→ 补两行注记后 **rc=0**；红/绿两态均留档（`evidence/raw/w73/mutation_check_row_w73.txt`）。

## 五、改动面

- 新增：`docs/w73-dispatch.md`、`docs/analysis/w73-acceptance.md`、`docs/handoff-20261130-wave73.md`、`scripts/verify-manifests.py`、`evidence/raw/w73/`（四闸门原件 / DET / 变异 / 真机探针 / 脱敏截图 / 判据脚本 / MANIFEST_w73）。
- 修改：`core-design` 的 Lens.kt 与 LensCanvasGuardTest.kt、`.github/workflows/build.yml`、`scripts/arch-guard.sh`、`scripts/fulltest.sh`、`docs/06-deferred-ledger.md`（W73 段 + 2 行注记）、`evidence/raw/w71/MANIFEST_w71.txt`（注记订正）、`evidence/raw/w72/MANIFEST_w72.txt`（PNG 行 + g3 行 + 口径头）、`evidence/raw/w72/g3_selftest_w72.txt`（干净重跑替换）。
- **代码提交与证据批分离**：`06ca881` = 唯一代码提交（Lens/测试/build.yml/两脚本/新工具）；证据与文档为后续提交（g2/g3/g4 的 `head` 头行 = `06ca881`，复核者按 `git diff 06ca881 <证据提交> -- '*.kt' '*.gradle.kts'` 应只见零代码改动）。

## 六、四闸门 + 真机

| 闸 | 结果 |
|---|---|
| 0 3b-ext 三路 | 全 0（tracked / untracked / ignored） |
| 1 出包 DET | DET-1 删 APK 双编同 hash `b5e4ee24…`（68,525,278 B）；DET-2 设备侧 base.apk sha256 同值 ⇒ 装机包 = 交付包 |
| 2 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`（终态 39752、core-design 12583/12600、G12 199、G20 148；头行 `head = 06ca881… at = 2026-11-30T11:46:43Z`） |
| 3 selftest | **31/31 PASS**（320s；0 NUL / 0 CRLF） |
| 4 fulltest | **929 / 0 / 0 / 0** |

真机（唤醒三步法，目标真机 Android 13，有线 adb）：装机字节一致 → 回声 ping→思考→**pong**（1.8k in / 129 out）→ journal started/settled 配对（runId=abfe267e…、frozenMs=0、11:27:12Z→14Z 与日志窗对齐）→ 抽屉开/关双通 → **深色思考面板展开判据级复核**（`dev_w73_dark_thinking_masked.png`，应用栏整条打码；数值判据同源 P3=16/P50=37/P97=183、C=146 ⇒ PASS，rc=0）→ **底部折射带 smoke**（浅色主界面，P3=141/P50=233/P97=246、C=92 ⇒ PASS，rc=0）。MCP / 1M 满窗 / doze 强杀 ⛔vacuous。未打码原图移出仓、不入仓；端点标识一律「端点 A」。

## 七、CI（公开 API 四字段）

交付判据 = 含代码终态 `06ca881c39b3` 的那组双 run（**Secret scan `46414936078` success / Build `46414936006` success（`head_sha` = `06ca881c39b3`，公开 API 四字段实取）**）。证据+文档批 `68692387a70c` 的 Secret `46415577121` / Build `46415576926` 亦全绿（按 W29 只声明存在、不逐号累计）；回填提交（含 verify 输出与清单行同步）Secret / Build 双 run 如实记录、不作交付锚（W29 降级）。**不宣称某个提交是 tip。**

## 八、明确未做 / 待用户字面确认

**明确未做**：前台服务（路径 b，触发信号 = 真机 doze 强杀丢结算实证）；`finishReason` 接诊断卡；MCP 端到端（用户本轮只理论推演）；1M 满窗真压（R4 永久不得写成通过）；W24-01 余项四件（`overlayPanel=true` 接线 / `asOverlayColors()` 恒白族 / `AnimatedVisibility` 移出玻璃节点或 `heightIn(min=1.dp)` / AGSL `normalize` epsilon）；脱敏启动自检矩阵与 3b-ext 形态表注释（登记为下一波可选真实改动面）。

**7 条待用户字面确认**（沿用前波，方向类已依泛授权给值，其余不写「用户已确认」）：① 受控新增态机制追认（904→929 链）；② 拆分三方销账二选一；③ 深度思考判据销账二选一（**W50 裁决条件两件本波已齐：四态判据级 + 协作用例行为级**）；④ F6 结案行归属；⑤ 两版裁决定版；⑥ 1M 满窗真压 / MCP 明文终局表述；⑦ 前波销账行的追认（逐行可逆）。**本波不代裁、不动状态列。**

## 九、收尾契约（一次性终止，不再累计）

交付判据 = 含代码终态 `06ca881c39b3` 的那组双 run（**Secret scan `46414936078` success / Build `46414936006` success（`head_sha` = `06ca881c39b3`，公开 API 四字段实取）**），不逐号累计、不宣称某个提交是 tip。三处同值（本节 / 验收物步 7 / W73 段）。**收尾步骤**：① `bash scripts/check-row-annotations.sh 73` rc=0（红态件同批在册）；② 状态列 awk 实跑（216/52/154/10）；③ 九类脱敏 tracked 复扫 + 三路 gate；④ `python scripts/verify-manifests.py` **15 份清单 222/222 OK、rc=0**（本波起为可执行形态，输出入仓）。**W74 订正**（W75 补原件 git 历史指路 `68692387`/`dcbe61d5`）：入仓 `verify_manifests_w73.txt` 实为 `rc=1`（工具输出自指，`actual=e3b0c442…/0`），222 是当时「可解析行」口径；W74 修复后终态 16 份 / 250 行 / 249 可校验 / 1 自指 / rc=0，W74 清单不再列入自身输出。

## 十、交给外部审查团队的制品 + 边界声明

**制品（含）**：
1. `docs/handoff-20261130-wave73.md`（本波交接）
2. `docs/analysis/w73-acceptance.md`（验收物）
3. `docs/w73-dispatch.md`（12 条裁决）
4. `docs/06-deferred-ledger.md` 的 W73 段 + 2 行注记
5. `evidence/raw/w73/` 全部（四闸门原件 / DET / 6 条变异 + 还原证明 / 真机探针三件 / 两张脱敏截图 / 判据脚本与结果 / MANIFEST_w73）
6. `evidence/raw/w72/MANIFEST_w72.txt`（PNG 行 + g3 行订正与记录）、`evidence/raw/w72/g3_selftest_w72.txt`（干净重跑件）、`evidence/raw/w71/MANIFEST_w71.txt`（注记订正）
7. 上一波制品在册，不重复附

**制品（不含）——硬边界**：
- 会话历史（任何对话原文 / 内部转写）
- 凭据（PAT、API key、keystore 口令、凭据文件名）
- 端点标识（型号名 / URL / provider 名一律脱敏为「端点 A–D」）
- 设备型号 / 序列号 / SSID / 本机路径（盘符、挂载点、用户目录一律占位符）
- 私人图片 / 整段 logcat（只回灌本波时间窗脱敏摘要与 journal 配对）
- 「建议下一链做什么」类前瞻指令

**边界声明（随制品）**：
- MANIFEST_w72 的 1 件失准是哈希口径生成算法用错对象，非内容造假；PNG 本体未动、深色判据结论不受影响。
- g3 替换是**取证捕获瑕疵**的修复（57 NUL → 0 NUL），判定内容 31/31 逐行一致。
- W24-01 行为级钉的是生产单点决策语义；JVM 无法驱动完整 shader 路径（平台门读 SDK_INT），不写「JVM 已复现 shader 路径」。
- 7 条用户字面维持待字面、逐行可逆；本波未动状态列。
- 前台服务路径 (b)、MCP ⛔vacuous（仅理论推演）、1M 真压 R4 永久不得写通过。
- 深色判据级复核未复现缺陷，不等于销账；W50 条件虽齐，销账二选一仍在用户。
