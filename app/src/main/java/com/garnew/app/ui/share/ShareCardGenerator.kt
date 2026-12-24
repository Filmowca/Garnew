package com.garnew.app.ui.share

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.garnew.app.domain.model.ActivityRecord
import com.garnew.app.domain.model.FitnessAgeResult
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Generates crisp 1080×1350 PNG Share Cards on an offscreen Android Canvas in two styles:
 * - Material You Palette Card (warm gradient card with rounded frame),
 * - Transparent PNG Overlay (for pasting over photos / Instagram Stories).
 * Shares strictly via local `FileProvider` (`cacheDir/shares/`) + Android Share Sheet.
 */
@Singleton
class ShareCardGenerator @Inject constructor(
    @ApplicationContext private val context: Context
) {

    fun shareWorkoutCard(
        activity: ActivityRecord,
        resolvedTitle: String,
        transparent: Boolean,
        privacyTrimGps: Boolean,
        primaryColorArgb: Int,
        surfaceColorArgb: Int,
        onSurfaceColorArgb: Int
    ): Result<Unit> = runCatching {
        val bitmap = renderWorkoutBitmap(
            activity = activity,
            resolvedTitle = resolvedTitle,
            transparent = transparent,
            privacyTrimGps = privacyTrimGps,
            primaryColorArgb = primaryColorArgb,
            surfaceColorArgb = surfaceColorArgb,
            onSurfaceColorArgb = onSurfaceColorArgb
        )
        shareBitmap(bitmap, "garnew_workout_${activity.date}.png")
    }

    fun shareFitnessAgeCard(
        fitnessAge: FitnessAgeResult,
        titleLabel: String,
        transparent: Boolean,
        primaryColorArgb: Int,
        surfaceColorArgb: Int,
        onSurfaceColorArgb: Int
    ): Result<Unit> = runCatching {
        val bitmap = renderFitnessAgeBitmap(
            fitnessAge = fitnessAge,
            titleLabel = titleLabel,
            transparent = transparent,
            primaryColorArgb = primaryColorArgb,
            surfaceColorArgb = surfaceColorArgb,
            onSurfaceColorArgb = onSurfaceColorArgb
        )
        shareBitmap(bitmap, "garnew_fitness_age.png")
    }

    private fun renderWorkoutBitmap(
        activity: ActivityRecord,
        resolvedTitle: String,
        transparent: Boolean,
        privacyTrimGps: Boolean,
        primaryColorArgb: Int,
        surfaceColorArgb: Int,
        onSurfaceColorArgb: Int
    ): Bitmap {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val fgColor = if (transparent) Color.WHITE else onSurfaceColorArgb
        val accent = if (transparent) Color.parseColor("#8FE3B5") else primaryColorArgb

        if (!transparent) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    surfaceColorArgb,
                    blendColor(surfaceColorArgb, primaryColorArgb, 0.22f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), 64f, 64f, bgPaint)
        }

        // Brand badge
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 42f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            if (transparent) setShadowLayer(12f, 0f, 4f, Color.argb(180, 0, 0, 0))
        }
        canvas.drawText("GARNEW", 84f, 128f, brandPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fgColor
            textSize = 68f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            if (transparent) setShadowLayer(14f, 0f, 4f, Color.argb(180, 0, 0, 0))
        }
        canvas.drawText(resolvedTitle.take(26), 84f, 224f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(190, Color.red(fgColor), Color.green(fgColor), Color.blue(fgColor))
            textSize = 36f
            if (transparent) setShadowLayer(10f, 0f, 3f, Color.argb(160, 0, 0, 0))
        }
        canvas.drawText(activity.date.toString(), 84f, 282f, subPaint)

        // Draw GPS Route in center box
        val pts = if (privacyTrimGps && activity.gpsPoints.size >= 10) {
            val trim = (activity.gpsPoints.size * 0.15).roundToInt().coerceAtLeast(2)
            activity.gpsPoints.subList(trim, (activity.gpsPoints.size - trim).coerceAtLeast(trim + 2))
        } else {
            activity.gpsPoints
        }

        if (pts.size >= 3) {
            val minLat = pts.minOf { it.lat }
            val maxLat = pts.maxOf { it.lat }
            val minLon = pts.minOf { it.lon }
            val maxLon = pts.maxOf { it.lon }
            val latSpan = (maxLat - minLat).coerceAtLeast(0.0002)
            val lonSpan = (maxLon - minLon).coerceAtLeast(0.0002)
            val boxW = 860f
            val boxH = 540f
            val scale = min(boxW / lonSpan, boxH / latSpan)
            val xOff = (w - (lonSpan * scale).toFloat()) / 2f
            val yOff = 340f + (boxH - (latSpan * scale).toFloat()) / 2f

            val routePath = Path()
            pts.forEachIndexed { idx, p ->
                val x = xOff + ((p.lon - minLon) * scale).toFloat()
                val y = yOff + ((maxLat - p.lat) * scale).toFloat()
                if (idx == 0) routePath.moveTo(x, y) else routePath.lineTo(x, y)
            }

            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 28f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                color = Color.argb(70, Color.red(accent), Color.green(accent), Color.blue(accent))
            }
            val routePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 14f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                color = accent
            }
            canvas.drawPath(routePath, glowPaint)
            canvas.drawPath(routePath, routePaint)
        }

        // Key metrics row at bottom
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fgColor
            textSize = 84f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            if (transparent) setShadowLayer(16f, 0f, 4f, Color.argb(200, 0, 0, 0))
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(180, Color.red(fgColor), Color.green(fgColor), Color.blue(fgColor))
            textSize = 34f
            if (transparent) setShadowLayer(10f, 0f, 3f, Color.argb(160, 0, 0, 0))
        }

        val distStr = if (activity.distanceMeters > 0) String.format(Locale.US, "%.2f km", activity.distanceKm) else "${activity.durationMin} min"
        val paceStr = if (activity.paceMinPerKm > 0.5) {
            val sec = (activity.paceMinPerKm * 60).roundToInt()
            String.format(Locale.US, "%d:%02d /km", sec / 60, sec % 60)
        } else "${activity.calories} kcal"

        canvas.drawText(distStr, 84f, 1080f, valuePaint)
        canvas.drawText("DISTANCE", 84f, 1130f, labelPaint)

        canvas.drawText("${activity.durationMin} min", 560f, 1080f, valuePaint)
        canvas.drawText("DURATION", 560f, 1130f, labelPaint)

        canvas.drawText(paceStr, 84f, 1245f, valuePaint.apply { textSize = 56f })
        canvas.drawText("${activity.avgHr} bpm", 560f, 1245f, valuePaint)

        return bmp
    }

    private fun renderFitnessAgeBitmap(
        fitnessAge: FitnessAgeResult,
        titleLabel: String,
        transparent: Boolean,
        primaryColorArgb: Int,
        surfaceColorArgb: Int,
        onSurfaceColorArgb: Int
    ): Bitmap {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val fgColor = if (transparent) Color.WHITE else onSurfaceColorArgb
        val accent = if (transparent) Color.parseColor("#8FE3B5") else primaryColorArgb

        if (!transparent) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    surfaceColorArgb,
                    blendColor(surfaceColorArgb, primaryColorArgb, 0.25f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), 64f, 64f, bgPaint)
        }

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("GARNEW • $titleLabel", w / 2f, 160f, brandPaint)

        // Draw M3 Expressive Soft Scallop shape in center
        val cx = w / 2f
        val cy = 620f
        val baseR = 300f
        val scallopPath = Path()
        val steps = 180
        for (i in 0..steps) {
            val theta = (i.toDouble() / steps) * 2.0 * PI
            val r = baseR * (1.0 + 0.075 * cos(10.0 * theta))
            val x = cx + (r * cos(theta)).toFloat()
            val y = cy + (r * sin(theta)).toFloat()
            if (i == 0) scallopPath.moveTo(x, y) else scallopPath.lineTo(x, y)
        }
        scallopPath.close()

        val scallopPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (transparent) Color.argb(65, 143, 227, 181) else Color.argb(55, Color.red(accent), Color.green(accent), Color.blue(accent))
        }
        val scallopStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 10f
            color = accent
        }
        canvas.drawPath(scallopPath, scallopPaint)
        canvas.drawPath(scallopPath, scallopStroke)

        val agePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fgColor
            textSize = 188f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            if (transparent) setShadowLayer(16f, 0f, 4f, Color.argb(200, 0, 0, 0))
        }
        canvas.drawText(String.format(Locale.US, "%.1f", fitnessAge.fitnessAge), cx, cy + 62f, agePaint)

        val deltaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 68f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(fitnessAge.formattedDelta, cx, 1060f, deltaPaint)

        val pacePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(210, Color.red(fgColor), Color.green(fgColor), Color.blue(fgColor))
            textSize = 46f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(fitnessAge.agingPaceLabel, cx, 1145f, pacePaint)

        return bmp
    }

    private fun shareBitmap(bitmap: Bitmap, fileName: String) {
        val dir = File(context.cacheDir, "shares").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "Garnew").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun blendColor(c1: Int, c2: Int, ratio: Float): Int {
        val inv = 1f - ratio
        val r = (Color.red(c1) * inv + Color.red(c2) * ratio).roundToInt()
        val g = (Color.green(c1) * inv + Color.green(c2) * ratio).roundToInt()
        val b = (Color.blue(c1) * inv + Color.blue(c2) * ratio).roundToInt()
        return Color.rgb(r, g, b)
    }
}
