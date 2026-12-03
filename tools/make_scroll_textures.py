# スペル巻物のテクスチャを作る。
# 使い方: python tools/make_scroll_textures.py docs/art/spell_scroll_reference/reference_1.png common/src/main/resources/assets/arcanelegacy/textures/item build/scroll_preview.png
#
# 参照画像（紫の巻物＋赤い栞）の枠を使い、
#   1) 中央のルーンを消し、
#   2) 巻物本体と栞を属性の色に塗り替え（明るさ・陰影は参照のまま、色相だけ変える）、
#   3) 中央にスペルごとの 7x7 の印を属性の色で描く。
# 新しいスペルは SPELLS に追加する。新しい属性は ELEMENTS に追加する。
import colorsys
import sys
from PIL import Image

# 属性ごとの色
#   body_hue / body_sat: 巻物本体の色相(0-360)と彩度の倍率
#   ribbon_hue / ribbon_val: 栞の色相と明るさの倍率
#   rune: 印の色（y=明 o=中 r=濃 d=暗）
ELEMENTS = {
    'fire': {
        'body_hue': 356, 'body_sat': 1.6, 'ribbon_hue': 40, 'ribbon_val': 1.35,
        'rune': {'y': (255, 236, 150), 'o': (255, 150, 40), 'r': (214, 70, 24), 'd': (110, 28, 16)},
    },
    'water': {
        'body_hue': 214, 'body_sat': 1.5, 'ribbon_hue': 185, 'ribbon_val': 1.3,
        'rune': {'y': (210, 245, 255), 'o': (90, 190, 255), 'r': (30, 110, 220), 'd': (14, 40, 110)},
    },
    'lightning': {
        'body_hue': 48, 'body_sat': 1.3, 'ribbon_hue': 215, 'ribbon_val': 1.3,
        'rune': {'y': (255, 255, 210), 'o': (255, 230, 70), 'r': (220, 170, 20), 'd': (110, 80, 10)},
    },
    'nature': {
        'body_hue': 120, 'body_sat': 1.4, 'ribbon_hue': 30, 'ribbon_val': 1.1,
        'rune': {'y': (210, 255, 170), 'o': (110, 220, 70), 'r': (50, 150, 40), 'd': (20, 70, 20)},
    },
    'light': {
        'body_hue': 50, 'body_sat': 0.5, 'ribbon_hue': 45, 'ribbon_val': 1.5,
        'rune': {'y': (255, 255, 245), 'o': (255, 245, 180), 'r': (230, 200, 110), 'd': (150, 120, 60)},
    },
    'explosion': {
        'body_hue': 18, 'body_sat': 1.5, 'ribbon_hue': 50, 'ribbon_val': 1.4,
        'rune': {'y': (255, 250, 200), 'o': (255, 190, 50), 'r': (240, 110, 20), 'd': (120, 45, 10)},
    },
    'wind': {
        'body_hue': 170, 'body_sat': 0.8, 'ribbon_hue': 195, 'ribbon_val': 1.5,
        'rune': {'y': (240, 255, 250), 'o': (170, 240, 220), 'r': (90, 200, 180), 'd': (30, 110, 110)},
    },
    'time': {
        'body_hue': 325, 'body_sat': 1.3, 'ribbon_hue': 45, 'ribbon_val': 1.5,
        'rune': {'y': (255, 230, 245), 'o': (255, 140, 205), 'r': (205, 70, 150), 'd': (110, 25, 80)},
    },
    'gravity': {
        'body_hue': 232, 'body_sat': 1.5, 'ribbon_hue': 190, 'ribbon_val': 1.4,
        'rune': {'y': (220, 245, 255), 'o': (130, 160, 255), 'r': (70, 80, 200), 'd': (20, 20, 80)},
    },
    'dark': {
        'body_hue': 270, 'body_sat': 0.8, 'ribbon_hue': 300, 'ribbon_val': 0.8,
        'rune': {'y': (220, 160, 255), 'o': (160, 80, 230), 'r': (100, 30, 160), 'd': (40, 10, 70)},
    },
}

