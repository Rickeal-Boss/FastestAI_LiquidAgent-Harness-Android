# W126 证据索引 — UI 大改波（结构改动批）+ W125 外审功能小件收口

> 唯一外审入口。五段形态（① 基线 ② 增量 ③ 已裁决常量与判据谱系 ④ 证据与制品 ⑤ 外审意见回执）。
> 本波一批 = 一套证据链 + 一个台账段（100 → 101）+ 一次外审。

base = 952014a9a59146924d906d2a7ed108da62cca269
code_tree = pending
final_evidence_tree = pending
prev_final_evidence_tree = 952014a9a59146924d906d2a7ed108da62cca269

## ① 基线

- BASE（上一批真 tip）= `952014a`（W125 收尾批，Build `49281575534` / Secret `49281575495` 双 success，五 job 全绿）。
- 契约㉒ 首笔补登（公开 API 实取 completed/success/push）：W125 tip `952014a` 双 run
  `49281575534`（Build）/ `49281575495`（Secret），入 w105 §五。
- **承接链（⑯-c）**：本波 `prev_final_evidence_tree` = BASE = `952014a`（W125 收尾批，双 run 全绿，
  公开 API 实取 head_sha 全 40 位）。
- 三术语：BASE / 代码树（主批 commit，收尾批回填）/ 最终证据树（收尾批 commit，由下一波承接）。

## ② 增量

- **⑩ LiquidPopup**（`core-design/popup/`）：锚点 blob 双轴弹簧展开（纵向先行 40ms、欠阻尼 0.7、
  横向追赶）+ 内容 late-fade（smoothstep 0.35 起）+ reduceMotion 跳变 + 点外收起；TransformOrigin
  由 `onGloballyPositioned` 实测（首帧中心兜底）。判据 `LiquidPopupTest` 7 条表驱动。
- **⑩ stretch AGSL**（`StretchRuntimeShader.kt`）：Flutter 官方 Apache-2.0 `stretch_effect` 近逐字
  AGSL 翻译（sampler2D→shader / texture→eval / main 签名）；`u_max_stretch_intensity` 恢复源未参与
  运算如实保留声明；minSdk 31 < 33 走 liquid public `isRuntimeShaderSupported()` 门控降级。
  **本波为基建、无调用方**（探路件顺序依赖），如实登记。
- **① 端点抽屉两段式**（`feature-chat/ModelEndpointSheet.kt`）：一段端点列表（切换走 **W7 守卫**：
  `evaluateSwitch` + `sessionFootprint`，BLOCKED 拦 / CONFIRM 二次确认，与 `SettingsViewModel.guardSwitch`
  同构不复制状态机）；二段思考强度只读回显（`carriesEffort()` false 置灰说明，编辑留设置页）+ 上下文档位
  6 档（G6 镜像 presets，注释同源）。入口 = 输入栏下角模型名徽标，四层穿参；`ChatRoute` 拆独立文件。
- **③ 自绘抽屉壳**（`core-overlay/LiquidDrawerShell.kt`）：M3 `ModalNavigationDrawer` → 自绘
  （220ms ease 无过冲 + 跟手 + scrim 渐入 + `withFrameNanos` 逐帧回写 + `animGen` 防叠加）；
  `blurProgress` 与旧壳 NaN 兜 0 逐字节同语义；AppScaffold 换壳净 −6 行。
- **⑦ 玻璃三预设档**（用户字面裁决「通透/均衡/浓郁」）：`GlassMaterialPreset` 乘算因子表
  （BALANCED 全 1.0 = W125 现值零回归）+ coerce 安全区间；`GlassMaterials.of()` 唯一出口乘算；
  `GlassPresetOverride` 进程级；`SettingsRepository.glassPreset`（DataStore）+ 设置页「外观」组 +
  SettingsViewModel 双写 + MainActivity 启动读回；veil 参数族随档（blurK/alphaK）。
- **批E W125 外审小件**：`veilBudgetAllows` 升 internal + `VeilBudgetAllowsTest` 六态；
  `ProgressiveVeilFalloffTest` 表驱动 5 条；⑤ KDoc「60fps 逐帧实测」→「探路阶段实测」（P3-3）。
  **P1-1 挂起窗口 + P2-1 三步互斥 ⛔ 本波不收**（涉 `ConversationOps` 500 顶格 + `SessionStore`
  互斥语义，独立成波），如实挂账。
