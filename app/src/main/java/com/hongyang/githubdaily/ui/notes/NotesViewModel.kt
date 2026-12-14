package com.hongyang.githubdaily.ui.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hongyang.githubdaily.data.local.dao.DailyDao
import com.hongyang.githubdaily.data.local.dao.NoteProject
import com.hongyang.githubdaily.ui.home.resolveHomeCategory
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NoteItem(
    val id: String,
    val fullName: String,
    val url: String,
    val stars: Long,
    val language: String,
    val description: String,
    val plainSummary: String,
    val aiOneLiner: String,
    val category: String,
    val text: String,
    val tags: List<String>,
    val updatedAt: Long,
)

data class NotesUiState(
    val notes: List<NoteItem> = emptyList(),
    val tags: List<String> = emptyList(),
    val selectedTag: String? = null,
)

@HiltViewModel
class NotesViewModel @Inject constructor(
    private val dao: DailyDao,
) : ViewModel() {

    private val _tag = MutableStateFlow<String?>(null)

    private val allNotes = dao.observeNoteProjects().map { notes ->
        notes.map(NoteProject::toItem)
    }

    val uiState: StateFlow<NotesUiState> = combine(allNotes, _tag) { notes, tag ->
        NotesUiState(
            notes = notes.filter { tag == null || tag in it.tags },
            tags = notes.flatMap { it.tags }.distinct().sorted(),
            selectedTag = tag,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NotesUiState(),
    )

    fun selectTag(tag: String) {
        _tag.value = if (_tag.value == tag) null else tag
    }

    fun deleteNote(fullName: String) {
        viewModelScope.launch { dao.deleteNote(fullName) }
    }
}

private fun NoteProject.toItem(): NoteItem = NoteItem(
    id = id,
    fullName = fullName,
    url = url,
    stars = stars,
    language = language,
    description = description,
    plainSummary = plainSummary.orEmpty(),
    aiOneLiner = aiOneLiner.orEmpty(),
    category = resolveHomeCategory(category, fullName, description)?.label
        ?: category?.trim()?.takeIf { it.isNotEmpty() }
        ?: "其他",
    text = noteText,
    tags = splitNoteTags(tags),
    updatedAt = updatedAt,
)

internal fun splitNoteTags(raw: String): List<String> = raw
    .split(',')
    .map(String::trim)
    .filter(String::isNotEmpty)
    .distinct()
