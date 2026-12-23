#!/usr/bin/env python3
"""Draw the built-in munyuk pet atlas.

The atlas follows the classic OpenPets geometry: 8 columns of 192x208 cells.
Row 0 holds the six-frame idle breathing loop, the neutral pose in column 6 and
a blink in column 7. Row 1 holds a four-frame walk. Every other cell is empty.

Run from the repo root: python3 tools/make_spritesheet.py
"""
from pathlib import Path
from PIL import Image, ImageDraw

FRAME_W, FRAME_H = 192, 208
COLS, ROWS = 8, 9

FUR = (122, 82, 56, 255)
FUR_DARK = (92, 60, 40, 255)
BELLY = (206, 170, 132, 255)
FACE = (226, 196, 160, 255)
INK = (28, 22, 18, 255)


def draw_monkey(d: ImageDraw.ImageDraw, ox: int, oy: int, bob: int, blink: bool, step: int) -> None:
    """Draw one monkey cell at (ox, oy). bob moves the whole body up, step 0..3 walks."""
    y = oy + bob
    cx = ox + FRAME_W // 2

    # tail, curling up behind the body on the right
    tail_sway = (step % 2) * 6
    d.line(
        [(cx + 34, y + 150), (cx + 58, y + 140 + tail_sway), (cx + 70, y + 108 + tail_sway), (cx + 62, y + 82 + tail_sway)],
        fill=FUR_DARK, width=11, joint="curve",
    )
    d.ellipse([cx + 56, y + 70 + tail_sway, cx + 74, y + 90 + tail_sway], fill=FUR_DARK)

    # legs
    leg_dy = (-6, 0, 6, 0)[step % 4]
    d.rounded_rectangle([cx - 30, y + 156, cx - 6, y + 178 + leg_dy], radius=11, fill=FUR_DARK)
    d.rounded_rectangle([cx + 6, y + 156, cx + 30, y + 178 - leg_dy], radius=11, fill=FUR_DARK)

    # body
    d.ellipse([cx - 42, y + 96, cx + 42, y + 168], fill=FUR)
    d.ellipse([cx - 24, y + 112, cx + 24, y + 162], fill=BELLY)

    # arms
    d.rounded_rectangle([cx - 48, y + 108, cx - 30, y + 146], radius=9, fill=FUR)
    d.rounded_rectangle([cx + 30, y + 108, cx + 48, y + 146], radius=9, fill=FUR)

    # ears
    d.ellipse([cx - 56, y + 36, cx - 24, y + 68], fill=FUR)
    d.ellipse([cx + 24, y + 36, cx + 56, y + 68], fill=FUR)
    d.ellipse([cx - 50, y + 42, cx - 30, y + 62], fill=BELLY)
    d.ellipse([cx + 30, y + 42, cx + 50, y + 62], fill=BELLY)

    # head
    d.ellipse([cx - 42, y + 24, cx + 42, y + 104], fill=FUR)
    d.ellipse([cx - 30, y + 46, cx + 30, y + 100], fill=FACE)

    # eyes
    if blink:
        d.line([(cx - 20, y + 66), (cx - 6, y + 66)], fill=INK, width=5)
        d.line([(cx + 6, y + 66), (cx + 20, y + 66)], fill=INK, width=5)
    else:
        d.ellipse([cx - 22, y + 58, cx - 8, y + 74], fill=INK)
        d.ellipse([cx + 8, y + 58, cx + 22, y + 74], fill=INK)
        d.ellipse([cx - 18, y + 61, cx - 12, y + 67], fill=(255, 255, 255, 255))
        d.ellipse([cx + 12, y + 61, cx + 18, y + 67], fill=(255, 255, 255, 255))

    # muzzle
    d.ellipse([cx - 16, y + 76, cx + 16, y + 96], fill=(240, 216, 184, 255))
    d.ellipse([cx - 5, y + 79, cx + 5, y + 87], fill=INK)
    d.arc([cx - 12, y + 84, cx + 12, y + 96], start=20, end=160, fill=INK, width=3)


def main() -> None:
    atlas = Image.new("RGBA", (FRAME_W * COLS, FRAME_H * ROWS), (0, 0, 0, 0))
    d = ImageDraw.Draw(atlas)

    idle_bob = (0, -3, -5, -3, 0, 2)
    for i, bob in enumerate(idle_bob):
        draw_monkey(d, i * FRAME_W, 0, bob, blink=False, step=0)
    draw_monkey(d, 6 * FRAME_W, 0, 0, blink=False, step=0)   # neutral pose
    draw_monkey(d, 7 * FRAME_W, 0, 0, blink=True, step=0)    # blink

    for i in range(4):
        draw_monkey(d, i * FRAME_W, FRAME_H, 0, blink=False, step=i)

    out = Path(__file__).resolve().parent.parent / "app/src/main/assets/pets/munyuk/spritesheet.png"
    out.parent.mkdir(parents=True, exist_ok=True)
    atlas.save(out)
    site = out.parent.parent.parent.parent.parent.parent / "site/pets/munyuk/spritesheet.png"
    if site.parent.exists():
        atlas.save(site)
    print(f"wrote {out} ({atlas.width}x{atlas.height})")


if __name__ == "__main__":
    main()
