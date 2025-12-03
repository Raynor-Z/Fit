package com.example.h.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.h.data.model.ExerciseItem
import com.example.h.ui.components.ActionPathIndicator
import com.example.h.ui.player.components.WorkoutMedia
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.h.ui.navigation.WorkoutStateHolder
import androidx.compose.runtime.setValue
import com.example.h.data.model.Workout
import androidx.activity.compose.BackHandler
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.State
import com.example.h.ui.player.PlayerState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutPlayerScreen(
    viewModel: WorkoutPlayerViewModel,
    onNavigateToComplete: () -> Unit,
    workout: Workout,
    onNavigateBack: () -> Unit
) {
    var showCountdownDialog by remember { mutableStateOf(true) }
    var countdown by remember { mutableStateOf(3) }
    var showExitDialog by remember { mutableStateOf(false) }
    
    // 训练记录相关状态
    var showRecordCard by remember { mutableStateOf(false) }
    var currentExerciseForRecord by remember { mutableStateOf<ExerciseItem.Action?>(null) }
    var recordExerciseIndex by remember { mutableIntStateOf(-1) }
    
    val playerState by viewModel.playerState.collectAsState()
    val isCompleted by viewModel.isCompleted.collectAsState()

    // 处理返回手势
    BackHandler { showExitDialog = true }

    // 监听完成状态
    LaunchedEffect(isCompleted) {
        if (isCompleted) {
            viewModel.onWorkoutComplete()
            onNavigateToComplete()
        }
    }

    // 退出确认对话框
    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("确认退出") },
            text = { Text("确定要退出当前训练吗？") },
            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    onNavigateBack()
                }) { Text("退出") }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) { Text("取消") }
            }
        )
    }

    if (showCountdownDialog) {
        // 准备页面
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(32.dp),
                modifier = Modifier.padding(horizontal = 32.dp)
            ) {
                Text(
                    text = "准备开始",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                
                Text(
                    text = countdown.toString(),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 120.sp
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
                
                Text(
                    text = workout.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                // 添加身体状态确认提醒
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "开始训练前请确认：",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    Text(
                        text = "• 身体状态良好\n• 有充足的活动空间\n• 准备好充足的水",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // 修改倒计时逻辑
        LaunchedEffect(Unit) {
            try {
                // 播放开始音效
                viewModel.playStartSound()
                
                // 倒计时，但不播放其他音效
                while (countdown > 0) {
                    delay(1000)
                    countdown--
                }
            } finally {
                showCountdownDialog = false
                viewModel.startWorkout(workout)
            }
        }
    } else {
        // 播放页面内容
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(16.dp)
            ) {
                // 1. 动作名称
                Text(
                    text = when (val exercise = playerState.currentExercise) {
                        is ExerciseItem.Action -> exercise.name
                        is ExerciseItem.Rest -> "休息时间"
                        is ExerciseItem.HIIT -> exercise.name
                        null -> ""
                    },
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                // 2. 进度条
                LinearProgressIndicator(
                    progress = { if (playerState.totalExercises > 0)
                        (playerState.currentExerciseIndex + 1).toFloat() / playerState.totalExercises.toFloat()
                    else 0f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                // 3. 媒体播放区域
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    MediaDisplay(
                        playerState = playerState,
                        viewModel = viewModel,
                        workout = workout,
                        onOpenRecordCard = { exercise, index ->
                            currentExerciseForRecord = exercise
                            recordExerciseIndex = index
                            showRecordCard = true
                        }
                    )
                }

                // 4. 计数和计时区域
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 左侧：次数显示
                    playerState.currentExercise?.let { exercise ->
                        when (exercise) {
                            is ExerciseItem.Action -> {
                                Text(
                                    text = "${exercise.reps - (playerState.currentTime / exercise.duration)}/${exercise.reps}",
                                    style = MaterialTheme.typography.displayMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            is ExerciseItem.HIIT -> {
                                Text(
                                    text = "${playerState.currentRound}/${exercise.rounds}",
                                    style = MaterialTheme.typography.displayMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            else -> { /* 休息时不显示 */ }
                        }
                    }

                    // 右侧：倒计时
                    playerState.currentExercise?.let { exercise ->
                        when (exercise) {
                            is ExerciseItem.Action -> {
                                val remainingTime = exercise.duration - (playerState.currentTime % exercise.duration)
                                Text(
                                    text = "$remainingTime",
                                    style = MaterialTheme.typography.displayMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            is ExerciseItem.HIIT -> {
                                val timeInPhase = if (playerState.isInWorkPhase) 
                                    exercise.workDuration - playerState.currentTime
                                else 
                                    exercise.restDuration - playerState.currentTime
                                Text(
                                    text = "$timeInPhase",
                                    style = MaterialTheme.typography.displayMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            else -> { /* 休息时不显示 */ }
                        }
                    }
                }

                // 5. 控制按钮
                ControlButtons(
                    isPlaying = playerState.isPlaying,
                    onPrevious = { viewModel.previousExercise() },
                    onPlayPause = { viewModel.togglePlayPause() },
                    onNext = { viewModel.nextExercise() },
                    modifier = Modifier.padding(bottom = 16.dp)
                )
            }
        }
    }
    
    // 训练记录弹出卡片 - 只在用户点击记录按钮时显示
    if (showRecordCard && currentExerciseForRecord != null) {
        val exercise = currentExerciseForRecord!!
        
        // 状态变量
        var actualReps by remember { mutableStateOf(exercise.actualReps?.toString() ?: exercise.reps.toString()) }
        var weight by remember { mutableStateOf(exercise.weight?.toString() ?: "") }
        var selectedRir by remember { mutableStateOf<Int?>(exercise.rir) }
        var notes by remember { mutableStateOf(exercise.notes ?: "") }
        
        // 模态底部表单，确保可以随时关闭
        ModalBottomSheet(
            onDismissRequest = { showRecordCard = false },
            sheetState = rememberModalBottomSheetState(
                skipPartiallyExpanded = true
            ),
            modifier = Modifier
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                // 训练记录标题
                Text(
                    text = "训练记录",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                
                // 1. 实际次数确认
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "实际次数:",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(2f)
                    ) {
                        OutlinedTextField(
                            value = actualReps,
                            onValueChange = { actualReps = it.filter { char -> char.isDigit() } },
                            label = { Text("次数") },
                            modifier = Modifier.width(80.dp)
                        )
                        
                        OutlinedTextField(
                            value = weight,
                            onValueChange = { weight = it.filter { char -> char.isDigit() || char == '.' } },
                            label = { Text("重量(kg)") },
                            modifier = Modifier.width(100.dp)
                        )
                        
                        IconButton(
                            onClick = { actualReps = "0" },
                            colors = IconButtonDefaults.iconButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "清除次数")
                        }
                    }
                }
                
                // 2. RIR 记录
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "RIR (剩余次数):",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Start)
                    )
                    
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        listOf(0, 1, 2, 3, 4).forEach { rir ->
                            Button(
                                onClick = { selectedRir = rir },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (selectedRir == rir) 
                                        MaterialTheme.colorScheme.primary 
                                    else 
                                        MaterialTheme.colorScheme.surfaceVariant
                                ),
                                modifier = Modifier.weight(1f),
                                shape = MaterialTheme.shapes.medium,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = if (rir == 4) "4+" else rir.toString(),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                    }
                }
                
                // 3. 备忘输入
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("备忘") },
                    placeholder = { Text("记录你的感受或问题") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )
                
                // 保存记录按钮
                Button(
                    onClick = {
                        // 保存训练记录
                        viewModel.saveExerciseRecord(
                            exerciseIndex = recordExerciseIndex,
                            actualReps = actualReps.toIntOrNull() ?: exercise.reps,
                            rir = selectedRir,
                            notes = notes
                        )
                        // 保存后关闭卡片
                        showRecordCard = false
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("保存记录")
                }
            }
        }
    }
}

@Composable
private fun TimerDisplay(
    playerState: PlayerState,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        playerState.currentExercise?.let { exercise ->
            Text(
                text = when (exercise) {
                    is ExerciseItem.Action -> "${exercise.reps - (playerState.currentTime / exercise.duration)}/${exercise.reps}次"
                    is ExerciseItem.Rest -> "${exercise.duration - playerState.currentTime}"
                    is ExerciseItem.HIIT -> "${if (playerState.isInWorkPhase) "锻炼" else "休息"} ${playerState.currentRound}/${exercise.rounds}"
                    else -> "" // 添加else分支，确保when表达式是穷尽的
                },
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.primary
            )

            if (exercise !is ExerciseItem.Rest) {
                Text(
                    text = when (exercise) {
                        is ExerciseItem.Action -> {
                            val remainingTime = exercise.duration - (playerState.currentTime % exercise.duration)
                            "剩余时间：$remainingTime 秒"
                        }
                        is ExerciseItem.HIIT -> {
                            val currentPhase = if (playerState.isInWorkPhase) "锻炼" else "休息"
                            val time = if (playerState.isInWorkPhase) 
                                exercise.workDuration else exercise.restDuration
                            "$currentPhase 时间：$time 秒"
                        }
                        else -> "" // 添加else分支，虽然理论上不会执行到这里
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RestOverlay(
    exercise: ExerciseItem.Rest,
    currentTime: Int,
    onExtendRest: (Int) -> Unit,
    onSkip: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Text(
                text = "休息时间",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.primary
            )
            
            Text(
                text = "${exercise.duration - currentTime}",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 96.sp
                ),
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Button(
                    onClick = { onExtendRest(exercise.extraRestDuration) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Text("+${exercise.extraRestDuration}秒")
                }

                OutlinedButton(onClick = onSkip) {
                    Text("跳过休息")
                }
            }
        }
    }
}

@Composable
private fun MediaDisplay(
    playerState: PlayerState,
    viewModel: WorkoutPlayerViewModel,
    workout: Workout,
    modifier: Modifier = Modifier,
    onOpenRecordCard: (ExerciseItem.Action, Int) -> Unit
) {
    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface)
    ) {
        when (val exercise = playerState.currentExercise) {
            is ExerciseItem.Rest -> {
                // 获取上一个动作，用于显示默认的次数和重量
                val previousExercise = if (playerState.currentExerciseIndex > 0) {
                    workout.exercises.getOrNull(playerState.currentExerciseIndex - 1)
                } else {
                    null
                }
                
                // 进入休息页时自动弹出训练记录卡片
                LaunchedEffect(playerState.currentExerciseIndex) {
                    if (previousExercise is ExerciseItem.Action) {
                        // 短暂延迟，让用户先看到休息界面，然后再弹出记录卡片
                        delay(500)
                        onOpenRecordCard(
                            previousExercise,
                            playerState.currentExerciseIndex - 1
                        )
                    }
                }
                
                // 休息时的覆盖层
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        // 调整蒙版透明度，确保更好的对比度
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.90f))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        // 休息标题和倒计时
                        Text(
                            text = "休息时间",
                            style = MaterialTheme.typography.displayMedium,
                            // 使用 onSurface 确保在背景上清晰可见
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        
                        Text(
                            text = "${exercise.duration - playerState.currentTime}",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 96.sp
                            ),
                            // 使用主色调增加视觉重点
                            color = MaterialTheme.colorScheme.primary
                        )

                        // 休息控制按钮
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // 记录按钮 - 单独一行
                            if (previousExercise is ExerciseItem.Action) {
                                Button(
                                    onClick = {
                                        onOpenRecordCard(
                                            previousExercise,
                                            playerState.currentExerciseIndex - 1
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondary
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("训练记录")
                                }
                            }
                            
                            // 休息控制按钮 - 延长和跳过按钮在同一行
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // 延长休息按钮
                                Button(
                                    onClick = { viewModel.extendRest(exercise.extraRestDuration) },
                                    colors = ButtonDefaults.buttonColors(
                                        // 使用 primary 作为按钮背景色
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        // 确保文字在按钮上清晰可见
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("+${exercise.extraRestDuration}秒")
                                }

                                // 跳过休息按钮
                                OutlinedButton(
                                    onClick = { viewModel.nextExercise() },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        // 使用 onSurface 确保边框和文字清晰可见
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("跳过休息")
                                }
                            }
                        }
                    }
                }
            }
            is ExerciseItem.Action -> Column(modifier = Modifier.fillMaxSize()) {
                // 显示媒体内容，占据大部分空间
                WorkoutMedia(
                    mediaUrl = exercise.mediaUrl,
                    isPlaying = playerState.isPlaying,
                    modifier = Modifier.weight(1f)
                )
                
                // 在媒体下方显示2D路径图
                // 设置固定高度，确保不会影响倒计时和按钮布局
                ActionPathIndicator(
                    concentricMs = exercise.concentricDuration * 1000,
                    topPauseMs = exercise.topPauseDuration * 1000,
                    eccentricMs = exercise.eccentricDuration * 1000,
                    bottomPauseMs = exercise.bottomPauseDuration * 1000,
                    height = 120.dp, // 设置适当高度
                    isActive = playerState.isPlaying
                )
            }
            is ExerciseItem.HIIT -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            // 根据阶段使用不同的背景色
                            if (playerState.isInWorkPhase)
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                            else
                                MaterialTheme.colorScheme.surfaceVariant
                        )
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // 显示媒体内容
                        Box(modifier = Modifier.weight(1f)) {
                            WorkoutMedia(
                                mediaUrl = exercise.mediaUrl,
                                isPlaying = playerState.isPlaying,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // HIIT 状态显示
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (playerState.isInWorkPhase)
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                    else
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)
                                )
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // 当前阶段
                            Text(
                                text = if (playerState.isInWorkPhase) "锻炼" else "休息",
                                style = MaterialTheme.typography.headlineMedium,
                                color = if (playerState.isInWorkPhase)
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.secondary
                            )

                            // 倒计时
                            Text(
                                text = "${if (playerState.isInWorkPhase) 
                                    exercise.workDuration - playerState.currentTime
                                else 
                                    exercise.restDuration - playerState.currentTime}",
                                style = MaterialTheme.typography.displayLarge,
                                color = if (playerState.isInWorkPhase)
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.secondary
                            )

                            // 轮次信息
                            Text(
                                text = "第 ${playerState.currentRound}/${exercise.rounds} 组",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            else -> {}
        }
    }
}

@Composable
private fun ControlButtons(
    isPlaying: Boolean,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onPrevious,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(Icons.Filled.SkipPrevious, "上一个")
        }

        IconButton(
            onClick = onPlayPause,
            modifier = Modifier
                .size(64.dp)
                .clip(MaterialTheme.shapes.extraLarge)
                .background(MaterialTheme.colorScheme.primary)
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (isPlaying) "暂停" else "播放",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(36.dp)
            )
        }

        IconButton(
            onClick = onNext,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(Icons.Filled.SkipNext, "下一个")
        }
    }
} 