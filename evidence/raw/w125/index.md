# W125 证据索引 — UI 大改波（低风险高观感批）+ W124 外审功能项收口

> 唯一外审入口。五段形态（① 基线 ② 增量 ③ 已裁决常量与判据谱系 ④ 证据与制品 ⑤ 外审意见回执）。
> 本波一批 = 一套证据链 + 一个台账段（99 → 100）+ 一次外审。本波所有「全链零 FAULT」结论均为**声明绑定**（条件成立时必红，git 可用时），不指执行来源验证之外的超额宣称。

base = 2d4cc3d5da5ef52c71842debfeb661beb3d9b25d
code_tree = pending
final_evidence_tree = pending
prev_final_evidence_tree = 2d4cc3d5da5ef52c71842debfeb661beb3d9b25d

## ① 基线

- BASE（上一批真 tip）= `2d4cc3d5da5ef52c71842debfeb661beb3d9b25d`（W124 终批，纯 docs）。
- 契约㉒ 首笔补登（公开 API 实取 completed/success/push）：W124 终批 `2d4cc3d` Secret run
  `49148878285`（纯 docs ⇒ 仅 Secret 单行，paths-ignore 既定口径），入 w105 §五。
- **承接链（⑯-c）**：本波 `prev_final_evidence_tree` = BASE = `2d4cc3d5da5ef52c71842debfeb661beb3d9b25d`
  （W124 真 tip；其 Secret run `49148878285` 公开 API 实取 head_sha 全 40 位）。
- 三术语：BASE / 代码树（主批 commit，收尾批回填）/ 最终证据树（收尾批 commit，由下一波承接）。

## ② 增量

- **UI 五项**：⑤ `DampedDragAnimation` scaleY dampingRatio 0.7→0.6（两轴统一，**有意偏离上游**，KDoc 记理由）；
  ⑦ `GlassMaterial` 五档 blur −1dp / refractionAmount +2~4dp、`GlassTokens.radiusMd` 16→20 / `radiusLg` 24→28；
  ⑧ `LiquidBottomTabs` 第 1 层两档 tint → 四档纵向渐变（**底缘 rim 柔化 ⛔ 未做**，零余量挂账）；
  ⑨⑪ 新组件 `ProgressiveVeil`（路线 c）+ 顶部落点 `ChatScreen` + 底部落点 `AppScaffold`（复用既有
  `contentBackdrop` ⇒ 零新增录制层；排除对话页）+ `veilBudgetAllows` 面积守卫（尺寸未知 ⇒ false，
  同时门在录制层上）；② `ChatInputBar` M3 `DropdownMenu` → 非模态玻璃 `Popup`（七项语义逐字保留）。
- **真机拦下的阻断级缺陷**：`ProgressiveVeil` 两落点渲染「透明 → 纯黑」渐变带。像素反算确证带形状
  精确等于 mask alpha（α=0.797/0.437/0.114/0.019 ⇒ 预测 192/105/27/4.6，实测 187/103/23/4），
  暗侧永远跟着 mask α=0 一侧走 ⇒ 内容铺满整条带、坐标映射正确。根因 = `drawRect(maskBrush,
  BlendMode.DstIn)` 画进第二张 `GraphicsLayer` 录制时 alpha 在合成阶段丢失；修法 = 真离屏层
  `canvas.saveLayer(Rect(...), Paint())`。修复后两落点带区 `avgLum<200` 零命中。
- **W124 外审功能项**：**P1-1** 代次门前移到 `restoreParent` 之前（迟到完成不再改身份/磁盘/沙箱指针），
  两道门职责分写 KDoc，「可重试」措辞按实订正；**P3-3** `canReturnToParent` = `canReturn && !switching`
  （`switching` 改 `MutableStateFlow`，CAS 语义逐字等价；刻意不用 `combine().stateIn()` 的异步派生）；
  **P3-1** 抽 `cutAfterOfCompression` 让三写点共用同一入口。
- **既有 flaky 判据确定性化**：`PlanStateHolderConcurrencyTest`（`core-agent` 本波零改动）——
  「终态至少一步非 PENDING」把「update 生效过」错绑在终态上，终态可被合法 `replace` 清空。
  修法 = 并发写者 join 后补确定性 `update(DONE)`；生产 `update` 不生效变异**实测判红**、还原后复绿。

## ③ 已裁决常量与判据谱系

- `CURRENT_WAVE = 125`；`EXPECTED_TESTS = 1145`（1142 + 编排 2 + F2 1）；`RECONCILE_CHECKS = 8`；
  `RECONCILE_TARGETS = 40`；覆盖面指纹常量 = w125 numbers.json 指纹（pattern + expect_hits 入指纹版，
  按纸可复算）；`build.yml` 同常量随波 bump。
- **判据谱系延续**：⑩ 轻量 attestation（执行来源层）与仓外真值源（数值/覆盖层）继续全量行使；
  ⑯-d / ⑬ / G24 锚不变。
- **真值清单节律**：每波主批推送前 `verify_spec_truth.py --wave <N> --emit --code-tree <主批 sha>`
  → 上传 release `spec-w<N>` → 各批 CI 各对账一次。
- **UI 大改门禁**：台账「A–E 全类核销」现仍 ⛔；本波为**用户显式越过**（探路件 §6 路径 B），
  按「显式越过」形态落账，门禁条目维持可见，不写成已核销。

**对账锚（供 number-reconcile 转录；数字源 = 各 g 纸）**：全仓 44422/46000；
fulltest 1145/0/0/0；selftest 52/52 PASS；三路 0（scanned=2105）；verify rows=857；
APK **71268952** B；Python 单测 **203** 条；累计 470/906 = 51.9%。

## ④ 证据与制品

| 件 | 内容 |
|---|---|
| `g1_archguard_w125.txt` | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；44422/46000 |
| `g2_w55_w125.txt` | w55 22 认领 / 14 样本 / 11 哨兵，rc=0 |
| `g3_fulltest_w125.txt` | fulltest 1145/0/0/0（20 模块覆盖） |
| `g4_build_w125.txt` | APK bytes / sha256 |
| `g5_device_w125.txt` | 装机身份 + 黑带根因像素反算 + 修复前后全屏扫描 + 几何核验 + 未验证清单 |
| `g6_selftest_w125.txt` | selftest 52/52 PASS |
| `g7_secretgate_w125.txt` | w46 三路 0，scanned=2105 |
| `g9_funcshare_w125.txt` | 功能占比 192/344 = 55.8%；累计 470/906 = 51.9% |
| `g10_number_reconcile_w125.txt` | number-reconcile 8/40/0/0 |
| `g11_python_tests_w125.txt` | Python 单测 203 OK |
| `shot_w125_chat.png` | 对话页冷启空态（顶部遮盖带，修复后）——**已脱敏** |
| `shot_w125_settings.png` | 设置页（底部页签条上缘遮盖带，修复后）——**已脱敏** |
| `shot_w125_chat_band_before.png` | 修复前黑带现场（仅带区裁切） |
| `numbers.json` | 数字对账 spec（8 check × 5 target） |
| `verify_manifests_w125_final.txt` | 收尾绿纸（late arrival，不进 MANIFEST） |

不含：会话历史 / 凭据 / 账号字段 / 端点标识 / 设备型号 / 本机路径 / 整段 logcat /「建议下一链做什么」。
截图端点标识行已涂成玻璃底色。

## ⑤ 外审意见回执

（待外审填写；本波不代裁。）
