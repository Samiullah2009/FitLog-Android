package com.pacelog.fitness.domain

import com.pacelog.fitness.data.BiologicalSex
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow

enum class BmiStandard(val label: String, val subtitle: String) {
    WHO_GLOBAL("WHO Global", "Standard international cutoffs"),
    WHO_ASIAN("WHO Asian-Pacific", "Lower cardiometabolic cutoffs")
}

data class BmiResult(
    val bmi: Double,
    val ageYears: Int,
    val isUnder18: Boolean,
    val category: String,
    val percentile: Double?,
    val interpretation: String,
    val disclaimer: String = "BMI is a screening measure based on height and weight, not a diagnostic assessment."
)

data class InternationalBmiResult(
    val bmi: Double,
    val ponderalIndex: Double,
    val newBmiTrefethen: Double,
    val ageYears: Int,
    val isUnder18: Boolean,
    val standard: BmiStandard,
    val category: String,
    val clinicalRange: String,
    val healthyWeightMinKg: Double,
    val healthyWeightMaxKg: Double,
    val weightDeltaToHealthyKg: Double, // 0.0 if already healthy, positive = gain needed, negative = lose needed
    val spectrumFraction: Float, // 0f..1f across 14..42 kg/m^2
    val tone: String, // "under", "healthy", "over", "obese"
    val percentile: Double?,
    val interpretation: String,
    val disclaimer: String = "BMI is an international screening index (kg/m²). Muscle mass, bone density, and fat distribution are not directly measured."
)

object BmiCalculator {
    private val boysLms = listOf(
        doubleArrayOf(24.0, -2.0111, 16.575, 0.08059),
        doubleArrayOf(36.0, -1.8781, 15.999, 0.07891),
        doubleArrayOf(48.0, -1.9478, 15.611, 0.08093),
        doubleArrayOf(60.0, -2.1404, 15.394, 0.08568),
        doubleArrayOf(72.0, -2.3563, 15.377, 0.09283),
        doubleArrayOf(84.0, -2.5159, 15.541, 0.10210),
        doubleArrayOf(96.0, -2.5597, 15.862, 0.11284),
        doubleArrayOf(108.0, -2.4730, 16.306, 0.12377),
        doubleArrayOf(120.0, -2.2869, 16.842, 0.13339),
        doubleArrayOf(132.0, -2.0628, 17.442, 0.14063),
        doubleArrayOf(144.0, -1.8602, 18.081, 0.14494),
        doubleArrayOf(156.0, -1.7209, 18.738, 0.14635),
        doubleArrayOf(168.0, -1.6626, 19.397, 0.14536),
        doubleArrayOf(180.0, -1.6852, 20.044, 0.14275),
        doubleArrayOf(192.0, -1.7734, 20.669, 0.13939),
        doubleArrayOf(204.0, -1.8980, 21.264, 0.13615),
        doubleArrayOf(216.0, -2.0209, 21.825, 0.13379)
    )

    private val girlsLms = listOf(
        doubleArrayOf(24.0, -1.5529, 16.423, 0.08365),
        doubleArrayOf(36.0, -1.7495, 15.702, 0.08469),
        doubleArrayOf(48.0, -1.8935, 15.308, 0.08909),
        doubleArrayOf(60.0, -1.9693, 15.163, 0.09622),
        doubleArrayOf(72.0, -1.9999, 15.222, 0.10551),
        doubleArrayOf(84.0, -2.0110, 15.461, 0.11607),
        doubleArrayOf(96.0, -2.0195, 15.854, 0.12687),
        doubleArrayOf(108.0, -2.0298, 16.373, 0.13684),
        doubleArrayOf(120.0, -2.0389, 16.981, 0.14502),
        doubleArrayOf(132.0, -2.0419, 17.641, 0.15080),
        doubleArrayOf(144.0, -2.0358, 18.313, 0.15403),
        doubleArrayOf(156.0, -2.0222, 18.962, 0.15510),
        doubleArrayOf(168.0, -2.0086, 19.557, 0.15472),
        doubleArrayOf(180.0, -2.0079, 20.075, 0.15382),
        doubleArrayOf(192.0, -2.0352, 20.502, 0.15326),
        doubleArrayOf(204.0, -2.0991, 20.840, 0.15364),
        doubleArrayOf(216.0, -2.1897, 21.106, 0.15499)
    )

    private fun interpolateLms(table: List<DoubleArray>, ageMonths: Double): Triple<Double, Double, Double> {
        if (ageMonths <= table.first()[0]) return Triple(table.first()[1], table.first()[2], table.first()[3])
        if (ageMonths >= table.last()[0]) return Triple(table.last()[1], table.last()[2], table.last()[3])
        for (i in 0 until table.size - 1) {
            val a = table[i]
            val b = table[i + 1]
            if (ageMonths >= a[0] && ageMonths <= b[0]) {
                val t = (ageMonths - a[0]) / (b[0] - a[0])
                return Triple(
                    a[1] + t * (b[1] - a[1]),
                    a[2] + t * (b[2] - a[2]),
                    a[3] + t * (b[3] - a[3])
                )
            }
        }
        return Triple(table.last()[1], table.last()[2], table.last()[3])
    }

