package com.example.h.ui.player

import com.example.h.data.model.ExerciseItem

data class WorkoutPlayerState(
    val currentExercise: ExerciseItem? = null,
    val currentTime: Int = 0,
    val totalTime: Int = 0,
    val isPlaying: Boolean = false,
    val isInWorkPhase: Boolean = true,
    val currentRound: Int = 1,
    val error: String? = null
) 