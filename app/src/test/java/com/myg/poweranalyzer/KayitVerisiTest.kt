package com.myg.poweranalyzer

import org.junit.Assert.*
import org.junit.Test

class KayitVerisiTest {
    private fun seri(n: Int, deger: (Int) -> Double = { (it % 50).toDouble() }) = List(n) { Nokta(it * 5000L, deger(it), 0) }

    @Test fun kisaSeriDegismez() {
        val n = seri(600)
        assertEquals(n, seyrelt(n))
    }

    @Test fun uzunSeriEnCok600NoktaVeSirali() {
        val s = seyrelt(seri(20_001))
        assertTrue(s.size <= 600)
        assertEquals(s.map { it.zaman }.sorted(), s.map { it.zaman })
    }

    @Test fun enKucukVeEnBuyukKaybolmaz() {
        val s = seyrelt(seri(10_000) { when (it) { 1234 -> -99.0; 8765 -> 99.0; else -> 5.0 } })
        assertEquals(-99.0, s.minOf { it.deger }, 0.0)
        assertEquals(99.0, s.maxOf { it.deger }, 0.0)
    }

    @Test fun parcaNumarasiSeyreltmedeKorunur() {
        val n = seri(2000).map { if (it.zaman >= 5_000_000L) it.copy(parca = 1) else it }
        assertEquals(listOf(0, 1), seyrelt(n).map { it.parca }.distinct())
    }

    @Test fun csvOkunurVeUykuAraligiAyrilir() {
        val v = csvOku(listOf(
            "﻿zaman;seviye_%;akim_mA;voltaj_mV;guc_W;sicaklik_C;kaynak;ekran",
            "2026-01-01 10:00:00;40;1000;4000;4,00;30,5;Adaptör;açık",
            "2026-01-01 10:00:05;40;;4000;;30,6;Adaptör;açık",
            "2026-01-01 10:01:00;41;-500;4000;-2,00;31,0;Batarya;kapalı",
            "2026-01-01 10:01:05;41;-5",
        ))
        assertEquals(listOf(4.0, -2.0), v.guc.map { it.deger })
        assertEquals(listOf(0, 1), v.guc.map { it.parca })
        assertEquals(listOf(30.5, 30.6, 31.0), v.sicaklik.map { it.deger })
        assertEquals(listOf(0, 0, 1), v.seviye.map { it.parca })
        assertEquals(5000L, v.seviye[1].zaman - v.seviye[0].zaman)
    }
}
