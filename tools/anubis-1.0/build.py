#!/usr/bin/env python3
"""Builds a Caesar addon jar. Usage: build.py <addon dir> <config.json>"""
import json, os, re, shutil, subprocess, sys, zipfile, struct

ADDON = sys.argv[1]
CFG = json.load(open(os.path.join(ADDON, 'addon.json')))
OCLS = os.environ.get('OCLS', '/tmp/cz/addon/ocls')
CP = sorted('/tmp/cz/cp/' + f for f in os.listdir('/tmp/cz/cp') if f.endswith('.jar'))
ASM = ['/tmp/cz/lib/asm-9.8.jar', '/tmp/cz/lib/asm-tree-9.8.jar']
pkg = CFG['package']            # e.g. net.caesar.addon.classic
ppath = pkg.replace('.', '/')
swap_root = CFG['swap_root']    # e.g. caesar_classic_swap
build = os.path.join(ADDON, 'build')
shutil.rmtree(build, ignore_errors=True)
os.makedirs(build)

def is_iface(path):
    with open(path, 'rb') as f:
        b = f.read()
    # parse constant pool to reach access flags
    i = 10; n = struct.unpack('>H', b[8:10])[0]; k = 1
    while k < n:
        t = b[i]
        if t == 1: l = struct.unpack('>H', b[i+1:i+3])[0]; i += 3 + l
        elif t in (3, 4): i += 5
        elif t in (5, 6): i += 9; k += 1
        elif t in (7, 8, 16, 19, 20): i += 3
        elif t in (9, 10, 11, 12, 17, 18): i += 5
        elif t == 15: i += 4
        else: raise Exception('cp tag %d' % t)
        k += 1
    acc = struct.unpack('>H', b[i:i+2])[0]
    return bool(acc & 0x0200)

# 1. split patched classes: replace existing Anubis classes (swap) vs brand new classes (ship)
swap, ship = [], []
for d in CFG.get('patched_dirs', []):
    d = os.path.join(ADDON, d)
    for r, _, fs in os.walk(d):
        for f in fs:
            if not f.endswith('.class'): continue
            p = os.path.join(r, f); rel = os.path.relpath(p, d)[:-6]
            (swap if os.path.exists(os.path.join(OCLS, rel + '.class')) else ship).append((rel, p))

# 2. one empty mixin per swapped class
gen = os.path.join(build, 'gen')
mixin_names = []
for i, (rel, p) in enumerate(sorted(swap)):
    name = 'Swap%03d' % i
    kind = 'interface' if is_iface(p) else 'abstract class'
    src = f'''package {pkg}.mixin.swap;

/** Replaced by the patched {rel.replace('/', '.')} (see SwapPlugin). */
@org.spongepowered.asm.mixin.Mixin(targets = "{rel.replace('/', '.')}", remap = false)
public {kind} {name} {{
}}
'''
    os.makedirs(os.path.join(gen, ppath, 'mixin', 'swap'), exist_ok=True)
    open(os.path.join(gen, ppath, 'mixin', 'swap', name + '.java'), 'w').write(src)
    mixin_names.append('swap.' + name)

# 3. compile
srcs = []
for root in [os.path.join(ADDON, 'src'), gen]:
    for r, _, fs in os.walk(root):
        srcs += [os.path.join(r, f) for f in fs if f.endswith('.java')]
classes = os.path.join(build, 'classes')
os.makedirs(classes)
stage = os.path.join(build, 'patched')  # patched + new classes visible to javac first
for rel, p in swap + ship:
    os.makedirs(os.path.dirname(os.path.join(stage, rel)), exist_ok=True)
    shutil.copy(p, os.path.join(stage, rel + '.class'))
extra = [os.path.join(ADDON, d) for d in CFG.get('class_dirs', [])]
cp = ':'.join([stage] + extra + [OCLS] + CP + ASM)
r = subprocess.run(['javac', '--release', '21', '-nowarn', '-proc:none', '-encoding', 'UTF-8', '-cp', cp, '-d', classes] + srcs, capture_output=True, text=True)
out = '\n'.join(l for l in (r.stdout + r.stderr).splitlines() if 'JAVA_TOOL' not in l)
if r.returncode != 0:
    print(out); sys.exit(1)

# 4. mixin list from compiled mixin package
for r_, _, fs in os.walk(os.path.join(classes, ppath, 'mixin')):
    for f in fs:
        if f.endswith('.class') and '$' not in f:
            rel = os.path.relpath(os.path.join(r_, f), os.path.join(classes, ppath, 'mixin'))[:-6].replace('/', '.')
            if not rel.startswith('swap.'): mixin_names.append(rel)
mixins = {
    "required": True, "minVersion": "0.8", "package": pkg + ".mixin", "compatibilityLevel": "JAVA_21",
    "plugin": pkg + ".swap.SwapPlugin", "client": sorted(set(mixin_names)),
    "injectors": {"defaultRequire": 1}
}

# 5. jar
jar = CFG['jar']
os.makedirs(os.path.dirname(jar), exist_ok=True)
if os.path.exists(jar): os.remove(jar)
with zipfile.ZipFile(jar, 'w', zipfile.ZIP_DEFLATED) as z:
    z.writestr('META-INF/MANIFEST.MF', 'Manifest-Version: 1.0\n\n')
    for r_, _, fs in os.walk(classes):
        for f in fs:
            p = os.path.join(r_, f); z.write(p, os.path.relpath(p, classes))
    for d in extra:
        for r_, _, fs in os.walk(d):
            for f in fs:
                p = os.path.join(r_, f); z.write(p, os.path.relpath(p, d))
    for rel, p in ship:
        z.write(p, rel + '.class')
    for rel, p in swap:
        z.write(p, swap_root + '/' + rel + '.bin')
    res = os.path.join(ADDON, 'res')
    for r_, _, fs in os.walk(res):
        for f in fs:
            p = os.path.join(r_, f); rel = os.path.relpath(p, res)
            if rel == 'fabric.mod.json':
                z.writestr(rel, open(p).read().replace('${version}', CFG['version']))
            else:
                z.write(p, rel)
    z.writestr(CFG['mixins_file'], json.dumps(mixins, indent=2))
print(out)
print(f'built {jar}: {len(swap)} swapped, {len(ship)} new, {len(mixin_names)} mixins, {os.path.getsize(jar)} bytes')
