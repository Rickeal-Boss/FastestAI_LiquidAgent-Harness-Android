#!/usr/bin/env python3
"""W88 行为级用例：register_late_anchor.py 的四元组格式、脱敏拒登、
verify 漂移判红、check-runs 登记复核。

不依赖 Gradle：本文件由 CI 既有 unit-tests step 在 Gradle 之前执行。
EXPECTED_TESTS 只统计 Kotlin @Test，故本条不改变 961 基线。

必红样本（W88 实测，见 evidence/raw/w88/mutation_rla_red_w88.txt）：
  1. 脱敏检查短路：含盘符路径的登记被放行 ⇒ SENSITIVE_PATH 用例必红；
  2. verify 比对恒等：篡改 sha 后 verify 仍绿 ⇒ DRIFT 用例必红。

W89 硬化新增（外审 P1/P2/P3，见 evidence/raw/w89/mutation_rla_red_w89.txt）：
  3. 四元组同源：stage v1 → 工作树改 v2 ⇒ blob/sha256/bytes 必须全部 = v2
     （旧实现 sha/bytes 退 index ⇒ 三项不同源，本用例必红）；
  4. POSIX 绝对路径 / .. 逃逸拒登（isabs + realpath commonpath 双闸）；
  5. --check-runs 排除输入文件自身（docs 内假 id 必须红，破循环论证）；
  6. wave 前缀校验（wave=89 登记 w88/ 路径拒登）；
  7. --verify-all 全台账复核（任一登记行漂移 ⇒ rc=1）。

W90 断根新增（四份外审收敛点，见 evidence/raw/w90/mutation_rla_red_w90.txt）：
  8. 归一口径共享：`_anchor_bytes.normalize_bytes` 对 `text: auto`（.py/.log）
     和 `text: set`（.txt）都归一，对 `binary` 不归一 —— 旧 register 只认
     `text: set`，与 check-anchors 无条件归一产生分叉（实测 6B vs 4B）；
  9. 畸形登记行判红：以登记形态起首但字段不全的行必须计入 bad（旧实现
     LATE_LINE_RE.search 不匹配 ⇒ 静默跳过，rows 10→9 仍 rc=0）；散文里
     提到 `late_anchor` 的行不得误判；
  10. `..` 跨段登记拒登：`evidence/raw/w89/../w88/x` 旧实现 rc=0 放行。
"""

import hashlib
import importlib.util
import os
import shutil
import subprocess
import tempfile
import unittest
from pathlib import Path

MODULE_PATH = Path(__file__).resolve().parents[1] / "register_late_anchor.py"
SPEC = importlib.util.spec_from_file_location("register_late_anchor_w88",
                                              MODULE_PATH)
RLA = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(RLA)

AB_SPEC = importlib.util.spec_from_file_location(
    "anchor_bytes_w90", Path(__file__).resolve().parents[1] / "_anchor_bytes.py")
AB = importlib.util.module_from_spec(AB_SPEC)
AB_SPEC.loader.exec_module(AB)


class SensitiveTests(unittest.TestCase):
    def test_abs_path_rejected(self):
        # 盘符路径用变量拼装（避免测试文件自身被 3b-ext 的反斜杠形态命中：
        # 字面量的双反斜杠写法会触发 UNC 形态正则）。
        drive = "D" + ":" + chr(92)
        hits = RLA.sensitive_scan(drive + "WBfil" + chr(92) + "2026-09-18"
                                  + chr(92) + "x.txt")
        self.assertIn("SENSITIVE_PATH", hits)

    def test_pat_rejected(self):
        # 夹具拼接构造（运行期等价）：源码不得含可被 secret scanning 伙伴模式整串匹配的明文形态。
        hits = RLA.sensitive_scan("token " + "ghp_" + "ABCDEFGHIJKLMNOPQRSTUVWXYZ012345")
        self.assertIn("SENSITIVE_PAT", hits)

    def test_repo_relative_clean(self):
        hits = RLA.sensitive_scan("evidence/raw/w88/det_w88.txt")
        self.assertEqual([], hits)


