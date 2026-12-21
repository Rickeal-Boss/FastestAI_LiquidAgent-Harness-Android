# W76 交接 — 三条 P1 断根 / 零代码收口 / 多模型矩阵行使

## 一、本波做了什么（一段话）

按用户「继续按前面的裁决计划执行、深度裁决分歧及方向、先本地 UI/功能 + 真机再推仓 CI、不得零改动循环」推进。三份外审报告对 W75 提 3 条 P1 / 7 条 P2 与 1 条判别力 P2，本波逐条裁决：**三条 P1 全部成立**——① DET 交付 hash 三份文档写成中间态 `fb735e82…`（权威件 `6b497163…`）、② 五套提交号混用且「head 行指代码提交 `cb789653`」值与身份双错、③ W75 真触发过一次 G10 VIOLATION 却把「触碰」读成「超过」。处置遵循三条纪律：**历史证据件字节不动**（改字节 = MANIFEST 判 BAD + 锚点失效）、**文档口径订正走受控回改四准入**、**方向性问题只登记不代裁**（G10「触碰」定义归用户）。功能面按用户指令做免费端点池多模型真机矩阵：端点 A 四轮逐字回声、端点 B 逐字、端点 C 语义等效 + 算术 PASS、端点 D 在位未行使；journal 7/7 配对；深浅**展开态**数值判据两格补齐（五格全 PASS）；探针进程级语义首次实证（force-stop 重启命中 1 / 降级 0、同进程后续 0 新增 = 设计预期）。**终态包装机复验**补齐 W75 遗留第三腿：`6b497163…` 装机 → pm path → exec-out 拉回 → 逐字节一致。零 Kotlin 改动、零 `@Test` 增删、零阈值调整，四闸门全绿。

## 二、外审分歧裁决（6 组，逐条给值）

完整表见 `docs/w76-dispatch.md`；判定表见 `docs/analysis/w76-acceptance.md` 步 1。要点：

1. **P1-1 成立**：`6b497163` 在本波前全仓仅命中 `g1_assemble_deterministic.txt` 一处，三份文档零命中；`fb735e82…` 在 g1 内被明确标注为「注释精简前 / 真机取证时点」。三处已改终态并并列中间态，DET-2 限定取证时点。
2. **P1-2 成立**：绿纸 head 现值 `4e4d8eeb`，`cb789653` 是 W74 docs 批。台账 :1075 与 handoff §九订正；§七「最终 tip」与 §九「不宣称 tip」的矛盾句删除。
3. **P1-3 成立但只登记**：W75 12609/12600 真 VIOLATION、处置为精简注释；「触碰」含不含顶格、精简注释可否替代「先拆再改」属方向变更，归用户。W16-03 行内 W76 注记登记两侧事实 + core-design 余量 0 的结构风险。
4. **报告③ P2 判别力**：只做可判别力复核，不做判据升级（用户明令禁止该循环）；不写「shader 行为级已验证」。
5. **报告② 残余建议**：step 已三分离（逐行核过）、清单工具三态正确（75 绿 / 76 先 2 后 0）⇒ 不改工作流与工具。
6. **MCP / 1M / doze**：MCP 仅理论推演 ⛔vacuous；1M 满窗 R4 永久不得写通过；doze 路径 (b) 维持关账。

## 三、代码 / 工具 / 测试

