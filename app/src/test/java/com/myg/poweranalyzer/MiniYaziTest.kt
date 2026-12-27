package com.myg.poweranalyzer

import org.junit.Assert.*
import org.junit.Test

class MiniYaziTest {
    private fun o(mA: Double?, takili: Boolean = true, sayac: Long = 0) =
        Olcum(0, sayac, mA, 4000, 50, 30.0, takili, "Adaptör", "Şarj oluyor", true)

    @Test fun sarj() = assertEquals(MiniYazi("12,3 W", "3,17 A", MINI_YESIL), miniYazi(true, 3166.0, 12.27))
    @Test fun harcama() = assertEquals(MiniYazi("-1,8 W", "-450 mA", MINI_TURUNCU), miniYazi(false, -450.0, -1.8))
    @Test fun harcamaIkiHane() = assertEquals(MiniYazi("-12,3 W", "-3,17 A", MINI_TURUNCU), miniYazi(false, -3166.0, -12.27))
    @Test fun fisteDegilkenHepEksi() = assertEquals(miniYazi(false, -450.0, -1.8), miniYazi(false, 450.0, 1.8))
    @Test fun fisteBosalma() = assertEquals(MiniYazi("-0,8 W", "-200 mA", MINI_TURUNCU), miniYazi(true, -200.0, -0.8))
    @Test fun sifir() {
        assertEquals(MiniYazi("0,0 W", "0 mA", MINI_YESIL), miniYazi(true, 0.0, 0.0))
        assertEquals(MiniYazi("0,0 W", "0 mA", MINI_YESIL), miniYazi(true, -0.3, -0.001))
        assertEquals(MiniYazi("0,0 W", "0 mA", MINI_TURUNCU), miniYazi(false, 0.0, 0.0))
    }
    @Test fun maSiniri() {
        assertEquals("999 mA", miniYazi(true, 999.4, 4.0).akim)
        assertEquals("1,00 A", miniYazi(true, 999.6, 4.0).akim)
        assertEquals("1,00 A", miniYazi(true, 1000.0, 4.0).akim)
        assertEquals("-1,00 A", miniYazi(false, -1000.0, -4.0).akim)
    }
    @Test fun akimYok() {
        val bos = MiniYazi("—", "—", MINI_BEYAZ)
        assertEquals(bos, miniYazi(emptyList()))
        assertEquals(bos, miniYazi(listOf(o(null), o(null))))
    }
    @Test fun ortalama() = assertEquals(MiniYazi("8,0 W", "2,00 A", MINI_YESIL), miniYazi(listOf(o(1000.0), o(null), o(3000.0))))
    @Test fun ornekSecimi() {
        val g = listOf(o(1.0, sayac = 7000), o(2.0, sayac = 8000), o(3.0, sayac = 9000), o(4.0, sayac = 10_000))
        assertEquals(g.takeLast(3), miniOrnekler(g, 10_500))
        assertEquals(g.takeLast(1), miniOrnekler(g, 14_500))
        assertTrue(miniOrnekler(g, 60_000).isEmpty())
        assertTrue(miniOrnekler(emptyList(), 0).isEmpty())
        val cekildi = g + o(-400.0, takili = false, sayac = 11_000)
        assertEquals(cekildi.takeLast(1), miniOrnekler(cekildi, 11_000))
    }
    @Test fun telefonAdiUreticiyiTekrarlamaz() {
        assertEquals("TECNO LK7k", telefonAdi("TECNO", "TECNO LK7k"))
        assertEquals("Tecno LK7k", telefonAdi("TECNO", "Tecno LK7k"))
        assertEquals("samsung SM-A525F", telefonAdi("samsung", "SM-A525F"))
    }
}
