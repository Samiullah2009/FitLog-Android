package com.pacelog.fitness.domain

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.pacelog.fitness.data.GymMeasurementType
import com.pacelog.fitness.data.OutdoorActivityType
import com.pacelog.fitness.data.WorkoutEntity
import com.pacelog.fitness.data.migrateLegacyWorkout
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

object PdfReportGenerator {
    private const val PAGE_W = 595 // A4 points
    private const val PAGE_H = 842
    private const val MARGIN_X = 42f
    private const val TOP_Y = 66f
    private const val BOTTOM_LIMIT = 785f

    private val darkText = Color.rgb(24, 33, 43)
    private val mutedText = Color.rgb(92, 106, 122)
    private val accentGreen = Color.rgb(22, 134, 91)
    private val lineColor = Color.rgb(222, 228, 235)
    private val softBg = Color.rgb(247, 249, 251)

    private class Cursor(val doc: PdfDocument, val headerTitle: String) {
        var pageNum = 0
        var page: PdfDocument.Page? = null
        var y = TOP_Y

        private val titlePaint = Paint().apply {
            color = darkText
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        private val sectionPaint = Paint().apply {
            color = accentGreen
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        private val bodyPaint = Paint().apply {
            color = darkText
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            isAntiAlias = true
        }
        private val bodyBoldPaint = Paint().apply {
            color = darkText
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        private val mutedPaint = Paint().apply {
            color = mutedText
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            isAntiAlias = true
        }
        private val linePaint = Paint().apply {
            color = lineColor
            strokeWidth = 1f
        }
        private val fillPaint = Paint().apply {
            color = softBg
            style = Paint.Style.FILL
        }

        init {
            newPage()
        }

        fun newPage() {
            page?.let { doc.finishPage(it) }
            pageNum += 1
            val info = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNum).create()
            page = doc.startPage(info)
            val canvas = page!!.canvas
            canvas.drawColor(Color.WHITE)

            // Header
            val hAccent = Paint(sectionPaint).apply { textSize = 10f }
            canvas.drawText("FitLog", MARGIN_X, 34f, hAccent)
            canvas.drawText(headerTitle, MARGIN_X + 38f, 34f, mutedPaint)
            val dateText = "Generated ${LocalDate.now()}"
            canvas.drawText(dateText, PAGE_W - MARGIN_X - mutedPaint.measureText(dateText), 34f, mutedPaint)
            canvas.drawLine(MARGIN_X, 42f, PAGE_W - MARGIN_X, 42f, linePaint)

            // Footer
            canvas.drawLine(MARGIN_X, 804f, PAGE_W - MARGIN_X, 804f, linePaint)
            canvas.drawText("FitLog Personal Fitness Journal · Offline Export", MARGIN_X, 820f, mutedPaint)
            val pText = "Page $pageNum"
            canvas.drawText(pText, PAGE_W - MARGIN_X - mutedPaint.measureText(pText), 820f, mutedPaint)

            y = TOP_Y
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > BOTTOM_LIMIT) newPage()
        }

        fun drawTitle(text: String, subtitle: String) {
            ensureSpace(36f)
            page!!.canvas.drawText(text, MARGIN_X, y, titlePaint)
            y += 18f
            page!!.canvas.drawText(subtitle, MARGIN_X, y, mutedPaint)
            y += 22f
        }

        fun drawSection(title: String, green: Boolean = true) {
            ensureSpace(24f)
            val p = if (green) sectionPaint else bodyBoldPaint
            page!!.canvas.drawText(title, MARGIN_X, y, p)
            y += 6f
            page!!.canvas.drawLine(MARGIN_X, y, PAGE_W - MARGIN_X, y, linePaint)
            y += 14f
        }

        fun drawRow(label: String, value: String, bold: Boolean = false) {
            ensureSpace(16f)
            val lp = if (bold) bodyBoldPaint else mutedPaint
            val vp = if (bold) bodyBoldPaint else bodyPaint
            page!!.canvas.drawText(label, MARGIN_X, y, lp)
            page!!.canvas.drawText(value, PAGE_W - MARGIN_X - vp.measureText(value), y, vp)
            y += 15f
        }

        fun drawLine(text: String, indent: Float = 0f, muted: Boolean = false) {
            ensureSpace(15f)
            page!!.canvas.drawText(text, MARGIN_X + indent, y, if (muted) mutedPaint else bodyPaint)
            y += 14f
        }

        fun drawDayBlock(raw: WorkoutEntity) {
            val w = migrateLegacyWorkout(raw)
            val t = FitnessCalculations.computeDayTotals(w)
            ensureSpace(58f)
            page!!.canvas.drawRect(MARGIN_X, y - 12f, PAGE_W - MARGIN_X, y + 10f, fillPaint)
            page!!.canvas.drawText("Day ${w.dayNumber}", MARGIN_X + 8f, y + 2f, bodyBoldPaint)
            val dW = mutedPaint.measureText(w.date)
            page!!.canvas.drawText(w.date, PAGE_W - MARGIN_X - 8f - dW, y + 2f, mutedPaint)
            y += 24f

            drawSection("Session 1 — Outdoor", true)
            if (w.outdoorActivities.isEmpty()) {
                drawLine("No outdoor activities logged.", 6f, true)
            } else {
                w.outdoorActivities.forEachIndexed { idx, a ->
                    val desc = when (a.type) {
                        OutdoorActivityType.CYCLING ->
                            "${idx + 1}. Cycling — %.2f km".format(a.distanceKm ?: 0.0) +
                                (a.durationMinutes?.let { " — $it min" } ?: "")
                        OutdoorActivityType.WALKING ->
                            "${idx + 1}. Walking — %.0f m — %.1f min".format(a.distanceMeters ?: 0.0, a.durationMinutes ?: 0.0)
                        OutdoorActivityType.JOGGING ->
                            "${idx + 1}. Jogging — %.0f m — %.1f min".format(a.distanceMeters ?: 0.0, a.durationMinutes ?: 0.0)
                        OutdoorActivityType.RUNNING ->
                            "${idx + 1}. Running — %.0f m — %.1f min".format(a.distanceMeters ?: 0.0, a.durationMinutes ?: 0.0)
                    }
                    drawLine(desc, 6f)
                }
            }
            y += 4f

            drawSection("Session 2 — Gym", true)
            if (w.gymExercises.isEmpty()) {
                drawLine("No gym exercises logged.", 6f, true)
            } else {
                w.gymExercises.forEachIndexed { idx, ex ->
                    val sumVal = ex.sets.sum()
                    val unit = if (ex.measurementType == GymMeasurementType.REPS) "reps" else "s"
                    drawLine("${idx + 1}. ${ex.name} (${ex.sets.size} sets · $sumVal $unit)", 6f)
                    val setsStr = ex.sets.mapIndexed { sIdx, v -> "Set ${sIdx + 1}: $v $unit" }.joinToString(" | ")
                    if (setsStr.isNotEmpty()) drawLine(setsStr, 14f, true)
                    ex.notes?.let { drawLine("Notes: $it", 14f, true) }
                }
            }

            y += 4f
            drawSection("Overall Daily Summary", false)
            drawRow(
                "Outdoor",
                "%.2f km · %.1f min".format(t.totalOutdoorDistanceKm, t.totalOutdoorTimeMin)
            )
            drawRow(
                "Gym",
                "${t.totalGymSets} sets · ${t.totalGymReps} reps · ${FitnessCalculations.formatDurationSeconds(t.totalGymHoldSeconds)} holds"
            )
            y += 10f
        }

        fun finish() {
            page?.let { doc.finishPage(it) }
        }
    }