class QuadFormatTests(unittest.TestCase):
    """在真实仓树上对已知后到件核四元组（LF blob 口径）。"""

    def test_w86_late_anchor_known_value(self):
        # W118（E-118-08）：离线副本树（无 .git）时 head=None ⇒ len(None) TypeError
        # 曾被外审读成「119 全绿」的环境假红。显式 SKIP 声明环境依赖——带 git 的
        # CI 全量行使，离线复跑跳过该条（可见，不是静默绿）。
        if RLA.head_sha() is None:
            self.skipTest("无 .git 环境（离线副本树）：head 元不可核，显式跳过而非假红")
        blob, sha, nbytes, head = RLA.quad_tuple("LICENSE")
        self.assertEqual(
            "28d521ce77b9bc67b7878d99e48d554ec9ecae982386a551f6092e9a972fd082",
            sha)
        self.assertEqual(11342, nbytes)
        # W152（SHA-256 新仓开荒）：对象格式可为 SHA-1（40）或 SHA-256（64）；
        # 只认 40 会让新仓 CI python 单测红（git hash-object 返回 64 位）。
        self.assertIn(len(blob), (40, 64), "blob 哈希长度应为 SHA-1 40 或 SHA-256 64")
        self.assertIn(len(head), (40, 64), "提交哈希长度应为 SHA-1 40 或 SHA-256 64")


class QuadSameSourceTests(unittest.TestCase):
    """W89 外审 P1：部分暂存时四元组必须同源（同一份工作树字节三算）。"""

    def setUp(self):
        self.root = Path(tempfile.mkdtemp(prefix="rla-src-w89-"))
        self.ev = self.root / "evidence" / "raw" / "w99"
        self.ev.mkdir(parents=True)
        self.f = self.ev / "a.txt"
        self.f.write_bytes(b"v1\n")
        subprocess.run(["git", "init", "-q"], cwd=self.root, check=True)
        subprocess.run(["git", "-c", "user.email=t@t", "-c", "user.name=t",
                        "add", "-A"], cwd=self.root, check=True)
        subprocess.run(["git", "-c", "user.email=t@t", "-c", "user.name=t",
                        "commit", "-qm", "init"], cwd=self.root, check=True)

    def tearDown(self):
        shutil.rmtree(self.root, ignore_errors=True)

    def test_quad_is_same_source_when_worktree_modified(self):
        # stage v2 → 工作树改 v3（未 staged）⇒ 三项必须全部指向 v3。
        self.f.write_bytes(b"v2-longer-content\n")
        subprocess.run(["git", "add", "evidence/raw/w99/a.txt"],
                       cwd=self.root, check=True)
        self.f.write_bytes(b"v3-even-longer-content\n")
        old = RLA.ROOT
        RLA.ROOT = str(self.root)
        try:
            blob, sha, nbytes, _ = RLA.quad_tuple("evidence/raw/w99/a.txt")
        finally:
            RLA.ROOT = old
        wt = open(self.f, "rb").read().replace(b"\r\n", b"\n")
        # blob 必须可由同一份字节复算（--stdin 口径）
        r = subprocess.run(["git", "hash-object", "--stdin"],
                           cwd=self.root, input=wt, capture_output=True)
        self.assertEqual(r.stdout.decode().strip(), blob)
        self.assertEqual(hashlib.sha256(wt).hexdigest(), sha)
        self.assertEqual(len(wt), nbytes)
        # 且必须不等于 index(v2) 口径 —— 证明没有退回 index
        ix = subprocess.run(["git", "show", ":evidence/raw/w99/a.txt"],
                            cwd=self.root, capture_output=True).stdout
        self.assertNotEqual(hashlib.sha256(ix).hexdigest(), sha)


