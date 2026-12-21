#!/usr/bin/env python3
"""W80 真机截图脱敏（沿用 W79 口径：应用栏 y=125..330 全宽 + 可选内容区补码）。

用法: python mask_screens_w80.py <in.png> <out.png> [extra_y0 extra_y1]
打码带 1: y=125..330 全宽（应用栏 pill 实测 y125..295，留 35px 余量）——端点名/模型名/标题。
打码带 2（可选）: extra_y0..extra_y1 全宽——内容区泄出的端点名行（如设置页「当前: <端点>」）。
输出复核：两带内全宽单色、带外不动。
"""
import sys
from PIL import Image, ImageDraw


def mask(src: str, dst: str, extra=None) -> None:
    im = Image.open(src).convert("RGB")
    w, h = im.size
    d = ImageDraw.Draw(im)
    d.rectangle([0, 125, w, 330], fill=(24, 24, 28))
    d.text((24, 210), "[header redacted]", fill=(200, 200, 200))
    if extra:
        y0, y1 = extra
        d.rectangle([0, y0, w, y1], fill=(24, 24, 28))
        d.text((24, (y0 + y1) // 2 - 8), "[redacted]", fill=(200, 200, 200))
    im.save(dst, "PNG", optimize=True)
    print(f"{dst} {w}x{h} mask=y125-330" + (f"+y{extra[0]}-{extra[1]}" if extra else ""))


if __name__ == "__main__":
    ex = (int(sys.argv[3]), int(sys.argv[4])) if len(sys.argv) > 4 else None
    mask(sys.argv[1], sys.argv[2], ex)
