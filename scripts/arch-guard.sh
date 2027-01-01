#!/usr/bin/env bash
# =============================================================================
# arch-guard.sh — LiquidAgent harness-v2 架构守卫（29 条判据，表驱动）
#
# 用法：
#   bash scripts/arch-guard.sh            # 跑全部 29 条判据
#   bash scripts/arch-guard.sh --verbose  # 额外回显每条扫了多少文件
#   bash scripts/arch-guard.sh --help
#
# ⚠️ 必须在**仓库根目录**跑（脚本会自己 cd 到脚本所在目录的上一级，所以从哪调用都
#    可以；但如果你手工复制粘贴单条 grep，务必确认 cwd 是仓库根 —— 在工作区根跑会
#    扫到仓外目录，出现「全红」假象，旧仓踩过）。
#
# -----------------------------------------------------------------------------
# 编号约定
# -----------------------------------------------------------------------------
# 本脚本用 docs/02-roadmap.md §五 的 **G1..G21** 为准（CI 与文档都引用这套编号）。
#   G20（挂账不丢失）与 G21（空转棘轮）是 W6 新增，编号口径仍沿用同一套；
#   它们的判据与自证说明在 docs/06-deferred-ledger.md §零。
# ⚠️ 源码注释里另有一套旧编号 N1/N3/N7（历史遗留，别按它找守卫）：
#      N1 = G1  网络栈收口
#      N3 = G16 中文硬编码棘轮
#      N7 = G6  模块边界
#   输出里这三条会附带 [N-alias: Nx] 标记，便于按源码注释反查。
#
# -----------------------------------------------------------------------------
# 三态纪律（每一条都是旧仓实摔出来的，改之前先读完）
# -----------------------------------------------------------------------------
#   1. 每条判据三种结果：OK / VIOLATION（真违规）/ SELF_FAULT（守卫自身故障，判红）。
#      SELF_FAULT 的典型成因：目标目录被改名、正则写坏、grep 退出码 ≥2。
#      「目录被改名 ⇒ 空守卫永远绿」是旧仓最贵的教训：守卫绿不代表树合规，
#      也可能代表守卫根本没在看。
#
#   1bis. **第四态 VACUOUS（W6 新增）**：判据的**扫描目标集为空**时输出 VACUOUS 而不是 OK。
#      这是 1 号的机器化：目录没改名、grep 也正常，但那条目录里**根本没有它要找的东西**
#      （最典型：G19 要抓「日志拼接凭据」，而 core-engine 一个日志调用点都没有 ⇒ 它守的是空集）。
#      VACUOUS **不判红**（空集不是缺陷），但**必须出现在输出里**，否则「装了烟感但没火」
#      这件事永远不可见。汇总行有 `VACUOUS=n`，并由 G21 做棘轮（只许减不许增）。
#      实现：每个守卫在判 OK 前必须 `scan_declare <本次实际参与判定的对象数>`；
#      **没声明就判 SELF_FAULT** —— 一个不参与空转自检的守卫，等于这条新纪律对它没生效。
#
#   2. **带管道的守卫命令 rc 会被洗白**。`grep ... | grep -vE ...` 的退出码来自
#      后一个 grep，前一个 grep 的 rc=2（文件不存在/正则错）会被吃成 1（无命中）
#      ⇒ 判 OK。本脚本的做法：先 `grep > tmpfile` 捕获 rc，再对**已捕获的文本**
#      做过滤，永不让管道参与判据。
#
#   3. 「必须存在」型断言必须**自己 echo 证据**。`grep -q` 无输出，失败时 rc=1
#      被判成「无命中 = OK」，整条守卫变僵尸规则（旧仓 #7 实测：删掉整行 INTERNET
#      权限，守卫仍全绿）。本脚本的 guard_present 会打印命中行。
#
#   4. **判据钉行首代码形态，不钉裸子串**。裸子串会被自家注释判成违规 ——
#      本仓实测两例：`core-agent/build.gradle.kts` 的注释里写着
#      `implementation(project(":core-net"))`（说明它已删除），裸子串 grep 会判红；
#      `MinSdkSpec` 里含 `ksp`，大小写不敏感的黑名单 grep 也会判红。
#      故所有 absent 型守卫都过滤掉「整行注释」与行尾注释后再判。
#
#   5. 已知例外**显式登记**在 EXCEPTIONS 表里并写理由，只让**新**异常判红。
#      全仓逐条告警 = 没有告警。
#
# -----------------------------------------------------------------------------
# 已知问题 / 踩过的坑（**写新守卫前必读**，否则必重踩）
# -----------------------------------------------------------------------------
#   K1. **markdown 表格不能用 `awk -F'|'` 解析**。markdown 用 `\|` 表示单元格内的
#       字面竖线；`-F'|'` 不认识转义，会把一行多切几段 ⇒ 后面所有列错位。
#       本仓实测后果：G20 读状态列读到「项」列的内容，报「非法状态值」—— 而台账
#       那一行完全合法。**正确手法**（G20 的 ledger_ids / bad_rows 两处已用）：
#           1) 先把 `\|` 换成一个不可能出现的哨兵（本脚本用 "\001"）：
#              `gsub(/\\\|/, "\001", line)`
#           2) 再用 `split(line, f, /\|/)`（**正则字面量**，不是字符串 "|"）
#           3) 列数用 `n != 8` 兜（6 列 + 首尾空段）
#       另：文档里任何「首列是 ID」的多列表格都会被 G20 当成台账行去校验列数 ——
#       写文档时要么用列表，要么别让首列以裸 ID 开头。
#
#   K2. **多行问题块必须用数组传参，不能写 `${var:-}`**。未加引号的 `${var:-}` 会
#       被 bash 词分割，`guard_violation` 收到的是一堆碎片，输出变成
#       「W3-05:」/「非法状态值「」（只允许」/「OPEN」/「/」… —— 排障时完全读不懂。
#       正确手法：`local -a probs=(); while IFS= read -r ln; do probs+=("$ln"); done <<< "$blob"`
#       然后 `guard_violation "$id" "$desc" "${probs[@]}"`。
#
#   K3. **不可复现异常：一次全量跑里 G7/G8/G9 各打印了两遍，OK=26 虚高 3**。
#       时间 2026-11-01 20:47（W6 首次接入 VACUOUS 之后），当次 rc=1。
#       之后 4 次全量跑（含最终验收）**均未复现**，日志比对不出差异，根因未定位。
#       ⚠️ **不许因为「后来几次都正常」就把它当成没发生过**：这类形态下一次出现时，
#       会被误当成新 bug 从头排查。若再现，按这个顺序查：
#         a) `bash -x scripts/arch-guard.sh 2>&1 | grep -cE '^\+ g[789]$'` —— 看函数被调了几次；
#         b) 查 `guard_ok` 是否被同一 id 调了两次（`grep -c 'guard_ok "G7"'` 应为 1）；
#         c) 查是否有第二个进程往同一个输出文件写（当时确有一个并行 agent 在同一工作树
#            跑过守卫；`> file` 是截断写，两个进程交错会互相覆盖但不该产生重复行）。
#       登记它本身就是判据：**不可复现 ≠ 不存在**，与本仓「未触发 ≠ 已验证通过」同源。
#
#   K4. **行数复算禁用 `find … | xargs wc -l | tail -1`** —— 它会**静默少算一半**。
#       机制：`xargs` 按 argv 长度把文件列表切成多批，`wc -l` 对**每批**各打一行
#       `total`；`tail -1` 只留最后一批的 total，前面的批次被无声丢弃，且**不报错**。
#       本仓实测（2026-11-01，W6，13 个模块的 `src/main/**/*.kt`，同一棵树、同一时刻）：
#           find … | xargs wc -l | tail -1        ⇒  18 485   ← 错（只数到最后一批）
#           find … | xargs wc -l | grep -c total  ⇒       2   ← 这就是根因：两批两个 total
#           find … -print0 | xargs -0 cat | wc -l ⇒  34 983   ← 对
#           本脚本 G10 的逐文件累加                ⇒  34 983   ← 对（两者一致）
#       差 16 498 行，而 18 485 看起来完全像一个合法数字。W6 里两个人先后踩
#       （A 流据此报「全仓余量 24 027」，实际余 7 517）。
#       **正确手法（本脚本 G10 用的就是它）**：逐文件累加，且**每个文件的行数用
#       `count_lines()`（`awk 'END{print NR}'`）而不是 `wc -l`**：
#           while IFS= read -r f; do n="$(count_lines "$f")"; total=$((total+n)); done
#       ⚠️ `cat` 管道**不能**用来验证 ④ 尾行口径：`find … -print0 | xargs -0 cat | wc -l`
#          把缺尾换行文件的末行与下一个文件的首行**粘成一行**，少算的那 1 行以另一种
#          方式又少算一次 ⇒ 它与逐文件 `wc -l` 累加**同值**，只有逐文件
#          `awk 'END{print NR}'` 才会多出那 1 行。它仍可用于验证 ③ 求和方式
#          （是否被 `xargs` 分批丢掉整批），但**不能**替代 `count_lines`。
#       ⇒ **行数口径四要素，复算时必须四样都对齐**：
#           ① 目录集（`<mod>/src/main`，含不含 test）
#           ② 文件匹配（`-type f -name '*.kt'`）
#           ③ **求和方式**（逐文件累加 / cat 管道；**禁用 `xargs wc -l | tail -1`**）
#           ④ **尾行口径**（W6-08）：`wc -l` 数换行符 ⇒ **缺尾换行的末行被静默漏算 1**；
#              正确实现是 `awk 'END{print NR}'`（本脚本的 `count_lines()`）。
#              本仓实证：`core-agent/…/loop/CalibrationPolicy.kt` 缺尾换行 ⇒
#              `wc` 30 / `awk` 31；全仓 main 合计 `wc` 比 `awk` **少 1** —— 三份外审
#              连续三波点到的「文档 39655、实测 39656、稳定差 1」全部来自这一个文件。
#       只对齐前两样、第三样用了 `xargs | tail -1`，就会得到一个「差一倍但不报错」的数 ——
#       这是本仓「告警的量级本身就是判据」的反面：**没有告警的错数**。
#       ⚠️ 同一个坑还有一个变体：`xargs` 在**空输入**时仍会执行一次 `wc -l`（读 stdin），
#          输出 `0`，所以「0」既可能是「没有文件」也可能是「find 什么都没找到」，两者
#          在 G10 里的后果不同（前者跳过、后者判红）—— 故 G10 用 `files` 变量判空，
#          不靠 `wc` 的返回值。
#
# -----------------------------------------------------------------------------
# 退出码：0 = 26 条无 VIOLATION 且无 SELF_FAULT（含 VACUOUS 不判红）；
#         1 = 有 VIOLATION 或 SELF_FAULT（两者都判红）
# =============================================================================
# W201 调用契约：本脚本自带 `set -uo pipefail`，**不带 `-e`** —— 守卫内部多处
# `cnt="$(… grep -c …)"` 赋值在无命中时 rc=1（由 pipefail 传入），靠 if/计数消化；
# 若调用方用 `bash -e` 跑本脚本，这些合法的 rc=1 会把脚本提前杀掉造成假红。
# CI（build.yml 的 arch-guard job）与本文件自测均按 `bash scripts/arch-guard.sh` 调用。
set -uo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"
cd "$ROOT" || { echo "::error::arch-guard 无法进入仓库根 $ROOT" >&2; exit 2; }

VERBOSE=0
for a in "$@"; do
  case "$a" in
    --verbose|-v) VERBOSE=1 ;;
    --help|-h)
      # 头部注释自解释：打印第 2 行起、到 `set -uo pipefail` 之前为止。
      # 不用写死的 `sed -n '2,50p'` —— 头部一长就截断（改一次忘一次，必漂）。
      awk 'NR > 1 && /^set -uo pipefail/ { exit } NR > 1 { sub(/^# ?/, ""); print }' "${BASH_SOURCE[0]}"
      exit 0 ;;
    *) echo "arch-guard: 未知参数 $a（支持 --verbose / --help）" >&2; exit 2 ;;
  esac
done

# =============================================================================
# 常量表
# =============================================================================

# ---- G9：模块清单（必须与 settings.gradle.kts 的 include 数、实际目录数三者相等）
# 新增模块时**先改这里**，G9 会立刻告诉你另外两处是否同步。
MODULES=(
  core-model core-net core-engine core-kernel core-log core-context core-agent
  # W66：从 :feature-chat 拆出状态层 :core-chat（14 → 15 个模块），紧跟其依赖的 :core-agent。
  # W70：从 :app 拆出覆盖层 UI :core-overlay（15 → 16 个模块），紧跟其唯一依赖 :core-design。
  # W87 结构专波：从 :core-kernel 拆出 :core-log（C2）、从 :core-design 拆出
  #   :core-design-liquid（C1）⇒ 16 → 18 个模块。
  # W95 结构专波：从 :core-agent 拆出运行编排层 :core-agent-loop、
  #   从 :feature-chat 拆出运行状态层 :core-chat-state ⇒ 18 → 20 个模块。
  # ⚠️ 新增模块时同步检查 MAIN_PATHS / CJK_SCAN_PATHS / arch-guard-selftest 的 preflight 清单。
  core-agent-loop core-chat core-skills core-mcp
  # W203 结构专波（拆分总案第一批）：从 :core-agent-loop 拆出 run 载体 + 工具执行管线
  #   :core-agent-run（TurnContext / RunState / ToolCallExecutor / ToolApprovalFlow /
  #   ToolResultCommit，1211 行；core-agent-loop 3100/3100 顶格）⇒ 22 → 23 个模块。
  #   **拆的是行数不是上限**（见 LINE_CAPS）。
  core-agent-run
  core-data
  # W203 拆分总案第二批：从 :feature-settings 拆出「附加域」子页
  #   :core-settings-extras（MCP 管理 + 记忆页 + ExtrasViewModel，1202 行；
  #   feature-settings 3500/3500 顶格）⇒ 23 → 24 个模块。
  core-settings-extras
  # W203 拆分总案第三批：从 :feature-chat 拆出诊断域 :core-diagnostics
  #   （DiagnosticsScreen + ToolTraceGroup，639 行；feature-chat 3520/3520 顶格）
  #   ⇒ 24 → 25 个模块。
  core-diagnostics
  # W203 拆分总案第四批：从 :core-design-liquid 拆出交互动效层 :core-design-interactive
  #   （DampedDragAnimation + DampedDragAnimationGesture + InteractiveHighlight，1017 行；
  #   core-design-liquid 4500/4500 顶格）⇒ 25 → 26 个模块。
  core-design-interactive
  # W107 结构专波：从 :core-chat-state 拆出历史装配层 :core-chat-history
  #   （手动压缩 / 历史映射 / 流缓冲，424 行；核心态 1499/1500 触顶、ChatViewModel 500/500）
  #   ⇒ 21 → 22 个模块。**拆的是行数不是上限**（见 LINE_CAPS）。
  core-chat-history core-chat-state core-design-liquid core-design core-overlay feature-chat feature-settings feature-tools
  # W101 结构拆分：技能页与「新建技能」从 :feature-settings 拆出 ⇒ 20 → 21 个模块。
  # feature-settings 在 W100 后 3497/3500（余 3），批 F 的表单没有行位；
  # 拆的是行数不是上限（feature-settings 3500 不动），新模块 500/600。
  # W216「app 命名裁决已定」：从 :app 拆出壳 UI 层 :app-ui（7 文件 1140 行；
  #   app 1600/1600 顶格）⇒ 26 → 27 个模块。包名保留 com.rickeal.liquidharness.ui。
  feature-skills app-ui app
)

