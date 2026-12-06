package com.example.data.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.core.graphics.createBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class PdfValidationResult(
    val isValid: Boolean,
    val pageCount: Int = 0,
    val sizeBytes: Long = 0L,
    val errorMessage: String? = null
)

data class PdfSearchHit(
    val pageIndex: Int,
    val snippet: String
)

class PdfEngine(private val context: Context) {

    private val renderMutex = Mutex()

    suspend fun resolveLocalPdfFile(
        bookId: String,
        sourceType: String,
        pathOrUri: String
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val cacheDir = File(context.cacheDir, "pdf_cache").apply { mkdirs() }
            val safeFile = File(cacheDir, "${bookId}_${sourceType.lowercase()}.pdf")

            when (sourceType) {
                "ASSET" -> {
                    if (!safeFile.exists() || safeFile.length() == 0L) {
                        context.assets.open(pathOrUri).use { input ->
                            FileOutputStream(safeFile).use { output ->
                                input.copyTo(output)
                            }
                        }
                    }
                    safeFile
                }
                "LOCAL_URI" -> {
                    val uri = Uri.parse(pathOrUri)
                    if (uri.scheme == "file" && uri.path != null) {
                        val f = File(uri.path!!)
                        require(f.exists()) { "PDF file not found on device." }
                        f
                    } else {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            FileOutputStream(safeFile).use { output ->
                                input.copyTo(output)
                            }
                        } ?: error("Unable to open selected PDF URI.")
                        safeFile
                    }
                }
                "REMOTE_URL" -> {
                    if (!safeFile.exists() || safeFile.length() == 0L) {
                        val conn = (URL(pathOrUri).openConnection() as HttpURLConnection).apply {
                            connectTimeout = 10_000
                            readTimeout = 15_000
                        }
                        conn.inputStream.use { input ->
                            FileOutputStream(safeFile).use { output ->
                                input.copyTo(output)
                            }
                        }
                    }
                    safeFile
                }
                else -> error("Unsupported PDF source type: $sourceType")
            }
        }
    }

    suspend fun getPageCount(file: File): Int = withContext(Dispatchers.IO) {
        renderMutex.withLock {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    renderer.pageCount
                }
            }
        }
    }

    suspend fun renderPage(
        file: File,
        pageIndex: Int,
        targetWidthPx: Int = 1080
    ): Bitmap? = withContext(Dispatchers.IO) {
        renderMutex.withLock {
            if (!file.exists()) return@withLock null
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@withLock null
                    renderer.openPage(pageIndex).use { page ->
                        val width = targetWidthPx.coerceIn(480, 1800)
                        val height = ((width.toFloat() / page.width.coerceAtLeast(1)) * page.height)
                            .toInt()
                            .coerceAtLeast(100)
                        val bitmap = createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        Canvas(bitmap).drawColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    }
                }
            }
        }
    }

    suspend fun copyToPrivateDownloads(
        sourceFile: File,
        userId: String,
        bookId: String
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "downloads/$userId").apply { mkdirs() }
        val dest = File(dir, "$bookId.pdf")
        sourceFile.copyTo(dest, overwrite = true)
        dest
    }

    suspend fun validatePdfUri(uri: Uri, maxMb: Int): PdfValidationResult = withContext(Dispatchers.IO) {
        runCatching {
            val temp = File(context.cacheDir, "validate_${System.currentTimeMillis()}.pdf")
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(temp).use { output -> input.copyTo(output) }
                } ?: return@runCatching PdfValidationResult(false, errorMessage = "Cannot open PDF file.")

                val size = temp.length()
                val maxBytes = maxMb.toLong() * 1024L * 1024L
                if (size <= 16L) {
                    return@runCatching PdfValidationResult(false, errorMessage = "PDF file is empty or corrupted.")
                }
                if (size > maxBytes) {
                    return@runCatching PdfValidationResult(
                        false,
                        errorMessage = "PDF exceeds platform limit of $maxMb MB."
                    )
                }

                // Verify %PDF- magic header
                val header = ByteArray(5)
                temp.inputStream().use { it.read(header) }
                if (String(header, Charsets.US_ASCII) != "%PDF-") {
                    return@runCatching PdfValidationResult(
                        false,
                        errorMessage = "Invalid file signature. Only genuine PDF documents are allowed."
                    )
                }

                val pages = renderMutex.withLock {
                    ParcelFileDescriptor.open(temp, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                        PdfRenderer(pfd).use { it.pageCount }
                    }
                }
                if (pages <= 0) {
                    return@runCatching PdfValidationResult(false, errorMessage = "PDF contains 0 readable pages.")
                }
                PdfValidationResult(isValid = true, pageCount = pages, sizeBytes = size)
            } finally {
                temp.delete()
            }
        }.getOrElse { err ->
            PdfValidationResult(false, errorMessage = err.localizedMessage ?: "PDF validation failed.")
        }
    }

    suspend fun searchTextInPdf(file: File, query: String): List<PdfSearchHit> = withContext(Dispatchers.IO) {
        val needle = query.trim()
        if (needle.length < 2 || !file.exists() || file.length() > 15 * 1024 * 1024L) {
            return@withContext emptyList()
        }
        val raw = runCatching { file.readBytes().toString(Charsets.ISO_8859_1) }.getOrNull()
            ?: return@withContext emptyList()

        // Split roughly by PDF /Type /Page streams so page indices line up for uncompressed academic PDFs
        val streamChunks = raw.split("stream\n")
            .drop(1)
            .map { it.substringBefore("\nendstream") }

        val hits = mutableListOf<PdfSearchHit>()
        val parenTextRegex = Regex("\\(([^()]{2,200})\\)\\s*Tj")
        streamChunks.forEachIndexed { idx, chunk ->
            val extracted = parenTextRegex.findAll(chunk)
                .map { it.groupValues[1].replace("\\(", "(").replace("\\)", ")") }
                .joinToString(" ")
            val matchIndex = extracted.indexOf(needle, ignoreCase = true)
            if (matchIndex >= 0) {
                val start = (matchIndex - 24).coerceAtLeast(0)
                val end = (matchIndex + needle.length + 48).coerceAtMost(extracted.length)
                hits.add(
                    PdfSearchHit(
                        pageIndex = idx,
                        snippet = extracted.substring(start, end).trim()
                    )
                )
            }
        }
        hits
    }

    fun formatFileSize(bytes: Long): String {
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return if (mb >= 1.0) "%.1f MB".format(mb) else "%.0f KB".format(kb.coerceAtLeast(1.0))
    }
}
