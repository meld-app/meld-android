package app.meld.android

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.FileProvider
import androidx.core.content.IntentCompat
import app.meld.android.R
import app.meld.android.model.MeldThemeMode
import app.meld.android.ui.MeldActions
import app.meld.android.ui.MeldAppRoot
import app.meld.android.ui.MeldViewModel
import app.meld.android.ui.theme.MeldTheme
import java.io.File

class MainActivity : ComponentActivity() {

    private val viewModel: MeldViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val lightCanvas = android.graphics.Color.parseColor("#FAF4EC")
        val darkCanvas = android.graphics.Color.parseColor("#151210")
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(lightCanvas, darkCanvas),
            navigationBarStyle = SystemBarStyle.auto(lightCanvas, darkCanvas)
        )

        // Handle incoming "Share to MELD" intent on fresh launch (skip on rotation/history relaunch)
        val fromHistory = ((intent?.flags ?: 0) and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0
        if (savedInstanceState == null && !fromHistory) {
            handleIncomingIntent(intent)
        }

        setContent {
            val uiState by viewModel.uiState.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (uiState.themeMode) {
                MeldThemeMode.SYSTEM -> systemDark
                MeldThemeMode.LIGHT -> false
                MeldThemeMode.DARK -> true
            }

            LaunchedEffect(darkTheme) {
                val barStyle = if (darkTheme) {
                    SystemBarStyle.dark(darkCanvas)
                } else {
                    SystemBarStyle.light(lightCanvas, darkCanvas)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }

            MeldTheme(darkTheme = darkTheme) {

                LaunchedEffect(Unit) {
                    viewModel.loadPersistedPreferences(this@MainActivity)
                    viewModel.ensureDefaultFileLoaded(this@MainActivity)
                }

                val filePickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri: Uri? ->
                    if (uri != null) {
                        viewModel.importExternalUri(this@MainActivity, uri)
                    }
                }

                val multiFilePickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenMultipleDocuments()
                ) { uris: List<Uri> ->
                    if (uris.isNotEmpty()) {
                        val activeTool = (uiState.route as? app.meld.android.ui.MeldScreenRoute.Task)?.tool
                        if (activeTool != null && activeTool.supportsBatchQueue) {
                            viewModel.appendExternalUrisToBatch(this@MainActivity, activeTool, uris)
                        }
                    }
                }

                MeldAppRoot(
                    uiState = uiState,
                    actions = MeldActions(
                        onSelectTab = { tab -> viewModel.selectDockTab(this@MainActivity, tab) },
                        onOpenTask = viewModel::openTask,
                        onOpenResult = viewModel::openResult,
                        onNavigateHome = viewModel::navigateHome,
                        onSetFileSheetVisible = viewModel::setFileSheetVisible,
                        onSetCustomizeHomeSheetVisible = viewModel::setCustomizeHomeSheetVisible,
                        onSetRecentHistorySheetVisible = viewModel::setRecentHistorySheetVisible,
                        onRemoveRecentResult = { conv ->
                            viewModel.removeRecentResult(this@MainActivity, conv)
                        },
                        onSwapHomeQuickTool = { slot, tool ->
                            viewModel.swapHomeQuickTool(this@MainActivity, slot, tool)
                        },
                        onMoveHomeQuickTool = { idx, delta ->
                            viewModel.moveHomeQuickTool(this@MainActivity, idx, delta)
                        },
                        onSwapHomeGridTool = { slot, tool ->
                            viewModel.swapHomeGridTool(this@MainActivity, slot, tool)
                        },
                        onMoveHomeGridTool = { idx, delta ->
                            viewModel.moveHomeGridTool(this@MainActivity, idx, delta)
                        },
                        onAddHomeGridTool = { tool ->
                            viewModel.addHomeGridTool(this@MainActivity, tool)
                        },
                        onRemoveHomeGridTool = { tool ->
                            viewModel.removeHomeGridTool(this@MainActivity, tool)
                        },
                        onResetHomeLayout = {
                            viewModel.resetHomeLayoutToDefaults(this@MainActivity)
                        },
                        onClearBanner = viewModel::clearBanner,
                        onPickExternalFile = {
                            viewModel.setFileSheetVisible(false)
                            filePickerLauncher.launch(arrayOf("*/*"))
                        },
                        onPickBatchFiles = { tool ->
                            val mimeTypes = when (tool) {
                                app.meld.android.model.MeldToolId.PDF_MERGE -> arrayOf("application/pdf")
                                app.meld.android.model.MeldToolId.COLLAGE,
                                app.meld.android.model.MeldToolId.IMG_TO_PDF -> arrayOf("image/*")
                                else -> arrayOf("*/*")
                            }
                            multiFilePickerLauncher.launch(mimeTypes)
                        },
                        onAddBatchSample = { tool ->
                            viewModel.appendSampleToBatch(this@MainActivity, tool)
                        },
                        onAddBatchRecent = { tool, conv ->
                            viewModel.appendRecentResultToBatch(this@MainActivity, tool, conv)
                        },
                        onDuplicateBatchItem = { tool, index ->
                            viewModel.duplicateBatchItem(this@MainActivity, tool, index)
                        },
                        onMoveBatchItem = viewModel::moveBatchItem,
                        onRemoveBatchItem = viewModel::removeBatchItem,
                        onLoadSample = { preset ->
                            viewModel.loadSamplePreset(this@MainActivity, preset)
                        },
                        onLoadCompatibleSample = { tool ->
                            viewModel.loadCompatibleSampleForTool(this@MainActivity, tool)
                        },
                        onSelectMode = viewModel::selectMode,
                        onSelectCategory = viewModel::selectCategory,
                        onToggleCompatibleOnly = viewModel::toggleCompatibleOnlyFilter,
                        onSearchChange = viewModel::updateSearchQuery,
                        onRunTool = { tool ->
                            viewModel.executeTool(this@MainActivity, tool)
                        },
                        onCancelProcessing = viewModel::cancelActiveTask,
                        onContinueTool = viewModel::continueWithResult,
                        onSaveToDownloads = { file ->
                            viewModel.saveToDownloads(this@MainActivity, file)
                        },
                        onOpenExternal = { file ->
                            openOutputExternal(file)
                        },
                        onRenameResult = { conv, newBase ->
                            viewModel.renameResultOutput(this@MainActivity, conv, newBase)
                        },
                        onShowBanner = viewModel::showBanner,
                        onShareResult = { outputFile ->
                            shareOutputFile(outputFile)
                        },
                        onUpdateTargetKb = { kb ->
                            viewModel.updateOptions { it.copy(targetKb = kb) }
                        },
                        onUpdateResizePercent = { pct ->
                            viewModel.updateOptions { it.copy(resizePercent = pct) }
                        },
                        onToggleStudioFrame = { enabled ->
                            viewModel.updateOptions { it.copy(addStudioFrame = enabled) }
                        },
                        onUpdateStampText = { text ->
                            viewModel.updateOptions { it.copy(stampText = text) }
                        },
                        onUpdateStampPassword = { password ->
                            viewModel.updateOptions { it.copy(stampPassword = password) }
                        },
                        onUpdateQrPayload = { payload ->
                            viewModel.updateOptions { it.copy(qrPayloadText = payload) }
                        },
                        onUpdatePageRange = { start, end ->
                            viewModel.updateOptions { it.copy(pageRangeStart = start, pageRangeEnd = end) }
                        },
                        onUpdatePdfImageScope = { allPages, pageNumber ->
                            viewModel.updateOptions {
                                it.copy(pdfImageAllPages = allPages, pdfImagePage = pageNumber)
                            }
                        },
                        onUpdatePptxImageScope = { allSlides, slideNumber ->
                            viewModel.updateOptions {
                                it.copy(pptxImageAllSlides = allSlides, pptxImageSlide = slideNumber)
                            }
                        },
                        onUpdateChromaTolerance = { tol ->
                            viewModel.updateOptions { it.copy(chromaTolerance = tol) }
                        },
                        onUpdateSelectedZipEntry = { entryName ->
                            viewModel.updateOptions { it.copy(selectedZipEntry = entryName) }
                        },
                        onExtractZipEntry = { zipFile, entryName ->
                            viewModel.extractZipEntryFromInspector(this@MainActivity, zipFile, entryName)
                        },
                        onUpdateOrganizePages = { pages ->
                            viewModel.updateOptions { it.copy(organizePages = pages) }
                        },
                        onUpdateSignature = { strokes, typedName, targetPage, allPages, placement ->
                            viewModel.updateOptions {
                                it.copy(
                                    signatureStrokes = strokes,
                                    signatureTypedName = typedName,
                                    signatureTargetPage = targetPage,
                                    signatureAllPages = allPages,
                                    signaturePlacement = placement
                                )
                            }
                        },
                        onUpdateRedactScope = { targetPage, allPages ->
                            viewModel.updateOptions {
                                it.copy(redactTargetPage = targetPage, redactAllPages = allPages)
                            }
                        },
                        onUpdateRedactionZones = { zones ->
                            viewModel.updateOptions { it.copy(redactionZones = zones) }
                        },
                        onToggleAutoDownloads = { enabled ->
                            viewModel.toggleAutoDownloads(this@MainActivity, enabled)
                        },
                        onUpdateThemeMode = { mode ->
                            viewModel.updateThemeMode(this@MainActivity, mode)
                        },
                        onClearCache = {
                            viewModel.clearLocalCacheAndHistory(this@MainActivity)
                        },
                        onUpdateHandoutMode = { pagesPerSheet ->
                            viewModel.updateHandoutPagesPerSheet(this@MainActivity, pagesPerSheet)
                        }
                    )
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(incoming: Intent?) {
        when (incoming?.action) {
            Intent.ACTION_SEND -> {
                val sharedUri = IntentCompat.getParcelableExtra(incoming, Intent.EXTRA_STREAM, Uri::class.java)
                // Mark consumed so configuration changes will not re-import stale intents
                incoming.action = null
                if (sharedUri != null) {
                    viewModel.importExternalUri(this, sharedUri)
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                val sharedUris = IntentCompat.getParcelableArrayListExtra(incoming, Intent.EXTRA_STREAM, Uri::class.java)
                incoming.action = null
                if (!sharedUris.isNullOrEmpty()) {
                    viewModel.importMultipleIncomingUris(this, sharedUris)
                }
            }
            Intent.ACTION_VIEW -> {
                val viewUri = incoming.data
                incoming.action = null
                incoming.data = null
                if (viewUri != null) {
                    viewModel.importExternalUri(this, viewUri)
                }
            }
        }
    }

    private fun mimeTypeForFile(file: File): String = when (file.extension.lowercase()) {
        "pdf" -> "application/pdf"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        "bmp" -> "image/bmp"
        "tiff", "tif" -> "image/tiff"
        "json" -> "application/json"
        "md", "txt" -> "text/plain"
        "html" -> "text/html"
        "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
        "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        "wav" -> "audio/wav"
        "zip" -> "application/zip"
        "heic" -> "image/heic"
        "heif" -> "image/heif"
        else -> "*/*"
    }

    private fun openOutputExternal(file: File) {
        if (!file.exists()) return
        val launched = runCatching {
            val uri = FileProvider.getUriForFile(
                this,
                "${applicationContext.packageName}.fileprovider",
                file
            )
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeTypeForFile(file))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(viewIntent, file.name))
            true
        }.getOrDefault(false)
        if (!launched) {
            viewModel.showBanner(
                getString(R.string.vm_err_no_viewer, file.extension.uppercase()),
                isError = true
            )
        }
    }

    private fun shareOutputFile(file: File) {
        if (!file.exists()) return
        runCatching {
            val uri = FileProvider.getUriForFile(
                this,
                "${applicationContext.packageName}.fileprovider",
                file
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeTypeForFile(file)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(shareIntent, getString(R.string.share_chooser_title)))
        }
    }
}
