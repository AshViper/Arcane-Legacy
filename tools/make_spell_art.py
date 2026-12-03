"""ChatGPT で描かせたシート (tools/art/v2) から HUD アイコンと巻物 (どちらも 32x32) を切り出す。

  python tools/make_spell_art.py

シートは属性ごとに 3x2、並びは tools/art/v2/make_prompts.py の SPELLS の順。
これが現行のアイコンと巻物の作り方 (make_scroll_textures / make_field_icons / make_spell_icons は旧版で、実行すると上書きする)。
"""
import sys

import numpy as np
from PIL import Image, ImageDraw

from make_magic_fx import ASSETS, ROOT, cells, crop, square

V2 = ROOT / "tools/art/v2"
sys.path.insert(0, str(V2))
from make_prompts import SPELLS  # noqa: E402

SIZE = 32


def cut_icons(path):
    img = Image.open(path).convert("RGB")
    fg = np.asarray(img).min(axis=-1) < 225
    # 不透明の正方形タイル。縁をわずかに内側へ寄せて白がにじまないようにする
    return [img.crop((int(x0) + 3, int(y0) + 3, int(x1) - 3, int(y1) - 3)).resize((SIZE, SIZE), Image.BOX).convert("RGBA")
            for x0, y0, x1, y1 in cells(fg, 3, 2)]


def cut_scrolls(path):
    img = Image.open(path)
    if img.mode != "RGBA" or img.getextrema()[3][0] == 255:
        # 白背景: 外周につながる白だけを透明にする (巻物の中の白い光は残す)
        rgb = img.convert("RGB")
        white = Image.fromarray(((np.asarray(rgb).min(axis=-1) > 238) * 255).astype(np.uint8)).copy()
        framed = Image.new("L", (rgb.width + 2, rgb.height + 2), 255)
        framed.paste(white, (1, 1))
        ImageDraw.floodfill(framed, (0, 0), 128)
        outside = np.asarray(framed)[1:-1, 1:-1] == 128
        img = rgb.convert("RGBA")
        img.putalpha(Image.fromarray(np.where(outside, 0, 255).astype(np.uint8)))
    arr = np.asarray(img.convert("RGBA"))
    out = []
    for box in cells(arr[..., 3] > 128, 3, 2):
        tile = Image.fromarray(crop(arr, square(box, 0.0)), "RGBA")
        # RGBa (前乗算) で縮めると透明部分の色が縁に混ざらない
        small = tile.convert("RGBa").resize((SIZE, SIZE), Image.BOX).convert("RGBA")
        small.putalpha(small.getchannel("A").point(lambda v: 255 if v >= 128 else 0))
        out.append(small)
    return out


def main():
    rows = []
    for element, (_, spells) in SPELLS.items():
        icons = cut_icons(V2 / f"icons/{element}.png")
        scrolls = cut_scrolls(V2 / f"scrolls/{element}.png")
        for (name, _), icon, scroll in zip(spells, icons, scrolls):
            if name in ('shadow_wolves', 'bone_soldier', 'wraith_swarm', 'shadow_colossus'):
                continue  # 影の呪文に置き換えた (絵は Dungeon-Gates のもの)
            icon.save(ASSETS / f"textures/gui/spell/{name}.png")
            scroll.save(ASSETS / f"textures/item/{name}_scroll.png")
        rows.append(icons + scrolls)
    preview = Image.new("RGBA", (12 * 136, len(rows) * 136), (60, 60, 60, 255))
    for r, row in enumerate(rows):
        for c, im in enumerate(row):
            preview.alpha_composite(im.resize((128, 128), Image.NEAREST), (c * 136, r * 136))
    preview.save(V2 / "preview_spells.png")


if __name__ == "__main__":
    main()
