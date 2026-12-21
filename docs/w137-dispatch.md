# W137 派单卡 — 三席自主审查修复波（持续自主审查 + 修复 + 真机）

> **波次定性**：用户字面「现在进行持续自主审查（派三个子Agent）并修复及真机测试」。
> 三席并行只读审查 W136 代码改动（`d22828f..9eb5ce3`），报告落工作区 `_scratch_w136/review/`（不入仓）；
> 主理人对全部「必红」主张亲自复核后落修复。**BASE = `f4fc54d`（W136 文档收尾批；绿 Build 代码提交 = `5c3c857`）**。

## 一、三席审查结论（P1 全零）

| 席 | 类型 | P1 | P2 | P3 | 报告 |
|---|---|---|---|---|---|
| seat1-quality | 代码质量与守卫面 | 0 | 1 | 5 | `review/seat1-code-quality.md` |
| seat2-criteria | 判据与数值裁决 | 0 | 1 | 8 | `review/seat2-criteria.md` |
| seat3-ui | Compose 实现与运行时 | 0 | 2 | 5 | `review/seat3-ui-runtime.md` |

**审查通过面**（三席交叉确认）：解码协程 `Dispatchers.IO` + 取消透传、快速换图无竞态写回、z 序全链正确、模块边界零泄漏、O1 回退彻底（无宿主传 true + 负控钉）、@Test 1328 对账一致（注解缩进 4 空格口径 `^\s*@Test\s*$`）、隐私扫描零命中、状态栏 p=0.5 深图标 3.94 复核成立、expect_hits 无撞形（三重核实）。

## 二、裁决与修复表（P2 全修 + P3 择修）

| ID | 级别 | 主张 | 裁决 | 处置 |
|---|---|---|---|---|
| C1 (席2) | P2 | 极端测试图不含纯黑/纯白：浅色 center 0.36 对纯黑 2.61、深色 0.55 对纯白 3.85 | ✅ 成立（主理人复算确认；判据测试当场抓住主理人一次算术错误 5.07→实测 3.03，判据有效） | 深 center **0.55→0.60**（纯白 4.59 ✓ 入组）；浅色纯黑走**卡片路径**断言（0.40+tint → 4.75 ✓）；裸压 scrim 文本全量盘点为零（ⓒ 挂账）；四色族余量同步加厚（蓝条 4.60→5.07） |
| U1 (席3) | P2 | scrim Brush 在 onDrawBehind 内每帧分配（~500 对象/秒 GC） | ✅ 成立 | Brush 提到 `drawWithCache` cache 阶段 |
| U2 (席3) | P2 | 横屏 COMPACT 空态内容溢出 item 被裁（调用点未兑现 16dp 契约） | ✅ 部分成立（「带高 0.7 视口」证伪——带 wrap 内容；溢出裁切成立，既有问题 W136 显性化） | 调用点按 `WindowSizeClass.height` 传档：COMPACT → 满高 1f + 16dp |
| Q1 (席1) | P2 | 护读带 alpha 0.78/0.88 无数值钉（实现漂移判据不红） | ✅ 成立（变异验证：降到 0.45 才红） | 提 `GLASS_EMPTY_STATE_PLATE_ALPHA_LIGHT/DARK` const，实现与判据同源 |
| U3+Q2 (席3/席1) | P3 | 副标题「失败」闪现（冷启动首帧 + 选图 uri 写盘帧） | ✅ 成立（两席独立推演一致） | HarnessApp decoding 改**组合期派生**（`decodedUri != wallpaperUri`）——两处帧隙同时归零 |
| U4 (席3) | P3 | persistable grant 只取不还（128/512 上限耗尽后重启静默失效） | ✅ 成立（= W136-ⓒ-3，本次修复） | 换图/恢复默认前 `releasePersistableUriPermission`（runCatching 容忍已失效） |
| Q3 (席1) | P3 | handoff/ledger 模块行数与 g1 不符（core-design 10003 vs 9963、core-data 3717 vs 3716） | ✅ 成立（g1 原文实锤） | 以 g1 为准订正（交接是下一波基线） |
| Q4 (席1) | P3 | 「深Theme」注释笔误 | ✅ 成立 | 修 |
| C3 (席2) | P3 | KDoc 悬空引用 `[wallpaperScrimAlphas]` | ✅ 成立 | 改为实际函数名 |
| U7 (席3) | P3 | frozen KDoc 漏「位置变化也不重录」 | ✅ 成立（vacuous 补注） | 补句 |
| C6 (席2) | P3 | 深色组条纹漏 green（第二劣底） | ✅ 成立 | 补入循环 |
| C2 (席2) | P3 | 空态带模型漏算全局 scrim（保守偏差） | ✅ 成立（方向安全） | KDoc 注明单层口径是有意设计 |
| C4 (席2) | P3 | muted/subtle alpha 与 GlassColorScheme 无耦合 | ✅ 成立 | 加 scheme 四条源码钉 |
| C5 (席2) | P3 | settingsTitle/card 数值断言对被钉参数无判别力 | ✅ 成立 | KDoc 注明判别力分工（防漂移靠 contains 钉） |
| C8 (席2) | P3 | 深色卡片 / 设置副标题未钉 | ✅ 成立 | card 补深色循环 + settingsTitle 补副标题断言 |
| Q5 (席1) | P3 | app 1598/1600 贴线 | 成立 | 本波压 KDoc 腾行（app 1599、feature-chat 3519） |
| U5 (席3) | P3 | 32MB 源图全量入堆峰值 ~80MB | ✅ 成立 | ⓒ 新挂账（decodeStream 重构波次外） |
| U6/U8/U9、C7、C9、Q6 | P3/记录 | 旋转重解码 / 组合期分配 / dstSize 拉伸 / 形态钱固有局限 / 历史文档旧值 / frozen 负控可绕过 | 登记 | 维持既有口径或如实登记 |

