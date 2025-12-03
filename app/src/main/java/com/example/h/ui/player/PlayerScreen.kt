package com.example.h.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.h.data.model.Workout
import com.example.h.data.model.ExerciseItem

@Composable
fun WorkoutPlayerScreen(
    workout: Workout,
    onNavigateBack: () -> Unit
) {
    // 1. 状态管理
    var isCountingUp by remember { mutableStateOf(false) }
    var currentExerciseIndex by remember { mutableStateOf(0) }
    var isPlaying by remember { mutableStateOf(true) }
    var timeRemaining by remember { mutableStateOf(0) }
    
    // 2. HIIT阶段切换逻辑
    val handleHIITPhase = {
        // TODO 运动/休息阶段背景切换
    }
    
    // 3. 进度保存/恢复逻辑
    val saveProgress = {
        // TODO 使用Room保存训练进度
    }
    
    // UI部分
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // TODO: 实现播放页面UI
        // 1. 顶部区域：当前动作名称和总进度条
        // 2. 中部区域：视频/图片展示和计时/计数显示
        // 3. 底部区域：控制按钮（上一个、暂停/继续、下一个）
    }
}

// 辅助函数可以放在Composable函数外部
private fun formatTime(seconds: Int): String {
    val minutes = seconds / 60
    val remainingSeconds = seconds % 60
    return "%02d:%02d".format(minutes, remainingSeconds)
} 