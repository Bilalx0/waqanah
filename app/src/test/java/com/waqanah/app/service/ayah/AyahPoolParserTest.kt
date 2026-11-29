package com.waqanah.app.service.ayah

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AyahPoolParserTest {

    @Test
    fun `valid JSON sample parses correctly`() {
        val json = """[
            {"s": 1, "a": 1, "ar": "AR1", "en": "EN1"},
            {"s": 1, "a": 2, "ar": "AR2", "en": "EN2"}
        ]"""

        val list = AyahPoolParser.parse(json)
        assertEquals(2, list.size)
        assertEquals(1, list[0].surah)
        assertEquals(1, list[0].ayah)
        assertEquals("AR1", list[0].arabic)
        assertEquals("EN1", list[0].english)
    }

    @Test
    fun `blank malformed or wrong type JSON returns empty list without throwing`() {
        assertTrue(AyahPoolParser.parse("").isEmpty())
        assertTrue(AyahPoolParser.parse("   ").isEmpty())
        assertTrue(AyahPoolParser.parse("{ invalid json }").isEmpty())
        assertTrue(AyahPoolParser.parse("\"just a string\"").isEmpty())
    }

    @Test
    fun `entries with blank ar or invalid surah or ayah are skipped`() {
        val json = """[
            {"s": 1, "a": 1, "ar": "AR1", "en": "EN1"},
            {"s": 0, "a": 1, "ar": "AR2", "en": "EN2"},
            {"s": 1, "a": -1, "ar": "AR3", "en": "EN3"},
            {"s": 1, "a": 2, "ar": "   ", "en": "EN4"}
        ]"""

        val list = AyahPoolParser.parse(json)
        assertEquals(1, list.size)
        assertEquals("AR1", list[0].arabic)
    }
}
