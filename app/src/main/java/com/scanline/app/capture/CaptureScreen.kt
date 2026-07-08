package com.scanline.app.capture

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.scanline.app.data.Page
import com.scanline.app.data.ScanFilter
import com.scanline.app.imaging.ImageProcessor
import com.scanline.app.ocr.copyText
import com.scanline.app.ocr.shareText
import com.scanline.app.pdf.openPdf
import com.scanline.app.pdf.sharePdf
import com.scanline.app.pdf.shareToWhatsApp
import com.scanline.app.scan.SmartScan
import com.scanline.app.scan.findActivity
import com.scanline.app.ui.theme.Amber
import com.scanline.app.ui.theme.BorderCol
import com.scanline.app.ui.theme.BorderLit
import com.scanline.app.ui.theme.Danger
import com.scanline.app.ui.theme.Ink2
import com.scanline.app.ui.theme.Mono
import com.scanline.app.ui.theme.Muted
import com.scanline.app.ui.theme.Muted2
import com.scanline.app.ui.theme.OnScan
import com.scanline.app.ui.theme.Panel
import com.scanline.app.ui.theme.Panel2
import com.scanline.app.ui.theme.Scan
import com.scanline.app.ui.theme.ScanDim
import com.scanline.app.ui.theme.TextCol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun CaptureScreen(vm: CaptureViewModel = viewModel(), onOpenLibrary: () -> Unit = {}, onOpenHelp: () -> Unit = {}) {
    val context = LocalContext.current
    val pages by vm.pages.collectAsState()
    val filter by vm.filter.collectAsState()
    val exportState by vm.exportState.collectAsState()
    val searchable by vm.searchable.collectAsState()
    val textSheet by vm.textSheet.collectAsState()

    val pickImages = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(20)
    ) { uris -> vm.importUris(context, uris) }

    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    val takePicture = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success -> if (success) cameraUri?.let { vm.importUris(context, listOf(it)) } }

    val launchPicker = {
        pickImages.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    // Smart Scan (ML Kit): full-screen scan flow returns clean page images into our pipeline.
    val smartScanLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val scan = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            val uris = scan?.pages?.mapNotNull { it.imageUri } ?: emptyList()
            if (uris.isNotEmpty()) vm.importUris(context, uris)
        }
    }
    val startSmartScan: () -> Unit = {
        val activity = context.findActivity()
        if (activity == null) {
            Toast.makeText(context, "Couldn't start the scanner here", Toast.LENGTH_SHORT).show()
        } else {
            SmartScan.client().getStartScanIntent(activity)
                .addOnSuccessListener { sender ->
                    smartScanLauncher.launch(IntentSenderRequest.Builder(sender).build())
                }
                .addOnFailureListener { e ->
                    Toast.makeText(
                        context,
                        "Smart Scan needs Google Play services: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            Unit
        }
    }

    Box(Modifier.fillMaxSize()) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        TopBar(pageCount = pages.size, onOpenLibrary = onOpenLibrary, onOpenHelp = onOpenHelp)
        Spacer(Modifier.height(14.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item { SectionLabel("01", "Capture & pages") }
            item { ScannerDropZone(onClick = startSmartScan) }
            item {
                CaptureButtons(
                    onImport = launchPicker,
                    onCamera = {
                        val uri = createImageUri(context)
                        cameraUri = uri
                        takePicture.launch(uri)
                    },
                    onClear = vm::clear,
                    canClear = pages.isNotEmpty()
                )
            }

            item { Spacer(Modifier.height(2.dp)) }
            item { SectionLabel("02", "Scan filter") }
            item { FilterBar(selected = filter, onSelect = vm::setFilter) }

            if (pages.isEmpty()) {
                item { EmptyState() }
            } else {
                items(pages, key = { it.id }) { page ->
                    val index = pages.indexOfFirst { it.id == page.id }
                    PageRow(
                        page = page,
                        index = index,
                        total = pages.size,
                        onRotate = { vm.rotate(page.id) },
                        onDelete = { vm.delete(page.id) },
                        onUp = { vm.moveUp(page.id) },
                        onDown = { vm.moveDown(page.id) },
                        onExtract = { vm.recognizePage(page) }
                    )
                }
            }

            item { Spacer(Modifier.height(6.dp)) }
            item { SearchableToggle(checked = searchable, onCheckedChange = vm::setSearchable) }
            item { ExportBar(enabled = pages.isNotEmpty(), onExport = { vm.export(context) }) }
            item { Spacer(Modifier.height(20.dp)) }
            item { CreditsFooter(onCoffee = { openSupportLink(context) }, onCall = { dialNumber(context, "+919979568484") }) }
        }
    }

        // Building overlay
        if (exportState is ExportState.Working) {
            WorkingOverlay()
        }

        // Success — offer Open / WhatsApp / Share
        (exportState as? ExportState.Done)?.let { done ->
            ExportResultDialog(
                done = done,
                onOpen = { openPdf(context, done.uri) },
                onWhatsApp = { shareToWhatsApp(context, done.uri) },
                onShare = { sharePdf(context, done.uri) },
                onDismiss = { vm.dismissExport() }
            )
        }

        // Failure — surface and reset
        (exportState as? ExportState.Error)?.let { err ->
            LaunchedEffect(err) {
                Toast.makeText(context, err.message, Toast.LENGTH_LONG).show()
                vm.dismissExport()
            }
        }

        // Extract-text sheet
        when (val ts = textSheet) {
            is TextSheet.Working -> WorkingOverlay(message = "Reading text on ${ts.pageName}…")
            is TextSheet.Done -> TextSheetDialog(
                pageName = ts.pageName,
                text = ts.text,
                onCopy = { copyText(context, ts.text) },
                onShare = { shareText(context, ts.text) },
                onDismiss = { vm.dismissTextSheet() }
            )
            is TextSheet.Error -> LaunchedEffect(ts) {
                Toast.makeText(context, ts.message, Toast.LENGTH_LONG).show()
                vm.dismissTextSheet()
            }
            TextSheet.Idle -> Unit
        }
    }
}

