package app.meld.android.ui

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.meld.android.R
import app.meld.android.engine.DocumentEngine
import app.meld.android.engine.ImageEngine
import app.meld.android.engine.MediaEngine
import app.meld.android.engine.PptxEngine
import app.meld.android.engine.SampleFileFactory
import app.meld.android.model.ConversionResult
import app.meld.android.model.HomeLayoutConfig
import app.meld.android.model.MeldCategory
import app.meld.android.model.MeldMode
import app.meld.android.model.MeldThemeMode
import app.meld.android.model.MeldToolId
import app.meld.android.model.ProcessingProgress
import app.meld.android.model.ProgressUnit
import app.meld.android.model.SelectedFileInfo
import app.meld.android.model.ToolOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt

enum class SamplePreset(@StringRes val labelRes: Int, @StringRes val badgeRes: Int) {
    PDF_DECK(R.string.sample_pdf_label, R.string.sample_pdf_badge),
    PPTX_DECK(R.string.sample_pptx_label, R.string.sample_pptx_badge),
    STUDIO_IMAGE(R.string.sample_image_label, R.string.sample_image_badge),
    SYNTH_AUDIO(R.string.sample_audio_label, R.string.sample_audio_badge),
    BENCHMARK_CSV(R.string.sample_csv_label, R.string.sample_csv_badge)
}

enum class DockTab(@StringRes val labelRes: Int) {
    STUDIO(R.string.nav_studio),
    ALL_TOOLS(R.string.nav_tools),
    SETTINGS(R.string.nav_prefs)
}

sealed class MeldScreenRoute {
    data object Home : MeldScreenRoute()
    data class Task(val tool: MeldToolId) : MeldScreenRoute()
    data class Result(val conversion: ConversionResult) : MeldScreenRoute()
}

data class MeldUiState(
    val activeTab: DockTab = DockTab.STUDIO,
    val route: MeldScreenRoute = MeldScreenRoute.Home,
    val selectedMode: MeldMode = MeldMode.ALL,
    val selectedCategory: MeldCategory = MeldCategory.ALL,
    val filterCompatibleOnly: Boolean = false,
    val searchQuery: String = "",
    val selectedFile: SelectedFileInfo? = null,
    val isSelectedFileSample: Boolean = true,
    val options: ToolOptions = ToolOptions(),
    val isProcessing: Boolean = false,
    val processingProgress: ProcessingProgress? = null,
    val showFileSheet: Boolean = false,
    val showCustomizeHomeSheet: Boolean = false,
    val showRecentHistorySheet: Boolean = false,
    val homeLayout: HomeLayoutConfig = HomeLayoutConfig(),
    val bannerMessage: String? = null,
    val isBannerError: Boolean = false,
    val recentResults: List<ConversionResult> = emptyList(),
    val stagedBatchFiles: List<SelectedFileInfo> = emptyList(),
    val defaultSaveToDownloads: Boolean = false,
    val themeMode: MeldThemeMode = MeldThemeMode.SYSTEM,
    val cachedStorageBytes: Long = 0L
)

class MeldViewModel : ViewModel() {

    private companion object {
        const val PREFS_NAME = "meld_prefs"
        const val KEY_AUTO_DOWNLOADS = "default_save_to_downloads"
        const val KEY_THEME_MODE = "app_theme_mode"
        const val KEY_HANDOUT_PAGES = "handout_pages_per_sheet"
        const val KEY_HOME_CUSTOM = "home_layout_custom"
        const val KEY_HOME_QUICK_TOOLS = "home_quick_tools"
        const val KEY_HOME_GRID_TOOLS = "home_grid_tools"
        const val KEY_RECENT_RESULTS = "recent_results_v1"
        const val MAX_IMPORT_BYTES = 100L * 1024L * 1024L // 100 MB safety cap
        const val MAX_CACHED_FILES = 16
        val VALID_EXT_REGEX = Regex("^[A-Za-z0-9]{1,8}$")
    }

    private val _uiState = MutableStateFlow(MeldUiState())
    val uiState: StateFlow<MeldUiState> = _uiState.asStateFlow()

    private val importInFlightCount = AtomicInteger(0)
    private var activeToolJob: Job? = null
    private var activeImportJob: Job? = null
    private var prefsLoaded = false

    fun loadPersistedPreferences(context: Context) {
        if (prefsLoaded) return
        prefsLoaded = true
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedAuto = prefs.getBoolean(KEY_AUTO_DOWNLOADS, false)
        val savedTheme = MeldThemeMode.fromPref(prefs.getString(KEY_THEME_MODE, null))
        val savedHandout = prefs.getInt(KEY_HANDOUT_PAGES, 3).coerceIn(2, 4)
        val savedHomeLayout = HomeLayoutConfig.fromPreferences(
            isCustom = prefs.getBoolean(KEY_HOME_CUSTOM, false),
            quickCsv = prefs.getString(KEY_HOME_QUICK_TOOLS, null),
            gridCsv = prefs.getString(KEY_HOME_GRID_TOOLS, null)
        )
        val rawRecents = prefs.getString(KEY_RECENT_RESULTS, null)
        _uiState.update { state ->
            state.copy(
                defaultSaveToDownloads = savedAuto,
                themeMode = savedTheme,
                homeLayout = savedHomeLayout,
                options = state.options.copy(handoutPagesPerSheet = savedHandout)
            )
        }
        viewModelScope.launch {
            val (recents, cacheBytes) = withContext(Dispatchers.IO) {
                ConversionResult.deserializeList(rawRecents) to computeCachedStorageBytes(appContext)
            }
            _uiState.update { state ->
                val merged = if (state.recentResults.isEmpty()) {
                    recents
                } else {
                    (state.recentResults + recents)
                        .distinctBy { it.outputFile.absolutePath }
                        .take(12)
                }
                state.copy(recentResults = merged, cachedStorageBytes = cacheBytes)
            }
        }
    }

    fun ensureDefaultFileLoaded(context: Context) {
        if (_uiState.value.selectedFile != null || importInFlightCount.get() > 0) return
        viewModelScope.launch {
            val info = withContext(Dispatchers.IO) {
                val sampleDir = File(context.cacheDir, "samples").apply { mkdirs() }
                val pdf = SampleFileFactory.createSamplePdf(sampleDir)
                buildFileInfo(pdf)
            }
            _uiState.update { state ->
                // Never overwrite an incoming ACTION_SEND or user-picked file loaded concurrently
                if (state.selectedFile != null || importInFlightCount.get() > 0) {
                    state
                } else {
                    state.copy(
                        selectedFile = info,
                        isSelectedFileSample = true,
                        options = clampOptionsForFile(info, state.options)
                    )
                }
            }
        }
    }

    fun selectDockTab(context: Context, tab: DockTab) {
        activeToolJob?.cancel()
        activeToolJob = null
        _uiState.update {
            it.copy(
                activeTab = tab,
                route = MeldScreenRoute.Home,
                isProcessing = false,
                processingProgress = null,
                bannerMessage = null,
                isBannerError = false
            )
        }
        if (tab == DockTab.SETTINGS) {
            val appContext = context.applicationContext
            viewModelScope.launch {
                val bytes = withContext(Dispatchers.IO) { computeCachedStorageBytes(appContext) }
                _uiState.update { it.copy(cachedStorageBytes = bytes) }
            }
        }
    }

    fun selectDockTab(tab: DockTab) {
        activeToolJob?.cancel()
        activeToolJob = null
        _uiState.update {
            it.copy(
                activeTab = tab,
                route = MeldScreenRoute.Home,
                isProcessing = false,
                processingProgress = null,
                bannerMessage = null,
                isBannerError = false
            )
        }
    }

    fun openTask(tool: MeldToolId) {
        _uiState.update {
            it.copy(
                route = MeldScreenRoute.Task(tool),
                stagedBatchFiles = seedBatchForTool(tool, it.selectedFile),
                bannerMessage = null,
                isBannerError = false
            )
        }
    }

    fun openResult(conversion: ConversionResult) {
        _uiState.update { it.copy(route = MeldScreenRoute.Result(conversion), bannerMessage = null, isBannerError = false) }
    }

    fun navigateHome() {
        activeToolJob?.cancel()
        activeToolJob = null
        _uiState.update {
            it.copy(
                route = MeldScreenRoute.Home,
                isProcessing = false,
                processingProgress = null,
                bannerMessage = null,
                isBannerError = false
            )
        }
    }

