"""Winter clothes and armor, drawn pixel by pixel: the icon in the hand and the layer on the body of each piece, side by side so that both stay the same thing.

Every letter in the pictures below is one tone. The worn layers are laid out as the game reads them (64 x 32):
  a head is a strip of right side, front, left side and back, 8 pixels each, with the top above the front; the same again 32 pixels to the right is a second shell half a
  pixel further out, and the brims, tassels and pom-poms lie there so that they stand proud of the hat;
  a body is a strip of right side (4), front (8), left side (4) and back (8); an arm or a leg is outside, front, inside and back, 4 each, and the other arm or leg is its mirror.
The front of a hat ends above the fifth row, where the eyes are.
"""
from __future__ import annotations

from PIL import Image


def tones(letters: str, colors: str) -> dict[str, tuple[int, int, int, int]]:
    return {letter: (*bytes.fromhex(color), 255) for letter, color in zip(letters, colors.split(), strict=True)}


RED = "5a1014 7f191d a3262a bd3a3a d4605a"
GREEN = "0f3a1c 1c5a2b 2c7a3a 43974a 6bb465"
BLUE = "1a2c58 27457f 3560a2 4c7ec0 78a3d6"
HIDE = "2e1a0e 4c2c19 6c4227 87572f a27142"
TWILL = "241810 3f2d21 5a4434 735a46 8f745c"
WOOL = tones("efswW", "82765f a89c86 c8bca4 dfd6c2 f1ebdd")          # fur, fleece and white wool, from the rim to the light
GOLD = tones("1234", "6b4a18 b07f2c dcae48 f6e09a")
PLATE = tones("012345", "17153c 2d5590 33749f 4096b2 63bcbe b9ebdd")
VIOLET = tones("vVU", "4a4a98 6460b0 8b83cb")
TRIM = tones("gG", "8a6a2a c9a648")


def draw(picture: str, key: dict) -> Image.Image:
    rows = picture.split()
    width = len(rows[0])
    image = Image.new("RGBA", (width, len(rows)))
    for y, row in enumerate(rows):
        if len(row) != width:
            raise ValueError(f"row {y} is {len(row)} wide, not {width}: {row}")
        for x, letter in enumerate(row):
            if letter != ".":
                image.putpixel((x, y), key[letter])
    return image


def layer(key: dict, **parts: str) -> Image.Image:
    """A worn layer from its parts; each part is named after the place it goes to."""
    image = Image.new("RGBA", (64, 32))
    for name, picture in parts.items():
        image.paste(draw(picture, key), PLACES[name])
    return image


PLACES = {"crown": (8, 0), "head": (0, 8), "over_crown": (40, 0), "over_head": (32, 8), "shoulders": (20, 16), "body": (16, 20), "arm_top": (44, 16), "arm": (40, 20),
          "sole": (8, 16), "leg_top": (4, 16), "leg": (0, 20)}


# ---------------------------------------------------------------------------------------------------------------------- hats
# A red cone that has tipped over to its wearer's left, with the pom-pom hanging below the fur.
SANTA = {
    "icon": """
        ................
        .....kkkkk......
        ....kRRRrrkk....
        ...kRHRrrrrrk...
        ...kRRrrrdddrk..
        ..kRHRrrrdkkdrk.
        ..kRRrrrrdkkrrk.
        ..kRrrrrrddkffe.
        .kRRrrrrrrdfWWse
        .kRrrrrrrddfWwse
        .ffffffffffeWwse
        fWWwsWWWwswsesse
        fWwwsWwwwswseee.
        .eesseeesseee...
        ................
        ................""",
    "crown": """
        dddddddd
        drrrrrrd
        drRRRrrd
        drRHRRrd
        drRRRrrd
        drrRrrrd
        drrrrrdd
        dddddddd""",
    "head": """
        drrRRrrrrRRRRrrrrrRRrrrddrrRRrrd
        drrRrrrrrrRrrrrrrrrRrrrddrrRrrrd
        ddrrrrrddrrrrrddddrrrrdddrrrrrdd
        ddddddddddddddddddddddddddddddkd
        kkkk................kkkkkkkkkkkk
        ................................
        ................................
        ................................""",
    "over_crown": """
        ........
        ........
        ..ddd...
        .dRRRd..
        .dRHRrd.
        ..dRRrrd
        ...dRrrr
        ....drrr""",
    "over_head": """
        .............kRrrk..............
        ..............kRrk..............
        ....wWwWWwWWwWkRrkWw............
        WwWWswwswwswwskRrksswWwWWwWWwWwW
        swwss..s...s...ffe..swsswwswswws
        .s..s.........fWWse...s..s..s.s.
        ..............fWwse.............
        ...............ses..............""",
}

