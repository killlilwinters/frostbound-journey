"""Tells the game about the finished pieces: sound events, titles, lengths, and which of them a land plays at which hour. Run tools/assets/gen_assets.py afterwards.

    python -E tools/music/register.py
"""
import json
import struct
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import events  # noqa: E402
import lands_new  # noqa: E402
import lands_old  # noqa: E402
import lands_sweet  # noqa: E402
import remixes  # noqa: E402
from hours import HOURS  # noqa: E402

ROOT = Path(__file__).resolve().parents[2]
MUSIC = ROOT / "src/main/resources/assets/frostbound/sounds/music"
PIECES = lands_new.PIECES | lands_old.PIECES | events.PIECES | remixes.PIECES | lands_sweet.PIECES
RECORDS_ONLY = {"clockwork_pines"}


def seconds(path: Path) -> float:
    """Where the last page of an ogg file says it ends."""
    data = path.read_bytes()
    rate = struct.unpack_from("<I", data, data.index(b"\x01vorbis") + 12)[0]
    return struct.unpack_from("<q", data, data.rindex(b"OggS") + 6)[0] / rate


def write(path: Path, data: dict) -> None:
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8", newline="\n")


def main() -> None:
    there = {p: MUSIC / f"{p}.ogg" for p in PIECES if p not in RECORDS_ONLY}
    missing = [p for p, f in there.items() if not f.exists()]
    write(ROOT / "tools/assets/sounds/music.json", {f"music.{p}": {"sounds": [{"name": f"frostbound:music/{p}", "stream": True}]} for p, f in there.items() if f.exists()})
    write(ROOT / "tools/assets/lang/music.json", {f"music.frostbound.{p}": PIECES[p][0] for p in there})
    hours = {}
    for name in (*remixes.PIECES, *lands_sweet.HOURLY):
        land, hour = name.rsplit("_", 1)
        if there[name].exists():
            hours.setdefault(land, {})[hour] = name                             # an hour nobody has written for keeps the land's own piece
    write(ROOT / "src/main/resources/assets/frostbound/music.json", {
        "lengths": {p: round(seconds(f)) for p, f in there.items() if f.exists()},
        "hours": {land: {h: by[h] for h in HOURS if h in by} for land, by in hours.items()}})
    print(len(there) - len(missing), "pieces;", "still to be played:" if missing else "all there", *missing)


if __name__ == "__main__":
    main()
