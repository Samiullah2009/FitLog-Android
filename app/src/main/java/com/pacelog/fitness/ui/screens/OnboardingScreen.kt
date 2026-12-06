package com.pacelog.fitness.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pacelog.fitness.data.ActivityLevel
import com.pacelog.fitness.data.BiologicalSex
import com.pacelog.fitness.data.FitnessGoal
import com.pacelog.fitness.domain.BmiCalculator
import com.pacelog.fitness.domain.BmiResult
import com.pacelog.fitness.ui.components.GlassCard
import com.pacelog.fitness.ui.components.GlassHeroCard
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun OnboardingScreen(
    accountDisplayName: String = "Athlete",
    onComplete: (
        profileName: String,
        dob: String,
        weightKg: Double,
        heightCm: Double,
        sex: BiologicalSex?,
        fitnessGoal: FitnessGoal,
        activityLevel: ActivityLevel
    ) -> Unit
) {
    var profileName by remember(accountDisplayName) { mutableStateOf(accountDisplayName.ifBlank { "My Profile" }) }
    var dob by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("") }
    var height by remember { mutableStateOf("") }
    var sex by remember { mutableStateOf<BiologicalSex?>(BiologicalSex.MALE) }
    var goal by remember { mutableStateOf(FitnessGoal.ENDURANCE_RUN) }
    var activityLevel by remember { mutableStateOf(ActivityLevel.MODERATE) }
    var error by remember { mutableStateOf("") }
    var preview by remember { mutableStateOf<BmiResult?>(null) }

    val parsedAgeYears = remember(dob) {
        runCatching {
            val d = LocalDate.parse(dob.trim())
            ChronoUnit.YEARS.between(d, LocalDate.now()).toInt()
        }.getOrNull()
    }
    val isUnder18 = parsedAgeYears != null && parsedAgeYears < 18

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        GlassHeroCard {
            Text(
                "STRIDEPULSE · PROFILE SETUP",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFD1FAE5),
                fontWeight = FontWeight.Bold
            )
            Text(
                if (preview == null) "Personal Biometrics" else "Baseline Summary",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                "One-time setup used to compute BMR and accurate activity calorie ranges. Editable anytime.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFE6FFFA)
            )
        }

        if (preview == null) {
            GlassCard {
                OutlinedTextField(
                    value = profileName,
                    onValueChange = { profileName = it },
                    label = { Text("Profile Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = dob,
                    onValueChange = { dob = it },
                    label = { Text("Date of birth (YYYY-MM-DD)") },
                    placeholder = { Text("1998-05-20") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    if (isUnder18) "Age & sex-specific BMI-for-age percentile applies under 18:" else "Biological sex (improves BMR accuracy):",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(BiologicalSex.MALE to "Male", BiologicalSex.FEMALE to "Female").forEach { (option, label) ->
                        FilterChip(
                            selected = sex == option,
                            onClick = { sex = option },
                            label = { Text(label, maxLines = 1, softWrap = false) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = weight,
                        onValueChange = { weight = it.replace(',', '.') },
                        label = { Text("Weight (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = height,
                        onValueChange = { height = it.replace(',', '.') },
                        label = { Text("Height (cm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Primary Fitness Goal", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FitnessGoal.entries.chunked(2).forEach { rowGoals ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            rowGoals.forEach { g ->
                                FilterChip(
                                    selected = goal == g,
                                    onClick = { goal = g },
                                    label = { Text(g.label, maxLines = 1, softWrap = false) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                Text("Baseline Daily Activity", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ActivityLevel.entries.forEach { lvl ->
                        FilterChip(
                            selected = activityLevel == lvl,
                            onClick = { activityLevel = lvl },
                            label = { Text(lvl.label, maxLines = 1, softWrap = false) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (error.isNotEmpty()) {
                    Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Button(
                    onClick = {
                        error = ""
                        val cleanDob = dob.trim()
                        val parsedDate = runCatching { LocalDate.parse(cleanDob) }.getOrNull()
                        val w = weight.toDoubleOrNull()
                        val h = height.toDoubleOrNull()
                        if (parsedDate == null || parsedDate.isAfter(LocalDate.now())) {
                            error = "Enter a valid date of birth (YYYY-MM-DD)."
                            return@Button
                        }
                        if (w == null || w < 10.0 || w > 400.0) {
                            error = "Enter a valid weight in kg (10–400)."
                            return@Button
                        }
                        if (h == null || h < 50.0 || h > 260.0) {
                            error = "Enter a valid height in cm (50–260)."
                            return@Button
                        }
                        val age = ChronoUnit.YEARS.between(parsedDate, LocalDate.now()).toInt()
                        if (age < 18 && sex == null) {
                            error = "Please select sex for BMI-for-age calculation."
                            return@Button
                        }
                        preview = BmiCalculator.calculate(cleanDob, w, h, sex)
                    },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Preview Baseline & Continue", maxLines = 1, softWrap = false)
                }
            }
        } else {
            val res = preview!!
            GlassCard {
                Text("Profile: ${profileName.ifBlank { "My Profile" }}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text("BMI %.1f".format(res.bmi), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                Text(res.category, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text("Age: ${res.ageYears} yrs · Weight: $weight kg · Height: $height cm · ${goal.label}", style = MaterialTheme.typography.bodyMedium)
                Text(res.interpretation, style = MaterialTheme.typography.bodySmall)
                Text(res.disclaimer, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp)) {
                    OutlinedButton(
                        onClick = { preview = null },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                    ) {
                        Text("Edit", maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = {
                            onComplete(
                                profileName.trim().ifBlank { "My Profile" },
                                dob.trim(),
                                weight.toDouble(),
                                height.toDouble(),
                                sex,
                                goal,
                                activityLevel
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(2f).heightIn(min = 46.dp)
                    ) {
                        Text("Save & Start", maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}
