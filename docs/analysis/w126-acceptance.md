# W126 验收物 — UI 大改波（结构改动批）+ W125 外审功能小件收口

## 一、功能验收（本波主体）

| 项 | 判据 | 结论 |
|---|---|---|
| **⑩ LiquidPopup** | 锚点 blob 双轴弹簧展开（纵向先行 40ms / 欠阻尼 0.7 过冲 / 横向追赶）+ 内容 late-fade（smoothstep，0.35 起）+ reduceMotion 跳变 + 点外收起；`LiquidPopupTest` 7 条表驱动（contentAlpha 端点/单调/中点、弹簧欠阻尼/刚度差、先行量区间、收回 Tween 端点） | ✅ 代码 + 判据全绿；⛔ **blob 动画真机逐帧判据未做**（组件本波无调用方——探路件顺序依赖 ⑩ 先落、①② 接线后续波，如实登记） |
| **⑩ stretch AGSL** | `stretch_effect.recovered.frag`（Flutter 官方 Apache-2.0）近逐字翻译：`sampler2D`→`shader`、`texture()`→`eval()`、`main` 签名；`u_max_stretch_intensity` 恢复源未参与运算如实保留声明；minSdk 31 < 33 走 `isRuntimeShaderSupported()` 门控降级（复用 liquid public 谓词，不造第二套） | ✅ 移植 + 门控；⛔ 真机 shader 编译正控未行使（无调用方） |
| **① 端点抽屉两段式** | 一段：4 端点 + 选中态；切换走 **W7 守卫**（`evaluateSwitch` + `sessionFootprint`，BLOCKED 拦 / CONFIRM 二次确认——与 `SettingsViewModel.guardSwitch` 同构不复制状态机）。二段：思考强度只读回显（`carriesEffort()` false 置灰说明，编辑留设置页）+ 上下文档位 6 档（G6 镜像 presets）。入口：输入栏下角徽标四层穿参 | ✅ **真机全链**：徽标 / 一段 / 二段 / 128K 切换写盘（设置页回读一致）/ **「完成」挤压缺陷真机拦截并当场修复复测** |
| **③ 自绘抽屉壳** | M3 `ModalNavigationDrawer` → `LiquidDrawerShell`：220ms ease（v3 蓝本无过冲）+ `detectHorizontalDragGestures` 跟手 + scrim 随进度渐入 + `withFrameNanos` 逐帧回写 offset（模糊进度逐帧跟随）+ `animGen` 防叠加；`blurProgress` 与旧壳 **NaN 兜 0 逐字节同语义**；AppScaffold 换壳净 −6 行 | ✅ 代码 + `LiquidDrawerShellTest` 9 条 + 真机打开态/scrim/关闭；⚠️ 动画中间帧未捕到（screencap 时序，如实） |
| **⑦ 玻璃三预设档** | `GlassMaterialPreset` 乘算因子表（BALANCED 全 1.0 = W125 现值**零回归**；通透 blur×0.7/refraction×1.25/alpha×0.8；浓郁 ×1.35/×0.85/×1.25）+ coerce 安全区间；`GlassMaterials.of()` **唯一出口**乘算（调用点零改动）；`GlassPresetOverride` 进程级（`GlassBackdropBlurOverride` 同款结构）；SettingsRepository `glassPreset`（DataStore）+ 设置页「外观」GlassCard + GlassSegmented 三档 + SettingsViewModel 双写 + MainActivity 启动读回；veil 随档（blurK/alphaK） | ✅ **真机全链**：三档切换 / 默认 BALANCED / **重启后持久档保持（读回链路）** / 全局生效 / veil 随档对比（浓郁雾化明显、通透减弱） |
| **② 真机行使补课** | W125 未验面：`/` 触发 → 面板在输入框**上方**弹出（offset 设计实证）→ 5 项列表 → 选中回填 `@notes-organizer` → IME 弹着面板层级正确 → 面板可关闭 | ✅ 大部分正控；⚠️ **「点外收起」未获决定性正控**（tap 三次均命中面板项触发选中；外部点击 dismiss 路径留 W127 精确构造） |
| **P2-2/P3-5 判据** | `veilBudgetAllows` 升 internal + `VeilBudgetAllowsTest` 六态（零/未知、4096 恰好/越界、400 万恰好/越界、典型视口）；三处同源 KDoc 注记 | ✅ |
| **P2-2 FalloffCurve 判据** | `ProgressiveVeilFalloffTest` 表驱动（端点 1/0、两端斜率 ~0、中点 0.5、9 采样单调、越界钳制）；绘制合成形态仍由真机像素判据负责 | ✅ |
| **P3-3 KDoc 订正** | ⑤「60fps 逐帧实测」→「探路阶段实测」，改后两轴对称性未经高速录屏复测如实注记 | ✅ |
| **P1-1 挂起窗口 + P2-1 三步互斥** | — | ⛔ **本波不收（如实挂账）**：涉 `ConversationOps` 500 顶格 + `SessionStore` 互斥语义重排，独立成波；判据补强以生产修复为前提，不冒进 |
| ④ 交互裁决登记 | 「切 Tab 变两次点击可接受」+「面板展开后不自动收起可接受但滑动对话框看上下文则自动收」 | ✅ **只登记不实施**（W127+ 三前置未完成），落台账 ⓓ→ⓐ |

