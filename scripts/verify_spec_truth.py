#!/usr/bin/env python3
"""仓外只读真值源（W121，用户裁决 2：数值/覆盖层，与裁决 1 正交）。

E-120-02「完全自洽收窄」残余（M3 实测：收窄 pattern + 同笔重算 RECONCILE_SPEC_SHA +
同笔自洽改 expect_hits + 另处写坏数字 + 重算 MANIFEST ⇒ 全链绿）的根 = 数值/覆盖 spec
与常量同处**仓内可写文本**。本判据把四类真值搬进**仓外只读载体** —— 本仓 GitHub
Release 的 `spec-w<N>` asset（`spec.json`）：

  - `current_wave`        ↔ build.yml `CURRENT_WAVE`
  - `reconcile_spec_sha`  ↔ build.yml `RECONCILE_SPEC_SHA`
  - `numbers_sha256`      ↔ evidence/raw/w<N>/numbers.json（LF 归一后 sha256）
  - `index` 四字段        ↔ evidence/raw/w<N>/index.md（base / code_tree /
                            final_evidence_tree / prev_final_evidence_tree）

asset 在每波主批推送**之前**由本仓工作树状态生成并上传（节律见交接「真值清单节律」）；
替换 asset 需要独立于任何 git 提交的 API 动作（release 审计面）⇒ 单笔自洽改写仓内
spec 不再闭合，必须追加一次仓外写动作。**残余（如实）**：asset 与仓内同被持有写权限
的攻击者仍可先改仓内、再替换 asset（两次动作、release 历史可见）—— 本锚把伪造从
「1 笔提交」抬到「1 笔提交 + 1 次仓外 API 写」，不宣称不可伪造；独立清单仓 /
保护分支 required check 属更强形态，维持登记不扩张。

code_tree：主批阶段仓内为 pending（无法比对）⇒ NOTE 跳过该字段，其余三字段照对；
收尾批回填后全量比对。任一不满足 ⇒ FAULT（rc=1）；asset 取不到 / 常量缺失 ⇒
rc=2 fail-closed。`--emit` 按当前工作树状态打印规范 spec.json（发布节律用，
不改仓、不联网）。
"""

import argparse
import hashlib
import json
import os
import re
import sys
import urllib.request
import urllib.error

REPO = "Rickeal-Boss/FastestAI-LiquidAgent-harness-for-Android"
RELEASE_BASE = "https://github.com/%s/releases/download" % REPO

HEX40 = re.compile(r"^[0-9a-fA-F]{40}$")
INDEX_FIELDS = ("base", "code_tree", "final_evidence_tree",
                "prev_final_evidence_tree")


def parse_index_fields(index_text):
    """index.md 四机器字段（行首锚定，与 verify-manifests._parse_index_anchors 同义）。"""
    fields = {k: None for k in INDEX_FIELDS}
    for line in index_text.splitlines():
        m = re.match(r"^(%s)\s*=\s*(\S+)\s*$" % "|".join(INDEX_FIELDS), line)
        if m:
            fields[m.group(1)] = m.group(2)
    return fields


def read_ci_constant(build_text, name):
    """build.yml env 常量（2 空格缩进单引号形态，如 `  CURRENT_WAVE: '120'`）。"""
    m = re.search(r"^  %s: '([^']+)'\s*$" % re.escape(name), build_text, re.M)
    return m.group(1) if m else None


def normalized_sha256(data):
    return hashlib.sha256(data.replace(b"\r\n", b"\n")).hexdigest()


def numbers_digest(path):
    with open(path, "rb") as f:
        return normalized_sha256(f.read())


