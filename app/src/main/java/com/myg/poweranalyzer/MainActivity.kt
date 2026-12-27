package com.myg.poweranalyzer

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs

private val Zemin = Color(0xFF15181C)
private val Yuzey = Color(0xFF1F242B)
private val Yuzey2 = Color(0xFF252C35)
private val Kenar = Color(0xFF2C333C)
private val Metin = Color(0xFFE8ECF1)
private val Soluk = Color(0xFF8B96A3)
private val Mavi = Color(0xFF2E9BFF)
private val Yesil = Color(0xFF22C55E)
private val Turuncu = Color(0xFFFF8A1F)
private val Kirmizi = Color(0xFFE5484D)

class MainActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val koyu = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(koyu, koyu)
        Motor.hazirla(this)
        Hava.hazirla(this)
        // Ekran dönünce ya da son uygulamalardan açılınca eski istek yinelenmez
        if (b == null && (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) == 0) havaIstegi(intent)
        setContent {
            MaterialTheme(darkColorScheme(primary = Mavi, onPrimary = Color.White, background = Zemin, surface = Yuzey,
                surfaceContainer = Yuzey, surfaceContainerHigh = Yuzey2, secondaryContainer = Yuzey2, onSecondaryContainer = Mavi,
                onBackground = Metin, onSurface = Metin, onSurfaceVariant = Soluk, outline = Kenar, error = Kirmizi)) { Ana() }
        }
    }
    override fun onStart() { super.onStart(); Motor.basla(this); CanliWidgetServisi.onPlanaGecti(this); Guncelleyici.denetle(this) }
    override fun onStop() { CanliWidgetServisi.arkaPlanaGecti(this); Motor.birak(); super.onStop() }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); havaIstegi(intent) }

    private fun havaIstegi(i: Intent) { if (i.getBooleanExtra(HAVA_AC, false)) havaAc.value = true }

    companion object {
        /** Intent eki: Batarya sekmesindeki "Hava durumu" kartını aç. */
        const val HAVA_AC = "hava_ac"
        /** Kart ekrana gelince false olur. */
        val havaAc = MutableStateFlow(false)
    }
}

@Composable private fun Ana() {
    val d by Motor.durum.collectAsStateWithLifecycle()
    var sekme by rememberSaveable { mutableIntStateOf(0) }
    var ayrinti by rememberSaveable { mutableStateOf<Long?>(null) }
    val g by Guncelleyici.durum.collectAsStateWithLifecycle()
    val c = LocalContext.current
    LaunchedEffect(g.onay) { g.onay?.let { Guncelleyici.onayla(c, it) } }
    val havaAc by MainActivity.havaAc.collectAsStateWithLifecycle()
    LaunchedEffect(havaAc) { if (havaAc) { sekme = 3; ayrinti = null } }
    val sekmeler = listOf("Canlı" to R.drawable.ic_canli, "Test" to R.drawable.ic_test, "Kayıt" to R.drawable.ic_kayit, "Batarya" to R.drawable.ic_batarya)
    Scaffold(containerColor = Zemin, bottomBar = {
        NavigationBar(containerColor = Yuzey) {
            sekmeler.forEachIndexed { n, (ad, ikon) ->
                NavigationBarItem(sekme == n, { sekme = n; ayrinti = null }, { Icon(painterResource(ikon), null, Modifier.size(22.dp)) }, label = { Text(ad) })
            }
        }
    }) { p ->
        key(sekme, ayrinti) {
            Column(Modifier.padding(p).fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp), Arrangement.spacedBy(12.dp)) {
                when (sekme) {
                    0 -> { GuncellemeKarti(g, d.kayit != null); Canli(d) }
                    1 -> TestEkrani(d)
                    2 -> d.oturumlar.firstOrNull { it.id == ayrinti }?.let { KayitAyrinti(it) { ayrinti = null } }
                        ?: KayitEkrani(d) { ayrinti = it }
                    else -> { BataryaEkrani(d); SurumBolumu(g) }
                }
            }
        }
    }
}

@Composable private fun Kart(m: Modifier = Modifier, ic: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).then(m).background(Yuzey).border(1.dp, Kenar, RoundedCornerShape(12.dp)).padding(16.dp),
        Arrangement.spacedBy(8.dp), content = ic)

