#!/usr/bin/env bash
# W46（P1-2）：本地提交前 3b-ext 人工闸门 —— CI 两路 + 本地注入四态复刻。
#
# W81（P2-3 selftest 收口）：根因实测量化 —— 本机 ignored 枚举 10081 件（build 产物），
# 逐文件三 grep ⇒ 单次全扫 **1m56s**；W80 的 --selftest 内部有 17 次全扫 ⇒ 57m40s 被杀。
# 改法：① 除 STATE 1 的一次全树回归外，其余复扫用 GATE_SELFTEST_PATHS 把枚举限定到探针
# 目录（秒级），判据口径不变；② 各态失败**累计**，任一失败 ⇒ exit 1（旧版结尾恒 exit 0，
# rc 不能当证据）；③ 探针字面一律拼装（脚本自身是 tracked 文件，写连续字面会自命中）。
# W81 修订：P2-1/P2-2 正则收紧（详见下面 PATH_RE / MNT_RE 处注释）。
#
# 为什么需要：W45 把「被 ignore 未 -f」的扫描路写进了 .github/workflows/secret-scan.yml，
# 但 CI checkout 工作树干净、被 ignore 的仅构建产物（已 case 排除）⇒ 该路在 CI 上恒列 0 文件、
# 对目标场景 vacuous。真正需要它的是**开发者本机**，而复刻脚本一直没入仓，
# g0_untracked_scan_v2.txt 只是「复刻输出文本」。本脚本补上可执行入口。
#
# 三路（与 secret-scan.yml 3b-ext 同口径，八类形态分段拼装避免脚本自命中）：
#   路1 tracked:    git grep -nIF -- .            （git add -f 进 index 的命中）
#   路2 untracked:  git ls-files --others --exclude-standard
#   路3 ignored:    git ls-files --others --ignored --exclude-standard
# 正常态三路全 0 ⇒ rc=0；任一路命中 ⇒ RED rc=1；grep 故障 rc≥2 ⇒ RED。
#
# W47（P0-1 默认入口空过订正）：默认改为**全扫**（含 `_w*/` 与 `local.properties`），
# 因为本仓 W36-01 出口判据的精确场景就是「被 ignore 的 `_w*/` 下 `.jsonl` 含 serial、未 -f」。
# W46 版默认按 CI checkout 语义排除该目录 ⇒ 对该场景 rc=0 空过，等于把 CI 空转换成本地默认空转。
# CI checkout 语义移到显式 `--ci-semantics`（仅复刻干净 checkout 时用）。
#
# W48（P1-2 门禁去噪）：默认全扫在开发者本机被历史 MUST-RED 取证样本 / 历史构建日志
# 恒红（W47 自记 ROUTE3_HITS=141）——「默认恒红 → 习惯性加 --ci-semantics → 又空过」
# 的工作流退化。处方：不再一刀切排除目录，改按**已登记 fixture 文件哈希白名单**跳过
# 历史样本（scripts/fixtures/w46-gate-legacy-hashes.txt，W48 注册基线 140 件）：
#   - 命中敏感形态的文件先查册，sha256 在册 ⇒ 历史样本，跳过不报红；
#   - 不在册（新注入 / 被修改）⇒ 照常 RED；tracked 路1 永远不豁免（真泄漏面）。
# 于是单一默认参数同时满足「不误报历史」与「抓新注入」，--ci-semantics 只剩复刻用途。
#
# W49（P1-3 双键）：W48 册只按内容哈希豁免 ⇒「内容在册但位于全新路径」被静默跳过，
# 是未登记的豁免面。册改 `<sha256>  <relative/path>` 双键，is_legacy_fixture 同时校验
# 内容与文件身份；--selftest 增至六态（新增「同内容新路径 ⇒ RED」）。
#
# 用法：
#   bash scripts/w46-local-secret-gate.sh                 # 全扫当前工作树（本地提交前默认入口）
#   bash scripts/w46-local-secret-gate.sh --local-full     # 同默认（保留显式入口，兼容 W46 注释用法）
#   bash scripts/w46-local-secret-gate.sh --ci-semantics   # 复刻 CI checkout：排除 _w*/ 与 local.properties
#   bash scripts/w46-local-secret-gate.sh --selftest       # 注入/还原多态（历史在场 GREEN / 新探针 RED /
#                                                          #   add-f tracked RED / 移除 GREEN / --ci-semantics GREEN /
#                                                          #   同内容新路径 RED / hostname 整值两态 /
#                                                          #   W80 通用路径正反斜杠两态 /
#                                                          #   W81 P2-1/P2-2 正则收紧两态；任一态失败 ⇒ rc=1）
# 内部开关（仅 selftest 使用，正常入口不设）：`GATE_SELFTEST_PATHS="<dir>…"` 把 untracked /
# ignored 枚举限定到探针目录，避免 17 次全树复扫（W80 57m40s 时限杀的根因）。
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT" || exit 2

S1="1330""9cc8"        # 设备标识（分段拼装）
P1="D:/WB""fil"        # 本机绝对路径形态 1
P2="/d/WB""fil"        # 本机绝对路径形态 2
BS='\'
U1="C:${BS}Users"      # 用户目录形态 1
U2="C:/Us""ers"        # 用户目录形态 2
U3="/Us""ers/"         # 用户目录形态 3
U4="/ho""me/"          # 用户目录形态 4
M1="长度 ""129"        # PAT 长度元信息
# W80（P1）：反斜杠工作区字面（覆盖「盘符 + 单段目录」这种通用正则要求第二段分隔符、
# 因而抓不到的形态）。分段拼装，避免本脚本被自己命中。
W1="D:${BS}WB""fil"
PAT=(-e "$S1" -e "$P1" -e "$P2" -e "$U1" -e "$U2" -e "$U3" -e "$U4" -e "$M1" -e "$W1")

