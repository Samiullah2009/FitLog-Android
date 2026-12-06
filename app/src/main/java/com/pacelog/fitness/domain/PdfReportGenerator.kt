package com.pacelog.fitness.domain

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.FileProvider
import com.pacelog.fitness.data.GymMeasurementType
import com.pacelog.fitness.data.WorkoutEntity
import com.pacelog.fitness.data.migrateLegacyWorkout
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

data class PdfSaveResult(
    val fileName: String,
    val displayLocation: String,
    val contentUri: Uri,
    val usedExactFolder: Boolean,
    val usedSdCard: Boolean
)

object PdfReportGenerator {
    private const val PAGE_W = 595 // A4 points
    private const val PAGE_H = 842
    private const val MARGIN_X = 42f
    private const val TOP_Y = 66f
    private const val BOTTOM_LIMIT = 785f

    private val darkText = Color.rgb(24, 33, 43)
    private val mutedText = Color.rgb(92, 106, 122)
    private val accentGreen = Color.rgb(14, 159, 110)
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

            val hAccent = Paint(sectionPaint).apply { textSize = 10f }
            canvas.drawText("StridePulse", MARGIN_X, 34f, hAccent)
            canvas.drawText(headerTitle, MARGIN_X + 64f, 34f, mutedPaint)
            val dateText = "Generated ${LocalDate.now()}"
            canvas.drawText(dateText, PAGE_W - MARGIN_X - mutedPaint.measureText(dateText), 34f, mutedPaint)
            canvas.drawLine(MARGIN_X, 42f, PAGE_W - MARGIN_X, 42f, linePaint)

            canvas.drawLine(MARGIN_X, 804f, PAGE_W - MARGIN_X, 804f, linePaint)
            canvas.drawText("StridePulse Personal Fitness Journal · Offline Export", MARGIN_X, 820f, mutedPaint)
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

        fun drawDayBlock(raw: WorkoutEntity, weightKg: Double) {
            val w = migrateLegacyWorkout(raw)
            val t = FitnessCalculations.computeDayTotals(w, weightKg)
            ensureSpace(64f)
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
                    drawLine(FitnessCalculations.formatEntryLine(idx, a), 6f)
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
            drawSection("Overall Daily Summary & Active Burn", false)
            drawRow(
                "Outdoor",
                "%.2f km · %.1f min (walk/jog/run)".format(t.totalOutdoorDistanceKm, t.totalOutdoorTimeMin)
            )
            drawRow(
                "Gym",
                "${t.totalGymSets} sets · ${t.totalGymReps} reps · ${FitnessCalculations.formatDurationSeconds(t.totalGymHoldSeconds)} holds"
            )
            drawRow(
                "Active Calories Burned (Min–Max)",
                "${t.totalCalories.minKcal} – ${t.totalCalories.maxKcal} kcal (Out: ${t.outdoorCalories.format()} · Gym: ${t.gymCalories.format()})",
                true
            )
            y += 10f
        }