class RegisterGuardTests(unittest.TestCase):
    """W89 外审 P3：POSIX 绝对路径 / 逃逸 / wave 前缀拒登。"""

    def setUp(self):
        self.root = Path(tempfile.mkdtemp(prefix="rla-guard-w89-"))
        (self.root / "evidence" / "raw" / "w89").mkdir(parents=True)
        (self.root / "evidence" / "raw" / "w89" / "a.txt").write_bytes(b"x\n")
        subprocess.run(["git", "init", "-q"], cwd=self.root, check=True)
        self.old = RLA.ROOT
        RLA.ROOT = str(self.root)

    def tearDown(self):
        RLA.ROOT = self.old
        shutil.rmtree(self.root, ignore_errors=True)

    def test_posix_absolute_rejected(self):
        # POSIX 绝对路径：Windows 走 PATH_ESCAPE（join 成盘符相对路径），
        # Linux CI 走 ABSOLUTE_PATH（isabs）—— 两平台都 rc=1。
        rc = RLA.cmd_register(89, "/etc/hostname")
        self.assertEqual(1, rc)

    def test_dotdot_escape_rejected(self):
        rc = RLA.cmd_register(89, "../../etc/passwd")
        self.assertEqual(1, rc)

    def test_wave_prefix_mismatch_rejected(self):
        # wave=89 但路径在 w88/ 下 ⇒ 拒登（防「行贴进任意段」）。
        (self.root / "evidence" / "raw" / "w88").mkdir(parents=True)
        (self.root / "evidence" / "raw" / "w88" / "b.txt").write_bytes(b"y\n")
        rc = RLA.cmd_register(89, "evidence/raw/w88/b.txt")
        self.assertEqual(1, rc)

    def test_correct_wave_and_path_accepted(self):
        rc = RLA.cmd_register(89, "evidence/raw/w89/a.txt")
        self.assertEqual(0, rc)


class VerifyDriftTests(unittest.TestCase):
    """verify 模式：台账无登记行 ⇒ rc=0 合法态；篡改 ⇒ DRIFT rc=1。"""

    def setUp(self):
        self.root = Path(tempfile.mkdtemp(prefix="rla-w88-"))
        self.docs = self.root / "docs"
        self.docs.mkdir()
        self.ev = self.root / "evidence" / "raw" / "w99"
        self.ev.mkdir(parents=True)
        (self.ev / "a.txt").write_bytes(b"alpha\n")
        # mini git repo
        subprocess.run(["git", "init", "-q"], cwd=self.root, check=True)
        subprocess.run(["git", "-c", "user.email=t@t", "-c", "user.name=t",
                        "add", "-A"], cwd=self.root, check=True)
        subprocess.run(["git", "-c", "user.email=t@t", "-c", "user.name=t",
                        "commit", "-qm", "init"], cwd=self.root, check=True)

    def tearDown(self):
        shutil.rmtree(self.root, ignore_errors=True)

    def test_no_rows_is_legal(self):
        (self.docs / "06-deferred-ledger.md").write_text(
            "### W99 段" + chr(10) + chr(10) + "（无后到件）" + chr(10) + chr(10) + "### W100 段" + chr(10), encoding="utf-8")
        old = RLA.ROOT
        RLA.ROOT = str(self.root)
        try:
            rc = RLA.cmd_verify(99)
        finally:
            RLA.ROOT = old
        self.assertEqual(0, rc)

    def test_drift_detected(self):
        path = "evidence/raw/w99/a.txt"
        old = RLA.ROOT
        RLA.ROOT = str(self.root)
        try:
            blob, sha, nbytes, _ = RLA.quad_tuple(path)
        finally:
            RLA.ROOT = old
        (self.docs / "06-deferred-ledger.md").write_text(
            ("### W99 段" + chr(10) + chr(10)
             + "late_anchor: path=%s sha256=%s bytes=%d "
               "blob=%s head=%s at=2026-12-04T00:00:00Z"
             + chr(10) + chr(10) + "### W100 段")
            % (path, "0" * 64, nbytes, blob, "1" * 40), encoding="utf-8")
        old = RLA.ROOT
        RLA.ROOT = str(self.root)
        try:
            rc = RLA.cmd_verify(99)
        finally:
            RLA.ROOT = old
        self.assertEqual(1, rc)

    def test_fake_head_rejected(self):
        # W89 外审 P3：head 只验格式挡不住手写随机 40 hex ——
        # merge-base --is-ancestor 必须拦（fake head 判红）。
        path = "evidence/raw/w99/a.txt"
        old = RLA.ROOT
        RLA.ROOT = str(self.root)
        try:
            blob, sha, nbytes, _ = RLA.quad_tuple(path)
        finally:
            RLA.ROOT = old
        (self.docs / "06-deferred-ledger.md").write_text(
            ("### W99 段" + chr(10) + chr(10)
             + "late_anchor: path=%s sha256=%s bytes=%d "
               "blob=%s head=%s at=2026-12-04T00:00:00Z"
             + chr(10) + chr(10) + "### W100 段")
            % (path, sha, nbytes, blob, "f" * 40), encoding="utf-8")
        old = RLA.ROOT
        RLA.ROOT = str(self.root)
        try:
            rc = RLA.cmd_verify(99)
        finally:
            RLA.ROOT = old
        self.assertEqual(1, rc)


