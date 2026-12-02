"""tools/source/element_headers.png (4x2、背景マゼンタ) から属性見出しアイテムの 32x32 画像を作る。"""
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "common/src/main/resources/assets/arcanelegacy/textures/item"
ELEMENTS = "fire water lightning nature light dark explosion wind".split()

sheet = Image.open(ROOT / "tools/source/element_headers.png").convert("RGBA")
sheet.putdata([(0, 0, 0, 0) if r > 180 and b > 180 and g < 90 else (r, g, b, a) for r, g, b, a in sheet.getdata()])
w, h = sheet.width // 4, sheet.height // 2
for i, name in enumerate(ELEMENTS):
    cell = sheet.crop((i % 4 * w, i // 4 * h, (i % 4 + 1) * w, (i // 4 + 1) * h))
    icon = cell.crop(cell.getchannel("A").getbbox())
    side = max(icon.size)
    square = Image.new("RGBA", (side, side))
    square.paste(icon, ((side - icon.width) // 2, (side - icon.height) // 2))
    small = square.resize((32, 32), Image.Resampling.BOX)
    small.putalpha(small.getchannel("A").point(lambda v: 255 if v >= 128 else 0))
    small.save(OUT / f"{name}_header.png")
