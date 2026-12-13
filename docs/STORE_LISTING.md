# Google Play store listing (draft)

Placeholders until the real assets land (MAT-T657): the app icon (`app/src/main/res/mipmap-*/ic_launcher*.png`,
`drawable/ic_launcher_foreground.xml`) and the 1024x500 feature graphic (`assets/store/feature-graphic-placeholder.png`).
Swap them in place; nothing else needs to change.

## Short description (max 80 characters, 67 used)

```
Speed read with RSVP: flash chunks of words at your ideal WPM pace.
```

## Full description

```
RapidRead is a free speed-reading app built around Rapid Serial Visual Presentation (RSVP) -
also called word-chunking - which flashes your text one word (or a small chunk of words) at a
time, right where your eyes are already resting. Because you never have to scan across a line,
RSVP sharply reduces eye movement (saccades) and slows the inner voice that silently narrates
every word as you read it - two of the biggest limits on reading speed.

Paste any text and set your pace anywhere from 100 to 1000 words per minute. Pick how many words
flash together (1 to 5), and turn on Smart Pacing to automatically linger a beat longer on long or
unusual words and at the end of clauses and sentences, so comprehension keeps up with speed. Every
word centers on its Optimal Recognition Point, the exact letter your eye should land on, so
there's nothing to track and nowhere for your eyes to wander.

RapidRead is unlimited and free to use - no word caps, no subscription - and is designed to work
the same on a phone, a 7" or 10" tablet, and a foldable, in portrait or landscape, light or dark.
```

## Why this wording (competitive context, MAT-T656/MAT-T657)

The brief named Read Fast (`read.fast.app`), Spreeder, SwiftRead, AccelaReader, Outread and
BlipRead as the bar to clear. Each has a gap the copy above (and the SPEC's feature backlog) is
aimed at:

- Spreeder's free tier caps pasted text at 200 words; RapidRead's is unlimited.
- Outread's WPM range (100-1000) is matched exactly, not undercut.
- AccelaReader's chunk-size control and stopword skipping, and BlipRead's library import, are the
  model for RapidRead's own chunk-size slider and (ticketed, not yet built) file-library import.
- Smart Pacing and ORP centering go beyond plain fixed-WPM RSVP (what Outread/AccelaReader ship
  today) toward what Spreeder and Read Fast gate behind a paid "smart"/"adaptive" tier - offered
  here for free.

## Developer attribution (same as TrekUI, see AUTHORS.md)

Published on Google Play by MindAttic LLC, developed with GunGreenEyes (creator: original proof of concept and
early versions). Credit both in the Play Console listing's "Developer" contact/about text the same way
TrekUI's listing does, once that listing is set up.

## Still open (see the ticket tree under MAT-T657)

- Real icon + feature graphic once supplied.
- Screenshots: phone, 7" tablet, 10" tablet, foldable (Android.Emulator.Suite device matrix,
  seeded from TrekUI's own test matrix).
- File import: PDF, EPUB, DOCX, plain .txt files (today: paste text only).
