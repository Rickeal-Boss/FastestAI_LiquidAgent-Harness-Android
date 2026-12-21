#!/usr/bin/env python3
"""绿纸锚点机械校验（W82 / 外审 A-11）。

背景：本项目「重出绿纸后，说这张纸的话没跟」已连续四波复发（W79 字节口径、W80 四闸门 head、
W81 sha/bytes/head 三字段）。人眼抄写不可靠 ⇒ 本脚本对 docs/** 里登记的「绿纸四元组」
（证据路径 / git blob / 内容 sha256 / 字节数 / 纸内 head）逐件复算比对。

用法：
  python scripts/check-anchors.py            # 校验 docs/**，rc=0 全对 / 1 有错 / 2 故障
  python scripts/check-anchors.py --selftest # 用合成的历史错值自证「会响」

口径（与 .gitattributes / MANIFEST 纪律一致）：
  - blob id      = `git hash-object <file>`
  - 内容 sha256  = `git cat-file blob <blob> | sha256sum`（LF 归一后的 blob 内容，不是工作树字节）
  - 字节数       = `git cat-file -s <blob>`
  - 纸内 head    = blob 首行里的 `head = <sha40>`
  docs 里用 `…` 截断的前缀按前缀比对（≥8 位）。

本地工具：不进 CI、不新增 G 编号、不改任何证据字节。
"""
import os
import re
import subprocess
import sys

# W90（外审 P1-A 断根）：与 register_late_anchor.py 共用唯一的字节归一实现。
# W89 里本脚本无条件 CRLF→LF，register 只在 `text: set` 时归一 —— 两脚本对
# `.py`/`.log` 等 `text: auto` 文件算出不同 sha256（实测分叉）。
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import _anchor_bytes as AB

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

# 只校验**绿纸**（锚点制度的载体）。普通证据文件的字节数登记不属四元组制度，
# 拿它们当锚点会把它处的行数/统计误读成 bytes（首版实测 37 处误报）。
# `--all` 打开全证据路径模式（诊断用，不参与 rc 判定）。
PATH_RE = re.compile(r"`(evidence/raw/w\d+/verify_manifests_w\d+_final\.txt)`")
PATH_RE_ALL = re.compile(r"`(evidence/raw/w\d+/[A-Za-z0-9_.-]+\.txt)`")
BLOB_RE = re.compile(r"git blob\s*`([0-9a-f]{8,40})(?:…)?`")
SHA_RE = re.compile(r"内容 sha256\s*`([0-9a-f]{8,64})(?:…)?`")
# 只认 W74-W81 的登记形态：`**1766 B（LF blob 口径；…）**`
BYTES_RE = re.compile(r"(\d{2,7})\s*B（LF")
# W83（外审 P1-2 根因）：旧版要求 `head = `sha``（等号后紧跟反引号），而 docs 里
# W74–W82 的实际登记形态是 `` `head = sha` ``（反引号包住整个短语，14 处）或裸
# `head = sha40`（10 处）—— 两种都抓不到 ⇒ head 这一元在生产路径**零覆盖**，
# 而 --selftest 是手工喂 check_one（绕过本正则）⇒ 「自证会响」的是比对逻辑，
# 不是 docs 扫描路径。反引号改为**可选**，同时收两种形态；冒号形态（`head: sha`）
# 仍不命中（本仓无此登记形态，认了会掩盖笔误）。
HEAD_RE = re.compile(r"head\s*=\s*`?([0-9a-f]{8,40})(?:…)?`?")


def sh(cmd):
    return subprocess.run(cmd, cwd=ROOT, capture_output=True, text=True)


def git_blob_id(path):
    r = sh(["git", "hash-object", path])
    return r.stdout.strip() if r.returncode == 0 else None


def match_prefix(registered, actual, field):
    """docs 用 `…` 截断 ⇒ 前缀比对（≥8 位）；未截断时要求全长相等。"""
    if not registered or not actual:
        return False, "%s 缺失（登记=%r 实际=%r）" % (field, registered, actual)
    if len(registered) < len(actual):
        ok = actual.startswith(registered)
    else:
        ok = registered == actual
    if ok:
        return True, ""
    return False, "%s 不符：登记 %s / 实际 %s" % (field, registered[:40], actual[:40])


