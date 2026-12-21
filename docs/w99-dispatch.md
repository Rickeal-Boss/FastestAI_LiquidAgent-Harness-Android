# W99 派单卡 — 大改波（可拆多小波）：诊断出口 B · 模式轴 · 会话沙箱 · 提示词快照

> 基线 `main c9397dd`（W98 批Q tip）；W98 最终交付锚 `265a692`（Build `47655149927` + Secret `47655149932` 双绿）。
> 本波性质：**大改波第一段**。用户字面「可拆为多个小波做；MCP 暂不测试；改完暂不本地编译，直接推仓库及 CI 构建直至全绿；不做真机波，停于外部审查」。
> 判定四态 ✅/⚠️/⛔/⛔vacuous。**未触发 ≠ 通过；无本地编译 ⇒ 编译与单测结论只以 CI 为准。**

## 〇、主理人裁决（吸收外审后的方向）

| # | 分歧 / 建议 | 裁决 | 根因 |
|---|---|---|---|
| 裁1 | 是否先拆 `core-context` / `ContextBudget` / `GenerationRound` 再开功能车 | **本波不拆**（进程内判据：W99 全部落点不写这三个文件） | 拆包的必要性由「要改它」触发。压缩路线（B+ 六段 / ③④ 接线）本波不接，硬拆只增加回归面。真接线时再按 W98 派单卡不可选前置执行 |
| 裁2 | `feature-settings` 余量（实测 3497/3500） | **本波不向该模块加行**：诊断入口与开关已用掉 45 行余量；审批开关改落 `feature-tools` | 余 3 行 = 任何新行都撞 G10。下沉 MCP 两屏是「端点管理 UI 开关」的前置，该开关本波不做 |
| 裁3 | 证据主数字（W98 交接/验收/台账写 40867/2972） | **以实算 40871 / 2976 为准**，W99 全部容量按实算；W98 历史数字不回改，只在 W99 段写订正关系 | 三处相等 = 三处同源抄错（契约⑯原文要求「以机器输出为锚」）。W96 的 1588 同理标「时点」 |
| 裁4 | `intent` 是否本波改活判据 | **不改**：③④ 永久未接线，② 的时点快照不产生用户可见错误；改 `ContextBudget` 会撞 398/400 | 先拆后改；改动收益（账行语义）低于顶格风险 |
| 裁5 | 「永久 `NOT WIRED`」措辞 | 保留「永久」，**但补一句边界**：解锁点是压缩链路真接线，不是「拆包」本身 | 外审指出「永久」与「拆包」矛盾；正确表述是「本波不设码，因为设码就是恒不命中」 |
| 裁6 | 任务列表 / 顶栏弹窗 / 发送队列 / Markdown / tok/s / 前台服务 | **不进 W99**，具名截止波见 §四 | 前三项是交互与视觉波（W101 主题）；后三项依赖真机实测（本波无真机）。写进 W99 会得到「代码在、判据未行使」的假绿 |
| 裁7 | 外审点名的两条脚本判据缺陷（`check-row` 子串匹配、`DBLSEP` 双斜杠 URL 误命中） | **本波修**（随车小改，各配探针） | 两者都是「判据会误判」而非「判据缺失」，越晚修越贵 |
| 裁8 | W98 绿纸在脏树生成 / `ci_runs` 未跟到最终锚 | **W99 段只声明关系**；本波自证据纸一律带 `head`+`dirty`、代码批后干净树重跑 | 契约㉒ 已改「最后一批 tip 同波声明」；重生成 W98 纸属于回改冻结件，不做 |

## 一、本波批次（同一波内顺序执行，每批独立提交）