/* ----------------------------------------------------------------------- */
/* Top bar                                                                  */
/* ----------------------------------------------------------------------- */

@Composable
private fun TopBar(pageCount: Int, onOpenLibrary: () -> Unit, onOpenHelp: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ScannerLogo()
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Scanline", color = TextCol, fontWeight = FontWeight.Bold, fontSize = 19.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "scan · convert · share",
                color = Muted,
                fontFamily = Mono,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        TopBarIcon(Icons.Rounded.HelpOutline, "How to use", onOpenHelp)
        Spacer(Modifier.width(8.dp))
        TopBarIcon(Icons.Rounded.FolderOpen, "Library", onOpenLibrary, tint = Scan)
        Spacer(Modifier.width(8.dp))
        CounterPill(pageCount)
    }
}

@Composable
private fun TopBarIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit, tint: Color = Muted) {
    Box(
        Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Panel)
            .border(1.dp, BorderCol, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun ScannerLogo() {
    val transition = rememberInfiniteTransition(label = "logo")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logoSweep"
    )
    Box(
        Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(Panel2)
            .border(1.dp, BorderLit, RoundedCornerShape(11.dp))
    ) {
        Box(
            Modifier
                .padding(7.dp)
                .fillMaxSize()
                .clip(RoundedCornerShape(5.dp))
                .background(Color(0xFF0B1017))
        ) {
            val density = LocalDensity.current
            val travel = with(density) { 22.dp.toPx() }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .graphicsLayer { translationY = t * travel }
                    .background(Scan, RoundedCornerShape(3.dp))
            )
        }
    }
}

@Composable
private fun CounterPill(pageCount: Int) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Panel)
            .border(1.dp, BorderCol, CircleShape)
            .padding(horizontal = 13.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("$pageCount", color = Scan, fontFamily = Mono, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.width(5.dp))
        Text("pages", color = Muted, fontFamily = Mono, fontSize = 12.sp)
    }
}

/* ----------------------------------------------------------------------- */
/* Section label                                                            */
/* ----------------------------------------------------------------------- */

