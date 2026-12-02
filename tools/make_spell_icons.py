# 雷・自然・光・闇スペルの HUD アイコン（16x16）を作る。
# 使い方: python tools/make_spell_icons.py common/src/main/resources/assets/arcanelegacy/textures/gui/spell build/icon_preview.png
#
# 既存アイコンと同じく、属性色の暗いグラデーション背景＋中央の光るモチーフ。
# モチーフは 16x16 の文字絵（y=最明 o=明 r=中 d=暗、. は背景）。
import sys
from PIL import Image

STYLES = {
    'thunderbolt': {'bg': (40, 30, 5), 'glow': (150, 120, 20),
                    'c': {'y': (255, 255, 220), 'o': (255, 235, 90), 'r': (230, 180, 30), 'd': (120, 90, 15)}},
    'regrowth': {'bg': (8, 30, 10), 'glow': (40, 120, 40),
                 'c': {'y': (220, 255, 180), 'o': (120, 225, 80), 'r': (55, 160, 45), 'd': (90, 60, 25)}},
    'radiance': {'bg': (45, 40, 20), 'glow': (170, 150, 80),
                 'c': {'y': (255, 255, 250), 'o': (255, 245, 190), 'r': (235, 205, 120), 'd': (160, 130, 60)}},
    'shadow_bind': {'bg': (12, 4, 22), 'glow': (70, 20, 110),
                    'c': {'y': (225, 170, 255), 'o': (160, 80, 230), 'r': (95, 30, 155), 'd': (35, 8, 60)}},
}

ART = {
    'thunderbolt': [
        '................',
        '.........dooo...',
        '........doyyo...',
        '.......doyyo....',
        '......doyyo.....',
        '.....doyyo......',
        '....doyyyoooo...',
        '...doyyyyyyyo...',
        '...ooooyyyyod...',
        '......oyyyod....',
        '.....oyyyod.....',
        '....oyyyod......',
        '...oyyod........',
        '..oyod..........',
        '..od............',
        '................'],
    'regrowth': [
        '................',
        '.......oo.......',
        '......oyyo......',
        '.....oyrryo.....',
        '..oo.oyrryo.oo..',
        '.oyyoorrrooyyo..',
        '.orryyorroyyrro.',
        '..orrryrryrrro..',
        '...oorrrrrroo...',
        '......drrd......',
        '.......dd.......',
        '.......dd.......',
        '.....dddddd.....',
        '....dd.dd.dd....',
        '...d...dd...d...',
        '................'],
    'radiance': [
        '.......y........',
        '.r.....o.....r..',
        '..r....o....r...',
        '...r..ooo..r....',
        '.....ooyoo......',
        '....oyyyyyo.....',
        '...ooyyyyyoo....',
        'yoooyyyyyyyoooy.',
        '...ooyyyyyoo....',
        '....oyyyyyo.....',
        '.....ooyoo......',
        '...r..ooo..r....',
        '..r....o....r...',
        '.r.....o.....r..',
        '.......y........',
        '................'],
    'shadow_bind': [
        '................',
        '..ro........or..',
        '...ro......or...',
        '....rooooooor...',
        '...oor....roo...',
        '..ro..ryyr..or..',
        '..o..ryddyr..o..',
        '..o..yddddy..o..',
        '..o..yddddy..o..',
        '..o..ryddyr..o..',
        '..ro..ryyr..or..',
        '...oor....roo...',
        '....rooooooor...',
        '...ro......or...',
        '..ro........or..',
        '................'],
}


def lerp(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


def make(name):
    st = STYLES[name]
    im = Image.new('RGBA', (16, 16))
    p = im.load()
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5 / 10.6
            p[x, y] = lerp(st['glow'], st['bg'], min(1.0, d)) + (255,)
    for y, line in enumerate(ART[name]):
        for x, ch in enumerate(line):
            if ch != '.':
                p[x, y] = st['c'][ch] + (255,)
    return im


def main():
    out_dir, preview = sys.argv[1], sys.argv[2]
    ims = []
    for name in ART:
        im = make(name)
        im.save(f'{out_dir}/{name}.png')
        ims.append(im)
    bg = Image.new('RGBA', (len(ims) * 136, 128), (60, 60, 60, 255))
    for i, im in enumerate(ims):
        bg.alpha_composite(im.resize((128, 128), Image.NEAREST), (i * 136, 0))
    bg.save(preview)


if __name__ == '__main__':
    main()
