#!/usr/bin/env python3
"""Regenerate the StreamWizard brand images (README banner, org avatar, challenge icon, gallery).

    GEIST_DIR=/path/to/fonts python3 scripts/make-brand-images.py

Writes to branding-preview/. Review them, then copy into .github/assets/ or a challenge's assets/.
Follows the StreamWizard brand guide: #0a0a0a background, Wizard purple #9e7aff accent, Geist,
logo used as-is (no recolouring of the file, no effects), 25% clear space around the mark.
"""
import os, random, math
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
from PIL import Image, ImageDraw, ImageFont, ImageChops, ImageFilter

OUT = os.path.join(ROOT, "branding-preview") + "/"
FONTS = os.environ.get("GEIST_DIR", "").rstrip("/") + "/"   # folder with Geist-Regular.ttf + Geist-SemiBold.ttf
LOGO = os.path.join(ROOT, ".github/assets/streamwizard-logo.png")

BG = (10, 10, 10)          # social card background #0a0a0a
TITLE = (250, 250, 250)    # #fafafa
SUB = (161, 161, 170)      # #a1a1aa
PURPLE = (158, 122, 255)   # Wizard purple #9e7aff
AMBER, PINK = (255, 189, 122), (254, 139, 187)

def font(size, bold=True):
    return ImageFont.truetype(FONTS + ("Geist-SemiBold.ttf" if bold else "Geist-Regular.ttf"), size)

def logo_mask(height):
    """The mark, unmodified: its own alpha used as a mask (same as the site's CSS mask)."""
    ink = Image.open(LOGO).convert("RGBA").getchannel("A")  # white mark on transparent
    ink = ink.crop(ink.getbbox())
    w = round(ink.width * height / ink.height)
    return ink.resize((w, height), Image.LANCZOS)

def paste_logo(img, mask, x, y, color=TITLE):
    img.paste(Image.new("RGB", mask.size, color), (x, y), mask)

def glows(img, spots):
    """Heavily transparent radial glows, atmosphere only."""
    W, H = img.size
    layer = Image.new("RGB", (W, H), (0, 0, 0))
    for (cx, cy, r, col, a) in spots:
        g = Image.new("L", (W, H), 0)
        ImageDraw.Draw(g).ellipse([cx - r, cy - r, cx + r, cy + r], fill=int(255 * a))
        g = g.filter(ImageFilter.GaussianBlur(r * 0.6))
        layer = ImageChops.add(layer, Image.composite(Image.new("RGB", (W, H), col), Image.new("RGB", (W, H), 0), g))
    return ImageChops.add(img, layer)

def text(d, xy, s, f, fill, tracking=0):
    x, y = xy
    for ch in s:
        d.text((x, y), ch, font=f, fill=fill)
        x += f.getlength(ch) + tracking
    return x

def text_width(s, f, tracking=0):
    return sum(f.getlength(c) for c in s) + tracking * (len(s) - 1)

