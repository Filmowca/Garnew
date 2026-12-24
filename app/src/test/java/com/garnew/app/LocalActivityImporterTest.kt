package com.garnew.app

import com.garnew.app.data.importer.LocalActivityImporter
import com.garnew.app.data.local.decodeGpsPoints
import com.garnew.app.data.local.decodeSplits
import com.garnew.app.domain.text.CanonicalTags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

class LocalActivityImporterTest {

    @Test
    fun parseGpx_extractsDistanceHrSplitsAndGpsPoints() {
        val gpx = """
            <?xml version="1.0" encoding="UTF-8"?>
            <gpx version="1.1" creator="Garmin">
              <trk>
                <name>Morning Loop</name>
                <type>running</type>
                <trkseg>
                  <trkpt lat="52.2300" lon="21.0100"><ele>110.0</ele><time>2026-04-10T07:00:00Z</time><extensions><gpxtpx:TrackPointExtension><gpxtpx:hr>138</gpxtpx:hr><gpxtpx:cad>172</gpxtpx:cad></gpxtpx:TrackPointExtension></extensions></trkpt>
                  <trkpt lat="52.2350" lon="21.0100"><ele>116.0</ele><time>2026-04-10T07:03:00Z</time><extensions><gpxtpx:TrackPointExtension><gpxtpx:hr>148</gpxtpx:hr><gpxtpx:cad>174</gpxtpx:cad></gpxtpx:TrackPointExtension></extensions></trkpt>
                  <trkpt lat="52.2400" lon="21.0100"><ele>122.0</ele><time>2026-04-10T07:06:00Z</time><extensions><gpxtpx:TrackPointExtension><gpxtpx:hr>154</gpxtpx:hr><gpxtpx:cad>176</gpxtpx:cad></gpxtpx:TrackPointExtension></extensions></trkpt>
                  <trkpt lat="52.2450" lon="21.0100"><ele>120.0</ele><time>2026-04-10T07:09:00Z</time><extensions><gpxtpx:TrackPointExtension><gpxtpx:hr>156</gpxtpx:hr><gpxtpx:cad>178</gpxtpx:cad></gpxtpx:TrackPointExtension></extensions></trkpt>
                </trkseg>
              </trk>
            </gpx>
        """.trimIndent().toByteArray(Charsets.UTF_8)

        val entity = LocalActivityImporter.parseBytes(gpx, "morning_loop.gpx")

        assertEquals("Morning Loop", entity.name)
        assertEquals(CanonicalTags.ACT_TYPE_RUNNING, entity.type)
        assertEquals("GPX", entity.source)
        assertEquals(9, entity.durationMin)
        assertTrue("Distance should be ~1.67 km", entity.distanceMeters in 1500.0..1850.0)
        assertEquals(149, entity.avgHr)
        assertEquals(156, entity.maxHr)
        assertEquals(12.0, entity.elevationGainMeters, 0.5)
        assertEquals(4, decodeGpsPoints(entity.gpsPointsJson).size)
        assertTrue("Should produce at least one 1km split", decodeSplits(entity.splitsJson).isNotEmpty())
    }

    @Test
    fun parseFit_decodesMinimalBinaryFitFileWithRecordAndSession() {
        // Construct a minimal valid little-endian .FIT file containing:
        // - Definition message for local type 0 -> global 18 (Session: sport=1 running, elapsed=1800000ms, distance=500000cm, avgHr=150)
        // - Data message for local type 0
        val dataPayload = ByteArrayOutputStream().apply {
            // Definition header: 0x40 | localType 0
            write(0x40)
            write(0x00) // reserved
            write(0x00) // architecture = little-endian
            write(18); write(0) // global msg 18 (session)
            write(4) // 4 fields
            // field 5: sport (1 byte)
            write(5); write(1); write(0)
            // field 7: total_elapsed_time (4 bytes, uint32 ms)
            write(7); write(4); write(0x86)
            // field 9: total_distance (4 bytes, uint32 cm)
            write(9); write(4); write(0x86)
            // field 16: avg_heart_rate (1 byte)
            write(16); write(1); write(2)

            // Data record header: localType 0
            write(0x00)
            write(1) // running
            write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(1_800_000).array()) // 30 min
            write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(500_000).array()) // 5000 m
            write(150) // avg HR
        }.toByteArray()

        val fitBytes = ByteArrayOutputStream().apply {
            write(14) // header size
            write(0x20) // protocol version
            write(0x00); write(0x08) // profile version
            write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(dataPayload.size).array())
            write(".FIT".toByteArray(Charsets.US_ASCII))
            write(0x00); write(0x00) // header CRC placeholder
            write(dataPayload)
            write(0x00); write(0x00) // file CRC placeholder
        }.toByteArray()

        val entity = LocalActivityImporter.parseBytes(fitBytes, "garmin_run.fit")

        assertEquals("garmin_run", entity.name)
        assertEquals("FIT", entity.source)
        assertEquals(CanonicalTags.ACT_TYPE_RUNNING, entity.type)
        assertEquals(30, entity.durationMin)
        assertEquals(5000.0, entity.distanceMeters, 1.0)
        assertEquals(150, entity.avgHr)
    }
}
