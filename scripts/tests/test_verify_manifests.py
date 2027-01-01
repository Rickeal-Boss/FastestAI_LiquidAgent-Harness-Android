#!/usr/bin/env python3
"""W74 行为级用例：MANIFEST 机械复核的解析覆盖、件数守卫与自指排除。

不依赖 Gradle：本文件是 scripts/verify-manifests.py 的行为测试，由 CI 既有
unit-tests step 在 Gradle 之前执行。EXPECTED_TESTS 只统计 Kotlin @Test，故本条
不改变 929 基线。

必红样本（W74 实测，见 evidence/raw/w74/mutation_verify_manifests_w74.txt）：
  1. NEW_ROW 回到 `\\s{2}`：w70 4 空格行解析用例必红；
  2. 删件数声明守卫：declared mismatch 用例必红；
  3. selfref 不计入：自指显式可见用例必红。
"""

import glob
import hashlib
import importlib.util
import os
import shutil
import tempfile
import unittest
from pathlib import Path

MODULE_PATH = Path(__file__).resolve().parents[1] / "verify-manifests.py"
SPEC = importlib.util.spec_from_file_location("verify_manifests_w74", MODULE_PATH)
VM = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(VM)

SHA_A = hashlib.sha256(b"alpha\n").hexdigest()
SHA_B = hashlib.sha256(b"beta\n").hexdigest()


class ParseTests(unittest.TestCase):
    def setUp(self):
        self.root = Path(tempfile.mkdtemp(prefix="vm-w74-"))
        self.wave = self.root / "evidence" / "raw" / "w99"
        self.wave.mkdir(parents=True)
        self.manifest = self.wave / "MANIFEST_w99.txt"
        for name, data in (("a.txt", b"alpha\n"), ("b.txt", b"beta\n")):
            (self.root / "evidence" / "raw" / "w99" / name).write_bytes(data)

    def tearDown(self):
        shutil.rmtree(self.root, ignore_errors=True)

    def write(self, text):
        self.manifest.write_text(text, encoding="utf-8")

    def test_new_format_accepts_two_and_four_spaces(self):
        self.write(
            f"{SHA_A}  6  evidence/raw/w99/a.txt\n"
            f"{SHA_B}    5    evidence/raw/w99/b.txt\n"
        )
        parsed = VM.parse_manifest(str(self.manifest), str(self.root))
        self.assertEqual([], parsed["faults"])
        self.assertEqual(2, len(parsed["rows"]))

    def test_old_pipe_format_is_fully_parsed(self):
        self.write(
            "01 | a.txt | " + SHA_A + " | alpha | local | OK\n"
            "02 | b.txt | " + SHA_B + " | beta | local | OK\n"
        )
        parsed = VM.parse_manifest(str(self.manifest), str(self.root))
        self.assertEqual([], parsed["faults"])
        self.assertEqual(2, len(parsed["rows"]))

    def test_declared_count_mismatch_is_fault(self):
        self.write(
            "# 3 件全列\n"
            f"{SHA_A}  6  evidence/raw/w99/a.txt\n"
        )
        parsed = VM.parse_manifest(str(self.manifest), str(self.root))
        self.assertTrue(any("件数声明" in f for f in parsed["faults"]))

    def test_malformed_hex_row_is_fault_not_silently_skipped(self):
        self.write(f"{SHA_A}  not-a-number  evidence/raw/w99/a.txt\n")
        parsed = VM.parse_manifest(str(self.manifest), str(self.root))
        self.assertTrue(any("行形态无法解析" in f for f in parsed["faults"]))

    def test_path_escape_is_fault(self):
        self.write(f"{SHA_A}  5  ../outside.txt\n")
        parsed = VM.parse_manifest(str(self.manifest), str(self.root))
        self.assertTrue(any("路径非法或越界" in f for f in parsed["faults"]))

    def test_duplicate_path_is_fault(self):
        self.write(
            f"{SHA_A}  6  evidence/raw/w99/a.txt\n"
            f"{SHA_A}  6  evidence/raw/w99/a.txt\n"
        )
        parsed = VM.parse_manifest(str(self.manifest), str(self.root))
        self.assertTrue(any("重复路径" in f for f in parsed["faults"]))

    def test_own_verify_output_is_counted_not_hidden(self):
        out = self.wave / "verify_manifests_w99.txt"
        out.write_text("tool output\n", encoding="utf-8")
        digest = hashlib.sha256(b"tool output\n").hexdigest()
        self.write(
            f"{SHA_A}  6  evidence/raw/w99/a.txt\n"
            f"{digest}  12  evidence/raw/w99/verify_manifests_w99.txt\n"
        )
        parsed = VM.parse_manifest(str(self.manifest), str(self.root))
        self.assertEqual([], parsed["faults"])
        result = VM.verify_manifest(str(self.manifest), str(self.root))
        self.assertEqual(1, result["selfref"])
        self.assertEqual(1, result["ok"])

    def test_hash_mismatch_is_bad(self):
        self.write(f"{'0' * 64}  5  evidence/raw/w99/a.txt\n")
        result = VM.verify_manifest(str(self.manifest), str(self.root))
        self.assertEqual(1, len(result["bad"]))
        self.assertTrue(result["bad"][0].startswith("BAD(hash)"))


class RealManifestTests(unittest.TestCase):
    """正控：历史格式清单（合成夹具，字段同 W70 四空格 / W59 旧表格 / W73 自指）必须可解析。

    W161：历史证据目录已从工作树删除（非重写，git 历史保留）；用同形合成夹具保住解析器
    兼容性判据，不再依赖历史文件常驻 surface。
    """

    def _synthetic_root(self, wave, names, render):
        root = Path(tempfile.mkdtemp(prefix="vm-real-"))
        self.addCleanup(shutil.rmtree, root, ignore_errors=True)
        wavedir = root / "evidence" / "raw" / ("w%d" % wave)
        wavedir.mkdir(parents=True)
        rows = []
        for name in names:
            data = ("fixture-" + name).encode("utf-8")
            (wavedir / name).write_bytes(data)
            rows.append((name, hashlib.sha256(data).hexdigest(), len(data)))
        manifest = wavedir / ("MANIFEST_w%d.txt" % wave)
        manifest.write_text(render(wave, rows), encoding="utf-8")
        return str(root), str(manifest)

    def test_w70_four_space_alignment_parses_all_15(self):
        def render(wave, rows):
            out = ["# legacy four-space alignment fixture"]
            for name, sha, nbytes in rows:
                out.append("%s  %-6d evidence/raw/w%d/%s" % (sha, nbytes, wave, name))
            return "\n".join(out) + "\n"

        root, manifest = self._synthetic_root(70, ["f%02d.txt" % i for i in range(1, 16)], render)
        result = VM.verify_manifest(manifest, root)
        self.assertEqual([], result["faults"])
        self.assertEqual(15, result["rows"])
        self.assertEqual([], result["bad"])

    def test_w59_old_table_parses_all_21(self):
        def render(wave, rows):
            out = ["legacy pipe-table fixture", "序号 | 文件名 | sha256 | 摘要", "--- | --- | --- | ---"]
            for i, (name, sha, _nbytes) in enumerate(rows, 1):
                out.append("%02d | %s | %s | fixture" % (i, name, sha))
            return "\n".join(out) + "\n"

        root, manifest = self._synthetic_root(59, ["t%02d.txt" % i for i in range(1, 22)], render)
        result = VM.verify_manifest(manifest, root)
        self.assertEqual([], result["faults"])
        self.assertEqual(21, result["rows"])
        self.assertEqual([], result["bad"])

    def test_w73_self_reference_is_explicit(self):
        root = Path(tempfile.mkdtemp(prefix="vm-real-"))
        self.addCleanup(shutil.rmtree, root, ignore_errors=True)
        wavedir = root / "evidence" / "raw" / "w73"
        wavedir.mkdir(parents=True)
        data = b"alpha\n"
        (wavedir / "a.txt").write_bytes(data)
        (wavedir / "MANIFEST_w73.txt").write_text(
            "%s  6  evidence/raw/w73/a.txt\n"
            "%s  12  evidence/raw/w73/verify_manifests_w73.txt\n"
            % (hashlib.sha256(data).hexdigest(), "b" * 64),
            encoding="utf-8",
        )
        result = VM.verify_manifest(str(wavedir / "MANIFEST_w73.txt"), str(root))
        self.assertEqual(1, result["selfref"])
        self.assertEqual([], result["bad"])

    def test_row_bucket_invariant_all_real_manifests(self):
        """W85 不变式正控：rows == ok + bad + selfref 必须在全部真实清单上成立。

        分桶逻辑改坏（漏计/重计任一桶）时此用例必红 —— summary 六值从此
        可机器对账（与 check-anchors 五元组同物种），不再依赖人眼复算。
        """
        root = str(MODULE_PATH.parents[1])
        for manifest in sorted(glob.glob(
                os.path.join(root, "evidence", "raw", "w*", "MANIFEST_w*.txt"))):
            result = VM.verify_manifest(manifest, root)
            self.assertEqual(
                result["rows"],
                result["ok"] + len(result["bad"]) + result["selfref"],
                msg="不变式破坏：%s rows=%d ok=%d bad=%d selfref=%d"
                    % (manifest, result["rows"], result["ok"],
                       len(result["bad"]), result["selfref"]))


