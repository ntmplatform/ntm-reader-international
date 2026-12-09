# Closed-source option (not implemented)

NTM Reader International ships under **AGPL-3.0** because it links copyleft code. Selling it on Google Play is
allowed, as long as the complete source is published (Settings → Source code, store listing).

This file lists exactly what would have to change to ship it **closed-source**. None of it is implemented.

| Component | License | Used for | What a closed-source build needs |
|---|---|---|---|
| MuPDF (`com.artifex.mupdf:fitz`) | AGPL-3.0 | PDF, EPUB rendering fallback, XPS/CBZ pages, OCR page rendering | Buy a commercial MuPDF license from Artifex, **or** remove it: PDF text via PDFBox-Android (already a dependency, Apache-2.0), page rendering for OCR via `android.graphics.pdf.PdfRenderer`; EPUB/FB2/HTML already go through the app's own parser (jsoup, Apache Commons Compress) |
| espeak-ng 1.52.0 (inside sherpa-onnx for Piper/Kokoro phonemes; `libntm_espeak.so` robotic voice) | GPL-3.0-or-later | Turning text into phonemes for Piper and Kokoro voices; robotic voice for be, mk, la, id, ur, sq, ca, lb, tr, sr, bs | Rebuild sherpa-onnx without espeak-ng and supply a permissively licensed phonemizer per language (e.g. lexicon + rules, or character-based models such as the Coqui CV VITS models, which need no phonemizer); drop the robotic eSpeak voice for the 11 languages that have nothing else — they would fall back to the system voice only |
| DjVuLibre 3.5.30.1 (`libntm_djvu.so`) | GPL-2.0-or-later | DJVU books | Drop DJVU support (show "unsupported format") or license a commercial DjVu SDK |
| libmobi 0.12 (`libntm_mobi.so`) | LGPL-3.0-or-later | MOBI/AZW3 books | May stay: LGPL allows closed apps if the library stays a separately replaceable shared object and its source plus build script are offered (already in `native/mobi`). Keep the notice |
| juniversalchardet | MPL-1.1 / GPL / LGPL | Encoding fallback | May stay under MPL-1.1 (file-level copyleft only; unmodified) |
| junrar | UnRAR license | CBR comics | May stay (license allows closed use; extraction only) |

Everything else (Glas BG, ONNX Runtime, sherpa-onnx itself, Kokoro, Coqui, Piper voices, AndroidX, OkHttp,
PDFBox-Android, Tesseract, jsoup, kXML, Tink, Coil, Literata) is MIT, Apache-2.0, BSD, CC0, CC-BY(-SA) or OFL and
allows closed-source distribution with attribution. CC-BY-SA voices stay CC-BY-SA themselves, which does not affect
the app's license because they are separate downloaded data.

## Steps, in order

1. Decide on MuPDF: commercial license, or replace it (largest change: `AndroidExtraction.kt` PDF/XPS paths).
2. Replace the espeak-ng phonemizer in the sherpa-onnx build (`app/libs/sherpa-onnx-*.aar`) and remove `native/espeak`,
   `EspeakNative` and the `espeak` entries in `assets/voices/catalog.json`.
3. Remove `native/djvu`, `DjvuNative.kt` and `.djvu` from `BookFiles`.
4. Change `LICENSE` and `NOTICE`, remove the Source code row in Settings, update `OpenSource.kt` and `LICENSES.md`.
5. Have a lawyer review the final dependency list before publishing.

Note: versions already released under AGPL-3.0 stay available under AGPL-3.0 to those who received them.
