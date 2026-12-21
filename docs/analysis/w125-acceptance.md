# W125 验收物 — UI 大改波（低风险高观感批）+ W124 外审功能项收口

## 一、功能验收（本波主体）

| 项 | 判据 | 结论 |
|---|---|---|
| ⑤ 弹簧两轴统一 | `scaleY` dampingRatio 0.7 → 0.6（`scaleX` 同规格）；stiffness / visibilityThreshold / NoBouncy 一字未动 | ✅ 代码落地；⛔ **回弹时长未做逐帧实测**（需高速录屏比对） |
| ⑦ 玻璃参数微调 | `GlassMaterial` 五档 blurRadius 各 −1dp、refractionAmount 各 +2~4dp、refractionHeight 不动；`radiusMd` 16→20 / `radiusLg` 24→28；`radiusFull` 与 `overlayBlurRadius` 未动 | ✅ 代码落地 + 装机目视正常（无黑块 / 无布局破损）；主观「更通透」未量化 |
| ⑧ 底栏纵向梯度 | 第 1 层玻璃条由两档近白 tint 补成四档纵向渐变（顶白 0.10 / 底黑 0.06） | ✅ 代码落地 + 装机目视正常 |
| ⑧ 底缘 rim 柔化 | — | ⛔ **未做（挂账）**：G10 例外 cap 1012 / G11 例外 cap 725 均零余量，铁律「触顶只拆不拓」；既定出口 W2U-2 拆分 |
| ⑨⑪ ProgressiveVeil | 两落点带区全屏扫 `avgLum<200` **零命中**（对话页 300–440 全 236–240；设置页 1980–2110 全 215–239）；行内 min-lum 带外 18 → 带内 184 → 206 → **226** | ✅ 真机验证；雾化在跑、非「关掉」 |
| ⑨ 面积守卫 | `veilBudgetAllows` 镜像 `GlassLayerBudget`（4096 / 4,000,000）；尺寸未知 ⇒ **false**；守卫同时门在录制层上 | ✅ 代码落地；⛔ 平板 410 万 px² 拦截后画面未实测 |
| ⑨ 底部落点几何 | 遮盖带 y1980–2090 vs 页签 accent y2172–2280 ⇒ 带在页签条上缘之上；**排除对话页**（滚动内容在输入栏之上根本不穿条） | ✅ 真机核验 |
| ② skill 玻璃面板 | 七项功能语义逐字保留（触发 / query / 过滤 / `take(8)` / `heightIn(220.dp)` / `onPickSkill` / 关闭态）+ 补回 `verticalScroll`；未用 `LiquidDialog`（模态） | ✅ 代码落地；⛔ **未在真机行使** ⇒ IME 之上弹玻璃 Popup 的窗口层级未验证 |
| **P1-1** 代次门前移 | `restoreParent` **之前**加 `isCurrent(generation)` 门；`staleReturnNeverTouchesIdentityOrDisk` 断言 `restoreCalls == 0`；生产变异实测判红 | ✅ |
| **P3-3** 菜单渲染门 | `canReturnToParent` = `canReturn && !switching`；`switching` 改 `MutableStateFlow`（CAS 语义逐字等价）；`menuHiddenWhileSwitchingInFlight` | ✅ |
| **P3-1** undo 值来源 | `cutAfterOfCompression(compression)` 让三写点共用同一入口；`undoCutAfterSharesTheSameValueSource` | ✅（`undoCompress` 本体需 `AppContainer`，JVM 造不出 ⇒ undo **写点**仍无直接判据，如实） |
| 并发判据 flaky | `core-agent` 本波**零改动**；修法 = 并发写者 join 后补确定性 `update(DONE)`；生产 `update` 不生效变异**实测判红**、还原后复绿；5/5 连跑全绿 | ✅ |

## 二、常驻八件表（权威面 = 派单卡 §〇 = 本表 = 交接 §五 = 台账 W125 段）

