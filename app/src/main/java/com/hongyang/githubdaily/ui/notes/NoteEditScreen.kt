package com.hongyang.githubdaily.ui.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun NoteEditScreen(
    onBack: () -> Unit,
    viewModel: NoteEditViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    NoteEditContent(
        state = state,
        onBack = onBack,
        onTextChange = viewModel::updateText,
        onTagsChange = viewModel::updateTags,
        onSave = { viewModel.save(onBack) },
        onDelete = { viewModel.delete(onBack) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NoteEditContent(
    state: NoteEditUiState,
    onBack: () -> Unit,
    onTextChange: (String) -> Unit,
    onTagsChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("写笔记") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    TextButton(
                        enabled = !state.isLoading && !state.isSaving && state.error == null,
                        onClick = onSave,
                    ) {
                        Text("保存")
                    }
                },
            )
        },
    ) { innerPadding ->
        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = state.projectName,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    if (state.projectUrl.isNotBlank()) {
                        Text(
                            text = state.projectUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    state.error?.let { message ->
                        Text(
                            text = message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    OutlinedTextField(
                        value = state.text,
                        onValueChange = onTextChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        label = { Text("我的感想") },
                        placeholder = { Text("为什么想用它？有什么风险或想法？") },
                        enabled = state.error == null && !state.isSaving,
                    )
                    OutlinedTextField(
                        value = state.tags,
                        onValueChange = onTagsChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("标签") },
                        placeholder = { Text("多个标签用逗号分隔，例如：待尝试,效率") },
                        singleLine = true,
                        enabled = state.error == null && !state.isSaving,
                    )
                    if (state.hasExistingNote) {
                        Spacer(modifier = Modifier.height(4.dp))
                        TextButton(
                            enabled = !state.isSaving,
                            onClick = onDelete,
                        ) {
                            Text("删除这条笔记")
                        }
                    }
                }
            }
        }
    }
}
