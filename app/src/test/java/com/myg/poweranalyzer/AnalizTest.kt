package com.myg.poweranalyzer

import org.junit.Assert.*
import org.junit.Test

class AnalizTest {
    private fun o(sev: Int = 15, c: Double = 35.0, takili: Boolean = true) =
        Olcum(0, 0, 3165.0, 3878, sev, c, takili, "Adaptör", "Şarj oluyor", true)

    @Test fun lk7kWatt() = assertEquals(12.27, o().watt!!, 0.01)
    @Test fun mikroAmper() = assertEquals(3189.1, AkimCozucu().coz(3189100, true, true), 0.01)
    @Test fun miliAmper() = assertEquals(1500.0, AkimCozucu().coz(1500, true, true), 0.01)
    @Test fun tersIsaretOgrenilir() {
        val a = AkimCozucu()
        repeat(10) { a.coz(400_000, false, false) }
        assertEquals(true, a.ters)
        assertEquals(2000.0, a.coz(-2_000_000, true, true), 0.01)
    }
    @Test fun fisCekilinceGecikmeYaniltmaz() {
        val a = AkimCozucu()
        repeat(4) { a.coz(3_000_000, false, false) }
        repeat(10) { a.coz(-400_000, false, false) }
        assertEquals(false, a.ters)
        assertEquals(-300.0, a.coz(-300_000, true, true), 0.01)
    }
    @Test fun sayacOnKat() = assertEquals(1200.0 to 10, Analiz.sayacMah(120_000, 15, 8000))
    @Test fun sayacNormal() = assertEquals(2500.0 to 1, Analiz.sayacMah(2_500_000, 50, 5000))
    @Test fun kapasite() {
        val k = KapasiteOlcer(); k.ekle(10, 0.0)
        for (s in 11..31) repeat(8) { k.ekle(s, 10.0) }
        assertEquals(8000.0, k.tahmin!!, 100.0)
    }
    @Test fun dolum() {
        assertEquals(120, Analiz.dolumDk(30, 80, 2000.0, 8000))
        assertNull(Analiz.dolumDk(80, 80, 2000.0, 8000))
    }
    @Test fun teshisler() {
        assertTrue(Analiz.teshis(o(), 12.3, 45, 0).single().contains("(45 W)"))
        assertTrue(Analiz.teshis(o(sev = 90), 12.3, 45, 0).single().contains("normal"))
        assertTrue(Analiz.teshis(o(c = 44.0), 12.3, 45, 0).single().contains("ısı"))
        assertTrue(Analiz.teshis(o(), -1.0, 45, 0).single().contains("boşalıyor"))
    }
}