| 批 | 内容 | 出口判据 |
|---|---|---|
| **A** | 诊断出口 B：采集开关（守卫落 `AgentLogFileStore.appendBlocking`）+ 生成器（保留期 2 天 / 形态校验前移 / 元信息 allowlist 六字段）+ 固定名覆盖写 + 预览页（提醒先于导出）+ 独立 `<files-path>` + 备份排除同步 | 开关关后零落盘；自由文本行不进产物；固定名不追加；两棵子树措辞三处同步 |
| **B** | 模式轴（Ask / Plan / Agent）+ 四工具白名单（工作区完全读写） | Ask 与 Plan 不下发写类工具；白名单外仍走审批；超时仍 Deny；不改工具静态标志 |
| **C** | 会话身份持久化 + 每会话沙箱 + 分支共享 + `memory.md` 落沙箱 | 切会话后工具写新根；跨 sid 分享失败；分支 = 新 conversationId + 同 sandboxId + 全新上下文 |
| **D** | 提示词模板 / 会话快照二分 + 二级页 + `/compact [focus]` 接线 | 当前会话改模板 ⇒ system 逐字节不变；新会话取新版；恢复默认 == 常量 |
| **E** | `plan_set` / `plan_update` 工具 + progress 状态块（五格） | 删生产者 ⇒ 归约器用例必红；穷尽 `when` 强制改归约器 |
| **F** | `skill_create` 工具 + 自由添加 skill（校验器补 `\` / `%2e` / NUL / 盘符） | 越界 entry 落盘前被拒；写类工具走审批 |
| **G** | 证据件 + 台账 W99 段 + 交接 + 验收物 + CI 表 | 四闸门纸带 `head`+`dirty`；数字单源 |

## 二、用户 UI 参照（只记形态，不入仓图片）

| 图 | 形态读数 | 归属 |
|---|---|---|
| 设置·Markdown 行 | 副标题「关闭时按纯文本显示（现役行为）」 | 确认根因 = 默认 false + 流式恒纯文本，不是链路缺失（W100） |
| 记忆空态 | 「模型还没有写入任何长期记忆」 | 空态不是未实现（C 批改存储形态后同页不变） |
| 技能页 | 两条 asset skill + 开关，**无新建入口** | F 批的自由创建入口落此页 |
| 端点编辑·思考档 | 低/中已选/高/超高/极致 + 「允许关闭思考」 | 档位已完整，C 批不动；顶栏快捷弹窗归 W101 |
| 对话顶栏红框 | 红框 = 模型名 subtitle（纯文本，无点击面） | ③ 的落点确认；弹窗归 W101 |
| 队列示例 | 每行：拖动柄 / 立即发送 / 编辑 / 删除 | ① 语义基准；UI 归 W101 |

## 三、守恒与冻结

- 零新增 G 编号 / CI job / Gradle 模块 / 挂账号；`LINE_CAPS` 与 `TOTAL_LINE_CAP 42500` 不动。
- 台账状态列零动（216 / 53 / 153 / 10），段 73 → 74。
- 容量（实算，落笔前以 `arch-guard` 重核）：全仓 40871 → 本波逐批增量见各批；`app` 1593/1600、`feature-settings` 3497/3500 已近顶 —— **两模块本波不再加行**。
- `EXPECTED_TESTS` 随具名用例同提交对账（W98 1002 → 批A 1011）；`EXPECTED_CLAIMS 19` 不变。

## 四、不進 W99 的项（具名截止波 + 到点值）

| 项 | 截止波 | 到点值 |
|---|---|---|
| 发送队列（编辑 / 立即发送 / 移序） | W101 | UI 与交互波；队列模型可先行落 `core-chat-state` |
| 顶栏红框弹窗（端点 / 思考档 / 窗口） | W101 | 复用 `SwitchGuard`，BLOCKED 二次确认 |
| 左下角可展开任务列表 | W101 | 消费 E 批 `PlanUpdated` |
| Markdown 渲染「没生效」 | W100 | 默认值 + 流式分支定性，真机 `finish` 后截图 |
| 吐字速度 tok/s | W100 | 一个可判定式子 + 生产赋值点 |
| 后台 / 锁屏 + 运行结束通知 | W100 | 需真机生命周期与通知权限实测；本波无真机 |
| `core-context` 拆包 / 两处 398 文件拆文件 / `core-chat-state` 包名 | W100 | 真接线压缩路线时先拆 |
| 端点管理 UI 开关 | W100 | 先下沉 MCP 两屏腾 >48 行 |

## 五、CI 表（公开 API 四字段实取，本表即差集登记的锚）

| run id | workflow | status / conclusion / event | head | 归属 |
|---|---|---|---|---|
| `47655463992` | Secret scan | completed / success / push | `c9397dd` | W98 批Q tip（纯 `.md` ⇒ Build 0 run，契约㉒ 下一波声明） |
| `47667579018` | Secret scan | completed / success / push | `d89a61c` | W99 批A |
| `47667579051` | Build | completed / **failure** / push | `d89a61c` | W99 批A **真红**：证据清单步的差集抓到未登记的上一 tip run ⇒ 本卡 §五 补表（复现见 §五 注） |
| `47668241308` | Secret scan | completed / success / push | `26efd97` | W99 派单卡（纯 `.md` ⇒ Build 0 run） |
| `47670819744` | Secret scan | completed / success / push | `173eae5` | W99 批B |
| `47670819666` | Build | completed / **failure** / push | `173eae5` | W99 批B **真红**：差集 `UNREGISTERED_RUN 47668241308`；Assemble / Lint / Arch guard / Secret 四 job success |
| `47672145912` | Build | completed / **success** / push | `3c22f2d` | **W99 全绿锚（批A+B+证据+文档）**：五 job 全 success（Unit tests 实跑 1021/0/0/0） |
| `47672145976` | Secret scan | completed / success / push | `3c22f2d` | 同 head 双绿 |
| `47672802742` | Build | completed / success / push | `0e67b3c` | 补正件（fulltest 证据 + 绿纸重生成）：五 job 全 success |
| `47672802814` | Secret scan | completed / success / push | `0e67b3c` | 同 head 双绿 |

> 波内真红如实登记：批A 的 Build 红不是编译错（Assemble Debug / Lint / Arch guard 均 success，
> Unit tests 只红在 `Verify evidence manifests` 的差集步），根因 = 上一 tip 的 run 未在本波文档登记；
> 本卡即为补登记件。**不写成「流程噪声」**。
>
> 契约㉒ 说明：本卡自身 tip（最后一批提交）的 run 由**下一波首推补登记**；下一波首推前，
> 必须把该 tip 的 Build / Secret run id 补进本表，否则差集步会以 `UNREGISTERED_RUN` 判红（本波两次真红即此形态）。
>
> 复现证据（CI job 日志原文，`:app` 未改口径）：`UNREGISTERED_RUN 47655463992` /
> `summary: run_ids=1 unregistered=1 rc=1` ⇒ `##[error]Process completed with exit code 1`。
> 本地同口径复跑 `python3 -m unittest discover -s scripts/tests`（72 OK）、`verify-manifests`（40/562/561 OK rc=0）、
> `register_late_anchor --verify-all`（33/33 rc=0）均绿 ⇒ 红点唯一定位在差集录入，不是代码或证据损坏。

## 六、边界

- 不触发 `release.yml`；发版时点仍无具名位置（待用户字面）。
- MCP 端到端 ⛔vacuous（用户明示不测）；1M 满窗真压与内核级 400 真机面维持永久边界。
- 本波**不做真机波**：设备侧行为（预览页渲染、分享面板、沙箱切换）一律写「未行使」，不得写成通过。
- 本波**不本地编译**：Kotlin 编译与 1002+ 单测结论只以 CI 为准；`arch-guard` 是纯静态脚本，照跑。
- 隐私：截图 / 端点标识 / 设备型号 / 凭据 / 整段 logcat 零入仓；UI 参照只记形态。
