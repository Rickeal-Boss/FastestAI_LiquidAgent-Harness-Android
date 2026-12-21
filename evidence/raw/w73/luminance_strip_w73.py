#!/usr/bin/env python3
"""W73 判据数值复核（w70 v2 / w72 同源口径 + W69 裁 6c「rc 必红」恢复）。

判据（台账 W24-01 行的「数值判据」）：中心像素亮度与文字对比度不得同时低于阈值。
  L_bg = 灰度 P50；C_txt = max(P97-P50, P50-P3)
  RED = (L_bg < L_thr AND C_txt < C_thr)   —— 仅「暗且无对比」判红

W73 相对 w72 脚本的两点变更（w72 件按 W29 不改）：
  ① **RED ⇒ rc=1**（恢复 W69 裁 6c：判据脚本必须带必红 rc；w72 脚本 RED/PASS 均 rc=0，
     已按「复核展示工具、门禁靠 VERDICT 字符串」登记，不再改历史证据件）；
  ② 量测框可 CLI 指定 —— 深色思考面板与底部折射带复用同一判据，不复制第二份逻辑。

用法：
  python luminance_strip_w73.py <png>                      # 默认 w70 封版面板框 x6%..95% / y22%..39%
  python luminance_strip_w73.py <png> 6 84 95 96           # 自定义框（百分比，x0 y0 x1 y1）
"""
import sys
from PIL import Image

L_THR = 40
C_THR = 25
DEFAULT_BOX = (6.0, 22.0, 95.0, 39.0)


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


def main() -> int:
    if len(sys.argv) < 2:
        print("usage: python luminance_strip_w73.py <png> [x0 y0 x1 y1]")
        return 2
    pct = DEFAULT_BOX
    if len(sys.argv) >= 6:
        pct = tuple(float(v) for v in sys.argv[2:6])
    im = Image.open(sys.argv[1])
    w, h = im.size
    box = (int(w * pct[0] / 100), int(h * pct[1] / 100),
           int(w * pct[2] / 100), int(h * pct[3] / 100))
    p3, p50, p97 = gray_stats(im, box)
    c = max(p97 - p50, p50 - p3)
    red = (p50 < L_THR and c < C_THR)
    verdict = "RED" if red else "PASS"
    print(f"box={box} pct={pct} P3={p3:.0f} P50={p50:.0f} P97={p97:.0f} "
          f"C_txt={c:.0f} L_thr={L_THR} C_thr={C_THR} VERDICT={verdict}")
    return 1 if red else 0


if __name__ == "__main__":
    sys.exit(main())
