"""Hands the English texts out for translation and takes the translations back.

    python tools/lang/pack.py export <folder> [code]   the English texts as numbered lists, a few files that can be read like a book; with a code the same lists of a finished language
    python tools/lang/pack.py words <code> <folder>    how the game itself calls things in that language
    python tools/lang/pack.py build <code> <folder>    puts the translated lists together as lang/<code>.json, lays out the signs, measures everything and says what is wrong
    python tools/lang/pack.py check [code ...]         measures what is there already

A list has lines of the form  number|text . In a sign " / " begins a new line; everything else is wrapped to the width of the board here. "~" allows a long word to be
broken with a hyphen. A line break in a book is written as the letter return, \u23ce."""
from __future__ import annotations

import io
import json
import os
import re
import sys

import letters

HERE = os.path.dirname(os.path.abspath(__file__))
LANG = os.path.join(HERE, "..", "..", "src", "main", "resources", "assets", "frostbound", "lang")
NS = "frostbound"
SIGN, PAGE, PAGE_LINES = 90, 114, 14
HOURS = ("day", "evening", "morning", "night")
CJK = ("zh_cn", "ja_jp")
SLOT = re.compile(r"%(?:(\d+)\$)?([sd%])")

NOTES = {
    "biome": "LANDS. The names of the biomes.",
    "block": "BLOCKS. Names as the game writes names of blocks: the language's own capitals, 'Slab', 'Stairs', 'Wall', 'Leaves', 'Log', 'Cauldron' exactly as in the game.",
    "item": "ITEMS, and one line about some of them (.desc).",
    "egg": "SPAWN EGGS, built like the ones of the game.",
    "entity": "CREATURES and other moving things. The same names must come back in the spawn eggs and the subtitles.",
    "effect": "EFFECTS, enchantments, potions (built like 'Splash Potion of Swiftness' of the game), fluids and a few other names.",
    "subtitles": "SUBTITLES. What one hears, as short as in the game: 'Zombie groans'.",
    "music": "MUSIC. The titles of the pieces, shown when one begins to play. Then the words for the four hours of the day, and the records.",
    "message": "MESSAGES above the hotbar while one plays.",
    "clock": "THE COUNTDOWN CLOCK: a screen with buttons. start, stop: at most 80 pixels (about 14 letters), wait: 170, year: 128.",
    "world": "WORLD MESSAGES: blizzards, the seal over the altar, the Solstice Spark, the bosses' title bars.",
    "advancement": "ADVANCEMENTS: a title (often a play on words) and what one has to do.",
    "skill": "WINTER SKILLS, a small skill tree: name and what it does. %% is a percent sign and stays doubled.",
    "raid": "THE MARCH OF THE LEGION on a village: a bar at the top of the screen. The directions fill the gap in 'A horn sounds from %s'.",
    "range": "THE ARCHERY RANGE of Almond Gulch and the FAIR.",
    "command": "ANSWERS TO COMMANDS of an operator.",
    "tale": "TABLETS found in the raiders' outposts, a tooltip, a death message, the description in the list of mods.",
    "elf": "THE ELVES of Santa's workshop. whisper = while the Frost King still sits in Santa's chair, frightened hints; cheer = after he is gone; treat = they slip you something (%s is the thing).",
    "nettie": "NETTIE NOUGAT, forewoman of the night shift of the Confectionery Works: dry, brisk, kind.",
    "santa": "SANTA. plea = still locked into ice, quietly; greeting, hat, thanks = free again. %s is the player's name, so avoid words that depend on being a man or a woman.",
    "croupier": "THE CROUPIER at the fair tells rumors.",
    "epitaph": "EPITAPHS on the headstones around the great cathedral, one per stone. Dry humor and a little sadness.",
    "gift": "GIFTS. What the game says when somebody unwraps a Lucky Gift, one line above the hotbar.",
    "joke": "JOKES from the paper crackers: a question, and the answer a moment later. A joke that does not work in the language is replaced by a cracker joke that does; keep winter and Christmas.",
    "fortune": "FORTUNE COOKIES.",
    "pet": "NAMES FOR PETS out of a gift. Sweet, wintry pet names people in that country would give; no need to translate word for word.",
    "letter": "LETTERS found in gifts, four lines each (shown as lines of small print, about 40 letters per line at most), with a name for the paper.",
    "tune": "SONGS: when a gift plays a carol. Use the line everybody knows from the song in that language.",
    "book": "BOOKS. Title, author and pages. A page holds 14 lines of 114 pixels (about 19 letters a line), and whatever is longer is cut off: this is measured.",
    "sign": "SIGNS. A board has four lines of 90 pixels, about 15 letters each, 55 to 60 letters in all. ' / ' only where a new line must begin (after a heading, in a list, before a signature); "
            "the rest is wrapped by the tool. Shorten freely, the joke counts.",
}

