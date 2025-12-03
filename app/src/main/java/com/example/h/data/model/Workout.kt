package com.example.h.data.model

import kotlinx.serialization.Serializable

@Serializable
data class Workout(
    val id: Int,
    val name: String,
    val exercises: List<ExerciseItem>,
    val trashedTime: Long? = null
) {
    val totalDuration: Int
        get() = exercises.sumOf { exercise ->
            when (exercise) {
                is ExerciseItem.Action -> exercise.duration * exercise.reps
                is ExerciseItem.Rest -> exercise.duration
                is ExerciseItem.HIIT -> (exercise.workDuration + exercise.restDuration) * exercise.rounds
            }
        }
} 