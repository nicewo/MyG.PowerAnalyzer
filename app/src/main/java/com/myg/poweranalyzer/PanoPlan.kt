package com.myg.poweranalyzer

import kotlin.math.max
import kotlin.math.min

/** Widget ölçüsü, dp. */
data class Boyut(val genislik: Float, val yukseklik: Float)

/** Uzundan kısaya: yer daralınca önce gün, sonra ay adı kısalır. */
val TARIH_BICIMLERI = listOf("d MMMM EEEE", "d MMMM EEE", "d MMM EEE")

/** En uzun metinlerin genişliği, yazı boyutunun katı olarak. [tarih] sırası [TARIH_BICIMLERI] ile aynı. */
data class PanoOran(
    val saat: Float, val tarih: List<Float>, val hava: Float,
    val watt: Float, val akim: Float,
    /** Dikey düzendeki tek satır: "-12,3 W · -999 mA". */
    val guc: Float,
    /** Bir satırın yüksekliği. */
    val satir: Float,
)

/** Yazı boyutları dp. [alt] tarih, hava ve (yatayda) akım satırının boyutu. */
data class PanoPlan(val dikey: Boolean, val saat: Float, val alt: Float, val guc: Float, val tarih: String)

/** Simgenin kenarı, satır yazısının katı. Satır yüksekliğini aşmamalı. */
const val SIMGE_ORANI = 1.1f

// pano_widget.xml ve pano_widget_dikey.xml içindeki boşluklarla aynı olmalı
private const val KENAR = 2f
private const val CIZGI = 17f
private const val HAVA_BOSLUK = 9f
private const val PAY = 0.98f

/** İki satır yüksekliğinde ve dar ise dikey. */
fun panoDikey(b: Boyut) = b.yukseklik >= 110 && b.genislik < 200

fun panoPlan(b: Boyut, o: PanoOran, hava: Boolean): PanoPlan {
    val en = (b.genislik - 2 * KENAR) * PAY
    val boy = (b.yukseklik - 2 * KENAR) / o.satir
    return if (panoDikey(b)) dikeyPlan(en, boy, o, hava) else yatayPlan(en, boy, o, hava)
}

private fun yatayPlan(en: Float, boy: Float, o: PanoOran, hava: Boolean): PanoPlan {
    val alt0 = min(15f, boy * 0.25f)
    val guc0 = min(24f, (boy - alt0) * 0.6f)
    val bos = en - CIZGI
    val satirBos = bos - if (hava) HAVA_BOSLUK else 0f
    fun sag(alt: Float, guc: Float) = max(guc * o.watt, alt * o.akim)
    fun olcek(n: Int) = satirBos / (alt0 * (o.tarih[n] + if (hava) o.hava else 0f) + sag(alt0, guc0))
    val n = o.tarih.indices.firstOrNull { olcek(it) >= 1 } ?: o.tarih.lastIndex
    val k = min(1f, olcek(n))
    val alt = alt0 * k
    val guc = guc0 * k
    // Satır daralınca saat küçülmez, kalan yeri kullanır
    val saat = minOf(48f, boy - alt, (bos - sag(alt, guc)) / o.saat)
    return PanoPlan(false, saat, alt, guc, TARIH_BICIMLERI[n])
}

private fun dikeyPlan(en: Float, boy: Float, o: PanoOran, hava: Boolean): PanoPlan {
    val alt0 = min(17f, boy * 0.14f)
    fun olcek(n: Int) = en / (alt0 * max(o.tarih[n], o.guc))
    val n = o.tarih.indices.firstOrNull { olcek(it) >= 1 } ?: o.tarih.lastIndex
    val alt = alt0 * min(1f, olcek(n))
    val saat = minOf(56f, boy - alt * (if (hava) 3 else 2), en / o.saat)
    return PanoPlan(true, saat, alt, alt, TARIH_BICIMLERI[n])
}