## 三、修复面（8 文件 +170/−65）

- `core-design/GlassScaffold.kt`：scrim 档位（浅 0.52/0.40、深 0.62/0.60）+ Brush cache 提升 + KDoc
- `core-design/GlassIndicators.kt`：plate alpha const 化 + 笔误
- `feature-chat/ChatMessageList.kt`：横屏 COMPACT 档（满高 + 16dp）
- `app/HarnessApp.kt`：decoding 派生重构（+1 行，压 KDoc）
- `feature-settings/WallpaperRows.kt`：release 旧授权
- `core-design-liquid/ProgressiveVeil.kt`：frozen KDoc 补注
- 判据：`WallpaperScrimContrastTest.kt`（极端档 + 负控 + scheme 钉 + 深色卡 + 副标题 + 注明）、`WallpaperWiringTest.kt`（派生态钉 + release 钉 + 删旧命令式钉）

## 四、行数与闸门

- 全仓 **47579/49999（余 2420）**；app **1599/1600**、feature-chat **3519/3520**（贴线合规）、core-design 9987/12600、core-data 3716/4500、feature-settings 3466/3500
- arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；fulltest **1328/0/0/0**（无新增 @Test）；w55 持平；w46 三路 0（scanned=2381）；APK 72145024 B（装机 23548c50… 逐字节一致；重录构建 1742695c… 为 zip 元数据差异）；Python 单测 **203** 条；selftest **52/52 PASS**（独占后台，见 g6）；功能占比 **45.7%** ⚠️（37/81）；verify manifests=80 rows=1091 rc=0
- selftest：独占后台（HEAD=BASE）——结果见 g6

## 五、真机行使

4 张马赛克脱敏截图（纯黑/纯白 × 浅色 + 纯白深色 + 设置页纯黑）；量化全达标：
纯黑（浅）标题 7.81 / 副标题 5.71 / 顶栏 4.96；纯白（浅）9.59 / 6.71 / 11.59；纯白（深）8.27 / 顶栏翻色 6.67。
横屏 COMPACT 本机不可达（ColorOS 权限策略），JVM 断点单测 + 几何推演覆盖，如实登记。

## 六、挂账

- ⓒ 新增：W137-ⓒ-1 裸压 scrim 文本场景（当前为零，新增须护读评估）；W137-ⓒ-2 解码峰值内存 ~80MB（decodeStream 重构）
- U4 已修复 → W136-ⓒ-3「旧授权不释放」标记**已修复待用户销账**
- 维持：V6 / N3 / N5 / V4 / V7 / 发送键对比度 / O2/O3 / output+C.D.md / OverlayDialogCaptureTest / SandboxFilesScreen / V9 族照片态自适应 / 变异自证门禁