    private fun normalCdf(z: Double): Double {
        val t = 1.0 / (1.0 + 0.2316419 * abs(z))
        val d = 0.3989422804014327 * exp((-z * z) / 2.0)
        val p = d * t * (0.31938153 + t * (-0.356563782 + t * (1.781477937 + t * (-1.821255978 + t * 1.330274429))))
        return if (z >= 0) 1.0 - p else p
    }

    fun lbsToKg(lbs: Double): Double = lbs * 0.45359237

    fun feetInchesToCm(feet: Double, inches: Double): Double = (feet * 12.0 + inches) * 2.54

    fun calculate(
        dateOfBirth: String,
        weightKg: Double,
        heightCm: Double,
        sex: BiologicalSex?,
        referenceDate: LocalDate = LocalDate.now()
    ): BmiResult {
        val dob = runCatching { LocalDate.parse(dateOfBirth) }.getOrElse { referenceDate.minusYears(25) }
        val ageYears = ChronoUnit.YEARS.between(dob, referenceDate).toInt().coerceAtLeast(0)
        val ageMonths = ChronoUnit.DAYS.between(dob, referenceDate).toDouble() / 30.4375
        val heightM = heightCm / 100.0
        val bmi = if (heightM > 0) weightKg / (heightM * heightM) else 0.0
        val isUnder18 = ageYears < 18

        if (!isUnder18) {
            val (cat, interp) = when {
                bmi < 18.5 -> "Underweight" to "Adult BMI below 18.5 kg/m²."
                bmi < 25.0 -> "Healthy weight" to "Adult BMI between 18.5 and 24.9 kg/m²."
                bmi < 30.0 -> "Overweight" to "Adult BMI between 25.0 and 29.9 kg/m²."
                else -> "Obesity" to "Adult BMI of 30.0 kg/m² or higher."
            }
            return BmiResult(bmi, ageYears, false, cat, null, interp)
        }

        if (ageMonths < 24.0 || sex == null) {
            return BmiResult(
                bmi = bmi,
                ageYears = ageYears,
                isUnder18 = true,
                category = "Age & Sex Reference Required",
                percentile = null,
                interpretation = "Select sex for age- and sex-specific BMI-for-age percentiles (ages 2–18)."
            )
        }

        val table = if (sex == BiologicalSex.MALE) boysLms else girlsLms
        val (l, m, s) = interpolateLms(table, ageMonths)
        val z = if (l != 0.0) ((bmi / m).pow(l) - 1.0) / (l * s) else ln(bmi / m) / s
        val pct = (normalCdf(z) * 100.0).coerceIn(0.1, 99.9)
        val cat = when {
            pct < 5.0 -> "Underweight (BMI-for-age)"
            pct < 85.0 -> "Healthy weight (BMI-for-age)"
            pct < 95.0 -> "Overweight (BMI-for-age)"
            else -> "Obesity (BMI-for-age)"
        }
        return BmiResult(
            bmi = bmi,
            ageYears = ageYears,
            isUnder18 = true,
            category = cat,
            percentile = pct,
            interpretation = "Estimated %.1fth percentile for age and sex.".format(pct)
        )
    }

