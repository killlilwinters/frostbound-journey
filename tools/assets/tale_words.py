"""What is written in the towns of the fairy-tale lands: the signs and the books. The story behind them is in docs/spec/AM9_stories.md. tale_assets_10_12.py merges this.
A line of a sign holds about fifteen letters."""
from __future__ import annotations

SIGNS = {
    # 1. the winter post
    "post.office": ("WINTER POST", "Letters until", "four o'clock,", "love until five"),
    "post.parcels": ("PARCELS", "If it ticks,", "tell Hale.", ""),
    "post.stall_1": ("Juniper", "bites hats", "", ""),
    "post.stall_2": ("Old Duchess", "Out on the", "north route.", "Back Tuesday."),
    "post.stall_3": ("Pudding", "does not know", "he is a", "reindeer"),
    "post.foundry": ("BELLS CAST", "One for every", "driver who", "came home."),
    "post.sleigh": ("North route.", "38 invitations", "Handle as if", "made of sugar."),
    "post.kiln": ("Nine days.", "Do not open.", "Do not even", "look at it."),
    "post.milestone": ("HARBOUR  9", "MEADOW  4", "ABBEY  7", "HOME  0"),
    "post.box": ("LETTERS", "Emptied daily", "since the", "great freeze: no"),
    # 2. the feast
    "feast.table_1": ("TABLE ONE", "Harbour folk.", "Far from the", "abbey table."),
    "feast.table_2": ("TABLE TWO", "The families,", "and Aunt Ida", "near the cake"),
    "feast.table_3": ("TABLE THREE", "The abbey.", "Goose for the", "Brothers."),
    "feast.band": ("First dance:", "the Clockwork", "Waltz. Wait for", "the bride."),
    "feast.bees": ("Honey", "at the door.", "Bride upstairs:", "do NOT peek."),
    "feast.mill": ("Flour for one", "very large cake", "", "- done -"),
    "feast.presents": ("Presents here.", "Two have come", "unwrapped.", "Not by us."),
    "feast.arch": ("Marigold", "&", "Tobin", "this way"),
    "feast.hive": ("Tell the bees", "first. They", "hate to hear it", "from others."),
    # 3. the baths
    "baths.inn": ("THE WARM INN", "Booked out", "for the", "solstice"),
    "baths.rule_1": ("No boots.", "No bells.", "No business.", ""),
    "baths.rule_2": ("Hot.", "Hotter to the", "left. Ask Pell", "how he knows."),
    "baths.rule_3": ("Reserved for", "the groom", "until he stops", "shaking."),
    "baths.tea": ("Tea house", "One cup is", "polite. Two is", "conversation."),
    "baths.bonsai": ("Pines", "from 60 years.", "They remember", "who waters them"),
    "baths.towels": ("One towel", "per person,", "Captain Wrasse", ""),
    "baths.way": ("Up: the view.", "Down: the bill.", "", ""),
    # 4. the chandlers
    "wax.guild": ("CHANDLERS'", "GUILD", "Light bought,", "sold, returned"),
    "wax.vats": ("White: weddings", "Red: solstice", "Gold: somebody", "is expected"),
    "wax.bees": ("They work all", "winter. Do not", "ask them why.", ""),
    "wax.pilgrims": ("Vigil at dusk.", "Bring a name.", "", ""),
    "wax.ship_1": ("CORMORANT", "", "still burning", ""),
    "wax.ship_2": ("GOOD INTENT", "", "still burning", ""),
    "wax.ship_3": ("NORTHERN LASS", "", "still burning", ""),
    "wax.ship_4": ("PLOVER", "", "still burning", ""),
    "wax.ship_5": ("TWO SISTERS", "", "still burning", ""),
    "wax.ship_6": ("SMALL MERCY", "", "still burning", ""),
    "wax.ship_7": ("HOPEWELL", "", "still burning", ""),
    "wax.ship_8": ("LARK", "", "still burning", ""),
    "wax.ship_9": ("and for", "whoever reads", "this", ""),
    "wax.wish_1": ("For my father,", "who hates", "a fuss", ""),
    "wax.wish_2": ("Come home.", "The soup is", "fine.", ""),
    "wax.wish_3": ("For the winter", "to be only", "a winter", ""),
    # 5. the toymaker's school
    "school.workshop": ("TOYMAKER", "Mended: dolls,", "drums, hearts", "(two weeks)"),
    "school.stage": ("SOLSTICE EVE", "dress rehearsal", "of the Waltz.", "Free gloves."),
    "school.hut_1": ("Organ.", "Not after nine.", "Not before", "either, Bram."),
    "school.hut_2": ("Percussion", "We apologise.", "", ""),
    "school.hut_3": ("Glass & chimes", "Whisper.", "They answer.", ""),
    "school.players": ("TONIGHT:", "The King Who", "Laughed. With", "a real goose."),
    "school.key": ("Do not wind.", "", "(It was wound", "once.)"),
    "school.way_1": ("Hum.", "The trees", "know the rest.", ""),
    "school.way_2": ("SCHOOL", "Follow the", "wrong notes", ""),
    # 6. the quilters
    "quilt.market": ("MARKET", "Wool, buttons,", "gossip.", "Fair weights."),
    "quilt.weavers": ("WEAVERS", "Drop in.", "Bring your own", "elbows."),
    "quilt.dye": ("Red, green,", "white, blue,", "gold. Purple is", "an accident."),
    "quilt.sheep": ("They match the", "quilts. It is", "not a trick.", ""),
    "quilt.washing": ("Washing day", "was yesterday.", "It is still", "drying."),
    "quilt.frame": ("Wedding quilt.", "One patch to", "go: a bit of", "his old sail."),
    "quilt.snowman": ("Uncle Fergus", "", "(a likeness)", ""),
    "quilt.way": ("If lost, follow", "the red thread.", "If found, put", "the kettle on."),
    # 7. the librarians
    "scribe.registry": ("REGISTRY", "Births, deaths,", "weddings and", "overdue books"),
    "scribe.bindery": ("BINDERY", "We mend spines.", "Not backs.", ""),
    "scribe.camp": ("Expedition to", "find Shelf 9.", "Day 12.", "Morale: a book."),
    "scribe.cart": ("Saved:", "A to F.", "Sorry, G.", ""),
    "scribe.way_1": ("QUIET, PLEASE", "The snow is", "reading.", ""),
    "scribe.way_2": ("Fiction: left.", "Truth: right.", "They meet", "further on."),
    "scribe.way_3": ("You owe us", "one atlas.", "You know who", "you are."),
    # 8. the apothecary
    "bog.ward": ("THE WARD", "Knock, cough,", "come in.", ""),
    "bog.shop": ("THE REMEDY", "Coughs, chills,", "broken hearts", "(no refunds)"),
    "bog.racks": ("Drying.", "If you sneeze,", "sneeze that", "way."),
    "bog.ferry": ("Ring for the", "ferry. If no", "one comes, you", "are the ferry."),
    "bog.peat": ("Peat, cut", "square.", "Frogs, free.", ""),
    "bog.mushrooms": ("Teal: tea.", "Red: no.", "Spotted: we", "talk first."),
    "bog.way_1": ("Path.", "Mostly.", "", ""),
    "bog.way_2": ("The green water", "is good for you", "in glasses, not", "in boots."),
    "bog.way_3": ("Deep.", "Deeper.", "Fred.", ""),
    # 12. the night watch
    "watch.lodge": ("NIGHT SHIFT", "Day people:", "on tiptoe,", "please."),
    "watch.lens": ("Do not touch", "the glass.", "Do not breathe", "on the glass."),
    "watch.crane": ("LOAD: one", "telescope or", "two", "astronomers"),
    "watch.dog_1": ("Comet", "", "good boy", ""),
    "watch.dog_2": ("Nova", "is out with the", "expedition", ""),
    "watch.dog_3": ("Biscuit", "has already", "been fed. He", "will deny it."),
    "watch.mast": ("Wind: yes.", "Snow: yes.", "Stars: ask me", "after dark."),
    "watch.camp": ("EXPEDITION IV", "Back by noon.", "", ""),
    "watch.meridian": ("You are exactly", "here.", "", "Congratulations"),
}