class SelftestPaperGuardTests(unittest.TestCase):
    """W113（外审 P1）：--selftest-paper 的 PASS 去重 + CASES 对账判据。

    W112 g6 纸实锤：缺 G1、末尾重复 G9 仍凑够 52 条，旧判据只数 PASS 行数放行。
    新判据必须：① CASES 解析 51 条（W205 起 48+3，含 `\\"` 转义还原）；② 真缺陷纸必红（正控）；
    ③ 补齐后的纸放行（不误伤）。
    """

    @classmethod
    def setUpClass(cls):
        cls.root = str(MODULE_PATH.parents[1])

    def _write_tmp_paper(self, lines):
        tmp = Path(tempfile.mkdtemp(prefix="vm-w113-"))
        wave = tmp / "evidence" / "raw" / "w112"
        wave.mkdir(parents=True)
        paper = wave / "g6_selftest_w112.txt"
        paper.write_text("\n".join(lines) + "\n", encoding="utf-8")
        self.addCleanup(shutil.rmtree, tmp, ignore_errors=True)
        return str(paper)

    def test_cases_parse_yields_53_with_unescaped_quotes(self):
        cases = VM.parse_selftest_cases(self.root)
        self.assertIsNotNone(cases)
        self.assertEqual(53, len(cases))
        g19 = [c for c in cases if c[0] == "G19"]
        self.assertEqual(1, len(g19))
        # shell 双引号内的 \" 已还原，与 selftest 实际 print 的 PASS 行同形
        self.assertIn('log("Authorization=" + secret)', g19[0][1])

    def test_cases_source_missing_is_fail_closed(self):
        tmp = Path(tempfile.mkdtemp(prefix="vm-w113-"))
        self.addCleanup(shutil.rmtree, tmp, ignore_errors=True)
        self.assertIsNone(VM.parse_selftest_cases(str(tmp)))

    def test_w112_defective_paper_is_fault(self):
        # W161：W112 缺陷纸已随历史证据瘦身删除；用同形缺陷（缺 G1、重复 G9、总数仍 52）
        # 合成纸保住「凑数自洽必红」判据（不依赖历史文件常驻）。
        cases = VM.parse_selftest_cases(self.root)
        self.assertIsNotNone(cases)
        entries = list(cases) + list(VM.SELFTEST_CONTROL_ENTRIES)
        missing = next(e for e in entries if e[0] == "G1")
        dup = next(e for e in entries if e[0] == "G9")
        defective = [e for e in entries if e != missing] + [dup]
        lines = [
            "head = " + "a" * 40,
            "cmd  = bash scripts/arch-guard-selftest.sh（%d 条 CASES + %d 条循环外独立控制 = %d）"
            % (len(cases), len(VM.SELFTEST_CONTROL_ENTRIES), len(defective)),
            "-------------------------------------------------------------------",
        ] + ["PASS  %-5s %s" % e for e in defective]
        paper = self._write_tmp_paper(lines)
        faults = VM.check_selftest_paper(paper, self.root)
        self.assertTrue(any("重复" in f for f in faults), faults)
        self.assertTrue(
            any("CASES 缺 PASS 行" in f and "G1" in f for f in faults), faults)

    def test_repaired_paper_passes(self):
        # W114 订正：原版修补 W112 真纸（补 G1 / 去重复 G9）——其 G10 cap 行描述是
        # W112 时点值，W114 改 CASES 描述后真纸修补形态不再可复用。改从**当前**
        # CASES ∪ 循环外控制白名单合成完整纸，验证「补齐纸放行（不误伤）」语义不变。
        cases = VM.parse_selftest_cases(self.root)
        self.assertIsNotNone(cases)
        entries = list(cases) + list(VM.SELFTEST_CONTROL_ENTRIES)
        lines = [
            "head = " + "a" * 40,
            "cmd  = bash scripts/arch-guard-selftest.sh（%d 条 CASES + %d 条循环外独立控制 = %d）"
            % (len(cases), len(VM.SELFTEST_CONTROL_ENTRIES), len(entries)),
            "-------------------------------------------------------------------",
        ] + ["PASS  %-5s %s" % e for e in entries]
        paper = self._write_tmp_paper(lines)
        self.assertEqual([], VM.check_selftest_paper(paper, self.root))

    def test_missing_control_entry_is_fault(self):
        # W115（外审 EXT-C P1-3，M6 堵口）⑦：删掉一条循环外控制 PASS（VAC-G1b）+
        # 抬头同步 52→51 ⇒ EXT-C 实测旧判据全绿。⑦⑧ 必须红。
        cases = VM.parse_selftest_cases(self.root)
        self.assertIsNotNone(cases)
        controls = list(VM.SELFTEST_CONTROL_ENTRIES)
        kept = [c for c in controls if c[0] != "VAC-G1b"]
        entries = list(cases) + kept
        lines = [
            "head = " + "a" * 40,
            "cmd  = bash scripts/arch-guard-selftest.sh（%d 条 CASES + %d 条循环外独立控制 = %d）"
            % (len(cases), len(kept), len(entries)),
            "-------------------------------------------------------------------",
        ] + ["PASS  %-5s %s" % e for e in entries]
        paper = self._write_tmp_paper(lines)
        faults = VM.check_selftest_paper(paper, self.root)
        self.assertTrue(any("控制缺 PASS 行" in f and "VAC-G1b" in f for f in faults), faults)
        self.assertTrue(any("!= CASES" in f for f in faults), faults)

    def test_latest_paper_rejects_incomplete_new_wave_dir(self):
        # W115（外审 EXT-B P3-2 / EXT-C P2-2，M7 堵口）：新批目录（最大 wN）无
        # g6 纸 ⇒ latest 必须 None（不得回退旧波纸静默绿）。
        tmp = Path(tempfile.mkdtemp(prefix="vm-w115-m7-"))
        self.addCleanup(shutil.rmtree, tmp, ignore_errors=True)
        raw = tmp / "evidence" / "raw"
        (raw / "w114").mkdir(parents=True)
        (raw / "w119").mkdir(parents=True)
        cases = VM.parse_selftest_cases(self.root)
        entries = list(cases) + list(VM.SELFTEST_CONTROL_ENTRIES)
        lines = ["head = " + "a" * 40] + ["PASS  %-5s %s" % e for e in entries]
        (raw / "w114" / "g6_selftest_w114.txt").write_text(
            "\n".join(lines) + "\n", encoding="utf-8")
        self.assertIsNone(VM.latest_selftest_paper(str(tmp)))
        # 最大目录补齐 g6 纸 + MANIFEST（W116 判据 ⑫ 前提：证据目录必须成形）
        # 后必须返回它（正控）
        (raw / "w119" / "g6_selftest_w119.txt").write_text(
            "\n".join(lines) + "\n", encoding="utf-8")
        (raw / "w119" / "MANIFEST_w119.txt").write_text("占位\n", encoding="utf-8")
        found = VM.latest_selftest_paper(str(tmp))
        self.assertIsNotNone(found)
        self.assertTrue(found.replace("\\", "/").endswith("w119/g6_selftest_w119.txt"), found)

    def test_real_w114_paper_passes_full_chain(self):
        # W161：W114 真纸已随历史证据瘦身删除；按当前 CASES ∪ 控制白名单重建同形全链纸
        # 验证放行路径（⑦⑧ 双向断言不依赖历史文件常驻）。
        cases = VM.parse_selftest_cases(self.root)
        self.assertIsNotNone(cases)
        entries = list(cases) + list(VM.SELFTEST_CONTROL_ENTRIES)
        lines = [
            "head = " + "a" * 40,
            "cmd  = bash scripts/arch-guard-selftest.sh（%d 条 CASES + %d 条循环外独立控制 = %d）"
            % (len(cases), len(VM.SELFTEST_CONTROL_ENTRIES), len(entries)),
            "-------------------------------------------------------------------",
        ] + ["PASS  %-5s %s" % e for e in entries]
        synced = self._write_tmp_paper(lines)
        faults = VM.check_selftest_paper(synced, self.root)
        self.assertEqual([], faults)

    def test_synthetic_duplicate_is_fault(self):
        cases = VM.parse_selftest_cases(self.root)
        first = cases[0]
        lines = [
            "head = " + "a" * 40,
            "cmd  = bash scripts/arch-guard-selftest.sh（48 条 CASES + 0 条循环外独立控制 = 2）",
            "-------------------------------------------------------------------",
            "PASS  %-5s %s" % first,
            "PASS  %-5s %s" % first,
        ]
        paper = self._write_tmp_paper(lines)
        faults = VM.check_selftest_paper(paper, self.root)
        self.assertTrue(any("重复" in f for f in faults), faults)

    def test_forged_extra_pass_is_fault(self):
        """W114（外审 P2，M3 反向绕过堵口）：伪造 `PASS ZZZ` + 抬头总数同步 +1，
        ①-⑤ 全过（行数自洽、无重复、CASES 全在），必须由 ⑥ 出处断言判红。"""
        cases = VM.parse_selftest_cases(self.root)
        entries = list(cases) + list(VM.SELFTEST_CONTROL_ENTRIES)
        forged = ("ZZZ", "伪造条目：不在 CASES 也不在控制白名单")
        all_entries = entries + [forged]
        lines = [
            "head = " + "a" * 40,
            "cmd  = bash scripts/arch-guard-selftest.sh（%d 条 CASES + %d 条循环外独立控制 = %d）"
            % (len(cases), len(VM.SELFTEST_CONTROL_ENTRIES) + 1, len(all_entries)),
            "-------------------------------------------------------------------",
        ] + ["PASS  %-5s %s" % e for e in all_entries]
        paper = self._write_tmp_paper(lines)
        faults = VM.check_selftest_paper(paper, self.root)
        self.assertTrue(any("无出处" in f and " ZZZ  " in f for f in faults), faults)

    def test_latest_selftest_paper_discovers_max_wave(self):
        import re as _re
        # W115 口径：最大**目录**必须有自己的 g6 纸（M7 堵口）。本用例改为 tmp 构造，
        # 不依赖真实仓库当前是否已落本波 g6 纸——避免「W115 主批未跑 selftest 前」的
        # 时点假红；真实仓库发现器由本波 g8 纸覆盖。
        tmp = Path(tempfile.mkdtemp(prefix="vm-w115-maxwave-"))
        self.addCleanup(shutil.rmtree, tmp, ignore_errors=True)
        raw = tmp / "evidence" / "raw"
        cases = VM.parse_selftest_cases(self.root)
        entries = list(cases) + list(VM.SELFTEST_CONTROL_ENTRIES)
        lines = ["head = " + "a" * 40] + ["PASS  %-5s %s" % e for e in entries]
        for n in (112, 114, 119):
            d = raw / ("w%d" % n)
            d.mkdir(parents=True)
            (d / ("g6_selftest_w%d.txt" % n)).write_text(
                "\n".join(lines) + "\n", encoding="utf-8")
        # W116 判据 ⑫：被选中的波目录必须同时有 MANIFEST（M9 堵口）。
        (raw / "w119" / "MANIFEST_w119.txt").write_text("占位\n", encoding="utf-8")
        found = VM.latest_selftest_paper(str(tmp))
        self.assertIsNotNone(found)
        name = os.path.basename(found)
        m = _re.fullmatch(r"g6_selftest_w(\d+)\.txt", name)
        self.assertIsNotNone(m, name)
        self.assertEqual(119, int(m.group(1)))

    def test_latest_selftest_paper_missing_is_none(self):
        tmp = Path(tempfile.mkdtemp(prefix="vm-w114-"))
        self.addCleanup(shutil.rmtree, tmp, ignore_errors=True)
        self.assertIsNone(VM.latest_selftest_paper(str(tmp)))


