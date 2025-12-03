package com.example.h.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.h.data.model.ExerciseItem
import com.example.h.data.model.Workout
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import com.example.h.data.local.WorkoutStateStore
import com.example.h.util.FeedbackManager
import com.example.h.data.repository.WorkoutRepository

data class PlayerState(
    val currentExercise: ExerciseItem? = null,
    val currentExerciseIndex: Int = 0,
    val totalExercises: Int = 0,
    val currentTime: Int = 0,
    val totalTime: Int = 0,
    val isPlaying: Boolean = false,
    val currentRound: Int = 1,
    val totalRounds: Int = 1,
    val isInWorkPhase: Boolean = true // 用于HIIT
)

class WorkoutPlayerViewModel(
    private val workoutStateStore: WorkoutStateStore,
    private val feedbackManager: FeedbackManager,
    private val repository: WorkoutRepository
) : ViewModel() {
    private val _playerState = MutableStateFlow(PlayerState())
    val playerState = _playerState.asStateFlow()

    private var workout: Workout? = null
    private var timerJob: Job? = null

    private val _isCompleted = MutableStateFlow(false)
    val isCompleted: StateFlow<Boolean> = _isCompleted.asStateFlow()

    private var currentWorkout: Workout? = null
    
    // 添加获取总时长的属性
    val totalDuration: Int
        get() = _playerState.value.totalTime
        
    // 添加获取训练名称的属性
    val workoutName: String
        get() = workout?.name ?: ""

    init {
        // 尝试恢复保存的状态
        viewModelScope.launch {
            workoutStateStore.getWorkoutState().collect { savedState ->
                savedState?.let { state ->
                    workout = state.workout
                    _playerState.value = PlayerState(
                        currentExercise = state.workout.exercises.getOrNull(state.currentExerciseIndex),
                        currentExerciseIndex = state.currentExerciseIndex,
                        totalExercises = state.workout.exercises.size,
                        currentTime = state.currentTime,
                        totalTime = state.workout.totalDuration,
                        isPlaying = state.isPlaying,
                        currentRound = state.currentRound,
                        isInWorkPhase = state.isInWorkPhase
                    )
                    if (state.isPlaying) {
                        startTimer()
                    }
                }
            }
        }
    }

    private fun saveCurrentState() {
        viewModelScope.launch {
            workout?.let { currentWorkout ->
                // 只有在训练未完成时才保存状态
                if (!_isCompleted.value) {
                    workoutStateStore.saveWorkoutState(
                        workout = currentWorkout,
                        currentExerciseIndex = _playerState.value.currentExerciseIndex,
                        currentTime = _playerState.value.currentTime,
                        isPlaying = _playerState.value.isPlaying,
                        currentRound = _playerState.value.currentRound,
                        isInWorkPhase = _playerState.value.isInWorkPhase,
                        isCompleted = false
                    )
                }
            }
        }
    }

    private fun startTimer() {
        // 取消现有的计时器
        timerJob?.cancel()
        
        // 启动新的计时器
        timerJob = viewModelScope.launch {
            while (!_isCompleted.value) {
                delay(1000) // 确保精确的1秒延迟
                if (_playerState.value.isPlaying) {
                    updateTimer()
                }
            }
            // 训练完成，取消计时器
            timerJob?.cancel()
            timerJob = null
        }
    }

    fun startWorkout(workout: Workout) {
        // 取消现有的计时器
        timerJob?.cancel()
        
        viewModelScope.launch {
            try {
                this@WorkoutPlayerViewModel.workout = workout
                
                // 检查是否有保存的状态
                val savedState = workoutStateStore.getWorkoutState().first()
                if (savedState != null && savedState.workout.id == workout.id) {
                    if (savedState.isCompleted) {
                        // 如果训练已完成，重新开始
                        _playerState.value = PlayerState(
                            currentExercise = workout.exercises.firstOrNull(),
                            currentExerciseIndex = 0,
                            totalExercises = workout.exercises.size,
                            totalTime = calculateTotalTime(workout.exercises),
                            currentTime = 0,
                            isPlaying = true,
                            isInWorkPhase = true,
                            currentRound = 1
                        )
                        _isCompleted.value = false
                    } else {
                        // 恢复未完成的状态
                        _playerState.value = PlayerState(
                            currentExercise = savedState.workout.exercises.getOrNull(savedState.currentExerciseIndex),
                            currentExerciseIndex = savedState.currentExerciseIndex,
                            totalExercises = savedState.workout.exercises.size,
                            currentTime = savedState.currentTime,
                            totalTime = savedState.workout.totalDuration,
                            isPlaying = savedState.isPlaying,
                            currentRound = savedState.currentRound,
                            isInWorkPhase = savedState.isInWorkPhase
                        )
                        _isCompleted.value = false
                    }
                } else {
                    // 创建新的状态
                    _playerState.value = PlayerState(
                        currentExercise = workout.exercises.firstOrNull(),
                        currentExerciseIndex = 0,
                        totalExercises = workout.exercises.size,
                        totalTime = calculateTotalTime(workout.exercises),
                        currentTime = 0,
                        isPlaying = true,
                        isInWorkPhase = true,
                        currentRound = 1
                    )
                    _isCompleted.value = false
                }
                
                // 启动新的计时器
                startTimer()
                
                // 保存初始状态
                saveCurrentState()
            } catch (e: Exception) {
                // 处理错误
            }
        }
    }

    // 添加计算总时间的辅助函数
    private fun calculateTotalTime(exercises: List<ExerciseItem>): Int {
        return exercises.sumOf { exercise ->
            when (exercise) {
                is ExerciseItem.Action -> exercise.duration * exercise.reps
                is ExerciseItem.Rest -> exercise.duration
                is ExerciseItem.HIIT -> exercise.workDuration * exercise.rounds + 
                                       exercise.restDuration * (exercise.rounds - 1)
            }
        }
    }

    private fun updateTimer() {
        val currentState = _playerState.value
        val currentExercise = currentState.currentExercise ?: return

        when (currentExercise) {
            is ExerciseItem.Rest -> {
                val remainingTime = currentExercise.duration - currentState.currentTime
                if (remainingTime == 4) {
                    feedbackManager.playStartSound()
                }
            }
            is ExerciseItem.HIIT -> {
                if (!currentState.isInWorkPhase) {
                    val remainingTime = currentExercise.restDuration - currentState.currentTime
                    if (remainingTime == 4) {
                        feedbackManager.playStartSound()
                    }
                }
            }
            is ExerciseItem.Action -> {}
        }

        val newState = when (currentExercise) {
            is ExerciseItem.HIIT -> {
                val isWorkPhase = currentState.isInWorkPhase
                val currentTime = currentState.currentTime + 1
                val phaseDuration = if (isWorkPhase) 
                    currentExercise.workDuration 
                else 
                    currentExercise.restDuration
                
                if (currentTime >= phaseDuration) {
                    if (isWorkPhase) {
                        feedbackManager.playTickSound()
                        currentState.copy(
                            currentTime = 0,
                            isInWorkPhase = false
                        )
                    } else {
                        if (currentState.currentRound >= currentExercise.rounds) {
                            moveToNextExercise(currentState)
                        } else {
                            currentState.copy(
                                currentTime = 0,
                                isInWorkPhase = true,
                                currentRound = currentState.currentRound + 1
                            )
                        }
                    }
                } else {
                    currentState.copy(currentTime = currentTime)
                }
            }
            is ExerciseItem.Action -> {
                val newTime = currentState.currentTime + 1
                if (newTime >= currentExercise.duration * currentExercise.reps) {
                    feedbackManager.playTickSound()
                    moveToNextExercise(currentState)
                } else {
                    currentState.copy(currentTime = newTime)
                }
            }
            is ExerciseItem.Rest -> {
                val newTime = currentState.currentTime + 1
                if (newTime >= currentExercise.duration) {
                    feedbackManager.playEndSound()
                    moveToNextExercise(currentState)
                } else {
                    currentState.copy(currentTime = newTime)
                }
            }
        }

        _playerState.value = newState

        // 在状态更新后保存
        saveCurrentState()
    }

    private fun moveToNextExercise(currentState: PlayerState): PlayerState {
        val currentIndex = workout?.exercises?.indexOf(currentState.currentExercise) ?: -1
        val nextExercise = workout?.exercises?.getOrNull(currentIndex + 1)
        
        val newState = if (nextExercise != null) {
            currentState.copy(
                currentExercise = nextExercise,
                currentExerciseIndex = currentIndex + 1,
                currentTime = 0,
                isInWorkPhase = true,
                currentRound = 1
            )
        } else {
            // 训练结束
            _isCompleted.value = true
            // 停止计时器
            timerJob?.cancel()
            timerJob = null
            // 播放结束音效
            feedbackManager.playEndSound()
            currentState
        }
        
        if (nextExercise != null) {
            feedbackManager.playStartSound()
        }
        return newState
    }

    fun togglePlayPause() {
        _playerState.value = _playerState.value.copy(
            isPlaying = !_playerState.value.isPlaying
        )
        saveCurrentState()
    }

    fun nextExercise() {
        workout?.let { currentWorkout ->
        val currentIndex = _playerState.value.currentExerciseIndex
        val nextIndex = currentIndex + 1
        
            if (nextIndex < currentWorkout.exercises.size) {
                _playerState.value = _playerState.value.copy(
                    currentExercise = currentWorkout.exercises[nextIndex],
                    currentExerciseIndex = nextIndex,
                    currentTime = 0,
                    currentRound = 1,
                    isInWorkPhase = true
                )
            } else {
                // 训练完成
                _isCompleted.value = true
            }
        }
    }

    fun previousExercise() {
        workout?.let { currentWorkout ->
        val currentIndex = _playerState.value.currentExerciseIndex
        val prevIndex = currentIndex - 1
        
            if (prevIndex >= 0) {
                _playerState.value = _playerState.value.copy(
                    currentExercise = currentWorkout.exercises[prevIndex],
                    currentExerciseIndex = prevIndex,
                    currentTime = 0,
                    currentRound = 1,
                    isInWorkPhase = true
                )
            }
        }
    }

    fun extendRest(seconds: Int) {
        val currentExercise = _playerState.value.currentExercise
        if (currentExercise is ExerciseItem.Rest) {
            // 更新当前休息动作的持续时间
            val updatedExercise = currentExercise.copy(
                duration = currentExercise.duration + seconds
            )
            
            // 更新 workout 中的休息动作
            workout?.let { currentWorkout ->
                val updatedExercises = currentWorkout.exercises.toMutableList()
                updatedExercises[_playerState.value.currentExerciseIndex] = updatedExercise
                workout = currentWorkout.copy(exercises = updatedExercises)
            }
            
            // 更新 playerState
            _playerState.value = _playerState.value.copy(
                currentExercise = updatedExercise,
                totalTime = (_playerState.value.totalTime + seconds)
            )
        }
        saveCurrentState()
    }
    
    // 保存训练记录
    fun saveExerciseRecord(
        exerciseIndex: Int,
        actualReps: Int,
        rir: Int?,
        notes: String?
    ) {
        workout?.let { currentWorkout ->
            val exercise = currentWorkout.exercises[exerciseIndex]
            if (exercise is ExerciseItem.Action) {
                val updatedExercise = exercise.copy(
                    actualReps = actualReps,
                    rir = rir,
                    notes = notes
                )
                
                val updatedExercises = currentWorkout.exercises.toMutableList()
                updatedExercises[exerciseIndex] = updatedExercise
                workout = currentWorkout.copy(exercises = updatedExercises)
                saveCurrentState()
            }
        }
    }

    private fun startRest(rest: ExerciseItem.Rest) {
        _playerState.value = PlayerState(
            currentExercise = rest,
            currentExerciseIndex = _playerState.value.currentExerciseIndex,
            totalExercises = _playerState.value.totalExercises,
            currentTime = 0,
            totalTime = _playerState.value.totalTime,
            isPlaying = false,
            currentRound = _playerState.value.currentRound,
            isInWorkPhase = false
        )
        startTimer()
    }

    fun onWorkoutComplete() {
        viewModelScope.launch {
            _isCompleted.value = true
            saveCurrentState()  // 保存完成状态
            
            // 保存训练历史
            workout?.let { currentWorkout ->
                repository.saveWorkoutHistory(currentWorkout)
            }
            
            // 清除保存的状态
            workoutStateStore.clearWorkoutState()
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        timerJob = null
        
        // 只有在训练完成时才清除状态
        if (_isCompleted.value) {
            viewModelScope.launch {
                workoutStateStore.clearWorkoutState()
            }
        }
        feedbackManager.release()
    }

    fun playStartSound() {
        feedbackManager.playStartSound()
    }
} 