PLACES = {
    "abbey": "the Silent Sanctuary: monks, a wedding that was about to begin, the bell that struck once", "basin": "Marshmallow Basin, around the children's camp: shelters and the rope of the night hike",
    "baths": "the Warm Inn in the terraces, Japanese in style", "bog": "the apothecaries' bog", "camp": "Camp Toastwood, 31 children, four grown-ups, a llama called Captain Biscuit",
    "cocoa": "the Chocolate River Valley", "cove": "smugglers", "feast": "the wedding feast of Marigold and Tobin", "fjord": "the frozen fjord", "giant_gift": "labels on presents as big as houses",
    "fair": "the slot machines at the fair", "gift_stall": "", "glade": "the Solstice Glade: an old hermit, letters to Santa that no longer rise to the sky", "gorge": "the pipe crews of Glass-Pipe Gorge; pipes are people to them and hum notes",
    "gulch": "Almond Gulch, a gold-rush town in a canyon of praline. Big Dolores is a 41-pound golden truffle. Hal Nougat is the good-for-nothing. The llama was deputy for eleven days",
    "halt": "Halfway, a railroad station in the mountains", "harbor": "the harbor and its customs house", "hollow": "Spindle Hollow, a town that spins cotton candy; the raccoon is guilty of everything",
    "landing": "Sweetwater Landing on the chocolate river, cocoa tasters and ferrymen", "light_rules": "in the lighthouse", "nine": "Valve Nine, the station of the pipe crews",
    "orchard": "the Cotton Candy Orchard. Raccoons wash the candy and it melts, every time", "parish": "the frozen parish around the great cathedral", "pass": "the mountain pass of the toy trains; the plan signs are written by goblins, badly",
    "post": "the winter post office with its reindeer", "praline": "claims and shafts of the gold diggers; Hal again", "quilt": "the weavers' village", "reef": "the cloud reefs, up in the sky (only the garden and the tally hang in the coral caverns under the pipe gorge: Tobin and his lollipops, the crew counting its steps down)", "school": "the music school in the wood",
    "scribe": "the sunken archives, librarians", "springs": "the peppermint geysers. B. Damp is shot into the sky on a chair and comes down somewhere", "survey": "the Geyser Survey: professors who measure the same thing every 13 seconds",
    "watch": "the observatory", "wax": "the candle makers, who keep a light for every lost ship", "works": "the Confectionery Works in the clouds",
}


def english() -> dict[str, str]:
    return load("en_us")


def load(code: str) -> dict[str, str]:
    with open(os.path.join(LANG, code + ".json"), encoding="utf-8") as f:
        return json.load(f)


class Unit:
    """One text to translate, for one key or for several that say the same."""

    def __init__(self, kind: str, hint: str, text: str, keys: list[str]):
        self.kind, self.hint, self.text, self.keys, self.number = kind, hint, text, keys, 0


def number_last(key: str) -> tuple:
    """For sorting: page 10 comes after page 9."""
    return tuple((0, int(p), "") if p.isdigit() else (1, 0, p) for p in re.split(r"[._]", key))