class PaperBindingAndAnchorTests(unittest.TestCase):
    """W116：判据 ⑨（第三独立锚）/ ⑩（纸 ↔ 代码树绑定）/ ⑪（交付锚承接链）/ ⑫（M9）。

    每条都是外审实测变异的堵口用例（M8 同源削弱 / M10 旧纸复制 / M9 更大波号
    空目录 / P1 承接链手抄），正负控都放在 tmp 构造树上，不依赖仓内 W116 文件。
    """

    SHA_A40 = "a" * 40
    SHA_B40 = "b" * 40
    SHA_C40 = "c" * 40
    # W117：登记表 head 列全 40 位 hex 后的正控 sha（真值 = W115 终态，与回填后的
    # w105 §五 一致；7 位前缀 = 2d686cc）。
    REGISTRY_SHA = "2d686cc005af47a6f937ade1015f51f875104d04"
    REPO_ROOT = str(MODULE_PATH.parents[1])

    def _mk_root(self, prefix):
        tmp = tempfile.mkdtemp(prefix=prefix)
        self.addCleanup(shutil.rmtree, tmp, ignore_errors=True)
        return Path(tmp)

    def _binding_tree(self, code_tree, paper_commit, head, base, wave=116, at=None):
        """造一套最小「纸 + index」树，返回 (root, paper_path)。at 非 None 时纸带 at 行。"""
        tmp = self._mk_root("vm-w116-bind-")
        wd = tmp / "evidence" / "raw" / ("w%d" % wave)
        wd.mkdir(parents=True)
        lines = ["# g6 合成纸", "wave = w%d" % wave, "head = " + head]
        if paper_commit is not None:
            lines.append("commit = " + paper_commit + "（合成代码树）")
        if at is not None:
            lines.append("at   = " + at)
        # W119 ⑯-b：合成纸带 selftest 内嵌执行头（head 与纸 head 一致）。
        lines.append("arch-guard-selftest: head = %s  at = 2026-12-11T00:00:00Z" % head)
        paper = wd / ("g6_selftest_w%d.txt" % wave)
        paper.write_text("\n".join(lines) + "\n", encoding="utf-8")
        index = [
            "# index 合成",
            "base = " + base,
            "code_tree = " + code_tree,
            "final_evidence_tree = pending",
            "prev_final_evidence_tree = " + self.SHA_C40,
        ]
        (wd / "index.md").write_text("\n".join(index) + "\n", encoding="utf-8")
        return tmp, paper

    # 判据 ⑩ 正控：三处互证一致时必须零 FAULT（防「永远判红」的空转）。
    # W118 ⑬：合成纸带 g10-exc 静默控制 OK 行（现役纸形态，缺行会被新锚判红）。
    def test_consistent_binding_passes(self):
        tmp, paper = self._binding_tree(self.SHA_B40, self.SHA_B40,
                                        self.SHA_A40, self.SHA_A40)
        self._append_silent_ok(paper)
        self.assertEqual([], VM.check_paper_binding(str(paper), str(tmp)))

    def _append_silent_ok(self, paper):
        """给合成纸追加 g10-exc 静默控制 OK 行（selftest 实际输出形态）。"""
        with open(str(paper), "a", encoding="utf-8") as f:
            f.write("  OK    G10   G10 例外摘除后：LiquidBottomTabs.kt 超 600 直红"
                    "（W2U-2 拆分后无豁免通道）（独立控制，成功不占 PASS 口径，见上行注）\n")

    # 判据 ⑩ 负控（M10 堵口）：旧波纸内容复制成新波纸 ⇒ 必须 FAULT（wave 自指 + 缺 index）。
    def test_copied_old_paper_is_fault(self):
        tmp = self._mk_root("vm-w116-m10-")
        raw = tmp / "evidence" / "raw"
        (raw / "w116").mkdir(parents=True)
        # W161：用同形合成旧波纸（带旧波 wave 自指）替代已删除的 w114 历史文件。
        (raw / "w116" / "g6_selftest_w116.txt").write_text(
            "wave = w114\nhead = " + "a" * 40 + "\n", encoding="utf-8")
        (raw / "w116" / "MANIFEST_w116.txt").write_text("占位\n", encoding="utf-8")
        found = VM.latest_selftest_paper(str(tmp))
        self.assertIsNotNone(found)
        self.assertTrue(found.replace("\\", "/").endswith("w116/g6_selftest_w116.txt"),
                        found)
        faults = VM.check_paper_binding(found, str(tmp))
        self.assertTrue(any("wave 自指" in f for f in faults), faults)
        self.assertTrue(any("index.md 缺失" in f for f in faults), faults)

    # 判据 ⑩ 负控：index code_tree 与纸 commit 不一致 ⇒ FAULT。
    def test_commit_mismatch_with_code_tree_is_fault(self):
        tmp, paper = self._binding_tree(self.SHA_B40, self.SHA_C40,
                                        self.SHA_A40, self.SHA_A40)
        faults = VM.check_paper_binding(str(paper), str(tmp))
        self.assertTrue(any("code_tree 不一致" in f for f in faults), faults)

    # 判据 ⑩ 负控：纸 head != index base ⇒ FAULT（BASE 绑定）。
    def test_head_not_equal_index_base_is_fault(self):
        tmp, paper = self._binding_tree(self.SHA_B40, self.SHA_B40,
                                        self.SHA_A40, self.SHA_C40)
        faults = VM.check_paper_binding(str(paper), str(tmp))
        self.assertTrue(any("BASE 绑定不符" in f for f in faults), faults)

    # 判据 ⑩ 负控：index pending 但纸写了具体 commit ⇒ FAULT。
    def test_paper_commit_while_index_pending_is_fault(self):
        tmp, paper = self._binding_tree("pending", self.SHA_B40,
                                        self.SHA_A40, self.SHA_A40)
        faults = VM.check_paper_binding(str(paper), str(tmp))
        self.assertTrue(any("index 仍 pending" in f for f in faults), faults)

    # 判据 ⑨ 负控（M8 堵口）：CASES 与纸同步删一条 + 抬头 -1 ⇒ 独立锚必红。
    def test_synced_cases_deletion_is_fault_by_anchor(self):
        tmp = self._mk_root("vm-w116-m8-")
        (tmp / "scripts").mkdir(parents=True)
        entries = [("G%d" % i, "合成用例 %d" % i) for i in range(47)]
        script_lines = ["CASES=("]
        for cid, desc in entries:
            script_lines.append('  "%s|%s|" \\' % (cid, desc))
        script_lines.append(")")
        (tmp / "scripts" / "arch-guard-selftest.sh").write_text(
            "\n".join(script_lines) + "\n", encoding="utf-8")
        controls = list(VM.SELFTEST_CONTROL_ENTRIES)
        all_entries = entries + controls
        wave_dir = tmp / "evidence" / "raw" / "w116"
        wave_dir.mkdir(parents=True)
        paper = wave_dir / "g6_selftest_w116.txt"
        lines = [
            "head = " + self.SHA_A40,
            "cmd  = bash scripts/arch-guard-selftest.sh（%d 条 CASES + %d 条循环外独立控制 = %d）"
            % (len(entries), len(controls), len(all_entries)),
        ] + ["PASS  %-5s %s" % e for e in all_entries]
        paper.write_text("\n".join(lines) + "\n", encoding="utf-8")
        faults = VM.check_selftest_paper(str(paper), str(tmp))
        self.assertTrue(any("独立锚" in f and "CASES 条数" in f for f in faults), faults)
        self.assertTrue(any("独立锚" in f and "抬头声明总数" in f for f in faults), faults)

    # 判据 ⑫ 负控（M9 堵口）：最大波目录有合规纸但没有 MANIFEST ⇒ latest 返回 None。
    def test_latest_requires_manifest_in_selected_wave(self):
        tmp = self._mk_root("vm-w116-m9-")
        raw = tmp / "evidence" / "raw"
        for n in (115, 116):
            d = raw / ("w%d" % n)
            d.mkdir(parents=True)
            (d / ("g6_selftest_w%d.txt" % n)).write_text("占位\n", encoding="utf-8")
        self.assertIsNone(VM.latest_selftest_paper(str(tmp)))
        (raw / "w116" / "MANIFEST_w116.txt").write_text("占位\n", encoding="utf-8")
        found = VM.latest_selftest_paper(str(tmp))
        self.assertIsNotNone(found)
        self.assertTrue(found.replace("\\", "/").endswith("w116/g6_selftest_w116.txt"),
                        found)

    def _index_anchor_tree(self, prev):
        tmp = self._mk_root("vm-w116-idx-")
        wd = tmp / "evidence" / "raw" / "w116"
        wd.mkdir(parents=True)
        (wd / "index.md").write_text("\n".join([
            "# index 合成",
            "base = " + prev,
            "code_tree = pending",
            "final_evidence_tree = pending",
            "prev_final_evidence_tree = " + prev,
        ]) + "\n", encoding="utf-8")
        (tmp / "docs").mkdir()
        # W117：登记表 head 列全 40 位 hex（7 位短 sha 不再入集合）。
        (tmp / "docs" / "w105-dispatch.md").write_text("\n".join([
            "## 五、CI 四字段（权威登记面）",
            "",
            "| run id | 类型 | head | 说明 |",
            "|---|---|---|---|",
            "| `48791357815` | Build | `" + self.REGISTRY_SHA + "` | W115 收尾批真 tip |",
            "",
            "## 六、边界与守恒",
            "| `deadbeef` | 段外记号不得计入 |",
        ]) + "\n", encoding="utf-8")
        return tmp

    # 判据 ⑪ 正控：prev 全 40 位在 §五 命中 ⇒ 零 FAULT（tmp 无 git ⇒ git 锚 NOTE 降级）。
    def test_index_prev_anchor_hit_passes(self):
        tmp = self._index_anchor_tree(self.REGISTRY_SHA)
        self.assertEqual([], VM.check_index_anchors(str(tmp)))

    # 判据 ⑪ 负控（W117，E-117-01）：prev **末位**改一位 ⇒ 必红（旧口径只比前 7 位时全绿）。
    def test_index_prev_last_char_mutation_is_fault(self):
        mutated = self.REGISTRY_SHA[:-1] + ("0" if self.REGISTRY_SHA[-1] != "0" else "1")
        tmp = self._index_anchor_tree(mutated)
        faults = VM.check_index_anchors(str(tmp))
        self.assertTrue(any("承接链未在契约㉒ 登记表命中（全 40 位比对）" in f for f in faults),
                        faults)

    # 判据 ⑪ 负控（W117）：只共享前 7 位的伪 sha（W116 旧正控「2d686cc+33×0」）⇒ 必红。
    def test_index_prev_seven_char_prefix_only_is_fault(self):
        tmp = self._index_anchor_tree(self.REGISTRY_SHA[:7] + "0" * 33)
        faults = VM.check_index_anchors(str(tmp))
        self.assertTrue(any("承接链未在契约㉒ 登记表命中（全 40 位比对）" in f for f in faults),
                        faults)

    # 判据 ⑪ 负控：prev 不在 §五 ⇒ FAULT；§六 段内的 hex 不得当外部锚。
    def test_index_prev_anchor_miss_is_fault(self):
        tmp = self._index_anchor_tree("f" * 40)
        faults = VM.check_index_anchors(str(tmp))
        self.assertTrue(any("承接链未在契约㉒ 登记表命中" in f for f in faults), faults)
        tmp2 = self._index_anchor_tree("deadbeef" + "0" * 32)
        faults2 = VM.check_index_anchors(str(tmp2))
        self.assertTrue(any("承接链未在契约㉒ 登记表命中" in f for f in faults2), faults2)

    # 判据 ⑪ 外部锚（W116 收紧 + W117 全串化）：只认 §五 表行第三列（head 列）；
    # run id 列与说明文字里的 hex 都不得当外部真值（run id 也是合法 hex）。
    def test_index_prev_anchor_only_uses_table_head_column(self):
        tmp = self._mk_root("vm-w116-idxcol-")
        wd = tmp / "evidence" / "raw" / "w116"
        wd.mkdir(parents=True)
        (tmp / "docs").mkdir()
        note_sha = "abcdef123456" + "0" * 28  # 说明文字里的 40hex，不是登记项
        registry_sha = "deadbeef" + "0" * 32
        (tmp / "docs" / "w105-dispatch.md").write_text("\n".join([
            "## 五、CI 四字段（权威登记面）",
            "",
            "| run id | 类型 | head | 说明 |",
            "|---|---|---|---|",
            "| `49999999999` | Build | `" + registry_sha + "` | 注记 |",
            "",
            "说明文字：上一批真 tip 为 `%s`（40hex），不是登记项。" % note_sha,
            "",
            "## 六、边界与守恒",
        ]) + "\n", encoding="utf-8")

        def write_index(prev):
            (wd / "index.md").write_text("\n".join([
                "# index 合成",
                "base = " + prev,
                "code_tree = pending",
                "final_evidence_tree = pending",
                "prev_final_evidence_tree = " + prev,
            ]) + "\n", encoding="utf-8")

        # ① 表行第三列命中 ⇒ 放行
        write_index("deadbeef" + "0" * 32)
        self.assertEqual([], VM.check_index_anchors(str(tmp)))
        # ② 说明文字里的 40hex ⇒ 必 FAULT
        write_index(note_sha)
        faults = VM.check_index_anchors(str(tmp))
        self.assertTrue(any("承接链未在契约㉒ 登记表命中" in f for f in faults), faults)
        # ③ run id 前 7 位当 sha 前缀（全数字也是合法 hex）⇒ 必 FAULT
        write_index("4999999" + "0" * 33)
        faults = VM.check_index_anchors(str(tmp))
        self.assertTrue(any("承接链未在契约㉒ 登记表命中" in f for f in faults), faults)

    # 判据 ⑪ 负控：最大波 index.md 缺机器字段 ⇒ 逐字段 FAULT（散文不算锚）。
    def test_index_prose_only_is_fault(self):
        tmp = self._mk_root("vm-w116-prose-")
        wd = tmp / "evidence" / "raw" / "w116"
        wd.mkdir(parents=True)
        (wd / "index.md").write_text(
            "# index\n| 最终证据树 | 本收尾批提交 sha（外审按 HEAD 取） |\n",
            encoding="utf-8")
        (tmp / "docs").mkdir()
        (tmp / "docs" / "w105-dispatch.md").write_text(
            "## 五、CI 四字段\n\n| `48791357815` | Build | `" + self.REGISTRY_SHA + "` |\n",
            encoding="utf-8")
        faults = VM.check_index_anchors(str(tmp))
        for key in ("base", "code_tree", "final_evidence_tree", "prev_final_evidence_tree"):
            self.assertTrue(any(key in f for f in faults), (key, faults))

    # ------------------------------------------------------------------
    # W117（判据 ⑪″ / ⑩′）：git 对象库锚与 at 内容锚（tmp 真实 git 仓构造）。
    # ------------------------------------------------------------------

    def _git_repo(self):
        """tmp 真实 git 仓：两次空提交，返回 (root, base_sha, git_fn)。"""
        import subprocess
        tmp = self._mk_root("vm-w117-git-")

        def g(*a):
            r = subprocess.run(
                ["git"] + list(a), cwd=str(tmp), capture_output=True, text=True,
                env={**os.environ, "GIT_AUTHOR_NAME": "t", "GIT_AUTHOR_EMAIL": "t@t",
                     "GIT_COMMITTER_NAME": "t", "GIT_COMMITTER_EMAIL": "t@t"})
            self.assertEqual(0, r.returncode, r.stderr)
            return r.stdout.strip()

        g("init", "-q")
        g("commit", "--allow-empty", "-q", "-m", "base")
        base = g("rev-parse", "HEAD")
        g("commit", "--allow-empty", "-q", "-m", "second")
        return tmp, base, g

    # ⑪″ 正控：prev 是对象库里的真实 commit 且是 HEAD 祖先 ⇒ 零 FAULT。
    def test_git_anchor_accepts_real_ancestor(self):
        tmp, base, _g = self._git_repo()
        (tmp / "evidence" / "raw" / "w116").mkdir(parents=True, exist_ok=True)
        (tmp / "evidence" / "raw" / "w116" / "index.md").write_text("\n".join([
            "# index 合成", "base = " + base, "code_tree = pending",
            "final_evidence_tree = pending", "prev_final_evidence_tree = " + base,
        ]) + "\n", encoding="utf-8")
        (tmp / "docs").mkdir(exist_ok=True)
        (tmp / "docs" / "w105-dispatch.md").write_text(
            "## 五、CI 四字段\n\n| `1` | Build | `" + base + "` |\n", encoding="utf-8")
        self.assertEqual([], VM.check_index_anchors(str(tmp)))

    # ⑪″ 负控：prev 不在对象库（伪造 sha）⇒ 必红。
    def test_git_anchor_rejects_fabricated_sha(self):
        tmp, base, _g = self._git_repo()
        fabricated = "ab" * 20
        (tmp / "evidence" / "raw" / "w116").mkdir(parents=True, exist_ok=True)
        (tmp / "evidence" / "raw" / "w116" / "index.md").write_text("\n".join([
            "# index 合成", "base = " + self.SHA_A40, "code_tree = pending",
            "final_evidence_tree = pending", "prev_final_evidence_tree = " + fabricated,
        ]) + "\n", encoding="utf-8")
        (tmp / "docs").mkdir(exist_ok=True)
        (tmp / "docs" / "w105-dispatch.md").write_text(
            "## 五、CI 四字段\n\n| `1` | Build | `" + fabricated + "` |\n", encoding="utf-8")
        faults = VM.check_index_anchors(str(tmp))
        self.assertTrue(any("不在 git 对象库" in f for f in faults), faults)

    # ⑪″ 负控：prev 在对象库但不是 HEAD 祖先（orphan 提交）⇒ 必红。
    def test_git_anchor_rejects_non_ancestor(self):
        tmp, base, g = self._git_repo()
        branch = g("rev-parse", "--abbrev-ref", "HEAD")
        g("checkout", "--orphan", "other")
        g("commit", "--allow-empty", "-q", "-m", "orphan")
        orphan = g("rev-parse", "HEAD")
        g("checkout", "-q", branch)
        (tmp / "evidence" / "raw" / "w116").mkdir(parents=True, exist_ok=True)
        (tmp / "evidence" / "raw" / "w116" / "index.md").write_text("\n".join([
            "# index 合成", "base = " + self.SHA_A40, "code_tree = pending",
            "final_evidence_tree = pending", "prev_final_evidence_tree = " + orphan,
        ]) + "\n", encoding="utf-8")
        (tmp / "docs").mkdir(exist_ok=True)
        (tmp / "docs" / "w105-dispatch.md").write_text(
            "## 五、CI 四字段\n\n| `1` | Build | `" + orphan + "` |\n", encoding="utf-8")
        faults = VM.check_index_anchors(str(tmp))
        self.assertTrue(any("不是当前 HEAD 祖先" in f for f in faults), faults)

    # ⑩′ 负控：纸 at 早于 BASE 提交时间（旧纸复制 + 改标签形态）⇒ 必红。
    def test_paper_at_older_than_base_is_fault(self):
        tmp, base, _g = self._git_repo()
        wd = tmp / "evidence" / "raw" / "w116"
        wd.mkdir(parents=True, exist_ok=True)
        paper = wd / "g6_selftest_w116.txt"
        paper.write_text("\n".join([
            "# g6 合成纸", "wave = w116", "head = " + base,
            "at   = 2020-01-01T00:00Z（旧时刻 ⇒ 早于新 BASE 提交）",
        ]) + "\n", encoding="utf-8")
        (wd / "index.md").write_text("\n".join([
            "# index 合成", "base = " + base, "code_tree = pending",
            "final_evidence_tree = pending", "prev_final_evidence_tree = " + base,
        ]) + "\n", encoding="utf-8")
        faults = VM.check_paper_binding(str(paper), str(tmp))
        self.assertTrue(any("早于 BASE 提交时间" in f for f in faults), faults)

    # ⑩′ 正控：纸 at 晚于 BASE 提交时间 ⇒ at 锚不红（其余绑定一致时零 FAULT）。
    def test_paper_at_newer_than_base_passes(self):
        tmp, base, _g = self._git_repo()
        wd = tmp / "evidence" / "raw" / "w116"
        wd.mkdir(parents=True, exist_ok=True)
        paper = wd / "g6_selftest_w116.txt"
        paper.write_text("\n".join([
            "# g6 合成纸", "wave = w116", "head = " + base,
            "at   = 2099-01-01T00:00Z（晚于 BASE 提交）",
            # W119 ⑯-b：内嵌执行头（head = 纸 head）
            "arch-guard-selftest: head = %s  at = 2026-12-11T00:00:00Z" % base,
        ]) + "\n", encoding="utf-8")
        (wd / "index.md").write_text("\n".join([
            "# index 合成", "base = " + base, "code_tree = pending",
            "final_evidence_tree = pending", "prev_final_evidence_tree = " + base,
        ]) + "\n", encoding="utf-8")
        self._append_silent_ok(paper)
        self.assertEqual([], VM.check_paper_binding(str(paper), str(tmp)))

    # ------------------------------------------------------------------
    # W117 审查席 P1（fail-closed）：M10′ 旧纸改三行后，删 at 行 / 写坏格式
    # 曾静默放过 —— 这两条必须判红，否则 at 锚可被一行删除绕过。
    # ------------------------------------------------------------------

    def _at_anchor_git_tree(self, at_line):
        """tmp 真 git 仓 + 纸 + index；at_line=None ⇒ 纸不带 at 行。"""
        tmp, base, _g = self._git_repo()
        wd = tmp / "evidence" / "raw" / "w116"
        wd.mkdir(parents=True, exist_ok=True)
        lines = ["# g6 合成纸", "wave = w116", "head = " + base]
        if at_line is not None:
            lines.append(at_line)
        # W119 ⑯-b：内嵌执行头（head = 纸 head）。
        lines.append("arch-guard-selftest: head = %s  at = 2026-12-11T00:00:00Z" % base)
        paper = wd / "g6_selftest_w116.txt"
        paper.write_text("\n".join(lines) + "\n", encoding="utf-8")
        (wd / "index.md").write_text("\n".join([
            "# index 合成", "base = " + base, "code_tree = pending",
            "final_evidence_tree = pending", "prev_final_evidence_tree = " + base,
        ]) + "\n", encoding="utf-8")
        return tmp, paper

    def test_paper_without_at_line_is_fault(self):
        tmp, paper = self._at_anchor_git_tree(None)
        faults = VM.check_paper_binding(str(paper), str(tmp))
        self.assertTrue(any("缺 `at =" in f for f in faults), faults)

    def test_paper_with_malformed_at_line_is_fault(self):
        tmp, paper = self._at_anchor_git_tree("at   = NOT-A-DATE（坏格式）")
        faults = VM.check_paper_binding(str(paper), str(tmp))
        self.assertTrue(any("格式无法解析" in f for f in faults), faults)

    # ------------------------------------------------------------------
    # W117 审查席 P2：--expect-wave 波号钉死（M13 堵口）零单测覆盖。
    # 用 monkeypatch repo_root 在 tmp 最小树真跑 main()，正/负两态。
    # ------------------------------------------------------------------

    def test_expect_wave_pin_is_honoured(self):
        import hashlib
        import io
        import sys
        from contextlib import redirect_stdout

        tmp = self._mk_root("vm-w117-expectwave-")
        raw = tmp / "evidence" / "raw" / "w116"
        raw.mkdir(parents=True)
        (tmp / "docs").mkdir()
        dummy = "x\n"
        (tmp / "docs" / "dummy.txt").write_text(dummy, encoding="utf-8")
        digest = hashlib.sha256(dummy.encode("utf-8")).hexdigest()
        (raw / "MANIFEST_w116.txt").write_text(
            "# MANIFEST W116 — 证据清单（1 件）\n%s  %d  docs/dummy.txt\n"
            % (digest, len(dummy.encode("utf-8"))), encoding="utf-8")
        (raw / "g6_selftest_w116.txt").write_text(
            "# g6\nhead = " + "b" * 40 + "\n", encoding="utf-8")

        # main() 内部 os.chdir(root) —— 必须保存/恢复 cwd，避免污染后续用例。
        orig_cwd = os.getcwd()
        orig_root = VM.repo_root
        orig_argv = sys.argv
        VM.repo_root = lambda: str(tmp)
        try:
            buf = io.StringIO()
            sys.argv = ["verify-manifests.py", "--selftest-paper-latest",
                        "--expect-wave", "116"]
            with redirect_stdout(buf):
                VM.main()
            out_hit = buf.getvalue()
            buf = io.StringIO()
            sys.argv = ["verify-manifests.py", "--selftest-paper-latest",
                        "--expect-wave", "999"]
            with redirect_stdout(buf):
                VM.main()
            out_miss = buf.getvalue()
        finally:
            os.chdir(orig_cwd)
            VM.repo_root = orig_root
            sys.argv = orig_argv
        self.assertNotIn("波号钉死判据", out_hit)
        self.assertIn("发现的纸波号 w116 != --expect-wave 999", out_miss)

    # ------------------------------------------------------------------
    # W118（E-118-02 / S2-1 堵口）：expect_wave 钉进 check_index_anchors ——
    # 伪造更大波号自洽假链（M13′）时 index 锚仍查期望波，不被 _latest_wave_dir 拖走。
    # ------------------------------------------------------------------

    def test_index_anchors_pinned_wave_ignores_larger_fake_dir(self):
        tmp = self._mk_root("vm-w118-m13p-")
        raw = tmp / "evidence" / "raw"
        # 真实期望波 w116 的 index（prev = REGISTRY_SHA，登记表有）
        wd = raw / "w116"
        wd.mkdir(parents=True)
        (wd / "index.md").write_text("\n".join([
            "# index 合成", "base = " + self.REGISTRY_SHA, "code_tree = pending",
            "final_evidence_tree = pending",
            "prev_final_evidence_tree = " + self.REGISTRY_SHA,
        ]) + "\n", encoding="utf-8")
        (tmp / "docs").mkdir()
        (tmp / "docs" / "w105-dispatch.md").write_text(
            "## 五、CI 四字段\n\n| `1` | Build | `" + self.REGISTRY_SHA + "` |\n",
            encoding="utf-8")
        # 伪造更大波号 w120 的 index（prev 指向不存在的假 sha）
        fake = raw / "w120"
        fake.mkdir()
        (fake / "index.md").write_text("\n".join([
            "# index 合成", "base = " + self.SHA_C40, "code_tree = pending",
            "final_evidence_tree = pending",
            "prev_final_evidence_tree = " + self.SHA_C40,
        ]) + "\n", encoding="utf-8")
        # 钉波 116：查 w116 的 index，假 w120 不被拖走（无 git ⇒ 只查登记表，
        # REGISTRY_SHA 在表内 ⇒ 零 FAULT；若仍用 _latest_wave_dir 会查 w120 ⇒ FAULT）。
        self.assertEqual([], VM.check_index_anchors(str(tmp), expect_wave=116))

    def test_index_anchors_pinned_wave_missing_dir_is_fault(self):
        tmp = self._mk_root("vm-w118-m13p-miss-")
        faults = VM.check_index_anchors(str(tmp), expect_wave=116)
        self.assertTrue(any("指定的证据目录不存在" in f for f in faults), faults)

    def test_index_anchors_unpinned_keeps_latest_semantics(self):
        # 回归：不传 expect_wave 保留 _latest_wave_dir 老口径（选最大波 w120）。
        tmp = self._mk_root("vm-w118-m13p-old-")
        raw = tmp / "evidence" / "raw"
        wd = raw / "w116"
        wd.mkdir(parents=True)
        (wd / "index.md").write_text("\n".join([
            "# index 合成", "base = " + self.SHA_A40, "code_tree = pending",
            "final_evidence_tree = pending",
            "prev_final_evidence_tree = " + self.REGISTRY_SHA,
        ]) + "\n", encoding="utf-8")
        fake = raw / "w120"
        fake.mkdir()
        (fake / "index.md").write_text("\n".join([
            "# index 合成", "base = " + self.SHA_A40, "code_tree = pending",
            "final_evidence_tree = pending",
            "prev_final_evidence_tree = " + self.SHA_C40,
        ]) + "\n", encoding="utf-8")
        (tmp / "docs").mkdir()
        (tmp / "docs" / "w105-dispatch.md").write_text(
            "## 五、CI 四字段\n\n| `1` | Build | `" + self.REGISTRY_SHA + "` |\n",
            encoding="utf-8")
        faults = VM.check_index_anchors(str(tmp))
        self.assertTrue(any("登记表" in f for f in faults), faults)

    # ------------------------------------------------------------------
    # W118（E-118-03 / ⑩″）：纸 at 早于纸内最晚工具时间戳（追加内容不更新
    # at 的三次实锤形态）⇒ 必红；at 晚于全部内容 ts ⇒ 不红。
    # ------------------------------------------------------------------

    def test_paper_at_older_than_body_ts_is_fault(self):
        tmp, paper = self._at_anchor_git_tree(
            "at   = 2026-12-11T17:55Z（追加附表后未更新 at）")
        text = paper.read_text(encoding="utf-8")
        text += ("note = ⑤ W117 主批 run：created 2026-12-12T05:08:07Z\n")
        paper.write_text(text, encoding="utf-8")
        faults = VM.check_paper_binding(str(paper), str(tmp))
        self.assertTrue(any("早于纸内最晚工具时间戳" in f for f in faults), faults)

    def test_paper_at_newer_than_body_ts_passes(self):
        tmp, paper = self._at_anchor_git_tree(
            "at   = 2099-01-01T00:00Z（晚于 BASE 与全部内容 ts）")
        text = paper.read_text(encoding="utf-8")
        text += ("note = ⑤ W117 主批 run：created 2026-12-12T05:08:07Z\n"
                 "arch-guard-selftest: head = x  at = 2026-12-12T04:05:39Z\n")
        paper.write_text(text, encoding="utf-8")
        self._append_silent_ok(paper)
        self.assertEqual([], VM.check_paper_binding(str(paper), str(tmp)))

    # ------------------------------------------------------------------
    # W118（E-118-06 / V9 堵口）：g6 纸缺 g10-exc 静默控制 OK 行 ⇒ 必红；
    # 有该行 ⇒ 不红（正控防空转）。
    # ------------------------------------------------------------------

    def test_silent_control_ok_line_missing_is_fault(self):
        tmp, paper = self._at_anchor_git_tree(
            "at   = 2099-01-01T00:00Z（晚于 BASE 提交）")
        faults = VM.check_paper_binding(str(paper), str(tmp))
        self.assertTrue(any("缺静默控制 OK 行" in f for f in faults), faults)

    def test_silent_control_ok_line_present_passes(self):
        tmp, paper = self._at_anchor_git_tree(
            "at   = 2099-01-01T00:00Z（晚于 BASE 提交）")
        self._append_silent_ok(paper)
        self.assertEqual([], VM.check_paper_binding(str(paper), str(tmp)))

    # ------------------------------------------------------------------
    # W118（E-118-01 / ⑭）：交付件占位字面 fail-closed 扫描。
    # ------------------------------------------------------------------

    def _deliverable_tree(self):
        tmp = self._mk_root("vm-w118-ph-")
        (tmp / "evidence" / "raw" / "w118").mkdir(parents=True)
        (tmp / "docs" / "analysis").mkdir(parents=True)
        return tmp

    def test_placeholder_literal_in_deliverable_is_fault(self):
        tmp = self._deliverable_tree()
        (tmp / "evidence" / "raw" / "w118" / "index.md").write_text(
            "# index\nAWAITING = ② 已回填（收尾批：`CODE_TREE_SHA`）\n",
            encoding="utf-8")
        faults = VM.check_placeholders(str(tmp), "118")
        self.assertTrue(any("交付件占位字面" in f for f in faults), faults)

    def test_placeholder_literal_in_dispatch_is_fault(self):
        tmp = self._deliverable_tree()
        (tmp / "docs" / "w118-dispatch.md").write_text(
            "# dispatch\n功能占比累计 **FUNC_CUM_PLACEHOLDER** ⚠️\n",
            encoding="utf-8")
        faults = VM.check_placeholders(str(tmp), "118")
        self.assertTrue(any("交付件占位字面" in f for f in faults), faults)

    def test_placeholder_scan_clean_tree_passes(self):
        tmp = self._deliverable_tree()
        (tmp / "evidence" / "raw" / "w118" / "index.md").write_text(
            "# index\nfinal_evidence_tree = pending\ncode_tree = pending\n",
            encoding="utf-8")
        (tmp / "docs" / "w118-dispatch.md").write_text(
            "# dispatch\nBASE = `c645a9a0`（外部真值 push event before）\n",
            encoding="utf-8")
        self.assertEqual([], VM.check_placeholders(str(tmp), "118"))

    def test_placeholder_scan_missing_wave_dir_is_fault(self):
        tmp = self._mk_root("vm-w118-ph-miss-")
        faults = VM.check_placeholders(str(tmp), "118")
        self.assertTrue(any("指定的证据目录不存在" in f for f in faults), faults)
        # 无 evidence/raw（latest 路径）同样 fail-closed。
        faults2 = VM.check_placeholders(str(tmp))
        self.assertTrue(any("无 w<N> 证据目录" in f for f in faults2), faults2)


