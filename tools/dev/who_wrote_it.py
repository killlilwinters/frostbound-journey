"""Counts which AI model wrote each line of code that is in the mod today, for the table in the README.

    python tools/dev/who_wrote_it.py [revision]      (default: HEAD; the README was counted at AM14)

Every line of the .java, .py and .sh files goes to the commit it comes from (git blame, spaces ignored), and every commit
to the model that wrote it: Claude signs its commits with a Co-Authored-By line, Astra's are listed below, because Astra
does not sign and Claude committed some of its work. Files written by scripts (JSON, textures, structures) are not counted.
"""
import collections
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor

ASTRA = {"ff8945c", "080215f", "c4ebec1", "f96a9a1", "dec6bb3", "4d5096c", "95e04e7", "30f8967"}


def git(*args):
    return subprocess.run(["git", *args], capture_output=True, check=True).stdout.decode("utf-8", "replace")


def main():
    rev = sys.argv[1] if len(sys.argv) > 1 else "HEAD"
    writer, commits = {}, collections.Counter()
    for line in git("log", "--format=%H|%(trailers:key=Co-Authored-By,valueonly,separator=;)", rev).splitlines():
        commit, signed = line.split("|", 1)
        name = "Astra" if commit[:7] in ASTRA else signed.split(" <")[0] or "unsigned merge"
        writer[commit] = name
        commits[name] += 1
    files = [f for f in git("ls-tree", "-r", "--name-only", rev).splitlines() if f.endswith((".java", ".py", ".sh"))]

    def count(path):
        blame = git("blame", "-l", "-s", "-w", "--root", rev, "--", path)
        return collections.Counter(writer[line[:40]] for line in blame.splitlines())

    lines = collections.Counter()
    with ThreadPoolExecutor(3) as pool:
        for counted in pool.map(count, files):
            lines.update(counted)
    total = sum(lines.values())
    print(f"{len(files)} files, {total:,} lines")
    for name, n in commits.most_common():
        print(f"{name:20} {n:4} commits {lines[name]:8,} lines {lines[name] / total:6.1%}")


if __name__ == "__main__":
    main()
