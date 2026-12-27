package com.myg.poweranalyzer

import org.junit.Assert.*
import org.junit.Test

class AdaptorTestiTest {
    private fun o(sn: Int, mA: Double? = 2000.0, takili: Boolean = true) =
        Olcum(1_000_000L + sn * 1000, sn * 1000L, mA, 4000, 40, 30.0, takili, "Adaptör", "Şarj oluyor", true)

    private fun test(ad: String = "A") = AdaptorTesti().apply { basla(ad, 0) }

    private fun AdaptorTesti.bitir(olcumler: List<Olcum>) = (olcumler.map { ekle(it) }.last() as AdaptorTesti.Adim.Bitti).sonuc

    @Test fun kalanSureSayilir() {
        val t = test()
        assertEquals(AdaptorTesti.Adim.Suruyor(29), t.ekle(o(1)))
        assertEquals(AdaptorTesti.Adim.Suruyor(1), t.ekle(o(29)))
    }

    @Test fun ilkOnSaniyeOrtalamayaGirmez() {
        val s = test().bitir((1..30).map { o(it, if (it <= 10) 500.0 else if (it == 20) 3000.0 else 2000.0) })!!
        assertEquals(2050.0, s.mA, 0.001)
        assertEquals(8.2, s.watt, 0.001)
        assertEquals(12.0, s.enCok, 0.001)
        assertEquals(4000, s.mV)
        assertEquals(1_030_000L, s.id)
        assertEquals("A", s.ad)
    }

    @Test fun bosAdDoldurulur() = assertEquals("Adsız test", test("  ").bitir(listOf(o(30)))!!.ad)

    @Test fun fisTestinOrtasindaCekilir() {
        val t = test()
        t.ekle(o(1))
        assertEquals(AdaptorTesti.Adim.FisCekildi, t.ekle(o(15, takili = false)))
    }

    @Test fun yenidenBaslayincaEskiOrnekSilinir() {
        val t = test()
        t.ekle(o(15, 9000.0))
        t.basla("B", 0)
        assertEquals(2000.0, t.bitir(listOf(o(30)))!!.mA, 0.001)
    }

    /** Boşluk süreyi aşarsa test, penceredeki tek örnekle biter. */
    @Test fun onSaniyedenUzunBosluk() {
        val t = test()
        t.ekle(o(5, 500.0))
        assertEquals(2000.0, t.bitir(listOf(o(45)))!!.mA, 0.001)
    }

    @Test fun akimNullOrnekAtlanir() =
        assertEquals(2000.0, test().bitir(listOf(o(15, null), o(20), o(30, null)))!!.mA, 0.001)

    @Test fun akimHicGelmezseSonucYok() = assertNull(test().bitir((1..30).map { o(it, null) }))

    @Test fun sifirAkimGecerliOlcumdur() {
        val s = test().bitir((1..30).map { o(it, 0.0) })!!
        assertEquals(0.0, s.watt, 0.0)
        assertEquals(0.0, s.mA, 0.0)
    }
}