| # | 事项 | 终态 |
|---|---|---|
| 1 | 行数 46000 冻结 | **44422/46000（余 1578）**；`core-design-liquid` 4398/4400（余 2）、`AppScaffold.kt` 347/350（余 3） |
| 2 | tip run 递归死结 | W124 终批 `2d4cc3d` Secret run `49148878285` 本波首笔补登；本波 tip 由 W126 首笔补 |
| 3 | 销账三件套 | 维持挂账、零销账（216/53/153/10 零动） |
| 4 | 隐私历史重写 | 不动、不 force-push；截图已脱敏入仓 |
| 5 | 分支隔离新语义（A5） | 未动 |
| 6 | g6 纸 head↔树绑定 | ⑩ attestation + 仓外真值源延续 |
| 7 | 方向 2 剩余口径 | 本波 192/344 = 55.8% ⚠️；累计 470/906 = 51.9% ⚠️ |
| 8 | UI 大改放行门禁 | ⛔ A–E 未核销；本波为**用户显式越过**（路径 B），按「显式越过」形态落账 |

## 三、本波拦下的真实缺陷（如实留痕）

| 缺陷 | 引入 | 根因 | 处置 |
|---|---|---|---|
| ProgressiveVeil 黑带 | **本波**（新组件） | `drawRect(maskBrush, BlendMode.DstIn)` 画进第二张 `GraphicsLayer` 录制时 alpha 在合成阶段丢失，`drawLayer` 把预乘色当不透明色上屏 ⇒ α→0 侧渲染为纯黑 | 改用真离屏层 `canvas.saveLayer(Rect(...), Paint())`；像素反算确证（α=0.797/0.437/0.114/0.019 ⇒ 预测 192/105/27/4.6，实测 187/103/23/4） |
| PlanStateHolder 并发判据 flaky | **既有**（W124 外审 P3-6 预言，当时只建议加注释） | 「终态至少一步非 PENDING」把「update 生效过」错绑在终态上，而终态可被一次合法 `replace` 清空 | 并发写者 join 后补确定性 `update(DONE)`；生产变异实测判红 |

## 四、判据（机器输出）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0；44422/46000 | `g1` |
| fulltest | 1145/0/0/0 | `g3` |
| selftest | 52/52 PASS | `g6` |
| 编译 | APK **71268952** B；`4c26d503…fea4dc99b`（装机逐字节一致） | `g4` |
| w55 / w46 | 22 认领；三路 0（scanned=2105） | `g2` / `g7` |
| verify-manifests | verify rows=857（收尾绿纸） | 绿纸 |
| 对账 | 8/40/0/0 | `g10` |
| Python 单测 | **203** 条 | `g11` |
| 功能占比 | 本波 192/344 = 55.8% ⚠️；累计 470/906 = 51.9% ⚠️ | `g9` |
| 真机 | 装机身份 + 像素扫描 + 3 张脱敏截图 | `g5` |

## 五、未验证清单（不写成已验证）

- ⑤ 回弹时长逐帧实测；② skill 玻璃面板真机行使（含 IME 窗口层级）；⑧ 底缘 rim 柔化（未做）；
  IME 场景；帧率（`saveLayer` 每帧重建耗时）；平板 410 万 px² 拦截后画面；`frozen=true` 路径；
  对话页遮盖带正向抹平（对话页冷启为空态，该效果由设置页同一份组件代码验证）。
- `undoCompress` 写点本身仍无 JVM 判据（需 `AppContainer`）—— 判据钉的是「undo 唯一能取的入口 = 纯函数」。

## 六、边界与守恒

- 模块 22、零新增 G 编号 / CI job / Gradle 模块 / 挂账号；台账状态列零动（216/53/153/10）；段 99 → 100；零销账。
- `LINE_CAPS` 与 caps 锚未动；`TOTAL_LINE_CAP=46000` 未动。
- 隐私：截图脱敏入仓（端点标识行涂成玻璃底色）；未回灌整段 logcat；未回灌凭据 / 未打码账号字段；
  设备型号 / serial / 本机路径 / conversationId / sandboxId 复述值不入证据；PAT 只活在 shell 一次性。
- 交接正文零复合挂账编号（中文段位表述）。
