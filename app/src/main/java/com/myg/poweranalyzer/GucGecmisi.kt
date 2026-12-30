package com.myg.poweranalyzer

import android.annotation.SuppressLint
import android.content.Context
import androidx.core.content.edit
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Bir dakikanın ortalaması; [zaman] dakikanın başı, [watt] işareti [Olcum.watt] ile aynı. */
data class GecmisNokta(
    val zaman: Long, val watt: Double?, val mV: Int, val seviye: Int, val sicaklik: Double,
    val takili: Boolean, val ekran: Boolean,
)

class DakikaToplayici {
    private val olcumler = mutableListOf<Olcum>()

    /** Dakika değiştiyse (saat geri alınsa da) önceki dakikanın ortalamasını döndürür. */
    @Synchronized fun ekle(o: Olcum): GecmisNokta? {
        val onceki = olcumler.firstOrNull()
        val nokta = if (onceki != null && onceki.zaman / DAKIKA != o.zaman / DAKIKA) bosalt() else null
        olcumler += o
        return nokta
    }

    @Synchronized fun bosalt(): GecmisNokta? {
        val ilk = olcumler.firstOrNull() ?: return null
        val n = olcumler.size
        val nokta = GecmisNokta(
            ilk.zaman / DAKIKA * DAKIKA,
            olcumler.mapNotNull { it.watt }.takeIf { it.isNotEmpty() }?.average(),
            olcumler.map { it.mV }.average().roundToInt(),
            olcumler.map { it.seviye }.average().roundToInt(),
            olcumler.map { it.sicaklik }.average(),
            olcumler.count { it.takili } * 2 > n,
            olcumler.count { it.ekranAcik } * 2 > n,
        )
        olcumler.clear()
        return nokta
    }

    private companion object { const val DAKIKA = 60_000L }
}

const val GECMIS_SURE_MS = 48 * 3_600_000L

fun gecmisSatiri(n: GecmisNokta): String = String.format(
    Locale.ROOT, "%d,%s,%d,%d,%.1f,%d,%d",
    n.zaman, n.watt?.let { String.format(Locale.ROOT, "%.3f", it) } ?: "", n.mV, n.seviye, n.sicaklik,
    if (n.takili) 1 else 0, if (n.ekran) 1 else 0,
)

/** Bozuk ya da yarım satır için null. */
fun gecmisNoktasi(satir: String): GecmisNokta? {
    val p = satir.split(',')
    if (p.size != 7) return null
    fun sayi(s: String) = s.toDoubleOrNull()?.takeIf { it.isFinite() }
    fun mantik(s: String) = when (s) { "1" -> true; "0" -> false; else -> null }
    return GecmisNokta(
        p[0].toLongOrNull() ?: return null,
        if (p[1].isEmpty()) null else sayi(p[1]) ?: return null,
        p[2].toIntOrNull() ?: return null,
        p[3].toIntOrNull() ?: return null,
        sayi(p[4]) ?: return null,
        mantik(p[5]) ?: return null,
        mantik(p[6]) ?: return null,
    )
}

/**
 * 48 saatten eskiyi atar. Saat geri alınınca "gelecekte" kalan kayıtlar silinmez (saat düzelebilir);
 * yalnız 48 saatten ilerideki atılır.
 */
fun gecmisAyikla(noktalar: List<GecmisNokta>, simdi: Long): List<GecmisNokta> =
    noktalar.filter { it.zaman in simdi - GECMIS_SURE_MS..simdi + GECMIS_SURE_MS }

@SuppressLint("StaticFieldLeak") // yalnızca applicationContext tutulur
object GucGecmisi {
    private const val GUN_MS = 24 * 3_600_000L
    private var c: Context? = null

    private fun dosya(ctx: Context) = File(ctx.filesDir, "gecmis.csv")

    @Synchronized fun hazirla(ctx: Context) {
        val app = ctx.applicationContext
        c = app
        runCatching {
            val ayar = app.getSharedPreferences("ayar", Context.MODE_PRIVATE)
            val simdi = System.currentTimeMillis()
            if (abs(simdi - ayar.getLong("gecmisAyiklama", 0)) < GUN_MS) return
            val asil = dosya(app)
            if (asil.exists()) {
                val gecici = File(app.filesDir, "gecmis.tmp")
                gecici.writeText(gecmisAyikla(asil.readLines().mapNotNull(::gecmisNoktasi), simdi)
                    .joinToString("") { gecmisSatiri(it) + "\n" })
                if (!gecici.renameTo(asil)) return
            }
            ayar.edit { putLong("gecmisAyiklama", simdi) }
        }
    }

    @Synchronized fun ekle(n: GecmisNokta) {
        val app = c ?: return
        dosya(app).appendText(gecmisSatiri(n) + "\n")
    }

    /** Son [sonMs] içindeki noktalar, zaman sırasıyla. */
    @Synchronized fun oku(sonMs: Long): List<GecmisNokta> {
        val app = c ?: return emptyList()
        val simdi = System.currentTimeMillis()
        return runCatching {
            dosya(app).readLines().mapNotNull(::gecmisNoktasi)
                .filter { it.zaman in simdi - sonMs..simdi }.sortedBy { it.zaman }
        }.getOrDefault(emptyList())
    }
}
