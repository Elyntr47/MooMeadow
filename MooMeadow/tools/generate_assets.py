#!/usr/bin/env python3
"""Generate original red-switch thock WAVs, natural-sounding soft moo, and pixel icons. No blue clicks."""
import math, random, struct, wave, os
from PIL import Image, ImageColor

ROOT = os.path.join(os.path.dirname(__file__), '..', 'app', 'src', 'main', 'res')
RAW = os.path.join(ROOT, 'raw')
SR = 44100
os.makedirs(RAW, exist_ok=True)

def write_wav(path, samples, peak_target):
    peak = max(abs(x) for x in samples) or 1.0
    scale = peak_target / peak
    pcm = b''.join(struct.pack('<h', int(max(-1, min(1, x * scale)) * 32767)) for x in samples)
    with wave.open(path, 'wb') as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes(pcm)

# Five warm mechanical RED-switch thocks: muted linear-stem travel + deep PBT housing bottom-out.
for i, tune in enumerate([0.92, 0.96, 1.0, 1.04, 1.08]):
    rng = random.Random(3100 + i)
    dur = int(SR * 0.075)
    out, lp, lp2, ph1, ph2 = [], 0.0, 0.0, 0.0, 0.0
    for n in range(dur):
        t = n / SR
        # Main cushioned linear switch bottom-out body
        f1 = (172 + 90 * math.exp(-t * 85)) * tune
        ph1 += 2 * math.pi * f1 / SR
        body = math.sin(ph1) * math.exp(-t * 62)
        # Warm plastic case resonance (thock hollow-body tone)
        f2 = (465 + 110 * math.exp(-t * 70)) * tune
        ph2 += 2 * math.pi * f2 / SR
        hollow = math.sin(ph2) * math.exp(-t * 85) * 0.55
        # Low-passed stem friction, heavily rolled off (no 2-6 kHz blue click ping)
        noise = rng.uniform(-1, 1)
        lp += 0.16 * (noise - lp)
        lp2 += 0.09 * (lp - lp2)
        contact = lp2 * math.exp(-t * 210) * 2.2
        # Subtle secondary keycap settling around 6 ms
        settle = 0.0
        if t > 0.0055:
            u = t - 0.0055
            settle = math.sin(2 * math.pi * 230 * tune * u) * math.exp(-u * 130) * 0.22
        env = min(1.0, n / 18.0)
        tail = min(1.0, (0.075 - t) / 0.010)
        out.append((body + hollow + contact + settle) * env * tail)
    write_wav(os.path.join(RAW, f'thock_{i+1}.wav'), out, 0.88)

# Clearer, natural bovine "mm-ooo" moo: gliding vocal tract formants, nasal resonance, breath and vibrato.
dur = int(SR * 1.06)
out, phase, lp = [], 0.0, 0.0
rng = random.Random(4242)
for n in range(dur):
    t = n / SR
    p = t / 1.06
    # Vocal effort rises gently then falls into a warm low bellow
    f0 = 116 + 18 * math.sin(math.pi * min(1.0, p * 1.4)) - 24 * p + 1.9 * math.sin(2 * math.pi * 4.6 * t)
    phase += 2 * math.pi * f0 / SR
    # Vowel shifts from closed 'm' (~280 Hz formant) to round 'o' (~620 Hz + 950 Hz)
    f_form1 = 310 + 180 * min(1.0, p * 3.0) - 120 * p
    f_form2 = 640 + 260 * math.sin(math.pi * min(1.0, p * 2.2)) - 160 * p
    s = 0.0
    for k in range(1, 28):
        fk = k * f0
        formants = (1.35 * math.exp(-((fk - f_form1) / 135) ** 2)
                    + 0.95 * math.exp(-((fk - f_form2) / 190) ** 2)
                    + 0.28 * math.exp(-((fk - 1150) / 280) ** 2)
                    + 0.05 / k)
        s += math.sin(k * phase + k * 0.11) * formants / math.sqrt(k)
    # Nasal breath layer for organic texture
    s += rng.uniform(-1, 1) * 0.045
    lp += 0.19 * (s - lp)
    attack = (min(1.0, t / 0.075)) ** 1.2
    release = min(1.0, (1.06 - t) / 0.30) ** 1.5
    out.append(lp * attack * release)
write_wav(os.path.join(RAW, 'moo.wav'), out, 0.64)

# Ensure zero legacy click or tap pop WAVs remain.
for prefix in ('click', 'tap'):
    for i in range(1, 6):
        old = os.path.join(RAW, f'{prefix}_{i}.wav')
        if os.path.exists(old): os.remove(old)

icon = Image.new('RGB', (48, 48), '#5da33e')
px = icon.load()
def rect(x, y, w, h, c):
    rgb = ImageColor.getrgb(c)
    for yy in range(y, y+h):
        for xx in range(x, x+w):
            if 0 <= xx < 48 and 0 <= yy < 48: px[xx, yy] = rgb
rect(0, 40, 48, 8, '#477f2f')
rect(11, 6, 5, 7, '#e8d59b'); rect(32, 6, 5, 7, '#e8d59b')
rect(6, 13, 8, 7, '#202326'); rect(34, 13, 8, 7, '#202326')
rect(7, 14, 5, 4, '#f4a6b0'); rect(36, 14, 5, 4, '#f4a6b0')
rect(12, 10, 24, 29, '#202326'); rect(13, 11, 22, 26, '#f7f5eb')
rect(13, 11, 9, 10, '#202326'); rect(28, 18, 7, 7, '#202326')
rect(17, 22, 3, 4, '#202326'); rect(28, 22, 3, 4, '#202326')
rect(17, 22, 1, 1, '#ffffff'); rect(28, 22, 1, 1, '#ffffff')
rect(15, 30, 18, 10, '#202326'); rect(16, 31, 16, 8, '#f4a6b0')
rect(19, 33, 2, 3, '#9b4f5d'); rect(27, 33, 2, 3, '#9b4f5d')
for folder, size in [('mipmap-mdpi', 48), ('mipmap-hdpi', 72), ('mipmap-xhdpi', 96), ('mipmap-xxhdpi', 144), ('mipmap-xxxhdpi', 192)]:
    d = os.path.join(ROOT, folder)
    os.makedirs(d, exist_ok=True)
    icon.resize((size, size), Image.Resampling.NEAREST).save(os.path.join(d, 'ic_launcher.png'))
print('Generated 5 red-switch thock WAVs, natural moo WAV, and icons; purged all click/pop WAVs.')
