# -*- coding: utf-8 -*-
"""ChatGPT で描かせた魔法の粒子・魔法陣のシートを切り出して、Minecraft のテクスチャにする。

  python tools/make_magic_fx.py

入力（tools/art/magic_fx/、どれも黒背景の発光ドット絵。黒 = 透明）:
  <属性>_sheet.png  4x3、属性ごとの粒子 12 種（並びは common の FxSprite と同じ）
  circle_sheet.png  3x2、属性ごとの魔法陣（火・水・雷 / 自然・光・闇）
  circle_explosion_wind_sheet.png  2x1、爆発・風の魔法陣
  time_circle.png   時間の魔法陣 1 つ
  gravity_circle.png 重力の魔法陣 1 つ
出力:
  textures/particle/<属性>_<種類>.png と particles/<属性>_<種類>.json
  textures/entity/magic_circle_<属性>.png（128px）
  textures/entity/soft_glow.png（弾の後ろの光輪、白。頂点色で色を付ける）
  tools/art/magic_fx/preview.png（確認用）
"""
import json
import pathlib

import numpy as np
from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent.parent
ART = ROOT / "tools/art/magic_fx"
ASSETS = ROOT / "common/src/main/resources/assets/arcanelegacy"
TEX = ASSETS / "textures/particle"
ENTITY = ASSETS / "textures/entity"
PARTICLES = ASSETS / "particles"

ELEMENTS = ["fire", "water", "lightning", "nature", "light", "dark"]  # 魔法陣のシート（3x2）の並びでもある
SHEET_ELEMENTS = ELEMENTS + ["explosion", "wind", "time", "gravity"]  # 粒子のシートがある属性（explosion = 核爆発の絵）
EXTRA_CIRCLES = ["explosion", "wind"]  # circle_explosion_wind_sheet.png（2x1）の並び
# FxSprite の順（シートの読み順）と出力の大きさ
SPRITES = [
    ("core", 32), ("mote", 16), ("spark", 16), ("flame", 32),
    ("burst", 32), ("shockwave", 64), ("sigil", 64), ("pillar", 32),
    ("wisp", 32), ("twinkle", 16), ("streak", 32), ("cloud", 32),
]
CIRCLE_SIZE = 128


def runs(mask_1d, min_gap):
    """前景のある区間 [a, b) の一覧。min_gap 未満の隙間はつなぐ"""
    idx = np.flatnonzero(mask_1d)
    if idx.size == 0:
        return [[0, len(mask_1d)]]
    out = [[idx[0], idx[0] + 1]]
    for i in idx[1:]:
        if i - out[-1][1] < min_gap:
            out[-1][1] = i + 1
        else:
            out.append([i, i + 1])
    return out


def cells(fg, cols, rows):
    """均等な格子の各マスで、一番大きい前景の塊の外接矩形を返す（読み順）"""
    h, w = fg.shape
    out = []
    for r in range(rows):
        for c in range(cols):
            y0, y1 = r * h // rows, (r + 1) * h // rows
            x0, x1 = c * w // cols, (c + 1) * w // cols
            sub = fg[y0:y1, x0:x1]
            ya = max(runs(sub.any(axis=1), 14), key=lambda t: t[1] - t[0])
            xa = max(runs(sub.any(axis=0), 14), key=lambda t: t[1] - t[0])
            out.append((x0 + xa[0], y0 + ya[0], x0 + xa[1], y0 + ya[1]))
    return out


def square(box, pad):
    x0, y0, x1, y1 = box
    cx, cy = (x0 + x1) / 2, (y0 + y1) / 2
    s = max(x1 - x0, y1 - y0) * (1 + pad)
    return int(round(cx - s / 2)), int(round(cy - s / 2)), int(round(cx + s / 2)), int(round(cy + s / 2))


def crop(arr, box):
    """はみ出す所は 0 で埋めて切り抜く"""
    x0, y0, x1, y1 = box
    h, w = arr.shape[:2]
    out = np.zeros((y1 - y0, x1 - x0) + arr.shape[2:], arr.dtype)
    sx0, sy0, sx1, sy1 = max(x0, 0), max(y0, 0), min(x1, w), min(y1, h)
    out[sy0 - y0:sy1 - y0, sx0 - x0:sx1 - x0] = arr[sy0:sy1, sx0:sx1]
    return out


def shrink(premul, size):
    """前乗算の RGBA を面積の平均で縮める（縁に黒がにじまない）"""
    img = Image.fromarray(np.clip(premul * 255, 0, 255).astype(np.uint8), "RGBA")
    return np.asarray(img.resize((size, size), Image.BOX), np.float32) / 255


def unpremul(p):
    a = p[..., 3:4]
    rgb = np.where(a > 1e-4, p[..., :3] / np.maximum(a, 1e-4), 0)
    out = np.concatenate([np.clip(rgb, 0, 1), a], axis=-1)
    out[out[..., 3] < 0.04] = 0
    return Image.fromarray((out * 255 + 0.5).astype(np.uint8), "RGBA")


