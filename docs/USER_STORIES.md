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
| RR-T4 | 2026-12-13 | feature | open | Import and tokenize real files, not just pasted text, matching SwiftRead/BlipRead's format coverage and Outread's article import | — |
| RR-T5 | 2026-12-13 | feature | open | Verify phone, 7-inch tablet, 10-inch tablet and foldable (unfolded + hinge) layouts via Android.Emulator.Suite's device catalog, same rigor as TrekUI's test matrix; capture screenshots for the store listing | — |
| RR-T6 | 2026-12-13 | feature | open | Save/reopen past texts with reading position and a simple history list, the differentiator BlipRead's library import points at, beyond one-shot paste-and-read | — |
| RR-T7 | 2026-12-13 | feature | open | Keyboard shortcuts and stopword skipping (AccelaReader), additional reading themes beyond light/dark/system, and a quick WPM presets row | — |
| RR-T8 | 2026-12-13 | feature | open | Swap in the real app icon and feature graphic Ryan supplies, capture store screenshots from the device-matrix feature, finalize docs/STORE_LISTING.md copy, and publish to Google Play (same developer attribution as TrekUI, see AUTHORS.md) | — |
| RR-T9 | 2026-12-13 | docs | closed | Write the release charter and full product spec for RapidRead per MindAttic's docs conventions (MAT-T319, MAT-T360) | 87a651a |
| RR-T10 | 2026-12-13 | feature | closed | System file picker (ACTION_OPEN_DOCUMENT) loads a .txt file's contents into the reader the same way pasted text does | b85dfb8 |
| RR-T11 | 2026-12-13 | feature | closed | Extract text from a text-based PDF in page order using PdfBox-Android, matching SwiftRead's PDF support | e735488 |
| RR-T12 | 2026-12-13 | feature | open | Extract chapter text in order from an EPUB using epublib, matching SwiftRead/BlipRead's EPUB support | — |
| RR-T13 | 2026-12-13 | feature | open | Extract paragraph text from a .docx file, matching SwiftRead's format coverage | — |
| RR-T14 | 2026-12-13 | feature | closed | Paste or share a web link to a document (txt/pdf/epub/docx) and download+import it through the same TextImporter dispatch, instead of only local files | 0ad7c77 |
| RR-T15 | 2026-12-13 | feature | closed | Track the last ~10 imported files (name, uri, timestamp) and show them as one-tap chips/list on HomeScreen, so reopening a document doesn't mean hunting through the OS file picker every time | 0ad7c77 |
