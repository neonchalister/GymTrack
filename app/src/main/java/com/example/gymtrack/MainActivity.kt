package com.example.gymtrack

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import com.example.gymtrack.ui.theme.GymTrackTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.pow
import kotlin.math.roundToInt

private const val APP_DEFINITION =
    "A personalized gym trainer and fitness tracking application that recommends workouts, tracks progress, monitors health conditions, and guides users with interactive media and AI assistance."

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GymTrackTheme {
                GymTrackApp()
            }
        }
    }
}

@PreviewScreenSizes
@Composable
fun GymTrackApp() {
    val context = LocalContext.current
    val storage = remember(context) { GymTrackStorage(context) }
    val scope = rememberCoroutineScope()
    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.DASHBOARD) }

    val selectedConditions = rememberSaveable(
        saver = listSaver(
            save = { it.toList() },
            restore = { it.toMutableStateList() }
        )
    ) { storage.loadMedicalConditions().toMutableStateList() }

    var profile by remember { mutableStateOf(storage.loadProfile()) }
    var completedWorkouts by rememberSaveable { mutableIntStateOf(storage.loadCompletedWorkouts()) }
    var waterGlasses by rememberSaveable { mutableIntStateOf(storage.loadWaterGlasses()) }
    val hiddenReminderIds = rememberSaveable(
        saver = listSaver(
            save = { it.toList() },
            restore = { it.toMutableStateList() }
        )
    ) { storage.loadDoneReminders().toMutableStateList() }
    var selectedExercise by rememberSaveable { mutableStateOf(exerciseLibrary.first().name) }
    var assistantQuestion by rememberSaveable { mutableStateOf("") }
    var assistantResponse by rememberSaveable {
        mutableStateOf("Ask the AI Gym Agent about your plan, pain limits, diet, or exercise form.")
    }
    var aiPlan by rememberSaveable { mutableStateOf("") }
    var aiLoading by rememberSaveable { mutableStateOf(false) }
    var saveMessage by rememberSaveable { mutableStateOf("Profile changes are editable. Tap Save Profile to store them on this phone.") }

    val activeProfile by remember(profile, selectedConditions) {
        derivedStateOf { profile.copy(medicalConditions = selectedConditions.toList()) }
    }
    val recommendation by remember(activeProfile) {
        derivedStateOf { AiGymAgent.generate(activeProfile) }
    }
    val exercise = exerciseLibrary.firstOrNull { it.name == selectedExercise } ?: exerciseLibrary.first()

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            AppDestination.entries.forEach { destination ->
                item(
                    icon = { Icon(destination.icon, contentDescription = destination.label) },
                    label = { Text(destination.label) },
                    selected = destination == currentDestination,
                    onClick = { currentDestination = destination }
                )
            }
        }
    ) {
        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
            when (currentDestination) {
                AppDestination.DASHBOARD -> DashboardScreen(
                    profile = activeProfile,
                    recommendation = recommendation,
                    completedWorkouts = completedWorkouts,
                    waterGlasses = waterGlasses,
                    onWorkoutDone = {
                        val updatedWorkouts = (completedWorkouts + 1).coerceAtMost(7)
                        completedWorkouts = updatedWorkouts
                        storage.saveTracking(updatedWorkouts, waterGlasses)
                    },
                    onWater = {
                        val updatedWater = (waterGlasses + 1).coerceAtMost(12)
                        waterGlasses = updatedWater
                        storage.saveTracking(completedWorkouts, updatedWater)
                    },
                    hiddenReminderIds = hiddenReminderIds,
                    onReminderDone = { id ->
                        if (!hiddenReminderIds.contains(id)) hiddenReminderIds.add(id)
                        storage.saveDoneReminders(hiddenReminderIds)
                    },
                    modifier = Modifier.padding(innerPadding)
                )

                AppDestination.PLAN -> PlanScreen(
                    profileReady = activeProfile.isReadyForRecommendations(),
                    recommendation = recommendation,
                    aiPlan = aiPlan,
                    aiLoading = aiLoading,
                    onGenerateAiPlan = {
                        aiLoading = true
                        scope.launch {
                            aiPlan = GeminiGymClient.generatePlan(activeProfile)
                            aiLoading = false
                        }
                    },
                    onExerciseSelected = {
                        selectedExercise = it
                        currentDestination = AppDestination.EXERCISES
                    },
                    modifier = Modifier.padding(innerPadding)
                )

                AppDestination.EXERCISES -> ExerciseScreen(
                    selectedExercise = exercise,
                    onExerciseSelected = { selectedExercise = it },
                    modifier = Modifier.padding(innerPadding)
                )

                AppDestination.ASSISTANT -> AssistantScreen(
                    profile = activeProfile,
                    question = assistantQuestion,
                    onQuestionChange = { assistantQuestion = it },
                    response = assistantResponse,
                    aiLoading = aiLoading,
                    onAsk = {
                        aiLoading = true
                        scope.launch {
                            assistantResponse = GeminiGymClient.askCoach(assistantQuestion, activeProfile)
                            aiLoading = false
                        }
                    },
                    modifier = Modifier.padding(innerPadding)
                )

                AppDestination.PROFILE -> ProfileScreen(
                    profile = profile,
                    selectedConditions = selectedConditions,
                    onProfileChange = { profile = it },
                    saveMessage = saveMessage,
                    onSave = {
                        val missing = activeProfile.missingRequiredFields()
                        if (missing.isEmpty()) {
                            storage.saveProfile(activeProfile)
                            storage.saveMedicalConditions(selectedConditions)
                            saveMessage = "Saved on this phone. Recommendations and Gemini prompts can now use your profile."
                        } else {
                            saveMessage = "Required: ${missing.joinToString(", ")}."
                        }
                    },
                    onResetTracking = {
                        completedWorkouts = 0
                        waterGlasses = 0
                        hiddenReminderIds.clear()
                        storage.saveTracking(0, 0)
                        storage.saveDoneReminders(emptyList())
                        saveMessage = "Tracking reset and saved locally."
                    },
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}

private enum class AppDestination(
    val label: String,
    val icon: ImageVector,
) {
    DASHBOARD("Dashboard", Icons.Default.Home),
    PLAN("Plan", Icons.Default.Favorite),
    EXERCISES("Exercises", Icons.Default.Favorite),
    ASSISTANT("Assistant", Icons.Default.AccountBox),
    PROFILE("Profile", Icons.Default.AccountBox),
}

private data class UserProfile(
    val name: String = "",
    val age: String = "",
    val gender: String = "",
    val heightCm: String = "",
    val weightKg: String = "",
    val activityLevel: String = "Moderate",
    val fitnessGoal: String = "General fitness",
    val sleepHours: String = "",
    val waterIntakeLiters: String = "",
    val experienceLevel: String = "Beginner",
    val smoking: Boolean = false,
    val alcohol: Boolean = false,
    val sittingJob: Boolean = false,
    val stressLevel: String = "Medium",
    val bodyFat: String = "",
    val waistSize: String = "",
    val dailyCalories: String = "",
    val equipment: String = "",
    val workoutMinutes: String = "",
    val medicalConditions: List<String> = emptyList(),
)

private fun UserProfile.isReadyForRecommendations(): Boolean =
    name.isNotBlank() &&
        age.toIntOrNull() != null &&
        heightCm.toDoubleOrNull() != null &&
        weightKg.toDoubleOrNull() != null &&
        gender.isNotBlank()

private fun UserProfile.missingRequiredFields(): List<String> = buildList {
    if (name.isBlank()) add("Name")
    if (age.toIntOrNull() == null) add("Age")
    if (heightCm.toDoubleOrNull() == null) add("Height")
    if (weightKg.toDoubleOrNull() == null) add("Weight")
    if (gender.isBlank()) add("Gender")
}

private data class Reminder(
    val id: String,
    val title: String,
    val time: String,
    val notifyTime: String,
)

private data class Recommendation(
    val bmi: Double,
    val bmiLabel: String,
    val bmiSuggestion: String,
    val focusAreas: List<String>,
    val weeklySchedule: List<String>,
    val exercises: List<Exercise>,
    val dietTips: List<String>,
    val safetyWarnings: List<String>,
    val restTiming: String,
)

private data class Exercise(
    val name: String,
    val muscle: String,
    val difficulty: String,
    val calories: Int,
    val equipment: String,
    val imageResId: Int,
    val imageFileName: String,
    val instructions: List<String>,
    val mistakes: List<String>,
    val restrictions: List<String> = emptyList(),
)

private class GymTrackStorage(context: Context) {
    private val prefs = context.getSharedPreferences("gymtrack_local_storage", Context.MODE_PRIVATE)

    fun loadProfile(): UserProfile = UserProfile(
        name = prefs.getString("name", "") ?: "",
        age = prefs.getString("age", "") ?: "",
        gender = prefs.getString("gender", "") ?: "",
        heightCm = prefs.getString("heightCm", "") ?: "",
        weightKg = prefs.getString("weightKg", "") ?: "",
        activityLevel = prefs.getString("activityLevel", "Moderate") ?: "Moderate",
        fitnessGoal = prefs.getString("fitnessGoal", "General fitness") ?: "General fitness",
        sleepHours = prefs.getString("sleepHours", "") ?: "",
        waterIntakeLiters = prefs.getString("waterIntakeLiters", "") ?: "",
        experienceLevel = prefs.getString("experienceLevel", "Beginner") ?: "Beginner",
        smoking = prefs.getBoolean("smoking", false),
        alcohol = prefs.getBoolean("alcohol", false),
        sittingJob = prefs.getBoolean("sittingJob", false),
        stressLevel = prefs.getString("stressLevel", "Medium") ?: "Medium",
        bodyFat = prefs.getString("bodyFat", "") ?: "",
        waistSize = prefs.getString("waistSize", "") ?: "",
        dailyCalories = prefs.getString("dailyCalories", "") ?: "",
        equipment = prefs.getString("equipment", "") ?: "",
        workoutMinutes = prefs.getString("workoutMinutes", "") ?: "",
        medicalConditions = loadMedicalConditions()
    )

    fun saveProfile(profile: UserProfile) {
        prefs.edit()
            .putString("name", profile.name)
            .putString("age", profile.age)
            .putString("gender", profile.gender)
            .putString("heightCm", profile.heightCm)
            .putString("weightKg", profile.weightKg)
            .putString("activityLevel", profile.activityLevel)
            .putString("fitnessGoal", profile.fitnessGoal)
            .putString("sleepHours", profile.sleepHours)
            .putString("waterIntakeLiters", profile.waterIntakeLiters)
            .putString("experienceLevel", profile.experienceLevel)
            .putBoolean("smoking", profile.smoking)
            .putBoolean("alcohol", profile.alcohol)
            .putBoolean("sittingJob", profile.sittingJob)
            .putString("stressLevel", profile.stressLevel)
            .putString("bodyFat", profile.bodyFat)
            .putString("waistSize", profile.waistSize)
            .putString("dailyCalories", profile.dailyCalories)
            .putString("equipment", profile.equipment)
            .putString("workoutMinutes", profile.workoutMinutes)
            .apply()
    }

    fun loadMedicalConditions(): List<String> =
        prefs.getStringSet("medicalConditions", emptySet())?.toList().orEmpty()

    fun saveMedicalConditions(conditions: List<String>) {
        prefs.edit().putStringSet("medicalConditions", conditions.toSet()).apply()
    }

    fun loadCompletedWorkouts(): Int = prefs.getInt("completedWorkouts", 0)

    fun loadWaterGlasses(): Int = prefs.getInt("waterGlasses", 0)

    fun saveTracking(completedWorkouts: Int, waterGlasses: Int) {
        prefs.edit()
            .putInt("completedWorkouts", completedWorkouts)
            .putInt("waterGlasses", waterGlasses)
            .apply()
    }

    fun loadDoneReminders(): List<String> =
        prefs.getStringSet("doneReminders", emptySet())?.toList().orEmpty()

    fun saveDoneReminders(ids: List<String>) {
        prefs.edit().putStringSet("doneReminders", ids.toSet()).apply()
    }
}

private object AiGymAgent {
    fun generate(profile: UserProfile): Recommendation {
        val bmi = calculateBmi(profile.heightCm.toDoubleOrNull(), profile.weightKg.toDoubleOrNull())
        val goal = profile.fitnessGoal.lowercase()
        val conditions = profile.medicalConditions.map { it.lowercase() }
        val age = profile.age.toIntOrNull() ?: 28
        val bmiLabel = when {
            bmi < 18.5 -> "Underweight"
            bmi < 25.0 -> "Normal"
            bmi < 30.0 -> "Overweight"
            else -> "Obese"
        }
        val bmiSuggestion = when (bmiLabel) {
            "Underweight" -> "Muscle gain"
            "Normal" -> "Maintenance"
            "Overweight" -> "Fat loss"
            else -> "Cardio + calorie deficit"
        }

        val baseExercises = when {
            "muscle" in goal || "strength" in goal -> listOf("Goblet Squat", "Push Up", "Dumbbell Row", "Bench Press")
            "flexibility" in goal || "posture" in goal || "rehabilitation" in goal -> listOf("Glute Bridge", "Bird Dog", "Cat Cow Stretch", "Wall Angels")
            bmi >= 30.0 -> listOf("Treadmill Walk", "Cycling", "Step Up", "Glute Bridge")
            else -> listOf("Treadmill Walk", "Squat", "Jump Rope", "Push Up")
        }

        val safeExercises = exerciseLibrary
            .filter { it.name in baseExercises }
            .filterNot { exercise ->
                exercise.restrictions.any { restriction ->
                    conditions.any { condition -> restriction.lowercase().contains(condition) || condition.contains(restriction.lowercase()) }
                }
            }
            .ifEmpty { exerciseLibrary.filter { it.difficulty == "Beginner" && it.restrictions.isEmpty() } }

        val warnings = buildList {
            if (conditions.any { it.contains("heart") || it.contains("bp") || it.contains("diabetes") }) {
                add("Consult a physician before high-intensity workouts.")
            }
            if (conditions.any { it.contains("knee") }) {
                add("Use low-impact cardio and avoid high-impact jumps until pain-free.")
            }
            if (conditions.any { it.contains("asthma") }) {
                add("Keep inhaler access nearby and extend warm-up/rest periods.")
            }
            if (age < 18) add("Prioritize technique, mobility, and supervised strength training.")
            if (age >= 60) add("Use mobility, balance, and low-impact strength as the main base.")
        }

        val focus = buildList {
            add(bmiSuggestion)
            if (bmi >= 25.0) add("Belly fat and cardio endurance")
            if ("muscle" in goal) add("Progressive overload")
            if (profile.sittingJob) add("Posture and hip mobility")
            add("Workout consistency")
        }.distinct()

        val schedule = weeklyScheduleFor(profile, safeExercises)

        return Recommendation(
            bmi = bmi,
            bmiLabel = bmiLabel,
            bmiSuggestion = bmiSuggestion,
            focusAreas = focus,
            weeklySchedule = schedule,
            exercises = safeExercises,
            dietTips = dietTipsFor(profile, bmi),
            safetyWarnings = warnings,
            restTiming = if (profile.experienceLevel == "Beginner") "60-90 sec between sets" else "45-75 sec between sets"
        )
    }

    private fun calculateBmi(heightCm: Double?, weightKg: Double?): Double {
        if (heightCm == null || weightKg == null || heightCm <= 0.0) return 0.0
        return weightKg / (heightCm / 100.0).pow(2)
    }

    private fun dietTipsFor(profile: UserProfile, bmi: Double): List<String> = buildList {
        if (bmi >= 25.0 || profile.fitnessGoal == "Weight loss") {
            add("Keep a small calorie deficit and choose protein in every meal.")
            add("Add vegetables or fruit twice a day for fullness and micronutrients.")
        }
        if (profile.fitnessGoal == "Muscle gain") {
            add("Track protein intake and increase weights gradually each week.")
        }
        add("Aim for ${profile.waterIntakeLiters.ifBlank { "2-3" }} liters of water and ${profile.sleepHours.ifBlank { "7-8" }} hours of sleep.")
    }

    private fun weeklyScheduleFor(profile: UserProfile, exercises: List<Exercise>): List<String> {
        val minutes = profile.workoutMinutes.ifBlank { "30-45" }
        val first = exercises.take(2).joinToString(" + ") { it.name }.ifBlank { "Mobility + walk" }
        val second = exercises.drop(2).take(2).joinToString(" + ") { it.name }.ifBlank { "Core + stretching" }
        return listOf(
            "Monday: $first for $minutes minutes",
            "Tuesday: Low-impact cardio + mobility",
            "Wednesday: $second for $minutes minutes",
            "Thursday: Rest, water target, light steps",
            "Friday: Repeat Monday with slightly better form or pace",
            "Saturday: Easy walk/cycle and posture work",
            "Sunday: Recovery and weekly progress review"
        )
    }

}

private object GeminiGymClient {
    private const val MODEL = "gemini-2.5-flash"

    suspend fun askCoach(question: String, profile: UserProfile): String {
        if (!profile.isReadyForRecommendations()) {
            return "Set and save your required profile fields first: ${profile.missingRequiredFields().joinToString(", ")}."
        }
        if (question.isBlank()) return "Type a question first."
        return generate(
            """
            You are an AI gym trainer inside a fitness app. Give safe, concise fitness guidance.
            User profile: ${profile.toPromptText()}
            User question: $question
            Include medical caution when needed. Do not diagnose disease.
            """.trimIndent()
        )
    }

    suspend fun generatePlan(profile: UserProfile): String {
        if (!profile.isReadyForRecommendations()) {
            return "Set and save required fields first: ${profile.missingRequiredFields().joinToString(", ")}."
        }
        return generate(
            """
            You are an AI gym trainer. Create a personalized fitness plan for this user:
            ${profile.toPromptText()}

            Return these sections:
            1. Focus areas
            2. Weekly schedule
            3. Recommended exercises with sets, reps, rest
            4. Diet suggestions
            5. Safety warnings
            6. Exercise form tips

            Keep it short enough for a mobile screen. Include "consult a physician" warnings for risky conditions.
            """.trimIndent()
        )
    }

    private suspend fun generate(prompt: String): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isBlank()) {
            return@withContext "Gemini API key is missing. Add this line to local.properties:\n\ngemini.api.key=YOUR_API_KEY\n\nThen sync Gradle and run again."
        }

        runCatching {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent")
            val payload = JSONObject()
                .put(
                    "contents",
                    org.json.JSONArray().put(
                        JSONObject().put(
                            "parts",
                            org.json.JSONArray().put(JSONObject().put("text", prompt))
                        )
                    )
                )
                .put(
                    "generationConfig",
                    JSONObject().put("thinkingConfig", JSONObject().put("thinkingBudget", 0))
                )

            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("x-goog-api-key", apiKey)
                doOutput = true
                connectTimeout = 15000
                readTimeout = 30000
            }
            connection.outputStream.use { it.write(payload.toString().toByteArray()) }
            val responseText = if (connection.responseCode in 200..299) {
                connection.inputStream.bufferedReader().use { it.readText() }
            } else {
                connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
            }
            if (connection.responseCode !in 200..299) {
                "Gemini request failed (${connection.responseCode}). $responseText"
            } else {
                JSONObject(responseText)
                    .getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
            }
        }.getOrElse { error ->
            "Gemini connection failed: ${error.message ?: "unknown error"}"
        }
    }

    private fun UserProfile.toPromptText(): String =
        "Name=$name, Age=$age, Gender=$gender, HeightCm=$heightCm, WeightKg=$weightKg, Goal=$fitnessGoal, Experience=$experienceLevel, Activity=$activityLevel, SleepHours=$sleepHours, WaterLiters=$waterIntakeLiters, Conditions=${medicalConditions.joinToString()}, Smoking=$smoking, Alcohol=$alcohol, SittingJob=$sittingJob, Stress=$stressLevel, Equipment=$equipment, WorkoutMinutes=$workoutMinutes"
}