# A tall green cone whose thin tip curls over and ends in a bell; the brim is cut into points.
ELF = {
    "icon": """
        ................
        .......kkkk.....
        ......kRRrrkk...
        .....kRHRrrrdk..
        .....kRRrrddkdk.
        ....kRHRrrdk.kk.
        ....kRRrrrdk.34.
        ....kRrrrrdk2431
        ...kRRrrrrddk321
        ...kRrrrrrrdk11.
        ..qqqqqqqqqqqqq.
        ..qPPpPPPpPPppq.
        ..qPppppppppppq.
        ..qqppqqppqqppq.
        ....qq..qq..qq..
        ................""",
    "crown": """
        dddddddd
        drrrrrrd
        drrRRrrd
        drRHRRrd
        drRRRrrd
        drrRrrdd
        drrrrrdd
        dddddddd""",
    "head": """
        drrRRrrrrRRRrrrdrrRRrrrddrrRRrrd
        drrRrrrddrRrrrddddrRrrrddrrRrrrd
        dddrrddddddrrdddddddrdddddrrrddd
        ................................
        ................................
        ................................
        ................................
        ................................""",
    "over_crown": """
        ........
        ........
        ..ddd...
        .dRRRd..
        .dRHRRd.
        ..dRRrrd
        ...ddRrr
        .....ddr""",
    "over_head": """
        ..............kRrk..............
        ...............34...............
        pPPpPPPppPPpPPp432pPPPpPPPpPPpPp
        opppoppoopppoppo21ppoppoopppoppo
        q..oo..qq..oo..qq..oo..qq..oo..q
        ................................
        ................................
        ................................""",
}

# A ribbed knit cap with a wide cuff and a pom-pom on top.
BEANIE = {
    "icon": """
        ................
        ......fff.......
        .....fWWwf......
        .....fWwse......
        ....kkfsekkk....
        ...kRRrdrrrdk...
        ..kRHrdRrrdrdk..
        ..kRRrdRrrdrdk..
        ..kRrrdRrrrddk..
        ..kRrdrRrrrddk..
        .ffffffffffffff.
        .fWWsWWwsWWswse.
        .fWwsWwwsWwswse.
        .fWwswwssWwssse.
        ..eeeeeeeeeeee..
        ................""",
    "crown": """
        ddrrrdrd
        drrRrdrd
        rRRdddrr
        rrdkkkdd
        rRdkkkRr
        ddrdddRr
        drRrRrrd
        ddrRrdrd""",
    "head": """
        rRdrRrrddRRrdrRrrdRrrrdrrRdrRrrd
        rRdrRrrddRrrdrRrrdRrrrdrrRdrRrrd
        ddddrddddrrddddrddrddddddrdddrdd
        kkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkk
        ................................
        ................................
        ................................
        ................................""",
    "over_crown": """
        ........
        ...ff...
        ..fWWf..
        .fWWwse.
        .fWwsse.
        ..fsse..
        ...ee...
        ........""",
    "over_head": """
        ................................
        ................................
        WwsWWwsWWwsWWswWWwsWWwsWWsWWwsWw
        wwsWwwswWwswwswwwwswWwswwswWwsww
        ssesseesseessee.sssesseesssesses
        ................................
        ................................
        ................................""",
}

