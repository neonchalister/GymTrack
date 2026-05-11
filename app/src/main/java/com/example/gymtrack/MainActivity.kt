package com.example.gymtrack

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.gymtrack.ui.theme.GymTrackTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.max

private const val APP_DEFINITION =
    "A personalized gym trainer and fitness tracking application that recommends workouts, tracks progress, monitors health conditions, and guides users with interactive media and AI assistance."

private val GymRed = Color(0xFF3B82F6)
private val GymOrange = Color(0xFF5AA9E6)
private val GymAmber = Color(0xFF7BC4B6)
private val GymSteel = Color(0xFF5D7FA3)
private val GymSuccess = Color(0xFF27AE60)
private val AppNight = Color(0xFFF7FBFF)
private val AppNightSoft = Color(0xFFF0F8FF)
private val PanelStroke = Color(0x223B82F6)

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
    var customReminders by remember { mutableStateOf(storage.loadCustomReminders()) }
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
    var exerciseScrollSignal by rememberSaveable { mutableIntStateOf(0) }
    var dashboardCelebrationMessage by rememberSaveable { mutableStateOf("") }
    var aiPlan by rememberSaveable { mutableStateOf("") }
    var aiLoading by rememberSaveable { mutableStateOf(false) }
    var saveMessage by rememberSaveable { mutableStateOf("Profile changes are editable. Tap Save Profile to store them on this phone.") }

    val activeProfile by remember(profile, selectedConditions) {
        derivedStateOf { profile.copy(medicalConditions = selectedConditions.toList()) }
    }
    val workoutGoalTarget by remember(activeProfile.activityLevel) {
        derivedStateOf { workoutGoalTargetFor(activeProfile) }
    }
    val hydrationGoalTarget by remember(activeProfile.waterIntakeLiters) {
        derivedStateOf { hydrationGoalGlassesFor(activeProfile) }
    }
    val recommendation by remember(activeProfile) {
        derivedStateOf { AiGymAgent.generate(activeProfile) }
    }
    val profileReminders by remember(activeProfile, recommendation) {
        derivedStateOf { remindersForProfile(activeProfile, recommendation) }
    }
    val exercise = exerciseLibrary.firstOrNull { it.name == selectedExercise } ?: exerciseLibrary.first()

    LaunchedEffect(dashboardCelebrationMessage) {
        if (dashboardCelebrationMessage.isNotBlank()) {
            delay(3200)
            dashboardCelebrationMessage = ""
        }
    }
    LaunchedEffect(activeProfile) {
        aiPlan = ""
    }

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
                    workoutGoalTarget = workoutGoalTarget,
                    hydrationGoalTarget = hydrationGoalTarget,
                    onWorkoutDone = {
                        val updatedWorkouts = (completedWorkouts + 1).coerceAtMost(workoutGoalTarget + 2)
                        if (updatedWorkouts > completedWorkouts) {
                            dashboardCelebrationMessage = if (updatedWorkouts >= workoutGoalTarget) {
                                "Weekly workout goal finished. ${goalMotivationMessages.random()}"
                            } else {
                                "Progress made: $updatedWorkouts workout days logged. ${progressMotivationMessages.random()}"
                            }
                        }
                        completedWorkouts = updatedWorkouts
                        storage.saveTracking(updatedWorkouts, waterGlasses)
                    },
                    onWater = {
                        val updatedWater = (waterGlasses + 1).coerceAtMost(hydrationGoalTarget + 4)
                        if (updatedWater > waterGlasses) {
                            dashboardCelebrationMessage = if (updatedWater >= hydrationGoalTarget) {
                                "Hydration goal complete for today. ${goalMotivationMessages.random()}"
                            } else {
                                "Nice progress: $updatedWater glasses tracked. ${progressMotivationMessages.random()}"
                            }
                        }
                        waterGlasses = updatedWater
                        storage.saveTracking(completedWorkouts, updatedWater)
                    },
                    celebrationMessage = dashboardCelebrationMessage,
                    hiddenReminderIds = hiddenReminderIds,
                    reminders = profileReminders + customReminders,
                    onReminderDone = { reminder ->
                        if (!hiddenReminderIds.contains(reminder.id)) hiddenReminderIds.add(reminder.id)
                        storage.saveDoneReminders(hiddenReminderIds)
                    },
                    onAddReminder = { title, time ->
                        val cleanTitle = title.trim()
                        val cleanTime = time.trim()
                        if (cleanTitle.isNotBlank() && cleanTime.isNotBlank()) {
                            val reminder = Reminder(
                                id = "custom_${System.currentTimeMillis()}",
                                title = cleanTitle,
                                time = cleanTime,
                                notifyTime = "10 min before"
                            )
                            customReminders = customReminders + reminder
                            storage.saveCustomReminders(customReminders)
                            dashboardCelebrationMessage = "Custom reminder added."
                        } else {
                            dashboardCelebrationMessage = "Enter reminder title and time."
                        }
                    },
                    onResetTracking = {
                        completedWorkouts = 0
                        waterGlasses = 0
                        hiddenReminderIds.clear()
                        storage.saveTracking(0, 0)
                        storage.saveDoneReminders(emptyList())
                        dashboardCelebrationMessage = "Tracking reset. Start fresh and strong."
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
                        exerciseScrollSignal += 1
                        currentDestination = AppDestination.EXERCISES
                    },
                    modifier = Modifier.padding(innerPadding)
                )

                AppDestination.EXERCISES -> ExerciseScreen(
                    selectedExercise = exercise,
                    scrollSignal = exerciseScrollSignal,
                    onExerciseSelected = {
                        selectedExercise = it
                        exerciseScrollSignal += 1
                    },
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
                            Toast.makeText(context, "Profile saved", Toast.LENGTH_SHORT).show()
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

private data class PlanSectionData(
    val title: String,
    val bullets: List<String>,
)

private data class PieSlice(
    val label: String,
    val value: Float,
    val color: Color,
)

private data class TodayKpi(
    val emoji: String,
    val title: String,
    val value: String,
    val hint: String,
    val tone: Color,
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

    fun loadCustomReminders(): List<Reminder> {
        val raw = prefs.getString("customReminders", "[]") ?: "[]"
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val obj = array.optJSONObject(index) ?: continue
                    val id = obj.optString("id")
                    val title = obj.optString("title")
                    val time = obj.optString("time")
                    val notifyTime = obj.optString("notifyTime")
                    if (id.isNotBlank() && title.isNotBlank()) {
                        add(
                            Reminder(
                                id = id,
                                title = title,
                                time = if (time.isBlank()) "Anytime" else time,
                                notifyTime = if (notifyTime.isBlank()) "10 min before" else notifyTime
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveCustomReminders(reminders: List<Reminder>) {
        val array = JSONArray()
        reminders.forEach { reminder ->
            array.put(
                JSONObject().apply {
                    put("id", reminder.id)
                    put("title", reminder.title)
                    put("time", reminder.time)
                    put("notifyTime", reminder.notifyTime)
                }
            )
        }
        prefs.edit().putString("customReminders", array.toString()).apply()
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
            1. Focus Areas
            2. Weekly Schedule
            3. Recommended Exercises
            4. Diet Suggestions
            5. Safety Warnings
            6. Exercise Form Tips

            Formatting rules:
            - Use each section title exactly as written above on its own line.
            - Under each title, use short bullet points.
            - In Recommended Exercises, include sets, reps, and rest in each bullet.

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
    workoutGoalTarget: Int,
    hydrationGoalTarget: Int,
    onWorkoutDone: () -> Unit,
    onWater: () -> Unit,
    celebrationMessage: String,
    hiddenReminderIds: List<String>,
    reminders: List<Reminder>,
    onReminderDone: (Reminder) -> Unit,
    onAddReminder: (String, String) -> Unit,
    onResetTracking: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppLazyColumn(modifier) {
        item {
            AnimatedVisibility(visible = celebrationMessage.isNotBlank()) {
                CelebrationBanner(
                    message = celebrationMessage,
                    gifName = if (
                        celebrationMessage.contains("finished", ignoreCase = true) ||
                        celebrationMessage.contains("complete", ignoreCase = true)
                    ) "celebration_goal" else "progress_milestone"
                )
            }
        }
        item {
            HeroHeader(
                title = "FitTrack AI",
                subtitle = APP_DEFINITION
            )
        }
        item {
            ScreenSection("Today Overview") {
                TodayOverviewRail(
                    items = listOf(
                        TodayKpi("🏃", "Workout Days", "${completedWorkouts.coerceAtMost(workoutGoalTarget)}/$workoutGoalTarget", "Weekly target", GymRed),
                        TodayKpi("💧", "Hydration", "${waterGlasses.coerceAtMost(hydrationGoalTarget)}/$hydrationGoalTarget", "Daily target", GymSuccess),
                        TodayKpi("⚖️", "BMI", "${oneDecimal(recommendation.bmi)}", recommendation.bmiLabel, GymOrange),
                        TodayKpi("🎯", "Goal", profile.fitnessGoal, "Personal target", GymAmber),
                    )
                )
                TodayStatusStrip(
                    warningCount = recommendation.safetyWarnings.size,
                    restTiming = recommendation.restTiming
                )
            }
        }
        item {
            RotatingQuoteCard(
                title = "Coach Line",
                quotes = gymMotivationQuotes + gymFunnyQuotes.take(2)
            )
        }
        item {
            ScreenSection("Performance Visuals") {
                InfoCard {
                    Text("Weekly Consistency", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    WeeklyLineChart(
                        values = listOf(2f, 3f, 2.5f, 4f, 4.5f, completedWorkouts.toFloat(), max(2f, completedWorkouts * 0.8f)),
                        lineColor = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                InfoCard(modifier = Modifier.weight(1f)) {
                    Text("Workout Goal", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    DonutProgressChart(
                        progress = completedWorkouts / workoutGoalTarget.toFloat(),
                        centerText = "${completedWorkouts.coerceAtMost(workoutGoalTarget)}/$workoutGoalTarget",
                        accent = GymRed
                    )
                }
                InfoCard(modifier = Modifier.weight(1f)) {
                    Text("Hydration Goal", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    DonutProgressChart(
                        progress = waterGlasses / hydrationGoalTarget.toFloat(),
                        centerText = "${waterGlasses.coerceAtMost(hydrationGoalTarget)}/$hydrationGoalTarget",
                        accent = GymSuccess
                    )
                }
            }
        }
        item {
            ScreenSection("Training Mix") {
                InfoCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PieMixChart(
                            slices = listOf(
                                PieSlice("Strength", 42f, GymRed),
                                PieSlice("Cardio", 33f, GymSuccess),
                                PieSlice("Mobility", 25f, GymAmber)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            LegendDot("Strength focus", GymRed)
                            LegendDot("Cardio endurance", GymSuccess)
                            LegendDot("Mobility recovery", GymAmber)
                        }
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                AnimatedPrimaryButton(
                    text = "Log Workout",
                    onClick = onWorkoutDone,
                    modifier = Modifier.weight(1f),
                    pulse = true
                )
                OutlinedButton(onClick = onWater, modifier = Modifier.weight(1f)) {
                    Text("Add Water", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        item {
            OutlinedButton(onClick = onResetTracking, modifier = Modifier.fillMaxWidth()) {
                Text("Reset Reminders + Water + Workouts")
            }
        }
        item {
            ScreenSection("Reminders") {
                ReminderComposer(onAddReminder = onAddReminder)
                Spacer(Modifier.height(8.dp))
                ReminderList(
                    reminders = reminders,
                    hiddenReminderIds = hiddenReminderIds,
                    onDone = onReminderDone
                )
            }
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
    val scheduleRows = remember(recommendation.weeklySchedule) { parseWeeklyScheduleRows(recommendation.weeklySchedule) }
    val scheduleProgress = rememberSaveable(
        recommendation.weeklySchedule.joinToString("|"),
        saver = listSaver(
            save = { it.toList() },
            restore = { it.toMutableStateList() }
        )
    ) { scheduleRows.map { scheduleIntensity(it.second) }.toMutableStateList() }

    AppLazyColumn(modifier) {
        if (!profileReady) {
            item {
                PlanHero(
                    title = "Plan Studio Locked",
                    subtitle = "Complete required profile fields to unlock your personalized weekly blueprint."
                )
            }
        } else {
            item {
                PlanHero(
                    title = "Plan Studio",
                    subtitle = "Adaptive training feed inspired by modern fitness apps."
                )
            }
            item {
                SectionTitle("Plan Snapshot")
                PlanSnapshotPanel(
                    bmi = "${oneDecimal(recommendation.bmi)} (${recommendation.bmiLabel})",
                    direction = recommendation.bmiSuggestion,
                    exerciseCount = recommendation.exercises.size,
                    aiLoading = aiLoading,
                    onGenerateAiPlan = onGenerateAiPlan
                )
            }
            if (aiPlan.isNotBlank()) {
                item {
                    SectionTitle("AI Coach Plan")
                    GeminiPlanDigest(aiPlan)
                }
            }
            item {
                SectionTitle("Focus Areas")
                PlanInsightList(values = recommendation.focusAreas, accent = GymRed, emoji = "🔥")
            }
            item {
                SectionTitle("Weekly Schedule")
                InfoCard {
                    PlanTimelineSchedule(
                        values = recommendation.weeklySchedule,
                        progressValues = scheduleProgress,
                        onDayClick = { index ->
                            if (index in scheduleProgress.indices) {
                                val next = scheduleProgress[index] + 0.12f
                                scheduleProgress[index] = if (next > 1f) 0.15f else next
                            }
                        }
                    )
                }
            }
            item {
                SectionTitle("Guidance")
                InfoCard {
                    PlanGuidanceBoard(
                        dietTips = recommendation.dietTips,
                        safetyWarnings = recommendation.safetyWarnings
                    )
                }
            }
            item { SectionTitle("Recommended Exercises") }
            items(recommendation.exercises) { exercise ->
                ExerciseVisualRow(exercise = exercise, onClick = { onExerciseSelected(exercise.name) })
            }
        }
    }
}

@Composable
private fun ExerciseScreen(
    selectedExercise: Exercise,
    scrollSignal: Int,
    onExerciseSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var remainingSeconds by rememberSaveable(selectedExercise.name) { mutableIntStateOf(40) }
    var timerRunning by rememberSaveable(selectedExercise.name) { mutableStateOf(false) }
    var timerDoneMessage by rememberSaveable(selectedExercise.name) { mutableStateOf("") }
    var showMistakes by rememberSaveable(selectedExercise.name) { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val detailsItemIndex = 3

    LaunchedEffect(timerRunning, remainingSeconds, selectedExercise.name) {
        if (timerRunning && remainingSeconds > 0) {
            kotlinx.coroutines.delay(1000)
            remainingSeconds -= 1
        }
        if (remainingSeconds == 0) {
            timerRunning = false
            timerDoneMessage = "Timer complete for ${selectedExercise.name}. ${timerMotivationMessages.random()}"
        }
    }

    LaunchedEffect(scrollSignal) {
        if (scrollSignal > 0) {
            listState.animateScrollToItem(detailsItemIndex)
        }
    }
    LaunchedEffect(timerDoneMessage) {
        if (timerDoneMessage.isNotBlank()) {
            delay(3200)
            timerDoneMessage = ""
        }
    }

    AppLazyColumn(modifier = modifier, state = listState) {
        item {
            ScreenBanner(
                title = "Exercise Lab",
                subtitle = "Tap, learn form, and train with timer guidance."
            )
        }
        item { PlanQuoteStrip(title = "Gym Humor Break", quotes = gymFunnyQuotes) }
        item {
            SectionTitle("Exercise Library")
            ExerciseSelectionGrid(
                items = exerciseLibrary,
                selectedName = selectedExercise.name,
                onExerciseSelected = onExerciseSelected
            )
        }
        item {
            SectionTitle("Session Snapshot")
            ExerciseSnapshotRail(
                selectedExercise = selectedExercise,
                remainingSeconds = remainingSeconds
            )
        }
        item {
            SectionTitle("Session Analytics")
            ExerciseAnalyticsPanel(selectedExercise = selectedExercise)
        }
        item {
            SectionTitle("Preview")
            MediaPreview(selectedExercise)
        }
        item {
            SectionTitle("Exercise Details")
            ExerciseDetailPanel(selectedExercise)
        }
        item {
            ExerciseCoachPanel(
                showMistakes = showMistakes,
                onTabChange = { showMistakes = it },
                formTips = selectedExercise.instructions,
                mistakeTips = selectedExercise.mistakes
            )
        }
        item { SectionTitle("Workout Timer") }
        item {
            Text("Work: $remainingSeconds sec  |  Rest: 20 sec  |  Sets: 3", color = Color(0xFF355E78))
            DonutProgressChart(
                progress = (40 - remainingSeconds) / 40f,
                centerText = "${remainingSeconds}s",
                accent = GymRed
            )
            Text(
                if (timerRunning) "⏱️ Timer is running" else "🧘 Ready for next set",
                color = Color(0xFF4A7895),
                style = MaterialTheme.typography.bodySmall
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                AnimatedPrimaryButton(
                    text = if (timerRunning) "Pause" else "Start",
                    onClick = { timerRunning = !timerRunning },
                    modifier = Modifier.weight(1f),
                    pulse = !timerRunning
                )
                OutlinedButton(onClick = {
                    timerRunning = false
                    remainingSeconds = 40
                    timerDoneMessage = ""
                }, modifier = Modifier.weight(1f)) {
                    Text("Reset")
                }
            }
            AnimatedVisibility(visible = timerDoneMessage.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    GifAsset(gifName = "timer_done", contentDescription = timerDoneMessage)
                    Text(timerDoneMessage, color = MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.SemiBold)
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
                Text(if (aiLoading) "Coach is thinking..." else "Ask Gym Agent")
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
    val completion = remember(profile) {
        val fields = listOf(
            profile.name.isNotBlank(),
            profile.age.isNotBlank(),
            profile.gender.isNotBlank(),
            profile.heightCm.isNotBlank(),
            profile.weightKg.isNotBlank(),
            profile.fitnessGoal.isNotBlank(),
            profile.activityLevel.isNotBlank()
        )
        fields.count { it } / fields.size.toFloat()
    }
    val missingFields = remember(profile) { profile.missingRequiredFields() }
    val completedRequiredCount = remember(missingFields) { (7 - missingFields.size).coerceAtLeast(0) }

    AppLazyColumn(modifier) {
        item {
            Text("Athlete Profile", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color(0xFF2B5D88))
            Text("Set your baseline once. Get smarter plans every week.", color = Color(0xFF4D7AA5))
            Spacer(modifier = Modifier.fillMaxWidth().height(2.dp).background(Color(0x33E46A3A)))
        }
        item {
            PlanQuoteStrip(
                title = "Mindset",
                quotes = gymMotivationQuotes
            )
        }
        item {
            SectionTitle("Profile Progress")
            ProfileProgressPanel(
                completion = completion,
                completedRequiredCount = completedRequiredCount,
                totalRequiredCount = 7,
                missingFields = missingFields,
                saveMessage = saveMessage
            )
            Spacer(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0x22E46A3A)))
        }
        item {
            SectionTitle("Core Details")
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ProfileField("Name *", profile.name) { onProfileChange(profile.copy(name = it)) }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    ProfileField("Age *", profile.age, Modifier.weight(1f), KeyboardType.Number) { onProfileChange(profile.copy(age = it.filter(Char::isDigit))) }
                    ProfileField("Height cm *", profile.heightCm, Modifier.weight(1f), KeyboardType.Number) { onProfileChange(profile.copy(heightCm = it.filter { char -> char.isDigit() || char == '.' })) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    ProfileField("Weight kg *", profile.weightKg, Modifier.weight(1f), KeyboardType.Number) { onProfileChange(profile.copy(weightKg = it.filter { char -> char.isDigit() || char == '.' })) }
                    ProfileField("Workout min", profile.workoutMinutes, Modifier.weight(1f), KeyboardType.Number) { onProfileChange(profile.copy(workoutMinutes = it.filter(Char::isDigit))) }
                }
                DropdownSelectionField("Gender *", listOf("Male", "Female", "Other"), profile.gender) {
                    onProfileChange(profile.copy(gender = it))
                }
                DropdownSelectionField("Experience", listOf("Beginner", "Intermediate", "Advanced"), profile.experienceLevel) {
                    onProfileChange(profile.copy(experienceLevel = it))
                }
                DropdownSelectionField("Goal", goals, profile.fitnessGoal) {
                    onProfileChange(profile.copy(fitnessGoal = it))
                }
            }
            Spacer(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0x22E46A3A)))
        }
        item {
            SectionTitle("Lifestyle")
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DropdownSelectionField("Activity level", listOf("Low", "Moderate", "Active", "Athlete"), profile.activityLevel) {
                    onProfileChange(profile.copy(activityLevel = it))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProfileField("Sleep hours", profile.sleepHours, Modifier.weight(1f), KeyboardType.Number) { onProfileChange(profile.copy(sleepHours = it.filter { char -> char.isDigit() || char == '.' })) }
                    ProfileField("Water liters", profile.waterIntakeLiters, Modifier.weight(1f), KeyboardType.Number) { onProfileChange(profile.copy(waterIntakeLiters = it.filter { char -> char.isDigit() || char == '.' })) }
                }
                LifestyleSwitchRow(
                    label = "Smoking",
                    hint = "Used for cardio and recovery suggestions",
                    checked = profile.smoking,
                    onCheckedChange = { onProfileChange(profile.copy(smoking = it)) }
                )
                LifestyleSwitchRow(
                    label = "Alcohol",
                    hint = "Used for hydration and sleep planning",
                    checked = profile.alcohol,
                    onCheckedChange = { onProfileChange(profile.copy(alcohol = it)) }
                )
                LifestyleSwitchRow(
                    label = "Sitting job",
                    hint = "Used for posture and mobility recommendations",
                    checked = profile.sittingJob,
                    onCheckedChange = { onProfileChange(profile.copy(sittingJob = it)) }
                )
                DropdownSelectionField("Stress", listOf("Low", "Medium", "High"), profile.stressLevel) {
                    onProfileChange(profile.copy(stressLevel = it))
                }
                HorizontalStatText("Sleep target", "${profile.sleepHours.ifBlank { "--" }} hrs")
                HorizontalStatText("Water target", "${profile.waterIntakeLiters.ifBlank { "--" }} L")
            }
            Spacer(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0x22E46A3A)))
        }
        item {
            SectionTitle("Medical Conditions")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                medicalConditions.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { condition ->
                            val selected = selectedConditions.contains(condition)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (selected) selectedConditions.remove(condition) else selectedConditions.add(condition)
                                },
                                label = { Text(condition) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            Spacer(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0x22E46A3A)))
        }
        item {
            SectionTitle("Advanced Inputs")
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProfileField("Body fat %", profile.bodyFat, Modifier.weight(1f)) { onProfileChange(profile.copy(bodyFat = it)) }
                    ProfileField("Waist size", profile.waistSize, Modifier.weight(1f)) { onProfileChange(profile.copy(waistSize = it)) }
                }
                ProfileField("Daily calorie intake", profile.dailyCalories) { onProfileChange(profile.copy(dailyCalories = it)) }
                DropdownSelectionField("Gym equipment", listOf("None", "Dumbbells", "Treadmill", "Full gym"), profile.equipment) {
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
    state: LazyListState? = null,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    val listState = state ?: rememberLazyListState()
    val gradientFlow = rememberInfiniteTransition(label = "background-motion")
    val offset by gradientFlow.animateFloat(
        initialValue = 80f,
        targetValue = 1350f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing)
        ),
        label = "gradient-offset"
    )

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        AppNight,
                        AppNightSoft,
                        Color(0xFFF1FAF5),
                        Color(0xFFEFF8FF)
                    ),
                    start = Offset(0f, offset),
                    end = Offset(offset, offset + 900f)
                )
            ),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = content
    )
}

@Composable
private fun HeroHeader(title: String, subtitle: String) {
    val pulse = rememberInfiniteTransition(label = "hero-pulse").animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(animation = tween(2400, easing = LinearEasing)),
        label = "hero-logo-pulse"
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFFF4FBFF), Color(0xFFEAF5FF), Color(0xFFE9F9F1), Color(0xFFF6FFFC))
                )
            )
            .border(width = 1.dp, color = PanelStroke, shape = RoundedCornerShape(22.dp))
            .padding(22.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                color = Color.White.copy(alpha = 0.18f),
                shape = CircleShape,
                modifier = Modifier
                    .size(52.dp)
                    .graphicsLayer {
                        scaleX = pulse.value
                        scaleY = pulse.value
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("FT", color = Color(0xFF2E628E), fontWeight = FontWeight.Bold)
                }
            }
            Text(title, style = MaterialTheme.typography.headlineMedium, color = Color(0xFF2B5D88), fontWeight = FontWeight.Bold)
            Text(subtitle, color = Color(0xFF4D7AA5), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ScreenBanner(title: String, subtitle: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFFF3FAFF), Color(0xFFEAF6FF), Color(0xFFEAF9F2))
                )
            )
            .border(width = 1.dp, color = PanelStroke, shape = RoundedCornerShape(20.dp))
            .padding(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, color = Color(0xFF2E628E), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Color(0xFF4F82AE))
        }
    }
}

@Composable
private fun PlanMetricCard(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    InfoCard(
        modifier = modifier.height(120.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.94f))
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        Text(value, fontWeight = FontWeight.Bold, maxLines = 3)
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(accent.copy(alpha = 0.24f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(accent)
            )
        }
    }
}