## 二、常驻八件表（权威面 = 派单卡 §〇 = 本表 = 交接 §五 = 台账 W126 段）

| # | 事项 | 终态 |
|---|---|---|
| 1 | 行数 46000 冻结 | **45562/46000（余 438）**；`feature-chat` **3518/3520（余 2）**、`core-design` 8570/12600、`core-overlay` 722/900、`AppScaffold.kt` 341/350（余 9） |
| 2 | tip run 递归死结 | W125 tip `952014a` 双 run（Build `49281575534` / Secret `49281575495` 全绿）本波首笔补登；本波 tip 由 W127 首笔补 |
| 3 | 销账三件套 | 维持挂账、零销账 |
| 4 | 隐私历史重写 | 不动、不 force-push；截图脱敏入仓 |
| 5 | 分支隔离新语义（A5） | 未动 |
| 6 | g6 纸 head↔树绑定 | ⑩ attestation + 仓外真值源延续；收尾批 CI 全量对账 |
| 7 | 方向 2 剩余口径 | 本波新增行分类 **960/1349 = 71.2%** ✅；累计 ⚠️（周期/截止波/补救仍待字面） |
| 8 | UI 大改放行门禁 | ⛔（A–E 未核销）——**用户显式越过**（路径 B，W125 同款续用） |

## 三、数字面（全部证据件实取）

| 闸 | 实测 | 件 |
|---|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0；**45562/46000** | `g1` |
| fulltest | **1172/0/0/0**（+27：LiquidPopupTest 7 / LiquidDrawerShellTest 9 / VeilBudgetAllowsTest 6 / ProgressiveVeilFalloffTest 5） | `g3` |
| selftest | **52/52 PASS**（独占） | `g6` |
| 编译/装机 | BUILD SUCCESSFUL；APK **71043048** B；`962fda91…c3022582`；装机 sha256 逐字节一致 | `g4` |
| w55 / w46 | 22 认领持平；三路 0（scanned=2131） | `g2` / `g7` |
| Python | **203**（持平） | `g10` |
| verify | manifests=68 rows=876 rc=0（W126 MANIFEST 19 rows 入链） | `verify` |
| 功能占比 | 新增行 **960/1349 = 71.2%** ✅ | `g9` |

## 四、守卫真实承重（本波两次拦下）

1. **G11 方法体积**：ChatInputBar 158 / ModelEndpointSheet 129 / SettingsScreen 145 超 120 ⇒ 拆 `EndpointBadge` / `AttachMenu` / `SwitchConfirmDialog` / `AppearanceCard` / `ContextCard`（**拆方法不是加注释**），复测全过。
2. **G10 模块顶**：feature-chat 3530 > 3520 ⇒ KDoc 压缩（行为零变更）至 **3518/3520（余 2）**。

## 五、未行使面（如实，全部不冒充）

- ⑩ `LiquidPopup` / `StretchRuntimeShader` 本波无调用方：blob 逐帧、shader 编译正控、边缘拉伸折射均未行使（基建先行，接线留后续波）。
- ② 「点面板外收起」未获决定性正控；⑤ 两轴对称性未高速录屏复测；抽屉动画中间帧未捕到；`frozen=true` / 平板拦截 / IME 下 veil 几何沿 W125 未测面维持。
- P1-1 挂起窗口 + P2-1 三步互斥 ⛔ 挂账（独立成波）。
- 玻璃极端档因子为首版真机标定值，可随用户反馈微调（因子表集中 `GlassMaterialPreset` 一处）。
