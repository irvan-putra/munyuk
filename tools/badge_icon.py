#!/usr/bin/env python3
"""Launcher icon generator: one picture plus the shared version badge.

Deterministic. Same version in, same PNGs out. Inputs are pinned: Pillow
PILLOW_PIN and DejaVu Sans Bold with sha256 FONT_SHA256. The script fails
instead of falling back to another font or Pillow version, because a
different rasterizer or font changes the pixels.
    pip install pillow==12.3.0   (the font is vendored in tools/fonts/)

Badge: numbers only, a translucent strip laid over the bottom of the artwork,
not a slice cut out of it. The picture is full bleed: the face fills the whole
square, so a round launcher mask crops it the way it crops any other app icon
and the face is not pushed into a smaller box. The version text is still checked
to lie inside the circle that touches the icon edges (shrunk by a margin), so a
round mask cannot clip the numbers.

One icon variant only, the com.vanipy family standard since 2026-11-23:
a single res/drawable/ic_launcher.png at xxxhdpi-class 192px - the
rounded-square icon with the strip. Launchers downscale it per density
themselves. No mipmap ladder, no adaptive-icon XML and no themed
(monochrome) layer: an adaptive/monochrome layer lets launchers with
themed icons enabled replace the art with a flat palette glyph, hiding
the picture. Family icons must always show the full-colour art.

`--check` regenerates everything into a temp dir and fails if any
committed resource differs, so CI can prove the PNGs came from this
script.
"""
import hashlib, math, os, re, shutil, sys, tempfile
import PIL
from PIL import Image, ImageChops, ImageDraw, ImageFont

PILLOW_PIN = "12.3.0"
ROOT = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)), ".."))
FONT_VENDORED = os.path.join(ROOT, "tools", "fonts", "DejaVuSans-Bold.ttf")
FONT_SYSTEM = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
FONT_SHA256 = "d1c3ff99f1e1ce1827a33efd4dad81f40babda06bff9e43bd7591c86662a287b"
ICON_PX = 192  # xxxhdpi-class: the single shipped variant
S = 768
STRIP_TOP = 0.78      # the strip is laid over 78%..100% of the icon height
STRIP_ALPHA = 190     # the strip is translucent, so the face shows through it
TEXT_SIZE = 0.115     # numeral size, fraction of icon size
SAFE_R = 0.485        # the version text must stay inside this radius (fraction)

if PIL.__version__ != PILLOW_PIN:
    sys.exit("Pillow %s required, found %s" % (PILLOW_PIN, PIL.__version__))


def font_path():
    # Prefer the vendored, hash-checked font (identical on every machine);
    # fall back to the system install for local runs.
    for path in (FONT_VENDORED, FONT_SYSTEM):
        if os.path.exists(path):
            return path
    sys.exit("missing font: neither " + FONT_VENDORED + " nor " + FONT_SYSTEM)


def font(px):
    path = font_path()
    if hashlib.sha256(open(path, "rb").read()).hexdigest() != FONT_SHA256:
        sys.exit("unexpected font file " + path)
    return ImageFont.truetype(path, px)


def circle_mask(size, r=SAFE_R):
    m = Image.new("L", (size, size), 0)
    ImageDraw.Draw(m).ellipse([size * (.5 - r), size * (.5 - r), size * (.5 + r), size * (.5 + r)], fill=255)
    return m


def assert_inside_circle(layer, what, size=S, r=SAFE_R):
    alpha = layer.getchannel("A").point(lambda v: 255 if v > 8 else 0)
    outside = ImageChops.multiply(alpha, ImageChops.invert(circle_mask(size, r)))
    box = outside.getbbox()
    if box:
        sys.exit("%s leaves the round-mask safe circle at %s" % (what, box))


def new_layer(size=S):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    return img, ImageDraw.Draw(img)


def sparkle(d, cx, cy, r, fill, size=S):
    pts = []
    for i in range(96):
        t = i * 2 * math.pi / 96
        pts.append((cx * size + r * size * math.cos(t) ** 3, cy * size + r * size * math.sin(t) ** 3))
    d.polygon(pts, fill=fill)


def rrect(d, box, radius, fill, size=S):
    d.rounded_rectangle([c * size for c in box], radius=radius * size, fill=fill)


