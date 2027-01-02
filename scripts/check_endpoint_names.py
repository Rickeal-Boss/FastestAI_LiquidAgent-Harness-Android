#!/usr/bin/env python3
"""端点标识（型号名 / 厂商名）形态门禁 —— 「零回灌」从人自证变成机器判据。

## 为什么需要（W91 P0，四份 W90 外审收敛）

W89 已按 A 方案把 w87 冻结件里的端点型号名 redact 成代称；W90 的新写文本又把
型号名写回（实盘 20 个 token / 10 行 / 4 文件，另含端点 4 的型号名与 provider 缩写），
并在同一句话里声明「端点标识零回灌」。当时的门禁（`w46-local-secret-gate.sh` 三路
+ CI 3b-ext）只认本机路径 / 设备标识 / PAT 形态，**型号名不在任何自动判据里** ——
门禁全绿与实物污染并存。本脚本补上这一类：tracked 全树逐行扫词面，凡**未登记**行判红。

## 判据语义（行级 **双键** 白名单，不是文件级）

- 词面表见 `_WORDS`（**分段拼装**：本脚本自身是 tracked 文件，写连续字面会自命中）。
- 白名单 = `scripts/fixtures/w91-endpoint-name-legacy-lines.txt`，每行
  `<sha256>  <path>` 双键（W48→W49 同型教训：单键只校验内容 ⇒「历史行复制到
  全新路径」会被静默豁免；双键要求「同一行内容 AND 同一文件路径」同时命中）：
  - 台账每波追加新段 ⇒ 新段里写型号名判红，历史段不受影响（行级豁免的意义）；
  - 历史文件被改写任何一行 ⇒ 该行哈希变化 ⇒ 照常判红；
  - 历史行搬到新文件 ⇒ 路径不匹配 ⇒ 判红（新文档不得引用型号字面）。
- 白名单只允许在「确认是历史段」时由 `--rebuild-book` 重建并经人工审阅提交；
  正常开发不需要动它。`--rebuild-book` 是**一键豁免旁路**（任何新污染在重建时都会
  被收进册），只能靠人工审 diff + 提交说明拦截 —— 如实登记为制度边界。
- 输出只打 `path:line` 与形态名，**绝不回显命中行内容** —— 内容本身就是被禁字面。
- 空命中语义：`scanned==0`（非仓 / git 故障）判**故障 rc=2**，不静默放行；
  白名单缺失/为空同样 rc=2。词表每条都有正向控制（见 `--selftest`）。

## 用法

  python scripts/check_endpoint_names.py                # tracked 全树（CI 同口径）
  python scripts/check_endpoint_names.py --scope local  # tracked + untracked（本地提交前）
  python scripts/check_endpoint_names.py --selftest     # 逐词正控 + 注入必红/移除回绿
  python scripts/check_endpoint_names.py --rebuild-book # 重建行级双键白名单（人工审阅后提交）

退出码：0 通过 / 1 判红 / 2 故障。

## 最低版本：Python ≥ 3.11（W92 外审 P2-3 补声明）

`_WORDS` 里「裸 provider 缩写」一条用 `(?-i:...)` 在**组内**关闭外层 `(?i:)` 的
大小写不敏感 —— 组内 `-i` 标志是 Python 3.11 才支持的语法。3.10 及更早会在
`re.compile` 抛 `re.error` ⇒ 本脚本 rc=2（故障不放行，不会假绿），但排障信息会
指向正则而不是版本。CI runner 与开发机均为 3.11+；低于此版本请先升级。

## 射程边界（W221 登记，W220 外审 P1-1 第二优先）

- `_WORDS` 是**封闭枚举**（W91 按 W90 当时泄漏过的词面逐一补出）。**未登记的厂商 /
  型号名不在射程** —— 换一家新厂商写真名，本判据结构性零灵敏度（W220 实测：3 文件
  4 行污染与 CI 双绿并存，同 W90 型）。新词面入表 = 改判据射程，须用户字面批准
  （入表会让现有含该词面的历史行立刻判红，连锁回改 / 白名单）。
- 白名单正常路径只有 `--rebuild-book`；**改写含词面的历史行时允许手工补键**（W220
  先例：15 行销账改行后哈希更新 +3 键），须逐键人工审 diff（路径 + 内容双键）并在
  提交信息 / handoff 登记「未走 --rebuild-book 的理由」（避免全册重建把新污染一并
  收进册）。
"""
import argparse
import hashlib
import os
import re
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
BOOK = os.path.join(ROOT, "scripts", "fixtures", "w91-endpoint-name-legacy-lines.txt")

