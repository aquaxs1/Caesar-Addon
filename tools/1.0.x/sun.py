from PIL import Image, ImageDraw, ImageFilter
import numpy as np
src = np.asarray(Image.open('/tmp/cz/out/assets/caesar/textures/gui/menu/bg_sun.png').convert('RGBA')).astype(np.float32)
h, w = src.shape[:2]
rgb = src[..., :3]
sat = rgb.max(-1) - rgb.min(-1)
disk = (sat > 120) & (src[..., 3] > 200)
ys, xs = np.nonzero(disk)
cx, cy = xs.mean(), ys.mean()
r = np.sqrt(disk.sum() / np.pi)
print('disk centre', cx, cy, 'radius', r)
# Scheibe ausschneiden (etwas innerhalb des Rands, damit kein heller Saum bleibt)
R0 = r - 6
crop = Image.fromarray(src.astype(np.uint8)).crop((int(cx - R0), int(cy - R0), int(cx + R0), int(cy + R0)))
S = 1024
R = 0.3115 * S  # Scheibenradius, den DuskScene erwartet
crop = crop.resize((int(2 * R), int(2 * R)), Image.LANCZOS)
yy, xx = np.mgrid[0:S, 0:S].astype(np.float32)
d = np.sqrt((xx - S / 2 + 0.5) ** 2 + (yy - S / 2 + 0.5) ** 2)
# Glow: warmes Licht, faellt bis kurz vor den Bildrand auf 0
t = np.clip((d - R) / (S / 2 - 8 - R), 0, 1)
glow_a = (1 - t) ** 2.2 * 0.75
out = np.zeros((S, S, 4), np.float32)
out[..., 0] = 255; out[..., 1] = 196; out[..., 2] = 120
out[..., 3] = np.where(d > R, glow_a * 255, 0)
disk_layer = np.zeros((S, S, 4), np.float32)
o = int(S / 2 - R)
disk_layer[o:o + crop.size[1], o:o + crop.size[0]] = np.asarray(crop.convert('RGBA')).astype(np.float32)
edge = np.clip(R - d + 1.5, 0, 1)  # weicher Rand
disk_layer[..., 3] = 255 * edge
a1 = disk_layer[..., 3:4] / 255; a0 = out[..., 3:4] / 255
a = a1 + a0 * (1 - a1)
col = (disk_layer[..., :3] * a1 + out[..., :3] * a0 * (1 - a1)) / np.maximum(a, 1e-6)
res = np.dstack([col, a * 255]).clip(0, 255).astype(np.uint8)
res[d > S / 2 - 4, 3] = 0
Image.fromarray(res).save('bg_sun.png', optimize=True)
