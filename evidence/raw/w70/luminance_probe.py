#!/usr/bin/env python3
"""W24-01 数值判据：对 W69 五张四态 PNG 计算**思考面板内**亮度与文字对比度。

判据（台账 W24-01 行「验收判据」原文）：中心像素亮度与文字对比度**不得同时低于阈值**。
  面板框：经实图核定（ViewImage 逐张定位，布局双主题同构）——
    收起态 y=22%..33%、展开态/中间帧 y=22%..39%，x=6%..95%（应用栏打码带 y=125..330 之上不取）。
  L_bg  = 面板内灰度 P50（面板底色代理，0-255）
  C_txt = max(P97 - P50, P50 - P3)（文字对底对比度代理：深底亮字取上支、亮底深字取下支）
  阈值（本脚本封版）：L_thr = 40、C_thr = 25
  通过 = NOT (L_bg < 40 AND C_txt < 25) —— 只有「暗且无对比」（黑底黑字/全黑面板形态）才判红。
深色主题预期：L_bg 低、C_txt 高 ⇒ 通过；浅色主题预期：L_bg 高 ⇒ 通过。
空命中语义：输入 PNG 不足 5 张 ⇒ 输出 MISSING 列表并 rc=2，不得静默按通过计。
量测区域错位红线：面板框外像素不参与统计（W70 首轮用中央带全幅量测把深色 App 背景
  误计入面板底色，dark_preview/midframe 误判 RED —— 该形态为量测 bug、非显示缺陷，
  已由本版收框修正；首轮结果留档 luminance_probe_result_centralband.txt）。
"""
import sys
from pathlib import Path

try:
    from PIL import Image
except ImportError:
    print("FATAL: PIL not available")
    sys.exit(3)

SRC = Path(__file__).resolve().parent.parent / "w69"
# (文件名, 面板框 y 上, y 下) —— 单位为图高比例；x 恒 6%..95%
FILES = [
    ("dev_w24_light_preview.png", 0.22, 0.33),
    ("dev_w24_light_expanded.png", 0.22, 0.39),
    ("dev_w24_dark_preview.png", 0.22, 0.33),
    ("dev_w24_dark_expanded.png", 0.22, 0.39),
    ("dev_w24_dark_midframe.png", 0.22, 0.39),
]
L_THR = 40
C_THR = 25


def gray_stats(img: Image.Image, box):
    crop = img.convert("L").crop(box)
    hist = crop.histogram()
    total = sum(hist)
    if total == 0:
        return (0.0, 0.0, 0.0, 0.0)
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


def main() -> int:
    missing = [f for f, _, _ in FILES if not (SRC / f).exists()]
    if missing:
        print("MISSING:", ", ".join(missing))
        return 2
    print("W24-01 luminance probe v2 (panel-boxed; L_thr=%d C_thr=%d)" % (L_THR, C_THR))
    print("L_bg = panel P50; C_txt = max(P97-P50, P50-P3); PASS = NOT (L_bg<L_thr AND C_txt<C_thr)")
    print(f"{'file':32s} {'P3':>5s} {'P50':>5s} {'P97':>5s} {'C_txt':>6s} {'verdict':>8s}")
    any_red = False
    for name, y0, y1 in FILES:
        img = Image.open(SRC / name)
        w, h = img.size
        box = (int(w * 0.06), int(h * y0), int(w * 0.95), int(h * y1))
        p3, p50, p97 = gray_stats(img, box)
        c = max(p97 - p50, p50 - p3)
        both_low = (p50 < L_THR) and (c < C_THR)
        verdict = "RED" if both_low else "PASS"
        if both_low:
            any_red = True
        print(f"{name:32s} {p3:5.0f} {p50:5.0f} {p97:5.0f} {c:6.0f} {verdict:>8s}  (box y={y0:.2f}..{y1:.2f} size={w}x{h})")
    print("VERDICT:", "RED (panel has both low luminance and low contrast)" if any_red else "PASS (no cell has both L_bg and C_txt below threshold)")
    return 1 if any_red else 0


if __name__ == "__main__":
    sys.exit(main())