    fun generateDayPdfFile(context: Context, workout: WorkoutEntity): File {
        val doc = PdfDocument()
        val cursor = Cursor(doc, "Day ${workout.dayNumber} Report")
        cursor.drawTitle("Day ${workout.dayNumber} — Workout Summary", workout.date)
        cursor.drawDayBlock(workout)
        cursor.finish()

        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "fitlog-day-${workout.dayNumber}-${workout.date}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun generatePeriodPdfFile(
        context: Context,
        allWorkouts: List<WorkoutEntity>,
        title: String,
        startDate: String,
        endDate: String,
        slug: String
    ): File {
        val report = FitnessCalculations.computeReport(allWorkouts, startDate, endDate)
        val doc = PdfDocument()
        val cursor = Cursor(doc, title)
        cursor.drawTitle(
            title,
            "$startDate to $endDate · ${report.recordedDays} recorded / ${report.calendarDays} calendar days"
        )

        cursor.drawSection("Session 1 — Outdoor Totals & Averages", true)
        cursor.drawRow("Cycling", "%.2f km (avg %.2f km/day)".format(report.totalCyclingKm, report.avgCyclingKmPerRecordedDay))
        cursor.drawRow("Walking", "%.0f m · %.1f min".format(report.totalWalkingDistanceM, report.totalWalkingTimeMin))
        cursor.drawRow("Jogging", "%.0f m · %.1f min".format(report.totalJoggingDistanceM, report.totalJoggingTimeMin))
        cursor.drawRow("Running", "%.0f m · %.1f min".format(report.totalRunningDistanceM, report.totalRunningTimeMin))

        cursor.drawSection("Session 2 — Gym Totals & Averages", true)
        cursor.drawRow("Inclined Push-ups", "${report.totalInclinedPushups} reps (avg %.1f/day)".format(report.avgInclinedPushupsPerRecordedDay))
        cursor.drawRow("Knee Push-ups", "${report.totalKneePushups} reps (avg %.1f/day)".format(report.avgKneePushupsPerRecordedDay))
        cursor.drawRow("Plank", "${FitnessCalculations.formatDurationSeconds(report.totalPlankSeconds)} (${report.totalPlankSets} sets)")
        cursor.drawRow("Dead Hang — Normal", "${FitnessCalculations.formatDurationSeconds(report.totalNormalHangSeconds)} (${report.totalNormalHangSets} sets)")
        cursor.drawRow("Dead Hang — Wide", "${FitnessCalculations.formatDurationSeconds(report.totalWideHangSeconds)} (${report.totalWideHangSets} sets)")
        cursor.drawRow("Total Gym Sets", "${report.totalGymSets} sets", true)

        cursor.drawSection("Daily Workout Records (${report.filteredWorkouts.size})", false)
        report.filteredWorkouts.forEach { cursor.drawDayBlock(it) }

        cursor.finish()
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "$slug.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun sharePdfFile(context: Context, file: File, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }
}
