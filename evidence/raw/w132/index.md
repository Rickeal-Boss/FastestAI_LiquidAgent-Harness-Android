# W132 证据索引 — UI 大改合并波（A/B/C/D 四线合并解冲突 + 本地真机复验 + 推送 CI）

> 唯一外审入口。五段形态（① 基线 ② 增量 ③ 已裁决常量与判据谱系 ④ 证据与制品 ⑤ 外审/用户意见回执）。

base = afe656d557dadbba83c9121217568ec76941d989
code_tree = d6e048990d8318546015fb21a8081857bc49c89c
final_evidence_tree = pending
prev_final_evidence_tree = afe656d557dadbba83c9121217568ec76941d989

## ① 基线

- BASE（上一批真 tip）= `afe656d`（W131 收尾批4 / 最终证据树）。
- 契约㉒ 首笔补登（公开 API 实取 completed/success/push）：W131 末批 `afe656d` 双 run
  `50022665194`（Build，五 job 全 success）/ `50022665372`（Secret scan，success），
  `created` 2026-12-17T09:38:52Z，入 w105 §五。
- **CI 实况**：主批/订正批/收尾批逐批登记 w105 §五（本 index 随批更新）；收尾批 `code_tree`
  回填主批 Build 绿提交并替换 spec-w132 资产（code_tree 回填版）。
- **承接链（⑯-c）**：本波 `prev_final_evidence_tree` = BASE = `afe656d`。
- 三术语：BASE / 代码树（主批 commit，收尾批回填）/ 最终证据树（收尾批 commit，由下一波承接）。

## ② 增量

- **UI 大改合并波**：A 全局浮动柔光 / B 弹窗文字低对比度 / C 端点弹窗内联档位+触发钮动效+去压暗 /
  D 顶栏消隐视觉修复，四线 A → D → B → C 合并（`--no-ff`）+ 解冲突 + 合并订正。
- **四线落点**：
  1. A：`ShadowHalo` 双层光（contact+halo；单 record 双 pass；inflate 后预算；halo α 乘链）+
     `GlassGlow.kt` 八档表 + sRGB 逐分量渐变 + `liquidGlass(glow=true)` + 0.92→0.88 +
     容器色 `#1D4ED8`/`#B42A2A` + GlassSurface/GlassSettingRow/Segmented/TabLayers/Dialog 接线；
  2. B：`ChatParamsSheet` 删 provider 外浅色快照 val、content 4 处 Text 就地读 overlay 色；
     作用域敏感扫描器 + 对比度复合判据；
  3. C：`CapExpandRow` 内联档位（animateContentSize + ✓ + 箭头旋转；二段删平铺只留思考强度）+
     `GlassTriggerFx.kt` 触发钮 spring 动效 + `LiquidPopup` 删全屏 scrim（保留外点关闭）+
     `entryTranslationY` 位移轴；
  4. D：`OverlayBackdropBlur` 顶栏条带前景重绘（`foregroundRepaintEnabled` 三闸 + clipRect 条带
     drawContent；缩略图覆盖后消隐仍可见）。
- **判据 +35**：A `GlassGlowTest` 12 + `GlassLayerBudgetInflateTest` 3 + `GlassTintPairTest` +2；
  B `OverlayDialogCaptureTest` 3 + `OverlayContrastMathTest` 3；C `GlassTriggerFxTest` 6 +
  `CapExpandRowStructureTest` 3 + `PopupDimmingRemovedTest` 2；D `OverlayBlurMathTest` +1。
- **行数**：相对 BASE 新增 +670 / 删除 −178 / 净增 +492；终态 **46823/49999（余 3176）**、
  core-design-liquid 4377/4400（余 23）、core-design 9584/12600、feature-chat 3520/3520（贴线）、
  feature-settings 3325/3500、app 1599/1600、core-overlay 745/900、core-chat-state 1417/1500。
- **真机行使**：9 张裁切/马赛克脱敏截图（对话页柔光 / 溢出菜单零压暗 / 参数弹窗浅+深 /
  端点档位收起+展开 / 二段思考强度 / 抽屉全开 / 抽屉滑出中段顶栏消隐；端点列表行与顶栏胶囊
  端点副标题马赛克）。

## ③ 已裁决常量与判据谱系

- 硬顶：**49999**（第四次扩容延续）；不结转、触顶只拆不拓；合并后 feature-chat 超限 3 行按先例
  KDoc 压缩腾行回 3520（未调上限）。
