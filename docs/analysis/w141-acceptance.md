# W141 验收物 — 五份外审核实修复 + W139-ⓓ-1 裁决落地 + UI 大改波收尾

> BASE = `1b4d9d7e8ee9bac294c0cab26661b82832bd82a7`（W140 收尾批 / 证据面真 tip）。用户字面「照片态卡片路径上的弱文本 三选一：scrim center 0.67/0.89；继续任务直至收尾」。
> 证据面：`evidence/raw/w141/`（唯一外审入口 = index.md）。

## 一、验收清单

| # | 验收项 | 判据 / 证据 |
|---|---|---|
| 1 | A×C 交叉：`ChatBottomArea` 三段状态行与输入栏共用 520dp 居中列 | `ChatInputSlot.kt` 内层 `Column(modifier = Modifier.widthIn(max = LandscapeContentMaxWidth).fillMaxWidth())` 包住 `ChatBottomArea(`；`ChatContentWidthTest.bottomStatusRowsShareWidthLimitColumn`（删包层 / 改顺序 / 删居中必红）；竖屏 360dp < 520 行为不变 |
| 2 | 第 7 个 ULTRA_THIN 弱文本面：`ChatTopBar` 流式轮次胶囊 `photoGuard = true` | `ChatTopBar.kt` 轮次胶囊调用链含 `photoGuard = true`；`WallpaperWiringTest.ultraThinWeakTextSurfacesUsePhotoGuard` 七面名单 + `GlassThinkingIndicator(label = stringResource(R.string.chat_round_indicator` 前最近 `.liquidGlass(` 链作用域断言（只在文件别处传 true = 该胶囊仍裸奔 ⇒ 红）；全仓 `ULTRA_THIN` 调用点枚举无第 8 个含文本面 |
| 3 | W139-ⓓ-1 杠杆①：scrim center 0.67/0.90 | `GlassScaffold.wallpaperScrimCenterAlpha` = 0.67/0.90（`scrimAlphasAreThemeAwarePinnedValues`）；`cardWeakTextOnPhotoGlassAboveAaAfterScrimCenterLever` 断言浅 muted 5.71 / subtle 4.53、深 muted 7.41 / subtle 4.54 且全 ≥4.5；**ⓓ 销账**（0.89 深 subtle 4.471 差 0.03 ⇒ 取 ≥0.89 最小实值 0.90，同笔登记） |
| 4 | photoGuard 实底 alpha 消费钉 | `scrimWiringIsPinnedInSource` 含 `colors.wallpaperSolid.copy(alpha = wallpaperInputGuardAlpha(colors.isDark))`（写死 0.5f 必红，W141 P3） |
| 5 | `resolveAnchoredOffset` 分支 / 互斥 / 对称 | `internal` 顶层函数；`LiquidPopupTest` +4：placeAbove 端点 (60,1882)、半实测 fallback（rootSize 零 / panelSize 零 / 任一维 0）、同时 true 抛 `IllegalArgumentException`、y 下界夹 margin（anchorY=200/panelH=300/gap=10/margin=48 → 48） |
| 6 | 负控语义保留（center 提档副作用） | `photoGuardPlateKeepsUltraThinWeakTextAboveAa`：浅无实底 4.35 <4.5（现役 0.67）；深无实底/0.70 实底改钉旧档 0.60（2.44 / 4.41）—— 判据非恒真；现役深无实底 4.53 如实登记为杠杆副作用 |
| 7 | 闸门链 | arch-guard `PASS ok=28 vacuous=1 violation=0 fault=0`（**47776/49999（余 2223）**；core-design 10221/12600、feature-chat 3518/3520（余 2）、app 1599/1600（余 1））；fulltest **1348/0/0/0**（+5 新判据，EXPECTED_TESTS 1343→1348 同笔）；selftest **52/52 PASS**（独占后台，HEAD=BASE）；w55 14/22/11 持平；w46 三路 0（scanned=2464）；APK **72154364** B（sha256 `d396ae85…db004c9`，装机同值）；Python 单测 **203** 条；功能占比 **68.1%** ⚠️（<70%，如实登记；见 g9）；verify manifests=84 rows=1156 rc=0 |
| 8 | 真机行使 | 6 张打码脱敏截图（照片浅色 / 照片深色 / 流式轮次浅 / 流式轮次深 / 设置照片浅 / 设置照片深）；真机量化：轮次胶囊浅 6.16 / 深 4.89（模型 6.14/4.96）；StatusLine / 用量 / meter 深 4.95 / 4.99 / 8.69；设置卡副标题浅 4.64 / 深 4.85（模型最劣 4.53/4.54）；底部条纹 (178,188,154)/(48,61,48) 与 W140 一致；验后复原默认壁纸 ✓ / 浓郁档 ✓ / 删测试图 ✓ / night no ✓ |
| 9 | 文档账实 | 派单卡 / 验收物 / 交接 / 台账 W141 段 / w105 §五 补登 W140 收尾批双 run（主批）+ 本波 run（收尾批）；`build.yml` EXPECTED_TESTS 1348 / CURRENT_WAVE 141 / RECONCILE_SPEC_SHA 同笔 |
| 10 | 推送 / CI | 主批 + 收尾批均为 40 位全 hex 登记；spec-w141 资产主批推送前上传；见 handoff §七 |

## 二、判据自证（模型与负控 / 变异）

