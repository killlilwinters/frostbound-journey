package dev.frostbound.party.client;

/** Ten digits on a grid of five by five, for the face of the clock, the numbers over it and its settings. */
final class DigitFont {
    static final int SIZE = 5;
    private static final String[] ROWS = {
        ".###. ..#.. ####. ####. #...# ##### .###. ##### .###. .###.",
        "#...# .##.. ....# ....# #...# #.... #.... ....# #...# #...#",
        "#...# ..#.. .###. .###. ##### ####. ####. ...#. .###. .####",
        "#...# ..#.. #.... ....# ....# ....# #...# ..#.. #...# ....#",
        ".###. .###. ##### ####. ....# ####. .###. ..#.. .###. .###."};

    static boolean on(int digit, int x, int y) { return ROWS[y].charAt(digit * 6 + x) == '#'; }

    private DigitFont() {}
}
