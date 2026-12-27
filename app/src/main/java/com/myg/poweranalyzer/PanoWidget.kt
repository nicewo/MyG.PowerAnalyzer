package com.myg.poweranalyzer

import android.app.Activity
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.provider.AlarmClock
import android.text.format.DateFormat
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import kotlinx.coroutines.*
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

/** Saydam saat + tarih, gök yayı ve güç.Saat ve tarihi TextClock kendisi yürütür. */
class PanoWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) = arkada {
        runCatching { guncelle(context, zorla = true) }
        // Yayın süresi dolmadan bırakılır; istek uzarsa kendi kapsamında sürer
        withTimeoutOrNull(8000) { Hava.gerekirseCek(context)?.join() }
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) =
        arkada { guncelle(context, zorla = true) }

    override fun onEnabled(context: Context) { CanliWidgetServisi.dene(context) }
    override fun onDisabled(context: Context) { CanliWidgetServisi.gereksizseDurdur(context) }

    private fun arkada(is_: suspend () -> Unit) {
        val bekleyen = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try { runCatching { is_() } } finally { bekleyen.finish() }
        }
    }

    /** Widget'a en son gönderilen içerik; düzen ve yay aynıysa yalnız güç yazısı gönderilir. */
    private data class Gonderilen(val boyutlar: List<Boyut>, val cizimler: List<GokCizim>, val yazi: MiniYazi)

    companion object {
        private val gonderilenler = HashMap<Int, Gonderilen>()
        /** Ekrandaki yaylar; ekran açılışı gibi nedenlerle tamamı yeniden gönderilince baştan çizilmez. */
        private val bitmapler = HashMap<GokCizim, Bitmap>()
        private var oran: Pair<Locale, PanoOran>? = null

        private fun kimlikler(c: Context) = AppWidgetManager.getInstance(c).getAppWidgetIds(ComponentName(c, PanoWidget::class.java))

        fun varMi(c: Context) = kimlikler(c).isNotEmpty()

        @Synchronized fun guncelle(c: Context, yazi: MiniYazi? = null, zorla: Boolean = false) {
            val ids = kimlikler(c)
            gonderilenler.keys.retainAll(ids.toSet())
            if (ids.isEmpty()) { bitmapler.clear(); return }
            val y = yazi ?: MiniWidget.olc(c)
            val hava = Hava.son(c)
            val gok = Hava.sehir.value?.let { gokDurumu(System.currentTimeMillis(), it.enlem, it.boylam) }
            val yonetici = AppWidgetManager.getInstance(c)
            for (id in ids) {
                val b = boyutlar(yonetici.getAppWidgetOptions(id))
                val yeni = Gonderilen(b, b.map { cizim(c, it, gok, hava) }, y)
                val eski = gonderilenler[id]
                if (!zorla && yeni == eski) continue
                // Parça, ekrandaki düzenle aynı boyut listesini taşımalı; yoksa launcher boş düzen açar
                if (!zorla && eski != null && yeni.copy(yazi = eski.yazi) == eski)
                    yonetici.partiallyUpdateAppWidget(id, birlestir(b) { gucParcasi(c, b[it], y) })
                else yonetici.updateAppWidget(id, birlestir(b) { tamami(c, yeni.cizimler[it], gok, y, b.size) })
                gonderilenler[id] = yeni
            }
            bitmapler.keys.retainAll(gonderilenler.values.flatMap { it.cizimler }.toSet())
        }

        /** O boyutta görünecek olan; gök cismi 1 px kımıldamadıkça aynı kalır. */
        private fun cizim(c: Context, b: Boyut, gok: GokDurumu?, hava: HavaVerisi?): GokCizim {
            val p = panoPlan(b, oranlar(), gok != null)
            val dp = c.resources.displayMetrics.density
            val birim = p.olcek * dp / 3
            if (gok == null || p.orta != Orta.YAY && p.orta != Orta.SIMGE) return GokCizim(p, dp, birim, null, null, null, null)
            val yay = p.orta == Orta.YAY
            val tur = hava?.let { havaSimgesi(it.kod, gok.gunduz) }
            // Açık havada güneş ya da ay zaten yayda
            val simge = tur?.takeUnless { yay && (it == HavaSimgesi.GUNES || it == HavaSimgesi.AY) }
            val derece = hava?.let { dereceYaz(it.derece) }
            return GokCizim(p, dp, birim, if (yay) yayKonum(gok, birim) else null, simge, derece,
                if (hava == null) "Hava verisi yok" else listOfNotNull(tur?.ad, derece).joinToString(", "))
        }

        /** [kur] boyutun listedeki sırasını alır. */
        private fun birlestir(boyutlar: List<Boyut>, kur: (Int) -> RemoteViews): RemoteViews =
            if (Build.VERSION.SDK_INT >= 31) RemoteViews(boyutlar.withIndex().associate { (n, b) -> SizeF(b.genislik, b.yukseklik) to kur(n) })
            else kur(0)

        /** İlk sıradaki dik ekran ölçüsüdür. */
        private fun boyutlar(o: Bundle): List<Boyut> {
            if (Build.VERSION.SDK_INT >= 31) {
                @Suppress("DEPRECATION") val s = o.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES)
                    ?.filter { it.width > 0 && it.height > 0 }?.map { Boyut(it.width, it.height) }?.distinct()?.take(16)
                if (!s.isNullOrEmpty()) return s
            }
            fun b(en: String, boy: String) = Boyut(o.getInt(en).toFloat(), o.getInt(boy).toFloat())
            return listOf(
                b(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT),
                b(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT),
            ).filter { it.genislik > 0 && it.yukseklik > 0 }.distinct()
                // Launcher ölçü bildirmediyse
                .ifEmpty { listOf(Boyut(250f, 50f), Boyut(110f, 40f), Boyut(340f, 80f), Boyut(110f, 110f)) }
        }

        private fun gorunum(c: Context, dikey: Boolean) = RemoteViews(c.packageName, if (dikey) R.layout.pano_widget_dikey else R.layout.pano_widget)

        private fun gucParcasi(c: Context, b: Boyut, y: MiniYazi) = gorunum(c, panoDikey(b)).also { gucYaz(it, panoDikey(b), y) }

        private fun gucYaz(v: RemoteViews, dikey: Boolean, y: MiniYazi) {
            v.setTextViewText(R.id.pano_watt, if (dikey) "${y.watt} · ${y.akim}" else y.watt)
            v.setTextColor(R.id.pano_watt, y.renk)
            if (dikey) return
            v.setTextViewText(R.id.pano_akim, y.akim)
            v.setTextColor(R.id.pano_akim, y.renk)
        }

        private fun tamami(c: Context, z: GokCizim, gok: GokDurumu?, y: MiniYazi, adet: Int): RemoteViews {
            val p = z.plan
            val v = gorunum(c, p.dikey)
            fun boy(id: Int, dp: Float) = v.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_DIP, dp)
            boy(R.id.pano_saat, p.saat)
            boy(R.id.pano_tarih, p.alt)
            v.setCharSequence(R.id.pano_tarih, "setFormat12Hour", p.tarih)
            v.setCharSequence(R.id.pano_tarih, "setFormat24Hour", p.tarih)
            boy(R.id.pano_watt, p.guc)
            if (!p.dikey) boy(R.id.pano_akim, p.alt)
            gucYaz(v, p.dikey, y)

            fun goster(id: Int, acik: Boolean) = v.setViewVisibility(id, if (acik) View.VISIBLE else View.GONE)
            goster(R.id.pano_sehir, p.orta == Orta.SEHIR)
            if (p.orta == Orta.SEHIR) boy(R.id.pano_sehir, p.alt)

            val cizilir = gok != null && (z.konum != null || !p.dikey && z.derece != null)
            // Yatayda boşken de yer tutar: sağ bloğu sağ kenara iter
            goster(R.id.pano_yay, cizilir || !p.dikey)
            if (gok != null && cizilir) {
                v.setImageViewBitmap(R.id.pano_yay, bitmapler.getOrPut(z) { gokCiz(c, z, gok, adet) })
            } else v.setImageViewResource(R.id.pano_yay, 0)
            v.setContentDescription(R.id.pano_yay, z.aciklama)

            if (p.dikey) {
                val satir = p.orta == Orta.SIMGE && z.derece != null
                goster(R.id.pano_hava, satir)
                goster(R.id.pano_simge, z.simge != null)
                if (satir) {
                    boy(R.id.pano_derece, p.alt)
                    v.setTextViewText(R.id.pano_derece, z.derece)
                    if (z.simge != null) {
                        // Android 12 öncesinde RemoteViews görünüm ölçüsünü değiştiremez; simge doğru boyda çizilip gönderilir
                        val px = (p.alt * SIMGE_ORANI * z.dp).roundToInt().coerceAtLeast(4)
                        v.setImageViewBitmap(R.id.pano_simge, kucukSimge(c, z.simge, px))
                        v.setContentDescription(R.id.pano_simge, z.simge.ad)
                    }
                }
            }

            fun ac(istek: Int, sinif: Class<*>) = PendingIntent.getActivity(c, istek, Intent(c, sinif), PendingIntent.FLAG_IMMUTABLE)
            val saatAc = ac(3, SaatAcici::class.java)
            val uygulama = ac(0, MainActivity::class.java)
            val havaAc = PendingIntent.getActivity(c, 4, Intent(c, MainActivity::class.java).putExtra(MainActivity.HAVA_AC, true), PendingIntent.FLAG_IMMUTABLE)
            v.setOnClickPendingIntent(R.id.pano_kok, uygulama)
            v.setOnClickPendingIntent(R.id.pano_sehir, havaAc)
            // Küçük yazıyı tutturmak gerekmesin: şehir yokken bütün orta bölüm karta gider
            v.setOnClickPendingIntent(R.id.pano_yay, if (gok == null) havaAc else uygulama)
            v.setOnClickPendingIntent(R.id.pano_saat, saatAc)
            v.setOnClickPendingIntent(R.id.pano_tarih, saatAc)
            return v
        }

        /** Telefonun kendi yazı tipi ve diliyle ölçer; bir yılın en uzun tarihi hesaba katılır. */
        private fun oranlar(): PanoOran {
            val dil = Locale.getDefault()
            oran?.takeIf { it.first == dil }?.let { return it.second }
            fun kalem(stil: Int) = Paint().apply { textSize = 100f; typeface = Typeface.create("sans-serif-condensed", stil) }
            val ince = kalem(Typeface.NORMAL)
            val kalin = kalem(Typeface.BOLD)
            fun Paint.en(vararg s: String) = s.maxOf { measureText(it) } / 100
            fun Paint.satir() = fontMetrics.let { it.descent - it.ascent } / 100
            val gunler = (0..11).flatMap { ay -> (22..28).map { gun -> Calendar.getInstance().apply { clear(); set(2026, ay, gun) } } }
            val o = PanoOran(
                saat = kalin.en("00:00"),
                tarih = TARIH_BICIMLERI.map { b -> gunler.maxOf { ince.en(DateFormat.format(b, it).toString()) } },
                derece = kalin.en("-20°"),
                sehir = ince.en("Şehir seç"),
                watt = kalin.en("-88,8 W"),
                akim = ince.en("-888 mA", "-8,88 A"),
                guc = kalin.en("-88,8 W · -888 mA", "-88,8 W · -8,88 A"),
                satir = maxOf(ince.satir(), kalin.satir()),
                ust = -kalin.fontMetrics.ascent / 100,
            )
            oran = dil to o
            return o
        }
    }
}

/** Görünmez geçiş ekranı: saat uygulaması açılamıyorsa bu uygulamayı açar. */
class SaatAcici : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        runCatching { startActivity(Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        finish()
    }
}
