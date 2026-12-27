package com.myg.poweranalyzer

import android.app.Activity
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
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
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.*
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

/** Saydam saat + tarih + hava + güç. Saat ve tarihi TextClock kendisi yürütür. */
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

    /** Widget'a en son gönderilen içerik; düzen aynıysa yalnız güç yazısı gönderilir. */
    private data class Gonderilen(val boyutlar: List<Boyut>, val hava: HavaVerisi?, val yazi: MiniYazi)

    companion object {
        private val gonderilenler = HashMap<Int, Gonderilen>()
        private var oran: Pair<Locale, PanoOran>? = null

        private fun kimlikler(c: Context) = AppWidgetManager.getInstance(c).getAppWidgetIds(ComponentName(c, PanoWidget::class.java))

        fun varMi(c: Context) = kimlikler(c).isNotEmpty()

        @Synchronized fun guncelle(c: Context, yazi: MiniYazi? = null, zorla: Boolean = false) {
            val ids = kimlikler(c)
            gonderilenler.keys.retainAll(ids.toSet())
            if (ids.isEmpty()) return
            val y = yazi ?: MiniWidget.olc(c)
            val hava = Hava.son(c)
            val yonetici = AppWidgetManager.getInstance(c)
            for (id in ids) {
                val yeni = Gonderilen(boyutlar(yonetici.getAppWidgetOptions(id)), hava, y)
                val eski = gonderilenler[id]
                if (!zorla && yeni == eski) continue
                // Parça, ekrandaki düzenle aynı boyut listesini taşımalı; yoksa launcher boş düzen açar
                if (!zorla && eski != null && yeni.copy(yazi = eski.yazi) == eski)
                    yonetici.partiallyUpdateAppWidget(id, birlestir(yeni.boyutlar) { gucParcasi(c, it, y) })
                else yonetici.updateAppWidget(id, birlestir(yeni.boyutlar) { tamami(c, it, hava, y) })
                gonderilenler[id] = yeni
            }
        }

        private fun birlestir(boyutlar: List<Boyut>, kur: (Boyut) -> RemoteViews): RemoteViews =
            if (Build.VERSION.SDK_INT >= 31) RemoteViews(boyutlar.associate { SizeF(it.genislik, it.yukseklik) to kur(it) })
            else kur(boyutlar.first())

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
                .ifEmpty { listOf(Boyut(180f, 50f), Boyut(110f, 40f), Boyut(250f, 80f), Boyut(110f, 110f)) }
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

        private fun tamami(c: Context, b: Boyut, hava: HavaVerisi?, y: MiniYazi): RemoteViews {
            val p = panoPlan(b, oranlar(), hava != null)
            val v = gorunum(c, p.dikey)
            fun boy(id: Int, dp: Float) = v.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_DIP, dp)
            boy(R.id.pano_saat, p.saat)
            boy(R.id.pano_tarih, p.alt)
            v.setCharSequence(R.id.pano_tarih, "setFormat12Hour", p.tarih)
            v.setCharSequence(R.id.pano_tarih, "setFormat24Hour", p.tarih)
            boy(R.id.pano_watt, p.guc)
            if (!p.dikey) boy(R.id.pano_akim, p.alt)
            gucYaz(v, p.dikey, y)

            v.setViewVisibility(R.id.pano_hava, if (hava == null) View.GONE else View.VISIBLE)
            if (hava != null) {
                boy(R.id.pano_derece, p.alt)
                v.setTextViewText(R.id.pano_derece, dereceYaz(hava.derece))
                val simge = havaSimgesi(hava.kod, hava.gunduz)
                v.setViewVisibility(R.id.pano_simge, if (simge == null) View.GONE else View.VISIBLE)
                if (simge != null) {
                    // Android 12 öncesinde RemoteViews görünüm ölçüsünü değiştiremez; simge doğru boyda çizilip gönderilir
                    val olcu = c.resources.displayMetrics
                    val px = (p.alt * SIMGE_ORANI * olcu.density).roundToInt().coerceAtLeast(1)
                    c.getDrawable(simge.cizim)?.toBitmap(px, px)?.let { it.density = olcu.densityDpi; v.setImageViewBitmap(R.id.pano_simge, it) }
                    v.setContentDescription(R.id.pano_simge, simge.ad)
                }
            }

            fun ac(istek: Int, sinif: Class<*>) = PendingIntent.getActivity(c, istek, Intent(c, sinif), PendingIntent.FLAG_IMMUTABLE)
            val saatAc = ac(3, SaatAcici::class.java)
            v.setOnClickPendingIntent(R.id.pano_kok, ac(0, MainActivity::class.java))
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
                hava = SIMGE_ORANI + ince.en("-20°"),
                watt = kalin.en("-88,8 W"),
                akim = ince.en("-888 mA", "-8,88 A"),
                guc = kalin.en("-88,8 W · -888 mA", "-88,8 W · -8,88 A"),
                satir = maxOf(ince.satir(), kalin.satir()),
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
