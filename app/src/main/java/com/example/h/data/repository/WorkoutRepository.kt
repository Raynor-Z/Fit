package com.example.h.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.example.h.data.model.Workout
import com.example.h.data.model.WorkoutTemplate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.Serializable

private val Context.workoutDataStore by preferencesDataStore(name = "workouts")

class WorkoutRepository(private val context: Context) {
    companion object {
        private const val TRASH_RETENTION_DAYS = 14L
    }

    private val dataStore: DataStore<Preferences> = context.workoutDataStore

    suspend fun saveWorkout(workout: Workout) {
        dataStore.edit { preferences ->
            val workouts = getWorkoutsFromPreferences(preferences).toMutableList()
            val index = workouts.indexOfFirst { it.id == workout.id }
            if (index >= 0) {
                workouts[index] = workout
            } else {
                workouts.add(workout)
            }
            preferences[PreferencesKeys.WORKOUTS] = Json.encodeToString(workouts)
        }
    }

    fun getWorkouts(): Flow<List<Workout>> {
        return dataStore.data.map { preferences ->
            getWorkoutsFromPreferences(preferences)
        }
    }

    private fun getWorkoutsFromPreferences(preferences: Preferences): List<Workout> {
        val workoutsJson = preferences[PreferencesKeys.WORKOUTS] ?: return emptyList()
        return try {
            Json.decodeFromString(workoutsJson)
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun saveTemplate(template: WorkoutTemplate) {
        dataStore.edit { preferences ->
            val templates = getTemplatesFromPreferences(preferences).toMutableList()
            val index = templates.indexOfFirst { it.id == template.id }
            if (index >= 0) {
                templates[index] = template
            } else {
                templates.add(template)
            }
            preferences[PreferencesKeys.TEMPLATES] = Json.encodeToString(templates)
        }
    }

    fun getTemplates(): Flow<List<WorkoutTemplate>> {
        return dataStore.data.map { preferences ->
            getTemplatesFromPreferences(preferences)
        }
    }

    private fun getTemplatesFromPreferences(preferences: Preferences): List<WorkoutTemplate> {
        val templatesJson = preferences[PreferencesKeys.TEMPLATES] ?: return emptyList()
        return try {
            Json.decodeFromString(templatesJson)
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun deleteTemplate(templateId: Int) {
        dataStore.edit { preferences ->
            val templates = getTemplatesFromPreferences(preferences).toMutableList()
            templates.removeAll { it.id == templateId }
            preferences[PreferencesKeys.TEMPLATES] = Json.encodeToString(templates)
        }
    }

    suspend fun moveToTrash(workoutId: Int) {
        dataStore.edit { preferences ->
            val workouts = getWorkoutsFromPreferences(preferences).toMutableList()
            val trashedWorkout = workouts.find { it.id == workoutId }
            
            if (trashedWorkout != null) {
                workouts.removeAll { it.id == workoutId }
                preferences[PreferencesKeys.WORKOUTS] = Json.encodeToString(workouts)
                
                val trashedWorkouts = getTrashedWorkoutsFromPreferences(preferences).toMutableList()
                val now = System.currentTimeMillis()
                trashedWorkouts.removeAll { 
                    it.trashedTime != null && 
                    (now - it.trashedTime) > TRASH_RETENTION_DAYS * 24 * 60 * 60 * 1000 
                }
                trashedWorkouts.add(trashedWorkout.copy(trashedTime = now))
                preferences[PreferencesKeys.TRASHED_WORKOUTS] = Json.encodeToString(trashedWorkouts)
            }
        }
    }

    suspend fun restoreFromTrash(workoutId: Int) {
        dataStore.edit { preferences ->
            val trashedWorkouts = getTrashedWorkoutsFromPreferences(preferences).toMutableList()
            val workoutToRestore = trashedWorkouts.find { it.id == workoutId }
            
            if (workoutToRestore != null) {
                trashedWorkouts.removeAll { it.id == workoutId }
                preferences[PreferencesKeys.TRASHED_WORKOUTS] = Json.encodeToString(trashedWorkouts)
                
                val workouts = getWorkoutsFromPreferences(preferences).toMutableList()
                workouts.add(workoutToRestore.copy(trashedTime = null))
                preferences[PreferencesKeys.WORKOUTS] = Json.encodeToString(workouts)
            }
        }
    }

    suspend fun deleteFromTrash(workoutId: Int) {
        dataStore.edit { preferences ->
            val trashedWorkouts = getTrashedWorkoutsFromPreferences(preferences).toMutableList()
            trashedWorkouts.removeAll { it.id == workoutId }
            preferences[PreferencesKeys.TRASHED_WORKOUTS] = Json.encodeToString(trashedWorkouts)
        }
    }

    fun getTrashedWorkouts(): Flow<List<Workout>> {
        return dataStore.data.map { preferences ->
            getTrashedWorkoutsFromPreferences(preferences)
        }
    }

    private fun getTrashedWorkoutsFromPreferences(preferences: Preferences): List<Workout> {
        val trashedWorkoutsJson = preferences[PreferencesKeys.TRASHED_WORKOUTS] ?: return emptyList()
        return try {
            Json.decodeFromString(trashedWorkoutsJson)
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun saveWorkoutHistory(workout: Workout) {
        dataStore.edit { preferences ->
            val history = getWorkoutHistoryFromPreferences(preferences).toMutableList()
            history.add(
                WorkoutHistory(
                    id = System.currentTimeMillis().toInt(),
                    workout = workout,
                    completedTime = System.currentTimeMillis()
                )
            )
            preferences[PreferencesKeys.WORKOUT_HISTORY] = Json.encodeToString(history)
        }
    }

    fun getWorkoutHistory(): Flow<List<WorkoutHistory>> {
        return dataStore.data.map { preferences ->
            getWorkoutHistoryFromPreferences(preferences)
        }
    }

    private fun getWorkoutHistoryFromPreferences(preferences: Preferences): List<WorkoutHistory> {
        val historyJson = preferences[PreferencesKeys.WORKOUT_HISTORY] ?: return emptyList()
        return try {
            Json.decodeFromString(historyJson)
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    suspend fun deleteWorkoutHistory(historyId: Int) {
        dataStore.edit { preferences ->
            val history = getWorkoutHistoryFromPreferences(preferences).toMutableList()
            history.removeAll { it.id == historyId }
            preferences[PreferencesKeys.WORKOUT_HISTORY] = Json.encodeToString(history)
        }
    }

    suspend fun reorderWorkouts(workouts: List<Workout>) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.WORKOUTS] = Json.encodeToString(workouts)
        }
    }

    private object PreferencesKeys {
        val WORKOUTS = stringPreferencesKey("workouts")
        val TEMPLATES = stringPreferencesKey("templates")
        val TRASHED_WORKOUTS = stringPreferencesKey("trashed_workouts")
        val WORKOUT_HISTORY = stringPreferencesKey("workout_history")
    }
}

@Serializable
data class WorkoutHistory(
    val id: Int,
    val workout: Workout,
    val completedTime: Long
) 