# ── W80（P1 通用形态扩样）：本机路径的**写法**不止一种，上面那批全是**字面**不是**形态**。
# 首判：W80（W79 证据纸路径泄漏复盘；W79 多 -e 根因说法经受控探针证伪）
#   外审实测（旧判据）：`D:<slash>WBfil<slash>foo` RED(P1)、`<slash>d<slash>WBfil<slash>foo` RED(P2)，
#   而 `D:<bs>WBfil<bs>foo`（Windows 原生反斜杠）与 `E:<slash>secretpath<slash>foo`（任意盘符）
#   均 GREEN —— 换盘符 / 换写法就漏。W79 把 CI 首红（run 46816662163）根因写成「git grep 多 -e
#   行为差异」，受控探针实测多 -e 正常命中，该说法不成立；真因即此：拼写不在硬编码集合内。
# 处置：与上面 -F 那批**并列**加一条 PCRE 形态段（不替换历史八类 token），三路同口径。
#   ① 盘符路径：字母+冒号+分隔符+至少一段名+分隔符+一段名。`(?![ntr])` 排除 JSON 转义
#      （`"are:<bs>n<bs>nhello"` 里 `e:` 后的 `<bs>n` 会被 [A-Za-z0-9_-] 误吃成路径段）；
# W81 修订：P2-1/P2-2 正则收紧 ——
#   ① `(?![ntr])` 收紧为 `(?![ntr](?![A-Za-z0-9_.-]))`：旧负向先行集不含 `.`/`_`/`-`，
#      `C:<slash>temp<slash>secret.txt`、`D:<slash>repo<slash>x.txt`、`C:<slash>new<slash>y.txt`
#      这类**真盘符路径**全部空过（P2-1，受控探针实测旧全 MISS / 新 HIT）；
#      JSON 转义形 `are:<bs>n<bs>nhello` 仍不误命中（`n` 后无 `[A-Za-z0-9_.-]` ⇒ 负向先行成立 ⇒ 排除）；
#   ③ `<slash>mnt<slash><盘符字母><slash>` 收紧为 `<slash>mnt<slash>[A-Za-z0-9_-]+<slash>`：
#      `/mnt/<slash>data<slash>` 这类多字符挂载点旧正则漏检（P2-2，实测确认），新正则命中。
#      改后对现役 tracked 树复扫仍 0 命中（git grep -IP 新 GEN_RE 输出为空，无回归）。
#   ② UNC：`<bs><bs>server<bs>share`（要求 share 段名首字符是字母/数字/下划线/连字符，
#      故 `android<bs><bs>.permission...` 这类正则转义串不命中）—— 本轮未动；
#   ④ 用户目录：`<slash>home` 或 `<slash>Users` + 一级用户名 + 分隔符 —— 本轮未动。
# 已知残留（如实登记，W80 原文）：JSON 双反斜杠转义形 `C:<bs><bs>Users<bs><bs>x` 不命中 ①——
#   ①只允许**单个**分隔符；放开成 `[\\/]+` 会让 `https://github.com`（`s:` + `//` + `github.com`）
#   命中，两条要求互斥，故按需求钳死单分隔符。
# 首判：W80
PATH_RE='[A-Za-z]:[\\/](?![ntr](?![A-Za-z0-9_.-]))[A-Za-z0-9_-][A-Za-z0-9_.-]*[\\/][A-Za-z0-9_.-]+'
# W98（外审 P0 报告①②同型根因收口）：JSON / 日志转义形 `C:<bs><bs>Users<bs><bs>x`
#   此前不命中 ① —— ①只允许**单个**分隔符；直接放开成 `[\\/]+` 会让 `https://github.com`
#   （`s:` + `//` + `github.com`）命中，两条要求互斥（W80 原文已登记该互斥）。
# 处置 = **并列**加一条「双分隔符」形态，① 的单分隔符语义一字不动：
#   盘符后**恰好两个**分隔符 ⇒ `https://` 的 `s:` 不是「字母+冒号」盘符，故不误命中；
#   `are:<bs>n<bs>nhello` 的 `n` 后无第二个分隔符 ⇒ 仍不命中（W81 的 JSON 转义守卫不回退）。
#   与 ① 同走 GEN_RE 并列段、同一豁免判据（tracked 路永不豁免）。
# W99 续波 P0（裁 7 误报）：上面的推论「`https://` 的 s: 不是盘符」在**双斜杠 URL**
#   上不成立——`https://host//path` 里 `s:` + `//` + `host` + `//` + `path` 逐段全中，
#   实测假 HIT（方案席坐实）。根因是 `[A-Za-z]:` 允许盘符字母紧贴在**另一个字母**之后
#   （https 的末字母 p）。收紧：盘符字母左侧必须是非字母数字边界 ⇒ scheme 形态被排除，
#   真盘符 `<盘符>:<sep>Users<sep>u`（前有空格 / 行首）两个正控仍命中（11a/11b 不动）。
#   注：正控样本在本文件里以分段拼装构造，避免本行自身命中 3b-ext 形态判据。
DBLSEP_RE='(?<![A-Za-z0-9])[A-Za-z]:[\\/][\\/](?![ntr](?![A-Za-z0-9_.-]))[A-Za-z0-9_-][A-Za-z0-9_.-]*[\\/][\\/][A-Za-z0-9_.-]+'
UNC_RE='\\\\[A-Za-z0-9_-][A-Za-z0-9_.-]*\\[A-Za-z0-9_-]'
MNT_RE='/mnt/[A-Za-z0-9_-]+/'
USR_RE='/(?:home|Users)/[A-Za-z0-9_.-]+/'
# W221（外审 P3-A）：POSIX 盘符挂载形 —— Git Bash 把 Windows 盘符显示为「单字母盘符 +
#   目录段」形态；既有五段（盘符单/双分隔符、UNC、/mnt、/home|Users）都不覆盖。W220
#   受控回改脱敏的 E: 盘工作区 / 环境目录即此形（当时只脱敏未扩门禁，同型可再犯）。
#   设计（W221 三方案对比探针定谳）：值位置 [=:] + 可选引号 + 单字母盘符 + 目录段
#   ≥2 字符 + 先行 [/[:space:]]|$；左上下文并集另含边界 lookbehind。
#   W222（外审 P3-1 订正）：先行扩 `["']([^"']|$)` —— 引号**闭合**形（path= 引号包
#   单字母盘符路径后止于右引号）此前漏检（W221 本行注释曾称「引号形正控全 HIT」，实为
#   引号后随内容形才 HIT，此处勘误）；闭合判定 = 引号后非引号或行尾，故脚本自身
#   P2 拼装行（"" 双引号续接）仍 MISS 不误伤。值位置 / 行尾 / 引号闭合形 / 散文形
#   四类正控全 HIT，A/B/C 列举、i/j/k、相对路径片段、URL 单字母段、P2 拼装行全 MISS。
#   W221 首笔前探针实测：tracked 树 0 命中；正控 4/4 HIT；负控 6/6 MISS。
#   已知残留（W221 审查席观察，同族盲区）：正斜杠 UNC 形与 URL 双斜杠同形，入正则
#   必误伤 https://host/path 类内容，故不收；登记为边界（四份外审均未提及）。
POSIX_RE="(?:[=:]\\s*[\"']?|(?<![A-Za-z0-9_]))/[A-Za-z]/[A-Za-z0-9_.-]{2,}(?=[/[:space:]]|$|[\"']([^\"']|$))"
GEN_RE="(?:${PATH_RE})|(?:${DBLSEP_RE})|(?:${UNC_RE})|(?:${MNT_RE})|(?:${USR_RE})|(?:${POSIX_RE})"
# 形态段编译自检：PCRE 组编译失败(rc≥2)必须**故障红**，绝不能让三路静默空过。
# 覆盖面（如实写，不夸大）：本检查只挡「模式编不过」。
#   - 若某个子模式被改成空值，GEN_RE 会退化成 `(?:)|(?:)|…` ⇒ **全命中** ⇒ 默认全扫立刻大面积
#     报红（响亮、不会静默空过）；
#   - 若被改成「能编译但永不匹配」，本检查挡不住 ⇒ 由 `--selftest` 第八态兜底
#     （两条注入探针会打 `SELF_FAULT ... probe not seen`）。
# 判读沿用 0=命中 / 1=无命中 / ≥2=故障 的既有风格，此处只取「故障」一支。
printf '' | grep -qP "$GEN_RE"; GEN_COMPILE_RC=$?
if [ "$GEN_COMPILE_RC" -ge 2 ]; then
  echo "SELF_FAULT gen-form regex compile rc=$GEN_COMPILE_RC"
  exit 2