class VerifyAllTests(unittest.TestCase):
    """W89 外审 P1-3：--verify-all 全台账复核（CI step 的判据）。"""

    def setUp(self):
        self.root = Path(tempfile.mkdtemp(prefix="rla-all-w89-"))
        self.docs = self.root / "docs"
        self.docs.mkdir()
        self.ev = self.root / "evidence" / "raw" / "w99"
        self.ev.mkdir(parents=True)
        (self.ev / "a.txt").write_bytes(b"alpha\n")
        subprocess.run(["git", "init", "-q"], cwd=self.root, check=True)
        subprocess.run(["git", "-c", "user.email=t@t", "-c", "user.name=t",
                        "add", "-A"], cwd=self.root, check=True)
        subprocess.run(["git", "-c", "user.email=t@t", "-c", "user.name=t",
                        "commit", "-qm", "init"], cwd=self.root, check=True)
        old = RLA.ROOT
        RLA.ROOT = str(self.root)
        try:
            blob, sha, nbytes, head = RLA.quad_tuple("evidence/raw/w99/a.txt")
        finally:
            RLA.ROOT = old
        # 两个波段各一行登记，验证「全台账」跨段扫描
        (self.docs / "06-deferred-ledger.md").write_text(
            ("### W98 段" + chr(10) + chr(10)
             + "late_anchor: path=evidence/raw/w99/a.txt sha256=%s bytes=%d "
               "blob=%s head=%s at=2026-12-04T00:00:00Z"
             + chr(10) + chr(10) + "### W99 段" + chr(10) + chr(10)
             + "late_anchor: path=evidence/raw/w99/a.txt sha256=%s bytes=%d "
               "blob=%s head=%s at=2026-12-04T00:00:00Z"
             + chr(10) + chr(10) + "### W100 段")
            % (sha, nbytes, blob, head, sha, nbytes, blob, head),
            encoding="utf-8")

    def tearDown(self):
        shutil.rmtree(self.root, ignore_errors=True)

    def test_all_ok_green(self):
        old = RLA.ROOT
        RLA.ROOT = str(self.root)
        try:
            rc = RLA.cmd_verify_all()
        finally:
            RLA.ROOT = old
        self.assertEqual(0, rc)

    def test_any_drift_red(self):
        # 篡改其中一行 sha 一位 ⇒ 全台账复核必须红（CI 判据会响）。
        # 注意：必须保持 64 位 hex 长度 —— 插入字符会使该行不再匹配
        # LATE_LINE_RE 而被静默跳过（假绿），这是判据自身的陷阱。
        p = self.docs / "06-deferred-ledger.md"
        t = p.read_text(encoding="utf-8")
        old = RLA.ROOT
        RLA.ROOT = str(self.root)
        try:
            _b, real_sha, _n, _h = RLA.quad_tuple("evidence/raw/w99/a.txt")
        finally:
            RLA.ROOT = old
        bad_sha = ("c" + real_sha[1:]) if real_sha[0] != "c" else ("d" + real_sha[1:])
        t = t.replace("sha256=" + real_sha, "sha256=" + bad_sha, 1)
        p.write_text(t, encoding="utf-8")
        old = RLA.ROOT
        RLA.ROOT = str(self.root)
        try:
            rc = RLA.cmd_verify_all()
        finally:
            RLA.ROOT = old
        self.assertEqual(1, rc)


