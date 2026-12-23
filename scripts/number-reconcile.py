#!/usr/bin/env python3
"""数字对账机器化（W116 新建；外审两源 P1）。

为什么需要（根因链）：
  - W115：`scanned` 三值并存 —— 证据纸 `1908` / 四处交付件 `1910` / 台账 `1899`；
  - 功能占比两值并存 —— 派单卡 `40%` / 机器纸 `23%`。
  两次都是「同一个数字在多个载体各写一遍，靠人复算保持一致」。
本工具把「逐格 diff」钉成代码：一个数字一个定义（spec），源头唯一（source），
其余载体只许**转录**（target），且 target 的取值集合必须是 source 集合的子集。

spec 文件：`<root>/evidence/raw/w<N>/numbers.json`

    {
      "wave": "w116",
      "checks": [
        {
          "key": "scanned",
          "source": "evidence/raw/w116/g7_secretgate_w116.txt",
          "pattern": "scanned=(\\d+)",
          "targets": [
            {"file": "docs/w116-dispatch.md", "pattern": "scanned=(\\d+)"},
            {"file": "docs/handoff-20261211-wave116.md",
             "pattern": "scanned=(\\d+)", "optional": true}
          ]
        }
      ]
    }

语义（严格，写死）：
  - `source` / `target.file` 路径相对 `root`；`realpath` 前缀校验，
    绝对路径 / `..` / 逃逸 ⇒ rc=2；
  - `source` 必须存在、pattern 至少命中 1 次，取值集合 = S；
    **|S|>1 ⇒ rc=2（W117 strict-source，外审 M14 堵口：源多值 = 口径未收敛，
    旧版只 WARN 仍放行 ⇒ 「目标可挑源里任一值」等于没有对账）；同值重复
    （如 note 与 summary 各写一遍同一值）去重后不触发**；
  - pattern 多捕获组时取**全组拼接**为元组（如 `累计 35/119 = 29%` →
    `35.119.29`）—— W117 外审堵口：只捕分子时「改百分比 / 改分母不红」；
  - 每个 `target`：文件必须存在（缺失 ⇒ rc=2）；pattern 至少命中 1 次，否则
    `optional` 为假 ⇒ rc=2（漏登），为真 ⇒ 打印 SKIP 行；命中值集合 = T，
    要求 `T ⊆ S`，否则 rc=1 并逐值打印
    `MISMATCH key=... file=... got=<v> expected∈<S>`；
  - 覆盖锚（W117，外审 M12 堵口）：`--expect-checks` / `--expect-targets` 与
    spec 的检查数 / 目标总数对账，不符 ⇒ rc=2 —— 从 spec 里静默删一个 target
    （再在该文件里写错值）不再是无声漏检；CI 侧常量随波维护（漏改 ⇒ 红）；
  - **覆盖面指纹锚（W118，外审 M12′ / E-118-01 堵口）**：数量锚只钉「几个 target」，
    不钉「覆盖哪些位置」—— 等数量换靶（把一个 target 的 file 换成另一个文件、
    总数仍 30）后 rc=0，被改坏的数字不再被任何 target 检查（EXT-I 实测 S1-2）。
    `--expect-spec-sha <hex64>` 与 spec 的 (key, file) 目标对集合指纹对账：
    指纹 = `"\n".join(sorted(f"{key}\t{file}"))` 的 sha256（pattern 不进指纹 ——
    微调正则不算覆盖漂移，换靶才是打的形态）。CI 侧常量 `RECONCILE_SPEC_SHA`
    随波维护（W118 spec 定稿后计算登记）；`--selftest` 增换靶负控形态；
  - **命中数锚（W120，E-120-02 / 呈主理人 P1-2 堵口）**：W119 指纹 v2 把 pattern
    纳入指纹后，「收窄 pattern 但忘重算常量」必红；但「收窄 + 同笔重算常量」
    （deliberate bump，设计允许的合法动作）仍可让收窄后的 pattern 只捕获正确值、
    另一处写坏的数字脱离检查（外审 C2 实测全链 rc=0）。本锚要求每个 target 声明
    `expect_hits`（≥1 整数，进指纹），实际命中数 != 声明 ⇒ FAULT —— 收窄 pattern
    会改变命中数，漏改声明即红。**边界（如实登记）**：连 `expect_hits` 一起同笔
    自洽修改的完全收窄仍属 ⑩ attestation ⓒ 根（全部锚共用仓内可写真值），
    本锚不宣称闭合该形态；`--selftest` 第 10 形态演示「收窄 + bump 常量但漏改
    命中数」必红；
  - `--selftest`：仓内可复现的正/负控（W117，外审 E-117-09：旧负控依赖仓外
    拷贝树、外审无法按纸复跑）—— 临时树构造「同值重复 / 异值源 / 比例篡改 /
    漏登 target / 覆盖锚不符 / 覆盖指纹正控 / 换靶必红 / 收窄必红 / 收窄+bump
    漏改命中数必红」十形态并断言退出码；
  - 只读文件、不写盘；UTF-8 `errors="replace"`；输出按 key / 文件名排序（确定性）；
  - 末行定式：`summary: wave=<N> checks=<c> targets=<t> mismatches=<m> faults=<f> rc=<r>`。

口径注记（W117，外审 EXT-F 澄清）：台账状态数（如 217/53/154/10）按「状态列字段」
  计；行内注记引用的历史状态字面（如「维持 OPEN」）不计入 —— 两种计数口径不得混用。

退出码：
  0 全一致；1 有值不一致；2 故障（spec 缺失 / 解析失败、源文件缺失、源模式 0 命中、
  源多值、目标文件缺失、路径逃逸、spec 字段缺失、覆盖锚不符）。

用法：
  python3 scripts/number-reconcile.py --wave 117
  python3 scripts/number-reconcile.py --wave 117 --expect-checks 6 --expect-targets 30
  python3 scripts/number-reconcile.py --wave 117 --expect-spec-sha <hex64>   # W118 覆盖面指纹锚
  python3 scripts/number-reconcile.py --selftest          # 仓内正/负控（不需 spec）
  python3 scripts/number-reconcile.py --wave 115 --root <拷贝树>   # 负控：对拷贝树跑

退役声明（W152 开荒简化 / W165 补注）：本脚本的 40 位 SHA-1 交付锚 / numbers.json 对账面
  （W161 起停更）随 SHA-256 新仓开荒简化已不在 CI 调用（CI 只跑 verify-manifests 默认模式 +
  scripts/tests 单测）。本地对最新波手跑必然 fail-closed（缺 numbers.json ⇒ faults≥1 / rc=2）——
  那是退役路径的保留行为，不是证据数据故障；恢复对账链须先按 W142 载体口径重建 numbers.json。
"""