fi
# W49：hostname 属性形态；W50（P2-2）改整值占位符白名单（与 secret-scan.yml 3b-ext 同口径）。
# 只有两个登记占位符豁免；闭合标签后拼正文 / 空值等形态一律命中。分段拼装避免脚本自命中。
H1='host'"name=\""
HV1='ho'"st"
HV2='redacted-'"value"
HOST_RE="${H1}"'(?!<(?:'"${HV1}"'|'"${HV2}"')>")'
LEGACY_HASHES="$ROOT/scripts/fixtures/w46-gate-legacy-hashes.txt"

# W48 P1-2：历史 fixture 哈希白名单。在册 ⇒ 已登记的历史样本（跳过）；不在册 ⇒ 新命中（报红）。
# W49 P1-3：册改**双键** `<sha256>  <relative/path>`，必须「内容哈希 AND 相对路径」同时命中
#   同一行才豁免。W48 单键只校验内容 ⇒ 把在册样本复制到**全新路径**会被静默跳过（未登记的
#   豁免面，外部审查以临时 git 仓库六态实证）。tracked 路1 仍不豁免。
is_legacy_fixture() {
  local rel="$1" h
  [ -f "$LEGACY_HASHES" ] || return 1
  h=$(sha256sum "$rel" 2>/dev/null | awk '{print $1}')
  [ -n "$h" ] || return 1
  grep -qxF "$h  $rel" "$LEGACY_HASHES"
}

# W80：单文件形态命中判定（0=命中 / 1=无命中 / ≥2=故障）。
# rc≥2（读失败 / PCRE 编译失败）必须**计入命中**并打 `RED` 前缀行（fail-closed），
# 不能像 `grep -q ... || ...` 那样把故障当成「无命中」静默吞掉。
gen_hit() {
  local f="$1" rc
  # W80：空名 / 非普通文件（空行、目录、FIFO）会让 `grep -- ""` 退回读 stdin 而永久挂起；
  # 先用 -f 挡掉，且显式 `</dev/null` 保证任何情况下都不可能阻塞在标准输入上。
  [ -n "$f" ] && [ -f "$f" ] || return 1
  grep -qIP "$GEN_RE" -- "$f" </dev/null 2>/dev/null; rc=$?
  if [ "$rc" -ge 2 ]; then
    echo "RED gen-form scan fault (grep rc=$rc): $f"
    return 0
  fi
  return "$rc"
}

scan_tracked() {
  git grep -nIF "${PAT[@]}" -- . 2>/dev/null
  git grep -nIP "$HOST_RE" -- . 2>/dev/null
  # W80 形态段（tracked 路永不豁免）：显式判 rc —— 0=命中(红) 1=无命中(绿) ≥2=故障(红，不吞)。
  local out rc
  out=$(git grep -nIP "$GEN_RE" -- . 2>/dev/null); rc=$?
  if [ -n "$out" ]; then printf '%s\n' "$out"; fi
  if [ "$rc" -ge 2 ]; then echo "RED gen-form scan fault (git grep rc=$rc)"; fi
  return 0
}
# W81（P2-3 根因，实测值）：本机 ignored 枚举 **10081 件**（其中 build/.gradle/.kotlin 约 9615 件，
# 循环内已 skip ⇒ 实际逐文件 grep ≈ 466 件；单次全扫实测 **1m56s**）。W80 的 `--selftest` 内部
# 有 17 次全扫（STATE 1 只 6 次 + 子调用 6 次）⇒ 57m40s 被杀。修法只加「枚举范围」开关、不改判据：
#   GATE_SELFTEST_PATHS="<dir>…"  仅 selftest 内部用：把 untracked/ignored 枚举限定到探针目录
#                                 （秒级）；默认入口不设 ⇒ 仍是全树。
enum_untracked() {
  # shellcheck disable=SC2086 — 有意词分割（多目录），仅 selftest 内部设置该变量
  if [ -n "${GATE_SELFTEST_PATHS:-}" ]; then
    git ls-files --others --exclude-standard -- $GATE_SELFTEST_PATHS 2>/dev/null
  else
    git ls-files --others --exclude-standard 2>/dev/null
  fi
}
enum_ignored() {
  # shellcheck disable=SC2086 — 同上
  if [ -n "${GATE_SELFTEST_PATHS:-}" ]; then
    git ls-files --others --ignored --exclude-standard -- $GATE_SELFTEST_PATHS 2>/dev/null
  else
    git ls-files --others --ignored --exclude-standard 2>/dev/null
  fi
}

