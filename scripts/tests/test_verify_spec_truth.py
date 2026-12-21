#!/usr/bin/env python3
"""W121（用户裁决 2）：仓外只读真值源对账的行为用例。

compare_truth() 纯对账核心：正控 + 五类负控（spec_sha / numbers_sha /
current_wave / index.code_tree / index.base 篮改）。解析器另测（index 四字段 /
build.yml 常量 / LF 归一摘要）。
"""

import importlib.util
import unittest
from pathlib import Path

MODULE_PATH = Path(__file__).resolve().parents[1] / "verify_spec_truth.py"
SPEC = importlib.util.spec_from_file_location("verify_spec_truth_w121", MODULE_PATH)
VT = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(VT)

CODE_TREE = "75d143551913f524c379354d7ee9eeedc2893b05"
BASE = "04c51d2ca03037f384f91ab56a2fa7384600a950"
SPEC_SHA = "21e79f67cf0fde9289e81ae0e14f475e70881fc8b9aa65b8adb474a13fb8b3e2"
NUM_SHA = "5b5bcf3e5d7a3ac58148ab9b7823c3183a9152e5b8358b385c9440a66f11f1db"


def make_spec():
    return {
        "wave": "w121",
        "current_wave": "121",
        "reconcile_spec_sha": SPEC_SHA,
        "numbers_sha256": NUM_SHA,
        "index": {
            "base": BASE,
            "code_tree": CODE_TREE,
            "final_evidence_tree": "pending",
            "prev_final_evidence_tree": BASE,
        },
    }


def make_index_fields(**overrides):
    fields = {
        "base": BASE,
        "code_tree": CODE_TREE,
        "final_evidence_tree": "pending",
        "prev_final_evidence_tree": BASE,
    }
    fields.update(overrides)
    return fields


class CompareTruthTests(unittest.TestCase):
    def test_positive_control_passes(self):
        faults, notes = VT.compare_truth(make_spec(), "121", SPEC_SHA, NUM_SHA,
                                         make_index_fields())
        self.assertEqual([], faults)
        self.assertEqual([], notes)

    def test_pending_code_tree_notes_and_skips(self):
        spec = make_spec()
        spec["index"]["code_tree"] = "pending"
        faults, notes = VT.compare_truth(spec, "121", SPEC_SHA, NUM_SHA,
                                         make_index_fields(code_tree="pending"))
        self.assertEqual([], faults)
        self.assertTrue(any("code_tree=pending" in n for n in notes))

    def test_spec_sha_tamper_is_fault(self):
        spec = make_spec()
        spec["reconcile_spec_sha"] = "f" * 64
        faults, _ = VT.compare_truth(spec, "121", SPEC_SHA, NUM_SHA,
                                     make_index_fields())
        self.assertTrue(any("reconcile_spec_sha" in f for f in faults), faults)

    def test_numbers_sha_tamper_is_fault(self):
        spec = make_spec()
        spec["numbers_sha256"] = "e" * 64
        faults, _ = VT.compare_truth(spec, "121", SPEC_SHA, NUM_SHA,
                                     make_index_fields())
        self.assertTrue(any("numbers_sha256" in f for f in faults), faults)

    def test_current_wave_tamper_is_fault(self):
        spec = make_spec()
        spec["current_wave"] = "999"
        faults, _ = VT.compare_truth(spec, "121", SPEC_SHA, NUM_SHA,
                                     make_index_fields())
        self.assertTrue(any("current_wave" in f for f in faults), faults)

    def test_index_code_tree_tamper_is_fault(self):
        spec = make_spec()
        spec["index"]["code_tree"] = "a" * 40
        faults, _ = VT.compare_truth(spec, "121", SPEC_SHA, NUM_SHA,
                                     make_index_fields())
        self.assertTrue(any("index.code_tree" in f for f in faults), faults)

    def test_index_base_tamper_is_fault(self):
        spec = make_spec()
        spec["index"]["base"] = "b" * 40
        faults, _ = VT.compare_truth(spec, "121", SPEC_SHA, NUM_SHA,
                                     make_index_fields())
        self.assertTrue(any("index.base" in f for f in faults), faults)


class ParseTests(unittest.TestCase):
    def test_parse_index_fields(self):
        text = ("# index\n"
                "base = %s\n"
                "code_tree = %s\n"
                "final_evidence_tree = pending\n"
                "prev_final_evidence_tree = %s\n" % (BASE, CODE_TREE, BASE))
        fields = VT.parse_index_fields(text)
        self.assertEqual(BASE, fields["base"])
        self.assertEqual(CODE_TREE, fields["code_tree"])
        self.assertEqual("pending", fields["final_evidence_tree"])
        self.assertEqual(BASE, fields["prev_final_evidence_tree"])

    def test_read_ci_constant(self):
        text = "  CURRENT_WAVE: '121'\n  RECONCILE_SPEC_SHA: '%s'\n" % SPEC_SHA
        self.assertEqual("121", VT.read_ci_constant(text, "CURRENT_WAVE"))
        self.assertEqual(SPEC_SHA, VT.read_ci_constant(text, "RECONCILE_SPEC_SHA"))
        self.assertIsNone(VT.read_ci_constant(text, "ABSENT_CONST"))

    def test_normalized_sha256_folds_crlf(self):
        self.assertEqual(VT.normalized_sha256(b"a\nb\n"),
                         VT.normalized_sha256(b"a\r\nb\r\n"))


if __name__ == "__main__":
    unittest.main(verbosity=2)