    fun setFileSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showFileSheet = visible) }
    }

    fun setCustomizeHomeSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showCustomizeHomeSheet = visible) }
    }

    fun setRecentHistorySheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showRecentHistorySheet = visible) }
    }

    fun removeRecentResult(context: Context, conversion: ConversionResult) {
        val targetPath = conversion.outputFile.absolutePath
        val updatedRecents = _uiState.value.recentResults.filterNot {
            it.outputFile.absolutePath == targetPath
        }
        val appContext = context.applicationContext
        viewModelScope.launch {
            val updatedBytes = withContext(Dispatchers.IO) {
                val outputsDir = File(appContext.cacheDir, "outputs").canonicalPath
                val candidateCanonical = runCatching { conversion.outputFile.canonicalPath }.getOrNull()
                if (candidateCanonical != null && candidateCanonical.startsWith(outputsDir)) {
                    runCatching { conversion.outputFile.delete() }
                }
                persistRecentResultsLocked(appContext, updatedRecents)
                computeCachedStorageBytes(appContext)
            }
            _uiState.update { state ->
                state.copy(
                    recentResults = updatedRecents,
                    cachedStorageBytes = updatedBytes,
                    showRecentHistorySheet = state.showRecentHistorySheet && updatedRecents.isNotEmpty(),
                    bannerMessage = appContext.getString(R.string.vm_recent_removed),
                    isBannerError = false
                )
            }
        }
    }

    fun swapHomeQuickTool(context: Context, slotIndex: Int, newTool: MeldToolId) {
        mutateHomeLayout(context) { layout, ext ->
            layout.swapQuickTool(slotIndex, newTool, currentExt = ext)
        }
    }

    fun moveHomeQuickTool(context: Context, index: Int, delta: Int) {
        mutateHomeLayout(context) { layout, ext ->
            layout.moveQuickTool(index, delta, currentExt = ext)
        }
    }

    fun swapHomeGridTool(context: Context, slotIndex: Int, newTool: MeldToolId) {
        mutateHomeLayout(context) { layout, ext ->
            layout.swapGridTool(slotIndex, newTool, currentExt = ext)
        }
    }

    fun moveHomeGridTool(context: Context, index: Int, delta: Int) {
        mutateHomeLayout(context) { layout, ext ->
            layout.moveGridTool(index, delta, currentExt = ext)
        }
    }

    fun addHomeGridTool(context: Context, tool: MeldToolId) {
        mutateHomeLayout(context) { layout, ext ->
            layout.addGridTool(tool, currentExt = ext)
        }
    }

    fun removeHomeGridTool(context: Context, tool: MeldToolId) {
        mutateHomeLayout(context) { layout, ext ->
            layout.removeGridTool(tool, currentExt = ext)
        }
    }

    fun resetHomeLayoutToDefaults(context: Context) {
        val defaultLayout = HomeLayoutConfig(isCustom = false)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_HOME_CUSTOM, false)
            .remove(KEY_HOME_QUICK_TOOLS)
            .remove(KEY_HOME_GRID_TOOLS)
            .apply()
        _uiState.update {
            it.copy(
                homeLayout = defaultLayout,
                bannerMessage = context.getString(R.string.vm_home_layout_reset),
                isBannerError = false
            )
        }
    }

    private fun mutateHomeLayout(
        context: Context,
        transform: (HomeLayoutConfig, String) -> HomeLayoutConfig
    ) {
        val currentState = _uiState.value
        val ext = currentState.selectedFile?.extension?.lowercase() ?: "pdf"
        val updated = transform(currentState.homeLayout, ext)
        persistHomeLayout(context, updated)
    }

    private fun persistHomeLayout(context: Context, config: HomeLayoutConfig) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_HOME_CUSTOM, config.isCustom)
            .putString(KEY_HOME_QUICK_TOOLS, HomeLayoutConfig.serializeTools(config.quickTools))
            .putString(KEY_HOME_GRID_TOOLS, HomeLayoutConfig.serializeTools(config.gridTools))
            .apply()
        _uiState.update { it.copy(homeLayout = config) }
    }

    fun selectMode(mode: MeldMode) {
        _uiState.update { it.copy(selectedMode = mode) }
    }

    fun selectCategory(category: MeldCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun toggleCompatibleOnlyFilter(enabled: Boolean) {
        _uiState.update { it.copy(filterCompatibleOnly = enabled) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun updateOptions(transform: (ToolOptions) -> ToolOptions) {
        _uiState.update { it.copy(options = transform(it.options)) }
    }

    fun updateHandoutPagesPerSheet(context: Context, pagesPerSheet: Int) {
        val clamped = pagesPerSheet.coerceIn(2, 4)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_HANDOUT_PAGES, clamped)
            .apply()
        _uiState.update { it.copy(options = it.options.copy(handoutPagesPerSheet = clamped)) }
    }

    fun toggleAutoDownloads(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_AUTO_DOWNLOADS, enabled)
            .apply()
        _uiState.update { it.copy(defaultSaveToDownloads = enabled) }
    }

    fun updateThemeMode(context: Context, mode: MeldThemeMode) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, mode.name)
            .apply()
        _uiState.update { it.copy(themeMode = mode) }
    }

    private fun persistRecentResultsLocked(appContext: Context, recents: List<ConversionResult>) {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RECENT_RESULTS, ConversionResult.serializeList(recents))
            .apply()
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null, isBannerError = false) }
    }

    fun showBanner(message: String, isError: Boolean = false) {
        _uiState.update { it.copy(bannerMessage = message, isBannerError = isError) }
    }

    fun renameResultOutput(context: Context, conversion: ConversionResult, rawNewBaseName: String) {
        val currentFile = conversion.outputFile
        if (!currentFile.exists()) return
        val sanitizedBase = ConversionResult.sanitizeOutputBaseName(rawNewBaseName)
        if (sanitizedBase.isBlank()) {
            showBanner(context.getString(R.string.vm_err_rename_invalid), isError = true)
            return
        }
        val ext = currentFile.extension
        val targetName = if (ext.isNotBlank()) "$sanitizedBase.$ext" else sanitizedBase
        if (targetName == currentFile.name) return

        val parentDir = currentFile.parentFile ?: return
        val targetFile = File(parentDir, targetName)
        if (targetFile.exists()) {
            showBanner(context.getString(R.string.vm_err_rename_exists, targetName), isError = true)
            return
        }

        viewModelScope.launch {
            val renamed = withContext(Dispatchers.IO) { currentFile.renameTo(targetFile) }
            if (!renamed) {
                showBanner(context.getString(R.string.vm_err_rename_invalid), isError = true)
                return@launch
            }
            val updated = conversion.copy(
                outputFile = targetFile,
                outputSizeBytes = targetFile.length()
            )
            val appContext = context.applicationContext
            val updatedRecents = _uiState.value.recentResults.map { item ->
                if (item.outputFile.absolutePath == currentFile.absolutePath) updated else item
            }
            withContext(Dispatchers.IO) {
                persistRecentResultsLocked(appContext, updatedRecents)
            }
            _uiState.update { state ->
                val newRoute = if ((state.route as? MeldScreenRoute.Result)?.conversion?.outputFile?.absolutePath == currentFile.absolutePath) {
                    MeldScreenRoute.Result(updated)
                } else {
                    state.route
                }
                state.copy(
                    route = newRoute,
                    recentResults = updatedRecents,
                    bannerMessage = context.getString(R.string.vm_renamed_to, targetFile.name),
                    isBannerError = false
                )
            }
        }
    }

    fun cancelActiveTask() {
        activeToolJob?.cancel()
        activeToolJob = null
        _uiState.update {
            it.copy(
                isProcessing = false,
                processingProgress = null
            )
        }
    }

    fun continueWithResult(conversion: ConversionResult, nextTool: MeldToolId) {
        if (_uiState.value.isProcessing) return
        viewModelScope.launch {
            val info = withContext(Dispatchers.IO) { buildFileInfo(conversion.outputFile) }
            _uiState.update {
                it.copy(
                    selectedFile = info,
                    isSelectedFileSample = false,
                    stagedBatchFiles = seedBatchForTool(nextTool, info),
                    options = clampOptionsForFile(info, it.options),
                    route = MeldScreenRoute.Task(nextTool),
                    bannerMessage = null,
                    isBannerError = false
                )
            }
        }
    }

    private fun seedBatchForTool(tool: MeldToolId, file: SelectedFileInfo?): List<SelectedFileInfo> {
        if (!tool.supportsBatchQueue || file == null || !file.file.isFile) return emptyList()
        return if (isCompatibleForBatch(tool, file)) listOf(file) else emptyList()
    }

    private fun isCompatibleForBatch(tool: MeldToolId, info: SelectedFileInfo): Boolean =
        when (tool) {
            MeldToolId.PDF_MERGE -> info.extension.equals("pdf", ignoreCase = true)
            MeldToolId.COLLAGE, MeldToolId.IMG_TO_PDF -> tool.acceptsExtension(info.extension)
            MeldToolId.PACK_ZIP -> true
            else -> false
        }

    fun appendSampleToBatch(context: Context, tool: MeldToolId) {
        val current = _uiState.value
        if (current.isProcessing || !tool.supportsBatchQueue) return
        if (current.stagedBatchFiles.size >= tool.maxBatchCount) {
            _uiState.update {
                it.copy(bannerMessage = context.getString(R.string.vm_batch_limit_reached, tool.maxBatchCount), isBannerError = false)
            }
            return
        }
        viewModelScope.launch {
            val info = runCatching {
                withContext(Dispatchers.IO) {
                    val sampleDir = File(context.cacheDir, "samples").apply { mkdirs() }
                    val sampleFile = when (tool) {
                        MeldToolId.PDF_MERGE -> SampleFileFactory.createSamplePdf(sampleDir)
                        MeldToolId.COLLAGE, MeldToolId.IMG_TO_PDF -> SampleFileFactory.createSampleImage(sampleDir)
                        MeldToolId.PACK_ZIP -> {
                            val existingNames = current.stagedBatchFiles.map { it.displayName }.toSet()
                            val candidates = listOf(
                                SampleFileFactory.createSamplePdf(sampleDir),
                                SampleFileFactory.createSampleImage(sampleDir),
                                SampleFileFactory.createSamplePptx(sampleDir),
                                SampleFileFactory.createSampleCsv(sampleDir),
                                SampleFileFactory.createSampleAudioWav(sampleDir)
                            )
                            candidates.firstOrNull { it.name !in existingNames }
                                ?: candidates[current.stagedBatchFiles.size % candidates.size]
                        }
                        else -> autoProvideSampleForTool(context, tool)
                    }
                    buildFileInfo(sampleFile)
                }
            }
            info.onSuccess { added ->
                _uiState.update { state ->
                    if (state.stagedBatchFiles.size >= tool.maxBatchCount) state
                    else state.copy(
                        stagedBatchFiles = state.stagedBatchFiles + added,
                        bannerMessage = context.getString(R.string.vm_batch_added_one, added.cleanTitle),
                        isBannerError = false
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(bannerMessage = err.message ?: context.getString(R.string.vm_failed_create_sample), isBannerError = true)
                }
            }
        }
    }

    fun appendRecentResultToBatch(context: Context, tool: MeldToolId, conversion: ConversionResult) {
        val current = _uiState.value
        if (current.isProcessing || !tool.supportsBatchQueue) return
        if (current.stagedBatchFiles.size >= tool.maxBatchCount) {
            _uiState.update {
                it.copy(bannerMessage = context.getString(R.string.vm_batch_limit_reached, tool.maxBatchCount), isBannerError = false)
            }
            return
        }
        viewModelScope.launch {
            val info = withContext(Dispatchers.IO) {
                if (conversion.outputFile.isFile) buildFileInfo(conversion.outputFile) else null
            }
            if (info != null && isCompatibleForBatch(tool, info)) {
                _uiState.update { state ->
                    if (state.stagedBatchFiles.size >= tool.maxBatchCount) state
                    else state.copy(
                        stagedBatchFiles = state.stagedBatchFiles + info,
                        bannerMessage = context.getString(R.string.vm_batch_added_one, info.cleanTitle),
                        isBannerError = false
                    )
                }
            }
        }
    }

    fun duplicateBatchItem(context: Context, tool: MeldToolId, index: Int) {
        val current = _uiState.value
        val item = current.stagedBatchFiles.getOrNull(index) ?: return
        if (current.stagedBatchFiles.size >= tool.maxBatchCount) {
            _uiState.update {
                it.copy(bannerMessage = context.getString(R.string.vm_batch_limit_reached, tool.maxBatchCount), isBannerError = false)
            }
            return
        }
        val updated = current.stagedBatchFiles.toMutableList().apply {
            add((index + 1).coerceAtMost(size), item)
        }
        _uiState.update { it.copy(stagedBatchFiles = updated, bannerMessage = null, isBannerError = false) }
    }

    fun moveBatchItem(index: Int, delta: Int) {
        _uiState.update { state ->
            val list = state.stagedBatchFiles.toMutableList()
            val target = index + delta
            if (index !in list.indices || target !in list.indices || delta == 0) {
                state
            } else {
                val moved = list.removeAt(index)
                list.add(target, moved)
                state.copy(stagedBatchFiles = list)
            }
        }
    }

    fun removeBatchItem(index: Int) {
        _uiState.update { state ->
            if (index !in state.stagedBatchFiles.indices) state
            else {
                val updated = state.stagedBatchFiles.toMutableList().apply { removeAt(index) }
                state.copy(stagedBatchFiles = updated)
            }
        }
    }

    fun loadSamplePreset(context: Context, preset: SamplePreset) {
        if (_uiState.value.isProcessing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, showFileSheet = false, bannerMessage = null, isBannerError = false) }
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val sampleDir = File(context.cacheDir, "samples").apply { mkdirs() }
                    val file = when (preset) {
                        SamplePreset.PDF_DECK -> SampleFileFactory.createSamplePdf(sampleDir)
                        SamplePreset.PPTX_DECK -> SampleFileFactory.createSamplePptx(sampleDir)
                        SamplePreset.STUDIO_IMAGE -> SampleFileFactory.createSampleImage(sampleDir)
                        SamplePreset.SYNTH_AUDIO -> SampleFileFactory.createSampleAudioWav(sampleDir)
                        SamplePreset.BENCHMARK_CSV -> SampleFileFactory.createSampleCsv(sampleDir)
                    }
                    buildFileInfo(file)
                }
            }
            result.onSuccess { info ->
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        selectedFile = info,
                        isSelectedFileSample = true,
                        options = clampOptionsForFile(info, it.options),
                        bannerMessage = context.getString(R.string.vm_loaded_sample, info.cleanTitle),
                        isBannerError = false
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        bannerMessage = err.message ?: context.getString(R.string.vm_failed_create_sample),
                        isBannerError = true
                    )
                }
            }
        }
    }

    fun loadCompatibleSampleForTool(context: Context, tool: MeldToolId) {
        if (_uiState.value.isProcessing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, showFileSheet = false, bannerMessage = null, isBannerError = false) }
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val sampleFile = autoProvideSampleForTool(context, tool)
                    buildFileInfo(sampleFile)
                }
            }
            result.onSuccess { info ->
                _uiState.update { state ->
                    state.copy(
                        isProcessing = false,
                        selectedFile = info,
                        isSelectedFileSample = true,
                        stagedBatchFiles = seedBatchForTool(tool, info),
                        options = clampOptionsForFile(info, state.options),
                        bannerMessage = context.getString(R.string.vm_loaded_sample, info.cleanTitle),
                        isBannerError = false
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        bannerMessage = err.message ?: context.getString(R.string.vm_failed_create_sample),
                        isBannerError = true
                    )
                }
            }
        }
    }

    fun importExternalUri(context: Context, uri: Uri) {
        activeToolJob?.cancel()
        activeToolJob = null
        activeImportJob?.cancel()

        importInFlightCount.incrementAndGet()
        activeImportJob = viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, showFileSheet = false, bannerMessage = null, isBannerError = false) }
            try {
                val result = runCatching {
                    withContext(Dispatchers.IO) { copyContentUriToFileInfo(context, uri) }
                }
                result.onSuccess { imported ->
                    _uiState.update {
                        val activeTaskTool = (it.route as? MeldScreenRoute.Task)?.tool
                        it.copy(
                            isProcessing = false,
                            selectedFile = imported,
                            isSelectedFileSample = false,
                            stagedBatchFiles = if (activeTaskTool != null) {
                                seedBatchForTool(activeTaskTool, imported)
                            } else {
                                it.stagedBatchFiles
                            },
                            options = clampOptionsForFile(imported, it.options),
                            bannerMessage = context.getString(R.string.vm_ready_file, imported.cleanTitle),
                            isBannerError = false
                        )
                    }
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    _uiState.update {
                        it.copy(
                            isProcessing = false,
                            bannerMessage = err.message ?: context.getString(R.string.vm_err_could_not_open),
                            isBannerError = true
                        )
                    }
                }
            } finally {
                importInFlightCount.decrementAndGet()
            }
        }
    }

    fun appendExternalUrisToBatch(context: Context, tool: MeldToolId, uris: List<Uri>) {
        if (uris.isEmpty() || !tool.supportsBatchQueue) return
        val remainingSlots = (tool.maxBatchCount - _uiState.value.stagedBatchFiles.size).coerceAtLeast(0)
        if (remainingSlots == 0) {
            _uiState.update {
                it.copy(bannerMessage = context.getString(R.string.vm_batch_limit_reached, tool.maxBatchCount), isBannerError = false)
            }
            return
        }

        activeImportJob?.cancel()
        importInFlightCount.incrementAndGet()
        activeImportJob = viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, bannerMessage = null, isBannerError = false) }
            try {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        val accepted = mutableListOf<SelectedFileInfo>()
                        var skipped = 0
                        for (uri in uris) {
                            if (accepted.size >= remainingSlots) {
                                skipped++
                                continue
                            }
                            val info = copyContentUriToFileInfo(context, uri)
                            if (isCompatibleForBatch(tool, info)) {
                                accepted.add(info)
                            } else {
                                skipped++
                            }
                        }
                        accepted to skipped
                    }
                }
                result.onSuccess { (accepted, skipped) ->
                    _uiState.update { state ->
                        val updatedBatch = (state.stagedBatchFiles + accepted).take(tool.maxBatchCount)
                        val primaryFile = state.selectedFile ?: accepted.firstOrNull()
                        val msg = when {
                            accepted.isEmpty() -> context.getString(R.string.vm_batch_no_compatible)
                            skipped > 0 -> context.getString(R.string.vm_batch_added_filtered, accepted.size, skipped)
                            accepted.size == 1 -> context.getString(R.string.vm_batch_added_one, accepted.first().cleanTitle)
                            else -> context.getString(R.string.vm_batch_added_many, accepted.size)
                        }
                        state.copy(
                            isProcessing = false,
                            selectedFile = primaryFile,
                            isSelectedFileSample = if (accepted.isNotEmpty() && state.selectedFile == null) false else state.isSelectedFileSample,
                            stagedBatchFiles = updatedBatch,
                            bannerMessage = msg,
                            isBannerError = accepted.isEmpty()
                        )
                    }
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    _uiState.update {
                        it.copy(
                            isProcessing = false,
                            bannerMessage = err.message ?: context.getString(R.string.vm_err_could_not_open),
                            isBannerError = true
                        )
                    }
                }
            } finally {
                importInFlightCount.decrementAndGet()
            }
        }
    }

    fun importMultipleIncomingUris(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return
        if (uris.size == 1) {
            importExternalUri(context, uris.first())
            return
        }
        activeToolJob?.cancel()
        activeToolJob = null
        activeImportJob?.cancel()

        importInFlightCount.incrementAndGet()
        activeImportJob = viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, showFileSheet = false, bannerMessage = null, isBannerError = false) }
            try {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        uris.take(MeldToolId.PACK_ZIP.maxBatchCount).map { uri ->
                            copyContentUriToFileInfo(context, uri)
                        }
                    }
                }
                result.onSuccess { imported ->
                    if (imported.isEmpty()) {
                        _uiState.update { it.copy(isProcessing = false) }
                        return@onSuccess
                    }
                    val targetTool = when {
                        imported.all { it.extension.equals("pdf", ignoreCase = true) } -> MeldToolId.PDF_MERGE
                        imported.all { MeldToolId.COLLAGE.acceptsExtension(it.extension) } -> MeldToolId.COLLAGE
                        else -> MeldToolId.PACK_ZIP
                    }
                    val trimmedBatch = imported.take(targetTool.maxBatchCount)
                    val first = trimmedBatch.first()
                    _uiState.update {
                        it.copy(
                            isProcessing = false,
                            selectedFile = first,
                            isSelectedFileSample = false,
                            stagedBatchFiles = trimmedBatch,
                            options = clampOptionsForFile(first, it.options),
                            route = MeldScreenRoute.Task(targetTool),
                            bannerMessage = context.getString(R.string.vm_batch_added_many, trimmedBatch.size),
                            isBannerError = false
                        )
                    }
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    _uiState.update {
                        it.copy(
                            isProcessing = false,
                            bannerMessage = err.message ?: context.getString(R.string.vm_err_could_not_open),
                            isBannerError = true
                        )
                    }
                }
            } finally {
                importInFlightCount.decrementAndGet()
            }
        }
    }

    private suspend fun copyContentUriToFileInfo(context: Context, uri: Uri): SelectedFileInfo {
        val scheme = uri.scheme?.lowercase()
        require(scheme == "content") {
            context.getString(R.string.vm_err_content_uri_only)
        }
        val selfAuthority = "${context.packageName}.fileprovider"
        require(!uri.authority.equals(selfAuthority, ignoreCase = true)) {
            context.getString(R.string.vm_err_internal_uri)
        }

        val resolver = context.contentResolver
        var displayName = "document"
        var declaredSize = -1L
        resolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst()) {
                if (nameIndex >= 0) {
                    displayName = cursor.getString(nameIndex) ?: displayName
                }
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                    declaredSize = cursor.getLong(sizeIndex)
                }
            }
        }
        if (declaredSize > MAX_IMPORT_BYTES) {
            throw IllegalArgumentException(context.getString(R.string.vm_err_exceeds_limit))
        }

        val sanitized = displayName
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trim('.')
            .let { candidate ->
                if (candidate.isBlank() || candidate == "." || candidate == "..") "document" else candidate
            }

        val candidateExt = if (sanitized.contains('.')) sanitized.substringAfterLast('.', "") else ""
        val withExt = if (VALID_EXT_REGEX.matches(candidateExt)) {
            sanitized
        } else {
            val mime = resolver.getType(uri)
            val inferred = mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
            val baseOnly = sanitized.substringBeforeLast('.').ifBlank { "document" }
            if (!inferred.isNullOrBlank()) "$baseOnly.$inferred" else sanitized
        }

        val importDir = File(context.cacheDir, "imports").apply { mkdirs() }
        pruneOldCacheFiles(importDir, maxKeep = MAX_CACHED_FILES)

        val destFile = File.createTempFile("imp_", "_$withExt", importDir)
        val stream = resolver.openInputStream(uri)
            ?: run {
                destFile.delete()
                throw IllegalStateException(context.getString(R.string.vm_err_cannot_read_stream))
            }

        var copyCompleted = false
        try {
            stream.use { input ->
                FileOutputStream(destFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var totalBytes = 0L
                    while (true) {
                        kotlinx.coroutines.currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        totalBytes += read
                        if (totalBytes > MAX_IMPORT_BYTES) {
                            throw IllegalArgumentException(context.getString(R.string.vm_err_stream_exceeds_limit))
                        }
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }
            if (!destFile.exists() || destFile.length() == 0L) {
                throw IllegalStateException(context.getString(R.string.vm_err_empty_file))
            }
            copyCompleted = true
        } finally {
            if (!copyCompleted) {
                destFile.delete()
            }
        }
        return buildFileInfo(destFile, friendlyDisplayName = withExt)
    }

    private fun incompatibleFileMessage(context: Context, file: SelectedFileInfo): String {
        val extLabel = file.extension.uppercase().ifBlank {
            context.getString(R.string.stage_badge_file)
        }
        return context.getString(R.string.incompatible_file_notice, extLabel)
    }

    fun executeTool(context: Context, tool: MeldToolId) {
        val current = _uiState.value
        if (current.isProcessing) return
        val activeFile = current.selectedFile

        if (!tool.supportsBatchQueue && tool != MeldToolId.SCAN_QR) {
            if (activeFile != null && (!tool.acceptsExtension(activeFile.extension) || !activeFile.file.isFile)) {
                _uiState.update {
                    it.copy(
                        bannerMessage = incompatibleFileMessage(context, activeFile),
                        isBannerError = true
                    )
                }
                return
            }
        } else if (tool.supportsBatchQueue) {
            val validBatchFiles = current.stagedBatchFiles.filter {
                it.file.isFile && isCompatibleForBatch(tool, it)
            }
            if (validBatchFiles.isEmpty()) {
                val message = when {
                    activeFile != null && !isCompatibleForBatch(tool, activeFile) ->
                        incompatibleFileMessage(context, activeFile)
                    tool == MeldToolId.PDF_MERGE -> context.getString(R.string.vm_err_merge_need_two)
                    tool == MeldToolId.COLLAGE -> context.getString(R.string.batch_empty_collage)
                    tool == MeldToolId.IMG_TO_PDF -> context.getString(R.string.batch_empty_img_pdf)
                    else -> context.getString(R.string.batch_empty_zip)
                }
                _uiState.update {
                    it.copy(
                        bannerMessage = message,
                        isBannerError = true
                    )
                }
                return
            }
            if (tool == MeldToolId.PDF_MERGE && validBatchFiles.size < 2) {
                _uiState.update {
                    it.copy(
                        bannerMessage = context.getString(R.string.vm_err_merge_need_two),
                        isBannerError = true
                    )
                }
                return
            }
        }

        val opts = current.options

        activeToolJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isProcessing = true,
                    processingProgress = null,
                    bannerMessage = null,
                    isBannerError = false
                )
            }

            val reportProgress: (ProgressUnit, Int, Int) -> Unit = { unit, done, total ->
                val safeTotal = total.coerceAtLeast(1)
                val safeDone = done.coerceIn(1, safeTotal)
                _uiState.update { state ->
                    if (state.isProcessing) {
                        state.copy(processingProgress = ProcessingProgress(safeDone, safeTotal, unit))
                    } else {
                        state
                    }
                }
            }

            val outcome = runCatching {
                withContext(Dispatchers.IO) {
                    val startMs = System.currentTimeMillis()
                    val outDir = File(context.cacheDir, "outputs").apply { mkdirs() }
                    pruneOldCacheFiles(outDir, maxKeep = MAX_CACHED_FILES)

                    val inputFile = current.selectedFile?.file ?: autoProvideSampleForTool(context, tool)
                    val qrSlug = opts.qrPayloadText.trim().ifBlank { "meld.app" }
                        .replace(Regex("[^A-Za-z0-9_-]"), "_")
                        .take(24)
                        .ifBlank { "qr" }
                    val baseName = when {
                        tool == MeldToolId.SCAN_QR -> "qr_$qrSlug"
                        tool == MeldToolId.PDF_MERGE && current.stagedBatchFiles.isNotEmpty() ->
                            "${current.stagedBatchFiles.first().file.nameWithoutExtension.ifBlank { "merged" }}_${current.stagedBatchFiles.size}files"
                        tool == MeldToolId.COLLAGE && current.stagedBatchFiles.size > 1 ->
                            "collage_${current.stagedBatchFiles.size}photos"
                        tool == MeldToolId.IMG_TO_PDF && current.stagedBatchFiles.size > 1 ->
                            "images_${current.stagedBatchFiles.size}pages"
                        tool == MeldToolId.PACK_ZIP && current.stagedBatchFiles.size > 1 ->
                            "meld_bundle_${current.stagedBatchFiles.size}files"
                        else -> inputFile.nameWithoutExtension.ifBlank { "output" }
                    }
                    val uniqueTag = System.currentTimeMillis() % 100000L
                    val outFile = File(
                        outDir,
                        "${baseName}_${tool.name.lowercase()}_${uniqueTag}.${tool.outputExtension}"
                    )
                    var actualOutFile = outFile
                    var batchRecordedInputSize: Long? = null

                    val summary = when (tool) {
                        // Image Conversions
                        MeldToolId.IMG_TO_JPG,
                        MeldToolId.IMG_TO_PNG,
                        MeldToolId.IMG_TO_WEBP,
                        MeldToolId.IMG_TO_BMP,
                        MeldToolId.IMG_TO_TIFF -> {
                            val imgFile = ensureImageInput(context, inputFile)
                            ImageEngine.convertFormat(imgFile, outFile, tool.outputExtension)
                        }
                        MeldToolId.IMG_TO_PDF -> {
                            val inputs = current.stagedBatchFiles
                                .map { it.file }
                                .filter { it.isFile && MeldToolId.IMG_TO_PDF.acceptsExtension(it.extension) }
                                .take(MeldToolId.IMG_TO_PDF.maxBatchCount)
                            require(inputs.isNotEmpty()) {
                                context.getString(R.string.batch_empty_img_pdf)
                            }
                            batchRecordedInputSize = inputs.sumOf { it.length() }
                            ImageEngine.convertImagesToPdf(inputs, outFile) { cur, tot ->
                                reportProgress(ProgressUnit.PHOTO, cur, tot)
                            }
                        }

                        // Image Tools
                        MeldToolId.REMOVE_BG -> {
                            val imgFile = ensureImageInput(context, inputFile)
                            ImageEngine.removeBackground(imgFile, outFile, opts.chromaTolerance)
                        }
                        MeldToolId.COMPRESS -> {
                            val imgFile = ensureImageInput(context, inputFile)
                            ImageEngine.compressToTargetKb(imgFile, outFile, opts.targetKb)
                        }
                        MeldToolId.RESIZE_IMAGE -> {
                            val imgFile = ensureImageInput(context, inputFile)
                            ImageEngine.resizeAndFrameImage(
                                imgFile,
                                outFile,
                                opts.resizePercent,
                                opts.addStudioFrame
                            )
                        }
                        MeldToolId.COLLAGE -> {
                            val inputs = current.stagedBatchFiles
                                .map { it.file }
                                .filter { it.isFile && MeldToolId.COLLAGE.acceptsExtension(it.extension) }
                                .take(MeldToolId.COLLAGE.maxBatchCount)
                            require(inputs.isNotEmpty()) {
                                context.getString(R.string.batch_empty_collage)
                            }
                            batchRecordedInputSize = inputs.sumOf { it.length() }
                            ImageEngine.createPhotoCollage(inputs, outFile) { cur, tot ->
                                reportProgress(ProgressUnit.PHOTO, cur, tot)
                            }
                        }
                        MeldToolId.STRIP_EXIF -> {
                            val imgFile = ensureImageInput(context, inputFile)
                            val inExt = imgFile.extension.lowercase()
                            val targetExt = when {
                                inExt == "heic" || inExt == "heif" -> "jpg"
                                !app.meld.android.engine.MeldNativeBridge.isAvailable -> "png"
                                inExt == "jpg" || inExt == "jpeg" -> "jpg"
                                inExt == "webp" -> "webp"
                                else -> "png"
                            }
                            actualOutFile = File(outDir, "${baseName}_${tool.name.lowercase()}_${uniqueTag}.$targetExt")
                            ImageEngine.stripImageExif(imgFile, actualOutFile)
                        }
                        MeldToolId.SCAN_QR -> {
                            val payload = opts.qrPayloadText.trim().ifBlank { "meld.app" }
                            ImageEngine.generateQrStudioCard(payload, outFile)
                        }

                        // PDF Conversions
                        MeldToolId.PDF_TO_PNG,
                        MeldToolId.PDF_TO_JPG -> {
                            val pdfFile = ensurePdfInput(context, inputFile)
                            val pageCount = DocumentEngine.countPdfPages(pdfFile)
                            val exportAll = pageCount > 1 && opts.pdfImageAllPages
                            val format = if (tool == MeldToolId.PDF_TO_JPG) "jpg" else "png"
                            val safeBase = pdfFile.nameWithoutExtension.ifBlank { "pages" }
                            val targetName = when {
                                exportAll -> "${safeBase}_${pageCount}pages_${tool.name.lowercase()}_${uniqueTag}.zip"
                                pageCount > 1 -> "${safeBase}_p${opts.pdfImagePage.coerceIn(1, pageCount)}_${tool.name.lowercase()}_${uniqueTag}.$format"
                                else -> outFile.name
                            }
                            actualOutFile = File(outDir, targetName)
                            DocumentEngine.exportPdfToImages(
                                inputFile = pdfFile,
                                outputFile = actualOutFile,
                                format = format,
                                allPages = exportAll,
                                singlePage1Based = opts.pdfImagePage,
                                onProgress = { cur, tot -> reportProgress(ProgressUnit.PAGE, cur, tot) }
                            ).summary
                        }
                        MeldToolId.PDF_TO_MD -> {
                            val pdfFile = ensurePdfInput(context, inputFile)
                            DocumentEngine.convertPdfToMarkdown(pdfFile, outFile)
                        }
                        MeldToolId.PDF_TO_HTML -> {
                            val pdfFile = ensurePdfInput(context, inputFile)
                            DocumentEngine.convertPdfToHtml(pdfFile, outFile) { cur, tot ->
                                reportProgress(ProgressUnit.PAGE, cur, tot)
                            }
                        }
                        MeldToolId.PDF_TO_DOCX -> {
                            val pdfFile = ensurePdfInput(context, inputFile)
                            DocumentEngine.convertPdfToDocx(pdfFile, outFile)
                        }
                        MeldToolId.PDF_TO_TXT -> {
                            val pdfFile = ensurePdfInput(context, inputFile)
                            DocumentEngine.extractPdfPlainText(pdfFile, outFile)
                        }

                        // PDF Tools
                        MeldToolId.COMPRESS_PDF -> {
                            val pdfFile = ensurePdfInput(context, inputFile)
                            DocumentEngine.compressPdf(pdfFile, outFile, opts.targetKb) { cur, tot ->
                                reportProgress(ProgressUnit.PAGE, cur, tot)
                            }
                        }
                        MeldToolId.HANDOUT -> {
                            val pdfFile = ensurePdfInput(context, inputFile)
                            DocumentEngine.buildHandoutPdf(pdfFile, outFile, opts.handoutPagesPerSheet) { cur, tot ->
                                reportProgress(ProgressUnit.PAGE, cur, tot)
                            }
                        }
                        MeldToolId.LOCK_STAMP -> {
                            val pdfFile = ensurePdfInput(context, inputFile)
                            DocumentEngine.stampWatermark(pdfFile, outFile, opts.stampText) { cur, tot ->
                                reportProgress(ProgressUnit.PAGE, cur, tot)
                            }
                        }
                        MeldToolId.REDACT -> {
                            val pdfFile = ensurePdfInput(context, inputFile)
                            DocumentEngine.redactAndFlattenPdf(pdfFile, outFile, opts.redactionZones) { cur, tot ->
                                reportProgress(ProgressUnit.PAGE, cur, tot)
                            }
                        }
                        MeldToolId.PDF_EXTRACT -> {
                            val pdfFile = ensurePdfInput(context, inputFile)
                            DocumentEngine.extractPageRange(
                                pdfFile,
                                outFile,
                                opts.pageRangeStart,
                                opts.pageRangeEnd
                            ) { cur, tot ->
                                reportProgress(ProgressUnit.PAGE, cur, tot)
                            }
                        }
                        MeldToolId.PDF_MERGE -> {
                            val pdfInputs = current.stagedBatchFiles
                                .map { it.file }
                                .filter { it.isFile && it.extension.equals("pdf", ignoreCase = true) }
                                .take(MeldToolId.PDF_MERGE.maxBatchCount)
                            require(pdfInputs.size >= 2) {
                                context.getString(R.string.vm_err_merge_need_two)
                            }
                            batchRecordedInputSize = pdfInputs.sumOf { it.length() }
                            DocumentEngine.mergePdfs(pdfInputs, outFile) { cur, tot ->
                                reportProgress(ProgressUnit.PDF_FILE, cur, tot)
                            }
                        }
                        MeldToolId.STRIP_PDF_META -> {
                            val pdfFile = ensurePdfInput(context, inputFile)
                            DocumentEngine.stripPdfMetadata(pdfFile, outFile) { cur, tot ->
                                reportProgress(ProgressUnit.PAGE, cur, tot)
                            }
                        }

                        // Audio, Tables & Archive
                        MeldToolId.VISUALIZE -> {
                            val audioFile = ensureAudioInput(context, inputFile)
                            MediaEngine.renderAudioWaveformPng(audioFile, outFile)
                        }
                        MeldToolId.SPEED_2X -> {
                            val audioFile = ensureAudioInput(context, inputFile)
                            MediaEngine.speed2xAudio(audioFile, outFile)
                        }
                        MeldToolId.SHEET_TO_PDF -> {
                            val csvFile = ensureCsvInput(context, inputFile)
                            DocumentEngine.convertSheetToPdf(csvFile, outFile)
                        }
                        MeldToolId.SHEET_TO_MD -> {
                            val csvFile = ensureCsvInput(context, inputFile)
                            MediaEngine.convertCsvToMarkdownTable(csvFile, outFile)
                        }
                        MeldToolId.TABLE_CONVERT -> {
                            val csvFile = ensureCsvInput(context, inputFile)
                            MediaEngine.convertCsvToJson(csvFile, outFile)
                        }
                        MeldToolId.PACK_ZIP -> {
                            val zipInputs = current.stagedBatchFiles
                                .filter { it.file.isFile }
                                .take(MeldToolId.PACK_ZIP.maxBatchCount)
                                .map { MediaEngine.ZipInputEntry(it.file, it.displayName) }
                            require(zipInputs.isNotEmpty()) {
                                context.getString(R.string.batch_empty_zip)
                            }
                            batchRecordedInputSize = zipInputs.sumOf { it.file.length() }
                            MediaEngine.packEntriesToZip(zipInputs, outFile) { cur, tot ->
                                reportProgress(ProgressUnit.ARCHIVE_FILE, cur, tot)
                            }
                        }
                        MeldToolId.UNZIP -> {
                            val zipFile = ensureZipInput(context, inputFile)
                            val entryCount = java.util.zip.ZipFile(zipFile).use { zf ->
                                var count = 0
                                val en = zf.entries()
                                while (en.hasMoreElements()) {
                                    if (!en.nextElement().isDirectory) count++
                                }
                                count
                            }
                            val chosenEntry = opts.selectedZipEntry ?: if (entryCount == 1) {
                                java.util.zip.ZipFile(zipFile).use { zf ->
                                    val en = zf.entries()
                                    var onlyName: String? = null
                                    while (en.hasMoreElements()) {
                                        val entry = en.nextElement()
                                        if (!entry.isDirectory) {
                                            onlyName = entry.name
                                            break
                                        }
                                    }
                                    onlyName
                                }
                            } else {
                                null
                            }

                            if (chosenEntry != null) {
                                val leaf = chosenEntry.substringAfterLast('/').substringAfterLast('\\')
                                val entryExt = leaf.substringAfterLast('.', "").lowercase()
                                val entryBase = leaf.substringBeforeLast('.').ifBlank { baseName }
                                    .replace(Regex("[^A-Za-z0-9._-]"), "_")
                                    .take(40)
                                val extSuffix = if (VALID_EXT_REGEX.matches(entryExt)) ".$entryExt" else ""
                                actualOutFile = File(outDir, "${entryBase}_unzip_${uniqueTag}${extSuffix}")
                                val bytes = MediaEngine.extractSingleZipEntry(zipFile, chosenEntry, actualOutFile)
                                context.getString(
                                    R.string.vm_unzip_single,
                                    leaf,
                                    SelectedFileInfo.formatByteCount(bytes)
                                )
                            } else {
                                val unpackedDir = File(outDir, "${baseName}_${tool.name.lowercase()}_${uniqueTag}_files")
                                val res = MediaEngine.extractZipSafely(zipFile, unpackedDir) { cur, tot ->
                                    reportProgress(ProgressUnit.ARCHIVE_FILE, cur, tot)
                                }
                                val totalFormatted = SelectedFileInfo.formatByteCount(res.totalBytes)
                                val header = context.getString(
                                    R.string.vm_unzip_manifest_header,
                                    zipFile.name,
                                    res.extractedFiles.size,
                                    totalFormatted
                                )
                                val manifestText = buildString {
                                    append(header)
                                    res.entryNames.zip(res.extractedFiles).forEachIndexed { idx, (entryName, extractedFile) ->
                                        append(
                                            "${idx + 1}. $entryName (${SelectedFileInfo.formatByteCount(extractedFile.length())})\n"
                                        )
                                    }
                                }
                                actualOutFile.writeText(manifestText)
                                context.getString(
                                    R.string.vm_unzip_all,
                                    res.extractedFiles.size,
                                    totalFormatted
                                )
                            }
                        }

                        // PPTX & Slides Studio
                        MeldToolId.PPTX_TO_PDF -> {
                            val pptxFile = ensurePptxInput(context, inputFile)
                            val res = PptxEngine.convertPptxToPdf(
                                pptxFile,
                                outFile,
                                fontCacheDir = context.cacheDir,
                                onProgress = { cur, tot -> reportProgress(ProgressUnit.SLIDE, cur, tot) }
                            )
                            if (res.embeddedFontsUsed > 0) {
                                context.getString(
                                    R.string.vm_pptx_pdf_embedded,
                                    res.slideCount,
                                    res.slideWidthPt.roundToInt(),
                                    res.slideHeightPt.roundToInt(),
                                    res.embeddedFontsUsed
                                )
                            } else {
                                context.getString(
                                    R.string.vm_pptx_pdf_mapped,
                                    res.slideCount,
                                    res.slideWidthPt.roundToInt(),
                                    res.slideHeightPt.roundToInt()
                                )
                            }
                        }
                        MeldToolId.PPTX_TO_PNG, MeldToolId.PPTX_TO_JPG -> {
                            val pptxFile = ensurePptxInput(context, inputFile)
                            val slideCount = PptxEngine.countSlides(pptxFile) ?: 1
                            val exportAll = slideCount > 1 && opts.pptxImageAllSlides
                            val fmt = if (tool == MeldToolId.PPTX_TO_JPG) {
                                Bitmap.CompressFormat.JPEG
                            } else {
                                Bitmap.CompressFormat.PNG
                            }
                            val formatExt = if (tool == MeldToolId.PPTX_TO_JPG) "jpg" else "png"
                            val safeBase = pptxFile.nameWithoutExtension.ifBlank { "deck" }
                            val targetName = when {
                                exportAll -> "${safeBase}_${slideCount}slides_${tool.name.lowercase()}_${uniqueTag}.zip"
                                slideCount > 1 -> "${safeBase}_s${opts.pptxImageSlide.coerceIn(1, slideCount)}_${tool.name.lowercase()}_${uniqueTag}.$formatExt"
                                else -> outFile.name
                            }
                            actualOutFile = File(outDir, targetName)
                            val res = PptxEngine.renderPptxSlidesToImages(
                                inputFile = pptxFile,
                                outputFile = actualOutFile,
                                format = fmt,
                                allSlides = exportAll,
                                singleSlide1Based = opts.pptxImageSlide,
                                fontCacheDir = context.cacheDir,
                                onProgress = { cur, tot -> reportProgress(ProgressUnit.SLIDE, cur, tot) }
                            )
                            when {
                                res.isZipArchive -> context.getString(
                                    R.string.vm_pptx_images_zip,
                                    res.slideCount,
                                    formatExt.uppercase()
                                )
                                res.slideCount > 1 -> context.getString(
                                    R.string.vm_pptx_single_slide_rendered,
                                    res.resolvedSingleSlide,
                                    res.slideCount,
                                    formatExt.uppercase()
                                )
                                else -> context.getString(
                                    R.string.vm_pptx_image_rendered,
                                    res.slideCount,
                                    formatExt.uppercase()
                                )
                            }
                        }
                        MeldToolId.PPTX_TO_HTML -> {
                            val pptxFile = ensurePptxInput(context, inputFile)
                            val res = PptxEngine.convertPptxToHtml(
                                pptxFile,
                                outFile,
                                fontCacheDir = context.cacheDir,
                                onProgress = { cur, tot -> reportProgress(ProgressUnit.SLIDE, cur, tot) }
                            )
                            context.getString(
                                R.string.vm_pptx_html_exported,
                                res.slideCount,
                                res.tableCount,
                                res.noteCount
                            )
                        }
                        MeldToolId.PPTX_TO_DOCX -> {
                            val pptxFile = ensurePptxInput(context, inputFile)
                            val res = PptxEngine.convertPptxToDocx(
                                pptxFile,
                                outFile,
                                onProgress = { cur, tot -> reportProgress(ProgressUnit.SLIDE, cur, tot) }
                            )
                            context.getString(
                                R.string.vm_pptx_docx_exported,
                                res.slideCount,
                                res.tableCount,
                                res.noteCount
                            )
                        }
                        MeldToolId.PPTX_TO_MD, MeldToolId.PPTX_TO_TXT -> {
                            val pptxFile = ensurePptxInput(context, inputFile)
                            val res = if (tool == MeldToolId.PPTX_TO_MD) {
                                PptxEngine.convertPptxToMarkdown(pptxFile, outFile)
                            } else {
                                PptxEngine.extractPptxPlainText(pptxFile, outFile)
                            }
                            context.getString(
                                R.string.vm_pptx_text_extracted,
                                res.slideCount,
                                res.tableCount,
                                res.noteCount
                            )
                        }
                        MeldToolId.PPTX_HANDOUT -> {
                            val pptxFile = ensurePptxInput(context, inputFile)
                            val res = PptxEngine.buildPptxHandoutPdf(
                                pptxFile,
                                outFile,
                                slidesPerPage = opts.handoutPagesPerSheet,
                                fontCacheDir = context.cacheDir,
                                onProgress = { cur, tot -> reportProgress(ProgressUnit.PAGE, cur, tot) }
                            )
                            context.getString(
                                R.string.vm_pptx_handout_built,
                                opts.handoutPagesPerSheet,
                                res.slideCount
                            )
                        }
                        MeldToolId.PPTX_SANITIZE -> {
                            val pptxFile = ensurePptxInput(context, inputFile)
                            val res = PptxEngine.sanitizePptx(pptxFile, outFile)
                            context.getString(
                                R.string.vm_pptx_sanitized,
                                res.slideCount,
                                res.preservedEntries,
                                res.strippedNotesCount
                            )
                        }
                    }

                    ensureActive()
                    val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                    val recordedInputSize = when {
                        batchRecordedInputSize != null -> batchRecordedInputSize
                        tool == MeldToolId.SCAN_QR ->
                            opts.qrPayloadText.trim().ifBlank { "meld.app" }.length.toLong()
                        else -> inputFile.length()
                    }
                    ConversionResult(
                        tool = tool,
                        outputFile = actualOutFile,
                        inputSizeBytes = recordedInputSize,
                        outputSizeBytes = actualOutFile.length(),
                        summary = context.getString(R.string.vm_result_summary_with_duration, summary, elapsed),
                        durationMs = elapsed
                    )
                }
            }

            outcome.onSuccess { result ->
                // Respect user navigation away / cancellation cleanly
                if (_uiState.value.route !is MeldScreenRoute.Task) {
                    _uiState.update { it.copy(isProcessing = false, processingProgress = null) }
                    return@launch
                }
                val autoSavedPath = if (current.defaultSaveToDownloads) {
                    withContext(Dispatchers.IO) { persistToDownloads(context, result.outputFile) }
                } else null
                val updatedRecents = (
                    listOf(result) + _uiState.value.recentResults.filterNot {
                        it.outputFile.absolutePath == result.outputFile.absolutePath
                    }
                    ).take(12)
                val cacheBytes = withContext(Dispatchers.IO) {
                    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        .edit()
                        .putString(KEY_RECENT_RESULTS, ConversionResult.serializeList(updatedRecents))
                        .apply()
                    computeCachedStorageBytes(context)
                }
                _uiState.update { state ->
                    state.copy(
                        isProcessing = false,
                        processingProgress = null,
                        route = MeldScreenRoute.Result(result),
                        recentResults = updatedRecents,
                        cachedStorageBytes = cacheBytes,
                        bannerMessage = autoSavedPath?.let { context.getString(R.string.vm_auto_saved_to, it) },
                        isBannerError = false
                    )
                }
            }.onFailure { err ->
                if (err is CancellationException) {
                    _uiState.update { it.copy(isProcessing = false, processingProgress = null) }
                    return@launch
                }
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        processingProgress = null,
                        bannerMessage = err.message ?: context.getString(
                            R.string.vm_err_running_tool,
                            context.getString(tool.titleRes)
                        ),
                        isBannerError = true
                    )
                }
            }
        }
    }

    fun saveToDownloads(context: Context, file: File) {
        viewModelScope.launch {
            val message = withContext(Dispatchers.IO) {
                val unpackedDir = if (file.extension.lowercase() == "txt") {
                    File(file.parentFile, "${file.nameWithoutExtension}_files").takeIf { it.isDirectory }
                } else {
                    null
                }
                if (unpackedDir != null) {
                    val extractedFiles = unpackedDir.walkTopDown().filter { it.isFile }.toList()
                    if (extractedFiles.isNotEmpty()) {
                        val subFolder = file.nameWithoutExtension
                        var savedCount = 0
                        extractedFiles.forEach { child ->
                            val rel = runCatching {
                                child.relativeTo(unpackedDir).parent?.replace(File.separatorChar, '/')
                            }.getOrNull()
                            val relativeSub = if (rel.isNullOrBlank()) subFolder else "$subFolder/$rel"
                            if (persistToDownloads(context, child, subFolder = relativeSub) != null) {
                                savedCount++
                            }
                        }
                        return@withContext if (savedCount > 0) {
                            context.getString(R.string.vm_saved_folder_to, savedCount, "Downloads/MELD/$subFolder")
                        } else {
                            context.getString(R.string.vm_saved_locally_share)
                        }
                    }
                }
                val savedPath = persistToDownloads(context, file)
                if (savedPath != null) {
                    context.getString(R.string.vm_saved_to, savedPath)
                } else {
                    context.getString(R.string.vm_saved_locally_share)
                }
            }
            _uiState.update {
                it.copy(
                    bannerMessage = message,
                    isBannerError = false
                )
            }
        }
    }

    fun extractZipEntryFromInspector(context: Context, zipFile: File, entryName: String) {
        if (!zipFile.isFile) return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true, bannerMessage = null, isBannerError = false) }
            val outcome = runCatching {
                withContext(Dispatchers.IO) {
                    val startMs = System.currentTimeMillis()
                    val outDir = File(context.cacheDir, "outputs").apply { mkdirs() }
                    val leaf = entryName.substringAfterLast('/').substringAfterLast('\\')
                    val entryExt = leaf.substringAfterLast('.', "").lowercase()
                    val entryBase = leaf.substringBeforeLast('.').ifBlank { "extracted" }
                        .replace(Regex("[^A-Za-z0-9._-]"), "_")
                        .take(40)
                    val uniqueTag = System.currentTimeMillis() % 100000L
                    val extSuffix = if (VALID_EXT_REGEX.matches(entryExt)) ".$entryExt" else ""
                    val outFile = File(outDir, "${entryBase}_unzip_${uniqueTag}${extSuffix}")
                    val bytes = MediaEngine.extractSingleZipEntry(zipFile, entryName, outFile)
                    val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                    val summary = context.getString(
                        R.string.vm_unzip_single,
                        leaf,
                        SelectedFileInfo.formatByteCount(bytes)
                    )
                    ConversionResult(
                        tool = MeldToolId.UNZIP,
                        outputFile = outFile,
                        inputSizeBytes = zipFile.length(),
                        outputSizeBytes = outFile.length(),
                        summary = context.getString(R.string.vm_result_summary_with_duration, summary, elapsed),
                        durationMs = elapsed
                    )
                }
            }
            outcome.onSuccess { result ->
                val updatedRecents = (
                    listOf(result) + _uiState.value.recentResults.filterNot {
                        it.outputFile.absolutePath == result.outputFile.absolutePath
                    }
                    ).take(12)
                val cacheBytes = withContext(Dispatchers.IO) {
                    persistRecentResultsLocked(context.applicationContext, updatedRecents)
                    computeCachedStorageBytes(context.applicationContext)
                }
                _uiState.update { state ->
                    state.copy(
                        isProcessing = false,
                        route = MeldScreenRoute.Result(result),
                        recentResults = updatedRecents,
                        cachedStorageBytes = cacheBytes,
                        bannerMessage = null,
                        isBannerError = false
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isProcessing = false,
                        bannerMessage = err.message ?: context.getString(R.string.vm_err_running_tool, context.getString(MeldToolId.UNZIP.titleRes)),
                        isBannerError = true
                    )
                }
            }
        }
    }

    private fun persistToDownloads(context: Context, file: File, subFolder: String? = null): String? {
        val relativeDir = if (subFolder.isNullOrBlank()) {
            "${Environment.DIRECTORY_DOWNLOADS}/MELD"
        } else {
            "${Environment.DIRECTORY_DOWNLOADS}/MELD/$subFolder"
        }
        val displayFolder = if (subFolder.isNullOrBlank()) "Downloads/MELD" else "Downloads/MELD/$subFolder"
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, file.name)
                    put(MediaStore.Downloads.RELATIVE_PATH, relativeDir)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { out ->
                        file.inputStream().use { input -> input.copyTo(out) }
                    }
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    "$displayFolder/${file.name}"
                } else null
            } else {
                @Suppress("DEPRECATION")
                val baseDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "MELD"
                )
                val dir = if (subFolder.isNullOrBlank()) baseDir else File(baseDir, subFolder)
                dir.mkdirs()
                val dest = File(dir, file.name)
                file.copyTo(dest, overwrite = true)
                "$displayFolder/${file.name}"
            }
        }.getOrNull()
    }

    private fun pruneOldCacheFiles(dir: File, maxKeep: Int) {
        val files = dir.listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() } ?: return
        val activeInputPath = _uiState.value.selectedFile?.file?.absolutePath
        val stagedPaths = _uiState.value.stagedBatchFiles.map { it.file.absolutePath }.toSet()
        val recentPaths = _uiState.value.recentResults.map { it.outputFile.absolutePath }.toSet()
        files.drop(maxKeep).forEach { candidate ->
            val path = candidate.absolutePath
            if (path != activeInputPath && path !in stagedPaths && path !in recentPaths) {
                candidate.delete()
            }
        }
    }

    private fun clampOptionsForFile(info: SelectedFileInfo, current: ToolOptions): ToolOptions {
        val pages = (info.pageCount ?: 4).coerceAtLeast(1)
        val slides = (info.slideCount ?: 3).coerceAtLeast(1)
        val start = current.pageRangeStart.coerceIn(1, pages)
        val end = current.pageRangeEnd.coerceIn(start, pages)
        val clampedPdfImagePage = current.pdfImagePage.coerceIn(1, pages)
        val clampedPptxImageSlide = current.pptxImageSlide.coerceIn(1, slides)
        val fileKb = (info.sizeBytes / 1024L).toInt().coerceAtLeast(10)
        val sensibleTargetKb = if (current.targetKb >= fileKb && fileKb >= 16) {
            (fileKb * 0.6f).toInt().coerceIn(10, fileKb - 2)
        } else {
            current.targetKb.coerceIn(10, maxOf(40, fileKb))
        }
        return current.copy(
            pageRangeStart = start,
            pageRangeEnd = end,
            pdfImagePage = clampedPdfImagePage,
            pptxImageSlide = clampedPptxImageSlide,
            targetKb = sensibleTargetKb,
            selectedZipEntry = null
        )
    }

    private fun buildFileInfo(file: File, friendlyDisplayName: String? = null): SelectedFileInfo {
        val nameToUse = friendlyDisplayName ?: file.name
        val ext = file.extension.lowercase()
        val pages = if (ext == "pdf") countPdfPages(file) else null
        val slides = if (ext == "pptx") PptxEngine.countSlides(file) else null
        return SelectedFileInfo(
            file = file,
            displayName = nameToUse,
            extension = ext,
            sizeBytes = file.length(),
            pageCount = pages,
            slideCount = slides
        )
    }

    private fun countPdfPages(file: File): Int? {
        return runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer -> renderer.pageCount }
            }
        }.getOrNull()
    }

    private fun autoProvideSampleForTool(context: Context, tool: MeldToolId): File {
        val sampleDir = File(context.cacheDir, "samples").apply { mkdirs() }
        return when (tool.category) {
            MeldCategory.IMAGE_STUDIO -> SampleFileFactory.createSampleImage(sampleDir)
            MeldCategory.PDF_DOCS -> SampleFileFactory.createSamplePdf(sampleDir)
            MeldCategory.SLIDES -> SampleFileFactory.createSamplePptx(sampleDir)
            MeldCategory.AUDIO_VIDEO -> SampleFileFactory.createSampleAudioWav(sampleDir)
            MeldCategory.DATA_TABLES -> {
                when (tool) {
                    MeldToolId.PACK_ZIP -> SampleFileFactory.createSamplePdf(sampleDir)
                    MeldToolId.UNZIP -> SampleFileFactory.createSampleZip(sampleDir)
                    else -> SampleFileFactory.createSampleCsv(sampleDir)
                }
            }
            MeldCategory.ALL -> SampleFileFactory.createSampleImage(sampleDir)
        }
    }

    fun clearLocalCacheAndHistory(context: Context) {
        activeToolJob?.cancel()
        activeToolJob = null
        val appContext = context.applicationContext
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                listOf(
                    File(appContext.cacheDir, "outputs"),
                    File(appContext.cacheDir, "imports")
                ).forEach { dir ->
                    if (dir.isDirectory) {
                        dir.listFiles()?.forEach { child ->
                            runCatching { child.deleteRecursively() }
                        }
                    }
                }
                appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .remove(KEY_RECENT_RESULTS)
                    .apply()
            }
            _uiState.update { state ->
                state.copy(
                    isProcessing = false,
                    processingProgress = null,
                    recentResults = emptyList(),
                    stagedBatchFiles = emptyList(),
                    cachedStorageBytes = 0L,
                    bannerMessage = appContext.getString(R.string.vm_cache_cleared),
                    isBannerError = false
                )
            }
        }
    }

    private fun computeCachedStorageBytes(context: Context): Long {
        return runCatching {
            listOf(
                File(context.cacheDir, "outputs"),
                File(context.cacheDir, "imports")
            ).sumOf { dir ->
                if (!dir.isDirectory) 0L
                else dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            }
        }.getOrDefault(0L)
    }

    private fun ensureImageInput(context: Context, file: File): File {
        val ext = file.extension.lowercase()
        return if (ext in setOf("png", "jpg", "jpeg", "webp", "bmp", "tiff", "tif", "heic", "heif") && file.isFile) {
            file
        } else {
            SampleFileFactory.createSampleImage(File(context.cacheDir, "samples").apply { mkdirs() })
        }
    }

    private fun ensureZipInput(context: Context, file: File): File {
        return if (file.extension.lowercase() == "zip" && file.isFile) {
            file
        } else {
            SampleFileFactory.createSampleZip(File(context.cacheDir, "samples").apply { mkdirs() })
        }
    }

    private fun ensurePdfInput(context: Context, file: File): File {
        return if (file.extension.lowercase() == "pdf" && file.isFile) {
            file
        } else {
            SampleFileFactory.createSamplePdf(File(context.cacheDir, "samples").apply { mkdirs() })
        }
    }

    private fun ensurePptxInput(context: Context, file: File): File {
        return if (file.extension.lowercase() == "pptx" && file.isFile) {
            file
        } else {
            SampleFileFactory.createSamplePptx(File(context.cacheDir, "samples").apply { mkdirs() })
        }
    }

    private fun ensureCsvInput(context: Context, file: File): File {
        return if (file.extension.lowercase() in setOf("csv", "tsv", "txt") && file.isFile) {
            file
        } else {
            SampleFileFactory.createSampleCsv(File(context.cacheDir, "samples").apply { mkdirs() })
        }
    }

    private fun ensureAudioInput(context: Context, file: File): File {
        return if (file.extension.lowercase() in setOf("wav", "pcm", "mp3", "m4a", "aac", "ogg", "mp4") && file.isFile) {
            file
        } else {
            SampleFileFactory.createSampleAudioWav(File(context.cacheDir, "samples").apply { mkdirs() })
        }
    }
}
