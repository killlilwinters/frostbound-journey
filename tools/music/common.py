"""Where the music skill lives, and what the three scores share.

The scores are plain Python on the skill's `musiclib.builder`; every note is written here. To hear a change:

    python -E tools/music/<song>/compose.py
    python -E <skill>/scripts/studio.py render tools/music/<song>/song.json --config <config> --output <new folder>
    python -E tools/music/export.py <song> <folder>
"""
import json
import os
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
SKILL = Path(os.environ.get("MUSIC_SKILL") or sorted((Path.home() / ".claude/plugins/cache/music-skill/music-skill").glob("*/skills/music-production"))[-1])
sys.path.insert(0, str(SKILL / "scripts"))
from musiclib import blocks, expression  # noqa: E402
from musiclib.builder import Song  # noqa: E402


def surge(preset):
    return dict(engine="surge", surge={"preset": preset})


def line(part, first_bar, text, velocity=80, beats_in_bar=4, shift=0, gate=None):
    """A tune as text: bars split by '|', notes as pitch:beats, '-' for a rest, '^' on a pitch for a stress."""
    from musiclib.builder import pitch_of
    for n, bar in enumerate(text.split("|")):
        beat = 1.0
        for token in bar.split():
            pitch, beats = token.split(":")
            beats = float(beats)
            if pitch != "-":
                stress = pitch.endswith("^")
                part.note(first_bar + n, beat, pitch_of(pitch.rstrip("^")) + shift, beats, velocity=velocity + (8 if stress else 0) + (3 if beat == 1.0 else 0), gate=gate)
            beat += beats
        if abs(beat - 1 - beats_in_bar) > 1e-6:
            raise ValueError(f"bar {first_bar + n} holds {beat - 1} beats: {bar}")


def sounding(song, *parts, beats_in_bar=4):
    """For every bar, the pitches these parts hold for a beat or longer: what the chords have to leave room for."""
    ticks = 48
    bars = [set() for _ in range(song.project["clock"]["bars"])]
    for part in parts:
        for note in part.track["notes"]:
            if note["duration"] < 1:
                continue
            first, last = note["on"] / beats_in_bar, (note["on"] + note["duration"] - 1 / ticks) / beats_in_bar
            for bar in range(int(first), min(len(bars), int(last) + 1)):
                bars[bar].add(note["pitch"])
    return [sorted(b) for b in bars]


def held(part, voices, bars, velocity, beats_in_bar=4, breaks=(), longest=4):
    """Chords as players hold them: a voice that keeps its note over the change does not strike it again."""
    bars = list(bars)
    running = {}
    for i, bar in enumerate(bars):
        new = set(voices[bar - 1])
        for pitch in list(running):
            start, length = running[pitch]
            if pitch in new and bar not in breaks and length < longest and bars[i - 1] == bar - 1:
                running[pitch] = (start, length + 1)
                new.discard(pitch)
            else:
                part.note(start, 1, pitch, length * beats_in_bar, velocity=velocity(start))
                del running[pitch]
        for pitch in new:
            running[pitch] = (bar, 1)
    for pitch, (start, length) in running.items():
        part.note(start, 1, pitch, length * beats_in_bar, velocity=velocity(start))


def words(song, folder, whole, gives):
    drawn = json.loads((folder / "association.json").read_text(encoding="utf-8"))
    song.project["association"] = {**{k: drawn[k] for k in ("source", "seed", "words")}, "whole": whole, "gives": gives}


def finish(song, folder, overrides=None):
    if (folder / "decisions.md").exists():
        song.decisions_from(str(folder / "decisions.md"))
    song.project["mix"]["target_lufs"] = -16                                 # about as loud as the game's own records
    expression.apply(song.project, overrides or {}, seed=blocks.seed(song.project["title"]), drift="time")
    print(song.save(str(folder / "song.json")))
