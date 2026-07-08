package com.scanline.app.library

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.scanline.app.capture.CaptureViewModel
import com.scanline.app.pdf.openPdf
import com.scanline.app.pdf.sharePdf
import com.scanline.app.ui.theme.BorderCol
import com.scanline.app.ui.theme.Danger
import com.scanline.app.ui.theme.Ink2
import com.scanline.app.ui.theme.Mono
import com.scanline.app.ui.theme.Muted
import com.scanline.app.ui.theme.Muted2
import com.scanline.app.ui.theme.OnScan
import com.scanline.app.ui.theme.Panel
import com.scanline.app.ui.theme.Panel2
import com.scanline.app.ui.theme.Scan
import com.scanline.app.ui.theme.TextCol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LibraryScreen(vm: CaptureViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val docs by vm.library.collectAsState()

    LaunchedEffect(Unit) { vm.loadLibrary(context) }

    var renaming by remember { mutableStateOf<SavedDoc?>(null) }
    var deleting by remember { mutableStateOf<SavedDoc?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Panel2)
                    .border(1.dp, BorderCol, RoundedCornerShape(10.dp))
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextCol, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Library", color = TextCol, fontWeight = FontWeight.Bold, fontSize = 19.sp)
                Text("saved on this device · private", color = Muted, fontFamily = Mono, fontSize = 11.sp)
            }
            Text(
                "${docs.size}",
                color = Scan,
                fontFamily = Mono,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Panel)
                    .border(1.dp, BorderCol, CircleShape)
                    .padding(horizontal = 13.dp, vertical = 7.dp)
            )
        }

        if (docs.isEmpty()) {
            EmptyLibrary()
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                items(docs, key = { it.id }) { doc ->
                    DocRow(
                        doc = doc,
                        onOpen = { openPdf(context, LibraryStore.fileUri(context, doc)) },
                        onShare = { sharePdf(context, LibraryStore.fileUri(context, doc)) },
                        onRename = { renaming = doc },
                        onDelete = { deleting = doc }
                    )
                }
            }
        }
    }

    // Rename dialog
    renaming?.let { doc ->
        RenameDialog(
            current = doc.name,
            onConfirm = { newName ->
                vm.renameDoc(context, doc.id, newName)
                renaming = null
            },
            onDismiss = { renaming = null }
        )
    }

    // Delete confirm
    deleting?.let { doc ->
        ConfirmDeleteDialog(
            name = doc.name,
            onConfirm = {
                vm.deleteDoc(context, doc.id)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}

@Composable
private fun EmptyLibrary() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = Muted2, modifier = Modifier.size(44.dp))
            Spacer(Modifier.height(12.dp))
            Text("No saved scans yet", color = Muted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text("Convert a scan to PDF and it's saved here.", color = Muted2, fontFamily = Mono, fontSize = 11.sp)
        }
    }
}

@Composable
private fun DocRow(
    doc: SavedDoc,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val thumb by produceState<ImageBitmap?>(null, doc.thumbPath) {
        value = withContext(Dispatchers.Default) {
            runCatching { BitmapFactory.decodeFile(doc.thumbPath)?.asImageBitmap() }.getOrNull()
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(Ink2)
            .border(1.dp, BorderCol, RoundedCornerShape(11.dp))
            .clickable(onClick = onOpen)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(width = 52.dp, height = 68.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF06090D))
                .border(1.dp, BorderCol, RoundedCornerShape(6.dp))
        ) {
            thumb?.let {
                Image(
                    bitmap = it,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(Modifier.weight(1f)) {
            Text(
                doc.name,
                color = TextCol,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                "${doc.pageCount} ${if (doc.pageCount == 1) "page" else "pages"} · ${formatBytes(doc.sizeBytes)}",
                color = Scan,
                fontFamily = Mono,
                fontSize = 11.sp
            )
            Text(formatDate(doc.createdAt), color = Muted2, fontFamily = Mono, fontSize = 10.5.sp)
        }

        RowIcon(Icons.Rounded.Share, "Share", onShare)
        RowIcon(Icons.Rounded.Edit, "Rename", onRename)
        RowIcon(Icons.Rounded.DeleteOutline, "Delete", onDelete, tint = Danger)
    }
}

@Composable
private fun RowIcon(icon: ImageVector, label: String, onClick: () -> Unit, tint: Color = Muted) {
    Box(
        Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun RenameDialog(current: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(current) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Panel)
                .border(1.dp, BorderCol, RoundedCornerShape(16.dp))
                .padding(20.dp)
        ) {
            Text("Rename document", color = TextCol, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(14.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Ink2)
                    .border(1.dp, BorderCol, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    textStyle = TextStyle(color = TextCol, fontSize = 14.sp, fontFamily = Mono),
                    cursorBrush = SolidColor(Scan),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DialogButton("Cancel", Panel2, TextCol, onDismiss, Modifier.weight(1f))
                DialogButton("Save", Scan, OnScan, {
                    val name = text.trim().ifEmpty { current }
                    onConfirm(name)
                }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ConfirmDeleteDialog(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Panel)
                .border(1.dp, BorderCol, RoundedCornerShape(16.dp))
                .padding(20.dp)
        ) {
            Text("Delete this scan?", color = TextCol, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                "\u201C$name\u201D will be permanently removed from this device.",
                color = Muted,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DialogButton("Cancel", Panel2, TextCol, onDismiss, Modifier.weight(1f))
                DialogButton("Delete", Danger, OnScan, onConfirm, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DialogButton(text: String, bg: Color, fg: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

private fun formatBytes(b: Long): String = when {
    b < 1024 -> "$b B"
    b < 1024 * 1024 -> "${b / 1024} KB"
    else -> "%.2f MB".format(b / 1024.0 / 1024.0)
}

private fun formatDate(ms: Long): String =
    SimpleDateFormat("d MMM yyyy · h:mm a", Locale.getDefault()).format(Date(ms))
