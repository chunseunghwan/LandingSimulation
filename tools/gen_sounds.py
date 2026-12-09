"""Pixel Tower 효과음 합성 (numpy, 22050Hz 16비트 모노 WAV): python tools/gen_sounds.py"""
import os, wave
import numpy as np

SR = 22050
OUT = os.path.join(os.path.dirname(__file__), "..", "assets", "sounds")
rng = np.random.default_rng(7)

def t(sec): return np.arange(int(SR * sec)) / SR

def env(n, a=0.005, r=0.1, sustain=1.0):
    e = np.ones(n) * sustain
    na, nr = max(1, int(SR * a)), max(1, int(SR * r))
    e[:na] = np.linspace(0, 1, na)
    e[-nr:] *= np.linspace(1, 0, nr)
    return e

def square(f, x): return np.sign(np.sin(2 * np.pi * f * x))
def tri(f, x): return 2 / np.pi * np.arcsin(np.sin(2 * np.pi * f * x))
def sweep(f0, f1, x, kind=np.sin):
    ph = 2 * np.pi * np.cumsum(np.linspace(f0, f1, len(x))) / SR
    if kind is square: return np.sign(np.sin(ph))
    if kind is tri: return 2 / np.pi * np.arcsin(np.sin(ph))
    return kind(ph)
def noise(n): return rng.uniform(-1, 1, n)
def lowpass(x, k):
    k = max(1, int(k)); return np.convolve(x, np.ones(k) / k, mode="same")

def seq(notes, dur, wave_fn=square, vol=0.3, gap=0.0):
    parts = []
    for f in notes:
        x = t(dur)
        s = wave_fn(f, x) * env(len(x), 0.003, dur * 0.5) if f else np.zeros(len(x))
        parts.append(s * vol); parts.append(np.zeros(int(SR * gap)))
    return np.concatenate(parts)

def save(name, x):
    x = np.clip(x, -1, 1)
    with wave.open(os.path.join(OUT, name + ".wav"), "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes((x * 32767 * 0.9).astype(np.int16).tobytes())

def main():
    os.makedirs(OUT, exist_ok=True)
    x = t(1.0)                                                    # 사이렌 (반복용 1초)
    f = 700 + 250 * np.sin(2 * np.pi * 1.0 * x - np.pi / 2)
    save("siren", np.sin(2 * np.pi * np.cumsum(f) / SR) * 0.22)
    # 무전 삑
    save("radio", np.concatenate([square(1200, t(0.06)) * 0.2, np.zeros(400), square(1600, t(0.06)) * 0.2]))
    x = t(0.5)                                                    # 착륙: 낮아지는 바람 + 타이어 끽
    land = lowpass(noise(len(x)), 30) * np.linspace(0.6, 0.1, len(x)) + sweep(300, 120, x) * 0.15 * env(len(x), 0.01, 0.3)
    save("land", land * env(len(x), 0.02, 0.2))
    x = t(0.6)                                                    # 이륙: 올라가는 엔진
    save("takeoff", (lowpass(noise(len(x)), 12) * 0.5 + sweep(150, 420, x, square) * 0.08) * env(len(x), 0.08, 0.25))
    save("coin", np.concatenate([square(988, t(0.05)) * 0.22, square(1319, t(0.12)) * 0.22 * env(int(SR * 0.12), 0.002, 0.1)]))
    save("perfect", seq([1047, 1319, 1568, 2093], 0.06, square, 0.2) )
    save("combo_break", seq([392, 311, 233], 0.09, tri, 0.35))
    x = t(0.25)
    save("buzz", (square(110, x) * 0.25 + square(117, x) * 0.2) * env(len(x), 0.005, 0.05))
    x = t(1.2)                                                    # 폭발
    boom = lowpass(noise(len(x)), 6) * np.exp(-x * 3.5) + np.sin(2 * np.pi * 55 * x) * np.exp(-x * 5) * 0.6
    save("explosion", boom * 0.9)
    save("fanfare", np.concatenate([seq([523, 659, 784], 0.11, square, 0.22), seq([1047], 0.45, square, 0.22)]))
    x = t(0.25)                                                   # 도장 쾅
    save("stamp", (lowpass(noise(len(x)), 4) * np.exp(-x * 30) + np.sin(2 * np.pi * 80 * x) * np.exp(-x * 18) * 0.8))
    save("click", square(1500, t(0.025)) * 0.18 * env(int(SR * 0.025), 0.001, 0.015))
    save("buy", seq([784, 1047, 1568], 0.05, square, 0.2))
    x = t(0.8)                                                    # 소방차 사이렌 (짧게)
    f = np.where((x * 4).astype(int) % 2 == 0, 960, 760)
    save("truck", np.sin(2 * np.pi * np.cumsum(f) / SR) * 0.2 * env(len(x), 0.01, 0.1))
    x = t(0.15)                                                   # 잔해 청소
    save("sweep", lowpass(noise(len(x)), 3) * env(len(x), 0.01, 0.12) * 0.4)
    save("slowmo", sweep(800, 200, t(0.5), tri) * 0.3 * env(int(SR * 0.5), 0.01, 0.2))
    save("alert", seq([880, 0, 880], 0.07, square, 0.22))         # 새 긴급 카드
    print("sounds ->", os.path.abspath(OUT))

if __name__ == "__main__":
    main()
