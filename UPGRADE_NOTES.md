# DeenDaily 3.1.0 — Premium Button Animation Upgrade

This project is based on the user's supplied `DeenDaily.zip` source. It remains a native Android Java + XML project for Code on the Go.

## Project identity and preserved features
- Application ID / namespace: `com.deendaily.app`
- Java + XML; no Kotlin/Compose/Flutter migration
- Existing Quran text and bundled translations, Quran reader/audio service, prayer-time calculator, Qibla, Adhkar, Tasbeeh, Hijri calendar, prayer tracker, reminders, home widget, favourites, Islamic feature pack and optional Store screen are retained.
- No advertising SDK or ad placements added.
- Store catalogue remains intentionally empty. Only add real Islamic-related products and verified HTTPS links, and keep the affiliate disclosure visible.

## DeenDaily 3.1.0 changes in this working pass
- Version updated to `3.1.0` (`versionCode` 4).
- Added a shared native Android press-animation helper for important clickable controls across the app.
- Premium interaction feedback gently scales controls down while pressed and smoothly restores them with a restrained overshoot; standard click behavior and ripple backgrounds remain intact.
- Applied the interaction treatment to key dashboard tiles, feature cards, bottom navigation, prayer/Quran/settings and other screen controls, Islamic feature tabs/actions, Adhkar counters, and Tasbeeh controls.
- Uses Android view animations only; no new animation dependency or network requirement was added.

## DeenDaily 3.0 changes retained in this working pass
- Version updated to `3.0.0` (`versionCode` 3).
- Fasting tracker now stores dated entries (date + Ramadan/Qadha/Voluntary type), blocks duplicate entries for the same date, shows monthly and type totals, displays recent history, supports sharing a text backup, and allows undoing the latest entry.
- Older count-only fasting records are preserved and shown separately because the old version did not store their dates or types.
- Zakat calculator rejects negative input, clamps net assets at zero, makes the entered Nisab/currency assumptions clearer, and retains a visible scholarly disclaimer.
- Removed release signing credentials from this shareable ZIP. Create a new release keystore in Code on the Go before publishing and keep it in a private backup. Never share its passwords or keystore publicly.

## Content and religious accuracy
- Do not treat calculated prayer times or Hijri dates as a local mosque announcement; users can adjust the relevant settings.
- Zakat, Fidya, Zakat al-Fitr and fasting tools are estimates/recordkeeping aids, not fatwas. Users should confirm personal cases with a qualified scholar.
- Verify all Quran translation licensing/attribution and Hadith text/reference details before public release.
- Quran translation choices are populated from translation files actually bundled under `app/src/main/assets/quran/`; do not advertise translation languages without reviewed translation assets.

## Build and test
1. Open the extracted `DeenDaily` folder in Code on the Go.
2. Sync Gradle and build the **debug** variant first.
3. Install and test on a real Android device: first launch, location permission, each prayer calculation method, notification permission, alarms after reboot/time change, Qibla sensor, Quran translations, Quran audio/background playback, offline behavior, fasting log, and Store empty state.
4. Only after debug testing, create and securely back up a release keystore and build the release variant.

## Toolchain note
The supplied Gradle configuration uses Android Gradle Plugin `9.3.1`, Gradle wrapper `9.6.1`, Java 17, and compile/target SDK 36. Code on the Go must have compatible Gradle/SDK components available. This archive is a source project; no successful Android build or device test is claimed unless separately confirmed.


## DeenDaily 3.2.0 — Premium Islamic UI refresh
- Updated the app-wide visual system to forest emerald, soft ivory and restrained antique gold.
- Refined light and dark palettes for improved readability and a calmer Islamic-app aesthetic.
- Standardized typography, screen spacing, card corners, borders and subtle elevation across shared layouts.
- Refined the prayer hero card and home quick-action spacing without changing existing view IDs or click handlers.
- Updated the shared bottom navigation with a soft active-state capsule, green selected icon/label and small gold indicator.
- Refined dynamically generated feature tiles with more spacing, larger corner radius and subtle elevation.
- Kept native Java + XML and all existing feature/activity flows. No ads added.
- Preserved the release signing files from the original supplied project so an existing signing setup is not silently discarded. Keep this ZIP and its signing credentials private; do not share them publicly.
- XML parsing validation passed. A Gradle build could not be run in this environment because the Gradle 9.6.1 wrapper distribution was not cached and network access was unavailable. Debug build and device testing remain required in Code on the Go.

