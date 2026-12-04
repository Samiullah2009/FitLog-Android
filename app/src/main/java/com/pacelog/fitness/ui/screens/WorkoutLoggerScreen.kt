package com.pacelog.fitness.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pacelog.fitness.data.GymExerciseEntry
import com.pacelog.fitness.data.GymExerciseType
import com.pacelog.fitness.data.GymMeasurementType
import com.pacelog.fitness.data.OutdoorActivityEntry
import com.pacelog.fitness.data.OutdoorActivityType
import com.pacelog.fitness.data.WorkoutEntity
import com.pacelog.fitness.data.migrateLegacyWorkout
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Composable
fun WorkoutLoggerScreen(
    existing: WorkoutEntity?,
    isDay1Setup: Boolean,
    isMissedDay: Boolean,
    nextDayNumber: Int,
    onSave: (WorkoutEntity, onError: (String) -> Unit) -> Unit,
    onCancel: () -> Unit
) {
    val migratedExisting = remember(existing) { existing?.let { migrateLegacyWorkout(it) } }
    var date by remember { mutableStateOf(migratedExisting?.date ?: LocalDate.now().toString()) }
    var showDateField by remember { mutableStateOf(isDay1Setup || isMissedDay) }

    val outdoorEntries = remember {
        mutableStateListOf<OutdoorActivityEntry>().apply {
            if (migratedExisting != null) addAll(migratedExisting.outdoorActivities)
        }
    }
    val gymEntries = remember {
        mutableStateListOf<GymExerciseEntry>().apply {
            if (migratedExisting != null) addAll(migratedExisting.gymExercises)
        }
    }
    var errorMsg by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onCancel) { Text("Back") }
            Text(
                if (migratedExisting != null) "Edit Day ${migratedExisting.dayNumber}" else if (isDay1Setup) "Day 1 Setup" else "Day $nextDayNumber",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            TextButton(onClick = { showDateField = !showDateField }) {
                Text(if (showDateField) "Hide Date" else "Edit Date")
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
            Text("Date: $date", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // SESSION 1 — OUTDOOR
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Session 1 — Outdoor", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                outdoorEntries.forEachIndexed { idx, entry ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${idx + 1}. ${entry.type.name.lowercase().replaceFirstChar { it.uppercase() }}", fontWeight = FontWeight.SemiBold)
                            Row {
                                if (idx > 0) TextButton(onClick = {
                                    val moved = outdoorEntries.removeAt(idx)
                                    outdoorEntries.add(idx - 1, moved)
                                }) { Text("Up") }
                                if (idx < outdoorEntries.lastIndex) TextButton(onClick = {
                                    val moved = outdoorEntries.removeAt(idx)
                                    outdoorEntries.add(idx + 1, moved)
                                }) { Text("Down") }
                                TextButton(onClick = {
                                    outdoorEntries.add(idx + 1, entry.copy(id = UUID.randomUUID().toString()))
                                }) { Text("Copy") }
                                TextButton(onClick = { outdoorEntries.removeAt(idx) }) { Text("Del") }
                            }
                        }
                        if (entry.type == OutdoorActivityType.CYCLING) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = if ((entry.distanceKm ?: 0.0) == 0.0) "" else entry.distanceKm.toString(),
                                    onValueChange = { outdoorEntries[idx] = entry.copy(distanceKm = it.toDoubleOrNull() ?: 0.0) },
                                    label = { Text("Distance (km)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = entry.durationMinutes?.toString() ?: "",
                                    onValueChange = { outdoorEntries[idx] = entry.copy(durationMinutes = it.toDoubleOrNull()) },
                                    label = { Text("Time (min, opt)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = if ((entry.distanceMeters ?: 0.0) == 0.0) "" else entry.distanceMeters!!.toInt().toString(),
                                    onValueChange = { outdoorEntries[idx] = entry.copy(distanceMeters = it.toDoubleOrNull() ?: 0.0) },
                                    label = { Text("Distance (m)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = if ((entry.durationMinutes ?: 0.0) == 0.0) "" else entry.durationMinutes.toString(),
                                    onValueChange = { outdoorEntries[idx] = entry.copy(durationMinutes = it.toDoubleOrNull() ?: 0.0) },
                                    label = { Text("Time (min)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutdoorActivityType.entries.forEach { t ->
                        OutlinedButton(
                            onClick = { outdoorEntries.add(OutdoorActivityEntry(UUID.randomUUID().toString(), t)) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("+ ${t.name.take(4)}")
                        }
                    }
                }
            }
        }

        // SESSION 2 — GYM
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Session 2 — Gym", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                gymEntries.forEachIndexed { idx, ex ->
                    val unit = if (ex.measurementType == GymMeasurementType.REPS) "reps" else "s"
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${idx + 1}. ${ex.name.ifBlank { "Custom Exercise" }} (${ex.sets.sum()} $unit)", fontWeight = FontWeight.SemiBold)
                            Row {
                                if (idx > 0) TextButton(onClick = {
                                    val moved = gymEntries.removeAt(idx)
                                    gymEntries.add(idx - 1, moved)
                                }) { Text("Up") }
                                if (idx < gymEntries.lastIndex) TextButton(onClick = {
                                    val moved = gymEntries.removeAt(idx)
                                    gymEntries.add(idx + 1, moved)
                                }) { Text("Down") }
                                TextButton(onClick = {
                                    gymEntries.add(idx + 1, ex.copy(id = UUID.randomUUID().toString()))
                                }) { Text("Copy") }
                                TextButton(onClick = { gymEntries.removeAt(idx) }) { Text("Del") }
                            }
                        }
                        if (ex.type == GymExerciseType.CUSTOM) {
                            OutlinedTextField(
                                value = ex.name,
                                onValueChange = { gymEntries[idx] = ex.copy(name = it) },
                                label = { Text("Exercise name") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { gymEntries[idx] = ex.copy(measurementType = GymMeasurementType.REPS) },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Reps") }
                                OutlinedButton(
                                    onClick = { gymEntries[idx] = ex.copy(measurementType = GymMeasurementType.DURATION_SECONDS) },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Seconds") }
                            }
                        }
                        ex.sets.forEachIndexed { sIdx, valInt ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = if (valInt == 0) "" else valInt.toString(),
                                    onValueChange = { raw ->
                                        val nextSets = ex.sets.toMutableList()
                                        nextSets[sIdx] = raw.toIntOrNull()?.coerceAtLeast(0) ?: 0
                                        gymEntries[idx] = ex.copy(sets = nextSets)
                                    },
                                    label = { Text("Set ${sIdx + 1} ($unit)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = {
                                    val nextSets = ex.sets.toMutableList()
                                    nextSets.removeAt(sIdx)
                                    gymEntries[idx] = ex.copy(sets = nextSets)
                                }) { Text("Remove") }
                            }
                        }
                        OutlinedButton(onClick = {
                            val nextSets = ex.sets + (ex.sets.lastOrNull() ?: if (ex.measurementType == GymMeasurementType.REPS) 10 else 30)
                            gymEntries[idx] = ex.copy(sets = nextSets)
                        }) { Text("Add Set") }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("+ $label") }
                    }
                }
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
                val now = Instant.now().toString()
                val record = WorkoutEntity(
                    id = migratedExisting?.id ?: UUID.randomUUID().toString(),
                    dayNumber = migratedExisting?.dayNumber ?: nextDayNumber,
                    date = date,
                    outdoorActivities = outdoorEntries.toList(),
                    gymExercises = gymEntries.map { it.copy(name = it.name.ifBlank { "Custom Exercise" }) },
                    createdAt = migratedExisting?.createdAt ?: now,
                    updatedAt = now
                )
                onSave(record) { err -> errorMsg = err }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save Workout")
        }
    }
}
