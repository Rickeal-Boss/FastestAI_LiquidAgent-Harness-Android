# W91 验收物 — P0 端点标识底座 + 功能第一车：沙箱树状懒加载 / 系统分享 / 主页入口

> 基线 `main ba5e573`（W90 tip）。本波 = 四份 W90 外审 P0 收口 + 用户字面功能第一车（⑥ 树 / ④ 分享 / 主页入口）；①② 源码预览追认现役（零代码）。现役仓 `harness-v2`。
> 本件为外部审查团队的验收对照物；锚点一律指路到交接 §八 / 台账 W91 段（单一真值源，不复制三元组）。

## 一、交付清单（逐项三态：已交付 / 部分 / 未做）

| # | 项 | 状态 | 证据 |
|---|---|---|---|
| 1 | 端点标识 redact（W90 新写 12 处 + 端点 4 型号/provider 4 处） | 已交付 | 4 文件 diff；`check_endpoint_names --scope local` 0 命中；历史段不回改 |
| 2 | 行级双键白名单门禁（单源脚本） | 已交付 | `scripts/check_endpoint_names.py` + `fixtures/w91-endpoint-name-legacy-lines.txt`（1295 键 / 1354 命中行）；本地 w46 + CI secret-scan 同脚本 |
| 3 | 判据自证（逐词正控 / 哨兵负控 / 双键端到端 / 缺册 / 空扫） | 已交付 | `--selftest` GREEN；M1/M1b/M2/M3/M4 五变异全红（mutation_endpoint_names_red_w91.txt） |
| 4 | 三锚复核（MANIFEST_w90 重生成 / 绿纸不变 / late_anchor 不漂移） | 已交付 | `verify-manifests` 33/496/495 rc=0；W90 绿纸 sha 40d143…/493 B 未变；`check-anchors` 全绿 |
| 5 | `LATE_START_RE` 变体堵缝 | 已交付 | `path =` / `PATH=` malformed=1；台账 11 行 0 误判；+3 用例 |
| 6 | W88 五组数值终态订正 | 已交付 | W88 tip `8c61834` 树实跑 30/463/462、42/34/34/0/8；9 行 / 11 行 / 6 红 / 13 run；删「待生成」 |
| 7 | ⑥ 沙箱树状懒加载 | 已交付 | feature-tools 1317/2600；`SandboxTreeTest` 12 条；真机 29→31→33 项、三级缩进 |
| 8 | ④ 系统分享导出（ACTION_SEND + FileProvider） | 已交付（接收方读回字节未行使，见 §三） | 真机 chooser + `typ=text/markdown flg=含 GRANT_READ`；paths 仅 workspace |
| 9 | 主页设置入口替换 | 已交付 | 顶栏「沙箱工作空间」、无 Settings；设置留底部 Tab |
| 10 | ①② md/HTML 源码预览追认（零代码） | 已交付 | `TEXT_EXTENSIONS` 22 项；真机 `W91-TREE-MD` 源码文本；`SandboxFilesTest` 5 条 |
| 11 | 审查补强（7 项） | 已交付 | 分享越界 Toast / scanned==0 / 缺册 rc=2 / 双键 selftest / rebuild 自排除 / 裸 provider 缩写区分大小写 / LATE 尾部锚 / 错误不吞树 / cap 文案 / 缩进上限 / toggle 竞态 |
| 12 | Kotlin @Test 同提交对账 | 已交付 | 966→**978**（树 10 + 常量/needsLoad 2）；`build.yml` 同提交 |
| 13 | Python unittest 增量 | 已交付 | 42→**59**（端点 12 + 变体 3 + 缺册/空扫 2） |
| 14 | 四闸门 | 已交付 | g0 三路 0 + 端点 0；g2 PASS 27/1/0/0；g2b 32/32（419s）；g4 978/0/0/0 |
| 15 | DET 机器锚 | 已交付 | `det_w91.txt`：两次删包重建同 sha `39b9121b…` / 68,593,002 B + 装机包拉回同值 |
| 16 | 真机功能回归（树/预览/分享/入口 + 三端点） | 已交付（见 §三未行使项） | `device_probe_w91.txt` P1–P11；journal 122/122 零孤儿 |
| 17 | deviceLogTail 脱敏 | 已交付 | `device_log_tail_w91.txt` 三类判据，经 pre_send_gate 复扫 PASS |
| 18 | 证据 MANIFEST + 绿纸（全量机器输出） | 已交付 | `MANIFEST_w91.txt` 11 数据行 / 15 总行；绿纸 40 行 / 3331 B；见台账 W91 段 |
| 19 | 台账 W91 段 + 四栏 handoff + 派单卡固定节 | 已交付 | `docs/06-deferred-ledger.md` W91 段；`docs/handoff-20261205-wave91.md` §九；`docs/w91-dispatch.md` §〇 上轮未闭环项复核 |
| 20 | 历史 tip run 补登记 | 已交付 | 交接 §七 五行（W85/W86/W88/W89/W90 tip，W29 只声明）；API 列表 30 条入证据；`--check-runs` run_ids=30 unregistered=0 rc=0 |
| 21 | CI 双绿 | 已交付 | 交付锚 `2bed94f` Build `47410555085` success / Secret `47410554851` success（一次双绿，零判红；四字段见交接 §七） |