# スペル名 → (属性, 7x7 の印)
SPELLS = {
    'fireball_scroll': ('fire', [
        '....d..',
        '...ror.',
        '..oyo..',
        '.oyyo..',
        '.ryo...',
        '.r.....',
        'd......']),
    'prominence_scroll': ('fire', [
        '...o...',
        '.o.r.o.',
        '..ryr..',
        'ory.yro',
        '..ryr..',
        '.o.r.o.',
        '...o...']),
    'burning_scroll': ('fire', [
        '...r...',
        '..ror..',
        '..oyo..',
        '.oyyyo.',
        '.oyyyo.',
        '..ryr..',
        'drrrrrd']),
    'thunderbolt_scroll': ('lightning', [
        '...oy..',
        '..oy...',
        '.oyyyo.',
        '...yo..',
        '..yo...',
        '.yr....',
        'r......']),
    'regrowth_scroll': ('nature', [
        '...o...',
        '..oyo..',
        '.oyry..',
        '.oyro..',
        '..or...',
        '...r...',
        '..ddd..']),
    'radiance_scroll': ('light', [
        'r..o..r',
        '.r.o.r.',
        '..oyo..',
        'ooyyyoo',
        '..oyo..',
        '.r.o.r.',
        'r..o..r']),
    'holy_lance_scroll': ('light', ['.....yy', '....yyo', '...yoo.', '..yo...', '.ro....', 'or.....', 'd......']),
    'judgment_scroll': ('light', ['.oyyyo.', '..yyy..', '..yyy..', '..yyy..', '..oyo..', 'rooooor', 'ddddddd']),
    'sanctuary_scroll': ('light', ['..ooo..', '.o.y.o.', 'o..y..o', 'oyyyyyo', 'o..y..o', '.o.y.o.', '..ooo..']),
    'light_shield_scroll': ('light', ['ooooooo', 'oyyyyyo', 'oyyoyyo', 'oyoooyo', '.ryoyr.', '..ryr..', '...r...']),
    'shadow_bind_scroll': ('dark', [
        '.ro.or.',
        'r..y..r',
        'o.yoy.o',
        '.yo.oy.',
        'o.yoy.o',
        'r..y..r',
        '.ro.or.']),
    'aqua_bolt_scroll': ('water', ['...o...', '..oyo..', '.oyyyo.', '.oyyyo.', '..ror..', '...r...', '...d...']),
    'aqua_veil_scroll': ('water', ['..ooo..', '.o...o.', 'o..y..o', 'o.yyy.o', 'o..y..o', '.r...r.', '..ddd..']),
    'geyser_scroll': ('water', ['.o.y.o.', '..oyo..', '...y...', '..oyo..', '..ryr..', '.rryrr.', 'ddddddd']),
    'blast_scroll': ('explosion', ['o..y..o', '.o.y.o.', '..oyo..', 'yyyyyyy', '..oyo..', '.o.y.o.', 'o..y..o']),
    'explosion_scroll': ('explosion', ['.ooyoo.', 'oyyyyyo', '.oyyyo.', '...y...', '...y...', '..ryr..', '.rrrrr.']),
    'gale_scroll': ('wind', ['.ooooo.', 'o.....o', '..ooo.o', '.o...o.', '.o.y.o.', '..ooo..', '.......']),
    'tailwind_scroll': ('wind', ['.......', 'yyyyyo.', '.....yo', 'oooyyy.', '.....yo', 'yyyyyo.', '.......']),
    'flame_wave_scroll': ('fire', ['.......', '.o...o.', 'oyo.oyo', 'yryoyry', 'r.ryr.r', '...r...', '..ddd..']),
    'meteor_scroll': ('fire', ['......r', '....or.', '..yor..', '.yyy...', 'oyyyo..', '.ooo...', 'ddddddd']),
    'healing_rain_scroll': ('water', ['.ooooo.', 'oyyyyyo', '.ooooo.', '.......', 'y..y..y', 'o..o..o', '..r..r.']),
    'purify_scroll': ('water', ['...y...', '...o...', '..oyo..', 'yoyyyoy', '..oyo..', '...o...', '...y...']),
    'chain_lightning_scroll': ('lightning', ['o......', '.y.....', '..y..o.', '...yy.y', '..y..y.', '.y..y..', 'o....o.']),
    'lightning_step_scroll': ('lightning', ['....yy.', '...yy..', 'r.yy...', '.yyyyy.', 'r..yy..', '..yy...', '.yy....']),
    'thunder_storm_scroll': ('lightning', ['.ooooo.', 'ooooooo', '.y...y.', 'y..y..y', '..y..y.', '.y..y..', '.......']),
    'overcharge_scroll': ('lightning', ['..ooo..', '.o.y.o.', 'o..y..o', 'o.yyy.o', 'o..y..o', '.o.y.o.', '..ooo..']),
    'root_bind_scroll': ('nature', ['o.....o', '.o.y.o.', '..oyo..', '..ryr..', '.r.r.r.', 'r..r..r', 'ddddddd']),
    'thorn_field_scroll': ('nature', ['...y...', '.y.o.y.', '.o.r.o.', 'yr.r.ry', '.r.r.r.', 'rrrrrrr', 'ddddddd']),
    'poison_spore_scroll': ('nature', ['.o...y.', 'oyo....', '.o..o..', '...oyo.', 'y...o..', '..o...o', '.oyo...']),
    'bark_skin_scroll': ('nature', ['ooooooo', 'orororo', 'orororo', 'oryroro', '.rorro.', '..rrr..', '...d...']),
    'shadow_wolves_scroll': ('dark', ['r.....r', 'oo...oo', 'ooooooo', 'oyoooyo', '.ooooo.', '..odo..', '...d...']),
    'bone_soldier_scroll': ('dark', ['.ooooo.', 'ooooooo', 'oyyoyyo', 'oyyoyyo', '.oodoo.', '.ooooo.', '.o.o.o.']),
    'time_stop_scroll': ('time', ['yyyyyyy', '.ooooo.', '..ooo..', '...y...', '..ror..', '.rrrrr.', 'yyyyyyy']),
    'time_rewind_scroll': ('time', ['..ooo..', '.o...o.', 'o..y..o', 'y..yy.o', 'yyy...o', 'y....o.', '..ooo..']),
    'clock_up_scroll': ('time', ['.......', 'o..y...', 'oo.yy..', 'ooryyy.', 'oo.yy..', 'o..y...', '.......']),
    'stasis_field_scroll': ('time', ['..ooo..', '.o.y.o.', 'o..y..o', 'o..yyyo', 'o.....o', '.o...o.', 'ddooodd']),
    'time_decay_scroll': ('time', ['ooooooo', '.oyyyo.', '..oyo..', '...o...', '..r.r..', '.r.y.r.', 'rrr.rrr']),
    'wraith_swarm_scroll': ('dark', ['..ooo..', '.oyoyo.', '.ooooo.', 'ro.o.or', 'r.ooo.r', '...r...', '..r....']),
    'shadow_colossus_scroll': ('dark', ['..ooo..', '..yoy..', 'ooooooo', 'o.ooo.o', 'o.ooo.o', 'r.o.o.r', '.rr.rr.']),
    'spark_bomb_scroll': ('explosion', ['.......', '..y.y..', '.oyyyo.', '..yyy..', '.oyyyo.', '..y.y..', '.......']),
    'blast_mine_scroll': ('explosion', ['.......', '...y...', '...o...', '..ooo..', '.oryro.', 'ooooooo', 'ddddddd']),
    'cluster_blast_scroll': ('explosion', ['.y.....', 'yoy..y.', '.y..yoy', '.....y.', '..y....', '.yoy...', '..y....']),
    'air_dash_scroll': ('wind', ['.......', 'rr..y..', '....yy.', 'ooooyyy', '....yy.', 'rr..y..', '.......']),
    'wind_blade_scroll': ('wind', ['....oo.', '..ooy..', '.oyy...', '.oy....', '.oyy...', '..ooy..', '....oo.']),
    'tornado_scroll': ('wind', ['yyyyyyy', '.ooooo.', '.yyyyy.', '..ooo..', '..yyy..', '...o...', '...r...']),
    # 展開型の領域は共通のドーム型の印（属性は色で区別）
    'inferno_domain_scroll': ('fire', ['..ooo..', '.o...o.', 'o..y..o', 'o.yyy.o', 'oooyooo', '.......', 'rrrrrrr']),
    'tidal_domain_scroll': ('water', ['..ooo..', '.o...o.', 'o..y..o', 'o.yyy.o', 'oooyooo', '.......', 'rrrrrrr']),
    'storm_domain_scroll': ('lightning', ['..ooo..', '.o...o.', 'o..y..o', 'o.yyy.o', 'oooyooo', '.......', 'rrrrrrr']),
    'forest_domain_scroll': ('nature', ['..ooo..', '.o...o.', 'o..y..o', 'o.yyy.o', 'oooyooo', '.......', 'rrrrrrr']),
    'holy_domain_scroll': ('light', ['..ooo..', '.o...o.', 'o..y..o', 'o.yyy.o', 'oooyooo', '.......', 'rrrrrrr']),
    'shadow_domain_scroll': ('dark', ['..ooo..', '.o...o.', 'o..y..o', 'o.yyy.o', 'oooyooo', '.......', 'rrrrrrr']),
    'detonation_domain_scroll': ('explosion', ['..ooo..', '.o...o.', 'o..y..o', 'o.yyy.o', 'oooyooo', '.......', 'rrrrrrr']),
    'tempest_domain_scroll': ('wind', ['..ooo..', '.o...o.', 'o..y..o', 'o.yyy.o', 'oooyooo', '.......', 'rrrrrrr']),
    'chrono_domain_scroll': ('time', ['..ooo..', '.o...o.', 'o..y..o', 'o.yyy.o', 'oooyooo', '.......', 'rrrrrrr']),
    'gravity_press_scroll': ('gravity', ['..yyy..', '..yyy..', 'ooyyyoo', '.oyyyo.', '..oyo..', '.......', 'rrrrrrr']),
    'gravity_flip_scroll': ('gravity', ['...y...', '..yyy..', '.y.y.y.', '...o...', '...o...', '..ror..', '..ddd..']),
    'black_hole_scroll': ('gravity', ['..ooo..', '.o...o.', 'o.rrr.o', 'y.rdr.y', 'o.rrr.o', '.o...o.', '..ooo..']),
    'repulsion_scroll': ('gravity', ['.o...o.', 'o..o..o', '..o.o..', '.o.y.o.', '..o.o..', 'o..o..o', '.o...o.']),
    'weightless_scroll': ('gravity', ['....yy.', '...yyo.', '..yyo..', '.yyo...', '.yo....', 'r......', '..rrr..']),
    'gravity_domain_scroll': ('gravity', ['..ooo..', '.o...o.', 'o..y..o', 'o.yyy.o', 'oooyooo', '.......', 'rrrrrrr']),
}

