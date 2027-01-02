#!/usr/bin/env python3
"""W91 行为级用例：check_endpoint_names.py 的行级**双键**白名单判据。

必红样本（W91，见 evidence/raw/w91/mutation_endpoint_names_red_w91.txt）：
  1. 豁免面放宽成单键（只查内容哈希）⇒ 「历史行复制到新路径」用例必红；
  2. 词面边界去掉 ⇒ 哨兵（PROBE-XXX / TOOL-XXX）与普通单词误命中用例必红；
  3. 白名单缺失时静默放行 ⇒ 缺册故障用例必红（判据未行使必须 rc=2）。

本文件不依赖 Gradle，由 CI 既有 unit-tests step 在 Gradle 之前执行。
EXPECTED_TESTS 只统计 Kotlin @Test，故本条不改变 Kotlin 基线。
"""
import importlib.util
import os
import tempfile
import unittest

SPEC = importlib.util.spec_from_file_location(
    "check_endpoint_names_w91",
    os.path.join(os.path.dirname(__file__), "..", "check_endpoint_names.py"),
)
CEN = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(CEN)

# 词面探针一律运行时拼装（本测试文件是 tracked 文件，连续字面会被本体判据命中）。
PROBE_MODEL = "nano" + " omni"
PROBE_VENDOR = "nvi" + "dia"
CLEAN = "endpoint alpha under test"


class WordBoundaryTests(unittest.TestCase):
    def test_model_name_line_is_detected(self):
        self.assertTrue(CEN.PATTERN.search("endpoint " + PROBE_MODEL + " 30b under test"))

    def test_vendor_name_line_is_detected(self):
        self.assertTrue(CEN.PATTERN.search("provider " + PROBE_VENDOR + " endpoint"))

    def test_w225_vendor_variants_are_detected(self):
        # W225 扩表正控：厂商词面 + 型号后缀（拼装，脚本/测试文件均不得出现连续字面）。
        self.assertTrue(CEN.PATTERN.search("endpoint " + "sense" + "nova" + "-6.8-flash-lite"))
        self.assertTrue(CEN.PATTERN.search("endpoint SENSE" + "_NOVA" + " 6.8"))
        self.assertTrue(CEN.PATTERN.search("endpoint Sense" + "Nova 6.8 Flash Lite"))
        self.assertTrue(CEN.PATTERN.search("endpoint " + "sense" + "-nova" + " 6.8"))

    def test_w225_word_table_size_is_pinned(self):
        """W225 条数钉：_WORDS 11 条，与 cmd_selftest 正控探针一一对应（selftest 内有 len 对账）。"""
        self.assertEqual(11, len(CEN._WORDS))

    def test_plain_word_containing_substring_is_not_detected(self):
        # 词边界：普通单词里包含子串不得命中（防误报面）。
        self.assertFalse(CEN.PATTERN.search("thunder" + "bo" + "lt device"))
        self.assertFalse(CEN.PATTERN.search("unlight" + "ning state"))
        self.assertFalse(CEN.PATTERN.search("sens" + "ing state"))

    def test_probe_sentinel_is_not_detected(self):
        # 探针哨兵（PROBE-/TOOL-）里的短名不是端点标识；`-`/`_` 排除必须生效。
        self.assertFalse(CEN.PATTERN.search("PROBE-" + "BO" + "LT" + "-8R1T"))
        self.assertFalse(CEN.PATTERN.search("TOOL-" + "BO" + "LT"))

    def test_clean_line_is_not_detected(self):
        self.assertFalse(CEN.PATTERN.search(CLEAN))