def units() -> list[tuple[str, list[Unit]]]:
    """The files of an export with what goes into each. Everything has to turn up exactly once."""
    texts = english()
    left = dict(texts)
    files: list[tuple[str, list[Unit]]] = []
    seen: dict[tuple[str, str], Unit] = {}

    def take(kind: str, pattern: str, hint=lambda key: "", order=number_last) -> list[Unit]:
        out = []
        for key in sorted((k for k in left if re.fullmatch(pattern, k)), key=order):
            text = left.pop(key)
            same = seen.get((kind if kind == "pet" else "", text))
            if same and text:
                same.keys.append(key)
                continue
            unit = Unit(kind, hint(key), text, [key])
            seen[kind if kind == "pet" else "", text] = unit
            out.append(unit)
        return out

    tail = lambda key: key.replace(f".{NS}", "", 1)  # noqa: E731
    f = NS
    for key in [k for k in left if re.fullmatch(rf"music\.{f}\..*_({'|'.join(HOURS)})", k) and left[k].endswith(")")]:
        title, hour = left[key].rsplit(" (", 1)             # the four hours of a piece: its title and a word
        if title == texts[key[:-len(hour)]]:
            left.pop(key)
        else:
            left[key] = title
    for key in [k for k in left if k.startswith(f"jukebox_song.{f}.")]:
        left.pop(key)
    for key in [k for k in left if k.startswith(f"chat.{f}.croupier.")]:
        left[key] = left[key].split("> ", 1)[1]
    hours = [Unit("music", "", f"({h.capitalize()})", ["+" + h]) for h in ("morning", "day", "evening", "night")]
    pieces = [Unit("music", "", t, [f"+disc.{k}"]) for k, t in records(texts).items() if t not in set(texts[k2] for k2 in texts if k2.startswith("music."))]

    # the hints of names: only where the name alone does not tell what it is
    files.append(("1_names", take("biome", rf"biome\.{f}\..*") + take("entity", rf"entity\.{f}\..*") + take("block", rf"block\.{f}\.\w+") + take("block", rf"block\.{f}\..*", tail)
                  + take("item", rf"item\.{f}\.(?!\w*spawn_egg)[\w]+(\.\w+)?", lambda k: tail(k) if k.count(".") > 2 else "") + take("egg", rf"item\.{f}\.\w*spawn_egg")
                  + take("effect", rf"(effect|enchantment|fluid_type|dimension|structure|itemGroup|container|item\.minecraft)\..*|itemGroup\.{f}", tail)))
    files.append(("2_sounds", take("subtitles", r"subtitles\..*", lambda k: tail(k).split(".", 1)[1]) + take("music", rf"music\.{f}\.\w+", tail) + pieces + hours))
    files.append(("3_play", take("message", rf"message\.{f}\..*", tail) + take("clock", rf"{f}\.clock\..*", lambda k: k.split(".", 1)[1])
                  + take("world", rf"{f}\.(blizzard|ice_bound|keeper|king|liberation|seal|spark)\..*", lambda k: k.split(".", 1)[1]) + take("advancement", rf"advancement\.{f}\..*", tail)
                  + take("skill", rf"skill\.{f}\..*", tail) + take("raid", rf"raid\.{f}\..*", tail) + take("range", rf"(range|fair)\.{f}\..*", tail)
                  + take("tale", rf"(lore|tooltip|death\.attack\.freeze|neoforge.*)\.{f}.*", tail) + take("command", rf"command\.{f}\..*", tail)))
    files.append(("4_people", take("elf", rf"{f}\.elf\..*", lambda k: k.split(".", 1)[1]) + take("nettie", rf"{f}\.nettie\..*", lambda k: k.split(".", 1)[1])
                  + take("santa", rf"{f}\.santa\..*", lambda k: k.split(".", 1)[1]) + take("croupier", rf"chat\.{f}\.croupier\..*") + take("epitaph", rf"epitaph\.{f}\..*")))
    files.append(("5_gifts", take("joke", rf"gift\.{f}\.joke\..*", lambda k: tail(k)[5:], lambda k: (int(k.split(".")[3]), k.endswith("answer"))) + take("fortune", rf"gift\.{f}\.fortune.*") + take("pet", rf"gift\.{f}\.pet\..*")
                  + take("letter", rf"gift\.{f}\.letter\..*\..*", lambda k: tail(k)[12:]) + take("tune", rf"gift\.{f}\.tune\..*") + take("gift", rf"gift\.{f}\..*", lambda k: tail(k)[5:])))
    page = lambda k: (k.split(".")[2], {"title": -2, "author": -1}.get(k.split(".")[3], 0) or int(k.split(".")[3]))  # noqa: E731
    books = take("book", rf"book\.{f}\..*", lambda k: tail(k)[5:], page)
    half = next(k for k, u in enumerate(books) if u.keys[0].split(".")[2] >= "keepers")
    files += [("6_books_a", books[:half]), ("7_books_b", books[half:])]
    boards: dict[str, list[str]] = {}
    for key in [k for k in left if k.startswith(f"sign.{f}.")]:
        name, line = key[len(f"sign.{f}."):].rsplit(".", 1)
        boards.setdefault(name, [""] * 4)[int(line) - 1] = left.pop(key)
    signs = [Unit("sign", name, re.sub(r"^[ /]+|[ /]+$", "", " / ".join(lines)).replace("/  /", "/ /"), [name]) for name, lines in sorted(boards.items(), key=lambda b: number_last(b[0]))]
    cut = lambda first: next(k for k, u in enumerate(signs) if u.hint.split(".")[0] >= first)  # noqa: E731
    a, b, c = cut("gorge"), cut("harbor"), cut("praline")
    files += [("8_signs_a", signs[:a]), ("8_signs_b", signs[a:b]), ("8_signs_c", signs[b:c]), ("8_signs_d", signs[c:])]
    assert not left, sorted(left)[:20]
    count = 0
    for _, part in files:
        for unit in part:
            count += 1
            unit.number = count
    return files


