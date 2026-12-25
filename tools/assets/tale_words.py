"""What is written in the towns of the fairy-tale lands: the signs and the books. The story behind them is in docs/spec/AM9_stories.md. tale_assets_10_12.py merges this.
A line of a sign holds about fifteen letters."""
from __future__ import annotations

SIGNS = {
    # 1. the winter post
    "post.office": ("WINTER POST", "Letters until", "four o'clock,", "love until five"),
    "post.parcels": ("PARCELS", "If it ticks,", "tell Hale.", ""),
    "post.stall_1": ("Truffle", "bites hats", "", ""),
    "post.stall_2": ("Old Duchess", "Out on the", "north route.", "Back Tuesday."),
    "post.stall_3": ("Pudding", "does not know", "he is a", "reindeer"),
    "post.foundry": ("BELLS CAST", "One for every", "driver who", "came home."),
    "post.sleigh": ("North route.", "38 invitations", "Handle as if", "made of sugar."),
    "post.kiln": ("Nine days.", "Do not open.", "Do not even", "look at it."),
    "post.milestone": ("HARBOR  9", "MEADOW  4", "ABBEY  7", "HOME  0"),
    "post.box": ("LETTERS", "Emptied daily", "since the", "great freeze: no"),
    # 2. the feast
    "feast.table_1": ("TABLE ONE", "Harbor folk.", "Far from the", "abbey table."),
    "feast.table_2": ("TABLE TWO", "The families,", "and Aunt Ida", "near the cake"),
    "feast.table_3": ("TABLE THREE", "The abbey.", "Goose for the", "Brothers."),
    "feast.band": ("First dance:", "the Clockwork", "Waltz. Wait for", "the bride."),
    "feast.bees": ("Honey", "at the door.", "Bride upstairs:", "do NOT peek."),
    "feast.mill": ("Flour for one", "very large cake", "", "- done -"),
    "feast.presents": ("Presents here.", "Two have come", "unwrapped.", "Not by us."),
    "feast.arch": ("Marigold", "&", "Tobin", "this way"),
    "feast.hive": ("Tell the bees", "first. They", "hate to hear it", "from others."),
    # 3. the baths
    "baths.inn": ("THE WARM INN", "Booked up", "for the", "solstice"),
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
    "school.hut_2": ("Percussion", "We apologize.", "", ""),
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
    # ---- the abbey: what became of the Spark, in the words of those who were there
    "eye": ("How to Find What Is Lost", "The Night Astronomer", [
        "Every star that falls remembers the fire it was lit from. Take a raw one, and rub it with the powder of a blaze that burns cold, such as one finds in the frozen furnaces under the world. It opens. I do not like to say like an eye.",
        "Throw it. It rises, looks about, and hurries off toward the Solstice Spark, and leaves a track of all colors behind it. Mine went over the hills to the great abbey, sank into the ground there and would not come up. I would like to know what it saw."]),
    "corvin_1": ("Sermons for the Longest Night", "Arch-Deacon Corvin", [
        "First year. At dusk the house above lent us its Spark, as it has every longest night since the abbey stood. I carried it up the nave in my bare hands. Every door in the valley opened at once, and people I had never met wished me a good winter.",
        "Twelfth year. Four thousand candles were lit from it tonight. I stood by and counted, and it did not so much as flicker. But I ask you, brothers: has anyone ever seen a purse that was open to everybody and stayed full?",
        "Thirty-first year. I have had the west door made narrower. One at a time is quite enough."]),
    "corvin_2": ("An Account of the Light", "Arch-Deacon Corvin", [
        "Thirty-eighth year. I measure it every night now, with a string and a candle end. It has grown smaller. The sexton says my string has stretched. The sexton cannot count.",
        "Thirty-ninth year. I did not send it back. I wrote to the house that it had gone out. It hangs over the altar behind a curtain, and nobody knows but me. It is very beautiful when nobody else is looking.",
        "A light that everyone may take belongs to nobody. I have kept it for forty years. Who would say that it is not mine?"]),
    "corvin_3": ("The Last Entry", "Arch-Deacon Corvin", [
        "He sat in the last row and stayed when the others went home. He asked me what I was afraid of. Nobody has asked me that since I was a boy.",
        "He can make a thing so that it never burns down and never leaves. I told him my wish: that nobody shall walk out of my church again, and that no candle in it shall grow shorter. In return he would borrow the Spark, only for as long as it takes to open a door.",
        "The door is open. I hear them coming down the stairs of the sky, thousands of them, and it is so quiet in here. The candles have stopped, every one. Nobody is leaving. He has kept his word. He has kept every word of it."]),
    "sexton": ("The Sexton's Diary", "The Last Sexton", [
        "I was outside the wall for firewood, or I would be standing there with the rest. The bell struck once. Something white came out of the west door as fast as a dog runs, and it did not stop at anybody.",
        "I have spoken to them all: the cows, the peddler, the little ones on the road. They are not dead. They are only very cold, and they are waiting. My fire does not reach them. No fire will, as long as that thing over the altar is locked up.",
        "Two chains hold it, one from each tower, and each grows out of a heart of ice where a bell should hang. He kneels before it and does not know that he is cold. If you go in, watch out for the stone mourners. I dusted them for thirty years. There are more of them now."]),
    "stone": ("Day Book of the Masons' Lodge", "Osric Mason", [
        "Monday: the tannery, eleven cartloads. Tuesday: the school, nineteen, and the bell of it for nothing. He pays well and never bargains. He says the light deserves a taller house. We say yes, sir.",
        "Took down Widow Ansel's today. Six loads. She stood by with her soup pot and gave us each a bowl. She asked where the hearthstone would go. North tower, I said, high up, with a fine view. She said that was nice for the stone.",
        "There is nobody left to buy from. The towers are done, and one can see them from the sea. I walked home through the town tonight and did not meet a wall. I would like to put one back. Only one. I have kept a doorstep behind the shed."]),
    "emberly": ("Solstice, After Supper", "Sister Emberly", [
        "Half the wedding is still in church. The Arch-Deacon preaches longer every year, and the soup will not wait. From the refectory I can see the west door. It is lit up blue. We never had blue glass there.",
        "They are running down the road now. They run well, and then they do not. I have filled a bowl for whoever gets as far as the table. If you read this, it is still warm in the middle, I am nearly sure of it. Sit down. You must be"]),
    "post": ("The Route Book", "Postmistress Finch", [
        "24th. Thirty-eight invitations delivered, thirty-eight answers back. Thirty-seven say yes. The thirty-eighth says: \"I am not asked to things. I shall come and look.\" No name. The ink had frozen.",
        "25th. Pudding has eaten Aunt Ida's reply. We are putting her down as a yes. Last sleigh out at two with the wedding presents, Duchess in front.",
        "26th. The sleigh is not back. The road is not where it was. Every bell in the wood rang once, at six, and I have hung out a lamp on each of them since. A post office does not close because of weather."]),
    "feast": ("Seating Plan, Fourth Version", "Mother of the Bride", [
        "Harbor folk far from the abbey table, on account of the songs. Abbey table far from the bees, on account of Brother Fenwick. The Inspector and the Captain NOT together (they have asked to sit together).",
        "One place at the end for whoever wrote number thirty-eight. Nobody ought to stand around and look. If he comes, he gets soup like everybody else.",
        "Six o'clock. All seated but the groom, and that is only Tobin being Tobin. The candles have just gone quite flat, as if somebody had opened a very large door."]),
    "guests": ("Guest Book of the Warm Inn", "Many Hands", [
        "\"Splendid water.\" \"My knees say thank you.\" \"Whoever took my hat: I took yours.\" \"Slept like a stone in a warm river. M. & T. will be happy, the kettle sang.\"",
        "Solstice eve: \"One night, one person. The bath grew cold when I got in. The landlady put another blanket on my bed and did not ask why it froze.\" No signature. A thumbprint, burned into the paper by frost.",
        "Under it, in the landlady's hand: \"He left before light. He had folded the blanket.\""]),
    "candles": ("Order Book of the Guild", "Master Tallow", [
        "For the abbey: two hundred white, one gold for the bride to carry. For the harbor: nothing, they burn fish oil and are proud of it.",
        "Later, in another ink: For the harbor: nine great ones, to stand in a ring. No charge. Never a charge. We take turns with the matches, day and night.",
        "The thing with wax is that it goes on being warm for a while after the flame. We have decided to believe that about ships as well."]),
    "waltz": ("Notes on a Music Box", "Bram, Toymaker", [
        "Commissioned by the whole valley for M. & T. Walnut, brass, forty-one teeth. It is to play their waltz, the one he hums when he thinks nobody hears.",
        "Tooth nineteen will not stay in tune. It always comes out a little sad. The children say to leave it, it sounds as if somebody were waiting for the next note.",
        "Done but for the lid. On the inside of it goes: WIND ME WHEN HE IS LATE."]),
    "quilt": ("Minutes of the Quilting Circle", "Secretary: Ida", [
        "Present: eleven, and the cat. Resolved: every house gives one patch. The harbor sent a flag, the abbey a curtain, the astronomer a sock with stars on it. Washed twice.",
        "A stranger stood at the window all evening in the snow. Berta asked him in. He said he had nothing to give. Berta said that was no hurry. He left a square of something blue and very cold on the sill.",
        "Missing now: only a piece of Tobin's old sail, for the middle. Resolved: the blue square goes in as well. One does not leave a person out of a quilt."]),
    "registry": ("The Register, Open Page", "The Registrar", [
        "MARRIAGES. Marigold, of the Meadow, beekeeper's daughter. Tobin, of the Harbor, first mate. Witnesses: the valley.",
        "Date:",
        "(The rest of the line is empty. The pen lies in the fold. Somebody has written, very small, at the foot of the page: \"We are keeping it open.\")"]),
    "bills": ("Bills, Paid and Otherwise", "The Apothecary", [
        "Marigold: one cold, three days before the wedding. Hearth sage, glacier mint, bed. Paid in honey. Overpaid in honey.",
        "Old Pell: one toe. The Brothers: nineteen stomachs, after the goose. Captain Wrasse: something he will not name, treated with a stern look.",
        "A tall gentleman, after dark. No pulse to speak of, hands like well water. I asked where it hurt. He thought about it so long that the tea froze. \"Everywhere that is not cold,\" he said. I had nothing on the shelf for that. I wish I had."]),
}