# ---- G10：行数闸门（表驱动，来源 docs/01-architecture.md §二 行数预算）
# 格式：<模块目录>|<单文件上限>|<模块总量上限>
# 一个表 + 一个循环，不给每条加一个 check 调用（旧仓 21 条压成 1 条就是为此）。
LINE_CAPS=(
  "core-model|300|2600"
  "core-net|400|1200"
  "core-engine|500|2600"
  # W5：core-agent 6495/6500 触顶 ⇒ policy/log/context 三层下沉到 :core-kernel。
  # W7（关闭挂账 W6-07）：kernel 1790/1800（余 10）触顶 ⇒ 再把 context/ 下沉为
  # :core-context，kernel 只留 policy(235) + log(168) = 403。
  #   · 拆分开销 +100：两者之和原 1900 = 原 1800 + 100（两个模块各自文件头 + KDoc）；
  #     TOTAL_LINE_CAP 42500 保持不动 —— 拆分不是扩容（W5 铁律 3 的真判据是总量）。
  #   · 禁止「凑 1800」的分法（那会给 core-context 只留 13 行 = 把死结搬家）：
  #     450（403 实占，余 47）+ 1450（1387 实占，余 63），各自都留真实余量。
  #   · W7 新增功能 +200：core-context 1450 → 1650，容纳 W7 的 SwitchGuard.kt /
  #     SettledCompressPolicy.kt（共 185 行真实功能代码 + KDoc 证据链）。
  #     ⚠️ 与上面的 +100 拆分开销**分开记账**：1900 → 2100 = 1800 + 100(拆分) + 200(功能)。
  #     1450 是 W6-07 按「搬迁 1387 + 拆分开销」给的，从未给新功能留空间；
  #     保留源码 KDoc 比压成 41 行更有价值。TOTAL_LINE_CAP 42500 仍不动
  #     （全仓 main 以 S2 全量重跑日志为准；W6 历史基线 34983 / 42500），
  #     故不构成「把拆分当扩容」。
  #   · context 仍反向依赖 policy/log ⇒ :core-context → :core-kernel 单向，
  #     反方向由 G6 的禁止边钉住（见 FORBIDDEN_EDGES）。
  "core-kernel|400|450"
  # W87 结构专波（C2）：AgentLogStore（207 行）+ 单测从 :core-kernel 拆出为 :core-log
  #   （core-kernel 449/450 触顶，余 1）。**拆的是行数不是上限**：core-kernel 上限 450
  #   一律不动（现只留 policy/AgentPolicy.kt 242 行，余 208）；新模块 400/600 ——
  #   实占 207 行 + 单测，余量由拆出实占行 + 真实余量给出。TOTAL_LINE_CAP 42500 不动。
  "core-log|400|600"
  "core-context|400|1650"
  # W95 结构专波：loop/（17 文件 2683 行）+ AgentRunner/AgentRunnerCancel（224 行）
  #   拆出为 :core-agent-loop ⇒ core-agent 6495 → 3588，**上限 6500 一字不动**（拆的是行数不是上限）。
  #   新模块 400/3100 —— 实占 2907，余 193（单文件 RunState.kt 恰 400，未越单文件线）。
  #   TOTAL_LINE_CAP 42500 不动；拆分开销 0（包名保留 ⇒ 无新文件头）。
  "core-agent|400|6500"
  "core-agent-loop|400|3100"
  # W203 拆分总案第一批：run 载体 + 工具执行管线从 :core-agent-loop 拆出（1211 行；
  #   core-agent-loop 3100/3100 顶格）。**拆的是行数不是上限**：core-agent-loop 上限
  #   400/3100 一字不动（3100 → 1889 实占）；本模块 400/1500 —— 实占 1215
  #   （1211 搬入 + rollbackTerminalEmission KDoc +5 − RunState 头部压缩 2 + ToolApprovalFlow
  #   尾行 1，包名保留开销 0），余 285；单文件最大 RunState 399 < 400。TOTAL_LINE_CAP 49999 不动。
  "core-agent-run|400|1500"
  "core-skills|300|1000"
  "core-mcp|400|1400"
  "core-data|400|4500"
  # W203 拆分总案第二批：附加域子页从 :feature-settings 拆出（1202 行；
  #   feature-settings 3500/3500 顶格）。**拆的是行数不是上限**：feature-settings 上限
  #   500/3500 一字不动（3500 → 2298 实占）；本模块 500/1500 —— 实占 1206
  #   （1202 搬入 + 4 行 R import，namespace 独立 ⇒ R 类落新包），余 294；
  #   单文件最大 McpServerEditScreen 380 < 500。TOTAL_LINE_CAP 49999 不动。
  "core-settings-extras|500|1500"
  # W203 拆分总案第三批：诊断域从 :feature-chat 拆出（639 行；
  #   feature-chat 3520/3520 顶格）。**拆的是行数不是上限**：feature-chat 上限
  #   500/3520 一字不动（3520 → 2881 实占）；本模块 500/900 —— 实占 640
  #   （639 搬入 + 1 行 R import），余 260；单文件最大 DiagnosticsScreen 351 < 500。
  "core-diagnostics|500|900"
  # W203 拆分总案第四批：交互动效层从 :core-design-liquid 拆出（1017 行；
  #   core-design-liquid 4500/4500 顶格）。**拆的是行数不是上限**：core-design-liquid
   #   上限 600/4500 一字不动（4500 → 3483 实占）；本模块 600/1300 —— 实占 1017
  #   （三文件零 import 改动、零 R，包名保留开销 0），余 283；单文件最大
  #   DampedDragAnimation 493 < 600。TOTAL_LINE_CAP 49999 不动。
  "core-design-interactive|600|1300"
  # W95 结构专波：feature-chat 的运行状态层（ChatViewModel/ConversationOps/ManualCompress/
  #   ChatHistoryMapper/SessionFootprint/StreamFlushBuffer/ChatSkillInput，7 文件 1371 行）
  #   拆出为 :core-chat-state ⇒ feature-chat 3517 → 2146，**上限 3520 一字不动**。
  #   新模块 500/1500 —— 实占 1375，余 125（单文件 ChatViewModel 495/500）。
  "core-chat-state|500|1500"
  # W107 结构专波：从 :core-chat-state 拆出历史装配层 :core-chat-history
  #   （ManualCompress 238 / ChatHistoryMapper 134 / StreamFlushBuffer 52 = 424 行；
  #    core-chat-state 1499/1500 触顶、ChatViewModel 500/500）。
  #   **拆的是行数不是上限**：core-chat-state 上限 500/1500 一字不动；本模块 400/600
  #   （与 core-log 同档）—— 实占 424、单文件最大 238，余量由拆出实占行 + 真实余量给出。
  #   TOTAL_LINE_CAP 不动（W107 时点 43500 → W114 起 46000；拆模块不动总量）；**包名保留 ⇒ 拆分开销 0**。
  "core-chat-history|400|600"
  # W87 结构专波（C1）：liquid/（33 文件 4079 行）+ motion/（3 文件 242 行）=
  #   4321 行从 :core-design 拆出为 :core-design-liquid（core-design 12600/12600 顶格）。
  #   **拆的是行数不是上限**：core-design 上限 12600 一律不动（现 8279 行，余 4321）；
  #   新模块 600/4400 —— 实占 4321 行，余 79。TOTAL_LINE_CAP 42500 不动。
  #   · W159 功能扩容 4400 → 4500（照 W7 先例「新增功能 +N，分开记账」）：
  #     滚动冻结（BackdropScrollFreeze.kt + DrawBackdropModifier 接线 ≈ 90 行真实功能
  #     代码 + KDoc 证据链 + 判据），真机 p90 40ms → 目标 ≈20ms。TOTAL_LINE_CAP 不动。
  "core-design-liquid|600|4500"
  "core-design|600|12600"
  # W70 拆分（结构专波）：app 1597/1600 触顶 ⇒ 把覆盖层 UI（ConversationDrawer /
  #   AppNavigationBars）拆为 :core-overlay。**拆的是行数不是上限**：单文件 400、
  #   模块 900（两文件 + 择机迁入余量）。TOTAL_LINE_CAP 42500 一律不动 ——
  #   拆分只该让单个模块变轻，不该让全仓变胖。
  "core-overlay|400|900"
  # W7 功能增量 +400/+400：本波要在这两个模块接「会话级自动压缩」「模型切换守卫」
  # 「committedChars 纯函数」「切换确认框与原因文案」。原 3500/3000 是 W2U 搬完 UI 后
  # 按存量给的余量（41 / 79 行），从未给新功能留空间。
  # ⚠️ 与 core-context 的 +200 同属「W7 功能增量」合计 +1000，与 W6-07 的
  #    +100 拆分开销**分开记账**；TOTAL_LINE_CAP 42500 一律不动，全仓 main 仍约
  #    3.5 万 / 42500。单文件 500 上限不动 ⇒ 新逻辑必须外提新文件
  #    （ChatViewModel 488/500 余 16，只许加一行委托）。
  # W16 后用户显式裁决（2026-11-11）：对话框加「/ 指令」「@ 引用」以手动触发 skill，
  #   UI 下拉 + 接线净增约 55 行 ⇒ 3900 → 4000。**这是临时调高，违反本仓「禁调 LINE_CAPS」
  #   铁律，由用户显式裁决覆盖**；TOTAL_LINE_CAP 42500 不动；**不构成先例**；下波触顶仍须
  #   先下沉。风险留痕：此裁决把「拆分」当「扩容」用。
  #   （W67 注释订正：拆分已于 W66 落地 —— feature-chat 3999 → 3437（余 83），
  #    台账 W16-03 行仍 OPEN 是因销账权在用户，不是「还没拆」；「挤掉下沉窗口」的
  #    风险随余量回到 83 已解除。）
  # W66 拆分（R1）：feature-chat 3999/4000 触顶 ⇒ 把纯状态层（ChatUiState / EventReducer /
  #   SessionCompression）下沉为 :core-chat，**拆的是行数不是上限**：
  #   feature-chat 4000 → 3520（原 4000 是 W16 用户临时裁决，注释已写明「下波触顶仍须先拆」），
  #   新增 :core-chat 680。实测：feature-chat 3437（余 83）、core-chat 596（余 84）。
  #   TOTAL_LINE_CAP 42500 一律不动；全仓 main 实际总量只增加**拆分开销 41 行**
  #   （39555 → 39596，即新文件头/包/import，不是功能行）。
  #   两侧余量都 ≥ 80 才够「边测边改」。
  "core-chat|500|680"
  "feature-chat|500|3520"
  # W8 一次性例外：功能波新增「端点高级配置」（数据驱动压缩后仍净增 ~120 行）⇒ 3400→3500。
  # 裁决见 docs/notes/w8-line-budget-ruling.md：TOTAL_LINE_CAP 不动、不构成先例、下波触顶仍须先拆。
  "feature-settings|500|3500"
  # W4 从 :feature-settings 拆出（设置模块 3451 > 3000 触顶 ⇒ 拆分，不是调大上限）。
  # 单文件 600 与 feature-settings 同档：两个页面的原文件都在 300~480 行，
  # 600 是「单个 Screen 文件」的合理上限；2600 是模块预算，不是「先给足再填」。
  "feature-tools|600|2600"
  # W101：技能页从 :feature-settings 迁出（该模块 3497/3500 触顶，上限一字不动）。
  "feature-skills|500|600"
  # W216：壳 UI 层从 :app 拆出（7 文件 1140 行；app 1600/1600 顶格）。**拆的是行数不是上限**：
  #   app 上限 350/1600 一字不动；本模块 400/1400 —— 实占约 1155（1140 搬入 +
  #   ShellCallbacks 17 行 + R import 换行等），余约 245；单文件最大 AppScaffold ~300 < 400。
  #   TOTAL_LINE_CAP 49999 不动。
  "app-ui|400|1400"
  "app|350|1600"
)
# 全仓 main 源集总量上限（01-architecture.md §二：合计上限 ≈ 49 999）
# 42500 = 11 个模块时代的 39900 + :feature-tools 的 2600（W4 新增模块，预算随模块走）。
# ⚠️ 这个数是**预算合计**，不是「可以涨到的水位」：G10 判的是实际行数，
#    触顶的处理永远是拆分，不是调大本常量。
# W5 拆出 :core-kernel 时**没有**调高本常量：那 1198 行是从 core-agent 搬过来的，
# 全仓实际总量没变。给新模块加预算却同时抬高总量上限，等于把「拆分」当成
# 「扩容」用 —— 拆分只该让单个模块变轻，不该让全仓变胖。
# W7 拆出 :core-context 同样**没有**调高：1387 行是从 core-kernel 搬过来的，
# 全仓 main 的历史基线为 34983 / 42500（W6 时点，逐文件累加与 cat 管道两法对拍一致，
# 209 文件）；W7 新增功能后的现值以 S2 全量重跑日志为准，不在此写死。
#
# ---- W101 一次性扩容裁决（用户字面「42500/42500 先审查清理而后可拓展上限」）----
# 顺序是**先清理、再扩容**，且扩容额按实测差额给，不按估算：
#   ① 清理批A（提交 9c5b87d）实测 −77：删 20 个零引用声明，42500 → 42423；
#   ② 本波结构拆分与缺陷修复实测 +215（EndpointOps 外提 135、身份状态机并入
#      ConversationOps、D1/D2/P1-1/D7/A4 的接线与注释）⇒ 42423 → 42638；
#   ③ E（计划工具 + 五格）预算 300、F（skill_create + 技能页）预算 280、
#      接线/测试夹具缓冲 40 ⇒ +620。
#   合计上限 = 42638 + 620 + 42（舍入余量）= 43300（+800）。
# ---- W101 修订（同波唯一一次；E/F 实测后按差额改，仍是一次性）----
#   实测：E（plan 工具 + 五格 UI + 接线）352、F（SkillWriter + skill_create + 新模块
#   技能页/新建表单）421 ⇒ 合计 773，比 620 的估算多 153。已先做两轮真实压缩
#   （删冗余 KDoc 59 行、删未接线的导入入口 14 行），不删事实性 KDoc；
#   修订 +200 ⇒ 43500。**不是"再要一点"**：多出的部分全部有实测文件对应。
#   W102 起冻结在 49999（【W130-G 订正】W101/W114 时点冻结值为 46000，见下方 W130-G 段），
#   不再上调；本波波末实测剩余不结转。
# ---- W114 第三次扩容（用户字面「43500 解冻 / A1 / E2（一次性到底）」）----
#   W113 余 5 是回退不是新空间，赶工在生产代码面零和 ⇒ 用户批准按 W101 形态
#   「先清理 → 按 W113 实测差额一次性拓 TOTAL_LINE_CAP → 同波唯一一次修订」，
#   新值 46000 自 W114 起重新冻结。**46000 为绝对硬顶**：不设分段预留、不设
#   冻结额度、不设结转；B/D 类与 UI 大改共用同一硬顶。「不结转」按原义保留：
#   未用的扩容增量不滚存、不作为后续申请依据。**本次为第 3 次也是最后一次
#   总量扩容，此后触顶只拆不拓、不再申请。** 新额度功能代码占比 ≥70%，
#   逐波登记累计实占；LINE_CAPS 单文件/单模块双上限与 caps 基线本批不调
#   （基线 294e1578 维持；调 UI 模块 cap 须两表同笔 + 基线重生成 + 第四载体）。
# 三条护栏（与裁决件 docs/notes/w101-line-budget-ruling.md 同步）：
#   1) **一次性**：第 3 次也是最后一次总量扩容（W114）；46000 起重新冻结，
#      不再上调；再触顶先拆，不得引用本裁决续加；
#   2) **不结转**：波末 arch-guard 实测若 < 49999，剩余额度作废，不滚存到下一波；
#   3) **超支砍范围**：实测合计超 49999，先砍范围，不二次加上限。
# ---- W130-G 第四次扩容（用户 2026-12-16 字面「批准全仓硬顶拓展至 49999 为上限」）----
#   随 G 线（按钮与胶囊多色配色，wt-w130-G）执行同批落地。W114「第 3 次也是最后一次」
#   的封顶由本次用户字面解除（第 4 次扩容）；新值 49999 自 W130-G 起重新冻结，
#   护栏三条原样沿用（一次性 / 不结转 / 超支砍范围）。**本次仍是用户显式裁决，
#   不构成「可再次申请」的先例**；LINE_CAPS 单文件/单模块双上限与 caps 审阅基线
#   本批不调（基线 294e1578 维持；调 cap 须两表同笔 + 基线重生成 + 第四载体）。
TOTAL_LINE_CAP=49999

# ---- G6：模块边界（禁止的 Gradle 依赖边）
# 只钉**文档声明为硬边**的边，不把 01 的拓扑图当白名单用：
#   ① 01「三条不可逆的边」：core-agent ↛ core-net/core-engine、
#      core-design ↛ 任何业务模块、core-model ↛ 框架（后者由 G8 在源码层钉）
#   ② roadmap G6 列出的 core-agent ↛ net/engine/data/design/skills/mcp
#   ③ 结构常识：core-* ↛ feature-*、feature-* ↛ feature-*、任何模块 ↛ app
# 格式：<模块>|<禁止依赖，逗号分隔>
# W66：新增 :core-chat 后，除 :feature-chat（唯一允许的消费者）与 :app 之外，
#   所有模块一律禁止依赖它 —— 反向边（state → feature-chat / app）必须编译期就红。
# W70：新增 :core-overlay 后，除其唯一消费者（W216 起为 :app-ui，此前为 :app）之外，所有模块一律禁止依赖它
#   （照 W66 的「非消费者 + 自身」模式：14 行加边 + 自身 1 行）；:core-overlay 自身
#   只许依赖 :core-design —— feature-*、业务内核、app 全部列禁。
FORBIDDEN_EDGES=(
  # W89（外审 P1-1）：补 core-log 反向禁边 —— W87 拆出 :core-log 后，
  # core-model 的禁止边表漏了它（其余 17 个模块都在），契约层反向依赖日志模块
  # 会静默通过 G6。core-kernel / core-context 同理补齐（历史漏项，一并收口）。
  # W95 结构专波：新增 :core-agent-loop / :core-chat-state 后，20 个模块的禁边表同步补两行；
  #   唯一放行的新边是「消费者 → 被拆出模块」（core-agent-loop → core-agent、
  #   core-chat-state → core-chat/core-data/core-agent-loop、core-chat → core-agent-loop、
  #   core-data → core-agent-loop、feature-chat → core-chat-state），其余一律列禁。
  "core-model|core-net,core-engine,core-agent,core-kernel,core-log,core-context,core-agent-loop,core-skills,core-mcp,core-data,core-chat-state,core-design,core-design-liquid,feature-chat,core-chat,feature-settings,feature-tools,core-overlay,app,feature-skills,core-chat-history,core-agent-run,core-settings-extras,core-diagnostics,core-design-interactive,app-ui"
  "core-net|core-agent,core-agent-loop,core-engine,core-skills,core-mcp,core-data,core-chat-state,core-design,core-design-liquid,feature-chat,core-chat,feature-settings,feature-tools,core-overlay,app,feature-skills,core-chat-history,core-agent-run,core-settings-extras,core-diagnostics,core-design-interactive,app-ui"
  "core-engine|core-agent,core-agent-loop,core-skills,core-mcp,core-data,core-chat-state,core-design,core-design-liquid,feature-chat,core-chat,feature-settings,feature-tools,core-overlay,app,feature-skills,core-chat-history,core-agent-run,core-settings-extras,core-diagnostics,core-design-interactive,app-ui"
  # W5 新增 :core-kernel —— 纯逻辑基座只依赖纯契约 :core-model，
  # 不认识引擎/网络/持久化；驱动引擎的 EngineBackedSummarizer 刻意留在 core-agent-loop/loop/（G18）。
  # W7：kernel **禁止**反向依赖 :core-context（context → kernel 单向，成环即编译失败）。
  # W87（C2）：kernel 同时禁止 :core-log（log 从 kernel 拆出，单向 core-log → model）。
  # W95：:core-agent-loop / :core-chat-state 都是上层编排，kernel 反向依赖即回环，列禁。
  "core-kernel|core-log,core-context,core-net,core-engine,core-agent,core-agent-loop,core-skills,core-mcp,core-data,core-chat-state,core-design,core-design-liquid,feature-chat,core-chat,feature-settings,feature-tools,core-overlay,app,feature-skills,core-chat-history,core-agent-run,core-settings-extras,core-diagnostics,core-design-interactive,app-ui"
  # W87（C2）新增 :core-log —— 环形缓冲只许依赖 :core-model（SecretRedactor），
  # 不认识内核/引擎/UI；反向边（消费者 → core-log）是允许的，其余全部列禁。
  "core-log|core-kernel,core-context,core-net,core-engine,core-agent,core-agent-loop,core-skills,core-mcp,core-data,core-chat-state,core-design,core-design-liquid,feature-chat,core-chat,feature-settings,feature-tools,core-overlay,app,feature-skills,core-chat-history,core-agent-run,core-settings-extras,core-diagnostics,core-design-interactive,app-ui"
  # W7 新增 :core-context —— 只允许 :core-kernel（policy/log 留在原处）与 :core-model
  # （经 kernel 的 api 传递可见）。其余一律禁止，防止把内核回环或反向依赖 UI。
  # W87（C2）：context 的压缩器静态调用 AgentLogStore ⇒ 允许 :core-log。
  # W107：历史装配层 :core-chat-history 是从本模块拆出的上层，context 能看见但不许回指。
  "core-context|core-net,core-engine,core-agent,core-agent-loop,core-skills,core-mcp,core-data,core-chat-state,core-design,core-design-liquid,feature-chat,core-chat,feature-settings,feature-tools,core-overlay,app,feature-skills,core-chat-history,core-agent-run,core-settings-extras,core-diagnostics,core-design-interactive,app-ui"
  # W95：loop/ 与 AgentRunner 门面拆出为 :core-agent-loop 后，core-agent 只留
  # 工具契约/审批/prompt/记忆/技能工具；回指 :core-agent-loop 是回环（后者 api 依赖前者），列禁。
  "core-agent|core-net,core-engine,core-agent-loop,core-data,core-chat-state,core-design,core-design-liquid,core-skills,core-mcp,feature-chat,core-chat,feature-settings,feature-tools,core-overlay,app,feature-skills,core-chat-history,core-agent-run,core-settings-extras,core-diagnostics,core-design-interactive,app-ui"
  # W95 新增 :core-agent-loop —— 运行编排层，只许依赖 core-agent / kernel / context / log / model；
  # 不认识网络、引擎实现、持久化与 UI。反向边（core-agent → loop）由上一行列禁。
  "core-agent-loop|core-net,core-engine,core-chat,core-skills,core-mcp,core-data,core-chat-state,core-design,core-design-liquid,core-overlay,feature-chat,feature-settings,feature-tools,app,feature-skills,core-chat-history,core-settings-extras,core-diagnostics,core-design-interactive,app-ui"
  # W203 拆分总案第一批新增 :core-agent-run —— run 载体 + 工具执行管线，只许依赖
  # core-agent / core-model / core-kernel / core-log；core-context 已列禁（W205：本模块
  # 零 src/test 文件，ToolResultCommitTest 实际留守 core-agent-loop/src/test，其
  # api(:core-context) 自给；将来建独立测试源集确需 core-context 时移出禁边并注明仅限 test）；
  # 消费者 = core-agent-loop（唯一，上一行已放行）。
  "core-agent-run|core-net,core-engine,core-agent-loop,core-skills,core-mcp,core-data,core-chat,core-chat-state,core-chat-history,core-design,core-design-liquid,core-overlay,feature-chat,feature-settings,feature-tools,feature-skills,app,core-settings-extras,core-diagnostics,core-design-interactive,core-context,app-ui"
  "core-skills|core-net,core-engine,core-agent-loop,core-mcp,core-data,core-chat-state,core-design,core-design-liquid,feature-chat,core-chat,feature-settings,feature-tools,core-overlay,app,feature-skills,core-chat-history,core-agent-run,core-settings-extras,core-diagnostics,core-design-interactive,app-ui"
  "core-mcp|core-engine,core-agent-loop,core-skills,core-data,core-chat-state,core-design,core-design-liquid,feature-chat,core-chat,feature-settings,feature-tools,core-overlay,app,feature-skills,core-chat-history,core-agent-run,core-settings-extras,core-diagnostics,core-design-interactive,app-ui"
  # W95：AppContainer.agentRunnerFor() 的返回类型 AgentRunner 来自 :core-agent-loop ⇒ 该边放行；
  # :core-chat-state 反向依赖 :core-data（AppContainer），core-data 回指即回环，列禁。
  "core-data|core-design,core-design-liquid,core-chat-state,feature-chat,core-chat,feature-settings,feature-tools,core-overlay,app,feature-skills,core-chat-history,core-agent-run,core-settings-extras,core-diagnostics,core-design-interactive,app-ui"
  # W95 新增 :core-chat-state —— 运行状态层（ViewModel + 会话操作），只许依赖
  # core-chat / core-data / core-agent / core-agent-loop / core-context / core-kernel / core-log / core-model；
  # 不认识网络、引擎实现、设计系统与其它 feature。
  "core-chat-state|core-net,core-engine,core-skills,core-mcp,core-design,core-design-liquid,core-overlay,feature-chat,feature-settings,feature-tools,app,feature-skills,core-agent-run,core-settings-extras,core-diagnostics,core-design-interactive,app-ui"
  # W107 新增 :core-chat-history —— 历史装配层（纯函数 + 纯内存结构），只许依赖
  # :core-model / :core-chat / :core-context / :core-kernel（即 build.gradle.kts 里
  # 那四条 project 依赖）；其余全部列禁。反向边（:core-chat-state / :feature-chat →
  # 本模块）才是合法消费者方向，上一行与 feature-chat 行**刻意不放** core-chat-history。
  "core-chat-history|core-net,core-engine,core-log,core-agent,core-agent-loop,core-skills,core-mcp,core-data,core-chat-state,core-design-liquid,core-design,core-overlay,feature-chat,feature-settings,feature-tools,feature-skills,app,core-agent-run,core-settings-extras,core-diagnostics,core-design-interactive,app-ui"
  # W87（C1）新增 :core-design-liquid —— 渲染内核只许依赖 androidx（零业务零 project 依赖），
  # 也不认识 core-design 本身（反向边 core-design → core-design-liquid 才合法）。
  "core-design-liquid|core-model,core-net,core-engine,core-kernel,core-log,core-context,core-agent,core-agent-loop,core-skills,core-mcp,core-data,core-chat-state,core-design,feature-chat,core-chat,feature-settings,feature-tools,core-overlay,app,feature-skills,core-chat-history,core-agent-run,core-settings-extras,core-diagnostics,core-design-interactive,app-ui"
  "core-design|core-model,core-agent,core-agent-loop,core-net,core-engine,core-skills,core-mcp,core-data,core-chat-state,feature-chat,core-chat,feature-settings,feature-tools,core-overlay,app,feature-skills,core-chat-history,core-agent-run,core-settings-extras,core-diagnostics,app-ui"
  # W70 新增 :core-overlay —— 覆盖层 UI 只许依赖 :core-design（设计系统是它的唯一基座）。
  # feature-* / 业务内核 / net / data / app 全部列禁：覆盖层不认识导航与领域模型，
  # 文案与图标由调用方注入。core-design 反向 ↛ core-overlay（上一行钉住）。
  # W87（C1）：core-overlay 的 AppNavigationBars import liquid.interactive ⇒ 允许
  # :core-design-liquid（经 core-design 的 api 传递或显式声明）。
  "core-overlay|core-model,core-net,core-engine,core-kernel,core-log,core-context,core-agent,core-agent-loop,core-chat,core-skills,core-mcp,core-data,core-chat-state,feature-chat,feature-settings,feature-tools,app,feature-skills,core-chat-history,core-agent-run,core-settings-extras,core-diagnostics,app-ui"
  # W66 新增 :core-chat —— 状态层只允许 :core-model / :core-agent（经 api 可见 kernel/context），
  # 禁止直连其余内核 / UI / 壳；也禁止反向依赖 :feature-chat（后者才是它的消费者）。
  # W95：EventReducer 用 :core-agent-loop 的 TRUNCATED_KIND ⇒ 该边放行；:core-chat-state 是其上层，列禁。
  "core-chat|core-net,core-engine,core-kernel,core-log,core-context,core-skills,core-mcp,core-data,core-chat-state,core-design,core-design-liquid,feature-chat,feature-settings,feature-tools,core-overlay,app,feature-skills,core-chat-history,core-agent-run,core-settings-extras,core-diagnostics,core-design-interactive,app-ui"
  # W95：ChatViewModel 等状态层拆到 :core-chat-state ⇒ 该边放行（api 传递）；
  # UI 不许直连 :core-agent-loop（AgentRunner 的消费点已随 ViewModel 迁走）。
  "feature-chat|core-net,core-engine,core-agent-loop,core-skills,core-mcp,feature-settings,feature-tools,core-overlay,app,feature-skills,core-agent-run,core-settings-extras,core-design-interactive,app-ui"
  "feature-settings|core-net,core-engine,core-agent-loop,core-skills,core-mcp,core-chat-state,feature-chat,core-chat,feature-tools,core-overlay,app,feature-skills,core-chat-history,core-agent-run,core-diagnostics,core-design-interactive,app-ui"
  # W203 拆分总案第二批新增 :core-settings-extras —— 附加域子页，只许依赖
  # core-model / core-data / core-design / core-log / core-mcp；消费者 =
  # feature-settings（唯一，上一行不放行本模块即合法方向）。
  "core-settings-extras|core-net,core-engine,core-agent,core-agent-loop,core-agent-run,core-context,core-kernel,core-chat,core-chat-state,core-chat-history,core-skills,core-design-liquid,core-overlay,feature-chat,feature-settings,feature-tools,feature-skills,app,core-diagnostics,core-design-interactive,app-ui"
  # W203 拆分总案第三批新增 :core-diagnostics —— 诊断域，只许依赖
  # core-model / core-data / core-chat / core-design；消费者 = feature-chat（轨迹卡）
  # 与 app（诊断入口）。
  "core-diagnostics|core-net,core-engine,core-agent,core-agent-loop,core-agent-run,core-context,core-kernel,core-log,core-skills,core-mcp,core-chat-state,core-chat-history,core-design-liquid,core-overlay,feature-chat,feature-settings,core-settings-extras,feature-tools,feature-skills,core-design-interactive,app-ui"
  # W203 拆分总案第四批新增 :core-design-interactive —— 交互动效层，零 project 依赖
  #（照 :core-design-liquid charter：只认识 androidx / kotlinx）；消费者 = core-design
  #（Glass* 组件）与 core-overlay（AppNavigationBars）。
  "core-design-interactive|core-model,core-net,core-engine,core-kernel,core-log,core-context,core-agent,core-agent-loop,core-agent-run,core-skills,core-mcp,core-data,core-chat,core-chat-state,core-chat-history,core-design,core-design-liquid,core-overlay,feature-chat,feature-settings,core-settings-extras,core-diagnostics,feature-tools,feature-skills,app,app-ui"
  # W4 新增：:feature-tools 与 :feature-settings 同档（feature ↛ feature、↛ app）。
  # 刻意**不**把 core-data 列进来：文件浏览走 java.io / SAF，工具页只读 ToolRegistry，
  # 当前不需要持久化模块。若将来需要，那是「新增一条模块边界」——
  # 同时改本表与 01-architecture.md §一，而不是只在 build.gradle.kts 里加一行依赖。
  "feature-tools|core-net,core-engine,core-agent-loop,core-skills,core-mcp,core-chat-state,feature-chat,core-chat,feature-settings,core-overlay,app,feature-skills,core-chat-history,core-agent-run,core-settings-extras,core-diagnostics,core-design-interactive,app-ui"
  # W101 新增：:feature-skills（技能页 + 新建技能）。与其它 feature 同档：feature ↛ feature、↛ app。
  "feature-skills|core-net,core-engine,core-agent,core-agent-loop,core-skills,core-mcp,core-chat-state,core-chat,feature-chat,feature-settings,feature-tools,core-overlay,app,core-chat-history,core-agent-run,core-settings-extras,core-diagnostics,core-design-interactive,app-ui"
  # W216 新增 :app-ui —— 壳 UI 层，只许依赖 core-model / core-data / core-design /
  #   core-design-liquid / core-overlay / core-diagnostics / feature-chat /
  #   feature-settings / feature-skills / feature-tools；消费者 = app（唯一，app 行放行）。
  "app-ui|core-net,core-engine,core-kernel,core-log,core-context,core-agent,core-agent-loop,core-agent-run,core-skills,core-mcp,core-chat,core-chat-state,core-chat-history,core-settings-extras,core-design-interactive,app"
  "app|"
)

