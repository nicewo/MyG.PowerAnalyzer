package com.myg.poweranalyzer

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.DrawableRes
import androidx.core.content.edit
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.abs
import kotlin.math.roundToInt

private const val ISTEK_ARASI = 30 * 60 * 1000L
private const val ESKI = 3 * 60 * 60 * 1000L

data class Sehir(val ad: String, val il: String?, val ulke: String?, val enlem: Double, val boylam: Double) {
    /** "Kadıköy, İstanbul, Türkiye"; il adı şehirle aynıysa tekrarlanmaz. */
    val tamAd: String get() = listOfNotNull(ad, il.takeIf { it != ad }, ulke).joinToString(", ")
}

data class HavaVerisi(val derece: Double, val kod: Int, val zaman: Long)

enum class HavaSimgesi(val ad: String, @DrawableRes val cizim: Int) {
    GUNES("Açık", R.drawable.hava_gunes),
    AY("Açık, gece", R.drawable.hava_ay),
    PARCALI("Parçalı bulutlu", R.drawable.hava_parcali),
    PARCALI_GECE("Parçalı bulutlu", R.drawable.hava_parcali_gece),
    BULUT("Bulutlu", R.drawable.hava_bulut),
    SIS("Sisli", R.drawable.hava_sis),
    YAGMUR("Yağmurlu", R.drawable.hava_yagmur),
    KAR("Karlı", R.drawable.hava_kar),
    FIRTINA("Fırtınalı", R.drawable.hava_firtina),
}

/** WMO hava kodu → simge; bilinmeyen kodda null (yalnız derece görünür). [gunduz] güneş hesabından gelir. */
fun havaSimgesi(kod: Int, gunduz: Boolean): HavaSimgesi? = when (kod) {
    0, 1 -> if (gunduz) HavaSimgesi.GUNES else HavaSimgesi.AY
    2 -> if (gunduz) HavaSimgesi.PARCALI else HavaSimgesi.PARCALI_GECE
    3 -> HavaSimgesi.BULUT
    45, 48 -> HavaSimgesi.SIS
    in 51..67, in 80..82 -> HavaSimgesi.YAGMUR
    in 71..77, 85, 86 -> HavaSimgesi.KAR
    in 95..99 -> HavaSimgesi.FIRTINA
    else -> null
}

/** Tam sayıya yuvarlar; "-0°" yazılmaz. */
fun dereceYaz(derece: Double) = "${derece.roundToInt()}°"

/** 3 saatten eski veri gösterilmez. Telefonun saati geri alınmışsa da aynı sınır geçerli. */
fun havaTaze(zaman: Long, simdi: Long) = abs(simdi - zaman) <= ESKI

/** Son denemeden (başarısız olsa da) 30 dakika geçtiyse ya da saat geri alınmışsa. */
fun havaIstekZamani(son: Long, simdi: Long) = simdi < son || simdi - son >= ISTEK_ARASI

/** Open-Meteo forecast yanıtı; bozuksa ya da sıcaklık yoksa null. */
fun havaCoz(json: String, zaman: Long): HavaVerisi? = runCatching {
    val g = JSONObject(json).getJSONObject("current")
    HavaVerisi(g.getDouble("temperature_2m"), g.optInt("weather_code", -1), zaman)
}.getOrNull()

/** Open-Meteo geocoding yanıtı. Sonuç yoksa "results" alanı hiç gelmez; adı ya da koordinatı eksik kayıt atlanır. */
fun sehirleriCoz(json: String): List<Sehir> {
    val a = runCatching { JSONObject(json).optJSONArray("results") }.getOrNull() ?: return emptyList()
    return (0 until a.length()).mapNotNull { n ->
        runCatching {
            val j = a.getJSONObject(n)
            fun yazi(k: String) = if (j.isNull(k)) null else j.getString(k).takeIf { it.isNotBlank() }
            Sehir(yazi("name")!!, yazi("admin1"), yazi("country"), j.getDouble("latitude"), j.getDouble("longitude"))
        }.getOrNull()
    }
}

