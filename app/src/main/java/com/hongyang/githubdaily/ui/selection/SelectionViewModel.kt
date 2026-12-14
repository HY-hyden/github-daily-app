package com.hongyang.githubdaily.ui.selection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hongyang.githubdaily.domain.model.SelectedProject
import com.hongyang.githubdaily.domain.prompt.buildDownloadPrompt
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class SelectionUiState(
    val projects: List<SelectedProject> = emptyList(),
    val prompt: String = "",
    val githubLinks: String = "",
    val markdown: String = "",
)

@HiltViewModel
class SelectionViewModel @Inject constructor(
    private val store: SelectionStore,
) : ViewModel() {

    val uiState: StateFlow<SelectionUiState> = store.selected
        .map { projects ->
            SelectionUiState(
                projects = projects,
                prompt = buildDownloadPrompt(projects),
                githubLinks = buildSelectedGithubLinks(projects),
                markdown = buildSelectionMarkdown(projects),
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SelectionUiState(),
        )

    fun remove(id: String) {
        store.remove(id)
    }

    fun clear() {
        store.clear()
    }
}