class CheckRunsTests(unittest.TestCase):
    def setUp(self):
        self.root = Path(tempfile.mkdtemp(prefix="rla-runs-w88-"))
        self.docs = self.root / "docs"
        self.docs.mkdir()
        # W93：登记口径收紧为「表内登记行」—— 夹具改成 §七 表形态。
        (self.docs / "h.md").write_text(
            "| run id | workflow |\n|---|---|\n| `47273899411` | Secret scan |\n",
            encoding="utf-8")

    def tearDown(self):
        shutil.rmtree(self.root, ignore_errors=True)

    def _run(self, text):
        f = self.root / "runs.txt"
        f.write_text(text, encoding="utf-8")
        old = RLA.ROOT
        RLA.ROOT = str(self.root)
        try:
            return RLA.cmd_check_runs(str(f))
        finally:
            RLA.ROOT = old

    def test_unregistered_run_red(self):
        # 47275538249 在 mini docs 未登记；47273899411 已登记 ⇒ 恰 1 个未登记。
        self.assertEqual(1, self._run("Build 47273899411 failure\n"
                                      "Build 47275538249 success\n"))

    def test_all_registered_green(self):
        self.assertEqual(0, self._run("Build 47273899411\n"))

    def test_prose_mention_still_unregistered(self):
        """W93 P2-1：只在散文里提到的 run id **不再**算登记（W92 因此漏判一行）。"""
        (self.docs / "p.md").write_text(
            "本次 Build 47276660001 已跑完，详见下表。\n", encoding="utf-8")
        self.assertEqual(1, self._run("Build 47276660001\n"))

    def test_ledger_late_anchor_line_counts(self):
        """台账 late_anchor 行内提到 run id 仍算登记（历史形态兼容）。"""
        (self.docs / "l.md").write_text(
            "> late_anchor: path=evidence/raw/w99/a.txt run=47276660002\n",
            encoding="utf-8")
        self.assertEqual(0, self._run("Build 47276660002\n"))

    def test_empty_input_fault(self):
        """W103 ⓒ：空输入不再静默绿（run_ids=0 ⇒ FAULT rc=2，上游 gen-ci-runs 同为 fail-closed）。"""
        self.assertEqual(2, self._run("no ids here\n"))


class SharedNormalizeTests(unittest.TestCase):
    """W90 外审 P1-A：`_anchor_bytes` 归一必须覆盖 text:auto 与 text:set，
    binary 不归一 —— 两脚本共用同一函数，杜绝 sha256 口径分叉。"""

    def setUp(self):
        self.root = Path(tempfile.mkdtemp(prefix="rla-norm-w90-"))
        subprocess.run(["git", "init", "-q"], cwd=self.root, check=True)
        # 模拟仓内 .gitattributes：* text=auto / *.txt text eol=lf / *.png binary
        (self.root / ".gitattributes").write_text(
            "* text=auto\n*.txt text eol=lf\n*.png binary\n", encoding="utf-8")
        self.old = AB.ROOT

    def tearDown(self):
        AB.ROOT = self.old
        shutil.rmtree(self.root, ignore_errors=True)

    def _norm(self, rel, data):
        return AB.normalize_bytes(rel, data, root=str(self.root))

    def test_text_auto_is_normalized(self):
        # .py 在 `* text=auto` 下 check-attr 返回 auto ⇒ 必须归一
        self.assertEqual(b"a\nb\n", self._norm("scripts/x.py", b"a\r\nb\r\n"))

    def test_text_set_is_normalized(self):
        self.assertEqual(b"a\nb\n", self._norm("docs/x.txt", b"a\r\nb\r\n"))

    def test_binary_not_normalized(self):
        self.assertEqual(b"a\r\nb\r\n", self._norm("img/x.png", b"a\r\nb\r\n"))

    def test_no_extension_auto_normalized(self):
        # 无扩展名文件同样 auto ⇒ 归一（旧 register 漏掉的分支）
        self.assertEqual(b"a\nb\n", self._norm("LICENSE", b"a\r\nb\r\n"))