# 词面表：运行时拼装（脚本是 tracked 文件；连续字面会被自己的扫描判红）。
# 覆盖：三个对话模型名 / 一个视觉长窗模型名 / 两个厂商名 / 一个 provider 缩写 /
# 一个非对话模型名 + 端点 4 的 provider 缩写。`bolt` 前后排除 `-`/`_`：
# 探针哨兵（PROBE-XXX / TOOL-XXX）里的该子串不是端点标识，不得误报。
# W225 增第二个厂商名（W220/W221 实证泄漏，用户字面批准扩表）：`[ _-]?` 吸收
# 大小写 / 下划线 / 连字符变体；型号后缀 `-6.8-…` 里 `-` 不在 _E 排除集，直接命中。
_B = r"(?<![A-Za-z0-9])"   # 词边界（前）
_E = r"(?![A-Za-z0-9])"    # 词边界（后）
_WORDS = [
    _B + "nano" + "[ -]?omni" + _E,
    _B + "light" + "ning" + _E,
    r"(?<![A-Za-z0-9_-])bo" + "lt(?![A-Za-z0-9_-])",
    _B + "super[- ]?vl" + _E,
    _B + "nemo" + "tron" + _E,
    _B + "nvi" + "dia" + _E,
    r"(?<![A-Za-z0-9_-])nv" + "-[a-z0-9]" + _E,
    # provider 缩写：**区分大小写**（裸小写 nv 是变量名常见形态，不能误报）。
    # 外层 (?i:) 不作用于本组（W91 审查 P2-1）。
    r"(?-i:(?<![A-Za-z0-9_-])NV(?![A-Za-z0-9_-]))",
    _B + "dots[- ]?3" + _E,
    _B + "open[ -]?router" + _E,
    # W225 增：厂商词面，分段拼装同款（词边界内联 _B/_E）。
    _B + "sense" + "[ _-]?" + "nova" + _E,
]
# 词边界在词条内联（bolt / 裸 provider 缩写另有 `-`/`_` 排除：探针哨兵不是端点标识）。
PATTERN = re.compile(r"(?i:" + "|".join(_WORDS) + r")")

# 分组名（只用于输出，不含字面）。
FORM_NAMES = ("model-name-or-vendor",)


def git(args):
    return subprocess.run(["git"] + args, cwd=ROOT, capture_output=True, text=True)


def _skip_untracked(path):
    """判据自身实现件 + IDE/agent 会话状态不进扫描。

    - 本脚本与白名单册：判据实现与其 fixture 必须**排除在自己之外**（册的 path 列
      天然含模型名文件名；脚本的 selftest 含拆分探针）。二者由
      `scripts/tests/test_check_endpoint_names.py` 的「无连续字面」用例单独守护。
    - `.workbuddy/`：会话状态目录（未 ignore），不是源码面。
    """
    p = path.replace("\\", "/")
    return p in ("scripts/check_endpoint_names.py",
                 "scripts/fixtures/w91-endpoint-name-legacy-lines.txt") \
        or p.startswith(".workbuddy/") or p.startswith(".git/")


def tracked_files():
    r = git(["ls-files", "-z"])
    if r.returncode != 0:
        raise RuntimeError("git ls-files rc=%d" % r.returncode)
    return [p for p in r.stdout.split("\0") if p]


