package com.myg.poweranalyzer

import kotlin.math.abs
import kotlin.math.max

data class Oturum(
    val id: Long, val sureSn: Long = 0, val bosSn: Long = 0, val ilkSeviye: Int = 0, val sonSeviye: Int = 0,
    val mAh: Double = 0.0, val wh: Double = 0.0, val enCokW: Double = 0.0, val enCokC: Double = 0.0,
    val acikSn: Double = 0.0, val acikWh: Double = 0.0, val kapaliSn: Double = 0.0, val kapaliWh: Double = 0.0,
    val kapasite: Double? = null,
) {
    val ortW get() = (acikSn + kapaliSn).let { if (it > 0) wh * 3600 / it else 0.0 }
}

/** Uzun kaydın hesabı: her ölçümü oturum toplamlarına ekler. [Oturum.id] kaydın başlama zamanıdır (ms). */
class KayitHesabi {
    private val olcer = KapasiteOlcer()

    fun sifirla() = olcer.sifirla()

    fun ekle(k: Oturum, once: Olcum?, o: Olcum): Oturum {
        val sn = if (once == null || once.zaman < k.id) 0.0 else (o.sayac - once.sayac) / 1000.0
        var y = k.copy(sureSn = (o.zaman - k.id) / 1000, sonSeviye = o.seviye, enCokC = max(k.enCokC, o.sicaklik),
            ilkSeviye = if (k.ilkSeviye < 0) o.seviye else k.ilkSeviye)
        val w = o.watt
        if (sn > 10) { // telefon uyudu: bu aralık ölçülmedi, uydurulmaz
            olcer.sifirla(); y = y.copy(bosSn = k.bosSn + sn.toLong())
        } else if (w != null && sn > 0) {
            val dMah = o.mA!! * sn / 3600; val dWh = w * sn / 3600
            olcer.ekle(o.seviye, dMah)
            y = y.copy(mAh = k.mAh + dMah, wh = k.wh + dWh, enCokW = max(k.enCokW, abs(w)), kapasite = olcer.tahmin ?: k.kapasite)
            y = if (o.ekranAcik) y.copy(acikSn = k.acikSn + sn, acikWh = k.acikWh + dWh) else y.copy(kapaliSn = k.kapaliSn + sn, kapaliWh = k.kapaliWh + dWh)
        }
        return y
    }
}
