# Translating The Frostbound Journey

The mod has about 4,800 texts (2,700 different ones): names, jokes, letters, signs, gravestones, books. English (`en_us`) is where they are written. Everything
a translator needs is in numbered lists, and `pack.py` turns finished lists into `lang/<code>.json`.

```
python tools/lang/pack.py export <folder>          the English lists, 11 files
python tools/lang/pack.py words <code> <folder>    words.txt: how the game itself calls 400 things in that language
python tools/lang/pack.py build <code> <folder>    checks and measures the translated lists; writes lang/<code>.json when nothing is missing or wrong
python tools/lang/pack.py check [codes]            measures finished languages again
```

## The lists

One text per line, `number|text`. The numbers stay, the order does not matter, lines with `#` and the hint in `[...]` may be left out. A translated file has the
name of the English one (`1_names.txt` ...) and is UTF-8. The remarks in the lists say where a text is seen and who is speaking.

- `%s`, `%1$s`, `%%`: gaps that the game fills. Keep every one of them. `%s` twice in one text are filled in the order of the English; if your language needs
  the other order, write `%2$s ... %1$s`.
- `§e`, `§7§o`: colors. Keep them where they are.
- `⏎`: a line break in a book.
- Signs: 4 lines of 90 pixels, about 15 Latin or Cyrillic letters each (10 Chinese or Japanese, 11 Korean). ` / ` only where a new line has to begin; everything
  else is wrapped by the tool. A word that is wider than a sign gets a `~` where it may be hyphenated. **Shorten freely: the joke or the feeling counts, not
  every word.** If a sign does not fit, rewrite it rather than cutting it off.
- Books: a page holds 14 lines of about 19 letters. Too long: say it shorter, never drop the point of the page.
- The line above the hotbar (gifts, messages) stays under 440 pixels, about 75 letters.

To mend a finished language, let the tool write its lists again (`python tools/lang/pack.py export <folder> uk_ua`), change what is wrong and build it
from that folder. The names of things are kept in `glossary/`. The same way the other languages follow when an English text changes: its number is the same in every language.

## How it should read

1. **As if it had been written in your language.** Say each text aloud: would somebody there put it that way on a sign, in a letter, in a bill? Never follow the
   English word by word. The voice is dry, warm, a little melancholy; people understate. No exclamation marks that the English does not have.
2. **Jokes stay jokes.** Puns are replaced by puns of your own, idioms by idioms, rhymes rhyme again. A cracker joke that does not work becomes another winter
   joke that everybody there would groan at. Carols and nursery rhymes: the line everybody knows in that language.
3. **The game's own words.** Look into `words.txt` first: chest, snow golem, Silk Touch, slab, stairs, log. Capitals of block names, the way of address (formal or
   not), quotation marks and decimal style follow the game in your language. You can look up any other word of the game:
   the vanilla file is read by `pack.py words`; add a pattern of your own with
   `python tools/lang/game_words.py <code> <pattern> ...` (searches the English texts of the game and prints both languages).
4. **One name for one thing.** Decide the names below once, write them into `glossary.txt` in your folder, and use them in every list: the block in the list of names
   must have the same name in the book that mentions it.
5. **People.** Names that mean something may be translated or replaced (Hal Nougat, B. Damp, Captain Frostbeard); plain names (Marigold, Tobin, Corvin) stay or take
   the form usual in your language. A player can be anybody: avoid forms that say man or woman.
6. **Numbers.** `%s` can be 1, 2, 5 or 21. If your language changes the word after a number, turn the sentence round ("Waves left: %s").
7. **It fits a home with children** and offends nobody.
8. **Fully.** Nothing stays English except proper names that stay the same.

## What is what

| English | What it is |
|---|---|
| Aurora Star | the mod's precious ore and metal, better than netherite: raw star, ingot, block, ore. *Aurora-infused* armor is made with it. Find one strong word that also works in "Aurora Star Ingot" |
| aurora, the Aurora Light | the northern lights; the name of a lighthouse on an island |
| North Star Compass, North Star Portal | the way up to Santa's realm |
| the solstice, Solstice Spark, Eye of the Solstice, Solstice Crystal | the winter solstice, the night on which everything froze; the Spark is the only fire that opens the portal |
| Frost King | sits in Santa's chair; before that he was asleep in the cathedral under a seal with two chains |
| Arch-Deacon Corvin, the Keeper of the Seal | broke the seal without meaning to, and has held his service ever since |
| the Legion, Frost Legion, Frost Raiders, Frost-Sworn Pillagers | the King's soldiers, pillagers of the game; they live in outposts and march on villages |
| the Citadel, the Great Hall | Santa's workshop castle above the clouds |
| the Works, Confectionery Works | the chocolate factory in the clouds, reached and left by the Sky-Rail. *Foreman*: who gives the orders there. *Treasury*, *Vault*: its strongroom full of candy gold |
| Almond Gulch, the Gulch | a gold-rush town in a canyon of praline, Western in style |
| Spindle Hollow | a town that spins cotton candy |
| Cotton Candy, Floss, Cone, Rips | the candy of the fairs; loose strands of it on the ground or hanging from trees; a portion in a paper cone; torn-off shreds |
| Buried One, the Buried | a dead man who crawls out behind you, screams and goes down again |
| Lobber | a frozen dead man who throws boulders of ice |
| Rime Weaver, Rimehorn | an ice spider; a huge horned beast, a mixture of ox and goat |
| Tin Sentry, Nutcracker Golem | tin soldiers in the toy valley; a tall wooden guard that players can build |
| Gift Mimic, Tallow Mimic, Runaway Parcel | a present with teeth; the same made of candle wax; a parcel on legs |
| Frost Bolt, Frost Repeater | the shot of a repeating crossbow, and that crossbow |
| Flash Bolt | the shot of the Ice Blaze, which freezes whom it hits |
| Rimed Husk | what is left of a wall or a thing under thick rime |
| Frosted, Rimed, Snow-Dusted, Frost- | a breath of frost; thick ice; a little snow; of the cold itself. Four different words, if your language has them |
| Ornament | glass balls and other things that hang on a Christmas tree |
| Lucky Gift, Gift Block | a present that is unwrapped by breaking it, with one of hundreds of surprises |
| Marshmallow, S'more, Graham Wafer, Gumdrop, Rock Candy, Hard Candy | take the sweets that people there know best |
| Winter Skills, Warmth | a small skill tree bought with levels; how warm the player is |
| range | the archery range of Almond Gulch, three rounds: bells, rails, coyotes |

The stories of the places are told in `docs/spec/AM9_stories.md` and `docs/spec/AM10_stories.md`. Two people run through all of it: Marigold and Tobin, who were to be
married on the night of the solstice.

## Order of work

1. Read the 11 English lists from beginning to end, and the two files with the stories.
2. `words.txt`, then `glossary.txt` with every name that comes back.
3. Translate file by file. Write each file as soon as it is done.
4. `build` until it reports no faults. It also lists the texts that are the same as in English: right only for names.
5. Read everything once more from beginning to end without the English beside it. Whatever sounds translated is written anew. `build` again.

## The second reading

Somebody who did not write the translation reads it from beginning to end against the English and the glossary: meaning, tone, grammar, typing errors, jokes that
fell flat, names that differ from list to list, words that the game calls otherwise. Faults are corrected in the lists, then `build`. Good work is left alone: a
change needs a better reason than taste.
