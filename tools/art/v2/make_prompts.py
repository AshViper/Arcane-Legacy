"""v2 テクスチャの ChatGPT 依頼文と、添付用の参照シートを作る。"""
import pathlib
from PIL import Image

V2 = pathlib.Path(__file__).parent
ROOT = V2.parents[2]

# 属性: (色, [(スペル, モチーフ)])  並びはシートの読み順（3列x2行）
SPELLS = {
 'fire': ('crimson red and orange', [('fireball','a flying fireball with a tail'),('prominence','a looping solar flare arc'),('burning','a tall bonfire flame'),('flame_wave','a rolling wave of fire'),('meteor','a falling meteor'),('inferno_domain','a dome barrier over a ground magic circle, with flames')]),
 'water': ('blue and cyan', [('aqua_bolt','a shooting water droplet bolt'),('aqua_veil','a water bubble shield'),('geyser','a water column bursting upward'),('healing_rain','a cloud with rain drops'),('purify','a clean droplet with sparkles'),('tidal_domain','a dome barrier over a ground magic circle, with waves')]),
 'lightning': ('yellow and gold', [('thunderbolt','a jagged lightning bolt'),('chain_lightning','a lightning chain linking three points'),('lightning_step','a running boot with electric streaks'),('thunder_storm','a storm cloud with several bolts'),('overcharge','a glowing orb crackling with electricity'),('storm_domain','a dome barrier over a ground magic circle, with lightning')]),
 'nature': ('leaf green', [('regrowth','a sprouting seedling with leaves'),('root_bind','twisting roots grabbing upward'),('thorn_field','thorny vines spikes from the ground'),('poison_spore','a mushroom releasing spores'),('bark_skin','a wooden bark shield'),('forest_domain','a dome barrier over a ground magic circle, with leaves')]),
 'light': ('white and pale gold', [('radiance','a radiant eight-ray starburst'),('holy_lance','a diagonal spear of light'),('judgment','a pillar of light striking down'),('sanctuary','a halo ring with a cross of light'),('light_shield','a shining heater shield'),('holy_domain','a dome barrier over a ground magic circle, with light rays')]),
 'dark': ('violet purple', [('shadow_bind','shadow chains wrapping a dark orb'),('shadow_wolves','a wolf head silhouette with glowing eyes'),('bone_soldier','a skeleton skull with a sword'),('wraith_swarm','three small ghost wraiths'),('shadow_colossus','a giant horned shadow golem bust'),('shadow_domain','a dome barrier over a ground magic circle, with dark mist')]),
 'explosion': ('orange and bright yellow', [('blast','a round shockwave burst'),('explosion','a mushroom cloud'),('spark_bomb','a round bomb with a sparking fuse'),('blast_mine','a spiked land mine'),('cluster_blast','several small bursts'),('detonation_domain','a dome barrier over a ground magic circle, with bursts')]),
 'wind': ('teal mint', [('gale','a swirling gust curl'),('tailwind','three speed wind streaks pointing right'),('air_dash','a winged boot dashing'),('wind_blade','a crescent blade of wind'),('tornado','a tornado funnel'),('tempest_domain','a dome barrier over a ground magic circle, with whirlwinds')]),
 'time': ('magenta pink', [('time_stop','an hourglass'),('time_rewind','a clock with a counterclockwise arrow'),('clock_up','a clock with fast-forward chevrons'),('stasis_field','a frozen clock inside a ring'),('time_decay','a cracked crumbling hourglass'),('chrono_domain','a dome barrier over a ground magic circle, with a clock face')]),
 'gravity': ('deep indigo with icy periwinkle blue', [('gravity_press','a big downward arrow crushing cracked ground'),('gravity_flip','a floating rock with upward arrows'),('black_hole','a black hole with a spiral accretion disc'),('repulsion','concentric rings with four arrows pushing outward'),('weightless','a floating feather above a ring'),('gravity_domain','a dome barrier over a ground magic circle, with downward arrows')]),
}