scan_untracked() {
  local hits=0 f
  while IFS= read -r f; do
    # W80：空名 / 非普通文件一律跳过（`grep -- ""` 会读 stdin 挂死）。
    [ -n "$f" ] && [ -f "$f" ] || continue
    { grep -qIF "${PAT[@]}" -- "$f" </dev/null 2>/dev/null || grep -qIP "$HOST_RE" -- "$f" </dev/null 2>/dev/null || gen_hit "$f"; } || continue
    if is_legacy_fixture "$f"; then continue; fi
    echo "RED untracked: $f"; hits=$((hits+1))
  done < <(enum_untracked)
  echo "ROUTE2_HITS=$hits"
}
scan_ignored() {
  local hits=0 f
  # W47：默认全扫。**仅**显式 --ci-semantics（复刻干净 CI checkout）时排除本地取证目录。
  local ci_semantics=0
  [ "${1:-}" = "--ci-semantics" ] && ci_semantics=1
  while IFS= read -r f; do
    case "$f" in .gradle/*|.kotlin/*|build/*|*/build/*) continue ;; esac
    case "$f" in *.bin|*.lock|*.apk|*.dex|*.class|*.so|*.png|*.jpg|*.jpeg) continue ;; esac
    # CI checkout 工作树干净、不含本地 `_w*/` 取证目录；只有显式复刻该语义时才排除。
    # 本地提交前默认入口必须覆盖 `_w*/` —— W36-01 精确场景即在此，排除它等于判据空过。
    if [ "$ci_semantics" -eq 1 ]; then
      case "$f" in _w[0-9]*/|_w[0-9]*|local.properties) continue ;; esac
    fi
    [ -n "$f" ] && [ -f "$f" ] || continue
    { grep -qIF "${PAT[@]}" -- "$f" </dev/null 2>/dev/null || grep -qIP "$HOST_RE" -- "$f" </dev/null 2>/dev/null || gen_hit "$f"; } || continue
    # W48 P1-2：历史 fixture 哈希在册 ⇒ 跳过（默认态不再被历史样本恒红）。
    # W80：新形态段与旧八类**走同一豁免判据**（否则历史 MUST-RED 样本会让默认全扫恒红）；
    #   tracked 路仍不豁免（上面 scan_tracked 无 is_legacy_fixture 调用）。
    if is_legacy_fixture "$f"; then continue; fi
    echo "RED ignored: $f"; hits=$((hits+1))
  done < <(enum_ignored)
  echo "ROUTE3_HITS=$hits"
}

selftest() {
  # W81（P2-3）：① 各态失败累计 → 任一失败 return 1 → --selftest 透传 exit 1（W80 版结尾恒 exit 0，
  #   rc 不能当证据）；② 除 STATE 1 的一次全树回归外，其余复扫用 GATE_SELFTEST_PATHS 限定到探针
  #   目录（秒级）—— 本机单次全扫实测 1m56s，W80 的 17 次全扫即 57m40s 被杀的根因；
  # ③ 探针字面一律拼装，脚本自身是 tracked 文件，写连续形态字面会自命中（W81 实摔一次，已改）。
  local st_fail=0
  local probe="_w48/forceadd_probe.jsonl"
  mkdir -p _w48 _w49 _w50 _w80 _w81
  # W82（P2-2）：W81 用 `trap ... RETURN` 清理探针 —— RETURN 只在函数**正常返回**时触发，
  #   `timeout` / Ctrl-C / `kill` 发的是 TERM/INT，不会走 RETURN（外审实测：在 STATE 2b 的
  #   `git add -f` 后杀进程，探针仍留在 index ⇒ `git status` 不干净）。改为 EXIT（覆盖正常返回
  #   与显式 exit）+ INT/TERM（信号路径先清再 exit；EXIT trap 幂等，会再清一次，无害）。
  #   探针清单与各态内即时 rm 形成双保险。
  cleanup_probe_state() {
    rm -f _w48/forceadd_probe.jsonl _w49/brand_new_path.jsonl _w49/selftest_src.jsonl \
          _w49/selftest_book.txt _w50/hn_bypass_probe.txt _w50/hn_empty_probe.txt \
          _w80/win_fwd_probe.txt _w80/win_bs_probe.txt \
          _w81/p2_1_drive_probe.txt _w81/p2_1_drive_probe2.txt _w81/p2_1_json_guard.txt \
          _w81/p2_2_mnt_probe.txt _w81/p2_4_posix_probe.txt _w81/p2_4_posix_guard.txt 2>/dev/null
    git rm --cached -f _w48/forceadd_probe.jsonl >/dev/null 2>&1
    return 0
  }
  trap cleanup_probe_state EXIT
  trap 'cleanup_probe_state; exit 143' TERM
  trap 'cleanup_probe_state; exit 130' INT

  echo "=== STATE 1: 全树 + 历史 fixture 在场（W48 哈希白名单后应三路全 0，GREEN rc=0）==="
  local st_t st_u st_i
  st_t=$(scan_tracked); st_u=$(scan_untracked); st_i=$(scan_ignored)
  printf '%s\n' "$st_t" | head -3
  echo "ROUTE1_HITS=$(printf '%s\n' "$st_t" | grep -c . || true)"
  # W82（A-6 附带）：W81 只打 ROUTE1/3，ROUTE2 被捕获但未打印 ⇒ 证据不完整。补打（tail -1 = 计数行）。
  printf '%s\n' "$st_u" | tail -1
  printf '%s\n' "$st_i" | tail -1
  if printf '%s\n' "$st_u" | grep -q '^RED'; then echo "SELF_FAULT STATE1u: untracked RED line (expect none)"; st_fail=$((st_fail+1)); fi
  if printf '%s\n' "$st_i" | grep -q '^RED'; then echo "SELF_FAULT STATE1i: ignored RED line (expect none)"; st_fail=$((st_fail+1)); fi

  echo "=== STATE 2a: 被 ignore 的新 .jsonl 含 serial 未 -f（第三路应 RED）==="
  printf 'serial=%s path=%s\n' "$S1" "$P1" > "$probe"
  git check-ignore "$probe" >/dev/null 2>&1 && echo "check-ignore: $probe (ignored ✓)"
  st_i=$(GATE_SELFTEST_PATHS="_w48" scan_ignored)
  if printf '%s\n' "$st_i" | grep -q "$probe"; then echo "RED ignored hit: $probe"; else echo "SELF_FAULT STATE2a: route3 did not see probe"; st_fail=$((st_fail+1)); fi

  echo "=== STATE 2b: 同上 + git add -f（第一路 tracked git grep 应 RED）==="
  git add -f "$probe" 2>/dev/null
  # 只打文件名列，不打命中行内容 —— 命中行含真实字面量，禁止进证据（W47 g3 前车）。
  if git grep -qIF "${PAT[@]}" -- "$probe" 2>/dev/null; then
    echo "RED tracked hit (git grep rc=0): $probe"
  else
    echo "SELF_FAULT STATE2b: route1 did not see staged probe"; st_fail=$((st_fail+1))
  fi

  echo "=== STATE 3: 移除探针回 GREEN（历史 fixture 仍在场）==="
  git rm --cached -f "$probe" >/dev/null 2>&1
  rm -f "$probe"
  local t1 t3 pe pi
  t1=$(scan_tracked | grep -c . || true)
  t3=$(grep -lIF "${PAT[@]}" -- "$probe" 2>/dev/null | wc -l | tr -d ' ')
  if [ -e "$probe" ]; then pe=yes; else pe=no; fi
  if git ls-files --error-unmatch "$probe" >/dev/null 2>&1; then pi=yes; else pi=no; fi
  echo "ROUTE1_HITS=$t1 ; probe file exists=$pe ; in-index=$pi"
  echo "probe literal hits after removal=$t3 (expect 0)"
  if [ "$pe" = yes ] || [ "$pi" = yes ]; then echo "SELF_FAULT STATE3: probe not removed"; st_fail=$((st_fail+1)); fi
  st_i=$(GATE_SELFTEST_PATHS="_w48" scan_ignored)
  printf '%s\n' "$st_i" | tail -1

  echo "=== STATE 4: --ci-semantics（复刻 CI checkout，应 GREEN rc=0）==="
  # ci 语义排除 _w*/ 与 local.properties；限定 scripts/ 验证「无探针树回绿」。
  st_i=$(GATE_SELFTEST_PATHS="scripts" scan_ignored --ci-semantics)
  printf '%s\n' "$st_i" | tail -1
  if printf '%s\n' "$st_i" | grep -q '^RED'; then echo "SELF_FAULT STATE4: ci-semantics RED (expect none)"; st_fail=$((st_fail+1)); fi

  # W49 P1-3 第六态：内容哈希在册、路径不在册 ⇒ 双键必须判 RED（W48 单键实态为 GREEN）。
  # W82（A-6）：原实现依赖本机 `_w12_archguard.log` 作样本 ⇒ 干净克隆走 SKIP，该态在外部
  #   审查环境里根本没被行使。改为**自生成**样本 + 自建临时册（不污染真实册、不写本机历史文件名），
  #   使本态在本机与干净克隆同一路径执行；历史样本在场时的额外覆盖由 STATE 1 全树回归承担。
  local dup="_w49/brand_new_path.jsonl" src2="_w49/selftest_src.jsonl" book2="_w49/selftest_book.txt"
  printf 'serial=%s path=%s\n' "$S1" "$P1" > "$src2"
  printf '%s  %s\n' "$(sha256sum "$src2" | awk '{print $1}')" "$src2" > "$book2"
  cp "$src2" "$dup"
  git check-ignore "$dup" >/dev/null 2>&1 && echo "check-ignore: $dup (ignored ✓)"
  echo "same-content src=$src2 ; dup in book(pair)=$(grep -cxF "$(sha256sum "$dup" | awk '{print $1}')  $dup" "$book2" || true)"
  st_i=$(LEGACY_HASHES="$PWD/$book2" GATE_SELFTEST_PATHS="_w49" scan_ignored)
  if printf '%s\n' "$st_i" | grep -q "$dup"; then
    echo "RED same-content new path hit: $dup (double-key OK)"
  else
    echo "SELF_FAULT STATE5: new path was exempted (double-key broken)"; st_fail=$((st_fail+1))
  fi
  rm -f "$dup"
  st_i=$(LEGACY_HASHES="$PWD/$book2" GATE_SELFTEST_PATHS="_w49" scan_ignored)
  if printf '%s\n' "$st_i" | grep -q "$dup"; then
    echo "SELF_FAULT STATE5b: dup still reported after removal"; st_fail=$((st_fail+1))
  else
    echo "dup removed: GREEN"
  fi
  rm -f "$src2" "$book2"

  # W50（P2-2）第七态：hostname 整值白名单两条注入必红。
  local hp1="_w50/hn_bypass_probe.txt" hp2="_w50/hn_empty_probe.txt" gate_out gate_rc
  printf '%s\n' "${H1}</host> anything" > "$hp1"
  printf '%s\n' "${H1}\"" > "$hp2"
  if grep -qIP "$HOST_RE" -- "$hp1"; then echo "RED hostname bypass (grep rc=0): $hp1"; else echo "SELF_FAULT STATE7a: bypass probe not seen"; st_fail=$((st_fail+1)); fi
  if grep -qIP "$HOST_RE" -- "$hp2"; then echo "RED hostname empty value (grep rc=0): $hp2"; else echo "SELF_FAULT STATE7b: empty probe not seen"; st_fail=$((st_fail+1)); fi
  gate_out=$(GATE_SELFTEST_INTERNAL=1 GATE_SELFTEST_PATHS="_w50" bash "$0" 2>&1); gate_rc=$?
  echo "gate(scope=_w50) with hostname probes rc=$gate_rc (expect 1); RED lines=$(printf '%s\n' "$gate_out" | grep -c '^RED' || true)"
  if [ "$gate_rc" -ne 1 ]; then echo "SELF_FAULT STATE7c: expected rc=1, got $gate_rc"; st_fail=$((st_fail+1)); fi
  rm -f "$hp1" "$hp2"
  gate_out=$(GATE_SELFTEST_INTERNAL=1 GATE_SELFTEST_PATHS="_w50" bash "$0" 2>&1); gate_rc=$?
  echo "gate(scope=_w50) after removal rc=$gate_rc (expect 0)"
  if [ "$gate_rc" -ne 0 ]; then echo "SELF_FAULT STATE7d: expected rc=0, got $gate_rc"; st_fail=$((st_fail+1)); fi

  # W80（P1）第八态：通用形态段两态 —— 换盘符+正斜杠、Windows 原生反斜杠各注入一件。
  local gp1="_w80/win_fwd_probe.txt" gp2="_w80/win_bs_probe.txt"
  printf 'E:%sprobe%sfoo\n' "/" "/" > "$gp1"
  printf 'D:%sprobe%sfoo\n' "$BS" "$BS" > "$gp2"
  if grep -qIP "$GEN_RE" -- "$gp1"; then echo "RED gen-form drive+fwd-slash (grep rc=0): $gp1"; else echo "SELF_FAULT STATE8a: fwd-slash probe not seen"; st_fail=$((st_fail+1)); fi
  if grep -qIP "$GEN_RE" -- "$gp2"; then echo "RED gen-form drive+back-slash (grep rc=0): $gp2"; else echo "SELF_FAULT STATE8b: back-slash probe not seen"; st_fail=$((st_fail+1)); fi
  gate_out=$(GATE_SELFTEST_INTERNAL=1 GATE_SELFTEST_PATHS="_w80" bash "$0" 2>&1); gate_rc=$?
  echo "gate(scope=_w80) with gen-form probes rc=$gate_rc (expect 1); RED lines=$(printf '%s\n' "$gate_out" | grep -c '^RED' || true)"
  if [ "$gate_rc" -ne 1 ]; then echo "SELF_FAULT STATE8c: expected rc=1, got $gate_rc"; st_fail=$((st_fail+1)); fi
  rm -f "$gp1" "$gp2"
  gate_out=$(GATE_SELFTEST_INTERNAL=1 GATE_SELFTEST_PATHS="_w80" bash "$0" 2>&1); gate_rc=$?
  echo "gate(scope=_w80) after removal rc=$gate_rc (expect 0)"
  if [ "$gate_rc" -ne 0 ]; then echo "SELF_FAULT STATE8d: expected rc=0, got $gate_rc"; st_fail=$((st_fail+1)); fi

  # W81 第九态：P2-1/P2-2 正则收紧验证。
  #   9a/9b：真盘符路径、段首分别为 t / r（旧 `(?![ntr])` 一刀切空过）⇒ 新正则必 HIT；
  #   9c：JSON 转义形回归守卫 ⇒ 必须不命中；
  #   9d：多字符挂载点 ⇒ 旧单字母正则漏检、新正则必 HIT。
  local np1="_w81/p2_1_drive_probe.txt" np2="_w81/p2_1_drive_probe2.txt" np3="_w81/p2_1_json_guard.txt" np4="_w81/p2_2_mnt_probe.txt"
  printf 'C:%stemp%ssecret.txt\n' "/" "/" > "$np1"
  printf 'D:%srepo%sx.txt\n' "/" "/" > "$np2"
  printf 'are:%sn%snhello\n' "$BS" "$BS" > "$np3"
  printf 'leak at %smnt%sdata%s path\n' "/" "/" "/" > "$np4"
  if grep -qIP "$GEN_RE" -- "$np1"; then echo "RED p2-1 drive-path probe-1 (grep rc=0): $np1"; else echo "SELF_FAULT STATE9a: P2-1 drive-path probe not seen"; st_fail=$((st_fail+1)); fi
  if grep -qIP "$GEN_RE" -- "$np2"; then echo "RED p2-1 drive-path probe-2 (grep rc=0): $np2"; else echo "SELF_FAULT STATE9b: P2-1 drive-path probe not seen"; st_fail=$((st_fail+1)); fi
  if grep -qIP "$GEN_RE" -- "$np3" 2>/dev/null; then
    echo "SELF_FAULT STATE9c: JSON-escape guard regressed (must NOT hit)"; st_fail=$((st_fail+1))
  else
    echo "p2-1 JSON-escape guard OK: $np3 not hit"
  fi
  if grep -qIP "$GEN_RE" -- "$np4"; then echo "RED p2-2 mount-multichar probe (grep rc=0): $np4"; else echo "SELF_FAULT STATE9d: P2-2 mount probe not seen"; st_fail=$((st_fail+1)); fi
  gate_out=$(GATE_SELFTEST_INTERNAL=1 GATE_SELFTEST_PATHS="_w81" bash "$0" 2>&1); gate_rc=$?
  local red_n; red_n=$(printf '%s\n' "$gate_out" | grep -c '^RED' || true)
  echo "gate(scope=_w81) with p2 probes rc=$gate_rc (expect 1); RED lines=$red_n (expect 3)"
  if [ "$gate_rc" -ne 1 ]; then echo "SELF_FAULT STATE9e: expected rc=1, got $gate_rc"; st_fail=$((st_fail+1)); fi
  if [ "$red_n" -ne 3 ]; then echo "SELF_FAULT STATE9f: expected 3 RED lines, got $red_n"; st_fail=$((st_fail+1)); fi
  rm -f "$np1" "$np2" "$np3" "$np4"
  gate_out=$(GATE_SELFTEST_INTERNAL=1 GATE_SELFTEST_PATHS="_w81" bash "$0" 2>&1); gate_rc=$?
  echo "gate(scope=_w81) after removal rc=$gate_rc (expect 0)"
  if [ "$gate_rc" -ne 0 ]; then echo "SELF_FAULT STATE9g: expected rc=0, got $gate_rc"; st_fail=$((st_fail+1)); fi

  # W98 第十一态：双分隔符 JSON / 日志转义形（外审 P0 报告①②同型根因）。
  #   11a 盘符后两个反斜杠 ⇒ 新 DBLSEP 段必 HIT（旧 GEN_RE 空过 = 本轮要断的根）；
  #   11b 负向 `are:<bs>n<bs>nhello` 仍不得命中（W81 的 JSON 转义守卫不回退）；
  #   11c 负向 `https://host//path` 必 MISS（W99 续波 P0：旧探针 `https://github.com/a/b`
  #       是单斜杠、覆盖不到双斜杠 URL 这条假 HIT 路径；改双斜杠后 DBLSEP 左边界才真被自证）。
  local dp1="_w81/p2_3_dblsep_probe.txt" dp2="_w81/p2_3_json_guard.txt" dp3="_w81/p2_3_https_guard.txt"
  printf 'x C:%s%sUsers%s%s16896%s%sAppData y\n' "$BS" "$BS" "$BS" "$BS" "$BS" "$BS" > "$dp1"
  # W98 修（外审 P0-1 根因）：旧版 `printf 'are:%sn%nhello\n'` 的 `%n` 是非法说明符 ⇒
  #   落盘仅 6 字节 `are:` ⇒ 11b 的「必须不命中」恒 PASS = **负向哨兵打空气**。
  #   现改为真正写出 JSON 转义形 `are:<bs><bs>n<bs><bs>nhello`（两个 `%s` × 2），
  #   并加字节数前置断言（< 15 ⇒ SELF_FAULT），否则负向哨兵不得视为已行使。
  #   ⚠️ 语义：11b 防的是「盘符后双分隔符」这一**形态**不被 `PATH_RE` 的单分隔符段误吃；
  #   `are:` 不是盘符（无字母+冒号），故该样本本就应 MISS —— 它的价值是**回归哨兵**
  #   （若有人把 DBLSEP 放开成 `[\\/]+`，`s:`/`n:` 之类会被误吃，11b/11c 即响）。
  printf 'are:%s%sn%s%shello\n' "$BS" "$BS" "$BS" "$BS" > "$dp2"
  printf 'see https://host//path\n' > "$dp3"
  local dp2_bytes; dp2_bytes=$(wc -c < "$dp2" 2>/dev/null || echo 0)
  if [ "${dp2_bytes:-0}" -lt 15 ]; then
    echo "SELF_FAULT STATE11b-probe-short: json-escape probe only ${dp2_bytes:-0} bytes (expect >= 15)"
    st_fail=$((st_fail+1))
  fi
  # 正控：同一 `dp2` 在 DBLSEP 放开成 `[\\/]+` 时必须 HIT（证明哨兵真能响，不是恒绿）。
  local loose_re; loose_re='[A-Za-z]:[\\/]+[A-Za-z0-9_-][A-Za-z0-9_.-]*[\\/]+[A-Za-z0-9_.-]+'
  if grep -qIP "$loose_re" -- "$dp2" 2>/dev/null; then :; else
    echo "SELF_FAULT STATE11b-loose-control: loose-form control probe not seen (sentinel is vacuous)"
    st_fail=$((st_fail+1))
  fi
  if grep -qIP "$GEN_RE" -- "$dp1"; then echo "RED p2-3 dbl-sep escape probe (grep rc=0): $dp1"; else echo "SELF_FAULT STATE11a: dbl-sep probe not seen"; st_fail=$((st_fail+1)); fi
  if grep -qIP "$GEN_RE" -- "$dp2" 2>/dev/null; then
    echo "SELF_FAULT STATE11b: JSON-escape guard regressed (must NOT hit)"; st_fail=$((st_fail+1))
  fi
  if grep -qIP "$GEN_RE" -- "$dp3" 2>/dev/null; then
    echo "SELF_FAULT STATE11c: https guard regressed (must NOT hit)"; st_fail=$((st_fail+1))
  fi
  gate_out=$(GATE_SELFTEST_INTERNAL=1 GATE_SELFTEST_PATHS="_w81" bash "$0" 2>&1); gate_rc=$?
  local red11; red11=$(printf '%s\n' "$gate_out" | grep -c '^RED' || true)
  echo "gate(scope=_w81) with p2-3 probe rc=$gate_rc (expect 1); RED lines=$red11 (expect 1)"
  if [ "$gate_rc" -ne 1 ]; then echo "SELF_FAULT STATE11d: expected rc=1, got $gate_rc"; st_fail=$((st_fail+1)); fi
  if [ "$red11" -ne 1 ]; then echo "SELF_FAULT STATE11e: expected 1 RED line, got $red11"; st_fail=$((st_fail+1)); fi
  rm -f "$dp1" "$dp2" "$dp3"
  gate_out=$(GATE_SELFTEST_INTERNAL=1 GATE_SELFTEST_PATHS="_w81" bash "$0" 2>&1); gate_rc=$?
  echo "gate(scope=_w81) after p2-3 removal rc=$gate_rc (expect 0)"
  if [ "$gate_rc" -ne 0 ]; then echo "SELF_FAULT STATE11f: expected rc=0, got $gate_rc"; st_fail=$((st_fail+1)); fi

  # W91 第十态：端点标识（型号名 / 厂商名）形态判据自证。
  # 判据单源在 scripts/check_endpoint_names.py（CI 同名 step 同脚本）；此处只验
  # 「脚本自身的 selftest 绿」—— 注入必红 / 在册豁免 / 移除回绿三态由脚本内自证，
  # 不把型号字面写进本门禁（本脚本亦是 tracked 文件，写连续字面会自命中）。
  local en_out en_rc
  en_out=$(python3 "$ROOT/scripts/check_endpoint_names.py" --selftest 2>&1); en_rc=$?
  printf '%s\n' "$en_out" | tail -2
  if [ "$en_rc" -ne 0 ]; then echo "SELF_FAULT STATE10: endpoint-name selftest RED (rc=$en_rc)"; st_fail=$((st_fail+1)); fi

  # W221 第十二态（外审 P3-A）：POSIX 盘符挂载形 —— 正控必 HIT、负控必 MISS、门禁子调用必红/移除回绿。
  #   正控 = 值位置 + 散文形 + 引号闭合形三类（W220 受控回改脱敏的同型，探针字面拼装避免自命中）；
  #   负控 = URL 路径单字母段形态 + P2 拼装（"" 续接）形（必须不命中，防误伤；W222 补引号两组）。
  local pp1="_w81/p2_4_posix_probe.txt" pp2="_w81/p2_4_posix_guard.txt"
  local pp3="_w81/p2_4_posix_quote_probe.txt" pp4="_w81/p2_4_posix_quote_guard.txt"
  printf 'apk %s %se%s_newrepo_work%sfoo\nsee %se%s_newrepo_work%sbar\n' "=" "/" "/" "/" "/" "/" "/" > "$pp1"
  printf 'api %sv1%schat%scompletions\n' "/" "/" "/" > "$pp2"
  printf 'path=%s%se%s_newrepo_work%s\n' '"' "/" "/" '"' > "$pp3"
  printf 'P2=%s/d/WB%s%sfil%s\n' '"' '"' '"' '"' > "$pp4"
  if grep -qIP "$GEN_RE" -- "$pp1"; then echo "RED p2-4 posix drive-mount probe (grep rc=0): $pp1"; else echo "SELF_FAULT STATE12a: posix probe not seen"; st_fail=$((st_fail+1)); fi
  if grep -qIP "$GEN_RE" -- "$pp2" 2>/dev/null; then
    echo "SELF_FAULT STATE12b: URL single-letter guard regressed (must NOT hit)"; st_fail=$((st_fail+1))
  fi
  if grep -qIP "$GEN_RE" -- "$pp3"; then echo "RED p2-4 posix quoted probe (grep rc=0): $pp3"; else echo "SELF_FAULT STATE12f: quoted probe not seen"; st_fail=$((st_fail+1)); fi
  if grep -qIP "$GEN_RE" -- "$pp4" 2>/dev/null; then
    echo "SELF_FAULT STATE12g: P2 spliced-guard regressed (must NOT hit)"; st_fail=$((st_fail+1))
  fi
  gate_out=$(GATE_SELFTEST_INTERNAL=1 GATE_SELFTEST_PATHS="_w81" bash "$0" 2>&1); gate_rc=$?
  local red12; red12=$(printf '%s\n' "$gate_out" | grep -c '^RED' || true)
  echo "gate(scope=_w81) with p2-4 probes rc=$gate_rc (expect 1); RED lines=$red12 (expect 2)"
  if [ "$gate_rc" -ne 1 ]; then echo "SELF_FAULT STATE12c: expected rc=1, got $gate_rc"; st_fail=$((st_fail+1)); fi
  if [ "$red12" -ne 2 ]; then echo "SELF_FAULT STATE12d: expected 2 RED lines, got $red12"; st_fail=$((st_fail+1)); fi
  rm -f "$pp1" "$pp2" "$pp3" "$pp4"
  gate_out=$(GATE_SELFTEST_INTERNAL=1 GATE_SELFTEST_PATHS="_w81" bash "$0" 2>&1); gate_rc=$?
  echo "gate(scope=_w81) after p2-4 removal rc=$gate_rc (expect 0)"
  if [ "$gate_rc" -ne 0 ]; then echo "SELF_FAULT STATE12e: expected rc=0, got $gate_rc"; st_fail=$((st_fail+1)); fi

  echo "=== selftest end（探针已还原，工作树与 index 干净）==="
  echo "SELFTEST_FAILS=$st_fail"
  if [ "$st_fail" -gt 0 ]; then
    echo "SELFTEST RESULT: RED ($st_fail state failure(s))"
    return 1
  fi
  echo "SELFTEST RESULT: GREEN (all states passed)"
  return 0
}