def records(texts: dict[str, str]) -> dict[str, str]:
    """The records: their title without the name of the mod in front."""
    return {k.rsplit(".", 1)[1]: t.split(" - ", 1)[1] for k, t in texts.items() if k.startswith(f"jukebox_song.{NS}.")}


def back(there: dict[str, str], unit: Unit) -> str:
    """What a finished language says for this text, as its translator would have written it into the list."""
    if unit.kind == "sign":
        lines = [there.get(f"sign.{NS}.{unit.keys[0]}.{k}", "") for k in (1, 2, 3, 4)]
        return re.sub(r"^[ /]+|[ /]+$", "", " / ".join(lines)).replace("/  /", "/ /")
    key = unit.keys[0]
    if key.startswith("+disc."):
        return there[f"jukebox_song.{NS}.{key[6:]}"].split(" - ", 1)[1]
    hour = re.compile(r" ?([(\uff08][^(\uff08]*[)\uff09])$")
    if key.startswith("+"):
        return next(hour.search(t)[1] for k, t in there.items() if re.fullmatch(rf"music\.{NS}\.\w+_{key[1:]}", k) and hour.search(t))
    text = there[key]
    if key.startswith(f"chat.{NS}.croupier."):
        return text.split("> ", 1)[1]
    if unit.kind == "music" and re.fullmatch(rf"music\.{NS}\.\w+_({'|'.join(HOURS)})", key):
        return hour.sub("", text)
    return text


def export(folder: str, code: str = "en_us") -> None:
    os.makedirs(folder, exist_ok=True)
    there = None if code == "en_us" else load(code)
    for name, part in units():
        with open(os.path.join(folder, name + ".txt"), "w", encoding="utf-8", newline="\n") as f:
            kind = place = None
            for u in part:
                if u.kind != kind:
                    kind = u.kind
                    f.write(f"\n# {NOTES[kind]}\n")
                if kind == "sign" and u.hint.split(".")[0] != place:
                    place = u.hint.split(".")[0]
                    f.write(f"\n## {place}" + (f": {PLACES[place]}" if PLACES.get(place) else "") + "\n")
                if kind == "book" and u.hint.endswith(".title"):
                    f.write("\n")
                hint = f" [{u.hint}]" if u.hint else ""
                text = (back(there, u) if there else u.text).replace("\n", "\u23ce")
                f.write(f"{u.number}{hint}|{text}\n")
        print(name, len(part), "texts")


