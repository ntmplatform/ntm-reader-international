package com.ntmreader.international

/** A bundled component with its license (shown on the Open-source licenses screen; mirrored in LICENSES.md). */
internal data class Component(val name: String, val license: String, val url: String, val note: String = "")

internal object OpenSource {
    val COMPONENTS = listOf(
        Component("NTM Reader International", "AGPL-3.0-only", SOURCE_PAGE_URL, "This app; complete corresponding source."),
        Component("Glas BG (BRAIN++, monydochev/bgmtts 0.3.2) and its three ONNX models", "MIT", "https://github.com/monydochev/bgmtts",
            "Copyright (c) 2026 Mony Dochev"),
        Component("ONNX Runtime for Android 1.24.3", "MIT", "https://github.com/microsoft/onnxruntime"),
        Component("sherpa-onnx 1.12.23 (isolated build)", "Apache-2.0", "https://github.com/k2-fsa/sherpa-onnx"),
        Component("espeak-ng 1.52.0 (phonemizer inside sherpa-onnx and robotic fallback voice)", "GPL-3.0-or-later",
            "https://github.com/espeak-ng/espeak-ng"),
        Component("Piper voices (rhasspy/piper-voices), per-voice licenses listed below", "MIT (code); voices see list",
            "https://huggingface.co/rhasspy/piper-voices"),
        Component("Kokoro-82M", "Apache-2.0", "https://huggingface.co/hexgrad/Kokoro-82M"),
        Component("Coqui CV VITS models (NeonGecko, Common Voice CC0)", "BSD-3-Clause", "https://github.com/k2-fsa/sherpa-onnx/releases/tag/tts-models"),
        Component("MuPDF (com.artifex.mupdf:fitz 1.28.5)", "AGPL-3.0-or-later", "https://mupdf.com"),
        Component("PDFBox-Android", "Apache-2.0", "https://github.com/TomRoush/PdfBox-Android"),
        Component("DjVuLibre 3.5.30.1", "GPL-2.0-or-later", "https://djvu.sourceforge.net", "Source and build script in native/djvu."),
        Component("libmobi 0.12", "LGPL-3.0-or-later", "https://github.com/bfabiszewski/libmobi", "Built without encryption support; native/mobi."),
        Component("Tesseract4Android", "Apache-2.0", "https://github.com/adaptech-cz/Tesseract4Android"),
        Component("tessdata_fast (OCR language data, downloaded on demand)", "Apache-2.0", "https://github.com/tesseract-ocr/tessdata_fast"),
        Component("jsoup", "MIT", "https://jsoup.org"),
        Component("juniversalchardet", "MPL-1.1 / GPL-2.0 / LGPL-2.1", "https://github.com/albfernandez/juniversalchardet"),
        Component("Apache Commons Compress", "Apache-2.0", "https://commons.apache.org/proper/commons-compress/"),
        Component("junrar", "UnRAR license", "https://github.com/junrar/junrar", "Extraction only; may not be used to create RAR archives."),
        Component("OkHttp", "Apache-2.0", "https://square.github.io/okhttp/"),
        Component("Kotlin, kotlinx.coroutines, kotlinx.serialization", "Apache-2.0", "https://kotlinlang.org"),
        Component("AndroidX (Compose, Material 3, Media3, Room, WorkManager, DataStore, AppCompat)", "Apache-2.0", "https://developer.android.com/jetpack"),
        Component("Coil", "Apache-2.0", "https://coil-kt.github.io/coil/"),
        Component("Google Tink", "Apache-2.0", "https://github.com/tink-crypto/tink-java"),
        Component("Literata font", "OFL-1.1", "https://github.com/googlefonts/literata"),
    )
}