def terrain(img, top, B, gaps=(), letters=None, seed=26):
    rnd = random.Random(seed)
    d = ImageDraw.Draw(img)
    W, H = img.size
    rows = (H - top + B - 1) // B
    for c in range(W // B + 1):
        for r in range(rows):
            x, y = c * B, top + r * B
            if c in gaps and r == 0:
                continue
            if r == 0:   base, sh, topc = (96, 72, 50), [(84, 62, 42), (108, 82, 58)], (88, 140, 62)
            elif r == 1: base, sh, topc = (96, 72, 50), [(84, 62, 42), (108, 82, 58), (74, 54, 36)], None
            else:        base, sh, topc = (112, 114, 118), [(98, 100, 104), (128, 130, 134), (90, 92, 96)], None
            d.rectangle([x, y, x + B - 1, y + B - 1], fill=base)
            p = B // 5
            for i in range(5):
                for j in range(5):
                    if rnd.random() < .35:
                        d.rectangle([x + i * p, y + j * p, x + i * p + p - 1, y + j * p + p - 1], fill=rnd.choice(sh))
            if topc:
                d.rectangle([x, y, x + B - 1, y + p + 2], fill=topc)
                for i in range(5):
                    if rnd.random() < .5:
                        d.rectangle([x + i * p, y + p + 2, x + i * p + p - 1, y + p + p // 2 + 4], fill=topc)
            d.rectangle([x, y, x + B - 1, y + B - 1], outline=(0, 0, 0))
    # fade terrain into background so it reads as footage, not decoration
    fade = Image.new("L", (W, H), 0)
    fd = ImageDraw.Draw(fade)
    for yy in range(top - B, H):
        fd.line([(0, yy), (W, yy)], fill=int(255 * min(1, max(0, (yy - top + B) / (B * 2.2)))))
    return fade

def letter_tile(img, x, y, size, ch):
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([x, y, x + size, y + size], radius=size // 6, fill=PURPLE)
    f = font(int(size * 0.62))
    d.text((x + size / 2, y + size / 2 + size * 0.02), ch, font=f, fill=BG, anchor="mm")

# ---------- 1. README / page banner (2560x800, shown at 1280x400) ----------
def banner(path, W=2560, H=640):
    img = Image.new("RGB", (W, H), BG)
    img = glows(img, [(int(W * .8), int(H * .2), 520, PURPLE, .22), (int(W * .95), int(H * .75), 380, PINK, .12), (int(W * .62), int(H * .9), 360, AMBER, .08)])
    d = ImageDraw.Draw(img)
    x0 = 144
    # eyebrow: accent dot + label (social card layout)
    d.ellipse([x0, 128, x0 + 28, 156], fill=PURPLE)
    text(d, (x0 + 48, 118), "StreamWizard Minecraft challenges", font(48, False), SUB)
    text(d, (x0, 196), "Minecraft, but...", font(164), TITLE, tracking=-6)
    text(d, (x0, 414), "Paper plugins and Fabric mods. Open source.", font(56, False), SUB)
    d.rounded_rectangle([x0, 514, x0 + 360, 526], radius=6, fill=PURPLE)
    # logo right, vertically centred, clear space respected
    m = logo_mask(300)
    paste_logo(img, m, W - 200 - m.width, (H - m.height) // 2)
    img.save(path, optimize=True)

# ---------- 2. Org avatar (1024x1024), mark at 50% height = 25% clear space ----------
def avatar(path, S=1024):
    img = Image.new("RGB", (S, S), BG)
    m = logo_mask(S // 2)
    paste_logo(img, m, (S - m.width) // 2, S // 4)
    img.save(path, optimize=True)

# ---------- 3. Challenge icon (512x512) ----------
def challenge_icon(path, S=512):
    img = Image.new("RGB", (S, S), BG)
    B = 64
    top = S - 3 * B
    ground = Image.new("RGB", (S, S), BG)
    terrain(ground, top, B, gaps=(3,), seed=7)
    img.paste(ground.crop((0, top, S, S)), (0, top))
    letter_tile(img, 136, 56, 240, "A")
    d = ImageDraw.Draw(img)
    for k in range(4):
        yy = 56 + 240 + 22 + k * 24
        d.rectangle([3 * B + B // 2 - 6, yy, 3 * B + B // 2 + 6, yy + 12], fill=tuple(int(v * (0.8 - k * 0.15)) for v in PURPLE))
    img.save(path, optimize=True)

# ---------- 4. Modrinth gallery image (1920x1080) ----------
def gallery(path, W=1920, H=1080):
    img = Image.new("RGB", (W, H), BG)
    img = glows(img, [(int(W * .7), int(H * .15), 480, PURPLE, .2), (int(W * .9), int(H * .5), 340, PINK, .1)])
    B = 96
    top = H - 3 * B
    ground = Image.new("RGB", (W, H), BG)
    fade = terrain(ground, top, B, gaps=(4, 12, 15), seed=11)
    img = Image.composite(ground, img, fade)
    for c, lift, ch in [(12, 230, "S"), (15, 170, "D")]:
        letter_tile(img, c * B + 8, top - lift, B - 16, ch)
    d = ImageDraw.Draw(img)
    x0 = 140
    d.ellipse([x0, 152, x0 + 24, 176], fill=PURPLE)
    text(d, (x0 + 42, 142), "Random Letter Blocks", font(42, False), SUB)
    text(d, (x0, 210), "Every minute, a new letter.", font(96), TITLE, tracking=-3)
    x = text(d, (x0, 330), "Blocks without it ", font(96), TITLE, tracking=-3)
    text(d, (x, 330), "disappear.", font(96), PURPLE, tracking=-3)
    text(d, (x0, 470), "A Minecraft challenge plugin for Paper.", font(44, False), SUB)
    d.rounded_rectangle([x0, 550, x0 + 270, 559], radius=5, fill=PURPLE)
    img.save(path, optimize=True)

# ---------- 5. Profile cover (1920x220, CurseForge) ----------
SOCIALS = [("discord", "discord.streamwizard.org"), ("github", "github.com/streamwizard"), ("website", "streamwizard.org")]

def social_icon(name, size):
    ic = Image.open(os.path.join(ROOT, ".github/assets/social", name + ".png")).convert("RGBA").getchannel("A")
    return ic.resize((size, size), Image.LANCZOS)

def cover(path, W=3840, H=440):
    """Rendered at 2x, saved at 1920x220. Content stays in the middle half: narrow screens crop the sides."""
    img = Image.new("RGB", (W, H), BG)
    img = glows(img, [(int(W * .6), int(H * .2), 520, PURPLE, .22), (int(W * .78), int(H * .9), 420, PINK, .12), (int(W * .35), int(H * 1.1), 380, AMBER, .07)])
    d = ImageDraw.Draw(img)
    left, right = int(W * .25), int(W * .75)
    # socials, left
    f = font(40, False)
    # CurseForge overlays the avatar and name on the bottom-left (about y > 160 of 220), so stay above it
    row, size = 84, 40
    y0 = 48
    for i, (name, label) in enumerate(SOCIALS):
        y = y0 + i * row
        img.paste(Image.new("RGB", (size, size), SUB), (left, y), social_icon(name, size))
        text(d, (left + size + 28, y - 2), label, f, SUB)
    # title + logo, right
    m = logo_mask(220)
    lx = right - m.width
    paste_logo(img, m, lx, (H - m.height) // 2)
    t1, f1 = "Minecraft, but...", font(112)
    t2, f2 = "Built by streamers for streamers.", font(48, False)
    w = max(text_width(t1, f1, -4), text_width(t2, f2))
    x = lx - 120 - w
    text(d, (x, 118), t1, f1, TITLE, tracking=-4)
    text(d, (x, 262), t2, f2, SUB)
    d.rounded_rectangle([x, 342, x + 240, 350], radius=4, fill=PURPLE)
    img.resize((W // 2, H // 2), Image.LANCZOS).save(path, optimize=True)

os.makedirs(OUT, exist_ok=True)
banner(OUT + "readme-banner.png")
avatar(OUT + "org-avatar.png")
challenge_icon(OUT + "challenge-icon.png")
gallery(OUT + "modrinth-gallery.png")
cover(OUT + "curseforge-cover.png")
print("ok")
