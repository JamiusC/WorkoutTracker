package com.example.workouttracker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExerciseUiState(
    val name: String,
    val setsAndReps: String,
    val isCompleted: Boolean = false
)
data class RoutineUiState(
    val name: String,
    val exercises: List<ExerciseUiState>
)

data class ActiveWorkoutUiState(
    val routineName: String = "",
    val exercises: List<ExerciseUiState> = emptyList(),
    val startTimeMillis: Long = 0L,
    val endTimeMillis: Long? = null,
    val elapsedTimeMillis: Long = 0L,
    val isWorkoutActive: Boolean = false,
    val isTimerRunning: Boolean = false
)

class WorkoutViewModel(
    private val workoutDao: WorkoutDao,
    private val routineDao: RoutineDao
) : ViewModel() {
    private var savedRoutinesCache: List<RoutineEntity> = emptyList()

    init {
        viewModelScope.launch {
            routineDao.getAllRoutines().collect { routines ->
                savedRoutinesCache = routines
            }
        }
    }
    private val _uiState = MutableStateFlow(ActiveWorkoutUiState())
    val uiState: StateFlow<ActiveWorkoutUiState> = _uiState.asStateFlow()
    val workoutHistory = workoutDao.getAllWorkouts()
    val customRoutines = routineDao.getAllRoutines()

    private var timerJob: Job? = null

    fun addCustomRoutine(
        routineName: String,
        exercises: List<ExerciseUiState>
    ) {
        val cleanedExercises = exercises.filter { it.name.isNotBlank() }

        if (routineName.isBlank() || cleanedExercises.isEmpty()) return

        val exercisesText = cleanedExercises.joinToString(";") { exercise ->
            "${exercise.name}|${exercise.setsAndReps}"
        }

        viewModelScope.launch {
            routineDao.insertRoutine(
                RoutineEntity(
                    name = routineName.trim(),
                    exercisesText = exercisesText
                )
            )
        }
    }
    fun startWorkout(routineName: String) {
        val now = System.currentTimeMillis()
        pauseOffset = 0L
        timerStartedAt = 0L


        _uiState.value = ActiveWorkoutUiState(
            routineName = routineName,
            exercises = getExercisesForRoutine(routineName),
            startTimeMillis = now,
            elapsedTimeMillis = 0L,
            isWorkoutActive = true,
            isTimerRunning = false,

        )
    }
    private var pauseOffset: Long = 0L
    private var timerStartedAt: Long = 0L
    fun startTimer() {
        timerStartedAt = System.currentTimeMillis()

        _uiState.update { it.copy(isTimerRunning = true) }

        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_uiState.value.isTimerRunning) {
                val now = System.currentTimeMillis()

                _uiState.update {
                    it.copy(elapsedTimeMillis = pauseOffset + (now - timerStartedAt))
                }

                delay(1000)
            }
        }
    }

    fun pauseTimer() {
        val current = _uiState.value
        pauseOffset = current.elapsedTimeMillis

        _uiState.update { it.copy(isTimerRunning = false) }
        timerJob?.cancel()
    }


    fun toggleExercise(index: Int, isCompleted: Boolean) {
        _uiState.update { state ->
            val updatedExercises = state.exercises.mapIndexed { exerciseIndex, exercise ->
                if (exerciseIndex == index) {
                    exercise.copy(isCompleted = isCompleted)
                } else {
                    exercise
                }
            }

            state.copy(exercises = updatedExercises)
        }
    }

    fun finishWorkout() {
        val state = _uiState.value
        if (!state.isWorkoutActive) return

        val now = System.currentTimeMillis()

        val completed = state.exercises.count { it.isCompleted }
        val total = state.exercises.size

        val workout = WorkoutEntity(
            routineName = state.routineName,
            startTime = state.startTimeMillis,
            endTime = now,
            duration = state.elapsedTimeMillis,
            completedExercises = completed,
            totalExercises = total
        )

        viewModelScope.launch {
            workoutDao.insertWorkout(workout)
        }

        _uiState.update {
            it.copy(
                endTimeMillis = now,
                elapsedTimeMillis = now - it.startTimeMillis,
                isWorkoutActive = false
            )
        }

        timerJob?.cancel()
    }


    private fun getExercisesForRoutine(routineName: String): List<ExerciseUiState> {
        val customRoutine = savedRoutinesCache.firstOrNull { it.name == routineName }

        if (customRoutine != null) {
            return customRoutine.exercisesText.split(";").mapNotNull { entry ->
                val parts = entry.split("|")
                if (parts.size != 2) return@mapNotNull null

                ExerciseUiState(
                    name = parts[0],
                    setsAndReps = parts[1]
                )
            }
        }

        return when (routineName) {
            "Push Day" -> listOf(
                ExerciseUiState("Bench Press", "3 x 10"),
                ExerciseUiState("Shoulder Press", "3 x 10"),
                ExerciseUiState("Tricep Pushdown", "3 x 12")
            )

            "Pull Day" -> listOf(
                ExerciseUiState("Lat Pulldown", "3 x 10"),
                ExerciseUiState("Barbell Row", "3 x 10"),
                ExerciseUiState("Bicep Curl", "3 x 12")
            )

            "Leg Day" -> listOf(
                ExerciseUiState("Squat", "3 x 10"),
                ExerciseUiState("Leg Press", "3 x 10"),
                ExerciseUiState("Hamstring Curl", "3 x 12")
            )

            else -> listOf(
                ExerciseUiState("Exercise", "3 x 10")
            )
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
    fun deleteWorkout(workout: WorkoutEntity) {
        viewModelScope.launch {
            workoutDao.deleteWorkout(workout)
        }
    }

    fun deleteRoutine(routineName: String) {
        viewModelScope.launch {
            routineDao.deleteRoutineByName(routineName)
        }
    }
}