# ------------------------------------------------------------------------------------------------------------ signs
NEVER_FIRST = set("\u3002\u3001\uff0c\uff01\uff1f\uff1a\uff1b\uff09\u300d\u300f\u3011\u2026\u30fc\u3041\u3043\u3045\u3047\u3049\u3063\u3083\u3085\u3087\u30a1\u30a3\u30a5\u30a7\u30a9\u30c3\u30e3\u30e5\u30e7,.!?:;)\u201d\u2019\u00bb")
NEVER_LAST = set("\uff08\u300c\u300e\u3010(\u201c\u2018\u00ab")


def pieces_of(text: str, cjk: bool) -> list[tuple[str, str]]:
    """What a line may be put together from: a piece and what is written when the line ends after it."""
    out = []
    text = re.sub(r" (?=[\u2014\u2013!?:;\u00bb]+( |$))|(?<=[\u00ab\u2116]) ", "\u00a0", text)      # a dash or a question mark does not begin a line
    for word in text.split(" "):
        if cjk:
            run = re.findall(r"[ -~\u00a0-\u024f]+|.", word)
            glued: list[str] = []
            for bit in run:
                if glued and (bit[0] in NEVER_FIRST or glued[-1][-1] in NEVER_LAST):
                    glued[-1] += bit
                else:
                    glued.append(bit)
            out += [(bit, "") for bit in glued[:-1]] + [(glued[-1], " ")] if glued else []
        else:
            parts = word.split("~")
            out += [(p, "~") for p in parts[:-1]] + [(parts[-1], " ")]
    return out


def wrap(text: str, room: int, cjk: bool) -> list[str] | None:
    """As few lines as possible, and those as even as possible."""
    bits = pieces_of(text, cjk)
    n = len(bits)
    line = lambda i, j: "".join(b + (" " if end == " " and k < j - 1 else "") for k, (b, end) in enumerate(bits[i:j], i)) + ("-" if bits[j - 1][1] == "~" else "")  # noqa: E731
    best: list = [None] * (n + 1)
    best[n] = (0, 0, [])
    for i in range(n - 1, -1, -1):
        for j in range(i + 1, n + 1):
            said = line(i, j)
            wide = letters.width(said.replace("\u00a0", " "))
            if wide > room:
                break
            if best[j] is not None:
                cost = (best[j][0] + 1, best[j][1] + (room - wide) ** 2, [said] + best[j][2])
                if best[i] is None or cost[:2] < best[i][:2]:
                    best[i] = cost
    return [said.replace("\u00a0", " ") for said in best[0][2]] if best[0] else None


def board(text: str, blank_first: bool, cjk: bool) -> tuple[list[str], str]:
    """The four lines of a sign, and what is wrong with them."""
    lines: list[str] = []
    for part in re.split(r"\s+/\s*|\s*/\s+|^/|/$", text.strip()):  # 31/8 stays together
        made = wrap(part, SIGN, cjk) if part else [""]
        if made is None:
            word = max(re.split(r"[ ~]", part), key=letters.width)
            return ["", "", "", ""], f"the word '{word}' is {letters.width(word)} pixels wide, a board has {SIGN}"
        lines += made
    fault = f"needs {len(lines)} lines, a board has 4: {' / '.join(lines)}" if len(lines) > 4 else ""
    if blank_first and len(lines) < 4:
        lines.insert(0, "")
    return (lines + [""] * 4)[:4], fault


# ------------------------------------------------------------------------------------------------------------ and back
def slots(text: str) -> list[str]:
    out, following = [], 1
    for m in SLOT.finditer(text):
        if m[2] == "%":
            out.append("%")
        elif m[1]:
            out.append(m[1])
        else:
            out.append(str(following))
            following += 1
    return sorted(out)


def read(folder: str) -> tuple[dict[int, str], list[str]]:
    said, faults = {}, []
    for name in sorted(os.listdir(folder)):
        if not re.match(r"\d_.*\.txt$", name):
            continue
        with open(os.path.join(folder, name), encoding="utf-8-sig") as f:
            for k, line in enumerate(f, 1):
                line = line.rstrip("\r\n")
                if not line.strip() or line.startswith("#"):
                    continue
                m = re.match(r"\s*(\d+)\s*(?:\[[^\]|]*\])?\s*\|(.*)$", line)
                if not m:
                    faults.append(f"{name}, line {k} is not of the form number|text: {line[:60]}")
                elif int(m[1]) in said:
                    faults.append(f"{name}, line {k}: number {m[1]} is there twice")
                else:
                    said[int(m[1])] = m[2].strip().replace("\u23ce", "\n")
    return said, faults