@Composable
private fun PlanHero(title: String, subtitle: String) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall, color = Color(0xFF2D638D), fontWeight = FontWeight.Bold)
        Text(subtitle, color = Color(0xFF4F83AC))
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(Color(0x33E46A3A))
        )
    }
}

@Composable
private fun PlanSnapshotPanel(
    bmi: String,
    direction: String,
    exerciseCount: Int,
    aiLoading: Boolean,
    onGenerateAiPlan: () -> Unit,
) {
    InfoCard {
        PlanStatRail(
            bmi = bmi,
            direction = direction,
            exerciseCount = exerciseCount
        )
        Spacer(Modifier.height(8.dp))
        PlanQuoteStrip(
            title = "Plan Motivation",
            quotes = gymMotivationQuotes
        )
        Spacer(Modifier.height(8.dp))
        AnimatedPrimaryButton(
            text = if (aiLoading) "Asking Coach..." else "Generate Coach AI Plan",
            onClick = onGenerateAiPlan,
            enabled = !aiLoading,
            pulse = !aiLoading
        )
    }
}

@Composable
private fun PlanStatRail(
    bmi: String,
    direction: String,
    exerciseCount: Int,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        PlanMiniStat(
            label = "⚖️ BMI",
            value = bmi,
            trend = listOf(0.45f, 0.5f, 0.52f, 0.55f, 0.58f),
            tint = GymRed,
            modifier = Modifier.weight(1f)
        )
        DividerBar()
        PlanMiniStat(
            label = "🎯 Direction",
            value = direction,
            trend = listOf(0.3f, 0.4f, 0.5f, 0.62f, 0.7f),
            tint = GymSuccess,
            modifier = Modifier.weight(1f)
        )
        DividerBar()
        PlanMiniStat(
            label = "🏋️ Plan",
            value = "$exerciseCount exercises",
            trend = listOf(0.25f, 0.35f, 0.45f, 0.52f, 0.6f),
            tint = GymSteel,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PlanMiniStat(
    label: String,
    value: String,
    trend: List<Float>,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFF4D7AA5))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Color(0xFF2E628E), maxLines = 2)
        MiniTrendBars(values = trend, tint = tint)
    }
}