- A×C：`ChatContentWidthTest` 新增 1 条（包层存在 + `ChatBottomArea(` 在包层后 + 外层列居中）；`widthIn(999.dp)` / 删包层 ⇒ 红。
- 第 7 面：`ultraThinWeakTextSurfacesUsePhotoGuard` 名单 + 调用链作用域；删 `photoGuard = true` ⇒ 红（文件别处传 true 不能替该胶囊过关）。
- ⓓ-1：`cardWeakTextOnPhotoGlassAboveAaAfterScrimCenterLever` 四档全 ≥4.5 + 模型值 5.71/4.53/7.41/4.54 钉死（调档 <4.5 即红 ⇒ 同笔重开 ⓓ）；`scrimAlphas...` 0.67/0.90 钉死。
- alpha 消费钉：改 `photoGuardColorState` alpha 为 0.5f ⇒ 源码钉红（此前该变异全绿）。
- `resolveAnchoredOffset`：placeAbove 分支改 false ⇒ 端点测试红；rootSize/panelSize 半实测 ⇒ fallback 测试红；同时 true 不抛 ⇒ 互斥测试红；y 公式改错 / 去 clamp ⇒ y 下界测试红。
- 证伪登记：五波报告「KDoc 吃字符 `argin,`」在现役树不成立（`LiquidPopup.kt:108` 完整 `[margin, rootWidth − panelWidth − margin]`）。

## 三、真机行使（adb 有线，ColorOS 1080×2400）

- 包：`com.rickeal.liquidharness.debug`；APK sha256 `d396ae85aa6b2f3628f8871c10aabd71c5411f6de0b708c0d825391cbdb004c9`，装机 `pm path` base.apk sha256 同值。
- 壁纸：W135 规格极端条纹测试图（`_scratch_w138/w138_stripes.png`）经 SAF 设为自定义壁纸；玻璃质感全局档位 = 通透（判据矩阵最劣档）。
- 流式请求：3 次短请求（hi / Write a short essay… / Explain liquid glass…）实拍轮次指示胶囊、StatusLine、用量、上下文 meter。
- 量化（PIL 原帧 1080×2400，WCAG sRGB→线性）：
  - 流式轮次胶囊（第 7 面）：浅 fill (221,220,220) / text (76,77,82) → **6.16:1**；深 fill (11,17,35) / text (126,130,141) → **4.89:1**（模型 6.14 / 4.96）。
  - 深色 StatusLine「正在等待模型响应… 2s」chip：(15,19,32) / (129,132,141) → **4.95:1**；用量 chip (14,18,32) / (129,132,141) → **4.99:1**；meter chip (15,19,35) / (175,178,185) → **8.69:1**。
  - 设置页照片态「已应用自定义壁纸」副标题：浅 text (58,64,79) / 卡底 (162,173,206) → **4.64:1**；深 (131,139,161) / (15,28,69) → **4.85:1**（W139-ⓓ-1 卡片路径真机兑现；模型最劣 4.53/4.54）。
  - 底部条纹（edge scrim 未动）：浅 y2380 (178,188,154)、深 (48,61,48)，与 W140 (179,188,153)/(47,61,48) Δ≤1；输入胶囊实底浅 (232,231,212) / 深 (15,21,33)。
- 未行使（如实）：A 宽屏 520dp 真机帧（横屏 COMPACT 本机不可达，`user_rotation` 需 WRITE_SETTINGS 被拒；W140-ⓓ-2 维持）；StatusLine 浅色实况帧（深色已实拍，浅色未截）；键盘开合中菜单跟随中间帧。
- 脱敏：对话页顶栏副标题（端点/模型名）用**胶囊同色填充 + 胶囊轮廓裁切**（替代 W140 黑色矩形，不再溢出圆角）；流式帧顶栏标题区被轮次胶囊替换、无端点副标题；设置帧取外观组、无端点行。设备序列号/机型不录；无凭据/账号字段/整段 logcat 入仓。
- 验后复原：恢复默认壁纸 ✓（「当前使用默认壁纸，点按选择图片」）、浓郁档 ✓、删 `/sdcard/Download/w141_stripes.png` ✓、night no ✓。

## 四、未行使与挂账（如实）

- A 宽屏真机帧 ⛔ 未行使（W140-ⓓ-2 维持）；W140-ⓓ-1 多行草稿高度上限维持；StatusLine 浅色帧未截。
- 观感类登记（后期阶段候选）：StatusLine chip 逐秒宽度抖动、附件名 chip 与删除钮压角、D 面板静态近白、脱敏马赛克形态统一（本波已改胶囊裁切）。
- ⓒ 全维持（W137-ⓒ-2 解码峰值内存 / 旋转重建 / 一帧残影 / 硬切 / release 静默失败 / 异步读 / 持久授权降级 / EXIF 方向）。零新增 ⓓ；**销账 W139-ⓓ-1**。

## 五、机器对账锚句（number-reconcile target 用）

`arch-guard` PASS ok=28 vacuous=1 violation=0 fault=0。**47776/49999（余 2223）**；`fulltest` **1348/0/0/0**；selftest **52/52 PASS**（独占后台）；w46 三路 0（scanned=2464）；APK **72154364** B；Python 单测 **203** 条；功能占比 **68.1%** ⚠️（<70%，如实登记；见 g9）；verify manifests=84 rows=1156 rc=0。