# A blue cap with a knitted zigzag, a fleece edge, and two flaps with cords to tie under the chin.
FLAPS = {
    "icon": """
        ................
        ......kkkk......
        ....kkRHRrkk....
        ...kRHRRrrrdk...
        ..kwWWwWwwWwsk..
        ..kswwswswssek..
        ..kRRrrrrrrddk..
        .ffffffffffffff.
        .fWWwsWWwWWwsse.
        .fwwsswwswwssse.
        ..kRrkeeeekrdk..
        ..kRrk....krdk..
        ..kRrk....krdk..
        ...ks......ks...
        ....s......s....
        ....e......e....""",
    "crown": """
        dddddddd
        drrrrrrd
        drRRRrrd
        drRHRRrd
        drRRRrrd
        drrRrrrd
        drrrrrrd
        dddddddd""",
    "head": """
        dRRrRrrdrRRrRRrrdrRRrrrddrRRrRrd
        wWwwWsWwwWWwsWwWwsWwwWwswWwsWWws
        drrddrrdddrrddrrddrrddrrddrrddrr
        dddddddddddddddddddddddddddddddd
        ..dRrrrdR......RdRrrdk..........
        ..dRrrrkr......rkRrrdk..........
        ...kddk.........kddk............
        ....se...........se.............""",
    "over_crown": """
        ........
        ........
        ........
        ........
        ........
        ........
        ........
        ........""",
    "over_head": """
        ................................
        ................................
        ................................
        WwWWwWWwsWwWwWWwwWWwWwWWwWWwWwWW
        swsswsws........swswsswsswwswsws
        ................................
        ................................
        ................................""",
}

# A leather cap lined with fur: the front is folded up, the ears hang down.
TRAPPER = {
    "icon": """
        ................
        .....oooooo.....
        ...ooBHBbbboo...
        ..oBHBBhbbbbao..
        ..oBffffffffao..
        .fffWWwWWsWwffe.
        .fWWwsWwwWwWwse.
        fWWwsWwwWwsWwsse
        fWwwfwsswwsfwwse
        fWwsfffffffewwse
        fWwwf......ewsse
        fwwsf......ewsse
        .fwse......esse.
        ..ee........ee..
        ................
        ................""",
    "crown": """
        aaabbaaa
        abbbhbba
        abBBhBba
        abBHhBba
        abBBhBba
        abBBhbba
        abbbhbba
        aaabhaaa""",
    "head": """
        abbBBbbabbBhBbbabbBBbbbaabBhBbba
        abbbBbbabbbhbbbabbBbbbbaabBhbbba
        aabbbbaaabbhbbaaabbbbbaaabbhbbaa
        aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa
        ................................
        ................................
        ................................
        ................................""",
    "over_crown": """
        ........
        ........
        ........
        ........
        ........
        ........
        ........
        ........""",
    "over_head": """
        ................................
        ..........wWwW..................
        ..fwWwffWWwsWWwWffwWwf..........
        wwwWWwsswwWwwswwswWWwswWwWWwWwWw
        ssfWwwsww......wwwWwsesswwswwsws
        .fwWwswww......sWwWwse...s..s.s.
        .fwwswwsw......swwswse..........
        ..eses..e......e.esse...........""",
}

HATS = {
    "santa_hat": (SANTA, tones("kdrRH", RED)),
    "elf_cap": (ELF, tones("kdrRH", GREEN) | tones("qopPS", RED)),
    "red_pom_pom_beanie": (BEANIE, tones("kdrRH", RED)),
    "woolen_ear_flap_hat": (FLAPS, tones("kdrRH", BLUE)),
    "fur_trapper_hat": (TRAPPER, tones("oabBH", HIDE) | tones("h", "4c2c19")),
}


def hats() -> dict[str, tuple[Image.Image, Image.Image]]:
    """Name: (icon, worn layer)."""
    out = {}
    for name, (parts, key) in HATS.items():
        key = key | WOOL | GOLD
        out[name] = draw(parts["icon"], key), layer(key, **{place: picture for place, picture in parts.items() if place != "icon"})
    return out


# ---------------------------------------------------------------------------------------------------------------------- the fur-lined set
PARKA_ICON = """
    ................
    .....ffffff.....
    ...ffWWwWwwse...
    ..ofWeooooewse..
    .oBfWwsoosswseo.
    .oHBfWwsswwseao.
    .oBBofwWwseobao.
    .oBboBbseabobao.
    .oBboBb3abbobao.
    .obboBbbabbobao.
    .fWwfBb3abbfwse.
    .esseBbbabaesse.
    ....obb3abao....
    ....fWwsWwse....
    ....esseesee....
    ................"""
