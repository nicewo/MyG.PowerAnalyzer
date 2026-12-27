package com.myg.poweranalyzer

import kotlin.math.abs

/** Mini widget'ta görünen her şey; eşitse widget'a yeniden gönderilmez. */
data class MiniYazi(val watt: String, val akim: String, val renk: Int)

const val MINI_YESIL = 0xFF22C55E.toInt()
const val MINI_TURUNCU = 0xFFFF8A1F.toInt()
const val MINI_BEYAZ = 0xFFFFFFFF.toInt()

/** Son 5 saniyedeki ölçümlerden en çok 3'ü. Fiş değiştiyse öncekiler ortalamaya karışmaz. */
fun miniOrnekler(gecmis: List<Olcum>, simdi: Long): List<Olcum> =
    gecmis.takeLast(3).filter { simdi - it.sayac < 5000 && it.takili == gecmis.last().takili }

fun miniYazi(ornekler: List<Olcum>): MiniYazi {
    val dolu = ornekler.filter { it.mA != null }
    if (dolu.isEmpty()) return MiniYazi("—", "—", MINI_BEYAZ)
    return miniYazi(dolu.last().takili, dolu.mapNotNull { it.mA }.average(), dolu.mapNotNull { it.watt }.average())
}

/** Fişte değilken işaret her zaman eksidir: telefonun akım yönü henüz öğrenilmemiş olabilir. */
fun miniYazi(takili: Boolean, mA: Double, watt: Double): MiniYazi {
    val i = if (takili) mA else -abs(mA)
    val w = if (takili) watt else -abs(watt)
    // Yuvarlanınca 1000 mA olan değer A yazılır
    val akim = if (abs(i) < 999.5) isaretli(i, 0, "mA") else isaretli(i / 1000, 2, "A")
    return MiniYazi(isaretli(w, 1, "W"), akim, if (!takili || akim.startsWith("-")) MINI_TURUNCU else MINI_YESIL)
}

/** Sıfıra yuvarlanan eksi değer "-0" yazılmaz. */
private fun isaretli(deger: Double, hane: Int, birim: String): String {
    val s = abs(deger).tr(hane)
    val eksi = deger < 0 && s.any { it in '1'..'9' }
    return if (eksi) "-$s $birim" else "$s $birim"
}