# ---- G11 / G13 / G16 / G17 阈值
MAX_METHOD_LINES=120
# ---- G12：AgentRunner 门面行数上限（01-architecture.md §二 app 行预算 + roadmap G12）
AGENT_RUNNER_CAP=200
# W95：AgentRunner 门面随 loop/ 拆出 :core-agent-loop；G12 的上限（200 行）与文件同一份资产。
AGENT_RUNNER_PATH="core-agent-loop/src/main/java/com/rickeal/liquidharness/core/agent/AgentRunner.kt"
# ---- G14：lint baseline 冻结值（只许缩，不许涨）
# 当前实测 1 条（首轮 CI 产出）。修掉后把这里改小，**绝不为了变绿而改大**。
LINT_BASELINE_MAX_ISSUES=1
LINT_BASELINE_PATH="app/lint-baseline.xml"
# ---- G16：中文硬编码棘轮基线（01-architecture.md §五：写死 0，只许不增）
CJK_LITERAL_BASELINE=0
# ---- G21：空转（VACUOUS）条数棘轮（W6 新增，与 G14/G16 同款：只许减不许增）
# 期望「扫描目标集为空」的守卫条数上限。首版实测 1 条：
#   G19（日志不拼凭据）—— core-engine/src/main 的日志调用点 = 0 ⇒ 它守的是空集。
# 逐条登记在 docs/06-deferred-ledger.md 的 W6-03 行。
# ⚠️ 修掉一条（例如给 adapter 接了日志让 G19 真开火）就把这里改小，**绝不为了变绿改大**。
#    改大 = 承认「又多了一条没人看的守卫」而不管，这正是本机制要防的事。
VACUOUS_BASELINE=1
APP_MANIFEST="app/src/main/AndroidManifest.xml"
SETTINGS_FILE="settings.gradle.kts"
# ---- G20：挂账单一台账（W6 新增）
# 判据：所有 docs/handoff-*.md 里出现的 W<数字>-<数字> 形态 ID，必须在台账里存在；
#       台账里每条 CLOSED 行的「证据」列必须非空。
LEDGER_PATH="docs/06-deferred-ledger.md"
HANDOFF_GLOB="docs/handoff-*.md"

# ---- 例外登记表（键 = 守卫 ID，值 = 允许的命中行正则）
# 只登记**已知且已论证**的例外，并写清理由；新增例外必须同时写理由。
# W2U-2 已落地（W127 A 线分支 w127-A）：LiquidBottomTabs.kt（1012 行 / 731 行方法）拆为
# LiquidTabGeometry / LiquidTabDragHost / LiquidTabLayers / 壳 四文件，G10/G11 的
# LiquidBottomTabs 例外正则与 G10_EXCEPTION_CAPS / G11_EXCEPTION_CAPS 对应条目随之摘除
# ——拆分承诺兑现，该例外的「例外面不许再长」cap 机制随例外一并退役（W117 控件已同步改写）。
declare -A EXCEPTIONS=(
  #
  # W99 续波 P0（形态扩面后的历史例外）：G11 识别式从「裸 fun」扩到全修饰符后，
  #   一次暴露 6 个 W99 之前就存在的方法体积超标。它们是历史代码、非本波引入，
  #   且多为复杂 UI/流式组件（与 LiquidBottomTabs 同源：外提曾造成编译破损，
  #   先登记后拆分）。**这里只豁免这 6 个具名方法**：正则锚定「文件:方法名+行数」，
  #   任何其他方法（含这 6 个被改大、或新增的 private/suspend fun）仍必红，
  #   selftest 四条形态变异 + 表达式体正控证明判据对新增真响。
  #   （LiquidBottomTabs() 原为第 7 个豁免项，W2U-2 拆分后摘除。）
  ["G11"]='^core-engine/src/main/java/com/rickeal/liquidharness/core/engine/RemoteLlmEngine\.kt:[0-9]+  runAttempt\(\)|^core-agent-loop/src/main/java/com/rickeal/liquidharness/core/agent/loop/GenerationRound\.kt:[0-9]+  attemptOnce\(\)|^core-design/src/main/java/com/rickeal/liquidharness/core/design/GlassSegmented\.kt:[0-9]+  SegmentedIndicator\(\)|^core-design/src/main/java/com/rickeal/liquidharness/core/design/GlassSlider\.kt:[0-9]+  LiquidSliderTrack\(\)|^feature-chat/src/main/java/com/rickeal/liquidharness/feature/chat/ChatInputBar\.kt:[0-9]+  ChatInputBar\(\)|^core-design-interactive/src/main/java/com/rickeal/liquidharness/core/design/liquid/interactive/DampedDragAnimationGesture\.kt:[0-9]+  gestureModifier\(\)'
  #
  # G18：两个**架构上合法**的引擎调用点。
  #   - RemoteEngineBridge.kt：core-agent 的 LlmEngine 端口 → core-engine 的委托实现，
  #     它的存在正是为了让内核不直接依赖引擎（01-architecture §一 三条不可逆的边）。
  #   - EndpointProbe.kt：设置页「测试连接」，发一条极短请求即取消，不是第二套循环。
  ["G18"]='^core-data/src/main/java/com/rickeal/liquidharness/core/data/(RemoteEngineBridge|EndpointProbe)\.kt:'
)

# ---- G11 例外行数上限（W100）------------------------------------------------
# 为什么需要这一张表：EXCEPTIONS["G11"] 的正则只锚「文件:行号 方法名()」，**不含行数** ⇒
# 给一个已豁免方法继续追加代码，命中行仍匹配正则、仍被当作例外跳过 ⇒ 豁免成了「永久免检」。
# 审查席在 W99 续波实测过：给 `ChatInputBar()` 追加 120 行，G11 仍 OK。
# 这里给每个具名豁免登记「当时的实测行数」：超过上限即判红（= 豁免面收窄到「不许再长」），
# 缩短不受影响（≤ 上限即允许）。键 = <文件相对路径>|<方法名>，值为登记时行数。
declare -A G11_EXCEPTION_CAPS=(
  ["core-engine/src/main/java/com/rickeal/liquidharness/core/engine/RemoteLlmEngine.kt|runAttempt"]=196
  ["core-agent-loop/src/main/java/com/rickeal/liquidharness/core/agent/loop/GenerationRound.kt|attemptOnce"]=142
  ["core-design/src/main/java/com/rickeal/liquidharness/core/design/GlassSegmented.kt|SegmentedIndicator"]=381
  ["core-design/src/main/java/com/rickeal/liquidharness/core/design/GlassSlider.kt|LiquidSliderTrack"]=344
  ["feature-chat/src/main/java/com/rickeal/liquidharness/feature/chat/ChatInputBar.kt|ChatInputBar"]=132
  ["core-design-interactive/src/main/java/com/rickeal/liquidharness/core/design/liquid/interactive/DampedDragAnimationGesture.kt|gestureModifier"]=258
)

# G11 违规行还要求「实测行数 ≤ 登记上限」。解析失败一律返回 1（= 不放行）。
g11_cap_ok() {
  local ln="$1" n path name key cap
  n=$(printf '%s' "$ln" | sed -n 's/.* = \([0-9][0-9]*\) 行.*/\1/p')
  path=$(printf '%s' "$ln" | sed -n 's/^\(.*\.kt\):[0-9][0-9]*  .*/\1/p')
  name=$(printf '%s' "$ln" | sed -n 's/^.*\.kt:[0-9][0-9]*  \([A-Za-z0-9_.]*\)() = .*/\1/p')
  [ -n "$n" ] && [ -n "$path" ] && [ -n "$name" ] || return 1
  key="$path|$name"
  cap="${G11_EXCEPTION_CAPS[$key]:-}"
  [ -n "$cap" ] || return 1
  [ "$n" -le "$cap" ]
}

# ---- G10 例外行数上限（W117，外审 EXT-F 发现1）→ 已随 W2U-2 拆分退役（W127 A 线）----
# 原表只登记 LiquidBottomTabs.kt（cap 1012）。拆分落地后 G10 例外正则已从 EXCEPTIONS
# 摘除 ⇒ 本表与 g10_cap_ok 一并删除（无例外即无 cap 需求；历史形态见 git）。
# 若将来新登记 G10 例外，须同批补回 cap 表 + selftest 控件（W117 先例）。

# =============================================================================
# 基础设施
# =============================================================================

# 源码扫描的公共 grep 参数：排除生成目录 —— build/ 里有 merged manifest、
# 生成源码、KSP 产物，扫进去会出大量假红（旧仓教训）。
#
# ⚠️ 排除目录只在这一个数组里定义一次：GREP_COMMON 与 scan_file_count（VACUOUS 自检的
#    「扫了多少文件」）**都从它派生**。此前两处各写一份，改一处忘另一处会让
#    「grep 扫的面」与「计数扫的面」悄悄分叉 —— 那正是本文件第 4 条纪律要防的形态。
SCAN_EXCLUDE_DIRS=(build .gradle .kotlin .git docs)
GREP_COMMON=(-rnE --binary-files=without-match)
for _excl in "${SCAN_EXCLUDE_DIRS[@]}"; do
  GREP_COMMON+=("--exclude-dir=$_excl")
done
unset _excl
KT_GLOB=(--include=*.kt)
KTS_GLOB=(--include=*.kts --include=*.kt)
# ---- 业务模块的 main 源集（G11 方法体积 / G18 引擎调用点 共用）
# ⚠️ W6 补漏：此前**缺 `core-kernel` 与 `feature-tools`** ⇒ 这两个模块的方法体积与
#    引擎调用点**从未被任何守卫看过**。这不是「新加门禁」，是把已存在的门禁对准它本该
#    覆盖的目录 —— 12 个模块漏 2 个（占 17%），而 core-kernel 恰好是「内核硬化」的落点。
#    漏的原因可复盘：两个模块都是后加的（`feature-tools` W4、`core-kernel` W5），
#    加模块时改的是 `MODULES` / `LINE_CAPS` / G9 三处，**没人回头看 MAIN_PATHS**。
#    ⇒ 纪律：**新增模块时同步检查 MAIN_PATHS / CJK_SCAN_PATHS**（G9 只保证模块数一致，
#       不保证每个模块都被扫）。
#    W7 按同一纪律补 `core-context/src/main`，并同步补齐 CJK_SCAN_PATHS（见该处注释）。
MAIN_PATHS=(core-model/src/main core-net/src/main core-engine/src/main core-agent/src/main
            core-agent-loop/src/main
            # W203：run 载体 + 工具执行管线进方法体积 / 引擎调用点扫描面。
            core-agent-run/src/main
            core-kernel/src/main core-log/src/main core-context/src/main
            core-skills/src/main core-mcp/src/main core-data/src/main
            # W203：附加域子页进方法体积扫描面。
            core-settings-extras/src/main
            # W203：诊断域进方法体积 / 引擎调用点扫描面。
            core-diagnostics/src/main
            # W203：交互动效层进方法体积 / 引擎调用点扫描面。
            core-design-interactive/src/main
            core-chat-state/src/main
            # W107：:core-chat-history 的历史装配层同样要进方法体积 / 引擎调用点扫描面。
            core-chat-history/src/main
            core-design-liquid/src/main core-design/src/main
            core-overlay/src/main
            core-chat/src/main feature-chat/src/main feature-settings/src/main feature-tools/src/main
            feature-skills/src/main
            # W216：壳 UI 层进方法体积 / 引擎调用点扫描面。
            app-ui/src/main
            app/src/main)
# G16 只扫业务模块的 main 源集（app 的文案允许进 strings.xml，且 app 不在棘轮范围）
# W7 按头部纪律「新增模块时同步检查 MAIN_PATHS / CJK_SCAN_PATHS」补齐三处：
#   · core-context/src/main —— 新模块，不能对 G16 失明；
#   · core-kernel/src/main、feature-tools/src/main —— W6 补 MAIN_PATHS 时漏掉的历史项。
# 扩面前用 G16 等价逻辑（awk 剥注释 → grep -P CJK 区）预检：候选行 55 / 1 / 16，
# CJK 命中全部为 0 ⇒ 扩面不引入新红，G16 基线 0 保持不动。
CJK_SCAN_PATHS=(core-model/src/main core-net/src/main core-engine/src/main core-agent/src/main
                core-agent-loop/src/main
                # W203：run 载体 + 工具执行管线（22 = 23 − 1，app 豁免）。
                core-agent-run/src/main
                core-kernel/src/main core-log/src/main core-context/src/main
                core-skills/src/main core-mcp/src/main core-data/src/main
                # W203：附加域子页（23 = 24 − 1，app 豁免）不能对中文棘轮失明。
                core-settings-extras/src/main
                # W203：诊断域（24 = 25 − 1，app 豁免）不能对中文棘轮失明。
                core-diagnostics/src/main
                # W203：交互动效层（25 = 26 − 1，app 豁免）不能对中文棘轮失明。
                core-design-interactive/src/main
                core-chat-state/src/main
                # W107：:core-chat-history（21 = 22 − 1，app 豁免）不能对中文棘轮失明。
                core-chat-history/src/main
                core-design-liquid/src/main core-design/src/main
                core-overlay/src/main
                core-chat/src/main feature-chat/src/main feature-settings/src/main feature-tools/src/main
                feature-skills/src/main
                # W216：壳 UI 层（26 = 27 − 1，app 豁免）不能对中文棘轮失明。
                app-ui/src/main)

OK_COUNT=0
VIOLATION_COUNT=0
FAULT_COUNT=0
VACUOUS_COUNT=0
FAILED_IDS=()
FAULT_IDS=()
VACUOUS_IDS=()

hr() { printf '%s\n' "-------------------------------------------------------------------"; }

