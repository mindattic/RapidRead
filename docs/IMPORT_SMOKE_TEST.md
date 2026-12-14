# Import smoke test (RR-T22)

End-to-end proof that every import path lands clean text in the reader and library, on a real
device build. Re-run it whenever an importer changes.

## How

1. `python -I scripts/capture/make-sample-docs.py <outdir>` writes one small sample per format
   (TXT, Markdown, HTML, RTF, PDF, EPUB with two chapters, DOCX, ODT).
2. Install a **debug** build on an emulator and copy the samples into the app's private storage
   (`adb push` to `/data/local/tmp`, then `cat … | run-as com.mindattic.rapidread sh -c 'cat > files/in/…'`).
   Files pushed by adb into `/sdcard/Android/data/<pkg>` are not readable by the app on Android 11+,
   so don't use that path.
3. Open each with `am start -a android.intent.action.VIEW -d file:///data/user/0/com.mindattic.rapidread/files/in/sample.<ext> -t <mime>`
   (the "Open with" path), then read back `files/library/*.txt` with `run-as`.
4. Share a web link with `am start -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT <url>`
   (the share-sheet path; a bare link is downloaded and imported).

## Result, 2026-12-14 (Pixel 7 emulator, API 36)

| Path | Input | Result |
|---|---|---|
| Open with | sample.txt | 3 paragraphs, in order |
| Open with | sample.md | heading and emphasis stripped, `[the link](…)` became "the link" |
| Open with | sample.html | `<nav>`, `<footer>` and `<script>` dropped; `&amp;` decoded |
| Open with | sample.rtf | font/colour tables dropped; `\'e9` decoded to "é" |
| Open with | sample.pdf | text extracted by PDFBox |
| Open with | sample.epub | both chapters, in spine order |
| Open with | sample.docx | 3 paragraphs |
| Open with | sample.odt | heading and 2 paragraphs |
| Share text | plain paragraph | opened straight into the reader, saved to the library |
| Share link | en.wikipedia.org article | 700 words, titled from the page (a little page chrome remains at the start) |
| Share link, **release (R8) build** | w3.org dummy.pdf | PDF downloaded and extracted under minification |
| Library | reopen after partial read | resumed at the same word (11%, 32%) |

All eight formats, the share sheet, web links and resume work end to end. Not covered here: the
system file picker UI itself (it hands the app a `content://` URI, which goes through the same
`TextImporter.import` path) and DRM-protected EPUBs (reported as such by design).