@Composable private fun Baslik(t: String) = Text(t, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = Metin)
@Composable private fun Not(t: String, renk: Color = Soluk) = Text(t, fontSize = 14.sp, color = renk, lineHeight = 20.sp)

@Composable private fun Satir(ad: String, deger: String) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
    Text(ad, Modifier.weight(1f), color = Soluk, fontSize = 14.sp)
    Text(deger, Modifier.weight(1.1f), color = Metin, fontSize = 14.sp, fontWeight = FontWeight.Medium, textAlign = androidx.compose.ui.text.style.TextAlign.End)
}

@Composable private fun GuncellemeKarti(g: GuncelDurum, kayitta: Boolean) {
    val s = g.yeni ?: return
    val c = LocalContext.current
    Kart {
        Text("Yeni sürüm 1.0.${s.no}", color = Metin, fontWeight = FontWeight.SemiBold)
        val yuzde = g.yuzde
        if (yuzde == null) Button({ Guncelleyici.guncelle(c) }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Güncelle") }
        else {
            LinearProgressIndicator({ yuzde / 100f }, Modifier.fillMaxWidth(), color = Mavi, trackColor = Yuzey2)
            Not("İndiriliyor %$yuzde")
        }
        // Kayıt bittiyse eski "Önce kaydı bitir" uyarısı kalmasın
        g.hata?.takeIf { kayitta || it != "Önce kaydı bitir" }?.let { Not(it, Turuncu) }
    }
}

@Composable private fun SurumBolumu(g: GuncelDurum) {
    val c = LocalContext.current
    Kart {
        Satir("Kurulu sürüm", "1.0.${remember { Guncelleyici.kuruluSurum(c) }}")
        OutlinedButton({ Guncelleyici.denetle(c, elle = true) }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Güncellemeyi denetle") }
        g.denetim?.let { Not(it) }
    }
}

@Composable private fun Canli(d: Durum) {
    val o = d.son ?: return Not("Ölçüm bekleniyor")
    val w = d.ortW
    val renk = when { w == null -> Soluk; w < 0 -> Turuncu; else -> Yesil }
    Baslik("MyG Güç Analizi")
    Kart {
        Text(if (o.takili) "Bataryaya giren güç" else "Telefonun tükettiği güç", color = Soluk, fontSize = 14.sp)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(w?.let { (if (o.takili) it else abs(it)).tr(1) } ?: "–", fontSize = 64.sp, lineHeight = 68.sp, fontWeight = FontWeight.Bold, color = renk)
            Text(" W", fontSize = 26.sp, color = renk, modifier = Modifier.padding(bottom = 10.dp))
        }
        Text(listOfNotNull(o.durum, o.kaynak.takeIf { o.takili }, w?.takeIf { o.takili }?.let(Analiz::hizAdi)).joinToString(" · "), color = Metin, fontSize = 15.sp)
        if (o.takili && w != null && d.enCokW > 0) {
            val oran = (w / d.enCokW).toFloat().coerceIn(0f, 1f)
            LinearProgressIndicator({ oran }, Modifier.fillMaxWidth().height(8.dp), color = Mavi, trackColor = Yuzey2)
            Not("Telefonun ${d.enCokW} W sınırının %${(oran * 100).toInt()} kadarı")
        }
        if (w == null) Not("Bu telefon uygulamalara akım değeri vermiyor.", Turuncu)
    }
    if (w != null) Analiz.teshis(o, w, d.enCokW, d.isi).forEach { Kart { Not(it, Metin) } }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Kutu("Akım", d.ortMa?.let { "${(it / 1000).tr(2)} A" } ?: "–", Modifier.weight(1f)); Kutu("Voltaj", "${(o.mV / 1000.0).tr(2)} V", Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Kutu("Seviye", "%${o.seviye}", Modifier.weight(1f)); Kutu("Sıcaklık", "${o.sicaklik.tr(1)} °C", Modifier.weight(1f))
    }
    Uevent.ozet(d.gecmis)?.let { g ->
        Kart {
            Text("Adaptör girişi", color = Metin, fontWeight = FontWeight.SemiBold)
            Satir("Voltaj", "${g.volt.tr(2)} V")
            Satir("Akım", "${g.amper.tr(2)} A")
            Satir("Güç", "${g.watt.tr(1)} W")
            Satir("Verim", g.verim?.let { "%${(it * 100).tr(0)}" } ?: "–")
            Not("Verim: bataryaya giren / adaptörden çekilen. Kalanı telefonun kendi tüketimi ve ısıdır.")
        }
    }
    Kart {
        Text("Güç, son 5 dakika", color = Metin, fontWeight = FontWeight.SemiBold)
        Grafik(d.gecmis)
    }
    val mA = d.ortMa
    if (mA != null && d.kapasiteMah > 0) Kart {
        if (o.takili) {
            Analiz.dolumDk(o.seviye, 80, mA, d.kapasiteMah)?.let { Satir("%80'e kalan", "yaklaşık ${sureYaz(it)}") }
            Satir("%100'e kalan", Analiz.dolumDk(o.seviye, 100, mA, d.kapasiteMah)?.let { "yaklaşık ${sureYaz(it)}" } ?: "–")
        } else Satir("Bu tüketimle biter", Analiz.bitisDk(o.seviye, mA, d.kapasiteMah)?.let { "yaklaşık ${sureYaz(it)}" } ?: "–")
    }
}

@Composable private fun Kutu(ad: String, deger: String, m: Modifier) =
    Column(m.clip(RoundedCornerShape(12.dp)).background(Yuzey).border(1.dp, Kenar, RoundedCornerShape(12.dp)).padding(14.dp)) {
        Text(ad, color = Soluk, fontSize = 13.sp); Text(deger, color = Metin, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
    }

@Composable private fun Grafik(g: List<Olcum>) {
    val n = g.filter { it.watt != null }
    if (n.size < 2) return Not("Veri toplanıyor")
    val ust = maxOf(1.0, n.maxOf { it.watt!! } * 1.1); val alt = minOf(0.0, n.minOf { it.watt!! } * 1.1)
    Canvas(Modifier.fillMaxWidth().height(140.dp)) {
        fun y(w: Double) = (size.height * (ust - w) / (ust - alt)).toFloat()
        val son = n.last().sayac
        fun x(t: Long) = size.width * (1 - (son - t) / 300_000f)
        listOf(ust, (ust + alt) / 2, alt, 0.0).forEach { drawLine(Kenar, Offset(0f, y(it)), Offset(size.width, y(it)), 1.dp.toPx()) }
        val yol = Path()
        n.forEachIndexed { k, o ->
            if (k == 0 || o.sayac - n[k - 1].sayac > 5000) yol.moveTo(x(o.sayac), y(o.watt!!)) else yol.lineTo(x(o.sayac), y(o.watt!!))
        }
        clipRect { drawPath(yol, Mavi, style = Stroke(2.dp.toPx(), join = StrokeJoin.Round)) }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
        Not("En az ${n.minOf { it.watt!! }.tr(1)} W"); Not("Ort. ${n.map { it.watt!! }.average().tr(1)} W"); Not("En çok ${n.maxOf { it.watt!! }.tr(1)} W")
    }
}

@Composable private fun TestEkrani(d: Durum) {
    var ad by rememberSaveable { mutableStateOf("") }
    Baslik("Adaptör ve kablo testi")
    Kart {
        Not("Şarj aletini tak, adını yaz ve başlat. 30 saniye ölçer. Karşılaştırma için testleri yakın şarj seviyelerinde, %60'ın altında yap.")
        OutlinedTextField(ad, { ad = it }, Modifier.fillMaxWidth(), label = { Text("Adaptör + kablo adı") }, singleLine = true, enabled = d.testKalan == null)
        if (d.testKalan == null) Button({ Motor.testBaslat(ad.trim()) }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Testi başlat") }
        else {
            LinearProgressIndicator({ (30 - d.testKalan) / 30f }, Modifier.fillMaxWidth(), color = Mavi, trackColor = Yuzey2)
            Text("${d.ortW?.tr(1) ?: "–"} W · ${d.testKalan} sn kaldı", color = Metin)
            OutlinedButton({ Motor.testIptal() }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("İptal") }
        }
        d.testHata?.let { Not(it, Turuncu) }
    }
    val enIyi = d.testler.maxOfOrNull { it.watt } ?: return Not("Henüz test yok.")
    d.testler.sortedByDescending { it.watt }.forEach { t ->
        Kart {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t.ad, Modifier.weight(1f), color = Metin, fontWeight = FontWeight.SemiBold)
                Text("${t.watt.tr(1)} W", color = if (t.watt == enIyi) Yesil else Metin, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            LinearProgressIndicator({ if (enIyi > 0) (t.watt / enIyi).toFloat().coerceIn(0f, 1f) else 0f }, Modifier.fillMaxWidth(), color = if (t.watt == enIyi) Yesil else Mavi, trackColor = Yuzey2)
            Not("${(t.mA / 1000).tr(2)} A · ${(t.mV / 1000.0).tr(2)} V · en çok ${t.enCok.tr(1)} W")
            Not("%${t.seviye} seviyede, ${t.sicaklik.tr(1)} °C · ${tarih(t.id)}")
            if (t.seviye > 60) Not("%60 üstünde ölçüldü, gerçek hızından düşük çıkmış olabilir.", Turuncu)
            TextButton({ Motor.testSil(t.id) }) { Text("Sil", color = Kirmizi) }
        }
    }
}

@Composable private fun KayitEkrani(d: Durum, ac: (Long) -> Unit) {
    val c = LocalContext.current
    fun baslat() = ContextCompat.startForegroundService(c, Intent(c, KayitServisi::class.java))
    val izin = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { baslat() }
    Baslik("Uzun kayıt")
    Kart {
        Not("Ekran kapalıyken de ölçer. Fişte: enerji, süre ve gerçek kapasite. Bataryada: ekran açık ve kapalı tüketim.")
        if (d.kayit == null) Button({ if (Build.VERSION.SDK_INT >= 33) izin.launch(Manifest.permission.POST_NOTIFICATIONS) else baslat() }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Kaydı başlat") }
        else {
            OturumBilgi(d.kayit)
            Button({ c.stopService(Intent(c, KayitServisi::class.java)) }, Modifier.fillMaxWidth().heightIn(min = 48.dp), colors = ButtonDefaults.buttonColors(Kirmizi, Color.White)) { Text("Kaydı bitir") }
        }
    }
    if (d.oturumlar.isEmpty()) Not("Henüz kayıt yok.")
    d.oturumlar.forEach { k ->
        Kart(Modifier.clickable { ac(k.id) }) {
            Text(tarih(k.id), color = Metin, fontWeight = FontWeight.SemiBold)
            OturumBilgi(k)
            Not("Grafikler için dokun", Mavi)
            Row {
                TextButton({ paylas(c, k.id) }) { Text("CSV paylaş") }
                TextButton({ Motor.oturumSil(k.id) }) { Text("Sil", color = Kirmizi) }
            }
        }
    }
}

@Composable private fun KayitAyrinti(k: Oturum, geri: () -> Unit) {
    BackHandler(onBack = geri)
    val veri by produceState<KayitVerisi?>(null, k.id) {
        value = withContext(Dispatchers.IO) { csvOku(runCatching { Motor.csv(k.id).readLines() }.getOrDefault(emptyList())) }
    }
    TextButton(geri) { Text("‹ Kayıtlar") }
    Baslik(tarih(k.id))
    val v = veri ?: return Not("Kayıt okunuyor")
    CizgiGrafik("Güç", "W", v.guc, Mavi) { enAz, enCok -> minOf(0.0, enAz * 1.1) to maxOf(1.0, enCok * 1.1) }
    CizgiGrafik("Sıcaklık", "°C", v.sicaklik, Turuncu) { enAz, enCok -> enAz - 1 to enCok + 1 }
    CizgiGrafik("Seviye", "%", v.seviye, Yesil) { _, _ -> 0.0 to 100.0 }
    Kart { OturumBilgi(k) }
}

/** Tek serili, tek y eksenli zaman grafiği. [sinir] verinin en küçüğü ve en büyüğünden eksen sınırlarını verir. */
@Composable private fun CizgiGrafik(ad: String, birim: String, veri: List<Nokta>, renk: Color, sinir: (Double, Double) -> Pair<Double, Double>) = Kart {
    Text("$ad ($birim)", color = Metin, fontWeight = FontWeight.SemiBold)
    if (veri.isEmpty()) Not("Veri yok") else {
        val n = remember(veri) { seyrelt(veri) }
        val (alt, ust) = sinir(n.minOf { it.deger }, n.maxOf { it.deger })
        val ilk = veri.first().zaman
        val son = veri.last().zaman
        Row(Modifier.height(140.dp), Arrangement.spacedBy(8.dp)) {
            Column(Modifier.width(56.dp).fillMaxHeight(), Arrangement.SpaceBetween, Alignment.End) {
                listOf(ust, (ust + alt) / 2, alt).forEach { Text("${it.tr(if (birim == "%") 0 else 1)} $birim", color = Soluk, fontSize = 11.sp, lineHeight = 14.sp) }
            }
            // Dikey boşluk, ızgara çizgilerini eksen yazılarının ortasına getirir
            Canvas(Modifier.weight(1f).fillMaxHeight().padding(vertical = 7.dp)) {
                fun yer(p: Nokta) = Offset(
                    size.width * ((p.zaman - ilk).toFloat() / maxOf(1L, son - ilk)),
                    (size.height * (ust - p.deger) / (ust - alt)).toFloat(),
                )
                listOf(0f, size.height / 2, size.height).forEach { drawLine(Kenar, Offset(0f, it), Offset(size.width, it), 1.dp.toPx()) }
                val yol = Path()
                n.forEachIndexed { i, p ->
                    val o = yer(p)
                    if (i > 0 && n[i - 1].parca == p.parca) yol.lineTo(o.x, o.y)
                    else {
                        yol.moveTo(o.x, o.y)
                        // Komşusuz nokta çizgi oluşturmaz, görünsün diye işaretlenir
                        if (n.getOrNull(i + 1)?.parca != p.parca) drawCircle(renk, 2.dp.toPx(), o)
                    }
                }
                drawPath(yol, renk, style = Stroke(2.dp.toPx(), join = StrokeJoin.Round))
            }
        }
        val saat = SimpleDateFormat(if (son - ilk < 86_400_000L) "HH:mm" else "d MMM HH:mm", Locale.forLanguageTag("tr"))
        Row(Modifier.fillMaxWidth().padding(start = 64.dp), Arrangement.SpaceBetween) {
            listOf(ilk, (ilk + son) / 2, son).forEach { Text(saat.format(it), color = Soluk, fontSize = 11.sp) }
        }
        Text("Zaman (saat)", Modifier.fillMaxWidth().padding(start = 64.dp), color = Soluk, fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable private fun OturumBilgi(k: Oturum) {
    Satir("Süre", if (k.sureSn < 60) "${k.sureSn} sn" else sureYaz((k.sureSn / 60).toInt()))
    Satir("Seviye", "%${k.ilkSeviye} → %${k.sonSeviye}")
    Satir("Ortalama güç", "${k.ortW.tr(1)} W")
    Satir("En yüksek güç", "${k.enCokW.tr(1)} W")
    Satir("Aktarılan", "${k.mAh.tr(0)} mAh · ${k.wh.tr(2)} Wh")
    Satir("En yüksek sıcaklık", "${k.enCokC.tr(1)} °C")
    if (k.acikSn > 30) Satir("Ekran açık ort.", "${(k.acikWh * 3600 / k.acikSn).tr(2)} W")
    if (k.kapaliSn > 30) Satir("Ekran kapalı ort.", "${(k.kapaliWh * 3600 / k.kapaliSn).tr(2)} W")
    if (k.bosSn > 0) Satir("Uykuda, ölçülmedi", sureYaz((k.bosSn / 60).toInt()))
    k.kapasite?.let { Satir("Ölçülen kapasite", "yaklaşık ${it.tr(0)} mAh") }
}

@Composable private fun BataryaEkrani(d: Durum) {
    Baslik("Batarya")
    val olcum = d.oturumlar.firstOrNull { it.kapasite != null }?.kapasite
    Kart {
        if (olcum != null && d.kapasiteMah > 0) {
            Text("Sağlık: yaklaşık %${(olcum / d.kapasiteMah * 100).toInt()}", color = Metin, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Not("Ölçülen ${olcum.tr(0)} mAh, fabrika ${d.kapasiteMah} mAh. Şarj aralığı ne kadar genişse o kadar doğru.")
        } else Not("Gerçek kapasite için Kayıt sekmesinden başlatıp en az %10, tercihen %50 ve üstü şarj et.")
    }
    Kart { d.ozellikler.forEach { Satir(it.ad, it.deger) } }
    var kap by rememberSaveable { mutableStateOf(d.kapasiteMah.toString()) }
    var w by rememberSaveable { mutableStateOf(d.enCokW.toString()) }
    Kart {
        Text("Telefonun değerleri", color = Metin, fontWeight = FontWeight.SemiBold)
        val sayi = KeyboardOptions(keyboardType = KeyboardType.Number)
        OutlinedTextField(kap, { v -> kap = v.filter(Char::isDigit).take(5) }, Modifier.fillMaxWidth(), label = { Text("Kapasite (mAh)") }, singleLine = true, keyboardOptions = sayi)
        OutlinedTextField(w, { v -> w = v.filter(Char::isDigit).take(3) }, Modifier.fillMaxWidth(), label = { Text("En yüksek şarj gücü (W)") }, singleLine = true, keyboardOptions = sayi)
        Button({ Motor.ayarla(kap.toIntOrNull() ?: 0, w.toIntOrNull() ?: 0) }, Modifier.fillMaxWidth().heightIn(min = 48.dp),
            enabled = kap != "${d.kapasiteMah}" || w != "${d.enCokW}") { Text("Kaydet") }
    }
    CanliWidgetKarti(d.canliWidget)
    HavaKarti()
    UyariKarti(d.uyari)
    AyrintiliModKarti()
    Not("Güç, bataryaya giren veya çıkan güçtür. Adaptörün verdiği voltaj ve akımı Android normal uygulamalara göstermez.")
}

@Composable private fun AyrintiliModKarti() = Kart {
    val s by AdaptorOkuyucu.durum.collectAsStateWithLifecycle()
    Text("Ayrıntılı mod (isteğe bağlı)", color = Metin, fontWeight = FontWeight.SemiBold)
    when (s) {
        ShizukuDurumu.YOK -> Not("Adaptörün voltajını ve akımını görmek için Shizuku uygulamasını kurup başlat. Root gerekmez.")
        ShizukuDurumu.IZIN_YOK -> {
            Not("Shizuku çalışıyor. Adaptör girişini okumak için izin gerekiyor. İzin penceresi açılmazsa izni Shizuku uygulamasından ver.")
            Button({ AdaptorOkuyucu.izinIste() }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("İzin ver") }
        }
        ShizukuDurumu.BAGLANIYOR -> Not("Shizuku servisine bağlanılıyor")
        ShizukuDurumu.BAGLI -> Not("Açık. Şarj olurken değerler Canlı sekmesinde görünür. Görünmüyorsa telefon bu değeri vermiyordur.")
    }
}

@Composable private fun CanliWidgetKarti(acik: Boolean) = Kart {
    val c = LocalContext.current
    val izin = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { CanliWidgetServisi.dene(c) }
    val baslamadi by CanliWidgetServisi.baslamadi.collectAsStateWithLifecycle()
    UyariSatiri("Canlı widget", acik) {
        Motor.canliWidgetAyarla(it)
        if (!it) CanliWidgetServisi.durdur(c)
        else if (Build.VERSION.SDK_INT >= 33) izin.launch(Manifest.permission.POST_NOTIFICATIONS)
        else CanliWidgetServisi.dene(c)
    }
    if (acik && baslamadi) Not("Canlı yenileme başlamadı. Uygulamayı bir kez aç.", Turuncu)
    Not("Ana ekrandaki \"Mini güç\" ve \"Saat ve güç\" widget'ları için. Açıkken: güç ve akım, ekran açık olduğu sürece 3 saniyede bir yenilenir, bildirim görünür. Kapalıyken: 30 dakikada bir yenilenir. Saat her durumda doğru yürür.")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable private fun HavaKarti() {
    val yer = remember { BringIntoViewRequester() }
    val ac by MainActivity.havaAc.collectAsStateWithLifecycle()
    LaunchedEffect(ac) {
        if (!ac) return@LaunchedEffect
        repeat(2) { withFrameNanos { } } // sekme yeni açıldıysa yerleşmesi beklenir
        yer.bringIntoView()
        MainActivity.havaAc.value = false
    }
    HavaKartiIci(Modifier.bringIntoViewRequester(yer))
}

@Composable private fun HavaKartiIci(m: Modifier) = Kart(m) {
    val c = LocalContext.current
    val kapsam = rememberCoroutineScope()
    val secili by Hava.sehir.collectAsStateWithLifecycle()
    var ad by rememberSaveable { mutableStateOf("") }
    var sonuclar by remember { mutableStateOf(emptyList<Sehir>()) }
    var mesaj by remember { mutableStateOf<String?>(null) }
    var araniyor by remember { mutableStateOf(false) }
    Text("Hava durumu", color = Metin, fontWeight = FontWeight.SemiBold)
    Not(secili?.let { "Seçili şehir: ${it.tamAd}" } ?: "\"Saat ve güç\" widget'ında hava durumunu görmek için şehir seç. Konum izni istenmez.")
    OutlinedTextField(ad, { ad = it }, Modifier.fillMaxWidth(), label = { Text("Şehir") }, singleLine = true)
    Button({
        araniyor = true; mesaj = null; sonuclar = emptyList()
        kapsam.launch {
            try {
                sonuclar = Hava.ara(ad.trim())
                if (sonuclar.isEmpty()) mesaj = "Şehir bulunamadı."
            } catch (e: IOException) {
                mesaj = "Aranamadı. İnternet bağlantısını kontrol edip yeniden dene."
            } finally {
                araniyor = false
            }
        }
    }, Modifier.fillMaxWidth().heightIn(min = 48.dp), enabled = !araniyor && ad.trim().length >= 2) { Text(if (araniyor) "Aranıyor…" else "Ara") }
    mesaj?.let { Not(it, Turuncu) }
    sonuclar.forEach { s ->
        TextButton({ Hava.sec(c, s); sonuclar = emptyList(); ad = "" }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(s.tamAd, Modifier.fillMaxWidth())
        }
    }
    Text("Hava verisi: Open-Meteo.com", color = Soluk, fontSize = 12.sp)
}

@Composable private fun UyariKarti(a: UyariAyar) = Kart {
    Text("Uyarılar", color = Metin, fontWeight = FontWeight.SemiBold)
    Not("Yalnız kayıt sürerken bildirilir.")
    UyariSatiri("Hedef seviye", a.hedefAcik) { Motor.uyariAyarla(a.copy(hedefAcik = it)) }
    if (a.hedefAcik) Ayarlayici("%${a.hedef}", a.hedef, 50..100, 5) { Motor.uyariAyarla(a.copy(hedef = it)) }
    UyariSatiri("Batarya sıcaklığı", a.sicaklikAcik) { Motor.uyariAyarla(a.copy(sicaklikAcik = it)) }
    if (a.sicaklikAcik) Ayarlayici("${a.sicaklik} °C", a.sicaklik, 35..55, 1) { Motor.uyariAyarla(a.copy(sicaklik = it)) }
    UyariSatiri("Fiş takılıyken boşalma", a.bosalmaAcik) { Motor.uyariAyarla(a.copy(bosalmaAcik = it)) }
}

@Composable private fun UyariSatiri(ad: String, acik: Boolean, degis: (Boolean) -> Unit) =
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(ad, Modifier.weight(1f), color = Metin, fontSize = 14.sp)
        Switch(acik, degis)
    }

@Composable private fun Ayarlayici(yazi: String, deger: Int, aralik: IntRange, adim: Int, degis: (Int) -> Unit) =
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        OutlinedButton({ degis((deger - adim).coerceIn(aralik)) }, enabled = deger > aralik.first) { Text("−") }
        Text(yazi, Modifier.weight(1f), color = Metin, fontSize = 20.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        OutlinedButton({ degis((deger + adim).coerceIn(aralik)) }, enabled = deger < aralik.last) { Text("+") }
    }

private fun tarih(t: Long) = SimpleDateFormat("d MMM HH:mm", Locale.forLanguageTag("tr")).format(t)

private fun paylas(c: Context, id: Long) {
    val u = FileProvider.getUriForFile(c, "com.myg.poweranalyzer.dosya", Motor.csv(id))
    c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/csv").putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "CSV paylaş"))
}
