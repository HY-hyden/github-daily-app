package com.hongyang.githubdaily.ui.selection

import com.hongyang.githubdaily.domain.model.SelectedProject
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@Singleton
class SelectionStore @Inject constructor() {
    private val _selected = MutableStateFlow<List<SelectedProject>>(emptyList())
    val selected: StateFlow<List<SelectedProject>> = _selected.asStateFlow()

    fun toggle(project: SelectedProject) {
        _selected.update { current ->
            if (current.any { it.id == project.id }) {
                current.filterNot { it.id == project.id }
            } else {
                current + project
            }
        }
    }

    fun remove(id: String) {
        _selected.update { current -> current.filterNot { it.id == id } }
    }

    fun clear() {
        _selected.value = emptyList()
    }
}
