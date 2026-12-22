#!/usr/bin/env python3
"""Draws the pixel art of the Sword Skins module (32x32, handle bottom left, tip top right) with its item models.

usage: sword_skins.py <resources dir>, for example addons/resources-2.2.4
"""
import json, math, os, sys
from PIL import Image

N = 32
R2 = math.sqrt(2)


def mix(a, b, k):
    k = max(0.0, min(1.0, k))
    return tuple(int(a[i] + (b[i] - a[i]) * k) for i in range(3))


def hexc(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def draw(spec, frame=0, frames=1):
    """Each pixel gets u (along the sword, 0 handle end .. 1 tip) and v (across, in pixels, >0 = upper left)."""
    img = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    px = img.load()
    c = {k: hexc(v) for k, v in spec["colors"].items()}
    grip, guard = spec.get("grip", 0.24), spec.get("guard", 0.30)
    phase = frame / frames
    for y in range(N):
        for x in range(N):
            a, b = x, N - 1 - y
            along, v = (a + b) / 2.0, (b - a) / R2
            u = (along - 1) / (N - 3)
            if u < -0.01 or u > 1.01:
                continue
            col = None
            if u < grip:
                w = spec.get("grip_w", 1.1)
                if abs(v) <= w:
                    col = mix(c["grip"], c["grip2"], 1 if int(along) % 3 == 0 else 0)
                if u < 0.07 and abs(v) <= w + 0.9:
                    col = c["gold"] if v > -0.8 else mix(c["gold"], (0, 0, 0), .35)
            elif u < guard:
                gw = spec.get("guard_w", 5.0)
                if abs(v) <= gw:
                    col = mix(c["gold"], (0, 0, 0), .3 if v < -1 else 0)
                    if abs(v) > gw - 1.2:
                        col = mix(c["gold"], (255, 255, 255), .35)
                    if abs(v) < 0.9:
                        col = c.get("gem", c["gold"])
            else:
                p = (u - guard) / (1 - guard)
                w, off = spec["shape"](p, along, phase)
                d = v - off
                if w > 0 and abs(d) <= w:
                    side = d / w
                    col = mix(c["blade"], c["light"], max(0, side)) if side > 0 else mix(c["blade"], c["dark"], -side)
                    if abs(d) > w - 0.75 and w > 1.2:
                        col = c["edge"] if d > 0 else c["dark"]
                    if spec.get("core") and abs(d) < spec["core"]:
                        col = c["core"]
                    if "paint" in spec:
                        col = spec["paint"](col, p, d, along, phase, c) or col
            if col:
                px[x, y] = col + (255,)
    # dark outline like the game's own items
    out = img.copy()
    op = out.load()
    line = c.get("line", (18, 14, 20))
    for y in range(N):
        for x in range(N):
            if px[x, y][3] == 0 and any(0 <= x + dx < N and 0 <= y + dy < N and px[x + dx, y + dy][3] for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                op[x, y] = line + (spec.get("line_a", 255),)
    return out


def straight(w, tip=.8):
    return lambda p, a, t: (w if p < tip else w * (1 - p) / (1 - tip) + .35, 0)


def leaf(p, a, t):
    return (2.0 + 1.0 * math.sin(p * math.pi * .95) if p < .78 else 2.6 * (1 - p) / .22 + .3, 0)


def curved(p, a, t):
    return (1.7 if p < .88 else 1.7 * (1 - p) / .12 + .3, 2.6 * math.sin(p * math.pi) - .4)


def wavy(p, a, t):
    return (2.0 * (1 if p < .82 else (1 - p) / .18) + .3, 1.2 * math.sin(p * 15) * (1 - p * .4))


def shard(p, a, t):
    return ((2.4 + (1.2 if int(a) % 5 < 2 else 0)) * (1 if p < .7 else (1 - p) / .3) + .3, 0)


def saw(p, a, t):
    return (2.2 + (1.3 if int(a) % 4 == 0 else 0), 0) if p < .86 else (2.2 * (1 - p) / .14 + .3, 0)


def flame(p, a, t):
    return ((2.5 + .9 * math.sin(p * 13 - t * 2 * math.pi)) * (1 if p < .6 else (1 - p) / .4) + .5, .7 * math.sin(p * 9 - t * 2 * math.pi) * p)


def paint_flame(col, p, d, a, t, c):
    k = abs(d) / 3 + p * .7 + .18 * math.sin(a * 1.7 - t * 2 * math.pi)
    return mix(mix(c["core"], c["blade"], k * 1.7), c["dark"], k - .55)


def paint_void(col, p, d, a, t, c):
    s = math.sin(a * 2.3 + d * 3.1) * math.sin(a * .9 - d * 2.2 - t * 2 * math.pi)
    return c["core"] if s > .72 else mix(col, c["light"], max(0, s) * .6)


def paint_stripes(col, p, d, a, t, c):
    return mix(c["core"], (0, 0, 0), .12 if d < -.6 else 0) if (a + d * .9) % 6 < 3 else col


def paint_petals(col, p, d, a, t, c):
    return c["core"] if (int(a), int(round(d))) in ((14, 1), (17, -1), (21, 1), (24, 0), (12, -1)) else col


def paint_plasma(col, p, d, a, t, c):
    pulse = .5 + .5 * math.sin(t * 2 * math.pi)
    return mix(c["core"], c["blade"], .15 * pulse) if abs(d) < .8 else mix(c["blade"], c["light"], .5 * pulse)


GOLD = dict(gold="E6B84A", grip="5A2A1C", grip2="7E4030")


def plasma(blade, light, dark):
    return dict(colors=dict(gold="8C94A0", grip="24262C", grip2="4A4E58", gem=blade, blade=blade, light=light, dark=dark, edge=light, core="FFFFFF", line=dark),
                shape=straight(1.7, .93), guard=.27, guard_w=1.9, grip_w=1.3, paint=paint_plasma, line_a=150, frames=6)


SKINS = {
    "gladius": dict(colors=dict(GOLD, gem="B3242C", blade="C9CED6", light="F4F7FA", dark="7C8492", edge="FFFFFF"), shape=leaf, guard_w=4.2),
    "eagle": dict(colors=dict(gold="FFD35A", grip="7A1218", grip2="A8202A", gem="D4373F", blade="F0C24C", light="FFF0B0", dark="A8741C", edge="FFF8D8", core="B3242C"), shape=straight(2.5), core=.5, guard_w=6.4),
    "katana": dict(colors=dict(gold="C09A40", grip="16161C", grip2="B8B8C4", gem="C09A40", blade="B9C0CC", light="FFFFFF", dark="4A5060", edge="FFFFFF"), shape=curved, guard=.27, guard_w=2.8),
    "flamberge": dict(colors=dict(GOLD, gem="4060C8", blade="AEB6C4", light="EEF2F8", dark="646C7C", edge="FFFFFF", core="7A8496"), shape=wavy, core=.4, guard_w=6),
    "plasma_red": plasma("FF2A34", "FF8A80", "7A0610"),
    "plasma_blue": plasma("2E8CFF", "9AD4FF", "0A2C80"),
    "plasma_green": plasma("2EE85A", "A8FFB4", "08641E"),
    "frost": dict(colors=dict(gold="9FD8F0", grip="1E3A5C", grip2="34608C", gem="FFFFFF", blade="8FDCF8", light="E8FBFF", dark="3C8CC0", edge="FFFFFF", core="C8F2FF"), shape=shard, core=.5),
    "inferno": dict(colors=dict(gold="5A1A10", grip="1C1010", grip2="3C1C14", gem="FFB020", blade="FF7A14", light="FFC040", dark="B01E08", edge="FFE070", core="FFF6B0", line="4A0C04"), shape=flame, paint=paint_flame, frames=8),
    "void": dict(colors=dict(gold="5C2A9C", grip="120A20", grip2="2C1850", gem="E070FF", blade="24103C", light="7A34C8", dark="0C0418", edge="A85CFF", core="F0C8FF"), shape=straight(2.6), paint=paint_void, frames=8),
    "sakura": dict(colors=dict(gold="F6C6D4", grip="5C2C3C", grip2="8C4860", gem="E0507C", blade="FFD6E2", light="FFFFFF", dark="E08CA8", edge="FFFFFF", core="E0507C"), shape=curved, guard=.28, guard_w=3.6, paint=paint_petals),
    "crystal": dict(colors=dict(gold="C8B0F0", grip="3C2C60", grip2="5C4890", gem="FFFFFF", blade="C08CFF", light="F4E4FF", dark="7038C0", edge="FFFFFF", core="E4C8FF"), shape=shard, core=.6),
    "emerald": dict(colors=dict(gold="E6B84A", grip="123C22", grip2="1E5C34", gem="B4FFD0", blade="2ED06C", light="B4FFD0", dark="0E7A3A", edge="DCFFE8", core="7CF0A4"), shape=leaf, core=.5),
    "bone": dict(colors=dict(gold="B8AC8C", grip="4A3A2C", grip2="6C5844", gem="8C1C1C", blade="E6DFC8", light="FFFDF0", dark="A89C7C", edge="FFFFFF"), shape=saw),
    "candy": dict(colors=dict(gold="2EA84C", grip="FFFFFF", grip2="E02C3C", gem="FFE070", blade="FFFFFF", light="FFFFFF", dark="D4D4DC", edge="FFFFFF", core="E02C3C"), shape=straight(2.2, .88), paint=paint_stripes),
    "shadow": dict(colors=dict(gold="3A3A44", grip="0C0C10", grip2="22222A", gem="D4373F", blade="1E1E26", light="4C4C5C", dark="0A0A0E", edge="D4373F", line="000000"), shape=straight(2.3, .72)),
}

if __name__ == "__main__":
    root = os.path.join(sys.argv[1], "assets", "caesar")
    for d in ("textures/item/sword", "models/item/sword", "items/sword"):
        os.makedirs(os.path.join(root, d), exist_ok=True)
    for name, spec in SKINS.items():
        n = spec.get("frames", 1)
        sheet = Image.new("RGBA", (N, N * n))
        for f in range(n):
            sheet.paste(draw(spec, f, n), (0, N * f))
        tex = os.path.join(root, "textures/item/sword", name + ".png")
        sheet.save(tex)
        if n > 1:
            with open(tex + ".mcmeta", "w") as out:
                json.dump({"animation": {"frametime": 2, "interpolate": True}}, out)
        with open(os.path.join(root, "models/item/sword", name + ".json"), "w") as out:
            json.dump({"parent": "minecraft:item/handheld", "textures": {"layer0": "caesar:item/sword/" + name}}, out, indent=2)
        with open(os.path.join(root, "items/sword", name + ".json"), "w") as out:
            json.dump({"model": {"type": "minecraft:model", "model": "caesar:item/sword/" + name}}, out, indent=2)
