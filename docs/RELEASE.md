---
layer: release
status: living
---
# RapidRead — Release charter

> The one finish line this repo is working toward. Every open ticket in this repo sits under one of the epics
> below, and every epic is part of the milestone. Work that does not fit is out of scope until this milestone is
> reached (owner, 2026-11-27, MAT-T319).

## 1. What this is
A free Android app that speed-reads text with RSVP (Rapid Serial Visual Presentation / word-chunking), for anyone
who currently uses Read Fast, Spreeder, SwiftRead, AccelaReader, Outread or BlipRead and wants the same idea
without a word cap, a subscription, or a narrower WPM range.

## 2. The milestone: RapidRead v1.0 "Beat the field" {#milestone}
- **Milestone:** MS-1, "a published, feature-complete RSVP reader that beats the named competitors"
- **Published means:** Google Play, `com.mindattic.rapidread`, developed by MindAttic LLC with GunGreenEyes
  (see AUTHORS.md) — the same relationship and credit as TrekUI.
- **The natural stopping point:** paste or import real files (TXT/PDF/EPUB/DOCX), read them with adjustable
  WPM/chunk-size/Smart Pacing, pick up where you left off, and have it proven to work on phone, 7"/10" tablet
  and foldable form factors before it goes live.

## 3. Done when (acceptance checks)
1. build — RapidRead builds clean on main (`./gradlew :app:assembleDebug`; confirmed 2026-12-13).
2. exists — the app is live on Google Play as `com.mindattic.rapidread`.
3. harness — `./gradlew :app:testDebugUnitTest` passes (Chunker engine tests).
4. signoff — the owner reads a real article end to end on a phone and on a tablet/foldable emulator profile.

## 4. Epics, in priority order
| Priority | Epic (ticket) | What it delivers | Features |
|---|---|---|---|
| N00 | RR-T2 RapidRead: beat the RSVP speed-readers | The whole product | RR-T3 Core RSVP engine (closed), RR-T4 File import, RR-T5 Device-matrix testing, RR-T6 Reading library, RR-T7 Competitive parity controls, RR-T8 Store listing & Play publish |

## 5. Out of scope (not before this milestone)
- Cloud sync / account system — every competitor in the brief is local-only or file-based; no story asked for sync.
- Web/browser or iOS versions (SwiftRead/BlipRead's cross-platform reach) — Android first; a proposed follow-up if asked for later.
- AI summarization (Spreeder's paid tier) — not part of the brief; proposed if the owner wants it.

## 6. Current verified state
- RR-T3 (core RSVP engine) is built: `Chunker.kt` (tokenize/chunk/hold-time/ORP), `ReaderViewModel.kt` (playback
  loop), `ReaderSettings.kt` (DataStore), and the Home/Reader/Settings Compose screens. `ChunkerTest.kt` covers the
  engine. `./gradlew :app:compileDebugKotlin` succeeded 2026-12-13 (commit 13b0cc3).
- 2026-12-14, v1.0.0 (versionCode 1, minSdk 24): every MS-1 feature is built. That covers import of
  TXT/MD/HTML/RTF/PDF/EPUB/DOCX/ODT, web links, share/Open with/text selection, recent files, a library with resume,
  speed tools, 12 themes, text styles and accessibility. `assembleDebug` and `bundleRelease` (R8) build clean.
  On-device import proof is in `docs/IMPORT_SMOKE_TEST.md`; the release build was run on an emulator.
- Store: text in `fastlane/metadata/android/en-US/`, screenshots from `scripts/capture/store-shots.ps1` in its
  `images/` folders, privacy policy in `PRIVACY.md` / `docs/privacy.html`, and steps in `docs/PLAY_RELEASE_RUNBOOK.md`.
- Owner-only before upload: create and back up the upload key, turn on GitHub Pages for the privacy URL, supply
  the real icon and feature graphic (placeholders are in `assets/store/` and `mipmap-*`), and create the Play
  Console app (check 2, then check 4's signoff).

## 7. Decision record
- 2026-12-13 — charter drafted alongside RR-T2's feature tree, from the owner's own brief (MAT-T656/MAT-T657) and
  the competitor list they supplied (Read Fast, Spreeder, SwiftRead, AccelaReader, Outread, BlipRead).