import argparse
import hashlib
import json
import os
import re
import sys


def _read_text(path: str) -> str:
    """只读取证口径：UTF-8 + errors=replace（截断字节不得让工具崩）。"""
    with open(path, "rb") as f:
        return f.read().decode("utf-8", "replace")


def _safe_path(root: str, rel_text):
    """相对路径 → (abs_real, rel)；非法 / 绝对 / `..` / 逃逸出 root ⇒ None。"""
    raw = (rel_text or "").strip().replace("\\", "/")
    if not raw:
        return None
    if os.path.isabs(raw) or re.match(r"^[A-Za-z]:/", raw) or raw.startswith("//"):
        return None
    if any(part == ".." for part in raw.split("/")):
        return None
    root_real = os.path.realpath(root)
    abs_path = os.path.realpath(os.path.join(root_real, raw))
    try:
        if os.path.commonpath([root_real, abs_path]) != root_real:
            return None
    except ValueError:  # 跨盘符（Windows）同样视为逃逸
        return None
    return abs_path, os.path.relpath(abs_path, root_real).replace("\\", "/")


def _hits(text: str, pattern: str):
    """返回 (values, err)。values 保留命中顺序；pattern 无分组时取整段命中。

    W117：有分组时取**全组拼接**（`35/119 = 29%` 三组 → `35.119.29`）——
    只捕首组时「改百分比 / 改分母」不红（外审 EXT-E §三 实测）。
    """
    try:
        rx = re.compile(pattern)
    except re.error as exc:
        return None, "正则无法编译：%s" % exc
    values = []
    for m in rx.finditer(text):
        if m.groups():
            values.append(".".join((g or "").strip() for g in m.groups()))
        else:
            values.append(m.group(0).strip())
    return values, None


