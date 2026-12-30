package com.myg.poweranalyzer

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.content.edit
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.max

data class Ozellik(val ad: String, val deger: String)

data class Durum(
    val son: Olcum? = null, val gecmis: List<Olcum> = emptyList(), val isi: Int = 0,
    val ozellikler: List<Ozellik> = emptyList(),
    val testKalan: Int? = null, val testHata: String? = null, val testler: List<TestSonucu> = emptyList(),
    val kayit: Oturum? = null, val oturumlar: List<Oturum> = emptyList(),
    val kapasiteMah: Int = 0, val enCokW: Int = 0,
    val uyari: UyariAyar = UyariAyar(),
    val canliWidget: Boolean = true,
    val arkaPlanGecmis: Boolean = true,
) {
    /** Son 5 örneğin ortalaması; ekrandaki sayı zıplamasın diye. */
    val ortW: Double? get() = gecmis.takeLast(5).mapNotNull { it.watt }.takeIf { it.isNotEmpty() }?.average()
    val ortMa: Double? get() = gecmis.takeLast(5).mapNotNull { it.mA }.takeIf { it.isNotEmpty() }?.average()
}

@SuppressLint("StaticFieldLeak") // yalnızca applicationContext tutulur
object Motor {
    val durum = MutableStateFlow(Durum())
    private val kapsam = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var c: Context
    private val ayar by lazy { c.getSharedPreferences("ayar", Context.MODE_PRIVATE) }
    private val klasor by lazy { File(c.filesDir, "kayit").apply { mkdirs() } }
    private lateinit var cozucu: AkimCozucu
    private var dongu: Job? = null
    private var kullanan = 0
    private val test = AdaptorTesti()
    private val hesap = KayitHesabi()
    private var sonYazma = 0L
    private val toplayici = DakikaToplayici()

    @Synchronized fun hazirla(ctx: Context) {
        if (::c.isInitialized) return
        c = ctx.applicationContext
        GucGecmisi.hazirla(c)
        cozucu = AkimCozucu(ayar.getLong("enBuyukHam", 0), ayar.getInt("sarjYonu", 0), ayar.getInt("bosYonu", 0))
        val lk7k = Build.MODEL.contains("LK7k", true)
        durum.update {
            it.copy(
                kapasiteMah = ayar.getInt("kapasite", if (lk7k) 8000 else profilKapasitesi()),
                enCokW = ayar.getInt("enCokW", if (lk7k) 45 else 0),
                testler = testleriOku(), oturumlar = oturumlariOku(),
                canliWidget = ayar.getBoolean("canliWidget", true),
                arkaPlanGecmis = ayar.getBoolean("arkaPlanGecmis", true),
                uyari = UyariAyar(
                    ayar.getBoolean("uyariHedefAcik", false), ayar.getInt("uyariHedef", 80),
                    ayar.getBoolean("uyariSicaklikAcik", false), ayar.getInt("uyariSicaklik", 43),
                    ayar.getBoolean("uyariBosalmaAcik", false),
                ),
            )
        }
    }

    /** Her çağrı bir [birak] ister. */
    @Synchronized fun basla(ctx: Context) {
        hazirla(ctx)
        if (kullanan++ > 0) return
        dongu = kapsam.launch {
            try {
                while (isActive) { runCatching { adim() }; delay(1000) }
            } finally { // birak: yarım kalan dakika da yazılsın
                runCatching { toplayici.bosalt()?.let(GucGecmisi::ekle) }
            }
        }
    }

    @Synchronized fun birak() {
        if (kullanan > 0 && --kullanan == 0) dongu?.cancel()
    }

    /** Ölçüm döngüsü sürüyor mu (geçmişe dakikalık noktayı o yazar). */
    val calisiyor: Boolean @Synchronized get() = kullanan > 0

    fun arkaPlanGecmisAyarla(acik: Boolean) {
        ayar.edit { putBoolean("arkaPlanGecmis", acik) }
        durum.update { it.copy(arkaPlanGecmis = acik) }
    }