# 参照のルーンを消すときの本体色（暗い紫）
BODY_FILL = [(0x16, 0x0c, 0x22), (0x1e, 0x10, 0x2a), (0x24, 0x14, 0x32)]


def clear_rune(img):
    p = img.load()
    for y in range(2, 10):
        for x in range(3, 12):
            r, g, b, a = p[x, y]
            if a and (r + b) > 0x90 and g < r:  # 明るいピンク〜紫のルーン部分
                p[x, y] = BODY_FILL[(x + y) % 3] + (255,)


def recolor(img, style):
    """紫の本体（青>=赤）と赤い栞（赤>青）を、明るさを保ったまま属性の色相へ"""
    p = img.load()
    for y in range(img.height):
        for x in range(img.width):
            r, g, b, a = p[x, y]
            if not a:
                continue
            h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            if b >= r:
                h, s = style['body_hue'] / 360, min(1.0, s * style['body_sat'])
            else:
                h, v = style['ribbon_hue'] / 360, min(1.0, v * style.get('ribbon_val', 1.0))
            nr, ng, nb = colorsys.hsv_to_rgb(h, s, v)
            p[x, y] = (round(nr * 255), round(ng * 255), round(nb * 255), a)


def draw_rune(img, rune, colors):
    q = img.load()
    for row, line in enumerate(rune):
        y = 3 + row
        x0 = 5 - row // 3  # 巻物の傾きに合わせて下ほど左へ
        for col, ch in enumerate(line):
            if ch != '.':
                q[x0 + col, y] = colors[ch] + (255,)


def main():
    ref, out_dir, preview = sys.argv[1], sys.argv[2], sys.argv[3]
    base = Image.open(ref).convert('RGBA')
    clear_rune(base)
    results = []
    for name, (element, rune) in SPELLS.items():
        style = ELEMENTS[element]
        im = base.copy()
        recolor(im, style)
        draw_rune(im, rune, style['rune'])
        im.save(f'{out_dir}/{name}.png')
        results.append(im)
    tiles = [Image.open(ref).convert('RGBA')] + results
    bg = Image.new('RGBA', (len(tiles) * 272, 256), (60, 60, 60, 255))
    for i, im in enumerate(tiles):
        bg.alpha_composite(im.resize((256, 256), Image.NEAREST), (i * 272, 0))
    bg.save(preview)


if __name__ == '__main__':
    main()