LIMITS = {f"{NS}.clock.start": 80, f"{NS}.clock.stop": 80, f"{NS}.clock.wait": 172, f"{NS}.clock.year.none": 130, f"{NS}.clock.year.chosen": 140, f"{NS}.clock.year.calendar": 140,
          f"container.{NS}.winter_skills": 150, f"block.{NS}.countdown_clock": 170}


def measure(key: str, text: str, here: str) -> str:
    """What is wrong with one text, or nothing."""
    if key in LIMITS and letters.width(text) > LIMITS[key]:
        return f"{letters.width(text)} pixels wide, there is room for {LIMITS[key]}"
    if re.match(rf"book\.{NS}\.\w+\.\d+$", key):
        n = len(letters.lines(text, PAGE))
        return f"takes {n} lines, a page shows {PAGE_LINES}" if n > PAGE_LINES else ""
    if re.match(rf"(gift|message|range|fair)\.{NS}\.", key) and letters.width(text) > max(440, letters.width(here)):
        return f"{letters.width(text)} pixels wide, the line above the hotbar should stay under 440"
    if re.match(rf"gift\.{NS}\.letter\..*\.\d$", key) and letters.width(text) > 260:
        return f"{letters.width(text)} pixels wide, a line of a letter should stay under 260"
    return ""


def assemble(code: str, folder: str, only_read: bool = False) -> tuple[dict[str, str], list[str], list[str]]:
    texts, cjk = english(), code in CJK
    said, faults = read(folder)
    out: dict[str, str] = {}
    same, extra = [], {}
    known = set()
    for name, part in units():
        gone = [u.number for u in part if u.number not in said]
        if len(gone) == len(part):
            faults.append(f"{name}: nothing there yet")
        elif gone:
            faults.append(f"{name}: missing {', '.join(map(str, gone[:40]))}")
        for u in part:
            known.add(u.number)
            if u.number not in said:
                continue
            text = said[u.number]
            where = f"{u.number} [{u.hint or u.keys[0]}]"
            if not text:
                faults.append(f"{where} is empty")
            strange = sorted({c for c in text if c != "\n" and letters.letter(c) is None})
            if strange:
                faults.append(f"{where}: the game has no letter for {' '.join(strange)}")
            if slots(text) != slots(u.text):
                faults.append(f"{where}: has the gaps {slots(text)}, the English {slots(u.text)}: {text}")
            if text.count("\u00a7") != u.text.count("\u00a7"):
                faults.append(f"{where}: the marks with \u00a7 are not the same as in the English")
            if text == u.text and u.kind not in ("pet",) and len(text) > 3:
                same.append(f"{u.number}|{text}")
            if u.kind == "sign":
                lines, fault = board(text, texts[f"sign.{NS}.{u.keys[0]}.1"] == "", cjk)
                if fault:
                    faults.append(f"{where} {fault}")
                for k in range(4):
                    key = f"sign.{NS}.{u.keys[0]}.{k + 1}"
                    if key in texts:
                        out[key] = lines[k]
                    elif lines[k]:
                        faults.append(f"{where}: this board has no line {k + 1}")
                continue
            for key in u.keys:
                if key.startswith("+"):
                    extra[key[1:]] = text
                    continue
                fault = measure(key, text, texts[key])
                if fault:
                    faults.append(f"{where} {fault}")
                out[key] = text
    for number in sorted(set(said) - known):
        faults.append(f"number {number} does not exist")
    # what is made of other texts
    gap = "" if cjk else " "
    for key in texts:
        m = re.fullmatch(rf"(music\.{NS}\.\w+)_({'|'.join(HOURS)})", key)
        if m and texts[key].endswith(")") and m[1] in out and m[2] in extra:
            out[key] = out.get(key, out[m[1]]) + gap + extra[m[2]]
    for name, title in records(texts).items():
        music = next((k for k, t in texts.items() if k.startswith(f"music.{NS}.") and t == title), None)
        spoken = extra.get(f"disc.{name}") or out.get(music or "")
        if spoken and f"itemGroup.{NS}" in out:
            out[f"jukebox_song.{NS}.{name}"] = f"{out[f'itemGroup.{NS}']} - {spoken}"
    for key in texts:
        if key.startswith(f"chat.{NS}.croupier.") and key in out:
            out[key] = f"<{out.get(f'entity.{NS}.villager.fair_croupier', '')}> {out[key]}"
    return out, faults, same


