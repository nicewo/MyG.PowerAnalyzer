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
        repeat(4) { assertEquals(-3000.0, a.coz(3_000_000, false, false), 0.01) }
        repeat(10) { a.coz(-400_000, false, false) }
        assertEquals(false, a.ters)
    }
    @Test fun yonluTelefondaFisteBosalmaEksiGorunur() {
        val a = AkimCozucu()
        repeat(10) { a.coz(-400_000, false, false) }
        repeat(10) { a.coz(2_000_000, true, true) }
        assertTrue(a.yonlu)
        assertEquals(-300.0, a.coz(-300_000, true, true), 0.01)
        repeat(15) { a.coz(3_000_000, false, false) } // uzun gecikme öğrenilen yönü bozmaz
        assertEquals(2000.0, a.coz(2_000_000, true, true), 0.01)
    }
    @Test fun yonsuzTelefonSarjdaArtiHarcamadaEksi() {
        val a = AkimCozucu()
        repeat(3) {
            repeat(12) { assertEquals(900.0, a.coz(900_000, true, true), 0.01) }
            repeat(12) { assertEquals(-900.0, a.coz(900_000, false, false), 0.01) }
        }
        assertFalse(a.yonlu)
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
    private val hepsi = UyariAyar(hedefAcik = true, sicaklikAcik = true, bosalmaAcik = true)
    private fun an(sn: Int, mA: Double = -100.0) = o(sev = 50).copy(sayac = sn * 1000L, mA = mA)

    @Test fun uyarilarVarsayilanKapali() =
        assertTrue(UyariKarari().ekle(o(sev = 100, c = 60.0), UyariAyar()).isEmpty())
    @Test fun hedefBirKezSonraYeniden() {
        val k = UyariKarari()
        assertTrue(k.ekle(o(sev = 79), hepsi).isEmpty())
        assertEquals(listOf(Uyari.HEDEF), k.ekle(o(sev = 80), hepsi))
        assertTrue(k.ekle(o(sev = 81), hepsi).isEmpty())
        assertTrue(k.ekle(o(sev = 81, takili = false), hepsi).isEmpty())
        assertEquals(listOf(Uyari.HEDEF), k.ekle(o(sev = 81), hepsi))
    }
    @Test fun sicaklikSinirdaTekrarlamaz() {
        val k = UyariKarari()
        assertEquals(listOf(Uyari.SICAKLIK), k.ekle(o(c = 43.0), hepsi))
        assertTrue(k.ekle(o(c = 42.9), hepsi).isEmpty())
        assertTrue(k.ekle(o(c = 43.0), hepsi).isEmpty())
        assertTrue(k.ekle(o(c = 41.9), hepsi).isEmpty())
        assertEquals(listOf(Uyari.SICAKLIK), k.ekle(o(c = 43.0), hepsi))
    }
    @Test fun bosalmaAltmisSaniyeSurunce() {
        val k = UyariKarari()
        for (s in 0..59) assertTrue(k.ekle(an(s), hepsi).isEmpty())
        assertEquals(listOf(Uyari.BOSALMA), k.ekle(an(60), hepsi))
        assertTrue(k.ekle(an(61), hepsi).isEmpty())
        assertTrue(k.ekle(an(62, mA = 500.0), hepsi).isEmpty())
        for (s in 63..122) assertTrue(k.ekle(an(s), hepsi).isEmpty())
        assertEquals(listOf(Uyari.BOSALMA), k.ekle(an(123), hepsi))
    }
    @Test fun bosalmaOlcumBoslugundaBastanSayar() {
        val k = UyariKarari()
        k.ekle(an(0), hepsi)
        assertTrue(k.ekle(an(100), hepsi).isEmpty())
    }
    @Test fun teshisler() {
        assertTrue(Analiz.teshis(o(), 12.3, 45, 0).single().contains("(45 W)"))
        assertTrue(Analiz.teshis(o(sev = 90), 12.3, 45, 0).single().contains("normal"))
        assertTrue(Analiz.teshis(o(c = 44.0), 12.3, 45, 0).single().contains("ısı"))
        assertTrue(Analiz.teshis(o(), -1.0, 45, 0).single().contains("boşalıyor"))
    }
}
