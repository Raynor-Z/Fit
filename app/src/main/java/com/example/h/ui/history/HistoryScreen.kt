package com.example.h.ui.history

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.h.data.model.ExerciseItem
import com.example.h.data.repository.WorkoutHistory
import java.text.SimpleDateFormat
import java.util.*

// 格式化时间函数，返回纯数字分钟
private fun formatDuration(seconds: Int): String {
    val minutes = seconds / 60
    // 只返回分钟数字，不显示单位
    return minutes.toString()
}

// 统计项组件
@Composable
private fun StatItem(
    label: String,
    value: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    history: List<WorkoutHistory>,
    onNavigateBack: () -> Unit,
    onDeleteHistory: (WorkoutHistory) -> Unit = {},
    onReplayWorkout: (WorkoutHistory) -> Unit = {}
) {
    val dateFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dayFormat = remember { SimpleDateFormat("yyyy年MM月dd日", Locale.getDefault()) }
    
    // 按天分组
    val groupedHistory = history
        .groupBy { record ->
            Calendar.getInstance().apply {
                timeInMillis = record.completedTime
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }
        .toSortedMap(compareByDescending { it })
    
    // 计算统计信息
    val totalWorkouts = history.size
    val totalDuration = history.sumOf { it.workout.totalDuration }
    val averageDuration = if (totalWorkouts > 0) totalDuration / totalWorkouts else 0
    val totalActions = history.sumOf { it.workout.exercises.count { exercise -> exercise is ExerciseItem.Action } }
    
    // 计算总重量（kg）
    val totalWeight = history.sumOf { workoutHistory ->
        workoutHistory.workout.exercises.sumOf { exercise ->
            if (exercise is ExerciseItem.Action) {
                // 如果动作有重量设置，则计算重量 * 次数
                val weight = exercise.weight ?: 0.0
                weight * exercise.reps
            } else {
                0.0
            }
        }
    }
    
    // 计算消耗卡路里（Kcal）
    val totalCalories = history.sumOf { workoutHistory ->
        workoutHistory.workout.exercises.sumOf { exercise ->
            when (exercise) {
                is ExerciseItem.Action -> {
                    // 力量训练：重量 * 次数 * 组数 * 0.05 Kcal/kg
                    val weight = exercise.weight ?: 0.0
                    (weight * exercise.reps) * 0.05
                }
                is ExerciseItem.HIIT -> {
                    // HIIT训练：(锻炼时长 + 休息时长) * 轮数 * 0.15 Kcal/秒
                    val totalHiitDuration = (exercise.workDuration + exercise.restDuration) * exercise.rounds
                    totalHiitDuration * 0.15
                }
                else -> {
                    0.0 // 休息不消耗卡路里
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("训练历史") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, "返回")
                    }
                }
            )
        }
    ) { padding ->
        if (history.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                Text(
                    text = "暂无训练记录",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 统计信息卡片
                item {
                    Card {
                        Column(
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Text(
                                text = "训练统计",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(bottom = 20.dp)
                            )
                            
                            // 使用网格布局，2行3列，更加宽松美观
                            Column(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // 第一行：总训练次数、总训练时长、平均时长
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    StatItem(
                                        label = "总训练次数",
                                        value = totalWorkouts.toString()
                                    )
                                    StatItem(
                                        label = "总训练时长（分）",
                                        value = formatDuration(totalDuration)
                                    )
                                    StatItem(
                                        label = "平均时长（分）",
                                        value = formatDuration(averageDuration)
                                    )
                                }
                                
                                // 增加行间距
                                Spacer(modifier = Modifier.height(20.dp))
                                
                                // 第二行：总动作数、总重量、消耗卡路里
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    StatItem(
                                        label = "总动作数",
                                        value = totalActions.toString()
                                    )
                                    StatItem(
                                        label = "总重量（kg）",
                                        value = String.format("%.0f", totalWeight)
                                    )
                                    StatItem(
                                        label = "消耗热量（Kcal）",
                                        value = String.format("%.0f", totalCalories)
                                    )
                                }
                            }
                        }
                    }
                }
                
                // 历史记录列表
                groupedHistory.forEach { (date, records) ->
                    item {
                        Text(
                            text = dayFormat.format(Date(date)),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    
                    items(records.sortedByDescending { it.completedTime }) { record ->
                        HistoryCard(
                            record = record,
                            dateFormat = dateFormat,
                            onDelete = { onDeleteHistory(record) },
                            onReplay = { onReplayWorkout(record) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryCard(
    record: WorkoutHistory,
    dateFormat: SimpleDateFormat,
    onDelete: () -> Unit,
    onReplay: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // 动作名称和控制按钮
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = record.workout.name,
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 重播按钮
                    IconButton(onClick = onReplay) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = "重播训练",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    // 删除按钮
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "删除记录",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            
            // 动作和时间信息
            Text(
                text = "${record.workout.exercises.size}个动作 · ${formatDuration(record.workout.totalDuration)}",
                style = MaterialTheme.typography.bodyMedium
            )
            
            // 完成时间
            Text(
                text = "完成时间：${dateFormat.format(Date(record.completedTime))}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
} 