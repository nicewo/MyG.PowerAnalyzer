package com.myg.poweranalyzer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GucGecmisiTest {
    private fun olcum(zaman: Long, mA: Double?, mV: Int = 4000, takili: Boolean = false) =
        Olcum(zaman, zaman, mA, mV, 50, 30.0, takili, "Batarya", "Boşalıyor", true)

    private fun nokta(zaman: Long, watt: Double? = -1.5) = GecmisNokta(zaman, watt, 4000, 50, 30.5, false, true)

    @Test fun dakikaOrtalamasi() {
        val t = DakikaToplayici()
        assertNull(t.ekle(olcum(60_000, -500.0, 4000)))
        assertNull(t.ekle(olcum(90_000, -1000.0, 4000)))
        val n = t.ekle(olcum(120_000, 100.0))!!
        assertEquals(60_000L, n.zaman)
        assertEquals(-3.0, n.watt!!, 1e-9)
        assertEquals(120_000L, t.bosalt()!!.zaman)
        assertNull(t.bosalt())
    }

    @Test fun akimYoksaWattNull() {
        val t = DakikaToplayici()
        t.ekle(olcum(0, null))
        t.ekle(olcum(1000, null))
        val n = t.bosalt()!!
        assertNull(n.watt)
        assertEquals(n, gecmisNoktasi(gecmisSatiri(n)))
    }

    @Test fun satirYazOkuVeBozukSatir() {
        assertEquals("60000,-1.500,4000,50,30.5,0,1", gecmisSatiri(nokta(60_000)))
        assertEquals(nokta(60_000), gecmisNoktasi("60000,-1.500,4000,50,30.5,0,1"))
        listOf("", "abc", "60000,-1.5,4000", "60000,x,4000,50,30.5,0,1", "60000,1,5,4000,50,30.5,0,1", "60000,NaN,4000,50,30.5,0,1", "60000,,4000,50,30.5,0,")
            .forEach { assertNull(it, gecmisNoktasi(it)) }
    }

    @Test fun kirkSekizSaatSiniri() {
        val simdi = 10 * GECMIS_SURE_MS
        val sinirda = nokta(simdi - GECMIS_SURE_MS)
        assertEquals(listOf(sinirda), gecmisAyikla(listOf(nokta(simdi - GECMIS_SURE_MS - 1), sinirda), simdi))
    }

    @Test fun saatGeriAlinirsa() {
        val t = DakikaToplayici()
        t.ekle(olcum(600_000, -500.0))
        assertEquals(600_000L, t.ekle(olcum(60_000, -500.0))!!.zaman)
        assertEquals(60_000L, t.bosalt()!!.zaman)

        val simdi = 10 * GECMIS_SURE_MS
        val yakin = nokta(simdi + 3_600_000)
        assertEquals(listOf(yakin), gecmisAyikla(listOf(yakin, nokta(simdi + GECMIS_SURE_MS + 1)), simdi))
    }
}