        fun finish() {
            page?.let { doc.finishPage(it) }
        }
    }

    fun hasAllFilesAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            true
        }
    }

    fun createAllFilesAccessIntent(context: Context): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return runCatching {
            Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
        }.getOrElse {
            Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
        }
    }

    private fun findStorageRoots(context: Context): Pair<File?, File?> {
        var sdRoot: File? = null
        var primaryRoot: File? = null

        val sm = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && sm != null) {
            for (vol in sm.storageVolumes) {
                if (vol.state != Environment.MEDIA_MOUNTED) continue
                val dir = vol.directory ?: continue
                if (vol.isRemovable && !vol.isPrimary && sdRoot == null) {
                    sdRoot = dir
                } else if (vol.isPrimary && primaryRoot == null) {
                    primaryRoot = dir
                }
            }
        }

        if (sdRoot == null || primaryRoot == null) {
            val appDirs = context.getExternalFilesDirs(null)
            appDirs.forEachIndexed { idx, appDir ->
                if (appDir != null) {
                    val path = appDir.absolutePath
                    val rootPath = path.substringBefore("/Android/data")
                    if (rootPath.isNotBlank() && rootPath != path) {
                        val candidate = File(rootPath)
                        if (idx == 0 && primaryRoot == null) {
                            primaryRoot = candidate
                        } else if (idx > 0 && sdRoot == null && candidate.exists()) {
                            sdRoot = candidate
                        }
                    }
                }
            }
        }

        if (primaryRoot == null) {
            @Suppress("DEPRECATION")
            primaryRoot = Environment.getExternalStorageDirectory()
        }
        return sdRoot to primaryRoot
    }

    private fun persistPdfBytes(context: Context, fileName: String, pdfBytes: ByteArray): PdfSaveResult {
        val (sdRoot, primaryRoot) = findStorageRoots(context)

        // Priority 1: SD card/fitness log/pdf
        if (sdRoot != null) {
            try {
                val targetDir = File(sdRoot, "fitness log/pdf")
                if (targetDir.exists() || targetDir.mkdirs()) {
                    val outFile = File(targetDir, fileName)
                    FileOutputStream(outFile).use { it.write(pdfBytes) }
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                    return PdfSaveResult(
                        fileName = fileName,
                        displayLocation = "SD Card/fitness log/pdf/$fileName",
                        contentUri = uri,
                        usedExactFolder = true,
                        usedSdCard = true
                    )
                }
            } catch (_: Throwable) {
                // Fall through cleanly
            }
        }

        // Priority 2: Mobile storage/fitness log/pdf
        if (primaryRoot != null) {
            try {
                val targetDir = File(primaryRoot, "fitness log/pdf")
                if (targetDir.exists() || targetDir.mkdirs()) {
                    val outFile = File(targetDir, fileName)
                    FileOutputStream(outFile).use { it.write(pdfBytes) }
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
                    return PdfSaveResult(
                        fileName = fileName,
                        displayLocation = "Mobile storage/fitness log/pdf/$fileName",
                        contentUri = uri,
                        usedExactFolder = true,
                        usedSdCard = false
                    )
                }
            } catch (_: Throwable) {
                // Fall through cleanly
            }
        }

        // Priority 3 (Android 10-15 scoped storage fallback without special permissions)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val volumeNames = MediaStore.getExternalVolumeNames(context)
            val sdVolume = volumeNames.firstOrNull { it != MediaStore.VOLUME_EXTERNAL_PRIMARY }
            val orderedVolumes = listOfNotNull(sdVolume, MediaStore.VOLUME_EXTERNAL_PRIMARY)

            for (vol in orderedVolumes) {
                try {
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                        put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                        put(MediaStore.MediaColumns.RELATIVE_PATH, "Documents/fitness log/pdf")
                    }
                    val collection = MediaStore.Files.getContentUri(vol)
                    val uri = context.contentResolver.insert(collection, values)
                    if (uri != null) {
                        context.contentResolver.openOutputStream(uri)?.use { it.write(pdfBytes) }
                        val isSd = vol != MediaStore.VOLUME_EXTERNAL_PRIMARY
                        val labelPrefix = if (isSd) "SD Card/Documents" else "Mobile storage/Documents"
                        return PdfSaveResult(
                            fileName = fileName,
                            displayLocation = "$labelPrefix/fitness log/pdf/$fileName",
                            contentUri = uri,
                            usedExactFolder = false,
                            usedSdCard = isSd
                        )
                    }
                } catch (_: Throwable) {
                    // Try next volume
                }
            }
        }

        // Final guaranteed fallback in app cache
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { it.write(pdfBytes) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return PdfSaveResult(
            fileName = fileName,
            displayLocation = "App Cache/reports/$fileName",
            contentUri = uri,
            usedExactFolder = false,
            usedSdCard = false
        )
    }

    fun saveDayPdf(
        context: Context,
        workout: WorkoutEntity,
        weightKg: Double = 70.0,
        profileName: String = "Athlete"
    ): PdfSaveResult {
        val doc = PdfDocument()
        val cursor = Cursor(doc, "Day ${workout.dayNumber} Report · $profileName")
        cursor.drawTitle("Day ${workout.dayNumber} — Workout Summary", "${workout.date} · Profile: $profileName (${"%.1f".format(weightKg)} kg)")
        cursor.drawDayBlock(workout, weightKg)
        cursor.finish()

        val baos = ByteArrayOutputStream()
        doc.writeTo(baos)
        doc.close()

        return persistPdfBytes(
            context,
            "stridepulse-day-${workout.dayNumber}-${workout.date}.pdf",
            baos.toByteArray()
        )
    }

    fun savePeriodPdf(
        context: Context,
        allWorkouts: List<WorkoutEntity>,
        title: String,
        startDate: String,
        endDate: String,
        slug: String,
        weightKg: Double = 70.0,
        profileName: String = "Athlete"
    ): PdfSaveResult {
        val report = FitnessCalculations.computeReport(allWorkouts, startDate, endDate, weightKg)
        val doc = PdfDocument()
        val cursor = Cursor(doc, "$title · $profileName")
        cursor.drawTitle(
            title,
            "$profileName (${"%.1f".format(weightKg)} kg) · $startDate to $endDate · ${report.recordedDays}/${report.calendarDays} days"
        )

        cursor.drawSection("Active Calories Burned (MET Range)", true)
        cursor.drawRow("Total Workout Burn (Min–Max)", "${report.totalCaloriesMin} – ${report.totalCaloriesMax} kcal", true)
        cursor.drawRow("Average Active Burn / Day", "${report.avgCaloriesMinPerRecordedDay} – ${report.avgCaloriesMaxPerRecordedDay} kcal")
        cursor.drawRow("Peak Single-Day Max Burn", "${report.bestCaloriesDayMax} kcal")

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
        report.filteredWorkouts.forEach { cursor.drawDayBlock(it, weightKg) }

        cursor.finish()
        val baos = ByteArrayOutputStream()
        doc.writeTo(baos)
        doc.close()

        return persistPdfBytes(context, "$slug.pdf", baos.toByteArray())
    }

    fun openPdfUri(context: Context, uri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Open PDF"))
        }.onFailure {
            sharePdfUri(context, uri, "StridePulse PDF")
        }
    }

    fun sharePdfUri(context: Context, uri: Uri, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }
}
