package com.myg.poweranalyzer

import org.junit.Assert.*
import org.junit.Test

class KayitHesabiTest {
    private val id = 1_000_000L
    private val bos = Oturum(id, ilkSeviye = -1)

    private fun o(sn: Int, mA: Double? = 3600.0, takili: Boolean = true, ekran: Boolean = true, sev: Int = 40) =
        Olcum(id + sn * 1000, sn * 1000L, mA, 4000, sev, 30.0, takili, "Adaptör", "Şarj oluyor", ekran)

    private fun kaydet(vararg olcumler: Olcum): Oturum {
        val h = KayitHesabi()
        var k = bos
        var once: Olcum? = null
        for (x in olcumler) { k = h.ekle(k, once, x); once = x }
        return k
    }

    @Test fun ilkOrnekToplamaGirmez() {
        val k = kaydet(o(1))
        assertEquals(0.0, k.mAh, 0.0)
        assertEquals(1L, k.sureSn)
        assertEquals(40, k.ilkSeviye)
    }

    @Test fun kayittanOncekiOlcumdenSureAlinmaz() =
        assertEquals(0.0, KayitHesabi().ekle(bos, o(-1), o(1)).mAh, 0.0)

    @Test fun ekranAcikKapaliAyrilir() {
        val k = kaydet(o(0), o(1), o(3, ekran = false))
        assertEquals(3.0, k.mAh, 0.001)
        assertEquals(1.0, k.acikSn, 0.001)
        assertEquals(2.0, k.kapaliSn, 0.001)
        assertEquals(14.4, k.ortW, 0.001)
        assertEquals(14.4, k.enCokW, 0.001)
    }

    @Test fun fisOrtadaCekilirseKayitSurer() {
        val k = kaydet(o(0), o(1), o(2, -1800.0, takili = false))
        assertEquals(0.5, k.mAh, 0.001)
        assertEquals(2.0, k.acikSn, 0.001)
        assertEquals(14.4, k.enCokW, 0.001)
    }

    @Test fun onSaniyedenUzunBoslukSayilmaz() {
        val k = kaydet(o(0), o(1), o(31))
        assertEquals(30L, k.bosSn)
        assertEquals(31L, k.sureSn)
        assertEquals(1.0, k.mAh, 0.001)
        assertEquals(1.0, k.acikSn, 0.001)
    }

    @Test fun tamOnSaniyeSayilir() {
        val k = kaydet(o(0), o(10))
        assertEquals(0L, k.bosSn)
        assertEquals(10.0, k.mAh, 0.001)
    }

    @Test fun akimNullToplamaGirmez() {
        val k = kaydet(o(0), o(1, null), o(2, null))
        assertEquals(0.0, k.wh, 0.0)
        assertEquals(0.0, k.acikSn, 0.0)
        assertEquals(0L, k.bosSn)
        assertEquals(2L, k.sureSn)
    }

    @Test fun sifirAkimSureyeGirer() {
        val k = kaydet(o(0, 0.0), o(1, 0.0))
        assertEquals(1.0, k.acikSn, 0.001)
        assertEquals(0.0, k.wh, 0.0)
        assertEquals(0.0, k.ortW, 0.0)
    }

    /** Her yüzde 8 sn x 3600 mA = 8 mAh: %100 için 800 mAh. */
    @Test fun kapasiteTahminiBosluktanSonraKorunur() {
        val olcumler = (0..160).map { o(it, sev = 10 + it / 8) } + o(200, sev = 35)
        assertEquals(800.0, kaydet(*olcumler.toTypedArray()).kapasite!!, 20.0)
    }
}