# 数**一个文件的行数** —— 本脚本的行数口径**唯一实现**。新增行数判据一律调它，
# 不许再就地写 `wc -l`（写两处就会漂两处，头部 K4 记的正是这类「两份口径」事故）。
#
# ⚠️ 为什么不用 `wc -l`：`wc -l` 数的是**换行符个数**，不是行数。文件末行没有
#    结尾换行（POSIX 文本里合法、编辑器里也常见）时，`wc -l` 会把它整行漏掉 ⇒
#    **静默少算 1**，且不报错 —— 与 K4 的 `xargs | tail -1` 同属「没有告警的错数」。
#    本仓实证（W6-08）：`core-agent/…/loop/CalibrationPolicy.kt` 缺尾换行，
#    `wc -l` = 30 / `awk 'END{print NR}'` = 31；全仓 main 源集逐文件累加
#    `wc` 合计 39655、`awk` 合计 39656，三份外审连续三波点到的「稳定差 1」就是这一个文件。
#    `awk 'END{print NR}'` 数的是**记录**（末行无论有无结尾换行都算一条），故口径正确。
# 空文件 ⇒ 0（`awk` 的 NR 为 0）。文件不存在/不可读 ⇒ 也返回 0 并由调用方保证前提
# （G10 的文件来自 `find -type f`、G12 先判 `-f`），避免空串进入 `[ -gt ]` 触发
# 「integer expression expected」这种**看起来像脚本坏了**的噪声。
count_lines() { # $1 = 文件路径 → stdout 输出行数
  local f="${1:-}" n
  [ -f "$f" ] || { printf '0'; return 0; }
  n="$(awk 'END{print NR}' "$f" 2>/dev/null)"
  printf '%s' "${n:-0}"
}

# -----------------------------------------------------------------------------
# VACUOUS 自检基础设施（W6）
# -----------------------------------------------------------------------------
# 每个守卫在**得出 OK 结论之前**必须调用 `scan_declare <n>`，n = 本次实际参与判定的
# 对象个数（扫了几个文件 / 比对了几条表项 / 看了几个日志调用点）。
#   n = 0  ⇒ 该守卫对空集判绿 ⇒ 输出 VACUOUS（不判红，但可见），计入 VACUOUS_COUNT
#   n > 0  ⇒ 正常 OK
#   未声明 ⇒ SELF_FAULT（判红）：空转自检没接线，等于这条新纪律对该守卫无效
# SCAN_COUNT 在每个终态（ok/violation/fault）里被取走并复位，所以不存在跨守卫的陈旧值。
SCAN_COUNT=-1
scan_declare() { SCAN_COUNT="${1:-0}"; }
scan_take() {
  local n="$SCAN_COUNT"
  SCAN_COUNT=-1
  printf '%s' "$n"
}

# 数「某个守卫实际会去读的源文件数」——供 absent 型守卫与需要自报规模的守卫共用。
# $1 = 1 表示同时收 *.kts（与 guard_absent 的 --with-kts 对齐）；其余参数 = 扫描路径。
# 排除目录从 SCAN_EXCLUDE_DIRS 派生（与 GREP_COMMON 同源）。
scan_file_count() {
  local with_kts="$1"; shift
  local names=(-name '*.kt') ex=() d p n=0 c
  [ "$with_kts" -eq 1 ] && names+=(-o -name '*.kts')
  for d in "${SCAN_EXCLUDE_DIRS[@]}"; do ex+=(-not -path "*/$d/*"); done
  for p in "$@"; do
    [ -e "$p" ] || continue
    c="$(find "$p" -type f \( "${names[@]}" \) "${ex[@]}" -print 2>/dev/null | wc -l | tr -d ' ')"
    [ -n "$c" ] || c=0
    n=$((n + c))
  done
  printf '%s' "$n"
}

guard_ok() {
  local id="$1" desc="$2" extra="${3:-}"
  local n; n="$(scan_take)"
  if [ "$n" -lt 0 ]; then
    # 不声明 = 该守卫不参与空转自检。判红，理由与「目录被改名」同类：
    # 一个没人验证过「它到底在看什么」的守卫，绿也不构成证据。
    guard_fault "$id" "$desc" \
      "VACUOUS 自检未接线：本守卫判 OK 前没有调用 scan_declare <扫描目标数> —— 空转不可见，故判红"
    return 0
  fi
  if [ "$n" -eq 0 ]; then
    VACUOUS_COUNT=$((VACUOUS_COUNT + 1))
    VACUOUS_IDS+=("$id")
    printf '[%s] %-22s VACUOUS  (扫描目标集为空%s)\n' "$id" "$desc" "${extra:+；$extra}"
    return 0
  fi
  OK_COUNT=$((OK_COUNT + 1))
  printf '[%s] %-22s OK%s\n' "$id" "$desc" "${extra:+  ($extra)}"
}

# 违规输出。**例外在这里过滤**（此前 EXCEPTIONS 只声明不读取 = 装饰表）：
# 命中 EXCEPTIONS[id] 正则的行按「已登记例外」跳过，但**必须回显条数** ——
# 例外要可见，否则它就成了新的静默豁免。
# 违规输出。**例外在这里过滤**（此前 EXCEPTIONS 只声明不读取 = 装饰表）：
# 命中 EXCEPTIONS[id] 正则的行按「已登记例外」跳过，但**必须回显条数** ——
# 例外要可见，否则它就成了新的静默豁免。
#
# ⚠️ 调用方把「⇒ 修法提示」也放在 "$@" 末尾（历史形态），它不是**判据**：
# 若把它算进 kept，例外全被跳过也照样判红（实测踩过）。故按前缀 `⇒ ` 分离：
# 判据行决定红绿，提示行永远回显。
guard_violation() {
  local id="$1" desc="$2"; shift 2
  local pat="${EXCEPTIONS[$id]:-}"
  local kept=() hints=() skipped=0 ln blob
  # ⚠️ 逐行展开：调用点普遍是 `guard_violation ID DESC "$(cat "$raw")"`，
  # 即**一个含多行的实参**。直接 `for ln in "$@"` 会把整块当一个元素，
  # 于是「例外正则命中任意一行」⇒ 整块被跳过 ⇒ 真违规和例外一起消失
  # （W2U 实测：G11/G18 因此对 core-model 的变异完全失明，selftest 报 FAIL）。
  local -a lines=()
  for blob in "$@"; do
    while IFS= read -r ln; do lines+=("$ln"); done <<< "$blob"
  done
  for ln in "${lines[@]}"; do
    case "$ln" in
      '⇒ '*) hints+=("$ln"); continue ;;
    esac
    if [ -n "$pat" ] && printf '%s\n' "$ln" | grep -qE -- "$pat"; then
      # G11 追加行数上限（W100）：命中例外正则还不够，还必须不超过登记行数。
      # （G10 侧 cap 已随 W2U-2 拆分退役（W127 A 线）—— 例外与 cap 同生共死。）
      if [ "$id" = "G11" ] && ! g11_cap_ok "$ln"; then
        kept+=("$ln")
      else
        skipped=$((skipped + 1))
      fi
    else
      kept+=("$ln")
    fi
  done
  if [ "${#kept[@]}" -eq 0 ] && [ "$skipped" -gt 0 ]; then
    # 全部命中都是已登记例外 ⇒ 结论仍是 OK，但**必须走 guard_ok**：
    # 这里此前直接 `OK_COUNT++` 并打印 OK，绕过了 VACUOUS 自检（空集也会被印成 OK）。
    # 让两个 OK 出口收敛到同一个函数，是为了让「扫描目标为空」在这一支也可见。
    guard_ok "$id" "$desc" "已登记例外 $skipped 条，见 EXCEPTIONS 表"
    return 0
  fi
  scan_take > /dev/null   # 判违规时不看空转：违规本身就是「它在看」的证据
  VIOLATION_COUNT=$((VIOLATION_COUNT + 1))
  FAILED_IDS+=("$id")
  printf '[%s] %-22s VIOLATION\n' "$id" "$desc"
  if [ "${#kept[@]}" -gt 0 ]; then printf '%s\n' "${kept[@]}" | sed 's/^/      /'; fi
  if [ "${#hints[@]}" -gt 0 ]; then printf '%s\n' "${hints[@]}" | sed 's/^/      /'; fi
  if [ "$skipped" -gt 0 ]; then printf '      （另有 %d 条已登记例外被跳过）\n' "$skipped"; fi
  return 0
}

guard_fault() {
  local id="$1" desc="$2" reason="$3"
  scan_take > /dev/null   # 复位，避免陈旧值漏进下一个守卫的 guard_ok
  FAULT_COUNT=$((FAULT_COUNT + 1))
  FAULT_IDS+=("$id")
  printf '[%s] %-22s SELF_FAULT\n' "$id" "$desc"
  printf '      %s\n' "$reason"
  printf '      ⇒ 守卫自身故障按**判红**处理（绿不代表合规，可能代表守卫没在看）\n'
}

# 把捕获到的命中行里的「整行注释 / KDoc 行」滤掉（纪律 4：钉代码形态不钉裸子串）
strip_comment_hits() {
  # 输入：grep -rn 输出（file:line:content）；输出：去掉注释行后的文本
  grep -vE '^[^:]+:[0-9]+:[[:space:]]*(//|\*|/\*)' || true
}

# absent 型守卫：命中即违规。
# $1=id $2=desc $3=正则  $4=额外过滤（ALLOW 正则，空串表示不过滤）  其余=扫描路径
guard_absent() {
  local id="$1" desc="$2" re="$3" allow="$4"; shift 4
  # 路径位置里可以夹一个 `--with-kts` 开关：把扫描范围从「仅 *.kt」扩到「*.kts + *.kt」。
  # G4a/G5a 的判据钉的是 Gradle 脚本行，此前只收 *.kt ⇒ 从落地起结构性失明、
  # 永远绿（selftest 抓到；这也是「进了 CI 也永远绿」的典型形态）。
  local with_kts=0 arg
  local paths=()
  for arg in "$@"; do
    case "$arg" in
      --with-kts) with_kts=1 ;;
      *) paths+=("$arg") ;;
    esac
  done
  local glob=("${KT_GLOB[@]}")
  if [ "$with_kts" -eq 1 ]; then glob=("${KTS_GLOB[@]}"); fi
  local p
  for p in "${paths[@]}"; do
    if [ ! -e "$p" ]; then
      guard_fault "$id" "$desc" "扫描目标不存在：$p —— 守卫会永远绿，故判红（目录被改名？）"
      return
    fi
  done

  local raw filtered
  # VACUOUS 自检：absent 型守卫的「扫描目标」= 它实际 grep 到的源文件数。
  # 目录存在但里面一个 .kt 都没有时，grep 退出码 1 ⇒ 会被判成「无命中 = OK」，
  # 而它其实什么都没看。这一行让那种形态变成 VACUOUS。
  scan_declare "$(scan_file_count "$with_kts" "${paths[@]}")"
  raw="$(mktemp)"; filtered="$(mktemp)"
  # ⚠️ 关键：grep 的 rc 必须在这里捕获，绝不让管道参与（纪律 2）
  grep "${GREP_COMMON[@]}" "${glob[@]}" "$re" "${paths[@]}" > "$raw" 2>&1
  local rc=$?

  case "$rc" in
    0)
      cp "$raw" "$filtered"
      # 过滤 1：已知例外
      if [ -n "$allow" ]; then
        grep -vE "$allow" "$filtered" > "${filtered}.tmp" 2>/dev/null || true
        mv "${filtered}.tmp" "$filtered"
      fi
      # 过滤 2：注释行（纪律 4）
      strip_comment_hits < "$filtered" > "${filtered}.tmp" 2>/dev/null || true
      mv "${filtered}.tmp" "$filtered"
      if [ -s "$filtered" ]; then
        local n; n="$(wc -l < "$filtered" | tr -d ' ')"
        guard_violation "$id" "$desc" "$(cat "$filtered")"
        guard_violation_note "$n"
      else
        guard_ok "$id" "$desc" "命中均在注释/例外内"
      fi
      ;;
    1)
      guard_ok "$id" "$desc"
      ;;
    *)
      guard_fault "$id" "$desc" "grep 退出码 $rc（正则写坏 / 路径不可读 / 目标被改名）"
      head -n 3 "$raw" 2>/dev/null | sed 's/^/      /'
      ;;
  esac
  rm -f "$raw" "$filtered" "${filtered}.tmp" 2>/dev/null
}

# 给 violation 补一行计数（拆成函数是为了让 guard_absent 的调用点保持一行）
guard_violation_note() {
  printf '      ⇒ 共 %s 处命中（明细见上）\n' "$1"
}

# present 型守卫：必须命中，且**必须自己 echo 证据**（纪律 3）。
# $1=id $2=desc $3=正则 $4=文件
guard_present() {
  local id="$1" desc="$2" re="$3" file="$4"
  if [ ! -f "$file" ]; then
    guard_fault "$id" "$desc" "目标文件不存在：$file"
    return
  fi
  # VACUOUS 自检：present 型守卫的判定对象就是**这一个文件**，文件缺失已由上一行判
  # SELF_FAULT ⇒ 走到这里目标集恒为 1，不存在「扫空集」形态。显式声明而不是省略，
  # 是为了让「本守卫参与空转自检」这件事在代码里可查（省略会被 guard_ok 判红）。
  scan_declare 1
  local raw rc
  raw="$(mktemp)"
  grep -nE "$re" "$file" > "$raw" 2>&1
  rc=$?
  case "$rc" in
    0) guard_ok "$id" "$desc" "$(head -n 1 "$raw" | cut -c1-60)" ;;
    1) guard_violation "$id" "$desc" "缺少必需声明：$re  （文件：$file）" \
         "⇒ 「必须存在」型断言不能靠 grep -q：它无输出，失败会被当成『无命中=OK』而变僵尸规则" ;;
    *) guard_fault "$id" "$desc" "grep 退出码 $rc（$file 不可读？）" ;;
  esac
  rm -f "$raw" 2>/dev/null
}

# =============================================================================
# G1 网络栈收口（[N-alias: N1]）
# =============================================================================
g1() {
  local raw; raw="$(mktemp)"
  local paths=(.) p
  grep "${GREP_COMMON[@]}" "${KT_GLOB[@]}" \
    'okhttp3|java\.net|URL\(' . > "$raw" 2>&1
  local rc=$?
  # VACUOUS 自检：G1 的判定对象是「全仓 .kt 里出现网络栈的那些行」，
  # 目标集 = 被 grep 的源文件数（0 个文件时「无命中」不构成合规证据）。
  scan_declare "$(scan_file_count 0 .)"
  case "$rc" in
    0)
      # 允许：core-net/ 之内（全仓唯一允许发 HTTP 的模块）
      # 允许：core-net/ 之内；以及 **src/test/** —— 测试里的 java.net 是本地假 server
      # 夹具（EndpointProbeTest 用 JDK HttpServer 验「HTML 200 不算通过」），
      # 它不出网、也不是第二套网络栈。判据只该管生产代码。
      strip_comment_hits < "$raw" | grep -vE '^\./core-net/|/src/test/' > "${raw}.f" 2>/dev/null || true
      if [ -s "${raw}.f" ]; then
        guard_violation "G1" "网络栈收口" "$(cat "${raw}.f")" \
          "⇒ 网络栈只允许出现在 core-net/（旧仓守卫 #5 的反向：不是『禁网络』而是『收口』）"
      else
        guard_ok "G1" "网络栈收口" "命中仅在 core-net/ 与注释内"
      fi
      ;;
    1) guard_ok "G1" "网络栈收口" ;;
    *) guard_fault "G1" "网络栈收口" "grep 退出码 $rc" ;;
  esac
  rm -f "$raw" "${raw}.f" 2>/dev/null

  # G1b：传输层不认识供应商 —— core-net 不得引用 core.engine
  guard_absent "G1b" "传输层不认识供应商" \
    'com\.rickeal\.liquidharness\.core\.engine' \
    '' core-net/src/main
}

# =============================================================================
# G2 禁进程执行
# =============================================================================
g2() {
  guard_absent "G2" "禁进程执行" \
    'Runtime\.getRuntime|\.exec\(|ProcessBuilder' '' .
}

# =============================================================================
# G3 禁动态代码加载
# =============================================================================
g3() {
  guard_absent "G3" "禁动态代码加载" \
    'DexClassLoader|PathClassLoader|loadClass' '' .
}

# =============================================================================
# G4 禁依赖黑名单（.kts 与 libs.versions.toml 双扫）
# =============================================================================
g4() {
  # (a) Gradle 脚本：只钉**依赖/插件声明行**，不钉裸子串
  #     —— 裸 `ksp` 会命中 `MinSdkSpec`（大小写不敏感），裸 `room` 会命中注释里的「禁 Room」。
  guard_absent "G4a" "禁依赖黑名单(.kts)" \
    '^[[:space:]]*(implementation|api|compileOnly|runtimeOnly|kapt|ksp|annotationProcessor|testImplementation|androidTestImplementation|classpath|id|alias)[[:space:]]*\(.*(ksp|kapt|room|hilt|dagger|koin|retrofit|coil|sqldelight)' \
    '' . --with-kts

  # (b) 版本目录：只扫非注释行
  if [ ! -f gradle/libs.versions.toml ]; then
    guard_fault "G4b" "禁依赖黑名单(toml)" "gradle/libs.versions.toml 不存在"
    return
  fi
  local raw rc
  raw="$(mktemp)"
  grep -nE '^(room|hilt|dagger|koin|retrofit|coil|sqldelight|ksp|kapt)' gradle/libs.versions.toml > "$raw" 2>&1
  rc=$?
  # VACUOUS 自检：目标集 = 版本目录里被逐行比对的条目数（文件缺失已由上面判 SELF_FAULT）
  scan_declare "$(grep -c '' gradle/libs.versions.toml 2>/dev/null | tr -d ' ')"
  case "$rc" in
    0) guard_violation "G4b" "禁依赖黑名单(toml)" "$(sed 's/^/      /' "$raw")" ;;
    1) guard_ok "G4b" "禁依赖黑名单(toml)" ;;
    *) guard_fault "G4b" "禁依赖黑名单(toml)" "grep 退出码 $rc" ;;
  esac
  rm -f "$raw" 2>/dev/null
}

# =============================================================================
# G5 禁 jitpack
# =============================================================================
g5() {
  guard_absent "G5a" "禁 jitpack 仓库" 'jitpack\.io|maven\("jitpack' '' . --with-kts
  # 「必须存在」型：仓库收口必须显式声明（否则模块级 repositories{} 能悄悄加回来）。
  # W201（G15 系注释免疫普查同型）：行首形态 —— settings.gradle.kts 注释行里的字面量不再满足判据。
  guard_present "G5b" "仓库收口声明" \
    '^[[:space:]]*repositoriesMode\.set\(RepositoriesMode\.FAIL_ON_PROJECT_REPOS\)' "$SETTINGS_FILE"
}

# =============================================================================
# G6 模块边界（[N-alias: N7]）—— 表驱动
# =============================================================================
g6() {
  local bad=0 details=()
  local entry mod forbid dep f deps
  for entry in "${FORBIDDEN_EDGES[@]}"; do
    mod="${entry%%|*}"
    forbid="${entry#*|}"
    f="$mod/build.gradle.kts"
    if [ ! -f "$f" ]; then
      guard_fault "G6" "模块边界" "缺少 $f —— 边界无法校验，判红"
      return
    fi
    [ -z "$forbid" ] && continue
    # 只取**代码行**里的 project(":x")（注释行先剔掉：本仓 core-agent 的注释里
    # 恰好写着 `implementation(project(":core-net"))`，裸子串会误判）
    deps="$(grep -vE '^[[:space:]]*(//|\*|/\*)' "$f" 2>/dev/null \
            | grep -oE 'project\(":[a-z-]+"\)' 2>/dev/null \
            | sed 's/project("://; s/")//' || true)"
    local IFS=','
    for dep in $forbid; do
      if printf '%s\n' "$deps" | grep -qx "$dep"; then
        bad=$((bad + 1))
        details+=("$f -> :$dep  （禁止边：$mod ↛ $dep）")
      fi
    done
    unset IFS
  done
  # VACUOUS 自检：目标集 = 实际比对了多少个模块的禁止边表（表被清空 ⇒ 本守卫失去意义）
  scan_declare "${#FORBIDDEN_EDGES[@]}"
  if [ "$bad" -eq 0 ]; then
    guard_ok "G6" "模块边界" "${#FORBIDDEN_EDGES[@]} 个模块的禁止边均未命中"
  else
    guard_violation "G6" "模块边界" "${details[@]}" \
      "⇒ 硬边来源：01-architecture.md §一「三条不可逆的边」+ roadmap G6"
  fi
}

# =============================================================================
# G7 设计系统零业务
# =============================================================================
# W89（外审 P1-1，W87 轮起挂账）：扫描面补 :core-design-liquid ——
# W87 结构专波把 liquid/ 4321 行下沉到新模块后，G7 只扫 core-design/src/main，
# 新模块成为「零业务」判据的盲区（4326 行设计系统代码无人看守）。
g7() {
  guard_absent "G7" "设计系统零业务" \
    'com\.rickeal\.liquidharness\.core\.(model|agent|net|engine|skills|mcp|data)' \
    '' core-design/src/main core-design-liquid/src/main
}

