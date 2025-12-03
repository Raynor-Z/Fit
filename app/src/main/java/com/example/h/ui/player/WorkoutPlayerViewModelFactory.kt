package com.example.h.ui.player

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.h.data.local.WorkoutStateStore
import com.example.h.data.repository.WorkoutRepository
import com.example.h.util.FeedbackManager

class WorkoutPlayerViewModelFactory(
    private val context: Context,
    private val repository: WorkoutRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(WorkoutPlayerViewModel::class.java)) {
            return WorkoutPlayerViewModel(
                workoutStateStore = WorkoutStateStore(context),
                feedbackManager = FeedbackManager.getInstance(context),
                repository = repository
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
} 