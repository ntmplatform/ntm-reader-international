package com.ntmreader.international

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.artifex.mupdf.fitz.Document
import com.github.junrar.Archive
import com.googlecode.tesseract.android.TessBaseAPI
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import okhttp3.Request
import java.io.File
import java.io.InputStream
import java.io.RandomAccessFile
import java.util.zip.ZipFile
import kotlin.math.ceil
import kotlin.math.sqrt

internal class OcrDataMissing : UserError(R.string.ocr_data_missing)

internal class AndroidExtraction(private val context: Context) {
    private val dataRoot = File(context.filesDir, "ocr")
    private val trained = File(dataRoot, "tessdata")
    private val imageExtensions = setOf("png", "jpg", "jpeg", "webp", "bmp", "gif")

    private var language = "en"

    fun ocrInstalled(language: String) = codes(language).all { File(trained, "$it.traineddata").length() > 100_000 }

    /** Installed traineddata codes, e.g. "deu", "srp_latn". */
    fun installedOcr(): List<String> = trained.listFiles().orEmpty().filter { it.name.endsWith(".traineddata") && it.length() > 100_000 }
        .map { it.name.removeSuffix(".traineddata") }.sorted()

    fun deleteOcr(code: String) { File(trained, "$code.traineddata").takeIf { it.parentFile == trained }?.delete() }

    /** Download size in bytes (HEAD requests), shown before the user confirms. */
    fun ocrSize(language: String): Long = codes(language).filterNot { File(trained, "$it.traineddata").length() > 100_000 }.sumOf { code ->
        runCatching {
            context.app.http.newCall(Request.Builder().url(url(code)).head().build()).execute().use { it.header("Content-Length")?.toLongOrNull() ?: 0 }
        }.getOrDefault(0)
    }

    private fun url(code: String) = "https://raw.githubusercontent.com/tesseract-ocr/tessdata_fast/4.1.0/$code.traineddata"

    fun downloadOcr(language: String) {
        trained.mkdirs()
        for (code in codes(language)) {
            val file = File(trained, "$code.traineddata")
            if (file.length() > 100_000) continue
            val url = url(code)
            val temporary = File(trained, "$code.download")
            try {
                context.app.http.newCall(Request.Builder().url(url).build()).execute().use { response ->
                    ensure(response.isSuccessful, R.string.ocr_data_unavailable)
                    val body = requireNotNull(response.body)
                    temporary.outputStream().use { body.byteStream().copyTo(it) }
                    ensure(temporary.length() in 100_000..40_000_000, R.string.ocr_data_invalid)
                    ensure(temporary.renameTo(file), R.string.ocr_data_save_failed)
                }
            } finally { temporary.delete() }
        }
    }

    suspend fun extract(file: File, checkpoint: File, language: String, progress: suspend (Int, Int) -> Unit): ExtractedBook {
        this.language = language
        return when (file.extension.lowercase()) {
            "pdf" -> pdf(file, checkpoint, progress)
            "cbz" -> ZipFile(file).use { zip ->
                val pages = zip.entries().asSequence().filter { !it.isDirectory && isImage(it.name) }
                    .sortedBy { naturalKey(it.name) }.take(10001).toList()
                imagePages(pages.size, checkpoint, progress) { i ->
                    ensure(pages[i].size in 1..64_000_000, R.string.page_too_large)
                    zip.getInputStream(pages[i]).use(::bitmap)
                }
            }
            "cbr" -> Archive(file).use { archive ->
                val pages = archive.fileHeaders.filter { !it.isDirectory && isImage(it.fileName) }
                    .sortedBy { naturalKey(it.fileName) }
                imagePages(pages.size, checkpoint, progress) { index ->
                    ensure(pages[index].fullUnpackSize in 1..64_000_000, R.string.page_too_large)
                    archive.getInputStream(pages[index]).use(::bitmap)
                }
            }
            "mobi", "azw3" -> mobipocket(file, progress)
            "djvu", "djv" -> djvu(file, checkpoint, progress)
            "zip" -> if (file.name.endsWith(".txt.zip", true)) zippedText(file) else BookExtraction.extract(file)
            else -> BookExtraction.extract(file)
        }
    }

    private fun zippedText(file: File): ExtractedBook = ZipFile(file).use { archive ->
        val entry = archive.entries().asSequence().firstOrNull { !it.isDirectory && it.name.endsWith(".txt", true) }
            ?: fail(R.string.archive_no_text)
        ensure(entry.size in 1..64_000_000, R.string.archive_text_too_large)
        val text = archive.getInputStream(entry).use { BulgarianText.decode(it.readBytes()).value }
        BookExtraction.fromPlain(text)
    }

