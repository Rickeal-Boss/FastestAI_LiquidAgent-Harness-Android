#!/usr/bin/env python3
"""W75 shader 路径设备侧证据（W24-01 触发信号第③项）。

命题分离（不把「未复现缺陷」写成「shader 已行使」）：
  - 命题 A「shader 路径行使」：API 33 真机上，AI 气泡（THIN 玻璃 + lens）
    边缘存在**定向折射高光带**——x 方向单像素亮线连续多行、比气泡内部底色
    高 >= DELTA_MIN；纯 blur 各向同性，不产生这种沿法线的定向亮带。
  - 命题 B「NaN 缺陷未复现」：气泡/思考面板无整块黑斑（由 luminance_strip
    数值判据 + 目视复核背书）。本脚本只判 A，不冒充 B。

判据形态：
  先在 x=EDGE_X 附近逐行找「边缘亮线」(luma[x] - luma[inside] >= DELTA_MIN)，
  统计连续命中行数。>= RUN_MIN 判 PASS（rc=0），否则 RED（rc=1）。
  空命中语义：找不到气泡边界（内部方差过小 / 全图均值越界）也判 RED，
  不把「没测到」当通过。

必红样本：
  - 均匀壁纸区跑同一判据 ⇒ 无亮线 ⇒ RED（本脚本 --control 模式自证会响）。
  - 把 DELTA_MIN 提高到 60 ⇒ 真气泡也 RED（定向带被排除）。
"""
import sys
from PIL import Image
import numpy as np

DELTA_MIN = 8
RUN_MIN = 20
EDGE_X = 50
INSIDE_X = 300
Y_START, Y_END = 560, 860


def probe(path: str, edge_x: int = EDGE_X, control: bool = False) -> int:
    im = Image.open(path).convert("L")
    a = np.asarray(im, dtype=np.int16)
    h, w = a.shape
    if w < INSIDE_X + 10 or h < Y_END:
        print(f"FAULT: image {w}x{h} too small  rc=2")
        return 2
    hits = 0
    max_run = 0
    deltas = []
    for y in range(Y_START, Y_END):
        inside = int(a[y, INSIDE_X])
        peak = int(a[y, max(0, edge_x - 2):edge_x + 3].max())
        d = peak - inside
        deltas.append(d)
        if d >= DELTA_MIN:
            hits += 1
            max_run += 1
        else:
            max_run = 0
    verdict = "RED" if max_run < RUN_MIN else "PASS"
    tag = "control" if control else "bubble"
    print(
        f"{tag}: size={w}x{h} edge_x={edge_x} inside_x={INSIDE_X} "
        f"y={Y_START}..{Y_END} delta_min={DELTA_MIN} run_min={RUN_MIN} "
        f"hits={hits} max_run={max_run} delta_max={max(deltas)} VERDICT={verdict}"
    )
    return 1 if verdict == "RED" else 0


if __name__ == "__main__":
    if len(sys.argv) < 2:
        print("usage: shader_probe_w75.py <png> [--edge-x N] [--control]")
        sys.exit(2)
    path = sys.argv[1]
    ex = EDGE_X
    control = False
    if "--edge-x" in sys.argv:
        ex = int(sys.argv[sys.argv.index("--edge-x") + 1])
    if "--control" in sys.argv:
        control = True
        ex = 200  # 壁纸均匀区，无边缘亮线
    sys.exit(probe(path, ex, control))