@Composable
private fun SectionLabel(number: String, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(number, color = Scan, fontFamily = Mono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(8.dp))
        Text(
            title.uppercase(),
            color = Muted,
            fontFamily = Mono,
            fontSize = 11.sp,
            letterSpacing = 1.6.sp
        )
    }
}

/* ----------------------------------------------------------------------- */
/* Scanner drop zone (the "glass")                                          */
/* ----------------------------------------------------------------------- */

@Composable
private fun ScannerDropZone(onClick: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "glass")
    val sweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "glassSweep"
    )

    Box(
        Modifier
            .fillMaxWidth()
            .height(158.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0C141D))
            .border(1.5.dp, BorderLit, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        // Ambient scan light sweeping down the glass.
        val density = LocalDensity.current
        val travel = with(density) { 158.dp.toPx() }
        Box(
            Modifier
                .fillMaxWidth()
                .height(46.dp)
                .graphicsLayer { translationY = sweep * travel - 46f }
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Scan.copy(alpha = 0.16f), Color.Transparent)
                    )
                )
        )

        Column(
            Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Rounded.DocumentScanner,
                contentDescription = null,
                tint = Scan,
                modifier = Modifier.size(36.dp)
            )
            Spacer(Modifier.height(10.dp))
            Text("Tap to Smart Scan", color = TextCol, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Spacer(Modifier.height(4.dp))
            Text("auto-detects edges · multi-page", color = Muted, fontFamily = Mono, fontSize = 12.sp)
        }
    }
}

/* ----------------------------------------------------------------------- */
/* Capture buttons                                                          */
/* ----------------------------------------------------------------------- */

