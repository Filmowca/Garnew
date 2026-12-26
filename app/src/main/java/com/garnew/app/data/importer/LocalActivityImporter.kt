package com.garnew.app.data.importer

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.garnew.app.data.local.encodeGpsPoints
import com.garnew.app.data.local.encodeSeries
import com.garnew.app.data.local.encodeSplits
import com.garnew.app.data.local.entity.ActivityEntity
import com.garnew.app.domain.model.ActivitySeriesPoint
import com.garnew.app.domain.model.ActivitySplit
import com.garnew.app.domain.model.GpsPoint
import com.garnew.app.domain.text.CanonicalTags
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import java.util.zip.ZipInputStream
import javax.inject.Inject
import javax.inject.Singleton
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 100% local, offline, SAF-based importer for Garmin/standard `.GPX` (XML) and `.FIT` (binary)
 * workout files. Zero storage permissions required; pure Kotlin with no external SDK bloat.
 */
@Singleton
class LocalActivityImporter @Inject constructor(
    @ApplicationContext private val context: Context
) {

    fun importFromUri(uri: Uri): Result<ActivityEntity> = runCatching {
        val displayName = resolveDisplayName(uri) ?: "workout"
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Could not read file")
        parseBytes(bytes, displayName)
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
    }

    companion object {
        private const val FIT_EPOCH_OFFSET_SEC = 631065600L // 1989-12-31T00:00:00Z
        private const val SEMICIRCLE_TO_DEG = 180.0 / 2147483648.0

        /**
         * Unpacks Garmin's `.zip` archive returned by `/download-service/files/activity/{id}`
         * when present (magic bytes `PK`), returning the inner `.fit` bytes, or returns raw bytes as-is.
         */
        fun extractFitFromZipIfNeeded(bytes: ByteArray): ByteArray {
            if (bytes.size >= 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()) {
                runCatching {
                    ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                        var entry = zis.nextEntry
                        while (entry != null) {
                            if (!entry.isDirectory && entry.name.endsWith(".fit", ignoreCase = true)) {
                                return zis.readBytes()
                            }
                            entry = zis.nextEntry
                        }
                    }
                }
            }
            return bytes
        }

        /**
         * Pure-Kotlin entrypoint usable in JVM unit tests without Android Context.
         */
        fun parseBytes(bytes: ByteArray, fileName: String = "workout"): ActivityEntity {
            require(bytes.isNotEmpty()) { "File is empty" }
            val unpacked = extractFitFromZipIfNeeded(bytes)
            val lower = fileName.lowercase()
            return when {
                isFitFile(unpacked) || lower.endsWith(".fit") -> parseFit(unpacked, fileName)
                else -> parseGpx(unpacked, fileName)
            }
        }

        private fun isFitFile(bytes: ByteArray): Boolean {
            if (bytes.size < 14) return false
            val headerSize = bytes[0].toInt() and 0xFF
            if (headerSize != 12 && headerSize != 14) return false
            return bytes[8] == '.'.code.toByte() &&
                bytes[9] == 'F'.code.toByte() &&
                bytes[10] == 'I'.code.toByte() &&
                bytes[11] == 'T'.code.toByte()
        }

        internal data class RawTrackPoint(
            val lat: Double?,
            val lon: Double?,
            val ele: Double?,
            val timeSec: Long?,
            val hr: Int?,
            val cadence: Int?,
            val power: Int?
        )

        /**
         * Parses standard GPX 1.0/1.1 XML including Garmin TrackPointExtension (`hr`, `cad`, `power`).
         */
        fun parseGpx(bytes: ByteArray, fileName: String): ActivityEntity {
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = false
            }
            val doc = factory.newDocumentBuilder().parse(ByteArrayInputStream(bytes))
            val nameNodes = doc.getElementsByTagName("name")
            val trackName = if (nameNodes.length > 0) {
                nameNodes.item(0).textContent?.trim().orEmpty()
            } else {
                ""
            }.ifBlank { fileName.substringBeforeLast('.').ifBlank { "GPX Workout" } }

            val typeNodes = doc.getElementsByTagName("type")
            val rawType = if (typeNodes.length > 0) typeNodes.item(0).textContent?.trim().orEmpty() else ""

            val trkpts = doc.getElementsByTagName("trkpt")
            val points = mutableListOf<RawTrackPoint>()
            for (i in 0 until trkpts.length) {
                val node = trkpts.item(i)
                val attrs = node.attributes
                val lat = attrs?.getNamedItem("lat")?.nodeValue?.toDoubleOrNull()
                val lon = attrs?.getNamedItem("lon")?.nodeValue?.toDoubleOrNull()
                var ele: Double? = null
                var timeSec: Long? = null
                var hr: Int? = null
                var cad: Int? = null
                var power: Int? = null

                val children = node.childNodes
                for (c in 0 until children.length) {
                    val child = children.item(c)
                    val tag = child.nodeName.substringAfter(':').lowercase()
                    when (tag) {
                        "ele" -> ele = child.textContent?.trim()?.toDoubleOrNull()
                        "time" -> timeSec = runCatching { Instant.parse(child.textContent.trim()).epochSecond }.getOrNull()
                        "extensions" -> {
                            val ext = extractExtensionValues(child)
                            if (ext.hr != null) hr = ext.hr
                            if (ext.cadence != null) cad = ext.cadence
                            if (ext.power != null) power = ext.power
                        }
                    }
                }
                points += RawTrackPoint(lat, lon, ele, timeSec, hr, cad, power)
            }

            require(points.isNotEmpty()) { "No GPX trackpoints found" }
            return buildActivityFromTrackPoints(
                name = trackName,
                rawSport = rawType,
                points = points,
                source = "GPX"
            )
        }

        private data class ExtVals(val hr: Int?, val cadence: Int?, val power: Int?)

        private fun extractExtensionValues(node: org.w3c.dom.Node): ExtVals {
            var hr: Int? = null
            var cad: Int? = null
            var power: Int? = null
            fun walk(n: org.w3c.dom.Node) {
                val tag = n.nodeName.substringAfter(':').lowercase()
                when (tag) {
                    "hr", "heartrate" -> hr = n.textContent?.trim()?.toIntOrNull()
                    "cad", "cadence", "runcadence" -> cad = n.textContent?.trim()?.toIntOrNull()
                    "power", "watts" -> power = n.textContent?.trim()?.toIntOrNull()
                }
                val children = n.childNodes
                for (i in 0 until children.length) walk(children.item(i))
            }
            walk(node)
            return ExtVals(hr, cad, power)
        }

        private data class FitFieldDef(val fieldNum: Int, val size: Int, val baseType: Int)
        private data class FitMsgDef(val globalMsgNum: Int, val bigEndian: Boolean, val fields: List<FitFieldDef>)

        /**
         * Lightweight binary Garmin `.FIT` decoder supporting definition/data messages,
         * Record messages (global 20: timestamp, lat/lon semicircles, altitude, HR, cadence, power)
         * and Session messages (global 18: sport, total distance, elapsed time, avg HR).
         */
        fun parseFit(bytes: ByteArray, fileName: String): ActivityEntity {
            require(isFitFile(bytes)) { "Invalid .FIT header" }
            val headerSize = bytes[0].toInt() and 0xFF
            val dataSize = ByteBuffer.wrap(bytes, 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
            val endOffset = (headerSize + dataSize).coerceAtMost(bytes.size)

            val defs = HashMap<Int, FitMsgDef>()
            val points = mutableListOf<RawTrackPoint>()
            var sessionSport: String? = null
            var sessionDurationSec: Int? = null
            var sessionDistanceM: Double? = null
            var sessionAvgHr: Int? = null
            var sessionTimestamp: Long? = null

            var pos = headerSize
            while (pos < endOffset) {
                val recordHeader = bytes[pos++].toInt() and 0xFF
                val isCompressed = (recordHeader and 0x80) != 0
                if (isCompressed) {
                    val localType = (recordHeader shr 5) and 0x03
                    val def = defs[localType] ?: break
                    val totalSize = def.fields.sumOf { it.size }
                    if (pos + totalSize > endOffset) break
                    pos += totalSize
                    continue
                }
                val isDefinition = (recordHeader and 0x40) != 0
                val hasDevFields = (recordHeader and 0x20) != 0
                val localType = recordHeader and 0x0F

                if (isDefinition) {
                    if (pos + 5 > endOffset) break
                    pos++ // reserved
                    val arch = bytes[pos++].toInt() and 0xFF
                    val bigEndian = arch == 1
                    val g0 = bytes[pos++].toInt() and 0xFF
                    val g1 = bytes[pos++].toInt() and 0xFF
                    val globalMsg = if (bigEndian) (g0 shl 8) or g1 else (g1 shl 8) or g0
                    val numFields = bytes[pos++].toInt() and 0xFF
                    val fieldDefs = mutableListOf<FitFieldDef>()
                    for (f in 0 until numFields) {
                        if (pos + 3 > endOffset) break
                        val fNum = bytes[pos++].toInt() and 0xFF
                        val fSize = bytes[pos++].toInt() and 0xFF
                        val fType = bytes[pos++].toInt() and 0xFF
                        fieldDefs += FitFieldDef(fNum, fSize, fType)
                    }
                    if (hasDevFields && pos < endOffset) {
                        val numDev = bytes[pos++].toInt() and 0xFF
                        for (d in 0 until numDev) {
                            if (pos + 3 > endOffset) break
                            val devSize = bytes[pos + 1].toInt() and 0xFF
                            pos += 3
                            fieldDefs += FitFieldDef(-1, devSize, 0)
                        }
                    }
                    defs[localType] = FitMsgDef(globalMsg, bigEndian, fieldDefs)
                } else {
                    val def = defs[localType] ?: break
                    val totalSize = def.fields.sumOf { it.size }
                    if (pos + totalSize > endOffset) break

                    when (def.globalMsgNum) {
                        20 -> { // Record message
                            var ts: Long? = null
                            var lat: Double? = null
                            var lon: Double? = null
                            var alt: Double? = null
                            var hr: Int? = null
                            var cad: Int? = null
                            var pwr: Int? = null
                            var cursor = pos
                            for (fd in def.fields) {
                                when (fd.fieldNum) {
                                    253 -> {
                                        val v = readUInt32(bytes, cursor, fd.size, def.bigEndian)
                                        if (v != null && v != 0xFFFFFFFFL) ts = v + FIT_EPOCH_OFFSET_SEC
                                    }
                                    0 -> {
                                        val v = readSInt32(bytes, cursor, fd.size, def.bigEndian)
                                        if (v != null && v != 0x7FFFFFFF) lat = v * SEMICIRCLE_TO_DEG
                                    }
                                    1 -> {
                                        val v = readSInt32(bytes, cursor, fd.size, def.bigEndian)
                                        if (v != null && v != 0x7FFFFFFF) lon = v * SEMICIRCLE_TO_DEG
                                    }
                                    2, 78 -> {
                                        val v = readUInt(bytes, cursor, fd.size, def.bigEndian)
                                        if (v != null && v != 0xFFFFL && v != 0xFFFFFFFFL) {
                                            alt = v / 5.0 - 500.0
                                        }
                                    }
                                    3 -> {
                                        val v = bytes[cursor].toInt() and 0xFF
                                        if (v in 30..240) hr = v
                                    }
                                    4 -> {
                                        val v = bytes[cursor].toInt() and 0xFF
                                        if (v in 1..254) cad = v
                                    }
                                    7 -> {
                                        val v = readUInt(bytes, cursor, fd.size, def.bigEndian)
                                        if (v != null && v in 1L..2500L) pwr = v.toInt()
                                    }
                                }
                                cursor += fd.size
                            }
                            if (lat != null || hr != null || ts != null) {
                                points += RawTrackPoint(lat, lon, alt, ts, hr, cad, pwr)
                            }
                        }
                        18 -> { // Session message
                            var cursor = pos
                            for (fd in def.fields) {
                                when (fd.fieldNum) {
                                    253 -> {
                                        val v = readUInt32(bytes, cursor, fd.size, def.bigEndian)
                                        if (v != null && v != 0xFFFFFFFFL) sessionTimestamp = v + FIT_EPOCH_OFFSET_SEC
                                    }
                                    5 -> {
                                        val sportEnum = bytes[cursor].toInt() and 0xFF
                                        sessionSport = when (sportEnum) {
                                            1 -> "running"
                                            2 -> "cycling"
                                            5 -> "swimming"
                                            11, 17 -> "walking"
                                            10 -> "strength"
                                            else -> "running"
                                        }
                                    }
                                    7 -> {
                                        val v = readUInt32(bytes, cursor, fd.size, def.bigEndian)
                                        if (v != null && v != 0xFFFFFFFFL) sessionDurationSec = (v / 1000L).toInt()
                                    }
                                    9 -> {
                                        val v = readUInt32(bytes, cursor, fd.size, def.bigEndian)
                                        if (v != null && v != 0xFFFFFFFFL) sessionDistanceM = v / 100.0
                                    }
                                    16 -> {
                                        val v = bytes[cursor].toInt() and 0xFF
                                        if (v in 30..240) sessionAvgHr = v
                                    }
                                }
                                cursor += fd.size
                            }
                        }
                    }
                    pos += totalSize
                }
            }

            val cleanName = fileName.substringBeforeLast('.').ifBlank { "FIT Workout" }
            if (points.isNotEmpty()) {
                return buildActivityFromTrackPoints(
                    name = cleanName,
                    rawSport = sessionSport.orEmpty(),
                    points = points,
                    source = "FIT",
                    overrideDistanceM = sessionDistanceM,
                    overrideDurationSec = sessionDurationSec,
                    overrideAvgHr = sessionAvgHr
                )
            }

            // Fallback when a FIT file only carries a Session summary message
            require(sessionDurationSec != null || sessionDistanceM != null) {
                "No readable records found in .FIT file"
            }
            val date = sessionTimestamp?.let {
                Instant.ofEpochSecond(it).atZone(ZoneId.systemDefault()).toLocalDate()
            } ?: LocalDate.now()
            val durationMin = ((sessionDurationSec ?: 1800) / 60).coerceAtLeast(1)
            val avgHr = sessionAvgHr ?: 140
            val canonicalType = mapSportType(sessionSport.orEmpty(), sessionDistanceM ?: 0.0, durationMin)
            val load = ((durationMin * (avgHr / 145.0) * 1.4).roundToInt()).coerceIn(15, 250)
            return ActivityEntity(
                id = "import_fit_${UUID.randomUUID()}",
                dateIso = date.toString(),
                name = cleanName,
                type = canonicalType,
                durationMin = durationMin,
                distanceMeters = sessionDistanceM ?: 0.0,
                avgHr = avgHr,
                calories = (durationMin * 9.5).roundToInt(),
                trainingLoad = load,
                maxHr = (avgHr + 18).coerceAtMost(200),
                aerobicEffect = (load / 26.0).coerceIn(1.0, 5.0),
                anaerobicEffect = (load / 65.0).coerceIn(0.2, 4.0),
                source = "FIT"
            )
        }

        private fun buildActivityFromTrackPoints(
            name: String,
            rawSport: String,
            points: List<RawTrackPoint>,
            source: String,
            overrideDistanceM: Double? = null,
            overrideDurationSec: Int? = null,
            overrideAvgHr: Int? = null
        ): ActivityEntity {
            var totalDist = 0.0
            var elevGain = 0.0
            val validTimes = points.mapNotNull { it.timeSec }
            val startTime = validTimes.minOrNull()
            val endTime = validTimes.maxOrNull()
            val computedDurationSec = if (startTime != null && endTime != null && endTime > startTime) {
                (endTime - startTime).toInt()
            } else {
                points.size * 5
            }
            val durationSec = overrideDurationSec?.takeIf { it > 0 } ?: computedDurationSec.coerceAtLeast(60)
            val durationMin = (durationSec / 60.0).roundToInt().coerceAtLeast(1)

            val splits = mutableListOf<ActivitySplit>()
            var splitStartDist = 0.0
            var splitStartTime = startTime ?: 0L
            var splitHrSum = 0
            var splitHrCount = 0
            var splitIdx = 1

            val gpsOut = mutableListOf<GpsPoint>()
            val seriesOut = mutableListOf<ActivitySeriesPoint>()
            val step = max(1, points.size / 60)

            for (i in points.indices) {
                val p = points[i]
                var segDist = 0.0
                var segSec = 5.0
                if (i > 0) {
                    val prev = points[i - 1]
                    if (prev.lat != null && prev.lon != null && p.lat != null && p.lon != null) {
                        segDist = haversineMeters(prev.lat, prev.lon, p.lat, p.lon)
                        if (segDist < 5000.0) totalDist += segDist
                    }
                    if (prev.ele != null && p.ele != null && p.ele > prev.ele) {
                        val diff = p.ele - prev.ele
                        if (diff < 30.0) elevGain += diff
                    }
                    if (prev.timeSec != null && p.timeSec != null && p.timeSec > prev.timeSec) {
                        segSec = (p.timeSec - prev.timeSec).toDouble()
                    }
                }
                if (p.hr != null) {
                    splitHrSum += p.hr
                    splitHrCount++
                }

                val paceSec = if (segDist > 1.5 && segSec > 0.0) {
                    ((segSec / segDist) * 1000.0).roundToInt().coerceIn(150, 1200)
                } else 360

                if (i % step == 0 || i == points.lastIndex) {
                    if (p.lat != null && p.lon != null) {
                        gpsOut += GpsPoint(
                            lat = p.lat,
                            lon = p.lon,
                            hr = p.hr ?: 0,
                            paceSecPerKm = paceSec,
                            elevationM = p.ele ?: 0.0
                        )
                    }
                    val minOff = if (startTime != null && p.timeSec != null) {
                        (p.timeSec - startTime) / 60.0
                    } else {
                        (i.toDouble() / points.size.coerceAtLeast(1)) * durationMin
                    }
                    seriesOut += ActivitySeriesPoint(
                        minuteOffset = (minOff * 10.0).roundToInt() / 10.0,
                        hr = p.hr ?: 0,
                        paceSecPerKm = paceSec,
                        elevationM = ((p.ele ?: 0.0) * 10.0).roundToInt() / 10.0,
                        cadence = p.cadence ?: 0,
                        powerWatts = p.power ?: 0
                    )
                }

                if (totalDist - splitStartDist >= 1000.0) {
                    val splitDist = totalDist - splitStartDist
                    val curTime = p.timeSec ?: (splitStartTime + (durationSec * (splitDist / totalDist.coerceAtLeast(1.0))).toLong())
                    val splitSec = (curTime - splitStartTime).toInt().coerceAtLeast(60)
                    val splitPace = ((splitSec / (splitDist / 1000.0))).roundToInt().coerceIn(150, 1200)
                    splits += ActivitySplit(
                        index = splitIdx++,
                        distanceMeters = splitDist,
                        durationSec = splitSec,
                        avgHr = if (splitHrCount > 0) splitHrSum / splitHrCount else 0,
                        paceSecPerKm = splitPace
                    )
                    splitStartDist = totalDist
                    splitStartTime = curTime
                    splitHrSum = 0
                    splitHrCount = 0
                }
            }

            val finalDist = overrideDistanceM?.takeIf { it > 0.0 } ?: totalDist
            val hrVals = points.mapNotNull { it.hr }
            val avgHr = overrideAvgHr ?: if (hrVals.isNotEmpty()) hrVals.average().roundToInt() else 138
            val maxHr = hrVals.maxOrNull() ?: (avgHr + 18).coerceAtMost(200)
            val cadVals = points.mapNotNull { it.cadence }
            val pwrVals = points.mapNotNull { it.power }
            val canonicalType = mapSportType(rawSport, finalDist, durationMin)
            val load = ((durationMin * (avgHr / 142.0) * 1.45).roundToInt()).coerceIn(15, 280)
            val date = startTime?.let {
                Instant.ofEpochSecond(it).atZone(ZoneId.systemDefault()).toLocalDate()
            } ?: LocalDate.now()

            return ActivityEntity(
                id = "import_${source.lowercase()}_${UUID.randomUUID()}",
                dateIso = date.toString(),
                name = name,
                type = canonicalType,
                durationMin = durationMin,
                distanceMeters = finalDist,
                avgHr = avgHr,
                calories = (durationMin * (avgHr / 14.5)).roundToInt().coerceAtLeast(40),
                trainingLoad = load,
                maxHr = maxHr,
                elevationGainMeters = elevGain.roundToInt().toDouble(),
                avgCadence = if (cadVals.isNotEmpty()) cadVals.average().roundToInt() else 0,
                avgPowerWatts = if (pwrVals.isNotEmpty()) pwrVals.average().roundToInt() else 0,
                aerobicEffect = ((load / 25.0).coerceIn(1.0, 5.0) * 10).roundToInt() / 10.0,
                anaerobicEffect = ((load / 68.0).coerceIn(0.2, 4.0) * 10).roundToInt() / 10.0,
                gpsPointsJson = encodeGpsPoints(gpsOut),
                splitsJson = encodeSplits(splits),
                seriesJson = encodeSeries(seriesOut),
                source = source
            )
        }

        private fun mapSportType(raw: String, distanceM: Double, durationMin: Int): String {
            val lower = raw.lowercase()
            return when {
                lower.contains("run") || lower.contains("bieg") -> CanonicalTags.ACT_TYPE_RUNNING
                lower.contains("cycl") || lower.contains("bike") || lower.contains("rower") -> CanonicalTags.ACT_TYPE_CYCLING
                lower.contains("walk") || lower.contains("hik") || lower.contains("spacer") -> CanonicalTags.ACT_TYPE_WALKING
                lower.contains("swim") -> CanonicalTags.ACT_TYPE_SWIMMING
                lower.contains("strength") || lower.contains("gym") -> CanonicalTags.ACT_TYPE_STRENGTH
                lower.contains("yoga") -> CanonicalTags.ACT_TYPE_YOGA
                else -> {
                    val speedKmh = if (durationMin > 0) (distanceM / 1000.0) / (durationMin / 60.0) else 0.0
                    when {
                        speedKmh >= 16.0 -> CanonicalTags.ACT_TYPE_CYCLING
                        speedKmh >= 7.0 -> CanonicalTags.ACT_TYPE_RUNNING
                        distanceM > 300.0 -> CanonicalTags.ACT_TYPE_WALKING
                        else -> CanonicalTags.ACT_TYPE_STRENGTH
                    }
                }
            }
        }

        private fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val r = 6371000.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
            return r * 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
        }

        private fun readUInt(bytes: ByteArray, offset: Int, size: Int, bigEndian: Boolean): Long? {
            if (size == 2) {
                val b0 = bytes[offset].toLong() and 0xFF
                val b1 = bytes[offset + 1].toLong() and 0xFF
                return if (bigEndian) (b0 shl 8) or b1 else (b1 shl 8) or b0
            }
            if (size == 4) return readUInt32(bytes, offset, size, bigEndian)
            return null
        }

        private fun readUInt32(bytes: ByteArray, offset: Int, size: Int, bigEndian: Boolean): Long? {
            if (size != 4) return null
            val bb = ByteBuffer.wrap(bytes, offset, 4).order(if (bigEndian) ByteOrder.BIG_ENDIAN else ByteOrder.LITTLE_ENDIAN)
            return bb.int.toLong() and 0xFFFFFFFFL
        }

        private fun readSInt32(bytes: ByteArray, offset: Int, size: Int, bigEndian: Boolean): Int? {
            if (size != 4) return null
            val bb = ByteBuffer.wrap(bytes, offset, 4).order(if (bigEndian) ByteOrder.BIG_ENDIAN else ByteOrder.LITTLE_ENDIAN)
            return bb.int
        }
    }
}
