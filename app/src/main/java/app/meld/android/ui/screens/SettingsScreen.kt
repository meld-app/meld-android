package app.meld.android.ui.screens

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.filled.Build
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import app.meld.android.BuildConfig
import app.meld.android.R
import app.meld.android.model.MeldThemeMode
import app.meld.android.model.MeldToolId
import app.meld.android.model.SelectedFileInfo
import app.meld.android.ui.DockTab
import app.meld.android.ui.MeldUiState
import app.meld.android.ui.components.MeldAdaptiveChipRow
import app.meld.android.ui.components.TactileCard
import app.meld.android.ui.components.TactileChipPill
import app.meld.android.ui.theme.meldColors
import java.io.File

@Composable
fun MeldSettingsScreen(
    uiState: MeldUiState,
    onToggleAutoDownloads: (Boolean) -> Unit,
    onUpdateDefaultHandout: (Int) -> Unit,
    onUpdateThemeMode: (MeldThemeMode) -> Unit = {},
    onReplayIntro: () -> Unit,
    onOpenCustomizeHome: () -> Unit = {},
    onClearCache: () -> Unit = {},
    contentStartPadding: Dp = 20.dp,
    contentBottomPadding: Dp = 136.dp
) {
    val colors = meldColors
    var showClearCacheDialog by remember { mutableStateOf(false) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = contentStartPadding, end = 20.dp, top = 12.dp, bottom = contentBottomPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = stringResource(R.string.prefs_heading),
                    style = MaterialTheme.typography.displayMedium,
                    color = colors.textPrimary
                )
                Text(
                    text = stringResource(R.string.prefs_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }
        }

        item { PrefsSectionLabel(stringResource(R.string.prefs_section_privacy)) }

        item {
            TactileCard(
                backgroundColor = colors.mint,
                cornerRadius = 24.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(42.dp),
                        shape = CircleShape,
                        color = colors.surface,
                        border = BorderStroke(1.8.dp, colors.inkOnAccent)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = colors.textPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.privacy_promise_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.inkOnAccent
                        )
                        Text(
                            text = stringResource(R.string.privacy_promise_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkOnAccent.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        item {
            TactileCard(
                backgroundColor = colors.surface,
                cornerRadius = 22.dp,
                onClick = { showClearCacheDialog = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        color = colors.peach,
                        border = BorderStroke(1.8.dp, colors.border)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = null,
                                tint = colors.inkOnAccent
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.clear_cache_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = stringResource(
                                R.string.clear_cache_subtitle,
                                SelectedFileInfo.formatByteCount(uiState.cachedStorageBytes),
                                uiState.recentResults.size
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }

        item { PrefsSectionLabel(stringResource(R.string.prefs_section_output)) }

        item {
            TactileCard(
                backgroundColor = colors.surface,
                cornerRadius = 22.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = uiState.defaultSaveToDownloads,
                            role = androidx.compose.ui.semantics.Role.Switch,
                            onValueChange = onToggleAutoDownloads
                        )
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.auto_downloads_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = if (uiState.defaultSaveToDownloads) {
                                stringResource(R.string.auto_downloads_on_desc)
                            } else {
                                stringResource(R.string.auto_downloads_off_desc)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                    Switch(
                        checked = uiState.defaultSaveToDownloads,
                        onCheckedChange = null,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.inkOnAccent,
                            checkedTrackColor = colors.coral,
                            checkedBorderColor = colors.border,
                            uncheckedThumbColor = colors.textSecondary,
                            uncheckedTrackColor = colors.warmSurface,
                            uncheckedBorderColor = colors.border
                        )
                    )
                }
            }
        }

        item {
            TactileCard(
                backgroundColor = colors.surface,
                cornerRadius = 22.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.default_handout_layout_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    MeldAdaptiveChipRow {
                        listOf(
                            2 to R.string.handout_2_up,
                            3 to R.string.handout_3_up_short,
                            4 to R.string.handout_4_up
                        ).forEach { (n, labelRes) ->
                            TactileChipPill(
                                label = stringResource(labelRes),
                                selected = uiState.options.handoutPagesPerSheet == n,
                                onClick = { onUpdateDefaultHandout(n) }
                            )
                        }
                    }
                }
            }
        }

        item { PrefsSectionLabel(stringResource(R.string.prefs_section_experience)) }

        item {
            TactileCard(
                backgroundColor = colors.surface,
                cornerRadius = 22.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.theme_mode_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    MeldAdaptiveChipRow {
                        MeldThemeMode.entries.forEach { mode ->
                            TactileChipPill(
                                label = stringResource(mode.labelRes),
                                selected = uiState.themeMode == mode,
                                onClick = { onUpdateThemeMode(mode) }
                            )
                        }
                    }
                }
            }
        }

        item {
            TactileCard(
                backgroundColor = colors.lavender,
                cornerRadius = 22.dp,
                onClick = onOpenCustomizeHome,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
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
                                imageVector = Icons.Default.GridView,
                                contentDescription = null,
                                tint = colors.textPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.prefs_customize_home_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.inkOnAccent
                        )
                        Text(
                            text = stringResource(R.string.prefs_customize_home_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkOnAccent.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        item {
            TactileCard(
                backgroundColor = colors.butter,
                cornerRadius = 22.dp,
                onClick = onReplayIntro,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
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
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = colors.textPrimary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.replay_intro_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.inkOnAccent
                        )
                        Text(
                            text = stringResource(R.string.replay_intro_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkOnAccent.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        item { PrefsSectionLabel(stringResource(R.string.prefs_section_about)) }

        item {
            TactileCard(
                backgroundColor = colors.warmSurface,
                cornerRadius = 22.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = stringResource(R.string.about_version_title, BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.about_version_subtitle, MeldToolId.entries.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }

    if (showClearCacheDialog) {
        AlertDialog(
            onDismissRequest = { showClearCacheDialog = false },
            containerColor = colors.canvas,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(
                    text = stringResource(R.string.clear_cache_confirm_title),
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.clear_cache_confirm_message,
                        SelectedFileInfo.formatByteCount(uiState.cachedStorageBytes),
                        uiState.recentResults.size
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearCacheDialog = false
                        onClearCache()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.clear_cache_confirm_action),
                        fontWeight = FontWeight.Bold,
                        color = colors.coral
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearCacheDialog = false }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = colors.textSecondary
                    )
                }
            }
        )
    }
}

@Composable
private fun PrefsSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = meldColors.textSecondary,
        modifier = Modifier
            .padding(top = 6.dp, start = 4.dp)
            .semantics { heading() }
    )
}

