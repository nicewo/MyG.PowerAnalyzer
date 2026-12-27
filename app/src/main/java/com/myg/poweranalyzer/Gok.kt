package com.myg.poweranalyzer

import kotlin.math.*

// Güneş ve ay hesabı: internet ve Android gerekmez. Zamanlar UTC epoch ms, açılar derece (boylam doğu artı).

private const val GUN_MS = 86_400_000L
/** Kırılma ve güneş yarıçapıyla birlikte ufuk, NOAA. */
private const val UFUK = 90.833

/** [oran] gündüz doğumdan batıma, gece batımdan ertesi doğuma 0..1. [evre] 0 yeniay, 0,5 dolunay, 1 yine yeniay. */
data class GokDurumu(val gunduz: Boolean, val oran: Double, val evre: Double)

/** O günün olayları; kutup gününde ve gecesinde ikisi de null. */
data class GunesGunu(val ogle: Long, val dogum: Long?, val batim: Long?, val hepGunduz: Boolean)

private class Gunes(val egim: Double, val zamanDenklemi: Double, val boylam: Double)

private fun yuzyil(t: Long) = (t / GUN_MS.toDouble() + 2440587.5 - 2451545.0) / 36525

/** NOAA güneş formülü: eğim (radyan), zaman denklemi (dakika), ekliptik boylam (derece). */
private fun gunes(t: Long): Gunes {
    val y = yuzyil(t)
    val l0 = 280.46646 + y * (36000.76983 + y * 0.0003032)
    val m = Math.toRadians(357.52911 + y * (35999.05029 - 0.0001537 * y))
    val e = 0.016708634 - y * (0.000042037 + 0.0000001267 * y)
    val merkez = sin(m) * (1.914602 - y * (0.004817 + 0.000014 * y)) + sin(2 * m) * (0.019993 - 0.000101 * y) + sin(3 * m) * 0.000289
    val om = Math.toRadians(125.04 - 1934.136 * y)
    val boylam = l0 + merkez - 0.00569 - 0.00478 * sin(om)
    val eps = Math.toRadians(23.4392911 - 0.0130042 * y + 0.00256 * cos(om))
    val k = tan(eps / 2).pow(2)
    val l = Math.toRadians(l0)
    val denklem = 4 * Math.toDegrees(k * sin(2 * l) - 2 * e * sin(m) + 4 * e * k * sin(m) * cos(2 * l) -
        0.5 * k * k * sin(4 * l) - 1.25 * e * e * sin(2 * m))
    return Gunes(asin(sin(eps) * sin(Math.toRadians(boylam))), denklem, boylam)
}

/** [t] anına en yakın güneş öğlesi. */
private fun ogle(t: Long, boylam: Double): Long {
    var s = t
    repeat(2) {
        val dk = s.mod(GUN_MS) / 60_000.0 + gunes(s).zamanDenklemi + 4 * boylam - 720
        s -= (((dk + 720).mod(1440.0) - 720) * 60_000).roundToLong()
    }
    return s
}

/** [t] anına en yakın öğlenin günü. */
fun gunesGunu(t: Long, enlem: Double, boylam: Double): GunesGunu {
    val o = ogle(t, boylam)
    val e = Math.toRadians(enlem)
    fun kosinus(an: Long) = gunes(an).egim.let { cos(Math.toRadians(UFUK)) / (cos(e) * cos(it)) - tan(e) * tan(it) }
    fun olay(yon: Int): Long? {
        var an = o
        repeat(3) {
            val k = kosinus(an)
            if (!(k in -1.0..1.0)) return null
            an = o + (yon * Math.toDegrees(acos(k)) * 4 * 60_000).roundToLong()
        }
        return an
    }
    val dogum = olay(-1)
    val batim = olay(1)
    // Kutup gününe geçişte yalnız biri bulunabilir; o gün bütün sayılır
    return if (dogum != null && batim != null) GunesGunu(o, dogum, batim, false) else GunesGunu(o, null, null, kosinus(o) < 0)
}