if [ "${1:-}" = "--selftest" ]; then
  selftest
  st_rc=$?
  # W81（P2-3）：旧版结尾恒 exit 0 —— 任何失败都返回成功 ⇒ rc 不能当证据。改为如实透传。
  echo "selftest exit code: $st_rc"
  exit "$st_rc"
fi

# W82（A-2）：`GATE_SELFTEST_PATHS` 是 selftest 内部开关（W81 引入，用于把 untracked/ignored
# 枚举限定到探针目录）。但 W81 版只判「变量非空」，**正常入口**也不清理 ⇒ 只要环境里有残留
# （shell profile / CI wrapper / 误 export），门禁就只扫一个子目录并返回绿，且输出无任何提示。
# 外审实测：树内放一件含真路径形态的探针，默认入口 rc=1，`GATE_SELFTEST_PATHS=docs` 时 rc=0。
# 这是安全门禁的静默旁路，不是普通开关 ⇒ 正常入口 fail-closed（rc=2，故障码与「命中」区分）。
# 内部子调用（selftest 里的 `bash "$0"`）显式带 GATE_SELFTEST_INTERNAL=1 放行。
# W83（外审 P2-3 根因）：旧版「INTERNAL=1 就静默放行」⇒ 环境污染或误 export
# `GATE_SELFTEST_INTERNAL=1 GATE_SELFTEST_PATHS=docs` 时扫描面被收窄而输出零提示、
# rc=0（外审实测「树内有真路径泄漏，门禁打 OK」）。这是同一物种的第二个静默旁路。
# 修法两层：① INTERNAL=1 但 PATHS 为空 ⇒ 故障红（内部调用永远带 PATHS，见 :315/:329/:354，
# 空值只可能来自环境污染）；② INTERNAL=1 且 PATHS 非空 ⇒ **响亮放行**：无条件打
# `GATE_SCOPE_INTERNAL=<值>` 到 stdout（进证据纸可检索），不再静默。
if [ -n "${GATE_SELFTEST_INTERNAL:-}" ] && [ "${GATE_SELFTEST_INTERNAL}" = "1" ]; then
  if [ -z "${GATE_SELFTEST_PATHS:-}" ]; then
    echo "SELF_FAULT internal-scope without GATE_SELFTEST_PATHS: refusing (env leak?)"
    exit 2
  fi
  echo "GATE_SCOPE_INTERNAL=${GATE_SELFTEST_PATHS} (selftest-internal narrowed scope; NOT a normal run)"
