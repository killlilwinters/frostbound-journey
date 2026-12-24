"""What is written in the sweet lands: signs and books. The story behind them is in docs/spec/AM10_stories.md. sweet_assets.py merges this.
A line of a sign holds about fifteen letters."""
from __future__ import annotations

SIGNS = {
    # 1. the chocolate valley
    "cocoa.dock_1": ("TASTING DOCK", "One mug, one", "opinion. Write", "it down."),
    "cocoa.dock_2": ("Today: dark,", "a little proud,", "notes of pine", ""),
    "cocoa.dock_3": ("Please do not", "swim before", "the noon", "tasting."),
    "cocoa.dock_4": ("Bring your own", "marshmallow", "or fish one", "out yourself"),
    "cocoa.dock_5": ("Mugs go back", "in the barrel.", "We count them.", "(41 of 60)"),
    "cocoa.cart": ("Axle broke.", "Gone for a new", "one. The sugar", "is counted!"),
    "cocoa.angler": ("Caught so far:", "9 marshmallows", "1 boot", ""),
    "cocoa.nursery": ("NURSERY", "Three winters", "from tuft to", "lick. Patience."),
    "cocoa.felled": ("Do not lick", "the timber.", "", "(Olle.)"),
    "landing.house": ("TASTING HOUSE", "Noon, daily.", "Opinions are", "free."),
    "landing.sample_1": ("The good year.", "Do not open.", "Smelling is", "allowed."),
    "landing.sample_2": ("Eve of the", "solstice. Fine", "until four", "o'clock."),
    "landing.wharf": ("FERRY", "One mug a head,", "horses two.", "Jory rows."),
    "landing.ferry": ("Everybody was", "pointing up. I", "went to look.", "Jory"),
    "landing.bell": ("Ring twice for", "the ferry. No", "ferry? Then it", "is half way."),
    "landing.wait": ("WAITING ROOM", "Average wait:", "one mug", ""),
    "landing.mill": ("DO NOT STOP", "THE WHEEL.", "It only starts", "with swearing."),
    "landing.mug": ("GREAT MUG", "Solstice night", "only. One straw", "per person."),
    "landing.leak": ("Last year's", "mug. We do not", "talk about", "last year."),
    "landing.cooper": ("TAM STAVE", "Casks, tubs,", "one very large", "mug a year"),
    "landing.store": ("COCOA", "Sacks left:", "enough for one", "long winter"),
    "landing.beans": ("Turn at ten.", "Turn at four.", "Whoever eats", "one, turns."),
    "landing.boats": ("Barge No. 3.", "Ready by spring", "(which one, he", "will not say)"),
    "landing.bed_1": ("Sown this year", "for this year's", "children.", "Wick"),
    "landing.bed_2": ("SECOND WINTER", "All stalk, no", "manners", ""),
    "landing.bed_3": ("THIRD WINTER", "Ripe on the", "solstice, not", "one day sooner"),
    "landing.bed_4": ("MOTHER PLANTS", "Never pick", "these. They are", "older than you"),
    "landing.gauge_1": ("RIVER", "I mark it every", "evening.", "Pim, 8"),
    "landing.gauge_2": ("Tonight it is", "under the post.", "I have told a", "grown-up. Pim"),
    "landing.gate": ("SWEETWATER", "LANDING", "Wipe your", "boots"),
    "landing.leave": ("Leaving? Have", "you had a mug?", "Then have", "another."),
    **{f"landing.way_{to}": ("SWEETWATER", "LANDING", f"Keep {to}.", "Mugs are there.") for to in ("north", "south", "west", "east")},
}

# name: (title, author, pages); LoreBooks.java has the same list
LORE = {
    "taster": ("The Taster's Notebook", "Ottoline Fenn", [
        "Ninth: dark, round, a little pine. Good. Tenth: the same, with a thread of orange, so they are baking up there. Very good. Eleventh: Jory fell in. Notes of boot. Twelfth: excellent. I had a second mug to be sure, and a third to be fair.",
        "Eve of the solstice, noon: the best I have ever written down. Four o'clock: I went back for my spoon and tried it once more. It tastes of nothing. It is still warm and still brown, and nobody is at home in it. I have never had to write that word before.",
        "Bru says somebody has let the fire go out upstairs. We have packed sandwiches and are all going to look. I leave the book open. The last lines are for whoever comes by: dip a mug, take your time, and write what you taste.\n\n................\n\n................"]),
}


def lang() -> dict[str, str]:
    return {f"sign.frostbound.{key}.{k + 1}": line for key, lines in SIGNS.items() for k, line in enumerate(lines)}