# =============================================================================
# G8 契约层纯 Kotlin
# =============================================================================
g8() {
  guard_absent "G8" "契约层纯 Kotlin" \
    '^[[:space:]]*import[[:space:]]+(android\.|androidx\.|java\.net\.)' \
    '' core-model/src/main
}

# =============================================================================
# G9 模块数一致
# =============================================================================
g9() {
  if [ ! -f "$SETTINGS_FILE" ]; then
    guard_fault "G9" "模块数一致" "$SETTINGS_FILE 不存在"
    return
  fi
  local includes dirs detail=()
  includes="$(grep -hE '^[[:space:]]*include[[:space:]]*\(' "$SETTINGS_FILE" 2>/dev/null \
              | grep -oE '"[^"]+"' | wc -l | tr -d ' ')"
  # 实际目录数：MODULES 里每个都必须是真目录（缺一个就判红，不做「跳过」）
  dirs=0
  local m
  for m in "${MODULES[@]}"; do
    if [ -d "$m" ] && [ -f "$m/build.gradle.kts" ]; then
      dirs=$((dirs + 1))
    else
      detail+=("模块目录/构建脚本缺失：$m（目录或 build.gradle.kts 不存在）")
    fi
  done
  local arr_len="${#MODULES[@]}"
  # ---- W95（拆分必改面第 7 项）：「扫描面」件数守恒断言 ----
  # 只保证 include==MODULES==目录，仍可能「新模块没进 MAIN_PATHS / 禁边表 / CJK 扫描面」
  # ⇒ 该模块的行数闸门、方法体积、引擎调用点、中文棘轮全部静默失明（W6 的 2/12 漏扫同型）。
  # 这里把「每个模块都被各扫描面覆盖」变成机器判据，而不是靠人记得。
  # ---- W107：第 8 项扫描面「LINE_CAPS 覆盖」 ----
  # 历史缺口（实读确认）：上面只断言 MODULES / 目录 / MAIN_PATHS / FORBIDDEN_EDGES / CJK，
  # **完全没有校验 LINE_CAPS**；而 g10() 只遍历 LINE_CAPS ⇒ 从表里删掉新模块那一行，
  # 全仓没有任何守卫会红（G10 只是少算该模块的行数，总量更小更「合规」）。
  # 这是「新加模块时没人回头看扫描面」的结构性空洞（与 W6 的 MAIN_PATHS 漏扫同型），
  # 故与前四项并列成机器判据 —— 不新增 G 编号、不改 G10 内部逻辑。
  local main_cnt cjk_cnt edge_cnt linecap_cnt
  main_cnt="${#MAIN_PATHS[@]}"
  cjk_cnt="${#CJK_SCAN_PATHS[@]}"
  edge_cnt="${#FORBIDDEN_EDGES[@]}"
  linecap_cnt="${#LINE_CAPS[@]}"
  # ---- W108：第 9 项扫描面「LINE_CAPS 值 ↔ 架构预算表对账」 ----
  # W107 第 8 面只断「每个模块在 LINE_CAPS 有行」，不断「那一行的 cap 值正确」。
  # 历史缺口（外审实测）：把 core-chat-history|400|600 改成 |400|6000 ⇒ arch-guard rc=0
  # 全绿（G10 只判实占 ≤ cap，抬高 cap 不受任何约束）⇒ W101「按实测差额微调、不按估算
  # 一次抬」的治理要求没有机器证据。本面对两份同源表逐模块对值：
  #   机器源 = 本脚本 LINE_CAPS；人读源 = docs/01-architecture.md §二预算表。
  # 解析格式契约（改动预算表排版前必读）：只认行首 `| `:<module>` |` 这一种形态，
  # 模块名以小写字母开头（排除文档里 `| `:69-88` |` 这类行号引用）；数字列剥
  # `**粗体**` 与括号尾注。fail-closed 是**设计**：排版变成加粗模块名 / 换列序 /
  # 代码块形态 ⇒ 解析 0 行 ⇒ FAULT（不是 VACUOUS 绿），不会静默放行；射程已登记
  # 在 W109 勘误索引（evidence/raw/w109/g0_errata_index_w109.txt）—— 改预算表排版
  # 必须同步本解析。解析数 ≠ 模块数 ⇒ detail 判红。
  local BUDGET_TABLE="docs/01-architecture.md"
  local budget_rows=() budget_cnt=0 budget_mod budget_fcap budget_tcap entry bm bf bt
  if [ -f "$BUDGET_TABLE" ]; then
    while IFS='|' read -r _ bm _ bf bt _rest; do
      bm="$(printf '%s' "$bm" | tr -d ' `:*')"
      bf="$(printf '%s' "$bf" | tr -d ' *')"
      bt="$(printf '%s' "$bt" | sed 's/[（(].*$//' | tr -d ' *')"
      case "$bm" in
        [a-z]*) [ -n "$bf" ] && [ -n "$bt" ] && budget_rows+=("$bm|$bf|$bt") ;;
      esac
    done < <(awk '/^## 二、/{f=1;next} /^## /{if(f)exit} f && /^\| `:[a-z][a-z0-9-]*` \|/' "$BUDGET_TABLE")
  fi
  budget_cnt="${#budget_rows[@]}"
  if [ "$budget_cnt" -eq 0 ]; then
    guard_fault "G9" "模块数一致" \
      "架构预算表「$BUDGET_TABLE」§二解析出 0 条 cap 行（对账无法进行，按故障处理不放行）"
    return
  fi
  # ---- W109：第 10 项扫描面「caps 审阅基线锚」（cap 值的第三锚） ----
  # W108 第 9 面的历史缺口（外审独立复现 D3）：LINE_CAPS 与预算表**同时**把
  # core-chat-history 的 600 改成 6000 ⇒ arch-guard 仍 rc=0 全绿 —— 两份同源表互相
  # 一致，但「这 22 条 cap 值是否经过审阅」没有机器判据（G10 只判实占 ≤ cap，抬 cap
  # 反而更宽松；W101「按实测差额微调、不按估算一次抬」此前只靠人工评审）。本面给
  # cap 表加第三锚（MiniMax Code「source gate 钉住审阅过的哈希」同款思路，只学机制）：
  #   机器源 = 本脚本 LINE_CAPS；人读源 = 架构预算表；审阅锚 = scripts/caps-baseline.sha256
  #   （由 scripts/gen-caps-baseline.sh 生成；三载体须同一笔提交同改）。
  # 单边改 LINE_CAPS（第 9 面）、单边改预算表（第 9 面）、双载体静默同改但基线不动
  # （本面）⇒ 任一即红。合法抬 cap = 三载体同改（含重生成基线），必然在同一笔 diff
  # 里显式出现。
  # 口径：22 条 `mod|fcap|tcap` LC_ALL=C sort 后逐行拼接取 sha256（排序避免数组条目
  # 换序不换值造成哈希漂移）。fail-closed：基线缺失 / 非 caps_sha256=<64hex> 形态
  # ⇒ FAULT（不是 VACUOUS 绿）。
  local CAPS_BASELINE="scripts/caps-baseline.sha256"
  local caps_hash caps_anchor
  caps_hash="$(printf '%s\n' "${LINE_CAPS[@]}" | LC_ALL=C sort | sha256sum | awk '{print $1}')"
  caps_anchor="$(sed -n 's/^caps_sha256=\([0-9a-f]\{64\}\)$/\1/p' "$CAPS_BASELINE" 2>/dev/null | head -n 1)"
  if [ -z "$caps_anchor" ]; then
    guard_fault "G9" "模块数一致" \
      "caps 审阅基线「$CAPS_BASELINE」缺失或非 caps_sha256=<64hex> 形态（cap 值第三锚失明，按故障处理不放行）"
    return
  fi
  if [ "$caps_hash" != "$caps_anchor" ]; then
    detail+=("LINE_CAPS 哈希与 caps 审阅基线不一致：现算=${caps_hash:0:12}… 基线=${caps_anchor:0:12}…（抬高 cap 属显式政策变更，须三载体同改：LINE_CAPS + 架构预算表 + 重生成 scripts/caps-baseline.sha256；不许双载体静默同改）")
  fi
  if [ "$budget_cnt" -ne "$arr_len" ]; then
    detail+=("架构预算表 cap 行数 $budget_cnt ≠ MODULES $arr_len（缺行或重复 ⇒ 值对账失明）")
  fi
  # 逐模块值对账：LINE_CAPS 与预算表必须同 fcap/tcap；任一侧缺行已在上面计数判红。
  # match_cnt 记**值对账成功数**（与解析行数 budget_cnt 分列打印 —— 外审 P2：OK 串里
  # 的「预算表对值=N」曾只是解析行数，名实不符）。
  local lc_mod lc_rest lc_fcap lc_tcap match_cnt=0 budget_match
  for entry in "${LINE_CAPS[@]}"; do
    lc_mod="${entry%%|*}"; lc_rest="${entry#*|}"
    lc_fcap="${lc_rest%%|*}"; lc_tcap="${lc_rest#*|}"
    budget_match=""
    for bm in "${budget_rows[@]}"; do
      if [ "${bm%%|*}" = "$lc_mod" ]; then budget_match="$bm"; break; fi
    done
    if [ -z "$budget_match" ]; then
      detail+=("LINE_CAPS 有 $lc_mod 但架构预算表缺该行 —— 值对账失明")
      continue
    fi
    budget_fcap="${budget_match#*|}"; budget_fcap="${budget_fcap%%|*}"
    budget_tcap="${budget_match##*|}"
    if [ "$lc_fcap" != "$budget_fcap" ] || [ "$lc_tcap" != "$budget_tcap" ]; then
      detail+=("LINE_CAPS 值与架构预算表不一致：$lc_mod 脚本=$lc_fcap|$lc_tcap 预算表=$budget_fcap|$budget_tcap（抬高 cap 属显式政策变更，须三载体同改，不许单边静默）")
    else
      match_cnt=$((match_cnt + 1))
    fi
  done
  for m in "${MODULES[@]}"; do
    printf '%s\n' "${MAIN_PATHS[@]}" | grep -qx "$m/src/main" \
      || detail+=("MAIN_PATHS 缺 $m/src/main —— 方法体积/引擎调用点对该模块失明")
    printf '%s\n' "${FORBIDDEN_EDGES[@]}" | grep -q "^$m|" \
      || detail+=("FORBIDDEN_EDGES 缺 $m 行 —— 模块边界对该模块失明")
    printf '%s\n' "${LINE_CAPS[@]}" | grep -q "^$m|" \
      || detail+=("LINE_CAPS 缺 $m 行 —— 行数闸门对该模块失明")
    if [ "$m" != "app" ]; then
      printf '%s\n' "${CJK_SCAN_PATHS[@]}" | grep -qx "$m/src/main" \
        || detail+=("CJK_SCAN_PATHS 缺 $m/src/main —— 中文棘轮对该模块失明")
    fi
  done
  # VACUOUS 自检：目标集 = 参与五方比对的模块数
  scan_declare "$arr_len"

  if [ "${#detail[@]}" -gt 0 ]; then
    guard_violation "G9" "模块数一致" "${detail[@]}" \
      "⇒ roadmap §5.2 G9：include 数 == MODULES 数组长度 == 实际目录数；且每个模块都在 MAIN_PATHS / FORBIDDEN_EDGES / CJK_SCAN_PATHS（app 豁免 CJK）/ LINE_CAPS（W107 第 8 项；LINE_CAPS 缺行 ⇒ 行数闸门对该模块失明）；且 LINE_CAPS 每行的 fcap|tcap 必须与 docs/01-architecture.md §二预算表同值（W108 第 9 项）；且 LINE_CAPS 的 sha256 必须与 scripts/caps-baseline.sha256 审阅锚相等（W109 第 10 项；抬高 cap 属显式政策变更，三载体须同改：LINE_CAPS + 预算表 + 重生成基线，双载体静默同改必红）"
    return
  fi
  if [ "$includes" -ne "$arr_len" ] || [ "$dirs" -ne "$arr_len" ] \
     || [ "$main_cnt" -ne "$arr_len" ] || [ "$edge_cnt" -ne "$arr_len" ] \
     || [ "$linecap_cnt" -ne "$arr_len" ] \
     || [ "$cjk_cnt" -ne "$((arr_len - 1))" ]; then
    guard_violation "G9" "模块数一致" \
      "settings include = $includes / MODULES = $arr_len / 目录 = $dirs / MAIN_PATHS = $main_cnt / FORBIDDEN_EDGES = $edge_cnt / LINE_CAPS = $linecap_cnt / CJK = $cjk_cnt（应 = 模块数 − 1，app 豁免）" \
      "⇒ 新建模块时先改本脚本的 MODULES，再改 settings.gradle.kts 与其余扫描面（W95 第 7 项 + W107 第 8 项）"
    return
  fi
  guard_ok "G9" "模块数一致" "include=$includes == 数组=$arr_len == 目录=$dirs == MAIN_PATHS=$main_cnt == 禁边表=$edge_cnt == LINE_CAPS=$linecap_cnt == 预算表行=$budget_cnt 值对账=$match_cnt caps锚=${caps_hash:0:8}；CJK=$cjk_cnt（app 豁免）"
}

