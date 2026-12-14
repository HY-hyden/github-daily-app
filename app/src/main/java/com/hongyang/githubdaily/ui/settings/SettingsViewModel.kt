package com.hongyang.githubdaily.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hongyang.githubdaily.data.backup.BackupManager
import com.hongyang.githubdaily.data.local.dao.DailyDao
import com.hongyang.githubdaily.data.repository.DailyRepository
import com.hongyang.githubdaily.data.repository.SyncResult
import com.hongyang.githubdaily.data.settings.SettingsRepository
import com.hongyang.githubdaily.data.settings.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val latestDate: String? = null,
    val lastSuccessfulSync: Long? = null,
    val favoriteCount: Int = 0,
    val noteCount: Int = 0,
    val isSyncing: Boolean = false,
    val isBackupBusy: Boolean = false,
    val message: String? = null,
)

private data class RuntimeState(
    val isSyncing: Boolean = false,
    val isBackupBusy: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val dao: DailyDao,
    private val repository: DailyRepository,
    private val settingsRepository: SettingsRepository,
    private val backupManager: BackupManager,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val runtime = MutableStateFlow(RuntimeState())

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.settings,
        dao.observeSnapshotDates(),
        dao.observeFavorites(),
        dao.observeNotes(),
        runtime,
    ) { settings, dates, favorites, notes, runtime ->
        SettingsUiState(
            themeMode = settings.themeMode,
            latestDate = dates.firstOrNull(),
            lastSuccessfulSync = settings.lastSuccessfulSync,
            favoriteCount = favorites.size,
            noteCount = notes.size,
            isSyncing = runtime.isSyncing,
            isBackupBusy = runtime.isBackupBusy,
            message = runtime.message,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    fun setTheme(themeMode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setTheme(themeMode) }
    }

    fun syncNow() {
        if (runtime.value.isSyncing) return
        viewModelScope.launch {
            runtime.update { it.copy(isSyncing = true, message = null) }
            val result = repository.syncLatest()
            val message = when (result) {
                is SyncResult.Success -> "同步成功：当前快照 ${result.snapshot.date}"
                is SyncResult.Failure -> if (result.retryable) {
                    "同步失败：请检查网络后重试"
                } else {
                    "同步失败：已保留本地缓存"
                }
            }
            runtime.update { it.copy(isSyncing = false, message = message) }
        }
    }

    fun exportBackup(uri: Uri) {
        if (runtime.value.isBackupBusy) return
        viewModelScope.launch {
            runtime.update { it.copy(isBackupBusy = true, message = null) }
            val message = runCatching {
                val bytes = backupManager.export()
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                    ?: error("无法打开备份文件")
                "备份已导出"
            }.getOrElse { "备份导出失败：${it.message.orEmpty()}" }
            runtime.update { it.copy(isBackupBusy = false, message = message) }
        }
    }

    fun importBackup(uri: Uri) {
        if (runtime.value.isBackupBusy) return
        viewModelScope.launch {
            runtime.update { it.copy(isBackupBusy = true, message = null) }
            val message = runCatching {
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("无法读取备份文件")
                backupManager.import(bytes)
                "备份已恢复，收藏和笔记已更新"
            }.getOrElse { "备份恢复失败：${it.message.orEmpty()}" }
            runtime.update { it.copy(isBackupBusy = false, message = message) }
        }
    }

    fun clearMessage() {
        runtime.update { it.copy(message = null) }
    }
}