class Wave119RangeTests(unittest.TestCase):
    """W119（判据第 ⑧ 层「射程真实化」）：每条新判据的行为用例。

    对应 E-119-02（⑩″ 扩面 + 上界）/ E-119-03（⑬ 脚本锚）/ E-119-04（⑭ 扩面 +
    PENDING 窄规则 + allowlist 收窄）/ E-119-06（⑫ 全仓钉波）/ E-119-05（⑮ 措辞锚）。
    """

    def _root(self, prefix):
        root = Path(tempfile.mkdtemp(prefix=prefix))
        self.addCleanup(shutil.rmtree, str(root), True)
        return root

    def _paper(self, root, wave, at_line, body=""):
        wd = root / "evidence" / "raw" / ("w%d" % wave)
        wd.mkdir(parents=True, exist_ok=True)
        paper = wd / ("g6_selftest_w%d.txt" % wave)
        paper.write_text("\n".join([
            "# g6 合成", "wave = w%d" % wave, "head = " + "a" * 40,
            at_line, body,
        ]) + "\n", encoding="utf-8")
        return paper

    # ---- ⑩″ 扩面 + 上下界 ----

    def test_timeline_lower_bound_is_fault(self):
        root = self._root("vm-w119-tl-low-")
        self._paper(root, 119, "at   = 2026-12-12T08:00Z",
                    "note = created 2026-12-12T09:00:00Z")
        faults = VM.check_paper_timeline(str(root), 119)
        self.assertTrue(any("早于纸内最晚时间戳" in f for f in faults), faults)

    def test_timeline_upper_bound_fault_when_at_is_in_future(self):
        root = self._root("vm-w119-tl-up-")
        self._paper(root, 119, "at   = 2099-01-01T00:00Z")
        faults = VM.check_paper_timeline(str(root), 119)
        self.assertTrue(any("晚于文件最后写入/提交时刻" in f for f in faults), faults)

    def test_timeline_clean_paper_passes(self):
        root = self._root("vm-w119-tl-ok-")
        self._paper(root, 119, "at   = 2026-12-12T09:00Z",
                    "note = tool ts 2026-12-12T08:40:00Z")
        self.assertEqual([], VM.check_paper_timeline(str(root), 119))

    def test_timeline_missing_at_is_fault(self):
        root = self._root("vm-w119-tl-miss-")
        self._paper(root, 119, "note = 无 at 行")
        faults = VM.check_paper_timeline(str(root), 119)
        self.assertTrue(any("缺 `at" in f for f in faults), faults)

    def test_timeline_covers_green_paper_not_only_g6(self):
        # 射程：终态绿纸同在本检查面（W118 只挂 g6 的缺口）。
        root = self._root("vm-w119-tl-green-")
        wd = root / "evidence" / "raw" / "w119"
        wd.mkdir(parents=True)
        (wd / "verify_manifests_w119_final.txt").write_text(
            "# 绿纸\nat   = 2026-12-12T08:00Z\nsummary: rows=1  "
            "ts 2026-12-12T09:30:00Z\n", encoding="utf-8")
        faults = VM.check_paper_timeline(str(root), 119)
        self.assertTrue(any("verify_manifests_w119_final.txt" in f for f in faults), faults)

    # ---- ⑬ 脚本锚 ----

    def test_silent_control_call_removed_is_fault(self):
        root = self._root("vm-w119-sc-")
        (root / "scripts").mkdir()
        (root / "scripts" / "arch-guard-selftest.sh").write_text(
            "run_g10_exc_control() {\n  echo OK\n}\n", encoding="utf-8")
        faults = VM.check_silent_control_script(str(root))
        self.assertTrue(any("调用数 0" in f for f in faults), faults)

    def test_silent_control_call_present_passes(self):
        root = self._root("vm-w119-sc-ok-")
        (root / "scripts").mkdir()
        # W120 起函数体必须含实质调用（run_guard + m_g10_exc），否则函数体锚判红。
        (root / "scripts" / "arch-guard-selftest.sh").write_text(
            "run_g10_exc_control() {\n"
            "  local T=\"$WORK/t\" OUT=\"$WORK/o\"\n"
            "  m_g10_exc \"$T\"\n"
            "  run_guard \"$T\" \"$OUT\" > /dev/null\n"
            "}\nmain() {\n  run_g10_exc_control\n}\n",
            encoding="utf-8")
        self.assertEqual([], VM.check_silent_control_script(str(root)))

    def test_silent_control_commented_call_is_fault(self):
        root = self._root("vm-w119-sc-cmt-")
        (root / "scripts").mkdir()
        (root / "scripts" / "arch-guard-selftest.sh").write_text(
            "run_g10_exc_control() {\n  echo OK\n}\n#  run_g10_exc_control\n",
            encoding="utf-8")
        faults = VM.check_silent_control_script(str(root))
        self.assertTrue(any("调用数 0" in f for f in faults), faults)

    # ---- ⑫ 全仓钉波 ----

    def test_future_wave_dir_is_fault(self):
        root = self._root("vm-w119-fw-")
        (root / ".github" / "workflows").mkdir(parents=True)
        (root / ".github" / "workflows" / "build.yml").write_text(
            "env:\n  CURRENT_WAVE: '119'\n", encoding="utf-8")
        (root / "evidence" / "raw" / "w120").mkdir(parents=True)
        faults = VM.check_no_future_waves(str(root))
        self.assertTrue(any("> CURRENT_WAVE" in f for f in faults), faults)

    def test_current_wave_only_is_clean(self):
        root = self._root("vm-w119-fw-ok-")
        (root / ".github" / "workflows").mkdir(parents=True)
        (root / ".github" / "workflows" / "build.yml").write_text(
            "env:\n  CURRENT_WAVE: '119'\n", encoding="utf-8")
        (root / "evidence" / "raw" / "w119").mkdir(parents=True)
        self.assertEqual([], VM.check_no_future_waves(str(root)))

    # ---- ⑮ 措辞锚 ----

    def test_unbounded_claim_is_fault(self):
        root = self._root("vm-w119-wd-")
        wd = root / "evidence" / "raw" / "w119"
        wd.mkdir(parents=True)
        (wd / "index.md").write_text(
            "# index\n③ g8 全链零 FAULT + 负控必红\n", encoding="utf-8")
        faults = VM.check_claim_wording(str(root), 119)
        self.assertTrue(any("宣称强度未限定" in f for f in faults), faults)

    def test_bounded_claim_passes(self):
        root = self._root("vm-w119-wd-ok-")
        wd = root / "evidence" / "raw" / "w119"
        wd.mkdir(parents=True)
        (wd / "index.md").write_text(
            "# index\n③ g8 全链零 FAULT（声明绑定；git 可用时条件成立才必红）\n",
            encoding="utf-8")
        self.assertEqual([], VM.check_claim_wording(str(root), 119))

    # ---- ⑭ 扩面 ----

    def test_placeholder_in_numbers_json_is_fault(self):
        root = self._root("vm-w119-ph-num-")
        wd = root / "evidence" / "raw" / "w119"
        wd.mkdir(parents=True)
        (wd / "numbers.json").write_text(
            '{"wave": "w119", "note": "FUNC_CUM_PLACEHOLDER"}\n', encoding="utf-8")
        faults = VM.check_placeholders(str(root), "119")
        self.assertTrue(any("numbers.json" in f for f in faults), faults)

    def test_placeholder_in_evidence_paper_is_fault(self):
        root = self._root("vm-w119-ph-paper-")
        wd = root / "evidence" / "raw" / "w119"
        wd.mkdir(parents=True)
        (wd / "g6_selftest_w119.txt").write_text(
            "# g6\nnote = SCANNED_PLACEHOLDER\n", encoding="utf-8")
        faults = VM.check_placeholders(str(root), "119")
        self.assertTrue(any("g6_selftest_w119.txt" in f for f in faults), faults)

    def test_pending_assignment_in_ledger_section_is_fault(self):
        root = self._root("vm-w119-ph-pend-")
        wd = root / "evidence" / "raw" / "w119"
        wd.mkdir(parents=True)
        (root / "docs").mkdir()
        (root / "docs" / "06-deferred-ledger.md").write_text(
            "### W119 段（合成本）\n\n> w46 scanned=PENDING\n", encoding="utf-8")
        faults = VM.check_placeholders(str(root), "119")
        self.assertTrue(any("机器数字仍是 PENDING" in f for f in faults), faults)

    def test_base_sha_literal_is_no_longer_allowlisted(self):
        root = self._root("vm-w119-ph-allow-")
        wd = root / "evidence" / "raw" / "w119"
        wd.mkdir(parents=True)
        (wd / "index.md").write_text(
            "# index\n② base 取自 BASE_SHA\n", encoding="utf-8")
        faults = VM.check_placeholders(str(root), "119")
        self.assertTrue(any("BASE_SHA" in f for f in faults), faults)


    def test_prev_final_tree_must_equal_base(self):
        # ⑯-c：M11′ 形态 —— prev 回指本波主批（≠ base）⇒ 必红。
        root = self._root("vm-w119-prev-")
        wd = root / "evidence" / "raw" / "w119"
        wd.mkdir(parents=True)
        (wd / "index.md").write_text("\n".join([
            "# index",
            "base = " + "a" * 40,
            "code_tree = pending",
            "final_evidence_tree = pending",
            "prev_final_evidence_tree = " + "b" * 40,
        ]) + "\n", encoding="utf-8")
        faults = VM.check_index_anchors(str(root), 119)
        self.assertTrue(any("承接链幂等破坏" in f for f in faults), faults)

    def test_prev_equal_base_has_no_idempotence_fault(self):
        root = self._root("vm-w119-prev-ok-")
        wd = root / "evidence" / "raw" / "w119"
        wd.mkdir(parents=True)
        (wd / "index.md").write_text("\n".join([
            "# index",
            "base = " + "a" * 40,
            "code_tree = pending",
            "final_evidence_tree = pending",
            "prev_final_evidence_tree = " + "a" * 40,
        ]) + "\n", encoding="utf-8")
        faults = VM.check_index_anchors(str(root), 119)
        self.assertFalse(any("承接链幂等破坏" in f for f in faults), faults)


    # ---- ⑯-b 内嵌执行头锚 ----

    def _binding_root(self, embedded_head):
        root = self._root("vm-w119-emb-")
        wd = root / "evidence" / "raw" / "w119"
        wd.mkdir(parents=True)
        head = "a" * 40
        (wd / "index.md").write_text("\n".join([
            "# index", "base = " + head, "code_tree = pending",
            "final_evidence_tree = pending",
            "prev_final_evidence_tree = " + head,
        ]) + "\n", encoding="utf-8")
        paper = wd / "g6_selftest_w119.txt"
        paper.write_text("\n".join([
            "# g6 合成", "wave = w119", "head = " + head,
            "at   = 2026-12-12T09:00Z",
            "arch-guard-selftest: head = %s  at = 2026-12-12T08:00:00Z" % embedded_head,
        ]) + "\n", encoding="utf-8")
        return root, paper

    def test_embedded_selftest_head_mismatch_is_fault(self):
        root, paper = self._binding_root("b" * 40)
        faults = VM.check_paper_binding(str(paper), str(root))
        self.assertTrue(any("内嵌执行头与纸身份不符" in f for f in faults), faults)

    def test_embedded_selftest_head_matches_passes(self):
        root, paper = self._binding_root("a" * 40)
        faults = VM.check_paper_binding(str(paper), str(root))
        self.assertFalse(any("内嵌执行头" in f for f in faults), faults)

    def test_embedded_selftest_head_missing_is_fault(self):
        root, paper = self._binding_root("a" * 40)
        text = paper.read_text(encoding="utf-8").replace(
            "arch-guard-selftest: head = " + "a" * 40 + "  at = 2026-12-12T08:00:00Z", "")
        paper.write_text(text, encoding="utf-8")
        faults = VM.check_paper_binding(str(paper), str(root))
        self.assertTrue(any("内嵌执行头行数 0 != 1" in f for f in faults), faults)


