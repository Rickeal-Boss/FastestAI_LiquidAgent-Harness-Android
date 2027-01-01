#!/usr/bin/env bash
# 证据链收口一体化（W208 主车 A；W202 外审 P2 同型 slip 断根；W222 四步一体）。
#
# 背景：W202 外审 P2 —— verify-manifests 同型 slip 连发两次：「回填 aux/index
# 后忘重算 MANIFEST」→ 入仓清单哈希与工作树不符 → CI 真红。gen-manifest 与
# verify-manifests 两步命令之间隔着人工记忆，漏一步不可见 ⇒ 本脚本把
# 「生成 + 复算」钉成一条命令：gen 一落地立刻 verify，忘重算 / 漏生成的 slip
# 在本地就红，不必等 CI。
# W222（ⓓ-② 收口）：追加第 4 步 `verify-wave-anchors --latest`（波次锚句对账）
# —— CI secret-scan.yml 每 push 必跑同判据，本地链此前只在证据批手工跑，收口
# 一体化后与 CI 同口径（非扩射程：判据不变，只改调用时点）。
#
# 用法：bash scripts/finalize-evidence.sh <wave>     # 必须从仓库根运行
#
# 判定：
#   1) python3 scripts/gen-manifest.py <wave>   生成 evidence/raw/w<wave>/MANIFEST_w<wave>.txt
#   2) python3 scripts/verify-manifests.py      全仓清单逐件复算（含刚生成的这份）
#   3) bash scripts/w46-local-secret-gate.sh    3b-ext 复扫（W220：收口即复扫，缺脚本/命中即红）
#   4) python3 scripts/verify-wave-anchors.py --latest   波次锚句对账（W222：与 CI 同口径）
#   任一步 rc!=0 ⇒ 以该 rc 立即退出（fail-closed，不吞不绕）；
#   四步全过 ⇒ 末行打印 `finalize-evidence: wave=<N> OK`。
#   参数缺省 / 多参 / 非数字 ⇒ usage + exit 2。
#
# 注：本脚本是证据链工具、不是 arch-guard 的 G 编号守卫（M3 冻结净 0，不新增 G）；
# 不改 gen-manifest.py / verify-manifests.py / w46-local-secret-gate.sh /
# verify-wave-anchors.py 的判定语义，只把既有步骤串行并传播退出码。
# 分步打点的好处：挂起 / 失败时能立刻定位是「生成」「复算」「复扫」还是「锚句」卡住
# （与安装三步法同哲学）。
set -u

if [ "$#" -ne 1 ]; then
  echo "usage: bash scripts/finalize-evidence.sh <wave-number>   # 例：207；从仓库根运行" >&2
  exit 2
fi
WAVE="$1"
if ! printf '%s' "$WAVE" | grep -qE '^[0-9]+$'; then
  echo "usage: bash scripts/finalize-evidence.sh <wave-number>   # 例：207；从仓库根运行" >&2
  exit 2
fi

GEN="scripts/gen-manifest.py"
VERIFY="scripts/verify-manifests.py"
GATE="scripts/w46-local-secret-gate.sh"
ANCHORS="scripts/verify-wave-anchors.py"
if [ ! -f "$GEN" ] || [ ! -f "$VERIFY" ]; then
  echo "FAULT: $GEN 或 $VERIFY 不存在（本脚本必须从仓库根运行）" >&2
  exit 2
fi
if [ ! -f "$GATE" ]; then
  echo "FAULT: $GATE 不存在（本脚本必须从仓库根运行；缺 3b-ext 复扫脚本即 fail-closed）" >&2
  exit 2
fi
if [ ! -f "$ANCHORS" ]; then
  echo "FAULT: $ANCHORS 不存在（本脚本必须从仓库根运行；缺锚句对账脚本即 fail-closed）" >&2
  exit 2
fi

echo "[finalize-evidence] step 1/4: gen-manifest w$WAVE"
python3 "$GEN" "$WAVE" || exit $?

echo "[finalize-evidence] step 2/4: verify-manifests（全仓清单复算，含 w$WAVE）"
python3 "$VERIFY" || exit $?

echo "[finalize-evidence] step 3/4: w46-local-secret-gate（3b-ext 复扫）"
bash "$GATE" || exit $?

echo "[finalize-evidence] step 4/4: verify-wave-anchors --latest（波次锚句对账）"
python3 "$ANCHORS" --latest || exit $?

echo "finalize-evidence: wave=$WAVE OK"
exit 0
