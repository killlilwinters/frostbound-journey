"""Plays the music of the lands into files.

    python -E tools/music/render.py <piece> ... [--wav <folder>]       no piece: all of them (needs numpy; ffmpeg from ~/.music-skill)

Writes assets/frostbound/sounds/music/<piece>.ogg, stereo and streamed, and prints what was measured: length, loudness, highest peak, how much of the energy lies in the
lows, the middle and the highs, and the step over the seam where the loop closes. Measuring is not listening.
"""
import os
import subprocess
import sys
import time
import wave
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import numpy as np  # noqa: E402

import lands_new  # noqa: E402
from export import ffmpeg  # noqa: E402
from synth import SR, lufs  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "src/main/resources/assets/frostbound/sounds/music"
PIECES = dict(lands_new.PIECES)
try:
    import lands_old  # noqa: E402
    PIECES |= lands_old.PIECES
except ImportError:
    pass


def measure(x: np.ndarray) -> str:
    spec = np.abs(np.fft.rfft(x.mean(axis=0))) ** 2
    f = np.fft.rfftfreq(x.shape[1], 1 / SR)
    whole = spec.sum()
    low, mid, high = (spec[(f >= a) & (f < b)].sum() / whole for a, b in ((0, 160), (160, 2000), (2000, 20000)))
    seam = np.abs(x[:, 0] - x[:, -1]).max() / (np.abs(np.diff(x, axis=1)).max() + 1e-9)
    second = SR
    loud = [10 * np.log10(np.mean(x[:, k:k + second] ** 2) + 1e-9) for k in range(0, x.shape[1] - second, second)]
    return f"{x.shape[1] / SR:6.1f} s  {lufs(x):6.1f} LUFS  peak {20 * np.log10(np.abs(x).max()):5.1f} dB  low/mid/high {low:.2f}/{mid:.2f}/{high:.3f}  quiet to loud {np.percentile(loud, 5):.0f}..{np.percentile(loud, 95):.0f} dB  seam {seam:.2f}"


def main() -> None:
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    keep = Path(sys.argv[sys.argv.index("--wav") + 1]) if "--wav" in sys.argv else None
    if keep:
        args = [a for a in args if a != str(keep) and Path(a) != keep]
        keep.mkdir(parents=True, exist_ok=True)
    OUT.mkdir(parents=True, exist_ok=True)
    for name in args or PIECES:
        start = time.time()
        title, write = PIECES[name]
        mix, rooms, loud = write()
        x = mix.finish(rooms, loud)
        tmp = (keep or Path(os.environ.get("TEMP", "."))) / f"{name}.wav"
        with wave.open(str(tmp), "wb") as w:
            w.setnchannels(2), w.setsampwidth(2), w.setframerate(SR)
            w.writeframes((np.clip(x.T, -1, 1) * 32767).astype("<i2").tobytes())
        subprocess.run([ffmpeg(), "-y", "-v", "error", "-i", str(tmp), "-map_metadata", "-1", "-c:a", "libvorbis", "-q:a", "3", str(OUT / f"{name}.ogg")], check=True)
        if not keep:
            tmp.unlink()
        print(f"{name:32s} {measure(x)}  {(OUT / (name + '.ogg')).stat().st_size // 1024} KiB  ({time.time() - start:.0f} s)", flush=True)


if __name__ == "__main__":
    main()
