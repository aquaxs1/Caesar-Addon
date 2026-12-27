#!/usr/bin/env python3
"""
tunnel.py <game folder> [scene ...]

Turns what TunnelProbe recorded (walk_<scene>.csv and .map) into numbers and a picture: how fast the runner went, how often it touched a wall, how it turned its view, what it
told the server about mining, and its way through the tunnels, one colour per stage. The short red strokes show where it looked.
"""
import collections
import csv
import glob
import math
import os
import sys

NUMBERS = {'t': float, 'x': float, 'y': float, 'z': float, 'yaw': float, 'pitch': float, 'sprint': int, 'wall': int, 'waiting': int}
COLORS = {'SEARCH': (255, 140, 0), 'DESCEND': (160, 90, 40), 'GO': (30, 110, 255), 'FOLLOW': (0, 140, 60), 'STRIP': (160, 0, 160)}
JUMP = 3.0  # blocks in one tick: a teleport, not a step


def load(path):
    ticks = []
    with open(path) as f:
        for row in csv.DictReader(f):
            if row['events'] is None:
                continue  # the last line of a run that still goes on
            ticks.append({k: NUMBERS[k](v) if k in NUMBERS else v for k, v in row.items()})
    return ticks


def step(a, b):
    return math.hypot(b['x'] - a['x'], b['z'] - a['z'])


def turn(a, b):
    return abs((b['yaw'] - a['yaw'] + 180.0) % 360.0 - 180.0)


def part(values, p):
    values = sorted(values)
    return values[min(len(values) - 1, int(p * len(values)))] if values else 0.0


def share(ticks, key):
    return 100.0 * sum(t[key] > 0 for t in ticks) / max(1, len(ticks))


def report(folder, scene):
    ticks = load(f'{folder}/walk_{scene}.csv')
    if len(ticks) < 3:
        print(f'{scene}: nothing recorded')
        return
    pairs = list(zip(ticks, ticks[1:]))
    following = [(a, b) for a, b in pairs if b['phase'] == 'FOLLOW' and b['waiting'] == 0 and step(a, b) < JUMP]
    speed = [20.0 * step(a, b) for a, b in following]
    turns = [turn(a, b) for a, b in pairs]
    events = [(t['t'], e) for t in ticks for e in t['events'].split()]
    # a block that is let go and taken again at once: the attack button was not really held
    dropped = sum(a[1].startswith('abort') and b[1].startswith('start') and a[1].split('@')[1] == b[1].split('@')[1] and b[0] - a[0] <= 2 for a, b in zip(events, events[1:]))
    print(f"{scene}: {len(ticks) / 20:.0f} s, {sum(step(a, b) for a, b in pairs if step(a, b) < JUMP):.0f} blocks, ticks per stage {dict(collections.Counter(t['phase'] for t in ticks))}")
    print(f"  in a tunnel: {sum(speed) / max(1, len(speed)):.1f} blocks per second, sprinting {share([b for _, b in following], 'sprint'):.0f} %, at a wall {share([b for _, b in following], 'wall'):.0f} %")
    print(f"  view, degrees per tick: half below {part(turns, 0.5):.1f}, 90 % below {part(turns, 0.9):.1f}, 99 % below {part(turns, 0.99):.1f}")
    print(f"  events {dict(collections.Counter(e.split('@')[0] for _, e in events))}, blocks let go and taken again {dropped}")
    print(f"  last status: {ticks[-1]['bar']}")
    draw(folder, scene, ticks, pairs)


def draw(folder, scene, ticks, pairs):
    from PIL import Image, ImageDraw
    with open(f'{folder}/walk_{scene}.map') as f:
        x0, z0, sx, sz, _ = map(int, f.readline().split())
        rows = f.read().split('\n')
    scale = 10 if sx <= 110 else 7
    image = Image.new('RGB', (sx * scale, sz * scale), (52, 54, 60))
    pen = ImageDraw.Draw(image)
    for z in range(sz):
        for x in range(sx):
            if rows[z][x] == '.':
                pen.rectangle([x * scale, z * scale, x * scale + scale - 1, z * scale + scale - 1], fill=(214, 214, 208))

    def at(t):
        return (t['x'] - x0) * scale, (t['z'] - z0) * scale

    for a, b in pairs:
        walked = step(a, b) < JUMP
        pen.line([at(a), at(b)], fill=COLORS[b['phase']] if walked else (255, 0, 0), width=2 if walked else 1)
    for t in ticks[::10]:
        x, z = at(t)
        yaw = math.radians(t['yaw'])
        pen.line([(x, z), (x - math.sin(yaw) * scale * 0.8, z + math.cos(yaw) * scale * 0.8)], fill=(220, 40, 40), width=1)
    image.save(f'{folder}/walk_{scene}.png')


if __name__ == '__main__':
    game = sys.argv[1]
    names = sys.argv[2:] or [os.path.basename(f)[len('walk_'):-len('.csv')] for f in sorted(glob.glob(f'{game}/walk_*.csv'), key=os.path.getmtime)]
    for name in names:
        report(game, name)