def untracked_files():
    r = git(["ls-files", "--others", "--exclude-standard", "-z"])
    if r.returncode != 0:
        raise RuntimeError("git ls-files --others rc=%d" % r.returncode)
    return [p for p in r.stdout.split("\0") if p and not _skip_untracked(p)]


def _rel(path):
    """安全相对路径：跨盘（Windows 不同挂载）时 relpath 抛 ValueError ⇒ 退回原样。

    W92 实测：测试把 BOOK 指到临时目录（C:）而仓在 D:，`os.path.relpath` 直接抛
    `ValueError: path is on mount 'C:', start on mount 'D:'` —— 输出路径不该让门禁崩。
    """
    try:
        return os.path.relpath(path, ROOT)
    except ValueError:
        return path


def line_sha(line):
    """行级白名单键之一：LF 归一的整行内容（去行尾 \\r / \\n）。"""
    return hashlib.sha256(line.encode("utf-8", "replace")).hexdigest()


def load_book(path=None):
    """返回 {(sha256, 相对路径)} 双键集合。path 缺省读模块级 BOOK（可被测试替换）。"""
    if path is None:
        path = BOOK
    book = set()
    if not os.path.exists(path):
        return book
    with open(path, encoding="utf-8") as f:
        for raw in f:
            s = raw.rstrip("\r\n")
            if not s.strip() or s.lstrip().startswith("#"):
                continue
            m = re.match(r"^([0-9a-f]{64})  (.+)$", s)
            if m:
                book.add((m.group(1), m.group(2)))
    return book


def read_lines(path):
    """读工作树文件为行列表；二进制（前 8KB 含 NUL）返回 None。"""
    full = os.path.join(ROOT, path)
    try:
        with open(full, "rb") as f:
            data = f.read()
    except OSError:
        return None
    if b"\0" in data[:8192]:
        return None
    return data.decode("utf-8", "replace").splitlines()


def scan(paths, book):
    """逐行扫描。返回 (unregistered, legacy_hits, scanned_files)。

    unregistered: [(path, lineno)] —— 只带位置，不带内容。
    双键匹配：同一行内容哈希 AND 同一相对路径都命中才豁免。
    """
    unregistered = []
    legacy = 0
    scanned = 0
    for p in paths:
        if _skip_untracked(p):
            continue
        lines = read_lines(p)
        if lines is None:
            continue
        scanned += 1
        for i, line in enumerate(lines, 1):
            if not PATTERN.search(line):
                continue
            if (line_sha(line), p) in book:
                legacy += 1
            else:
                unregistered.append((p, i))
    return unregistered, legacy, scanned


def print_result(unregistered, legacy, scanned):
    for p, i in unregistered:
        print("ENDPOINT_NAME_HIT %s:%d form=%s" % (p, i, FORM_NAMES[0]))
    rc = 1 if unregistered else 0
    print("summary: scanned=%d legacy_exempt=%d unregistered=%d rc=%d"
          % (scanned, legacy, len(unregistered), rc))
    return rc


def cmd_scan(scope):
    book = load_book()
    if not book:
        print("FAULT: 行级白名单缺失或为空 —— 判据未行使即放行视为故障：%s"
              % _rel(BOOK))
        return 2
    files = tracked_files()
    if scope == "local":
        files += untracked_files()
    if not files:
        # 非 git 树 / 枚举故障：没有文件可扫不等于干净。
        print("FAULT: 待扫文件为 0（非 git 树或 git ls-files 故障），拒绝放行")
        return 2
    unregistered, legacy, scanned = scan(files, book)
    if scanned == 0:
        # 文件都在但一个都没读成（全二进制 / 权限故障）⇒ 判据未行使，同样不放行。
        print("FAULT: 实际可扫描文件为 0（判据未行使），拒绝放行")
        return 2
    return print_result(unregistered, legacy, scanned)


