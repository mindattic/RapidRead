# Google Play store listing

The store text is kept in fastlane's layout and is the single source of truth. Edit it there, never here:

| Field | File | Limit |
|---|---|---|
| App name | `fastlane/metadata/android/en-US/title.txt` | 30 characters (28 used) |
| Short description | `fastlane/metadata/android/en-US/short_description.txt` | 80 characters (77 used) |
| Full description | `fastlane/metadata/android/en-US/full_description.txt` | 4000 characters (about 2200 used) |
| Release notes | `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt` | 500 characters |
| Graphics | `fastlane/metadata/android/en-US/images/` | see [PLAY_RELEASE_RUNBOOK.md](PLAY_RELEASE_RUNBOOK.md#graphics-checklist-png-everywhere) |

Add a `changelogs/<versionCode>.txt` for every release. The store text names no other app's trademarks.

Related:
- [PLAY_RELEASE_RUNBOOK.md](PLAY_RELEASE_RUNBOOK.md): decisions, App content answers, graphics sizes, owner-only checklist
- [PLAY_CONSOLE_PROMPT.md](PLAY_CONSOLE_PROMPT.md): one prompt with every answer and text for Claude in Chrome
- [../PRIVACY.md](../PRIVACY.md) and `privacy.html`: the privacy policy (URL https://mindattic.github.io/RapidRead/privacy.html once GitHub Pages is on)

## Developer attribution (see AUTHORS.md)

Published by MindAttic LLC, developed with GunGreenEyes (creator: original proof of concept and early versions). The full description's CREDITS section says so, the same way TrekUI's does.

## Still open (owner)

- The real 512 x 512 icon and 1024 x 500 feature graphic (placeholders are in `assets/store/` and `app/src/main/res/mipmap-*`)
- Screenshots: phone, 7-inch tablet, 10-inch tablet, foldable, from the release build
