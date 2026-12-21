# W126 派单卡 — UI 大改波（结构改动批）+ W125 外审功能小件收口

> **波次定性**：用户字面「读取记忆及上波 handoff……现在启动 W126 UI大改波（已探路）；老规矩 W125 的外审报告（四份），忽略上一次的治理层问题（已告知外审），现在专注于 UI 改造；切 Tab 变两次点击可接受，面板展开后不自动收起可接受但滑动对话框看上下文则自动收，玻璃参数使用三个预设档可供调节（通透/均衡/浓郁）；老规矩进行本地功能 adb 调试（工作空间里编译工具），UI 可边视觉看边改准确；老规矩推仓库及 CI 构建……回灌脱敏（现在可进行截图与回灌脱敏截图）deviceLogTail 以及脱敏截图，不回灌整段 logcat，不回灌凭据/未打码账号字段。收尾契约验收物」。
> **本波 = UI 结构批**：探路件 W126 结构批三件（⑩ LiquidPopup + stretch AGSL / ① 端点抽屉两段式 / ③ 抽屉动画自绘壳）+ 用户字面裁决的 ⑦ 玻璃三预设档 + W125 外审功能小件（判据 + KDoc）。
> **BASE = `952014a`（W125 收尾批）**。src/main .kt 新增 **+1349 / 删除 −205 / 净增 +1144**（arch-guard 口径 45562/46000），`@Test` 1145 → **1172**（+27），Python 单测 **203**（持平）。
> 三术语：BASE = `952014a` / 代码树 = 主批 commit（收尾批回填 Build 绿 run）/ 最终证据树 = 收尾批 commit。

## 〇、常驻八件表（权威面 = 本表 = 验收物 §二 = 交接 §五 = 台账 W126 段）

| # | 事项 | 终态 | 本波处置 |
|---|---|---|---|
| 1 | 行数 46000 冻结（绝对硬顶） | 触顶只拆不拓 | **45562/46000（余 438）**；本波 .kt 净增 +1144（新增 +1349 / 删除 −205）；`feature-chat` **3518/3520（余 2）**、`core-design` 8570/12600、`core-overlay` 722/900；`AppScaffold.kt` 341/350（余 9） |
| 2 | tip run 递归死结 | 执行口径维持 | W125 tip `952014a` 双 run（Build `49281575534` / Secret `49281575495` 全绿）本波首笔补登（w105 §五）；本波 tip 由 W127 首笔补 |
| 3 | 销账三件套 | 呈字面、不代裁 | 维持挂账、零销账 |
| 4 | 隐私历史重写 | 三选项待裁 | 不动、不 force-push；本波截图脱敏入仓 |
| 5 | 分支隔离新语义（A5） | 呈字面、不代裁 | 未动 |
| 6 | g6 纸 head↔树绑定 | ⑩ attestation + 仓外真值源延续 | 收尾批 CI 全量对账 |
| 7 | 方向 2 剩余口径 | 功能波 | 本波新增行分类 **960/1349 = 71.2%** ✅（本波 ≥70% 达标）；累计口径仍 ⚠️（周期/截止波/补救待字面，不代裁） |
| 8 | UI 大改放行门禁 | ⛔（A–E 未核销） | **用户显式越过**（路径 B，W125 同款形态续用）；不等于 A–E 核销 |

## 一、用户已给字面 → 执行

| 方向项 | 用户字面 | 执行 |
|---|---|---|
| UI 结构批 | 「现在启动 W126 UI大改波（已探路）」 | ⑩ + ① + ③ 落地；② 沿用 W125 过渡版（本波补真机行使）；**⑩ 为基建、本波无调用方**（探路件顺序依赖，接线留后续波，如实登记） |
| 交互裁决 | 「切 Tab 变两次点击可接受，面板展开后不自动收起可接受但滑动对话框看上下文则自动收」 | ④（W127+ 三前置未完成）**只登记裁决不实施**，落台账 ⓓ→ⓐ |
| 玻璃三预设档 | 「玻璃参数使用三个预设档可供调节（通透/均衡/浓郁）」 | ⑦ 全落地（乘算因子 + DataStore 持久 + 设置页外观组 + veil 随档） |
| 外审 | 「老规矩 W125 的外审报告（四份）」「忽略上一次的治理层问题」 | 功能小件收口：P2-2/P3-5 判据、P3-3 KDoc 订正；**P1-1 挂起窗口 + P2-1 三步互斥 ⛔ 不收**（涉 ConversationOps 500 顶格 + SessionStore 互斥语义，独立成波），如实挂账 |
| 真机 | 「老规矩进行本地功能 adb 调试，UI 可边视觉看边改准确」 | 装机身份核验 + 全行使清单（§三）+ **真机缺陷拦截一处并当场修复** |
| 推送 | 「老规矩推仓库及 CI 构建」 | 主批 + 收尾批 + release spec 资产（主批前上传） |
| 收尾 | 「收尾契约验收物」 | index 五段 + 三术语 |
| 隐私 | 「回灌脱敏（现在可进行截图与回灌脱敏截图）deviceLogTail 以及脱敏截图，不回灌整段 logcat，不回灌凭据/未打码账号字段」 | 截图 8 张脱敏入仓；deviceLogTail 6 行（journal 形态安全）；未回灌整段 logcat / 凭据 / 未打码账号字段 |

