@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.h.ui.edit

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.h.data.model.ExerciseItem

@Composable
fun EditExerciseDialog(
    exercise: ExerciseItem,
    onDismiss: () -> Unit,
    onSave: (ExerciseItem) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.padding(16.dp)
        ) {
            when (exercise) {
                is ExerciseItem.Action -> ActionExerciseForm(
                    onSave = onSave,
                    onCancel = onDismiss,
                    initialExercise = exercise
                )
                is ExerciseItem.Rest -> RestExerciseForm(
                    onSave = onSave,
                    onCancel = onDismiss,
                    initialExercise = exercise
                )
                is ExerciseItem.HIIT -> HIITExerciseForm(
                    onSave = onSave,
                    onCancel = onDismiss,
                    initialExercise = exercise
                )
            }
        }
    }
} 