package com.example.h.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.example.h.data.model.ExerciseItem
import com.example.h.data.model.Workout
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "workout_state")

class WorkoutStateStore(private val context: Context) {
    private object PreferencesKeys {
        val CURRENT_WORKOUT = stringPreferencesKey("current_workout")
        val CURRENT_EXERCISE_INDEX = intPreferencesKey("current_exercise_index")
        val CURRENT_TIME = intPreferencesKey("current_time")
        val IS_PLAYING = booleanPreferencesKey("is_playing")
        val CURRENT_ROUND = intPreferencesKey("current_round")
        val IS_IN_WORK_PHASE = booleanPreferencesKey("is_in_work_phase")
        val LAST_SAVED_TIME = longPreferencesKey("last_saved_time")
        val IS_COMPLETED = booleanPreferencesKey("is_completed")
    }

    suspend fun saveWorkoutState(
        workout: Workout?,
        currentExerciseIndex: Int,
        currentTime: Int,
        isPlaying: Boolean,
        currentRound: Int,
        isInWorkPhase: Boolean,
        isCompleted: Boolean = false
    ) {
        context.dataStore.edit { preferences ->
            workout?.let {
                preferences[PreferencesKeys.CURRENT_WORKOUT] = Json.encodeToString(it)
            }
            preferences[PreferencesKeys.CURRENT_EXERCISE_INDEX] = currentExerciseIndex
            preferences[PreferencesKeys.CURRENT_TIME] = currentTime
            preferences[PreferencesKeys.IS_PLAYING] = isPlaying
            preferences[PreferencesKeys.CURRENT_ROUND] = currentRound
            preferences[PreferencesKeys.IS_IN_WORK_PHASE] = isInWorkPhase
            preferences[PreferencesKeys.LAST_SAVED_TIME] = System.currentTimeMillis()
            preferences[PreferencesKeys.IS_COMPLETED] = isCompleted
        }
    }

    fun getWorkoutState(): Flow<SavedWorkoutState?> = context.dataStore.data.map { preferences ->
        val lastSavedTime = preferences[PreferencesKeys.LAST_SAVED_TIME] ?: return@map null
        
        // 如果保存时间超过24小时，返回null
        if (System.currentTimeMillis() - lastSavedTime > 24 * 60 * 60 * 1000) {
            return@map null
        }

        val workoutJson = preferences[PreferencesKeys.CURRENT_WORKOUT] ?: return@map null
        val workout = try {
            Json.decodeFromString<Workout>(workoutJson)
        } catch (e: Exception) {
            return@map null
        }

        val currentExerciseIndex = preferences[PreferencesKeys.CURRENT_EXERCISE_INDEX] ?: 0
        val currentTime = preferences[PreferencesKeys.CURRENT_TIME] ?: 0
        val isPlaying = preferences[PreferencesKeys.IS_PLAYING] ?: false
        val currentRound = preferences[PreferencesKeys.CURRENT_ROUND] ?: 1
        val isInWorkPhase = preferences[PreferencesKeys.IS_IN_WORK_PHASE] ?: true
        val isCompleted = preferences[PreferencesKeys.IS_COMPLETED] ?: false

        SavedWorkoutState(
            workout = workout,
            currentExerciseIndex = currentExerciseIndex,
            currentTime = currentTime,
            isPlaying = isPlaying,
            currentRound = currentRound,
            isInWorkPhase = isInWorkPhase,
            isCompleted = isCompleted
        )
    }

    suspend fun clearWorkoutState() {
        context.dataStore.edit { preferences ->
            preferences.clear()
        }
    }
}

data class SavedWorkoutState(
    val workout: Workout,
    val currentExerciseIndex: Int,
    val currentTime: Int,
    val isPlaying: Boolean,
    val currentRound: Int,
    val isInWorkPhase: Boolean,
    val isCompleted: Boolean
) 