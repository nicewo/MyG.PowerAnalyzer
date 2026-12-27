package com.myg.poweranalyzer

import org.junit.Assert.*
import org.junit.Test

class HavaTest {
    private val dk = 60_000L

    @Test fun simgeler() {
        assertEquals(HavaSimgesi.GUNES, havaSimgesi(0, true))
        assertEquals(HavaSimgesi.AY, havaSimgesi(0, false))
        assertEquals(HavaSimgesi.AY, havaSimgesi(1, false))
        assertEquals(HavaSimgesi.PARCALI, havaSimgesi(2, true))
        assertEquals(HavaSimgesi.PARCALI_GECE, havaSimgesi(2, false))
        assertEquals(HavaSimgesi.BULUT, havaSimgesi(3, false))
        listOf(45, 48).forEach { assertEquals(HavaSimgesi.SIS, havaSimgesi(it, true)) }
        listOf(51, 57, 61, 65, 67, 80, 82).forEach { assertEquals(HavaSimgesi.YAGMUR, havaSimgesi(it, true)) }
        listOf(71, 75, 77, 85, 86).forEach { assertEquals(HavaSimgesi.KAR, havaSimgesi(it, true)) }
        listOf(95, 96, 99).forEach { assertEquals(HavaSimgesi.FIRTINA, havaSimgesi(it, false)) }
        listOf(-1, 4, 100).forEach { assertNull(havaSimgesi(it, true)) }
    }

    @Test fun derece() {
        assertEquals("0°", dereceYaz(-0.4))
        assertEquals("-12°", dereceYaz(-12.3))
        assertEquals("4°", dereceYaz(3.6))
    }

    @Test fun eskilik() {
        assertTrue(havaTaze(0, 180 * dk))
        assertFalse(havaTaze(0, 180 * dk + 1))
        assertTrue(havaTaze(1000, 0))
        assertFalse(havaTaze(181 * dk, 0))
    }

    @Test fun istekSiniri() {
        assertFalse(havaIstekZamani(1000, 1000 + 30 * dk - 1))
        assertTrue(havaIstekZamani(1000, 1000 + 30 * dk))
        assertTrue(havaIstekZamani(5000, 1000))
    }

    @Test fun havaJson() {
        assertEquals(HavaVerisi(3.7, 61, 9), havaCoz("""{"current":{"time":"2026-12-27T20:15","temperature_2m":3.7,"weather_code":61}}""", 9))
        assertEquals(HavaVerisi(-2.0, -1, 9), havaCoz("""{"current":{"temperature_2m":-2}}""", 9))
        assertNull(havaCoz("""{"current":{"weather_code":61}}""", 9))
        assertNull(havaCoz("""{"current":{"temperature_2m":null}}""", 9))
        assertNull(havaCoz("""{"error":true}""", 9))
        assertNull(havaCoz("<html>", 9))
    }

    @Test fun sehirJson() {
        val s = sehirleriCoz("""{"results":[
            {"name":"Kütahya","latitude":39.42,"longitude":29.98,"admin1":"Kütahya","country":"Türkiye"},
            {"name":"Kadıköy","latitude":40.98,"longitude":29.03,"admin1":"İstanbul","country":"Türkiye"},
            {"name":"Ada","latitude":1,"longitude":2,"admin1":null},
            {"name":"Koordinatsız"},
            {"latitude":1,"longitude":2}]}""")
        assertEquals(listOf("Kütahya, Türkiye", "Kadıköy, İstanbul, Türkiye", "Ada"), s.map { it.tamAd })
        assertEquals(39.42, s[0].enlem, 0.0)
        assertEquals(29.98, s[0].boylam, 0.0)
    }

    @Test fun sehirSonucYok() {
        assertTrue(sehirleriCoz("""{"generationtime_ms":0.5}""").isEmpty())
        assertTrue(sehirleriCoz("""{"results":[]}""").isEmpty())
        assertTrue(sehirleriCoz("bozuk").isEmpty())
    }
}