@Composable
private fun MiniTrendBars(values: List<Float>, tint: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier
            .padding(top = 4.dp)
            .height(26.dp)
    ) {
        values.forEach { value ->
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight(value.coerceIn(0.2f, 1f))
                    .clip(RoundedCornerShape(99.dp))
                    .background(tint.copy(alpha = 0.75f))
            )
        }
    }
}

@Composable
private fun PlanQuoteStrip(title: String, quotes: List<String>) {
    var quoteIndex by rememberSaveable(title) { mutableIntStateOf(0) }
    LaunchedEffect(title, quotes) {
        while (true) {
            delay(3200)
            if (quotes.isNotEmpty()) quoteIndex = (quoteIndex + 1) % quotes.size
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("💬")
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = Color(0xFF4E7EA8))
            if (quotes.isNotEmpty()) {
                Crossfade(targetState = quoteIndex, label = "plan-quote-rotate") { index ->
                    Text("\"${quotes[index]}\"", color = Color(0xFF315F83))
                }
            }
        }
    }
}

@Composable
private fun PlanFeedSection(
    values: List<String>,
    accent: Color,
    warning: Boolean = false,
    emoji: String = "✨",
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        values.forEach { value ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = if (warning) 0.16f else 0.1f))
                    .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(emoji)
                Text(value, modifier = Modifier.weight(1f), color = if (warning) Color(0xFF4B88AF) else Color(0xFF2F658A))
            }
        }
    }
}

