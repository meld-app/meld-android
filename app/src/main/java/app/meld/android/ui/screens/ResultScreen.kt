package app.meld.android.ui.screens

import androidx.compose.ui.res.stringResource
import app.meld.android.R
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.meld.android.model.ConversionResult
import app.meld.android.model.MeldToolId
import app.meld.android.model.SelectedFileInfo
import app.meld.android.model.bidiIsolate
import app.meld.android.model.middleEllipsize
import app.meld.android.ui.MeldAdaptiveLayout
import app.meld.android.ui.components.MeldAdaptiveChipRow
import app.meld.android.ui.components.MeldOutlinedTextField
import app.meld.android.ui.components.ResultShowcaseCard
import app.meld.android.ui.components.TactileCard
import app.meld.android.ui.components.TactileChipPill
import app.meld.android.ui.components.TactileCircleIconButton
import app.meld.android.ui.components.TactilePillButton
import app.meld.android.ui.components.readBoundedOutputText
import app.meld.android.ui.theme.MeldDimens
import app.meld.android.ui.theme.meldColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import app.meld.android.ui.screens.tasks.ErrorShakeBanner
import app.meld.android.ui.screens.tasks.ResultOutputInspectorSheet

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MeldResultScreen(
    result: ConversionResult,
    bannerMessage: String?,
    isBannerError: Boolean = false,
    onClose: () -> Unit,
    onDismissBanner: () -> Unit = {},
    onContinueTool: (MeldToolId) -> Unit,
    onSaveToDownloads: (File) -> Unit,
    onExtractZipEntry: (File, String) -> Unit = { _, _ -> },
    onOpenExternal: (File) -> Unit = {},
    onRenameResult: (String) -> Unit = {},
    onShowBanner: (String, Boolean) -> Unit = { _, _ -> },
    onShare: (File) -> Unit
) {
    val colors = meldColors
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val fontScale = LocalDensity.current.fontScale
    val largeFont = MeldAdaptiveLayout.isLargeFontScale(fontScale)
    val ext = result.outputFile.extension.lowercase()
    val isTextCopyable = ext in setOf("md", "txt", "json", "html")
    val isInspectable = isTextCopyable ||
        ext in setOf("zip", "pdf", "pptx", "png", "jpg", "jpeg", "webp", "bmp", "tiff", "tif")
    val followUps = remember(result.tool, result.outputFile) {
        result.tool.followUpTools(ext)
    }

    var showInspectorSheet by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameDraft by remember(result.outputFile.absolutePath) {
        mutableStateOf(result.outputFile.nameWithoutExtension)
    }

    val copyTextToClipboard: () -> Unit = {
        coroutineScope.launch {
            val text = withContext(Dispatchers.IO) {
                readBoundedOutputText(result.outputFile, maxChars = 262_144).first
            }
            val cm = context.getSystemService(ClipboardManager::class.java)
            cm?.setPrimaryClip(ClipData.newPlainText(result.outputFile.name, text))
            onShowBanner(context.getString(R.string.vm_copied_output_text), false)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header: Circular X + Result
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TactileCircleIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        onClick = onClose,
                        size = 44.dp
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = stringResource(R.string.result_heading),
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.textPrimary
                    )
                }
            }

            // Soft Lavender Showcase Card (tappable to open Full Output Inspector)
            item {
                ResultShowcaseCard(
                    result = result,
                    onInspect = if (isInspectable) {
                        { showInspectorSheet = true }
                    } else null,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            // Celebratory Editorial Headline + Summary
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(result.tool.resultHeadlineRes),
                        style = MaterialTheme.typography.displayMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = result.summary,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                        color = colors.textSecondary
                    )
                }
            }

            // Crisp White Output Filename Strip + Inline Rename
            item {
                TactileCard(
                    backgroundColor = colors.surface,
                    cornerRadius = 18.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = result.outputFile.name
                                    .middleEllipsize(if (largeFont) 44 else 36)
                                    .bidiIsolate(),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                                maxLines = if (largeFont) 3 else 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = SelectedFileInfo.formatByteCount(result.outputSizeBytes),
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                color = colors.textSecondary
                            )
                        }
                        TactileCircleIconButton(
                            icon = Icons.Default.Edit,
                            contentDescription = stringResource(R.string.cd_rename_file),
                            onClick = {
                                renameDraft = result.outputFile.nameWithoutExtension
                                showRenameDialog = true
                            },
                            backgroundColor = colors.warmSurface,
                            size = 36.dp
                        )
                    }
                }
            }

            // Quick Output Utility Chips: Inspect + 1-Tap Copy Text
            if (isInspectable || isTextCopyable) {
                item {
                    MeldAdaptiveChipRow(horizontalSpacing = 10.dp) {
                        if (isInspectable) {
                            TactilePillButton(
                                text = stringResource(R.string.action_inspect),
                                icon = Icons.Default.Visibility,
                                backgroundColor = colors.butter,
                                contentColor = colors.inkOnAccent,
                                onClick = { showInspectorSheet = true },
                                height = 48.dp,
                                fillWidth = false
                            )
                        }
                        if (isTextCopyable) {
                            TactilePillButton(
                                text = stringResource(R.string.action_copy_text),
                                icon = Icons.Default.ContentCopy,
                                backgroundColor = colors.mint,
                                contentColor = colors.inkOnAccent,
                                onClick = copyTextToClipboard,
                                height = 48.dp,
                                fillWidth = false
                            )
                        }
                    }
                }
            }

            // Keep Going Chaining Pills
            if (followUps.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.keep_going_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textSecondary
                        )
                        MeldAdaptiveChipRow(horizontalSpacing = 10.dp) {
                            followUps.forEach { nextTool ->
                                TactileChipPill(
                                    label = stringResource(nextTool.titleRes),
                                    selected = false,
                                    onClick = { onContinueTool(nextTool) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Pinned Confirmation / Error Banner directly above action bar (always visible without scrolling)
        if (bannerMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.canvas)
                    .padding(horizontal = 20.dp, vertical = 4.dp)
            ) {
                if (isBannerError) {
                    ErrorShakeBanner(
                        message = bannerMessage,
                        onDismiss = onDismissBanner
                    )
                } else {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        shape = RoundedCornerShape(16.dp),
                        color = colors.mint,
                        border = BorderStroke(MeldDimens.StrokeWidth, colors.border)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = bannerMessage,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.inkOnAccent,
                                modifier = Modifier.weight(1f)
                            )
                            TactileCircleIconButton(
                                icon = Icons.Default.Close,
                                contentDescription = stringResource(R.string.cd_dismiss),
                                onClick = onDismissBanner,
                                backgroundColor = colors.surface,
                                size = 28.dp
                            )
                        }
                    }
                }
            }
        }

        // Fixed Bottom Tactile Action Bar: Save (Coral) + Open + Share
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val stackActionBar = MeldAdaptiveLayout.isNarrowOrLargeFont(maxWidth.value, fontScale)
            val bottomModifier = Modifier
                .fillMaxWidth()
                .background(colors.canvas)
                .padding(horizontal = 20.dp, vertical = 14.dp)
            if (stackActionBar) {
                Column(
                    modifier = bottomModifier,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TactilePillButton(
                        text = stringResource(R.string.action_save),
                        icon = Icons.Default.Download,
                        backgroundColor = colors.coral,
                        onClick = { onSaveToDownloads(result.outputFile) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TactilePillButton(
                            text = stringResource(R.string.action_open),
                            icon = Icons.AutoMirrored.Filled.OpenInNew,
                            backgroundColor = colors.surface,
                            contentColor = colors.textPrimary,
                            onClick = { onOpenExternal(result.outputFile) },
                            modifier = Modifier.weight(1f)
                        )
                        TactilePillButton(
                            text = stringResource(R.string.action_share),
                            icon = Icons.Default.IosShare,
                            backgroundColor = colors.surface,
                            contentColor = colors.textPrimary,
                            onClick = { onShare(result.outputFile) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Row(
                    modifier = bottomModifier,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TactilePillButton(
                        text = stringResource(R.string.action_save),
                        icon = Icons.Default.Download,
                        backgroundColor = colors.coral,
                        onClick = { onSaveToDownloads(result.outputFile) },
                        modifier = Modifier.weight(1.15f)
                    )
                    TactilePillButton(
                        text = stringResource(R.string.action_open),
                        icon = Icons.AutoMirrored.Filled.OpenInNew,
                        backgroundColor = colors.surface,
                        contentColor = colors.textPrimary,
                        onClick = { onOpenExternal(result.outputFile) },
                        modifier = Modifier.weight(1f)
                    )
                    TactilePillButton(
                        text = stringResource(R.string.action_share),
                        icon = Icons.Default.IosShare,
                        backgroundColor = colors.surface,
                        contentColor = colors.textPrimary,
                        onClick = { onShare(result.outputFile) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = colors.canvas,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(
                    text = stringResource(R.string.rename_dialog_title),
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                MeldOutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it.take(80) },
                    labelText = stringResource(R.string.rename_dialog_label, ext.ifBlank { "file" }),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRenameDialog = false
                        onRenameResult(renameDraft)
                    }
                ) {
                    Text(
                        text = stringResource(R.string.rename_dialog_confirm),
                        fontWeight = FontWeight.Bold,
                        color = colors.coral
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = colors.textSecondary
                    )
                }
            }
        )
    }

    if (showInspectorSheet) {
        ResultOutputInspectorSheet(
            result = result,
            onDismiss = { showInspectorSheet = false },
            onCopyText = copyTextToClipboard,
            onExtractZipEntry = onExtractZipEntry,
            onOpenExternal = onOpenExternal,
            onShare = onShare
        )
    }
}