# =============================================================================
# G10 行数闸门（表驱动）
# =============================================================================
# ⚠️ 复算行数时**不要**用 `find … | xargs wc -l | tail -1`：xargs 分批 ⇒ 多个 `total`
#    行 ⇒ `tail -1` 只留最后一批 ⇒ 静默少算一半且不报错（本仓两人先后踩，差 16 498 行）。
#    正确手法就是本函数用的「逐文件累加」，且单个文件的行数一律走 `count_lines()`
#    （`awk 'END{print NR}'`）—— **不用 `wc -l`**：`wc -l` 数换行符，缺尾换行的末行
#    会被静默漏算 1（W6-08，本仓实证 CalibrationPolicy.kt 30 vs 31）。四要素见头部 K4。
g10() {
  local bad=0 detail=() total_all=0 total_files=0
  local entry mod fcap tcap dir n files f lines mod_total
  for entry in "${LINE_CAPS[@]}"; do
    mod="${entry%%|*}"; entry="${entry#*|}"
    fcap="${entry%%|*}"; tcap="${entry#*|}"
    dir="$mod/src/main"
    # 缺文件/缺目录 ⇒ 判红，不是跳过（旧仓「空守卫永远绿」）
    if [ ! -d "$dir" ]; then
      bad=$((bad + 1))
      detail+=("$dir 不存在 —— 行数闸门对该模块未行使，判红")
      continue
    fi
    files="$(find "$dir" -type f -name '*.kt' 2>/dev/null | sort)"
    if [ -z "$files" ]; then
      # 模块还没有源码：合法（roadmap 允许空目录先就位），但要可见
      # （W70 展示性改进：不再只在 --verbose 才打 —— 正常态也要看得见各模块行数）。
      printf '      [G10] %-16s 0 文件（模块尚未实现，跳过行数检查）\n' "$mod"
      continue
    fi
    mod_total=0
    total_files=$((total_files + $(printf '%s\n' "$files" | wc -l | tr -d ' ')))
    while IFS= read -r f; do
      [ -z "$f" ] && continue
      n="$(count_lines "$f")"
      mod_total=$((mod_total + n))
      if [ "$n" -gt "$fcap" ]; then
        bad=$((bad + 1))
        detail+=("$f = $n 行 > 单文件上限 $fcap（$mod）")
      fi
    done <<< "$files"
    total_all=$((total_all + mod_total))
    if [ "$mod_total" -gt "$tcap" ]; then
      bad=$((bad + 1))
      detail+=("$mod 模块总量 $mod_total 行 > 上限 $tcap")
    fi
    # W70 展示性改进（只加展示，判据阈值与判定逻辑一行不动）：各模块行数不再只在
    # --verbose 才见 —— 零违规分支也打印「全仓合计 + 各模块行数」。行前缩进 6 格，
    # 不会被 selftest 的守卫区段解析（`index($0,"[G10]")==1`）当成守卫头行。
    printf '      [G10] %-16s 文件数=%-3s 总行=%-6s (上限 %s/%s)\n' \
      "$mod" "$(printf '%s\n' "$files" | wc -l | tr -d ' ')" "$mod_total" "$fcap" "$tcap"
  done
  if [ "$total_all" -gt "$TOTAL_LINE_CAP" ]; then
    bad=$((bad + 1))
    detail+=("全仓 main 源集合计 $total_all 行 > 上限 $TOTAL_LINE_CAP")
  fi
  # VACUOUS 自检：目标集 = 实际被数了行数的 .kt 文件数（全仓 0 个 ⇒ 行数闸门无事可做）
  scan_declare "$total_files"
  # W70 展示性改进（只加展示，判据阈值与判定逻辑一行不动）：「全仓合计」不再只在
  # --verbose / 违规分支才见。放在这里而不是 guard_ok 的 extra 里，是因为本仓 G10 的
  # 零违规结论常年走「已登记例外」路径（LiquidBottomTabs.kt 超限被 EXCEPTIONS 过滤），
  # 那条路径会用自带 extra 覆盖 guard_ok 入参 —— 合计必须自己独立打印才恒可见。
  printf '      [G10] 全仓合计 %s/%s（各模块行数见上）\n' "$total_all" "$TOTAL_LINE_CAP"
  # ---- W102：冻结值「护栏条文 / 文档主表 / 主值」同值机械对账 ----
  # 病根（W101 外审三份报告同向 P1）：`TOTAL_LINE_CAP` 改成 43500，而说主值的护栏条文
  # 仍写 43300 —— 下一波照文档执行会「一开工就判红」。人眼对账已经漏过一次，改机器判。
  # 射程（如实）：只认**三种终态句式** ——「冻结在 <N>」「实测若 < <N>」「合计上限 ≈ <N>」。
  # W101 真实缺陷同时落在护栏 1（冻结在）与护栏 2（实测若 <）里，故两条都必须覆盖；
  # 历史叙述句式（「42500→43300→43500」「同波修订（43300 → 43500）」）不匹配 ⇒ 不会误报。
  # 未覆盖形态（`上限定为 43300` / `43,300` 等）由本段 KDoc 明示为射程外，不做白名单式放宽。
  printf '      [G10] 冻结值对账扫描面：scripts/arch-guard.sh + docs/notes/w101-line-budget-ruling.md + docs/01-architecture.md（终态句式仅此三文件；新文档引入终态句式须评审入面，射程外形态不判）\n'
  local cap_lines raw_caps raw cn f grep_rc
  # W103（外审 P1②）：取值面先验 —— 载体缺件时 grep 仍会对余下文件命中并 PASS
  #（旧实现 2>/dev/null + 管道末端 sort 恒 0 把 rc 吞掉 ⇒ 缺一个载体静默变绿）。
  for f in scripts/arch-guard.sh docs/notes/w101-line-budget-ruling.md docs/01-architecture.md; do
    [ -f "$f" ] || { bad=$((bad + 1)); detail+=("冻结值对账：载体文件缺失 $f（取值面不完整 ⇒ 按故障处理）"); }
  done
  # W103：grep 的 rc 不再被管道吞 —— rc=1（无命中）走下面的空转分支；rc≥2（取值故障）显式 FAULT。
  grep_rc=0
  raw_caps="$(grep -hoE '冻结在 ?[0-9]{5}|实测若 ?< ?[0-9]{5}|合计上限 ≈ ?[0-9]{2} ?[0-9]{3}' \
      scripts/arch-guard.sh docs/notes/w101-line-budget-ruling.md docs/01-architecture.md)" || grep_rc=$?
  cap_lines="$(printf '%s\n' "$raw_caps" | sort -u)"
  if [ "$grep_rc" -ge 2 ]; then
    bad=$((bad + 1))
    detail+=("冻结值对账：取值命令 rc=$grep_rc（fail-closed ⇒ 按故障处理）")
  fi
  if [ -z "$cap_lines" ]; then
    bad=$((bad + 1))
    detail+=("冻结值对账：三个载体里一个终态句式都没找到（判据空转 ⇒ 按故障处理）")
  fi
  # W104（P2①）：三载体**各至少一条**计数断言。W103 只要求三载体合计至少一条，
  # 把任一载体的终态句式整行删掉（文件仍在）仍会 PASS —— 逐载体 grep -c，任一为 0 必红。
  # 射程不扩：仍只这三个文件；detail 不写任何带旧值的完整终态句式（自命中防御）。
  local cap_carrier cap_hits
  for cap_carrier in scripts/arch-guard.sh docs/notes/w101-line-budget-ruling.md docs/01-architecture.md; do
    [ -f "$cap_carrier" ] || continue   # 缺件已由上面的 -f 先验分支登记，避免重复计数
    cap_hits="$(grep -cE '冻结在 ?[0-9]{5}|实测若 ?< ?[0-9]{5}|合计上限 ≈ ?[0-9]{2} ?[0-9]{3}' "$cap_carrier" 2>/dev/null)" || cap_hits="0"
    [ "${cap_hits:-0}" != "0" ] && continue
    bad=$((bad + 1))
    detail+=("冻结值对账：载体「$cap_carrier」缺失终态句式（三载体各须至少一条）")
  done
  # 逐条比对，并把**命中的原文**写进 detail —— 三种句式必须能分别归因，
  # 否则两条护栏各改一处时无法分辨是哪一句判红（selftest 用例也依赖这一点）。
  while IFS= read -r raw; do
    [ -n "$raw" ] || continue
    cn="$(printf '%s' "$raw" | grep -oE '[0-9]{2} ?[0-9]{3}' | tr -d ' ')"
    if [ "$cn" != "$TOTAL_LINE_CAP" ]; then
      bad=$((bad + 1))
      detail+=("冻结值对账：「$raw」≠ 主值 TOTAL_LINE_CAP=$TOTAL_LINE_CAP")
    fi
  done <<< "$cap_lines"
  if [ "$bad" -eq 0 ]; then
    guard_ok "G10" "行数闸门" "$(printf '%s' "${#LINE_CAPS[@]}") 个模块 / 全仓合计 $total_all/$TOTAL_LINE_CAP（各模块行数见上）"
  else
    guard_violation "G10" "行数闸门" "${detail[@]}" \
      "⇒ 触顶的处理是**拆分**，不是调大上限（01-architecture.md §二）"
  fi
}

# =============================================================================
# G11 方法体积（单方法 ≤ 120 行）
# =============================================================================
g11() {
  local raw; raw="$(mktemp)"
  local p
  for p in "${MAIN_PATHS[@]}"; do
    [ -d "$p" ] || continue
    find "$p" -type f -name '*.kt' 2>/dev/null | while IFS= read -r f; do
      [ -z "$f" ] && continue
      awk -v F="$f" -v CAP="$MAX_METHOD_LINES" '
        BEGIN {
          # W99 续波 P0（G11 形态盲区）：旧判据只认裸 fun，private/override/suspend/
          # internal 等修饰符前缀一律漏扫（全仓约 49% 方法不在判据域）。这里把「fun 前
          # 可有任意顺序的修饰符/简单注解」纳入识别；标识符提取同用 funre 吃掉前缀。
          mod="(private|protected|public|internal|override|suspend|inline|open|final|abstract|operator|infix|tailrec|external|expect|actual|data|inner|sealed|companion|const|lateinit|value)"
          tok="(" mod "|@[[:alnum:]_.]+)"
          funre="^[[:space:]]*(" tok "[[:space:]]+)*fun[[:space:]]+"
        }
        function braces(s,   n,i,c) {
          n=0
          for (i=1;i<=length(s);i++) { c=substr(s,i,1); if (c=="{") n++; else if (c=="}") n-- }
          return n
        }
        function parens(s,   n,i,c) {
          n=0
          for (i=1;i<=length(s);i++) { c=substr(s,i,1); if (c=="(") n++; else if (c==")") n-- }
          return n
        }
        {
          line=$0; sub(/\r$/,"",line)
          if (inbody) {
            depth += braces(line)
            if (depth <= 0) {
              len = NR - start + 1
              if (len > CAP) printf "%s:%d  %s() = %d 行（上限 %d）\n", F, start, name, len, CAP
              inbody=0; depth=0
            }
            next
          }
          if (line ~ funre) {
            # W99 判据修正：新 fun 出现 ⇒ 上一个「待配对」的 fun 是表达式体（无块），
            # 必须清 pending。否则随后任意一行的行尾 `{` 会把计数起点错配到那个
            # 表达式体函数上（实测：ChatViewModel.importConversation 被算成 199 行，
            # 而它实际 3 行）。这是**判据误报**，不是放宽上限。
            pending=0
            # W101：名字取签名的**最后一个标识符**（`FlowCollector<T>.runAttempt(` ⇒ runAttempt）。
            # 旧写法 `sub(/[({<].*/,"")` 会在泛型 `<` 处截断，把接收者类型当成方法名 —— 例外表
            # 因此键到一个不存在的方法上，等于豁免了一个错名。
            name=line; sub(funre,"",name)
            _p=index(name,"("); if (_p>0) name=substr(name,1,_p-1)
            _n=split(name,_parts,"."); name=_parts[_n]
            if (line ~ /\{[[:space:]]*$/) {
              start=NR; inbody=1; depth=braces(line); if (depth<=0) inbody=0
            } else {
              # W99 续波 P0：形态扩面后带修饰符的表达式体也进本分支。只在括号未配平
              # （= 多行签名，行尾 `{` 在后续行）时挂 pending；单行表达式体（括号已
              # 配平、行尾无 `{`）绝不挂，避免后续任意 `{` 行被错配成函数体。
              pd=parens(line)
              if (pd>0) { pending=1; pstart=NR; pname=name; pacc=pd }
            }
          } else if (pending==1) {
            # 多行签名：只在括号真正闭合的那一行判定；闭合行带 `{` 才算块体，
            # `): Boolean = expr` 这类表达式体直接丢弃 pending（不产生体积计数）。
            pacc+=parens(line)
            if (pacc<=0) {
              pending=0
              if (line ~ /\{[[:space:]]*$/) {
                name=pname; start=pstart; inbody=1; depth=braces(line); if (depth<=0) inbody=0
              }
            }
          }
        }' "$f"
    done
  done > "$raw" 2>&1
  # W101/G11：例外键必须唯一 —— 同名重载会让「一个名字」的豁免覆盖两个方法（审查线实测：
  # 追加 130 行的 `ChatInputBar(extra: Int)` 仍被旧 cap 表放行）。这里统计声明次数，
  # 非 1 即写入违规行（不带 `:行号` ⇒ 不会被 EXCEPTIONS 正则放行，必红）。
  local _key _path _name _simple _cnt
  for _key in "${!G11_EXCEPTION_CAPS[@]}"; do
    _path="${_key%%|*}"; _name="${_key#*|}"
    _simple="${_name##*.}"
    [ -f "$_path" ] || continue
    _cnt="$(grep -cE "^[[:space:]]*((private|protected|public|internal|override|suspend|inline|open|final|abstract|operator|infix|tailrec|external|expect|actual)[[:space:]]+)*fun[[:space:]]+([A-Za-z0-9_]+(<[^>]*>)?\.)?${_simple}[[:space:]]*\(" "$_path" 2>/dev/null || true)"
    if [ "${_cnt:-0}" -ne 1 ]; then
      printf '%s  %s() = 例外键不唯一（同名声明 %s 处；豁免必须一名一方法）\n' "$_path" "$_simple" "$_cnt" >> "$raw"
    fi
  done

  # VACUOUS 自检：目标集 = 被逐文件扫过方法体积的 .kt 文件数
  scan_declare "$(scan_file_count 0 "${MAIN_PATHS[@]}")"
  if [ -s "$raw" ]; then
    guard_violation "G11" "方法体积" "$(cat "$raw")" \
      "⇒ 上限 $MAX_METHOD_LINES 行；超限 = 拆方法，不是加注释（roadmap G11）"
  else
    guard_ok "G11" "方法体积" "全部方法 ≤ $MAX_METHOD_LINES 行"
  fi
  rm -f "$raw" 2>/dev/null
}

# =============================================================================
# G12 AgentRunner 门面行数
# =============================================================================
g12() {
  if [ ! -f "$AGENT_RUNNER_PATH" ]; then
    guard_fault "G12" "AgentRunner 门面" "文件不存在：$AGENT_RUNNER_PATH（门面缺失 = 校验未行使，判红）"
    return
  fi
  # 行数口径与 G10 同一实现（`count_lines` / `awk NR`），不用 `wc -l`：缺尾换行会少算 1。
  local n; n="$(count_lines "$AGENT_RUNNER_PATH")"
  scan_declare 1   # 目标集 = 这一个门面文件（缺失已在上方判 SELF_FAULT）
  if [ "$n" -gt "$AGENT_RUNNER_CAP" ]; then
    guard_violation "G12" "AgentRunner 门面" \
      "$AGENT_RUNNER_PATH = $n 行 > 上限 $AGENT_RUNNER_CAP" \
      "⇒ AgentRunner 只做装配与门面，循环细节归 loop/（旧仓 2900 行前车之鉴）"
  else
    guard_ok "G12" "AgentRunner 门面" "$n 行 ≤ $AGENT_RUNNER_CAP"
  fi
}

# =============================================================================
# G13 测试方法形态（@Test 必须返回 void；反引号名无 JVM 非法字符）
# =============================================================================
g13() {
  local raw; raw="$(mktemp)"
  local tests; tests="$(find . -path ./.git -prune -o -path '*/src/test/*' -name '*.kt' -print 2>/dev/null)"
  if [ -z "$tests" ]; then
    guard_fault "G13" "测试方法形态" "找不到任何 src/test 下的 .kt（扫描面为空，判红）"
    rm -f "$raw"; return
  fi
  while IFS= read -r f; do
    [ -z "$f" ] && continue
    awk -v F="$f" '
      {
        line=$0; sub(/\r$/,"",line)
        t=line; sub(/^[[:space:]]+/,"",t)
        if (t ~ /^@Test([[:space:]]|$)/) { intest=1; next }
        if (intest) {
          if (t ~ /^@/) next                     # 其他注解，继续等 fun
          if (t ~ /^fun[[:space:]]/) {
            # 反引号名里的 JVM 非法字符：. ; [ / ]
            if (t ~ /^fun[[:space:]]+`/) {
              nm=t; sub(/^fun[[:space:]]+`/,"",nm); sub(/`.*/,"",nm)
              if (nm ~ /[.;\[\]\/]/)
                printf "%s:%d 反引号测试名含 JVM 非法字符（. ; [ / ]）: %s\n", F, NR, nm
            }
            # 返回类型：`) : Type` —— JUnit4 要求 void
            if (t ~ /\)[[:space:]]*:[[:space:]]*[A-Za-z_]/)
              printf "%s:%d @Test 方法带返回类型（JUnit4 必须 void，否则整类 initializationError）\n", F, NR
            intest=0
          } else if (t != "") { intest=0 }
        }
      }' "$f"
  done <<< "$tests" > "$raw" 2>&1
  # VACUOUS 自检：目标集 = 被逐行解析的测试文件数（0 个已在上面判 SELF_FAULT，这里再声明一次）
  scan_declare "$(printf '%s\n' "$tests" | wc -l | tr -d ' ')"
  if [ -s "$raw" ]; then
    guard_violation "G13" "测试方法形态" "$(cat "$raw")"
  else
    guard_ok "G13" "测试方法形态" "$(printf '%s\n' "$tests" | wc -l | tr -d ' ') 个测试文件"
  fi
  rm -f "$raw" 2>/dev/null
}

# =============================================================================
# G14 lint baseline 只缩
# =============================================================================
g14() {
  if [ ! -f "$LINT_BASELINE_PATH" ]; then
    guard_fault "G14" "lint baseline 只缩" \
      "$LINT_BASELINE_PATH 不存在 —— 删掉 baseline 不是「缩小」，是让 lint 失去豁免依据，判红"
    return
  fi
  local n; n="$(grep -c '<issue' "$LINT_BASELINE_PATH" 2>/dev/null | tr -d ' ')"
  [ -z "$n" ] && n=0
  # VACUOUS 自检：目标集 = 这一个 baseline 文件。**条目数为 0 是合法终态**（存量清零），
  # 不是「扫空集」—— 棘轮此时仍在做一次真实判定（0 ≤ 冻结值）。故记 1 而不是 n。
  scan_declare 1
  if [ "$n" -gt "$LINT_BASELINE_MAX_ISSUES" ]; then
    guard_violation "G14" "lint baseline 只缩" \
      "$LINT_BASELINE_PATH 有 $n 条 > 冻结值 $LINT_BASELINE_MAX_ISSUES" \
      "⇒ baseline 只许缩（修掉存量后删条目），regen 把新问题冻进 baseline = 僵尸豁免"
  else
    guard_ok "G14" "lint baseline 只缩" "$n 条 ≤ 冻结值 $LINT_BASELINE_MAX_ISSUES"
  fi
}

# =============================================================================
# G15 声明面（INTERNET 权限 + 明文流量关闭 + 禁备份）
# =============================================================================
# G15c 的理由：`android:allowBackup` 默认为 **true**，一旦被谁「顺手」改成 true
# 或整条删掉，Auto Backup 会把应用私有目录整体带走 —— 其中就有
# EndpointSecretStore 的 Keystore 信封密文与端点清单（含 baseUrl）。
# 密文在**同机型**上仍可被同一 Keystore 解开，等于把凭据连同它要访问的地址一起
# 打包给云端/换机通道。这不是推演：旧仓 gallery#1325 的真实事故就是备份恢复了
# 一份本不该离开设备的配置。默认值 true ⇒ 必须显式钉成 false，且必须由守卫看着。
#
# ---- W2 外审 §四.1：G15c 扩成「开关 + 排除面」两段（仍是同一个判据编号） ----
# 只钉 `allowBackup="false"` 是**单点**判据：它是 manifest 里的一个布尔值，
# 一次「顺手打开」就整条失效，而守卫看不出任何中间状态。所以同一个 ID 再钉三件事：
#   ② manifest 必须声明 `android:dataExtractionRules`（把排除面接上系统）；
#   ③ 被引用的规则文件必须存在（属性写了但文件被删 = 声明落空，系统静默全量备份）；
#   ④ 规则文件必须同时含 `harness/secrets` 与 `device-transfer` 两个关键词
#      （前者 = 密钥密文确实被排除；后者 = D2D 段确实写了，只写 cloud-backup 时
#       换机流程仍然会把密文带走）。
#      W200 收口（外审 P3-1 + P3-A）：`grep -cF` 只看子串出现次数，有两个盲区 ——
#      a) 注释行里的字面量照常计数，把 `<exclude …/>` 整行注释化仍 OK（排除面静默失效）；
#      b) 只钉了 mcp-servers.json，conversation.json 两条真实 exclude 行零守卫（q1 探针 GREEN）。
#      W200 形态：对每个受保护路径，要求「行首 `<exclude domain="file" path="…"/>`」完整
#      XML 属性形态出现 ≥2 次 —— 注释行不以 `<exclude` 开头，字面量不再满足判据。
#      W201（外审 P3-1 残余 + q1 探针）：「总数 ≥2」仍不分段 —— 把 D2D 段的行删掉、
#      在 cloud-backup 段复制一份（总数仍 2）照样绿，换机流程仍会把文件带走。现按
#      **段**计数：每个受保护路径在 cloud-backup 与 device-transfer 两段里**各**命中 ≥1；
#      受保护清单同批补 `harness/memory.json` / `harness/memory.md`（长期记忆跨设备
#      静默生效，与 conversation.json 同族，理由见 data_extraction_rules.xml 注记）；
#      `$p` 里的 `.` 一并转义（正则未转义的点匹配任意字符）。
# 四条**合并成一次 OK / 一次 VIOLATION**：判据数保持 24 条（CI 与文档都按这个数对齐），
# 且不因为「一处文件缺失连带报三条」把 OK/VIOLATION 计数打乱。
# 语义边界（如实申报）：排除 ≠ 加密。文件仍在应用私有目录，root/调试版可读；
# 这里只回答「系统级备份与换机迁移要不要把它们带走」。
DATA_EXTRACTION_RULES="app/src/main/res/xml/data_extraction_rules.xml"

# W210（外审 B-P3-4）：G15c 受保护路径清单的**第三锚** —— 「清单 + XML 双载体同删」
# 此前无声全绿（删后该路径不再受保护、守卫却 PASS）。清单内容 sha256 对照审阅基线
# scripts/fixtures/g15c-protected-paths.sha256；增删路径须三载体同改（本数组 + XML + 重生成基线）。
G15C_PROTECTED_PATHS=(
  'harness/secrets/'
  'harness/endpoints.json'
  'harness/endpoints.json.corrupt'
  'harness/mcp-servers.json'
  'harness/conversation.json'
  'harness/memory.json'
  'harness/memory.md'
  'harness/memory.json.corrupt'
  'harness/usage.json'
  'harness/usage.json.corrupt'
  'harness/logs/'
  'harness/diagnostics/'
  'datastore/'
)
G15C_BASELINE="scripts/fixtures/g15c-protected-paths.sha256"

# G15c 的 present 型探针：stdout 回证据行 / 问题行，rc 0 = 命中 / 1 = 未命中 / 2 = grep 故障。
# 不用 `grep -q`：它无输出，失败会被当成「无命中 = OK」而变成僵尸规则（纪律 3）。
# 也不用临时文件：本机 Git Bash 的 `mktemp` 返回 `C:\...\Temp/tmp.x`（内嵌盘符），
# 安全钩子会拦 `rm`（[SAFE_DELETE_INVALID_PATH]）⇒ 每次守卫漏一个临时文件。
# 命令替换不经过管道，rc 直接来自 grep，纪律 2 的「管道洗白 rc」在这里不适用。
g15c_decl() { # $1=正则 $2=文件
  local out rc
  out="$(grep -nE "$1" "$2" 2>&1)"
  rc=$?
  case "$rc" in
    0) printf '%s\n' "$out" | head -n 1; return 0 ;;
    1) printf '缺少必需声明：%s  （文件：%s）\n' "$1" "$2"; return 1 ;;
    *) return 2 ;;
  esac
}

g15c() {
  local id="G15c" desc="禁备份"
  if [ ! -f "$APP_MANIFEST" ]; then
    guard_fault "$id" "$desc" "目标文件不存在：$APP_MANIFEST"
    return
  fi

  local hits=() probs=() out rc fault=0 kw cnt

  # ① 开关：显式 false（系统默认 true）
  out="$(g15c_decl 'android:allowBackup="false"' "$APP_MANIFEST")"; rc=$?
  if [ "$rc" -eq 0 ]; then hits+=("$out"); elif [ "$rc" -eq 1 ]; then probs+=("$out"); else fault=1; fi

  # ② 接线：manifest 必须把排除面挂上
  out="$(g15c_decl 'android:dataExtractionRules="@xml/data_extraction_rules"' "$APP_MANIFEST")"
  rc=$?
  if [ "$rc" -eq 0 ]; then hits+=("$out"); elif [ "$rc" -eq 1 ]; then probs+=("$out"); else fault=1; fi

  # ③ 规则文件必须存在（属性写了但文件没了 = 声明落空）
  if [ -f "$DATA_EXTRACTION_RULES" ]; then
    hits+=("存在：$DATA_EXTRACTION_RULES")
  else
    probs+=("缺少必需文件：$DATA_EXTRACTION_RULES")
  fi

    # ④ 关键词（D2D 段存在性）+ 实义排除行（每路径两段各一条，防注释假绿；W201 起按段计数）
    if [ -f "$DATA_EXTRACTION_RULES" ]; then
      for kw in 'device-transfer'; do
        cnt="$(grep -cF -- "$kw" "$DATA_EXTRACTION_RULES" 2>/dev/null | tr -d ' ')"
        [ -n "$cnt" ] || cnt=0
        if [ "$cnt" -gt 0 ]; then
          hits+=("$DATA_EXTRACTION_RULES 含关键词 $kw（$cnt 处）")
        else
          probs+=("缺少关键词：$kw  （文件：$DATA_EXTRACTION_RULES）")
        fi
      done
      for p in "${G15C_PROTECTED_PATHS[@]}"; do
        esc="${p//./\\.}"
        missing=""
        for sect in cloud-backup device-transfer; do
          cnt="$(sed -n "/<$sect>/,/<\/$sect>/p" "$DATA_EXTRACTION_RULES" 2>/dev/null \
            | grep -cE "^[[:space:]]*<exclude domain=\"file\" path=\"$esc\"[[:space:]]*/>" | tr -d ' ')"
          [ -n "$cnt" ] || cnt=0
          if [ "$cnt" -lt 1 ]; then missing="$missing $sect"; fi
        done
        if [ -z "$missing" ]; then
          hits+=("$DATA_EXTRACTION_RULES 实义排除 $p（两段各一条）")
        else
          probs+=("实义排除行缺失（$missing 段须各一条）：$p  （文件：$DATA_EXTRACTION_RULES）")
        fi
      done
      # W210：第三锚 —— 清单内容 sha256 对审阅基线（双载体同删必红）。
      local g15c_hash g15c_anchor
      g15c_hash="$(printf '%s\n' "${G15C_PROTECTED_PATHS[@]}" | LC_ALL=C sort | sha256sum | awk '{print $1}')"
      g15c_anchor="$(sed -n 's/^g15c_paths_sha256=\([0-9a-f]\{64\}\)$/\1/p' "$G15C_BASELINE" 2>/dev/null | head -n 1)"
      if [ -z "$g15c_anchor" ]; then
        probs+=("G15c 受保护清单审阅基线缺失或非 g15c_paths_sha256=<64hex> 形态（$G15C_BASELINE）")
      elif [ "$g15c_hash" != "$g15c_anchor" ]; then
        probs+=("G15c 受保护清单哈希与审阅基线不一致：现算=${g15c_hash:0:12}… 基线=${g15c_anchor:0:12}…（增删路径须同批重生成基线）")
      fi
    fi

  if [ "$fault" -eq 1 ]; then
    guard_fault "$id" "$desc" "grep 退出码 ≥2（$APP_MANIFEST 不可读 / 正则写坏）—— 守卫会永远绿，故判红"
  elif [ "${#probs[@]}" -gt 0 ]; then
    guard_violation "$id" "$desc" "$(printf '%s\n' "${probs[@]}")" \
      "⇒ 四条一起判：allowBackup=false 是开关，dataExtractionRules + 规则文件 + 两个关键词是开关被打开时的第二道闸（理由见 $DATA_EXTRACTION_RULES）"
  else
    # VACUOUS 自检：四条子判据的锚是 manifest 这一个文件（规则文件缺失已进 probs）
    scan_declare 1
    guard_ok "$id" "$desc" "$(printf '%s' "${hits[0]}" | cut -c1-60)"
  fi
}

g15() {
  # W201（G15 系注释免疫横向普查，W197 m03 / W200 G15c 同型收口）：两枚钉从裸子串
  # 改为**行首形态** —— manifest 注释行（`<!-- … -->`）里的字面量不再满足判据。
  # 真实属性行以 `<uses-permission` / `android:usesCleartextTraffic` 起始（前置空白除外）。
  guard_present "G15a" "INTERNET 权限" \
    '^[[:space:]]*<uses-permission[^>]*android\.permission\.INTERNET' "$APP_MANIFEST"
  guard_present "G15b" "禁明文流量" \
    '^[[:space:]]*android:usesCleartextTraffic="false"' "$APP_MANIFEST"
  g15c
}

# =============================================================================
# G16 中文硬编码棘轮（[N-alias: N3]）
# =============================================================================
# 判据：业务模块 main 源集里「含 CJK 的字符串字面量」数 ≤ 基线（0）。
# ⚠️ 两个必须做对的点：
#   ① 先剥注释：KDoc 与行尾注释里的中文**不计**（01-architecture.md §五 明文规定）。
#      本仓 core-* 的注释几乎全中文，不剥注释这条守卫会立刻报几百条假红。
#   ② 只匹配 **CJK 区**（U+4E00–U+9FFF），不能匹配「任何非 ASCII」：
#      AgentPromptComposer.kt 里有 `—`（em dash），拿 [^\x01-\x7F] 判会误报。
cjk_scan() {
  local f
  for f in $(find "${CJK_SCAN_PATHS[@]}" -type f -name '*.kt' 2>/dev/null | sort); do
    awk -v F="$f" '
      {
        line=$0; sub(/\r$/,"",line)
        t=line; sub(/^[[:space:]]+/,"",t)
        if (t ~ /^(\/\/|\*|\/\*)/) next      # 整行注释 / KDoc
        sub(/\/\/.*/,"",line)                # 行尾注释
        if (line ~ /"/) print F ":" NR ":" line
      }' "$f"
  done
}

g16() {
  local p
  for p in "${CJK_SCAN_PATHS[@]}"; do
    if [ ! -d "$p" ]; then
      guard_fault "G16" "中文硬编码棘轮" "扫描目标不存在：$p"
      return
    fi
  done
  local cand; cand="$(mktemp)"
  cjk_scan > "$cand" 2>&1
  # VACUOUS 自检：目标集 = 含字符串字面量的**候选行数**（剥注释后）。
  # 候选为 0 ⇒ 全仓没有字面量可判，「0 处 ≤ 基线 0」是一句没有信息量的话。
  scan_declare "$(grep -c . "$cand" 2>/dev/null | tr -d ' ')"

  # CJK 判定：优先 grep -P（PCRE，能写 \x{4e00}-\x{9fff}）；
  # 不支持时回落 UTF-8 首字节区间（E4–E9 覆盖 U+4E00–U+9FFF），并显式告知。
  local hits; hits="$(mktemp)"
  if printf 'x\n' | grep -qP '[\x{4e00}-\x{9fff}]' 2>/dev/null; then
    grep -P '[\x{4e00}-\x{9fff}]' "$cand" > "$hits" 2>/dev/null
    [ "$VERBOSE" -eq 1 ] && printf '      [G16] CJK 判定后端：grep -P\n'
  else
    local lo hi
    lo="$(printf '\344')"; hi="$(printf '\351')"
    LC_ALL=C grep -E "[$lo-$hi]" "$cand" > "$hits" 2>/dev/null
    [ "$VERBOSE" -eq 1 ] && printf '      [G16] CJK 判定后端：UTF-8 首字节区间（grep -P 不可用）\n'
  fi
  local rc=$?
  if [ "$rc" -ge 2 ]; then
    guard_fault "G16" "中文硬编码棘轮" "CJK 过滤命令退出码 $rc（后端不可用）"
    rm -f "$cand" "$hits"; return
  fi
  local n; n="$(grep -c . "$hits" 2>/dev/null | tr -d ' ')"
  [ -z "$n" ] && n=0
  if [ "$n" -gt "$CJK_LITERAL_BASELINE" ]; then
    guard_violation "G16" "中文硬编码棘轮" "$(cat "$hits")" \
      "⇒ 含中文字面量 $n 处 > 基线 $CJK_LITERAL_BASELINE（只许不增）" \
      "⇒ 修法：文案移到 strings.xml（由 UI 映射），core-* 只留 ASCII 常量/错误码"
  else
    guard_ok "G16" "中文硬编码棘轮" "$n 处 ≤ 基线 $CJK_LITERAL_BASELINE"
  fi
  rm -f "$cand" "$hits" 2>/dev/null
}

# =============================================================================
# G17 @Serializable 禁密钥字段
# =============================================================================
# 判据：`@Serializable` 注解的 class/data class 的**属性声明**里不得出现
# apiKey / secret / password / token（精确名，大小写不敏感）。
#   · 必须钉 `val NAME:` 声明形态 —— 本仓 RemoteEndpoint.kt 的 KDoc 里
#     反复写着「本类不含 apiKey 字段，且永远不许加」，裸子串会把它判成违规。
#   · 不做名字白名单：`maxOutputTokens` / `promptTokens` 这类计数名天然不等于
#     精确名 `token`，精确匹配即可，白名单只会变成新的漏口。
g17() {
  local dir="core-model/src/main"
  if [ ! -d "$dir" ]; then
    guard_fault "G17" "禁密钥字段" "扫描目标不存在：$dir"
    return
  fi
  local raw; raw="$(mktemp)"
  local f
  for f in $(find "$dir" -type f -name '*.kt' 2>/dev/null | sort); do
    awk -v F="$f" '
      function braces(s,   n,i,c) { n=0; for (i=1;i<=length(s);i++){c=substr(s,i,1); if(c=="{")n++; else if(c=="}")n--} return n }
      function parens(s,   n,i,c) { n=0; for (i=1;i<=length(s);i++){c=substr(s,i,1); if(c=="(")n++; else if(c==")")n--} return n }
      {
        line=$0; sub(/\r$/,"",line)
        t=line; sub(/^[[:space:]]+/,"",t)

        if (pending && t ~ /^(data )?class[[:space:]]/) {
          inclass=1; pending=0
          bdepth=braces(line); pdepth=parens(line)
          hadbody=(bdepth > 0); seenparen=(line ~ /\(/)
          next
        }
        if (inclass) {
          # 属性声明（含主构造器里的 val/var）
          if (match(line, /^[[:space:]]*(val|var)[[:space:]]+[A-Za-z_][A-Za-z0-9_]*[[:space:]]*:/)) {
            p=line; sub(/^[[:space:]]*(val|var)[[:space:]]+/,"",p); sub(/[[:space:]]*:.*/,"",p)
            if (tolower(p) ~ /^(apikey|secret|password|token)$/)
              printf "%s:%d  @Serializable 类内出现密钥字段: %s\n", F, NR, p
          }
          bdepth += braces(line); pdepth += parens(line)
          if (bdepth > 0) hadbody=1
          if (hadbody && bdepth <= 0) { inclass=0; next }
          if (!hadbody && seenparen && pdepth <= 0 && line ~ /\)/) { inclass=0 }
          next
        }
        if (t ~ /^@Serializable/) pending=1
      }' "$f"
  done > "$raw" 2>&1
  # VACUOUS 自检：目标集 = 被逐文件解析 @Serializable 类的 .kt 文件数
  scan_declare "$(scan_file_count 0 "$dir")"
  if [ -s "$raw" ]; then
    guard_violation "G17" "禁密钥字段" "$(cat "$raw")" \
      "⇒ 密钥不进可序列化契约：改由 EndpointSecretStore 现取（03-contracts.md §一）"
  else
    guard_ok "G17" "禁密钥字段"
  fi
  rm -f "$raw" 2>/dev/null
}

# =============================================================================
# G18 引擎调用点收口
# =============================================================================
g18() {
  local raw; raw="$(mktemp)"
  grep "${GREP_COMMON[@]}" "${KT_GLOB[@]}" '\.generate\(' "${MAIN_PATHS[@]}" > "$raw" 2>&1
  local rc=$?
  # VACUOUS 自检：目标集 = 实际命中的引擎调用点行数。
  # 若全仓一个 .generate( 调用点都没有（例如内核改走别的事件通道），
  # 「调用点只在 core-agent-loop/loop/」就成了空话 ⇒ 应报 VACUOUS 而不是 OK。
  scan_declare "$(grep -c . "$raw" 2>/dev/null | tr -d ' ')"
  case "$rc" in
    0)
      # 允许：运行编排模块的 loop/ 之内（主循环是唯一该驱动引擎的地方）。
      # W95：loop/ 从 :core-agent 拆出为 :core-agent-loop ⇒ 放行路径随资产迁移，
      # 判定语义不变（仍是「唯一驱动点」而不是「多模块白名单」）。
      strip_comment_hits < "$raw" \
        | grep -vE '^core-agent-loop/src/main/java/com/rickeal/liquidharness/core/agent/loop/' \
        > "${raw}.f" 2>/dev/null || true
      if [ -s "${raw}.f" ]; then
        guard_violation "G18" "引擎调用点收口" "$(cat "${raw}.f")" \
          "⇒ 只有运行编排模块的 loop/ 可以驱动引擎（A3：防止第二套循环悄悄长出来）"
      else
        guard_ok "G18" "引擎调用点收口" "调用点仅在 core-agent-loop/loop/"
      fi
      ;;
    1) guard_ok "G18" "引擎调用点收口" ;;
    *) guard_fault "G18" "引擎调用点收口" "grep 退出码 $rc" ;;
  esac
  rm -f "$raw" "${raw}.f" 2>/dev/null
}

# =============================================================================
# G19 日志不得拼接凭据
# =============================================================================
# 背景（来自 OpenShell 的时序思想）：凭据在**出网前**注入 header，所以日志点必须
# 位于 header 装配**之前**；且日志里只允许出现**键名**（`Authorization`），
# 不允许出现**值**。一旦 `log("Authorization=" + secret)` 落进树里，密钥就会进
# logcat / bug report / 崩溃上报 —— 而它同时是一条「用户看不见的外带通道」。
#
# 判据（只扫 core-engine/src/main —— 全仓唯一持有 `SecretProvider` 的模块）：
#   日志调用（`log(` / `logLine(` / `println(` / `Log.v|d|i|w|e(` / `.info|warn|error|debug|trace(`）
#   的同一行里出现凭据标识符，两种形态都抓：
#     ① 字符串模板：`log("auth=$secret")`、`log("${req.apiKey}")`
#     ② 字符串拼接：`log("auth=" + secret)`、`log("k=" + secrets.secretFor(id))`
#
# 三个必须做对的点（都踩过）：
#   · **钉代码形态，不钉裸子串**（纪律 4）：整行注释 / KDoc 先跳过，行尾注释在
#     扫描时按「引号感知」剥掉 —— 裸 grep 会把 `// log("Authorization=" + secret)`
#     这句**讲这个规则的注释本身**判成违规。
#   · **只认值形态**：`log("Authorization")`（只打键名）必须绿。做法是把不含 `$`
#     的纯字面量整段剥掉，剩下的才是「真的被拼进去的标识符」。反过来若直接匹配
#     标识符，会连「说明性文案」一起判红，守卫第一天就没人看。
#   · **`token` 要带词边界**：`max_tokens` / `promptTokens` / `tokens=` 都不是凭据。
#     无边界匹配会让每个记账日志都变红。
#
# ⚠️ 当前 core-engine **没有任何日志调用点**（本判据的 LOG 计数实测为 0）⇒ 本守卫在
#    真实树上是「0 命中 = OK」。它**不为**「让守卫有意义」而去给引擎加日志（那是倒因
#    为果，日志该由真正需要诊断的 adapter 决定）；它的灵敏度由
#    `arch-guard-selftest.sh` 的 `G19` 变异自证保证（注入 `log("Authorization=" + secret)`
#    必判红）。**未来给 core-engine 接日志时，这条守卫自动开始干活。**
#
# 输出：每个日志调用点打一行 `LOG\t<file>:<line>`（用于回显「看过了几个点」，
# 区分「没命中」与「根本没在看」），违规行打 `<file>:<line>  日志拼接凭据: <原文>`。
g19() {
  local id="G19" desc="日志不拼凭据"
  local dir="core-engine/src/main"
  if [ ! -d "$dir" ]; then
    guard_fault "$id" "$desc" "扫描目标不存在：$dir —— 守卫会永远绿，故判红（目录被改名？）"
    return
  fi
  local raw hits
  raw="$(mktemp)"; hits="$(mktemp)"
  local f rc
  for f in $(find "$dir" -type f -name '*.kt' 2>/dev/null | sort); do
    awk -v F="$f" '
      # 引号感知地剥掉行尾注释与「不含插值的纯字面量」：
      # 剩下的 code 里若还有凭据标识符，说明它真的是被拼进日志的参数。
      function strip_line(s,   i, n, c, out, buf, inq, esc, hasdollar) {
        n = length(s); out = ""; buf = ""; inq = 0; esc = 0; hasdollar = 0
        for (i = 1; i <= n; i++) {
          c = substr(s, i, 1)
          if (inq) {
            if (esc) { buf = buf c; esc = 0; continue }
            if (c == "\\") { buf = buf c; esc = 1; continue }
            if (c == "\"") {
              inq = 0
              if (hasdollar) { out = out " " buf " " }   # 模板串保留内容
              buf = ""; hasdollar = 0
              continue
            }
            if (c == "$") hasdollar = 1
            buf = buf c
            continue
          }
          if (c == "\"") { inq = 1; buf = ""; hasdollar = 0; continue }
          if (c == "/" && substr(s, i + 1, 1) == "/") break
          out = out c
        }
        return out
      }
      {
        line = $0; sub(/\r$/, "", line)
        t = line; sub(/^[[:space:]]+/, "", t)
        if (t ~ /^(\/\/|\*|\/\*)/) next        # 整行注释 / KDoc
        code = strip_line(line)
        islog = 0
        if (code ~ /(^|[^A-Za-z0-9_])(log|logLine|logInfo|logWarn|logError|logDebug|println|print)[[:space:]]*\(/) islog = 1
        if (code ~ /(^|[^A-Za-z0-9_])Log\.[vdiwe][[:space:]]*\(/) islog = 1
        if (code ~ /\.(info|warn|error|debug|trace)[[:space:]]*\(/) islog = 1
        if (!islog) next
        printf "LOG\t%s:%d\n", F, NR
        if (code ~ /(^|[^A-Za-z0-9_])(secrets|secret|apiKeys|apiKey|apikey|api_key|apiSecret|Authorization|authorization|Bearer|bearer|password|passwd|credentials|credential|token)([^A-Za-z0-9_]|$)/)
          printf "%s:%d  日志拼接凭据: %s\n", F, NR, t
      }' "$f" >> "$raw" 2>&1
    rc=$?
    if [ "$rc" -ge 2 ]; then
      guard_fault "$id" "$desc" "awk 退出码 $rc（$f 不可读 / 判据程序写坏）—— 守卫会永远绿，故判红"
      rm -f "$raw" "$hits" 2>/dev/null
      return
    fi
  done

  grep -v '^LOG' "$raw" > "$hits" 2>/dev/null
  local nlog nhit
  nlog="$(grep -c '^LOG' "$raw" 2>/dev/null | tr -d ' ')"; [ -n "$nlog" ] || nlog=0
  nhit="$(grep -c . "$hits" 2>/dev/null | tr -d ' ')"; [ -n "$nhit" ] || nhit=0

  if [ "$nhit" -gt 0 ]; then
    guard_violation "$id" "$desc" "$(cat "$hits")" \
      "⇒ 日志只许出现**键名**（如 Authorization），不许出现值：密钥一旦进日志就等于出网" \
      "⇒ 修法：把日志点挪到 header 装配之前，且只打 endpointId / header 名，不打 header 值"
  else
    # VACUOUS 自检：目标集 = **日志调用点个数**（不是文件数）。
    # 这是本机制的第一个真实用户：core-engine 至今零日志调用点 ⇒ 本守卫守的是空集，
    # 它对现役代码判不出任何东西，灵敏度只由 selftest 的变异自证保证。
    scan_declare "$nlog"
    guard_ok "$id" "$desc" "$nlog 个日志调用点，0 处拼接凭据"
  fi
  rm -f "$raw" "$hits" 2>/dev/null
}

# =============================================================================
# G20 挂账不丢失（W6 新增）
# =============================================================================
# 背景：四份交接各自末尾一张挂账表，没有汇总、没有状态字段 ⇒ 27 条里 **7 条静默丢失**
# （占 26%），丢的全是「不产生新代码的收口活」。最贵的 W3-05（journal / FreezeClock）
# 丢了之后，「从能跑到跑不死」这条线被搁置四波，W5 真机又用一个 33.8K vs 32K 的事故
# 重新发现了同一片未覆盖的面。
#
# 判据（三条一起）：
#   ① `docs/handoff-*.md` 里出现的**每一个** `W<数字>-<数字>` 形态 ID，都必须在
#      `docs/06-deferred-ledger.md` 里有一行（开立记录不能凭空消失）；
#   ② 台账里每条 `CLOSED` 行的「证据」列必须非空（关闭必须有可指认的东西）；
#   ③ 台账里每行的「状态」只允许 OPEN / CARRIED / CLOSED 三值。
#
# 三个必须做对的点：
#   · **提取 ID 用全文扫描而不是解析表格**：表格解析对格式极敏感（列数一变就漏），
#     而「ID 出现在 handoff 正文里」本身就该被登记 —— 全文扫描更严，且不会因为
#     某份 handoff 把挂账写成 `### W3-05` 小标题而失明。
#   · **台账 ID 只认表格第一列且形如 W<数字>-<数字>**：正文里提到的编号（例如
#     「见 W5-01」）不算开立，否则删掉表格行仍会被正文蒙过去。
#   · **不许为了变绿删 handoff 里的 ID**：handoff 是历史记录，改它等于篡改开立事实。
g20() {
  local id="G20" desc="挂账不丢失"
  if [ ! -f "$LEDGER_PATH" ]; then
    guard_fault "$id" "$desc" "台账不存在：$LEDGER_PATH —— 挂账没有单一来源，本条无法行使，判红"
    return
  fi
  local files
  files="$(find docs -maxdepth 1 -type f -name 'handoff-*.md' 2>/dev/null | sort)"
  if [ -z "$files" ]; then
    guard_fault "$id" "$desc" "找不到任何 docs/handoff-*.md —— 没有开立记录可对账，判红（改名/搬迁？）"
    return
  fi

  local handoff_ids ledger_ids
  # shellcheck disable=SC2086  # 需要按词展开（多份 handoff）
  handoff_ids="$(grep -ohE 'W[0-9]+-[0-9]+' $files 2>/dev/null | sort -u)"
  # 台账解析：**先保护 `\|`（markdown 表格里的转义竖线）再按 `|` 切**。
  # 踩过的坑：直接用 `awk -F'|'` 时，证据列里写成 `"*Journal*\|*FreezeClock*"` 的
  # 一行会被多切出几段 ⇒ 状态列读到错位内容 ⇒ 报「非法状态值」，而真实状态是合法的。
  # 这不是台账写错，是解析器不认识 markdown 的转义规则。
  ledger_ids="$(awk '
    {
      line = $0
      if (line !~ /^\|/) next
      gsub(/\\\|/, "\001", line)
      n = split(line, f, /\|/)
      v = f[2]
      gsub(/[`[:space:]]/, "", v)
      if (v ~ /^W[0-9]+-[0-9]+$/) print v
    }' "$LEDGER_PATH" | sort -u)"

  local missing="" hid
  while IFS= read -r hid; do
    [ -n "$hid" ] || continue
    printf '%s\n' "$ledger_ids" | grep -qx -- "$hid" || missing="$missing${missing:+ }$hid"
  done <<< "$handoff_ids"

  local bad_rows
  bad_rows="$(awk '
    {
      line = $0
      if (line !~ /^\|/) next
      gsub(/\\\|/, "\001", line)
      n = split(line, f, /\|/)
      idv = f[2]
      gsub(/[`[:space:]]/, "", idv)
      if (idv !~ /^W[0-9]+-[0-9]+$/) next
      # 重复 ID 判红：同一 ID 两行 ⇒ 同一件事有两个状态 ⇒ 谁真谁假不可判。
      # 这不是假想：W6 收口时我与人同时开了一条 W7-04，台账里真出现过两行，
      # 而「不丢」与「不重」是同一个判据的两面 —— 重了等于两行都可能被后来者当成权威。
      if (idv in seen) {
        printf "%s: 台账出现重复 ID（同一 ID 占两行 ⇒ 状态冲突，删掉旧的那行或改号）\n", idv
      }
      seen[idv] = 1
      if (n != 8) {
        printf "%s: 台账行格式错（按 | 切成 %d 段，应为 6 列 + 首尾空段 = 8）—— 若这是文档里别的表，请把首列改成不以 ID 开头\n", idv, n
        next
      }
      st = f[5]
      gsub(/[`[:space:]]/, "", st)
      if (st != "OPEN" && st != "CARRIED" && st != "CLOSED") {
        printf "%s: 非法状态值「%s」（只允许 OPEN / CARRIED / CLOSED）\n", idv, st
        next
      }
      if (st == "CLOSED") {
        e = f[7]
        gsub(/[[:space:]]/, "", e)
        if (e == "" || e == "-" || e == "—")
          printf "%s: CLOSED 行「证据」列为空（关闭必须能指到 文件:行 或提交号）\n", idv
      }
    }' "$LEDGER_PATH")"

  local n_ids
  n_ids="$(printf '%s\n' "$handoff_ids" | grep -c . | tr -d ' ')"
  [ -n "$n_ids" ] || n_ids=0
  # VACUOUS 自检：目标集 = 从 handoff 里提取到的**去重 ID 数**。
  # 为 0 意味着开立记录里一个编号都没有 ⇒ 本条对账无事可做（那本身就是异常，但
  # 它的形态是「空集」而不是「违规」，所以走 VACUOUS 而不是编一个假红）。
  scan_declare "$n_ids"

  # ⚠️ 问题行必须**逐条作为独立实参**传给 guard_violation（它按换行拆行）。
  #    此前写成未加引号的 `${bad_rows:-}` ⇒ 被词分割成一堆碎片，输出里每条问题
  #    被拆成「W3-05:」/「非法状态值「」（只允许」/「OPEN」/「/」… —— 排障时完全读不懂。
  local -a probs=()
  [ -n "$missing" ] && probs+=("台账缺 ID（handoff 里有、台账里没有）：$missing")
  local ln
  while IFS= read -r ln; do
    [ -n "$ln" ] && probs+=("$ln")
  done <<< "$bad_rows"

  if [ "${#probs[@]}" -gt 0 ]; then
    guard_violation "$id" "$desc" "${probs[@]}" \
      "⇒ 挂账唯一来源是 $LEDGER_PATH；新开一条挂账 = 同时加一行（见该文件 §三 纪律 1）"
  else
    guard_ok "$id" "$desc" "$n_ids 个 handoff ID 全在台账内，CLOSED 行证据均非空"
  fi
}

# =============================================================================
# G21 空转棘轮（W6 新增，**meta 守卫**）
# =============================================================================
# 这是唯一一条判「其它守卫的状态」而不是判树的守卫：`VACUOUS` 条数只许减不许增。
# 为什么必须棘轮：VACUOUS 本身不判红，一旦有人新增一条守空集的守卫，「装了烟感但没火」
# 的条数就会从 1 变成 N，而输出里只是一行字 —— 与 G14（lint baseline）/G16（中文棘轮）
# 同款处置：**只许减，不许增**。
# 它的「扫描目标」= 本轮已产出结论的守卫条数（非空由构造保证，所以它自己不可能是 VACUOUS）。
g21() {
  local id="G21" desc="空转棘轮"
  local seen=$((OK_COUNT + VACUOUS_COUNT + VIOLATION_COUNT))
  scan_declare "$seen"
  if [ "$VACUOUS_COUNT" -gt "$VACUOUS_BASELINE" ]; then
    guard_violation "$id" "$desc" \
      "VACUOUS=$VACUOUS_COUNT > 基线 $VACUOUS_BASELINE（${VACUOUS_IDS[*]:-}）" \
      "⇒ 空转条数只许减不许增：每一条 VACUOUS 都是一条「装了烟感但没火」的守卫。" \
      "⇒ 处置：要么给它接上真实的扫描目标（例：给 core-engine 接日志，让 G19 真开火），" \
      "   要么把守卫连同判据一起删掉。**不要靠调大 VACUOUS_BASELINE 变绿**。"
  else
    guard_ok "$id" "$desc" "VACUOUS=$VACUOUS_COUNT ≤ 基线 $VACUOUS_BASELINE（${VACUOUS_IDS[*]:-无}）"
  fi
}

# =============================================================================
# G22 / G23：W7 新增的两个「被调用」判据（W4 铁律：新增组件必须配被调用判据）。
# =============================================================================
# G22：切换守卫（容量判据）被 UI 行使。`evaluateSwitch` 是 :core-context 顶层函数，
# UI 席约定写入点统一写 `val verdict = evaluateSwitch(...)` 的**赋值形态**。
# 存在型判据：feature-settings/src/main 至少 1 处。钉赋值形态而非裸符号 ——
# KDoc / 测试 / import 里也会出现裸名（假绿）。
g22() {
  local id="G22" desc="切换守卫被调用（evaluateSwitch 赋值形态）"
  local n
  n=$(grep -rnE '^[[:space:]]*val[[:space:]]+[A-Za-z0-9_]+[[:space:]]*=[[:space:]]*evaluateSwitch\(' \
      feature-settings/src/main --include='*.kt' 2>/dev/null \
      | sed 's/^[^:]*:[0-9]*://' | grep -cvE '^[[:space:]]*(\*|//)')
  scan_declare "$n"
  if [ "$n" -ge 1 ]; then
    guard_ok "$id" "$desc" "feature-settings 内 evaluateSwitch 赋值调用 = $n 处"
  else
    guard_violation "$id" "$desc" \
      "feature-settings/src/main 内 0 处「val x = evaluateSwitch(」赋值调用" \
      "⇒ 切换守卫（容量判据）没有任何 UI 写入点行使 ⇒「装不下禁止切换」是空转。" \
      "⇒ 处置：在 SettingsViewModel 三处写入点接 evaluateSwitch，或连策略与测试一起删除。" \
      "   不要靠放宽本守卫变绿（知识库：守卫报红 ≠ 守卫真命中）。"
  fi
}

# G23：会话级自动压缩被调用，且**唯一**调用点在事件分流内。
# `autoCompactOnSettled` 定义在 ConversationOps（`fun ` 前缀，不含 `.`），
# 唯一合法调用点 = ChatViewModel.runOnce 的 collect 内 `.autoCompactOnSettled()`；
# `shouldEvaluate(` 是分流入口（只认 Finished(ModelStopped)）。两件同时成立才 OK。
g23() {
  local id="G23" desc="会话级自动压缩被调用（唯一调用点 + 事件分流）"
  local calls evals
  # 剥「文件:行号」前缀与注释行（KDoc 里也会提到这个方法名，W7 实摔：不剥 ⇒ 3 处假违规；
  # 二次实摔：grep -r 不带 -n 时输出无行号，sed 的「path:行号:」剥离落空 ⇒ 管道整体失效）。
  # W95：ChatViewModel 等运行状态层迁入 :core-chat-state ⇒ 唯一调用点的扫描面随资产迁移。
  calls=$(grep -rn '\.autoCompactOnSettled(' core-chat-state/src/main --include='*.kt' 2>/dev/null \
      | sed 's/^[^:]*:[0-9]*://' | sed 's/^[[:space:]]*//' \
      | grep -cvE '^(\*|/\*|//)')
  evals=$(grep -rn 'shouldEvaluate(' core-chat-state/src/main --include='*.kt' 2>/dev/null \
      | sed 's/^[^:]*:[0-9]*://' | sed 's/^[[:space:]]*//' \
      | grep -cvE '^(\*|/\*|//)')
  scan_declare "$calls"
  if [ "$calls" -eq 1 ] && [ "$evals" -ge 1 ]; then
    guard_ok "$id" "$desc" ".autoCompactOnSettled( = $calls 处（唯一）、shouldEvaluate( = $evals 处"
  else
    guard_violation "$id" "$desc" \
      ".autoCompactOnSettled( 调用 = $calls 处（要求恰好 1）；shouldEvaluate( = $evals 处（要求 ≥1）" \
      "⇒ 自动压缩要么没接上（空转，W4 第 5 例形态），要么被多处调用（重复评估/重复压缩）。" \
      "⇒ 处置：唯一调用点 = ChatViewModel.runOnce 的 collect 内 if (shouldEvaluate(event)) 一行（W95 起在 :core-chat-state）；" \
      "   绝不挂 finally（它无条件清 streaming，会把取消/失败误判成正常结束）。"
  fi
}

# G24：冷启门闩「生产唯一实现 + 接线」静态锚（W119，外审 P1-1 收口；W120 五锚扩面）。
# W118 的 SandboxGateTest 测的是测试内私有纯函数（生产 *.kt 零引用）—— 删掉
# `AppContainer.activeSandboxRootWhenReady` 里的 `awaitSettled()` 后 JVM 用例仍全绿
# （外审变异实测 BUILD SUCCESSFUL）。W119 把「等门闩再一次读值」下沉为
# `ActiveSessionRegistry.readWhenSettled`（生产唯一实现，JVM 判据直接行使），
# 本锚再钉住**接线不被绕过**。W120（外审 M3/M4 + S2-2 实测堵口）扩为**五锚**：
#   ① 沙箱文件页门面走 readWhenSettled；①′ 工具页门面走 readWhenSettled
#     （旧三锚只保护文件页 —— 工具页 `toolRegistryWhenReady` 改回不等闸直接读
#      不报错，冷启读到默认会话的旧缺陷会从工具页复发）；
#   ② 唯一实现体内必须仍有挂起等待，且**排除注释行**（注成 `// awaitSettled()`
#      子串仍在 ⇒ 旧形态假绿；语义删除由 :core-data JVM 用例承担）；
#   ③ AppNavHost 文件页绑 WhenReady 门面；③′ AppNavHost 工具页绑 WhenReady 门面。
# W121（外审 D 报告 P1 + B 报告「读取入口取错范围」同根）：①/①′ 取体修复。
# `toolRegistryWhenReady` / `activeSandboxRootWhenReady` 是**单行表达式体函数**，
# 没有独立的 `^    }` 闭合行 —— 旧 `sed -n '/^    suspend fun fn(/,/^    }/p'`
# 区间会一路吞到后续某个函数的闭合行（实测 ①′ 吞到 agentRunnerFor 尾部，把
# 文件页门面的 readWhenSettled 一并罩进来）⇒ 工具页门面改回直读仍 OK（假绿）。
# 修法：定义行命中即判（剥行尾注释后看 readWhenSettled）；定义行没有时只兼容
# **块体形态**（定义行以 { 结尾），且区间末行必须是本函数自己的 `^    }`
# （防区间跑飞再次吞到后续函数）。
_g24_whenready_walks_gate() {
  local f="$1" fn="$2" defline body
  defline=$(grep -m1 "^    suspend fun $fn(" "$f" 2>/dev/null)
  [ -z "$defline" ] && return 1
  defline=$(printf '%s\n' "$defline" | sed 's|//.*||')
  if printf '%s\n' "$defline" | grep -qE 'readWhenSettled[[:space:]]*[{(]'; then
    return 0
  fi
  if printf '%s\n' "$defline" | grep -qE '[{][[:space:]]*$'; then
    body=$(sed -n "/^    suspend fun $fn(/,/^    }/p" "$f" 2>/dev/null)
    [ -z "$body" ] && return 1
    if [ "$(printf '%s\n' "$body" | tail -n 1)" != "    }" ]; then
      return 1
    fi
    if printf '%s\n' "$body" | sed 's|//.*||' | grep -qE 'readWhenSettled[[:space:]]*[{(]'; then
      return 0
    fi
  fi
  return 1
}

g24() {
  local id="G24" desc="冷启门闩生产唯一实现 + 接线锚（readWhenSettled，五锚）"
  local container registry navhost body2 body2nc missing detail
  container=core-data/src/main/java/com/rickeal/liquidharness/core/data/AppContainer.kt
  registry=core-data/src/main/java/com/rickeal/liquidharness/core/data/ActiveSessionRegistry.kt
  navhost=app-ui/src/main/java/com/rickeal/liquidharness/ui/AppNavHost.kt
  missing=0
  detail=""
  if [ ! -f "$container" ] || [ ! -f "$registry" ] || [ ! -f "$navhost" ]; then
    guard_fault "$id" "$desc" "门闩三文件缺失（$container / $registry / $navhost）" \
      "⇒ 冷启沙箱根门闩无法核验（fail-closed）。"
    return
  fi
  # ① 沙箱根门面必须经生产唯一实现（Kotlin 尾随 lambda：`readWhenSettled { ... }`，
  #   不是 `readWhenSettled(` —— W119 首跑即因正则少这一个形态而误红，记录在此）。
  #   W121 起走 _g24_whenready_walks_gate（单行表达式体 / 块体两形态，见上）。
  if ! _g24_whenready_walks_gate "$container" "activeSandboxRootWhenReady"; then
    missing=1; detail="$detail activeSandboxRootWhenReady 未走 readWhenSettled；"
  fi
  # ①′ 工具页门面必须经生产唯一实现（W120：外审 M3 实测旧三锚不保护工具页；
  #   W121 修单行表达式体取体假绿 —— D 报告 P1 实测改直读仍 OK）。
  if ! _g24_whenready_walks_gate "$container" "toolRegistryWhenReady"; then
    missing=1; detail="$detail toolRegistryWhenReady 未走 readWhenSettled（工具页门闩被绕）；"
  fi
  # ② 唯一实现体内必须仍有挂起等待（删 awaitSettled 是本守卫的靶心）。
  #   起点锚定 `^    suspend fun <R> readWhenSettled(`：不锚定会先命中 KDoc / 调用点。
  body2=$(sed -n '/^    suspend fun <R> readWhenSettled(/,/^    }/p' "$registry" 2>/dev/null)
  local body2_lines
  body2_lines=$(printf '%s\n' "$body2" | grep -c '' 2>/dev/null || echo 0)
  if [ "${body2_lines:-0}" -lt 2 ]; then
    # 取体为空/残片时 grep 可能匹配到别处 ⇒ 假绿；先断言行数（W119 外审席补口）。
    missing=1; detail="$detail readWhenSettled 取体行数 $body2_lines < 2（函数被删/形态漂移）；"
  else
    # W120（S2-2 堵口）：排除注释行后再找 awaitSettled() —— 注成 `// awaitSettled()`
    # 时子串仍在函数体里，旧形态假绿（外审实测 G24 仍 OK）。语义删除（连注释一起删）
    # 由 :core-data 的 3 个 JVM 用例承担（双面分工）。
    # W121（E 报告 P2-2）：再剥**行尾注释** —— `return read() // awaitSettled()`
    # 行首不属注释、子串在行尾注释里，W120 的 grep -vE 只排行首 ⇒ 仍假绿（M2 实测）。
    body2nc=$(printf '%s\n' "$body2" | grep -vE '^[[:space:]]*(//|\*|/\*)' | sed 's|//.*||' || true)
    if ! printf '%s\n' "$body2nc" | grep -q 'awaitSettled()'; then
      missing=1; detail="$detail readWhenSettled 缺非注释 awaitSettled()（门闩被删/被注释）；"
    fi
  fi
  # ③ 文件页接线必须绑 WhenReady 门面（绑裸 activeSandboxRoot 是旧缺陷形态）。
  if ! grep -q 'container::activeSandboxRootWhenReady' "$navhost" 2>/dev/null; then
    missing=1; detail="$detail AppNavHost 未绑定 activeSandboxRootWhenReady；"
  fi
  # ③′ 工具页接线必须绑 WhenReady 门面（W120：外审 M4 实测旧三锚不保护工具页接线）。
  if ! grep -q 'container::toolRegistryWhenReady' "$navhost" 2>/dev/null; then
    missing=1; detail="$detail AppNavHost 未绑定 toolRegistryWhenReady（工具页接线被绕）；"
  fi
  scan_declare 5   # 目标集 = 五个锚点（文件缺失已在上方判 FAULT）
  if [ "$missing" -eq 0 ]; then
    guard_ok "$id" "$desc" "readWhenSettled 唯一实现 + awaitSettled（非注释）+ 双门面 + AppNavHost 双接线 五锚齐"
  else
    guard_violation "$id" "$desc" "$detail" \
      "⇒ 冷启门闩可能被「简化」掉而全链仍绿（W118 外审 P1-1 实证：删生产 awaitSettled 后 JVM 用例 BUILD SUCCESSFUL；" \
      "   W120 外审 M3/M4 实证：工具页两接线点改坏，旧三锚全绿）。" \
      "⇒ 处置：门闩读口只走 ActiveSessionRegistry.readWhenSettled；AppNavHost 绑" \
      "   container::activeSandboxRootWhenReady 与 container::toolRegistryWhenReady。"
  fi
}

# =============================================================================
# 主流程
# =============================================================================
echo "================ arch-guard（29 条） ================"
# W93（第四份外审 D3 最小切口）：抬头**生产点内置脱敏** —— 过去是把 arch-guard
# 原始输出拷进证据前人工 sed（W83/W85/W91/W92 四波同型返工，W92 批B 因此首跑判红）。
# 这里直接输出 `<workspace>` 形态：本机绝对路径不进任何下游制品，人工步骤消失。
echo "root = <workspace>（本机路径已由生成器脱敏；相对路径 = 仓库根）"
# W73（外审 P1-1「取证-终态错配」机制化）：证据头行携带 HEAD 与 UTC 时间戳。
# 复核者据此比对「证据描述的是哪个提交」与「被审提交」：两者不一致 ⇒ 该证据过期、
# 不得当本波终态证据（W70 39733 / W71 终值订正两次同型，此前只靠人的纪律补救）。
# selftest 副本树没有 .git（`--git-dir` 输出不是 ".git"）⇒ 如实标 <non-git-tree>。
AG_GITDIR="$(git -C "$ROOT" rev-parse --git-dir 2>/dev/null || true)"
if [ "$AG_GITDIR" = ".git" ]; then
  AG_HEAD="$(git -C "$ROOT" rev-parse HEAD 2>/dev/null || echo '<unknown>')"
else
  AG_HEAD="<non-git-tree>"
fi
echo "head = $AG_HEAD  at = $(date -u +%Y-%m-%dT%H:%M:%SZ)"
hr
g1; g2; g3; g4; g5; g6; g7; g8; g9
g10; g11; g12; g13; g14; g15; g16; g17; g18; g19
g20; g21; g22; g23; g24
hr
printf 'OK=%s  VACUOUS=%s  VIOLATION=%s  SELF_FAULT=%s\n' \
  "$OK_COUNT" "$VACUOUS_COUNT" "$VIOLATION_COUNT" "$FAULT_COUNT"
if [ "${#VACUOUS_IDS[@]}" -gt 0 ]; then
  printf '空转项（VACUOUS，不判红但必须可见）：%s\n' "${VACUOUS_IDS[*]}"
fi
if [ "${#FAILED_IDS[@]}" -gt 0 ]; then
  printf '违规项：%s\n' "${FAILED_IDS[*]}"
fi
if [ "${#FAULT_IDS[@]}" -gt 0 ]; then
  printf '守卫自身故障项：%s\n' "${FAULT_IDS[*]}"
fi

if [ "$VIOLATION_COUNT" -eq 0 ] && [ "$FAULT_COUNT" -eq 0 ]; then
  echo "[arch-guard] result=PASS ok=$OK_COUNT vacuous=$VACUOUS_COUNT violation=0 fault=0"
  exit 0
fi
echo "[arch-guard] result=FAIL ok=$OK_COUNT vacuous=$VACUOUS_COUNT violation=$VIOLATION_COUNT fault=$FAULT_COUNT"
exit 1
