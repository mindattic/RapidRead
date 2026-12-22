# RapidRead

RapidRead is a collaboration, the same way [TrekUI](https://github.com/mindattic/TrekUI) is:
[GunGreenEyes](https://github.com/GunGreenEyes) built the original proof of concept and the early versions, and
[MindAttic LLC](https://github.com/mindattic) (Ryan DeBraal) develops and publishes it with them. See
[AUTHORS.md](../AUTHORS.md).

RapidRead is a free Android speed-reading app. It uses Rapid Serial Visual Presentation (RSVP) - also called
word-chunking - to flash text one word, or a small chunk of words, at a time at an adjustable words-per-minute
(WPM) pace. Because the eye never has to scan across a line, RSVP cuts eye movement (saccades) and slows the
inner voice that silently narrates every word, the two biggest limits on how fast most people read.

## Who it's for

Anyone who wants to read articles, notes or book excerpts faster: students, researchers, and anyone who currently
uses Spreeder, SwiftRead, AccelaReader, Outread, BlipRead or Google Play's "Read Fast" (`read.fast.app`) and wants
the same idea without a word cap, a subscription, or a narrower WPM range.

## How it works

1. On the Home screen, open a file (TXT, Markdown, PDF, EPUB, DOCX, ODT, RTF, HTML) or a web link, or paste text.
   Other apps can also share text, links and files to RapidRead.
2. Press Start reading. Each chunk is centered on its Optimal Recognition Point (ORP), the one letter the eye
   should land on, highlighted in the brand accent color.
3. Adjust WPM (100-1000) and chunk size (1-5 words) live with the sliders; toggle Smart Pacing to add extra time
   for long words and at the end of clauses and sentences.
4. Rewind or skip 10 words, or pause/resume, at any point.

## Architecture

- `engine/Chunker.kt` - pure Kotlin: tokenizing, chunking, per-chunk hold-time (plain RSVP formula, or Smart
  Pacing's length/punctuation-aware timing), and ORP index calculation. No Android dependency, fully unit-tested
  (`app/src/test/.../ChunkerTest.kt`).
- `engine/Chapters.kt` - pure Kotlin: finds a document's chapters from its heading lines (numbered, bare roman
  numerals in sequence, prologue/epilogue and the like; otherwise standalone article headings), skipping tables of
  contents and page headers a PDF repeats. It runs each time a text is opened, so nothing extra is stored. With
  chapters, the reader's slider and time left cover the current chapter; N and P on a keyboard move between them.
- `data/ReaderSettings.kt` - WPM, chunk size, Smart Pacing and theme, persisted with Jetpack DataStore.
- `ui/ReaderViewModel.kt` - owns the playback loop (a coroutine that delays by each chunk's hold time) and exposes
  a single `StateFlow<ReaderUiState>`.
- `ui/*Screen.kt` - Jetpack Compose, Material 3. `ReaderScreen` switches from a single column (phone portrait) to
  a two-pane reader+controls layout at a 600dp width breakpoint, so it adapts to a tablet or an unfolded foldable
  without a separate code path; `MainActivity` keeps the activity alive across a fold/unfold (`configChanges`).

## Status

v1.0.0: every feature of the current milestone is built; it is not on Google Play yet. See `docs/RELEASE.md` for the current milestone and
`docs/SPEC.md` for the full planned product, including the features queued to go further than the apps above.
