# Mango on top of Mihon

Branch `mihon-base` = upstream Mihon + Mango changes. Branch `main` (Komikku based) is not touched.

Mihon base commit: 465689475788040c22005ea8711081c732849526 (v0.21.3)

## Rules

- Mango code lives in `mango/` (`app/src/main/java/mango/`). Mihon files only get short hooks.
- Mihon files are not deleted. Just stop calling them.
- Every change to a Mihon file is marked with a `// Mango:` comment and listed below.

## Updating Mihon

    git fetch https://github.com/mihonapp/mihon main
    git merge FETCH_HEAD

## Changed Mihon files

- `app/build.gradle.kts`: applicationId `app.mango.test`, app name `MangoTest`
- `ReaderAppBars.kt`: `MangoReaderDock` replaces the page slider and the bottom toolbar
- `ReaderActivity.kt`: vertical seekbar turned off, chapter list dialog, blue light filter on the pages
- `ReaderViewModel.kt`: opening the chapter list and switching chapters
- `ReaderPreferences.kt`: dock buttons (`mango_reader_dock`), blue light filter
- `HomeScreen.kt`: floating navigation bar instead of the bottom bar on phones
- `AppBar.kt`: gradient title bar
- `TabbedScreen.kt`, `LibraryContent.kt`, `LibraryTab.kt`, `LibraryTabs.kt`, `BrowseSourceScreen.kt`, `GlobalSearchToolbar.kt`: chips under the title bar sharing one gradient, no dividers
- `TabbedDialog.kt`: no divider under the tabs
- `ExtensionsScreen.kt`: pull refresh indicator below the chips
- `MangaToolbar.kt`, `ReaderAppBars.kt`: soft gradient title bar
- `MainActivity.kt`: navigation bar scrim removed
- `MangaBottomActionMenu.kt`: selection actions in a floating pill
- `ReaderActivity.kt`: no scrim behind the navigation bar
- `MangaScreen.kt`: filter and scroll to top buttons above the read button
- `presentation-core/.../material/Scaffold.kt`: room for the floating navigation bar
- `ReaderSettingsDialog.kt`, `ReaderActivity.kt`: reader bars hidden while the settings or reading mode sheet is open
- `UiPreferences.kt`, `ViewExtensions.kt`, `SettingsAppearanceScreen.kt`: "Classic Redesign UI" option
- `MangaToolbar.kt`, `MangaScreen.kt`, `ChapterHeader.kt`: chapter search in the title bar, filter icon in the chapter header
- Files with Material buttons (`import mango.look.Morph... as ...`), `presentation-core/.../material/Button.kt`, read button in `MangaScreen.kt`: press morph
- `AppBar.kt` (`OverflowAction.icon`) and the files with dropdown menus: icons in menu rows
- `HomeScreen.kt`: Recents tab; `HistoryScreen.kt`, `UpdatesScreen.kt`: shared title bar and chips on Recents pages
- `AppGraph.kt`: `getLibraryManga`, `updateManga`; `UiPreferences.kt`, `SettingsAppearanceScreen.kt`: "Merge Updates and History"
- `ColorFilterPage.kt`: blue light filter settings, off together with the custom color filter
- `GeneralSettingsPage.kt`, `SettingsReaderScreen.kt`: vertical seekbar options replaced by the Reader dock menu
- `AppRoutes.kt`, `AppNavGraph.kt`: Reader dock screen
- `HistoryScreen.kt`, `UpdatesUiItem.kt`, `SourcesScreen.kt`, `ExtensionsScreen.kt`, `MigrateSourceScreen.kt`, `SourcesFilterScreen.kt`, `ExtensionFilterScreen.kt`, `ExtensionDetailsScreen.kt`, `MoreScreen.kt` (dividers removed), `AboutScreen.kt`, `SettingsMainScreen.kt`, `PreferenceScreen.kt`, `MangaScreen.kt`: card background behind list rows (`mangoCard`)
- `TabbedScreen.kt`, `LibraryContent.kt`, `LibraryPager.kt`: classic rounded corners drawn per page, so they move with the swipe
- `LogoHeader.kt`: no divider (More and About)
- `VerticalFastScroller.kt`, `ViewExtensions.kt`: fast scroll thumb starts below the classic corners
- `CommonMangaItem.kt`, `MangaInfoHeader.kt`: 14dp rounded covers, grid title weight as on `main`
- `HistoryItem.kt`, `ListGroupHeader.kt`: Recents rows as on `main` (84dp, 12dp cover, small subtitle, round buttons, accent date)
- `UpdatesScreen.kt`, `UpdatesUiItem.kt`, `UpdatesViewModel.kt`: updates grouped per manga (open / close), manga count per day
- `i18n/.../base/strings.xml`: dock, blue light and classic UI strings at the bottom of the file

## Mango files

- `.github/workflows/build-apk.yml`
- `app/src/release/res/`: app name and icon
- `app/src/main/java/mango/recents/`: merged Recents, newly added page, updates grouping
- `app/src/main/java/mango/reader/`: reader dock, chapter list, blue light settings
- `app/src/main/java/mango/manga/`: details buttons, chapter search
- `app/src/main/java/mango/look/`, `presentation-core/src/main/java/mango/look/`: title bar gradient, chips, floating navigation bar and toolbar, classic UI, press morph buttons, menu icons, cover shapes

## Not ported yet

- [ ] Card background in the download queue (old view list) and settings search results
- [ ] Komikku features (feed, suggestions, merge): later, if needed
