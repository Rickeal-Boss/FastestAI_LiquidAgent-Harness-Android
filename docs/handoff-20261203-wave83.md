# W83 交接 — 锚点校验器 head 覆盖 / 门禁两处收口 / 清单反斜杠可观测 / 拆分参数订正

> 基线 `main 1d7d8f7`（W82 tip）。代码批 `c06463b`、证据批 `d350bf4`。**推仓与 CI 状态见 §七**。现役仓 `harness-v2`。

## 一、本波做了什么（一段话）

按用户「读记忆 + 上十波 handoff + OPEN 行、深度裁决分歧、先本地与真机再推仓 CI、不要零改动循环」推进。三份外审 + 一份十九波合订本，共 **11 项分歧逐条裁决**（`docs/w83-dispatch.md` §二，方案席 spawn 后 `JSON error` 失败、零落盘 ⇒ 主理人执笔；审查席基线报告四件独立实测复现）。**四件真修**：① `check-anchors.py` 的 `HEAD_RE` 反引号改可选（旧版对 docs 实际两种 head 登记形态**零覆盖** 0/26，而 `--selftest` 六态绕过 `scan_docs` 正则）+ 补走 `HEAD_RE` 的 selftest 态；② 门禁 `GATE_SELFTEST_INTERNAL=1` 由「静默放行」改「**响亮放行**」（打 `GATE_SCOPE_INTERNAL`）+ `PATHS` 空 ⇒ rc=2；③ 汇总行 `sed` 取纯数字（旧版拼 `ROUTE2_HITS=0` 整句）+ tracked 明细保留并回放（旧版报红不说文件）；④ `verify-manifests.py` 逐件 `backslash=N`（旧版静默归一）。**拆分参数订正**：W82 卡 §3.4 的 `liquid/` 886 行是错的，三法同值实测 **4079 行**（合计 4321、拆后 8279）。新增 `scripts/gen-manifest.py`（清单生成器固化，路径恒 POSIX `/`）。真机三模型 + 停止三证 + journal 0 孤儿。

## 二、分歧裁决摘要（11 条，全文见派单卡）

1. **A-1 拆分参数（P1-1）**：外审 4079 正确，W82 卡 886 错误。三法同值（`xargs cat\|wc -l`、`git ls-files\|xargs wc -l`、逐文件 `awk`）均 4079 ⇒ 合计 4321、拆后 8279、新模块 `600|4400`。**订文档不动代码，本波不拆**。
2. **A-2 head 零覆盖（P1-2）**：成立。`HEAD_RE` 只认 `` head = `sha` ``（0 处），实际 `` `head = sha` `` 14 / 裸 10 ⇒ 0/26；selftest 绕过 `scan_docs`。**真修**，head 非空 0→13、反向必红。
3. **A-3 INTERNAL 旁路（P2-3）**：成立（审查席态 3b 树内真路径泄漏仍 rc=0）。**真修**响亮放行 + 空 PATHS rc=2。
4. **A-4 汇总行 + tracked（P3-6）**：成立。**真修**，副本树 tracked rc=1 打文件名、`route2=0` 可解析。
5. **A-5 反斜杠（P3-5）**：⚠️ 部分（18 处 ✅、影响 rc ⛔、W79 也 13 处惯犯）。**可观测化** + 生成器固化，rc=0 不变。
6. **A-6 变更报告（P2-1）**：成立。**重出** `1720a7e..c06463b` 35 文件。
7. **A-7 g4 双 head（P3-1）**：成立。**文档注记**（验收物 §五），证据字节不动。
8. **A-8 check_anchors 23 条超前（P3-3）**：成立。**收尾批后重跑** 26 条入证据。
9. **A-9 retryMillis 零消费**：⚠️ 部分（零消费 ✅、「与 W80 只差一步」⛔ —— W80 走 HTTP 头 `Retry-After`，两条通道）。**本波不做**，登记观察。
10. **A-10 显式 LENGTH 端到端**：成立未行使。**本波不做**，登记观察。
11. **A-11 账本体检波**：方向成立但成本不匹配。**不代裁**（M1 方向变更）。

## 三、门禁修法（根因 → 处置 → 判据）