def check_one(path, blob_reg, sha_reg, bytes_reg, head_reg):
    """返回 (ok, msgs)。空字段跳过（只校验登记了的项）。"""
    msgs = []
    if not os.path.exists(os.path.join(ROOT, path)):
        return False, ["%s 不存在" % path]
    actual_blob = git_blob_id(path)
    if actual_blob is None:
        return False, ["%s git hash-object 失败（非 git 树？）" % path]
    if blob_reg:
        ok, m = match_prefix(blob_reg, actual_blob, "blob")
        if not ok:
            msgs.append(m)
    blob = actual_blob
    # W89（外审 P1 同型）：W88 加的回退链 `git show :<path>` 读的是 **index** ——
    # 与 hash-object（工作树口径）不同源，部分暂存时会静默假绿（登记 = index(v2)、
    # 工作树 = v3，check_one 仍 OK）。删除 index 回退，统一为工作树单源：
    # 校验对象 = 磁盘上被登记的那份字节；「已入仓但工作树已改」正确判红（漂移语义）。
    try:
        content = open(os.path.join(ROOT, path), "rb").read()
    except OSError:
        content = None
    if content is None:
        return False, ["%s 工作树读取失败" % path]
    # W90（外审 P1-A）：归一判定与 register_late_anchor.py 共用 _anchor_bytes ——
    # 绿纸是 .txt（text: set）故行为不变，但两脚本从此不可能再口径分叉。
    content = AB.normalize_bytes(path, content, root=ROOT)
    if sha_reg:
        import hashlib
        actual_sha = hashlib.sha256(content).hexdigest()
        ok, m = match_prefix(sha_reg, actual_sha, "sha256")
        if not ok:
            msgs.append(m)
    if bytes_reg:
        actual_size = len(content)
        if int(bytes_reg) != actual_size:
            msgs.append("bytes 不符：登记 %s B / 实际 %d B（LF blob 口径）" % (bytes_reg, actual_size))
    if head_reg:
        first = content.split(b"\n", 1)[0].decode("utf-8", "replace")
        m2 = re.search(r"head\s*=\s*([0-9a-f]{40})", first)
        actual_head = m2.group(1) if m2 else ""
        ok, m = match_prefix(head_reg, actual_head, "head")
        if not ok:
            msgs.append(m)
    return (len(msgs) == 0), msgs


def scan_docs(all_paths=False):
    """返回 [(docfile, path, blob, sha, bytes, head)]。"""
    out = []
    pat = PATH_RE_ALL if all_paths else PATH_RE
    docs_dir = os.path.join(ROOT, "docs")
    for dirpath, _dirs, files in os.walk(docs_dir):
        for fn in files:
            if not fn.endswith(".md"):
                continue
            full = os.path.join(dirpath, fn)
            text = open(full, encoding="utf-8", errors="replace").read()
            rel = os.path.relpath(full, ROOT)
            for m in pat.finditer(text):
                # 窗口 = 本路径之后到**段落边界**（空行）或下一个路径为止，取先到者。
                # 首版用固定 600 字符 ⇒ 越界撞到下一段的四元组，产生误报。
                rest = text[m.end():]
                nxt = pat.search(rest)
                para = re.split(r"\n\s*\n", rest, maxsplit=1)[0]
                window = para if (nxt is None or len(para) <= nxt.start()) else rest[: nxt.start()]
                blob = BLOB_RE.search(window)
                sha = SHA_RE.search(window)
                by = BYTES_RE.search(window)
                hd = HEAD_RE.search(window)
                out.append(
                    (
                        rel,
                        m.group(1),
                        blob.group(1) if blob else "",
                        sha.group(1) if sha else "",
                        by.group(1) if by else "",
                        hd.group(1) if hd else "",
                    )
                )
    return out


