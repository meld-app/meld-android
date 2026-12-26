package app.meld.android.ui.screens.tasks

import androidx.compose.ui.res.stringResource
import app.meld.android.R
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.meld.android.model.ConversionResult
import app.meld.android.model.SelectedFileInfo
import app.meld.android.ui.components.TactileCard
import app.meld.android.ui.components.TactileChipPill
import app.meld.android.ui.components.TactileCircleIconButton
import app.meld.android.ui.components.TactilePillButton
import app.meld.android.ui.components.ZipInspectEntry
import app.meld.android.ui.components.countPdfPagesSafe
import app.meld.android.ui.components.decodePreviewBitmap
import app.meld.android.ui.components.readBoundedOutputText
import app.meld.android.ui.components.readZipInspectEntries
import app.meld.android.ui.components.renderPdfPagePreview
import app.meld.android.ui.components.renderPptxSlidePreview
import app.meld.android.ui.theme.meldColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ResultOutputInspectorSheet(
    result: ConversionResult,
    onDismiss: () -> Unit,
    onCopyText: () -> Unit,
    onExtractZipEntry: (File, String) -> Unit = { _, _ -> },
    onOpenExternal: (File) -> Unit = {},
    onShare: (File) -> Unit = {}
) {
    val colors = meldColors
    val file = result.outputFile
    val ext = file.extension.lowercase()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val previewHeight = (screenHeightDp * 0.44f).dp.coerceIn(180.dp, 340.dp)

    val unpackedDir = remember(file.absolutePath, result.outputSizeBytes) {
        if (ext == "txt") {
            file.parentFile?.let { File(it, "${file.nameWithoutExtension}_files") }?.takeIf { it.isDirectory }
        } else null
    }

    val titleRes = when {
        unpackedDir != null -> R.string.inspector_title_extracted
        ext in setOf("md", "txt", "json", "html") -> R.string.inspector_title_text
        ext == "zip" -> R.string.inspector_title_zip
        ext == "pdf" -> R.string.inspector_title_pdf
        ext == "pptx" -> R.string.inspector_title_pptx
        else -> R.string.inspector_title_image
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(titleRes, ext.uppercase()),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                TactileCircleIconButton(
                    icon = Icons.Default.Close,
                    contentDescription = stringResource(R.string.cd_close),
                    onClick = onDismiss,
                    size = 38.dp
                )
            }

            when {
                unpackedDir != null -> {
                    var extractedFiles by remember(unpackedDir.absolutePath) {
                        mutableStateOf<List<Pair<String, File>>>(emptyList())
                    }
                    LaunchedEffect(unpackedDir.absolutePath) {
                        extractedFiles = withContext(Dispatchers.IO) {
                            unpackedDir.walkTopDown()
                                .filter { it.isFile }
                                .sortedBy { it.relativeTo(unpackedDir).path }
                                .map { it.relativeTo(unpackedDir).path.replace(File.separatorChar, '/') to it }
                                .toList()
                        }
                    }
                    Text(
                        text = stringResource(
                            R.string.inspector_extracted_summary,
                            extractedFiles.size,
                            SelectedFileInfo.formatByteCount(extractedFiles.sumOf { it.second.length() })
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(previewHeight),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(extractedFiles.size, key = { idx -> extractedFiles[idx].second.absolutePath }) { idx ->
                            val (relPath, childFile) = extractedFiles[idx]
                            TactileCard(
                                backgroundColor = colors.surface,
                                cornerRadius = 14.dp,
                                elevationOffset = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = relPath,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = SelectedFileInfo.formatByteCount(childFile.length()),
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = colors.textSecondary
                                        )
                                    }
                                    TactileCircleIconButton(
                                        icon = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = stringResource(R.string.action_open),
                                        onClick = { onOpenExternal(childFile) },
                                        size = 40.dp
                                    )
                                    TactileCircleIconButton(
                                        icon = Icons.Default.IosShare,
                                        contentDescription = stringResource(R.string.action_share),
                                        onClick = { onShare(childFile) },
                                        size = 40.dp
                                    )
                                }
                            }
                        }
                    }
                }

                ext in setOf("md", "txt", "json", "html") -> {
                    var loadedText by remember(file.absolutePath) { mutableStateOf("") }
                    var wasTruncated by remember(file.absolutePath) { mutableStateOf(false) }
                    LaunchedEffect(file.absolutePath, result.outputSizeBytes) {
                        val (txt, trunc) = withContext(Dispatchers.IO) {
                            readBoundedOutputText(file, maxChars = 65536)
                        }
                        loadedText = txt
                        wasTruncated = trunc
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TactilePillButton(
                            text = stringResource(R.string.action_copy_text),
                            icon = Icons.Default.ContentCopy,
                            backgroundColor = colors.mint,
                            contentColor = colors.inkOnAccent,
                            onClick = onCopyText,
                            height = 48.dp,
                            fillWidth = false
                        )
                    }
                    if (wasTruncated) {
                        Text(
                            text = stringResource(R.string.inspector_truncated_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textSecondary
                        )
                    }
                    TactileCard(
                        backgroundColor = colors.surface,
                        cornerRadius = 18.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(previewHeight)
                    ) {
                        SelectionContainer {
                            Text(
                                text = loadedText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(14.dp)
                            )
                        }
                    }
                }

                ext == "zip" -> {
                    var entries by remember(file.absolutePath) {
                        mutableStateOf<List<ZipInspectEntry>>(emptyList())
                    }
                    LaunchedEffect(file.absolutePath, result.outputSizeBytes) {
                        entries = withContext(Dispatchers.IO) {
                            readZipInspectEntries(file)
                        }
                    }
                    val totalUncompressed = entries.sumOf { it.sizeBytes }
                    Text(
                        text = stringResource(
                            R.string.inspector_zip_summary,
                            entries.size,
                            SelectedFileInfo.formatByteCount(totalUncompressed)
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(previewHeight),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(entries.size, key = { idx -> "${idx}_${entries[idx].name}" }) { idx ->
                            val entry = entries[idx]
                            TactileCard(
                                backgroundColor = colors.surface,
                                cornerRadius = 14.dp,
                                elevationOffset = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = entry.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).padding(end = 10.dp)
                                    )
                                    Text(
                                        text = SelectedFileInfo.formatByteCount(entry.sizeBytes),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = colors.textSecondary
                                    )
                                    if (!entry.isDirectory) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        TactilePillButton(
                                            text = stringResource(R.string.inspector_extract_entry),
                                            onClick = {
                                                onDismiss()
                                                onExtractZipEntry(file, entry.name)
                                            },
                                            backgroundColor = colors.lavender,
                                            contentColor = colors.inkOnAccent,
                                            height = 48.dp,
                                            fillWidth = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                ext == "pdf" || ext == "pptx" -> {
                    var currentIndex by remember(file.absolutePath) { mutableIntStateOf(0) }
                    var totalUnits by remember(file.absolutePath) { mutableIntStateOf(1) }
                    var pageBmp by remember(file.absolutePath) { mutableStateOf<android.graphics.Bitmap?>(null) }

                    LaunchedEffect(file.absolutePath, currentIndex, result.outputSizeBytes) {
                        val (bmp, total) = withContext(Dispatchers.IO) {
                            if (ext == "pdf") {
                                val count = countPdfPagesSafe(file).coerceAtLeast(1)
                                renderPdfPagePreview(file, maxDim = 1280, pageIndex0Based = currentIndex) to count
                            } else {
                                renderPptxSlidePreview(file, slideIndex0Based = currentIndex, maxDim = 1280)
                            }
                        }
                        totalUnits = total.coerceAtLeast(1)
                        pageBmp = bmp
                    }

                    DisposableEffect(pageBmp) {
                        val bmp = pageBmp
                        onDispose {
                            if (bmp != null && !bmp.isRecycled) bmp.recycle()
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TactileCircleIconButton(
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.cd_prev_page),
                            enabled = currentIndex > 0,
                            onClick = { if (currentIndex > 0) currentIndex-- },
                            size = 42.dp
                        )
                        Text(
                            text = stringResource(
                                if (ext == "pdf") R.string.inspector_page_counter else R.string.inspector_slide_counter,
                                currentIndex + 1,
                                totalUnits
                            ),
                            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                            color = colors.textPrimary
                        )
                        TactileCircleIconButton(
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.cd_next_page),
                            enabled = currentIndex + 1 < totalUnits,
                            onClick = { if (currentIndex + 1 < totalUnits) currentIndex++ },
                            size = 42.dp
                        )
                    }

                    TactileCard(
                        backgroundColor = colors.paperFill,
                        cornerRadius = 18.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(previewHeight)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val bmp = pageBmp
                            if (bmp != null && !bmp.isRecycled) {
                                ZoomablePreviewImage(
                                    bitmap = bmp,
                                    contentDescription = stringResource(R.string.cd_result_preview),
                                    resetKey = "${file.absolutePath}_$currentIndex"
                                )
                            } else {
                                CircularProgressIndicator(color = colors.coral)
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.inspector_zoom_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }

                else -> {
                    var imgBmp by remember(file.absolutePath) { mutableStateOf<android.graphics.Bitmap?>(null) }
                    LaunchedEffect(file.absolutePath, result.outputSizeBytes) {
                        imgBmp = withContext(Dispatchers.IO) {
                            decodePreviewBitmap(file, maxDim = 1440)
                        }
                    }
                    DisposableEffect(imgBmp) {
                        val bmp = imgBmp
                        onDispose {
                            if (bmp != null && !bmp.isRecycled) bmp.recycle()
                        }
                    }
                    imgBmp?.takeIf { !it.isRecycled }?.let { bmp ->
                        Text(
                            text = "${bmp.width}×${bmp.height} px · ${SelectedFileInfo.formatByteCount(result.outputSizeBytes)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = colors.textSecondary
                        )
                    }
                    TactileCard(
                        backgroundColor = colors.surface,
                        cornerRadius = 18.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(previewHeight)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val bmp = imgBmp
                            if (bmp != null && !bmp.isRecycled) {
                                ZoomablePreviewImage(
                                    bitmap = bmp,
                                    contentDescription = stringResource(R.string.cd_result_preview),
                                    resetKey = file.absolutePath
                                )
                            } else {
                                CircularProgressIndicator(color = colors.coral)
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.inspector_zoom_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun ZoomablePreviewImage(
    bitmap: android.graphics.Bitmap,
    contentDescription: String,
    resetKey: Any
) {
    var scale by remember(resetKey) { mutableFloatStateOf(1f) }
    var offset by remember(resetKey) { mutableStateOf(Offset.Zero) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { boxSize = it }
            .pointerInput(resetKey) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1.05f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                        }
                    }
                )
            }
            .pointerInput(resetKey) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val nextScale = (scale * zoom).coerceIn(1f, 4f)
                    if (nextScale <= 1.01f) {
                        scale = 1f
                        offset = Offset.Zero
                    } else {
                        val maxX = ((nextScale - 1f) * boxSize.width) / 2f
                        val maxY = ((nextScale - 1f) * boxSize.height) / 2f
                        scale = nextScale
                        offset = Offset(
                            x = (offset.x + pan.x).coerceIn(-maxX, maxX),
                            y = (offset.y + pan.y).coerceIn(-maxY, maxY)
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                }
        )
        if (scale > 1.05f) {
            TactileChipPill(
                label = stringResource(R.string.inspector_reset_zoom),
                selected = false,
                onClick = {
                    scale = 1f
                    offset = Offset.Zero
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
            )
        }
    }
}