def _resolve_wave(root: str, wave_arg: str):
    """`latest` → evidence/raw 下最大波号；`116` / `w116` → 116。返回 (n, err)。"""
    if wave_arg == "latest":
        raw_dir = os.path.join(root, "evidence", "raw")
        if not os.path.isdir(raw_dir):
            return None, "evidence/raw 不存在（fail-closed）"
        best = None
        best_n = -1
        for name in os.listdir(raw_dir):
            m = re.fullmatch(r"w(\d+)", name)
            if not m or not os.path.isdir(os.path.join(raw_dir, name)):
                continue
            n = int(m.group(1))
            if n > best_n:
                best_n, best = n, name
        if best is None:
            return None, "evidence/raw 下无 w<N> 目录（fail-closed）"
        return best_n, None
    text = (wave_arg or "").strip()
    if text.startswith("w"):
        text = text[1:]
    if not re.fullmatch(r"\d+", text):
        return None, "波号形态不合法：%r（须 116 / w116 / latest）" % wave_arg
    return int(text), None


def _load_spec(root: str, wave_label: str):
    """读取并做结构校验。返回 (spec, faults, summary_ready)。"""
    rel = "evidence/raw/%s/numbers.json" % wave_label
    target = _safe_path(root, rel)
    if target is None:
        print("FAULT spec: 路径非法或越界：%s" % rel)
        return None, 1
    abs_path, disp = target
    if not os.path.isfile(abs_path):
        print("FAULT spec: spec 文件缺失：%s" % disp)
        return None, 1
    try:
        spec = json.loads(_read_text(abs_path))
    except (ValueError, OSError) as exc:
        print("FAULT spec: 无法解析 JSON（%s）：%s" % (disp, exc))
        return None, 1
    if not isinstance(spec, dict):
        print("FAULT spec: 顶层须为对象：%s" % disp)
        return None, 1
    declared = spec.get("wave")
    if declared is not None and declared != wave_label:
        print("FAULT spec: `wave` 声明 %r != 目标波 %s：%s" % (declared, wave_label, disp))
        return None, 1
    checks = spec.get("checks")
    if not isinstance(checks, list) or not checks:
        print("FAULT spec: `checks` 须为非空数组：%s" % disp)
        return None, 1
    return checks, 0


def _spec_fingerprint(checks):
    """W118（E-118-01 / M12′ 堵口）+ W119（E-119-05 / S1-3 堵口）+ W120（E-120-02）。

    指纹 = spec 声明的全部目标位（每条的源 pattern + 每个 target 的
    (file, pattern, expect_hits)）的规范化字符串集合，按字符串排序后逐行拼接取 sha256。

    W118 只取 `(key, file)`，明确不让 pattern 进指纹（「微调正则不算覆盖漂移」）；
    外审 V4 实证该边界可被利用：等数量把 target pattern 收窄成只捕获正确值
    （如 `scanned=(\\d+)` → `三路 0（scanned=(\\d+)`），再把文件另一处数字改坏 ——
    收窄后的 pattern 只命中正确值，指纹 / 数量锚 / 八形态全绿。W119 起 pattern
    （去空白规范化）纳入指纹：任何 pattern 改动都必须同笔重算 `RECONCILE_SPEC_SHA`，
    忘重算 ⇒ CI fail-closed 红。语义等价的正则微调也算一次 deliberate bump（可接受）。
    W120 起 target 的 `expect_hits` 纳入指纹（命中数锚，E-120-02）：收窄 pattern
    会改变命中数，漏改声明即红；连声明一起同笔自洽修改的完全收窄仍属 ⑩ ⓒ 根。
    """
    entries = []
    for item in checks:
        if not isinstance(item, dict):
            continue
        key = item.get("key")
        targets = item.get("targets")
        if not isinstance(key, str) or not isinstance(targets, list):
            continue
        src_pattern = item.get("pattern")
        if isinstance(src_pattern, str) and src_pattern:
            entries.append("%s\tSOURCE\t%s"
                           % (key.strip(), re.sub(r"\s+", "", src_pattern)))
        for t in targets:
            if (isinstance(t, dict) and isinstance(t.get("file"), str)
                    and isinstance(t.get("pattern"), str)):
                hits = t.get("expect_hits")
                hits_part = "hits=%d" % hits if isinstance(hits, int) else "hits=?"
                entries.append("%s\t%s\t%s\t%s" % (
                    key.strip(),
                    t["file"].strip().replace("\\", "/"),
                    re.sub(r"\s+", "", t["pattern"]),
                    hits_part))
    entries.sort()
    return hashlib.sha256("\n".join(entries).encode("utf-8")).hexdigest()