# name: (title, author, pages); LoreBooks.java has the same list
LORE = {
    "post": ("The Route Book", "Postmistress Finch", [
        "20th. Thirty-eight invitations delivered, thirty-eight answers back. Thirty-seven say yes. The thirty-eighth says: \"I am not asked to things. I shall come and look.\" No name. The ink had frozen.",
        "21st. Pudding has eaten Aunt Ida's reply. We are putting her down as a yes. Last sleigh out at two with the wedding presents, Duchess in front.",
        "22nd. The sleigh is not back. The road is not where it was. Every bell in the wood rang once, at six, and I have hung out a lamp on each of them since. A post office does not close because of weather."]),
    "feast": ("Seating Plan, Fourth Version", "Mother of the Bride", [
        "Harbour folk far from the abbey table, on account of the songs. Abbey table far from the bees, on account of Brother Anselm. The Inspector and the Captain NOT together (they have asked to sit together).",
        "One place at the end for whoever wrote number thirty-eight. Nobody ought to stand about and look. If he comes, he gets soup like everybody else.",
        "Six o'clock. All seated but the groom, and that is only Tobin being Tobin. The candles have just gone quite flat, as if somebody had opened a very large door."]),
    "guests": ("Guest Book of the Warm Inn", "Many Hands", [
        "\"Splendid water.\" \"My knees say thank you.\" \"Whoever took my hat: I took yours.\" \"Slept like a stone in a warm river. M. & T. will be happy, the kettle sang.\"",
        "Solstice eve: \"One night, one person. The bath grew cold when I got in. The landlady put another blanket on my bed and did not ask why it froze.\" No signature. A thumbprint, burned into the paper by frost.",
        "Under it, in the landlady's hand: \"He left before light. He had folded the blanket.\""]),
    "candles": ("Order Book of the Guild", "Master Tallow", [
        "For the abbey: two hundred white, one gold for the bride to carry. For the harbour: nothing, they burn fish oil and are proud of it.",
        "Later, in another ink: For the harbour: nine great ones, to stand in a ring. No charge. Never a charge. We take turns with the matches, day and night.",
        "The thing with wax is that it goes on being warm for a while after the flame. We have decided to believe that about ships as well."]),
    "waltz": ("Notes on a Music Box", "Bram, Toymaker", [
        "Commissioned by the whole valley for M. & T. Walnut, brass, forty-one teeth. It is to play their waltz, the one he hums when he thinks nobody hears.",
        "Tooth nineteen will not stay in tune. It always comes out a little sad. The children say to leave it, it sounds as if somebody were waiting for the next note.",
        "Done but for the lid. On the inside of it goes: WIND ME WHEN HE IS LATE."]),
    "quilt": ("Minutes of the Quilting Circle", "Secretary: Ida", [
        "Present: eleven, and the cat. Resolved: every house gives one patch. The harbour sent a flag, the abbey a curtain, the astronomer a sock with stars on it. Washed twice.",
        "A stranger stood at the window all evening in the snow. Nell asked him in. He said he had nothing to give. Nell said that was no hurry. He left a square of something blue and very cold on the sill.",
        "Missing now: only a piece of Tobin's old sail, for the middle. Resolved: the blue square goes in as well. One does not leave a person out of a quilt."]),
    "registry": ("The Register, Open Page", "The Registrar", [
        "MARRIAGES. Marigold, of the Meadow, beekeeper's daughter. Tobin, of the Harbour, first mate. Witnesses: the valley.",
        "Date:",
        "(The rest of the line is empty. The pen lies in the fold. Somebody has written, very small, at the foot of the page: \"We are keeping it open.\")"]),
    "bills": ("Bills, Paid and Otherwise", "The Apothecary", [
        "Marigold: one cold, three days before the wedding. Hearth sage, glacier mint, bed. Paid in honey. Overpaid in honey.",
        "Old Pell: one toe. The Brothers: nineteen stomachs, after the goose. Captain Wrasse: something he will not name, treated with a stern look.",
        "A tall gentleman, after dark. No pulse to speak of, hands like well water. I asked where it hurt. He thought about it so long that the tea froze. \"Everywhere that is not cold,\" he said. I had nothing on the shelf for that. I wish I had."]),
}
