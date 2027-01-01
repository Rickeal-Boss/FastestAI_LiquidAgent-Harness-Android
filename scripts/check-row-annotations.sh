#!/usr/bin/env bash
# 段级宣称 → 行级留痕 机械映射校验（W70 裁 5，外审 P1-1 根因收口）。
#
# 背景：W68/W69 连续两波出现「段级写了实现、行级没写」——段落宣称某行已留痕，
# 实际该行内没有本波波次号（W24-01 四次复现）。人工列举不可靠 ⇒ 收尾契约工具化。
#
# 用法：bash scripts/check-row-annotations.sh <波次号>   # 例：70
#       bash scripts/check-row-annotations.sh --latest   # 从台账取**最大波号**（### W<n> 段 的 n 取最大）
#       可选：末尾加 --ledger <path> 指定台账（默认 docs/06-deferred-ledger.md；单测用）
# 判定：
#   解析 docs/06-deferred-ledger.md 的「### W<n> 段」正文，抽出全部 W<数字>-<数字> ID，
#   逐个查台账表格行（^| W<id> |）内是否含「W<n>」注记字样。
#   rc=0 全部覆盖；rc=1 存在未覆盖清单（打印清单）；rc=2 段不存在（fault，不得当通过）。
# 空命中语义：段存在但零 ID ⇒ rc=0 并打印「NO_IDS（本段未宣称行级留痕）」——
#   这是合法形态（纯裁决段），不判红。段不存在 ⇒ rc=2（改名/没写段，必须显式暴露）。
#
# W96 硬化（裁决①P1-2 / ③P2-2）——「段 + 派单卡」载体从「只认形态」收紧为「认内容」：
#   · 豁免 ID 固定白名单 = W9-08 / W5-02，段内 exempt_ids 必须是子集（可少不可超）；
#     混入任何白名单外 ID ⇒ rc=2 FAULT（此前往段里塞任意 ID 即假绿，此处断根）。
#   · carrier 必须同时命中：每个豁免 ID 字面 + 本波波次号 W<n> + 结案语义锚
#     「永久不得写成通过」；缺任一 ⇒ rc=2 FAULT（空载体/换皮载体不得当通过）。
#     R4 四要素全文仍是人读要求（台账段 + 派单卡 §三），不逐字机读；机读只取稳定锚。
#   · 反向断言：被豁免 ID 的台账行内不得出现本波 W<n> 注记（行内零注记，避击穿
#     双键白名单）；出现 ⇒ rc=1 RED。空命中（无本波注记）= 豁免通过。
#
# 注：本脚本是收尾契约工具、不是 arch-guard 的 G 编号守卫（M3 冻结净 0，不新增 G）。
set -u

WAVE=""
LEDGER="docs/06-deferred-ledger.md"
while [ $# -gt 0 ]; do
  case "$1" in
    --ledger)
      if [ $# -lt 2 ]; then
        echo "usage: bash scripts/check-row-annotations.sh <wave-number>|--latest [--ledger <path>]" >&2
        exit 2
      fi
      LEDGER="$2"
      shift 2
      ;;
    --ledger=*)
      LEDGER="${1#--ledger=}"
      shift
      ;;
    *)
      if [ -z "$WAVE" ]; then
        WAVE="$1"
        shift
      else
        echo "usage: bash scripts/check-row-annotations.sh <wave-number>|--latest [--ledger <path>]" >&2
        exit 2
      fi
      ;;
  esac
done
if [ -z "$WAVE" ]; then
  echo "usage: bash scripts/check-row-annotations.sh <wave-number>|--latest [--ledger <path>]" >&2
  exit 2
fi
if [ ! -f "$LEDGER" ]; then
  echo "FAULT: $LEDGER not found (run from repo root)" >&2
  exit 2
fi
# W95（P2-1）：`--latest` 从台账「### W<n> 段」取波次 —— 杜绝「收尾写错波次号
# 把唯一自检关掉」（W94 实摔：段写 94、契约写 93）。
# W219 修向（W218 终态复审 P3-A）：原取物理最后一段；但本台账段序 = 「W21→W147
# 升序块 + W218→W148 降序前插块」⇒ 物理末段 = W148 ≠ 最新 W218（语义反转）。
# 改为取最大波号（数值排序，不依赖段在文件里的物理次序）。
if [ "$WAVE" = "--latest" ]; then
  WAVE="$(grep -oE '^### W[0-9]+ 段' "$LEDGER" | grep -oE '[0-9]+' | sort -n | tail -1)"
  if [ -z "$WAVE" ]; then
    echo "FAULT: 台账里找不到任何「### W<n> 段」，--latest 无法取值" >&2
    exit 2
  fi
  echo "[row-annotations] --latest ⇒ W$WAVE"
fi

# 取「### W<n> 段」到下一个「### W」或文件尾之间的正文
seg="$(awk -v w="$WAVE" '
  $0 ~ "^### W" w " 段" { grab=1; next }
  grab && /^### W/ { exit }
  grab { print }
' "$LEDGER")"

if [ -z "$seg" ]; then
  echo "FAULT: '### W${WAVE} 段' not found in $LEDGER —— 段未落笔，不得当通过"
  exit 2
