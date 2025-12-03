package com.example.h.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.h.data.model.Workout
import com.example.h.data.repository.WorkoutRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import com.example.h.data.local.WorkoutStateStore
import kotlinx.coroutines.flow.first

class HomeViewModel(
    private val repository: WorkoutRepository,
    private val workoutStateStore: WorkoutStateStore
) : ViewModel() {
    val workouts = repository.getWorkouts()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    private val _unfinishedWorkout = MutableStateFlow<Workout?>(null)
    val unfinishedWorkout: StateFlow<Workout?> = _unfinishedWorkout.asStateFlow()

    suspend fun checkWorkoutState(workout: Workout): Boolean {
        val savedState = workoutStateStore.getWorkoutState().first()
        return if (savedState != null && !savedState.isCompleted && savedState.workout.id == workout.id) {
            _unfinishedWorkout.value = savedState.workout
            true
        } else {
            _unfinishedWorkout.value = null
            false
        }
    }

    fun moveToTrash(workoutId: Int) {
        viewModelScope.launch {
            repository.moveToTrash(workoutId)
        }
    }

    fun duplicateWorkout(workout: Workout) {
        viewModelScope.launch {
            val newWorkout = workout.copy(
                id = System.currentTimeMillis().toInt(),
                name = "${workout.name} 副本"
            )
            repository.saveWorkout(newWorkout)
        }
    }

    fun reorderWorkouts(workouts: List<Workout>) {
        viewModelScope.launch {
            repository.reorderWorkouts(workouts)
        }
    }

    fun clearWorkoutState() {
        viewModelScope.launch {
            workoutStateStore.clearWorkoutState()
            _unfinishedWorkout.value = null
        }
    }

    fun addWorkout(workout: Workout) {
        viewModelScope.launch {
            repository.saveWorkout(workout)
        }
    }
}

class HomeViewModelFactory(
    private val repository: WorkoutRepository,
    private val workoutStateStore: WorkoutStateStore
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return HomeViewModel(repository, workoutStateStore) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
} 