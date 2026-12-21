#!/usr/bin/env python3
"""锚点字节口径共享实现（W90 外审 P1-A 断根）。

W89 把四元组改成「工作树单源」后，register_late_anchor.py 与 check-anchors.py
各自写了一份 CRLF→LF 归一逻辑，口径分叉：
  - register 只在 `git check-attr text` == `set` 时归一；
  - check-anchors 无条件归一。

`.gitattributes` 首行 `* text=auto` ⇒ `.py` / `.log` / `.csv` / 无扩展名文件
的 check-attr 返回 `auto`，git clean filter 会归一而 register 不归一 ⇒
同一份 CRLF 文件两脚本算出不同 sha256（实测 CRLF `.log`：register 6 B vs
check-anchors 4 B）。当前 10 个 late_anchor 全是 `.txt`（`set`）故侥幸未中招，
下一波登记一个 `.py`/`.log` 锚点即触发永久假红。

本模块提供唯一权威实现，两脚本 import 使用：
  - text ∈ {set, auto} ⇒ CRLF→LF（对齐 git clean filter 行为）；
  - text ∈ {unset, unspecified}（binary / 显式 -text）⇒ 原始字节，不归一。

root 参数允许测试把 ROOT patch 到临时仓（W89 QuadSameSourceTests 依赖此行为）。
"""
import os
import subprocess

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def normalize_bytes(path, data, root=None):
    """按 .gitattributes 的 text 属性归一字节（对齐 git clean filter）。"""
    r = subprocess.run(
        ["git", "check-attr", "text", "--", path],
        cwd=root or ROOT, capture_output=True, text=True)
    attr = r.stdout.strip() if r.returncode == 0 else ""
    if attr.endswith(": set") or attr.endswith(": auto"):
        return data.replace(b"\r\n", b"\n")
    return data


def worktree_bytes(path, root=None):
    """读工作树字节一次并按 clean 过滤口径归一（blob/sha256/bytes 共用此份）。"""
    with open(os.path.join(root or ROOT, path), "rb") as f:
        data = f.read()
    return normalize_bytes(path, data, root=root)
