#!/usr/bin/env python3
"""后到件四元组登记与复核（W88 / W87 契约⑬ 断根）。

背景：W86 P1-1 / W87 P1-2 同型病根 —— 后到件（绿纸、终态 check-anchors）的
锚点靠人工手抄，抄错过格（W86 假锚 7cd9807f 实为 CRLF 工作树口径，LF blob
正确值 6b4b8339；W87 绿纸经 3 笔人工订正）。W87 交接 §八 ⑬ 只写了命令文本
没落代码，本脚本把四元组生成机械化：sha256 / bytes / blob / head / at 五项
均不经人手。

用法：
  python scripts/register_late_anchor.py <wave> <path>   # 登记（stdout 一行）
  python scripts/register_late_anchor.py --verify <wave> # 复核台账内登记行
  python scripts/register_late_anchor.py --verify-all    # 复核台账全部 late_anchor 行
  python scripts/register_late_anchor.py --check-runs <file>  # run id 登记复核

口径（与 check-anchors.py / MANIFEST 纪律一致）——W89 单源化（外审 P1）：
  - blob id      = `git hash-object --stdin`（对**同一份工作树字节**；先读一次字节，
                    再三算 —— blob/sha256/bytes 永远同源。W88 的「blob 走工作树、
                    sha/bytes 走 index」混合口径已废：`git show :<path>` 读的是 index，
                    部分暂存时会静默产出「blob 指 A、sha/bytes 指 B」的登记）
  - 内容 sha256  = sha256(同一份字节)（LF 归一由 .gitattributes clean 过滤保证）
  - 字节数       = len(同一份字节)
  - head         = `git rev-parse HEAD`（且必须是当前 HEAD 的祖先）
  - at           = `date -u`（UTC ISO 8601）

退出码：0 通过 / 1 判红（漂移 / 未登记 run / 脱敏命中）/ 2 故障。
本地工具 + CI step（--verify-all 并入 build.yml unit-tests 的 Verify step，W89 接入）。
"""
import argparse
import datetime
import os
import re
import subprocess
import sys

# W90（外审 P1-A 断根）：两脚本共用唯一的字节归一实现，杜绝口径分叉。
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import _anchor_bytes as AB

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

# 脱敏前置（防泄漏）：登记路径指向仓外绝对路径形态 ⇒ 拒登。
# 仓内相对路径（evidence/raw/...）合法；盘符 / UNC / 用户目录形态一律命中。
SENSITIVE_PATH_RE = re.compile(
    r"(?:^|[\"'\s])"
    r"(?:[A-Za-z]:[\\/]|\\\\[A-Za-z0-9_.-]+|\/c\/Users\/|\/d\/WBfil)"
)
PAT_RE = re.compile(r"(?:ghp_|github_pat_)[A-Za-z0-9_]{20,}")
# W131 实摔：GitHub run id 已越过 50 亿亿（50013534016），4 字头正则解析不到
# 新代 id ⇒ --check-runs 空输入 rc=2。拓宽为 4/5 字头（10–12 位不变）。
RUN_ID_RE = re.compile(r"\b([45][0-9]{9,11})\b")
LATE_LINE_RE = re.compile(
    r"late_anchor:\s*path=(\S+)\s+sha256=([0-9a-f]{64})\s+bytes=(\d+)\s+"
    r"blob=([0-9a-f]{40})\s+head=([0-9a-f]{40})\s+at=(\S+)\s*$",
    re.M,
)
# W90（呈主理人线 P0）：畸形登记行 fail-closed。
# 判据必须 key on `late_anchor` 行首形态（真实登记行），不能用裸词
# `late_anchor` 出现在行中（台账有 4 行散文提到该词，行中裸词会误判）。
# 行首锚定（`> late_anchor: ...`）比裸前缀更严，避免散文里引用格式串
# 被当作登记行误判。
#
# W91（W90 深度审查 P2 变体堵缝）：旧正则要求 `late_anchor:` 后紧跟 `path=`
# （冒号后允许空白），`path =`（等号前空格）/ `PATH=` 这类畸形变体会**两条正则
# 都不匹配 ⇒ 再次静默跳过**（与已修的缝同型、入口更窄）。放宽为
# `^\s*>?\s*late_anchor\b`：凡以该词起首的行都进 malformed 判定（宁可误报不可漏报）。
# 实测台账 11 行全匹配、行中裸词散文 0 误判（malformed=0）。
LATE_START_RE = re.compile(r"^\s*>?\s*late_anchor\b")


