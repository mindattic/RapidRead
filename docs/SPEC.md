---
layer: spec
status: living
---
# RapidRead — Product specification

> The complete product, written down before it is built (owner, 2026-11-30, MAT-T360). Every epic, feature and
> story the finished product will have is listed here, built or not. The ticket tree mirrors this file one to one:
> every ID below is a ticket. Nothing gets built unless it is here, and anything taken out of here is closed wont-do
> in the tree. `docs/RELEASE.md` says which part of this the current milestone delivers.

## 1. Product definition
RapidRead is a free Android RSVP (Rapid Serial Visual Presentation) speed reader. It flashes text one word, or a
small chunk of words, at a time at an adjustable words-per-minute pace, cutting eye movement and inner-voice
pacing so the reader reads faster. It is built to match and exceed Read Fast, Spreeder, SwiftRead, AccelaReader,
Outread and BlipRead: no word cap, the same 100-1000 WPM range as the widest competitor, chunk-size and
stopword-skipping controls, a reading library, and real multi-device support (phone, tablet, foldable).

## 2. Scope boundary
### 2.1 In the product
- RSVP engine: tokenizing, word-chunking, per-chunk hold time (plain and Smart-Pacing-adjusted), ORP centering.
- Paste-text and file import (TXT, PDF, EPUB, DOCX) as reading sources.
- WPM (100-1000), chunk size (1-5 words) and Smart Pacing controls, adjustable live during reading.
- A reading library: saved texts with resume position.
- Light/dark/system themes; adaptive layout for phone, tablet and foldable.
- Google Play listing and publishing.

### 2.2 Never in the product
- Account system / cloud sync — no competitor in the brief needs one; adding it would be scope creep, not parity.
- AI-generated summaries — Spreeder's paid-tier feature, not asked for; would need a model-hosting decision first.
- Non-Android platforms (web, iOS) — SwiftRead/BlipRead's reach, but outside this product's brief.

## 3. Users and roles
- **The reader**: pastes or imports text, sets a pace and chunk size, and reads. The only role in v1.

## 4. Requirements

### E1. RapidRead: beat the RSVP speed-readers — RR-T2 — MS-1

#### F1.1 Core RSVP reading engine — RR-T3 — built
- **S1.1.1 Tokenize and chunk text** — built. Given pasted text, when it is loaded, then it is split into
  1-5-word chunks in reading order. Evidence: `engine/Chunker.kt`, `ChunkerTest.kt`.
- **S1.1.2 Time each chunk by WPM, with Smart Pacing** — built. Given a WPM and chunk, when Smart Pacing is on,
  then long words and clause/sentence ends hold longer than the plain RSVP formula. Evidence: `Chunker.holdTimeMs`.
- **S1.1.3 Center each word on its Optimal Recognition Point** — built. Given a displayed chunk, when it renders,
  then one letter is highlighted and stays in the same screen position chunk to chunk. Evidence: `RsvpWordDisplay.kt`.
- **S1.1.4 Play/pause/rewind/skip and persist WPM/chunk-size/theme** — built. Evidence: `ReaderViewModel.kt`,
  `ReaderSettings.kt`.
- **S1.1.5 Adapt to phone, tablet and foldable width** — built (600dp breakpoint, single vs. two-pane). Evidence:
  `ReaderScreen.kt`; full device-matrix verification is RR-T5, not yet done.

#### F1.2 File import: TXT, PDF, EPUB, DOCX — RR-T4 — MS-1
- **S1.2.1 Import a plain .txt file** — MS-1. As a reader, I want to open a .txt file from storage, so that I
  don't have to copy-paste it. Acceptance: given a .txt file, when opened via the system file picker, then its
  text loads into the reader the same way pasted text does.