def write(code: str, texts: dict[str, str]) -> None:
    with open(os.path.join(LANG, code + ".json"), "w", encoding="utf-8", newline="\n") as f:
        f.write(json.dumps(dict(sorted(texts.items())), ensure_ascii=False, indent=2) + "\n")


def build(code: str, folder: str) -> int:
    texts, faults, same = assemble(code, folder)
    for fault in faults:
        print("-", fault)
    if same:
        print(f"The same as in English, right only for names and the like: {'; '.join(same[:60])}")
    gone = [k for k in english() if k not in texts]
    print(f"{len(texts)} of {len(english())} texts, {len(faults)} faults" + (f", first missing: {', '.join(gone[:5])}" if gone else ""))
    if not gone and not faults:
        write(code, texts)
        print("written")
    return len(faults)


def check(codes: list[str]) -> int:
    here, bad = english(), 0
    for code in codes or sorted(n[:-5] for n in os.listdir(LANG) if n.endswith(".json")):
        there, faults = load(code), []
        faults += [f"lacks {k}" for k in here if k not in there] + [f"has {k} too many" for k in there if k not in here]
        for key, text in there.items():
            if key not in here:
                continue
            if slots(text) != slots(here[key]):
                faults.append(f"{key}: other gaps than the English: {text}")
            if any(c != "\n" and letters.letter(c) is None for c in text):
                faults.append(f"{key}: a letter the game does not have: {text}")
            if key.startswith("sign.") and letters.width(text) > SIGN:
                faults.append(f"{key}: {letters.width(text)} pixels, a board has {SIGN}: {text}")
            fault = measure(key, text, here[key])
            if fault:
                faults.append(f"{key} {fault}")
        print(code, len(there), "texts,", len(faults), "faults")
        for fault in faults[:20]:
            print("  -", fault)
        bad += len(faults)
    return bad


