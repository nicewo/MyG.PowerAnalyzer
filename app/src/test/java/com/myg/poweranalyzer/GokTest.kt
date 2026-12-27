package com.myg.poweranalyzer

import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import kotlin.math.abs
import kotlin.math.min

class GokTest {
    private val enlem = 39.42
    private val boylam = 29.98
    private val dk = 60_000L
    private fun an(s: String) = Instant.parse(s).toEpochMilli()
    private fun yakin(beklenen: String, bulunan: Long?, dakika: Int) =
        assertTrue("$beklenen ${bulunan?.let(Instant::ofEpochMilli)}", abs(an(beklenen) - bulunan!!) <= dakika * dk)

    @Test fun kutahyaDogumBatim() {
        // Ayrı bir hesap 08:19 / 17:43 (UTC+3) verdi
        val g = gunesGunu(an("2026-12-27T12:00:00Z"), enlem, boylam)
        yakin("2026-12-27T05:19:00Z", g.dogum, 5)
        yakin("2026-12-27T14:43:00Z", g.batim, 5)
        val yaz = gunesGunu(an("2026-06-21T12:00:00Z"), enlem, boylam)
        yakin("2026-06-21T02:33:00Z", yaz.dogum, 5)
        yakin("2026-06-21T17:30:00Z", yaz.batim, 5)
    }

    @Test fun yayOrani() {
        val g = gunesGunu(an("2026-12-27T12:00:00Z"), enlem, boylam)
        val dogum = g.dogum!!
        val batim = g.batim!!
        fun d(t: Long) = gokDurumu(t, enlem, boylam)
        d(dogum + 1000).let { assertTrue(it.gunduz); assertEquals(0.0, it.oran, 0.001) }
        d(g.ogle).let { assertTrue(it.gunduz); assertEquals(0.5, it.oran, 0.01) }
        d(batim - 1000).let { assertTrue(it.gunduz); assertEquals(1.0, it.oran, 0.001) }
        d(batim + 1000).let { assertFalse(it.gunduz); assertEquals(0.0, it.oran, 0.001) }
        d(dogum - 1000).let { assertFalse(it.gunduz); assertEquals(1.0, it.oran, 0.001) }
        // Batımdan ertesi doğuma: gece yarısında sıçrama ya da geri dönüş yok
        val gece = (1L until 14 * 60 step 5).map { d(batim + it * dk) }
        assertTrue(gece.all { !it.gunduz })
        assertTrue(gece.zipWithNext().all { (a, b) -> b.oran > a.oran && b.oran - a.oran < 0.01 })
        assertEquals(0.5, d(g.ogle + 12 * 60 * dk).oran, 0.01)
    }

    @Test fun kutup() {
        fun d(s: String, e: Double) = gokDurumu(an(s), e, 18.95)
        for (e in listOf(69.65, 78.2, 90.0)) for (n in 0..23) {
            val saat = "T${n.toString().padStart(2, '0')}:00:00Z"
            val yaz = d("2026-06-21$saat", e)
            val kis = d("2026-12-21$saat", e)
            assertTrue(yaz.gunduz && yaz.oran in 0.0..1.0)
            assertTrue(!kis.gunduz && kis.oran in 0.0..1.0)
            assertTrue(d("2026-12-21$saat", -e).gunduz)
        }
        // Yıl boyunca, geçiş günleri dahil, geçerli oran
        for (n in 0 until 366 * 8) for (e in listOf(-90.0, -67.0, 0.0, 66.0, 69.65, 90.0)) {
            val g = gokDurumu(an("2026-01-01T00:00:00Z") + n * 180 * dk, e, 179.9)
            assertTrue(g.oran in 0.0..1.0 && g.evre in 0.0..1.0)
        }
    }

    @Test fun ayEvreleri() {
        assertEquals(0.5, ayEvresi(an("2026-12-24T01:28:00Z")), 0.01)
        ayEvresi(an("2026-12-09T00:52:00Z")).let { assertEquals(0.0, min(it, 1 - it), 0.01) }
        assertTrue(ayEvresi(an("2026-12-16T12:00:00Z")) in 0.15..0.35)
        assertTrue(ayEvresi(an("2026-12-31T12:00:00Z")) in 0.65..0.85)
    }

    @Test fun yayGeometrisi() {
        assertEquals(-150f, yayX(0.0, 150f), 0.01f)
        assertEquals(0f, yayY(0.0, 104f), 0.01f)
        assertEquals(0f, yayX(0.5, 150f), 0.01f)
        assertEquals(104f, yayY(0.5, 104f), 0.01f)
        assertEquals(150f, yayX(1.0, 150f), 0.01f)
        assertTrue(kalanNoktalar(1.0).isEmpty())
        val n = kalanNoktalar(0.3)
        assertTrue(n.first() > 0.3 && n.last() <= 1.0 && n.size < kalanNoktalar(0.0).size)
    }

    @Test fun birPikseldenAzKimildayincaAyni() {
        val g = GokDurumu(false, 0.3, 0.63)
        assertEquals(yayKonum(g, 1f), yayKonum(g.copy(oran = 0.30001), 1f))
        assertNotEquals(yayKonum(g, 1f), yayKonum(g.copy(oran = 0.31), 1f))
        assertEquals(AyGorunum(false, -14), yayKonum(g, 1f).ay)
        assertTrue(yayKonum(g.copy(evre = 0.1), 1f).ay!!.buyuyor)
        assertNull(yayKonum(g.copy(gunduz = true), 1f).ay)
    }
}
