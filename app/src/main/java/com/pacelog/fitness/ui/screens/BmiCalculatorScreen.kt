package com.pacelog.fitness.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pacelog.fitness.data.BiologicalSex
import com.pacelog.fitness.data.UserProfileEntity
import com.pacelog.fitness.domain.BmiCalculator
import com.pacelog.fitness.domain.BmiStandard
import com.pacelog.fitness.domain.InternationalBmiResult
import com.pacelog.fitness.ui.components.GlassCard
import com.pacelog.fitness.ui.components.GlassHeroCard
import com.pacelog.fitness.ui.theme.FitColors
import com.pacelog.fitness.ui.theme.LocalGlassPalette
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private enum class CalcUnitSystem(val label: String) {
    METRIC("Metric (kg / cm)"),
    IMPERIAL("Imperial (lb / ft·in)")
}

@Composable
fun BmiCalculatorScreen(
    activeProfile: UserProfileEntity?,
    onBack: () -> Unit
) {
    BmiCalculatorContent(
        embedded = false,
        activeProfile = activeProfile,
        onBack = onBack
    )
}

@Composable
fun BmiCalculatorContent(
    embedded: Boolean,
    activeProfile: UserProfileEntity?,
    onBack: () -> Unit = {}
) {
    val glass = LocalGlassPalette.current

    var unitSystem by remember { mutableStateOf(CalcUnitSystem.METRIC) }
    var standard by remember { mutableStateOf(BmiStandard.WHO_GLOBAL) }
    var ageStr by remember { mutableStateOf("25") }
    var sex by remember { mutableStateOf<BiologicalSex?>(BiologicalSex.MALE) }
    var metricWeightStr by remember { mutableStateOf("70") }
    var metricHeightStr by remember { mutableStateOf("175") }
    var impWeightLbsStr by remember { mutableStateOf("154") }
    var impFeetStr by remember { mutableStateOf("5") }
    var impInchesStr by remember { mutableStateOf("9") }
    var errorMsg by remember { mutableStateOf("") }
    var result by remember {
        mutableStateOf<InternationalBmiResult?>(
            BmiCalculator.calculateInternational(25, 70.0, 175.0, BiologicalSex.MALE, BmiStandard.WHO_GLOBAL)
        )
    }

    val loadFromProfile: () -> Unit = {
        activeProfile?.let { prof ->
            unitSystem = CalcUnitSystem.METRIC
            val age = runCatching {
                ChronoUnit.YEARS.between(LocalDate.parse(prof.dateOfBirth), LocalDate.now()).toInt()
            }.getOrDefault(25).coerceIn(2, 120)
            ageStr = age.toString()
            metricWeightStr = "%.1f".format(prof.weightKg)
            metricHeightStr = "%.1f".format(prof.heightCm)
            sex = prof.sex ?: BiologicalSex.MALE
            result = BmiCalculator.calculateInternational(
                age, prof.weightKg, prof.heightCm, sex, standard
            )
        }
    }

    val computeNow: (BmiStandard) -> Unit = { std ->
        errorMsg = ""
        val age = ageStr.toIntOrNull()
        val weightKg = if (unitSystem == CalcUnitSystem.METRIC) {
            metricWeightStr.toDoubleOrNull()
        } else {
            impWeightLbsStr.toDoubleOrNull()?.let { BmiCalculator.lbsToKg(it) }
        }
        val heightCm = if (unitSystem == CalcUnitSystem.METRIC) {
            metricHeightStr.toDoubleOrNull()
        } else {
            val ft = impFeetStr.toDoubleOrNull()
            val inch = impInchesStr.toDoubleOrNull() ?: 0.0
            if (ft != null) BmiCalculator.feetInchesToCm(ft, inch) else null
        }

        when {
            age == null || age !in 2..120 -> errorMsg = "Enter a valid age (2–120)."
            weightKg == null || weightKg !in 10.0..400.0 -> errorMsg = "Enter a valid weight."
            heightCm == null || heightCm !in 50.0..260.0 -> errorMsg = "Enter a valid height."
            age < 18 && sex == null -> errorMsg = "Select biological sex for youth percentiles."
            else -> result = BmiCalculator.calculateInternational(age, weightKg, heightCm, sex, std)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(if (embedded) 0.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!embedded) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)) {
                        Text("← Back", maxLines = 1, softWrap = false)
                    }
                    if (activeProfile != null) {
                        OutlinedButton(
                            onClick = loadFromProfile,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Load Profile Values", maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            item(key = "bmi_hero") {
                GlassHeroCard {
                    Text(
                        "International WHO BMI Calculator",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFD1FAE5),
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Independent Body Mass Analyzer",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "Test any height, weight, age, or standard without modifying your saved personal profile.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE6FFFA)
                    )
                }
            }
        }

        item(key = "inputs_card") {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("WHO Standard & Units", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (embedded && activeProfile != null) {
                        TextButton(
                            onClick = loadFromProfile,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("Sync Profile", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    BmiStandard.entries.forEach { std ->
                        FilterChip(
                            selected = standard == std,
                            onClick = {
                                standard = std
                                computeNow(std)
                            },
                            label = { Text(std.label, maxLines = 1, softWrap = false) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    CalcUnitSystem.entries.forEach { u ->
                        FilterChip(
                            selected = unitSystem == u,
                            onClick = { unitSystem = u },
                            label = { Text(u.label, maxLines = 1, softWrap = false) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = ageStr,
                        onValueChange = { ageStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Age (yrs)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1.4f)) {
                        listOf(BiologicalSex.MALE to "Male", BiologicalSex.FEMALE to "Female").forEach { (opt, lbl) ->
                            FilterChip(
                                selected = sex == opt,
                                onClick = { sex = opt },
                                label = { Text(lbl, maxLines = 1, softWrap = false) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (unitSystem == CalcUnitSystem.METRIC) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = metricWeightStr,
                            onValueChange = { metricWeightStr = it.replace(',', '.') },
                            label = { Text("Weight (kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = metricHeightStr,
                            onValueChange = { metricHeightStr = it.replace(',', '.') },
                            label = { Text("Height (cm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = impWeightLbsStr,
                            onValueChange = { impWeightLbsStr = it.replace(',', '.') },
                            label = { Text("Weight (lb)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1.1f)
                        )
                        OutlinedTextField(
                            value = impFeetStr,
                            onValueChange = { impFeetStr = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Feet") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.75f)
                        )
                        OutlinedTextField(
                            value = impInchesStr,
                            onValueChange = { impInchesStr = it.replace(',', '.') },
                            label = { Text("Inches") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(0.75f)
                        )
                    }
                }

                if (errorMsg.isNotEmpty()) {
                    Text(errorMsg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Button(
                    onClick = { computeNow(standard) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Calculate International BMI", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
            }
        }

        result?.let { res ->
            item(key = "result_card") {
                val toneColor = when (res.tone) {
                    "under" -> FitColors.BlueOutdoor
                    "healthy" -> FitColors.EmeraldHero
                    "over" -> FitColors.AmberGym
                    else -> FitColors.RoseTest
                }

                val markerFraction by animateFloatAsState(
                    targetValue = res.spectrumFraction,
                    animationSpec = tween(durationMillis = 220),
                    label = "bmi_spectrum_marker"
                )

                GlassCard(accentBorder = toneColor) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                "${res.standard.label} · ${res.category}",
                                style = MaterialTheme.typography.labelMedium,
                                color = toneColor,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "%.1f kg/m²".format(res.bmi),
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = toneColor
                            )
                        }
                    }

                    Text(res.interpretation, style = MaterialTheme.typography.bodySmall)

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(20.dp)) {
                            val totalW = maxWidth
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .align(Alignment.Center)
                                    .clip(RoundedCornerShape(5.dp))
                            ) {
                                Box(modifier = Modifier.weight(0.16f).height(10.dp).background(FitColors.BlueOutdoor))
                                Box(modifier = Modifier.weight(if (res.standard == BmiStandard.WHO_ASIAN) 0.16f else 0.23f).height(10.dp).background(FitColors.EmeraldHero))
                                Box(modifier = Modifier.weight(0.18f).height(10.dp).background(FitColors.AmberGym))
                                Box(modifier = Modifier.weight(0.43f).height(10.dp).background(FitColors.RoseTest))
                            }
                            Box(
                                modifier = Modifier
                                    .offset(x = (totalW - 14.dp) * markerFraction)
                                    .size(14.dp)
                                    .align(Alignment.CenterStart)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .align(Alignment.Center)
                                        .clip(CircleShape)
                                        .background(toneColor)
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("14", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("18.5", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(if (res.standard == BmiStandard.WHO_ASIAN) "23" else "25", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("30", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("42+", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Healthy Range", style = MaterialTheme.typography.labelSmall, color = FitColors.EmeraldHero, fontWeight = FontWeight.Bold)
                            Text("%.1f–%.1f kg".format(res.healthyWeightMinKg, res.healthyWeightMaxKg), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                when {
                                    res.weightDeltaToHealthyKg > 0.05 -> "+%.1f kg to band".format(res.weightDeltaToHealthyKg)
                                    res.weightDeltaToHealthyKg < -0.05 -> "%.1f kg to band".format(res.weightDeltaToHealthyKg)
                                    else -> "Inside healthy band"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Advanced Indices", style = MaterialTheme.typography.labelSmall, color = glass.accentColor, fontWeight = FontWeight.Bold)
                            Text("Trefethen %.1f".format(res.newBmiTrefethen), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Ponderal: %.1f kg/m³".format(res.ponderalIndex), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Text(
                        res.disclaimer,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item(key = "who_table") {
                GlassCard {
                    Text(
                        if (res.standard == BmiStandard.WHO_ASIAN) "WHO Asian-Pacific Adult Scale" else "WHO International Adult Classification",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    val rows = if (res.standard == BmiStandard.WHO_ASIAN) {
                        listOf(
                            "Underweight" to "< 18.5",
                            "Normal Range (Healthy)" to "18.5 – 22.9",
                            "Overweight (At Risk)" to "23.0 – 24.9",
                            "Obese Class I" to "25.0 – 29.9",
                            "Obese Class II" to "≥ 30.0"
                        )
                    } else {
                        listOf(
                            "Severe Thinness" to "< 16.0",
                            "Moderate Thinness" to "16.0 – 16.9",
                            "Mild Thinness" to "17.0 – 18.4",
                            "Normal Range (Healthy)" to "18.5 – 24.9",
                            "Overweight (Pre-obese)" to "25.0 – 29.9",
                            "Obese Class I" to "30.0 – 34.9",
                            "Obese Class II" to "35.0 – 39.9",
                            "Obese Class III" to "≥ 40.0"
                        )
                    }
                    rows.forEach { (label, cut) ->
                        val active = res.category.equals(label, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) glass.accentSoftBg else Color.Transparent
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                    color = if (active) glass.accentColor else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    "$cut kg/m²",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                    color = if (active) glass.accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
