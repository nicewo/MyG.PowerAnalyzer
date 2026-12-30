package com.myg.poweranalyzer

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs

private class Gecmis(val noktalar: List<GecmisNokta>, val bas: Long, val son: Long)

@Composable fun GecmisKarti() = Kart {
    val ayar = LocalContext.current.getSharedPreferences("ayar", Context.MODE_PRIVATE)
    var saat by remember { mutableIntStateOf(ayar.getInt("gecmisSaat", 5)) }
    val veri by produceState<Gecmis?>(null, saat) {
        val sure = saat * 3_600_000L
        while (true) {
            value = withContext(Dispatchers.IO) {
                val noktalar = GucGecmisi.oku(sure)
                val son = System.currentTimeMillis()
                Gecmis(noktalar, son - sure, son)
            }
            delay(60_000)
        }
    }
    Text("Güç geçmişi", color = Metin, fontWeight = FontWeight.SemiBold)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(5, 24).forEach { s ->
            FilterChip(saat == s, { saat = s; ayar.edit { putInt("gecmisSaat", s) } }, { Text("$s saat") })
        }
    }
    val g = veri ?: return@Kart
    if (g.noktalar.isEmpty()) Not("Geçmiş birikiyor") else GecmisGrafik(g)
}

@Composable private fun GecmisGrafik(g: Gecmis) {
    var secili by remember { mutableStateOf<Long?>(null) }
    val guc = remember(g) { seyrelt(gecmisSerisi(g.noktalar) { it.watt }) }
    val yuzde = remember(g) { seyrelt(gecmisSerisi(g.noktalar) { it.seviye.toDouble() }) }
    val bosluklar = remember(g) { gecmisBosluklari(g.noktalar, g.bas, g.son) }
    // Eksen simetrik: sıfır çizgisi hep ortada
    val ust = maxOf(1.0, (guc.maxOfOrNull { abs(it.deger) } ?: 0.0) * 1.1)
    val sure = (g.son - g.bas).toFloat()
    val saatBicimi = SimpleDateFormat("HH:mm", Locale.forLanguageTag("tr"))

    if (guc.isEmpty()) Not("Bu telefon akım değeri vermiyor, yalnız pil yüzdesi çiziliyor.", Turuncu)
    Row(Modifier.height(160.dp), Arrangement.spacedBy(6.dp)) {
        if (guc.isNotEmpty()) Eksen(listOf("${ust.tr(1)} W", "0 W", "-${ust.tr(1)} W"), Alignment.End, 52)
        // Dikey boşluk, ızgara çizgilerini eksen yazılarının ortasına getirir
        Canvas(Modifier.weight(1f).fillMaxHeight().padding(vertical = 7.dp).pointerInput(g) {
            detectTapGestures { secili = g.bas + (it.x / size.width * (g.son - g.bas)).toLong() }
        }) {
            fun x(t: Long) = size.width * ((t - g.bas) / sure)
            bosluklar.forEach { tara(x(it.first), x(it.last)) }
            listOf(0f, size.height / 2, size.height).forEach { drawLine(Kenar, Offset(0f, it), Offset(size.width, it), 1.dp.toPx()) }
            if (guc.isNotEmpty()) {
                drawLine(Soluk, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 1.dp.toPx())
                fun y(w: Double) = (size.height * (ust - w) / (2 * ust)).toFloat()
                clipRect(bottom = size.height / 2) { seri(guc, Yesil, 2.dp.toPx(), ::x, ::y) }
                clipRect(top = size.height / 2) { seri(guc, Turuncu, 2.dp.toPx(), ::x, ::y) }
            }
            seri(yuzde, Mavi, 1.dp.toPx(), ::x) { (size.height * (1 - it / 100)).toFloat() }
            secili?.takeIf { it in g.bas..g.son }?.let { drawLine(Metin, Offset(x(it), 0f), Offset(x(it), size.height), 1.dp.toPx()) }
        }
        Eksen(listOf("%100", "%50", "%0"), Alignment.Start, 34)
    }
    Row(Modifier.fillMaxWidth().padding(start = if (guc.isEmpty()) 0.dp else 58.dp, end = 40.dp), Arrangement.SpaceBetween) {
        listOf(g.bas, (g.bas + g.son) / 2, g.son).forEach { Text(saatBicimi.format(it), color = Soluk, fontSize = 11.sp) }
    }
    Text(
        (if (guc.isEmpty()) "" else "Yeşil: şarj · Turuncu: tüketim · ") + "Mavi: pil yüzdesi · Taralı: ölçüm yok",
        color = Soluk, fontSize = 11.sp,
    )
    val t = secili
    if (t == null) Not("Değerleri görmek için grafiğe dokunun")
    else {
        val p = gecmisNoktaBul(g.noktalar, t)
        Not(
            if (p == null) "${saatBicimi.format(t)} · ölçüm yok"
            else listOfNotNull(
                saatBicimi.format(p.zaman), p.watt?.let { "${it.tr(1)} W" }, "%${p.seviye}",
                "${(p.mV / 1000.0).tr(2)} V", "${p.sicaklik.tr(1)} °C",
            ).joinToString(" · "),
            Metin,
        )
    }
    if (guc.isNotEmpty()) {
        val o = remember(g) { gecmisOzeti(g.noktalar) }
        fun w(d: Double?) = d?.let { "${it.tr(1)} W" } ?: "–"
        Not("Giren ${o.girenWh.tr(1)} Wh · Çıkan ${o.cikanWh.tr(1)} Wh · Ort. şarj ${w(o.ortSarjW)} · Ort. tüketim ${w(o.ortTuketimW)}", Metin)
    }
}

@Composable private fun Eksen(yazilar: List<String>, hiza: Alignment.Horizontal, genislik: Int) =
    Column(Modifier.width(genislik.dp).fillMaxHeight(), Arrangement.SpaceBetween, hiza) {
        yazilar.forEach { Text(it, color = Soluk, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1) }
    }

private fun DrawScope.seri(n: List<Nokta>, renk: Color, kalinlik: Float, x: (Long) -> Float, y: (Double) -> Float) {
    val yol = Path()
    n.forEachIndexed { i, p ->
        val o = Offset(x(p.zaman), y(p.deger))
        if (i > 0 && n[i - 1].parca == p.parca) yol.lineTo(o.x, o.y)
        else {
            yol.moveTo(o.x, o.y)
            // Komşusuz nokta çizgi oluşturmaz
            if (n.getOrNull(i + 1)?.parca != p.parca) drawCircle(renk, kalinlik, o)
        }
    }
    drawPath(yol, renk, style = Stroke(kalinlik, join = StrokeJoin.Round))
}

/** Soluk eğik tarama: ölçüm yok. */
private fun DrawScope.tara(sol: Float, sag: Float) = clipRect(left = sol, right = sag) {
    var x = sol - size.height
    while (x < sag) {
        drawLine(Soluk.copy(alpha = 0.25f), Offset(x, size.height), Offset(x + size.height, 0f), 1.dp.toPx())
        x += 8.dp.toPx()
    }
}
