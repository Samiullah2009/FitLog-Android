package com.pacelog.fitness.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pacelog.fitness.data.DistanceUnit
import com.pacelog.fitness.data.DurationUnit
import com.pacelog.fitness.data.GymExerciseEntry
import com.pacelog.fitness.data.GymExerciseType
import com.pacelog.fitness.data.GymMeasurementType
import com.pacelog.fitness.data.OutdoorActivityEntry
import com.pacelog.fitness.data.OutdoorActivityType
import com.pacelog.fitness.data.UserProfileEntity
import com.pacelog.fitness.data.WorkoutEntity
import com.pacelog.fitness.data.migrateLegacyWorkout
import com.pacelog.fitness.domain.FitnessCalculations
import com.pacelog.fitness.ui.components.FitLogIcons
import com.pacelog.fitness.ui.components.GlassCard
import com.pacelog.fitness.ui.components.SectionHeader
import com.pacelog.fitness.ui.theme.FitColors
import com.pacelog.fitness.ui.theme.LocalGlassPalette
import com.pacelog.fitness.ui.theme.LocalIsDarkTheme
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

private enum class LoggerSectionFilter(val label: String) {
    ALL("All Sessions"),
    OUTDOOR("Outdoor"),
    GYM("Gym")
}

private enum class CatalogCategory(val label: String) {
    ALL("All"),
    PUSH("Push"),
    CORE("Core & Holds"),
    HANG_PULL("Hang & Pull"),
    LOWER("Lower Body")
}

private data class CatalogPreset(
    val id: String,
    val type: GymExerciseType,
    val category: CatalogCategory,
    val name: String,
    val subtitle: String,
    val measurementType: GymMeasurementType,
    val defaultSets: List<Int>
)

private val GYM_CATALOG = listOf(
    CatalogPreset("inclined_pushups", GymExerciseType.INCLINED_PUSHUPS, CatalogCategory.PUSH, "Inclined Push-ups", "Upper chest & stamina", GymMeasurementType.REPS, listOf(12, 12, 10)),
    CatalogPreset("knee_pushups", GymExerciseType.KNEE_PUSHUPS, CatalogCategory.PUSH, "Knee Push-ups", "Controlled press volume", GymMeasurementType.REPS, listOf(12, 10, 10)),
    CatalogPreset("standard_pushups", GymExerciseType.CUSTOM, CatalogCategory.PUSH, "Standard Push-ups", "Full bodyweight press", GymMeasurementType.REPS, listOf(15, 12, 10)),
    CatalogPreset("diamond_pushups", GymExerciseType.CUSTOM, CatalogCategory.PUSH, "Diamond Push-ups", "Tricep & inner chest", GymMeasurementType.REPS, listOf(10, 8, 8)),
    CatalogPreset("plank", GymExerciseType.PLANK, CatalogCategory.CORE, "Plank", "Isometric core brace", GymMeasurementType.DURATION_SECONDS, listOf(45, 45, 30)),
    CatalogPreset("side_plank", GymExerciseType.CUSTOM, CatalogCategory.CORE, "Side Plank", "Oblique & hip stability", GymMeasurementType.DURATION_SECONDS, listOf(30, 30)),
    CatalogPreset("hollow_hold", GymExerciseType.CUSTOM, CatalogCategory.CORE, "Hollow Body Hold", "Running posture brace", GymMeasurementType.DURATION_SECONDS, listOf(30, 30)),
    CatalogPreset("mountain_climbers", GymExerciseType.CUSTOM, CatalogCategory.CORE, "Mountain Climbers", "Core + hip drive", GymMeasurementType.REPS, listOf(20, 20, 20)),
    CatalogPreset("dead_hang_normal", GymExerciseType.DEAD_HANG_NORMAL, CatalogCategory.HANG_PULL, "Dead Hang — Normal Grip", "Grip endurance & shoulder", GymMeasurementType.DURATION_SECONDS, listOf(25, 25, 20)),
    CatalogPreset("dead_hang_wide", GymExerciseType.DEAD_HANG_WIDE, CatalogCategory.HANG_PULL, "Dead Hang — Wide Grip", "Lat stretch & forearm", GymMeasurementType.DURATION_SECONDS, listOf(20, 20)),
    CatalogPreset("pull_ups", GymExerciseType.CUSTOM, CatalogCategory.HANG_PULL, "Pull-ups", "Vertical upper pull", GymMeasurementType.REPS, listOf(6, 5, 5)),
    CatalogPreset("inverted_rows", GymExerciseType.CUSTOM, CatalogCategory.HANG_PULL, "Inverted Rows", "Upper back & posture", GymMeasurementType.REPS, listOf(10, 10, 10)),
    CatalogPreset("squats", GymExerciseType.CUSTOM, CatalogCategory.LOWER, "Bodyweight Squats", "Quad & glute strength", GymMeasurementType.REPS, listOf(20, 20, 15)),
    CatalogPreset("lunges", GymExerciseType.CUSTOM, CatalogCategory.LOWER, "Walking Lunges", "Single-leg stride power", GymMeasurementType.REPS, listOf(16, 16)),
    CatalogPreset("calf_raises", GymExerciseType.CUSTOM, CatalogCategory.LOWER, "Standing Calf Raises", "Achilles & ankle stiffness", GymMeasurementType.REPS, listOf(25, 25, 20)),
    CatalogPreset("glute_bridges", GymExerciseType.CUSTOM, CatalogCategory.LOWER, "Glute Bridges", "Posterior chain drive", GymMeasurementType.REPS, listOf(15, 15, 15))
)

