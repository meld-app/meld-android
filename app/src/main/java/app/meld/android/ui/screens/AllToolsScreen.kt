package app.meld.android.ui.screens

import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import app.meld.android.R
import app.meld.android.model.MeldCategory
import app.meld.android.model.MeldMode
import app.meld.android.model.MeldToolId
import app.meld.android.ui.MeldAdaptiveLayout
import app.meld.android.ui.MeldUiState
import app.meld.android.ui.components.MeldAdaptiveChipRow
import app.meld.android.ui.components.MeldOutlinedTextField
import app.meld.android.ui.components.TactileCard
import app.meld.android.ui.components.TactileChipPill
import app.meld.android.ui.theme.MeldDimens
import app.meld.android.ui.theme.MeldMotion
import app.meld.android.ui.theme.meldColors
import app.meld.android.ui.theme.meldSharedToolBounds
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeldAllToolsScreen(
    uiState: MeldUiState,
    onSelectMode: (MeldMode) -> Unit,
    onSelectCategory: (MeldCategory) -> Unit,
    onToggleCompatibleOnly: (Boolean) -> Unit = {},
    onSearchChange: (String) -> Unit,
    onOpenTask: (MeldToolId) -> Unit,
    onOpenChangeFile: () -> Unit,
    contentStartPadding: Dp = 20.dp,
    contentBottomPadding: Dp = 136.dp
) {
    val colors = meldColors
    val context = LocalContext.current
    val fontScale = LocalDensity.current.fontScale
    val largeFont = MeldAdaptiveLayout.isLargeFontScale(fontScale)
    val activeExt = uiState.selectedFile?.extension?.lowercase()
    val compatibleCount = remember(activeExt) {
        if (activeExt == null) MeldToolId.entries.size
        else MeldToolId.entries.count { it.acceptsExtension(activeExt) }
    }
    val filtered = remember(
        uiState.selectedMode,
        uiState.selectedCategory,
        uiState.filterCompatibleOnly,
        activeExt,
        uiState.searchQuery,
        context
    ) {
        val q = uiState.searchQuery.trim().lowercase()
        MeldToolId.entries.filter { tool ->
            (uiState.selectedMode == MeldMode.ALL || tool.mode == uiState.selectedMode) &&
                (uiState.selectedCategory == MeldCategory.ALL || tool.category == uiState.selectedCategory) &&
                (!uiState.filterCompatibleOnly || activeExt == null || tool.acceptsExtension(activeExt)) &&
                matchesSearchQuery(
                    tool = tool,
                    normalizedQuery = q,
                    title = context.getString(tool.titleRes),
                    subtitle = context.getString(tool.subtitleRes),
                    badge = context.getString(tool.badgeRes)
                )
        }
    }

    val pastelCycle = listOf(
        colors.surface to true,
        colors.mint to false,
        colors.butter to false,
        colors.periwinkle to false,
        colors.lavender to false
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = contentStartPadding, end = 20.dp, top = 12.dp, bottom = contentBottomPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            val titleBlock: @Composable (Modifier) -> Unit = { mod ->
                Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.all_tools_heading),
                        style = MaterialTheme.typography.displayMedium,
                        color = colors.textPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(
                                R.string.working_on_inline,
                                uiState.selectedFile?.cleanTitle ?: stringResource(R.string.sample_file_fallback)
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                        if (uiState.isSelectedFileSample && uiState.selectedFile != null) {
                            SampleFileBadge(modifier = Modifier.align(Alignment.CenterVertically))
                        }
                    }
                }
            }
            val changeFilePill: @Composable () -> Unit = {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { onOpenChangeFile() },
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.coral,
                        border = BorderStroke(MeldDimens.StrokeWidth, colors.border)
                    ) {
                        Text(
                            text = stringResource(R.string.change_file),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.inkOnAccent,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
            if (largeFont) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    titleBlock(Modifier)
                    changeFilePill()
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    titleBlock(
                        Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    )
                    changeFilePill()
                }
            }
        }

        // Tactile Search Input
        item {
            MeldOutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchChange,
                placeholderText = stringResource(R.string.search_tools_placeholder),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = colors.textPrimary
                    )
                },
                trailingIcon = if (uiState.searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.cd_clear_search),
                                tint = colors.textPrimary
                            )
                        }
                    }
                } else null,
                cornerRadius = 28.dp,
                imeAction = ImeAction.Search,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Mode Pills + Active File Compatibility Filter
        item {
            MeldAdaptiveChipRow {
                if (activeExt != null) {
                    TactileChipPill(
                        label = stringResource(
                            R.string.compatible_filter_chip,
                            activeExt.uppercase(),
                            compatibleCount
                        ),
                        selected = uiState.filterCompatibleOnly,
                        onClick = { onToggleCompatibleOnly(!uiState.filterCompatibleOnly) }
                    )
                }
                MeldMode.entries.forEach { mode ->
                    TactileChipPill(
                        label = stringResource(mode.labelRes),
                        selected = uiState.selectedMode == mode,
                        onClick = { onSelectMode(mode) }
                    )
                }
            }
        }

        // Category Filter Strip
        item {
            MeldAdaptiveChipRow {
                MeldCategory.entries.forEach { cat ->
                    TactileChipPill(
                        label = stringResource(cat.labelRes),
                        selected = uiState.selectedCategory == cat,
                        onClick = { onSelectCategory(cat) }
                    )
                }
            }
        }

        item {
            Text(
                text = stringResource(R.string.tools_count_summary, filtered.size, MeldToolId.entries.size),
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = colors.textSecondary,
                modifier = Modifier.padding(start = 2.dp)
            )
        }

        // 2-Column Tactile Action Grid
        item {
            Column(
                modifier = Modifier.animateContentSize(animationSpec = MeldMotion.snapSpring()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filtered.isEmpty()) {
                    TactileCard(
                        backgroundColor = colors.surface,
                        cornerRadius = MeldDimens.CardCorner,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.no_matching_tools_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = stringResource(R.string.no_matching_tools_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                            TactileChipPill(
                                label = stringResource(R.string.reset_filters),
                                selected = true,
                                onClick = {
                                    onSelectMode(MeldMode.ALL)
                                    onSelectCategory(MeldCategory.ALL)
                                    onToggleCompatibleOnly(false)
                                    onSearchChange("")
                                }
                            )
                        }
                    }
                } else {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val columns = MeldAdaptiveLayout.toolColumnsForGridWidth(maxWidth.value, fontScale)
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            filtered.chunked(columns).forEachIndexed { rowIdx, rowTools ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowTools.forEachIndexed { colIdx, tool ->
                                        val (bg, isNeutral) = pastelCycle[(rowIdx * columns + colIdx) % pastelCycle.size]
                                        val cardInk = if (isNeutral) colors.textPrimary else colors.inkOnAccent
                                        val cardSubInk = if (isNeutral) colors.textSecondary else colors.inkOnAccent.copy(alpha = 0.85f)
                                        val innerChipBg = if (isNeutral) colors.warmSurface else colors.surface
                                        val innerChipBorder = if (isNeutral) colors.border else colors.inkOnAccent
                                        TactileCard(
                                            backgroundColor = bg,
                                            cornerRadius = 22.dp,
                                            onClick = { onOpenTask(tool) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .meldSharedToolBounds("tool-${tool.name}")
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Surface(
                                                        modifier = Modifier.size(34.dp),
                                                        shape = CircleShape,
                                                        color = innerChipBg,
                                                        border = BorderStroke(1.5.dp, innerChipBorder)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = iconForTool(tool),
                                                                contentDescription = null,
                                                                tint = colors.textPrimary,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = innerChipBg,
                                                        border = BorderStroke(1.2.dp, innerChipBorder)
                                                    ) {
                                                        Text(
                                                            text = stringResource(tool.badgeRes),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontSize = 12.sp,
                                                            color = colors.textPrimary,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = stringResource(tool.titleRes),
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = cardInk,
                                                    maxLines = if (largeFont) Int.MAX_VALUE else 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = stringResource(tool.subtitleRes),
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, lineHeight = 16.sp),
                                                    color = cardSubInk,
                                                    maxLines = if (largeFont) Int.MAX_VALUE else 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (activeExt != null && !tool.acceptsExtension(activeExt) && !uiState.filterCompatibleOnly) {
                                                    Spacer(modifier = Modifier.weight(1f, fill = false))
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = innerChipBg,
                                                        border = BorderStroke(
                                                            1.dp,
                                                            if (isNeutral) colors.border.copy(alpha = 0.45f) else colors.inkOnAccent.copy(alpha = 0.45f)
                                                        )
                                                    ) {
                                                        Text(
                                                            text = stringResource(R.string.tool_requires_sample_tag),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontSize = 11.sp,
                                                            color = colors.textSecondary,
                                                            maxLines = if (largeFont) 2 else 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    repeat(columns - rowTools.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun matchesSearchQuery(
    tool: MeldToolId,
    normalizedQuery: String,
    title: String,
    subtitle: String,
    badge: String
): Boolean {
    if (normalizedQuery.isEmpty()) return true
    val cleanQuery = normalizedQuery.trimStart('.')
    if (title.lowercase().contains(normalizedQuery) ||
        subtitle.lowercase().contains(normalizedQuery) ||
        badge.lowercase().contains(normalizedQuery)
    ) {
        return true
    }
    if (cleanQuery.isNotEmpty() &&
        (tool.outputExtension.lowercase().contains(cleanQuery) ||
            tool.supportedExtensions.any { it.lowercase().contains(cleanQuery) })
    ) {
        return true
    }
    val aliases = when (cleanQuery) {
        "markdown", "md" -> setOf("md")
        "word", "doc" -> setOf("docx")
        "ppt", "slides", "slide", "deck", "powerpoint", "presentation" -> setOf("pptx")
        "spreadsheet", "sheet", "table", "excel" -> setOf("csv", "tsv")
        "archive", "bundle", "unzip" -> setOf("zip")
        "image", "photo", "picture", "pic" -> setOf("png", "jpg", "jpeg", "webp", "bmp", "tiff")
        "audio", "sound", "music", "voice", "recording" -> setOf("wav", "mp3", "m4a", "aac", "ogg")
        else -> emptySet()
    }
    if (aliases.isNotEmpty() &&
        (tool.outputExtension.lowercase() in aliases ||
            tool.supportedExtensions.any { it.lowercase() in aliases })
    ) {
        return true
    }
    return when (cleanQuery) {
        "compress", "shrink", "kb" -> tool == MeldToolId.COMPRESS || tool == MeldToolId.COMPRESS_PDF
        "split", "extract", "pages" -> tool == MeldToolId.PDF_EXTRACT
        "merge", "combine", "join" ->
            tool == MeldToolId.PDF_MERGE || tool == MeldToolId.COLLAGE || tool == MeldToolId.IMG_TO_PDF || tool == MeldToolId.PACK_ZIP
        "watermark", "stamp", "lock" -> tool == MeldToolId.LOCK_STAMP
        "redact", "censor", "blackout" -> tool == MeldToolId.REDACT
        "sanitize", "exif", "metadata", "privacy" ->
            tool == MeldToolId.STRIP_EXIF || tool == MeldToolId.STRIP_PDF_META || tool == MeldToolId.PPTX_SANITIZE
        "bg", "background", "transparent", "cutout" -> tool == MeldToolId.REMOVE_BG
        "resize", "scale", "frame" -> tool == MeldToolId.RESIZE_IMAGE
        "qr", "barcode" -> tool == MeldToolId.SCAN_QR
        "waveform", "2x", "speed" -> tool == MeldToolId.VISUALIZE || tool == MeldToolId.SPEED_2X
        "handout", "notes" -> tool == MeldToolId.HANDOUT || tool == MeldToolId.PPTX_HANDOUT
        else -> false
    }
}

