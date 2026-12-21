#!/usr/bin/env python3
"""W72 深色思考面板判据级截图的数值复核（w70 luminance_probe.py 同源口径）。

判据（台账 W24-01 行）：中心像素亮度与文字对比度不得同时低于阈值。
  阈值 L_thr=40 / C_thr=25；框 x=6%..95%、y=22%..39%（w70 封版面板框）
  L_bg = 灰度 P50；C_txt = max(P97-P50, P50-P3)
  RED = (L_bg < 40 AND C_txt < 25) —— 仅「暗且无对比」判红
用法：python luminance_dark_w72.py <png>
"""
import sys
from PIL import Image


def gray_stats(img, box):
    crop = img.convert("L").crop(box)
    hist = crop.histogram()
    total = sum(hist)
    if total == 0:
        return (0.0, 0.0, 0.0)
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


L_THR = 40
C_THR = 25


def main():
    if len(sys.argv) < 2:
        print("usage: python luminance_dark_w72.py <png>")
        return 2
    im = Image.open(sys.argv[1])
    w, h = im.size
    box = (int(w * 0.06), int(h * 0.22), int(w * 0.95), int(h * 0.39))
    p3, p50, p97 = gray_stats(im, box)
    c = max(p97 - p50, p50 - p3)
    red = (p50 < L_THR and c < C_THR)
    verdict = "RED" if red else "PASS"
    print(f"box={box} P3={p3:.0f} P50={p50:.0f} P97={p97:.0f} "
          f"C_txt={c:.0f} L_thr={L_THR} C_thr={C_THR} VERDICT={verdict}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
