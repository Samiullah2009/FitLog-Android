package com.pacelog.fitness.domain

import com.pacelog.fitness.data.BiologicalSex
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow

data class BmiResult(
    val bmi: Double,
    val ageYears: Int,
    val isUnder18: Boolean,
    val category: String,
    val percentile: Double?,
    val interpretation: String,
    val disclaimer: String = "BMI is a screening measure based on height and weight, not a diagnostic assessment."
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

    fun calculate(
        dateOfBirth: String,
        weightKg: Double,
        heightCm: Double,
        sex: BiologicalSex?,
        referenceDate: LocalDate = LocalDate.now()
    ): BmiResult {
        val dob = LocalDate.parse(dateOfBirth)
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
}
