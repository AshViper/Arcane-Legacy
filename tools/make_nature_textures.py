"""ChatGPT 生成の 4x2 アトラスを、自然の立体モデル用の 128x64 テクスチャ（1マス 32x32）にする。"""
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / 'tools/art/nature/atlas_source.png'
OUT = ROOT / 'common/src/main/resources/assets/arcanelegacy/textures/entity/nature.png'

src = Image.open(SRC).convert('RGBA')
w, h = src.width / 4, src.height / 2
atlas = Image.new('RGBA', (128, 64))
for i in range(8):
    x, y = i % 4, i // 4
    # 隣のマスがにじまないように端を少し削る
    box = (round(x * w) + 3, round(y * h) + 3, round((x + 1) * w) - 3, round((y + 1) * h) - 3)
    atlas.paste(src.crop(box).resize((32, 32), Image.LANCZOS), (x * 32, y * 32))
OUT.parent.mkdir(parents=True, exist_ok=True)
atlas.save(OUT)
