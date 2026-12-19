#!/usr/bin/env python3
"""Regenerate the README banner: python3 scripts/make-banner.py"""
import base64, random, sys, pathlib
random.seed(26)
W, H, B = 1280, 400, 40          # width, height, block size
cols = W // B
ground_top = H - 3 * B           # 3 rows of terrain
out = []
a = out.append
a(f'<svg xmlns="http://www.w3.org/2000/svg" xmlns:xlink="http://www.w3.org/1999/xlink" width="{W}" height="{H}" viewBox="0 0 {W} {H}" role="img" aria-label="Minecraft, but... challenge plugins and mods by StreamWizard">')
a('<defs>')
a('<linearGradient id="sky" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#0d1117"/><stop offset="1" stop-color="#1a2029"/></linearGradient>')
a('<clipPath id="r"><rect width="%d" height="%d" rx="18"/></clipPath>' % (W, H))
a('<filter id="glow" x="-50%" y="-50%" width="200%" height="200%"><feGaussianBlur stdDeviation="6" result="b"/><feMerge><feMergeNode in="b"/><feMergeNode in="SourceGraphic"/></feMerge></filter>')
a('</defs>')
a('<g clip-path="url(#r)">')
a(f'<rect width="{W}" height="{H}" fill="url(#sky)"/>')

# faint pixel stars
for _ in range(45):
    x, y = random.randrange(0, W, 8), random.randrange(0, ground_top - 60, 8)
    a(f'<rect x="{x}" y="{y}" width="4" height="4" fill="#c9d1d9" opacity="{random.choice([.15,.25,.4])}"/>')

def block(x, y, base, shades, top=None):
    a(f'<rect x="{x}" y="{y}" width="{B}" height="{B}" fill="{base}"/>')
    p = B // 5
    for i in range(5):
        for j in range(5):
            if random.random() < .35:
                a(f'<rect x="{x+i*p}" y="{y+j*p}" width="{p}" height="{p}" fill="{random.choice(shades)}"/>')
    if top:
        a(f'<rect x="{x}" y="{y}" width="{B}" height="{p+2}" fill="{top}"/>')
        for i in range(5):
            if random.random() < .5:
                a(f'<rect x="{x+i*p}" y="{y+p+2}" width="{p}" height="{p//2+2}" fill="{top}"/>')
    a(f'<rect x="{x+.5}" y="{y+.5}" width="{B-1}" height="{B-1}" fill="none" stroke="#000" stroke-opacity=".18"/>')

# letters that "survive": blocks float up out of gaps
gaps = {5, 13, 22, 25, 29}
floating = {22: ('S', 150), 25: ('A', 96), 29: ('D', 128)}
for c in range(cols):
    x = c * B
    for r in range(3):
        y = ground_top + r * B
        if c in gaps and r == 0:
            continue
        if r == 0:
            block(x, y, '#6b4a2f', ['#5a3d26', '#7d5a3c'], top='#5fa23a')
        elif r == 1:
            block(x, y, '#6b4a2f', ['#5a3d26', '#7d5a3c', '#4e3421'])
        else:
            block(x, y, '#7a7f87', ['#6a6f77', '#8b9098', '#5d6168'])

# floating letter tiles over two gaps
for c, (ch, lift) in floating.items():
    x = c * B
    y = ground_top - lift
    a(f'<g filter="url(#glow)"><rect x="{x-4}" y="{y}" width="{B+8}" height="{B+8}" rx="4" fill="#f5c518"/>')
    a(f'<rect x="{x}" y="{y+4}" width="{B}" height="{B}" rx="2" fill="#ffd84d"/></g>')
    a(f'<text x="{x+B/2}" y="{y+B/2+14}" text-anchor="middle" font-family="Consolas, Menlo, monospace" font-weight="800" font-size="30" fill="#3d2f00">{ch}</text>')
    # dotted trail back to gap
    for k in range(max(1, (lift - B - 16) // 14)):
        a(f'<rect x="{x+B/2-3}" y="{y+B+16+k*12}" width="6" height="6" fill="#ffd84d" opacity="{max(.12, .6-k*.08):.2f}"/>')

# title
font = "'Segoe UI', 'Helvetica Neue', Arial, sans-serif"
a(f'<text x="72" y="130" font-family="{font}" font-weight="900" font-size="76" letter-spacing="1" fill="#ffffff">Minecraft, but<tspan fill="#ffd84d">...</tspan></text>')
a(f'<text x="74" y="178" font-family="{font}" font-weight="500" font-size="26" fill="#9aa4b2">Challenge plugins &amp; mods. One repo, every weird rule.</text>')
# pills
px = 74
for label, fill in [('Paper', '#2f6fde'), ('Fabric', '#c2a073'), ('MC 26.4.1', '#3a8a3a'), ('Java 25', '#d9622b')]:
    w = 28 + len(label) * 10
    a(f'<rect x="{px}" y="200" width="{w}" height="32" rx="16" fill="{fill}" fill-opacity=".16" stroke="{fill}" stroke-opacity=".7"/>')
    a(f'<text x="{px + w/2}" y="221" text-anchor="middle" font-family="{font}" font-weight="700" font-size="15" fill="#e6edf3">{label}</text>')
    px += w + 10
# StreamWizard logo, embedded so it renders inside GitHub's <img> sandbox
logo_png = pathlib.Path(__file__).resolve().parent.parent / '.github/assets/streamwizard-logo.png'
logo = base64.b64encode(logo_png.read_bytes()).decode()
L = 84
lx, ly = W - 52 - L, 16
a(f'<image x="{lx}" y="{ly}" width="{L}" height="{L}" href="data:image/png;base64,{logo}" xlink:href="data:image/png;base64,{logo}"/>')
a(f'<text x="{lx-14}" y="{ly+38}" text-anchor="end" font-family="{font}" font-weight="600" font-size="14" fill="#9aa4b2">by</text>')
a(f'<text x="{lx-14}" y="{ly+62}" text-anchor="end" font-family="{font}" font-weight="800" font-size="22" fill="#ffffff">StreamWizard</text>')
a('</g></svg>')
open(sys.argv[1] if len(sys.argv) > 1 else pathlib.Path(__file__).resolve().parent.parent / '.github/assets/banner.svg', 'w').write('\n'.join(out))
