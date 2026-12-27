package com.myg.poweranalyzer

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.max

class PanoPlanTest {
    // Roboto Condensed'e yakın değerler
    private val o = PanoOran(2.4f, listOf(8.8f, 6.6f, 5f), 1.6f, 3.9f, 3.4f, 3.5f, 8.2f, 1.18f, 0.93f)

    private fun bicim(p: PanoPlan) = TARIH_BICIMLERI.indexOf(p.tarih)

    @Test fun servisGerekli() {
        assertTrue(canliGerekli(true, mini = true, pano = false))
        assertTrue(canliGerekli(true, mini = false, pano = true))
        assertTrue(canliGerekli(true, mini = true, pano = true))
        assertFalse(canliGerekli(true, mini = false, pano = false))
        assertFalse(canliGerekli(false, mini = true, pano = true))
    }

    @Test fun servisWidgetsiz() {
        fun g(anahtar: Boolean, arkaPlandaMs: Long?, widget: Boolean = false) = canliGerekli(anahtar, widget, false, arkaPlandaMs)
        assertTrue(g(true, null))
        assertTrue(g(true, 0))
        assertTrue(g(true, CANLI_BEKLEME_MS - 1))
        assertFalse(g(true, CANLI_BEKLEME_MS))
        assertTrue(g(true, CANLI_BEKLEME_MS, widget = true))
        assertFalse(g(false, null))
        assertFalse(g(false, 0, widget = true))
    }

    @Test fun duzen() {
        assertFalse(panoDikey(Boyut(270f, 90f)))
        assertFalse(panoDikey(Boyut(170f, 90f)))
        assertTrue(panoDikey(Boyut(170f, 190f)))
        assertFalse(panoDikey(Boyut(270f, 190f)))
    }

    /** Önce tarih kısalır, sonra yay küçülür, sonra simge + derece kalır, en son o da kalkar; hiçbiri geri dönmez. */
    @Test fun daralincaSira() {
        val planlar = (400 downTo 110).map { panoPlan(Boyut(it.toFloat(), 90f), o, true) }
        assertEquals(listOf(Orta.YAY, Orta.SIMGE, Orta.YOK), planlar.map { it.orta }.distinct())
        assertEquals(listOf(0, 1, 2), planlar.map(::bicim).distinct())
        val yaylar = planlar.filter { it.orta == Orta.YAY }
        assertEquals(yaylar.map { it.olcek }.sortedDescending(), yaylar.map { it.olcek })
        val kucuk = yaylar.filter { it.olcek < yaylar[0].olcek }
        assertTrue(kucuk.isNotEmpty() && kucuk.none { bicim(it) == 0 })
        assertEquals(1, kucuk.map(::bicim).distinct().size)
    }

    @Test fun ortaBolum() {
        assertEquals(Orta.YAY, panoPlan(Boyut(360f, 90f), o, true).orta)
        assertEquals(Orta.SEHIR, panoPlan(Boyut(360f, 90f), o, false).orta)
        assertEquals(Orta.YAY, panoPlan(Boyut(170f, 190f), o, true).orta)
        assertEquals(Orta.SIMGE, panoPlan(Boyut(170f, 115f), o, true).orta)
        assertEquals(Orta.SEHIR, panoPlan(Boyut(170f, 190f), o, false).orta)
    }

    @Test fun hicbirBoyuttaTasmaz() {
        for (g in 110..500 step 5) for (y in 40..300 step 5) for (sehir in listOf(true, false)) {
            val b = Boyut(g.toFloat(), y.toFloat())
            val p = panoPlan(b, o, sehir)
            val tarih = p.alt * o.tarih[bicim(p)]
            val en: Float
            val boy: Float
            if (p.dikey) {
                val yay = p.orta == Orta.YAY
                en = maxOf(p.saat * o.saat, tarih, max(p.guc * o.guc, if (yay) YAY_EN_DP * p.olcek else 0f))
                boy = (p.saat + p.alt * (if (yay) 1 else 2) + p.guc) * o.satir + if (yay) YAY_BOY_DP * p.olcek else 0f
            } else {
                val orta = when (p.orta) {
                    Orta.YAY -> YAY_EN_DP * p.olcek
                    Orta.SIMGE -> simgeEnDp(o.derece) * p.olcek
                    Orta.SEHIR -> p.alt * o.sehir
                    Orta.YOK -> BLOK_ARA
                }
                en = max(p.saat * o.saat, tarih) + orta + max(p.guc * o.watt, p.alt * o.akim)
                boy = (p.saat + p.alt) * o.satir
                if (p.orta == Orta.YAY) {
                    // Tepedeki hale widget'ın üst kenarında, tabandaki hale alt kenarında kesilmez
                    val taban = y / 2f + p.taban
                    assertTrue("$b $p", taban - YAY_BOY / 3 * p.olcek - p.hale >= -0.01f)
                    assertTrue("$b $p", taban + p.hale <= y + 0.01f)
                    assertTrue("$b $p", p.hale >= AY_R / 3 * p.olcek)
                }
            }
            assertTrue("$b $p en=$en", en <= g - 4 + 0.01f)
            assertTrue("$b $p boy=$boy", boy <= y - 4 + 0.01f)
            assertTrue("$b $p", p.saat > p.guc && p.alt > 0)
        }
    }

    @Test fun bitmapSiniri() {
        val ekran = 1080L * 2400
        assertEquals(1f, bitmapOlcegi(420f, 330f, 4, ekran), 0f)
        val s = bitmapOlcegi(2000f, 1000f, 16, ekran)
        assertTrue(s < 1 && 16 * 4.0 * 2000 * s * 1000 * s < 6.0 * ekran)
    }
}