| 项 | 旧态 | 修法 | 新态 |
|---|---|---|---|
| INTERNAL 旁路 | `INTERNAL=1` 即静默放行 ⇒ 树内真路径泄漏仍 rc=0 | `INTERNAL=1`+`PATHS` 空 ⇒ rc=2；非空 ⇒ 打 `GATE_SCOPE_INTERNAL` | 四态 rc=1/2/标记/2 |
| 汇总行 | `route2(untracked)=ROUTE2_HITS=0` 整句 | `sed` 取纯数字 + `:-0` 兜底 | `route2(untracked)=0` |
| tracked | `r1=$(scan_tracked\|wc -l)` 丢明细 | 保留 `r1_out`，`r1>0` 时回放 | 报红打 `probe.txt:1:…` |

## 四、两处「未美化判据」如实登记

- **模型 B 逐字 ⛔**：模型 B 固定输出 `This is the final answer`，两次（含更强指令）均不改；usage/缓存正常 ⇒ 模型行为，非 app 缺陷。**不写成「三模型逐字通过」**。
- **A-9/A-10 不做**：`retryMillis` 消费与显式 LENGTH 端到端本波未做，登记 W83 段观察，不新开号、不冒充已收。

## 五、账本与守恒

- 台账 **216 / 53 CLOSED / 153 OPEN / 10 CARRIED**（awk 实跑），段数 57→**58**，零 `W83-` 行。
- `check-row-annotations 83` rc=0（点名 `W16-03`，行内有 W83 注记）。
- `verify-manifests`：**25 份 / 399 行 / ok=398 / bad=0 / selfref=1 / faults=0 / backslash=31 / rc=0**。
- 零 `@Test` 增删（958→958）/ 零阈值 / 零 CI job / 零新增 Gradle 模块。

## 六、四闸门 + DET + 真机

| 闸 | 结果 |
|---|---|
| 0 门禁四态 | 默认 rc=1 / `PATHS=docs` rc=2 / `INTERNAL=1+PATHS=docs` 打 `GATE_SCOPE_INTERNAL` / `INTERNAL=1` 空 rc=2 |
| 1 门禁 selftest | GREEN `SELFTEST_FAILS=0` rc=0 |
| 2 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；全仓 40224/42500、G12 183/200 |
| 3 fulltest | **958/0/0/0**（15 模块） |
| 4 DET | DET-1 双删重编同 sha `d3f25e58…` / 68,558,522 B；DET-2 装机同 sha（零 `.kt` 改动，无残留） |

真机（端点 A–C 代称）：A 逐字 `W83ECHO1`、B 固定输出（模型行为）、C 逐字 `W83ECHO3`；停止三证（UI / journal `cancelled=true` activeMs=21374 / 日志 `chars=3480`）；journal 128→138 行 5 对 0 孤儿（全库 69 对 true 9 / false 60）。MCP 未测（U4）；1M 满窗未行使（R4）；截图未回灌。

## 七、推仓与 CI（公开 API 四字段）

**推送**：`1d7d8f7..77fe18b`（**七提交**：代码批 `c06463b` → 证据批 `d350bf4` → 收尾批 `dd57a26` → 修复批 `c22206b` → 收尾修正 `2ed8d75` → 脱敏批 `253756d` → 脱敏修复 `77fe18b`）。PAT 只作 URL inline 一次性使用、不落盘、不新增 remote；push 后 `git remote set-url` 回干净 URL。

**CI（公开 API 四字段，curl 直连 + cache-busting 实取；W84 回填全链）**：
- **代码面交付锚 = `dd57a26` 的 Build `47029368166` success**（push `1d7d8f7..dd57a26`，事件 push；五 job 全 success —— Unit tests / Assemble Debug (JDK 21) / Arch guard (26 guards + mutation selftes) / Lint / Secret scan，head_sha=`dd57a26f15a0…`）。代码改动（`c06463b`/`d350bf4`）与 `dd57a26` 同一 push，CI 为 push head 跑 ⇒ Build success 覆盖全部代码改动。
- **Secret 面（六 run 全链）**：`dd57a26` Secret `47029368388` **failure**（3b-ext 命中台账 W83 段 （盘符路径形态） 描述句）⇒ 修复批 `c22206b` 脱敏，Secret `47031185841` **success**；`2ed8d75` Secret `47032472023` **failure**（第二次，step 6 3b-ext，型号名脱敏批）＋ Build `47032471973` **success**；`253756d` **无独立 run**（与 `77fe18b` 同批推送，push head=`77fe18b`）；`77fe18b` Secret `47033099367` **success**（八步全绿）。
- **最终 Secret 绿 = `47033099367` @ `77fe18b`**；本文档不得停在 `c22206b` 中间态。`c22206b`/`253756d`/`77fe18b` 为纯 `.md` 提交，`build.yml` 按 `paths-ignore` 跳过 Build（既定口径，只声明存在）。
- 收尾/修复批（文档 + 绿纸）按 W29 只声明存在、不累计、不作交付锚。

