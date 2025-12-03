package com.example.h.ui.trash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.h.data.model.Workout
import com.example.h.data.repository.WorkoutRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TrashViewModel(
    private val repository: WorkoutRepository
) : ViewModel() {
    val trashedWorkouts = repository.getTrashedWorkouts()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    fun restoreWorkout(workout: Workout) {
        viewModelScope.launch {
            repository.restoreFromTrash(workout.id)
        }
    }

    fun deleteWorkout(workout: Workout) {
        viewModelScope.launch {
            repository.deleteFromTrash(workout.id)
        }
    }
}

class TrashViewModelFactory(
    private val repository: WorkoutRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TrashViewModel::class.java)) {
            return TrashViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
} 