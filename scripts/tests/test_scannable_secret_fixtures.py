"""W179：测试源码不得含 GitHub secret scanning 伙伴模式可整串匹配的明文密钥形态。

背景：W177 主批在 EventReducerTest 夹具写入整串 Google API Key 形态占位值，GitHub
secret scanning 按「Google API Key」伙伴模式命中并开告警（公开仓即 publicly leaked）。
本判据钉住：密钥夹具一律用拼接 / repeat 构造运行期等价值，源码文本不含可被伙伴模式
连续匹配的整串。判据自身的正则字面量跟随 `[`（不在密钥值字符集内）⇒ 不会自命中。
扫描面：全仓 .kt（排除 build/.git 等生成目录）+ scripts/*.py + scripts/tests/*.py。
docs / evidence 面由 3b-ext 与 w46 的「注记不得复述敏感字面」纪律覆盖，不在本判据内。
"""

import os
import re
import unittest
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]  # parents[0]=scripts/tests [1]=scripts [2]=仓库根

# 形态与 GitHub secret scanning 伙伴/自带模式对齐：值字符集内的连续串才算命中；
# 后面只要跟一个字符集外的字符（引号、`[`、`*`、`|`…）即不构成命中。
PATTERNS = {
    "google_api_key": re.compile(r"AIza[0-9A-Za-z_\-]{35}"),
    "aws_access_key_id": re.compile(r"AKIA[0-9A-Z]{16}"),
    "anthropic_key": re.compile(r"sk-ant-[A-Za-z0-9_\-]{20,}"),
    "openai_project_key": re.compile(r"sk-proj-[A-Za-z0-9_\-]{20,}"),
    "github_token": re.compile(r"ghp_[A-Za-z0-9]{30,}"),
}

PRUNED_DIRS = {"build", ".git", ".gradle", ".kotlin", ".workbuddy", "_scratch"}


def _scan_targets():
    for dirpath, dirnames, filenames in os.walk(REPO):
        dirnames[:] = [d for d in dirnames if d not in PRUNED_DIRS]
        for fn in filenames:
            p = Path(dirpath) / fn
            if p.suffix == ".kt":
                yield p
            elif p.suffix == ".py":
                rel = p.relative_to(REPO).as_posix()
                if rel.startswith("scripts/"):
                    yield p


class ScannableSecretFixtureTests(unittest.TestCase):
    def test_guard_patterns_detect_known_shapes(self):
        # 正控（判据自证不得恒真）：拼接构造的样本必须能被对应模式命中。
        samples = {
            "google_api_key": "AI" + "za" + "B" * 35,
            "aws_access_key_id": "AK" + "IA" + "I" * 16,
            "anthropic_key": "sk-ant-" + "a" * 20,
            "openai_project_key": "sk-proj-" + "a" * 20,
            "github_token": "ghp_" + "a" * 30,
        }
        for name, pattern in PATTERNS.items():
            self.assertIsNotNone(
                pattern.search(samples[name]),
                f"正控失效：{name} 模式必须能命中已知形态",
            )

    def test_no_scannable_literals_in_sources(self):
        hits = []
        for p in _scan_targets():
            text = p.read_text(encoding="utf-8", errors="replace")
            for name, pattern in PATTERNS.items():
                for lineno, line in enumerate(text.splitlines(), 1):
                    if pattern.search(line):
                        hits.append(f"{p.relative_to(REPO).as_posix()}:{lineno}:{name}")
        self.assertEqual(
            [],
            hits,
            "源码不得含可被 secret scanning 伙伴模式整串匹配的密钥形态"
            "（夹具请用拼接 / repeat 构造运行期等价值）：\n" + "\n".join(hits),
        )


if __name__ == "__main__":
    unittest.main()