fi

# W98（外审 P1-2 断根）：**常驻校验** —— 与段内 ID 解耦，NO_IDS 不再短路。
# 病灶：旧版 `ids` 空即 `exit 0`，白名单/结案锚/carrier 三要素/反向断言全在其后
#   ⇒ W96/W97 连续两波用「不点名」跳过整套载体机制（本环境实跑均 OK NO_IDS）。
# 设计（棘轮式，只增覆盖、不回改冻结段）：
#   · 键**不来自段正文**，来自脚本内固定常量（只许减，减须用户字面）；
#   · 四件事全只读（无 `>` / `sed -i`），故 W95/W96/W97 冻结段不受影响；
#   · 反向断言**只对当前 $WAVE** ⇒ 历史段行内无当前波号字样，恒不命中；
#   · 打印 `OK standing:` 与段内 OK 行**分开**，两者都可见。
STANDING_IDS="W9-08 W5-02"
STANDING_CARRIER="docs/w95-dispatch.md"
STANDING_ANCHOR="永久不得写成通过"

standing_check() {
  local s_fail=0 sid row
  if [ ! -f "$STANDING_CARRIER" ]; then
    echo "FAULT standing: carrier 不存在：$STANDING_CARRIER（悬空载体不得当通过）"
    return 2
  fi
  local body; body="$(cat "$STANDING_CARRIER")"
  for sid in $STANDING_IDS; do
    row="$(grep -F "| $sid |" "$LEDGER" | head -1 || true)"
    if [ -z "$row" ]; then
      echo "FAULT standing: $sid 台账行缺失（常驻载体 ID 必须在册）"
      s_fail=2
      continue
    fi
    # W99 续波 P0（裁 7 撞号）：原 case 子串 `*"W${WAVE}"*` 会让 W9 误命中 W95 注记 ⇒
    # 假 RED。改为精确 token：W${WAVE} 后不接数字（与 :169 carrier 波次号同口径）。
    if printf '%s\n' "$row" | grep -qE "W${WAVE}([^0-9]|$)"; then
      echo "RED standing: $sid 台账行内出现本波 W${WAVE} 注记（击穿双键白名单：行内须零注记）"
      s_fail=1
    fi
    if ! printf '%s\n' "$body" | grep -qF -- "$sid"; then
      echo "FAULT standing: carrier=$STANDING_CARRIER 缺豁免 ID 字面：$sid"
      s_fail=2
    fi
  done
  if ! printf '%s\n' "$body" | grep -qF -- "$STANDING_ANCHOR"; then
    echo "FAULT standing: carrier 缺结案语义锚『$STANDING_ANCHOR』"
    s_fail=2
  fi
  if [ "$s_fail" -eq 0 ]; then
    echo "OK standing: 常驻载体 $STANDING_IDS（carrier=$STANDING_CARRIER，锚=在）"
  fi
  return "$s_fail"
}

ids="$(printf '%s\n' "$seg" | grep -oE 'W[0-9]+-[0-9]+' | sort -u)"
if [ -z "$ids" ]; then
  standing_check; st_rc=$?
  [ "$st_rc" -ne 0 ] && exit "$st_rc"
  echo "OK NO_IDS: W${WAVE} 段未宣称行级留痕 ID（纯裁决段，合法；常驻载体已单独校验）"
  exit 0
fi

# 段内提及 ID 时，常驻校验同样先跑（覆盖只增不减）。
standing_check; st_rc=$?
[ "$st_rc" -ne 0 ] && exit "$st_rc"

