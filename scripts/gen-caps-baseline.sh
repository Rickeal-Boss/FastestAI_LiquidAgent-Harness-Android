#!/usr/bin/env bash
# caps 审阅基线生成器（W109：G9 第 10 扫描面「caps 审阅基线锚」的第三锚）。
#
# 为什么需要它：W108 的 G9 第 9 面只对两份同源表（LINE_CAPS ↔ 架构预算表）逐模块
# 对值——外审独立复现（D3）证明「两份表同时把 600 改成 6000」arch-guard 仍全绿：
# 两表一致不代表「这 22 条 cap 值经过审阅」。本脚本把 LINE_CAPS 的规范化哈希写入
# scripts/caps-baseline.sha256 作为**审阅锚**（MiniMax Code「source gate 钉住审阅过
# 的哈希」同款思路，只学机制不搬代码）：单边改 / 双载体静默同改都会被 G9 判红，
# 只有「三载体同改」才绿。
#
# 口径（与 arch-guard.sh G9 第 10 面逐字一致）：
#   22 条 `mod|fcap|tcap`，LC_ALL=C sort 后逐行拼接（末行带换行），sha256sum。
#   排序是为了避免数组内条目换序（不换值）造成哈希漂移。
#
# 合法改 cap 的流程（显式政策变更）：
#   ① 改 scripts/arch-guard.sh 的 LINE_CAPS；
#   ② 同值改 docs/01-architecture.md §二 预算表；
#   ③ 跑 bash scripts/gen-caps-baseline.sh 重生成基线；
#   ④ 三者在同一笔提交里完成（diff 里显式可见，不许静默单边）。
#
# 生成后的文件形态：注释 + 恰好一行 `caps_sha256=<64 hex>`（G9 解析只认这一行形态）。
set -euo pipefail
cd "$(dirname "$0")/.."

GUARD="scripts/arch-guard.sh"
BASELINE="scripts/caps-baseline.sha256"

if [ ! -f "$GUARD" ]; then
  echo "gen-caps-baseline: 缺 $GUARD" >&2
  exit 2
fi

# 从 LINE_CAPS=( ... ) 块里提取 22 条 `"mod|fcap|tcap"`（块内注释无该引号形态，
# 已核对：带引号的管道数字形态恰为 22 条 = 数组条目数）。
entries="$(sed -n '/^LINE_CAPS=(/,/^)/p' "$GUARD" \
  | grep -oE '"[^"]+\|[0-9]+\|[0-9]+"' | tr -d '"')"
count="$(printf '%s\n' "$entries" | grep -c . || true)"
if [ "$count" -ne 22 ]; then
  echo "gen-caps-baseline: 提取到 $count 条 cap（应为 22）—— LINE_CAPS 结构变了？" >&2
  exit 2
fi

hash="$(printf '%s\n' "$entries" | LC_ALL=C sort | sha256sum | awk '{print $1}')"

cat > "$BASELINE" <<EOF
# caps 审阅基线（W109 G9 第 10 扫描面「caps 审阅基线锚」的第三锚）。
# 口径：arch-guard.sh LINE_CAPS 22 条（mod|fcap|tcap）LC_ALL=C sort 后逐行拼接的 sha256。
# 生成：bash scripts/gen-caps-baseline.sh —— 改 cap 时「三载体同改」之一（另两载体 =
# LINE_CAPS 与 docs/01-architecture.md §二预算表，三者须同一笔提交同改）。
# 请勿手工编辑本文件的 caps_sha256 行（手工改 = 绕过审阅锚，无防护意义）。
caps_sha256=$hash
EOF

echo "gen-caps-baseline: 写入 $BASELINE（$count 条 cap，sha256 ${hash:0:12}…）"
