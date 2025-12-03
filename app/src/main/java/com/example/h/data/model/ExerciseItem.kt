package com.example.h.data.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

@Serializable
sealed class ExerciseItem {
    abstract val id: Int

    @Serializable
    @SerialName("action")
    data class Action(
        override val id: Int,
        val name: String,
        val reps: Int,
        val duration: Int, // 总时长（秒）
        val concentricDuration: Int = 1, // 向心时长（秒）
        val topPauseDuration: Int = 0, // 顶峰收缩停顿（秒）
        val eccentricDuration: Int = 3, // 离心时长（秒）
        val bottomPauseDuration: Int = 0, // 底部停顿（秒）
        val weight: Double? = null, // 重量（kg）
        val mediaUrl: String? = null,
        // 训练记录字段
        val actualReps: Int? = null, // 实际完成次数
        val rir: Int? = null, // 剩余次数（Reps In Reserve）
        val notes: String? = null // 训练备忘
    ) : ExerciseItem()

    @Serializable
    @SerialName("rest")
    data class Rest(
        override val id: Int,
        val duration: Int,
        val extraRestDuration: Int = 0
    ) : ExerciseItem()

    @Serializable
    @SerialName("hiit")
    data class HIIT(
        override val id: Int,
        val name: String,
        val rounds: Int,
        val workDuration: Int,
        val restDuration: Int,
        val mediaUrl: String? = null
    ) : ExerciseItem()
} 