def malformed_late_lines(text):
    """返回 (行号, 原文)：以登记行形态起首但字段不完整的行（W90 fail-closed）。"""
    out = []
    for lineno, line in enumerate(text.splitlines(), 1):
        if LATE_START_RE.match(line) and not LATE_LINE_RE.search(line):
            out.append((lineno, line.strip()))
    return out


def sh(args):
    return subprocess.run(args, cwd=ROOT, capture_output=True, text=True)


def worktree_bytes(path, root=None):
    """读一次工作树字节并应用 git clean 过滤（单源）：blob / sha256 / bytes
    三算共用这一份。

    W89（外审 P1）根治「不同源」：W88 的实现 blob 取工作树（hash-object）、
    sha256/bytes 在 cat-file 失败后取 index（git show :path）—— 部分暂存时
    三项指向两个不同版本。现在只读工作树一次，全部字段从同一份字节算出。

    W90（外审 P1-A）：归一判定从本函数下沉到 `scripts/_anchor_bytes.py`
    共享模块（check-anchors.py 同步 import 同一份），修 W89 的
    `endswith("text: set")` 漏 `text: auto` 缺陷 —— .py/.log/.csv/无扩展名
    文件在 `.gitattributes` `* text=auto` 下 returning `auto`，git clean
    filter 会归一而旧实现不归一，两脚本对同一文件算出不同 sha256。
    """
    return AB.worktree_bytes(path, root=root or ROOT)


def git_blob_of_data(data):
    """对内存字节算 git blob id（--stdin 不落对象库，无悬空对象污染）。"""
    r = subprocess.run(["git", "hash-object", "--stdin"], cwd=ROOT,
                       input=data, capture_output=True)
    if r.returncode != 0:
        return None
    return r.stdout.decode("ascii", "replace").strip()


def head_sha():
    r = sh(["git", "rev-parse", "HEAD"])
    return r.stdout.strip() if r.returncode == 0 else None


def head_is_ancestor(head):
    """登记行里的 head 必须是当前 HEAD 的祖先（手写随机 40 hex 过不了）。"""
    r = subprocess.run(["git", "merge-base", "--is-ancestor", head, "HEAD"],
                       cwd=ROOT, capture_output=True)
    return r.returncode == 0


def now_utc():
    return datetime.datetime.now(datetime.timezone.utc).strftime(
        "%Y-%m-%dT%H:%M:%SZ")


def sensitive_scan(text):
    """返回命中的形态名列表（空 = 干净）。"""
    hits = []
    if SENSITIVE_PATH_RE.search(text):
        hits.append("SENSITIVE_PATH")
    if PAT_RE.search(text):
        hits.append("SENSITIVE_PAT")
    return hits


def quad_tuple(path):
    """计算四元组 (blob, sha256, bytes, head) —— 单源：同一份工作树字节三算。

    W89（外审 P1）：旧版 blob 走工作树、sha/bytes 可退到 index ⇒ 部分暂存时
    三项不同源。现改为读一次工作树字节，blob/sha256/bytes 全部由这一份算出；
    「已入仓但工作树已改」的场景天然检出为漂移（正确语义）。
    """
    data = worktree_bytes(path)
    blob = git_blob_of_data(data)
    if blob is None:
        raise RuntimeError("git hash-object --stdin 失败（非 git 树？）：%s" % path)
    import hashlib
    sha = hashlib.sha256(data).hexdigest()
    return blob, sha, len(data), head_sha()


