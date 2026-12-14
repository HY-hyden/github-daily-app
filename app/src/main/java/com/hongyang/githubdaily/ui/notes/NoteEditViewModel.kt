package com.hongyang.githubdaily.ui.notes

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hongyang.githubdaily.data.local.dao.DailyDao
import com.hongyang.githubdaily.data.local.entity.NoteEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NoteEditUiState(
    val projectName: String = "",
    val projectUrl: String = "",
    val text: String = "",
    val tags: String = "",
    val hasExistingNote: Boolean = false,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class NoteEditViewModel @Inject constructor(
    private val dao: DailyDao,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val fullName: String = savedStateHandle.get<String>("projectId").orEmpty()
    private val _uiState = MutableStateFlow(NoteEditUiState())
    val uiState: StateFlow<NoteEditUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val project = dao.getProjectByFullName(fullName)
            val note = dao.getNote(fullName)
            _uiState.value = NoteEditUiState(
                projectName = project?.fullName ?: fullName,
                projectUrl = project?.url.orEmpty(),
                text = note?.text.orEmpty(),
                tags = note?.tags.orEmpty(),
                hasExistingNote = note != null,
                isLoading = false,
                error = if (project == null) "没有找到这个项目，请返回后重试。" else null,
            )
        }
    }

    fun updateText(text: String) {
        _uiState.update { it.copy(text = text) }
    }

    fun updateTags(tags: String) {
        _uiState.update { it.copy(tags = tags) }
    }

    fun save(onSaved: () -> Unit) {
        if (_uiState.value.isSaving || _uiState.value.projectName.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            val text = _uiState.value.text.trim()
            val tags = normalizeTagsForStorage(_uiState.value.tags)
            if (text.isEmpty() && tags.isEmpty()) {
                dao.deleteNote(fullName)
            } else {
                dao.upsertNote(
                    NoteEntity(
                        fullName = fullName,
                        text = text,
                        tags = tags,
                        updatedAt = System.currentTimeMillis(),
                    ),
                )
            }
            _uiState.update { it.copy(isSaving = false, hasExistingNote = text.isNotEmpty() || tags.isNotEmpty()) }
            onSaved()
        }
    }

    fun delete(onDeleted: () -> Unit) {
        if (_uiState.value.isSaving) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            dao.deleteNote(fullName)
            _uiState.update { it.copy(isSaving = false, hasExistingNote = false) }
            onDeleted()
        }
    }
}

internal fun normalizeTagsForStorage(raw: String): String = raw
    .split(',', '，')
    .map(String::trim)
    .filter(String::isNotEmpty)
    .distinct()
    .joinToString(",")