@Composable
private fun PlanInsightList(
    values: List<String>,
    accent: Color,
    emoji: String,
    warning: Boolean = false,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        values.forEachIndexed { index, value ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                Text(emoji)
                Text(value, modifier = Modifier.weight(1f), color = if (warning) Color(0xFF4B88AF) else Color(0xFF2F658A))
            }
            if (index < values.lastIndex) {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(accent.copy(alpha = 0.2f))
                )
            }
        }
    }
}

@Composable
private fun PlanTimelineSchedule(
    values: List<String>,
    progressValues: List<Float>,
    onDayClick: (Int) -> Unit,
) {
    val rows = remember(values) { parseWeeklyScheduleRows(values) }
    val weekDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            weekDays.forEachIndexed { index, day ->
                val active = rows.any { it.first.startsWith(day, ignoreCase = true) }
                Text(
                    day,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) Color(0x223B82F6) else Color(0x1427AE60))
                        .border(1.dp, if (active) Color(0x443B82F6) else Color.Transparent, RoundedCornerShape(8.dp))
                        .clickable(enabled = active) { onDayClick(index) }
                        .padding(vertical = 6.dp),
                    color = if (active) Color(0xFF2C4E7D) else Color(0xFF5E88A9),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
        rows.forEachIndexed { index, row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onDayClick(index) }
            ) {
                Text(scheduleEmoji(row.second))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(row.first, style = MaterialTheme.typography.labelLarge, color = Color(0xFF35608F))
                    Text(row.second, color = Color(0xFF3F6D8F))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0x1A3B82F6))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(
                                    (progressValues.getOrNull(index) ?: scheduleIntensity(row.second))
                                        .coerceIn(0.05f, 1f)
                                )
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xAA3B82F6))
                        )
                    }
                }
            }
            if (index < rows.lastIndex) {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color(0x22E86B3A))
                )
            }
        }
    }
}

