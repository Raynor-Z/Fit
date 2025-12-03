@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.h.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.h.data.model.ExerciseItem
import com.example.h.data.model.Workout
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import com.example.h.ui.theme.ThemeManager
import com.example.h.ui.theme.ThemeDialog
import androidx.compose.material.icons.filled.FileUpload
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.UUID

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToPlayer: (Workout) -> Unit,
    onNavigateToEdit: (Workout?) -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToTrash: () -> Unit,
    onNavigateToComplete: (Int, String) -> Unit
) {
    var isEditMode by remember { mutableStateOf(false) }
    val workouts by viewModel.workouts.collectAsState()
    var workoutList by remember(workouts) { mutableStateOf(workouts) }
    var draggedItem by remember { mutableStateOf<Workout?>(null) }
    var draggedDistance by remember { mutableStateOf(0f) }
    val listState = rememberLazyListState()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    // 删除确认对话框状态
    var showDeleteDialog by remember { mutableStateOf(false) }
    var workoutToDelete by remember { mutableStateOf<Workout?>(null) }

    var dragStartIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableStateOf(0f) }

    var showCalculator by remember { mutableStateOf(false) }
    var showRmCalculator by remember { mutableStateOf(false) }

    var isNavigating by rememberSaveable { mutableStateOf(false) }

    var showRestoreDialog by remember { mutableStateOf(false) }
    var pendingWorkout by remember { mutableStateOf<Workout?>(null) }

    // 在 HomeScreen 顶层添加状态变量
    var showThemeDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val currentTheme by remember {
        ThemeManager.getThemeColor(context)
    }.collectAsState(initial = ThemeManager.ThemeColor.Default)

    var showImportDialog by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf<String?>(null) }
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { handleFileImport(it, context, viewModel) { error ->
            importError = error
        }}
    }

    // 修改导航函数
    val handleNavigateToPlayer = { workout: Workout ->
        if (!isNavigating) {
            isNavigating = true
            scope.launch {
                if (viewModel.checkWorkoutState(workout)) {
                    // 有未完成的训练记录，显示对话框
                    showRestoreDialog = true
                    pendingWorkout = workout
                } else {
                    // 没有未完成的记录，直接开始训练
                    onNavigateToPlayer(workout)
                }
                isNavigating = false
            }
        }
    }

    val handleNavigateToEdit = { workout: Workout? ->
        if (!isNavigating) {
            isNavigating = true
            onNavigateToEdit(workout)
            isNavigating = false
        }
    }

    // 监听未完成的训练
    val unfinishedWorkout by viewModel.unfinishedWorkout.collectAsState()
    
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(280.dp)  // 设置抽屉栏宽度为原来的2/3
            ) {
                Box(
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Column {
                        // 现有的抽屉头部
                        Text(
                            "菜单",
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Divider()

                        // 主题设置
                        NavigationDrawerItem(
                            icon = { Icon(Icons.Default.Palette, "主题设置") },
                            label = { Text("主题设置") },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                showThemeDialog = true
                            }
                        )

                        // 现有菜单项
                        NavigationDrawerItem(
                            icon = { Icon(Icons.Default.History, "训练历史") },
                            label = { Text("训练历史") },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                onNavigateToHistory()
                            }
                        )

                        NavigationDrawerItem(
                            icon = { Icon(Icons.Default.Delete, "回收站") },
                            label = { Text("回收站") },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                onNavigateToTrash()
                            }
                        )

                        // 强壮指数计算器
                        NavigationDrawerItem(
                            icon = { Icon(Icons.Default.Calculate, "强壮指数计算器") },
                            label = { Text("强壮指数计算器") },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                showCalculator = true
                            }
                        )

                        // RM计算器
                        NavigationDrawerItem(
                            icon = { Icon(Icons.Default.Calculate, "RM计算器") },
                            label = { Text("RM计算器") },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                showRmCalculator = true
                            }
                        )

                        // 添加导入课程按钮
                        NavigationDrawerItem(
                            icon = { Icon(Icons.Default.FileUpload, "导入课程") },
                            label = { Text("导入课程") },
                            selected = false,
                            onClick = {
                                scope.launch { drawerState.close() }
                                showImportDialog = true
                            }
                        )
                    }

                    // 版本号
                    Text(
                        text = "版本 1.0.16",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                    )
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("训练") },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    drawerState.open()
                                }
                            },
                            modifier = Modifier.padding(8.dp)
                        ) {
                            Icon(
                                Icons.Default.Menu,
                                contentDescription = "菜单",
                                modifier = Modifier
                                    .padding(4.dp)
                                    .fillMaxSize(),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { onNavigateToEdit(null) }
                        ) {
                            Icon(Icons.Default.Add, "新建训练")
                        }
                        IconButton(
                            onClick = { isEditMode = !isEditMode }
                        ) {
                            Icon(
                                imageVector = if (isEditMode) Icons.Default.Done else Icons.Default.Edit,
                                contentDescription = if (isEditMode) "完成" else "编辑"
                            )
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = workoutList,
                        key = { it.id }
                    ) { workout ->
                        val currentIndex = workoutList.indexOf(workout)
                        val isDragging = draggedItem?.id == workout.id
                        
                        WorkoutCard(
                            workout = workout,
                            isEditMode = isEditMode,
                            isDragging = isDragging,
                            modifier = Modifier
                                .graphicsLayer {
                                    if (isDragging) {
                                        translationY = draggedDistance
                                        scaleX = 1.05f
                                        scaleY = 1.05f
                                        shadowElevation = 8f
                                        alpha = 0.9f
                                    } else if (dragStartIndex != null) {
                                        // 计算其他项目的移动
                                        val draggedIdx = workoutList.indexOf(draggedItem)
                                        if (draggedIdx != -1 && currentIndex != draggedIdx) {
                                            val itemHeight = 120f
                                            if (draggedIdx < currentIndex && currentIndex <= (dragOffset / itemHeight).toInt()) {
                                                translationY = -itemHeight
                                            } else if (draggedIdx > currentIndex && currentIndex >= (dragOffset / itemHeight).toInt()) {
                                                translationY = itemHeight
                                            }
                                        }
                                    }
                                }
                                .zIndex(if (isDragging) 1f else 0f)
                                .animateItemPlacement(),
                            onPlay = { handleNavigateToPlayer(workout) },
                            onEdit = { handleNavigateToEdit(it) },
                            onDelete = { 
                                showDeleteDialog = true
                                workoutToDelete = workout
                            },
                            onDuplicate = { viewModel.duplicateWorkout(workout) },
                            onDragStart = { 
                                if (isEditMode) {
                                    draggedItem = workout
                                    dragStartIndex = currentIndex
                                }
                            },
                            onDrag = { change: PointerInputChange, dragAmount: Offset ->
                                if (isEditMode && draggedItem != null) {
                                    dragOffset += dragAmount.y
                                    draggedDistance = dragOffset
                                    
                                    val itemHeight = 120f
                                    val newPosition = (dragOffset / itemHeight).toInt()
                                    val targetIndex = (dragStartIndex!! + newPosition)
                                        .coerceIn(0, workoutList.size - 1)
                                    
                                    if (targetIndex != workoutList.indexOf(workout)) {
                                        val newList = workoutList.toMutableList()
                                        val fromIndex = newList.indexOf(workout)
                                        newList.removeAt(fromIndex)
                                        newList.add(targetIndex, workout)
                                        workoutList = newList
                                        viewModel.reorderWorkouts(newList)
                                    }
                                    
                                    // 自动滚动
                                    val visibleHeight = listState.layoutInfo.viewportEndOffset
                                    val scrollThreshold = 150
                                    scope.launch {
                                        when {
                                            dragAmount.y < 0 && dragOffset < scrollThreshold -> 
                                                listState.scrollBy(-10f)
                                            dragAmount.y > 0 && dragOffset > visibleHeight - scrollThreshold -> 
                                                listState.scrollBy(10f)
                                        }
                                    }
                                    
                                    change.consume()
                                }
                            },
                            onDragEnd = {
                                draggedItem = null
                                dragStartIndex = null
                                dragOffset = 0f
                                draggedDistance = 0f
                            },
                            isNavigating = isNavigating
                        )
                    }
                }

                /* // 注释掉测试按钮
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    Button(
                        onClick = { 
                            // 导航到完成页面
                            onNavigateToComplete(0, "测试课程") 
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        Text("测试完成页")
                    }
                }
                */
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { 
                showDeleteDialog = false
                workoutToDelete = null
            },
            title = { Text("删除训练") },
            text = { Text("确定要删除这个训练吗？删除后可在回收站找回（保留14天）") },
            confirmButton = {
                TextButton(
                    onClick = {
                        workoutToDelete?.let { workout ->
                            viewModel.moveToTrash(workout.id)
                        }
                        showDeleteDialog = false
                        workoutToDelete = null
                    }
                ) {
                    Text("删除")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { 
                        showDeleteDialog = false
                        workoutToDelete = null
                    }
                ) {
                    Text("取消")
                }
            }
        )
    }

    // 显示主题选择对话框
    if (showThemeDialog) {
        ThemeDialog(
            currentTheme = currentTheme,
            onDismiss = { showThemeDialog = false },
            onThemeSelected = { /* 主题会自动通过 DataStore 更新 */ }
        )
    }

    // 显示计算器对话框
    if (showCalculator) {
        FfmiCalculatorDialog(onDismiss = { showCalculator = false })
    }

    // 恢复训练对话框
    if (showRestoreDialog && pendingWorkout != null) {
        AlertDialog(
            onDismissRequest = { 
                showRestoreDialog = false 
                pendingWorkout = null
            },
            title = { Text("发现未完成的训练") },
            text = { Text("是否继续上次未完成的训练？") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRestoreDialog = false
                        pendingWorkout?.let { onNavigateToPlayer(it) }
                        pendingWorkout = null
                    }
                ) {
                    Text("继续训练")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showRestoreDialog = false
                        viewModel.clearWorkoutState()  // 清除训练状态
                        pendingWorkout?.let { onNavigateToPlayer(it) }  // 开始新的训练
                        pendingWorkout = null
                    }
                ) {
                    Text("重新开始")
                }
            }
        )
    }

    // 添加导入课程对话框
    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { 
                showImportDialog = false
                importError = null
            },
            title = { Text("导入课程") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        "请选择课程文件（.txt格式）\n\n" +
                        "文件格式说明：\n" +
                        "• 第一行为课程名称\n" +
                        "• 后续每行一个动作，格式为：\n" +
                        "  动作名称,次数,休息时间(秒)\n" +
                        "  或\n" +
                        "  动作名称,HIIT,组数,运动时间(秒),休息时间(秒)\n" +
                        "  或\n" +
                        "  休息,休息时间(秒),延长休息时长(秒)\n\n" +
                        "示例：\n" +
                        "我的训练\n" +
                        "俯卧撑,10,30\n" +
                        "休息,60,30\n" +
                        "高抬腿,HIIT,4,20,10",
                        style = MaterialTheme.typography.bodySmall
                    )
                    
                    importError?.let {
                        Text(
                            text = it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        filePickerLauncher.launch("text/plain")
                    }
                ) {
                    Text("选择文件")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { 
                        showImportDialog = false
                        importError = null
                    }
                ) {
                    Text("取消")
                }
            }
        )
    }

    // RM计算器对话框
    if (showRmCalculator) {
        AlertDialog(
            onDismissRequest = { showRmCalculator = false },
            title = { Text("RM计算器") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    var weight by remember { mutableStateOf("") }
                    var reps by remember { mutableStateOf("") }
                    var calculatedWeights by remember { mutableStateOf<List<Pair<Int, Double>>>(emptyList()) }
                    
                    fun calculateRm() {
                        val inputWeight = weight.toDoubleOrNull() ?: return
                        val inputReps = reps.toIntOrNull() ?: return
                        
                        // 使用埃普利公式计算1RM
                        val oneRm = inputWeight * (1 + inputReps / 30.0)
                        
                        // 基于计算出的1RM值，计算1-20RM对应的重量
                        calculatedWeights = (1..20).map { targetReps ->
                            // 反向应用埃普利公式计算各RM值对应的重量
                            val targetWeight = oneRm / (1 + targetReps / 30.0)
                            Pair(targetReps, targetWeight)
                        }
                    }
                    
                    // 输入重量
                    OutlinedTextField(
                        value = weight,
                        onValueChange = { weight = it.filter { char -> char.isDigit() || char == '.' } },
                        label = { Text("重量 (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    
                    // 输入重复次数
                    OutlinedTextField(
                        value = reps,
                        onValueChange = { reps = it.filter { char -> char.isDigit() } },
                        label = { Text("最大重复次数") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    
                    // 计算按钮
                    Button(
                        onClick = { calculateRm() },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = weight.isNotEmpty() && reps.isNotEmpty() && 
                                weight.toDoubleOrNull() != null && reps.toIntOrNull() != null
                    ) {
                        Text("计算1-20RM")
                    }
                    
                    // 显示计算结果
                    if (calculatedWeights.isNotEmpty()) {
                        Text("\n计算结果:", modifier = Modifier.padding(top = 16.dp))
                        calculatedWeights.forEach { (reps, weight) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${reps}RM:")
                                Text("${String.format("%.1f", weight)} kg")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showRmCalculator = false }) {
                    Text("关闭")
                }
            }
        )
    }

    // 在导航完成后重置状态
    LaunchedEffect(Unit) {
        viewModel.workouts.collectLatest { workouts ->
            // 处理工作流程更新
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkoutCard(
    workout: Workout,
    isEditMode: Boolean,
    isDragging: Boolean,
    modifier: Modifier = Modifier,
    onPlay: () -> Unit,
    onEdit: (Workout?) -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit,
    onDragStart: (Offset) -> Unit,
    onDrag: (PointerInputChange, Offset) -> Unit,
    onDragEnd: () -> Unit,
    isNavigating: Boolean = false
) {
    // 添加点击时间控制
    var lastClickTime by remember { mutableStateOf(0L) }
    
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .then(
                if (isEditMode) {
                    Modifier.pointerInput(Unit) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { offset -> onDragStart(offset) },
                            onDrag = { change, dragAmount -> onDrag(change, dragAmount) },
                            onDragEnd = { onDragEnd() },
                            onDragCancel = { onDragEnd() }
                        )
                    }
                } else Modifier
            )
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
                        text = workout.name,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                    text = "${workout.exercises.size}个动作 · ${formatDuration(workout.totalDuration)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                }

                if (isEditMode) {
                    Row {
                        IconButton(onClick = onDelete) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "删除",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                        IconButton(onClick = onDuplicate) {
                            Icon(
                                Icons.Default.ContentCopy,
                                contentDescription = "复制"
                            )
                        }
                        IconButton(onClick = { onEdit(workout) }) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "编辑"
                            )
                        }
                        IconButton(onClick = { /* TODO: 实现分享功能 */ }) {
                            Icon(
                                Icons.Default.Share,
                                contentDescription = "分享"
                            )
                        }
                        Icon(
                            Icons.Default.DragHandle,
                            contentDescription = "拖拽",
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                } else {
                    IconButton(
                        onClick = { 
                            val currentTime = System.currentTimeMillis()
                            if (currentTime - lastClickTime > 1000) { // 1秒内不允许重复点击
                                lastClickTime = currentTime
                                onPlay()
                            }
                        },
                        enabled = !isNavigating
                    ) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = "开始训练"
                        )
                    }
                }
            }
        }
    }
}

