package com.myg.poweranalyzer

import java.text.SimpleDateFormat
import java.util.Locale

/** [parca] değişiyorsa iki nokta arasında ölçülmemiş aralık vardır; çizgiyle birleştirilmez. */
data class Nokta(val zaman: Long, val deger: Double, val parca: Int)

data class KayitVerisi(val guc: List<Nokta>, val sicaklik: List<Nokta>, val seviye: List<Nokta>)

/** CSV satırları ~5 sn arayla yazılır; [KayitHesabi] ile aynı sınır: 10 sn üstü ölçülmemiş sayılır. */
private const val BOSLUK_MS = 10_000L

/** Kayıt CSV'sini okur. Boş ya da yarım yazılmış alanlar atlanır. */
fun csvOku(satirlar: List<String>): KayitVerisi {
    val bicim = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT)
    val alanlar = satirlar.drop(1).mapNotNull { satir ->
        val a = satir.split(';')
        if (a.size < 8) return@mapNotNull null
        runCatching { bicim.parse(a[0])!!.time }.getOrNull()?.let { it to a }
    }
    fun seri(sutun: Int): List<Nokta> {
        var parca = 0
        var onceki: Long? = null
        return alanlar.mapNotNull { (t, a) ->
            val v = a[sutun].replace(',', '.').toDoubleOrNull() ?: return@mapNotNull null
            if (onceki?.let { t - it > BOSLUK_MS || t < it } == true) parca++
            onceki = t
            Nokta(t, v, parca)
        }
    }
    return KayitVerisi(seri(4), seri(5), seri(1))
}

/** En çok [enCok] nokta bırakır: veriyi eşit dilimlere böler, her dilimin en küçüğünü ve en büyüğünü tutar. */
fun seyrelt(n: List<Nokta>, enCok: Int = 600): List<Nokta> {
    if (n.size <= enCok) return n
    val dilim = enCok / 2
    return (0 until dilim).flatMap { d ->
        val aralik = (d * n.size / dilim) until ((d + 1) * n.size / dilim)
        val kucuk = aralik.minBy { n[it].deger }
        val buyuk = aralik.maxBy { n[it].deger }
        listOf(minOf(kucuk, buyuk), maxOf(kucuk, buyuk)).distinct().map { n[it] }
    }
}
