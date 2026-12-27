"""Writes the iPhone icon and launch SVG sources. render.js turns them into PNGs."""
from pathlib import Path
import re
OUT = Path(__file__).parent / 'svg'
OUT.mkdir(exist_ok=True)
BODY = "M60 32 C48 22 30 24 22 34 C10 38 4 52 8 66 C10 80 20 92 34 96 C44 100 52 97 60 100 C68 97 76 100 86 96 C100 92 110 80 112 66 C116 52 110 38 98 34 C90 24 72 22 60 32 Z"
RIBS = "M60 34 C46 42 38 70 42 96 M60 34 C74 42 82 70 78 96 M58 34 C32 40 18 60 22 86 M62 34 C88 40 102 60 98 86"
# The calyx star from splash_icon_animated.xml, already squashed to 0.62 of its height.
STAR = "M60 16.98 L63.2 27.27 L80 25.97 L65.2 31.05 L72.4 40.54 L60 33.41 L47.6 40.54 L54.8 31.05 L40 25.97 L56.8 27.27 Z"
STEM = "M60 26 C60 19 62 15 67 12"
ICON = 'translate(512 512) scale(6.7) translate(-60 -56.6)'


def body(fill, outline, rib):
    return (f'<path d="{BODY}" fill="{fill}" stroke="{outline}" stroke-width="3" stroke-linejoin="round"/>\n'
            f'<path d="{RIBS}" fill="none" stroke="{rib}" stroke-width="2.4" stroke-linecap="round"/>\n')


def calyx(fill, stem, line):
    """As on Android: a dark line drawn half inside the star."""
    return (f'<path d="{STAR}" fill="{fill}" stroke="{line}" stroke-width="2.4" stroke-linejoin="round"/>\n'
            f'<path d="{STEM}" fill="none" stroke="{stem}" stroke-width="4" stroke-linecap="round"/>\n')


def full_calyx(fill, stem, line):
    """For dark grounds: the color fills the star out to where Android's line ends, with the dark line outside it."""
    return (f'<path d="{STAR}" fill="{line}" stroke="{line}" stroke-width="5.6" stroke-linejoin="round"/>\n'
            f'<path d="{STAR}" fill="{fill}" stroke="{fill}" stroke-width="2" stroke-linejoin="round"/>\n'
            f'<path d="{STEM}" fill="none" stroke="{stem}" stroke-width="4" stroke-linecap="round"/>\n')


def svg(name, size, inner):
    (OUT / name).write_text(f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {size} {size}" width="{size}" height="{size}">\n{inner}</svg>\n')


def icon(name, ground, inner):
    rect = f'<rect width="1024" height="1024" fill="{ground}"/>\n' if ground else ''
    svg(name, 1024, f'{rect}<g transform="{ICON}">\n{inner}</g>\n')


icon('icon-light.svg', '#EAF3D9', body('#D63A22', '#2A1A22', '#9E2614') + calyx('#5E8F2A', '#3E6B1A', '#2A1A22'))
# The Ink outline would vanish, so the body's own red runs out to the outline's edge.
icon('icon-dark.svg', None, body('#D63A22', '#D63A22', '#9E2614') + full_calyx('#7DB23F', '#7DB23F', '#2A1A22'))
icon('icon-tinted.svg', '#000000', body('#B4B4B4', '#B4B4B4', '#626262') + full_calyx('#FFFFFF', '#FFFFFF', '#161616'))


def moved(d, dx=20, dy=25):
    """The mark's units are Android's dp. Its corner sits at (20, 25) in the 160 dp circle."""
    n = iter(range(10**6))
    return re.sub(r'-?\d+(\.\d+)?', lambda m: f'{float(m[0]) + (dx if next(n) % 2 == 0 else dy):g}', d)


BODY, RIBS, STAR, STEM = map(moved, (BODY, RIBS, STAR, STEM))
svg('LaunchMark.svg', 160, '<circle cx="80" cy="80" r="80" fill="#EAF3D9"/>\n' + body('#D63A22', '#2A1A22', '#9E2614'))
svg('LaunchCalyx.svg', 160, calyx('#5E8F2A', '#3E6B1A', '#2A1A22'))