def cmd_rebuild_book(allow_new=None):
    """重建行级双键白名单：把当前全树**所有**命中行的 (哈希, 路径) 写册。

    W92（外审 P2「一键豁免旁路」）：重建时必须显式声明「新增了多少键」——
    `--allow-new N` 与实算 `新增键数` 不符 ⇒ rc=2 拒绝写册。

    为什么是「新增键」而不是「新增行」：同一行搬到新路径 = 新增一个双键（旧键仍在册），
    这正是要拦的形态（W48→W49 同型：历史行复制到新文件被静默豁免）。
    改写既有行 = 旧键消失 + 新键出现 ⇒ 也计入新增。

    制度边界仍在（本脚本无法判断「这个新增键是不是历史段」），但旁路从
    「一键全收」收窄成「必须报数、数不对就红」—— 人工审 diff 时有了机器对账锚。
    """
    files = tracked_files()
    old = load_book()
    keys = set()
    counted = 0
    for p in files:
        if _skip_untracked(p):
            continue
        lines = read_lines(p)
        if lines is None:
            continue
        for line in lines:
            if PATTERN.search(line):
                keys.add((line_sha(line), p))
                counted += 1
    new_keys = keys - old
    if allow_new is None:
        print("FAULT：重建必须显式声明新增键数 —— 加 --allow-new N（N = 新增双键数）。"
              "实算新增 %d 个。" % len(new_keys))
        return 2
    if allow_new != len(new_keys):
        print("FAULT：--allow-new %d 与实算新增 %d 不符 —— 拒绝写册（先人工审 diff 再改声明）"
              % (allow_new, len(new_keys)))
        return 2
    os.makedirs(os.path.dirname(BOOK), exist_ok=True)
    with open(BOOK, "w", encoding="utf-8", newline="\n") as f:
        f.write("# 端点标识行级双键白名单（W91）—— <sha256>  <path>，两键同中才豁免。\n")
        f.write("# 只允许登记历史段；新写正文一律用代称（端点 1/2/3）。\n")
        f.write("# 重建：python scripts/check_endpoint_names.py --rebuild-book --allow-new N（diff 必须人工审阅）\n")
        for h, p in sorted(keys):
            f.write("%s  %s\n" % (h, p))
    print("wrote %s (%d unique line-path keys / %d hit lines / +%d new keys)"
          % (_rel(BOOK), len(keys), counted, len(new_keys)))
    return 0