TROUSERS_ICON = """
    ................
    ................
    ....oooooooo....
    ...oaaa32aaao...
    ...oBHBbbbbao...
    ...oHBbbbbbao...
    ...oBBbaobbao...
    ...oBbaoobbao...
    ...oBbo..obao...
    ...oBbo..obao...
    ...obao..obao...
    ..fWwse..fWwse..
    ..fwsse..fwsse..
    ...eee....eee...
    ................
    ................"""
BOOTS_ICON = """
    ................
    ................
    ................
    ..ffff....ffff..
    .fWwwse..fWwwse.
    .fwswse..fwswse.
    ..obba....obba..
    ..oBba....oBba..
    ..oBba....oBba..
    .oBBbao..oBbbao.
    oBHBbao..oBbbbao
    oBbbbao..obbbaao
    ooooooo..ooooooo
    ................
    ................
    ................"""
# the hood lies on the back
FUR_LINED = {
    "shoulders": """
        wWwwsWww
        WwswwswW
        wswwwwsw
        wWwssWww""",
    "body": """
        wWwsWWwsswWwsWwwWwwsswwW
        asbafWwssWwfabsawsbaabsw
        BBbabfwWwwfabBbaswbbbbws
        BBbaBBfwsfbabBbabswwswsb
        BBbaBBb3abbabBbabBHBBBba
        BbbaBBbbabbabBbabBBBbBba
        BbbaBHb3abbabbbabBBbbbba
        BbbaBBbbabbabbbabBBbbbba
        bbaabBb3abaabbaaabBbbbaa
        bbaabbbbabaaabaaabbbbbaa
        WwsWwWwwsWwwWwsWwsWwWwsw
        s.sswssewsswss.sswsswess""",
    "arm_top": """
        abba
        bHBb
        bBBb
        abba""",
    "arm": """
        aBBabBBaabbaaBba
        BHBbBBbabbbabBba
        BHBbBBbabbbabBba
        bBBbbBbabbaabbba
        abbaabbaabaaabba
        BBBbBBbabbbabBba
        bBbbbBbaabbaabba
        aabaabaaaaaaabaa
        WwWwwWwswsswWwsw
        swssswsesesssses
        ................
        ................""",
    "sole": """
        oooo
        oaao
        oaao
        oooo""",
    "leg": """
        ................
        ................
        ................
        ................
        ................
        .s..w..s...s..s.
        WwsWwWwsWwswwWws
        swsssswsssesswss
        BBbaBHBbbbbaBBba
        BbbaBBbabbaabBba
        bBbaBBbabbaabbba
        oooooooooooooooo""",
}
FUR_LINED_LEGGINGS = {
    "body": """
        ........................
        ........................
        ........................
        ........................
        ........................
        ........................
        ........................
        aaaaaaa32aaaaaaaaaaaaaaa
        BBbaBHBbbBbabBbabBBbbBba
        BBbaBBbbbbbabBbabBBbbbba
        BbbabBbabBbabbbabBbbbbba
        abaaabbaabaaabaaabbaabba""",
    "leg_top": """
        abba
        bBBb
        bBBb
        abba""",
    "leg": """
        aBBabBBaabbaaBba
        BHBbBHBbbbbabBBa
        BHBbBBBbbbbabBBa
        bBBabBbabbaabBba
        abbaabbaabaaabba
        BBBbBHBbbbbaaBba
        bBBbBBbabbbabBba
        bBbabBbabbaabBba
        abbaabbaaaaaabaa
        WwWswWwsWwswwWws
        swsssswsssesswss
        ................""",
}