@Composable
private fun GeminiPlanDigest(plan: String) {
    val sections = remember(plan) { parseGeminiPlanSections(plan) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        sections.forEach { section ->
            InfoCard {
                Text("${planSectionIcon(section.title)} ${section.title}", color = Color(0xFF2E628E), fontWeight = FontWeight.SemiBold)
                section.bullets.take(4).forEach { bullet ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                        Text("•", color = Color(0xFF4F83AC))
                        Text(bullet, modifier = Modifier.weight(1f), color = Color(0xFF355E79))
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanGuidanceBoard(dietTips: List<String>, safetyWarnings: List<String>) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("🥗 Nutrition", fontWeight = FontWeight.SemiBold, color = Color(0xFF2F8A56))
            dietTips.take(3).forEach { Text(it, color = Color(0xFF3A6A4E), style = MaterialTheme.typography.bodySmall) }
        }
        DividerBar()
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("⚠️ Safety", fontWeight = FontWeight.SemiBold, color = Color(0xFF2E628E))
            if (safetyWarnings.isEmpty()) {
                Text("No active safety warnings.", color = Color(0xFF4F7FA8), style = MaterialTheme.typography.bodySmall)
            } else {
                safetyWarnings.take(3).forEach { Text(it, color = Color(0xFF466E90), style = MaterialTheme.typography.bodySmall) }
            }
        }
    }
}

@Composable
private fun ExerciseFeedRow(exercise: Exercise, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(exercise.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFF2F668A))
            Text("${exercise.muscle} • ${exercise.difficulty} • ${exercise.equipment}", color = Color(0xFF5A87AA))
            Text("${exercise.calories} cal/session", color = Color(0xFF4FA26F))
        }
        OutlinedButton(onClick = onClick) { Text("Open") }
    }
    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Color(0x22E86B3A))
    )
}

@Composable
private fun ExerciseVisualRow(exercise: Exercise, onClick: () -> Unit) {
    val emoji = when {
        exercise.muscle.contains("Cardio", ignoreCase = true) -> "🏃"
        exercise.muscle.contains("core", ignoreCase = true) -> "🧱"
        exercise.muscle.contains("back", ignoreCase = true) -> "🦾"
        else -> "🏋️"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(emoji, style = MaterialTheme.typography.headlineSmall)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(exercise.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFF2F668A))
            Text("${exercise.muscle} • ${exercise.difficulty}", color = Color(0xFF5A87AA))
            Text("${exercise.calories} cal/session", color = Color(0xFF4FA26F))
        }
        OutlinedButton(onClick = onClick) { Text("Open") }
    }
    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Color(0x22E46A3A))
    )
}

@Composable
private fun ExerciseSnapshotRail(selectedExercise: Exercise, remainingSeconds: Int) {
    val cards = listOf(
        TodayKpi("🏷️", "Level", selectedExercise.difficulty, "Current exercise", GymOrange),
        TodayKpi("🔥", "Calories", "${selectedExercise.calories}", "per session", GymRed),
        TodayKpi("🧰", "Equipment", selectedExercise.equipment, "required gear", GymSteel),
        TodayKpi("⏱️", "Timer", "${remainingSeconds}s", "active set clock", GymAmber),
    )
    TodayOverviewRail(cards)
}

@Composable
private fun ExerciseAnalyticsPanel(selectedExercise: Exercise) {
    val trend = remember(selectedExercise.name) {
        listOf(42f, 58f, 65f, 72f, 78f, (selectedExercise.calories / 3f).coerceIn(40f, 90f))
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFFFF8F2))
            .border(1.dp, Color(0x22E86B3A), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("📈 Effort Trend", color = Color(0xFF2E628E), fontWeight = FontWeight.SemiBold)
        WeeklyLineChart(values = trend, lineColor = GymRed)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("💓 Intensity: ${(trend.last()).roundToInt()}%", color = Color(0xFF4F7FA8))
            Text("🎽 Focus: ${selectedExercise.muscle}", color = Color(0xFF4F7FA8))
        }
    }
}

@Composable
private fun ExerciseDetailPanel(selectedExercise: Exercise) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFF3F9FF))
            .border(1.dp, Color(0x223B82F6), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(selectedExercise.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color(0xFF2F4F6B))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            TagPill("🎯 ${selectedExercise.muscle}", Color(0xFFEAF3FF), Color(0xFF356795))
            TagPill("📈 ${selectedExercise.difficulty}", Color(0xFFEAFBF4), Color(0xFF2C7A56))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Text("🔥 ${selectedExercise.calories} cal", color = Color(0xFF3F6A86))
            Text("🧰 ${selectedExercise.equipment}", color = Color(0xFF3F6A86))
        }
    }
}

@Composable
private fun ExerciseCoachPanel(
    showMistakes: Boolean,
    onTabChange: (Boolean) -> Unit,
    formTips: List<String>,
    mistakeTips: List<String>,
) {
    val activeTips = if (showMistakes) mistakeTips else formTips
    val title = if (showMistakes) "⚠️ Common Mistakes" else "✅ Proper Form Coach"
    val subtitle = if (showMistakes) {
        "Avoid these to protect joints and keep your reps clean."
    } else {
        "Follow these cues for safer and more effective training."
    }
    val panelColor = if (showMistakes) Color(0xFFEFF7FF) else Color(0xFFEFFAF4)
    val borderColor = if (showMistakes) Color(0x224B90C9) else Color(0x223C9A70)
    val titleColor = if (showMistakes) Color(0xFF2F6796) else Color(0xFF2F8A5D)
    val trendValues = if (showMistakes) listOf(70f, 62f, 54f, 42f, 35f, 28f) else listOf(30f, 45f, 56f, 68f, 78f, 84f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.9f))
            .border(1.dp, Color(0x223B82F6), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(999.dp))
                .background(Color(0xFFF2F8FF))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val buttonShape = RoundedCornerShape(999.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(buttonShape)
                    .background(if (!showMistakes) Color.White else Color.Transparent)
                    .clickable { onTabChange(false) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("✅ Proper Form", color = if (!showMistakes) Color(0xFF2D8559) else Color(0xFF4E7EA8), fontWeight = FontWeight.SemiBold)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(buttonShape)
                    .background(if (showMistakes) Color.White else Color.Transparent)
                    .clickable { onTabChange(true) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("⚠️ Mistakes", color = if (showMistakes) Color(0xFF2F6796) else Color(0xFF4E7EA8), fontWeight = FontWeight.SemiBold)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(panelColor)
                .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, color = titleColor, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Color(0xFF4E7EA8), style = MaterialTheme.typography.bodySmall)
            WeeklyLineChart(values = trendValues, lineColor = if (showMistakes) Color(0xFF4F97D1) else Color(0xFF4CAF78))
            activeTips.forEachIndexed { index, tip ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "${index + 1}",
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.95f))
                            .border(1.dp, borderColor, CircleShape)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        color = titleColor,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(tip, modifier = Modifier.weight(1f), color = Color(0xFF315E83))
                }
            }
        }
    }
}

@Composable
private fun ExerciseGuideRows(values: List<String>, emoji: String, warning: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        values.forEachIndexed { index, value ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(emoji)
                Text(
                    value,
                    modifier = Modifier.weight(1f),
                    color = if (warning) Color(0xFF4E7794) else Color(0xFF355D79)
                )
            }
            if (index < values.lastIndex) {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(if (warning) Color(0x224FA9D9) else Color(0x223B82F6))
                )
            }
        }
    }
}

