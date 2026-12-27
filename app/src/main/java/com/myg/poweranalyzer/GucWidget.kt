package com.myg.poweranalyzer

import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale

class GucWidget : GlanceAppWidget() {
    private data class Veri(val w: Double?, val seviye: Int, val sicaklik: Double, val zaman: Long)

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        yenile(context)
        provideContent {
            // Açık oturumda update() provideGlance'i yeniden çağırmaz; değer akıştan gelmeli
            val v by veri.collectAsState()
            Column(
                GlanceModifier.fillMaxSize().background(Color(0xFF15181C)).padding(10.dp)
                    .clickable(actionStartActivity<MainActivity>()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val beyaz = ColorProvider(Color.White)
                val gri = ColorProvider(Color(0xFF9AA4AE))
                Text(v?.w?.let { "${it.tr(1)} W" } ?: "— W", style = TextStyle(beyaz, 24.sp, FontWeight.Bold))
                Text(v?.let { "%${it.seviye} · ${it.sicaklik.tr(1)} °C" } ?: "Ölçüm yok", style = TextStyle(beyaz, 14.sp))
                v?.let { Text(SimpleDateFormat("dd.MM HH:mm:ss", Locale.ROOT).format(it.zaman), style = TextStyle(gri, 11.sp)) }
            }
        }
    }

    companion object {
        private val veri = MutableStateFlow<Veri?>(null)

        /** Motor çalışıyorsa son ölçümünü, çalışmıyorsa tek seferlik yeni ölçümü alır. */
        private suspend fun yenile(context: Context) = withContext(Dispatchers.Default) {
            val d = Motor.durum.value
            val taze = d.son?.takeIf { SystemClock.elapsedRealtime() - it.sayac < 5000 }
            val o = taze ?: runCatching { Motor.anlik(context) }.getOrNull() ?: return@withContext
            veri.value = Veri(if (taze != null) d.ortW else o.watt, o.seviye, o.sicaklik, o.zaman)
        }

        suspend fun guncelle(context: Context) {
            yenile(context)
            GucWidget().updateAll(context)
        }
    }
}

class GucWidgetAlicisi : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GucWidget()
}