- **④ 交互裁决登记（ⓓ→ⓐ，本波不实施）**：切 Tab 变两次点击可接受；面板展开后不自动收起可接受，
  但滑动对话框看上下文则自动收。
- **真机缺陷拦截一处**：① 二段 actions 三按钮挤压「完成」成省略号（截图实锤）→ compact padding +
  短文案 → 复测三按钮完整。
- **守卫两次真实承重**：G11 三方法超 120 → 拆方法（EndpointBadge / AttachMenu / SwitchConfirmDialog /
  AppearanceCard / ContextCard）；G10 feature-chat 超 10 → KDoc 压缩至 3518/3520（余 2）。
- **派单纪律实况**：三席派单全部 429 零落盘 ⇒ W118 纪律，主理人接手全部实现；越界成员「按钮拆分」
  系列写入经**用户人工指令「恢复源码及不改」**还原（diff 仓外存档，不入仓）。

## ③ 已裁决常量与判据谱系

- **三预设档因子（本波裁决 = 用户字面「三个预设档（通透/均衡/浓郁）」）**：BALANCED 全 1.0；
  通透 blur×0.7 / refraction×1.25 / alpha×0.8 / border×0.9；浓郁 blur×1.35 / refraction×0.85 /
  alpha×1.25 / border×1.1。coerce：blur 1..24dp、refraction 8..64dp、alpha 0.05..0.92、border 0.1..1。
  首版真机标定值，可随用户反馈微调（因子表集中一处）。
- **veil 随档**：blurK / alphaK 乘算；VeilHeight 几何不乘。
- **判据谱系**：`LiquidPopupTest` 7（contentAlpha 端点/单调/中点、弹簧欠阻尼/刚度差、先行量、收回
  Tween）｜`LiquidDrawerShellTest` 9（blurProgress NaN 兜 0 同语义、isOpen 过半、scrim 渐入、拖拽
  钳制、宽度重锚、时长区间）｜`VeilBudgetAllowsTest` 6（六态边界）｜`ProgressiveVeilFalloffTest` 5
  （端点/斜率/中点/单调/钳制）。绘制/动画形态由真机判据负责，不冒充自动判据。

## ④ 证据与制品

| 件 | 内容 |
|---|---|
| `g1_archguard_w126.txt` | arch-guard PASS ok=28 vacuous=1 violation=0 fault=0；**45562/46000（余 438）**；feature-chat 3518/3520（余 2） |
| `g3_fulltest_w126.txt` | **1172/0/0/0**（EXPECTED_TESTS '1172' 同笔；+27 归因） |
| `g6_selftest_w126.txt` | **52/52 PASS**（独占） |
| `g4_build_w126.txt` | BUILD SUCCESSFUL；APK **71043048** B；`962fda91…c3022582`；装机 sha256 逐字节一致 |
| `g5_device_w126.txt` | 全行使清单（①⑦③② + 覆盖层模糊）+ journal 尾 6 行（形态安全）+ 未决如实 |
| `g2_w55_w126.txt` / `g7_secretgate_w126.txt` | 22 认领持平；三路 0（scanned=2131） |
| `g10_python_tests_w126.txt` | **203**（持平） |
| `verify_manifests_w126.txt` | manifests=68 rows=876 rc=0（W126 MANIFEST 19 rows 入链） |
| `g9_funcshare_w126.txt` | 新增行分类 **960/1349 = 71.2%** ✅ |
| `shot_w126_*.png` ×8 | 脱敏截图（端点名非端点标识；无本机路径/凭据/账号字段） |
| `MANIFEST_w126.txt` | 逐件 sha256（文本 LF 归一 / 二进制原始字节） |

## ⑤ 外审意见回执

- W125 四份外审（功能层）本波收口：P2-2 / P3-5（veil 判据）、P3-3（KDoc 订正）✅；
  P1-1 挂起窗口 + P2-1 三步互斥 ⛔ 如实挂账（独立成波，判据补强以生产修复为前提）；
  P3-1（② 未行使）✅ 本波补课大部分正控（「点外收起」未决留 W127）；
  P3-2（⑤ 逐帧实测）维持未做（如实）；P3-4（面积守卫不对称）未动（沿 W125 登记）。
- 治理层问题按用户字面未审、未代裁。
