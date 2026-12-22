"""Synthesised blizzard audio (spec section 7: "layered howling wind loops that muffle into a cozy dull roar indoors").

    python -E -P tools/survival/gen_sounds.py      (needs numpy + soundfile; soundfile may live in the user site)

Writes OGG Vorbis files to assets/frostbound/sounds/ and the fragment tools/assets/sounds/survival.json, which
tools/assets/gen_assets.py merges into sounds.json. Deterministic (fixed seeds).
Loops are built so their modulation is periodic over the loop and the tail is crossfaded into the head, so they
repeat without a seam.
"""
from __future__ import annotations

import json
import os

import numpy as np
import soundfile as sf

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "frostbound")
OUT = os.path.join(ASSETS, "sounds")
SR = 32_000


def spectral_wind(seconds: float, seed: int, howl: float, cutoff: float, gust_depth: float,
                  formants: list[tuple[float, float, float, float]]) -> np.ndarray:
    """Overlap-add shaped noise. formants: (center Hz, swing Hz, cycles per loop, gain)."""
    rng = np.random.default_rng(seed)
    n_fft, hop = 2048, 512
    total = int(seconds * SR)
    frames = total // hop + 4
    window = np.hanning(n_fft)
    freqs = np.fft.rfftfreq(n_fft, 1.0 / SR)
    out = np.zeros(frames * hop + n_fft)
    pink = 1.0 / np.sqrt(np.maximum(freqs, 30.0))
    lowpass = 1.0 / (1.0 + (freqs / cutoff) ** 4)
    for f in range(frames):
        phase = f / frames  # 0..1 over the loop: every modulation below completes whole cycles
        env = pink * lowpass
        for center, swing, cycles, gain in formants:
            c = center + swing * np.sin(2 * np.pi * (cycles * phase + gain))
            bw = c / 5.0
            env = env + howl * gain * np.exp(-0.5 * ((freqs - c) / bw) ** 2) * pink.max() * 0.6
        gust = 1.0 + gust_depth * (0.55 * np.sin(2 * np.pi * 3 * phase) + 0.45 * np.sin(2 * np.pi * 7 * phase + 1.3))
        spectrum = (rng.standard_normal(len(freqs)) + 1j * rng.standard_normal(len(freqs))) * env * gust
        frame = np.fft.irfft(spectrum, n_fft) * window
        out[f * hop:f * hop + n_fft] += frame
    return out[:total + n_fft]


def make_loop(signal: np.ndarray, seconds: float, fade: float = 1.0) -> np.ndarray:
    total = int(seconds * SR)
    fade_n = int(fade * SR)
    body = signal[:total].copy()
    tail = signal[total:total + fade_n]
    if len(tail) < fade_n:
        tail = np.pad(tail, (0, fade_n - len(tail)))
    ramp = np.linspace(0.0, 1.0, fade_n)
    body[:fade_n] = body[:fade_n] * ramp + tail * (1.0 - ramp)
    return body


def normalise(x: np.ndarray, peak: float = 0.85) -> np.ndarray:
    return x / (np.max(np.abs(x)) + 1e-9) * peak


def write(name: str, data: np.ndarray) -> None:
    os.makedirs(os.path.dirname(os.path.join(OUT, name)), exist_ok=True)
    with sf.SoundFile(os.path.join(OUT, name + ".ogg"), "w", SR, 1, format="OGG", subtype="VORBIS") as f:
        for at in range(0, len(data), SR):          # libsndfile overflows its stack when a long clip arrives in one piece
            f.write(data[at:at + SR].astype(np.float32))


def wind_loop() -> np.ndarray:
    sig = spectral_wind(24.0, 2026, howl=1.4, cutoff=2600, gust_depth=0.45,
                        formants=[(520, 180, 2, 1.0), (1150, 320, 3, 0.55), (2100, 400, 5, 0.25)])
    return normalise(make_loop(sig, 22.0), 0.8)


def muffled_loop() -> np.ndarray:
    sig = spectral_wind(24.0, 2027, howl=0.6, cutoff=420, gust_depth=0.6,
                        formants=[(180, 50, 2, 1.0), (320, 80, 3, 0.4)])
    return normalise(make_loop(sig, 22.0), 0.8)


def gust(seed: int) -> np.ndarray:
    rng = np.random.default_rng(seed)
    seconds = 3.2
    n = int(seconds * SR)
    t = np.linspace(0, 1, n)
    sig = spectral_wind(seconds, seed, howl=1.8, cutoff=3200, gust_depth=0.0,
                        formants=[(700 + rng.uniform(-100, 100), 350, 1, 1.0), (1500, 500, 1, 0.5)])[:n]
    env = np.sin(np.pi * t) ** 1.5 * (0.7 + 0.3 * np.sin(2 * np.pi * 2.5 * t))
    return normalise(sig * env, 0.85)


def frostbite(seed: int) -> np.ndarray:
    rng = np.random.default_rng(seed)
    n = int(0.45 * SR)
    out = np.zeros(n)
    # brittle ice crackle: sparse sharp clicks with fast decay, plus a low frosty thump
    for _ in range(18):
        pos = int(rng.uniform(0, 0.25) * SR)
        length = int(rng.uniform(0.004, 0.02) * SR)
        click = rng.standard_normal(length) * np.exp(-np.linspace(0, 8, length)) * rng.uniform(0.3, 1.0)
        out[pos:pos + length] += click[: max(0, min(length, n - pos))]
    spectrum = np.fft.rfft(out)
    freqs = np.fft.rfftfreq(n, 1 / SR)
    spectrum *= (freqs > 1800) * 1.0 + 0.15
    out = np.fft.irfft(spectrum, n)
    t = np.linspace(0, 0.45, n)
    out += 0.5 * np.sin(2 * np.pi * 90 * t) * np.exp(-t * 18)
    return normalise(out, 0.8)


def main() -> None:
    write("ambient/blizzard_wind", wind_loop())
    write("ambient/blizzard_wind_muffled", muffled_loop())
    for i in range(3):
        write(f"ambient/blizzard_gust{i + 1}", gust(300 + i))
    for i in range(2):
        write(f"player/frostbite{i + 1}", frostbite(400 + i))

    sounds = {
        "ambient.blizzard.wind": {"subtitle": "subtitles.frostbound.ambient.blizzard.wind",
                                  "sounds": [{"name": "frostbound:ambient/blizzard_wind", "stream": True}]},
        "ambient.blizzard.wind_muffled": {"subtitle": "subtitles.frostbound.ambient.blizzard.wind_muffled",
                                          "sounds": [{"name": "frostbound:ambient/blizzard_wind_muffled", "stream": True}]},
        "ambient.blizzard.gust": {"subtitle": "subtitles.frostbound.ambient.blizzard.gust",
                                  "sounds": [f"frostbound:ambient/blizzard_gust{i + 1}" for i in range(3)]},
        "player.frostbite": {"subtitle": "subtitles.frostbound.player.frostbite",
                             "sounds": [f"frostbound:player/frostbite{i + 1}" for i in range(2)]},
    }
    fragment = os.path.join(ROOT, "tools", "assets", "sounds", "survival.json")
    os.makedirs(os.path.dirname(fragment), exist_ok=True)
    with open(fragment, "w", encoding="utf-8", newline="\n") as f:
        json.dump(sounds, f, indent=2)
        f.write("\n")
    print("sounds written:", sorted(os.listdir(os.path.join(OUT, "ambient"))) + sorted(os.listdir(os.path.join(OUT, "player"))))


if __name__ == "__main__":
    main()
