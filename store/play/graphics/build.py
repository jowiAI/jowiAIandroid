"""The two Play listing pictures that are drawn, not photographed.

    python store/play/graphics/build.py   ->  icon-512.png, feature-1024x500.png   (needs Pillow)

Both are the INSTALLED app's own face: the ground is `ic_launcher_background` (WorkisTheme
canvas, dark), the slash is kiremit-500, as in `res/values/colors.xml`.

- icon-512: the launcher icon as a phone shows it. The slash is `ic_launcher_foreground.xml`
  (M58,34 L66,34 L50,74 L42,74 in a 108 viewport) seen through the 72-unit window an adaptive
  icon keeps; Play rounds the corners itself, so the square is full.
- feature-1024x500: the `/workis` wordmark, IBM Plex Mono Medium with the slash in Bold.

A colour changes in WorkisTheme first (Django `docs/WORKIS_BRAND_TOKENS.md`), then here.
"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

HERE = Path(__file__).resolve().parent
FONTS = HERE.parents[2] / 'app/src/main/res/font'

GROUND = (0x16, 0x17, 0x1B)   # ic_launcher_background = WorkisTheme.canvas, dark
SLASH = (0xD9, 0x5F, 0x2E)    # workis_kiremit_500, the app icon's slash
INK = (0xEC, 0xEC, 0xEE)      # WorkisTheme.ink, dark
SS = 4                        # drawn four times larger, then reduced: smooth edges


def icon():
    size, k = 512, 512 / 72                       # the 72 units of the 108 an adaptive icon shows
    pts = [((x - 18) * k, (y - 18) * k) for x, y in ((58, 34), (66, 34), (50, 74), (42, 74))]
    big = Image.new('RGB', (size * SS, size * SS), GROUND)
    ImageDraw.Draw(big).polygon([(x * SS, y * SS) for x, y in pts], fill=SLASH)
    big.resize((size, size), Image.LANCZOS).save(HERE / 'icon-512.png')


def feature():
    w, h, px = 1024, 500, 144
    medium = ImageFont.truetype(str(FONTS / 'ibm_plex_mono_medium.ttf'), px)
    bold = ImageFont.truetype(str(FONTS / 'ibm_plex_mono_bold.ttf'), px)
    im = Image.new('RGB', (w, h), GROUND)
    d = ImageDraw.Draw(im)
    left, top, right, bottom = d.textbbox((0, 0), '/workis', font=medium)
    x, y = (w - (right - left)) / 2 - left, (h - (bottom - top)) / 2 - top
    d.text((x, y), '/', font=bold, fill=SLASH)
    d.text((x + medium.getlength('/'), y), 'workis', font=medium, fill=INK)
    im.save(HERE / 'feature-1024x500.png')


if __name__ == '__main__':
    icon()
    feature()
    print('icon-512.png, feature-1024x500.png ->', HERE)
