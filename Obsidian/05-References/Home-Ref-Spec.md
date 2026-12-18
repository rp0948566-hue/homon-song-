# Home reference spec (v3, frames ref/v3f/f01.png, zooms ref/v3f/z0-2.jpg)
User wants Home EXACTLY like this, always. Whole app light (default ThemeMode.LIGHT already done).
- Page: cool light grey (~#EDEDEF), soft gradient bottom. NOT pink tint.
- Top bar: small black record icon (white ring) left; white pill "Shazam & L..." right (recognise). No big greeting.
- Titles: bold tight grotesque ~28sp dark.
- Vinyl shelf: one large sleeve ~40% screen width, record half out right; sits on WHITE shelf slab w/ soft shadow; next sleeves peek from right edge; swipe snaps.
- "What the world is listening": white circles ~54dp, soft shadow, small flag inside, 4-5 visible.
- "Popular Today": 3 covers visible, rounded ~14dp, shadow, ~100dp, no titles.
- "Shortcuts": wide rounded tiles ~130x95 soft grey-white, round icon badge top-left; middle tile coral #EF4B52 with lighter badge.
- Bottom bar: full-width white bar, curved NOTCH centre; icons red home, record, heart; BLACK round search button in notch.
Done so far (compiles): ui/home/VinylShelf.kt, ui/home/RefHome.kt (FlagsRow, PopularToday, Shortcuts), items inserted in HomeScreen.kt after "top"; AppRoot passes onOpenSearch/onOpenVibe/onOpenRadio. Gaps = everything above marked differently.
