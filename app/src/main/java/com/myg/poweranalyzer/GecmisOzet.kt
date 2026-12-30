package com.myg.poweranalyzer

import kotlin.math.abs

/** Bundan uzun boşlukta ölçüm yok sayılır. */
const val GECMIS_BOSLUK_MS = 20 * 60_000L

/** Ortalama W alanları, o yönde hiç ölçüm yoksa null; [cikanWh] ve [ortTuketimW] artı işaretlidir. */
data class GecmisOzet(val girenWh: Double, val cikanWh: Double, val ortSarjW: Double?, val ortTuketimW: Double?)

/**
 * Her nokta sonraki noktaya kadar (en çok [GECMIS_BOSLUK_MS]) geçerlidir; son nokta yalnız kendi dakikası kadar.
 * [n] zaman sırasında olmalı.
 */
fun gecmisOzeti(n: List<GecmisNokta>): GecmisOzet {
    var girenWh = 0.0
    var cikanWh = 0.0
    var sarjMs = 0L
    var tuketimMs = 0L
    n.forEachIndexed { i, p ->
        val w = p.watt ?: return@forEachIndexed
        val ms = n.getOrNull(i + 1)?.let { minOf(it.zaman - p.zaman, GECMIS_BOSLUK_MS) } ?: 60_000L
        if (w > 0) { girenWh += w * ms / 3_600_000; sarjMs += ms }
        if (w < 0) { cikanWh += -w * ms / 3_600_000; tuketimMs += ms }
    }
    fun ortalama(wh: Double, ms: Long) = if (ms > 0) wh * 3_600_000 / ms else null
    return GecmisOzet(girenWh, cikanWh, ortalama(girenWh, sarjMs), ortalama(cikanWh, tuketimMs))
}

/** [deger] olan noktalardan çizim serisi; [GECMIS_BOSLUK_MS] üstü boşlukta yeni parça başlar. */
fun gecmisSerisi(n: List<GecmisNokta>, deger: (GecmisNokta) -> Double?): List<Nokta> {
    var parca = 0
    var onceki: Long? = null
    return n.mapNotNull { p ->
        val d = deger(p) ?: return@mapNotNull null
        if (onceki?.let { p.zaman - it > GECMIS_BOSLUK_MS } == true) parca++
        onceki = p.zaman
        Nokta(p.zaman, d, parca)
    }
}

/** [bas]..[son] penceresinde ölçüm olmayan aralıklar (baştaki ve sondaki dahil). */
fun gecmisBosluklari(n: List<GecmisNokta>, bas: Long, son: Long): List<LongRange> =
    (listOf(bas) + n.map { it.zaman } + son).zipWithNext()
        .filter { (a, b) -> b - a > GECMIS_BOSLUK_MS }
        .map { (a, b) -> a..b }

/** [t] anına en yakın nokta; boşluğun içindeyse null. */
fun gecmisNoktaBul(n: List<GecmisNokta>, t: Long): GecmisNokta? =
    n.minByOrNull { abs(it.zaman - t) }?.takeIf { abs(it.zaman - t) <= GECMIS_BOSLUK_MS / 2 }
