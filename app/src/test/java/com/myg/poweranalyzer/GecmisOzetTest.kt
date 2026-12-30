package com.myg.poweranalyzer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GecmisOzetTest {
    private val dk = 60_000L
    private fun nokta(dakika: Int, watt: Double?) = GecmisNokta(dakika * dk, watt, 4000, 50, 30.0, false, false)

    @Test fun whSonrakiNoktayaKadarSayilir() {
        val o = gecmisOzeti(listOf(nokta(0, 12.0), nokta(10, -6.0), nokta(20, 0.0)))
        assertEquals(2.0, o.girenWh, 1e-9)
        assertEquals(1.0, o.cikanWh, 1e-9)
        assertEquals(12.0, o.ortSarjW!!, 1e-9)
        assertEquals(6.0, o.ortTuketimW!!, 1e-9)
    }

    @Test fun boslukYirmiDakikaylaSinirli() {
        val n = listOf(nokta(0, 6.0), nokta(60, 6.0))
        assertEquals(6.0 * 21 / 60, gecmisOzeti(n).girenWh, 1e-9)
        assertEquals(listOf(0, 1), gecmisSerisi(n) { it.watt }.map { it.parca })
        assertEquals(listOf(0L..60 * dk), gecmisBosluklari(n, 0, 70 * dk))
        assertNull(gecmisNoktaBul(n, 30 * dk))
        assertEquals(n[1], gecmisNoktaBul(n, 55 * dk))
    }

    @Test fun tamYirmiDakikaBoslukDegil() {
        val n = listOf(nokta(0, 1.0), nokta(20, 1.0))
        assertEquals(listOf(0, 0), gecmisSerisi(n) { it.watt }.map { it.parca })
        assertEquals(emptyList<LongRange>(), gecmisBosluklari(n, 0, 20 * dk))
    }

    @Test fun wattYoksaSayilmaz() {
        val n = listOf(nokta(0, null), nokta(10, null))
        assertEquals(GecmisOzet(0.0, 0.0, null, null), gecmisOzeti(n))
        assertEquals(emptyList<Nokta>(), gecmisSerisi(n) { it.watt })
        assertEquals(2, gecmisSerisi(n) { it.seviye.toDouble() }.size)
    }

    @Test fun bosListe() {
        assertEquals(GecmisOzet(0.0, 0.0, null, null), gecmisOzeti(emptyList()))
        assertEquals(listOf(0L..60 * dk), gecmisBosluklari(emptyList(), 0, 60 * dk))
        assertNull(gecmisNoktaBul(emptyList(), 0))
    }
}
