"""How the game itself says something in another language: python tools/lang/game_words.py <code> <pattern> ...
Searches the English texts of the game for each pattern (a regular expression) and prints them with their translation."""
from __future__ import annotations

import re
import sys

import pack


def main(code: str, patterns: list[str]) -> None:
    here, there = pack.game("en_us"), pack.game(code)
    for pattern in patterns:
        shown = set()
        for key, text in here.items():
            pair = (text, there.get(key, ""))
            if len(text) < 90 and pair not in shown and re.search(pattern, text, re.I):
                shown.add(pair)
                print(f"{text} = {pair[1]}")
                if len(shown) == 12:
                    print("...")
                    break


if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    main(sys.argv[1], sys.argv[2:])