def main(argv=None) -> int:
    parser = argparse.ArgumentParser(
        description="数字对账机器化：一个数字一个定义，其余载体只许转录（W116；"
                    "W117 strict-source + 覆盖锚 + 仓内自证）")
    parser.add_argument("--wave", required=False, default=None,
                        help="波号：117 / w117 / latest（evidence/raw 下最大 wN）；"
                             "--selftest 时可省")
    parser.add_argument("--root", default=None,
                        help="仓库根（默认本脚本上级目录；负控用拷贝树）")
    parser.add_argument("--expect-checks", type=int, default=None,
                        help="覆盖锚：spec 的 checks 数必须等于该值（W117，M12 堵口）")
    parser.add_argument("--expect-targets", type=int, default=None,
                        help="覆盖锚：spec 的 targets 总数必须等于该值（W117，M12 堵口）")
    parser.add_argument("--expect-spec-sha", default=None,
                        help="覆盖面指纹锚：spec 的 (key, file) 目标对集合 sha256 必须"
                             "等于该值（W118，M12′ 堵口：等数量换靶必红）")
    parser.add_argument("--selftest", action="store_true",
                        help="仓内正/负控自证（W117，E-117-09），不需 spec / wave")
    args = parser.parse_args(argv)

    if args.selftest:
        return _selftest()

    if not args.wave:
        parser.error("--wave 必填（或用 --selftest）")

    root = (os.path.abspath(args.root) if args.root
            else os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
    wave_n, wave_err = _resolve_wave(root, args.wave)
    wave_label = "w%d" % wave_n if wave_n is not None else "w?"

    faults = 0
    mismatches = 0
    checks_count = 0
    targets_count = 0

    if wave_err is not None:
        print("FAULT spec: %s" % wave_err)
        faults += 1
    else:
        checks, spec_faults = _load_spec(root, wave_label)
        faults += spec_faults
        if checks is not None:
            # 先做条目级结构校验 + key 去重（fail-closed），再按 key 排序执行。
            seen_keys = set()
            for idx, item in enumerate(checks):
                if not isinstance(item, dict):
                    print("FAULT spec: checks[%d] 须为对象" % idx)
                    faults += 1
                    continue
                key = item.get("key")
                if not isinstance(key, str) or not key.strip():
                    print("FAULT spec: checks[%d] 缺 `key`" % idx)
                    faults += 1
                    continue
                if key in seen_keys:
                    print("FAULT spec: 重复 key：%s" % key)
                    faults += 1
                seen_keys.add(key)
            valid = []
            for item in checks:
                if not isinstance(item, dict):
                    continue
                key = item.get("key")
                source = item.get("source")
                pattern = item.get("pattern")
                targets = item.get("targets")
                if not (isinstance(key, str) and key.strip()):
                    continue
                if not (isinstance(source, str) and source.strip()
                        and isinstance(pattern, str) and pattern):
                    print("FAULT key=%s spec 条目缺 `source` / `pattern`" % key)
                    faults += 1
                    continue
                if not isinstance(targets, list):
                    print("FAULT key=%s spec 条目 `targets` 须为数组" % key)
                    faults += 1
                    continue
                bad_target = False
                for t in targets:
                    if not (isinstance(t, dict) and isinstance(t.get("file"), str)
                            and t.get("file") and isinstance(t.get("pattern"), str)
                            and t.get("pattern")):
                        print("FAULT key=%s spec 条目 target 缺 `file` / `pattern`" % key)
                        faults += 1
                        bad_target = True
                        continue
                    # W120（E-120-02 命中数锚）：每个 target 必须声明 expect_hits
                    # （≥1 整数）。实际命中数 != 声明 ⇒ FAULT（收窄 pattern 会改变
                    # 命中数，漏改声明即红；声明进指纹，同笔自洽改声明 = ⑩ ⓒ 残余）。
                    eh = t.get("expect_hits")
                    if isinstance(eh, bool) or not isinstance(eh, int) or eh < 1:
                        print("FAULT key=%s spec 条目 target 缺 `expect_hits`"
                              "（≥1 整数，W120 命中数锚）" % key)
                        faults += 1
                        bad_target = True
                if not bad_target:
                    valid.append(item)
            checks_count = len(valid)
            targets_count = sum(len(it["targets"]) for it in valid)
            # W117 覆盖锚（M12 堵口）：spec 被静默删 check / 删 target 时，
            # 与 CI 侧常量的对账断裂 ⇒ rc=2，不再是无声漏检。
            if args.expect_checks is not None and checks_count != args.expect_checks:
                print("FAULT spec: checks 数 %d != --expect-checks %d（覆盖锚："
                      "漏登 check 即红）" % (checks_count, args.expect_checks))
                faults += 1
            if args.expect_targets is not None and targets_count != args.expect_targets:
                print("FAULT spec: targets 总数 %d != --expect-targets %d（覆盖锚："
                      "漏登 target 即红）" % (targets_count, args.expect_targets))
                faults += 1
            # W118 覆盖面指纹锚（M12′ / E-118-01 堵口）：数量对但换靶（等数量改
            # target 的 file）时数量锚全绿 —— 被换掉的数字不再被任何 target 检查。
            # 指纹对 (key, file) 集合对账，换靶必红；pattern 微调不算漂移。
            if args.expect_spec_sha is not None:
                fp = _spec_fingerprint(checks)
                if fp != args.expect_spec_sha.strip().lower():
                    print("FAULT spec: 覆盖面指纹不符（换靶 / 增删 target 嫌疑，"
                          "M12′ 堵口）：actual=%s expected=%s"
                          % (fp, args.expect_spec_sha.strip().lower()))
                    faults += 1

            for item in sorted(valid, key=lambda it: it["key"]):
                key = item["key"]
                src = _safe_path(root, item["source"])
                if src is None:
                    print("FAULT key=%s 源路径非法或逃逸：%s" % (key, item["source"]))
                    faults += 1
                    continue
                abs_src, rel_src = src
                if not os.path.isfile(abs_src):
                    print("FAULT key=%s 源文件缺失：%s" % (key, rel_src))
                    faults += 1
                    continue
                s_values, s_err = _hits(_read_text(abs_src), item["pattern"])
                if s_err is not None:
                    print("FAULT key=%s 源 pattern 无效（%s）：%s"
                          % (key, s_err, rel_src))
                    faults += 1
                    continue
                s_set = set(s_values)
                if not s_set:
                    print("FAULT key=%s 源模式 0 命中（pattern=%s）：%s"
                          % (key, item["pattern"], rel_src))
                    faults += 1
                    continue
                s_sorted = sorted(s_set)
                if len(s_sorted) > 1:
                    # W117 strict-source（M14 堵口）：源多值 = 口径未收敛，旧版只 WARN
                    # 仍放行 ⇒ T ⊆ S 退化成「目标可挑源里任一值」。现在直接 FAULT；
                    # 同值重复（note 与 summary 各写一遍）去重后不触发。
                    print("FAULT key=%s 源命中多值（strict-source）：{%s}"
                          "（口径未收敛，拒绝放行；同值重复不算多值）"
                          % (key, ",".join(s_sorted)))
                    faults += 1
                    continue

                for t in sorted(item["targets"], key=lambda it: it["file"]):
                    tgt = _safe_path(root, t["file"])
                    if tgt is None:
                        print("FAULT key=%s 目标路径非法或逃逸：%s" % (key, t["file"]))
                        faults += 1
                        continue
                    abs_t, rel_t = tgt
                    if not os.path.isfile(abs_t):
                        print("FAULT key=%s 目标文件缺失：%s" % (key, rel_t))
                        faults += 1
                        continue
                    t_values, t_err = _hits(_read_text(abs_t), t["pattern"])
                    if t_err is not None:
                        print("FAULT key=%s 目标 pattern 无效（%s）：%s"
                              % (key, t_err, rel_t))
                        faults += 1
                        continue
                    t_set = set(t_values)
                    if not t_set:
                        if t.get("optional"):
                            print("SKIP  key=%s file=%s（optional，pattern 0 命中）"
                                  % (key, rel_t))
                        else:
                            print("FAULT key=%s 目标未命中（漏登）：file=%s pattern=%s"
                                  % (key, rel_t, t["pattern"]))
                            faults += 1
                        continue
                    # W120（E-120-02 命中数锚）：实际命中数必须等于声明。
                    # 收窄 pattern（只捕获正确值、放过别处写坏的数字）会改变命中数
                    # —— 漏改 expect_hits 声明即在此必红。
                    if len(t_values) != t["expect_hits"]:
                        print("FAULT key=%s 目标命中数不符：file=%s 实际 %d != 声明 %d"
                              "（收窄 / 漏值嫌疑，W120 命中数锚）"
                              % (key, rel_t, len(t_values), t["expect_hits"]))
                        faults += 1
                        continue
                    for value in sorted(t_set - s_set):
                        print("MISMATCH key=%s file=%s got=%s expected∈{%s}"
                              % (key, rel_t, value, ",".join(s_sorted)))
                        mismatches += 1

    if faults:
        rc = 2
    elif mismatches:
        rc = 1
    else:
        rc = 0
    print("summary: wave=%s checks=%d targets=%d mismatches=%d faults=%d rc=%d"
          % (wave_label, checks_count, targets_count, mismatches, faults, rc))
    return rc


# ---------------------------------------------------------------------------
# W117 仓内正/负控自证（外审 E-117-09：旧负控依赖仓外拷贝树，外审无法按纸复跑）。
# 五个形态全部在临时树里构造并断言「退出码 + 输出子串」；任一不符 ⇒ rc=1。
# ---------------------------------------------------------------------------
def _selftest() -> int:
    import io
    import json
    import tempfile
    from contextlib import redirect_stdout

    def build(root, source_text, target_text, checks, source_name="g7_secretgate_w116.txt"):
        spec_dir = os.path.join(root, "evidence", "raw", "w116")
        os.makedirs(spec_dir, exist_ok=True)
        os.makedirs(os.path.join(root, "docs"), exist_ok=True)
        with open(os.path.join(spec_dir, "numbers.json"), "w", encoding="utf-8") as f:
            json.dump({"wave": "w116", "checks": checks}, f, ensure_ascii=False)
        with open(os.path.join(spec_dir, source_name), "w", encoding="utf-8") as f:
            f.write(source_text)
        with open(os.path.join(root, "docs", "w116-dispatch.md"), "w", encoding="utf-8") as f:
            f.write(target_text)

    scanned_check = {
        "key": "scanned",
        "source": "evidence/raw/w116/g7_secretgate_w116.txt",
        "pattern": r"scanned=(\d+)",
        "targets": [{"file": "docs/w116-dispatch.md", "pattern": r"scanned=(\d+)",
                     "expect_hits": 1}],
    }
    func_check = {
        "key": "func_cum",
        "source": "evidence/raw/w116/g9_funcshare_w116.txt",
        "pattern": r"累计 (\d+)/(\d+) = (\d+)%",
        "targets": [{"file": "docs/w116-dispatch.md",
                     "pattern": r"累计 (\d+)/(\d+) = (\d+)%", "expect_hits": 1}],
    }

    def run_case(title, setup, want_rc, want_sub, extra=()):
        with tempfile.TemporaryDirectory(prefix="nr-selftest-") as td:
            setup(td)
            buf = io.StringIO()
            with redirect_stdout(buf):
                rc = main(["--wave", "116", "--root", td] + list(extra))
            out = buf.getvalue()
        ok = rc == want_rc and (want_sub is None or want_sub in out)
        print("%-6s %-28s rc=%d（期望 %d）%s"
              % ("PASS" if ok else "FAIL", title, rc, want_rc,
                 "" if ok else "—— 输出缺 %r 或 rc 不符" % want_sub))
        return 0 if ok else 1

    fails = 0
    fails += run_case(
        "同值重复正控",
        lambda td: build(td, "scanned=1908\nscanned=1908\n", "scanned=1908\n",
                         [scanned_check]),
        0, "summary: wave=w116 checks=1 targets=1 mismatches=0 faults=0 rc=0")
    fails += run_case(
        "同值重复不算多值",
        lambda td: build(td, "scanned=1908\nscanned=1908\n", "scanned=1908\n",
                         [scanned_check]),
        0, None)
    # 上条还需断言输出无 FAULT：单独复核一次（同树重建代价可忽略）。
    with tempfile.TemporaryDirectory(prefix="nr-selftest-") as td:
        build(td, "scanned=1908\nscanned=1908\n", "scanned=1908\n", [scanned_check])
        buf = io.StringIO()
        with redirect_stdout(buf):
            main(["--wave", "116", "--root", td])
        if "FAULT" in buf.getvalue():
            print("FAIL   同值重复不算多值 —— 输出含 FAULT")
            fails += 1
    fails += run_case(
        "异值源 strict 必红",
        lambda td: build(td, "scanned=1908\nscanned=1910\n", "scanned=1908\n",
                         [scanned_check]),
        2, "源命中多值（strict-source）")
    fails += run_case(
        "比例篡改必红（元组）",
        lambda td: build(td, "累计 35/119 = 29%\n", "累计 35/119 = 99%\n",
                         [func_check], source_name="g9_funcshare_w116.txt"),
        1, "got=35.119.99")
    fails += run_case(
        "漏登 target 必红",
        lambda td: build(td, "scanned=1908\n", "这里没有该数字\n", [scanned_check]),
        2, "目标未命中（漏登）")
    fails += run_case(
        "覆盖锚 checks 不符必红",
        lambda td: build(td, "scanned=1908\n", "scanned=1908\n", [scanned_check]),
        2, "checks 数 1 != --expect-checks 2", extra=["--expect-checks", "2"])

    # W118（E-118-01 / M12′ 堵口）：覆盖面指纹锚两形态。
    # 等数量换靶（target 的 file 换成另一文件）时 checks/targets 数量锚全绿 ——
    # 指纹锚对 (key, file) 集合对账，换靶必红。
    swapped_check = {
        "key": "scanned",
        "source": "evidence/raw/w116/g7_secretgate_w116.txt",
        "pattern": r"scanned=(\d+)",
        "targets": [{"file": "docs/handoff-20261211-wave116.md",
                     "pattern": r"scanned=(\d+)", "expect_hits": 1}],
    }
    fails += run_case(
        "覆盖指纹正控",
        lambda td: build(td, "scanned=1908\n", "scanned=1908\n", [scanned_check]),
        0, None, extra=["--expect-spec-sha", _spec_fingerprint([scanned_check])])
    fails += run_case(
        "换靶必红（指纹不符）",
        lambda td: build(td, "scanned=1908\n", "scanned=1908\n", [swapped_check]),
        2, "覆盖面指纹不符",
        extra=["--expect-spec-sha", _spec_fingerprint([scanned_check])])

    # W119（E-119-05 / S1-3 堵口）：等数量**收窄 pattern** 必红 —— 被收窄的 pattern
    # 仍能命中正确值（数字对账本身通过），唯一可抓点是指纹（pattern 已纳入）。
    narrowed_check = {
        "key": "scanned",
        "source": "evidence/raw/w116/g7_secretgate_w116.txt",
        "pattern": r"scanned=(\d+)",
        "targets": [{"file": "docs/w116-dispatch.md",
                     "pattern": r"三路 0（scanned=(\d+)）", "expect_hits": 1}],
    }
    fails += run_case(
        "收窄 pattern 必红（指纹不符）",
        lambda td: build(td, "scanned=1908\n", "三路 0（scanned=1908）\n", [narrowed_check]),
        2, "覆盖面指纹不符",
        extra=["--expect-spec-sha", _spec_fingerprint([scanned_check])])

    # W120（E-120-02 / 呈主理人 P1-2 堵口）：命中数锚 —— 收窄 pattern 且**同笔重算
    # 指纹常量**（deliberate bump，设计允许的合法动作）时，若 expect_hits 声明仍按
    # 宽 pattern 的命中数记（本形态宽 pattern 应命中 2 处：正确值 + 别处写坏的值），
    # 收窄后实际命中 1 != 声明 2 ⇒ 必红。第 10 形态通过传入**收窄 spec 自身指纹**
    # 模拟「常量已同笔重算」，证明命中数锚不依赖指纹常量独立承重。
    # 边界（如实登记）：连 expect_hits 一起同笔自洽修改的完全收窄仍属
    # ⑩ attestation ⓒ 根，本锚不宣称闭合该形态。
    hits_narrowed_check = {
        "key": "scanned",
        "source": "evidence/raw/w116/g7_secretgate_w116.txt",
        "pattern": r"scanned=(\d+)",
        "targets": [{"file": "docs/w116-dispatch.md",
                     "pattern": r"三路 0（scanned=(\d+)）", "expect_hits": 2}],
    }
    fails += run_case(
        "收窄+bump漏改命中数必红",
        lambda td: build(td, "scanned=1908\n",
                         "三路 0（scanned=1908）\nscanned=9999\n", [hits_narrowed_check]),
        2, "目标命中数不符",
        extra=["--expect-spec-sha", _spec_fingerprint([hits_narrowed_check])])

    print("selftest: %d/10 形态符合预期" % (10 - fails))
    return 0 if fails == 0 else 1


if __name__ == "__main__":
    sys.exit(main())