# W95（裁决①的判据形态）：「段级 + 派单卡」显式载体声明。
# 形态（只在段正文内逐行）：`row-annotation-exempt: W9-08 W5-02 | carrier=docs/w95-dispatch.md`
# 语义收紧：
#   · 只对**本段提及**的 ID 生效（不生效于未点名的历史行）；
#   · carrier 文件必须存在（悬空借口 ⇒ rc=2），且必须是 `docs/w<波次>-dispatch.md`；
#   · 每个 exempt ID 都计入输出，不做静默吸收（EXEMPT 与 OK 同等可见）。
#
# W96 硬化：豁免 ID 固定白名单（裁决①的唯一两个载体 ID）。
ALLOWED_EXEMPT_IDS="W9-08 W5-02"
# carrier 结案语义锚：取「永久不得写成通过」——派单卡 §三/§四 多处稳定复现，
# 不随 R4 句式措辞微调而变（比整句短锚稳定）。
CARRIER_ANCHOR="永久不得写成通过"
exempt_ids=""
exempt_file=""
exempt_line="$(printf '%s\n' "$seg" | grep -E '^row-annotation-exempt: ' | head -1 || true)"
if [ -n "$exempt_line" ]; then
  exempt_ids="$(printf '%s\n' "$exempt_line" | sed -E 's/^row-annotation-exempt:[[:space:]]*//; s/[[:space:]]*\|.*$//' | tr ' ' '\n' | grep -E '^W[0-9]+-[0-9]+$' | sort -u)"
  exempt_file="$(printf '%s\n' "$exempt_line" | sed -E 's/.*carrier=([^ ]+).*/\1/')"
  if [ -z "$exempt_ids" ] || [ "$exempt_file" = "$exempt_line" ]; then
    echo "FAULT: row-annotation-exempt 形态非法（要求：row-annotation-exempt: W1-2 W3-4 | carrier=docs/w<n>-dispatch.md）" >&2
    exit 2
  fi
  case "$exempt_file" in
    docs/w"$WAVE"-dispatch.md) : ;;
    *) echo "FAULT: carrier=$exempt_file 不是本波派单卡（docs/w${WAVE}-dispatch.md）" >&2; exit 2 ;;
  esac
  if [ ! -f "$exempt_file" ]; then
    echo "FAULT: carrier 文件不存在：$exempt_file（悬空载体不得当通过）" >&2
    exit 2
  fi
  # ① 白名单子集：exempt_ids 必须 ⊆ ALLOWED_EXEMPT_IDS（可少不可超）。
  #    出现任何白名单外 ID ⇒ rc=2（断根「往段里塞任意 ID 即假绿」）。
  while IFS= read -r eid; do
    [ -n "$eid" ] || continue
    if ! printf '%s\n' $ALLOWED_EXEMPT_IDS | grep -qx "$eid"; then
      echo "FAULT: 豁免 ID $eid 不在白名单（{$ALLOWED_EXEMPT_IDS}）—— 只允许裁决①的两个载体" >&2
      exit 2
    fi
  done <<< "$exempt_ids"
  # ② carrier 内容三要素：每个豁免 ID 字面 + 本波波次号 W<n> + 结案语义锚。
  #    缺任一 ⇒ rc=2（空载体/换皮载体不得当通过）。
  carrier_body="$(cat "$exempt_file")"
  while IFS= read -r eid; do
    [ -n "$eid" ] || continue
    if ! printf '%s\n' "$carrier_body" | grep -qF -- "$eid"; then
      echo "FAULT: carrier=$exempt_file 缺豁免 ID 字面：$eid" >&2
      exit 2
    fi
  done <<< "$exempt_ids"
  if ! printf '%s\n' "$carrier_body" | grep -qE "W${WAVE}([^0-9]|$)" ; then
    echo "FAULT: carrier=$exempt_file 缺本波波次号 W${WAVE}" >&2
    exit 2
  fi
  if ! printf '%s\n' "$carrier_body" | grep -qF -- "$CARRIER_ANCHOR"; then
    echo "FAULT: carrier=$exempt_file 缺结案语义锚『$CARRIER_ANCHOR』" >&2
    exit 2
  fi
fi

missing=""
total=0
covered=0
exempted=0
while IFS= read -r id; do
  [ -n "$id" ] || continue
  total=$((total+1))
  row="$(grep -F "| $id |" "$LEDGER" | head -1 || true)"
  if [ -z "$row" ]; then
    missing="$missing\n  $id: 段内提及但台账无此行（G20 亦会判缺）"
    continue
  fi
  # W96 反向断言（裁决①）：豁免 ID 的台账行内不得出现本波 W<n> 注记（行内零注记，
  # 避击穿双键白名单）。必须放在 covered 判定之前 —— 否则豁免 ID 行内一旦被补回
  # 本波注记，会先被当「覆盖」吸收，反向断言就永远走不到（假绿）。
  if [ -n "$exempt_ids" ] && printf '%s\n' "$exempt_ids" | grep -qx "$id"; then
    # W99 续波 P0（裁 7 撞号）：精确 token，理由同 standing_check（W9 不再误命中 W95）。
    if printf '%s\n' "$row" | grep -qE "W${WAVE}([^0-9]|$)"; then
      missing="$missing\n  $id: 豁免 ID 台账行内出现本波 W${WAVE} 注记（击穿双键白名单：行内须零注记）"
      continue
    fi
    exempted=$((exempted+1)); continue
  fi
  # W99 续波 P0：覆盖判定同一撞号根因——原 case 子串会把 W95 注记当成本波 W9 覆盖（假绿），
  # 一并收紧为精确 token；不动 :93 的 grep -qF -- "$sid"（那是 ID 精确匹配，另一回事）。
  if printf '%s\n' "$row" | grep -qE "W${WAVE}([^0-9]|$)"; then
    covered=$((covered+1)); continue   # 行内含本波精确注记 ⇒ 覆盖
  fi
  missing="$missing\n  $id: 行内无 W${WAVE} 注记（段级宣称行级留痕未落地）"
done <<< "$ids"

if [ -n "$missing" ]; then
  printf 'RED row-annotations: W%s 段提及 %d 个 ID，未覆盖清单:%b\n' "$WAVE" "$total" "$missing"
  exit 1
fi
if [ "$exempted" -gt 0 ]; then
  echo "OK row-annotations: W${WAVE} 段提及 $total 个 ID，行内注记 $covered / 段+派单卡载体 $exempted（$(printf '%s' "$exempt_ids" | tr '\n' ' ')，carrier=$exempt_file）"
else
  echo "OK row-annotations: W${WAVE} 段提及 $total 个 ID，行内均含 W${WAVE} 注记"
fi
exit 0
