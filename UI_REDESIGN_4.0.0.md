# DeenDaily 4.0.0 — Complete Professional UI Redesign

Design system: Modern Minimal, Emerald primary, Ivory background (#FAF7EF), white cards, charcoal text, subtle gold accent, 16-22dp radii, light + dark.

## Design system (res)
- values/colors.xml, values-night/colors.xml: new palette + tokens (primary_container, gold_soft, error/success, Quran highlight tones).
- values/themes.xml: Material3 shape scale, typography styles (Text.Display/Title/Headline/Subtitle/Body/Caption/Label/Overline), Card/Card.Soft/Card.Gold, Button/Outlined/Text, themed AlertDialog, MaterialAlertDialog, BottomSheet, window transitions (res/anim).
- New drawables: bg_card (ripple), bg_card_soft, bg_card_gold, bg_dialog, bg_icon_button, bg_input, bg_ayah_badge, bg_nav_indicator, bg_tasbeeh_counter, ic_state_empty, ic_state_error, ic_chevron_primary; refreshed hero/chip/pill drawables.

## Screens
- Home: greeting header, Hijri pill, section headings, gold "Continue" Quran card.
- Bottom nav: pill indicator, consistent selected/unselected states, bar extends under system nav.
- Quran list/reader: badge rows, ayah cards with number badges, progress bar, bottom-sheet ayah/highlight/bookmark menus, dark-safe highlights. Arabic font untouched.
- Audio, Islamic features (Daily, Zakat, Fasting...), Daily content, Tasbeeh (fixed unreadable counter), Favorites/Store empty states, all dialogs, unified back buttons and buttons.

## Preserved
All Java logic, IDs (one added: txtGreeting), class/package names, Quran data, prefs, alarms, Gradle config (only versionCode 10 / versionName 4.0.0).

## Not verified
No Android SDK was available when this was produced: Gradle build and on-device visuals were NOT run. Build in CodeOnTheGo / Android Studio.