## 二、批结构（每批一套可验证面）

| 批 | 内容 | 净增 | 关键判据 |
|---|---|---|---|
| 批A | ⑩ `LiquidPopup` blob 双轴弹簧组件 + `stretch_effect` AGSL 移植（`StretchRuntimeShader`） | +316 | `LiquidPopupTest` 7 条表驱动（contentAlpha 端点/单调/中点、弹簧欠阻尼/刚度差、先行量、收回 Tween）；shader 门控降级（minSdk 31 < 33） |
| 批B | ① `ModelEndpointSheet` 两段式（端点列表 / 模型配置）+ 入口徽标四层穿参 + ChatRoute 拆分 | +482 | W7 切换守卫复用（evaluateSwitch + sessionFootprint，BLOCKED 拦 / CONFIRM 二次确认）；思考强度置灰策略；G6 presets 镜像注释同源 |
| 批C | ③ `LiquidDrawerShell` 自绘抽屉壳（220ms ease + 跟手 + scrim 渐入）+ AppScaffold 换壳 | +216（AppScaffold −6） | `LiquidDrawerShellTest` 9 条（blurProgress NaN 兜 0 同语义、isOpen 过半、scrim 渐入、拖拽钳制、宽度重锚、时长区间） |
| 批D | ⑦ `GlassMaterialPreset` 三预设档（乘算因子 + coerce）+ SettingsRepository 持久 + 设置页外观组 + veil 随档 | +204 | BALANCED 全 1.0 = W125 现值零回归；`GlassMaterials.of()` 唯一出口乘算；DataStore 读回灌 override |
| 批E | W125 外审小件：veilBudgetAllows 升 internal + 六态判据、FalloffCurve 表驱动、⑤ KDoc 订正 + G11 拆方法 + G10 压缩 | +63 / −205 | `VeilBudgetAllowsTest` 6 条、`ProgressiveVeilFalloffTest` 5 条 |

## 三、真机行使（装机身份核验后）

| 项 | 结果 |
|---|---|
| ① 端点徽标 + 两段抽屉 | ✅ 徽标渲染 / 一段 4 端点选中态 / 二段思考强度置灰 + 6 档位 / 128K 切换写盘（设置页回读一致） |
| ① 真机缺陷拦截 | ✅ 二段 actions 三按钮挤压「完成」成省略号（截图实锤）→ compact padding + 短文案 → 复测完整 |
| ⑦ 三预设档 | ✅ 外观组三档 / 默认 BALANCED / 切浓郁全局生效 / **重启后持久档保持（DataStore 读回链路）** / 通透对比 |
| ⑦ veil 随档 | ✅ 浓郁档底部雾化带明显、通透档减弱（设置页页签上缘对比） |
| ③ 自绘抽屉 | ✅ 打开态 + scrim 渐入 + 内容完整 + 点 scrim 关闭 |
| ② 补课（W125 未验面） | ✅ `/` 触发面板在输入框上方弹出（offset 设计实证）/ 5 项列表 / 选中回填 / IME 层级正确 / 面板可关闭；⚠️ 「点外收起」未获决定性正控（tap 均命中面板项），留 W127 精确构造 |
| 覆盖层深度模糊 | ✅ sheet 开时背景糊化 + scrim（overlayBlurRadius 链路） |

## 四、派单纪律（实际执行）

