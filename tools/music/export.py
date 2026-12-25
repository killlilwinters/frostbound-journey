"""Turns finished renders into the records of the game.

    python -E tools/music/export.py <folder with the renders>      expects <song>_final/master.wav in it; needs ffmpeg
    python -E tools/music/export.py --lands [song ...]             presses the pieces of lands (all of them, or those named), once through and faded out at the end

Writes assets/frostbound/sounds/records/<song>.ogg (mono, so that a jukebox has a place in the world, and streamed) and tools/party/songs.json with
the lengths, which tools/party/gen_party.py puts into the jukebox songs. Run gen_party.py and gen_assets.py afterwards.
"""
import json
import math
import os
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RECORDS = ROOT / "src/main/resources/assets/frostbound/sounds/records"
SONGS = ("midnight_aurora", "peppermint_waltz", "clockwork_toybox")
LANDS = {"dies_irae_in_frost": "stained_glass_cathedral_glade", "the_infinite_cold": "astral_observatory_peaks", "waltz_of_the_clockwork_pines": "clockwork_pines",
         "the_keeper_of_the_seal": "boss_arch_deacon", "eight_bells_under_ice": "boss_captain", "symphony_of_cocoa_and_brass": "confectionery_works"}
PARTING = 7                                                              # seconds a loop takes to end on a record


def ffmpeg():
    for config in sorted((Path.home() / ".music-skill").glob("*.json")):
        path = json.loads(config.read_text(encoding="utf-8")).get("ffmpeg", {}).get("path", "")
        if os.path.exists(path):
            return path
    return "ffmpeg"


def seconds(tool, path) -> float:
    said = subprocess.run([tool, "-i", str(path)], capture_output=True, text=True).stderr
    h, m, s = re.search(r"Duration: (\d+):(\d+):([\d.]+)", said).groups()
    return int(h) * 3600 + int(m) * 60 + float(s)


def main():
    tool, book = ffmpeg(), ROOT / "tools/party/songs.json"
    lengths = json.loads(book.read_text(encoding="utf-8")) if book.exists() else {}
    RECORDS.mkdir(parents=True, exist_ok=True)
    if sys.argv[1] == "--lands":
        takes = {song: RECORDS.parent / "music" / f"{land}.ogg" for song, land in LANDS.items() if song in (sys.argv[2:] or LANDS)}
    else:
        takes = {song: Path(sys.argv[1]) / f"{song}_final" / "master.wav" for song in SONGS}
    for song, take in takes.items():
        out = RECORDS / f"{song}.ogg"
        fade = ["-af", f"afade=t=out:st={seconds(tool, take) - PARTING:.2f}:d={PARTING}"] if song in LANDS else []
        subprocess.run([tool, "-y", "-v", "error", "-i", str(take), "-map_metadata", "-1", *fade, "-ac", "1", "-ar", "44100",
                        "-c:a", "libvorbis", "-q:a", "4", str(out)], check=True)
        lengths[song] = math.ceil(seconds(tool, out))
        print(song, lengths[song], "s", out.stat().st_size // 1024, "KiB")
    book.write_text(json.dumps(lengths, indent=2) + "\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    main()