class Wave120RangeTests(unittest.TestCase):
    """W120（判据第九层「伪造成本抬升层」）：每条新判据的行为用例。

    对应 E-120-03（⑯-d 收尾批内容稳定锚）/ E-120-06（⑬ 函数体实质锚）/
    E-120-07（⑮ 语义族）。⑯-d 需要真实 git 历史（code_tree vs 工作树），
    用临时 git 仓构造主批 / 收尾批两态。
    """

    def _root(self, prefix):
        root = Path(tempfile.mkdtemp(prefix=prefix))
        self.addCleanup(shutil.rmtree, str(root), True)
        return root

    def _git(self, root, *args):
        import subprocess
        env = dict(os.environ)
        env.pop("GIT_DIR", None)
        return subprocess.run(
            ["git", "-C", str(root)] + list(args), capture_output=True,
            text=True, env=env, cwd=str(root))

    def _git_commit_all(self, root, msg):
        env_note = ["-c", "user.name=t", "-c", "user.email=t@example",
                    "-c", "commit.gpgsign=false"]
        self._git(root, "add", "-A")
        r = self._git(root, *env_note, "commit", "-q", "-m", msg)
        self.assertEqual(0, r.returncode, r.stderr)
        return self._git(root, "rev-parse", "HEAD").stdout.strip()

    # ---- ⑯-d 收尾批内容稳定锚 ----

    def _stability_root(self, prefix, paper_lines_main, paper_lines_closing,
                        append_lines=()):
        root = self._root(prefix)
        r = self._git(root, "init", "-q")
        self.assertEqual(0, r.returncode, r.stderr)
        wd = root / "evidence" / "raw" / "w120"
        wd.mkdir(parents=True)
        (wd / "index.md").write_text(
            "# index\ncode_tree = pending\n", encoding="utf-8")
        paper = wd / "g7_secretgate_w120.txt"
        paper.write_text("\n".join(paper_lines_main) + "\n", encoding="utf-8")
        code_tree = self._git_commit_all(root, "W120 主批")
        (wd / "index.md").write_text(
            "# index\ncode_tree = %s\n" % code_tree, encoding="utf-8")
        paper.write_text(
            "\n".join(list(paper_lines_closing) + list(append_lines)) + "\n",
            encoding="utf-8")
        return root

    def test_paper_tool_ts_rewrite_is_fault(self):
        # W119 g7 现场形态：收尾批把纸内工具 ts 改早（at 同步钉值）⇒ 必红。
        root = self._stability_root(
            "vm-w120-ps-rw-",
            ["# g7", "wave = w120", "head = " + "a" * 40,
             "at   = 2026-12-12T11:33Z",
             "w46-local-secret-gate: summary at = 2026-12-12T11:32:41Z"],
            ["# g7", "wave = w120", "head = " + "a" * 40,
             "at   = 2026-12-12T11:30Z",
             "w46-local-secret-gate: summary at = 2026-12-12T11:23:37Z"])
        faults = VM.check_paper_content_stability(str(root), 120)
        self.assertTrue(any("收尾批被改写" in f for f in faults), faults)

    def test_paper_identity_lines_and_appends_pass(self):
        # 白名单形态：commit 行回填 + at 更新 + 追加登记行 ⇒ 不判红。
        root = self._stability_root(
            "vm-w120-ps-ok-",
            ["# g0", "wave = w120", "head = " + "a" * 40,
             "at   = 2026-12-12T10:45Z",
             "note = ①②③"],
            ["# g0", "wave = w120", "head = " + "a" * 40,
             "commit = " + "b" * 40,
             "at   = 2026-12-12T11:30Z",
             "note = ①②③"],
            ["| 48969215141 | Build | " + "b" * 40 + "| W120 主批 tip |",
             "       created 2026-12-12T11:40:00Z"])
        faults = VM.check_paper_content_stability(str(root), 120)
        self.assertEqual([], faults)

    def test_paper_deletion_is_fault(self):
        # 收尾批删除既有行（把晚 ts 行整行删掉）⇒ 必红（改写 / 删除同判）。
        root = self._stability_root(
            "vm-w120-ps-del-",
            ["# g7", "wave = w120", "head = " + "a" * 40,
             "at   = 2026-12-12T11:33Z",
             "w46-local-secret-gate: summary at = 2026-12-12T11:32:41Z"],
            ["# g7", "wave = w120", "head = " + "a" * 40,
             "at   = 2026-12-12T11:33Z"])
        faults = VM.check_paper_content_stability(str(root), 120)
        self.assertTrue(any("收尾批被改写" in f for f in faults), faults)

    def test_stability_pending_code_tree_notes_and_passes(self):
        # 主批阶段 code_tree=pending ⇒ NOTE 跳过（返回空，不判红）。
        root = self._root("vm-w120-ps-pend-")
        wd = root / "evidence" / "raw" / "w120"
        wd.mkdir(parents=True)
        (wd / "index.md").write_text("# index\ncode_tree = pending\n", encoding="utf-8")
        (wd / "g7_secretgate_w120.txt").write_text("# g7\n", encoding="utf-8")
        self.assertEqual([], VM.check_paper_content_stability(str(root), 120))

    # ---- ⑬ 函数体实质锚 ----

    def _selftest_script(self, body_lines):
        root = self._root("vm-w120-sc-")
        (root / "scripts").mkdir()
        (root / "scripts" / "arch-guard-selftest.sh").write_text(
            "run_g10_exc_control() {\n%s\n}\nmain() {\n  run_g10_exc_control\n}\n"
            % "\n".join(body_lines), encoding="utf-8")
        return root

    def test_silent_control_noop_body_is_fault(self):
        # EXT-M S2-1：定义/调用各 1 但函数体 no-op 化 ⇒ 旧判据全绿，函数体锚必红。
        root = self._selftest_script(["  : # no-op"])
        faults = VM.check_silent_control_script(str(root))
        self.assertTrue(any("非注释行" in f and "`run_guard`" in f for f in faults), faults)
        self.assertTrue(any("`run_guard`" in f for f in faults), faults)

    def test_silent_control_substantive_body_passes(self):
        root = self._selftest_script([
            '  local T="$WORK/tree-g10-exc"',
            '  m_g10_exc "$T"',
            '  run_guard "$T" "$OUT" > /dev/null',
        ])
        self.assertEqual([], VM.check_silent_control_script(str(root)))

    # ---- ⑮ 语义族 ----

    def _wording_root(self, text):
        root = self._root("vm-w120-wd-")
        wd = root / "evidence" / "raw" / "w120"
        wd.mkdir(parents=True)
        (wd / "index.md").write_text(text, encoding="utf-8")
        return root

    def test_unbounded_claim_variants_are_fault(self):
        # EXT-M S2-4：近义改写（「零 FAULT」「全链 0 FAULT」「全链零FAULT」）同判。
        for variant in ("全链 0 FAULT", "零 FAULT", "全链零FAULT"):
            root = self._wording_root(
                "# index\n③ 本波 %s + 负控必红\n" % variant)
            faults = VM.check_claim_wording(str(root), 120)
            self.assertTrue(any("宣称强度未限定" in f for f in faults),
                            "%s 未判红：%s" % (variant, faults))

    def test_bounded_claim_variant_passes(self):
        root = self._wording_root(
            "# index\n③ 本波 零 FAULT（声明绑定 + 条件成立时必红）\n")
        self.assertEqual([], VM.check_claim_wording(str(root), 120))