    private suspend fun mobipocket(file: File, progress: suspend (Int, Int) -> Unit): ExtractedBook {
        val drmMessage = R.string.drm_protected
        RandomAccessFile(file, "r").use { input ->
            ensure(input.length() >= 90, R.string.book_corrupt)
            input.seek(78)
            val record0 = input.readInt().toLong() and 0xffffffffL
            ensure(record0 + 14 < input.length(), R.string.book_corrupt)
            input.seek(record0 + 12)
            ensure(input.readUnsignedShort() == 0, drmMessage)
        }
        if (file.extension.equals("azw3", true)) {
            runCatching { MobiNative.document(file) }.getOrNull()?.let { result ->
                progress(1, 1)
                return result
            }
        }
        val doc = runCatching { Document.openDocument(file.absolutePath) }.getOrElse {
            fail(R.string.mobi_failed)
        }
        try {
            ensure(!doc.needsPassword(), drmMessage)
            doc.layout(600f, 900f, 14f)
            val total = doc.countPages()
            val pages = mutableListOf<String>()
            for (i in 0 until total) {
                currentCoroutineContext().ensureActive()
                val page = doc.loadPage(i)
                try {
                    val text = page.toStructuredText()
                    try { pages += text.asText() } finally { text.destroy() }
                } finally { page.destroy() }
                progress(i + 1, total)
            }
            return pagedBook(pages, doc.getMetaData("info:Title"), doc.getMetaData("info:Author"))
        } finally { doc.destroy() }
    }

    private suspend fun djvu(file: File, checkpoint: File, progress: suspend (Int, Int) -> Unit): ExtractedBook =
        DjvuNative.document(file).use { book ->
            val total = book.pageCount
            ensure(total in 1..10000, R.string.djvu_no_pages)
            val values = (0 until total).map { index ->
                currentCoroutineContext().ensureActive()
                book.text(index).also { progress(index + 1, total) }
            }.toMutableList()
            if (values.any(String::isBlank)) ocrSession { tess ->
                for (index in values.indices.filter { values[it].isBlank() }) {
                    currentCoroutineContext().ensureActive()
                    values[index] = recognize(tess, checkpoint, index) { book.image(index) }
                    progress(index + 1, total)
                }
            }
            pagedBook(values)
        }

