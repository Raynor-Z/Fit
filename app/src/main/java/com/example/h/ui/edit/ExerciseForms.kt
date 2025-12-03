package com.example.h.ui.edit

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.h.data.model.ExerciseItem

@Composable
fun ActionExerciseForm(
    onSave: (ExerciseItem) -> Unit,
    onCancel: () -> Unit,
    initialExercise: ExerciseItem.Action? = null
) {
    var name by remember { mutableStateOf(initialExercise?.name ?: "") }
    var reps by remember { mutableStateOf(initialExercise?.reps?.toString() ?: "1") }
    // 使用四个时间字段代替单个duration
    var concentricDuration by remember { mutableStateOf("1") }
    var topPauseDuration by remember { mutableStateOf("0") }
    var eccentricDuration by remember { mutableStateOf("3") }
    var bottomPauseDuration by remember { mutableStateOf("0") }
    var mediaUrl by remember { mutableStateOf(initialExercise?.mediaUrl ?: "") }

    Column(
        modifier = Modifier
            .padding(16.dp)
            .fillMaxWidth()
    ) {
        Text(
            text = if (initialExercise == null) "添加动作" else "编辑动作",
            style = MaterialTheme.typography.titleLarge
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("动作名称") },
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        OutlinedTextField(
            value = reps,
            onValueChange = { reps = it.filter { char -> char.isDigit() } },
            label = { Text("重复次数") },
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text("动作节奏设置（秒）:", style = MaterialTheme.typography.bodyMedium)
        
        Spacer(modifier = Modifier.height(8.dp))
        
        OutlinedTextField(
            value = concentricDuration,
            onValueChange = { concentricDuration = it.filter { char -> char.isDigit() } },
            label = { Text("向心时长（肌肉收缩）") },
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        OutlinedTextField(
            value = topPauseDuration,
            onValueChange = { topPauseDuration = it.filter { char -> char.isDigit() } },
            label = { Text("顶峰收缩停顿") },
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        OutlinedTextField(
            value = eccentricDuration,
            onValueChange = { eccentricDuration = it.filter { char -> char.isDigit() } },
            label = { Text("离心时长（肌肉伸展）") },
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        OutlinedTextField(
            value = bottomPauseDuration,
            onValueChange = { bottomPauseDuration = it.filter { char -> char.isDigit() } },
            label = { Text("底部停顿") },
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        OutlinedTextField(
            value = mediaUrl,
            onValueChange = { mediaUrl = it },
            label = { Text("媒体URL(可选)") },
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onCancel) {
                Text("取消")
            }
            
            Button(
            onClick = {
                // 计算总时长（毫秒）
                val concentricMs = concentricDuration.toIntOrNull() ?: 1
                val topPauseMs = topPauseDuration.toIntOrNull() ?: 0
                val eccentricMs = eccentricDuration.toIntOrNull() ?: 3
                val bottomPauseMs = bottomPauseDuration.toIntOrNull() ?: 0
                val totalDuration = concentricMs + topPauseMs + eccentricMs + bottomPauseMs
                
                onSave(
                    ExerciseItem.Action(
                        id = initialExercise?.id ?: 0, // TODO: 生成新ID
                        name = name,
                        reps = reps.toIntOrNull() ?: 1,
                        duration = totalDuration, // 保存总时长
                        concentricDuration = concentricMs,
                        topPauseDuration = topPauseMs,
                        eccentricDuration = eccentricMs,
                        bottomPauseDuration = bottomPauseMs,
                        mediaUrl = mediaUrl.ifEmpty { null }
                    )
                )
            },
            enabled = name.isNotEmpty() && reps.isNotEmpty() && 
                     concentricDuration.isNotEmpty() && topPauseDuration.isNotEmpty() && 
                     eccentricDuration.isNotEmpty() && bottomPauseDuration.isNotEmpty()
        ) {
                Text("保存")
            }
        }
    }
}

@Composable
fun RestExerciseForm(
    onSave: (ExerciseItem) -> Unit,
    onCancel: () -> Unit,
    initialExercise: ExerciseItem.Rest? = null
) {
    var duration by remember { mutableStateOf(initialExercise?.duration?.toString() ?: "30") }
    var extraRestDuration by remember { mutableStateOf(initialExercise?.extraRestDuration?.toString() ?: "10") }

    Column(
        modifier = Modifier
            .padding(16.dp)
            .fillMaxWidth()
    ) {
        Text(
            text = if (initialExercise == null) "添加休息" else "编辑休息",
            style = MaterialTheme.typography.titleLarge
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        OutlinedTextField(
            value = duration,
            onValueChange = { duration = it.filter { char -> char.isDigit() } },
            label = { Text("休息时长(秒)") },
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        OutlinedTextField(
            value = extraRestDuration,
            onValueChange = { extraRestDuration = it.filter { char -> char.isDigit() } },
            label = { Text("延长休息时长(秒)") },
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onCancel) {
                Text("取消")
            }
            
            Button(
                onClick = {
                    onSave(
                        ExerciseItem.Rest(
                            id = initialExercise?.id ?: 0,
                            duration = duration.toIntOrNull() ?: 30,
                            extraRestDuration = extraRestDuration.toIntOrNull() ?: 10
                        )
                    )
                },
                enabled = duration.isNotEmpty() && extraRestDuration.isNotEmpty()
            ) {
                Text("保存")
            }
        }
    }
}

@Composable
fun HIITExerciseForm(
    onSave: (ExerciseItem) -> Unit,
    onCancel: () -> Unit,
    initialExercise: ExerciseItem.HIIT? = null
) {
    var name by remember { mutableStateOf(initialExercise?.name ?: "") }
    var rounds by remember { mutableStateOf(initialExercise?.rounds?.toString() ?: "4") }
    var workDuration by remember { mutableStateOf(initialExercise?.workDuration?.toString() ?: "20") }
    var restDuration by remember { mutableStateOf(initialExercise?.restDuration?.toString() ?: "10") }
    var mediaUrl by remember { mutableStateOf(initialExercise?.mediaUrl ?: "") }

    Column(
        modifier = Modifier
            .padding(16.dp)
            .fillMaxWidth()
    ) {
        Text(
            text = if (initialExercise == null) "添加HIIT" else "编辑HIIT",
            style = MaterialTheme.typography.titleLarge
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("动作名称") },
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        OutlinedTextField(
            value = rounds,
            onValueChange = { rounds = it.filter { char -> char.isDigit() } },
            label = { Text("轮数") },
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        OutlinedTextField(
            value = workDuration,
            onValueChange = { workDuration = it.filter { char -> char.isDigit() } },
            label = { Text("运动时长(秒)") },
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        OutlinedTextField(
            value = restDuration,
            onValueChange = { restDuration = it.filter { char -> char.isDigit() } },
            label = { Text("休息时长(秒)") },
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        OutlinedTextField(
            value = mediaUrl,
            onValueChange = { mediaUrl = it },
            label = { Text("媒体URL(可选)") },
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onCancel) {
                Text("取消")
            }
            
            Button(
                onClick = {
                    onSave(
                        ExerciseItem.HIIT(
                            id = initialExercise?.id ?: 0, // TODO: 生成新ID
                            name = name,
                            rounds = rounds.toIntOrNull() ?: 4,
                            workDuration = workDuration.toIntOrNull() ?: 20,
                            restDuration = restDuration.toIntOrNull() ?: 10,
                            mediaUrl = mediaUrl.ifEmpty { null }
                        )
                    )
                },
                enabled = name.isNotEmpty() && rounds.isNotEmpty() && 
                         workDuration.isNotEmpty() && restDuration.isNotEmpty()
            ) {
                Text("保存")
            }
        }
    }
} 