# ---------------------------------------------------------------------------------------------------------------------- aurora-infused armor
AURORA_ICONS = {
    "helmet": """
        ................
        ................
        ................
        .....000000.....
        ....04554320....
        ...0455443320...
        ...0VUU4UVVv0...
        ...0vVVUVVvv0...
        ...0gGGGGGGg0...
        ...0430000210...
        ...0430000210...
        ...0Gg0000gg0...
        ....00....00....
        ................
        ................
        ................""",
    "chestplate": """
        ................
        ................
        .00000....00000.
        .05440....04430.
        .054320..043320.
        .04442gGGg23220.
        .02343554432210.
        .0gG05544320Gg0.
        ...0VUU43VVv0...
        ...0vVUUUVvv0...
        ...044vVVv320...
        ...0344333210...
        ...0gGGGGGgg0...
        ....00000000....
        ................
        ................""",
    "leggings": """
        ................
        ................
        ....00000000....
        ...0gGGGGGgg0...
        ...0544443320...
        ...0544334320...
        ...0443003320...
        ...0440..0320...
        ...0VU0..0Vv0...
        ...0VV0..0vv0...
        ...0430..0320...
        ...0330..0210...
        ...0gG0..0gg0...
        ...0000..0000...
        ................
        ................""",
    "boots": """
        ................
        ................
        ................
        ....000..000....
        ...0gG0..0Gg0...
        ...0540..0430...
        ...0540..0430...
        ...0530..0430...
        ...0430..0420...
        ..04430..03320..
        .045430..023320.
        .033220..022210.
        .000000..000000.
        ................
        ................
        ................""",
}
AURORA = {
    "crown": """
        12222221
        25544332
        25433332
        24334332
        24344332
        23443332
        23333322
        12222221""",
    "head": """
        13444432245543322344443113455431
        vVUVvVUVVUU5UVVvVUVvVUVvVUVvVUVv
        24433332gGGGGGGg2333344224544332
        2433gGGg1..gG..1gGGg334224443332
        gGGg....g......g....gGGg13433321
        ........................gG2332Gg
        ..........................gGGg..
        ................................""",
    "body": """
        13311G....G1133113444431
        254225G..G42254225544432
        2431245GG432243124544332
        243124454332243124443332
        vUVvVUU44VV2vUVvVUUVVUVv
        vVvv1vVUUVv1vVvvvVvVUVvv
        133114vVVv41133114433331
        132113443331132113433321
        gGGggG2332GggGGggG2332Gg
        .....gGGGGg......gGGGGg.
        ........................
        ........................""",
    "arm_top": """
        1221
        2542
        2432
        1221""",
    "arm": """
        1331133112211331
        2542254223322442
        2432244213322332
        2332133212211331
        gGGggGGggGGggGGg
        ................
        ................
        ................
        ................
        ................
        ................
        ................""",
    "sole": """
        1111
        1221
        1221
        1111""",
    "leg": """
        ................
        ................
        ................
        ................
        ................
        ................
        gGGggGGggGGggGGg
        2542254223322432
        2432244213321332
        2432243213321332
        1431154313311321
        1221122111111111""",
}
AURORA_LEGGINGS = {
    "body": """
        ........................
        ........................
        ........................
        ........................
        ........................
        ........................
        ........................
        gGGggGGGGGGggGGggGGGGGGg
        243225544332243225544332
        243124433332243124443332
        143114433321143114433321
        122112222221122112222221""",
    "leg_top": """
        1221
        2432
        2332
        1221""",
    "leg": """
        1221122111111221
        2542255423322442
        2432245213322432
        1431144213311431
        vUVvvUUvvVvvvUVv
        vVvvvVVvvvvvvVvv
        1321254212211321
        1321244212211321
        gGGggGGggGGggGGg
        ................
        ................
        ................""",
}


def armor() -> tuple[dict[str, Image.Image], dict[str, tuple[Image.Image, Image.Image]]]:
    """The icons by name, and for each set the layer for head, chest and feet with the one for the legs."""
    hide, twill = (tones("oabBH", colors) | WOOL | GOLD for colors in (HIDE, TWILL))
    plate = PLATE | VIOLET | TRIM
    icons = {"fur_lined_parka": draw(PARKA_ICON, hide), "fur_lined_trousers": draw(TROUSERS_ICON, twill), "fur_lined_boots": draw(BOOTS_ICON, hide)}
    icons |= {f"aurora_infused_{piece}": draw(picture, plate) for piece, picture in AURORA_ICONS.items()}
    return icons, {"fur_lined": (layer(hide, **FUR_LINED), layer(twill, **FUR_LINED_LEGGINGS)),
                   "aurora_infused": (layer(plate, **AURORA), layer(plate, **AURORA_LEGGINGS))}