## DeenDaily 3.3.0 — Islamic geometric design pass
- New `pattern_star_lattice` (8-point khatam star lattice) fading into the prayer hero card, with a thin gold inner frame.
- New gold 8-point star marker (`ic_star8`) for every section heading (Text.Overline) and the active bottom-nav indicator.
- New ornamental divider under the Bismillah on Home.
- Warmer ivory background / parchment dividers, 20dp cards, serif screen titles, gold secondary colour.
- No view IDs or click handlers changed. XML parse check passed; Gradle build + device test still required.
- Screen-open entrance animation (`Ui.playEntrance`): every clickable button/tile/card fades in, scales up and rises, staggered top to bottom (max 14 steps). Runs once per view, covers views added later, and is skipped when system animations are turned off.

## DeenDaily 3.3.1 — Pre-release fixes
- Version `3.3.1` (`versionCode` 7).
- Store tile on the Tools screen is hidden while the catalogue is empty (no empty screen for users). It appears automatically once `assets/store/store.json` has at least one valid item.
- `release.keystore` and `release.properties` added to `.gitignore` / `gitignore.txt` so they are never committed. Keep this ZIP private, and keep a private backup of the keystore.
- Checked: all 6 language files have the same 247 strings (no missing translations); Quran text and all 6 translations have credits on the About screen; no reflection in the code, so the current ProGuard rules are sufficient.
- Still required: debug AND release (minified) build + real-device test in Code on the Go.

## DeenDaily 3.4.0 — Advanced Quran Reader foundation
- Updated app version to `3.4.0` (`versionCode` 8), retaining the native Java/XML architecture and all existing activities/assets.
- Added local Ayah bookmarks with a Saved list and direct navigation to a saved Ayah.
- Added per-Ayah highlight colors (yellow, green, blue, pink) and clear-highlight option; choices persist locally.
- Added a visible Surah reading-progress indicator and retained last-read position persistence / Continue Reading behavior.
- Added an Ayah actions menu for bookmark, highlight, word-by-word, Tafsir and share actions.
- Word-by-word and Tafsir actions deliberately explain that verified licensed content is not bundled yet; no invented word glosses or religious explanations are shown.
- Translation availability is determined by files actually bundled in `assets/quran/`. This archive contains Tamil (`ta.txt`) and English (`en.txt`) but no Sinhala (`si.txt`), so Sinhala is not falsely advertised as available. Add a reviewed Sinhala translation only after confirming translator/source and redistribution permission.
- The bundled assets also do not include a word-alignment dataset or a Tafsir edition. These remain content-integration items, not completed data features.
- Existing Tanzil Arabic/translation attribution remains in the app. Tanzil states its translations are non-commercial unless separate permission is obtained; a Free + Premium commercial app must obtain appropriate rights before monetization of those translation files. See https://tanzil.net/trans/ and https://tanzil.net/docs/Text_License.
- Static source/asset checks can be performed, but Gradle debug build could not run in this environment: Gradle 9.6.1 distribution was not cached and network access was unavailable. Build and test the debug variant in Code on the Go before treating this ZIP as device-verified.

## Phase 2 — Professional UI Redesign (v3.5.0)
- Applied a Modern Minimal visual refresh with Emerald Green, soft ivory and restrained gold accents.
- Refined global colors, typography, card surfaces, corner radii, spacing and dashboard header alignment.
- Simplified the shared bottom navigation selected state.
- Preserved existing activity classes, view IDs, navigation, Quran Study Store, bundled data, prayer calculations, alarms, reminders, widgets and app preferences.
- UI-only phase: does not add Sinhala translation, Tafsir or word-by-word Quran datasets.
- Build status must be verified on the user's Android development environment; archive/XML checks do not replace an Android build.