# ------------------------------------------------------------------------------------------------------------ the game's own words
WORDS = re.compile(r"entity\.minecraft\.(snow_golem|iron_golem|pillager|illager|evoker|vindicator|ravager|villager|wandering_trader|blaze|ghast|piglin|piglin_brute|zombified_piglin|slime|skeleton|stray|zombie|creeper|enderman"
                   r"|raccoon|parrot|llama|horse|goat|fox|rabbit|cat|wolf|sheep|chicken|minecart|tnt_minecart|arrow|snowball|villager\.\w+)"
                   r"|block\.minecraft\.(oak_(planks|log|leaves|slab|stairs|fence|wood)|stripped_oak_log|cobblestone_wall|stone_bricks|cracked_stone_bricks|chiseled_stone_bricks|snow|snow_block|powder_snow|ice|packed_ice|blue_ice|glass_pane|red_stained_glass"
                   r"|light_blue_wool|cauldron|water_cauldron|lantern|soul_lantern|campfire|chest|trapped_chest|barrel|bookshelf|chiseled_bookshelf|lectern|jukebox|note_block|bell|candle|red_candle|cake|carved_pumpkin|deepslate|deepslate_iron_ore|iron_ore|iron_block|iron_bars|glowstone"
                   r"|moss_block|moss_carpet|vine|short_grass|fern|tall_grass|mushroom_stem|red_mushroom_block|target|lever|tripwire_hook|rail|powered_rail|dirt_path|farmland|spawner|item_frame|red_banner|red_carpet|decorated_pot|amethyst_cluster|budding_amethyst|tube_coral_block|tube_coral_fan|beacon|sweet_berry_bush|bamboo|sea_lantern|pearlescent_froglight|terracotta|crafting_table|smithing_table|brewing_stand)"
                   r"|item\.minecraft\.(written_book|music_disc_cat|spyglass|compass|recovery_compass|lodestone_compass|clock|filled_map|map|flint_and_steel|emerald|diamond|amethyst_shard|iron_ingot|gold_nugget|netherite_upgrade_smithing_template|smithing_template(\.\w+)*|iron_(helmet|chestplate|leggings|boots|sword|pickaxe|axe|shovel)|leather_(helmet|chestplate|leggings|boots)|bow|crossbow|trident|shield|elytra|saddle|lead|name_tag"
                   r"|water_bucket|lava_bucket|bucket|glass_bottle|potion|splash_potion|lingering_potion|tipped_arrow|(potion|splash_potion|lingering_potion|tipped_arrow)\.effect\.(swiftness|water|healing)|cookie|sugar|honey_bottle|golden_apple|sweet_berries|firework_rocket|firework_star|\w*(pig|zombie|snow_golem|blaze|piglin_brute|cat)_spawn_egg|goat_horn|totem_of_undying|ender_eye|blaze_powder|string|stick|wind_charge|fire_charge|bundle)"
                   r"|enchantment\.minecraft\.(silk_touch|fire_aspect|frost_walker|feather_falling|looting|efficiency)|effect\.minecraft\.(regeneration|fire_resistance|speed|slowness|night_vision|resistance|slow_falling|haste|hero_of_the_village)"
                   r"|event\.minecraft\.raid.*|biome\.minecraft\.(ice_spikes|snowy_plains|meadow|cherry_grove|deep_dark|badlands|eroded_badlands|windswept_hills|grove|snowy_slopes|frozen_peaks|old_growth_spruce_taiga)"
                   r"|advancements\.(story\.(root|mine_diamond|enter_the_nether|lava_bucket|cure_zombie_villager)|nether\.(root|return_to_sender)|end\.(root|kill_dragon)|adventure\.(root|sniper_duel|kill_a_mob))\.(title|description)"
                   r"|subtitles\.(entity\.(zombie|blaze|iron_golem|slime|villager|horse|skeleton|cat|witch)\.\w+|block\.(chest|bell|beacon|note_block|sweet_berry_bush|piston|fire)\.?\w*)"
                   r"|key\.(sneak|jump|inventory|use|attack|sprint)|gui\.(yes|no|done)|options\.showSubtitles|container\.(crafting|inventory|enchant)|book\.(byAuthor|generation\.[01])|commands\.(weather|time)\.set.*|gameMode\.\w+|death\.attack\.(freeze|fall|mob)|record\.nowPlaying|sleep\.\w+|dimension\.minecraft\.\w+|flat_world_preset\.minecraft\.\w+|instrument\.minecraft\.ponder_goat_horn")


def game(code: str) -> dict[str, str]:
    """The texts of Minecraft itself. English lies in the jar, the others among the downloads."""
    if code != "en_us":
        return json.loads(letters.asset(f"minecraft/lang/{code}.json"))
    with letters.jar() as z:
        return json.loads(z.read("assets/minecraft/lang/en_us.json"))


def words(code: str, folder: str) -> None:
    here, there = game("en_us"), game(code)
    os.makedirs(folder, exist_ok=True)
    kept = [f"{here[k]} = {there[k]}" for k in here if WORDS.fullmatch(k) and k in there]
    with open(os.path.join(folder, "words.txt"), "w", encoding="utf-8", newline="\n") as f:
        f.write(f"# How Minecraft itself calls things ({there.get('language.name')}, {there.get('language.region')})\n" + "\n".join(dict.fromkeys(kept)) + "\n")
    print(len(kept), "words of the game")


if __name__ == "__main__":
    sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding="utf-8")
    what, rest = sys.argv[1], sys.argv[2:]
    result = {"export": lambda: export(*rest), "words": lambda: words(*rest), "build": lambda: build(*rest), "check": lambda: check(rest)}[what]()
    sys.exit(1 if result else 0)