- **Kotlin 生产代码：零改动**（`git diff 1af933e..<本波提交> -- '*.kt'` 为空）。**这是本波的核心事实**，不是遗漏：三条 P1 均为记录口径缺陷，真机未暴露新缺陷，不造改动。
- **Python 工具（本波唯一代码改动）**：`scripts/verify-manifests.py` 展示层路径归一 `disp = m.replace(os.sep, "/")`（+6/−1 行）。根因：glob 在 Windows 上用 `os.sep` 拼非通配段 ⇒ 输出与绿纸出现 `evidence/raw\w59\…`，纸面路径不可直接复制复核（W75 P2-4）。**解析侧未动**（`_safe_rel` 早已折 `\`→`/`），判定语义零变化。判据：改前 `grep -c '\\'` = 18 / 改后 0 / 两态 rc=0；必红变异 m1（回退 `disp = m`）复现 18，还原后 0 且工具 sha 一致（`evidence/raw/w76/tool_fix_manifest_paths_w76.txt`）。
- 测试：零 `@Test` 增删，`EXPECTED_TESTS` **929** 不变；Python 工具用例 **15/15**（不占 `EXPECTED_TESTS`）。
- 守卫 / 阈值 / 工作流：`LINE_CAPS`、`TOTAL_LINE_CAP`、`VACUOUS_BASELINE`、模块数 16、双 workflow 一律不动。

## 四、账本与守恒

- 台账 **216 / 52 CLOSED / 154 OPEN / 10 CARRIED** 不变，段数 50→**51**，零 `W76-` 行。
- 行级注记 2 行：`W16-03`（G10「触碰」事实两侧 + 顶格余量 0）、`W24-01`（触发信号③复核 + 展开态数值 + 多模型矩阵）。**行级留痕 ≠ 销账**。
- 不销账：`W24-01` / `W16-03` / 历史 OPEN 老号一行不动。

## 五、改动面

- 新增：`docs/w76-dispatch.md`、`docs/analysis/w76-acceptance.md`、`docs/handoff-20261201-wave76.md`、`evidence/raw/w76/`（MANIFEST + 绿纸 + g0/g1/g2/g3/g4 + 3 张脱敏图 + 探针 / journal / 日志尾 / 数值判据 / 脱敏复核 / Python 用例）。
- 修改：**`scripts/verify-manifests.py`（唯一代码文件，展示层路径归一）**、`docs/06-deferred-ledger.md`（W75 段三处订正 + W16-03/W24-01 行内 W76 注记 + W76 段）、`docs/handoff-20261201-wave75.md`（§六 DET / §七 tip 矛盾 / §九 green-paper head 与 DET-2）、`docs/analysis/w75-acceptance.md`（步 5 DET）。
- 证据文件名注意：主端点截图已按隐私纪律改名为 `dev_w76_endpoint_a_echo_masked.png`（原名含模型标识，不入档）。
- 未改：任何 `.kt` / `.gradle.kts` / 工作流 / arch-guard 守卫脚本 / 阈值常量 / 历史证据件字节（W74/W75 三件纸与绿纸、MANIFEST 一字未动）。

## 六、四闸门 + DET

| 闸 | 结果 |
|---|---|
| 0 3b-ext 三路 | tracked=0 / untracked=0 / ignored=0，rc=0（`g0_secret_gate.txt`） |
| 1 出包 DET | DET-1 删包双编同 hash `6b497163a5676fb5c989626dc60d7f892740532052d51976f750bbd2010d336c` / 68,525,278 B；**DET-2 终态装机包 = 交付包**（push → `pm install -r` Success → `pm path` → `adb exec-out run-as cat` 拉回 → 逐字节一致）（`g1_assemble_deterministic.txt`） |
| 2 arch-guard | `PASS ok=27 vacuous=1 violation=0 fault=0`；39769/42500、core-design 12600/12600（`g2_arch_guard_w76.txt`） |
| 3 selftest | **31/31 PASS**，315s（`g3_selftest_w76.txt`） |
| 4 fulltest | **929 / 0 / 0 / 0**；15 模块有结果（core-overlay 无测试源集，warning 既定口径）（`g4_fulltest_w76.txt`） |

**跨波一致性（W75 P1-1 的正面证据）**：本波两次构建 hash 与 W75 g1 声明的终态交付包完全相同 ⇒ 「终态 = `6b497163…`」在本环境独立复现，第三方可按同命令复核。

## 七、CI（公开 API 四字段）

交付判据 = **Secret scan `46645267343` success / Build `46645267803` success**，`head_sha=c8fa6ea4675d…`（公开 API 四字段实取：`completed`/`success`/`push`，6 个 check 全 success —— Assemble Debug / Unit tests / Arch guard / Lint / Secret scan ×2）。按 W29，其余提交批只声明存在、不逐号累计；**不宣称某个提交是 tip**。

**本波第 2 类判红（如实登记，勿读成泄漏）**：docs 批 `e87da2f` 的 Secret scan run `46646400539` 判红，失败 step = **`Install trufflehog`**（安装阶段基础设施故障，与 W75 首轮 HTTP 618 同型），`gitleaks` step **success**（未发现泄漏），`trufflehog` / 3b-ext / 台账自检三个 step 因此 **skipped**。⇒ 定性：基础设施抖动，非敏感内容命中、非代码缺陷。处置：本批改动重推触发复核，不修改任何扫描规则、不加 `continue-on-error`。**复核结果**：新一轮 Secret scan run `46646606977` = `completed` / `success`（同一 workflow、同一提交内容谱系，两小时内成败不同 ⇒ 安装抖动定性坐实）。**不把本次 failure 计入交付判据**，也不把它写成「已修复」。

## 八、明确未做 / 边界

- 未做：MCP 端到端、1M 满窗真压、doze 强杀、前台服务路径 (b)、`finishReason` 接诊断卡。
- 已知边界（如实登记、不冒充闭合）：Python 顺序断言仍弱（报告① P2-5）、探针日志字面仍强于实物（P2-6）、余项四件 1/2/3 无独立证据件（P2-7）、用户《新裁决》7 条逐字值不入仓（P2-3，隐私边界）。**这四条本波刻意不改**：改任一条都会重新触发「判据升级 → 重编 → 重新取证」循环，正是用户本轮禁止的形态。
- 空提交纪律（P2-2）：后续用空提交触发 CI 时标题写「触发 CI 复核」，不写「回填四字段」。
- 不写成通过：MCP ⛔vacuous、1M R4 永久不得写通过、doze 路径 (b) 关账；「未触发」≠「已验证」。
- 隐私：外审原文不整件入档；不入仓会话历史 / 凭据 / 端点标识（模型名、URL、provider 名）/ 设备序列号 / SSID / 本机路径 / 私人图片 / 整段 logcat。

## 九、收尾契约（一次性终止）

- **CI 四字段**：Secret scan `46645267343` success / Build `46645267803` success，`head_sha=c8fa6ea4675d…`（full `c8fa6ea4675d3360b4d0ff44332a6be33ece73f5`），event=`push`，6 check 全 success。三处同值（本节 / 验收物步 8 / 台账 W76 段 CI 行）。
- **绿纸锚点（当场登记）**：`evidence/raw/w76/verify_manifests_w76_final.txt` git blob `sha256=3bc0d4f2307d2150540200900198d48e700bed4522ab5ed0e5b274e4d00be53b` / **1479 B**；对照命令 `git show HEAD:evidence/raw/w76/verify_manifests_w76_final.txt | sha256sum`（LF 归一；工作树 CRLF 口径不同，勿混用）。**路径已统一正斜杠（0 处反斜杠）**——P2-4 的根因修在工具展示层（`tool_fix_manifest_paths_w76.txt`），不是改纸。
- **绿纸 head 行口径**：纸内 `head = 1af933e16e56` 是**取证时 HEAD**（当时本波改动尚未提交）；提交不改文件内容 ⇒ 上述 git blob 值在提交后逐字节不变。**不把该 head 冒充成本波代码提交锚**（W75 P1-2 的同型坑）。
- **收尾步骤**：① `bash scripts/check-row-annotations.sh 76` rc=0（2 ID）；② 状态列 awk 实跑 216/52/154/10；③ 九类脱敏 tracked + untracked 复扫 + 3b-ext 三路 0；④ `python scripts/verify-manifests.py` 终态 **18 份 / 282 行 / 281 可校验 / 1 自指（W73 历史件）/ 0 BAD / 0 FAULT / rc=0**（W76 清单 11 件时点为 278/277、工具修复时点 14 件为 281/280；收尾以终态绿纸为准），W76 清单不列自身输出。
- **口径分流**：W74/W75 历史绿纸保留反斜杠、字节未动、锚点继续有效；W76 起新纸统一 `/`。

## 十、交给外部审查团队的制品 + 边界声明

**制品（含）**：

1. 本交接
2. `docs/analysis/w76-acceptance.md`
3. `docs/w76-dispatch.md`
4. `docs/06-deferred-ledger.md` 的 W76 段 + 两行注记 + W75 段三处订正
5. `evidence/raw/w76/` 全部件（MANIFEST + 绿纸 + g0–g4 + 3 张脱敏图 + 探针 / journal / 日志尾 / 数值判据 / 脱敏复核 / Python 用例）
6. W75 两处文档订正（handoff §六/§七/§九、验收物步 5）

**制品（不含）——硬边界**：会话历史 / 凭据 / 端点标识（模型名、URL、provider 名）/ 设备型号序列号 / SSID / 本机路径 / 私人图片 / 整段 logcat / 「建议下一链做什么」类前瞻指令。

**边界声明**：

- 本波**零 Kotlin 生产代码改动**，`git diff -- '*.kt'` 为空可自证；不把「改文档」说成「改代码」。
- 三条 P1 是记录口径缺陷，不是代码缺陷；不外推为「功能有问题」。
- W24-01 / W16-03 只有行内注记，**未销账**；销账权在用户。
- G10「触碰」定义、精简注释能否替代「先拆再改」——本波只登记事实，**不代裁**。
- 端点 C 的回声题回答非逐字（`This is the final answer`），如实写「语义等效」，不写「回声通过」；端点 D 未行使。
- DET-2 的「装机包 = 交付包」本波在**终态**成立（实体复验）；冷缓存首编未重跑，不冒充。