class Wave121RangeTests(unittest.TestCase):
    """W121（裁决落地波）：⑬ 注释过滤 / ⑯-d 假 sha fail-closed 的行为用例。

    对应 E 报告 P2-1（⑬ 函数体锚 token 仅在注释 ⇒ 必红）与 M 报告 P2-1
    （code_tree 假 sha ⇒ ⑯-d 整锚空转，须 FAULT 而非逐纸 NOTE）。
    ⑯-d 用例需要真实 git 历史（复用 Wave120RangeTests 的构造法）。
    """

    def _root(self, prefix):
        root = Path(tempfile.mkdtemp(prefix=prefix))
        self.addCleanup(shutil.rmtree, str(root), True)
        return root

    def _git(self, root, *args):
        import subprocess
        env = dict(os.environ)
        env.pop("GIT_DIR", None)
        return subprocess.run(
            ["git", "-C", str(root)] + list(args), capture_output=True,
            text=True, env=env, cwd=str(root))

    def _git_commit_all(self, root, msg):
        env_note = ["-c", "user.name=t", "-c", "user.email=t@example",
                    "-c", "commit.gpgsign=false"]
        self._git(root, "add", "-A")
        r = self._git(root, *env_note, "commit", "-q", "-m", msg)
        self.assertEqual(0, r.returncode, r.stderr)
        return self._git(root, "rev-parse", "HEAD").stdout.strip()

    # ---- ⑬ 函数体锚 · 注释过滤（E 报告 P2-1 / R1 实测形态） ----

    def _selftest_script(self, body_lines):
        root = self._root("vm-w121-sc-")
        (root / "scripts").mkdir()
        (root / "scripts" / "arch-guard-selftest.sh").write_text(
            "run_g10_exc_control() {\n%s\n}\nmain() {\n  run_g10_exc_control\n}\n"
            % "\n".join(body_lines), encoding="utf-8")
        return root

    def test_silent_control_tokens_only_in_comments_is_fault(self):
        # R1 实测：两条实质调用注成注释（定义行 / 顶层调用 / 纸面 OK 行全不动）
        # ⇒ 旧实现 body_text 子串仍在、三面全绿而静默控制已空转。W121 起必红。
        root = self._selftest_script([
            '  local T="$WORK/tree-g10-exc"',
            '  # m_g10_exc "$T"',
            '  # run_guard "$T" "$OUT" > /dev/null',
        ])
        faults = VM.check_silent_control_script(str(root))
        self.assertTrue(any("非注释行" in f and "`run_guard`" in f for f in faults),
                        faults)
        self.assertTrue(any("非注释行" in f and "`m_g10_exc`" in f for f in faults),
                        faults)

    def test_silent_control_trailing_comment_still_counts(self):
        # 行尾注释不算注释化：`run_guard x # note` 仍是实质调用（与 G24 ② 口径一致）。
        root = self._selftest_script([
            '  local T="$WORK/tree-g10-exc"',
            '  m_g10_exc "$T" # 注入变异',
            '  run_guard "$T" "$OUT" > /dev/null # 执行守卫',
        ])
        self.assertEqual([], VM.check_silent_control_script(str(root)))

    # ---- ⑯-d · code_tree 假 sha fail-closed（M 报告 P2-1 / P1 事实链 1） ----

    def test_stability_fake_code_tree_is_fault_not_note(self):
        # 实测：index code_tree 与纸 commit 同步改成 40hex 假 sha ⇒ 旧实现逐纸走
        # 「收尾批新建纸」NOTE，⑯-d 整体空转仍 rc=0。W121 起整 sha 不存在 ⇒ FAULT。
        root = self._root("vm-w121-ps-fake-")
        self._git(root, "init", "-q")
        wd = root / "evidence" / "raw" / "w121"
        wd.mkdir(parents=True)
        (wd / "index.md").write_text(
            "# index\ncode_tree = %s\n" % ("a" * 40), encoding="utf-8")
        (wd / "g7_secretgate_w121.txt").write_text(
            "# g7\nwave = w121\nhead = %s\n" % ("a" * 40), encoding="utf-8")
        self._git_commit_all(root, "W121 主批")
        faults = VM.check_paper_content_stability(str(root), 121)
        self.assertTrue(any("不是当前仓库的 git 提交对象" in f for f in faults),
                        faults)

    def test_stability_real_code_tree_single_new_paper_still_notes(self):
        # 真 sha + 收尾批新建纸 ⇒ 保留 NOTE 通道（白名单），不误伤。
        root = self._root("vm-w121-ps-new-")
        self._git(root, "init", "-q")
        wd = root / "evidence" / "raw" / "w121"
        wd.mkdir(parents=True)
        (wd / "index.md").write_text("# index\ncode_tree = pending\n", encoding="utf-8")
        (wd / "g7_secretgate_w121.txt").write_text("# g7\n", encoding="utf-8")
        code_tree = self._git_commit_all(root, "W121 主批")
        (wd / "index.md").write_text(
            "# index\ncode_tree = %s\n" % code_tree, encoding="utf-8")
        (wd / "g9_new_in_closing.txt").write_text("# g9 新建纸\n", encoding="utf-8")
        faults = VM.check_paper_content_stability(str(root), 121)
        self.assertEqual([], faults)


if __name__ == "__main__":

    unittest.main(verbosity=2)