def glow_sheet(path, cols, rows, sizes):
    """黒背景の光を透過の絵に戻す: 不透明度 = 一番明るい成分、色 = RGB / 不透明度"""
    rgb = np.asarray(Image.open(path).convert("RGB"), np.float32) / 255
    m = rgb.max(axis=-1)
    a = np.clip((m - 0.04) / 0.96, 0, 1)
    fg = a > 0.08
    premul = np.concatenate([rgb * (a / np.maximum(m, 1e-4))[..., None], a[..., None]], axis=-1)
    return [unpremul(shrink(crop(premul, square(box, 0.06)), size))
            for box, size in zip(cells(fg, cols, rows), sizes)]


def solid_core(img, frac):
    """虚無の球: 明るさ = 不透明度だと黒い中心が透けるので、輪の内側を不透明な黒紫で埋める"""
    a = np.asarray(img, np.float32) / 255
    h, w = a.shape[:2]
    yy, xx = np.mgrid[0:h, 0:w]
    r = np.hypot(xx - (w - 1) / 2, yy - (h - 1) / 2)
    inside = (r < w * frac) & (a[..., 3] < 0.6)
    a[inside] = [0.04, 0.0, 0.08, 0.95]
    return Image.fromarray((a * 255 + 0.5).astype(np.uint8), "RGBA")


def soft_glow(size=64):
    yy, xx = np.mgrid[0:size, 0:size]
    r = np.hypot(xx - (size - 1) / 2, yy - (size - 1) / 2) / (size / 2)
    a = np.clip(1 - r, 0, 1) ** 2
    out = np.zeros((size, size, 4), np.float32)
    out[..., :3] = 1
    out[..., 3] = a
    return Image.fromarray((out * 255 + 0.5).astype(np.uint8), "RGBA")


def main():
    TEX.mkdir(parents=True, exist_ok=True)
    ENTITY.mkdir(parents=True, exist_ok=True)
    PARTICLES.mkdir(parents=True, exist_ok=True)
    preview = []
    for elem in SHEET_ELEMENTS:
        imgs = glow_sheet(ART / f"{elem}_sheet.png", 4, 3, [s for _, s in SPRITES])
        if elem == "time":
            # 衝撃波の輪が斜めから見た楕円で描かれたので、地面に寝かせられるよう真円に伸ばす
            ring = imgs[5]
            imgs[5] = ring.crop(ring.getbbox()).resize(ring.size, Image.BOX)
        if elem == "dark":
            imgs[0] = solid_core(imgs[0], 0.2)
        for (name, _), img in zip(SPRITES, imgs):
            pid = f"{elem}_{name}"
            img.save(TEX / f"{pid}.png")
            (PARTICLES / f"{pid}.json").write_text(
                json.dumps({"textures": [f"arcanelegacy:{pid}"]}) + "\n", encoding="utf-8")
        # PUFF（大きな煙の塊）は CLOUD の絵を使い回す
        (PARTICLES / f"{elem}_puff.json").write_text(
            json.dumps({"textures": [f"arcanelegacy:{elem}_cloud"]}) + "\n", encoding="utf-8")
        preview.append(imgs)
        print(elem, "ok")
    circles = glow_sheet(ART / "circle_sheet.png", 3, 2, [CIRCLE_SIZE] * 6)
    for elem, img in zip(ELEMENTS, circles):
        img.save(ENTITY / f"magic_circle_{elem}.png")
    extra = glow_sheet(ART / "circle_explosion_wind_sheet.png", 2, 1, [CIRCLE_SIZE] * 2)
    for elem, img in zip(EXTRA_CIRCLES, extra):
        img.save(ENTITY / f"magic_circle_{elem}.png")
    time_circle = glow_sheet(ART / "time_circle.png", 1, 1, [CIRCLE_SIZE])
    time_circle[0].save(ENTITY / "magic_circle_time.png")
    gravity_circle = glow_sheet(ART / "gravity_circle.png", 1, 1, [CIRCLE_SIZE])
    gravity_circle[0].save(ENTITY / "magic_circle_gravity.png")
    circles += extra + time_circle + gravity_circle  # 並びは SHEET_ELEMENTS と同じ
    soft_glow().save(ENTITY / "soft_glow.png")

    # 確認用: 暗い灰色と空色の上に並べる（1 行 = 1 属性、右端に魔法陣）
    cell = 96
    sheet = Image.new("RGBA", (cell * 13, cell * len(preview) * 2), (0, 0, 0, 255))
    for row, imgs in enumerate(preview):
        for half, bg in enumerate([(30, 30, 36, 255), (140, 180, 220, 255)]):
            for col, img in enumerate(imgs + circles[row:row + 1]):
                tile = Image.new("RGBA", (cell, cell), bg)
                tile.alpha_composite(img.resize((cell, cell), Image.NEAREST))
                sheet.paste(tile, (col * cell, (row * 2 + half) * cell))
    sheet.save(ART / "preview.png")
    print("wrote preview")


if __name__ == "__main__":
    main()
