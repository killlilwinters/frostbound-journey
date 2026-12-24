"""Plays the music of the lands into files.

    python -E tools/music/render.py <piece> ... [--wav <folder>] [--jobs 3] [--missing]

No piece named: all of them; --missing leaves out those that are there; each job wants about 700 MB. Needs numpy, and ffmpeg from ~/.music-skill.

Writes assets/frostbound/sounds/music/<piece>.ogg, stereo and streamed, and prints what was measured: length, loudness, highest peak, how much of the energy lies in the
lows, the middle and the highs, and the step over the seam where the loop closes. Measuring is not listening.
"""
import argparse
import os
import subprocess
import sys
import time
import wave
from functools import partial
from multiprocessing import Pool
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import numpy as np  # noqa: E402

import events  # noqa: E402
import lands_new  # noqa: E402
import lands_old  # noqa: E402
import lands_sweet  # noqa: E402
import remixes  # noqa: E402
from export import ffmpeg  # noqa: E402
from synth import SR, lufs  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "src/main/resources/assets/frostbound/sounds/music"
PIECES = lands_new.PIECES | lands_old.PIECES | events.PIECES | remixes.PIECES | lands_sweet.PIECES


def measure(x: np.ndarray) -> str:
    spec = np.abs(np.fft.rfft(x.mean(axis=0))) ** 2
    f = np.fft.rfftfreq(x.shape[1], 1 / SR)
    whole = spec.sum()
    low, mid, high = (spec[(f >= a) & (f < b)].sum() / whole for a, b in ((0, 160), (160, 2000), (2000, 20000)))
    seam = np.abs(x[:, 0] - x[:, -1]).max() / (np.abs(np.diff(x, axis=1)).max() + 1e-9)
    second = SR
    loud = [10 * np.log10(np.mean(x[:, k:k + second] ** 2) + 1e-9) for k in range(0, x.shape[1] - second, second)]
    return f"{x.shape[1] / SR:6.1f} s  {lufs(x):6.1f} LUFS  peak {20 * np.log10(np.abs(x).max()):5.1f} dB  low/mid/high {low:.2f}/{mid:.2f}/{high:.3f}  quiet to loud {np.percentile(loud, 5):.0f}..{np.percentile(loud, 95):.0f} dB  seam {seam:.2f}"


def play(name: str, keep: Path | None = None) -> str:
    start = time.time()
    _, write = PIECES[name]
    mix, rooms, loud = write()
    x = mix.finish(rooms, loud)
    tmp = (keep or Path(os.environ.get("TEMP", "."))) / f"{name}.wav"
    with wave.open(str(tmp), "wb") as w:
        w.setnchannels(2), w.setsampwidth(2), w.setframerate(SR)
        w.writeframes((np.clip(x.T, -1, 1) * 32767).astype("<i2").tobytes())
    half = OUT / f"{name}.part"                                                       # a file is there only when it is whole
    subprocess.run([ffmpeg(), "-y", "-v", "error", "-i", str(tmp), "-map_metadata", "-1", "-c:a", "libvorbis", "-q:a", "3", "-f", "ogg", str(half)], check=True)
    os.replace(half, OUT / f"{name}.ogg")
    if not keep:
        tmp.unlink()
    return f"{name:42s} {measure(x)}  {(OUT / (name + '.ogg')).stat().st_size // 1024} KiB  ({time.time() - start:.0f} s)"


def main() -> None:
    options = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    options.add_argument("pieces", nargs="*")
    options.add_argument("--wav", type=Path)
    options.add_argument("--jobs", type=int, default=1)
    options.add_argument("--missing", action="store_true")
    a = options.parse_args()
    if a.wav:
        a.wav.mkdir(parents=True, exist_ok=True)
    OUT.mkdir(parents=True, exist_ok=True)
    todo = [n for n in a.pieces or PIECES if not (a.missing and (OUT / f"{n}.ogg").exists())]
    if a.jobs == 1:
        for name in todo:
            print(play(name, a.wav), flush=True)
        return
    with Pool(a.jobs, maxtasksperchild=1) as pool:
        for line in pool.imap_unordered(partial(play, keep=a.wav), todo, chunksize=1):
            print(line, flush=True)


if __name__ == "__main__":
    main()
