package com.scanline.app.capture

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.core.content.FileProvider
import com.scanline.app.data.Page
import com.scanline.app.data.ScanFilter
import com.scanline.app.imaging.ImageProcessor
import com.scanline.app.library.LibraryStore
import com.scanline.app.library.SavedDoc
import com.scanline.app.ocr.Ocr
import com.scanline.app.ocr.PageText
import com.scanline.app.pdf.PdfBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

/** Outcome of a PDF export, surfaced to the UI as a result sheet. */
sealed interface ExportState {
    data object Idle : ExportState
    data object Working : ExportState
    data class Done(val uri: Uri, val fileName: String, val sizeBytes: Long) : ExportState
    data class Error(val message: String) : ExportState
}

/** State of the per-page "extract text" sheet. */
sealed interface TextSheet {
    data object Idle : TextSheet
    data class Working(val pageName: String) : TextSheet
    data class Done(val pageName: String, val text: String) : TextSheet
    data class Error(val message: String) : TextSheet
}

/** Holds the working set of pages plus the globally-selected scan filter. */
class CaptureViewModel : ViewModel() {

    private val _pages = MutableStateFlow<List<Page>>(emptyList())
    val pages: StateFlow<List<Page>> = _pages.asStateFlow()

    private val _filter = MutableStateFlow(ScanFilter.ORIGINAL)
    val filter: StateFlow<ScanFilter> = _filter.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _exportState = MutableStateFlow<ExportState>(ExportState.Idle)
    val exportState: StateFlow<ExportState> = _exportState.asStateFlow()

    private val _searchable = MutableStateFlow(false)
    val searchable: StateFlow<Boolean> = _searchable.asStateFlow()

    private val _textSheet = MutableStateFlow<TextSheet>(TextSheet.Idle)
    val textSheet: StateFlow<TextSheet> = _textSheet.asStateFlow()

    private val _library = MutableStateFlow<List<SavedDoc>>(emptyList())
    val library: StateFlow<List<SavedDoc>> = _library.asStateFlow()

    private val idGen = AtomicLong(0)

    fun importUris(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            _busy.value = true
            val added = uris.mapNotNull { uri ->
                decode(context, uri)?.let { bmp ->
                    val id = idGen.incrementAndGet()
                    Page(
                        id = id,
                        name = displayName(context, uri) ?: "page-$id",
                        original = ImageProcessor.downscale(bmp),
                        filter = _filter.value
                    )
                }
            }
            if (added.isNotEmpty()) _pages.value = _pages.value + added
            _busy.value = false
        }
    }

    private fun decode(context: Context, uri: Uri): Bitmap? = try {
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
    } catch (e: Exception) {
        null
    }

    private fun displayName(context: Context, uri: Uri): String? = try {
        context.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
        }
    } catch (e: Exception) {
        null
    }

    fun setFilter(f: ScanFilter) {
        _filter.value = f
        _pages.value = _pages.value.map { it.copy(filter = f) }
    }

    fun rotate(id: Long) {
        _pages.value = _pages.value.map {
            if (it.id == id) it.copy(rotation = (it.rotation + 90) % 360) else it
        }
    }

    fun delete(id: Long) {
        _pages.value = _pages.value.filterNot { it.id == id }
    }

    fun moveUp(id: Long) = move(id, -1)

    fun moveDown(id: Long) = move(id, +1)

    private fun move(id: Long, dir: Int) {
        val list = _pages.value.toMutableList()
        val i = list.indexOfFirst { it.id == id }
        val j = i + dir
        if (i in list.indices && j in list.indices) {
            val tmp = list[i]; list[i] = list[j]; list[j] = tmp
            _pages.value = list
        }
    }

    fun clear() {
        _pages.value = emptyList()
    }

    fun setSearchable(enabled: Boolean) {
        _searchable.value = enabled
    }

    /** Extract text from a single page and show it in the text sheet. */
    fun recognizePage(page: Page) {
        viewModelScope.launch(Dispatchers.Default) {
            _textSheet.value = TextSheet.Working(page.name)
            try {
                val bmp = ImageProcessor.process(page, maxDim = 2000)
                val result = Ocr.recognize(bmp)
                val text = if (result.isEmpty) "No text found on this page." else result.fullText
                _textSheet.value = TextSheet.Done(page.name, text)
            } catch (e: Exception) {
                _textSheet.value = TextSheet.Error(e.message ?: "Couldn't read text")
            }
        }
    }

    fun dismissTextSheet() {
        _textSheet.value = TextSheet.Idle
    }

    /** Build the PDF off the main thread and expose the result (uri + size) to the UI. */
    fun export(context: Context) {
        val current = _pages.value
        if (current.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            _exportState.value = ExportState.Working
            try {
                val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
                val name = "Scanline_$stamp"

                // If searchable is on, OCR every page first, then embed the text layer.
                val ocr: Map<Long, PageText>? = if (_searchable.value) {
                    current.associate { page ->
                        val bmp = ImageProcessor.process(page, maxDim = 2000)
                        page.id to runCatching { Ocr.recognize(bmp) }
                            .getOrDefault(PageText("", emptyList()))
                    }
                } else null

                val file = PdfBuilder.build(context, current, name, ocr)
                val uri = FileProvider.getUriForFile(
                    context, "${context.packageName}.fileprovider", file
                )

                // Persist a permanent copy to the on-device library so the scan survives.
                runCatching {
                    val thumb = ImageProcessor.process(current.first(), maxDim = 400)
                    LibraryStore.save(context, file, thumb, name, current.size)
                    _library.value = LibraryStore.list(context)
                }

                _exportState.value = ExportState.Done(uri, "$name.pdf", file.length())
            } catch (e: Exception) {
                _exportState.value = ExportState.Error(e.message ?: "Export failed")
            }
        }
    }

    fun dismissExport() {
        _exportState.value = ExportState.Idle
    }

    // ---- Saved library ----

    fun loadLibrary(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            _library.value = LibraryStore.list(context)
        }
    }

    fun renameDoc(context: Context, id: String, newName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            LibraryStore.rename(context, id, newName)
            _library.value = LibraryStore.list(context)
        }
    }

    fun deleteDoc(context: Context, id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            LibraryStore.delete(context, id)
            _library.value = LibraryStore.list(context)
        }
    }
}