def cmd_register(wave, path):
    # 脱敏前置：先扫输入路径自身，再扫将输出的登记行（防自指递归）。
    hits = sensitive_scan(path)
    if hits:
        print("RED %s：登记路径命中脱敏形态，拒登" % ",".join(hits))
        return 1
    # W89（外审 P3）：POSIX 绝对路径 / 仓外逃逸一律拒登 ——
    # SENSITIVE_PATH_RE 只挡 Windows 盘符/UNC 形态，/etc/x 这类 POSIX 绝对
    # 路径会经 os.path.join 原样穿透（外审实跑 rc=0 放行坐实）。
    if os.path.isabs(path):
        print("RED ABSOLUTE_PATH：登记路径为绝对路径，拒登（须为仓内相对路径）")
        return 1
    full = os.path.realpath(os.path.join(ROOT, path))
    root_real = os.path.realpath(ROOT)
    try:
        if os.path.commonpath([full, root_real]) != root_real:
            print("RED PATH_ESCAPE：登记路径逃逸出仓库根，拒登")
            return 1
    except ValueError:
        print("RED PATH_ESCAPE：登记路径跨盘/不可比，拒登")
        return 1
    if not os.path.isfile(full):
        print("FAULT：文件不存在：%s" % path)
        return 2
    # W89（外审 P3）：wave 参数此前完全未使用（登记 w85 路径传 88 照打）——
    # 现在强制路径前缀 evidence/raw/w<wave>/，防「行贴进任意段」。
    # W90（呈主理人线 P2）：先归一化再判前缀，堵 `evidence/raw/w89/../w88/x`
    # 这类纯字符串 startswith 放行的跨段登记（实测 rc=0 放行）。
    norm_path = os.path.normpath(path).replace(os.sep, "/")
    if ".." in path.replace(os.sep, "/").split("/") or \
            not norm_path.startswith("evidence/raw/w%d/" % wave):
        print("RED WAVE_MISMATCH：路径（归一化后）不在 evidence/raw/w%d/ 下或含 .. 分量，拒登" % wave)
        return 1
    try:
        blob, sha, nbytes, head = quad_tuple(path)
    except RuntimeError as e:
        print("FAULT：%s" % e)
        return 2
    at = now_utc()
    line = ("late_anchor: path=%s sha256=%s bytes=%d blob=%s head=%s at=%s"
            % (path, sha, nbytes, blob, head, at))
    hits = sensitive_scan(line)
    if hits:
        print("RED %s：登记行命中脱敏形态，拒登" % ",".join(hits))
        return 1
    print(line)
    return 0


def ledger_wave_text(wave):
    """取台账中 `### W<n> 段` 到下一个 `### W` 之间的文本。"""
    ledger = os.path.join(ROOT, "docs", "06-deferred-ledger.md")
    if not os.path.exists(ledger):
        return None
    with open(ledger, encoding="utf-8") as f:
        text = f.read()
    m = re.search(r"^### W%d 段.*?$(.*?)^### W\d+ 段" % wave,
                  text, re.S | re.M)
    if m:
        return m.group(1)
    # 末段（无后继段头）
    m = re.search(r"^### W%d 段.*?$(.*)\Z" % wave, text, re.S | re.M)
    return m.group(1) if m else ""


def ledger_all_late_lines():
    """全台账所有 late_anchor 行（--verify-all 用）。

    W89 接入 CI：W88 的「断根」只断了「值的计算」，--verify 是否有人跑、
    结果是否入仓仍靠人记得 —— 现在并入 build.yml unit-tests job，
    台账任一登记行漂移 ⇒ Build 红。
    """
    ledger = os.path.join(ROOT, "docs", "06-deferred-ledger.md")
    if not os.path.exists(ledger):
        return None, None
    with open(ledger, encoding="utf-8") as f:
        text = f.read()
    rows = []
    for lineno, line in enumerate(text.splitlines(), 1):
        m = LATE_LINE_RE.search(line)
        if m:
            rows.append((lineno,) + m.groups())
    return rows, text


