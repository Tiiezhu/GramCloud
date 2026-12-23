package com.drdisagree.teledrive.presentation.note

import com.drdisagree.teledrive.core.files.NoteExtensions

data class NoteEditorUiState(
    val title: String = "",
    val body: String = "",
    val extension: String = NoteExtensions.DEFAULT,
    val loading: Boolean = true,
    val saving: Boolean = false,
    val isNew: Boolean = true
)
