package com.pacelog.fitness.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import com.pacelog.fitness.ui.theme.FitColors
import com.pacelog.fitness.ui.theme.LocalIsDarkTheme
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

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

@Composable
fun WorkoutLoggerScreen(
    existing: WorkoutEntity?,
    isDay1Setup: Boolean,
    isMissedDay: Boolean,
    nextDayNumber: Int,
    onSave: (WorkoutEntity, onError: (String) -> Unit) -> Unit,
    onCancel: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val migratedExisting = remember(existing) { existing?.let { migrateLegacyWorkout(it) } }
    var date by remember { mutableStateOf(migratedExisting?.date ?: LocalDate.now().toString()) }
    var showDateField by remember { mutableStateOf(isDay1Setup || isMissedDay) }

    val outdoorEntries = remember(existing?.id) {
        mutableStateListOf<OutdoorActivityEntry>().apply {
            if (migratedExisting != null) addAll(migratedExisting.outdoorActivities)
        }
    }
    val gymEntries = remember(existing?.id) {
        mutableStateListOf<GymExerciseEntry>().apply {
            if (migratedExisting != null) addAll(migratedExisting.gymExercises)
        }
    }
    var errorMsg by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "top_bar", contentType = "top_bar") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onCancel,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text("← Back", maxLines = 1, softWrap = false)
                    }
                    Text(
                        if (migratedExisting != null) "Edit Day ${migratedExisting.dayNumber}"
                        else if (isDay1Setup) "Day 1 Setup"
                        else "Day $nextDayNumber",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                    TextButton(
                        onClick = { showDateField = !showDateField },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(if (showDateField) "Hide Date" else "Edit Date", maxLines = 1, softWrap = false)
                    }
                }

                if (showDateField) {
                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it },
                        label = { Text(if (isDay1Setup) "Select Day 1 Date (YYYY-MM-DD)" else "Workout Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        "Date: $date",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // SESSION 1 — OUTDOOR HEADER
        item(key = "outdoor_header", contentType = "section_header") {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isDark) FitColors.BlueSoftDark else FitColors.BlueSoft,
                border = BorderStroke(1.dp, FitColors.BlueOutdoor)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Session 1 — Outdoor",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = FitColors.BlueOutdoor
                    )
                    Text(
                        "${outdoorEntries.size} entries",
                        style = MaterialTheme.typography.labelMedium,
                        color = FitColors.BlueOutdoor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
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

        item(key = "outdoor_buttons", contentType = "outdoor_buttons") {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutdoorAddButton(
                            label = "+ Cycling",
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
                        OutdoorAddButton(
                            label = "+ Walking",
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
                        OutdoorAddButton(
                            label = "+ Jogging",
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
                        OutdoorAddButton(
                            label = "+ Running",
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

        // SESSION 2 — GYM HEADER
        item(key = "gym_header", contentType = "section_header") {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isDark) FitColors.AmberSoftDark else FitColors.AmberSoft,
                border = BorderStroke(1.dp, FitColors.AmberGym)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Session 2 — Gym",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = FitColors.AmberGym
                    )
                    Text(
                        "${gymEntries.size} exercises",
                        style = MaterialTheme.typography.labelMedium,
                        color = FitColors.AmberGym,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        itemsIndexed(
            gymEntries,
            key = { _, ex -> ex.id },
            contentType = { _, _ -> "gym_item" }
        ) { idx, ex ->
            GymEntryCard(
                idx = idx,
                totalCount = gymEntries.size,
                ex = ex,
                isDark = isDark,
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

        item(key = "gym_buttons", contentType = "gym_buttons") {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        Triple(GymExerciseType.INCLINED_PUSHUPS, "Inclined Push-ups", GymMeasurementType.REPS),
                        Triple(GymExerciseType.KNEE_PUSHUPS, "Knee Push-ups", GymMeasurementType.REPS),
                        Triple(GymExerciseType.PLANK, "Plank", GymMeasurementType.DURATION_SECONDS),
                        Triple(GymExerciseType.DEAD_HANG_NORMAL, "Dead Hang — Normal Grip", GymMeasurementType.DURATION_SECONDS),
                        Triple(GymExerciseType.DEAD_HANG_WIDE, "Dead Hang — Wide Grip", GymMeasurementType.DURATION_SECONDS),
                        Triple(GymExerciseType.CUSTOM, "Custom Exercise", GymMeasurementType.REPS)
                    ).forEach { (type, label, measure) ->
                        OutlinedButton(
                            onClick = {
                                gymEntries.add(
                                    GymExerciseEntry(
                                        id = UUID.randomUUID().toString(),
                                        type = type,
                                        name = if (type == GymExerciseType.CUSTOM) "" else label,
                                        measurementType = measure,
                                        sets = listOf(if (measure == GymMeasurementType.REPS) 10 else 30)
                                    )
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                        ) { Text("+ $label", maxLines = 1, softWrap = false) }
                    }
                }
            }
        }

        item(key = "save_footer", contentType = "footer") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        val now = Instant.now().toString()
                        val cleanedOutdoor = outdoorEntries.map {
                            if (it.type == OutdoorActivityType.CYCLING) {
                                it.copy(durationMinutes = null, durationSeconds = null, durationUnit = null)
                            } else it
                        }
                        val record = WorkoutEntity(
                            id = migratedExisting?.id ?: UUID.randomUUID().toString(),
                            profileId = migratedExisting?.profileId ?: UserProfileEntity.DEFAULT_PROFILE_ID,
                            dayNumber = migratedExisting?.dayNumber ?: nextDayNumber,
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
                    Text("Save Workout", maxLines = 1, softWrap = false, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun OutdoorEntryCard(
    idx: Int,
    totalCount: Int,
    entry: OutdoorActivityEntry,
    isDark: Boolean,
    onUpdate: (OutdoorActivityEntry) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val distUnit = entry.resolvedDistanceUnit()
    val durUnit = entry.resolvedDurationUnit()

    var distText by remember(entry.id, distUnit) {
        mutableStateOf(formatInitialDecimal(entry.displayDistanceValue()))
    }
    var durText by remember(entry.id, durUnit) {
        mutableStateOf(formatInitialDecimal(entry.displayDurationValue()))
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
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
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall,
                        color = FitColors.BlueOutdoor
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (idx > 0) {
                        TextButton(onClick = onMoveUp, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) {
                            Text("Up", maxLines = 1, softWrap = false)
                        }
                    }
                    if (idx < totalCount - 1) {
                        TextButton(onClick = onMoveDown, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) {
                            Text("Down", maxLines = 1, softWrap = false)
                        }
                    }
                    TextButton(onClick = onDuplicate, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) {
                        Text("Copy", maxLines = 1, softWrap = false)
                    }
                    TextButton(onClick = onDelete, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) {
                        Text("Del", maxLines = 1, softWrap = false, color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Unit:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FilterChip(
                    selected = distUnit == DistanceUnit.M,
                    onClick = {
                        val currentVal = distText.toDoubleOrNull() ?: 0.0
                        val inMeters = if (distUnit == DistanceUnit.KM) currentVal * 1000.0 else currentVal
                        onUpdate(entry.copy(distanceUnit = DistanceUnit.M, distanceMeters = inMeters, distanceKm = null))
                    },
                    label = { Text("Meters (m)", maxLines = 1, softWrap = false) }
                )
                FilterChip(
                    selected = distUnit == DistanceUnit.KM,
                    onClick = {
                        val currentVal = distText.toDoubleOrNull() ?: 0.0
                        val inKm = if (distUnit == DistanceUnit.M) currentVal / 1000.0 else currentVal
                        onUpdate(entry.copy(distanceUnit = DistanceUnit.KM, distanceKm = inKm, distanceMeters = null))
                    },
                    label = { Text("Kilometers (km)", maxLines = 1, softWrap = false) }
                )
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
                label = {
                    Text(
                        if (distUnit == DistanceUnit.KM) "Distance (km, e.g. 0.5 or 3.2)"
                        else "Distance (m, e.g. 0.5 or 400)"
                    )
                },
                placeholder = { Text("0.0") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Time field ONLY for Walking, Jogging, Running (NEVER Cycling)
            if (entry.type != OutdoorActivityType.CYCLING) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Time:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FilterChip(
                        selected = durUnit == DurationUnit.MIN,
                        onClick = {
                            val currentVal = durText.toDoubleOrNull() ?: 0.0
                            val inMin = if (durUnit == DurationUnit.SEC) currentVal / 60.0 else currentVal
                            onUpdate(entry.copy(durationUnit = DurationUnit.MIN, durationMinutes = inMin, durationSeconds = null))
                        },
                        label = { Text("Minutes", maxLines = 1, softWrap = false) }
                    )
                    FilterChip(
                        selected = durUnit == DurationUnit.SEC,
                        onClick = {
                            val currentVal = durText.toDoubleOrNull() ?: 0.0
                            val inSec = if (durUnit == DurationUnit.MIN) currentVal * 60.0 else currentVal
                            onUpdate(entry.copy(durationUnit = DurationUnit.SEC, durationSeconds = inSec, durationMinutes = null))
                        },
                        label = { Text("Seconds", maxLines = 1, softWrap = false) }
                    )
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
                    label = {
                        Text(
                            if (durUnit == DurationUnit.SEC) "Time (seconds, e.g. 90 or 45.5)"
                            else "Time (minutes, e.g. 0.5 or 12)"
                        )
                    },
                    placeholder = { Text("0.0") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun GymEntryCard(
    idx: Int,
    totalCount: Int,
    ex: GymExerciseEntry,
    isDark: Boolean,
    onUpdate: (GymExerciseEntry) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val unit = if (ex.measurementType == GymMeasurementType.REPS) "reps" else "s"

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isDark) FitColors.AmberSoftDark else FitColors.AmberSoft,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Text(
                        "${idx + 1}. ${ex.name.ifBlank { "Custom" }} (${ex.sets.sum()} $unit)",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall,
                        color = FitColors.AmberGym
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (idx > 0) {
                        TextButton(onClick = onMoveUp, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) {
                            Text("Up", maxLines = 1, softWrap = false)
                        }
                    }
                    if (idx < totalCount - 1) {
                        TextButton(onClick = onMoveDown, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) {
                            Text("Down", maxLines = 1, softWrap = false)
                        }
                    }
                    TextButton(onClick = onDuplicate, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) {
                        Text("Copy", maxLines = 1, softWrap = false)
                    }
                    TextButton(onClick = onDelete, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)) {
                        Text("Del", maxLines = 1, softWrap = false, color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            if (ex.type == GymExerciseType.CUSTOM) {
                OutlinedTextField(
                    value = ex.name,
                    onValueChange = { onUpdate(ex.copy(name = it)) },
                    label = { Text("Exercise name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = ex.measurementType == GymMeasurementType.REPS,
                        onClick = { onUpdate(ex.copy(measurementType = GymMeasurementType.REPS)) },
                        label = { Text("Reps", maxLines = 1, softWrap = false) }
                    )
                    FilterChip(
                        selected = ex.measurementType == GymMeasurementType.DURATION_SECONDS,
                        onClick = { onUpdate(ex.copy(measurementType = GymMeasurementType.DURATION_SECONDS)) },
                        label = { Text("Seconds", maxLines = 1, softWrap = false) }
                    )
                }
            }

            ex.sets.forEachIndexed { sIdx, valInt ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = if (valInt == 0) "" else valInt.toString(),
                        onValueChange = { raw ->
                            val nextSets = ex.sets.toMutableList()
                            nextSets[sIdx] = raw.filter { it.isDigit() }.toIntOrNull()?.coerceAtLeast(0) ?: 0
                            onUpdate(ex.copy(sets = nextSets))
                        },
                        label = { Text("Set ${sIdx + 1} ($unit)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = {
                            val nextSets = ex.sets.toMutableList()
                            nextSets.removeAt(sIdx)
                            onUpdate(ex.copy(sets = nextSets))
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) { Text("Remove", maxLines = 1, softWrap = false) }
                }
            }

            OutlinedButton(
                onClick = {
                    val nextSets = ex.sets + (ex.sets.lastOrNull() ?: if (ex.measurementType == GymMeasurementType.REPS) 10 else 30)
                    onUpdate(ex.copy(sets = nextSets))
                },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) { Text("+ Add Set", maxLines = 1, softWrap = false) }
        }
    }
}

@Composable
private fun OutdoorAddButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
        modifier = modifier.heightIn(min = 46.dp)
    ) {
        Text(label, maxLines = 1, softWrap = false, fontWeight = FontWeight.Medium)
    }
}
