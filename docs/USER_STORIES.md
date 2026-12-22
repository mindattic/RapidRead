---
codex: 1
project: RapidRead
code: RR
layer: stories
status: living
updated: 2026-12-13
---
<!-- GENERATED from MindAttic.Tickets/data/Tickets.db by `tickets db render`. Do not edit: this file is rewritten from the database; change stories and tickets with the tickets CLI. -->

# RapidRead — User Stories
> ✅ done (shipped & tested) · 🟡 partial · ⬜ planned. Every ✅ cites the test.

## Priority backlog
_Nothing recorded yet._

## Tickets
> Permanent log of every change and fix — this repo's ticket system. Rows are append-only: never
> delete or reword one; only move its Status (open → closed / wont-do) and fill in Ref. Status is
> a word, not a glyph, so tickets don't count toward the story index. Keep this section last.

| ID | Date | Type | Status | Summary | Ref |
|---|---|---|---|---|---|
| RR-T1 | 2026-12-13 | docs | closed | Start the permanent ticket log in the ticket database | — |
| RR-T2 | 2026-12-13 | feature | open | Android/Kotlin RSVP speed reader matching and exceeding Read Fast (read.fast.app), Spreeder, SwiftRead, AccelaReader, Outread and BlipRead | — |
| RR-T3 | 2026-12-13 | feature | closed | Tokenize/chunk/hold-time/ORP engine, paste-text home screen, adaptive phone/tablet/foldable reader screen with WPM/chunk-size/smart-pacing controls, DataStore settings, placeholder icon/feature-graphic, draft store listing | 13b0cc3 |
| RR-T4 | 2026-12-13 | feature | closed | Import and tokenize real files, not just pasted text, matching SwiftRead/BlipRead's format coverage and Outread's article import | children done |
| RR-T5 | 2026-12-13 | feature | closed | Verify phone, 7-inch tablet, 10-inch tablet and foldable (unfolded + hinge) layouts via Android.Emulator.Suite's device catalog, same rigor as TrekUI's test matrix; capture screenshots for the store listing | 96341a4 |
| RR-T6 | 2026-12-13 | feature | closed | Save/reopen past texts with reading position and a simple history list, the differentiator BlipRead's library import points at, beyond one-shot paste-and-read | children done |
| RR-T7 | 2026-12-13 | feature | closed | Keyboard shortcuts and stopword skipping (AccelaReader), additional reading themes beyond light/dark/system, and a quick WPM presets row | children done |
| RR-T8 | 2026-12-13 | feature | open | Swap in the real app icon and feature graphic Ryan supplies, capture store screenshots from the device-matrix feature, finalize docs/STORE_LISTING.md copy, and publish to Google Play (same developer attribution as TrekUI, see AUTHORS.md) | — |
| RR-T9 | 2026-12-13 | docs | closed | Write the release charter and full product spec for RapidRead per MindAttic's docs conventions (MAT-T319, MAT-T360) | 87a651a |
| RR-T10 | 2026-12-13 | feature | closed | System file picker (ACTION_OPEN_DOCUMENT) loads a .txt file's contents into the reader the same way pasted text does | b85dfb8 |
| RR-T11 | 2026-12-13 | feature | closed | Extract text from a text-based PDF in page order using PdfBox-Android, matching SwiftRead's PDF support | e735488 |
| RR-T12 | 2026-12-13 | feature | closed | Extract chapter text in order from an EPUB using epublib, matching SwiftRead/BlipRead's EPUB support | 06e2115 |
| RR-T13 | 2026-12-13 | feature | closed | Extract paragraph text from a .docx file, matching SwiftRead's format coverage | 06e2115 |
| RR-T14 | 2026-12-13 | feature | closed | Paste or share a web link to a document (txt/pdf/epub/docx) and download+import it through the same TextImporter dispatch, instead of only local files | 0ad7c77 |
| RR-T15 | 2026-12-13 | feature | closed | Track the last ~10 imported files (name, uri, timestamp) and show them as one-tap chips/list on HomeScreen, so reopening a document doesn't mean hunting through the OS file picker every time | 0ad7c77 |
| RR-T16 | 2026-12-14 | feature | closed | URL import extracts readable article text from HTML pages instead of reporting Unsupported | 06e2115 |
| RR-T17 | 2026-12-14 | feature | closed | Accept text, links and files shared or opened from other apps (ACTION_SEND / ACTION_VIEW) | 89f5836 |
| RR-T18 | 2026-12-14 | feature | closed | Save every opened text with its title, resume at the last chunk, delete entries | 89f5836 |
| RR-T19 | 2026-12-14 | feature | closed | WPM presets, speed ramp-up, stopword skipping, sentence navigation, keyboard shortcuts, tap-to-pause, countdown | 89f5836 |
| RR-T20 | 2026-12-14 | feature | closed | Color themes, fonts, font size, ORP and guide styles, focus mode, keep-screen-on, TalkBack labels, reduced motion | 89f5836 |
| RR-T21 | 2026-12-14 | feature | closed | Release signing, v1.0.0, AAB build, privacy policy, data safety, store listing and release runbook ready for Play Console | ba5a44b, 981cdc3; owner steps in RR-T44 |
| RR-T22 | 2026-12-14 | feature | closed | File import: TXT, PDF, EPUB, DOCX works as one: wire its stories together and prove the feature's acceptance end to end | eda91ad |
| RR-T23 | 2026-12-14 | feature | closed | Reader: optional faded peek at previous/next word beside the current one, so you can see what you just read and what's coming | 1c5106c |
| RR-T24 | 2026-12-14 | chore | open | Where a non-epic ticket filed without a parent is seated and flagged, so none enters the plan unseated; move its children to where they really belong | — |
| RR-T25 | 2026-12-14 | chore | open | Where a non-epic ticket filed without a parent is seated and flagged, so none enters the plan unseated; move its children to where they really belong | — |
| RR-T26 | 2026-12-14 | feature | closed | Library: seed it with links to the Top 10 Project Gutenberg books (incl. Alice in Wonderland, Peter Pan) so new users have something to try | fbdf014 |
| RR-T27 | 2026-12-14 | feature | closed | Reader: custom ORP highlight colour via RGB sliders and hex entry, alongside the existing preset swatches, with live preview | 1c5106c |
| RR-T28 | 2026-12-14 | feature | closed | Reader: simplify WPM preset chips to 100/200/300/400/500/600 + Custom, make 200 WPM the new default | 1c5106c |
| RR-T29 | 2026-12-14 | feature | closed | Reader: always-visible 'reading snippet' of upcoming words below the flashed word, current word highlighted, above the play/pause controls | 1c5106c |
| RR-T30 | 2026-12-14 | feature | open | Intake works as one: wire its stories together and prove the feature's acceptance end to end | — |
| RR-T31 | 2026-12-14 | feature | open | Cloud import: Google Drive, OneDrive and Dropbox login + file browser; Home's import row becomes File / Clipboard / Cloud | — |
| RR-T32 | 2026-12-14 | feature | open | Cloud screen shell: CloudProvider abstraction, provider picker UI with sign-in state, Home row becomes File/Clipboard/Cloud, move link-paste into the Cloud screen | — |
| RR-T33 | 2026-12-14 | feature | open | Google Drive provider: OAuth sign-in, folder/file browser, import selected file | — |
| RR-T34 | 2026-12-14 | feature | open | OneDrive provider: MSAL sign-in, Microsoft Graph folder/file browser, import selected file | — |
| RR-T35 | 2026-12-14 | feature | open | Dropbox provider: OAuth sign-in, folder/file browser, import selected file | — |
| RR-T36 | 2026-12-14 | feature | closed | Reader: replace the horizontal peripheral-words preview with a vertical scroll-fade transition between flashed words | 0a0ad0a |
| RR-T37 | 2026-12-14 | feature | closed | Reader: inline every setting onto the main reader screen (temporary, for fast iteration); keep the cog as a shortcut | 0a0ad0a |
| RR-T38 | 2026-12-14 | feature | closed | Reader: snap the ORP focus letter to the nearest vowel by default, like the original design | 0a0ad0a |
| RR-T39 | 2026-12-14 | feature | closed | Library: split a large imported document into chapters/sections (by detected headers) so the progress scrollbar and navigation stay usable on whole books | children done |
| RR-T40 | 2026-12-22 | chore | closed | Owner 2026-12-22: pick a project and continue its development from its tickets; RapidRead's open tickets are checked against the code and the stale ones closed | findings in its note; d1ca6df, bab332d, 97176e4 |
| RR-T41 | 2026-12-22 | feature | closed | Engine: Chapters.detect finds a document's chapters from its heading lines (numbered, roman, named, capitals, article headings), skipping tables of contents and repeated page headers, with JUnit tests | d1ca6df |
| RR-T42 | 2026-12-22 | feature | closed | Reader: the position scrubber and time left cover the current chapter, with previous/next chapter, a chapter list and whole-book progress; documents without headings read as before | bab332d |
| RR-T43 | 2026-12-22 | fix | closed | docs/overview.md still says v0.1.0 with file import not built, and the Play runbook says screenshots are still to capture; all are built and closed | 97176e4 |
| RR-T44 | 2026-12-22 | chore | open | Owner only: upload key made and backed up, GitHub Pages on for the privacy URL (404 on 2026-12-22), real icon and feature graphic accepted, screenshots approved, Play Console app created and first bundle uploaded (docs/PLAY_RELEASE_RUNBOOK.md) | — |
| RR-T45 | 2026-12-22 | feature | closed | Owner 2026-12-22: keep going until RapidRead is publish ready; PlayPublish gets the config and script that put it online with icons, graphics and descriptions ready | 9e6e5d6 |
| RR-T46 | 2026-12-22 | fix | closed | The app targets API 35 but Google Play refuses new apps below API 36 since 2026-08-31: compileSdk/targetSdk 36 on an Android Gradle Plugin that supports it | baf1b9c |
| RR-T47 | 2026-12-22 | feature | closed | The launcher icon is a placeholder chevron: the Read mark with the red focus letter becomes the adaptive and legacy launcher icon, matching the Play icon and feature graphic (no alpha) | 73690b6 |
| RR-T48 | 2026-12-22 | feature | closed | Store screenshots show an older reader and Play's current shapes are not met: retake phone and tablets at 16:9/9:16 and foldable at 1:1, 4:3 and 10:16, without alpha, chapters included | 6affef5 |
| RR-T49 | 2026-12-22 | fix | closed | On a 16:9 phone the paused reader squeezes the chapter bar out, cuts the snippet off and shows the same passage twice; navigation must always fit | a7dbdba |
