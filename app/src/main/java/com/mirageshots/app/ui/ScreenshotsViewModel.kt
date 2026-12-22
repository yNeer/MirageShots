package com.mirageshots.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mirageshots.app.ai.MirageVisionEngine
import com.mirageshots.app.data.AppDatabase
import com.mirageshots.app.data.FolderEntity
import com.mirageshots.app.data.ScreenshotEntity
import com.mirageshots.app.data.ScreenshotRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FolderCardUi(
    val folder: FolderEntity,
    val count: Int,
    val previewUris: List<String>
)

enum class QuickFilter(val label: String) {
    ALL("All"),
    HAS_OCR("Has Text"),
    STARRED("Starred"),
    RECEIPTS("Receipts"),
    CODE("Code"),
    DESIGN("UI & Design")
}

data class MirageShotsUiState(
    val folderCards: List<FolderCardUi> = emptyList(),
    val matchingFolders: List<FolderCardUi> = emptyList(),
    val visibleScreenshots: List<ScreenshotEntity> = emptyList(),
    val totalCount: Int = 0,
    val searchQuery: String = "",
    val quickFilter: QuickFilter = QuickFilter.ALL,
    val activeFolder: FolderEntity? = null,
    val selectedScreenshot: ScreenshotEntity? = null,
    val isSyncing: Boolean = false,
    val syncStatusText: String = "Mirage 22MB Ready · Offline",
    val isNativeMirageActive: Boolean = false
)

class ScreenshotsViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val engine = MirageVisionEngine(application)
    private val repository = ScreenshotRepository(application, db.screenshotDao(), engine)

    private val searchQuery = MutableStateFlow("")
    private val quickFilter = MutableStateFlow(QuickFilter.ALL)
    private val activeFolderId = MutableStateFlow<String?>(null)
    private val selectedScreenshotId = MutableStateFlow<String?>(null)
    private val isSyncing = MutableStateFlow(false)
    private val syncStatusText = MutableStateFlow("Mirage 22MB Ready · Offline")

    val uiState: StateFlow<MirageShotsUiState> = combine(
        repository.observeFolders(),
        repository.observeAllScreenshots(),
        searchQuery,
        quickFilter,
        activeFolderId,
        selectedScreenshotId,
        isSyncing,
        syncStatusText
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val folders = values[0] as List<FolderEntity>
        @Suppress("UNCHECKED_CAST")
        val allShots = values[1] as List<ScreenshotEntity>
        val query = values[2] as String
        val filter = values[3] as QuickFilter
        val folderId = values[4] as String?
        val selectedId = values[5] as String?
        val syncing = values[6] as Boolean
        val status = values[7] as String

        val grouped = allShots.groupBy { it.folderId }
        val folderCards = folders.map { folder ->
            val items = grouped[folder.id].orEmpty()
            FolderCardUi(
                folder = folder,
                count = items.size,
                previewUris = items.take(3).map { it.uriString }
            )
        }

        val trimmed = query.trim().lowercase()
        val matchingFolders = if (trimmed.isEmpty()) {
            folderCards
        } else {
            folderCards.filter {
                it.folder.name.lowercase().contains(trimmed) ||
                    it.folder.subtitle.lowercase().contains(trimmed)
            }
        }

        val baseList = if (folderId != null) {
            allShots.filter { it.folderId == folderId }
        } else {
            allShots
        }

        val filteredByChip = when (filter) {
            QuickFilter.ALL -> baseList
            QuickFilter.HAS_OCR -> baseList.filter { it.ocrText.isNotBlank() }
            QuickFilter.STARRED -> baseList.filter { it.isStarred }
            QuickFilter.RECEIPTS -> baseList.filter { it.folderId == "receipts" }
            QuickFilter.CODE -> baseList.filter { it.folderId == "code" }
            QuickFilter.DESIGN -> baseList.filter { it.folderId == "design" }
        }

        val finalShots = if (trimmed.isEmpty()) {
            filteredByChip
        } else {
            filteredByChip.filter { shot ->
                shot.displayName.lowercase().contains(trimmed) ||
                    shot.aiDescription.lowercase().contains(trimmed) ||
                    shot.ocrText.lowercase().contains(trimmed) ||
                    shot.objectsJson.lowercase().contains(trimmed) ||
                    shot.folderId.lowercase().contains(trimmed)
            }
        }

        MirageShotsUiState(
            folderCards = folderCards,
            matchingFolders = matchingFolders,
            visibleScreenshots = finalShots,
            totalCount = allShots.size,
            searchQuery = query,
            quickFilter = filter,
            activeFolder = folders.firstOrNull { it.id == folderId },
            selectedScreenshot = allShots.firstOrNull { it.id == selectedId },
            isSyncing = syncing,
            syncStatusText = status,
            isNativeMirageActive = engine.isUsingNativeMirage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MirageShotsUiState()
    )

    init {
        viewModelScope.launch {
            repository.seedDemoScreenshotsIfEmpty()
        }
    }

    fun onSearchQueryChange(newQuery: String) {
        searchQuery.value = newQuery
    }

    fun onSelectQuickFilter(filter: QuickFilter) {
        quickFilter.value = filter
    }

    fun openFolder(folderId: String?) {
        activeFolderId.value = folderId
    }

    fun openScreenshot(screenshotId: String?) {
        selectedScreenshotId.value = screenshotId
    }

    fun createFolder(name: String, subtitle: String, accentHex: Long) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createCustomFolder(name.trim(), subtitle.trim(), accentHex)
        }
    }

    fun moveScreenshotToFolder(screenshotId: String, folderId: String) {
        viewModelScope.launch {
            repository.moveToFolder(screenshotId, folderId)
        }
    }

    fun toggleStar(screenshot: ScreenshotEntity) {
        viewModelScope.launch {
            repository.toggleStar(screenshot.id, screenshot.isStarred)
        }
    }

    fun deleteScreenshot(screenshotId: String) {
        viewModelScope.launch {
            if (selectedScreenshotId.value == screenshotId) {
                selectedScreenshotId.value = null
            }
            repository.deleteScreenshot(screenshotId)
        }
    }

    fun syncDeviceScreenshots() {
        if (isSyncing.value) return
        viewModelScope.launch {
            isSyncing.value = true
            syncStatusText.value = "Scanning Screenshots with Mirage 22MB..."
            val added = repository.syncMediaStoreScreenshots { done, total ->
                syncStatusText.value = "Mirage AI analyzing $done / $total..."
            }
            isSyncing.value = false
            syncStatusText.value = if (added > 0) {
                "Indexed $added new screenshots · Mirage 22MB"
            } else {
                "All screenshots up to date · Mirage 22MB"
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        engine.release()
    }
}