// 格式化时间函数
private fun formatDuration(seconds: Int): String {
    val minutes = seconds / 60
    val remainingSeconds = seconds % 60
    return "${minutes}分${remainingSeconds}秒"
}

private fun createSampleWorkout() = Workout(
    id = 1,
    name = "测试课程",
    exercises = listOf(
        ExerciseItem.Action(
            id = 1,
            name = "俯卧撑",
            reps = 10,
            duration = 3
        ),
        ExerciseItem.Rest(
            id = 2,
            duration = 30
        ),
        ExerciseItem.HIIT(
            id = 3,
            name = "高抬腿",
            rounds = 4,
            workDuration = 20,
            restDuration = 10
        )
    )
)

@Composable
private fun FfmiCalculatorDialog(onDismiss: () -> Unit) {
    var height by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("") }
    var bodyFat by remember { mutableStateOf("") }
    var ffmi by remember { mutableStateOf<Double?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var adjustedWeight by remember { mutableStateOf<Double?>(null) }
    var isAdjusted by remember { mutableStateOf(false) }
    var targetWeight by remember { mutableStateOf<Double?>(null) }

    fun calculateFfmi() {
        error = null
        try {
            val h = height.toDouble()
            val w = weight.toDouble()
            val bf = bodyFat.toDouble()

            // 验证输入
            when {
                h <= 0 -> error = "身高必须大于0"
                w <= 0 -> error = "体重必须大于0"
                bf <= 0 -> error = "体脂率必须大于0"
                else -> {
                    val heightInMeters = h / 100
                    val actualBf = if (bf > 24) 24.0 else bf
                    
                    // 计算目标体重
                    targetWeight = if (heightInMeters <= 1.8) {
                        25 * heightInMeters * heightInMeters / (1 - actualBf/100)
                    } else {
                        (25 - 6.0 * (heightInMeters - 1.8)) * heightInMeters * heightInMeters / (1 - actualBf/100)
                    }
                    
                    if (bf > 24) {
                        // 转换体重计算
                        isAdjusted = true
                        val adjustedW = w * (1 - bf/100) / (1 - 0.24)
                        adjustedWeight = adjustedW
                        ffmi = if (heightInMeters <= 1.8) {
                            (adjustedW * 0.76) / (heightInMeters * heightInMeters)
                        } else {
                            (adjustedW * 0.76) / (heightInMeters * heightInMeters) + 
                            6.0 * (heightInMeters - 1.8)
                        }
                    } else {
                        // 正常计算
                        isAdjusted = false
                        adjustedWeight = null
                        ffmi = if (heightInMeters <= 1.8) {
                            (w * (100 - bf) / 100) / (heightInMeters * heightInMeters)
                        } else {
                            (w * (100 - bf) / 100) / (heightInMeters * heightInMeters) + 
                            6.0 * (heightInMeters - 1.8)
                        }
                    }
                }
            }
        } catch (e: NumberFormatException) {
            error = "请输入有效的数值"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("强壮指数计算器") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 说明文字
                Text(
                    "强壮指数(FFMI)用于评估自然训练者的肌肉水平。\n" +
                    "参考标准：\n" +
                    "• ≤18：标准体重水平\n" +
                    "• 18-21：初级健身水平\n" +
                    "• 21-23：一般健身水平\n" +
                    "• 23-25：健身较好水平\n" +
                    "• >25：超出自然极限\n\n" +
                    "注：体脂率>24%时，将按24%进行换算",
                    style = MaterialTheme.typography.bodySmall
                )

                // 输入框
                OutlinedTextField(
                    value = height,
                    onValueChange = { height = it; ffmi = null },
                    label = { Text("身高 (cm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = weight,
                    onValueChange = { weight = it; ffmi = null },
                    label = { Text("体重 (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = bodyFat,
                    onValueChange = { bodyFat = it; ffmi = null },
                    label = { Text("体脂率 (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                // 错误提示
                error?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                // 计算结果
                ffmi?.let {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isAdjusted && adjustedWeight != null) {
                            Text(
                                "由于体脂率超过24%公式不适用，假设您只减去了一些脂肪，体脂率达到24%后进行计算：\n" +
                                "换算后体重: %.1f kg".format(adjustedWeight),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        
                        Text(
                            "您的强壮指数: %.1f".format(it),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            when {
                                it <= 18 -> "标准体重水平"
                                it <= 21 -> "初级健身水平"
                                it <= 23 -> "一般健身水平"
                                it <= 25 -> "健身较好水平"
                                else -> "超出自然极限"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        // 显示目标体重
                        targetWeight?.let { target ->
                            Text(
                                "保持当前体脂率达到自然极限(指数25)时的体重: %.1f kg".format(target),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { calculateFfmi() }) {
                Text("计算")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭")
            }
        }
    )
}

private fun handleFileImport(uri: Uri, context: android.content.Context, viewModel: HomeViewModel, onError: (String) -> Unit) {
    try {
        context.contentResolver.openInputStream(uri)?.use { inputStream ->
            BufferedReader(InputStreamReader(inputStream)).use { reader ->
                val lines = reader.readLines()
                if (lines.isEmpty()) {
                    throw Exception("文件为空")
                }

                val workoutName = lines[0]
                val exercises = mutableListOf<ExerciseItem>()
                var currentId = 1

                for (i in 1 until lines.size) {
                    val line = lines[i].trim()
                    if (line.isNotEmpty()) {
                        val parts = line.split(",")
                        when {
                            parts.size == 3 && parts[0] == "休息" -> {
                                // 休息动作
                                exercises.add(
                                    ExerciseItem.Rest(
                                        id = currentId++,
                                        duration = parts[1].toIntOrNull() ?: throw Exception("无效的休息时间"),
                                        extraRestDuration = parts[2].toIntOrNull() ?: throw Exception("无效的延长休息时间")
                                    )
                                )
                            }
                            parts.size == 3 -> {
                                // 普通动作
                                exercises.add(
                                    ExerciseItem.Action(
                                        id = currentId++,
                                        name = parts[0],
                                        reps = parts[1].toIntOrNull() ?: throw Exception("无效的重复次数"),
                                        duration = parts[2].toIntOrNull() ?: throw Exception("无效的休息时间")
                                    )
                                )
                            }
                            parts.size == 5 && parts[1] == "HIIT" -> {
                                // HIIT动作
                                exercises.add(
                                    ExerciseItem.HIIT(
                                        id = currentId++,
                                        name = parts[0],
                                        rounds = parts[2].toIntOrNull() ?: throw Exception("无效的组数"),
                                        workDuration = parts[3].toIntOrNull() ?: throw Exception("无效的运动时间"),
                                        restDuration = parts[4].toIntOrNull() ?: throw Exception("无效的休息时间")
                                    )
                                )
                            }
                            else -> {
                                throw Exception("第${i + 1}行格式错误")
                            }
                        }
                    }
                }

                if (exercises.isEmpty()) {
                    throw Exception("没有有效的动作")
                }

                val workout = Workout(
                    id = UUID.randomUUID().hashCode(),
                    name = workoutName,
                    exercises = exercises
                )

                viewModel.addWorkout(workout)
            }
        }
    } catch (e: Exception) {
        onError("导入失败：${e.message}")
    }
} 