- 本波三席派单（solution-strategist / android-developer / android-developer-c）**全部 429 零落盘**（7-40 分钟）⇒ W118 纪律生效，主理人接手全部实现；期间**越界成员**写入 GlassTopBar / ChatTopBar / LiquidDialog「按钮拆分」系列改动（有理有据但不在批结构），经**用户人工指令**「恢复源码及不改」后还原，diff 存档 `_scratch/w126/discarded-topbar-member.diff`（不入仓）。成员产物曾混入 `_w125-ui-probe/discarded-w126-misdispatch/`（仓外），主理人文件经该目录两次恢复。
- 行数闸门两次拦下（G11 三方法超 120 → 拆 EndpointBadge/AttachMenu/SwitchConfirmDialog/AppearanceContextCard；G10 feature-chat 超 10 → KDoc 压缩 3518/3520）——**拆方法不是加注释**，守卫真实承重。

## 五、判据与证据（`evidence/raw/w126/`）

| 闸 | 结果 | 件 |
|---|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0；**45562/46000（余 438）** | `g1` |
| fulltest | **1172/0/0/0**（EXPECTED_TESTS '1172' 同笔） | `g3` |
| selftest | **52/52 PASS**（独占） | `g6` |
| 编译 | BUILD SUCCESSFUL；APK **71043048** B；`962fda91…c3022582`；装机逐字节一致 | `g4` |
| w55 / w46 | 22 认领持平；三路 0（scanned=2131） | `g2` / `g7` |
| verify | manifests=68 rows=876 rc=0（W126 MANIFEST 19 rows 入链） | `verify` |
| 对账 / Python | 见 numbers.json（8 checks）；**203** | `g10` |
| 功能占比 | 新增行分类 **960/1349 = 71.2%** ✅ | `g9` |
| 真机 | 8 张脱敏截图 + journal 6 行 + 行使清单 | `g5` |

## 六、push 结构与三术语

主批（批A-E 代码 + 证据 + 派单卡 + 验收物 + 台账段 + index + numbers + build.yml 常量）→ 收尾批（绿纸 + spec 指纹回填）。
**承接链（⑯-c）**：本波 index `prev_final_evidence_tree` = BASE = `952014a`（W125 收尾批，双 run 全绿）。
真值清单节律：主批推送前 emit + 上传 release `spec-w126` 资产 → 各批 CI 各对账一次。
契约㉒：W125 tip 双 run 本波首笔补登；本波 tip 由 W127 首笔补。

## 七、未完成（如实）与边界

- **P1-1 挂起窗口 + P2-1 SessionStore 三步互斥 ⛔ 本波不收**（涉 `ConversationOps` 500 顶格 + `SessionStore` 互斥语义重排，独立成波；判据补强以生产修复为前提，不冒进）。
- ② 「点面板外收起」未获决定性正控（如实）；⑤ 回弹两轴对称性仍未高速录屏复测；⑩ blob 动画真机逐帧判据随接线波；抽屉动画中间帧未捕到。
- ⑩ `LiquidPopup` 基建无调用方（探路件顺序依赖），接线留后续波。
- ① 思考强度档位编辑留设置页（端点级配置，本波只读回显 + 置灰说明）；上下文档位 presets 与设置页 G6 镜像（注释同源）。
- 玻璃三预设档的极端档参数（通透/浓郁的乘算因子）为首版真机标定值，可随用户观感反馈微调（因子表集中一处）。
- ≥70% 累计核算周期 / 截止波 / 补救仍待字面（本波 71.2% 达标，累计不代裁）。

## 八、边界与守恒

- 模块 22（`core-chat-history` 计入）、零新增 G 编号 / CI job / Gradle 模块 / 挂账号；台账状态列零动；段 100 → 101；零销账。
- `LINE_CAPS` 与 caps 锚未动；`TOTAL_LINE_CAP=46000` 未动。
- `MANIFEST_w105–w125` 锁件不回改。
- 隐私：截图脱敏入仓（端点名非端点标识；无本机路径/凭据/账号字段——MSYS 路径转换事故产生的含路径截图未入仓）；未回灌整段 logcat；deviceLogTail 6 行 journal 形态；PAT 只活在 shell 一次性。
- 交接正文零复合挂账编号（中文段位表述）。

## 九、交外审制品

**唯一入口 = 仓内 `evidence/raw/w126/index.md`**（五段形态）。不含：会话历史 / 凭据 / 账号字段 / 端点标识 / 设备型号 / 本机路径 / 整段 logcat /「建议下一链做什么」。