class MalformedLineTests(unittest.TestCase):
    """W90 呈主理人线 P0：畸形登记行必须判红，不得静默跳过；散文不得误判。"""

    def test_malformed_counts_as_bad(self):
        good = ("late_anchor: path=evidence/raw/w99/a.txt sha256=" + "a" * 64
                + " bytes=4 blob=" + "b" * 40 + " head=" + "c" * 40
                + " at=2026-12-04T00:00:00Z")
        bad = good.replace("sha256=" + "a" * 64, "sha256=DEADBEEF")
        # 两行都含前缀，但只有 bad 畸形 ⇒ malformed_late_lines 应抓到 bad
        mal = RLA.malformed_late_lines(good + chr(10) + bad)
        self.assertEqual(1, len(mal))
        self.assertIn("DEADBEEF", mal[0][1])

    def test_prose_not_flagged(self):
        prose = "台账 late_anchor 行漂移判红" + chr(10) + \
                "--check-runs 排除输入自身" + chr(10) + \
                "`register_late_anchor.py` 三模式"
        self.assertEqual([], RLA.malformed_late_lines(prose))

    def test_any_field_missing_flagged(self):
        # 缺 head 字段 —— 旧 LATE_LINE_RE.search 不匹配 ⇒ 静默跳过；现在必抓
        incomplete = ("late_anchor: path=evidence/raw/w99/a.txt sha256="
                      + "a" * 64 + " bytes=4 blob=" + "b" * 40)
        self.assertEqual(1, len(RLA.malformed_late_lines(incomplete)))

    def test_path_equals_with_space_variant_flagged(self):
        """W91 P2：`path =`（等号前空格）旧正则两条都不匹配 ⇒ 静默跳过；现必抓。"""
        variant = ("late_anchor: path =evidence/raw/w99/a.txt sha256="
                   + "a" * 64 + " bytes=4 blob=" + "b" * 40 + " head=" + "c" * 40
                   + " at=2026-12-04T00:00:00Z")
        self.assertEqual(1, len(RLA.malformed_late_lines(variant)))

    def test_path_uppercase_variant_flagged(self):
        """W91 P2：`PATH=` 变体同型（旧正则 `path=` 大小写敏感 ⇒ 跳过）。"""
        variant = ("late_anchor: PATH=evidence/raw/w99/a.txt sha256="
                   + "a" * 64 + " bytes=4 blob=" + "b" * 40 + " head=" + "c" * 40
                   + " at=2026-12-04T00:00:00Z")
        self.assertEqual(1, len(RLA.malformed_late_lines(variant)))

    def test_midline_prose_not_flagged(self):
        """行中裸词（非行首）仍不得误判 —— 放宽只动行首形态，不动裸词面。"""
        prose = ("W90 修了「改坏一个字段 late_anchor: path= 即静默跳过」的缝"
                 + chr(10) + "- 行级留痕 ≠ 销账")
        self.assertEqual([], RLA.malformed_late_lines(prose))


class DotdotWaveTests(unittest.TestCase):
    """W90 呈主理人线 P2：`..` 归一化后判 wave 前缀，堵跨段登记。"""

    def setUp(self):
        self.root = Path(tempfile.mkdtemp(prefix="rla-dd-w90-"))
        (self.root / "evidence" / "raw" / "w89").mkdir(parents=True)
        (self.root / "evidence" / "raw" / "w88").mkdir(parents=True)
        (self.root / "evidence" / "raw" / "w89" / "a.txt").write_bytes(b"x\n")
        (self.root / "evidence" / "raw" / "w88" / "b.txt").write_bytes(b"y\n")
        subprocess.run(["git", "init", "-q"], cwd=self.root, check=True)
        self.old = RLA.ROOT
        RLA.ROOT = str(self.root)

    def tearDown(self):
        RLA.ROOT = self.old
        shutil.rmtree(self.root, ignore_errors=True)

    def test_dotdot_cross_segment_rejected(self):
        rc = RLA.cmd_register(89, "evidence/raw/w89/../w88/b.txt")
        self.assertEqual(1, rc)

    def test_normal_path_still_accepted(self):
        self.assertEqual(0, RLA.cmd_register(89, "evidence/raw/w89/a.txt"))


if __name__ == "__main__":
    unittest.main()