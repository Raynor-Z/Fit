@file:OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)

package com.example.h.ui.edit

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.h.data.model.ExerciseItem
import com.example.h.data.model.Workout
import com.example.h.data.model.WorkoutTemplate
import com.example.h.data.model.PresetTemplates
import com.example.h.data.repository.WorkoutRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerInputChange
import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.os.Build
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.shouldShowRationale
import com.google.accompanist.permissions.rememberPermissionState
import androidx.activity.compose.rememberLauncherForActivityResult
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import java.io.File
import androidx.activity.compose.BackHandler
import kotlin.math.abs
import android.media.MediaMetadataRetriever
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.core.graphics.drawable.toBitmap
import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Divider
import androidx.compose.material3.Text

private fun getVideoThumbnail(videoPath: String): Bitmap? {
    return try {
        val retriever = MediaMetadataRetriever()
        retriever.setDataSource(videoPath)
        val bitmap = retriever.getFrameAtTime(0)
        retriever.release()
        bitmap
    } catch (e: Exception) {
        e.printStackTrace()
        null
    }
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun WorkoutEditScreen(
    workout: Workout?,
    onSave: (Workout) -> Unit,
    onNavigateBack: () -> Unit,
    repository: WorkoutRepository
) {
    val context = LocalContext.current
    
    var editingWorkout by remember {
        mutableStateOf(
            workout?.copy() ?: Workout(
                id = System.currentTimeMillis().toInt(),
                name = "",
                exercises = emptyList()
            )
        )
    }
    
    var exercises by remember { mutableStateOf(editingWorkout.exercises.toMutableList()) }
    var workoutName by remember { mutableStateOf(editingWorkout.name) }
    var editingExercise by remember { mutableStateOf<Pair<Int, ExerciseItem>?>(null) }
    // 组配置数据类
    data class GroupConfig(
        val restDuration: Int = 60,
        val exerciseName: String = "",
        val groupCount: Int = 3,
        val extraRestDuration: Int = 10,
        val repetitions: Int = 10,
        val weight: Double? = null,
        val concentricDuration: Int = 1,
        val topPauseDuration: Int = 0,
        val eccentricDuration: Int = 2,
        val bottomPauseDuration: Int = 0,
        val mediaUrl: String? = null
    )
    
    var showTemplateDialog by remember { mutableStateOf(false) }
    var showSaveTemplateDialog by remember { mutableStateOf(false) }
    var showPermissionDialog by remember { mutableStateOf(false) }
    var showDeleteExerciseDialog by remember { mutableStateOf(false) }
    var showExitConfirmDialog by remember { mutableStateOf(false) }
    var hasUnsavedChanges by remember { mutableStateOf(false) }
    var exerciseToDelete by remember { mutableStateOf<Pair<Int, ExerciseItem>?>(null) }
    var showGroupCard by remember { mutableStateOf(false) }
    var groupConfig by remember { mutableStateOf(GroupConfig()) }
    val scope = rememberCoroutineScope()
    val userTemplates by repository.getTemplates().collectAsState(initial = emptyList())
    
    // 权限状态
    val permissionState = rememberPermissionState(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_VIDEO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    )

    // 修改拖拽相关的状态和计算逻辑
    var draggedItem by remember { mutableStateOf<ExerciseItem?>(null) }
    var draggedItemIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableStateOf(0f) }  // 添加偏移量状态
    val listState = rememberLazyListState()

    // 添加退出确认处理函数 - 移到前面
    fun handleBackPress() {
        if (hasUnsavedChanges) {
            showExitConfirmDialog = true
        } else {
            onNavigateBack()
        }
    }

    // 添加 BackHandler 来处理系统返回事件
    BackHandler(enabled = true) {
        handleBackPress()
    }

    // 每次保存时更新 editingWorkout
    fun updateWorkout() {
        editingWorkout = editingWorkout.copy(
            name = workoutName,
            exercises = exercises
        )
        hasUnsavedChanges = true
    }

    // 更新动作函数
    fun updateExercise(index: Int, exercise: ExerciseItem) {
        exercises = exercises.toMutableList().apply {
            if (index in indices) {
                this[index] = exercise
            } else {
                // 如果索引超出范围，说明是新动作，添加到列表末尾
                add(exercise)
            }
        }
        updateWorkout()
    }
    
    // 处理添加组的逻辑
    fun handleAddGroup(config: GroupConfig) {
        val newItems = mutableListOf<ExerciseItem>()
        
        // 根据组数添加动作条目和休息条目
        for (i in 1..config.groupCount) {
            // 创建动作条目，名称格式为"动作名称+1/组数"
            val actionItem = ExerciseItem.Action(
                id = System.currentTimeMillis().toInt() + i,
                name = "${config.exerciseName} $i/${config.groupCount}",
                reps = config.repetitions, // 使用配置的重复次数
                duration = 3, // 默认3秒
                concentricDuration = config.concentricDuration,
                topPauseDuration = config.topPauseDuration,
                eccentricDuration = config.eccentricDuration,
                bottomPauseDuration = config.bottomPauseDuration,
                weight = config.weight, // 使用配置的重量
                mediaUrl = config.mediaUrl
            )
            newItems.add(actionItem)
            
            // 在动作条目之间添加休息条目（最后一个动作后不需要休息）
            if (i < config.groupCount) {
                val restItem = ExerciseItem.Rest(
                    id = System.currentTimeMillis().toInt() + i + 1000,
                    duration = config.restDuration,
                    extraRestDuration = config.extraRestDuration
                )
                newItems.add(restItem)
            }
        }
        
        // 更新exercises列表
        exercises = exercises.toMutableList().apply {
            addAll(newItems)
        }
        
        // 更新editingWorkout
        updateWorkout()
        showGroupCard = false
        // 重置组配置，清除媒体URL等信息
        groupConfig = GroupConfig()
    }
    
    // 媒体选择启动器
    val mediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { selectedUri ->
            val contentResolver = context.contentResolver
            val mimeType = contentResolver.getType(selectedUri)
            val extension = when {
                mimeType?.startsWith("video/") == true -> ".mp4"
                mimeType?.startsWith("image/") == true -> ".jpg"
                else -> return@let
            }
            
            val fileName = "${System.currentTimeMillis()}$extension"
            val file = File(context.filesDir, fileName)
            
            contentResolver.openInputStream(selectedUri)?.use { input ->
                file.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            
            editingExercise?.let { (index, exercise) ->
                when (exercise) {
                    is ExerciseItem.Action -> {
                        updateExercise(
                            index,
                            exercise.copy(mediaUrl = file.absolutePath)
                        )
                    }
                    is ExerciseItem.HIIT -> {
                        updateExercise(
                            index,
                            exercise.copy(mediaUrl = file.absolutePath)
                        )
                    }
                    else -> {}
                }
                editingExercise = null
            } ?: run {
                // 如果不是编辑单个动作，检查是否是组配置
                if (showGroupCard) {
                    // 更新组配置的媒体URL
                    groupConfig = groupConfig.copy(mediaUrl = file.absolutePath)
                    // LaunchedEffect会自动更新localMediaUrl
                }
            }
        }
    }

    // 处理媒体选择
    fun handleMediaSelect() {
        when {
            permissionState.status.isGranted -> {
                mediaLauncher.launch("*/*")  // 允许选择图片和视频
            }
            permissionState.status.shouldShowRationale -> {
                showPermissionDialog = true
            }
            else -> {
                permissionState.launchPermissionRequest()
            }
        }
    }

    // 组配置卡片
    if (showGroupCard) {
        var localExerciseName by remember { mutableStateOf(groupConfig.exerciseName) }
            var localRestDuration by remember { mutableStateOf(groupConfig.restDuration.toString()) }
            var localGroupCount by remember { mutableStateOf(groupConfig.groupCount.toString()) }
            var localExtraRestDuration by remember { mutableStateOf(groupConfig.extraRestDuration.toString()) }
            var localRepetitions by remember { mutableStateOf(groupConfig.repetitions.toString()) }
            var localWeight by remember { mutableStateOf(groupConfig.weight?.toString() ?: "") }
            var localConcentricDuration by remember { mutableStateOf(groupConfig.concentricDuration.toString()) }
            var localTopPauseDuration by remember { mutableStateOf(groupConfig.topPauseDuration.toString()) }
            var localEccentricDuration by remember { mutableStateOf(groupConfig.eccentricDuration.toString()) }
            var localBottomPauseDuration by remember { mutableStateOf(groupConfig.bottomPauseDuration.toString()) }
            var localMediaUrl by remember { mutableStateOf(groupConfig.mediaUrl) }
        
        // 监听groupConfig变化，更新localMediaUrl
        LaunchedEffect(groupConfig.mediaUrl) {
            localMediaUrl = groupConfig.mediaUrl
        }
        
        ModalBottomSheet(
            onDismissRequest = { 
                showGroupCard = false 
                // 关闭时重置组配置
                groupConfig = GroupConfig()
            },
            sheetState = rememberModalBottomSheetState(),
            modifier = Modifier
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "创建组",
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    
                    // 预设按钮
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = {
                                // 金字塔组预设：重量逐渐增加，次数逐渐减少
                                localGroupCount = "3"
                                localRepetitions = "12"
                                localRestDuration = "60"
                                localExtraRestDuration = "10"
                            },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text("金字塔组")
                        }
                        
                        TextButton(
                            onClick = {
                                // 倒金字塔组预设：重量逐渐减少，次数逐渐增加
                                localGroupCount = "3"
                                localRepetitions = "8"
                                localRestDuration = "60"
                                localExtraRestDuration = "10"
                            },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text("倒金字塔组")
                        }
                        
                        TextButton(
                            onClick = {
                                // 超级组预设：连续做两个动作，中间不休息
                                localGroupCount = "3"
                                localRepetitions = "10"
                                localRestDuration = "30"
                                localExtraRestDuration = "10"
                            },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Text("超级组")
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                OutlinedTextField(
                    value = localExerciseName,
                    onValueChange = { localExerciseName = it },
                    label = { Text("动作名称") },
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = localGroupCount,
                        onValueChange = { localGroupCount = it.filter { char -> char.isDigit() } },
                        label = { Text("组数") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    
                    OutlinedTextField(
                        value = localRepetitions,
                        onValueChange = { localRepetitions = it.filter { char -> char.isDigit() } },
                        label = { Text("重复次数") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    
                    OutlinedTextField(
                        value = localWeight,
                        onValueChange = { localWeight = it.filter { char -> char.isDigit() || char == '.' } },
                        label = { Text("重量(kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = localRestDuration,
                        onValueChange = { localRestDuration = it.filter { char -> char.isDigit() } },
                        label = { Text("休息时间（秒）") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    
                    OutlinedTextField(
                        value = localExtraRestDuration,
                        onValueChange = { localExtraRestDuration = it.filter { char -> char.isDigit() } },
                        label = { Text("延长休息时间（秒）") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = "动作节奏设置",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = localConcentricDuration,
                        onValueChange = { localConcentricDuration = it.filter { char -> char.isDigit() } },
                        label = { Text("向心") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    
                    OutlinedTextField(
                        value = localTopPauseDuration,
                        onValueChange = { localTopPauseDuration = it.filter { char -> char.isDigit() } },
                        label = { Text("顶峰") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    
                    OutlinedTextField(
                        value = localEccentricDuration,
                        onValueChange = { localEccentricDuration = it.filter { char -> char.isDigit() } },
                        label = { Text("离心") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    
                    OutlinedTextField(
                        value = localBottomPauseDuration,
                        onValueChange = { localBottomPauseDuration = it.filter { char -> char.isDigit() } },
                        label = { Text("底部") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // 媒体预览/选择区域
                Text(
                    text = "媒体设置",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                if (localMediaUrl != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .background(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.medium
                            )
                    ) {
                        localMediaUrl?.let { url ->
                            val file = File(url)
                            val isVideo = url.endsWith(".mp4", ignoreCase = true)
                            
                            if (isVideo) {
                                // 使用 remember 缓存视频缩略图
                                val thumbnail = remember(url) {
                                    getVideoThumbnail(url)
                                }
                                
                                if (thumbnail != null) {
                                    AsyncImage(
                                        model = thumbnail,
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                
                                Icon(
                                    Icons.Default.PlayCircle,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .align(Alignment.Center),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            } else {
                                // 图片预览
                                AsyncImage(
                                    model = file,
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }

                        // 移除媒体按钮
                        IconButton(
                            onClick = {
                                localMediaUrl?.let { url ->
                                    try {
                                        File(url).delete()
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                    }
                                }
                                localMediaUrl = null
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "移除媒体",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = { handleMediaSelect() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("导入媒体")
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Button(
                        onClick = { showGroupCard = false },
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Text("取消")
                    }
                    
                    Spacer(modifier = Modifier.width(16.dp))
                    
                    Button(
                        onClick = {
                            val duration = localRestDuration.toIntOrNull() ?: 60
                            val count = localGroupCount.toIntOrNull() ?: 3
                            val extraDuration = localExtraRestDuration.toIntOrNull() ?: 10
                            handleAddGroup(GroupConfig(
                                exerciseName = localExerciseName,
                                restDuration = duration,
                                groupCount = count,
                                extraRestDuration = extraDuration,
                                repetitions = localRepetitions.toIntOrNull() ?: 10,
                                weight = localWeight.toDoubleOrNull(),
                            concentricDuration = localConcentricDuration.toIntOrNull() ?: 1,
                            topPauseDuration = localTopPauseDuration.toIntOrNull() ?: 0,
                            eccentricDuration = localEccentricDuration.toIntOrNull() ?: 2,
                            bottomPauseDuration = localBottomPauseDuration.toIntOrNull() ?: 0,
                            mediaUrl = localMediaUrl
                            ))
                        },
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text("确定")
                    }
                }
                
                // 底部间距，确保在所有设备上都能看到内容
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

    fun addExercise(exercise: ExerciseItem) {
        val newExercise = when (exercise) {
            is ExerciseItem.Action -> exercise.copy(
                id = System.currentTimeMillis().toInt()
            )
            is ExerciseItem.Rest -> exercise.copy(
                id = System.currentTimeMillis().toInt()
            )
            is ExerciseItem.HIIT -> exercise.copy(
                id = System.currentTimeMillis().toInt()
            )
        }
        exercises = (exercises + newExercise).toMutableList()
        updateWorkout()
    }

    fun removeExercise(index: Int) {
        exercises.removeAt(index)
        exercises = exercises.toMutableList() // 触发重组
        updateWorkout()
    }

    // 修改删除操作的处理
    fun handleDeleteExercise(index: Int, exercise: ExerciseItem) {
        exerciseToDelete = Pair(index, exercise)
        showDeleteExerciseDialog = true
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    CustomTextFieldWithUnderline(
                        value = workoutName,
                        onValueChange = { 
                            workoutName = it
                            updateWorkout()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 16.dp)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { handleBackPress() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = { showSaveTemplateDialog = true }) {
                        Icon(Icons.Default.BookmarkAdd, "保存为模板")
                    }
                    IconButton(
                        onClick = {
                            updateWorkout()
                            scope.launch {
                                repository.saveWorkout(editingWorkout)
                                hasUnsavedChanges = false
                                onSave(editingWorkout)
                            }
                        },
                        enabled = workoutName.isNotBlank()
                    ) {
                        Icon(Icons.Default.Save, "保存")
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
            // 动作列表
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f)
            ) {
                items(
                    items = exercises,
                    key = { it.id }
                ) { exercise ->
                    val index = exercises.indexOf(exercise)
                    val isDragging = draggedItem?.id == exercise.id
                    
                    ExerciseCard(
                        exercise = exercise,
                        onEdit = { editingExercise = index to exercise },
                        onDelete = { handleDeleteExercise(index, exercise) },
                        onCopy = { addExercise(exercise) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .graphicsLayer {
                                if (isDragging) {
                                    scaleX = 1.05f
                                    scaleY = 1.05f
                                    shadowElevation = 8f
                                }
                            }
                            .pointerInput(Unit) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        draggedItem = exercise
                                        draggedItemIndex = index
                                        dragOffset = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        
                                        // 累积拖动偏移量
                                        dragOffset += dragAmount.y
                                        
                                        // 计算目标位置，使用固定的卡片高度和阈值
                                        val cardHeight = 150.dp.toPx()  // 卡片的估计高度
                                        val moveThreshold = cardHeight * 0.5f  // 移动阈值为卡片高度的一半
                                        
                                        // 只有当累积偏移量超过阈值时才计算新位置
                                        if (abs(dragOffset) > moveThreshold) {
                                            val direction = if (dragOffset > 0) 1 else -1
                                            val currentIndex = draggedItemIndex ?: return@detectDragGesturesAfterLongPress
                                            val targetIndex = (currentIndex + direction).coerceIn(0, exercises.size - 1)
                                            
                                            if (targetIndex != currentIndex) {
                                                val newList = exercises.toMutableList()
                                                val item = newList.removeAt(currentIndex)
                                                newList.add(targetIndex, item)
                                                exercises = newList
                                                draggedItemIndex = targetIndex
                                                dragOffset = 0f  // 重置偏移量
                                                updateWorkout()
                                            }
                                        }
                                        
                                        // 处理列表滚动
                                        val scrollThreshold = 100.dp.toPx()
                                        val viewportHeight = this.size.height
                                        val currentY = change.position.y
                                        
                                        when {
                                            currentY < scrollThreshold -> {
                                                scope.launch {
                                                    listState.scrollBy(-5f)  // 减小滚动速度
                                                    delay(16)  // 添加延迟
                                                }
                                            }
                                            currentY > viewportHeight - scrollThreshold -> {
                                                scope.launch {
                                                    listState.scrollBy(5f)  // 减小滚动速度
                                                    delay(16)  // 添加延迟
                                                }
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        draggedItem = null
                                        draggedItemIndex = null
                                        dragOffset = 0f
                                    },
                                    onDragCancel = {
                                        draggedItem = null
                                        draggedItemIndex = null
                                        dragOffset = 0f
                                    }
                                )
                            }
                    )
                }
            }

            // 底部按钮区域
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            // 直接弹出动作编辑对话框
                            val newAction = ExerciseItem.Action(
                                id = System.currentTimeMillis().toInt(),
                                name = "新动作",
                                reps = 1,
                                duration = 3,
                                concentricDuration = 1,  // 向心时长(秒)
                                topPauseDuration = 0,    // 顶峰收缩停顿(秒)
                                eccentricDuration = 2,   // 离心时长(秒)
                                bottomPauseDuration = 0  // 底部停顿(秒)
                            )
                            editingExercise = Pair(exercises.size, newAction)
                        },
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            Icon(
                                Icons.Default.FitnessCenter,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("+动作")
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            addExercise(
                                ExerciseItem.Rest(
                                    id = System.currentTimeMillis().toInt(),
                                    duration = 30
                                )
                            )
                        },
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            Icon(
                                Icons.Default.Timer,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("+休息")
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            addExercise(
                                ExerciseItem.HIIT(
                                    id = System.currentTimeMillis().toInt(),
                                    name = "新HIIT",
                                    rounds = 4,
                                    workDuration = 20,
                                    restDuration = 10
                                )
                            )
                        },
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            Icon(
                                Icons.Default.Speed,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("+HIIT")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // +组按钮
                    Button(
                        onClick = { 
                            // 显示组配置卡片
                            showGroupCard = true
                        },
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            Icon(
                                Icons.Default.Layers,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("+组")
                        }
                    }
                    
                    // 从模板添加按钮 - 调整为宽度适中
                    Button(
                        onClick = { showTemplateDialog = true },
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            Icon(
                                Icons.Default.PlaylistAdd,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("从模板添加")
                        }
                    }
                }
            }
        }
    }

    // 编辑对话框
    editingExercise?.let { (index, exercise) ->
        when (exercise) {
            is ExerciseItem.Action -> {
                var name by remember { mutableStateOf(exercise.name) }
                var reps by remember { mutableStateOf(exercise.reps.toString()) }
                var weight by remember { mutableStateOf(exercise.weight?.toString() ?: "") } // 添加重量状态
                // 添加四个时间字段的状态
                var concentricDuration by remember { mutableStateOf(exercise.concentricDuration.toString()) }
                var topPauseDuration by remember { mutableStateOf(exercise.topPauseDuration.toString()) }
                var eccentricDuration by remember { mutableStateOf(exercise.eccentricDuration.toString()) }
                var bottomPauseDuration by remember { mutableStateOf(exercise.bottomPauseDuration.toString()) }
                var mediaUrl by remember { mutableStateOf(exercise.mediaUrl) }  // 添加媒体URL状态

                AlertDialog(
                    onDismissRequest = { editingExercise = null },
                    title = { Text("编辑动作") },
                    text = {
                        Column {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("动作名称") }
                            )
                            OutlinedTextField(
                                value = reps,
                                onValueChange = { reps = it },
                                label = { Text("重复次数") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            OutlinedTextField(
                                value = weight,
                                onValueChange = { weight = it.filter { char -> char.isDigit() || char == '.' } },
                                label = { Text("重量（kg）") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                            )
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            // 添加动作节奏设置标题
                            Text("动作节奏设置（秒）:", style = MaterialTheme.typography.bodyMedium)
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            // 向心时长输入框
                            OutlinedTextField(
                                value = concentricDuration,
                                onValueChange = { concentricDuration = it.filter { char -> char.isDigit() } },
                                label = { Text("向心时长（肌肉收缩）") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            // 顶峰收缩停顿输入框
                            OutlinedTextField(
                                value = topPauseDuration,
                                onValueChange = { topPauseDuration = it.filter { char -> char.isDigit() } },
                                label = { Text("顶峰收缩停顿") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            // 离心时长输入框
                            OutlinedTextField(
                                value = eccentricDuration,
                                onValueChange = { eccentricDuration = it.filter { char -> char.isDigit() } },
                                label = { Text("离心时长（肌肉伸展）") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            // 底部停顿输入框
                            OutlinedTextField(
                                value = bottomPauseDuration,
                                onValueChange = { bottomPauseDuration = it.filter { char -> char.isDigit() } },
                                label = { Text("底部停顿") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            // 媒体预览/选择区域
                            if (mediaUrl != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp)
                                        .background(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            shape = MaterialTheme.shapes.medium
                                        )
                                ) {
                                    mediaUrl?.let { url ->
                                        val file = File(url)
                                        val isVideo = url.endsWith(".mp4", ignoreCase = true)
                                        
                                        if (isVideo) {
                                            // 使用 remember 缓存视频缩略图
                                            val thumbnail = remember(url) {
                                                getVideoThumbnail(url)
                                            }
                                            
                                            if (thumbnail != null) {
                                                AsyncImage(
                                                    model = thumbnail,
                                                    contentDescription = null,
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop
                                                )
                                            }
                                            
                                            Icon(
                                                Icons.Default.PlayCircle,
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .align(Alignment.Center),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                            )
                                        } else {
                                            // 图片预览保持不变
                                            AsyncImage(
                                                model = file,
                                                contentDescription = null,
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                    }

                                    // 修改移除媒体按钮
                                    IconButton(
                                        onClick = {
                                            mediaUrl?.let { url ->
                                                try {
                                                    File(url).delete()
                                                } catch (e: Exception) {
                                                    e.printStackTrace()
                                                }
                                            }
                                            mediaUrl = null
                                        },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "移除媒体",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { handleMediaSelect() },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("导入媒体")
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                // 计算总时长
                                val concentricMs = concentricDuration.toIntOrNull() ?: exercise.concentricDuration
                                val topPauseMs = topPauseDuration.toIntOrNull() ?: exercise.topPauseDuration
                                val eccentricMs = eccentricDuration.toIntOrNull() ?: exercise.eccentricDuration
                                val bottomPauseMs = bottomPauseDuration.toIntOrNull() ?: exercise.bottomPauseDuration
                                val totalDuration = concentricMs + topPauseMs + eccentricMs + bottomPauseMs
                                
                                updateExercise(
                                    index,
                                    exercise.copy(
                                        name = name,
                                        reps = reps.toIntOrNull() ?: exercise.reps,
                                        duration = totalDuration, // 更新总时长
                                        concentricDuration = concentricMs,
                                        topPauseDuration = topPauseMs,
                                        eccentricDuration = eccentricMs,
                                        bottomPauseDuration = bottomPauseMs,
                                        weight = weight.toDoubleOrNull(), // 添加重量
                                        mediaUrl = mediaUrl  // 使用更新后的媒体URL
                                    )
                                )
                                editingExercise = null
                            }
                        ) {
                            Text("确定")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { editingExercise = null }) {
                            Text("取消")
                        }
                    }
                )
            }
            is ExerciseItem.Rest -> {
                var duration by remember { mutableStateOf(exercise.duration.toString()) }
                var extraRestDuration by remember { mutableStateOf(exercise.extraRestDuration.toString()) }

                AlertDialog(
                    onDismissRequest = { editingExercise = null },
                    title = { Text("编辑休息") },
                    text = {
                        Column {
                            OutlinedTextField(
                                value = duration,
                                onValueChange = { duration = it },
                                label = { Text("休息时长(秒)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            OutlinedTextField(
                                value = extraRestDuration,
                                onValueChange = { extraRestDuration = it },
                                label = { Text("延长休息时长(秒)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                updateExercise(
                                    index,
                                    exercise.copy(
                                        duration = duration.toIntOrNull() ?: exercise.duration,
                                        extraRestDuration = extraRestDuration.toIntOrNull() ?: exercise.extraRestDuration
                                    )
                                )
                                editingExercise = null
                            }
                        ) {
                            Text("确定")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { editingExercise = null }) {
                            Text("取消")
                        }
                    }
                )
            }
            is ExerciseItem.HIIT -> {
                var name by remember { mutableStateOf(exercise.name) }
                var rounds by remember { mutableStateOf(exercise.rounds.toString()) }
                var workDuration by remember { mutableStateOf(exercise.workDuration.toString()) }
                var restDuration by remember { mutableStateOf(exercise.restDuration.toString()) }
                var mediaUrl by remember { mutableStateOf(exercise.mediaUrl) }  // 添加媒体URL状态

                AlertDialog(
                    onDismissRequest = { editingExercise = null },
                    title = { Text("编辑HIIT") },
                    text = {
                        Column {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text("动作名称") }
                            )
                            OutlinedTextField(
                                value = rounds,
                                onValueChange = { rounds = it },
                                label = { Text("轮数") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            OutlinedTextField(
                                value = workDuration,
                                onValueChange = { workDuration = it },
                                label = { Text("锻炼时长(秒)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            OutlinedTextField(
                                value = restDuration,
                                onValueChange = { restDuration = it },
                                label = { Text("休息时长(秒)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            // 媒体预览/选择区域
                            if (mediaUrl != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(200.dp)
                                        .background(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            shape = MaterialTheme.shapes.medium
                                        )
                                ) {
                                    mediaUrl?.let { url ->
                                        val file = File(url)
                                        val isVideo = url.endsWith(".mp4", ignoreCase = true)
                                        
                                        if (isVideo) {
                                            // 使用 remember 缓存视频缩略图
                                            val thumbnail = remember(url) {
                                                getVideoThumbnail(url)
                                            }
                                            
                                            if (thumbnail != null) {
                                                AsyncImage(
                                                    model = thumbnail,
                                                    contentDescription = null,
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop
                                                )
                                            }
                                            
                                            Icon(
                                                Icons.Default.PlayCircle,
                                                contentDescription = null,
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .align(Alignment.Center),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                            )
                                        } else {
                                            // 图片预览保持不变
                                            AsyncImage(
                                                model = file,
                                                contentDescription = null,
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                    }

                                    // 修改移除媒体按钮
                                    IconButton(
                                        onClick = {
                                            mediaUrl?.let { url ->
                                                try {
                                                    File(url).delete()
                                                } catch (e: Exception) {
                                                    e.printStackTrace()
                                                }
                                            }
                                            mediaUrl = null
                                        },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "移除媒体",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { handleMediaSelect() },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("导入媒体")
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                updateExercise(
                                    index,
                                    exercise.copy(
                                        name = name,
                                        rounds = rounds.toIntOrNull() ?: exercise.rounds,
                                        workDuration = workDuration.toIntOrNull() ?: exercise.workDuration,
                                        restDuration = restDuration.toIntOrNull() ?: exercise.restDuration,
                                        mediaUrl = mediaUrl  // 使用更新后的媒体URL
                                    )
                                )
                                editingExercise = null
                            }
                        ) {
                            Text("确定")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { editingExercise = null }) {
                            Text("取消")
                        }
                    }
                )
            }
        }
    }

    // 模板对话框
    if (showTemplateDialog) {
        TemplateDialog(
            onDismiss = { showTemplateDialog = false },
            onSelect = { template ->
                try {
                    // 使用更可靠的 ID 生成方式
                    var idCounter = exercises.size
                    val newExercises = template.exercises.map { exercise ->
                        idCounter++
                        when (exercise) {
                            is ExerciseItem.Action -> exercise.copy(
                                id = System.currentTimeMillis().toInt() + idCounter,
                                name = exercise.name,  // 确保复制所有必要属性
                                reps = exercise.reps,
                                duration = exercise.duration,
                                mediaUrl = exercise.mediaUrl
                            )
                            is ExerciseItem.Rest -> exercise.copy(
                                id = System.currentTimeMillis().toInt() + idCounter,
                                duration = exercise.duration,
                                extraRestDuration = exercise.extraRestDuration
                            )
                            is ExerciseItem.HIIT -> exercise.copy(
                                id = System.currentTimeMillis().toInt() + idCounter,
                                name = exercise.name,
                                rounds = exercise.rounds,
                                workDuration = exercise.workDuration,
                                restDuration = exercise.restDuration,
                                mediaUrl = exercise.mediaUrl
                            )
                        }
                    }

                    // 使用 toMutableList() 创建新的列表实例
                    val updatedExercises = exercises.toMutableList()
                    updatedExercises.addAll(newExercises)
                    exercises = updatedExercises

                    // 更新工作状态
                    updateWorkout()
                    showTemplateDialog = false
                } catch (e: Exception) {
                    // 添加错误处理
                    e.printStackTrace()
                    // 可以添加错误提示对话框
                    scope.launch {
                        // 显示错误提示
                    }
                }
            },
            onDelete = { template ->
                scope.launch {
                    repository.deleteTemplate(template.id)
                }
            },
            templates = PresetTemplates.templates,
            userTemplates = userTemplates
        )
    }

    // 保存模板对话框
    if (showSaveTemplateDialog) {
        SaveTemplateDialog(
            exercises = exercises,
            onDismiss = { showSaveTemplateDialog = false },
            onSave = { template ->
                scope.launch {
                    repository.saveTemplate(template)
                    showSaveTemplateDialog = false
                }
            }
        )
    }

    // 权限说明对话框
    if (showPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionDialog = false },
            title = { Text("需要存储权限") },
            text = { Text("为了导入媒体文件，我们需要访问您的存储空间。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPermissionDialog = false
                        permissionState.launchPermissionRequest()
                    }
                ) {
                    Text("授权")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPermissionDialog = false }) {
                    Text("取消")
                }
            }
        )
    }

    // 在 Column 内部添加删除确认对话框
    if (showDeleteExerciseDialog) {
        AlertDialog(
            onDismissRequest = { 
                showDeleteExerciseDialog = false 
                exerciseToDelete = null
            },
            title = { Text("删除动作") },
            text = { Text("确定要删除这个动作吗？") },
            confirmButton = {
                TextButton(
                    onClick = {
                        exerciseToDelete?.let { (index, _) ->
                            exercises = exercises.toMutableList().apply {
                                removeAt(index)
                            }
                            updateWorkout()
                        }
                        showDeleteExerciseDialog = false
                        exerciseToDelete = null
                    }
                ) {
                    Text("删除")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { 
                        showDeleteExerciseDialog = false
                        exerciseToDelete = null
                    }
                ) {
                    Text("取消")
                }
            }
        )
    }

    // 在 Column 内部添加退出确认对话框
    if (showExitConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showExitConfirmDialog = false },
            title = { Text("未保存的更改") },
            text = { Text("您有未保存的更改，确定要退出吗？") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitConfirmDialog = false
                        onNavigateBack()
                    }
                ) {
                    Text("退出")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirmDialog = false }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
private fun ExerciseCard(
    exercise: ExerciseItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = when (exercise) {
                is ExerciseItem.Action -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
                is ExerciseItem.Rest -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f)  // 使用更显眼的颜色
                is ExerciseItem.HIIT -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.2f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 左侧内容
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 媒体缩略图
                val mediaUrl = when (exercise) {
                    is ExerciseItem.Action -> exercise.mediaUrl
                    is ExerciseItem.HIIT -> exercise.mediaUrl
                    else -> null
                }
                
                if (mediaUrl != null) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.small
                            )
                    ) {
                        mediaUrl.let { url ->
                            val file = File(url)
                            val isVideo = url.endsWith(".mp4", ignoreCase = true)
                            
                            if (isVideo) {
                                // 使用 remember 缓存视频缩略图
                                val thumbnail = remember(url) {
                                    getVideoThumbnail(url)
                                }
                                
                                if (thumbnail != null) {
                                    AsyncImage(
                                        model = thumbnail,
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                                
                                Icon(
                                    Icons.Default.PlayCircle,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .align(Alignment.Center),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            } else {
                                // 图片预览保持不变
                                AsyncImage(
                                    model = file,
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    }
                }

                // 文本内容
                when (exercise) {
                    is ExerciseItem.Action -> {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = exercise.name,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${exercise.reps}次×${exercise.duration}秒",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    is ExerciseItem.Rest -> {
                        Text(
                            text = "休息",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${exercise.duration}秒",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    is ExerciseItem.HIIT -> {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = exercise.name,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${exercise.rounds}轮(${exercise.workDuration}/${exercise.restDuration}秒)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 右侧按钮组
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Default.ContentCopy,
                        "复制",
                        modifier = Modifier.size(20.dp)
                    )
                }
                
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Default.Edit,
                        "编辑",
                        modifier = Modifier.size(20.dp)
                    )
                }
                
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Default.Delete,
                        "删除",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // 添加拖拽手柄图标
            Icon(
                Icons.Default.DragHandle,
                contentDescription = "拖拽排序",
                modifier = Modifier
                    .size(24.dp)
                    .padding(4.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
private fun CustomTextFieldWithUnderline(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
    ) {
        Column {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = MaterialTheme.typography.titleLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                singleLine = true,
                decorationBox = @Composable { innerTextField ->
                    Box {
                        if (value.isEmpty()) {
                            Text(
                                "输入课程名称",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                )
                            )
                        }
                        innerTextField()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )
            
            HorizontalDivider(
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f),
                thickness = 1.dp
            )
        }
    }
} 