def cmd_selftest():
    """判据自证：逐词正控 + 语义层 + 注入必红 / 移除回绿（端到端）。"""
    fails = 0

    # 逐词正控：每个词条各造一条应命中探针（词条被删/写错 ⇒ 本状态必红）。
    word_probes = [
        "endpoint " + "nano" + " omni 30b",
        "endpoint " + "light" + "ning",
        "endpoint " + "bo" + "lt e4b",
        "endpoint super" + "-vl 1m",
        "endpoint " + "nemo" + "tron",
        "provider " + "nvi" + "dia",
        "endpoint " + "nv" + "-1",
        "endpoint NV only",
        "endpoint dots" + "-3 note",
        "endpoint open" + "router",
        "endpoint " + "sense" + "nova" + "-6.8",
    ]
    if len(word_probes) != len(_WORDS):
        # 条数对账（W225，W224 条数宣称机器对账惯例）：词条与正控探针须一一对应，
        # 加词条忘补探针 ⇒ 本条 SELF_FAULT 判红（否则 selftest 仍绿＝假绿）。
        print("SELF_FAULT: word_probes=%d 与 _WORDS=%d 不等（词条与正控须一一对应）"
              % (len(word_probes), len(_WORDS)))
        fails += 1
    for i, probe in enumerate(word_probes, 1):
        if not PATTERN.search(probe):
            print("SELF_FAULT: 词条正向控制 %d 未命中" % i)
            fails += 1

    # 词边界/哨兵负控：探针哨兵与普通单词不得命中。
    for neg in ("PROBE-" + "BOLT" + "-8R1T", "TOOL-" + "BOLT", "thunder" + "bo" + "lt", "unlight" + "ning", "sens" + "ing"):
        if PATTERN.search(neg):
            print("SELF_FAULT: 负控被误命中（%s）" % neg[:12])
            fails += 1

    # 语义层（真实端到端）：同一行写 p1/p2 两文件，册只登 p1 ⇒
    # p1 豁免、p2 必红（双键真判据；单键退化时本步会红 —— W91 审查 P1-3）。
    probe_line = "endpoint " + "nano" + " omni under test"
    tmpdir = os.path.join(ROOT, "_ep_selftest")
    p1 = os.path.join(tmpdir, "p1.txt")
    p2 = os.path.join(tmpdir, "p2.txt")
    rel1 = os.path.relpath(p1, ROOT).replace(os.sep, "/")
    rel2 = os.path.relpath(p2, ROOT).replace(os.sep, "/")
    try:
        os.makedirs(tmpdir, exist_ok=True)
        for p in (p1, p2):
            with open(p, "w", encoding="utf-8", newline="\n") as f:
                f.write(probe_line + "\n")
        fake_book = {(line_sha(probe_line), rel1)}
        u1, l1, _ = scan([rel1], fake_book)
        u2, l2, _ = scan([rel2], fake_book)
        if u1 or l1 != 1:
            print("SELF_FAULT: 在册文件未豁免"); fails += 1
        if len(u2) != 1 or l2 != 0:
            print("SELF_FAULT: 同内容新路径未判红（双键退化？）"); fails += 1
        if (line_sha(probe_line), "docs/other.txt") in fake_book:
            print("SELF_FAULT: 双键键值不稳定"); fails += 1
    finally:
        for p in (p1, p2):
            try:
                if os.path.exists(p):
                    os.remove(p)
            except OSError:
                pass
        try:
            os.rmdir(tmpdir)
        except OSError:
            pass

    # 端到端：仓库根建未 tracked 探针（不在 ignore 内 ⇒ local 路可见）。
    probe_dir = os.path.join(ROOT, "_ep_selftest")
    probe = os.path.join(probe_dir, "probe.txt")
    try:
        os.makedirs(probe_dir, exist_ok=True)
        with open(probe, "w", encoding="utf-8", newline="\n") as f:
            f.write(probe_line + "\n")
        files = [os.path.relpath(probe, ROOT).replace(os.sep, "/")]
        unregistered, legacy, scanned = scan(files, load_book())
        if not unregistered:
            print("SELF_FAULT: 注入探针未判红"); fails += 1
        else:
            print("RED endpoint-name probe seen: %s:%d" % unregistered[0])
        if legacy != 0:
            print("SELF_FAULT: 注入探针被误豁免"); fails += 1
        os.remove(probe)
        unregistered2, _, _ = scan(files, load_book())
        if unregistered2:
            print("SELF_FAULT: 移除探针后仍判红"); fails += 1
        else:
            print("probe removed: GREEN")
    finally:
        try:
            if os.path.exists(probe):
                os.remove(probe)
            os.rmdir(probe_dir)
        except OSError:
            pass

    print("SELFTEST_FAILS=%d" % fails)
    if fails:
        print("SELFTEST RESULT: RED")
        return 1
    print("SELFTEST RESULT: GREEN")
    return 0


def main():
    ap = argparse.ArgumentParser(description="端点标识形态门禁（W91）")
    ap.add_argument("--scope", choices=["tracked", "local"], default="tracked")
    ap.add_argument("--selftest", action="store_true")
    ap.add_argument("--rebuild-book", action="store_true")
    ap.add_argument("--allow-new", type=int, default=None, metavar="N",
                    help="重建时显式声明新增双键数（W92）；与实算不符 ⇒ rc=2")
    args = ap.parse_args()
    if args.selftest:
        return cmd_selftest()
    if args.rebuild_book:
        return cmd_rebuild_book(args.allow_new)
    try:
        return cmd_scan(args.scope)
    except RuntimeError as e:
        print("FAULT: %s" % e)
        return 2


if __name__ == "__main__":
    sys.exit(main())
