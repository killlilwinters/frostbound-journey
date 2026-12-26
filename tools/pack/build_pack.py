"""Builds the mod pack, in two shapes:

    Frostbound-<version>.mrpack   for launchers that install packs by themselves (HMCL, Prism Launcher, the Modrinth App)
    Frostbound-<version>.zip      a ready game folder for the normal Minecraft launcher, with a note on what to do

    python tools/pack/build_pack.py

The first file only lists everybody else's work with its official download address. The second one carries the mods, unchanged and with their
licenses, because somebody without such a launcher would have to collect them one by one. Sildur's shaders are never inside: their license forbids it.
"""
import hashlib
import json
import pathlib
import re
import urllib.request
import zipfile

ROOT = pathlib.Path(__file__).resolve().parents[2]
HERE = pathlib.Path(__file__).resolve().parent
OUT = ROOT / "build" / "pack"
API = "https://api.modrinth.com/v2/version/"

# Modrinth version id, folder, who needs it (client, dedicated server), license.
# Exactly the versions the mod was tested with. The first two and Distant Horizons: the same ids as in gradle.properties.
FILES = [
    ("geckolib", "mods", "required", "required", "MIT, https://github.com/bernie-g/geckolib"),
    ("terrablender", "mods", "required", "required", "LGPL 3.0, https://github.com/Glitchfiend/TerraBlender"),
    ("dlZOrj9H", "mods", "required", "unsupported", "PolyForm Shield 1.0.0, https://github.com/CaffeineMC/sodium"),
    ("dTgx1HLS", "mods", "required", "unsupported", "LGPL 3.0, https://github.com/IrisShaders/Iris"),
    ("distanthorizons", "mods", "required", "optional", "LGPL 3.0, https://gitlab.com/distant-horizons-team/distant-horizons"),
    ("ZQJe6Mwe", "shaderpacks", "required", "unsupported", None),  # Sildur's 2.03 High
    ("XjCc6uJn", "shaderpacks", "required", "unsupported", None),  # Sildur's 2.03 Extreme-VL
]

# Joining a friend's world through Steam. Repaired by us, see e4steam_fix/README.md, so it cannot be fetched from its author.
E4STEAM = OUT / "e4steam" / "e4steam-neoforge-mc26.4-26.4.1-v0.3.10-frostbound.jar"
E4STEAM_LICENSE = "Apache 2.0, https://github.com/Kamilhik/e4steam (changed by us, see META-INF/CHANGED-BY-FROSTBOUND.txt inside)"


def properties():
    text = (ROOT / "gradle.properties").read_text(encoding="utf-8")
    return dict(re.findall(r"^(\w+)=(.*?)\s*$", text, re.M))


def fetch(url):
    ask = urllib.request.Request(url, headers={"User-Agent": "generic-client/1.0"})
    for left in (3, 2, 1, 0):
        try:
            with urllib.request.urlopen(ask, timeout=60) as answer:
                return answer.read()
        except OSError:
            if not left:
                raise


def look_up(version):
    found = json.loads(fetch(API + version))
    return next((f for f in found["files"] if f["primary"]), found["files"][0])


def download(file):
    """The file itself, kept in build/pack/cache and checked every time."""
    kept = OUT / "cache" / file["filename"]
    if not kept.exists():
        kept.parent.mkdir(parents=True, exist_ok=True)
        kept.write_bytes(fetch(file["url"]))
    data = kept.read_bytes()
    if hashlib.sha512(data).hexdigest() != file["hashes"]["sha512"]:
        kept.unlink()
        raise SystemExit(f"{file['filename']} does not match its checksum: run this again")
    return data


def main():
    props = properties()
    version = props["mod_version"]
    jar = ROOT / "build" / "libs" / f"{props['mod_id']}-{version}.jar"
    for needed in (jar, E4STEAM):
        if not needed.exists():
            raise SystemExit(f"{needed} is missing, see tools/pack/README.md")

    listed, carried, credits = [], [], []
    for name, folder, client, server, license_text in FILES:
        file = look_up(props.get(name + "_version_id", name))
        listed.append({
            "path": f"{folder}/{file['filename']}",
            "hashes": {k: file["hashes"][k] for k in ("sha1", "sha512")},
            "env": {"client": client, "server": server},
            "downloads": [file["url"]],
            "fileSize": file["size"],
        })
        if license_text:
            carried.append((f"{folder}/{file['filename']}", download(file)))
            credits.append(f"{file['filename']}\n    {license_text}\n")
        print(f"{file['size'] / 1e6:6.1f} MB  {listed[-1]['path']}")
    credits.append(f"{E4STEAM.name}\n    {E4STEAM_LICENSE}\n")

    own = [(f"mods/{jar.name}", jar), (f"mods/{E4STEAM.name}", E4STEAM)]
    settings = [(p.relative_to(HERE / "overrides").as_posix(), p) for p in sorted((HERE / "overrides").rglob("*")) if p.is_file()]

    index = {
        "formatVersion": 1,
        "game": "minecraft",
        "versionId": version,
        "name": props["mod_name"],
        "summary": "A winter journey for you and your friends",
        "files": listed,
        "dependencies": {"minecraft": props["minecraft_version"], "neoforge": props["neo_version"]},
    }
    pack = OUT / f"Frostbound-{version}.mrpack"
    with zipfile.ZipFile(pack, "w", zipfile.ZIP_DEFLATED) as target:
        target.writestr("modrinth.index.json", json.dumps(index, indent=2, ensure_ascii=False))
        for name, path in own + settings:
            target.write(path, f"overrides/{name}", zipfile.ZIP_STORED if name.endswith(".jar") else None)

    folder = OUT / f"Frostbound-{version}.zip"
    with zipfile.ZipFile(folder, "w", zipfile.ZIP_DEFLATED) as target:
        for name, path in own + settings:
            target.write(path, f"Frostbound/{name}", zipfile.ZIP_STORED if name.endswith(".jar") else None)
        for name, data in carried:
            target.writestr(f"Frostbound/{name}", data, zipfile.ZIP_STORED)
        note = (HERE / "how_to_play.txt").read_text(encoding="utf-8")
        note = note.replace("{minecraft}", props["minecraft_version"]).replace("{neoforge}", props["neo_version"])
        target.writestr("Frostbound/HOW TO PLAY.txt", note.replace("\n", "\r\n"))
        target.writestr("Frostbound/licenses/mods.txt", "The mods in this folder and their licenses\n\n" + "\n".join(credits))
        with zipfile.ZipFile(next((OUT / "cache").glob("DistantHorizons-*.jar"))) as horizons:
            target.writestr("Frostbound/licenses/LGPL-3.0.txt", horizons.read("LICENSE.LESSER.txt"))
            target.writestr("Frostbound/licenses/GPL-3.0.txt", horizons.read("LICENSE.txt"))

    for made in (pack, folder):
        print(f"{made.stat().st_size / 1e6:6.1f} MB  {made}")


if __name__ == "__main__":
    main()
