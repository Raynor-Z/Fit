package com.example.h.data.model

import kotlinx.serialization.Serializable

@Serializable
data class Exercise(
    val id: Int,
    val name: String,
    val type: ExerciseType,
    val totalDuration: Int
) {
    fun getTotalDuration(exercise: ExerciseItem): Int {
        return when (exercise) {
            is ExerciseItem.Action -> exercise.duration * exercise.reps
            is ExerciseItem.Rest -> exercise.duration
            is ExerciseItem.HIIT -> (exercise.workDuration + exercise.restDuration) * exercise.rounds
        }
    }
}

enum class ExerciseType {
    ACTION,
    REST,
    HIIT
} 