@SuppressLint("StaticFieldLeak") // yalnızca applicationContext tutulur
object Hava {
    /** Seçili şehir; yoksa widget'ta "Şehir seç" yazar. */
    val sehir = MutableStateFlow<Sehir?>(null)
    private val kapsam = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var c: Context
    private lateinit var ayar: SharedPreferences
    private var istek: Job? = null

    @Synchronized fun hazirla(ctx: Context) {
        if (::c.isInitialized) return
        c = ctx.applicationContext
        ayar = c.getSharedPreferences("hava", Context.MODE_PRIVATE)
        val ad = ayar.getString("ad", null) ?: return
        val enlem = ayar.getString("enlem", null)?.toDoubleOrNull() ?: return
        val boylam = ayar.getString("boylam", null)?.toDoubleOrNull() ?: return
        sehir.value = Sehir(ad, ayar.getString("il", null), ayar.getString("ulke", null), enlem, boylam)
    }

    /** Önbellekteki son değer; şehir seçilmemişse, veri yoksa ya da eskiyse null. */
    @Synchronized fun son(ctx: Context): HavaVerisi? {
        hazirla(ctx)
        if (sehir.value == null || !ayar.contains("zaman")) return null
        return HavaVerisi(ayar.getFloat("derece", 0f).toDouble(), ayar.getInt("kod", -1), ayar.getLong("zaman", 0))
            .takeIf { havaTaze(it.zaman, System.currentTimeMillis()) }
    }

    /** Şehri saklar, eski şehrin değerini siler ve hemen bir kez çeker. */
    @Synchronized fun sec(ctx: Context, s: Sehir) {
        hazirla(ctx)
        ayar.edit {
            clear()
            putString("ad", s.ad); putString("il", s.il); putString("ulke", s.ulke)
            putString("enlem", s.enlem.toString()); putString("boylam", s.boylam.toString())
        }
        sehir.value = s
        cek(s)
    }

    /** Beklemez; süren ya da yeni başlayan isteği döndürür. 30 dakika dolmadıysa null. */
    @Synchronized fun gerekirseCek(ctx: Context): Job? {
        hazirla(ctx)
        istek?.takeIf { it.isActive }?.let { return it }
        val s = sehir.value ?: return null
        if (!havaIstekZamani(ayar.getLong("deneme", 0), System.currentTimeMillis())) return null
        return cek(s)
    }

    private fun cek(s: Sehir): Job {
        ayar.edit { putLong("deneme", System.currentTimeMillis()) }
        return kapsam.launch {
            runCatching { PanoWidget.guncelle(c) } // yeni şehrin yayı ağı beklemez
            // İnternet yoksa son değer kalır
            runCatching {
                val json = indir("https://api.open-meteo.com/v1/forecast?latitude=${s.enlem}&longitude=${s.boylam}&current=temperature_2m,weather_code")
                havaCoz(json, System.currentTimeMillis())?.let { sakla(s, it) }
            }
            runCatching { PanoWidget.guncelle(c) }
        }.also { istek = it }
    }

    /** İstek sürerken başka şehir seçildiyse sonuç atılır. */
    @Synchronized private fun sakla(s: Sehir, h: HavaVerisi) {
        if (sehir.value != s) return
        ayar.edit { putFloat("derece", h.derece.toFloat()); putInt("kod", h.kod); putLong("zaman", h.zaman) }
    }

    /** Ağ hatasında istisna; sonuç yoksa boş liste. */
    suspend fun ara(ad: String): List<Sehir> = withContext(Dispatchers.IO) {
        sehirleriCoz(indir("https://geocoding-api.open-meteo.com/v1/search?name=${URLEncoder.encode(ad, "UTF-8")}&count=10&language=tr&format=json"))
    }

    private fun indir(adres: String): String {
        val b = URL(adres).openConnection() as HttpURLConnection
        try {
            b.connectTimeout = 5000; b.readTimeout = 5000
            b.setRequestProperty("User-Agent", "MyG-PowerAnalyzer")
            if (b.responseCode != 200) throw IOException("HTTP ${b.responseCode}")
            return b.inputStream.bufferedReader().use { it.readText() }
        } finally {
            b.disconnect()
        }
    }
}