fi
if [ -n "${GATE_SELFTEST_PATHS:-}" ] && [ "${GATE_SELFTEST_INTERNAL:-}" != "1" ]; then
  echo "SCOPE_LIMITED=${GATE_SELFTEST_PATHS} (GATE_SELFTEST_PATHS is selftest-internal; unset it for normal runs)"
  echo "SELF_FAULT scope-limited entry: refusing to run with a narrowed scan surface"
  exit 2
fi

# W47：顶层参数分派（默认全扫 / --local-full 与默认同义 / --ci-semantics 显式排除）。
# 未知参数判故障红，不静默当作默认（避免不可达用法再次出现）。
# W81：--selftest 已在上方提前分派（不落入本 case）。
case "${1:-}" in
  ""|--local-full) ci_arg="" ;;
  --ci-semantics) ci_arg="--ci-semantics" ;;
  *) echo "SELF_FAULT unknown arg: $1 (use --local-full|--ci-semantics|--selftest)"; exit 2 ;;
esac

# 正常态：三路汇总
# W83：tracked 明细必须保留（旧版只留行数 ⇒ 报红不说文件）。
r1_out=$(scan_tracked)
# W100（外审 P2）：故障行与命中行**分开计数**。此前 r1 把 `RED gen-form scan fault`
# 也算作命中，而回放时又把它滤掉 ⇒ 结果是「报红却不说任何原因、rc=1 而不是故障码 2」。
# 扫描故障 ≠ 隐私命中：前者是判据自身坏了（按 rc=2 故障处理），后者才是内容命中。
r1_fault=$(printf '%s\n' "$r1_out" | grep -c '^RED gen-form scan fault' || true)
r1=$(printf '%s\n' "$r1_out" | grep -v '^RED gen-form scan fault' | grep -c . || true)
r2_out=$(scan_untracked); r3_out=$(scan_ignored "$ci_arg")
# W78（外审 P2-4）：证据头锚。判定行（route1…/OK…）之外必须留下「取自哪个提交、什么时点」，
# 否则 evidence/raw/w77/g0_secret_gate_w77.txt 无法定位取证时点。格式与
# scripts/arch-guard-selftest.sh 同款：`head = <40/64 位 sha>  at = <UTC ISO8601 秒>`（W153：SHA-256 仓 64 位）。
# 取 sha 用 `git -C "$ROOT" rev-parse HEAD`；「非 git 树」= ROOT 本身不是工作树 / 链接工作树
#   的顶层（`--show-prefix` 非空 ⇒ 子目录 / 副本树不得借用父仓 HEAD 冒充自身证据头；worktree
#   顶层 prefix 同样为空 ⇒ 合法 worktree 不会被误标成非 git 树）或 HEAD 未落地（unborn 仓
#   `rev-parse HEAD` 只吐字面量 `HEAD`）。
# 两种情形一律如实标 `<non-git-tree>`，不伪造。取 sha / 取时间失败只让该字段退化，
# **不参与**三路判定、不改 rc 语义（0 绿 / 1 红 / ≥2 故障）。
# 位置：三路扫描之后、结论行之前 —— `at` 取判定产出时点，不是开跑时点。
GATE_IN_TREE="$(git -C "$ROOT" rev-parse --is-inside-work-tree 2>/dev/null || true)"
GATE_PREFIX="$(git -C "$ROOT" rev-parse --show-prefix 2>/dev/null || true)"
GATE_HEAD=""
if [ "$GATE_IN_TREE" = "true" ] && [ -z "$GATE_PREFIX" ]; then
  GATE_HEAD="$(git -C "$ROOT" rev-parse HEAD 2>/dev/null || true)"