    private suspend fun pdf(file: File, checkpoint: File, progress: suspend (Int, Int) -> Unit): ExtractedBook {
        PDFBoxResourceLoader.init(context)
        return PDDocument.load(file).use { doc ->
            val total = doc.numberOfPages
            val stripper = PDFTextStripper()
            val values = (1..total).map { page ->
                currentCoroutineContext().ensureActive()
                stripper.startPage = page
                stripper.endPage = page
                stripper.getText(doc).trim().also { progress(page, total) }
            }.toMutableList()
            if (values.any(String::isBlank)) {
                if (!ocrInstalled(language)) throw OcrDataMissing()
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
                    PdfRenderer(descriptor).use { renderer ->
                        ocrSession { tess ->
                            for (i in values.indices.filter { values[it].isBlank() }) {
                                currentCoroutineContext().ensureActive()
                                values[i] = recognize(tess, checkpoint, i) {
                                    renderer.openPage(i).use { page ->
                                        val scale = (300f / 72f).coerceAtMost(sqrt(16_000_000f / (page.width.toFloat() * page.height)))
                                        Bitmap.createBitmap(ceil(page.width * scale).toInt(), ceil(page.height * scale).toInt(),
                                            Bitmap.Config.ARGB_8888).also { bitmap ->
                                            bitmap.eraseColor(android.graphics.Color.WHITE)
                                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                        }
                                    }
                                }
                                progress(i + 1, total)
                            }
                        }
                    }
                }
            }
            pagedBook(values, doc.documentInformation.title, doc.documentInformation.author)
        }
    }

    private suspend fun imagePages(count: Int, checkpoint: File, progress: suspend (Int, Int) -> Unit,
                                   image: (Int) -> Bitmap): ExtractedBook {
        ensure(count in 1..10000, R.string.ocr_no_pages)
        val pages = ocrSession { tess ->
            (0 until count).map { i ->
                currentCoroutineContext().ensureActive()
                recognize(tess, checkpoint, i) { image(i) }.also { progress(i + 1, count) }
            }
        }
        return pagedBook(pages)
    }

    private suspend fun <T> ocrSession(body: suspend (TessBaseAPI) -> T): T {
        if (!ocrInstalled(language)) throw OcrDataMissing()
        val tess = TessBaseAPI()
        try {
            ensure(tess.init(dataRoot.absolutePath, codes(language).joinToString("+")), R.string.ocr_load_failed)
            return body(tess)
        } finally { tess.recycle() }
    }

    private fun recognize(tess: TessBaseAPI, checkpoint: File, index: Int, image: () -> Bitmap): String {
        checkpoint.mkdirs()
        val page = File(checkpoint, "$index.txt")
        if (page.exists()) return page.readText()
        val bitmap = image()
        try {
            tess.setImage(bitmap)
            val text = tess.utF8Text.orEmpty()
            val temp = File(checkpoint, "$index.tmp")
            temp.writeText(text)
            ensure(temp.renameTo(page), R.string.ocr_page_save_failed)
            return text
        } finally { tess.clear(); bitmap.recycle() }
    }

    private fun pagedBook(pages: List<String>, title: String? = null, author: String? = null): ExtractedBook {
        val lines = pages.map { it.trim().lines() }
        val recurring = lines.flatMap { it.take(1) + it.takeLast(1) }.map(String::trim)
            .filter { it.isNotBlank() && it.length < 150 }.groupingBy { it }.eachCount()
            .filterValues { it >= maxOf(3, (pages.size * .6).toInt()) }.keys
        val values = lines.map { page ->
            page.filterIndexed { i, line ->
                !(i == 0 || i == page.lastIndex) || line.trim() !in recurring && !line.trim().matches(Regex("\\d+"))
            }.joinToString("\n")
        }
        return BookExtraction.fromPlain(values.joinToString("\n\n")).copy(title = title, author = author)
    }

    private fun isImage(name: String) = name.substringAfterLast('.').lowercase() in imageExtensions
    private fun naturalKey(name: String) = Regex("\\d+").replace(name.lowercase()) { it.value.padStart(12, '0') }
    private fun bitmap(input: InputStream): Bitmap {
        val bytes = input.readBytes()
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        ensure(options.outWidth > 0 && options.outHeight > 0, R.string.page_image_corrupt)
        var scale = 1
        while ((options.outWidth.toLong() / scale) * (options.outHeight.toLong() / scale) > 16_000_000L) scale *= 2
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = scale })
            ?: fail(R.string.page_image_failed)
    }

    companion object {
        /** Tesseract (tessdata_fast, Apache-2.0) codes per book language; English is always added for mixed text. */
        private val TESS = mapOf("en" to listOf("eng"), "zh" to listOf("chi_sim"), "hi" to listOf("hin"), "es" to listOf("spa"),
            "ar" to listOf("ara"), "fr" to listOf("fra"), "bn" to listOf("ben"), "pt" to listOf("por"), "id" to listOf("ind"),
            "ur" to listOf("urd"), "bg" to listOf("bul"), "el" to listOf("ell"), "da" to listOf("dan"), "et" to listOf("est"),
            "ga" to listOf("gle"), "it" to listOf("ita"), "lv" to listOf("lav"), "lt" to listOf("lit"), "mt" to listOf("mlt"),
            "de" to listOf("deu"), "nl" to listOf("nld"), "pl" to listOf("pol"), "ro" to listOf("ron"), "sk" to listOf("slk"),
            "sl" to listOf("slv"), "hu" to listOf("hun"), "fi" to listOf("fin"), "hr" to listOf("hrv"), "cs" to listOf("ces"),
            "sv" to listOf("swe"), "sq" to listOf("sqi"), "be" to listOf("bel"), "bs" to listOf("bos"), "is" to listOf("isl"),
            "ca" to listOf("cat"), "lb" to listOf("ltz"), "mk" to listOf("mkd"), "nb" to listOf("nor"), "ru" to listOf("rus"),
            "sr" to listOf("srp", "srp_latn"), "tr" to listOf("tur"), "uk" to listOf("ukr"), "cnr" to listOf("srp_latn"), "la" to listOf("lat"))

        fun codes(language: String) = (TESS[BookLanguage.base(language)] ?: listOf("eng")) .plus("eng").distinct()

        /** Display name of a traineddata code: the language endonym, or the code. */
        fun tessName(code: String): String {
            val language = TESS.entries.firstOrNull { code in it.value && it.key != "cnr" }?.key
            return when {
                code == "srp_latn" -> "Srpski (latinica)"
                language != null -> BookLanguage.endonym(language)
                else -> code
            }
        }
    }
}