    fun canliWidgetAyarla(acik: Boolean) {
        ayar.edit { putBoolean("canliWidget", acik) }
        durum.update { it.copy(canliWidget = acik) }
    }

    fun ayarla(kapasite: Int, w: Int) {
        ayar.edit { putInt("kapasite", kapasite); putInt("enCokW", w) }
        durum.update { it.copy(kapasiteMah = kapasite, enCokW = w) }
    }

    fun uyariAyarla(a: UyariAyar) {
        ayar.edit {
            putBoolean("uyariHedefAcik", a.hedefAcik); putInt("uyariHedef", a.hedef)
            putBoolean("uyariSicaklikAcik", a.sicaklikAcik); putInt("uyariSicaklik", a.sicaklik)
            putBoolean("uyariBosalmaAcik", a.bosalmaAcik)
        }
        durum.update { it.copy(uyari = a) }
    }

    private class Okuma(val olcum: Olcum, val niyet: Intent, val ham: Long?)

    /** Döngü çalışmıyorken (widget) tek ölçüm; durum akışını ve kaydı etkilemez. */
    fun anlik(ctx: Context): Olcum? { hazirla(ctx); return oku()?.olcum }

    @Synchronized private fun oku(): Okuma? {
        val i = c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
        val bm = c.getSystemService(BatteryManager::class.java)
        val pm = c.getSystemService(PowerManager::class.java)
        fun e(k: String) = i.getIntExtra(k, 0)
        fun uzun(p: Int) = bm.getLongProperty(p).takeIf { it != Long.MIN_VALUE }
        val fis = e(BatteryManager.EXTRA_PLUGGED)
        val kod = e(BatteryManager.EXTRA_STATUS)
        val ham = uzun(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)?.let { if (it == Int.MIN_VALUE.toLong()) null else it }
        val eskiSarj = cozucu.sarjYonu; val eskiBos = cozucu.bosYonu; val eskiBuyuk = cozucu.enBuyukHam
        val sarjda = kod == BatteryManager.BATTERY_STATUS_CHARGING
        val mA = ham?.takeIf { it != 0L || cozucu.enBuyukHam > 0 }?.let { cozucu.coz(it, fis != 0, sarjda) }
        if (eskiSarj != cozucu.sarjYonu || eskiBos != cozucu.bosYonu || (eskiBuyuk < 20_000 && cozucu.enBuyukHam > eskiBuyuk))
            ayar.edit { putLong("enBuyukHam", cozucu.enBuyukHam); putInt("sarjYonu", cozucu.sarjYonu); putInt("bosYonu", cozucu.bosYonu) }
        val o = Olcum(
            System.currentTimeMillis(), SystemClock.elapsedRealtime(), mA,
            e(BatteryManager.EXTRA_VOLTAGE).let { if (it in 1..10) it * 1000 else it },
            e(BatteryManager.EXTRA_LEVEL) * 100 / max(1, e(BatteryManager.EXTRA_SCALE)),
            e(BatteryManager.EXTRA_TEMPERATURE) / 10.0, fis != 0,
            when (fis) { 0 -> "Batarya"; 1 -> "Adaptör"; 2 -> "USB"; 4 -> "Kablosuz"; 8 -> "Dock"; else -> "Diğer" },
            when (kod) { 2 -> "Şarj oluyor"; 3 -> "Boşalıyor"; 4 -> "Şarj etmiyor"; 5 -> "Dolu"; else -> "Bilinmiyor" },
            pm.isInteractive,
        )
        return Okuma(o, i, ham)
    }

    private fun adim() {
        val okuma = oku() ?: return
        val o = okuma.olcum; val i = okuma.niyet; val ham = okuma.ham
        val bm = c.getSystemService(BatteryManager::class.java)
        val pm = c.getSystemService(PowerManager::class.java)
        fun uzun(p: Int) = bm.getLongProperty(p).takeIf { it != Long.MIN_VALUE }
        val isi = if (Build.VERSION.SDK_INT >= 29) pm.currentThermalStatus else 0
        val onceki = durum.value.son
        durum.update { it.copy(son = o, gecmis = (it.gecmis + o).takeLast(300), isi = isi, ozellikler = ozellikler(i, ham, o, ::uzun, isi)) }
        testAdimi(o)
        kayitAdimi(onceki, o)
        runCatching { toplayici.ekle(o)?.let(GucGecmisi::ekle) }
    }

