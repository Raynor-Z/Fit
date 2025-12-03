package com.example.h.data.model

import kotlinx.serialization.Serializable

@Serializable
data class WorkoutTemplate(
    val id: Int,
    val name: String,
    val description: String,
    val exercises: List<ExerciseItem>
)

object PresetTemplates {
    val templates = listOf(
        WorkoutTemplate(
            id = 5,
            name = "低体积高强度训练",
            description = "Kraemer & Ratamess在2004年发表在《力量与体能研究杂志》,2-4组1-5次,对最大力量增长特别有效",
            exercises = listOf(
                ExerciseItem.Action(
                    id = 1,
                    name = "卧推",
                    reps = 3,
                    duration = 4
                ),
                ExerciseItem.Rest(
                    id = 2,
                    duration = 180,
                    extraRestDuration = 30
                ),
                ExerciseItem.Action(
                    id = 3,
                    name = "卧推",
                    reps = 3,
                    duration = 4
                ),
                ExerciseItem.Rest(
                    id = 4,
                    duration = 180,
                    extraRestDuration = 30
                ),
                ExerciseItem.Action(
                    id = 5,
                    name = "卧推",
                    reps = 3,
                    duration = 4
                )
            )
        ),
        WorkoutTemplate(
            id = 9,
            name = "高体积训练",
            description = "Schoenfeld等人在2017年发表在《运动医学》,3-5组8-12次,有效促进肌肥大",
            exercises = listOf(
                ExerciseItem.Action(
                    id = 1,
                    name = "卧推1",
                    reps = 10,
                    duration = 3
                ),
                ExerciseItem.Rest(
                    id = 2,
                    duration = 60,
                    extraRestDuration = 30
                ),
                ExerciseItem.Action(
                    id = 3,
                    name = "卧推2",
                    reps = 10,
                    duration = 3
                ),
                ExerciseItem.Rest(
                    id = 4,
                    duration = 60,
                    extraRestDuration = 30
                ),ExerciseItem.Action(
                    id = 5,
                    name = "卧推3",
                    reps = 10,
                    duration = 3
                ),
                ExerciseItem.Rest(
                    id = 6,
                    duration = 60,
                    extraRestDuration = 30
                ),ExerciseItem.Action(
                    id = 7,
                    name = "卧推4",
                    reps = 10,
                    duration = 3
                ),
                ExerciseItem.Rest(
                    id = 8,
                    duration = 60,
                    extraRestDuration = 30
                ),ExerciseItem.Action(
                    id = 9,
                    name = "卧推5",
                    reps = 10,
                    duration = 3
                ),
                
            )
        ),
        WorkoutTemplate(
            id = 9,
            name = "5x5力量训练",
            description = "出自比尔·斯塔尔的书《强者生存》，针对美式橄榄球运动员设计",
            exercises = listOf(
                ExerciseItem.Action(
                    id = 1,
                    name = "卧推1",
                    reps = 5,
                    duration = 3
                ),
                ExerciseItem.Rest(
                    id = 2,
                    duration = 180,
                    extraRestDuration = 30
                ),
                ExerciseItem.Action(
                    id = 3,
                    name = "卧推2",
                    reps = 5,
                    duration = 3
                ),
                ExerciseItem.Rest(
                    id = 4,
                    duration = 180,
                    extraRestDuration = 30
                ),ExerciseItem.Action(
                    id = 5,
                    name = "卧推3",
                    reps = 5,
                    duration = 3
                ),
                ExerciseItem.Rest(
                    id = 6,
                    duration = 180,
                    extraRestDuration = 30
                ),ExerciseItem.Action(
                    id = 7,
                    name = "卧推4",
                    reps = 5,
                    duration = 3
                ),
                ExerciseItem.Rest(
                    id = 8,
                    duration = 180,
                    extraRestDuration = 30
                ),ExerciseItem.Action(
                    id = 9,
                    name = "卧推5",
                    reps = 5,
                    duration = 3
                ),
                
            )
        )
    )
} 