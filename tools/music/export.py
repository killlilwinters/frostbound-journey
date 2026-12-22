"""Turns finished renders into the records of the game.

    python -E tools/music/export.py <folder with the renders>      expects <song>_final/master.wav in it; needs ffmpeg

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


def ffmpeg():
    for config in sorted((Path.home() / ".music-skill").glob("*.json")):
        path = json.loads(config.read_text(encoding="utf-8")).get("ffmpeg", {}).get("path", "")
        if os.path.exists(path):
            return path
    return "ffmpeg"


def main():
    renders, tool, lengths = Path(sys.argv[1]), ffmpeg(), {}
    RECORDS.mkdir(parents=True, exist_ok=True)
    for song in SONGS:
        out = RECORDS / f"{song}.ogg"
        subprocess.run([tool, "-y", "-v", "error", "-i", str(renders / f"{song}_final" / "master.wav"), "-map_metadata", "-1", "-ac", "1", "-ar", "44100",
                        "-c:a", "libvorbis", "-q:a", "4", str(out)], check=True)
        said = subprocess.run([tool, "-i", str(out)], capture_output=True, text=True).stderr
        h, m, s = re.search(r"Duration: (\d+):(\d+):([\d.]+)", said).groups()
        lengths[song] = math.ceil(int(h) * 3600 + int(m) * 60 + float(s))
        print(song, lengths[song], "s", out.stat().st_size // 1024, "KiB")
    (ROOT / "tools/party/songs.json").write_text(json.dumps(lengths, indent=2) + "\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    main()