    private fun ozellikler(i: Intent, ham: Long?, o: Olcum, uzun: (Int) -> Long?, isi: Int): List<Ozellik> = buildList {
        val yok = "Telefon vermiyor"
        val kap = durum.value.kapasiteMah
        add(Ozellik("Batarya sağlığı", when (i.getIntExtra("health", 1)) { 2 -> "İyi"; 3 -> "Aşırı sıcak"; 4 -> "Ölü"; 5 -> "Aşırı voltaj"; 6 -> "Arıza"; 7 -> "Soğuk"; else -> "Bilinmiyor" }))
        add(Ozellik("Şarj döngüsü", if (Build.VERSION.SDK_INT >= 34) i.getIntExtra("android.os.extra.CYCLE_COUNT", -1).let { if (it > 0) "$it" else yok } else "Android 14 gerekir"))
        add(Ozellik("Teknoloji", i.getStringExtra("technology") ?: yok))
        add(Ozellik("Tasarım kapasitesi", if (kap > 0) "$kap mAh" else "Ayarlanmadı"))
        val say = uzun(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)?.let { Analiz.sayacMah(it, o.seviye, kap) }
        add(Ozellik("Kalan yük", say?.let { (m, k) -> "${m.tr(0)} mAh" + if (k > 1) " (×$k düzeltildi)" else "" } ?: yok))
        val mc = i.getIntExtra("max_charging_current", 0); val mv = i.getIntExtra("max_charging_voltage", 0)
        add(Ozellik("Kaynağın bildirdiği sınır", if (mc > 0) "${(mc / 1e6).tr(2)} A" + (if (mv > 0) " · ${(mv / 1e6).tr(1)} V" else "") else yok))
        add(Ozellik("Isı kısıtlaması", listOf("Yok", "Hafif", "Orta", "Ciddi", "Kritik", "Acil", "Kapanma").getOrElse(isi) { "$isi" }))
        add(Ozellik("Ham akım değeri", ham?.toString() ?: yok))
        add(Ozellik("Telefon", "${telefonAdi(Build.MANUFACTURER, Build.MODEL)} · Android ${Build.VERSION.RELEASE}"))
    }

    // --- Adaptör / kablo testi ---
    fun testBaslat(ad: String) {
        if (durum.value.son?.takili != true) { durum.update { it.copy(testHata = "Önce şarj aletini tak.") }; return }
        test.basla(ad, SystemClock.elapsedRealtime())
        durum.update { it.copy(testKalan = AdaptorTesti.SURE_SN, testHata = null) }
    }

    fun testIptal() = durum.update { it.copy(testKalan = null) }

    private fun testAdimi(o: Olcum) {
        if (durum.value.testKalan == null) return
        val sonuc = when (val a = test.ekle(o)) {
            AdaptorTesti.Adim.FisCekildi -> { durum.update { it.copy(testKalan = null, testHata = "Şarj kesildi, test iptal edildi.") }; return }
            is AdaptorTesti.Adim.Suruyor -> { durum.update { it.copy(testKalan = a.kalanSn) }; return }
            is AdaptorTesti.Adim.Bitti -> a.sonuc
        }
        durum.update {
            if (sonuc == null) it.copy(testKalan = null, testHata = "Telefon akım değeri vermiyor.")
            else it.copy(testKalan = null, testler = listOf(sonuc) + it.testler)
        }
        testleriYaz()
    }

    fun testSil(id: Long) { durum.update { d -> d.copy(testler = d.testler.filter { it.id != id }) }; testleriYaz() }

    private fun testleriYaz() = File(c.filesDir, "testler.json").writeText(JSONArray(durum.value.testler.map {
        JSONObject().put("id", it.id).put("ad", it.ad).put("w", it.watt).put("max", it.enCok).put("ma", it.mA).put("mv", it.mV).put("sev", it.seviye).put("c", it.sicaklik)
    }).toString())