@Composable
private fun ExerciseGuidedCards(
    title: String,
    values: List<String>,
    warning: Boolean,
) {
    val cardBg = if (warning) Color(0xFFF3F8FF) else Color(0xFFEFFFF7)
    val border = if (warning) Color(0x224FA9D9) else Color(0x2227AE60)
    val titleColor = if (warning) Color(0xFF356D96) else Color(0xFF2F8A56)
    val icon = if (warning) "🛡️" else "✅"

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(icon)
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = titleColor)
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(end = 4.dp)) {
            items(values.size) { index ->
                Column(
                    modifier = Modifier
                        .width(250.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(cardBg)
                        .border(1.dp, border, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        if (warning) "Issue ${index + 1}" else "Step ${index + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        color = titleColor
                    )
                    Text(values[index], color = Color(0xFF2F658A))
                }
            }
        }
    }
}

private fun scheduleEmoji(text: String): String = when {
    text.contains("rest", ignoreCase = true) || text.contains("recovery", ignoreCase = true) -> "🧘"
    text.contains("cardio", ignoreCase = true) || text.contains("walk", ignoreCase = true) || text.contains("cycle", ignoreCase = true) -> "🏃"
    text.contains("mobility", ignoreCase = true) || text.contains("stretch", ignoreCase = true) -> "🤸"
    else -> "🏋️"
}

private fun planSectionIcon(title: String): String = when {
    title.contains("focus", ignoreCase = true) -> "🎯"
    title.contains("schedule", ignoreCase = true) -> "🗓️"
    title.contains("exercise", ignoreCase = true) -> "🏋️"
    title.contains("diet", ignoreCase = true) -> "🥗"
    title.contains("safety", ignoreCase = true) -> "⚠️"
    title.contains("form", ignoreCase = true) -> "🧠"
    else -> "📌"
}

private fun scheduleIntensity(text: String): Float = when {
    text.contains("rest", ignoreCase = true) || text.contains("recovery", ignoreCase = true) -> 0.22f
    text.contains("walk", ignoreCase = true) || text.contains("mobility", ignoreCase = true) -> 0.4f
    text.contains("cardio", ignoreCase = true) || text.contains("cycle", ignoreCase = true) -> 0.65f
    text.contains("repeat", ignoreCase = true) || text.contains("workout", ignoreCase = true) -> 0.8f
    else -> 0.55f
}

private fun exerciseCardEmoji(exercise: Exercise): String = when {
    exercise.muscle.contains("cardio", ignoreCase = true) -> "🏃"
    exercise.muscle.contains("posture", ignoreCase = true) || exercise.muscle.contains("mobility", ignoreCase = true) -> "🧘"
    exercise.muscle.contains("core", ignoreCase = true) -> "🧱"
    exercise.muscle.contains("back", ignoreCase = true) -> "🦾"
    else -> "🏋️"
}

@Composable
private fun BulletCardSection(
    title: String,
    values: List<String>,
    accent: Color,
    warning: Boolean = false,
) {
    InfoCard(
        colors = CardDefaults.cardColors(
            containerColor = if (warning) Color(0xFF3A1E2B) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f)
        )
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        values.forEach { value ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Text(value, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun TagPill(label: String, container: Color, textColor: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(container)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(label, color = textColor, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AnimatedPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    pulse: Boolean = false,
) {
    val pulseAnim = rememberInfiniteTransition(label = "btn-pulse").animateFloat(
        initialValue = 1f,
        targetValue = if (pulse) 1.03f else 1f,
        animationSpec = infiniteRepeatable(animation = tween(900, easing = LinearEasing)),
        label = "btn-scale"
    )

    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pulseAnim.value
                scaleY = pulseAnim.value
            }
    ) {
        Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF2E628E)
    )
}

@Composable
private fun ScreenSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF2E628E))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xCCFFFFFF))
                .border(1.dp, Color(0x24FC8A5C), RoundedCornerShape(14.dp))
                .padding(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
        }
    }
}

@Composable
private fun InfoCard(
    modifier: Modifier = Modifier,
    colors: CardColors = CardDefaults.cardColors(),
    content: @Composable ColumnScope.() -> Unit,
) {
    var shouldAnimate by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shouldAnimate = true }
    val alpha by animateFloatAsState(
        targetValue = if (shouldAnimate) 1f else 0.85f,
        animationSpec = tween(durationMillis = 450),
        label = "card-entry-alpha"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .graphicsLayer { this.alpha = alpha },
        colors = colors,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, PanelStroke),
        shape = RoundedCornerShape(16.dp)
    ) {
        val glow = rememberInfiniteTransition(label = "panel-glow").animateFloat(
            initialValue = 0f,
            targetValue = 340f,
            animationSpec = infiniteRepeatable(animation = tween(4800, easing = LinearEasing)),
            label = "panel-glow-shift"
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFFFFFFF).copy(alpha = 0.98f),
                            Color(0xFFFFFBF8).copy(alpha = 0.96f),
                            Color(0xFFFFF6EF).copy(alpha = 0.98f)
                        ),
                        start = Offset(glow.value, 0f),
                        end = Offset(glow.value + 320f, 320f)
                    )
                )
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
        }
    }
}

