#!/usr/bin/env python3
"""Puts pictures side by side: sheet.py out.jpg columns a.jpg b.jpg ..."""
import sys
from PIL import Image

out, columns, files = sys.argv[1], int(sys.argv[2]), sys.argv[3:]
pictures = [Image.open(f).convert('RGB') for f in files]
w, h = pictures[0].size
sheet = Image.new('RGB', (w * columns, h * -(-len(pictures) // columns)))
for i, p in enumerate(pictures):
    sheet.paste(p, (i % columns * w, i // columns * h))
if sheet.width > 2600:
    sheet = sheet.resize((2600, sheet.height * 2600 // sheet.width))
sheet.save(out, quality=88)