class LegacyLineBookTests(unittest.TestCase):
    def test_registered_line_is_exempt(self):
        line = "endpoint " + PROBE_MODEL + " historical line"
        with tempfile.TemporaryDirectory() as d:
            p = os.path.join(d, "f.txt")
            with open(p, "w", encoding="utf-8", newline="\n") as f:
                f.write(line + "\n")
            book = {(CEN.line_sha(line), p)}
            unregistered, legacy, scanned = CEN.scan([p], book)
        self.assertEqual(1, scanned)
        self.assertEqual(0, len(unregistered))
        self.assertEqual(1, legacy)

    def test_same_file_new_line_is_red(self):
        """文件级/单键豁免会放过这条；行级双键判据必须红（必红样本 1）。"""
        old = "endpoint " + PROBE_MODEL + " historical line"
        new = "endpoint " + PROBE_MODEL + " brand new line"
        with tempfile.TemporaryDirectory() as d:
            p = os.path.join(d, "f.txt")
            with open(p, "w", encoding="utf-8", newline="\n") as f:
                f.write(old + "\n" + new + "\n")
            book = {(CEN.line_sha(old), p)}
            unregistered, legacy, _ = CEN.scan([p], book)
        self.assertEqual([(p, 2)], unregistered)
        self.assertEqual(1, legacy)

    def test_same_content_new_path_is_red(self):
        """W48→W49 同型洞：内容在册但路径不在册 ⇒ 必须红（双键语义）。"""
        line = "endpoint " + PROBE_MODEL + " historical line"
        with tempfile.TemporaryDirectory() as d:
            p_old = os.path.join(d, "old.txt")
            p_new = os.path.join(d, "new.txt")
            for p in (p_old, p_new):
                with open(p, "w", encoding="utf-8", newline="\n") as f:
                    f.write(line + "\n")
            book = {(CEN.line_sha(line), p_old)}
            unregistered, legacy, _ = CEN.scan([p_new], book)
        self.assertEqual([(p_new, 1)], unregistered)
        self.assertEqual(0, legacy)

    def test_crlf_and_lf_lines_hash_equal(self):
        line = "endpoint " + PROBE_MODEL + " crlf line"
        with tempfile.TemporaryDirectory() as d:
            p_lf = os.path.join(d, "lf.txt")
            p_crlf = os.path.join(d, "crlf.txt")
            with open(p_lf, "w", encoding="utf-8", newline="\n") as f:
                f.write(line + "\n")
            with open(p_crlf, "w", encoding="utf-8", newline="\r\n") as f:
                f.write(line + "\r\n")
            lf_lines = CEN.read_lines(p_lf)
            crlf_lines = CEN.read_lines(p_crlf)
        self.assertEqual(CEN.line_sha(lf_lines[0]), CEN.line_sha(crlf_lines[0]))

    def test_empty_book_is_fault_not_silent_green(self):
        """缺册 = 判据未行使 ⇒ rc=2（必红样本 3 的语义层）。"""
        self.assertEqual(set(), CEN.load_book("/nonexistent/book.txt"))

    def test_missing_book_makes_scan_fault(self):
        """W91 审查 P1-4：缺册必须由 cmd_scan 判 2（不是只断言 load_book 为空）。"""
        old = CEN.BOOK
        try:
            CEN.BOOK = os.path.join(os.path.dirname(__file__), "__no_such_book__.txt")
            self.assertEqual(2, CEN.cmd_scan("tracked"))
        finally:
            CEN.BOOK = old

    def test_scanned_zero_is_fault(self):
        """W91 审查 P1-2：可扫描文件为 0（全二进制 / 读失败）必须 rc=2，不得静默放行。"""
        with tempfile.TemporaryDirectory() as d:
            p = os.path.join(d, "bin_only.dat")
            with open(p, "wb") as f:
                f.write(b"\x00\x01\x02binary")
            old_tf = CEN.tracked_files
            try:
                CEN.tracked_files = lambda: [p]
                self.assertEqual(2, CEN.cmd_scan("tracked"))
            finally:
                CEN.tracked_files = old_tf

    def test_rebuild_without_allow_new_is_fault(self):
        """W92 外审 P2：重建必须显式声明新增键数 —— 缺声明 ⇒ rc=2（旁路收窄）。

        必红样本：把 `allow_new is None` 的守卫删掉 ⇒ 本用例红（会静默写册）。
        """
        old_book = CEN.BOOK
        old_tf = CEN.tracked_files
        with tempfile.TemporaryDirectory() as d:
            try:
                CEN.BOOK = os.path.join(d, "book.txt")
                CEN.tracked_files = lambda: []
                self.assertEqual(2, CEN.cmd_rebuild_book(None))
            finally:
                CEN.BOOK = old_book
                CEN.tracked_files = old_tf

    def test_rebuild_allow_new_mismatch_is_fault(self):
        """W92：声明数 ≠ 实算新增 ⇒ rc=2，且**不得**写册（先人工审 diff）。"""
        old_book = CEN.BOOK
        old_tf = CEN.tracked_files
        with tempfile.TemporaryDirectory() as d:
            book = os.path.join(d, "book.txt")
            try:
                CEN.BOOK = book
                CEN.tracked_files = lambda: []
                # 实算新增 0，声明 1 ⇒ 不符
                self.assertEqual(2, CEN.cmd_rebuild_book(1))
                self.assertFalse(os.path.exists(book), "判红后不得写册")
                # 声明 0 且实算 0 ⇒ 通过并写册
                self.assertEqual(0, CEN.cmd_rebuild_book(0))
                self.assertTrue(os.path.exists(book))
            finally:
                CEN.BOOK = old_book
                CEN.tracked_files = old_tf


class SelfScanTests(unittest.TestCase):
    def test_script_source_has_no_contiguous_model_literal(self):
        """脚本自身不得出现**连续**的模型名字面（分段拼装被破坏 ⇒ 本用例红）。

        只查真正的模型名词面；探针短词（哨兵与裸 provider 缩写）出现在负控里是允许的
        （脚本与白名单册已被判据自身排除，见 check_endpoint_names.py `_skip_untracked`）。
        """
        literals = [
            "nano" + " omni", "nano" + "-omni", "light" + "ning",
            "nemo" + "tron", "nvi" + "dia", "super" + "vl", "super" + "-vl",
            "dots" + "3", "dots" + "-3", "open" + "router", "open" + " router",
            "sense" + "nova", "sense" + "_nova", "sense" + "nova-6.8",
            "sense" + "nova 6.8", "sense" + "nova-6.8-flash-lite",
            "sense" + "nova 6.8 flash lite",
        ]
        src = os.path.join(os.path.dirname(__file__), "..", "check_endpoint_names.py")
        with open(src, encoding="utf-8") as f:
            text = f.read().lower()
        for lit in literals:
            self.assertNotIn(lit, text, "脚本自身含连续字面：%s" % lit)

    def test_book_file_format(self):
        """白名单册只允许 hash + 路径（路径列允许历史证据文件名）。"""
        book = os.path.join(os.path.dirname(__file__), "..", "fixtures",
                            "w91-endpoint-name-legacy-lines.txt")
        if not os.path.exists(book):
            self.skipTest("book not generated yet")
        with open(book, encoding="utf-8") as f:
            for i, line in enumerate(f, 1):
                s = line.rstrip("\n")
                self.assertTrue(
                    s.lstrip().startswith("#") or s == "" or
                    len(s.split("  ")) == 2,
                    "白名单册第 %d 行格式非法" % i,
                )


if __name__ == "__main__":
    unittest.main()