def _verify_rows(rows, label, malformed=()):
    """逐行复核 late_anchor 行。返回 (rc, ok, bad)。

    W90（呈主理人线 P0）：畸形行（以登记形态起首但字段不完整）计入 bad，
    不再静默跳过 —— 否则删一个字段即可让 CI 的 --verify-all 假绿放行。
    """
    bad = 0
    for lineno, excerpt in malformed:
        print("BAD  L%d MALFORMED 畸形登记行（字段不全，拒绝静默跳过）：%s"
              % (lineno, excerpt[:100]))
        bad += 1
    for row in rows:
        if len(row) == 7:
            lineno, path, sha_reg, bytes_reg, blob_reg, head_reg, at_reg = row
            where = "L%d" % lineno
        else:
            path, sha_reg, bytes_reg, blob_reg, head_reg, at_reg = row
            where = path
        if not re.fullmatch(r"[0-9a-f]{40}", head_reg) or \
                not re.match(r"\d{4}-\d{2}-\d{2}T", at_reg):
            print("BAD  %s %s head/at 格式非法" % (where, path))
            bad += 1
            continue
        # W89（外审 P3）：head 只验格式挡不住手写随机 40 hex ——
        # 必须 merge-base --is-ancestor 通过（fake head 判红）。
        if not head_is_ancestor(head_reg):
            print("BAD  %s %s head 非当前 HEAD 祖先（手写/漂移？）" % (where, path))
            bad += 1
            continue
        if not os.path.exists(os.path.join(ROOT, path)):
            print("BAD  %s %s 不存在" % (where, path))
            bad += 1
            continue
        try:
            blob, sha, nbytes, _ = quad_tuple(path)
        except RuntimeError as e:
            print("FAULT：%s" % e)
            return 2, 0, 1
        drift = []
        if sha != sha_reg:
            drift.append("sha256 登记=%s 实际=%s" % (sha_reg, sha))
        if nbytes != int(bytes_reg):
            drift.append("bytes 登记=%s 实际=%d" % (bytes_reg, nbytes))
        if blob != blob_reg:
            drift.append("blob 登记=%s 实际=%s" % (blob_reg, blob))
        if drift:
            print("DRIFT %s %s %s" % (where, path, "; ".join(drift)))
            bad += 1
        else:
            print("OK   %s" % path)
    rc = 1 if bad else 0
    print("summary: %s rows=%d ok=%d bad=%d rc=%d"
          % (label, len(rows), len(rows) - bad, bad, rc))
    return rc, len(rows) - bad, bad


def cmd_verify(wave):
    seg = ledger_wave_text(wave)
    if seg is None:
        print("FAULT：台账不存在")
        return 2
    rows = LATE_LINE_RE.findall(seg)
    malformed = malformed_late_lines(seg)
    if not rows and not malformed:
        # 合法态：不是每波都有后到件（NO_LATE_ANCHOR_ROWS 不判红）。
        print("summary: wave=%d late_anchor_rows=0 NO_LATE_ANCHOR_ROWS rc=0"
              % wave)
        return 0
    rc, ok, bad = _verify_rows(rows, "wave=%d" % wave, malformed)
    return rc


def cmd_verify_all():
    """全台账复核（W89 接 CI）：任何波次的任何登记行漂移 ⇒ rc=1。

    W90（呈主理人线 P0）：畸形行（以登记形态起首但字段不全）同样判红，
    消除「改坏一个字段 → 该行被 LATE_LINE_RE 忽略 → 静默假绿」的缝。
    """
    rows, text = ledger_all_late_lines()
    if rows is None:
        print("FAULT：台账不存在")
        return 2
    malformed = malformed_late_lines(text)
    if not rows and not malformed:
        print("summary: all waves late_anchor_rows=0 NO_LATE_ANCHOR_ROWS rc=0")
        return 0
    rc, ok, bad = _verify_rows(rows, "all", malformed)
    return rc


