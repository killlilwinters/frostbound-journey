"""A written book whose title and author are texts of the language file, like its pages. The game takes only plain words for these two, so the book itself has
none, and its name and two lines under it say them. LoreBooks.java makes the same item."""


def book(name: str, pages: int) -> dict:
    line = lambda key, **more: {"translate": key, "color": "gray", "italic": False, **more}  # noqa: E731
    return {
        "minecraft:item_name": {"translate": f"book.frostbound.{name}.title"},
        "minecraft:lore": [line("book.byAuthor", **{"with": [{"translate": f"book.frostbound.{name}.author"}]}), line("book.generation.1")],
        "minecraft:tooltip_display": {"hidden_components": ["minecraft:written_book_content"]},
        "minecraft:written_book_content": {"title": "", "author": "", "generation": 1, "pages": [{"translate": f"book.frostbound.{name}.{k + 1}"} for k in range(pages)]}}