SPRITES = ['glowing round core orb','small round mote of light','four-point spark','element flame/tongue shape','radial burst','shockwave ring seen straight from above (perfect circle)','ornate magic sigil (circular rune emblem)','vertical pillar of energy','curling wisp','twinkle star','diagonal speed streak','soft puffy cloud']


def sheet(paths, out):
    ims = [Image.open(p).convert('RGBA').resize((256, 256), Image.NEAREST) for p in paths]
    bg = Image.new('RGBA', (len(ims) * 288 + 32, 320), (128, 128, 128, 255))
    for i, im in enumerate(ims):
        bg.alpha_composite(im, (32 + i * 288, 32))
    bg.save(out)


for kind in ('icon', 'scroll'):
    sheet([ROOT / f'docs/art/spell_{kind}_reference/reference_{i}.png' for i in range(1, 5)], V2 / f'{kind}_reference_x16.png')

out = []
for el, (color, spells) in SPELLS.items():
    items = '; '.join(f'{i}) {m}' for i, (_, m) in enumerate(spells, 1))
    out.append(f'## icons/{el}.png  (attach icon_reference_x16.png)\n'
      f'The attached image shows 4 reference 16x16 Minecraft spell icons. Create a NEW sprite sheet in exactly that art style: 6 square icons, 3 columns x 2 rows, wide pure white gaps, no text. Each icon is an opaque square tile with a black-to-{color} gradient background, a dark silhouette with glowing {color} edges, chunky 16x16 pixel art with bold simple shapes readable at 16 pixels. In reading order: {items}.\n')
for el, (color, spells) in SPELLS.items():
    items = '; '.join(f'{i}) {m}' for i, (_, m) in enumerate(spells, 1))
    out.append(f'## scrolls/{el}.png  (attach scroll_reference_x16.png)\n'
      f'The attached image shows reference 16x16 Minecraft spell scroll items (tilted dark scroll, ribbon bookmark, glowing rune in the middle). Create a NEW sprite sheet in exactly that art style and same tilt and silhouette: 6 scrolls, 3 columns x 2 rows, transparent background, wide gaps, no text. Chunky 16x16 pixel art. All 6 scroll bodies are {color} themed (dark shade) with the same ribbon; only the large glowing central rune differs. Runes in reading order, as very simple symbols of: {items}.\n')
for el, (color, _) in SPELLS.items():
    items = '; '.join(f'{i}) {m}' for i, m in enumerate(SPRITES, 1))
    out.append(f'## particles/{el}_sheet.png\n'
      f'Glowing pixel art magic particle sprite sheet for a Minecraft mod, element: {el}, colors: {color}. 12 sprites, 4 columns x 3 rows, each centered in its equal cell with wide empty space, on a PURE BLACK background (black will become transparent). No text, no grid lines, no frames. In reading order: {items}. Each sprite should look clearly {el}-themed.\n')
base = 'Glowing pixel art Minecraft magic circle(s) viewed straight from above, perfect circles, intricate rings and runes, on PURE BLACK background, no text labels, wide gaps. '
out.append(f'## particles/circle_sheet.png\n{base}6 circles, 3 columns x 2 rows, in reading order: fire (red orange), water (blue), lightning (yellow), nature (green), light (white gold), dark (violet).\n')
out.append(f'## particles/circle_explosion_wind_sheet.png\n{base}2 circles side by side: left explosion (orange yellow), right wind (teal mint).\n')
out.append(f'## particles/time_circle.png\n{base}1 single large circle: time magic (magenta pink and gold) with clock face motifs.\n')
out.append(f'## particles/gravity_circle.png' + chr(10) + base + '1 single large circle: gravity magic (deep indigo and icy periwinkle blue) with concentric orbit rings.' + chr(10))
(V2 / 'prompts.md').write_text('\n'.join(out), encoding='utf-8')
