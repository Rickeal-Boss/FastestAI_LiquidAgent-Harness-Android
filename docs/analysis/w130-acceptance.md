# W130 验收物 — UI 大改波合并（E/F/G/H 四线合并 + merge 订正 + 真机复验）

## 一、合并与订正验收

| 项 | 判据 | 结论 |
|---|---|---|
| 四线合并解冲突 | H→F→E→G 四批 `--no-ff` 合入 main；`build.yml` EXPECTED_TESTS 三次冲突按累加记法合并（1221+2=1223 → +11=1234 → +11=1245）；G/H 同源双落的硬顶扩容四文件取 G 版 | ✅ `git log` 四批提交在链；冲突零残留（merge 后全文扫 `<<<<<<<` 零命中） |
| pop 返回方向订正 | `popEnter`/`popExit` 删 `-slideDirection(` 双重取负；四处转场各读一次 `slideDirection` | ✅ 源码形态判据 + 真机返回链（设置 → 对话）方向正确 |
| 坞「选完即收」订正 | `shouldAutoExpand` 增 `dockActive` 参；点选切页同帧不重触发展开 | ✅ 负控判据 + 真机：坞展开态点「设置」⇒ 同帧收起不重开 |
| 历史纸 fixture 漂移同步 | G10 CASE 描述 46000→49999 的单行漂移在测试内同步（锚守卫），锁件纸不回改 | ✅ Python **203** 条全绿 |

## 二、常驻八件表（权威面 = 派单卡 §〇 = 本表 = 交接 §五 = 台账 W130 段）

| # | 事项 | 终态 |
|---|---|---|
| 1 | 行数硬顶 | **46225/49999（余 3774）**；app 1600/1600、core-design 9129/12600、core-design-liquid 4343/4400、core-overlay 725/900、feature-chat 3477/3520、feature-settings 3278/3500、core-chat-state 1417/1500；相对 BASE 净增 +374（+453 / −79） |
| 2 | tip run 递归死结 | W129 收尾批 `58a87f6` 双 run（Build `49607893405` / Secret `49607893680`，均 success）本波主批补登；本波收尾批含 evidence ⇒ 主批 tip 双 run 收尾批同波登记；本波收尾批 tip run 由 W131 首笔补登 |
| 3 | 销账三件套 | 维持挂账、零销账 |
| 4 | 隐私历史重写 | 不动、不 force-push；截图 7 张裁切脱敏入仓 |
| 5 | 分支隔离新语义（A5） | 未动 |
| 6 | g6 纸 head↔树绑定 | 主批 head=BASE `58a87f6` / commit=pending；收尾批回填主批 sha + 终态绿纸；CI 全量对账 |
| 7 | 方向 2 剩余口径 | 功能占比 **242/453 = 53.4%** ⚠️（<70%：KDoc 密集件拉高分母，逐波如实登记）；累计 ⚠️ 待字面 |
| 8 | UI 大改放行门禁 | 用户字面显式（暂时）越过（2026-12-16 ⓐ 形态登记，非清账）；A–E 核销状态不变 |

## 三、数字面（全部证据件实取）

| 闸 | 实测 | 件 |
|---|---|---|
| arch-guard | PASS ok=28 vacuous=1 violation=0 fault=0；**46225/49999** | `g1` |
| fulltest | **1247/0/0/0**（+2：pop 双重取反 1 / 坞 active 不重开 1） | `g3` |
| selftest | **52/52 PASS**（独占；BASE 克隆 + 工作树内容） | `g6` |
| 编译/装机 | BUILD SUCCESSFUL；APK **71141056** B；`bbcec6c17ea47f1e9c77a52f0ad1e2a0837ed94b9e7bf27fd55ccb5dd8da108e`；装机逐字节一致 | `g4` |
| w55 / w46 | 22 认领持平；三路 0（scanned=2231） | `g2` / `g7` |
| verify | manifests=72 rows=952 rc=0 | `verify` |
| Python | **203** 条 | `g10` |
| 功能占比 | **242/453 = 53.4%** ⚠️ | `g9` |

**机器对账锚句（number-reconcile target 用）**：`arch-guard` PASS ok=28 vacuous=1 violation=0 fault=0。**46225/49999（余 3774）**；`fulltest` **1247/0/0/0**；selftest **52/52 PASS**（独占）；w46 三路 0（scanned=2231）；APK **71141056** B；Python **203** 条；功能占比 **53.4%**。

## 四、真机行使（7 张裁切脱敏截图）

- `shot_w130_settings_dock_collapsed.png`：设置页 + 坍收起（坞展开态点「设置」同帧收起 = 订正 2 生效；端点管理行已马赛克）。
- `shot_w130_chat_dock_expanded.png`：对话页 + 坞自动展开（设置页系统返回；端点副标题已马赛克）。
- `shot_w130_select_collapse_pair.jpg`：前后态对（左 f8 对话页坞展开 / 右 f16 设置页坞收起，两侧标识已马赛克）。
- `shot_w130_drawer_mid_reveal.png`：抽屉边缘拖动中段单帧（顶栏消隐中；端点副标题已马赛克）。
- `shot_w130_drawer_open.png`：抽屉全开态（本地工作区 / 新建对话 / 当前对话）。
- `shot_w130_settings_scrolled.png`：设置页滚动态（端点行已滚出屏幕，无标识）。
- `shot_w130_transition_sheet.jpg`：24 帧联系表（对话页坍缩 → 坞展开 → 设置页落位收起全链）。
- 未捕到 / 未行使（如实）：1:1 平移中段帧未捕到（设备端采样率慢于转场时长）；GlassTint 逐色相轮巡未做；端点管理/编辑页行使过但未入仓（含端点标识与 URL 字段）。