def compare_truth(spec, current_wave, reconcile_spec_sha, numbers_sha256,
                  index_fields):
    """纯对账核心（单测直调）。返回 (faults, notes)。"""
    faults = []
    notes = []
    if spec.get("current_wave") != current_wave:
        faults.append(
            "spec-truth：asset current_wave=%r != build.yml CURRENT_WAVE=%r"
            % (spec.get("current_wave"), current_wave))
    if (spec.get("reconcile_spec_sha") or "").lower() != (reconcile_spec_sha or "").lower():
        faults.append(
            "spec-truth：asset reconcile_spec_sha=%s… != build.yml %s…"
            "（数值/覆盖 spec 被同笔改写而仓外真值未动 ⇒ 必红）"
            % ((spec.get("reconcile_spec_sha") or "")[:12],
               (reconcile_spec_sha or "")[:12]))
    if (spec.get("numbers_sha256") or "").lower() != (numbers_sha256 or "").lower():
        faults.append(
            "spec-truth：asset numbers_sha256=%s… != 仓内 numbers.json %s…"
            % ((spec.get("numbers_sha256") or "")[:12], (numbers_sha256 or "")[:12]))
    spec_index = spec.get("index") or {}
    repo_code_tree = index_fields.get("code_tree")
    for key in INDEX_FIELDS:
        spec_val = (spec_index.get(key) or "").lower()
        repo_val = (index_fields.get(key) or "").lower()
        if key == "code_tree" and repo_val == "pending":
            notes.append("code_tree=pending（主批阶段）—— 本字段 NOTE 跳过，其余三字段照对")
            continue
        if spec_val != repo_val:
            faults.append(
                "spec-truth：index.%s asset=%s… != 仓内 %s…"
                % (key, spec_val[:12] or "None", repo_val[:12] or "None"))
    return faults, notes


def fetch_spec(url, timeout=30):
    req = urllib.request.Request(url, headers={
        "User-Agent": "harness-verify-spec-truth",
        "Accept": "application/json",
    })
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        return json.loads(resp.read().decode("utf-8"))