## 二、关键数字对照（本机实跑，锚点指路台账 W91 段）

| 量 | 值 | 命令 |
|---|---|---|
| 全仓 main | 40653/42500 | `bash scripts/arch-guard.sh` |
| @Test | 978（966+12） | `grep -rE '^\s*@Test\b'` |
| Python unittest | 59（42+17） | `python -m unittest discover -s scripts/tests` |
| fulltest | 978/0/0/0 | `bash scripts/fulltest.sh` |
| selftest | 32/32（419s） | `bash scripts/arch-guard-selftest.sh` |
| verify-manifests | 33/496/495/selfref=1 rc=0 | `python scripts/verify-manifests.py` |
| check-anchors | 48/40/40/0/8 | `python scripts/check-anchors.py` |
| verify-all | 15/15 ok rc=0 | `python scripts/register_late_anchor.py --verify-all` |
| 端点标识门禁 | scanned=1514 / legacy_exempt=1354 / unregistered=0 rc=0 | `python scripts/check_endpoint_names.py --scope local` |
| DET APK sha | `39b9121b…` / 68,593,002 B（×2 + 装机包） | det_w91.txt |
| 台账 | 216 / 53 / 153 / 10、段 66 | awk 实跑 |
| journal | 244 行 / 122 对 / 0 孤儿 | journal_tail_w91.txt |

**不变式（机器可对账）**：`verify-manifests rows==ok+bad+selfref`（496==495+0+1）；`check-anchors checked==ok+mismatches`；`register_late_anchor ok+bad==rows`；`@Test 978 == EXPECTED_TESTS`；畸形登记行覆盖率声明：台账 `late_anchor` 总行数 = 可识别行数 + 畸形行数（当前 11 + 0）。

## 三、未美化判据（如实登记）

1. 停止三证未行使：4 run 在 3.7s/10.1s/36.2s/36.2s 内结算；不冒充通过。
2. 端点 3 回声非逐字（回显整句 / `This is the final answer`）：模型侧行为，非 app 缺陷；端点 2/1 严格逐字已覆盖。
3. 分享「接收方读回字节」未行使：ColorOS 保存流未落盘（第三方 UI 时序）；chooser + SEND intent 已取得机器证据。
4. VM 层（delete 父层刷新 / forgetSubtree / 折叠不重读盘 / fileFor 语义）：代码审读结论，非「已验证」。
5. MCP ⛔vacuous（U4 不测）；1M R4 永久边界；4B / 端点 4 未测（恢复条件=用户显式要求）。
6. 首编不作锚：增量构建 69,162,784 B / `2041e78c…` 不作锚；锚取 clean 重建 `39b9121b…`。
7. ①② 追认现役为零代码项，不计入 Kotlin 行数；`.htm` 不在 22 项白名单（如实登记边界）。
