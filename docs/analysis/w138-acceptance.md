# W138 验收物 — 三席自主审查修复波

> BASE = `9a33134`（W137 收尾批）。用户字面：「现在进行持续自主审查（派三个子Agent）并修复及真机测试」。
> 证据面：`evidence/raw/w138/`（唯一外审入口 = index.md）。

## 一、验收清单

| # | 验收项 | 判据 / 证据 |
|---|---|---|
| 1 | 三席并行只读审查（≤4 路纪律） | 报告落工作区 `review/` 三份（seat1 P1=0/P2=1/P3=6；seat2 **P1=2**/P2=2/P3=6；seat3 P1=0/P2=1/P3=9）；仓库零污染；主理人对必红主张逐条亲自复现（C1 复算 4.2154/3.9448、C2 复算 3.1267/2.4682、U1 代码形态） |
| 2 | P1 × 2 全修 | C1 卡片路径改**真实渐变底**建模：scrim 浅色 center 0.40→**0.46**（材质×预设六格卡底最劣 THIN/TRANSLUCENT **4.663** ✓；否掉 seat2 的 0.4196/0.44 —— cream 订正后均不足）；C2 对话底栏**守底带**（ChatInputSlot 照片态 wallpaperSolid 浅 0.78/深 0.88；否掉 seat2 的 0.72 —— 深色 subtle 仅 4.4973 破线） |
| 3 | P2 × 2 全修 | U1/P2-1 release 前置（重选同图不丢授权 + 耗尽设备可自愈 + 顺序钉）；C3 KDoc 数字全量重算（根因 = P3-6 cream 误取 (247,243,232)→(246,241,228)，seat2 全部复算值与新值链吻合） |
| 4 | P3 择修 × 7 | P3-3/U6 `scrim?.let`；P3-5 深色负控；P3-6 cream 真值；P3-4 actions KDoc；U5 dstSize cache；P3-1 feature-chat 腾行（3519→3514）；C4 空态极端档双层口径 |
| 5 | 判据增强（WallpaperScrimContrastTest / WallpaperWiringTest） | 卡片判据改**渐变底全矩阵**（材质{0.22/0.21}×预设{0.8/1.0/1.25}×明暗×条纹+纯黑白）+ LiquidGlassModifier 形状钉；新增 `chatBottomGuardKeepsBareTextAboveAa`（含删守底负控 3.13<4.5）+ `chatInputSlotWiresPhotoGuardBand` 接线钉；空态纯黑/纯白双层档；上收钉迁移（WallpaperFade.kt 公开单源） |
| 6 | 闸门链 | arch-guard PASS ok=28（**47607/49999 余 2392**；app 1599/1600、feature-chat 3514/3520 余 6、feature-settings 3427/3500、core-design 10058/12600）；fulltest **1330/0/0/0**（+2 新判据；首跑 core-engine 抖动 1 例隔离复跑通过后独占重跑全绿）；w55 持平（14/22/11）；w46 三路 0（scanned=2411）；APK **72148976 B**（装机 sha256 e38c204a… 逐字节一致）；Python 203；selftest **52/52 PASS**（2390s 独占）；verify manifests=81 rows=1107 rc=0 |
| 7 | 真机行使 | 5 张打码脱敏截图（照片壁纸 × 通透档 × 明暗 × 对话/设置）；守底带像素级对账：浅色带内 **(231,230,212)** vs 模型 (231.4,229.6,211.6)、深色带内 **(16,21,34)** vs 模型 (15.4,21.3,33.9) —— Δ<1/通道；scrim 边缘档未回归；空态护读带正常；恢复默认 ✓；预设还原浓郁 ✓；测试图验后删除；night 还原 |
| 8 | 文档账实 | WallpaperFade 上收 core-design 公开单源（设置页调用点零改动）；ⓒ-1「裸压文本为零」由 C2 证伪并修复（改写盘点结论）；W137 全部 KDoc 数字换算为订正后 cream 真值 |
| 9 | 推送 / CI | 主批推送 + CI 四字段对账；spec-w138 资产**主批前**上传；w105 §五 登记本波 run + prev_final_evidence_tree 承接 `9a33134` |

## 二、判据自证（主理人复算记录）

- **seat2 数字全部复现**（其引用值系旧 cream (247,243,232)）：edge 纯黑旧 4.6301 / 新 cream **4.5667**；旧均匀卡模型 0.40→**4.9513**、0.36→**4.4611**；plateau0 旧 **6.6979** —— P3-6 即 C3 根因实锤。
- **两处 seat2 未暴露的贴线风险（主理人加严）**：① TRANSLUCENT 卡底（0.44 仅 4.4454、0.4196 仅 4.4578 —— 均破 4.5）⇒ center 提到 **0.46**（六格最劣 4.663）；② 深色 subtle 加 0.72 守底仅 **4.4973** 破线 ⇒ 守底带 **0.78/0.88**（4.8749）。
- 变异主张（修复后口径）：center 0.46→0.44 即红（THIN/TRANSLUCENT 4.397 <4.5）；守底 0.78→0.72 即红（深 subtle 4.4973）；删守底 `.background(guardColor)` 即红（接线钉）；release 后置即红（顺序钉）；删 scrim drawRect / 删护读带 / 改 plateau 常量 —— 均有对应必红钉。

## 三、未行使与挂账（如实）

- StatusLine / 用量 / meter 实况文本帧未行使（需发真实请求；免费池额度不为本波消耗）——三处文本由守底带整带覆盖 + JVM 判据（含负控）钉。
- 横屏 COMPACT 真机不可达（ColorOS 权限策略，同 W137 登记）。
- 「读取中」中间帧未捕获（解码 < 截图往返，同 W136/W137 登记）。
- ⓒ 改写：W137-ⓒ-1「裸压 scrim 文本为零」**由 C2 证伪并修复**（守底带 + 判据 + 负控）；新增裸压场景仍须护读评估。
- ⓒ 维持：解码峰值内存 ~80MB；U3 旋转重建 / U4 一帧残影 / U7 硬切 / U8 release 静默失败 / U9 异步读（固有局限或低危，登记）。
- 零销账。

## 四、机器对账锚句（number-reconcile target 用）

`arch-guard` PASS ok=28 vacuous=1 violation=0 fault=0。**47607/49999（余 2392）**；`fulltest` **1330/0/0/0**；selftest **52/52 PASS**（2390s 独占）；w46 三路 0（scanned=2411）；APK **72148976** B；Python 单测 **203** 条；功能占比 **52.3%**。
