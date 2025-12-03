package com.example.h.ui.edit

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.h.data.model.WorkoutTemplate
import com.example.h.data.model.ExerciseItem

@Composable
fun TemplateDialog(
    onDismiss: () -> Unit,
    onSelect: (WorkoutTemplate) -> Unit,
    onDelete: (WorkoutTemplate) -> Unit,
    templates: List<WorkoutTemplate>,
    userTemplates: List<WorkoutTemplate>
) {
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
                    text = "选择模板",
                    style = MaterialTheme.typography.titleLarge
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                LazyColumn {
                    if (userTemplates.isNotEmpty()) {
                        item {
                            Text(
                                text = "我的模板",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                        items(userTemplates) { template ->
                            TemplateItem(
                                template = template,
                                onClick = {
                                    onSelect(template)
                                    onDismiss()
                                },
                                onDelete = { onDelete(template) },
                                isUserTemplate = true
                            )
                            Divider()
                        }
                    }

                    item {
                        Text(
                            text = "预设模板",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    items(templates) { template ->
                        TemplateItem(
                            template = template,
                            onClick = {
                                onSelect(template)
                                onDismiss()
                            },
                            onDelete = null,
                            isUserTemplate = false
                        )
                        Divider()
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("取消")
                }
            }
        }
    }
}

@Composable
private fun TemplateItem(
    template: WorkoutTemplate,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
    isUserTemplate: Boolean
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { expanded = !expanded }
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = template.name,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = template.description,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "${template.exercises.size}个动作",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        if (expanded) Icons.Default.KeyboardArrowUp 
                        else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (expanded) "收起" else "展开"
                    )
                }
            }

            if (expanded) {
                Divider(modifier = Modifier.padding(vertical = 8.dp))
                ExercisePreview(
                    exercises = template.exercises,
                    onClick = onClick,
                    onDelete = onDelete
                )
            }
        }
    }
}

@Composable
private fun ExercisePreview(
    exercises: List<ExerciseItem>,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp)
    ) {
        exercises.forEach { exercise ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (exercise) {
                    is ExerciseItem.Action -> {
                        Text(
                            text = "• ${exercise.name} (${exercise.reps}次 × ${exercise.duration}秒)",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    is ExerciseItem.Rest -> {
                        Text(
                            text = "• 休息 ${exercise.duration}秒",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    is ExerciseItem.HIIT -> {
                        Text(
                            text = "• ${exercise.name} (${exercise.rounds}轮 ${exercise.workDuration}/${exercise.restDuration}秒)",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (onDelete != null) {
                OutlinedButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                ) {
                    Text("删除")
                }
            }
            
            Button(
                onClick = onClick,
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
            ) {
                Text("使用")
            }
        }
    }
} 