# 展開型の領域スペルの HUD アイコン（16x16）を作る。
# 使い方: python tools/make_field_icons.py common/src/main/resources/assets/arcanelegacy/textures/gui/spell
#
# 属性色の暗いグラデーション背景に、ドーム状の領域と足元の陣。色は巻物と同じ ELEMENTS。
import sys
from PIL import Image

from make_scroll_textures import ELEMENTS

FIELDS = {
    'inferno_domain': 'fire',
    'tidal_domain': 'water',
    'storm_domain': 'lightning',
    'forest_domain': 'nature',
    'holy_domain': 'light',
    'shadow_domain': 'dark',
    'detonation_domain': 'explosion',
    'tempest_domain': 'wind',
    'chrono_domain': 'time',
    'gravity_domain': 'gravity',
}

ART = [
    '................',
    '......oooo......',
    '....oo....oo....',
    '...o........o...',
    '..o....yy....o..',
    '..o...yyyy...o..',
    '.o....yyyy....o.',
    '.o.....yy.....o.',
    '.o.....yy.....o.',
    '.o....yyyy....o.',
    '.o...ryyyyr...o.',
    '..rrr.yyyy.rrr..',
    '.r...rrrrrr...r.',
    '..rrr......rrr..',
    '.....rrrrrr.....',
    '................']


def main():
    for name, element in FIELDS.items():
        colors = ELEMENTS[element]['rune']
        im = Image.new('RGBA', (16, 16))
        p = im.load()
        for y, line in enumerate(ART):
            for x, ch in enumerate(line):
                t = min(1.0, ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5 / 10.6)
                bg = tuple(round(colors['d'][i] * (0.75 - 0.5 * t)) for i in range(3))
                p[x, y] = (colors[ch] if ch != '.' else bg) + (255,)
        im.save(f'{sys.argv[1]}/{name}.png')


if __name__ == '__main__':
    main()
