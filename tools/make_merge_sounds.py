"""Makes the merge sounds: one voice per sprite, plus the stings for several merges in one swipe.
All original synthesis. Notes climb a C-major pentatonic scale, so any sprites merging together sound in tune.
Run: python3 make_merge_sounds.py <output folder>"""
import sys, wave
import numpy as np
SR = 44100
rng = np.random.default_rng(2048)
NOTE = {n: 440 * 2 ** ((m - 69) / 12) for n, m in dict(C3=48, G3=55, C4=60, D4=62, E4=64, G4=67, A4=69, C5=72, D5=74, E5=76, G5=79, A5=81, C6=84, D6=86, E6=88, G6=91, A6=93, C7=96).items()}
def T(d): return np.arange(int(SR * d)) / SR
def env(t, a, k): return np.minimum(t / a, 1) * np.exp(-t * k)
def osc(f, t): return np.sin(2 * np.pi * (np.cumsum(f) / SR if np.ndim(f) else f * t))
def noise(t, lo, hi):
    s = np.fft.rfft(rng.standard_normal(len(t))); f = np.fft.rfftfreq(len(t), 1 / SR)
    s[(f < lo) | (f > hi)] = 0
    x = np.fft.irfft(s, len(t)); return x / np.abs(x).max()
def mix(d, *parts):
    out = np.zeros(int(SR * d))
    for at, x in parts:
        i = int(at * SR); n = min(len(x), len(out) - i); out[i:i + n] += x[:n]
    return out
def tone(f, d, k, harm=((1, 1),), a=.004):
    t = T(d); return sum(g * osc(f * h, t) * np.exp(-t * k * (h - 1) * .35) for h, g in harm) * env(t, a, k)
def bubble(f, d=.16, up=1.0): t = T(d); return osc(f * (1 + up * (t / d) ** 1.5), t) * env(t, .006, 18)
def drip():      n = NOTE['C5']; return mix(.36, (0, bubble(n * .75, .15, .9)), (.085, .8 * bubble(n * 1.2, .16, .8)))
def sprig():     n = NOTE['D4']; m = ((1, 1), (3.93, .35), (9.2, .1)); t = T(.12); return mix(.4, (0, tone(n, .38, 13, m, .002)), (.07, .7 * tone(n * 1.5, .3, 15, m, .002)), (0, .14 * noise(t, 2500, 7000) * env(t, .02, 30)))
def sunny():     s = ((1, 1), (2, .45), (3, .25), (4, .1)); return mix(.55, *[(i * .035, .6 * tone(NOTE[x], .5, 8, s, .003)) for i, x in enumerate(('E4', 'G4', 'C5', 'E5'))])
def frosty():    g = ((1, 1), (2.76, .5), (5.4, .22)); return mix(.6, (0, .8 * tone(NOTE['G5'], .55, 9, g, .001)), (.06, .5 * tone(NOTE['D6'], .45, 11, g, .001)), (.115, .35 * tone(NOTE['G6'], .4, 12, g, .001)))
def orbi():
    t = T(.6); f = NOTE['A4'] * (1 + .5 * np.exp(-t * 14)) * (1 + .025 * np.sin(2 * np.pi * 9 * t))
    return (osc(f, t) + .4 * osc(f * 1.503, t) + .5 * osc(f / 2, t)) * env(t, .02, 6.5)
def blaze():
    t = T(.55); w = noise(t, 250, 2400) * np.minimum(t / .07, 1) * np.exp(-t * 9)
    c = np.zeros(len(t)); idx = rng.integers(int(.08 * SR), int(.42 * SR), 26); c[idx] = rng.uniform(-1, 1, 26)
    c = np.convolve(c, np.exp(-np.arange(200) / 25) * np.sin(np.arange(200) * .9), 'same')
    f = NOTE['C4'] * (1 + t * .9); return .55 * w + .5 * c + .75 * (osc(f, t) + .4 * osc(2 * f, t) + .2 * osc(3 * f, t)) * env(t, .02, 8)
