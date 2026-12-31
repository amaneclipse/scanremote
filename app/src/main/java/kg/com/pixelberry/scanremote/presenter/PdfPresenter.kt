// ScanRemote. Copyright (c) 2026 Aman Musaliev. MIT License.
package kg.com.pixelberry.scanremote.presenter

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

data class PresentationState(
    val isLoaded: Boolean = false,
    val fileName: String = "",
    val currentPage: Int = 0,
    val pageCount: Int = 0,
    val isBlackScreen: Boolean = false,
    val laserActive: Boolean = false,
    val laserX: Float = 0f,
    val laserY: Float = 0f,
    val startTimeMs: Long = 0L
)

class PdfPresenter(private val context: Context) {

    private val renderLock = Any()

    private var fileDescriptor: ParcelFileDescriptor? = null
    private var pdfRenderer: PdfRenderer? = null
    private var currentPdfFile: File? = null

    private val _stateFlow = MutableStateFlow(PresentationState())
    val stateFlow: StateFlow<PresentationState> get() = _stateFlow

    init {
        cleanOldPresentations()
    }

    suspend fun loadPdfFromStream(inputStream: InputStream, originalFileName: String): Result<Int> = withContext(Dispatchers.IO) {
        val presentationsDir = File(context.filesDir, "presentations").apply { mkdirs() }
        val tempFile = File(presentationsDir, "upload_${System.currentTimeMillis()}.tmp")
        val targetFile = File(presentationsDir, "current_presentation.pdf")

        try {
            var totalBytesRead = 0L
            val buffer = ByteArray(128 * 1024)
            FileOutputStream(tempFile).use { out ->
                var read: Int
                while (inputStream.read(buffer).also { read = it } != -1) {
                    totalBytesRead += read
                    if (totalBytesRead > MAX_FILE_SIZE_BYTES) {
                        tempFile.delete()
                        return@withContext Result.failure(IllegalArgumentException("File size exceeds 200 MB limit"))
                    }
                    out.write(buffer, 0, read)
                }
            }

            val headerBytes = ByteArray(5)
            tempFile.inputStream().use { it.read(headerBytes) }
            val headerStr = String(headerBytes, Charsets.US_ASCII)
            if (!headerStr.startsWith("%PDF")) {
                tempFile.delete()
                return@withContext Result.failure(IllegalArgumentException("File is not a valid PDF document"))
            }

            closeCurrentPdf()
            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            fileDescriptor = ParcelFileDescriptor.open(targetFile, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = PdfRenderer(fileDescriptor!!)
            pdfRenderer = renderer
            currentPdfFile = targetFile

            val pageCount = renderer.pageCount
            val now = System.currentTimeMillis()

            _stateFlow.value = PresentationState(
                isLoaded = true,
                fileName = originalFileName,
                currentPage = 0,
                pageCount = pageCount,
                isBlackScreen = false,
                startTimeMs = now
            )

            Log.i(TAG, "Successfully loaded PDF presentation: $originalFileName ($pageCount pages)")
            Result.success(pageCount)
        } catch (e: Exception) {
            if (tempFile.exists()) tempFile.delete()
            Log.e(TAG, "Failed to load PDF presentation", e)
            Result.failure(e)
        }
    }

    suspend fun renderPageBitmap(pageIndex: Int, targetWidth: Int = 1920, targetHeight: Int = 1080): Bitmap? =
        withContext(Dispatchers.IO) { renderPage(pageIndex, targetWidth, targetHeight) }

    // PdfRenderer allows one open page at a time, while the TV and a phone may ask together.
    private fun renderPage(pageIndex: Int, targetWidth: Int, targetHeight: Int): Bitmap? = synchronized(renderLock) {
        val renderer = pdfRenderer ?: return null
        if (pageIndex < 0 || pageIndex >= renderer.pageCount) return null
        try {
            renderer.openPage(pageIndex).use { page ->
                val scale = minOf(targetWidth.toFloat() / page.width, targetHeight.toFloat() / page.height)
                val bitmap = Bitmap.createBitmap(
                    (page.width * scale).toInt().coerceAtLeast(1),
                    (page.height * scale).toInt().coerceAtLeast(1),
                    Bitmap.Config.ARGB_8888
                )
                // PDF pages have no paper of their own: without this, black text vanishes on the black screen.
                bitmap.eraseColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bitmap
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error rendering page $pageIndex", e)
            null
        }
    }

    fun nextSlide(): Boolean {
        val current = _stateFlow.value
        if (!current.isLoaded) return false
        if (current.currentPage < current.pageCount - 1) {
            _stateFlow.value = current.copy(currentPage = current.currentPage + 1)
            return true
        }
        return false
    }

    fun prevSlide(): Boolean {
        val current = _stateFlow.value
        if (!current.isLoaded) return false
        if (current.currentPage > 0) {
            _stateFlow.value = current.copy(currentPage = current.currentPage - 1)
            return true
        }
        return false
    }

    fun gotoSlide(pageIndex: Int): Boolean {
        val current = _stateFlow.value
        if (!current.isLoaded) return false
        if (pageIndex in 0 until current.pageCount) {
            _stateFlow.value = current.copy(currentPage = pageIndex)
            return true
        }
        return false
    }

    fun toggleBlackScreen(enabled: Boolean? = null) {
        val current = _stateFlow.value
        val newState = enabled ?: !current.isBlackScreen
        _stateFlow.value = current.copy(isBlackScreen = newState)
    }

    fun setLaserPointer(x: Float, y: Float, active: Boolean) {
        val current = _stateFlow.value
        _stateFlow.value = current.copy(
            laserX = x.coerceIn(0f, 1f),
            laserY = y.coerceIn(0f, 1f),
            laserActive = active
        )
    }

    fun closeCurrentPdf() = synchronized(renderLock) {
        try {
            pdfRenderer?.close()
            fileDescriptor?.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error closing PdfRenderer", e)
        }
        pdfRenderer = null
        fileDescriptor = null
        _stateFlow.value = PresentationState()
    }

    private fun cleanOldPresentations() {
        try {
            val presentationsDir = File(context.filesDir, "presentations")
            if (presentationsDir.exists()) {
                val now = System.currentTimeMillis()
                presentationsDir.listFiles()?.forEach { file ->
                    if (now - file.lastModified() > MAX_FILE_AGE_MS) {
                        file.delete()
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error cleaning old presentations", e)
        }
    }

    companion object {
        private const val TAG = "PdfPresenter"
        const val MAX_FILE_SIZE_BYTES = 200 * 1024 * 1024L
        const val MAX_FILE_AGE_MS = 24 * 60 * 60 * 1000L
    }
}
