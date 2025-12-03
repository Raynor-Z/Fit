package com.example.h.ui.edit

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.h.data.model.WorkoutTemplate
import com.example.h.data.model.ExerciseItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaveTemplateDialog(
    exercises: List<ExerciseItem>,
    onDismiss: () -> Unit,
    onSave: (WorkoutTemplate) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "保存为模板",
                    style = MaterialTheme.typography.titleLarge
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("模板名称") },
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("模板描述") },
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("取消")
                    }
                    
                    Button(
                        onClick = {
                            onSave(
                                WorkoutTemplate(
                                    id = System.currentTimeMillis().toInt(),
                                    name = name,
                                    description = description,
                                    exercises = exercises
                                )
                            )
                            onDismiss()
                        },
                        enabled = name.isNotEmpty()
                    ) {
                        Text("保存")
                    }
                }
            }
        }
    }
} 