def cmd_check_runs(file_path):
    if not os.path.exists(file_path):
        print("FAULT：文件不存在：%s" % file_path)
        return 2
    with open(file_path, encoding="utf-8", errors="replace") as f:
        text = f.read()
    ids = sorted(set(RUN_ID_RE.findall(text)))
    if not ids:
        # W103（ⓒ 钩子兑现）：空输入不再静默绿 —— 输入不含任何 run id 时，要么生产者
        #（gen-ci-runs）本应 FAULT、要么喂错了文件；两种都不该放行。上游 gen-ci-runs 对
        # 「本波 head 0 匹配」判 FAULT，本兜底保证「空输入 ⇒ 链上必有非零 rc」。
        print("FAULT：输入文件不含任何 run id（空输入 ⇒ 按故障处理，不放行）")
        return 2
    # W89（外审 P2）：输入文件自身若在 docs/ 下，grep 必然命中它自己 ——
    # 「id 在文件里、文件在 docs 里 ⇒ id 在 docs 里」是循环论证。排除自身。
    docs = os.path.join(ROOT, "docs")
    exclude = os.path.basename(os.path.abspath(file_path))
    unregistered = []
    for rid in ids:
        # W93（呈主理人线 P2-1）：判定口径从「docs 任意文本提及」收紧为
        # **表内登记行**（`| <rid> | ...`）或台账 late_anchor 行。理由：散文里
        # 顺带一提的 run id 在 W92 把一条未进 §七 表的 run 判成了「已登记」——
        # 那正是我们要抓的漏行。宁可多红一次也不放行。
        pattern = "^[|][[:space:]]*`?" + rid + "`?[[:space:]]*[|]|^[>]?[[:space:]]*late_anchor:.*" + rid
        r = subprocess.run(
            ["grep", "-rEq", "--exclude=" + exclude, pattern, docs],
            capture_output=True, text=True)
        if r.returncode >= 2:
            # 故障不得被当成「未登记」放行或误判：显式 rc=2（W93）。
            print("FAULT：grep 失败 rc=%d rid=%s" % (r.returncode, rid))
            return 2
        if r.returncode != 0:
            unregistered.append(rid)
    for rid in unregistered:
        print("UNREGISTERED_RUN %s" % rid)
    print("summary: run_ids=%d unregistered=%d rc=%d"
          % (len(ids), len(unregistered), 1 if unregistered else 0))
    return 1 if unregistered else 0


def main():
    ap = argparse.ArgumentParser(description="后到件四元组登记与复核（W88 / W89 硬化）")
    ap.add_argument("wave", nargs="?", type=int, help="波次号（登记模式）")
    ap.add_argument("path", nargs="?", help="仓内相对路径（登记模式）")
    ap.add_argument("--verify", type=int, metavar="WAVE",
                    help="复核台账内该波 late_anchor 行")
    ap.add_argument("--verify-all", action="store_true",
                    help="复核台账全部 late_anchor 行（CI step，W89 接入）")
    ap.add_argument("--check-runs", metavar="FILE",
                    help="复核文本内 run id 是否已在 docs/ 表内登记（排除输入自身；W93 收紧）")
    args = ap.parse_args()
    if args.verify is not None:
        return cmd_verify(args.verify)
    if args.verify_all:
        return cmd_verify_all()
    if args.check_runs is not None:
        return cmd_check_runs(args.check_runs)
    if args.wave is None or args.path is None:
        ap.print_usage()
        return 2
    return cmd_register(args.wave, args.path)


if __name__ == "__main__":
    sys.exit(main())