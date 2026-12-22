"""Draws RapidRead's icon and Play feature graphic from one design: "Read" with its focus letter in red
between the reader's guide marks (RR-T47). Run it from anywhere; it needs Pillow, fontTools and Segoe UI.

  app/src/main/res/drawable/ic_launcher_foreground.xml   adaptive icon foreground (vector)
  app/src/main/res/drawable/ic_launcher_monochrome.xml   Android 13+ themed icon
  app/src/main/res/mipmap-*/ic_launcher[_round].png      icons for Android 7
  assets/store/icon.png                                  Play icon, 512 x 512
  assets/store/feature-graphic.png                       Play feature graphic, 1024 x 500, no alpha
"""
from pathlib import Path

from fontTools.pens.boundsPen import BoundsPen
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.ttLib import TTFont
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "app/src/main/res"
STORE = ROOT / "assets/store"
BOLD, REGULAR = "C:/Windows/Fonts/segoeuib.ttf", "C:/Windows/Fonts/segoeui.ttf"
INK, WHITE, RED, GREY = "#121212", "#FFFFFF", "#E53935", "#9E9E9E"
WORD, FOCUS = "Read", 1


def vector(monochrome: bool) -> str:
    """The word as outlines in the 108dp adaptive canvas, inside the 66dp circle every launcher shows."""
    font = TTFont(BOLD)
    glyphs, cmap = font.getGlyphSet(), font.getBestCmap()
    names = [cmap[ord(c)] for c in WORD]
    starts, x = [], 0
    for name in names:
        starts.append(x)
        x += glyphs[name].width
    pen = BoundsPen(glyphs)
    for name, start in zip(names, starts):
        glyphs[name].draw(TransformPen(pen, (1, 0, 0, 1, start, 0)))
    x0, y0, x1, y1 = pen.bounds
    scale = 58 / (x1 - x0)
    dx, dy = 54 - scale * (x0 + x1) / 2, 54 + scale * (y0 + y1) / 2

    paths = []
    for i, (name, start) in enumerate(zip(names, starts)):
        out = SVGPathPen(glyphs, ntos=lambda v: f"{v:.2f}".rstrip("0").rstrip("."))
        glyphs[name].draw(TransformPen(out, (scale, 0, 0, -scale, dx + scale * start, dy)))
        paths.append((out.getCommands(), RED if i == FOCUS and not monochrome else WHITE))
    centre = dx + scale * (starts[FOCUS] + glyphs[names[FOCUS]].width / 2)
    for top in (dy - scale * y1 - 9, dy + 4):
        paths.append((f"M{centre - 1:.2f},{top:.2f}h2v5h-2z", WHITE if monochrome else GREY))
    body = "\n".join(f'    <path android:fillColor="{c}" android:pathData="{d}" />' for d, c in paths)
    return (
        "<!-- Drawn by scripts/release/make-store-art.py; edit that, not this. -->\n"
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        '    android:width="108dp" android:height="108dp"\n'
        '    android:viewportWidth="108" android:viewportHeight="108">\n' + body + "\n</vector>\n"
    )


def draw_word(d: ImageDraw.ImageDraw, word: str, focus: int, left: float, cy: float, size: float) -> None:
    """[word] starting at [left] with its letters centred on [cy], and guide marks at the focus letter."""
    font = ImageFont.truetype(BOLD, round(size))
    _, top, _, bottom = d.textbbox((0, 0), word, font=font, anchor="ls")
    base = cy - (top + bottom) / 2
    x = left
    for i, ch in enumerate(word):
        d.text((x, base), ch, font=font, fill=RED if i == focus else WHITE, anchor="ls")
        width = d.textlength(ch, font=font)
        if i == focus:
            mid, w, gap, tall = x + width / 2, size * 0.035, size * 0.17, size * 0.22
            for y in (base + top - gap - tall, base + bottom + gap):
                d.rectangle((mid - w, y, mid + w, y + tall), fill=GREY)
        x += width


def icon(px: int, round_: bool = False) -> Image.Image:
    big = 2048  # drawn large and scaled down, so small sizes stay smooth
    img = Image.new("RGBA", (big, big), INK)
    d = ImageDraw.Draw(img)
    size = big * (0.27 if round_ else 0.32)
    width = sum(d.textlength(c, font=ImageFont.truetype(BOLD, round(size))) for c in WORD)
    draw_word(d, WORD, FOCUS, (big - width) / 2, big / 2, size)
    if round_:
        mask = Image.new("L", (big, big), 0)
        ImageDraw.Draw(mask).ellipse((0, 0, big - 1, big - 1), fill=255)
        img.putalpha(mask)
    img = img.resize((px, px), Image.LANCZOS)
    return img if round_ else img.convert("RGB")


def feature_graphic() -> Image.Image:
    k = 2
    img = Image.new("RGB", (1024 * k, 500 * k), INK)
    d = ImageDraw.Draw(img)
    d.text((72 * k, 238 * k), "RapidRead", font=ImageFont.truetype(BOLD, 88 * k), fill=WHITE, anchor="ls")
    d.text((75 * k, 296 * k), "Read faster, one word at a time.", font=ImageFont.truetype(REGULAR, 32 * k), fill="#C8C8C8", anchor="ls")
    d.rectangle((75 * k, 330 * k, 195 * k, 337 * k), fill=RED)
    draw_word(d, "faster", 2, 680 * k, 250 * k, 96 * k)
    return img.resize((1024, 500), Image.LANCZOS)


for name, mono in (("foreground", False), ("monochrome", True)):
    (RES / f"drawable/ic_launcher_{name}.xml").write_text(vector(mono), encoding="utf-8", newline="\n")
for folder, px in (("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)):
    icon(px).save(RES / f"mipmap-{folder}/ic_launcher.png")
    icon(px, round_=True).save(RES / f"mipmap-{folder}/ic_launcher_round.png")
icon(512).save(STORE / "icon.png")
feature_graphic().save(STORE / "feature-graphic.png")
print("Wrote the launcher icon, assets/store/icon.png and assets/store/feature-graphic.png")
