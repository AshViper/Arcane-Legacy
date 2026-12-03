"""tools/source/header_banners.png (帯を縦に9本、背景マゼンタ) からクリエイティブタブの属性見出し (324x36) を作る。"""
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "common/src/main/resources/assets/arcanelegacy/textures/gui/header"
ELEMENTS = "fire water lightning nature light dark explosion wind time".split()
W, H = 324, 36  # 画面では 162x18

sheet = Image.open(ROOT / "tools/source/header_banners.png").convert("RGBA")
sheet.putdata([(0, 0, 0, 0) if (r > 180 and b > 180 and g < 90) or (r > 90 and b > 90 and g < 50 and abs(r - b) < 30) else (r, g, b, a) for r, g, b, a in sheet.getdata()])

# 透明でない行の連なりが帯 1 本
alpha = sheet.getchannel("A")
rows = [alpha.crop((0, y, sheet.width, y + 1)).getbbox() is not None for y in range(sheet.height)] + [False]
bands, start = [], None
for y, filled in enumerate(rows):
    if filled and start is None:
        start = y
    elif not filled and start is not None:
        if y - start > 20:
            bands.append((start, y))
        start = None
assert len(bands) == len(ELEMENTS), bands

def save(name, band):
    band = band.crop(band.getbbox())
    band = band.resize((round(band.width * H / band.height), H), Image.Resampling.BOX)
    # 絵がゆがまないように、両端はそのままで無地の中央だけを横に伸ばす
    left, right = round(band.width * 0.22), round(band.width * 0.62)
    out = Image.new("RGBA", (W, H))
    tail = band.width - right
    out.paste(band.crop((0, 0, left, H)), (0, 0))
    out.paste(band.crop((left, 0, right, H)).resize((W - left - tail, H), Image.Resampling.NEAREST), (left, 0))
    out.paste(band.crop((right, 0, band.width, H)), (W - tail, 0))
    out.putalpha(out.getchannel("A").point(lambda v: 255 if v >= 128 else 0))
    out.save(OUT / f"{name}.png")


for name, (top, bottom) in zip(ELEMENTS, bands):
    save(name, sheet.crop((0, top, sheet.width, bottom)))

# 重力は 1 本だけの絵（背景マゼンタ）
single = Image.open(ROOT / "tools/source/gravity_header.png").convert("RGBA")
single.putdata([(0, 0, 0, 0) if r > 180 and b > 180 and g < 90 else (r, g, b, a) for r, g, b, a in single.getdata()])
save("gravity", single)

