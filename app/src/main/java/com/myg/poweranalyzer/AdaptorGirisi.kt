package com.myg.poweranalyzer

/** Android'den bağımsız uevent hesapları. Değerler adaptörün telefona verdiği giriştir. */
data class AdaptorGirisi(val volt: Double, val amper: Double) {
    val watt: Double get() = volt * amper
}

/** [verim]: bataryaya giren / adaptörden çekilen, 0-1. Hesaplanamıyorsa null. */
data class GirisOzeti(val volt: Double, val amper: Double, val watt: Double, val verim: Double?)

object Uevent {
    private const val ON_EK = "POWER_SUPPLY_"

    /**
     * Girişi verdiği kabul edilen kaynaklar, öncelik sırasıyla. Diğerleri (primary_chg, bms, main...) bilerek yok:
     * onların CURRENT_NOW değeri batarya tarafının akımı olabilir.
     */
    private val KAYNAKLAR = listOf("primary_dvchg", "usb", "ac", "wireless", "dc")

    /** uevent metnini anahtar-değer yapar; POWER_SUPPLY_ öneki atılır. */
    fun coz(metin: String): Map<String, String> = metin.lineSequence().mapNotNull { s ->
        val k = s.substringBefore('=', "").trim().removePrefix(ON_EK)
        if (k.isEmpty()) null else k to s.substringAfter('=').trim()
    }.toMap()

    /** Mantıklı değer yoksa null. Birimler µV ve µA. */
    fun giris(uevent: Map<String, String>): AdaptorGirisi? {
        val v = (uevent["VOLTAGE_NOW"]?.toLongOrNull() ?: return null) / 1e6
        val a = (uevent["CURRENT_NOW"]?.toLongOrNull() ?: return null) / 1e6
        return if (v > 0 && v <= 30 && a > 0 && a <= 12) AdaptorGirisi(v, a) else null
    }

    /** [metinler]: kaynak adı -> uevent içeriği. */
    fun sec(metinler: Map<String, String>): AdaptorGirisi? =
        KAYNAKLAR.firstNotNullOfOrNull { ad -> metinler[ad]?.let { giris(coz(it)) } }

    /** Son 5 örneğin ortalaması. Son örnekte giriş yoksa null: eski değer ekranda kalmaz. */
    fun ozet(gecmis: List<Olcum>): GirisOzeti? {
        if (gecmis.lastOrNull()?.giris == null) return null
        val son = gecmis.takeLast(5).filter { it.giris != null }
        val g = son.map { it.giris!! }
        val ikili = son.filter { it.watt != null }
        val verim = if (ikili.isEmpty()) null else ikili.sumOf { it.watt!! } / ikili.sumOf { it.giris!!.watt }
        return GirisOzeti(
            g.map { it.volt }.average(), g.map { it.amper }.average(), g.map { it.watt }.average(),
            verim?.takeIf { it > 0 && it <= 1 }, // %100 üstü: girişin bir kısmı bu kaynakta ölçülmüyor
        )
    }
}
