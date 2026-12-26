"""Repairs e4steam 0.3.10 for NeoForge on Minecraft 26.4.1, where the released file keeps every world from opening.

    python tools/pack/e4steam_fix/make.py <released jar> <folder with the two compiled classes> <new jar>

What changes: the three hooks on /ban, /banlist and /pardon go (they give those commands a check that Minecraft 26.4.1 refuses), and the two
classes of neoforge.patch take the place of the old ones. Everything else is copied byte by byte. e4steam is under the Apache License 2.0, which
allows this as long as the change is stated; that is what META-INF/CHANGED-BY-FROSTBOUND.txt is for.
"""
import json
import pathlib
import sys
import zipfile

HOOKS = ("BanListCommandsMixin", "BanPlayerCommandsMixin", "PardonCommandMixin")
NOTICE = """This is e4steam 0.3.10 by Kamilchik (https://github.com/Kamilhik/e4steam, Apache License 2.0),
changed for the mod pack of The Frostbound Journey on 2026-12-26 so that worlds open on NeoForge with Minecraft 26.4.1:
- e4steam.mixins.json: without BanListCommandsMixin, BanPlayerCommandsMixin and PardonCommandMixin
- CommandPermissionCompat, E4steamClient: the /e4steam command asks whether you are the host when it runs
This is not an official e4steam release. Please do not report its problems to the author of e4steam.
"""


def main(old, classes, new):
    classes = pathlib.Path(classes)
    fresh = {p.relative_to(classes).as_posix(): p.read_bytes() for p in classes.rglob("*.class")}
    fresh_outer = {n[:-len(".class")] for n in fresh if "$" not in n}
    with zipfile.ZipFile(old) as source, zipfile.ZipFile(new, "w", zipfile.ZIP_DEFLATED) as target:
        for item in source.infolist():
            data = source.read(item)
            if item.filename.endswith(".class") and item.filename[:-len(".class")].split("$")[0] in fresh_outer:
                continue
            if item.filename == "e4steam.mixins.json":
                config = json.loads(data)
                config["client"] = [name for name in config["client"] if name not in HOOKS]
                data = json.dumps(config, indent=2).encode()
            target.writestr(item, data)
        for name, data in sorted(fresh.items()):
            target.writestr(name, data)
        target.writestr("META-INF/CHANGED-BY-FROSTBOUND.txt", NOTICE)


if __name__ == "__main__":
    main(*sys.argv[1:4])