private val exerciseLibrary = listOf(
    Exercise(
        name = "Treadmill Walk",
        muscle = "Cardio",
        difficulty = "Beginner",
        calories = 160,
        equipment = "Treadmill",
        imageResId = R.drawable.exercise_treadmill_walk,
        imageFileName = "exercise_treadmill_walk.png",
        instructions = listOf("Start at an easy pace for 5 minutes.", "Walk tall with relaxed shoulders.", "Increase incline or speed only if breathing stays controlled."),
        mistakes = listOf("Holding the rails for the full session.", "Starting too fast without warm-up."),
    ),
    Exercise(
        name = "Cycling",
        muscle = "Legs and cardio",
        difficulty = "Beginner",
        calories = 180,
        equipment = "Stationary bike",
        imageResId = R.drawable.exercise_cycling,
        imageFileName = "exercise_cycling.png",
        instructions = listOf("Set seat height so the knee stays slightly bent.", "Pedal smoothly for 20-30 minutes.", "Keep resistance moderate."),
        mistakes = listOf("Seat too low.", "Locking knees at the bottom of the pedal stroke."),
    ),
    Exercise(
        name = "Squat",
        muscle = "Quads, glutes, core",
        difficulty = "Beginner",
        calories = 90,
        equipment = "None",
        imageResId = R.drawable.exercise_squat,
        imageFileName = "exercise_squat.png",
        instructions = listOf("Stand with feet shoulder-width apart.", "Push hips back and bend knees.", "Keep chest lifted and stand back up through the heels."),
        mistakes = listOf("Knees collapsing inward.", "Rounding the lower back."),
        restrictions = listOf("Knee pain")
    ),
    Exercise(
        name = "Goblet Squat",
        muscle = "Quads, glutes, core",
        difficulty = "Intermediate",
        calories = 110,
        equipment = "Dumbbell",
        imageResId = R.drawable.exercise_goblet_squat,
        imageFileName = "exercise_goblet_squat.png",
        instructions = listOf("Hold one dumbbell close to the chest.", "Lower under control.", "Pause, then drive up through the floor."),
        mistakes = listOf("Letting the weight pull the chest down.", "Rushing depth before mobility is ready."),
        restrictions = listOf("Knee pain")
    ),
    Exercise(
        name = "Push Up",
        muscle = "Chest, shoulders, triceps",
        difficulty = "Beginner",
        calories = 70,
        equipment = "None",
        imageResId = R.drawable.exercise_push_up,
        imageFileName = "exercise_push_up.png",
        instructions = listOf("Place hands slightly wider than shoulders.", "Keep body in a straight line.", "Lower chest toward floor and press back up."),
        mistakes = listOf("Hips sagging.", "Elbows flaring too wide."),
        restrictions = listOf("Wrist pain")
    ),
    Exercise(
        name = "Dumbbell Row",
        muscle = "Back and biceps",
        difficulty = "Beginner",
        calories = 80,
        equipment = "Dumbbell",
        imageResId = R.drawable.exercise_dumbbell_row,
        imageFileName = "exercise_dumbbell_row.png",
        instructions = listOf("Hinge at the hips with a flat back.", "Pull elbow toward your hip.", "Lower slowly and repeat."),
        mistakes = listOf("Twisting the torso.", "Shrugging the shoulder."),
        restrictions = listOf("Back pain")
    ),
    Exercise(
        name = "Bench Press",
        muscle = "Chest, shoulders, triceps",
        difficulty = "Intermediate",
        calories = 100,
        equipment = "Bench and barbell",
        imageResId = R.drawable.exercise_bench_press,
        imageFileName = "exercise_bench_press.png",
        instructions = listOf("Set shoulder blades down and back.", "Lower the bar under control.", "Press up without bouncing."),
        mistakes = listOf("Bouncing on the chest.", "Feet lifting from the floor."),
        restrictions = listOf("Shoulder pain", "Heart condition")
    ),
    Exercise(
        name = "Jump Rope",
        muscle = "Cardio and calves",
        difficulty = "Intermediate",
        calories = 220,
        equipment = "Jump rope",
        imageResId = R.drawable.exercise_jump_rope,
        imageFileName = "exercise_jump_rope.png",
        instructions = listOf("Keep jumps low and light.", "Rotate from wrists.", "Work in short intervals."),
        mistakes = listOf("Jumping too high.", "Landing hard."),
        restrictions = listOf("Knee pain", "Arthritis")
    ),
    Exercise(
        name = "Step Up",
        muscle = "Glutes and legs",
        difficulty = "Beginner",
        calories = 120,
        equipment = "Low step",
        imageResId = R.drawable.exercise_step_up,
        imageFileName = "exercise_step_up.png",
        instructions = listOf("Use a low stable step.", "Place whole foot on the platform.", "Step down slowly and switch sides."),
        mistakes = listOf("Pushing off the back foot.", "Using a step that is too high."),
        restrictions = listOf("Knee pain")
    ),
    Exercise(
        name = "Glute Bridge",
        muscle = "Glutes, hamstrings, core",
        difficulty = "Beginner",
        calories = 60,
        equipment = "Mat",
        imageResId = R.drawable.exercise_glute_bridge,
        imageFileName = "exercise_glute_bridge.png",
        instructions = listOf("Lie on your back with knees bent.", "Squeeze glutes and lift hips.", "Pause at the top, then lower slowly."),
        mistakes = listOf("Overarching lower back.", "Feet too far from hips."),
    ),
    Exercise(
        name = "Bird Dog",
        muscle = "Core and back stability",
        difficulty = "Beginner",
        calories = 45,
        equipment = "Mat",
        imageResId = R.drawable.exercise_bird_dog,
        imageFileName = "exercise_bird_dog.png",
        instructions = listOf("Start on hands and knees.", "Extend opposite arm and leg.", "Keep hips level and switch sides."),
        mistakes = listOf("Rotating the hips.", "Moving too quickly."),
    ),
    Exercise(
        name = "Cat Cow Stretch",
        muscle = "Spine mobility",
        difficulty = "Beginner",
        calories = 25,
        equipment = "Mat",
        imageResId = R.drawable.exercise_cat_cow_stretch,
        imageFileName = "exercise_cat_cow_stretch.png",
        instructions = listOf("Start on hands and knees.", "Round the upper back.", "Gently arch and lift the chest."),
        mistakes = listOf("Forcing the range.", "Holding breath."),
    ),
    Exercise(
        name = "Wall Angels",
        muscle = "Shoulders and posture",
        difficulty = "Beginner",
        calories = 30,
        equipment = "Wall",
        imageResId = R.drawable.exercise_wall_angels,
        imageFileName = "exercise_wall_angels.png",
        instructions = listOf("Stand with back near a wall.", "Slide arms upward slowly.", "Keep ribs down and neck relaxed."),
        mistakes = listOf("Arching the lower back.", "Shrugging shoulders."),
    )
)

