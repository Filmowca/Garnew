package com.garnew.app.data.report

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.garnew.app.domain.engine.ReadinessEngine
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.IllnessEpisode
import com.garnew.app.domain.model.PainLog
import com.garnew.app.domain.model.WeightTrendResult
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Native 1-page A4 (`595x842 pt`) Health Summary PDF generator built on `android.graphics.pdf.PdfDocument`
 * (zero third-party PDF libraries). Draws clean summary metrics, vector RHR/HRV trend graph,
 * illness episodes & pain logs, optional privacy exclusions, and clear non-medical disclaimer.
 */
@Singleton
class HealthPdfReportGenerator @Inject constructor(
    @ApplicationContext private val context: Context
) {

    data class ReportInput(
        val periodDays: Int,
        val metrics: List<DailyMetric>,
        val weightTrend: WeightTrendResult?,
        val episodes: List<IllnessEpisode>,
        val painLogs: List<PainLog>,
        val excludeWeight: Boolean,
        val excludeCycle: Boolean,
        val disclaimerText: String
    )

    fun exportToUri(uri: Uri, input: ReportInput): Result<Unit> = runCatching {
        val doc = buildDocument(input)
        try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                doc.writeTo(out)
            } ?: error("Output stream unavailable")
        } finally {
            doc.close()
        }
    }

    fun sharePdf(input: ReportInput): Result<Unit> = runCatching {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "garnew_health_summary_${LocalDate.now()}.pdf")
        val doc = buildDocument(input)
        try {
            FileOutputStream(file).use { out -> doc.writeTo(out) }
        } finally {
            doc.close()
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "Garnew Health Summary PDF").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun buildDocument(input: ReportInput): PdfDocument {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val slice = input.metrics.takeLast(input.periodDays)
        val today = LocalDate.now()
        val fromDate = slice.firstOrNull()?.date ?: today.minusDays(input.periodDays.toLong())

        // Paints
        val bgPaint = Paint().apply { color = Color.WHITE }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#18362D")
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#54625D")
            textSize = 10f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#236657")
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2623")
            textSize = 10f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5C6864")
            textSize = 8.5f
        }
        val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F3F7F5")
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DCE5E1")
            strokeWidth = 1f
        }

        canvas.drawRect(0f, 0f, 595f, 842f, bgPaint)

        // Header
        canvas.drawText("GARNEW — Personal Health Summary", 40f, 52f, titlePaint)
        canvas.drawText(
            "Period: $fromDate to $today (${slice.size} days)  •  Generated: $today  •  100% Local On-Device Report",
            40f,
            70f,
            subtitlePaint
        )
        canvas.drawLine(40f, 82f, 555f, 82f, dividerPaint)

        // Section 1: Key Biomarker Summary Grid (2 rows x 3 cards)
        var y = 104f
        canvas.drawText("1. Biomarker Summary (Average & Min–Max)", 40f, y, sectionPaint)
        y += 14f

        if (slice.isNotEmpty()) {
            val avgRhr = slice.map { it.rhr }.average().roundToInt()
            val rhrRange = "${slice.minOf { it.rhr }}–${slice.maxOf { it.rhr }} bpm"
            val avgHrv = slice.map { it.hrv }.average().roundToInt()
            val hrvRange = "${slice.minOf { it.hrv }.roundToInt()}–${slice.maxOf { it.hrv }.roundToInt()} ms"
            val avgSleep = slice.map { it.sleepDurationMin }.average().roundToInt()
            val sleepRange = "${ReadinessEngine.formatDuration(slice.minOf { it.sleepDurationMin })}–${ReadinessEngine.formatDuration(slice.maxOf { it.sleepDurationMin })}"
            val avgSpo2 = String.format(Locale.US, "%.1f%%", slice.map { it.spo2 }.average())
            val spo2Range = "${String.format(Locale.US, "%.1f", slice.minOf { it.spo2 })}–${String.format(Locale.US, "%.1f", slice.maxOf { it.spo2 })}%"
            val avgResp = String.format(Locale.US, "%.1f /min", slice.map { it.respirationRate }.average())
            val respRange = "${String.format(Locale.US, "%.1f", slice.minOf { it.respirationRate })}–${String.format(Locale.US, "%.1f", slice.maxOf { it.respirationRate })}"

            val weightVal = if (!input.excludeWeight && input.weightTrend != null) {
                String.format(Locale.US, "%.1f kg", input.weightTrend.latestTrendKg)
            } else {
                "Excluded"
            }
            val weightRange = if (!input.excludeWeight && input.weightTrend != null) {
                val sign = if (input.weightTrend.weeklyRateKg > 0) "+" else ""
                "Trend $sign${String.format(Locale.US, "%.2f", input.weightTrend.weeklyRateKg)} kg/wk"
            } else {
                "Private"
            }

            val cells = listOf(
                Triple("Resting Heart Rate", "$avgRhr bpm", rhrRange),
                Triple("Overnight HRV", "$avgHrv ms", hrvRange),
                Triple("Sleep Duration", ReadinessEngine.formatDuration(avgSleep), sleepRange),
                Triple("Blood Oxygen (SpO2)", avgSpo2, spo2Range),
                Triple("Respiration Rate", avgResp, respRange),
                Triple("Smoothed Weight", weightVal, weightRange)
            )
            val cardW = 162f
            val cardH = 62f
            cells.forEachIndexed { idx, (label, bigVal, rangeTxt) ->
                val col = idx % 3
                val row = idx / 3
                val left = 40f + col * (cardW + 14f)
                val top = y + row * (cardH + 10f)
                canvas.drawRoundRect(RectF(left, top, left + cardW, top + cardH), 10f, 10f, cardFill)
                canvas.drawText(label, left + 10f, top + 16f, mutedPaint)
                canvas.drawText(
                    bigVal,
                    left + 10f,
                    top + 38f,
                    Paint(bodyPaint).apply { textSize = 15f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
                )
                canvas.drawText(rangeTxt, left + 10f, top + 53f, mutedPaint)
            }
            y += cardH * 2 + 34f
        }

        // Section 2: Vector RHR & HRV Trend Graph
        canvas.drawText("2. Overnight HRV (green) & Resting Heart Rate (coral) Trend", 40f, y, sectionPaint)
        y += 12f
        val chartRect = RectF(40f, y, 555f, y + 148f)
        canvas.drawRoundRect(chartRect, 10f, 10f, cardFill)
        if (slice.size >= 2) {
            drawVectorTrend(
                canvas = canvas,
                rect = RectF(chartRect.left + 18f, chartRect.top + 18f, chartRect.right - 18f, chartRect.bottom - 22f),
                values = slice.map { it.hrv },
                color = Color.parseColor("#1F7A54")
            )
            drawVectorTrend(
                canvas = canvas,
                rect = RectF(chartRect.left + 18f, chartRect.top + 18f, chartRect.right - 18f, chartRect.bottom - 22f),
                values = slice.map { it.rhr.toDouble() },
                color = Color.parseColor("#C4423C")
            )
            canvas.drawText(fromDate.toString(), chartRect.left + 18f, chartRect.bottom - 6f, mutedPaint)
            canvas.drawText(today.toString(), chartRect.right - 68f, chartRect.bottom - 6f, mutedPaint)
        }
        y = chartRect.bottom + 28f

        // Section 3: Logged Illness Episodes & Recovery Mode
        canvas.drawText("3. Logged Illness Episodes & Symptoms", 40f, y, sectionPaint)
        y += 16f
        if (input.episodes.isEmpty()) {
            canvas.drawText("No illness or Recovery Mode episodes recorded in this period.", 40f, y, bodyPaint)
            y += 18f
        } else {
            input.episodes.take(6).forEach { ep ->
                val endStr = ep.endDate?.toString() ?: "ongoing"
                val syms = ep.symptoms.joinToString(", ").ifBlank { "Recovery Mode" }
                canvas.drawText("• ${ep.startDate} – $endStr: $syms", 44f, y, bodyPaint)
                y += 15f
            }
            y += 6f
        }

        // Section 4: Body Pain Map Logs
        y += 8f
        canvas.drawText("4. Body Pain / Injury Map Entries (Last 30 Days)", 40f, y, sectionPaint)
        y += 16f
        val recentPain = input.painLogs.take(8)
        if (recentPain.isEmpty()) {
            canvas.drawText("No body pain entries logged.", 40f, y, bodyPaint)
            y += 18f
        } else {
            recentPain.forEach { p ->
                val sev = when (p.severity) {
                    3 -> "Strong"
                    2 -> "Moderate"
                    else -> "Mild"
                }
                val notePart = if (p.note.isNotBlank()) " — ${p.note.take(48)}" else ""
                canvas.drawText("• ${p.date}: ${p.region.name.replace('_', ' ')} ($sev)$notePart", 44f, y, bodyPaint)
                y += 15f
            }
        }

        // Footer Disclaimer
        canvas.drawLine(40f, 780f, 555f, 780f, dividerPaint)
        val discLines = wrapText(input.disclaimerText, 96)
        var fy = 796f
        discLines.take(3).forEach { line ->
            canvas.drawText(line, 40f, fy, mutedPaint)
            fy += 12f
        }

        doc.finishPage(page)
        return doc
    }

    private fun drawVectorTrend(canvas: Canvas, rect: RectF, values: List<Double>, color: Int) {
        val minV = values.minOrNull() ?: 0.0
        val maxV = max(values.maxOrNull() ?: 1.0, minV + 1.0)
        val stepX = rect.width() / (values.size - 1).coerceAtLeast(1)
        val path = Path()
        values.forEachIndexed { idx, v ->
            val x = rect.left + idx * stepX
            val norm = ((v - minV) / (maxV - minV)).toFloat().coerceIn(0f, 1f)
            val y = rect.bottom - norm * rect.height()
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        canvas.drawPath(path, paint)
    }

    private fun wrapText(text: String, maxChars: Int): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (w in words) {
            if (current.length + w.length + 1 > maxChars) {
                lines += current.toString()
                current = StringBuilder(w)
            } else {
                if (current.isNotEmpty()) current.append(' ')
                current.append(w)
            }
        }
        if (current.isNotEmpty()) lines += current.toString()
        return lines
    }
}
