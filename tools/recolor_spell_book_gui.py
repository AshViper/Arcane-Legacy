# 紫の魔導書画面を、アイテムに合わせた茶革の色に塗り替える（配置は変えない）。
# 使い方: python tools/recolor_spell_book_gui.py docs/art/spell_book_gui_generated/purple_352x408.png <出力.png>
import colorsys
import sys
from PIL import Image

im = Image.open(sys.argv[1]).convert('RGBA')
p = im.load()
for y in range(im.height):
    for x in range(im.width):
        r, g, b, a = p[x, y]
        h, l, s = colorsys.rgb_to_hls(r / 255, g / 255, b / 255)
        if 0.62 <= h <= 0.93:  # 紫の地と宝石 → 革（暗部）と琥珀（明部）
            t = min(1.0, max(0.0, (l - 0.3) / 0.35))
            h2 = 0.025 + 0.08 * t
            l2 = min(1.0, l * (1.05 + 0.1 * t))
            s2 = min(1.0, 0.48 + 0.45 * t)
            r, g, b = (round(c * 255) for c in colorsys.hls_to_rgb(h2, l2, s2))
            p[x, y] = (r, g, b, a)
im.save(sys.argv[2])