- 柔光：双层光（contact 冷深蓝黑/纯黑 + halo accent 蓝或 tint 色相）；0.88 填充 + 顶 +8%W / 底 −8%B
  sRGB 逐分量；档位 `COMPACT/REGULAR/RAISED/CARD/BUBBLE/PANEL/SEGMENT/DIALOG`；静态（无按压/呼吸）。
- 去压暗：`LiquidPopup` 仅删全屏 scrim，保留外点关闭 + 面板实底 + `entryTranslationY`。
- 内联档位：收起=标题+当前值+箭头；展开=6 档（32K/128K/192K/256K/512K/1M）+✓+箭头 −90°；
  二段仅思考强度。
- 消隐修复：`foregroundRepaintEnabled(hasDrawerReveal, reveal, cover) = has && reveal > 0f && cover > 0f`；
  顶栏条带 = statusBars + 56dp + 12dp。
- 判据谱系：`GlassGlowTest` 12｜`GlassLayerBudgetInflateTest` 3｜`GlassTintPairTest` 9｜
  `OverlayDialogCaptureTest` 3｜`OverlayContrastMathTest` 3｜`GlassTriggerFxTest` 6｜
  `CapExpandRowStructureTest` 3｜`PopupDimmingRemovedTest` 2｜`OverlayBlurMathTest` 7；
  `@Test` 1252 → **1287**（+35）。

## ④ 证据与制品

| 件 | 内容 |
|---|---|
| `g1_archguard_w132.txt` | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；**46823/49999（余 3176）**；core-design-liquid 4377/4400；core-design 9584/12600；feature-chat 3520/3520；core-overlay 745/900；feature-settings 3325/3500；app 1599/1600 |
| `g3_fulltest_w132.txt` | **1287/0/0/0**（EXPECTED_TESTS '1287' 同笔；+35） |
| `g6_selftest_w132.txt` | **52/52 PASS**（独占；head=BASE 本地 clone + 工作树 overlay） |
| `g4_build_w132.txt` | BUILD SUCCESSFUL；APK **72063428** B；`17b69367e2b20727e93be6e777e8d953d5a6c323c707f8bb590b775304417c71`；装机逐字节一致 |
| `g5_device_w132.txt` | 9 张裁切/马赛克脱敏截图 + 行使清单 + journal 尾 6 行 + 未捕到如实 |
| `g2_w55_w132.txt` / `g7_secretgate_w132.txt` | 14 锚点 / 22 认领 / 11 哨兵（持平）；三路 0（scanned=2308） |
| `g9_funcshare_w132.txt` | 新增行分类 **304/670 = 45.4%** ⚠️（<70%，四线 KDoc 密集；逐波如实登记） |
| `g10_python_tests_w132.txt` | **203** 条 |
| `verify_manifests_w132_final.txt` | manifests=75 rows=999 rc=0（终态见收尾批绿纸） |
| `shot_w132_*.png` ×9 | 脱敏截图（无本机路径/凭据/账号字段/设备型号/端点标识；端点列表行与顶栏胶囊端点副标题马赛克） |
| `MANIFEST_w132.txt` | 逐件 sha256（文本 LF 归一 / 二进制原始字节） |

## ⑤ 外审与用户意见回执

- 用户字面「对刚才的 A B C D 进行全面分析及合并解冲突、跑测试、修失败」：四线合并 + 3 处冲突解 +
  语义复核 + 2 处订正（G10 超限 3 行 / 路径脱敏）✅。
- 用户字面「老规矩进行本地功能 adb 调试（工作空间里编译工具），UI 可边视觉看边继续改准确」：
  真机 9 项截图与像素实测行使 ✅（动画中段帧未捕到如实登记）。
- 用户字面「老规矩推仓库及 CI 构建」：主批 + 收尾批 + spec-w132 资产（主批前上传、收尾批替换
  code_tree 回填版）；终态交付判据见 w105 §五 登记与 CI 实况。
- 用户字面「收尾契约验收物」：index 五段 + 三术语 + numbers.json 8×40 + spec 仓外真值源 ✅。
- 如实未行使：C1/C2 动画中段帧；A 线逐档 halo 真机调参；深浅主题仅参数弹窗双主题；journal 本波
  无新 run；未回灌整段 logcat；累计 ≥70% 口径 / 隐私历史重写 / 销账三件套 / A–E 核销待字面。