@Composable
private fun CaptureButtons(
    onImport: () -> Unit,
    onCamera: () -> Unit,
    onClear: () -> Unit,
    canClear: Boolean
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        PillButton(
            text = "Import",
            icon = Icons.Rounded.PhotoLibrary,
            onClick = onImport,
            modifier = Modifier.weight(1f)
        )
        PillButton(
            text = "Camera",
            icon = Icons.Rounded.PhotoCamera,
            onClick = onCamera,
            modifier = Modifier.weight(1f)
        )
        PillButton(
            text = "Clear",
            icon = Icons.Rounded.DeleteSweep,
            onClick = onClear,
            enabled = canClear,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PillButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val alpha = if (enabled) 1f else 0.4f
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Panel2.copy(alpha = alpha))
            .border(1.dp, BorderCol.copy(alpha = alpha), RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 11.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = TextCol.copy(alpha = alpha), modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(7.dp))
        Text(text, color = TextCol.copy(alpha = alpha), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

/* ----------------------------------------------------------------------- */
/* Filter bar                                                               */
/* ----------------------------------------------------------------------- */

@Composable
private fun FilterBar(selected: ScanFilter, onSelect: (ScanFilter) -> Unit) {
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            ScanFilter.entries.forEach { f ->
                val on = f == selected
                Text(
                    text = f.label,
                    color = if (on) Scan else Muted,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (on) Scan.copy(alpha = 0.12f) else Ink2)
                        .border(1.dp, if (on) Scan else BorderCol, RoundedCornerShape(8.dp))
                        .clickable { onSelect(f) }
                        .padding(vertical = 9.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(selected.hint, color = Muted2, fontFamily = Mono, fontSize = 11.sp)
    }
}

/* ----------------------------------------------------------------------- */
/* Empty state                                                              */
/* ----------------------------------------------------------------------- */

@Composable
private fun EmptyState() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 30.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            "No pages yet — add an image above to start scanning.",
            color = Muted2,
            fontFamily = Mono,
            fontSize = 12.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

/* ----------------------------------------------------------------------- */
/* Page row                                                                 */
/* ----------------------------------------------------------------------- */

@Composable
private fun PageRow(
    page: Page,
    index: Int,
    total: Int,
    onRotate: () -> Unit,
    onDelete: () -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onExtract: () -> Unit
) {
    // Thumbnails render off the main thread and refresh when rotation or filter changes.
    val thumb by produceState<ImageBitmap?>(null, page.id, page.rotation, page.filter) {
        value = withContext(Dispatchers.Default) {
            ImageProcessor.process(page, 240).asImageBitmap()
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(Ink2)
            .border(1.dp, BorderCol, RoundedCornerShape(11.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Thumbnail with page index badge.
        Box(
            Modifier
                .size(width = 56.dp, height = 72.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF06090D))
                .border(1.dp, BorderCol, RoundedCornerShape(6.dp))
        ) {
            thumb?.let {
                androidx.compose.foundation.Image(
                    bitmap = it,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Text(
                "${index + 1}",
                color = Scan,
                fontFamily = Mono,
                fontSize = 10.sp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .background(Color(0x99000000), RoundedCornerShape(topEnd = 5.dp))
                    .padding(horizontal = 5.dp)
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(Modifier.weight(1f)) {
            Text(
                page.name,
                color = TextCol,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            val rot = if (page.rotation != 0) " · ${page.rotation}°" else ""
            Row {
                Text("${page.width}×${page.height}  ·  ", color = Muted, fontFamily = Mono, fontSize = 11.sp)
                Text(page.filter.label, color = Scan, fontFamily = Mono, fontSize = 11.sp)
                if (rot.isNotEmpty()) Text(rot, color = Muted, fontFamily = Mono, fontSize = 11.sp)
            }
        }

        // Reorder + edit actions.
        IconAction(Icons.Rounded.KeyboardArrowUp, "Move up", onUp, enabled = index > 0)
        IconAction(Icons.Rounded.KeyboardArrowDown, "Move down", onDown, enabled = index < total - 1)
        IconAction(Icons.Rounded.TextFields, "Extract text", onExtract, tint = Scan)
        IconAction(Icons.Rounded.RotateRight, "Rotate", onRotate)
        IconAction(Icons.Rounded.DeleteOutline, "Delete", onDelete, tint = Danger)
    }
}

@Composable
private fun IconAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    tint: Color = Muted
) {
    val a = if (enabled) 1f else 0.3f
    Box(
        Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = tint.copy(alpha = a), modifier = Modifier.size(19.dp))
    }
}

/* ----------------------------------------------------------------------- */
/* Export bar (Module 2 preview)                                            */
/* ----------------------------------------------------------------------- */

@Composable
private fun ExportBar(enabled: Boolean, onExport: () -> Unit) {
    val a = if (enabled) 1f else 0.4f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(
                Brush.verticalGradient(listOf(Scan.copy(alpha = a), ScanDim.copy(alpha = a)))
            )
            .clickable(enabled = enabled, onClick = onExport)
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = OnScan, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(8.dp))
        Text("Convert to PDF", color = OnScan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

/* ----------------------------------------------------------------------- */
/* Export: working overlay + result sheet                                   */
/* ----------------------------------------------------------------------- */

@Composable
private fun WorkingOverlay(message: String = "Building your PDF…") {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xE60B1017)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = Scan, strokeWidth = 3.dp)
            Spacer(Modifier.height(16.dp))
            Text(message, color = TextCol, fontFamily = Mono, fontSize = 13.sp)
        }
    }
}

@Composable
private fun SearchableToggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(Ink2)
            .border(1.dp, if (checked) Scan.copy(alpha = 0.5f) else BorderCol, RoundedCornerShape(11.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.TextFields, contentDescription = null, tint = Scan, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("Searchable PDF", color = TextCol, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text("adds a text layer you can search & select", color = Muted2, fontFamily = Mono, fontSize = 10.5.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnScan,
                checkedTrackColor = Scan,
                uncheckedThumbColor = Muted,
                uncheckedTrackColor = Panel2,
                uncheckedBorderColor = BorderCol
            )
        )
    }
}

@Composable
private fun TextSheetDialog(
    pageName: String,
    text: String,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Panel)
                .border(1.dp, BorderCol, RoundedCornerShape(16.dp))
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.TextFields, contentDescription = null, tint = Scan, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(9.dp))
                Text("Extracted text", color = TextCol, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Spacer(Modifier.height(2.dp))
            Text(pageName, color = Muted2, fontFamily = Mono, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)

            Spacer(Modifier.height(12.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Ink2)
                    .border(1.dp, BorderCol, RoundedCornerShape(10.dp))
                    .padding(12.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                SelectionContainer {
                    Text(text, color = TextCol, fontSize = 13.sp, lineHeight = 19.sp)
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DialogAction("Copy", Icons.Rounded.ContentCopy, Panel2, TextCol, onCopy, Modifier.weight(1f))
                DialogAction("Share", Icons.Rounded.Share, Scan, OnScan, onShare, Modifier.weight(1f))
            }
            Spacer(Modifier.height(4.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onDismiss)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Close", color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ExportResultDialog(
    done: ExportState.Done,
    onOpen: () -> Unit,
    onWhatsApp: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val whatsGreen = Color(0xFF25D366)
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Panel)
                .border(1.dp, BorderCol, RoundedCornerShape(16.dp))
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Scan, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(9.dp))
                Text("PDF ready to share", color = TextCol, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Spacer(Modifier.height(10.dp))
            Text(done.fileName, color = Muted, fontFamily = Mono, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = Scan, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(5.dp))
                Text("Saved to your library · ${formatBytes(done.sizeBytes)}", color = Muted2, fontFamily = Mono, fontSize = 11.sp)
            }

            Spacer(Modifier.height(18.dp))

            DialogAction("Share on WhatsApp", Icons.Rounded.Chat, whatsGreen, OnScan, onWhatsApp)
            Spacer(Modifier.height(9.dp))
            DialogAction("Open PDF", Icons.Rounded.OpenInNew, Panel2, TextCol, onOpen)
            Spacer(Modifier.height(9.dp))
            DialogAction("Share to other apps", Icons.Rounded.Share, Panel2, TextCol, onShare)

            Spacer(Modifier.height(6.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onDismiss)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("Done", color = Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun DialogAction(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    bg: Color,
    fg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

private fun formatBytes(b: Long): String = when {
    b < 1024 -> "$b B"
    b < 1024 * 1024 -> "${b / 1024} KB"
    else -> "%.2f MB".format(b / 1024.0 / 1024.0)
}

/* ----------------------------------------------------------------------- */
/* Credits footer                                                           */
/* ----------------------------------------------------------------------- */

@Composable
private fun CreditsFooter(onCoffee: () -> Unit, onCall: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Buy me a coffee — opens an external payment link (no Play Billing needed for a
        // pure tip that unlocks nothing).
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Scan.copy(alpha = 0.12f))
                .border(1.dp, Scan, RoundedCornerShape(10.dp))
                .clickable(onClick = onCoffee)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.LocalCafe, contentDescription = null, tint = Scan, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(8.dp))
            Text("Buy me a coffee", color = Scan, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        }

        Spacer(Modifier.height(16.dp))
        Text("Developed by BMak", color = Muted2, fontFamily = Mono, fontSize = 11.sp)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onCall)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Call, contentDescription = "Call", tint = Scan, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text("+91 99795 68484", color = Scan, fontFamily = Mono, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/* ----------------------------------------------------------------------- */
/* Helpers                                                                  */
/* ----------------------------------------------------------------------- */

/** Opens the dialer pre-filled with the number (ACTION_DIAL needs no permission). */
private fun dialNumber(context: Context, number: String) {
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        // no dialer available; ignore
    }
}

/**
 * "Buy me a coffee" destination — a UPI deep link that opens the user's UPI app
 * (GPay/PhonePe/Paytm) with BMak as the payee. Amount is left open so the tipper chooses.
 * Opens externally, so no Play Billing and no extra permission are needed (the tip must
 * not unlock any app feature).
 */
private const val SUPPORT_URL = "upi://pay?pa=9979568484@ybl&pn=BMak&cu=INR&tn=Scanline%20coffee"

private fun openSupportLink(context: Context) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(SUPPORT_URL))
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        // no app can handle the link (e.g. UPI link but no UPI app installed); ignore
    }
}

/** Creates a content:// Uri in our cache dir for the camera intent to write into. */
private fun createImageUri(context: Context): Uri {
    val dir = File(context.cacheDir, "images").apply { mkdirs() }
    val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}
