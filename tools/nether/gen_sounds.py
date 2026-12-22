"""The Frozen Nether's ambience: a hollow wind that moans through caverns, with slow ice groans far away.

    python -E -P tools/nether/gen_sounds.py      (needs numpy + soundfile)

Writes the loop and the sound fragment tools/assets/sounds/nether.json. The mobs speak with vanilla sound events at another pitch.
"""
import json
import os
import sys

import numpy as np

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
sys.path.insert(0, os.path.join(ROOT, "tools", "survival"))
from gen_sounds import SR, make_loop, normalise, spectral_wind, write  # noqa: E402

VOICES = {
    "ice_blaze": ("entity.blaze.ambient", "entity.blaze.hurt", "entity.blaze.death", 1.45),
    "frost_ghast": ("entity.ghast.ambient", "entity.ghast.hurt", "entity.ghast.death", 0.72),
    "cryo_slime": ("block.glass.hit", "entity.magma_cube.hurt", "entity.magma_cube.death", 0.8),
    "ice_piglin": ("entity.piglin.ambient", "entity.piglin.hurt", "entity.piglin.death", 0.86),
    "ice_piglin_brute": ("entity.piglin_brute.ambient", "entity.piglin_brute.hurt", "entity.piglin_brute.death", 0.84),
    "zombified_ice_piglin": ("entity.zombified_piglin.ambient", "entity.zombified_piglin.hurt", "entity.zombified_piglin.death", 0.82),
}


def cavern_loop():
    seconds = 26.0
    wind = spectral_wind(seconds + 2, 2611, howl=1.9, cutoff=520, gust_depth=0.55, formants=[(118, 26, 1, 1.0), (236, 40, 2, 0.6), (410, 70, 3, 0.22)])
    rng = np.random.default_rng(611)
    n = len(wind)
    groans = np.zeros(n)
    for start, pitch in ((4.5, 71), (12.8, 58), (20.1, 83)):                 # ice settling somewhere deep below
        length = int(3.2 * SR)
        t = np.arange(length) / SR
        glide = pitch * (1 - 0.10 * t / 3.2 + 0.015 * np.sin(2 * np.pi * 0.8 * t))
        tone = np.sin(2 * np.pi * np.cumsum(glide) / SR) + 0.4 * np.sin(4 * np.pi * np.cumsum(glide) / SR + 1)
        envelope = np.sin(np.pi * np.clip(t / 3.2, 0, 1)) ** 2
        at = int(start * SR)
        groans[at:at + length] += tone * envelope * (0.85 + 0.15 * rng.standard_normal(length))
    return normalise(make_loop(wind / np.abs(wind).max() + 0.22 * groans, seconds, 1.5), 0.7)


def main():
    write("ambient/frozen_nether", cavern_loop())
    sounds = {"ambient.frozen_nether.loop": {"sounds": [{"name": "frostbound:ambient/frozen_nether", "stream": True}]}}
    for mob, (*events, pitch) in VOICES.items():
        for kind, event in zip(("ambient", "hurt", "death"), events):
            sounds[f"entity.{mob}.{kind}"] = {"subtitle": f"subtitles.frostbound.entity.{mob}.{kind}",
                                              "sounds": [{"name": "minecraft:" + event, "type": "event", "pitch": pitch}]}
    sounds["entity.ice_blaze.shoot"] = {"subtitle": "subtitles.frostbound.entity.ice_blaze.shoot",
                                        "sounds": [{"name": "minecraft:entity.snowball.throw", "type": "event", "pitch": 0.7},
                                                   {"name": "minecraft:block.amethyst_block.chime", "type": "event", "pitch": 1.4}]}
    sounds["entity.player.flash_freeze"] = {"subtitle": "subtitles.frostbound.entity.player.flash_freeze",
                                            "sounds": [{"name": "minecraft:block.glass.break", "type": "event", "pitch": 0.6}]}
    with open(os.path.join(ROOT, "tools", "assets", "sounds", "nether.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(sounds, f, indent=2)
        f.write("\n")


if __name__ == "__main__":
    main()