def build_spec(root, wave, code_tree_override=None):
    """按当前工作树状态构建规范 spec（--emit / 发布节律用）。

    code_tree_override：主批阶段 index.code_tree 尚为 pending（收尾批才回填），
    而真值清单必须在**主批推送前**上传（CI 主批即对账）—— 故 emit 时用本参数显式
    指定本波主批 sha（该 sha 随后即作为 index.code_tree 回填，收尾批全量比对）。
    """
    index_path = os.path.join(root, "evidence", "raw", "w%s" % wave, "index.md")
    numbers_path = os.path.join(root, "evidence", "raw", "w%s" % wave, "numbers.json")
    build_path = os.path.join(root, ".github", "workflows", "build.yml")
    for path in (index_path, numbers_path, build_path):
        if not os.path.isfile(path):
            raise SystemExit("FAULT spec-truth --emit：%s 缺失" % path)
    with open(index_path, "r", encoding="utf-8") as f:
        index_fields = parse_index_fields(f.read())
    if code_tree_override:
        index_fields["code_tree"] = code_tree_override
    with open(build_path, "r", encoding="utf-8") as f:
        build_text = f.read()
    return {
        "wave": "w%s" % wave,
        "note": "W%s 裁决 2 仓外只读真值源：数值/覆盖层四类真值（current_wave / "
                "reconcile_spec_sha / numbers_sha256 / index 四字段）。由 "
                "verify_spec_truth.py --emit 按工作树状态生成，于本波主批推送前上传 "
                "release spec-w%s；CI unit-tests 对账 fail-closed。替换 asset 需独立"
                " API 动作（release 审计面）。" % (wave, wave),
        "current_wave": read_ci_constant(build_text, "CURRENT_WAVE"),
        "reconcile_spec_sha": read_ci_constant(build_text, "RECONCILE_SPEC_SHA"),
        "numbers_sha256": numbers_digest(numbers_path),
        "index": index_fields,
    }


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    ap.add_argument("--wave", required=True, help="波号（121 / w121）")
    ap.add_argument("--root", default=os.path.dirname(
        os.path.dirname(os.path.abspath(__file__))))
    ap.add_argument("--release-base", default=RELEASE_BASE)
    ap.add_argument("--spec-file", default="", help="本地 spec.json（离线 / 单测注入）")
    ap.add_argument("--emit", action="store_true",
                    help="按当前工作树状态打印规范 spec.json（不联网、不改仓）")
    ap.add_argument("--code-tree", default="",
                    help="emit 覆盖：主批阶段 index.code_tree=pending 时显式指定主批 sha")
    args = ap.parse_args(argv)

    wave = str(args.wave).lower().lstrip("w")
    root = args.root
    if args.emit:
        if args.code_tree and not HEX40.match(args.code_tree):
            # W121 外审 P3-1：短 sha 会原样进 asset ⇒ CI 全量对账必红（fail-closed
            # 不是漏洞，但两侧截断前缀相同的错误信息不可读）。emit 时直接拒绝。
            print("FAULT spec-truth --emit：--code-tree 必须是 40 位完整 hex"
                  "（收到 %d 位：%s…）" % (len(args.code_tree), args.code_tree[:12]))
            return 2
        print(json.dumps(build_spec(root, wave, args.code_tree or None),
                         ensure_ascii=False, indent=2))
        return 0

    index_path = os.path.join(root, "evidence", "raw", "w%s" % wave, "index.md")
    numbers_path = os.path.join(root, "evidence", "raw", "w%s" % wave, "numbers.json")
    build_path = os.path.join(root, ".github", "workflows", "build.yml")
    for path, what in ((index_path, "index.md"), (numbers_path, "numbers.json")):
        if not os.path.isfile(path):
            print("FAULT spec-truth：evidence/raw/w%s/%s 缺失（fail-closed）" % (wave, what))
            return 2
    if not os.path.isfile(build_path):
        print("FAULT spec-truth：build.yml 缺失（fail-closed）")
        return 2
    with open(index_path, "r", encoding="utf-8") as f:
        index_fields = parse_index_fields(f.read())
    with open(build_path, "r", encoding="utf-8") as f:
        build_text = f.read()
    current_wave = read_ci_constant(build_text, "CURRENT_WAVE")
    reconcile_spec_sha = read_ci_constant(build_text, "RECONCILE_SPEC_SHA")
    if current_wave is None or reconcile_spec_sha is None:
        print("FAULT spec-truth：build.yml 缺 CURRENT_WAVE / RECONCILE_SPEC_SHA 常量"
              "（fail-closed）")
        return 2
    numbers_sha256 = numbers_digest(numbers_path)

    if args.spec_file:
        try:
            with open(args.spec_file, "r", encoding="utf-8") as f:
                spec = json.load(f)
        except (OSError, ValueError) as exc:
            print("FAULT spec-truth：--spec-file 读取失败（%s）⇒ fail-closed" % exc)
            return 2
    else:
        url = "%s/spec-w%s/spec.json" % (args.release_base, wave)
        try:
            spec = fetch_spec(url)
        except urllib.error.HTTPError as exc:
            print("FAULT spec-truth：release asset %s HTTP %d（清单未发布 / 被删，"
                  "fail-closed）" % (url, exc.code))
            return 2
        except Exception as exc:  # noqa: BLE001 — 网络一律 fail-closed
            print("FAULT spec-truth：asset 获取失败（%s）⇒ fail-closed" % exc)
            return 2

    faults, notes = compare_truth(spec, current_wave, reconcile_spec_sha,
                                  numbers_sha256, index_fields)
    for note in notes:
        print("NOTE  spec-truth: %s" % note)
    if faults:
        for fault in faults:
            print("FAULT %s" % fault)
        return 1
    print("spec-truth: OK wave=w%s spec_sha=%s… numbers=%s…"
          "（仓外只读真值源对账通过，声明绑定：asset 于主批前上传）"
          % (wave, (spec.get("reconcile_spec_sha") or "")[:12],
             (spec.get("numbers_sha256") or "")[:12]))
    return 0


if __name__ == "__main__":
    sys.exit(main())
