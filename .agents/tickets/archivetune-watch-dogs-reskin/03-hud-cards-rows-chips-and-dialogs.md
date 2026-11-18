# 03: Reskin media cards, list rows, filter chips, search bar, menus, and dialogs

**What to build:** Restyle `Items.kt` (`GridItemLayout`, `ListItem`, `PlayingIndicator`), `ChipsRow.kt`, `SearchBar.kt`, `NavigationTitle.kt`, `BottomSheetMenu.kt`, and `Dialog.kt` across Home, Search, Explore, Library, Playlists, and Settings using `#141923` slate fills, `1.dp` `#263142` borders, `#1FB6F0` and `#E8441A` corner `+` markers, `#FFFFFF` active card inversions, and `3.dp` `#1FB6F0` active row borders while retaining all click, long-press, swipe, and menu behaviors.

**Blocked by:** 01: Fork ArchiveTune, migrate workspace, and lock global ctOS theme and typography

**Status:** ready-for-agent

- [ ] Restyle `Items.kt` and `PlayingIndicator.kt` with `#141923` slate surfaces, `1.dp` `#263142` borders, `0.dp` thumbnail corners, corner `+` markers, active `#FFFFFF` card inversion, and `3.dp` `#1FB6F0` active row border
- [ ] Restyle `ChipsRow.kt` and `NavigationTitle.kt` with sharp/skewed HUD chips (`40.dp+` height, `#2CE5A7` active) and cyan-accented uppercase section headers
- [ ] Restyle `SearchBar.kt`, `BottomSheetMenu.kt`, and `Dialog.kt` with `#141923` surfaces, `1.dp` `#263142` borders, `2.dp` corners, and `#1FB6F0` headers
- [ ] Debug unit tests and debug APK build pass