fi
# W153：新仓为 SHA-256 对象格式（HEAD 64 位 hex），与 SHA-1 仓（40 位）双格式接受。
printf '%s' "$GATE_HEAD" | grep -Eq '^([0-9a-f]{40}|[0-9a-f]{64})$' || GATE_HEAD="<non-git-tree>"
# W78（外审 P2-6）：dirty 标记。证据件必然写在提交之前 ⇒ 只写 head 会让读者误把
# 「取证时 HEAD」当成「被取证的内容」；dirty=yes 明示树内还有未提交改动。
GATE_DIRTY="unknown"
if [ "$GATE_HEAD" != "<non-git-tree>" ]; then
  if GATE_ST="$(git -C "$ROOT" status --porcelain 2>/dev/null)"; then
    if [ -n "$GATE_ST" ]; then GATE_DIRTY="yes"; else GATE_DIRTY="no"; fi
  fi
fi
echo "w46-local-secret-gate: head = $GATE_HEAD  at = $(date -u +%Y-%m-%dT%H:%M:%SZ)"
echo "w46-local-secret-gate: dirty = $GATE_DIRTY"

# W83（外审 P3-6 根因）：① 旧版汇总行 `route2(untracked)=$(echo "$r2_out" | tail -1)`
# 把末行计数句 `ROUTE2_HITS=0` 整句拼进字段 ⇒ 机器不可解析（`[ "$x" -gt 0 ]` 直接
# `integer expression expected`）。改为从末行 `sed 's/.*=//'` 取纯数字，兜 0。
# ② 旧版 `r1=$(scan_tracked | wc -l)` 把 tracked 明细**整体丢弃**，`r1>0` 分支只回放
# r2/r3 的 RED 行 ⇒ 安全门禁报红却不说哪个文件。改为保留明细并在命中时回放。
r2_n=$(printf '%s\n' "$r2_out" | sed -n 's/^ROUTE2_HITS=//p' | tail -1)
r3_n=$(printf '%s\n' "$r3_out" | sed -n 's/^ROUTE3_HITS=//p' | tail -1)
case "$r2_n" in ''|*[!0-9]*) r2_n=0 ;; esac
case "$r3_n" in ''|*[!0-9]*) r3_n=0 ;; esac
echo "w46-local-secret-gate: route1(tracked)=$r1 route2(untracked)=$r2_n route3(ignored)=$r3_n"
if [ "$r1_fault" -gt 0 ]; then
  printf '%s\n' "$r1_out" | grep '^RED gen-form scan fault'
  echo "w46-local-secret-gate: SELF_FAULT route1 扫描故障 $r1_fault 处（判据自身故障，按红 rc=2；不是隐私命中）"
  exit 2
