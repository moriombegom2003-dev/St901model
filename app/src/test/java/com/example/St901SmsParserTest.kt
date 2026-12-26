package com.example

import com.example.data.St901ParseResult
import com.example.data.St901SmsParser
import com.example.data.TrackerDeviceEntity
import com.example.data.haversineDistanceMeters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class St901SmsParserTest {

    @Test
    fun parsesStandardSt901LocationReply() {
        val sample = """
            http://maps.google.com/maps?q=+23.81033,+90.41252
            Date: 2026-12-26 Time: 11:05
            ID: 8160528336
            Fix: A
            Speed: 34KM/H
            Bat: 5
        """.trimIndent()

        val result = St901SmsParser.parse(sample)
        assertTrue(result is St901ParseResult.Location)
        val loc = (result as St901ParseResult.Location).data
        assertEquals(23.81033, loc.latitude, 0.0001)
        assertEquals(90.41252, loc.longitude, 0.0001)
        assertEquals(34f, loc.speedKmh, 0.01f)
        assertEquals(5, loc.batteryLevel)
        assertEquals("A", loc.fixStatus)
        assertEquals("8160528336", loc.deviceReportedId)
        assertEquals("2026-12-26 11:05", loc.deviceTimeLabel)
    }

    @Test
    fun parsesRconfReply() {
        val sample = "ID: 8160528336 GPRS IP: 45.112.204.245 8090 APN: gpinternet TZ: E06"
        val result = St901SmsParser.parse(sample)
        assertTrue(result is St901ParseResult.Config)
        val cfg = (result as St901ParseResult.Config).data
        assertEquals("8160528336", cfg.deviceId)
        assertEquals("GPRS", cfg.mode)
        assertEquals("45.112.204.245", cfg.serverHost)
        assertEquals(8090, cfg.serverPort)
        assertEquals("gpinternet", cfg.apn)
        assertEquals("E06", cfg.timezone)
    }

    @Test
    fun buildsCommandsWithCustomPassword() {
        val device = TrackerDeviceEntity(
            simNumber = "01700000000",
            smsPassword = "1234",
            apn = "blweb",
            serverHost = "45.112.204.245",
            serverPort = 8090,
            timezoneOffset = "E06"
        )
        val catalog = St901SmsParser.buildCommandCatalog(device)
        assertEquals("6691234", catalog.first { it.id == "loc_sms" }.smsText)
        assertEquals("8031234 blweb", catalog.first { it.id == "set_apn" }.smsText)
        assertEquals("9401234", catalog.first { it.id == "engine_cut" }.smsText)
        assertEquals("9411234", catalog.first { it.id == "engine_restore" }.smsText)
    }

    @Test
    fun rejectsUnrelatedText() {
        val result = St901SmsParser.parse("hello world")
        assertTrue(result is St901ParseResult.Error)
    }

    @Test
    fun calculatesApproximateDistance() {
        val dist = haversineDistanceMeters(23.8103, 90.4125, 23.8193, 90.4125)
        assertTrue(dist in 950.0..1050.0)
    }
}
