"""Regenerates the icon and sound effects. Needs: pip install numpy pillow"""
import os, wave
import numpy as np
from PIL import Image, ImageDraw
RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'app', 'src', 'main', 'res')

i = Image.new('RGB', (96, 96), (110, 200, 240)); d = ImageDraw.Draw(i)
d.rectangle((0, 76, 96, 96), fill=(200, 70, 30)); d.ellipse((28, 14, 68, 54), fill=(140, 85, 50))
d.pieslice((26, 8, 70, 48), 180, 360, fill=(220, 40, 40)); d.rectangle((34, 52, 62, 76), fill=(255, 190, 30))
d.ellipse((38, 32, 43, 37), fill=0); d.ellipse((53, 32, 58, 37), fill=0)
i.save(os.path.join(RES, 'drawable', 'icon.png'))

rng = np.random.default_rng(7)
def t(sec): return np.linspace(0, sec, int(22050 * sec), False)
def wav(name, sig):
    with wave.open(os.path.join(RES, 'raw', name + '.wav'), 'wb') as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(22050)
        w.writeframes((np.clip(sig, -1, 1) * 14000).astype('<i2').tobytes())
a = t(.09); wav('shot', np.sign(np.sin(2*np.pi*(900*a - 3500*a*a))) * (1 - a/.09) * .25)
a = t(.35); wav('boom', np.convolve(rng.uniform(-1, 1, len(a)), np.ones(12)/12, 'same') * 2.5 * np.exp(-a*9))
a = t(.6);  wav('skill', np.sin(2*np.pi*(150*a + 900*a*a)) * (1 - a/.6))
a = t(.3);  wav('pick', np.sin(2*np.pi*np.where(a < .15, 660, 990)*a) * .7)
