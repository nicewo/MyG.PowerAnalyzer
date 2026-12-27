package com.myg.poweranalyzer

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.RemoteViews
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Arkaplansız 1x1 widget. Yazı gölgesi gerektiği için Glance yerine RemoteViews. */
class MiniWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val bekleyen = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            // Yeni eklenen widget boş kalmasın diye yazı aynı olsa da gönderilir
            try { runCatching { guncelle(context, zorla = true) } } finally { bekleyen.finish() }
        }
    }

    override fun onEnabled(context: Context) { CanliWidgetServisi.dene(context) }
    override fun onDisabled(context: Context) { CanliWidgetServisi.gereksizseDurdur(context) }

    companion object {
        private var sonYazi: MiniYazi? = null

        fun varMi(c: Context) = AppWidgetManager.getInstance(c).getAppWidgetIds(ComponentName(c, MiniWidget::class.java)).isNotEmpty()

        /** Canlı servis bir kez ölçüp sonucu iki widget'a da verir. */
        fun olc(c: Context): MiniYazi =
            miniYazi(miniOrnekler(Motor.durum.value.gecmis, SystemClock.elapsedRealtime()).ifEmpty { listOfNotNull(Motor.anlik(c)) })

        @Synchronized fun guncelle(c: Context, y: MiniYazi = olc(c), zorla: Boolean = false) {
            if (!zorla && y == sonYazi) return
            val ac = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            val v = RemoteViews(c.packageName, R.layout.mini_widget)
            v.setTextViewText(R.id.mini_watt, y.watt)
            v.setTextColor(R.id.mini_watt, y.renk)
            v.setTextViewText(R.id.mini_akim, y.akim)
            v.setTextColor(R.id.mini_akim, y.renk)
            // Kök bu kimlikle ve clipToOutline ile sistemin köşe yuvarlamasından çıkar; yoksa köşedeki yazılar kesiliyor
            v.setOnClickPendingIntent(android.R.id.background, ac)
            AppWidgetManager.getInstance(c).updateAppWidget(ComponentName(c, MiniWidget::class.java), v)
            sonYazi = y
        }
    }
}
