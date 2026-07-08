package com.scanline.app.library

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Simple, dependency-free persistence for saved scans. Everything stays on the device:
 * each document is a PDF plus a JPEG thumbnail under filesDir/library, indexed by a small
 * JSON manifest (index.json). No database, no network, nothing leaves the phone.
 */
object LibraryStore {

    private fun dir(context: Context): File =
        File(context.filesDir, "library").apply { mkdirs() }

    private fun indexFile(context: Context): File = File(dir(context), "index.json")

    /** Persists an already-built PDF into the library, with a thumbnail and metadata. */
    fun save(
        context: Context,
        pdf: File,
        thumbnail: Bitmap,
        name: String,
        pageCount: Int
    ): SavedDoc {
        val id = "doc_" + UUID.randomUUID().toString().take(8)
        val d = dir(context)
        val pdfDest = File(d, "$id.pdf")
        pdf.copyTo(pdfDest, overwrite = true)

        val thumbDest = File(d, "$id.jpg")
        FileOutputStream(thumbDest).use { thumbnail.compress(Bitmap.CompressFormat.JPEG, 82, it) }

        val doc = SavedDoc(
            id = id,
            name = name,
            createdAt = System.currentTimeMillis(),
            pageCount = pageCount,
            sizeBytes = pdfDest.length(),
            pdfPath = pdfDest.absolutePath,
            thumbPath = thumbDest.absolutePath
        )

        val all = readAll(context).toMutableList()
        all.add(0, doc)
        writeAll(context, all)
        return doc
    }

    /** All saved docs, newest first, skipping any whose files went missing. */
    fun list(context: Context): List<SavedDoc> =
        readAll(context)
            .filter { File(it.pdfPath).exists() }
            .sortedByDescending { it.createdAt }

    fun rename(context: Context, id: String, newName: String) {
        val all = readAll(context).map {
            if (it.id == id) it.copy(name = newName) else it
        }
        writeAll(context, all)
    }

    fun delete(context: Context, id: String) {
        val all = readAll(context)
        all.firstOrNull { it.id == id }?.let { doc ->
            runCatching { File(doc.pdfPath).delete() }
            runCatching { File(doc.thumbPath).delete() }
        }
        writeAll(context, all.filterNot { it.id == id })
    }

    fun fileUri(context: Context, doc: SavedDoc): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(doc.pdfPath))

    // ---- JSON manifest I/O ----

    private fun readAll(context: Context): List<SavedDoc> {
        val f = indexFile(context)
        if (!f.exists()) return emptyList()
        return try {
            val arr = JSONArray(f.readText())
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                SavedDoc(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    createdAt = o.getLong("createdAt"),
                    pageCount = o.getInt("pageCount"),
                    sizeBytes = o.getLong("sizeBytes"),
                    pdfPath = o.getString("pdfPath"),
                    thumbPath = o.getString("thumbPath")
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun writeAll(context: Context, docs: List<SavedDoc>) {
        val arr = JSONArray()
        docs.forEach { d ->
            arr.put(
                JSONObject()
                    .put("id", d.id)
                    .put("name", d.name)
                    .put("createdAt", d.createdAt)
                    .put("pageCount", d.pageCount)
                    .put("sizeBytes", d.sizeBytes)
                    .put("pdfPath", d.pdfPath)
                    .put("thumbPath", d.thumbPath)
            )
        }
        runCatching { indexFile(context).writeText(arr.toString()) }
    }
}
