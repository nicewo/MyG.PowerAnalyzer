package com.myg.poweranalyzer

data class TestSonucu(val id: Long, val ad: String, val watt: Double, val enCok: Double, val mA: Double, val mV: Int, val seviye: Int, val sicaklik: Double)

/** Adaptör / kablo testinin hesabı. Zaman, ölçümlerin [Olcum.sayac] değerinden (ms) okunur. */
class AdaptorTesti {
    sealed interface Adim {
        data class Suruyor(val kalanSn: Int) : Adim
        data object FisCekildi : Adim
        /** [sonuc] null ise son 20 sn'de hiç akım değeri gelmemiştir. */
        data class Bitti(val sonuc: TestSonucu?) : Adim
    }

    private var ad = ""
    private var bitis = 0L
    private val ornek = mutableListOf<Olcum>()

    @Synchronized fun basla(testAdi: String, simdi: Long) {
        ornek.clear(); ad = testAdi.ifBlank { "Adsız test" }; bitis = simdi + SURE_SN * 1000
    }

    @Synchronized fun ekle(o: Olcum): Adim {
        if (!o.takili) return Adim.FisCekildi
        ornek += o
        val kalan = ((bitis - o.sayac) / 1000).toInt()
        if (kalan > 0) return Adim.Suruyor(kalan)
        // İlk 10 sn protokol anlaşması ve rampa olabilir, ortalamaya girmez
        val d = ornek.filter { it.sayac > bitis - 20_000 && it.watt != null }
        return Adim.Bitti(
            if (d.isEmpty()) null else TestSonucu(o.zaman, ad, d.map { it.watt!! }.average(), d.maxOf { it.watt!! },
                d.map { it.mA!! }.average(), d.map { it.mV }.average().toInt(), o.seviye, o.sicaklik)
        )
    }

    companion object {
        const val SURE_SN = 30
    }
}