@Composable
private fun FormCard(content: @Composable ColumnScope.() -> Unit) {
    InfoCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
private fun DashboardInsightGrid(
    bmi: String,
    goal: String,
    planCount: Int,
    restTiming: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            InsightTile(title = "BMI Status", value = bmi, accent = GymRed, modifier = Modifier.weight(1f))
            InsightTile(title = "Primary Goal", value = goal, accent = GymSuccess, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            InsightTile(title = "Exercises", value = "$planCount in plan", accent = GymAmber, modifier = Modifier.weight(1f))
            InsightTile(title = "Rest Window", value = restTiming, accent = GymSteel, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun TodayOverviewRail(items: List<TodayKpi>) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(end = 4.dp)) {
        items(items) { item ->
            Box(
                modifier = Modifier
                    .width(180.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFFFF8F2))
                    .border(width = 1.dp, color = item.tone.copy(alpha = 0.42f), shape = RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${item.emoji}  ${item.title}", color = Color(0xFF2F668A), fontWeight = FontWeight.SemiBold)
                    Text(item.value, color = Color(0xFF2E628E), style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    Text(item.hint, color = Color(0xFF5A87AA), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun TodayStatusStrip(warningCount: Int, restTiming: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFFFF4EB))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        val warningText = if (warningCount > 0) "⚠️ $warningCount safety alerts" else "✅ No safety alerts"
        Text(warningText, color = if (warningCount > 0) Color(0xFF4B88AF) else Color(0xFF2F8A56), fontWeight = FontWeight.SemiBold)
        Text("🛌 $restTiming", color = Color(0xFF4F7FA8))
    }
}

@Composable
private fun InsightTile(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    InfoCard(
        modifier = modifier.height(116.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.94f))
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
        }
        Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2)
    }
}

@Composable
private fun WeeklyLineChart(values: List<Float>, lineColor: Color) {
    val animatedScale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(900),
        label = "weekly-chart-reveal"
    )
    val maxValue = values.maxOrNull()?.coerceAtLeast(1f) ?: 1f
    val minValue = values.minOrNull() ?: 0f
    val range = (maxValue - minValue).coerceAtLeast(1f)
    val guideColor = MaterialTheme.colorScheme.outlineVariant
    val pointFill = MaterialTheme.colorScheme.surface

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(170.dp)
    ) {
        val leftPad = 20.dp.toPx()
        val rightPad = 12.dp.toPx()
        val topPad = 18.dp.toPx()
        val bottomPad = 26.dp.toPx()
        val chartWidth = size.width - leftPad - rightPad
        val chartHeight = size.height - topPad - bottomPad

        (0..3).forEach { index ->
            val y = topPad + chartHeight * (index / 3f)
            drawLine(
                color = guideColor,
                start = Offset(leftPad, y),
                end = Offset(size.width - rightPad, y),
                strokeWidth = 1.2.dp.toPx()
            )
        }

        val points = values.mapIndexed { index, value ->
            val x = leftPad + (chartWidth * index / (values.lastIndex.coerceAtLeast(1)))
            val normalized = (value - minValue) / range
            val y = topPad + chartHeight * (1f - normalized * animatedScale)
            Offset(x, y)
        }

        if (points.size > 1) {
            val path = Path().apply {
                moveTo(points.first().x, points.first().y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 3.4.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        points.forEach { point ->
            drawCircle(color = pointFill, radius = 6.dp.toPx(), center = point)
            drawCircle(color = lineColor, radius = 4.dp.toPx(), center = point)
        }
    }
}

@Composable
private fun DonutProgressChart(
    progress: Float,
    centerText: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(800),
        label = "donut-progress"
    )
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = maxWidth.toPx() * 0.13f
            val diameter = size.minDimension - stroke
            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
            val arcSize = Size(diameter, diameter)

            drawArc(
                color = accent.copy(alpha = 0.18f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )

            drawArc(
                color = accent,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(centerText, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("${(animatedProgress * 100).roundToInt()}%", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun RotatingQuoteCard(title: String, quotes: List<String>) {
    var quoteIndex by rememberSaveable(title) { mutableIntStateOf(0) }
    LaunchedEffect(title, quotes) {
        while (true) {
            delay(3200)
            if (quotes.isNotEmpty()) {
                quoteIndex = (quoteIndex + 1) % quotes.size
            }
        }
    }

    InfoCard(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f))) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
        if (quotes.isNotEmpty()) {
            Crossfade(targetState = quoteIndex, label = "quote-rotate") { index ->
                Text("\"${quotes[index]}\"", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun PieMixChart(
    slices: List<PieSlice>,
    modifier: Modifier = Modifier,
) {
    val total = slices.sumOf { it.value.toDouble() }.toFloat().coerceAtLeast(1f)
    val animatedFill by animateFloatAsState(targetValue = 1f, animationSpec = tween(900), label = "pie-fill")
    val holeColor = MaterialTheme.colorScheme.surface

    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .padding(6.dp)
    ) {
        var startAngle = -90f
        slices.forEach { slice ->
            val sweep = 360f * (slice.value / total) * animatedFill
            drawArc(
                color = slice.color,
                startAngle = startAngle,
                sweepAngle = sweep,
                useCenter = true
            )
            startAngle += 360f * (slice.value / total)
        }

        drawCircle(
            color = holeColor,
            radius = size.minDimension * 0.27f
        )
    }
}

@Composable
private fun LegendDot(text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ReminderComposer(onAddReminder: (String, String) -> Unit) {
    var title by rememberSaveable { mutableStateOf("") }
    var time by rememberSaveable { mutableStateOf("") }
    InfoCard {
        Text("Add Reminder", fontWeight = FontWeight.SemiBold, color = Color(0xFF2F668A))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            ProfileField(
                label = "Reminder title",
                value = title,
                modifier = Modifier.weight(1f),
                onValueChange = { title = it }
            )
            ProfileField(
                label = "Time",
                value = time,
                modifier = Modifier.weight(1f),
                onValueChange = { time = it }
            )
        }
        OutlinedButton(
            onClick = {
                onAddReminder(title, time)
                if (title.isNotBlank() && time.isNotBlank()) {
                    title = ""
                    time = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Add Custom Reminder")
        }
    }
}

@Composable
private fun ReminderList(
    reminders: List<Reminder>,
    hiddenReminderIds: List<String>,
    onDone: (Reminder) -> Unit,
) {
    val visibleReminders = reminders.filterNot { hiddenReminderIds.contains(it.id) }

    if (visibleReminders.isEmpty()) {
        InfoCard {
            Text("All reminders are done for now.", fontWeight = FontWeight.SemiBold)
            Text("Reset tracking to bring them back.")
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        visibleReminders.forEach { reminder ->
            InfoCard(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(reminder.title, fontWeight = FontWeight.Bold)
                        Text("Time: ${reminder.time} | Alert: ${reminder.notifyTime}")
                    }
                    Button(onClick = { onDone(reminder) }) {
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
private fun StravaListSection(
    values: List<String>,
    warning: Boolean = false,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        values.forEachIndexed { index, value ->
            Text(
                value,
                color = if (warning) Color(0xFF4B88AF) else Color(0xFF2F658A),
                modifier = Modifier.fillMaxWidth()
            )
            if (index < values.lastIndex) {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color(0x22E86B3A))
                )
            }
        }
    }
}

@Composable
private fun HorizontalStatText(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color(0xFF5A87AA))
        Text(value, color = Color(0xFF2F668A), fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun DividerBar() {
    Spacer(
        modifier = Modifier
            .width(1.dp)
            .height(36.dp)
            .background(Color(0x22E46A3A))
    )
}

@Composable
private fun CelebrationBanner(message: String, gifName: String) {
    InfoCard(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        GifAsset(gifName = gifName, contentDescription = message)
        Text(message, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
        Text(
            "Small steps build strong results. Keep going.",
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
        )
    }
}

@Composable
private fun GifAsset(gifName: String, contentDescription: String) {
    val context = LocalContext.current
    val resourceId = remember(gifName) {
        context.resources.getIdentifier(gifName, "drawable", context.packageName)
    }
    if (resourceId != 0) {
        AsyncImage(
            model = resourceId,
            contentDescription = contentDescription,
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .clip(RoundedCornerShape(14.dp)),
            contentScale = ContentScale.Crop
        )
    } else {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text("Add $gifName.gif in drawable", color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
    }
}

@Composable
private fun WeeklyScheduleTable(values: List<String>) {
    SectionTitle("Weekly Schedule")
    val rows = remember(values) { parseWeeklyScheduleRows(values) }
    InfoCard {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text("Day", modifier = Modifier.weight(0.28f), fontWeight = FontWeight.Bold)
            Text("Workout Plan", modifier = Modifier.weight(0.72f), fontWeight = FontWeight.Bold)
        }
        rows.forEachIndexed { index, row ->
            if (index > 0) {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(row.first, modifier = Modifier.weight(0.28f), fontWeight = FontWeight.SemiBold)
                Text(row.second, modifier = Modifier.weight(0.72f))
            }
        }
    }
}

@Composable
private fun GeminiPlanSectionList(plan: String) {
    val sections = remember(plan) { parseGeminiPlanSections(plan) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        sections.forEach { section ->
            InfoCard(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                Text(section.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                section.bullets.forEach { bullet ->
                    Text("• $bullet", color = MaterialTheme.colorScheme.onTertiaryContainer)
                }
            }
        }
    }
}

@Composable
private fun ExerciseSelectionGrid(
    items: List<Exercise>,
    selectedName: String,
    onExerciseSelected: (String) -> Unit,
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(end = 4.dp)
    ) {
        items(items) { exercise ->
            val selected = selectedName == exercise.name
            val bg = if (selected) Color(0xFFFFF2EA) else Color(0xFFF7F7F8)
            val border = if (selected) Color(0x4DE86B3A) else Color(0x1F8E939B)
            val titleColor = if (selected) Color(0xFF8A3A1C) else Color(0xFF3B2418)
            val metaColor = if (selected) Color(0xFFA44E2B) else Color(0xFF7D6A60)

            Column(
                modifier = Modifier
                    .width(168.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bg)
                    .border(1.dp, border, RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(exerciseCardEmoji(exercise), style = MaterialTheme.typography.titleMedium)
                    Text(exercise.difficulty, style = MaterialTheme.typography.labelSmall, color = metaColor)
                }
                Spacer(Modifier.height(6.dp))
                Text(exercise.name, maxLines = 1, overflow = TextOverflow.Ellipsis, color = titleColor, fontWeight = FontWeight.SemiBold)
                Text(exercise.muscle, maxLines = 1, overflow = TextOverflow.Ellipsis, color = metaColor, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { onExerciseSelected(exercise.name) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (selected) "Selected" else "Open")
                }
            }
        }
    }
}

@Composable
private fun DropdownSelectionField(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true }
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("$label: ${selected.ifBlank { "Select" }}", color = Color(0xFF2F668A))
            Text("▼", color = Color(0xFF5A87AA))
        }
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color(0x223B82F6))
                .align(Alignment.BottomStart)
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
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
    TextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
            focusedIndicatorColor = Color(0xFF3B82F6),
            unfocusedIndicatorColor = Color(0x223B82F6)
        )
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

@Composable
private fun ProfileProgressPanel(
    completion: Float,
    completedRequiredCount: Int,
    totalRequiredCount: Int,
    missingFields: List<String>,
    saveMessage: String,
) {
    InfoCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(modifier = Modifier.size(84.dp)) {
                DonutProgressChart(
                    progress = completion,
                    centerText = "${(completion * 100).roundToInt()}%",
                    accent = GymRed,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Required fields: $completedRequiredCount/$totalRequiredCount", color = Color(0xFF2F668A), fontWeight = FontWeight.SemiBold)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0x153B82F6))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(completion.coerceIn(0f, 1f))
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFF3B82F6))
                    )
                }
                Text(
                    if (missingFields.isEmpty()) "All required profile fields are complete." else "Missing: ${missingFields.joinToString(", ")}",
                    color = Color(0xFF4D7AA5),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(saveMessage, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
    }
}

private fun workoutGoalTargetFor(profile: UserProfile): Int = when (profile.activityLevel) {
    "Low" -> 3
    "Moderate" -> 4
    "Active" -> 5
    "Athlete" -> 6
    else -> 4
}

private fun hydrationGoalGlassesFor(profile: UserProfile): Int {
    val liters = profile.waterIntakeLiters.toFloatOrNull()
    return if (liters != null) {
        (liters * 4f).roundToInt().coerceIn(6, 14)
    } else {
        8
    }
}

private fun remindersForProfile(profile: UserProfile, recommendation: Recommendation): List<Reminder> {
    val firstPlan = recommendation.weeklySchedule.firstOrNull()?.substringAfter(":")?.trim().orEmpty()
    val hydrationTime = when {
        profile.activityLevel == "Athlete" -> "6:30 AM"
        profile.activityLevel == "Active" -> "7:00 AM"
        else -> "7:30 AM"
    }
    val workoutTime = when (profile.fitnessGoal) {
        "Weight loss", "Fat burning" -> "6:30 PM"
        "Muscle gain", "Strength" -> "7:00 PM"
        else -> "6:00 PM"
    }
    val stressReminder = if (profile.stressLevel == "High") {
        Reminder("breath", "Breathing reset", "1:00 PM", "5 min before")
    } else null
    val postureReminder = if (profile.sittingJob) {
        Reminder("posture", "Posture + mobility break", "4:00 PM", "10 min before")
    } else null

    return buildList {
        add(Reminder("water", "Hydration goal (${hydrationGoalGlassesFor(profile)} glasses)", hydrationTime, "15 min before"))
        add(Reminder("workout", "Today's workout (${profile.fitnessGoal})", workoutTime, "20 min before"))
        add(Reminder("sleep", "Sleep target (${profile.sleepHours.ifBlank { "7-8" }} hrs)", "9:30 PM", "15 min before"))
        if (firstPlan.isNotBlank()) {
            add(Reminder("plan", "Today's focus: $firstPlan", "8:30 AM", "10 min before"))
        }
        if (recommendation.safetyWarnings.isNotEmpty()) {
            add(Reminder("safety", "Safety check before session", "6:00 PM", "15 min before"))
        }
        stressReminder?.let { add(it) }
        postureReminder?.let { add(it) }
    }
}

@Composable
private fun LifestyleSwitchRow(
    label: String,
    hint: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = Color(0xFF2F668A), fontWeight = FontWeight.SemiBold)
            Text(hint, color = Color(0xFF5A87AA), style = MaterialTheme.typography.bodySmall)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

private fun oneDecimal(value: Double): String = if (value == 0.0) "--" else String.format("%.1f", value)

private fun parseWeeklyScheduleRows(values: List<String>): List<Pair<String, String>> =
    values.mapIndexed { index, line ->
        val parts = line.split(":", limit = 2)
        if (parts.size == 2) parts[0].trim() to parts[1].trim() else "Day ${index + 1}" to line.trim()
    }

private val geminiPlanHeadings = listOf(
    "Focus Areas",
    "Weekly Schedule",
    "Recommended Exercises",
    "Diet Suggestions",
    "Safety Warnings",
    "Exercise Form Tips"
)

private fun parseGeminiPlanSections(plan: String): List<PlanSectionData> {
    val sections = mutableListOf<PlanSectionData>()
    var currentTitle: String? = null
    val currentBullets = mutableListOf<String>()

    fun flush() {
        val title = currentTitle ?: return
        sections.add(
            PlanSectionData(
                title = title,
                bullets = currentBullets.map { it.trim() }.filter { it.isNotBlank() }
            )
        )
        currentBullets.clear()
    }

    plan.lineSequence().forEach { rawLine ->
        val line = rawLine.trim()
        if (line.isBlank()) return@forEach

        val normalized = line
            .replace(Regex("^\\d+[.)]\\s*"), "")
            .removeSuffix(":")
            .trim()

        val heading = geminiPlanHeadings.firstOrNull { it.equals(normalized, ignoreCase = true) }
        if (heading != null) {
            flush()
            currentTitle = heading
        } else {
            val bullet = line
                .replace(Regex("^[-*•]\\s*"), "")
                .replace(Regex("^\\d+[.)]\\s*"), "")
                .trim()
            currentBullets.add(bullet)
        }
    }
    flush()

    if (sections.isNotEmpty()) return sections

    val fallbackBullets = plan
        .lineSequence()
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .map {
            it.replace(Regex("^[-*•]\\s*"), "")
                .replace(Regex("^\\d+[.)]\\s*"), "")
                .trim()
        }
        .toList()

    return listOf(PlanSectionData("AI Trainer Plan", fallbackBullets))
}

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

private val progressMotivationMessages = listOf(
    "Your body loves consistency more than intensity.",
    "You are building a healthier routine one check-in at a time.",
    "Today’s effort is tomorrow’s strength."
)

private val goalMotivationMessages = listOf(
    "You finished strong and your discipline is showing.",
    "Healthy habits are becoming your identity.",
    "You just gave your future self a great gift."
)

private val timerMotivationMessages = listOf(
    "Clean reps and steady breathing always win.",
    "Form first, speed second. You nailed it.",
    "Strong work. Recover, hydrate, and go again."
)

private val gymMotivationQuotes = listOf(
    "Discipline is heavy, regret is heavier.",
    "A strong body is built on ordinary days done well.",
    "You do not need perfect workouts, only repeated ones.",
    "Progress is quiet until one day everyone notices."
)

private val gymFunnyQuotes = listOf(
    "I lift because adulting has no cheat codes.",
    "Burpees are proof that names can be misleading.",
    "Sweat is just your body high-fiving itself.",
    "My cardio is chasing the shaker bottle I dropped."
)

@Preview(showBackground = true)
@Composable
private fun GymTrackPreview() {
    GymTrackTheme {
        GymTrackApp()
    }
}
