package app.meld.android.ui.screens

import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import app.meld.android.R
import app.meld.android.model.ConversionResult
import app.meld.android.model.HomeLayoutConfig
import app.meld.android.model.MeldToolId
import app.meld.android.model.SelectedFileInfo
import app.meld.android.model.bidiIsolate
import app.meld.android.model.middleEllipsize
import app.meld.android.ui.MeldAdaptiveLayout
import app.meld.android.ui.MeldUiState
import app.meld.android.ui.SamplePreset
import app.meld.android.ui.components.MeldOutlinedTextField
import app.meld.android.ui.components.TactileCard
import app.meld.android.ui.components.TactileCircleIconButton
import app.meld.android.ui.theme.meldColors
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeldChangeFileBottomSheet(
    onDismiss: () -> Unit,
    onBrowseStorage: () -> Unit,
    onPickSample: (SamplePreset) -> Unit
) {
    val colors = meldColors
    val sampleColumns = MeldAdaptiveLayout.sampleColumnsForFontScale(LocalDensity.current.fontScale)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
            Text(
                text = stringResource(R.string.sheet_pick_file_title),
                style = MaterialTheme.typography.headlineSmall,
                color = colors.textPrimary
            )

            TactileCard(
                backgroundColor = colors.coral,
                cornerRadius = 20.dp,
                onClick = onBrowseStorage,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        color = colors.surface,
                        border = BorderStroke(1.8.dp, colors.inkOnAccent)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = null,
                                tint = colors.textPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.sheet_browse_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.inkOnAccent
                        )
                        Text(
                            text = stringResource(R.string.sheet_browse_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkOnAccent.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.sheet_try_sample_label),
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary
            )

            SamplePreset.entries.chunked(sampleColumns).forEach { rowPresets ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowPresets.forEach { preset ->
                        TactileCard(
                            backgroundColor = colors.surface,
                            cornerRadius = 18.dp,
                            onClick = { onPickSample(preset) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = stringResource(preset.labelRes),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontSize = 14.sp,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = stringResource(preset.badgeRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.stageLaserRed
                                )
                            }
                        }
                    }
                    repeat(sampleColumns - rowPresets.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

private sealed interface HomeSwapTarget {
    data class QuickSlot(val index: Int) : HomeSwapTarget
    data class GridSlot(val index: Int) : HomeSwapTarget
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MeldCustomizeHomeBottomSheet(
    uiState: MeldUiState,
    onDismiss: () -> Unit,
    onSwapQuickTool: (Int, MeldToolId) -> Unit,
    onMoveQuickTool: (Int, Int) -> Unit,
    onSwapGridTool: (Int, MeldToolId) -> Unit,
    onMoveGridTool: (Int, Int) -> Unit,
    onAddGridTool: (MeldToolId) -> Unit,
    onRemoveGridTool: (MeldToolId) -> Unit,
    onResetDefaults: () -> Unit
) {
    val colors = meldColors
    val context = LocalContext.current
    val ext = uiState.selectedFile?.extension?.lowercase() ?: "pdf"
    val effectiveLayout = remember(uiState.homeLayout, ext) {
        uiState.homeLayout.materializeForEditing(ext, defaultMaxCount = 4)
    }
    var swapTarget by remember { mutableStateOf<HomeSwapTarget?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredCatalog = remember(searchQuery, context) {
        val q = searchQuery.trim().lowercase()
        MeldToolId.entries.filter { tool ->
            q.isEmpty() ||
                context.getString(tool.titleRes).lowercase().contains(q) ||
                context.getString(tool.subtitleRes).lowercase().contains(q) ||
                context.getString(tool.badgeRes).lowercase().contains(q)
        }
    }

    val quickSlotLabels = listOf(
        R.string.home_edit_slot_primary,
        R.string.home_edit_slot_top_right,
        R.string.home_edit_slot_bottom_right
    )
    val quickTintColors = listOf(colors.butter, colors.mint, colors.periwinkle)
    val gridTintColors = listOf(colors.lavender, colors.peach, colors.periwinkle, colors.mint)

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.canvas
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("customize_home_list"),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.home_edit_sheet_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.home_edit_sheet_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    swapTarget = null
                                    onResetDefaults()
                                },
                            shape = CircleShape,
                            color = colors.surface,
                            border = BorderStroke(1.5.dp, colors.border)
                        ) {
                            Text(
                                text = stringResource(R.string.home_edit_reset_defaults),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onDismiss() },
                            shape = CircleShape,
                            color = colors.coral,
                            border = BorderStroke(1.5.dp, colors.border)
                        ) {
                            Text(
                                text = stringResource(R.string.home_edit_done),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.inkOnAccent,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = stringResource(R.string.home_edit_bento_section),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(effectiveLayout.quickTools.size, key = { idx -> "quick_${idx}_${effectiveLayout.quickTools[idx].name}" }) { idx ->
                val tool = effectiveLayout.quickTools[idx]
                val target = HomeSwapTarget.QuickSlot(idx)
                HomeLayoutSlotEditorCard(
                    tool = tool,
                    slotLabel = stringResource(quickSlotLabels.getOrElse(idx) { R.string.home_edit_slot_primary }),
                    accentColor = quickTintColors[idx % quickTintColors.size],
                    isSelectingSwap = swapTarget == target,
                    canMoveUp = idx > 0,
                    canMoveDown = idx < effectiveLayout.quickTools.lastIndex,
                    canRemove = false,
                    onMoveUp = { onMoveQuickTool(idx, -1) },
                    onMoveDown = { onMoveQuickTool(idx, 1) },
                    onToggleSwap = {
                        swapTarget = if (swapTarget == target) null else target
                    },
                    onRemove = {}
                )
            }

            item {
                Text(
                    text = stringResource(
                        R.string.home_edit_grid_section,
                        effectiveLayout.gridTools.size,
                        HomeLayoutConfig.MAX_HOME_GRID_TOOLS
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            if (effectiveLayout.gridTools.isEmpty()) {
                item {
                    TactileCard(
                        backgroundColor = colors.surface,
                        cornerRadius = 16.dp,
                        elevationOffset = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.home_edit_grid_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(effectiveLayout.gridTools.size, key = { idx -> "grid_${idx}_${effectiveLayout.gridTools[idx].name}" }) { idx ->
                    val tool = effectiveLayout.gridTools[idx]
                    val target = HomeSwapTarget.GridSlot(idx)
                    HomeLayoutSlotEditorCard(
                        tool = tool,
                        slotLabel = null,
                        accentColor = gridTintColors[idx % gridTintColors.size],
                        isSelectingSwap = swapTarget == target,
                        canMoveUp = idx > 0,
                        canMoveDown = idx < effectiveLayout.gridTools.lastIndex,
                        canRemove = true,
                        onMoveUp = { onMoveGridTool(idx, -1) },
                        onMoveDown = { onMoveGridTool(idx, 1) },
                        onToggleSwap = {
                            swapTarget = if (swapTarget == target) null else target
                        },
                        onRemove = {
                            if (swapTarget == target) swapTarget = null
                            onRemoveGridTool(tool)
                        }
                    )
                }
            }

            item {
                val activeTargetTool = when (val t = swapTarget) {
                    is HomeSwapTarget.QuickSlot -> effectiveLayout.quickTools.getOrNull(t.index)
                    is HomeSwapTarget.GridSlot -> effectiveLayout.gridTools.getOrNull(t.index)
                    null -> null
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    Text(
                        text = if (activeTargetTool != null) {
                            stringResource(
                                R.string.home_edit_catalog_swap_prompt,
                                stringResource(activeTargetTool.titleRes)
                            )
                        } else {
                            stringResource(R.string.home_edit_catalog_add_prompt)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (activeTargetTool != null) colors.coral else colors.textSecondary
                    )
                    MeldOutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholderText = stringResource(R.string.search_tools_placeholder),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = colors.textPrimary
                            )
                        },
                        trailingIcon = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.cd_clear_search),
                                        tint = colors.textPrimary
                                    )
                                }
                            }
                        } else null,
                        cornerRadius = 24.dp,
                        imeAction = ImeAction.Search,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            val pinnedOnHome = (effectiveLayout.quickTools + effectiveLayout.gridTools).toSet()
            val gridIsFull = effectiveLayout.gridTools.size >= HomeLayoutConfig.MAX_HOME_GRID_TOOLS
            items(filteredCatalog, key = { it.name }) { tool ->
                val isPinned = tool in pinnedOnHome
                val canClickCatalogRow = swapTarget != null || (!isPinned && !gridIsFull)
                TactileCard(
                    backgroundColor = colors.surface,
                    cornerRadius = 18.dp,
                    elevationOffset = 1.dp,
                    onClick = if (canClickCatalogRow) {
                        {
                            when (val t = swapTarget) {
                                is HomeSwapTarget.QuickSlot -> {
                                    onSwapQuickTool(t.index, tool)
                                    swapTarget = null
                                }
                                is HomeSwapTarget.GridSlot -> {
                                    onSwapGridTool(t.index, tool)
                                    swapTarget = null
                                }
                                null -> {
                                    onAddGridTool(tool)
                                }
                            }
                        }
                    } else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(36.dp),
                            shape = CircleShape,
                            color = colors.canvas,
                            border = BorderStroke(1.5.dp, colors.border)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = iconForTool(tool),
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(tool.titleRes),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = stringResource(tool.subtitleRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (swapTarget != null) {
                            Surface(
                                shape = CircleShape,
                                color = colors.coral,
                                border = BorderStroke(1.2.dp, colors.border)
                            ) {
                                Text(
                                    text = stringResource(R.string.home_edit_swap),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkOnAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        } else if (isPinned) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = colors.coral,
                                modifier = Modifier.size(20.dp)
                            )
                        } else if (!gridIsFull) {
                            Surface(
                                shape = CircleShape,
                                color = colors.mint,
                                border = BorderStroke(1.2.dp, colors.border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        tint = colors.inkOnAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.home_edit_add),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkOnAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeLayoutSlotEditorCard(
    tool: MeldToolId,
    slotLabel: String?,
    accentColor: Color,
    isSelectingSwap: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    canRemove: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggleSwap: () -> Unit,
    onRemove: () -> Unit
) {
    val colors = meldColors
    TactileCard(
        backgroundColor = if (isSelectingSwap) colors.coral else colors.surface,
        cornerRadius = 18.dp,
        elevationOffset = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .widthIn(max = 220.dp)
            ) {
                Surface(
                    modifier = Modifier.size(34.dp),
                    shape = CircleShape,
                    color = accentColor,
                    border = BorderStroke(1.5.dp, colors.border)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = iconForTool(tool),
                            contentDescription = null,
                            tint = colors.inkOnAccent,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    if (slotLabel != null) {
                        Text(
                            text = slotLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelectingSwap) colors.inkOnAccent.copy(alpha = 0.85f) else colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = stringResource(tool.titleRes),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isSelectingSwap) colors.inkOnAccent else colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.align(Alignment.CenterVertically)
            ) {
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onToggleSwap() },
                    shape = CircleShape,
                    color = if (isSelectingSwap) colors.surface else colors.butter,
                    border = BorderStroke(1.4.dp, colors.border)
                ) {
                    Text(
                        text = stringResource(if (isSelectingSwap) R.string.home_edit_swapping else R.string.home_edit_swap),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelectingSwap) colors.textPrimary else colors.inkOnAccent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                if (canMoveUp) {
                    TactileCircleIconButton(
                        icon = Icons.Default.KeyboardArrowUp,
                        contentDescription = stringResource(R.string.cd_move_up),
                        onClick = onMoveUp,
                        backgroundColor = colors.surface,
                        size = 34.dp
                    )
                }
                if (canMoveDown) {
                    TactileCircleIconButton(
                        icon = Icons.Default.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.cd_move_down),
                        onClick = onMoveDown,
                        backgroundColor = colors.surface,
                        size = 34.dp
                    )
                }
                if (canRemove) {
                    TactileCircleIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = stringResource(R.string.cd_remove_item),
                        onClick = onRemove,
                        backgroundColor = colors.surface,
                        size = 34.dp
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeldRecentHistoryBottomSheet(
    recents: List<ConversionResult>,
    onDismiss: () -> Unit,
    onOpenResult: (ConversionResult) -> Unit,
    onShareFile: (File) -> Unit,
    onRemoveRecent: (ConversionResult) -> Unit
) {
    val colors = meldColors
    val largeFont = MeldAdaptiveLayout.isLargeFontScale(LocalDensity.current.fontScale)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.canvas
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("recent_history_list"),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = stringResource(R.string.recent_history_sheet_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.textPrimary
                        )
                        Text(
                            text = stringResource(
                                R.string.recent_history_sheet_subtitle,
                                ConversionResult.MAX_RECENT_ITEMS
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onDismiss() },
                        shape = CircleShape,
                        color = colors.coral,
                        border = BorderStroke(1.5.dp, colors.border)
                    ) {
                        Text(
                            text = stringResource(R.string.home_edit_done),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.inkOnAccent,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            if (recents.isEmpty()) {
                item {
                    TactileCard(
                        backgroundColor = colors.surface,
                        cornerRadius = 20.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.recent_history_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = stringResource(R.string.recent_history_empty_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            } else {
                items(recents, key = { it.outputFile.absolutePath }) { recent ->
                    TactileCard(
                        backgroundColor = colors.surface,
                        cornerRadius = 20.dp,
                        onClick = { onOpenResult(recent) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = iconForTool(recent.tool),
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = recent.outputFile.name.middleEllipsize(34).bidiIsolate(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    maxLines = if (largeFont) 2 else 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${stringResource(recent.tool.titleRes)} • ${SelectedFileInfo.formatByteCount(recent.outputSizeBytes)}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TactileCircleIconButton(
                                icon = Icons.Default.IosShare,
                                contentDescription = stringResource(R.string.cd_share_result),
                                onClick = { onShareFile(recent.outputFile) },
                                backgroundColor = colors.warmSurface,
                                size = 38.dp
                            )
                            TactileCircleIconButton(
                                icon = Icons.Default.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_remove_recent_result),
                                onClick = { onRemoveRecent(recent) },
                                backgroundColor = colors.warmSurface,
                                size = 38.dp
                            )
                        }
                    }
                }
            }
        }
    }
}

