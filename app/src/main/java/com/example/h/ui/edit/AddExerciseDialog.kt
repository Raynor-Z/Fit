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
fun AddExerciseDialog(
    onDismiss: () -> Unit,
    onAdd: (ExerciseItem) -> Unit
) {
    var selectedType by remember { mutableStateOf<ExerciseType>(ExerciseType.Action) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                // 类型选择
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ExerciseType.values().forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { 
                                Text(
                                    when(type) {
                                        ExerciseType.Action -> "动作"
                                        ExerciseType.Rest -> "休息"
                                        ExerciseType.HIIT -> "HIIT"
                                    }
                                )
                            }
                        )
                    }
                }

                // 表单
                when (selectedType) {
                    ExerciseType.Action -> ActionExerciseForm(
                        onSave = onAdd,
                        onCancel = onDismiss
                    )
                    ExerciseType.Rest -> RestExerciseForm(
                        onSave = onAdd,
                        onCancel = onDismiss
                    )
                    ExerciseType.HIIT -> HIITExerciseForm(
                        onSave = onAdd,
                        onCancel = onDismiss
                    )
                }
            }
        }
    }
}

enum class ExerciseType {
    Action, Rest, HIIT
} 