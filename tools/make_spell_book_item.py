# ChatGPT 生成の魔導書（マゼンタ背景）を 16x16 に縮小し、明暗を強めてアイテムテクスチャにする。
# 使い方: python tools/make_spell_book_item.py docs/art/spell_book_item/generated.png <出力.png> <拡大プレビュー.png>
import colorsys
import sys
from PIL import Image

src, out, preview = sys.argv[1:4]


def pixels(im):
    return [im.getpixel((x, y)) for y in range(im.height) for x in range(im.width)]


im = Image.open(src).convert('RGBA')
im.putdata([(0, 0, 0, 0) if r > 180 and b > 180 and g < 90 else (r, g, b, a) for r, g, b, a in pixels(im)])
im = im.crop(im.getbbox())
side = max(im.size)
square = Image.new('RGBA', (side, side))
square.paste(im, ((side - im.width) // 2, (side - im.height) // 2))
# 乗算済みアルファで縮小し、縁に背景色が混ざらないようにする
small = square.convert('RGBa').resize((16, 16), Image.BOX).convert('RGBA')
small.putdata([(r, g, b, 255) if a >= 128 else (0, 0, 0, 0) for r, g, b, a in pixels(small)])


def punch(r, g, b):
    """暗い革はより暗く、金と紙はより明るくする。"""
    h, l, s = colorsys.rgb_to_hls(r / 255, g / 255, b / 255)
    l = min(0.85, max(0.05, 0.37 + (l - 0.37) * 1.75))
    if h > 0.07 and l > 0.37:  # 金・紙
        l = min(0.85, l * 1.12)
        s = min(1.0, s * 1.25)
    return tuple(round(c * 255) for c in colorsys.hls_to_rgb(h, l, min(1.0, s * 1.1)))


p = small.load()
inside = lambda x, y: 0 <= x < 16 and 0 <= y < 16 and p[x, y][3] > 0
edge = {(x, y) for y in range(16) for x in range(16) if inside(x, y) and not all(
    inside(*n) for n in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)))}
for y in range(16):
    for x in range(16):
        if not inside(x, y):
            continue
        r, g, b = punch(*p[x, y][:3])
        if (x, y) in edge:  # 輪郭を締める
            r, g, b = r * 2 // 5, g * 2 // 5, b * 2 // 5
        p[x, y] = (r, g, b, 255)

# 埋もれる紋章・留め具・角金具・ページだけ明るい色を足す（陰影は縮小結果のまま）
GOLD, LIGHT, PAGE = (214, 152, 44), (255, 214, 102), (238, 207, 142)


def put(color, *points):
    for x, y in points:
        if p[x, y][3]:
            p[x, y] = color + (255,)


put(LIGHT, (8, 5), (8, 6))
put(GOLD, (7, 6), (9, 6), (8, 7), (6, 4), (10, 4), (6, 8), (10, 8))
put(LIGHT, (11, 1), (12, 1), (11, 8), (12, 8), (11, 11))
put(GOLD, (12, 2), (12, 3), (13, 8), (12, 9), (11, 12), (10, 12))
put(PAGE, (3, 13), (6, 13), (7, 13), (8, 13), (9, 13), (10, 13), (13, 11), (13, 12))
small.save(out)
small.resize((256, 256), Image.NEAREST).save(preview)