- **S1.2.2 Import a PDF** — MS-1. Acceptance: given a text-based PDF, when imported, then its extracted text reads
  correctly in order (matches SwiftRead's PDF support).
- **S1.2.3 Import an EPUB** — MS-1. Acceptance: given an EPUB, when imported, then its chapter text reads in
  order (matches SwiftRead/BlipRead's EPUB support).
- **S1.2.4 Import a DOCX** — MS-1. Acceptance: given a .docx file, when imported, then its text reads correctly
  (matches SwiftRead's format coverage).

- **S1.2.5 Import a web article from a link (RR-T14, RR-T16)** — MS-1. Acceptance: given an http(s) link to an
  article, when opened, then the readable article text (not menus or scripts) loads, titled from the page.
- **S1.2.6 Import ODT, RTF, Markdown and HTML files (RR-T16)** — MS-1.
- **S1.2.7 Receive text, links and files from other apps (RR-T17)** — MS-1. Acceptance: share sheet
  (ACTION_SEND), "Open with" (ACTION_VIEW) and the text-selection menu (ACTION_PROCESS_TEXT) open in the reader;
  a clipboard button reads the clipboard.
- **S1.2.8 Recent files and links (RR-T15)** — built.

#### F1.3 Adaptive layout & device-matrix testing — RR-T5 — MS-1
- **S1.3.1 Register RapidRead in Android.Emulator.Suite** — MS-1. Acceptance: `apps/apps.json` has a RapidRead
  entry with a working `buildCommand`, so any device profile in the catalog can launch it.
- **S1.3.2 Verify phone, 7" tablet, 10" tablet and foldable (folded + unfolded)** — MS-1. Acceptance: the reader
  and home screens are checked at each size/orientation from the device catalog (same rigor as TrekUI's test
  matrix) with no clipped or misaligned controls.
- **S1.3.3 Capture store screenshots from the verified devices** — MS-1. Acceptance: one phone, one 7" tablet, one
  10" tablet and one foldable screenshot are saved for the Play listing.

#### F1.4 Reading library & progress — RR-T6 — MS-1
- **S1.4.1 Save an imported/pasted text with its title** — MS-1.
- **S1.4.2 Resume a saved text at its last reading position** — MS-1. Acceptance: given a text read partway
  through and closed, when reopened from the library, then it resumes at the same chunk.
- **S1.4.3 Delete a saved text** — MS-1.
- **S1.4.4 Read a whole book by chapter (RR-T39)** — built. Given a text with two or more headings, when it is open
  in the reader, then the position slider, word count and time left cover the current chapter, with previous/next
  chapter, a list of all chapters, and progress through the whole text. A text without headings reads as one piece.
  Evidence: `engine/Chapters.kt`, `ChaptersTest.kt`, `ReaderScreen.kt` (`ChapterBar`).

#### F1.5 Competitive parity controls — RR-T7 — MS-1
- **S1.5.1 Keyboard shortcuts (space to play/pause, arrows to rewind/skip)** — MS-1 (matches AccelaReader).
- **S1.5.2 Stopword skipping** — MS-1. Acceptance: given the setting is on, common stopwords (the, a, of, ...)
  flash for a shorter, fixed time regardless of WPM (matches AccelaReader).
- **S1.5.3 WPM preset chips (e.g. 250/400/600/800)** — MS-1, for one-tap speed changes.

- **S1.5.4 Speed tools (RR-T19)** — MS-1: speed ramp-up, paragraph pause, countdown, rewind-on-resume,
  sentence navigation, scrubber, tap/double-tap gestures, ±25 WPM steps, finish summary and lifetime reading stats.

#### F1.7 Reader styles & accessibility — RR-T20 — MS-1
- **S1.7.1 Colour themes** — system, light, dark, black (AMOLED), sepia, paper, high-contrast dark/light,
  solarized light/dark, midnight, forest; optional wallpaper colours on Android 12+.
- **S1.7.2 Text style** — font family, size (20-96sp, auto-shrinks long chunks to fit), letter spacing, bold.
- **S1.7.3 Focus letter** — ORP pinning or centred words, highlight colour (or none), guide marks.
- **S1.7.4 Reading screen** — paused-sentence context, progress and time remaining toggles, focus mode,
  keep-screen-on.
- **S1.7.5 Accessibility** — TalkBack labels and a single reader control with play/pause action (no
  announcement spam while flashing), reduce motion, haptics, high-contrast themes, system font scale respected,
  keyboard shortcuts.

#### F1.6 Store listing, real assets & Play publish — RR-T8 — MS-1
- **S1.6.1 Icon and feature graphic** — built: the word "Read" with its focus letter in red, drawn for the launcher,
  the Play icon and the feature graphic by `scripts/release/make-store-art.py`.
- **S1.6.2 Finalize store copy against a manual Read Fast feature/review audit** — MS-1 (noted on RR-T8; an
  automated fetch of the Play listing returned only its page title, MAT-T656).
- **S1.6.3 Publish to Google Play as `com.mindattic.rapidread`, attributed as TrekUI is** — MS-1. Evidence target:
  a live Play Store listing; AUTHORS.md already states the GunGreenEyes/MindAttic LLC relationship.

## 5. Non-functional requirements
- **Platform**: Android, minSdk 24 (Play refuses bundles below 24; see the MindAttic Play guide), compileSdk/
  targetSdk 36 (Play refuses new apps below 36 since 2026-08-31).
- **Performance**: the RSVP playback loop must not drop a frame of its own timing at any WPM 100-1000; no network
  or disk I/O on the main thread (file import runs off the main thread once built).
- **Data and storage**: reader settings via Jetpack DataStore; the reading library (RR-T6) via local storage only,
  no network.
- **Accessibility**: adjustable font size is part of F1.1's settings (follow up if not already covered); the app
  must remain usable with system font-scale changes.
- **Offline**: the entire app works with no network connection; nothing in-scope requires one.

## 6. Interfaces and dependencies
- No other MindAttic repo depends on RapidRead, and RapidRead depends on none of them at runtime.
- Build-time only: `Android.Emulator.Suite` (device-matrix testing, RR-T5) and `mindattic-agent-standard`
  (workspace conventions).

## 7. Release sequence
- **MS-1 "Beat the field"** (active, this file): everything in §4.

## 8. Change log
| Date | Change to scope | Ticket |
|---|---|---|
| 2026-12-13 | Specification written from the owner's brief and the competitor list they supplied | RR-T2 |
| 2026-12-22 | Added S1.4.4, chapters in long documents, from the owner's 2026-12-14 request | RR-T39 |
| 2026-12-14 | Owner: "as many options, styles, themes, formats and accessibility" for the Play release: added S1.2.5-S1.2.8, S1.5.4 and F1.7 | RR-T16..RR-T21 |