fi
if [ "$r1" -gt 0 ]; then
  printf '%s\n' "$r1_out" | grep -v '^$' | grep -v '^RED gen-form scan fault'
  echo "$r2_out" | grep '^RED'
  echo "$r3_out" | grep '^RED'
  exit 1
fi
echo "$r2_out" | grep -q '^RED' && { echo "$r2_out"; exit 1; }
echo "$r3_out" | grep -q '^RED' && { echo "$r3_out"; exit 1; }

# ── W91（P0 端点标识形态）：型号名 / 厂商名脱敏判据 ────────────────────────────
# 四份 W90 外审收敛：W89 刚 redact 的端点型号名在 W90 新文本又写回 12 处，而门禁
# 三路只认路径/设备标识/PAT 形态 ⇒ 绿门禁与污染并存。判据单源在
# `scripts/check_endpoint_names.py`（与 CI secret-scan 的同名 step 同脚本同口径），
# 行级白名单只豁免内容完全相同的历史行；新增/改写行一律判红。
# 输出只含 path:line 与形态名，不回显命中行内容（内容本身就是被禁字面）。
EN_OUT=$(python3 "$ROOT/scripts/check_endpoint_names.py" --scope local 2>&1); EN_RC=$?
printf '%s\n' "$EN_OUT"
if [ "$EN_RC" -ge 2 ]; then
  echo "SELF_FAULT endpoint-name scan fault (rc=$EN_RC)"
  exit 2
fi
if [ "$EN_RC" -ne 0 ]; then
  echo "RED endpoint-name form leak (row-level unregistered hit)"
  exit 1
fi

echo "OK no sensitive leak in tracked / untracked / ignored sweeps"
exit 0
