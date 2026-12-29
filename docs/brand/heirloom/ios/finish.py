"""Drops the alpha channel where Apple wants none, and makes the tinted icon a true grayscale file."""
from pathlib import Path
from PIL import Image
here = Path(__file__).parent
Image.open(here / 'icon-light.png').convert('RGB').save(here / 'icon-light.png')
Image.open(here / 'icon-tinted.png').convert('L').save(here / 'icon-tinted.png')