def compose(bg, art, version, strip, text, rounded=None, size=S, circle_check=True, text_check=True):
    """Background, then the picture layer, then the badge strip laid over it."""
    if circle_check:
        assert_inside_circle(art, "picture", size)
    base = Image.new("RGBA", (size, size), bg) if bg else Image.new("RGBA", (size, size), (0, 0, 0, 0))
    base.alpha_composite(art)
    d = ImageDraw.Draw(base)
    y0 = int(size * STRIP_TOP)
    d.rectangle([0, y0, size, size], fill=strip)
    tl, td = new_layer(size)
    f = font(int(size * TEXT_SIZE))
    td.text((size / 2, (y0 + size) / 2), version, font=f, fill=text, anchor="mm")
    if text_check or circle_check:
        assert_inside_circle(tl, "version text", size)
    base.alpha_composite(tl)
    if rounded:
        m = Image.new("L", (size, size), 0)
        ImageDraw.Draw(m).rounded_rectangle([0, 0, size - 1, size - 1], radius=rounded * size, fill=255)
        base.putalpha(ImageChops.multiply(base.getchannel("A"), m))
    return base


def parse_version(argv, fallback=None):
    v = argv[1] if len(argv) > 1 else fallback
    if not v or not re.fullmatch(r"\d+\.\d+\.\d+", v):
        sys.exit("version must be X.Y.Z")
    return v


MUNYUK_BG = (32, 22, 16, 255)        # warm dark, the family background
MUNYUK_FUR = (122, 82, 56, 255)
MUNYUK_FACE = (226, 196, 160, 255)
MUNYUK_LIGHT = (240, 232, 216, 255)
MUNYUK_STRIP = (58, 40, 28, 255)


def munyuk_face_fullbleed():
    """The same monkey head, scaled so the face fills the square edge to edge."""
    art, d = new_layer()
    d.rectangle([0, 0, S, S], fill=MUNYUK_FUR)
    cx, cy = S / 2, S * .46
    head_r = S * .44
    ear_r = S * .15
    for sign in (-1, 1):
        ex = cx + sign * head_r * 0.94
        d.ellipse([ex - ear_r, cy - ear_r, ex + ear_r, cy + ear_r], fill=MUNYUK_FUR)
        d.ellipse([ex - ear_r * .55, cy - ear_r * .55, ex + ear_r * .55, cy + ear_r * .55], fill=MUNYUK_FACE)
    d.ellipse([cx - head_r, cy - head_r, cx + head_r, cy + head_r], fill=MUNYUK_FUR)
    face_r = head_r * .74
    d.ellipse([cx - face_r, cy - face_r * .92, cx + face_r, cy + face_r * 1.02], fill=MUNYUK_FACE)
    eye_r = S * .045
    for sign in (-1, 1):
        ex = cx + sign * head_r * .42
        d.ellipse([ex - eye_r, cy - eye_r, ex + eye_r, cy + eye_r], fill=(28, 22, 18, 255))
    d.ellipse([cx - head_r * .30, cy + head_r * .22, cx + head_r * .30, cy + head_r * .62], fill=(240, 216, 184, 255))
    d.ellipse([cx - S * .022, cy + head_r * .34, cx + S * .022, cy + head_r * .44], fill=(28, 22, 18, 255))
    d.arc([cx - head_r * .26, cy + head_r * .38, cx + head_r * .26, cy + head_r * .62], start=20, end=160, fill=(28, 22, 18, 255), width=int(S * .022))
    return art


def concept_tail():
    """A tail curl: one thick spiral stroke, the monkey's tail on its own."""
    art, d = new_layer()
    cx, cy = S * .5, S * .36
    width = int(S * .085)
    d.arc([cx - S * .26, cy - S * .26, cx + S * .26, cy + S * .26], start=210, end=500, fill=MUNYUK_FUR, width=width)
    d.arc([cx - S * .14, cy - S * .14, cx + S * .14, cy + S * .14], start=30, end=330, fill=MUNYUK_FUR, width=width)
    return art


