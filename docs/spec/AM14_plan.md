# AM14: every word in many languages

The user's words (2026-12-25): "We're going to have to translate this mod, and the default language is always going to be English. But then you're also going to make a translation for Ukrainian and prioritize that. By the way, make sure you translate into every language, fully. … just double check."

It comes after AM13 and AM13b, when no text changes any more, and before the shader pictures and the README.

## Languages

**American English** (`en_us`) stays the default and what the game falls back to. The user again, a little later: "Czech language could also be implemented. … European languages have to be implemented. … let's go South Korean as well … these are the only languages we're going
to support from Asia for now. The Americas are Spanish and United States English. … Make sure the English is United States."

| Order | Language | File |
|---|---|---|
| 1 | Ukrainian (first, and with the most care) | `uk_ua` |
| 2 | Polish, German, French, Spanish (Spain and Latin America) | `pl_pl`, `de_de`, `fr_fr`, `es_es`, `es_mx` |
| 3 | Chinese (Simplified), Japanese, Korean | `zh_cn`, `ja_jp`, `ko_kr` |
| 4 | Turkish, Swedish, Norwegian | `tr_tr`, `sv_se`, `no_no` |
| 5 | Lithuanian, Latvian, Estonian | `lt_lt`, `lv_lv`, `et_ee` |
| 6 | Czech, Slovak, Belarusian, Kazakh | `cs_cz`, `sk_sk`, `be_by`, `kk_kz` |
| 7 | Italian, Portuguese, Dutch (the large European languages nobody has named yet) | `it_it`, `pt_pt`, `nl_nl` |

The game never looks from one variant to another, so German in Austria and Switzerland, French in Canada and Switzerland, and the other Spanish of the Americas get the text of their nearest relative instead of English.

## American English first

Before anything is translated, every English text is gone over once: *color, gray, armor, harbor, traveler, meter, center, jewelry*, and also words and idioms that only the British use. A test keeps a list of British spellings out of `en_us`. Ids of blocks and items
stay as they are, so that no world breaks. The README is gone over as well.

## What "fully" means

1. **Every key.** About 3,900 texts and 18,000 words in English today (2,400 of them lines of signs), and more after AM13: blocks, items, creatures, biomes, advancements, skills, messages, subtitles, books, signs, epitaphs, discs, gift events.
2. **No English left in the code.** Whatever a player can read has a key. Answers of operator commands too.
3. **It has to fit.** A sign has four lines of about 90 pixels, a book page 14 lines of 114, buttons and the skill screen have their own widths. Measured with the game's own font for every language, wide letters included.
4. **The game's own words.** Where Minecraft has a word for a thing (chest, snow golem, Silk Touch, elytra), the translation uses that word of that language. A glossary per language holds the names of the mod (Santa's realm, the Legion, the Solstice Spark, Winter Skills …), so that a thing has one name everywhere.
5. **It is written, not converted.** Signs and books are jokes, letters and a story. Rhymes rhyme again, wordplay is replaced by wordplay, and names that mean something may be translated.
6. **Grammar.** Plural forms and cases (`%s` in the middle of a sentence) are worded so that they are right with every number and name.

## How it is checked

- A test compares every language with English: the same keys, the same `%s` and `%1$s`, no empty text, nothing left in English that should not be, no letters the font does not have.
- The widths of signs, pages and buttons are measured for all of them.
- Every language is read a second time from beginning to end by somebody who did not write it, against the English and the glossary.
- In the real game: the title screen, an item's tooltip, the skill screen, a sign, a book and the advancements in Ukrainian, one other Cyrillic or Latin language, Chinese and Japanese.

## What was built

- **American English** in all 4,803 texts, and a key for every text, operator commands and lore books included.
- **A bench for translators** (`tools/lang`): numbered lists with notes on who speaks and where, a check of gaps, letters and widths, the game's own words for comparison, and a guide with the names of things. A sign is one text; the bench breaks it into lines.
- **The languages of the table above.** Ukrainian first; every language written by one translator and read from beginning to end by another, 24 to 110 texts changed in each second reading.
- **The near relatives** are copied at build time (`generateNearRelatives`): `de_at`, `de_ch` (with ss), `fr_ca`, `fr_ch`, `es_ar`, `es_cl`, `es_ec`, `es_uy`, `es_ve`, `pt_br`, `nn_no`, `nl_be`.
- **The stories got better.** Nobody reads as closely as a translator. The eve of the solstice is December 24 and the wedding day December 25 in every book; Almond Gulch has 214 people everywhere and its dentist is a woman;
  the graveyard of the great cathedral has eight stones of its own instead of the abbey's; four people and a reindeer no longer share their names with strangers.

Not done: no native speaker has read any of it yet.

## In the open

The README gets a list of the supported languages (the table above).
