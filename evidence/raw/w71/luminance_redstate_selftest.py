#!/usr/bin/env python3
"""W71（裁 3 / 外审报告① P1-3）：luminance 数值判据的**红态自证**。

W70 的 luminance_probe.py 已有五格 PASS（绿态）与首轮中央带误判 RED 留档（量测区域
错位的自我证伪），但缺「已知坏显示样本 ⇒ 必 RED」的定向红态（W69 裁 6c「判据脚本必带
必红」纪律）。本脚本补齐双向自证：
  1. 合成**缺陷态样本**：全黑面板（黑底 + 黑字形态，W41「整块黑面板」缺陷的合成复刻）
     ⇒ 判据必须 RED（L_bg < 40 且 C_txt < 25 双低成立）。
  2. 合成**正常态样本**两枚：深底亮字 / 浅底深字 ⇒ 判据必须 PASS（分别行使
     「暗但有对比」与「亮底」两条通过路径）。
  3. 阈值与判定逻辑逐字复刻 evidence/raw/w70/luminance_probe.py v2
     （L_thr=40 / C_thr=25、gray_stats P3/P50/P97、PASS = NOT (L_bg<40 AND C_txt<25)），
     阈值封版同源，不改判据。
判定：三格全符预期（1 RED + 2 PASS）⇒ rc=0（红态自证成立）；任何一格不符 ⇒ rc=1。
伴生证据：本波另实跑 w70 原脚本对真机截图五格复跑 rc=0（好样本绿态在案）。
不修改 W70 历史证据（MANIFEST_w70 覆盖 luminance_probe.py，按 W29 不回改历史证据）。
合成 PNG 为纯程序生成（无隐私面），随本目录留档供外审复核。
"""
import sys
from pathlib import Path

try:
    from PIL import Image, ImageDraw
except ImportError:
    print("FATAL: PIL not available")
    sys.exit(3)

L_THR = 40
C_THR = 25
W, H = 1080, 2400
# 面板框与 w70 v2 同源：x=6%..95%，收起态 y=22%..33%
BOX = (int(W * 0.06), int(H * 0.22), int(W * 0.95), int(H * 0.33))


def gray_stats(img, box):
    # 与 evidence/raw/w70/luminance_probe.py v2 逐字同源
    crop = img.convert("L").crop(box)
    hist = crop.histogram()
    total = sum(hist)
    acc = 0
    p3 = p50 = p97 = 0
    for i, h in enumerate(hist):
        acc += h
        if acc >= total * 0.03 and p3 == 0:
            p3 = i
        if acc >= total * 0.50 and p50 == 0:
            p50 = i
        if acc >= total * 0.97 and p97 == 0:
            p97 = i
    return (float(p3), float(p50), float(p97))


def make_panel(bg, text, path):
    """合成 1080x2400 截图：面板矩形 = bg 色，内嵌 6 行 text 色文字条（模拟文字行）。"""
    img = Image.new("RGB", (W, H), (10, 10, 10))  # App 深色背景
    d = ImageDraw.Draw(img)
    x0, y0, x1, y1 = BOX
    d.rectangle([x0, y0, x1, y1], fill=bg)
    for row in range(6):
        ty = y0 + 40 + row * 60
        d.rectangle([x0 + 30, ty, x0 + 400 + (row % 3) * 60, ty + 24], fill=text)
    img.save(path)
    return path


def main() -> int:
    outdir = Path(__file__).resolve().parent
    samples = [
        (make_panel((0, 0, 0), (0, 0, 0), outdir / "synth_defect_blackpanel.png"), "RED"),
        (make_panel((24, 26, 30), (235, 238, 240), outdir / "synth_good_dark.png"), "PASS"),
        (make_panel((243, 245, 247), (30, 32, 35), outdir / "synth_good_light.png"), "PASS"),
    ]
    print("W71 luminance red-state selftest (L_thr=%d C_thr=%d, logic copied verbatim from w70 v2)" % (L_THR, C_THR))
    print(f"{'sample':40s} {'P3':>5s} {'P50':>5s} {'P97':>5s} {'C_txt':>6s} {'verdict':>8s} {'expect':>8s}")
    all_ok = True
    for path, expect in samples:
        img = Image.open(path)
        p3, p50, p97 = gray_stats(img, BOX)
        c = max(p97 - p50, p50 - p3)
        both_low = (p50 < L_THR) and (c < C_THR)
        verdict = "RED" if both_low else "PASS"
        ok = verdict == expect
        all_ok = all_ok and ok
        print(f"{Path(path).name:40s} {p3:5.0f} {p50:5.0f} {p97:5.0f} {c:6.0f} {verdict:>8s} {expect:>8s} {'OK' if ok else 'MISMATCH'}")
    print("SELFTEST:", "OK (defect sample -> RED, good samples -> PASS; red state proven reachable)" if all_ok else "FAILED")
    return 0 if all_ok else 1


if __name__ == "__main__":
    sys.exit(main())