    fun calculateInternational(
        ageYears: Int,
        weightKg: Double,
        heightCm: Double,
        sex: BiologicalSex?,
        standard: BmiStandard = BmiStandard.WHO_GLOBAL
    ): InternationalBmiResult {
        val hM = (heightCm / 100.0).coerceAtLeast(0.4)
        val bmi = weightKg / (hM * hM)
        val ponderal = weightKg / (hM * hM * hM)
        val newBmi = 1.3 * weightKg / hM.pow(2.5)
        val spectrum = ((bmi - 14.0) / (42.0 - 14.0)).toFloat().coerceIn(0f, 1f)

        val healthyLowBmi = 18.5
        val healthyHighBmi = if (standard == BmiStandard.WHO_ASIAN) 22.9 else 24.9
        val minHealthyKg = healthyLowBmi * hM * hM
        val maxHealthyKg = healthyHighBmi * hM * hM
        val deltaKg = when {
            weightKg < minHealthyKg -> minHealthyKg - weightKg
            weightKg > maxHealthyKg -> maxHealthyKg - weightKg
            else -> 0.0
        }

        if (ageYears in 2..17 && sex != null) {
            val ageMonths = (ageYears * 12.0).coerceIn(24.0, 216.0)
            val table = if (sex == BiologicalSex.MALE) boysLms else girlsLms
            val (l, m, s) = interpolateLms(table, ageMonths)
            val z = if (l != 0.0) ((bmi / m).pow(l) - 1.0) / (l * s) else ln(bmi / m) / s
            val pct = (normalCdf(z) * 100.0).coerceIn(0.1, 99.9)
            val (cat, tone, band) = when {
                pct < 5.0 -> Triple("Underweight (Youth)", "under", "< 5th percentile")
                pct < 85.0 -> Triple("Healthy Weight (Youth)", "healthy", "5th – 84.9th percentile")
                pct < 95.0 -> Triple("Overweight (Youth)", "over", "85th – 94.9th percentile")
                else -> Triple("Obesity (Youth)", "obese", "≥ 95th percentile")
            }
            return InternationalBmiResult(
                bmi = bmi,
                ponderalIndex = ponderal,
                newBmiTrefethen = newBmi,
                ageYears = ageYears,
                isUnder18 = true,
                standard = standard,
                category = cat,
                clinicalRange = band,
                healthyWeightMinKg = minHealthyKg,
                healthyWeightMaxKg = maxHealthyKg,
                weightDeltaToHealthyKg = deltaKg,
                spectrumFraction = spectrum,
                tone = tone,
                percentile = pct,
                interpretation = "Age $ageYears (${sex.name.lowercase()}) BMI-for-age: %.1fth percentile.".format(pct)
            )
        }

        return if (standard == BmiStandard.WHO_ASIAN) {
            val (cat, tone, band, interp) = when {
                bmi < 18.5 -> listOf("Underweight", "under", "< 18.5 kg/m²", "Below the WHO Asian-Pacific healthy weight threshold.")
                bmi < 23.0 -> listOf("Normal Range (Healthy)", "healthy", "18.5 – 22.9 kg/m²", "Optimal WHO Asian-Pacific metabolic weight band.")
                bmi < 25.0 -> listOf("Overweight (At Risk)", "over", "23.0 – 24.9 kg/m²", "Elevated cardiometabolic risk band for Asian-Pacific adults.")
                bmi < 30.0 -> listOf("Obese Class I", "obese", "25.0 – 29.9 kg/m²", "WHO Asian-Pacific Class I obesity range.")
                else -> listOf("Obese Class II", "obese", "≥ 30.0 kg/m²", "WHO Asian-Pacific Class II obesity range.")
            }
            InternationalBmiResult(
                bmi = bmi,
                ponderalIndex = ponderal,
                newBmiTrefethen = newBmi,
                ageYears = ageYears,
                isUnder18 = false,
                standard = standard,
                category = cat,
                clinicalRange = band,
                healthyWeightMinKg = minHealthyKg,
                healthyWeightMaxKg = maxHealthyKg,
                weightDeltaToHealthyKg = deltaKg,
                spectrumFraction = spectrum,
                tone = tone,
                percentile = null,
                interpretation = interp
            )
        } else {
            val (cat, tone, band, interp) = when {
                bmi < 16.0 -> listOf("Severe Thinness", "under", "< 16.0 kg/m²", "WHO Severe Thinness classification.")
                bmi < 17.0 -> listOf("Moderate Thinness", "under", "16.0 – 16.9 kg/m²", "WHO Moderate Thinness classification.")
                bmi < 18.5 -> listOf("Mild Thinness", "under", "17.0 – 18.4 kg/m²", "WHO Mild Thinness classification.")
                bmi < 25.0 -> listOf("Normal Range (Healthy)", "healthy", "18.5 – 24.9 kg/m²", "WHO International healthy weight range.")
                bmi < 30.0 -> listOf("Overweight (Pre-obese)", "over", "25.0 – 29.9 kg/m²", "WHO International pre-obese / overweight range.")
                bmi < 35.0 -> listOf("Obese Class I", "obese", "30.0 – 34.9 kg/m²", "WHO International Class I obesity range.")
                bmi < 40.0 -> listOf("Obese Class II", "obese", "35.0 – 39.9 kg/m²", "WHO International Class II obesity range.")
                else -> listOf("Obese Class III", "obese", "≥ 40.0 kg/m²", "WHO International Class III obesity range.")
            }
            InternationalBmiResult(
                bmi = bmi,
                ponderalIndex = ponderal,
                newBmiTrefethen = newBmi,
                ageYears = ageYears,
                isUnder18 = false,
                standard = standard,
                category = cat,
                clinicalRange = band,
                healthyWeightMinKg = minHealthyKg,
                healthyWeightMaxKg = maxHealthyKg,
                weightDeltaToHealthyKg = deltaKg,
                spectrumFraction = spectrum,
                tone = tone,
                percentile = null,
                interpretation = interp
            )
        }
    }
}