def bloom():     h = ((1, 1), (2, .3), (3, .12)); return mix(.75, *[(i * .055, .65 * tone(NOTE[x], .6, 6.5, h, .003)) for i, x in enumerate(('D5', 'G5', 'A5', 'D6'))])
def splash():
    t = T(.75); w = noise(t, 400, 5200) * np.sin(np.pi * np.minimum(t / .5, 1)) ** 2 * np.exp(-t * 2.2)
    return mix(.8, (0, .5 * w), (0, .6 * tone(NOTE['E4'], .7, 6, ((1, 1), (2, .3)), .03)), (.2, .5 * bubble(NOTE['E5'], .15, .7)), (.29, .4 * bubble(NOTE['G5'], .14, .7)), (.36, .3 * bubble(NOTE['C6'], .13, .7)))
def starla():    b = ((1, 1), (2, .25), (4.1, .12)); return mix(.85, *[(i * .045, (.75 - .07 * i) * tone(NOTE[x], .55, 8, b, .001)) for i, x in enumerate(('G5', 'C6', 'E6', 'G6', 'C7', 'E6'))])
def prism():
    t = T(1.0); sh = 1 + .25 * np.sin(2 * np.pi * 11 * t)
    return sum(g * osc(NOTE[n] * d, t) for n, g in (('A4', .6), ('E5', .5), ('A5', .45), ('C6', .3), ('E6', .22)) for d in (1, 1.004)) * env(t, .025, 4.2) * sh * .6
def king():
    b = tuple((k, 1 / k ** 1.1) for k in range(1, 8))
    def br(n, d, k): return tone(NOTE[n], d, k, b, .025)
    t = T(.3); boom = osc(60 + 70 * np.exp(-t * 25), t) * env(t, .003, 11)
    return mix(1.3, (0, .9 * boom), *[(0, .3 * br(n, .2, 7)) for n in ('G3', 'C4', 'E4')], *[(.16, .32 * br(n, 1.1, 3.2)) for n in ('C4', 'E4', 'G4', 'C5')], (.2, .25 * tone(NOTE['C6'], .9, 5)), (.27, .2 * tone(NOTE['G6'], .8, 6)))
def multi(level):
    run = ('C5', 'E5', 'G5', 'C6', 'E6', 'G6', 'C7')[:3 + level]          # 2 → 4 notes, 3 → 5, 4 → 7
    if level == 4: run = ('C5', 'E5', 'G5', 'C6', 'E6', 'G6', 'C7')
    t = T(.26); thump = osc(70 + (60 + 20 * level) * np.exp(-t * 28), t) * env(t, .002, 13)
    n = T(.4); air = noise(n, 3000, 9000) * np.minimum(n / .18, 1) * np.exp(-n * 7)
    d = .6 + .15 * level
    return mix(d, (0, (.6 + .12 * level) * thump), (0, .05 * level * air), *[(.03 + i * .05, .4 * tone(NOTE[x], .5, 8, ((1, 1), (2, .3), (3, .12)), .002)) for i, x in enumerate(run)])
def save(folder, name, x, peak=.8, loud=.16):
    f = int(.02 * SR); x = x.copy(); x[-f:] *= np.linspace(1, 0, f)
    n = min(len(x), int(.25 * SR)); x *= loud / np.sqrt((x[:n] ** 2).mean())      # even loudness…
    m = np.abs(x).max(); x = np.tanh(x / peak) * peak if m > peak else x           # …with soft peaks
    with wave.open(f'{folder}/{name}.wav', 'wb') as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes((x * 32767).astype('<i2').tobytes())
    X = np.abs(np.fft.rfft(x)); fr = np.fft.rfftfreq(len(x), 1 / SR)
    print(f'{name:28s} {len(x)/SR:.2f}s peak {np.abs(x).max():.2f} rms {np.sqrt((x**2).mean()):.3f} centroid {int((X*fr).sum()/X.sum())} Hz')
out = sys.argv[1]
for i, v in enumerate((drip, sprig, sunny, frosty, orbi, blaze, bloom, splash, starla, prism, king)): save(out, f'sfx_sprite_merge_{2 ** (i + 1)}', v())
for k in (2, 3, 4): save(out, f'sfx_sprite_multi_{k}', multi(k), loud=.15)
