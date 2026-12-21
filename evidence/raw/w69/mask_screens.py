"""把真机截图的应用栏（含端点名 / 模型名）整条打码，其余不动。

用法: python mask_screens.py <in.png> <out.png>
打码带: y=125..330 全宽（实测应用栏 pill = y125..295，带下缘留 35px 余量；再往下会压到首个对话气泡）（覆盖 app bar 标题与端点副标题，并含其下缘边框/圆角，防残留文字或图标）。
"""
import sys
from PIL import Image, ImageDraw

def mask(src: str, dst: str) -> None:
    im = Image.open(src).convert("RGB")
    w, h = im.size
    d = ImageDraw.Draw(im)
    d.rectangle([0, 125, w, 330], fill=(24, 24, 28))
    d.text((24, 210), "[header redacted]", fill=(200, 200, 200))
    im.save(dst, "PNG", optimize=True)
    print(f"{dst} {w}x{h}")

if __name__ == "__main__":
    mask(sys.argv[1], sys.argv[2])
