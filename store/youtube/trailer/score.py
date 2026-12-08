#!/usr/bin/env python3
"""Film müziği ve ses efektleri — tamamı kodla üretilir, hazır kayıt yok.
Kullanım: python3 score.py out/score.wav
Zamanlar film.js sahneleriyle eşlidir (logo 8.2, dokunuşlar 18.3/18.8/22.5/25.3/27.6, kapanış 80.2)."""
import sys, wave
import numpy as np

SR, DUR = 48000, 90.0
N = int(SR * DUR)
mix = np.zeros((N, 2))
rng = np.random.default_rng(7)

BEAT = 60 / 90          # 90 BPM
BAR = 4 * BEAT
T0 = 8.2                # ilk ölçü logoyla başlar


def hz(n):              # MIDI -> Hz
    return 440 * 2 ** ((n - 69) / 12)


def put(sig, at, gain=1.0, pan=0.0):
    i = int(at * SR)
    if i >= N or i < 0:
        return
    sig = sig[: N - i]
    l, r = np.cos((pan + 1) * np.pi / 4), np.sin((pan + 1) * np.pi / 4)
    mix[i:i + len(sig), 0] += sig * gain * l
    mix[i:i + len(sig), 1] += sig * gain * r


def tt(d):
    return np.arange(int(d * SR)) / SR


def pluck(f, d=1.6):
    t = tt(d)
    s = np.sin(2 * np.pi * f * t) + .3 * np.sin(4 * np.pi * f * t) + .08 * np.sin(6 * np.pi * f * t)
    return s * np.exp(-t * 5.5) * np.minimum(t / .004, 1)


def pad(freqs, d):
    t = tt(d)
    s = np.zeros_like(t)
    for f in freqs:
        for det in (-3, 3):
            ff = f * 2 ** (det / 1200)
            s += np.sin(2 * np.pi * ff * t + rng.uniform(0, 6.28)) + .25 * np.sin(4 * np.pi * ff * t)
    env = np.minimum(t / .9, 1) * np.minimum((d - t) / .9, 1)
    return s / len(freqs) * env * (1 + .08 * np.sin(2 * np.pi * .23 * t))


def bass(f, d):
    t = tt(d)
    s = np.sin(2 * np.pi * f * t) + .45 * np.sin(4 * np.pi * f * t) + .15 * np.sin(6 * np.pi * f * t)
    return s * np.minimum(t / .01, 1) * np.exp(-t * 2.2) * np.minimum((d - t) / .03, 1)


def kick():
    t = tt(.35)
    ph = 2 * np.pi * (45 * t + (110 - 45) / 22 * (1 - np.exp(-22 * t)))
    return np.sin(ph) * np.exp(-t * 14)


def hat():
    t = tt(.05)
    n = rng.standard_normal(len(t))
    return np.diff(n, prepend=0) * np.exp(-t * 90)


def bell(f, d=3.5):
    t = tt(d)
    s = np.sin(2 * np.pi * f * t) * np.exp(-t * 1.6) + .35 * np.sin(2 * np.pi * 2.76 * f * t) * np.exp(-t * 3.5) \
        + .15 * np.sin(2 * np.pi * 5.4 * f * t) * np.exp(-t * 7)
    return s * np.minimum(t / .003, 1)


def tap():              # ekrana dokunuş
    t = tt(.09)
    return (np.sin(2 * np.pi * 1900 * t) * np.exp(-t * 110) + .7 * np.sin(2 * np.pi * 180 * t) * np.exp(-t * 45))


def pop(up=True):       # mesaj balonu
    t = tt(.12)
    f0, f1 = (520, 820) if up else (760, 560)
    ph = 2 * np.pi * (f0 * t + (f1 - f0) * t ** 2 / (2 * .12))
    return np.sin(ph) * np.sin(np.pi * t / .12) ** 2


def whoosh(d=.9, lo=.02, hi=.25):
    n = rng.standard_normal(int(d * SR))
    t = tt(d)
    out, y = np.zeros_like(n), 0.0
    a = lo + (hi - lo) * np.sin(np.pi * t / d) ** 2      # açılıp kapanan alçak geçiren süzgeç
    for i in range(len(n)):
        y += a[i] * (n[i] - y)
        out[i] = y
    return out * np.sin(np.pi * t / d) ** 2


def click():
    t = tt(.03)
    return rng.standard_normal(len(t)) * np.exp(-t * 220)


# ── 0–8.2: dağınık masa — alçak uğultu, hızlanan tıkırtı, yükselen hava ─────────
t = tt(8.6)
drone = (np.sin(2 * np.pi * hz(35) * t) + .6 * np.sin(2 * np.pi * hz(42) * t) + .35 * np.sin(2 * np.pi * hz(50) * t))
drone *= np.minimum(t / 2.5, 1) * np.minimum((8.6 - t) / .5, 1)
put(drone, 0, .10)
at, gap, k = .6, .72, 0
while at < 7.9:
    put(np.sin(2 * np.pi * (1250 if k % 2 else 980) * tt(.04)) * np.exp(-tt(.04) * 120), at, .16, pan=(-.5 if k % 2 else .5))
    at += gap
    gap = max(.16, gap * .9)
    k += 1
