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
- `ColorFilterPage.kt`: blue light filter settings, off together with the custom color filter
- `GeneralSettingsPage.kt`, `SettingsReaderScreen.kt`: vertical seekbar options replaced by the Reader dock menu
- `AppRoutes.kt`, `AppNavGraph.kt`: Reader dock screen
- `i18n/.../base/strings.xml`: dock and blue light strings at the bottom of the file

## Mango files

- `.github/workflows/build-apk.yml`
- `app/src/release/res/`: app name and icon
- `app/src/main/java/mango/reader/`: reader dock, chapter list, blue light settings

## Not ported yet

- [ ] Look: gradient title bar, floating nav, morph buttons, icons
- [ ] Details: scroll up and filter buttons, chapter search
- [ ] Merged Recents (newly added, updates, history)
- [ ] Komikku features (feed, suggestions, merge): later, if needed
