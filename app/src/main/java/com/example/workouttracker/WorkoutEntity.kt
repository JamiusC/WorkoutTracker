package com.example.workouttracker

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workouts")
data class WorkoutEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val routineName: String,
    val startTime: Long,
    val endTime: Long,
    val duration: Long,
    val completedExercises: Int,
    val totalExercises: Int
)