private fun sanitizeDecimalInput(raw: String): String {
    val normalized = raw.replace(',', '.')
    val sb = StringBuilder()
    var seenDot = false
    for (ch in normalized) {
        if (ch.isDigit()) {
            sb.append(ch)
        } else if (ch == '.' && !seenDot) {
            seenDot = true
            if (sb.isEmpty()) sb.append('0')
            sb.append('.')
        }
    }
    return sb.toString()
}

private fun formatInitialDecimal(value: Double): String {
    if (!value.isFinite() || value <= 0.0) return ""
    return FitnessCalculations.formatCompactNumber(value, 4)
}

private fun formatPrettyDate(dateStr: String): String {
    return runCatching {
        LocalDate.parse(dateStr).format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.US))
    }.getOrDefault(dateStr)
}

@Composable
fun WorkoutLoggerScreen(
    existing: WorkoutEntity?,
    isDay1Setup: Boolean,
    isMissedDay: Boolean,
    nextDayNumber: Int,
    allWorkouts: List<WorkoutEntity> = emptyList(),
    weightKg: Double = 70.0,
    onSave: (WorkoutEntity, onError: (String) -> Unit) -> Unit,
    onSwitchToWorkout: ((String) -> Unit)? = null,
    onCancel: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val glass = LocalGlassPalette.current
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    val todayStr = remember(today) { today.toString() }
    val yesterdayStr = remember(today) { today.minusDays(1).toString() }
    val twoDaysAgoStr = remember(today) { today.minusDays(2).toString() }

    val migratedExisting = remember(existing) { existing?.let { migrateLegacyWorkout(it) } }
    val recordKey = migratedExisting?.id ?: "new_${isDay1Setup}_${isMissedDay}"

    var date by remember(recordKey) {
        val initial = when {
            migratedExisting != null -> migratedExisting.date
            isMissedDay -> yesterdayStr
            else -> todayStr
        }
        mutableStateOf(initial)
    }

    val outdoorEntries = remember(recordKey) {
        mutableStateListOf<OutdoorActivityEntry>().apply {
            if (migratedExisting != null) addAll(migratedExisting.outdoorActivities)
        }
    }
    val gymEntries = remember(recordKey) {
        mutableStateListOf<GymExerciseEntry>().apply {
            if (migratedExisting != null) addAll(migratedExisting.gymExercises)
        }
    }

    var sessionFilter by remember(recordKey) { mutableStateOf(LoggerSectionFilter.ALL) }
    var showCatalog by remember(recordKey) { mutableStateOf(false) }
    var catalogCategory by remember(recordKey) { mutableStateOf(CatalogCategory.ALL) }
    var catalogSearch by remember(recordKey) { mutableStateOf("") }
    var collapsedGymIds by remember(recordKey) { mutableStateOf(setOf<String>()) }
    var errorMsg by remember(recordKey) { mutableStateOf("") }

    val sortedHistory = remember(allWorkouts) { allWorkouts.sortedByDescending { it.date } }
    val latestWorkout = remember(sortedHistory, migratedExisting?.id) {
        sortedHistory.firstOrNull { it.id != migratedExisting?.id }
    }

    // Check chronological Day # and date collision
    val collidingWorkout = remember(allWorkouts, date, migratedExisting?.id) {
        allWorkouts.find { it.date == date && it.id != migratedExisting?.id }
    }
    val computedDayNumber = remember(allWorkouts, date, migratedExisting, nextDayNumber) {
        if (migratedExisting != null) {
            val othersBefore = allWorkouts.count { it.id != migratedExisting.id && it.date < date }
            othersBefore + 1
        } else if (allWorkouts.isEmpty()) {
            1
        } else {
            val before = allWorkouts.count { it.date < date }
            if (before == 0 && allWorkouts.isNotEmpty() && date > allWorkouts.maxOf { it.date }) nextDayNumber
            else before + 1
        }
    }

    val liveTotals = remember(outdoorEntries.toList(), gymEntries.toList(), date, weightKg, computedDayNumber) {
        val draft = WorkoutEntity(
            id = migratedExisting?.id ?: "draft",
            profileId = migratedExisting?.profileId ?: UserProfileEntity.DEFAULT_PROFILE_ID,
            dayNumber = computedDayNumber,
            date = date,
            outdoorActivities = outdoorEntries.toList(),
            gymExercises = gymEntries.toList(),
            createdAt = "",
            updatedAt = ""
        )
        FitnessCalculations.computeDayTotals(draft, weightKg)
    }

    val filteredCatalog = remember(catalogCategory, catalogSearch) {
        val q = catalogSearch.trim().lowercase()
        GYM_CATALOG.filter { preset ->
            (catalogCategory == CatalogCategory.ALL || preset.category == catalogCategory) &&
                (q.isEmpty() || preset.name.lowercase().contains(q) || preset.subtitle.lowercase().contains(q))
        }
    }

    fun openCalendarPicker() {
        val parsed = runCatching { LocalDate.parse(date) }.getOrElse { today }
        val dialog = DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                date = LocalDate.of(year, month + 1, dayOfMonth).toString()
            },
            parsed.year,
            parsed.monthValue - 1,
            parsed.dayOfMonth
        )
        dialog.datePicker.maxDate = System.currentTimeMillis()
        dialog.show()
    }

    fun addPresetExercise(preset: CatalogPreset) {
        gymEntries.add(
            GymExerciseEntry(
                id = UUID.randomUUID().toString(),
                type = preset.type,
                name = preset.name,
                measurementType = preset.measurementType,
                sets = preset.defaultSets
            )
        )
    }

    fun applyQuickTemplate(templateType: String) {
        when (templateType) {
            "copy_last" -> {
                val src = latestWorkout?.let { migrateLegacyWorkout(it) } ?: return
                outdoorEntries.clear()
                outdoorEntries.addAll(src.outdoorActivities.map { it.copy(id = UUID.randomUUID().toString()) })
                gymEntries.clear()
                gymEntries.addAll(src.gymExercises.map { it.copy(id = UUID.randomUUID().toString()) })
            }
            "run_core" -> {
                outdoorEntries.add(
                    OutdoorActivityEntry(
                        id = UUID.randomUUID().toString(),
                        type = OutdoorActivityType.RUNNING,
                        distanceMeters = 1600.0,
                        durationMinutes = 8.0,
                        distanceUnit = DistanceUnit.M,
                        durationUnit = DurationUnit.MIN
                    )
                )
                gymEntries.add(
                    GymExerciseEntry(
                        id = UUID.randomUUID().toString(),
                        type = GymExerciseType.PLANK,
                        name = "Plank",
                        measurementType = GymMeasurementType.DURATION_SECONDS,
                        sets = listOf(45, 45, 30)
                    )
                )
                gymEntries.add(
                    GymExerciseEntry(
                        id = UUID.randomUUID().toString(),
                        type = GymExerciseType.INCLINED_PUSHUPS,
                        name = "Inclined Push-ups",
                        measurementType = GymMeasurementType.REPS,
                        sets = listOf(12, 12, 10)
                    )
                )
            }
            "walk_hang" -> {
                outdoorEntries.add(
                    OutdoorActivityEntry(
                        id = UUID.randomUUID().toString(),
                        type = OutdoorActivityType.WALKING,
                        distanceMeters = 2000.0,
                        durationMinutes = 22.0,
                        distanceUnit = DistanceUnit.M,
                        durationUnit = DurationUnit.MIN
                    )
                )
                gymEntries.add(
                    GymExerciseEntry(
                        id = UUID.randomUUID().toString(),
                        type = GymExerciseType.DEAD_HANG_NORMAL,
                        name = "Dead Hang — Normal Grip",
                        measurementType = GymMeasurementType.DURATION_SECONDS,
                        sets = listOf(30, 30)
                    )
                )
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header Row
        item(key = "top_bar", contentType = "top_bar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = glass.innerWellBg,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.clickable(onClick = onCancel)
                ) {
                    Text(
                        "← Back",
                        style = MaterialTheme.typography.labelLarge,
                        color = glass.accentColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        when {
                            migratedExisting != null -> "Edit Day $computedDayNumber"
                            isDay1Setup -> "Day 1 Studio"
                            else -> "Day $computedDayNumber Studio"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        formatPrettyDate(date),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isDark) FitColors.AmberSoftDark else FitColors.AmberSoft,
                    border = BorderStroke(1.dp, FitColors.AmberGym.copy(alpha = 0.45f))
                ) {
                    Text(
                        "${liveTotals.totalCalories.minKcal}–${liveTotals.totalCalories.maxKcal} kcal",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = FitColors.AmberGym,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // STEP 1 · DAY & DATE STUDIO
        item(key = "day_studio", contentType = "day_studio") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader("01 · Day & Date Studio", trailing = "Day $computedDayNumber")

                GlassCard(contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            Triple("Today", todayStr, todayStr.substring(5)),
                            Triple("Yesterday", yesterdayStr, yesterdayStr.substring(5)),
                            Triple("-2 Days", twoDaysAgoStr, twoDaysAgoStr.substring(5))
                        ).forEach { (label, dStr, sub) ->
                            val sel = date == dStr
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (sel) glass.accentSoftBg else glass.innerWellBg,
                                border = BorderStroke(
                                    if (sel) 1.5.dp else 1.dp,
                                    if (sel) glass.accentColor else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { date = dStr }
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (sel) glass.accentColor else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                    Text(
                                        sub,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = glass.innerWellBg,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.clickable { openCalendarPicker() }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = FitLogIcons.Schedule,
                                    contentDescription = "Calendar",
                                    tint = glass.accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    "Pick",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = glass.accentColor
                                )
                            }
                        }
                    }

                    // Collision Warning Banner
                    if (collidingWorkout != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDark) FitColors.AmberSoftDark else FitColors.AmberSoft,
                            border = BorderStroke(1.dp, FitColors.AmberGym)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Day ${collidingWorkout.dayNumber} already exists on $date",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = FitColors.AmberGym
                                    )
                                    Text(
                                        "Choose another date or jump directly to edit it.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (onSwitchToWorkout != null) {
                                    TextButton(
                                        onClick = { onSwitchToWorkout(collidingWorkout.id) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            "Edit Day ${collidingWorkout.dayNumber} →",
                                            fontWeight = FontWeight.Bold,
                                            color = FitColors.AmberGym,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                    // 1-Tap Quick-Start Templates
                    Text(
                        "Quick-Start Templates",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (latestWorkout != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = glass.accentSoftBg,
                                border = BorderStroke(1.dp, glass.accentColor.copy(alpha = 0.5f)),
                                modifier = Modifier.clickable { applyQuickTemplate("copy_last") }
                            ) {
                                Text(
                                    "Copy Day ${latestWorkout.dayNumber}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = glass.accentColor,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isDark) FitColors.BlueSoftDark else FitColors.BlueSoft,
                            border = BorderStroke(1.dp, FitColors.BlueOutdoor.copy(alpha = 0.45f)),
                            modifier = Modifier.clickable { applyQuickTemplate("run_core") }
                        ) {
                            Text(
                                "+ 1.6km Run & Core",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = FitColors.BlueOutdoor,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isDark) FitColors.AmberSoftDark else FitColors.AmberSoft,
                            border = BorderStroke(1.dp, FitColors.AmberGym.copy(alpha = 0.45f)),
                            modifier = Modifier.clickable { applyQuickTemplate("walk_hang") }
                        ) {
                            Text(
                                "+ Walk & Dead Hang",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = FitColors.AmberGym,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }

        // Session Focus Filter Tabs
        item(key = "session_filter", contentType = "filter") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple(LoggerSectionFilter.ALL, "All Sessions", "${outdoorEntries.size + gymEntries.size}"),
                    Triple(LoggerSectionFilter.OUTDOOR, "Outdoor", "${outdoorEntries.size}"),
                    Triple(LoggerSectionFilter.GYM, "Gym", "${gymEntries.size}")
                ).forEach { (tab, title, badge) ->
                    val sel = sessionFilter == tab
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (sel) glass.accentSoftBg else glass.innerWellBg,
                        border = BorderStroke(if (sel) 1.5.dp else 1.dp, if (sel) glass.accentColor else MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { sessionFilter = tab }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "$title ($badge)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (sel) glass.accentColor else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // STEP 2 · SESSION 1 — OUTDOOR STUDIO
        if (sessionFilter != LoggerSectionFilter.GYM) {
            item(key = "outdoor_header", contentType = "section_header") {
                SectionHeader(
                    title = "02 · Session 1 — Outdoor",
                    trailing = "${outdoorEntries.size} entries · ${liveTotals.outdoorCalories.format()}"
                )
            }

            itemsIndexed(
                outdoorEntries,
                key = { _, entry -> entry.id },
                contentType = { _, _ -> "outdoor_item" }
            ) { idx, entry ->
                OutdoorEntryCard(
                    idx = idx,
                    totalCount = outdoorEntries.size,
                    entry = entry,
                    weightKg = weightKg,
                    isDark = isDark,
                    onUpdate = { outdoorEntries[idx] = it },
                    onMoveUp = {
                        if (idx > 0) {
                            val moved = outdoorEntries.removeAt(idx)
                            outdoorEntries.add(idx - 1, moved)
                        }
                    },
                    onMoveDown = {
                        if (idx < outdoorEntries.lastIndex) {
                            val moved = outdoorEntries.removeAt(idx)
                            outdoorEntries.add(idx + 1, moved)
                        }
                    },
                    onDuplicate = { outdoorEntries.add(idx + 1, entry.copy(id = UUID.randomUUID().toString())) },
                    onDelete = { outdoorEntries.removeAt(idx) }
                )
            }

            item(key = "outdoor_add_cards", contentType = "outdoor_buttons") {
                GlassCard(accentBorder = FitColors.BlueOutdoor.copy(alpha = 0.45f), contentPadding = 12.dp) {
                    Text(
                        "Add Outdoor Activity",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = FitColors.BlueOutdoor
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutdoorActivityCardButton(
                                title = "Cycling",
                                subtitle = "Distance only",
                                accent = FitColors.CyanAccent,
                                bg = if (isDark) FitColors.BlueSoftDark else FitColors.BlueSoft,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    outdoorEntries.add(
                                        OutdoorActivityEntry(
                                            id = UUID.randomUUID().toString(),
                                            type = OutdoorActivityType.CYCLING,
                                            distanceUnit = DistanceUnit.KM
                                        )
                                    )
                                }
                            )
                            OutdoorActivityCardButton(
                                title = "Walking",
                                subtitle = "Distance + time",
                                accent = FitColors.EmeraldHero,
                                bg = glass.accentSoftBg,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    outdoorEntries.add(
                                        OutdoorActivityEntry(
                                            id = UUID.randomUUID().toString(),
                                            type = OutdoorActivityType.WALKING,
                                            distanceUnit = DistanceUnit.M,
                                            durationUnit = DurationUnit.MIN
                                        )
                                    )
                                }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutdoorActivityCardButton(
                                title = "Jogging",
                                subtitle = "Aerobic pace",
                                accent = FitColors.BlueOutdoor,
                                bg = if (isDark) FitColors.BlueSoftDark else FitColors.BlueSoft,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    outdoorEntries.add(
                                        OutdoorActivityEntry(
                                            id = UUID.randomUUID().toString(),
                                            type = OutdoorActivityType.JOGGING,
                                            distanceUnit = DistanceUnit.M,
                                            durationUnit = DurationUnit.MIN
                                        )
                                    )
                                }
                            )
                            OutdoorActivityCardButton(
                                title = "Running",
                                subtitle = "Track & test pace",
                                accent = FitColors.AmberGym,
                                bg = if (isDark) FitColors.AmberSoftDark else FitColors.AmberSoft,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    outdoorEntries.add(
                                        OutdoorActivityEntry(
                                            id = UUID.randomUUID().toString(),
                                            type = OutdoorActivityType.RUNNING,
                                            distanceUnit = DistanceUnit.M,
                                            durationUnit = DurationUnit.MIN
                                        )
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        // STEP 3 · SESSION 2 — GYM & STRENGTH STUDIO
        if (sessionFilter != LoggerSectionFilter.OUTDOOR) {
            item(key = "gym_header", contentType = "section_header") {
                SectionHeader(
                    title = "03 · Session 2 — Gym & Strength",
                    trailing = "${gymEntries.size} exercises · ${liveTotals.gymCalories.format()}"
                )
            }

            itemsIndexed(
                gymEntries,
                key = { _, ex -> ex.id },
                contentType = { _, _ -> "gym_item" }
            ) { idx, ex ->
                val isCollapsed = collapsedGymIds.contains(ex.id)
                GymEntryCard(
                    idx = idx,
                    totalCount = gymEntries.size,
                    ex = ex,
                    weightKg = weightKg,
                    isCollapsed = isCollapsed,
                    isDark = isDark,
                    onToggleCollapse = {
                        collapsedGymIds = if (isCollapsed) collapsedGymIds - ex.id else collapsedGymIds + ex.id
                    },
                    onUpdate = { gymEntries[idx] = it },
                    onMoveUp = {
                        if (idx > 0) {
                            val moved = gymEntries.removeAt(idx)
                            gymEntries.add(idx - 1, moved)
                        }
                    },
                    onMoveDown = {
                        if (idx < gymEntries.lastIndex) {
                            val moved = gymEntries.removeAt(idx)
                            gymEntries.add(idx + 1, moved)
                        }
                    },
                    onDuplicate = { gymEntries.add(idx + 1, ex.copy(id = UUID.randomUUID().toString())) },
                    onDelete = { gymEntries.removeAt(idx) }
                )
            }

            item(key = "gym_library", contentType = "gym_buttons") {
                GlassCard(accentBorder = FitColors.AmberGym.copy(alpha = 0.45f), contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "Quick-Add Staples",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = FitColors.AmberGym
                            )
                            Text(
                                "Instant add or open full 16-exercise library",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (showCatalog) glass.accentSoftBg else glass.innerWellBg,
                            border = BorderStroke(1.dp, if (showCatalog) glass.accentColor else MaterialTheme.colorScheme.outline),
                            modifier = Modifier.clickable { showCatalog = !showCatalog }
                        ) {
                            Text(
                                if (showCatalog) "Hide Library" else "Library (16)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (showCatalog) glass.accentColor else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }

                    // 5 Core Staples + Custom Row
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val quickRows = listOf(
                            listOf(GYM_CATALOG[0], GYM_CATALOG[1]),
                            listOf(GYM_CATALOG[4], GYM_CATALOG[8]),
                            listOf(GYM_CATALOG[9], null)
                        )
                        quickRows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { preset ->
                                    if (preset != null) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = glass.innerWellBg,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { addPresetExercise(preset) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    "+ ${preset.name}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = glass.accentSoftBg,
                                            border = BorderStroke(1.dp, glass.accentColor.copy(alpha = 0.5f)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    gymEntries.add(
                                                        GymExerciseEntry(
                                                            id = UUID.randomUUID().toString(),
                                                            type = GymExerciseType.CUSTOM,
                                                            name = "",
                                                            measurementType = GymMeasurementType.REPS,
                                                            sets = listOf(10, 10)
                                                        )
                                                    )
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    "+ Blank Custom",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = glass.accentColor
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Expandable Categorized 16-Exercise Library
                    if (showCatalog) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                        OutlinedTextField(
                            value = catalogSearch,
                            onValueChange = { catalogSearch = it },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                            trailingIcon = {
                                if (catalogSearch.isNotEmpty()) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Clear",
                                        modifier = Modifier.clickable { catalogSearch = "" }
                                    )
                                }
                            },
                            label = { Text("Search 16 exercises...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CatalogCategory.entries.forEach { cat ->
                                val sel = catalogCategory == cat
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (sel) glass.accentSoftBg else glass.innerWellBg,
                                    border = BorderStroke(1.dp, if (sel) glass.accentColor else MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.clickable { catalogCategory = cat }
                                ) {
                                    Text(
                                        cat.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (sel) glass.accentColor else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            filteredCatalog.forEach { preset ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = glass.innerWellBg,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { addPresetExercise(preset) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                preset.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                "${preset.subtitle} · ${preset.defaultSets.joinToString("/")} ${if (preset.measurementType == GymMeasurementType.REPS) "reps" else "s"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Add",
                                            tint = glass.accentColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // STEP 4 · LIVE DAY PREVIEW & SAVE
        item(key = "save_footer", contentType = "footer") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("04 · Day Preview & Save")

                GlassCard(accentBorder = glass.accentColor.copy(alpha = 0.55f), contentPadding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Outdoor Distance", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "%.2f km · %.0f min".format(Locale.US, liveTotals.totalOutdoorDistanceKm, liveTotals.totalOutdoorTimeMin),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Gym Volume", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "${liveTotals.totalGymSets} sets · ${liveTotals.totalGymReps}r · ${FitnessCalculations.formatDurationSeconds(liveTotals.totalGymHoldSeconds)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Est. Burn", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                liveTotals.totalCalories.format(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = FitColors.AmberGym
                            )
                        }
                    }

                    if (errorMsg.isNotEmpty()) {
                        Text(errorMsg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    Button(
                        onClick = {
                            errorMsg = ""
                            if (runCatching { LocalDate.parse(date) }.isFailure) {
                                errorMsg = "Invalid date format. Use YYYY-MM-DD."
                                return@Button
                            }
                            if (collidingWorkout != null) {
                                errorMsg = "Day ${collidingWorkout.dayNumber} already uses $date. Pick another date or edit Day ${collidingWorkout.dayNumber}."
                                return@Button
                            }
                            val now = Instant.now().toString()
                            val cleanedOutdoor = outdoorEntries.map {
                                if (it.type == OutdoorActivityType.CYCLING) {
                                    it.copy(durationMinutes = null, durationSeconds = null, durationUnit = null)
                                } else it
                            }
                            val record = WorkoutEntity(
                                id = migratedExisting?.id ?: UUID.randomUUID().toString(),
                                profileId = migratedExisting?.profileId ?: UserProfileEntity.DEFAULT_PROFILE_ID,
                                dayNumber = computedDayNumber,
                                date = date,
                                outdoorActivities = cleanedOutdoor,
                                gymExercises = gymEntries.map { it.copy(name = it.name.ifBlank { "Custom Exercise" }) },
                                createdAt = migratedExisting?.createdAt ?: now,
                                updatedAt = now
                            )
                            onSave(record) { err -> errorMsg = err }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FitColors.EmeraldHero,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            if (migratedExisting != null) " Save Changes to Day $computedDayNumber" else " Save Day $computedDayNumber Workout",
                            maxLines = 1,
                            softWrap = false,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OutdoorActivityCardButton(
    title: String,
    subtitle: String,
    accent: Color,
    bg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                "+ $title",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OutdoorEntryCard(
    idx: Int,
    totalCount: Int,
    entry: OutdoorActivityEntry,
    weightKg: Double,
    isDark: Boolean,
    onUpdate: (OutdoorActivityEntry) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val distUnit = entry.resolvedDistanceUnit()
    val durUnit = entry.resolvedDurationUnit()

    var distText by remember(entry.id, distUnit) {
        mutableStateOf(formatInitialDecimal(entry.displayDistanceValue()))
    }
    var durText by remember(entry.id, durUnit) {
        mutableStateOf(formatInitialDecimal(entry.displayDurationValue()))
    }

    val kcal = remember(entry, weightKg) {
        FitnessCalculations.estimateOutdoorEntryCalories(entry, weightKg)
    }
    val distKm = entry.totalDistanceKm()
    val durMin = entry.totalDurationMinutes()
    val paceMinPerKm = if (entry.type != OutdoorActivityType.CYCLING && distKm > 0.01 && durMin > 0.01) {
        durMin / distKm
    } else null

    GlassCard(contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isDark) FitColors.BlueSoftDark else FitColors.BlueSoft
            ) {
                Text(
                    "${idx + 1}. ${entry.type.name.lowercase().replaceFirstChar { it.uppercase() }}",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge,
                    color = FitColors.BlueOutdoor
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (idx > 0) {
                    TextButton(onClick = onMoveUp, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)) {
                        Text("↑", fontWeight = FontWeight.Bold)
                    }
                }
                if (idx < totalCount - 1) {
                    TextButton(onClick = onMoveDown, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)) {
                        Text("↓", fontWeight = FontWeight.Bold)
                    }
                }
                TextButton(onClick = onDuplicate, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)) {
                    Text("Copy", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onDelete, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Distance Unit + Input + Quick-Increment Chips
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Distance", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            listOf(DistanceUnit.M to "m", DistanceUnit.KM to "km").forEach { (u, lbl) ->
                val sel = distUnit == u
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (sel) glass.accentSoftBg else glass.innerWellBg,
                    border = BorderStroke(1.dp, if (sel) glass.accentColor else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.clickable {
                        if (u != distUnit) {
                            val current = distText.toDoubleOrNull() ?: 0.0
                            val converted = if (u == DistanceUnit.KM) current / 1000.0 else current * 1000.0
                            distText = formatInitialDecimal(converted)
                            onUpdate(
                                if (u == DistanceUnit.KM) {
                                    entry.copy(distanceUnit = DistanceUnit.KM, distanceKm = converted, distanceMeters = null)
                                } else {
                                    entry.copy(distanceUnit = DistanceUnit.M, distanceMeters = converted, distanceKm = null)
                                }
                            )
                        }
                    }
                ) {
                    Text(
                        lbl,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (sel) glass.accentColor else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        OutlinedTextField(
            value = distText,
            onValueChange = { raw ->
                val clean = sanitizeDecimalInput(raw)
                distText = clean
                val num = clean.toDoubleOrNull() ?: 0.0
                onUpdate(
                    if (distUnit == DistanceUnit.KM) {
                        entry.copy(distanceUnit = DistanceUnit.KM, distanceKm = num, distanceMeters = null)
                    } else {
                        entry.copy(distanceUnit = DistanceUnit.M, distanceMeters = num, distanceKm = null)
                    }
                )
            },
            label = { Text(if (distUnit == DistanceUnit.KM) "Distance (km)" else "Distance (m)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val increments = if (distUnit == DistanceUnit.M) {
                listOf("+400 m" to 400.0, "+800 m" to 800.0, "+1600 m" to 1600.0)
            } else {
                listOf("+0.4 km" to 0.4, "+1 km" to 1.0, "+1.6 km" to 1.6)
            }
            increments.forEach { (lbl, delta) ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = glass.innerWellBg,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.clickable {
                        val cur = distText.toDoubleOrNull() ?: 0.0
                        val next = ((cur + delta) * 1000.0).roundToInt() / 1000.0
                        distText = formatInitialDecimal(next)
                        onUpdate(
                            if (distUnit == DistanceUnit.KM) {
                                entry.copy(distanceUnit = DistanceUnit.KM, distanceKm = next, distanceMeters = null)
                            } else {
                                entry.copy(distanceUnit = DistanceUnit.M, distanceMeters = next, distanceKm = null)
                            }
                        )
                    }
                ) {
                    Text(
                        lbl,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Time strictly omitted for Cycling
        if (entry.type != OutdoorActivityType.CYCLING) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Duration", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                listOf(DurationUnit.MIN to "min", DurationUnit.SEC to "sec").forEach { (u, lbl) ->
                    val sel = durUnit == u
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (sel) glass.accentSoftBg else glass.innerWellBg,
                        border = BorderStroke(1.dp, if (sel) glass.accentColor else MaterialTheme.colorScheme.outline),
                        modifier = Modifier.clickable {
                            if (u != durUnit) {
                                val current = durText.toDoubleOrNull() ?: 0.0
                                val converted = if (u == DurationUnit.SEC) current * 60.0 else current / 60.0
                                durText = formatInitialDecimal(converted)
                                onUpdate(
                                    if (u == DurationUnit.SEC) {
                                        entry.copy(durationUnit = DurationUnit.SEC, durationSeconds = converted, durationMinutes = null)
                                    } else {
                                        entry.copy(durationUnit = DurationUnit.MIN, durationMinutes = converted, durationSeconds = null)
                                    }
                                )
                            }
                        }
                    ) {
                        Text(
                            lbl,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (sel) glass.accentColor else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = durText,
                onValueChange = { raw ->
                    val clean = sanitizeDecimalInput(raw)
                    durText = clean
                    val num = clean.toDoubleOrNull() ?: 0.0
                    onUpdate(
                        if (durUnit == DurationUnit.SEC) {
                            entry.copy(durationUnit = DurationUnit.SEC, durationSeconds = num, durationMinutes = null)
                        } else {
                            entry.copy(durationUnit = DurationUnit.MIN, durationMinutes = num, durationSeconds = null)
                        }
                    )
                },
                label = { Text(if (durUnit == DurationUnit.SEC) "Time (seconds)" else "Time (minutes)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val durIncrements = if (durUnit == DurationUnit.MIN) {
                    listOf("+1 min" to 1.0, "+5 min" to 5.0, "+10 min" to 10.0)
                } else {
                    listOf("+30s" to 30.0, "+60s" to 60.0, "+90s" to 90.0)
                }
                durIncrements.forEach { (lbl, delta) ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = glass.innerWellBg,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.clickable {
                            val cur = durText.toDoubleOrNull() ?: 0.0
                            val next = ((cur + delta) * 100.0).roundToInt() / 100.0
                            durText = formatInitialDecimal(next)
                            onUpdate(
                                if (durUnit == DurationUnit.SEC) {
                                    entry.copy(durationUnit = DurationUnit.SEC, durationSeconds = next, durationMinutes = null)
                                } else {
                                    entry.copy(durationUnit = DurationUnit.MIN, durationMinutes = next, durationSeconds = null)
                                }
                            )
                        }
                    ) {
                        Text(
                            lbl,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Live Pace & Burn Footer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(glass.innerWellBg, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (paceMinPerKm != null) "Pace: ${FitnessCalculations.formatPace(paceMinPerKm)}"
                else if (entry.type == OutdoorActivityType.CYCLING) "Distance-only burn estimate"
                else "Enter distance & time for pace",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                kcal.format(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = FitColors.AmberGym
            )
        }
    }
}

@Composable
private fun GymEntryCard(
    idx: Int,
    totalCount: Int,
    ex: GymExerciseEntry,
    weightKg: Double,
    isCollapsed: Boolean,
    isDark: Boolean,
    onToggleCollapse: () -> Unit,
    onUpdate: (GymExerciseEntry) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val isReps = ex.measurementType == GymMeasurementType.REPS
    val unit = if (isReps) "reps" else "s"
    val smallStep = if (isReps) 1 else 5
    val bigStep = if (isReps) 5 else 15
    val kcal = remember(ex, weightKg) { FitnessCalculations.estimateGymEntryCalories(ex, weightKg) }

    GlassCard(contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (isDark) FitColors.AmberSoftDark else FitColors.AmberSoft,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .clickable(onClick = onToggleCollapse)
            ) {
                Text(
                    "${idx + 1}. ${ex.name.ifBlank { "Custom Exercise" }} · ${ex.sets.size}s (${ex.sets.sum()} $unit)",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge,
                    color = FitColors.AmberGym,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                if (idx > 0) {
                    TextButton(onClick = onMoveUp, contentPadding = PaddingValues(horizontal = 5.dp, vertical = 2.dp)) {
                        Text("↑", fontWeight = FontWeight.Bold)
                    }
                }
                if (idx < totalCount - 1) {
                    TextButton(onClick = onMoveDown, contentPadding = PaddingValues(horizontal = 5.dp, vertical = 2.dp)) {
                        Text("↓", fontWeight = FontWeight.Bold)
                    }
                }
                TextButton(onClick = onDuplicate, contentPadding = PaddingValues(horizontal = 5.dp, vertical = 2.dp)) {
                    Text("Copy", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onDelete, contentPadding = PaddingValues(horizontal = 5.dp, vertical = 2.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                }
            }
        }

        if (!isCollapsed) {
            if (ex.type == GymExerciseType.CUSTOM) {
                OutlinedTextField(
                    value = ex.name,
                    onValueChange = { onUpdate(ex.copy(name = it)) },
                    label = { Text("Exercise name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        GymMeasurementType.REPS to "Reps",
                        GymMeasurementType.DURATION_SECONDS to "Seconds (Hold)"
                    ).forEach { (m, lbl) ->
                        val sel = ex.measurementType == m
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (sel) glass.accentSoftBg else glass.innerWellBg,
                            border = BorderStroke(1.dp, if (sel) glass.accentColor else MaterialTheme.colorScheme.outline),
                            modifier = Modifier.clickable { onUpdate(ex.copy(measurementType = m)) }
                        ) {
                            Text(
                                lbl,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (sel) glass.accentColor else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Set Steppers Grid (-5/-1/[val]/+1/+5 or -15s/-5s/[val]/+5s/+15s)
            ex.sets.forEachIndexed { sIdx, valInt ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = glass.innerWellBg,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "S${sIdx + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 6.dp)
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            StepperChip("-$bigStep") {
                                val next = ex.sets.toMutableList()
                                next[sIdx] = (valInt - bigStep).coerceAtLeast(0)
                                onUpdate(ex.copy(sets = next))
                            }
                            StepperChip("-$smallStep") {
                                val next = ex.sets.toMutableList()
                                next[sIdx] = (valInt - smallStep).coerceAtLeast(0)
                                onUpdate(ex.copy(sets = next))
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Text(
                                    "$valInt$unit",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            StepperChip("+$smallStep") {
                                val next = ex.sets.toMutableList()
                                next[sIdx] = (valInt + smallStep).coerceAtLeast(0)
                                onUpdate(ex.copy(sets = next))
                            }
                            StepperChip("+$bigStep") {
                                val next = ex.sets.toMutableList()
                                next[sIdx] = (valInt + bigStep).coerceAtLeast(0)
                                onUpdate(ex.copy(sets = next))
                            }
                        }

                        TextButton(
                            onClick = {
                                val next = ex.sets.toMutableList()
                                next.removeAt(sIdx)
                                onUpdate(ex.copy(sets = next))
                            },
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Remove Set", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val nextSets = ex.sets + (ex.sets.lastOrNull() ?: if (isReps) 10 else 30)
                        onUpdate(ex.copy(sets = nextSets))
                    },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("+ Add Set", maxLines = 1, softWrap = false, fontWeight = FontWeight.Bold) }

                if (ex.sets.size > 1) {
                    OutlinedButton(
                        onClick = {
                            val firstVal = ex.sets.first()
                            onUpdate(ex.copy(sets = List(ex.sets.size) { firstVal }))
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) { Text("Match S1", maxLines = 1, softWrap = false) }
                }
            }

            OutlinedTextField(
                value = ex.notes.orEmpty(),
                onValueChange = { onUpdate(ex.copy(notes = it.ifBlank { null })) },
                label = { Text("Notes / tempo (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Est. Burn: ${kcal.format()}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = FitColors.AmberGym
                )
                TextButton(
                    onClick = onToggleCollapse,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                ) { Text("Collapse", style = MaterialTheme.typography.labelSmall) }
            }
        }
    }
}

@Composable
private fun StepperChip(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
            maxLines = 1,
            softWrap = false
        )
    }
}