fun gokDurumu(t: Long, enlem: Double, boylam: Double): GokDurumu {
    val g = gunesGunu(t, enlem, boylam)
    fun oran(bas: Long, son: Long) = ((t - bas).toDouble() / (son - bas).coerceAtLeast(1)).coerceIn(0.0, 1.0)
    val evre = ayEvresi(t)
    if (g.dogum == null || g.batim == null) {
        // Kutup günü gece yarısından gece yarısına, kutup gecesi öğleden öğleye tek yay
        val bas = if (g.hepGunduz) g.ogle - GUN_MS / 2 else if (t < g.ogle) g.ogle - GUN_MS else g.ogle
        return GokDurumu(g.hepGunduz, oran(bas, bas + GUN_MS), evre)
    }
    return when {
        t < g.dogum -> GokDurumu(false, oran(gunesGunu(g.ogle - GUN_MS, enlem, boylam).batim ?: (g.ogle - GUN_MS / 2), g.dogum), evre)
        t < g.batim -> GokDurumu(true, oran(g.dogum, g.batim), evre)
        else -> GokDurumu(false, oran(g.batim, gunesGunu(g.ogle + GUN_MS, enlem, boylam).dogum ?: (g.ogle + GUN_MS / 2)), evre)
    }
}

/** Ay ile güneşin ekliptik boylam farkı, tam tur 1 (Meeus'un en büyük terimleri; hata 1 saatin altında). */
fun ayEvresi(t: Long): Double {
    val y = yuzyil(t)
    fun r(a: Double, b: Double) = Math.toRadians(a + b * y)
    val ma = r(134.963, 477198.8676)
    val d = r(297.850, 445267.1115)
    val m = r(357.529, 35999.0503)
    val f = r(93.272, 483202.0175)
    val ay = 218.316 + 481267.8813 * y + 6.289 * sin(ma) + 1.274 * sin(2 * d - ma) + 0.658 * sin(2 * d) +
        0.214 * sin(2 * ma) - 0.186 * sin(m) - 0.114 * sin(2 * f)
    return (ay - gunes(t).boylam).mod(360.0) / 360
}

// Onaylı taslağın ölçüleri: 1080 px genişlikte px, 3 px = 1 dp
const val YAY_YARI_EN = 150f
const val YAY_BOY = 104f
const val YAY_KALINLIK = 7f
const val NOKTA_CAP = 4f
const val NOKTA_ARA = 13f
const val GUNES_R = 18f
const val AY_R = 20f
const val HALE_R = 52f
const val SIMGE_EN = 74f
const val SIMGE_BOY = 66f
const val DERECE_BOY = 66f
const val SIMGE_ARA = 12f

/** Yayın [oran] noktası; başlangıç tabanın ortası, y yukarı artı. */
fun yayX(oran: Double, yariEn: Float) = (-cos(PI * oran) * yariEn).toFloat()
fun yayY(oran: Double, boy: Float) = (sin(PI * oran) * boy).toFloat()

/** Işıktan sonra kalan yoldaki noktaların yay oranları; aralık yay üstünde ölçülür. */
fun kalanNoktalar(oran: Double): List<Double> {
    val adim = 0.0005
    val sonuc = ArrayList<Double>()
    var x = oran
    var yol = 0.0
    var hedef = (AY_R + NOKTA_ARA).toDouble()
    while (x <= 1) {
        if (yol >= hedef) { sonuc += x; hedef += NOKTA_ARA }
        yol += PI * adim * hypot(YAY_YARI_EN * sin(PI * x), YAY_BOY * cos(PI * x))
        x += adim
    }
    return sonuc
}

/** Çizimin ekranda görünen hâli, px. Bu değişmedikçe yay yeniden çizilmez. [ay] gündüz null. */
data class YayKonum(val x: Int, val y: Int, val ay: AyGorunum?)

/** [sinir]: aydınlık sınırının diskin ortasından uzaklığı (px); artı hilal, eksi şişkin ay. */
data class AyGorunum(val buyuyor: Boolean, val sinir: Int)

/** [birim]: taslaktaki 1 px'in ekrandaki px karşılığı. */
fun yayKonum(g: GokDurumu, birim: Float) = YayKonum(
    yayX(g.oran, YAY_YARI_EN * birim).roundToInt(), yayY(g.oran, YAY_BOY * birim).roundToInt(),
    if (g.gunduz) null else AyGorunum(g.evre < 0.5, (cos(2 * PI * g.evre) * AY_R * birim).roundToInt()),
)