def selftest():
    """自证会响：三组历史错值（W79 字节口径 / W80 head / W81 三元组）必须全部判红。"""
    f = "evidence/raw/w81/verify_manifests_w81_final.txt"
    cases = [
        # W81 实际登记过的错值（CRLF 工作树口径 + 首版 head）
        ("W81 sha256(CRLF)", dict(path=f, blob_reg="", sha_reg="7d050645", bytes_reg="", head_reg="")),
        ("W81 bytes(CRLF 1864)", dict(path=f, blob_reg="", sha_reg="", bytes_reg="1864", head_reg="")),
        ("W81 head(首版 652b860)", dict(path=f, blob_reg="", sha_reg="", bytes_reg="", head_reg="652b8604")),
        # 正控：实际值必须通过
        ("W81 正控 sha256", dict(path=f, blob_reg="", sha_reg="c8d459fa", bytes_reg="", head_reg="")),
        ("W81 正控 bytes", dict(path=f, blob_reg="", sha_reg="", bytes_reg="1839", head_reg="")),
        ("W81 正控 head", dict(path=f, blob_reg="", sha_reg="", bytes_reg="", head_reg="0671896a")),
    ]
    fails = 0
    expect_red = {"W81 sha256(CRLF)", "W81 bytes(CRLF 1864)", "W81 head(首版 652b860)"}
    for name, kw in cases:
        ok, msgs = check_one(kw.pop("path"), kw["blob_reg"], kw["sha_reg"], kw["bytes_reg"], kw["head_reg"])
        should_red = name in expect_red
        if should_red and ok:
            print("SELF_FAULT %s: 期望判红却通过（判据不会响）" % name)
            fails += 1
        elif (not should_red) and (not ok):
            print("SELF_FAULT %s: 正控被判红（%s）" % (name, "; ".join(msgs)))
            fails += 1
        else:
            print("%s: %s" % ("RED(期望)" if should_red else "GREEN(期望)", name))

    # W83（外审 P1-2 根因）：上面六态全部**手工喂 check_one**，绕过 scan_docs 的正则。
    # 旧版 HEAD_RE 只认同反引号形态 ⇒ docs 里 24 处 head 登记一条都抓不到，而 selftest
    # 仍全绿 —— 「组件有测试但生产路径没被调用」的标准形态。此处补一态**真走 HEAD_RE**。
    head_cases = [
        # (文本, 期望抓到 / 期望抓不到)
        ("纸内 `head = 0671896a2832c9919ea6a7668a7692714bac214d`（取证时 HEAD）", True),
        ("纸内 head = 0671896a2832c9919ea6a7668a7692714bac214d（取证时 HEAD）", True),
        ("纸内 `head = 0671896a…`", True),
        ("纸内 head: 0671896a2832c9919ea6a7668a7692714bac214d", False),
        ("纸内 head = <non-git-tree>", False),
    ]
    for text, want_hit in head_cases:
        got = HEAD_RE.search(text)
        if want_hit and not got:
            print("SELF_FAULT head形态漏抓: %s" % text[:48])
            fails += 1
        elif (not want_hit) and got:
            print("SELF_FAULT head形态误抓: %s" % text[:48])
            fails += 1
        else:
            print("%s head形态: %s" % ("HIT(期望)" if want_hit else "NO-HIT(期望)", text[:48]))

    print("SELFTEST_FAILS=%d" % fails)
    return 0 if fails == 0 else 1


def main():
    if len(sys.argv) > 1 and sys.argv[1] == "--selftest":
        return selftest()
    all_paths = "--all" in sys.argv
    entries = scan_docs(all_paths)
    bad = 0
    checked = 0
    empty = 0
    for doc, path, blob, sha, by, hd in entries:
        if not (blob or sha or by or hd):
            empty += 1
            continue
        checked += 1
        ok, msgs = check_one(path, blob, sha, by, hd)
        # W85（外审 P2-5 / R1）：OK/MISMATCH 输出行 doc 路径归一为 POSIX `/`
        # （与 verify-manifests W76 展示层同型）；判定语义零变化 —— doc 只作
        # 定位提示用，校验对象是 path 指向的绿纸四元组。
        disp = doc.replace(os.sep, "/") if os.sep != "/" else doc
        if ok:
            print("OK   %s -> %s" % (disp, path))
        else:
            bad += 1
            for m in msgs:
                print("MISMATCH %s -> %s: %s" % (disp, path, m))
    # W84（外审 P2-2/P2-4 根因）：entries 旧口径 = scan_docs 返回总数，包含
    # 8+ 个「路径四元组全空」的登记形态（纯引用、无锚点值），被 continue 跳过
    # 却仍计入 summary ⇒ 「entries=26」与逐条 OK/MISMATCH 行数对不上，读者无法
    # 从 summary 复核实际校验面。改三元组：scanned=登记形态总数（口径不变、
    # 可与历史对照），checked=实际走 check_one 的条数（== OK+MISMATCH 行数），
    # empty=四元组全空跳过数。checked - (OK+MISMATCH) 必为 0 ⇒ 机器可对账。
    print("summary: scanned=%d checked=%d ok=%d mismatches=%d empty=%d"
          % (len(entries), checked, checked - bad, bad, empty))
    return 0 if bad == 0 else 1


if __name__ == "__main__":
    sys.exit(main())