@Composable
private fun DashboardScreen(
    profile: UserProfile,
    recommendation: Recommendation,
    completedWorkouts: Int,
    waterGlasses: Int,
    onWorkoutDone: () -> Unit,
    onWater: () -> Unit,
    hiddenReminderIds: List<String>,
    onReminderDone: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    AppLazyColumn(modifier) {
        item {
            HeroHeader(
                title = "FitTrack AI",
                subtitle = APP_DEFINITION
            )
        }
        item {
            SectionTitle("Today")
            StatGrid(
                stats = listOf(
                    "BMI" to "${oneDecimal(recommendation.bmi)} ${recommendation.bmiLabel}",
                    "Goal" to profile.fitnessGoal,
                    "Plan" to "${recommendation.exercises.size} exercises",
                    "Rest" to recommendation.restTiming
                )
            )
        }
        item {
            SectionTitle("Progress")
            ProgressCard("Workout 5 days/week", completedWorkouts / 5f, "$completedWorkouts of 5 days")
            ProgressCard("Water target", waterGlasses / 8f, "$waterGlasses of 8 glasses")
            ProgressCard("Lose 5 kg", 0.32f, "1.6 kg logged")
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onWorkoutDone, modifier = Modifier.weight(1f)) {
                    Text("Log Workout", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(onClick = onWater, modifier = Modifier.weight(1f)) {
                    Text("Add Water", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        item {
            SectionTitle("Reminders")
            ReminderList(hiddenReminderIds = hiddenReminderIds, onDone = onReminderDone)
        }
    }
}

@Composable
private fun PlanScreen(
    profileReady: Boolean,
    recommendation: Recommendation,
    aiPlan: String,
    aiLoading: Boolean,
    onGenerateAiPlan: () -> Unit,
    onExerciseSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    AppLazyColumn(modifier) {
        if (!profileReady) {
            item {
                HeroHeader(
                    title = "Set Profile First",
                    subtitle = "Recommendations need required fields: name, age, gender, height, and weight."
                )
            }
        } else {
            item {
                SectionTitle("Smart Recommendation")
                InfoCard {
                    Text("BMI: ${oneDecimal(recommendation.bmi)} (${recommendation.bmiLabel})", style = MaterialTheme.typography.titleMedium)
                    Text("Suggested direction: ${recommendation.bmiSuggestion}")
                }
            }
            item {
                Button(onClick = onGenerateAiPlan, modifier = Modifier.fillMaxWidth(), enabled = !aiLoading) {
                    Text(if (aiLoading) "Asking Gemini..." else "Generate Gemini AI Plan")
                }
            }
            if (aiPlan.isNotBlank()) {
                item {
                    InfoCard(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                        Text("Gemini AI Plan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(aiPlan, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                }
            }
            item { ChipSection("Focus Areas", recommendation.focusAreas) }
            item { ChipSection("Weekly Schedule", recommendation.weeklySchedule) }
            item { ChipSection("Diet Suggestions", recommendation.dietTips) }
            if (recommendation.safetyWarnings.isNotEmpty()) {
                item { ChipSection("Safety Warnings", recommendation.safetyWarnings, warning = true) }
            }
            item { SectionTitle("Recommended Exercises") }
            items(recommendation.exercises) { exercise ->
                ExerciseCard(exercise = exercise, onClick = { onExerciseSelected(exercise.name) })
            }
        }
    }
}

@Composable
private fun ExerciseScreen(
    selectedExercise: Exercise,
    onExerciseSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var remainingSeconds by rememberSaveable(selectedExercise.name) { mutableIntStateOf(40) }
    var timerRunning by rememberSaveable(selectedExercise.name) { mutableStateOf(false) }

    LaunchedEffect(timerRunning, remainingSeconds, selectedExercise.name) {
        if (timerRunning && remainingSeconds > 0) {
            kotlinx.coroutines.delay(1000)
            remainingSeconds -= 1
        }
        if (remainingSeconds == 0) timerRunning = false
    }

    AppLazyColumn(modifier) {
        item {
            SectionTitle("Exercise Library")
            ChipColumn(exerciseLibrary) { exercise ->
                Box(modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = selectedExercise.name == exercise.name,
                        onClick = { onExerciseSelected(exercise.name) },
                        label = { Text(exercise.name) }
                    )
                }
            }
        }
        item {
            MediaPreview(selectedExercise)
        }
        item {
            InfoCard {
                Text(selectedExercise.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("${selectedExercise.muscle} • ${selectedExercise.difficulty} • ${selectedExercise.calories} cal/session")
                Text("Equipment: ${selectedExercise.equipment}")
                Text("Image file: ${selectedExercise.imageFileName}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item { NumberedSection("Proper Form", selectedExercise.instructions) }
        item { ChipSection("Common Mistakes", selectedExercise.mistakes, warning = true) }
        item {
            InfoCard(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Text("Workout Timer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Work: $remainingSeconds sec  |  Rest: 20 sec  |  Sets: 3")
                LinearProgressIndicator(progress = { remainingSeconds / 40f }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = { timerRunning = !timerRunning }, modifier = Modifier.weight(1f)) {
                        Text(if (timerRunning) "Pause" else "Start")
                    }
                    OutlinedButton(onClick = {
                        timerRunning = false
                        remainingSeconds = 40
                    }, modifier = Modifier.weight(1f)) {
                        Text("Reset")
                    }
                }
            }
        }
    }
}

@Composable
private fun AssistantScreen(
    profile: UserProfile,
    question: String,
    onQuestionChange: (String) -> Unit,
    response: String,
    aiLoading: Boolean,
    onAsk: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppLazyColumn(modifier) {
        item {
            SectionTitle("AI Assistant")
            InfoCard {
                Text("AI Gym Agent", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Ask about belly fat, treadmill, beginner workouts, knee pain, water, or sleep.")
            }
        }
        item {
            OutlinedTextField(
                value = question,
                onValueChange = onQuestionChange,
                label = { Text("Ask a fitness question") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )
        }
        item {
            Button(onClick = onAsk, modifier = Modifier.fillMaxWidth(), enabled = !aiLoading) {
                Text(if (aiLoading) "Gemini is thinking..." else "Ask Gemini Gym Agent")
            }
        }
        item {
            InfoCard(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Text(response, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
    }
}

@Composable
private fun ProfileScreen(
    profile: UserProfile,
    selectedConditions: MutableList<String>,
    onProfileChange: (UserProfile) -> Unit,
    saveMessage: String,
    onSave: () -> Unit,
    onResetTracking: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppLazyColumn(modifier) {
        item {
            SectionTitle("Profile Setup")
            Text(
                "These inputs personalize the workout plan and safety layer.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(saveMessage, color = MaterialTheme.colorScheme.primary)
        }
        item {
            FormCard {
                ProfileField("Name *", profile.name) { onProfileChange(profile.copy(name = it)) }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProfileField("Age *", profile.age, Modifier.weight(1f), KeyboardType.Number) { onProfileChange(profile.copy(age = it.filter(Char::isDigit))) }
                    ProfileField("Height cm *", profile.heightCm, Modifier.weight(1f), KeyboardType.Number) { onProfileChange(profile.copy(heightCm = it.filter { char -> char.isDigit() || char == '.' })) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProfileField("Weight kg *", profile.weightKg, Modifier.weight(1f), KeyboardType.Number) { onProfileChange(profile.copy(weightKg = it.filter { char -> char.isDigit() || char == '.' })) }
                    ProfileField("Workout min", profile.workoutMinutes, Modifier.weight(1f), KeyboardType.Number) { onProfileChange(profile.copy(workoutMinutes = it.filter(Char::isDigit))) }
                }
                SelectableChips("Gender *", listOf("Male", "Female", "Other"), profile.gender) {
                    onProfileChange(profile.copy(gender = it))
                }
                SelectableChips("Experience", listOf("Beginner", "Intermediate", "Advanced"), profile.experienceLevel) {
                    onProfileChange(profile.copy(experienceLevel = it))
                }
                SelectableChips("Goal", goals, profile.fitnessGoal) {
                    onProfileChange(profile.copy(fitnessGoal = it))
                }
            }
        }
        item {
            FormCard {
                SelectableChips("Activity level", listOf("Low", "Moderate", "Active", "Athlete"), profile.activityLevel) {
                    onProfileChange(profile.copy(activityLevel = it))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProfileField("Sleep hours", profile.sleepHours, Modifier.weight(1f), KeyboardType.Number) { onProfileChange(profile.copy(sleepHours = it.filter { char -> char.isDigit() || char == '.' })) }
                    ProfileField("Water liters", profile.waterIntakeLiters, Modifier.weight(1f), KeyboardType.Number) { onProfileChange(profile.copy(waterIntakeLiters = it.filter { char -> char.isDigit() || char == '.' })) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ToggleChip("Smoking", profile.smoking) { onProfileChange(profile.copy(smoking = !profile.smoking)) }
                    ToggleChip("Alcohol", profile.alcohol) { onProfileChange(profile.copy(alcohol = !profile.alcohol)) }
                    ToggleChip("Sitting job", profile.sittingJob) { onProfileChange(profile.copy(sittingJob = !profile.sittingJob)) }
                }
                SelectableChips("Stress", listOf("Low", "Medium", "High"), profile.stressLevel) {
                    onProfileChange(profile.copy(stressLevel = it))
                }
            }
        }
        item {
            FormCard {
                Text("Medical Conditions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                ChipColumn(medicalConditions) { condition ->
                    Box(modifier = Modifier.fillMaxWidth()) {
                        val selected = selectedConditions.contains(condition)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                if (selected) selectedConditions.remove(condition) else selectedConditions.add(condition)
                            },
                            label = { Text(condition) }
                        )
                    }
                }
            }
        }
        item {
            FormCard {
                Text("Advanced Inputs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProfileField("Body fat %", profile.bodyFat, Modifier.weight(1f)) { onProfileChange(profile.copy(bodyFat = it)) }
                    ProfileField("Waist size", profile.waistSize, Modifier.weight(1f)) { onProfileChange(profile.copy(waistSize = it)) }
                }
                ProfileField("Daily calorie intake", profile.dailyCalories) { onProfileChange(profile.copy(dailyCalories = it)) }
                SelectableChips("Gym equipment", listOf("None", "Dumbbells", "Treadmill", "Full gym"), profile.equipment) {
                    onProfileChange(profile.copy(equipment = it))
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onSave, modifier = Modifier.weight(1f)) {
                    Text("Save Profile")
                }
                OutlinedButton(onClick = onResetTracking, modifier = Modifier.weight(1f)) {
                    Text("Reset Tracking")
                }
            }
        }
    }
}

@Composable
private fun AppLazyColumn(
    modifier: Modifier = Modifier,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFFEFFCF8),
                        Color(0xFFF8FAFC),
                        Color(0xFFE0F2FE)
                    )
                )
            ),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = content
    )
}

@Composable
private fun HeroHeader(title: String, subtitle: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF0F766E), Color(0xFF1D4ED8), Color(0xFF111827))
                )
            )
            .padding(22.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                color = Color.White.copy(alpha = 0.18f),
                shape = CircleShape,
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("FT", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
            Text(title, style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
}

@Composable
private fun InfoCard(
    modifier: Modifier = Modifier,
    colors: CardColors = CardDefaults.cardColors(),
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = colors,
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
private fun FormCard(content: @Composable ColumnScope.() -> Unit) {
    InfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
private fun StatGrid(stats: List<Pair<String, String>>) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        stats.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { stat ->
                    InfoCard(modifier = Modifier.weight(1f)) {
                        Text(stat.first, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
                        Text(stat.second, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2)
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ProgressCard(title: String, progress: Float, detail: String) {
    val animatedProgress by animateFloatAsState(targetValue = progress.coerceIn(0f, 1f), label = "progress")
    InfoCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text("${(animatedProgress * 100).roundToInt()}%")
        }
        LinearProgressIndicator(progress = { animatedProgress }, modifier = Modifier.fillMaxWidth())
        Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ReminderList(hiddenReminderIds: List<String>, onDone: (String) -> Unit) {
    val reminders = listOf(
        Reminder("water", "Drink water", "7:00 AM", "6:45 AM"),
        Reminder("workout", "Today's workout", "6:30 PM", "6:15 PM"),
        Reminder("sleep", "Sleep reminder", "9:30 PM", "9:15 PM"),
        Reminder("rest", "Rest day alert", "Sunday", "15 min before")
    ).filterNot { hiddenReminderIds.contains(it.id) }

    if (reminders.isEmpty()) {
        InfoCard {
            Text("All reminders are done for now.", fontWeight = FontWeight.SemiBold)
            Text("Reset tracking in Profile to bring them back.")
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        reminders.forEach { reminder ->
            InfoCard(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(reminder.title, fontWeight = FontWeight.Bold)
                        Text("Time: ${reminder.time} | Alert: ${reminder.notifyTime}")
                    }
                    Button(onClick = { onDone(reminder.id) }) {
                        Text("Done")
                    }
                }
            }
        }
    }
}

@Composable
private fun ChipSection(title: String, values: List<String>, warning: Boolean = false) {
    SectionTitle(title)
    ChipColumn(values) { value ->
        Box(modifier = Modifier.fillMaxWidth()) {
            AssistChip(
                onClick = {},
                label = { Text(value) },
                colors = if (warning) {
                    androidx.compose.material3.AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        labelColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                } else {
                    androidx.compose.material3.AssistChipDefaults.assistChipColors()
                }
            )
        }
    }
}

@Composable
private fun ExerciseCard(exercise: Exercise, onClick: () -> Unit) {
    InfoCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(exercise.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${exercise.muscle} • ${exercise.difficulty} • ${exercise.equipment}")
                Text("${exercise.calories} estimated calories")
                Text("Image: ${exercise.imageFileName}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(12.dp))
            Button(onClick = onClick) { Text("Open") }
        }
    }
}

@Composable
private fun MediaPreview(exercise: Exercise) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
            .clip(MaterialTheme.shapes.large),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(exercise.imageResId),
            contentDescription = exercise.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.34f))
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Exercise image slot", color = Color.White, fontWeight = FontWeight.Bold)
            Text(exercise.name, color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(exercise.imageFileName, color = Color.White.copy(alpha = 0.9f))
        }
    }
}

@Composable
private fun NumberedSection(title: String, values: List<String>) {
    SectionTitle(title)
    InfoCard {
        values.forEachIndexed { index, value ->
            Text("${index + 1}. $value")
        }
    }
}

@Composable
private fun ProfileField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType)
    )
}

@Composable
private fun SelectableChips(title: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    ChipColumn(options) { option ->
        Box(modifier = Modifier.fillMaxWidth()) {
            FilterChip(selected = selected == option, onClick = { onSelect(option) }, label = { Text(option) })
        }
    }
}

@Composable
private fun <T> ChipColumn(
    items: List<T>,
    content: @Composable (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { item -> content(item) }
    }
}

@Composable
private fun ToggleChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}

private fun oneDecimal(value: Double): String = if (value == 0.0) "--" else String.format("%.1f", value)

private val goals = listOf(
    "Weight loss",
    "Fat burning",
    "Muscle gain",
    "Strength",
    "Endurance",
    "Flexibility",
    "Posture correction",
    "Rehabilitation",
    "General fitness"
)

private val medicalConditions = listOf(
    "Diabetes",
    "High BP",
    "Heart condition",
    "Knee pain",
    "Back pain",
    "Asthma",
    "Obesity",
    "Arthritis"
)

@Preview(showBackground = true)
@Composable
private fun GymTrackPreview() {
    GymTrackTheme {
        GymTrackApp()
    }
}