def concept_bubble():
    """A speech bubble with a line in it: what the pet posts."""
    art, d = new_layer()
    box = (S * .22, S * .18, S * .78, S * .56)
    d.rounded_rectangle(box, radius=S * .09, fill=MUNYUK_FACE)
    d.polygon([(S * .34, S * .55), (S * .50, S * .55), (S * .36, S * .68)], fill=MUNYUK_FACE)
    for i, y in enumerate((S * .30, S * .40)):
        d.rounded_rectangle((S * .32, y, S * .68 - i * S * .12, y + S * .045), radius=S * .02, fill=MUNYUK_FUR)
    return art


def concept_paw():
    """A paw print: four toes and a pad."""
    art, d = new_layer()
    d.ellipse((S * .34, S * .36, S * .66, S * .62), fill=MUNYUK_FACE)
    toe_r = S * .055
    for fx, fy in ((.40, .29), (.50, .25), (.60, .29)):
        d.ellipse([S * fx - toe_r, S * fy - toe_r, S * fx + toe_r, S * fy + toe_r], fill=MUNYUK_FACE)
    return art


CONCEPTS = {
    "tail": concept_tail,
    "bubble": concept_bubble,
    "paw": concept_paw,
}


def munyuk(version):
    strip = (MUNYUK_STRIP[0], MUNYUK_STRIP[1], MUNYUK_STRIP[2], STRIP_ALPHA)
    return compose(None, munyuk_face_fullbleed(), version, strip, MUNYUK_LIGHT,
                   rounded=None, circle_check=False, text_check=True)


def write_all(version, res_dir):
    drawables = os.path.join(res_dir, "drawable")
    os.makedirs(drawables, exist_ok=True)
    munyuk(version).resize((ICON_PX, ICON_PX), Image.LANCZOS).save(
        os.path.join(drawables, "ic_launcher.png"), optimize=True)


def written_paths(res_dir):
    return [os.path.join(res_dir, "drawable", "ic_launcher.png")]


def pixels(path):
    with Image.open(path) as img:
        return img.size, img.convert("RGBA").tobytes()


def check(version, res_dir):
    """Fail unless every committed resource matches this script's output."""
    tmp = tempfile.mkdtemp(prefix="munyuk-icons-")
    try:
        write_all(version, tmp)
        bad = []
        for generated in written_paths(tmp):
            committed = os.path.join(res_dir, os.path.relpath(generated, tmp))
            # Compare pixels, not PNG bytes: the encoder's zlib build differs
            # between machines, the drawn picture does not.
            if not os.path.exists(committed) or pixels(committed) != pixels(generated):
                bad.append(os.path.relpath(committed, res_dir))
        if bad:
            sys.exit("committed launcher resources differ from the generator: " + ", ".join(bad))
        print("launcher resources match the generator for", version)
    finally:
        shutil.rmtree(tmp, ignore_errors=True)


def default_version():
    with open(os.path.join(ROOT, "tools", "icon-version.txt")) as fh:
        return fh.read().strip()


def write_concepts(version, out_dir):
    """Draw each launcher concept, for review only: nothing is written to res."""
    os.makedirs(out_dir, exist_ok=True)
    written = []
    for name, art in CONCEPTS.items():
        icon = compose(MUNYUK_BG, art(), version, MUNYUK_STRIP, MUNYUK_LIGHT, rounded=.2)
        path = os.path.join(out_dir, "concept-%s.png" % name)
        icon.resize((ICON_PX, ICON_PX), Image.LANCZOS).save(path, optimize=True)
        big = os.path.join(out_dir, "concept-%s-3x.png" % name)
        icon.resize((ICON_PX * 3, ICON_PX * 3), Image.LANCZOS).save(big, optimize=True)
        written.append(path)
    print("wrote concepts to", out_dir)
    return written


def main():
    if "--concepts" in sys.argv[1:]:
        argv = [a for a in sys.argv[1:] if a != "--concepts"]
        version = parse_version(["badge_icon.py"] + argv, fallback=default_version())
        write_concepts(version, os.path.join(ROOT, "build", "concepts"))
        return
    check_mode = "--check" in sys.argv[1:]
    argv = [a for a in sys.argv[1:] if a != "--check"]
    version = parse_version(["badge_icon.py"] + argv, fallback=default_version())
    res_dir = os.path.join(ROOT, "app", "src", "main", "res")
    if check_mode:
        check(version, res_dir)
    else:
        write_all(version, res_dir)
        print("wrote icons for", version)


if __name__ == "__main__":
    main()