## 八、收尾契约（一次性终止）

- ① `check-row-annotations 83` rc=0 ✅；② 状态列 awk 216/53/153/10、段 58、零 `W83-` 行 ✅；③ 九类脱敏 tracked + untracked 复扫显式 rc=0 ✅（本波一次自命中由门禁抓出：`g2` 含 `<workspace>` 前路径，当场脱敏）；④ `verify-manifests` rc=0 绿纸入仓 ✅；⑤ `changed-files-report 1720a7e..c06463b` 入证据 ✅（全范围，A-6 订正）。
- ⑥ **含证据件的 docs 提交 run 只声明存在**（W29 口径）：不累计、不宣称 tip。
- ⑦ **新增/修改的证据文本按 3b-ext 形态自扫**（不只 tracked 脚本）。
- ⑧ **收尾批落盘后必须重跑 `check-anchors.py` 并把输出入证据**（A-8 断根，本波已落 `check_anchors_w83.txt` 26 条）。
- **绿纸锚点（当场登记）**：`evidence/raw/w83/verify_manifests_w83_final.txt` git blob `24dafa99e4f50f6cc0ffca8e750f70900df98a6a`、内容 sha256 `8591cd82b892acdf83d8fc78062cde0527ccde730a5b5b5442cb82c6de940f1e` / **2325 B（LF blob 口径；工作树 CRLF 2352 B 不是锚点）**；summary `manifests=25 rows=399 ok=398 bad=0 selfref=1 faults=0 backslash=31 rc=0`；纸内 `head = c22206bf887af07b32ee2eb694ac9425b88bbc65`（修复批提交；证据批 `d350bf4` 后数据件型号名脱敏重出，绿纸随之重算）。双命令：blob id = `git hash-object`；内容 sha256 = `git cat-file blob | sha256sum`。三限定：取证时 HEAD = `c22206b`、交付锚 = Build `47029368166` head_sha、重出时 head 变化需重登记。
- **机械复核**：`python scripts/check-anchors.py` 26 条 0 误差；`--selftest` 11 态全绿（含 head 形态四例）。

## 九、明确未做 / 边界

- 未做：`core-design` 模块级拆分（参数已订正，用户未给值）、`core-kernel` 二选一、发现 A、两版定版、MCP 端到端、1M 满窗、doze、端点 D、`retryMillis` 消费（A-9 观察）、显式 LENGTH 端到端（A-10 观察）。
- 不写成通过：MCP ⛔vacuous；1M R4 永久边界；模型 B 逐字 ⛔（模型侧）；「测试全绿」≠「行为级必红已证」。
- 隐私：外审原文不整件入档；不入仓会话历史 / 凭据 / 端点标识 / 设备序列号 / 本机路径 / 私人图片 / 整段 logcat / 截图（本波用户明确不回灌）。

## 十、交给外部审查团队的制品 + 边界声明

**制品（含）**：① 本交接；② `docs/analysis/w83-acceptance.md`；③ `docs/w83-dispatch.md`（11 项裁决 + 执行路线 + 订正设计参数）；④ `docs/06-deferred-ledger.md` 的 W83 段 + `W16-03` W83 行内注记；⑤ `evidence/raw/w83/` 全部件（MANIFEST 11 行 + 绿纸 + g0/g2/g3/g4/g5 + DET APK 哈希 + 真机 probe/log tail/journal + 锚点校验 + 变更报告）；⑥ W82 派单卡 §3.4 参数订正（`docs/w82-dispatch.md`）。

**制品（不含）——硬边界**：会话历史 / 凭据（含本轮 PAT 与任何 token）/ 端点标识（型号名、URL、provider 名）/ 设备型号序列号 / SSID / 本机绝对路径 / 私人图片 / 整段 logcat / 截图 /「建议下一链做什么」类前瞻指令。

**边界声明**：CI 结论见 §七（不得把「含证据件的 docs 提交无 Build run」读成构建失败）；门禁 selftest GREEN 为 W83 修后实测；MCP ⛔vacuous；1M R4 永久边界；模型 B 逐字 ⛔（模型侧，非 app 缺陷）；「测试全绿」不等于「行为级必红已证」；行级留痕 ≠ 销账（本波零销账）；「未触发」≠「已通过」。