put(whoosh(2.2, .01, .3), 6.1, .30)

# ── akorlar: D(add9) – Bm7 – Gmaj7 – A ───────────────────────────────────────
CH = [dict(b=38, v=[57, 62, 64, 66]), dict(b=35, v=[57, 59, 62, 66]),
      dict(b=31, v=[55, 59, 62, 66]), dict(b=33, v=[57, 61, 64, 69])]
ARP = [0, 1, 2, 3, 2, 1, 2, 3]
bars = int((DUR - T0) / BAR) + 1
for n in range(bars):
    b0 = T0 + n * BAR
    c = CH[n % 4]
    calm = 19 <= n <= 22                      # akşam sahnesi
    end = n >= 27                             # kapanış
    drums = (8 <= n <= 18) or (23 <= n <= 26)
    arp = (2 <= n <= 18) or (23 <= n <= 28)
    put(pad([hz(x) for x in c['v']], BAR + .9), b0, .20 if not calm else .26)
    if n >= 2 and not end:
        if drums:
            for bt in (0, 1.5, 2):
                put(bass(hz(c['b']), BEAT * (1.4 if bt != 1.5 else .5)), b0 + bt * BEAT, .30)
        else:
            put(bass(hz(c['b']), BAR * .9), b0, .26 if not calm else .2)
    if arp:
        hi = 12 if (16 <= n <= 18 or n >= 25) else 0
        for e in range(8):
            if end and n == 28 and e > 3:
                break
            note = c['v'][ARP[e]] + 12 + (hi if e % 4 == 3 else 0)
            g = .15 * (1.15 if e % 2 == 0 else .85)
            p = pluck(hz(note))
            put(p, b0 + e * BEAT / 2, g, pan=(-.35 if e % 2 else .35))
            put(p, b0 + e * BEAT / 2 + BEAT * .75, g * .32, pan=(.6 if e % 2 else -.6))   # yankı
            put(p, b0 + e * BEAT / 2 + BEAT * 1.5, g * .12, pan=(-.6 if e % 2 else .6))
    if calm:                                    # seyrek, yumuşak notalar
        for e, idx in ((0, 3), (3, 2), (5, 1)):
            put(pluck(hz(c['v'][idx] + 12), 2.4), b0 + e * BEAT / 2, .13, pan=(.2 if e else -.2))
    if drums:
        for bt in (0, 2):
            put(kick(), b0 + bt * BEAT, .42)
        for e in range(8):
            if e % 2 == 1:
                put(hat(), b0 + e * BEAT / 2, .05, pan=.25)
    if end and n == 27:
        put(pad([hz(x) for x in (50, 57, 62, 66, 69, 76)], 9.6), b0, .30)

# ── işaretler ve arayüz sesleri ──────────────────────────────────────────────
put(bell(hz(74)), 8.2, .22); put(bell(hz(81), 2.5), 8.2 + .12, .10, pan=.3)        # logo
put(bell(hz(74), 5), 80.2, .24); put(bell(hz(81), 4), 80.32, .12, pan=-.3); put(bell(hz(86), 4), 80.5, .08, pan=.3)
for at_, up in ((14.5, True), (17.0, False), (23.3, False), (69.6, True), (71.5, False), (74.3, True), (76.6, False)):
    put(pop(up), at_, .16)
for at_ in (18.3, 18.8, 22.5, 25.3, 27.6):
    put(tap(), at_, .28)
put(click(), 20.80, .20); put(click(), 20.88, .14)                                   # fotoğraf
put(bell(hz(81), 1.2), 25.55, .10); put(bell(hz(86), 1.6), 25.70, .10)               # ✓ ürüne geçildi
put(bell(hz(78), 1.4), 47.0, .10); put(bell(hz(81), 1.8), 47.16, .10)                # teklif seçildi
for at_, g in ((27.8, .22), (35.5, .16), (49.6, .18), (57.6, .16), (67.9, .16)):
    put(whoosh(), at_, g)

# ── son işlemler ─────────────────────────────────────────────────────────────
t = np.arange(N) / SR
env = np.minimum(t / .4, 1) * np.clip((DUR - .15 - t) / 4.0, 0, 1)
mix *= env[:, None]
mix = np.tanh(mix * 1.6) / np.tanh(1.6)
mix *= .89 / np.max(np.abs(mix))
rms = 20 * np.log10(np.sqrt(np.mean(mix ** 2)))
out = sys.argv[1] if len(sys.argv) > 1 else 'out/score.wav'
with wave.open(out, 'wb') as w:
    w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR)
    w.writeframes((mix * 32767).astype('<i2').tobytes())
print(f'yazıldı: {out}  {DUR:.0f} sn  tepe -1.0 dBFS  ortalama {rms:.1f} dBFS')