    private fun testleriOku(): List<TestSonucu> = runCatching {
        val a = JSONArray(File(c.filesDir, "testler.json").readText())
        List(a.length()) { n -> a.getJSONObject(n).run { TestSonucu(getLong("id"), getString("ad"), getDouble("w"), getDouble("max"), getDouble("ma"), getInt("mv"), getInt("sev"), getDouble("c")) } }
    }.getOrDefault(emptyList())

    // --- Uzun kayıt ---
    fun csv(id: Long) = File(klasor, "guc-$id.csv")

    fun kayitBaslat() {
        if (durum.value.kayit != null) return
        hesap.sifirla(); sonYazma = 0
        val id = System.currentTimeMillis()
        csv(id).writeText("\uFEFFzaman;seviye_%;akim_mA;voltaj_mV;guc_W;sicaklik_C;kaynak;ekran\n")
        durum.update { it.copy(kayit = Oturum(id, ilkSeviye = it.son?.seviye ?: -1)) }
    }

    fun kayitBitir() {
        val k = durum.value.kayit ?: return
        durum.update { it.copy(kayit = null) }
        if (k.sureSn >= 5) { oturumYaz(k); durum.update { d -> d.copy(oturumlar = listOf(k) + d.oturumlar) } } else csv(k.id).delete()
    }

    fun oturumSil(id: Long) {
        csv(id).delete(); File(klasor, "$id.json").delete()
        durum.update { d -> d.copy(oturumlar = d.oturumlar.filter { it.id != id }) }
    }

    private fun kayitAdimi(once: Olcum?, o: Olcum) {
        val k = durum.value.kayit ?: return
        val y = hesap.ekle(k, once, o)
        durum.update { if (it.kayit?.id == k.id) it.copy(kayit = y) else it }
        if (o.sayac - sonYazma >= 5000) {
            sonYazma = o.sayac
            val t = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.ROOT).format(o.zaman)
            csv(k.id).appendText("$t;${o.seviye};${o.mA?.tr(0) ?: ""};${o.mV};${o.watt?.tr(2) ?: ""};${o.sicaklik.tr(1)};${o.kaynak};${if (o.ekranAcik) "açık" else "kapalı"}\n")
            if (y.sureSn >= 5) oturumYaz(y) // süreç öldürülürse kayıt kaybolmasın
        }
    }

    private fun oturumYaz(k: Oturum) = File(klasor, "${k.id}.json").writeText(JSONObject()
        .put("sure", k.sureSn).put("bos", k.bosSn).put("s0", k.ilkSeviye).put("s1", k.sonSeviye).put("mah", k.mAh).put("wh", k.wh)
        .put("maxw", k.enCokW).put("maxc", k.enCokC).put("as", k.acikSn).put("aw", k.acikWh).put("ks", k.kapaliSn).put("kw", k.kapaliWh)
        .put("kap", k.kapasite ?: 0.0).toString())

    private fun oturumlariOku() = klasor.listFiles { f -> f.extension == "json" }.orEmpty().mapNotNull { f ->
        runCatching {
            JSONObject(f.readText()).run {
                Oturum(f.nameWithoutExtension.toLong(), getLong("sure"), getLong("bos"), getInt("s0"), getInt("s1"), getDouble("mah"), getDouble("wh"),
                    getDouble("maxw"), getDouble("maxc"), getDouble("as"), getDouble("aw"), getDouble("ks"), getDouble("kw"), getDouble("kap").takeIf { it > 0 })
            }
        }.getOrNull()
    }.sortedByDescending { it.id }

    @SuppressLint("PrivateApi") private fun profilKapasitesi(): Int = runCatching {
        val s = Class.forName("com.android.internal.os.PowerProfile")
        (s.getMethod("getBatteryCapacity").invoke(s.getConstructor(Context::class.java).newInstance(c)) as Double).toInt()
    }.getOrDefault(0)
}
