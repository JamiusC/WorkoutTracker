package com.example.workouttracker

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.workouttracker.ui.theme.WorkoutTrackerTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.material3.AlertDialog

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WorkoutTrackerTheme {
                WorkoutTrackerApp()
            }
        }
    }

}
data class ExerciseFormState(
    var name: String = "",
    var sets: String = "3",
    var reps: String = "10"
)

@Composable
fun WorkoutTrackerApp() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val db = AppDatabase.getDatabase(context)

    val workoutViewModel = remember {
        WorkoutViewModel(
            workoutDao = db.workoutDao(),
            routineDao = db.routineDao()
        )
    }

    NavHost(
        navController = navController,
        startDestination = "home"
    ) {
        composable("home") {
            HomeScreen(
                onStartWorkoutClick = { navController.navigate("routines") },
                onViewHistoryClick = { navController.navigate("history") },
                onViewStatsClick = { navController.navigate("stats") }
            )
        }

        composable("routines") {
            RoutineListScreen(
                workoutViewModel = workoutViewModel,
                onRoutineClick = { routine ->
                    navController.navigate("workout/${Uri.encode(routine)}")
                },
                onCreateRoutineClick = {
                    navController.navigate("createRoutine")
                },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable("createRoutine") {
            CreateRoutineScreen(
                workoutViewModel = workoutViewModel,
                onRoutineSaved = {
                    navController.popBackStack()
                },
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }

        composable("workout/{routine}") { backStackEntry ->
            val routineName = Uri.decode(
                backStackEntry.arguments?.getString("routine") ?: "Workout"
            )

            WorkoutScreen(
                routineName = routineName,
                workoutViewModel = workoutViewModel,
                onBackClick = { navController.popBackStack() },
                onWorkoutFinished = {
                    navController.navigate("history") {
                        popUpTo("home")
                    }
                }
            )
        }

        composable("history") {
            HistoryScreen(
                workoutViewModel = workoutViewModel,
                onBackClick = { navController.popBackStack() }
            )
        }
        composable("stats") {
            StatsScreen(
                workoutViewModel = workoutViewModel,
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}

@Composable
fun HomeScreen(
    onStartWorkoutClick: () -> Unit,
    onViewHistoryClick: () -> Unit,
    onViewStatsClick: () -> Unit
){
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Workout Tracker",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Text(
            text = "Track routines, workouts, and progress",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            modifier = Modifier.padding(bottom = 32.dp)
        )

        Button(
            onClick = onStartWorkoutClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        ) {
            Text("Start Workout")
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onViewHistoryClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Text("View History")
        }
        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onViewStatsClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        ) {
            Text("View Stats")
        }
    }
}

@Composable
fun RoutineListScreen(
    workoutViewModel: WorkoutViewModel,
    onRoutineClick: (String) -> Unit,
    onCreateRoutineClick: () -> Unit,
    onBackClick: () -> Unit
) {
    val customRoutines by workoutViewModel.customRoutines.collectAsState(initial = emptyList())
    var routineToDelete by remember { mutableStateOf<String?>(null) }

    val defaultRoutines = listOf("Push Day", "Pull Day", "Leg Day")

    if (routineToDelete != null) {
        AlertDialog(
            onDismissRequest = { routineToDelete = null },
            title = { Text("Delete routine?") },
            text = { Text("This will delete the routine, but not your past workout history.") },
            confirmButton = {
                Button(
                    onClick = {
                        workoutViewModel.deleteRoutine(routineToDelete!!)
                        routineToDelete = null
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                Button(onClick = { routineToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.Start
    ) {

        Text(
            text = "Default Routines",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        defaultRoutines.forEach { routine ->
            Card(
                elevation = CardDefaults.cardElevation(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .clickable { onRoutineClick(routine) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Text(
                    text = routine,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))


        Text(
            text = "Your Routines",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        if (customRoutines.isEmpty()) {
            Text(
                text = "No custom routines yet.",
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        customRoutines.forEach { routine ->
            Card(
                elevation = CardDefaults.cardElevation(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = routine.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onRoutineClick(routine.name) }
                    )

                    Button(
                        onClick = { routineToDelete = routine.name },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("Delete")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = onCreateRoutineClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Create Routine")
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(onClick = onBackClick) {
            Text("Back")
        }
    }
}
@Composable
fun WorkoutScreen(
    routineName: String,
    workoutViewModel: WorkoutViewModel,
    onBackClick: () -> Unit,
    onWorkoutFinished: () -> Unit
) {
    val workoutState by workoutViewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        workoutViewModel.startWorkout(routineName)
    }



    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = "Active Workout",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Text(
            text = routineName,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Text(
            text = "Timer: ${formatElapsedTime(workoutState.elapsedTimeMillis)}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        if (!workoutState.isTimerRunning) {
            Button(
                onClick = { workoutViewModel.startTimer() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Start")
            }
        } else {
            Button(
                onClick = { workoutViewModel.pauseTimer() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Pause")
            }
        }

        Text(
            text = "Started: ${formatClockTime(workoutState.startTimeMillis)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            modifier = Modifier.padding(bottom = 24.dp)
        )

        workoutState.exercises.forEachIndexed { index, exercise ->
            Card(
                elevation = CardDefaults.cardElevation(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = exercise.isCompleted,
                        onCheckedChange = { isChecked ->
                            workoutViewModel.toggleExercise(index, isChecked)
                        }
                    )

                    Column(modifier = Modifier.padding(start = 8.dp)) {
                        Text(
                            text = exercise.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Text(
                            text = exercise.setsAndReps,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }

        Button(
            onClick = {
                workoutViewModel.finishWorkout()
                onWorkoutFinished()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        ) {
            Text("Finish Workout")
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onBackClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Text("Back")
        }
    }
}
@Composable
fun CreateRoutineScreen(
    workoutViewModel: WorkoutViewModel,
    onRoutineSaved: () -> Unit,
    onBackClick: () -> Unit
) {
    var routineName by remember { mutableStateOf("") }

    var exercises by remember {
        mutableStateOf(
            listOf(
                ExerciseFormState(),
                ExerciseFormState(),
                ExerciseFormState()
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = "Create Routine",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        OutlinedTextField(
            value = routineName,
            onValueChange = { routineName = it },
            label = { Text("Routine Name") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp)
        )

        exercises.forEachIndexed { index, exercise ->
            ExerciseInputCard(
                title = "Exercise ${index + 1}",
                exerciseName = exercise.name,
                sets = exercise.sets,
                reps = exercise.reps,
                onExerciseNameChange = { newName ->
                    exercises = exercises.toMutableList().also {
                        it[index] = it[index].copy(name = newName)
                    }
                },
                onSetsChange = { newSets ->
                    exercises = exercises.toMutableList().also {
                        it[index] = it[index].copy(sets = newSets)
                    }
                },
                onRepsChange = { newReps ->
                    exercises = exercises.toMutableList().also {
                        it[index] = it[index].copy(reps = newReps)
                    }
                }
            )
        }

        if (exercises.size < 6) {
            Button(
                onClick = {
                    exercises = exercises + ExerciseFormState()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Add Exercise")
            }

            Spacer(modifier = Modifier.height(12.dp))
        }

        Button(
            onClick = {
                val exerciseList = exercises.map {
                    ExerciseUiState(
                        name = it.name.trim(),
                        setsAndReps = "${it.sets.ifBlank { "3" }} x ${it.reps.ifBlank { "10" }}"
                    )
                }.filter { it.name.isNotBlank() }

                workoutViewModel.addCustomRoutine(
                    routineName = routineName,
                    exercises = exerciseList
                )

                onRoutineSaved()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Save Routine")
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onBackClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Text("Back")
        }
    }
}

@Composable
fun ExerciseInputCard(
    title: String,
    exerciseName: String,
    sets: String,
    reps: String,
    onExerciseNameChange: (String) -> Unit,
    onSetsChange: (String) -> Unit,
    onRepsChange: (String) -> Unit
) {
    Card(
        elevation = CardDefaults.cardElevation(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            OutlinedTextField(
                value = exerciseName,
                onValueChange = onExerciseNameChange,
                label = { Text("Exercise Name") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = sets,
                    onValueChange = onSetsChange,
                    label = { Text("Sets") },
                    modifier = Modifier.weight(1f)
                )

                OutlinedTextField(
                    value = reps,
                    onValueChange = onRepsChange,
                    label = { Text("Reps") },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
@Composable
fun HistoryScreen(
    workoutViewModel: WorkoutViewModel,
    onBackClick: () -> Unit
) {
    val history by workoutViewModel.workoutHistory.collectAsState(initial = emptyList())
    var workoutToDelete by remember { mutableStateOf<WorkoutEntity?>(null) }

    if (workoutToDelete != null) {
        AlertDialog(
            onDismissRequest = { workoutToDelete = null },
            title = { Text("Delete workout?") },
            text = { Text("This workout log will be permanently removed from your history.") },
            confirmButton = {
                Button(
                    onClick = {
                        workoutViewModel.deleteWorkout(workoutToDelete!!)
                        workoutToDelete = null
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                Button(onClick = { workoutToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = "Workout History",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        if (history.isEmpty()) {
            Text(
                text = "No workouts yet.",
                color = MaterialTheme.colorScheme.onBackground
            )
        } else {
            history.forEach { workout ->
                Card(
                    elevation = CardDefaults.cardElevation(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = workout.routineName,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )

                            Button(
                                onClick = { workoutToDelete = workout },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error
                                )
                            ) {
                                Text("Delete")
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "Duration: ${formatElapsedTime(workout.duration)}",
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                        )

                        Text(
                            text = "Completed: ${workout.completedExercises}/${workout.totalExercises}",
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                        )

                        Text(
                            text = "Started: ${formatClockTime(workout.startTime)}",
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(onClick = onBackClick) {
            Text("Back")
        }
    }
}

@Composable
fun StatsScreen(
    workoutViewModel: WorkoutViewModel,
    onBackClick: () -> Unit
) {
    val history by workoutViewModel.workoutHistory.collectAsState(initial = emptyList())

    val totalWorkouts = history.size
    val totalDuration = history.sumOf { it.duration }
    val avgDuration = if (history.isNotEmpty()) totalDuration / history.size else 0L

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        verticalArrangement = Arrangement.Top
    ) {
        Text(
            text = "Stats",
            style = MaterialTheme.typography.headlineLarge
        )

        Spacer(modifier = Modifier.height(24.dp))

        StatCard("Total Workouts", totalWorkouts.toString())
        StatCard("Total Time", formatElapsedTime(totalDuration))
        StatCard("Avg Workout", formatElapsedTime(avgDuration))

        Spacer(modifier = Modifier.height(24.dp))

        Button(onClick = onBackClick) {
            Text("Back")
        }
    }
}
@Composable
fun StatCard(
    title: String,
    value: String
) {
    Card(
        elevation = CardDefaults.cardElevation(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )

            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

fun formatElapsedTime(milliseconds: Long): String {
    val totalSeconds = milliseconds / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60

    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}

fun formatClockTime(milliseconds: Long?): String {
    if (milliseconds == null || milliseconds == 0L) {
        return "--"
    }

    val formatter = SimpleDateFormat("h:mm a", Locale.getDefault())
    return formatter.format(Date(milliseconds))
}