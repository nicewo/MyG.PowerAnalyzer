package com.myg.poweranalyzer

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.max

class PanoPlanTest {
    // Roboto Condensed'e yakın değerler
    private val o = PanoOran(2.4f, listOf(8.8f, 6.6f, 5f), 2.7f, 3.4f, 3.5f, 8.2f, 1.18f)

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

    @Test fun daralincaOnceGunKisalir() {
        fun bicim(g: Float) = TARIH_BICIMLERI.indexOf(panoPlan(Boyut(g, 90f), o, true).tarih)
        assertEquals(0, bicim(360f))
        val sira = (360 downTo 110).map { bicim(it.toFloat()) }
        assertEquals(sira.sorted(), sira)
        assertEquals(listOf(0, 1, 2), sira.distinct())
    }

    @Test fun hicbirBoyuttaTasmaz() {
        for (g in 110..400 step 10) for (y in 40..300 step 10) for (hava in listOf(true, false)) {
            val b = Boyut(g.toFloat(), y.toFloat())
            val p = panoPlan(b, o, hava)
            val tarih = p.alt * o.tarih[TARIH_BICIMLERI.indexOf(p.tarih)]
            val en: Float
            val boy: Float
            if (p.dikey) {
                en = maxOf(p.saat * o.saat, tarih, p.guc * o.guc)
                boy = (p.saat + p.alt * (if (hava) 2 else 1) + p.guc) * o.satir
            } else {
                val satir = tarih + if (hava) p.alt * o.hava + 9 else 0f
                en = max(p.saat * o.saat, satir) + 17 + max(p.guc * o.watt, p.alt * o.akim)
                boy = (p.saat + p.alt) * o.satir
            }
            assertTrue("$b $p en=$en", en <= g - 4 + 0.01f)
            assertTrue("$b $p boy=$boy", boy <= y - 4 + 0.01f)
            assertTrue("$b $p", p.saat > p.guc && p.alt > 0)
        }
    }
}
