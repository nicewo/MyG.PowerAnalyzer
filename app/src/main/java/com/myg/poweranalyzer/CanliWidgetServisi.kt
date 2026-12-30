package com.myg.poweranalyzer

import android.app.*
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow

const val CANLI_BEKLEME_MS = 120_000L

/**
 * Servis başlamalı ya da sürmeli mi. [arkaPlandaMs] uygulama ön plandayken null.
 * Widget yokken de uygulama açıkken ve arka plana geçtikten sonraki 2 dakikada çalışır; widget eklenince hazır olsun.
 */
fun canliGerekli(anahtar: Boolean, mini: Boolean, pano: Boolean, arkaPlandaMs: Long? = CANLI_BEKLEME_MS) =
    anahtar && (mini || pano || arkaPlandaMs == null || arkaPlandaMs < CANLI_BEKLEME_MS)

/** Mini ve birleşik widget'ı yalnız ekran açıkken yeniler. Wake lock almaz; ekran kapalıyken hiç ölçmez. */
class CanliWidgetServisi : Service() {
    private val kapsam = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var dongu: Job? = null
    private var acik = false

    private val ekran = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            when (i.action) {
                Intent.ACTION_SCREEN_ON -> olc()
                Intent.ACTION_SCREEN_OFF -> bekle()
            }
        }
    }

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        Motor.hazirla(this)
        if (i?.action == KAPAT) { Motor.canliWidgetAyarla(false); baslamadi.value = false; stopSelf(); return START_NOT_STICKY }
        val basladi = runCatching {
            NotificationManagerCompat.from(this)
                .createNotificationChannel(NotificationChannelCompat.Builder(KANAL, NotificationManagerCompat.IMPORTANCE_MIN).setName("Canlı widget").build())
            ServiceCompat.startForeground(this, 2, bildirim(), if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0)
        }.isSuccess
        baslamadi.value = !basladi
        // Sistem izin vermediyse uygulama açılınca yeniden denenir
        if (!basladi || !gerekli(this)) { stopSelf(); return START_NOT_STICKY }
        if (!acik) {
            acik = true
            val filtre = IntentFilter(Intent.ACTION_SCREEN_ON).apply { addAction(Intent.ACTION_SCREEN_OFF) }
            ContextCompat.registerReceiver(this, ekran, filtre, ContextCompat.RECEIVER_NOT_EXPORTED)
            if (getSystemService(PowerManager::class.java).isInteractive) olc()
        }
        return START_STICKY
    }

    // olc ve bekle yalnız ana iş parçacığından çağrılır; Motor sayacı bu yüzden hep dengeli kalır
    private fun olc() {
        if (dongu != null) return
        Motor.basla(this)
        dongu = kapsam.launch {
            val c = this@CanliWidgetServisi
            // Parça güncellemesi sistemin sakladığı tam görünüme işlenmeyebilir; ekran her açıldığında bir kez tamamı gönderilir
            var ilk = true
            while (isActive) {
                runCatching {
                    val y = MiniWidget.olc(c)
                    runCatching { MiniWidget.guncelle(c, y) }
                    PanoWidget.guncelle(c, y, zorla = ilk)
                    ilk = false
                    if (PanoWidget.varMi(c)) Hava.gerekirseCek(c) // beklemez
                }
                delay(3000)
            }
        }
    }

    private fun bekle() {
        val d = dongu ?: return
        d.cancel()
        dongu = null
        Motor.birak()
    }

    private fun bildirim(): Notification {
        val ac = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val kapat = PendingIntent.getService(this, 2, Intent(this, CanliWidgetServisi::class.java).setAction(KAPAT), PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, KANAL).setSmallIcon(R.drawable.ic_canli)
            .setContentTitle("Canlı widget açık").setContentText("Ekran açıkken 3 saniyede bir yenilenir")
            .setPriority(NotificationCompat.PRIORITY_MIN).setSilent(true).setShowWhen(false)
            .setOngoing(true).setContentIntent(ac).addAction(0, "Kapat", kapat).build()
    }

    override fun onDestroy() {
        if (acik) unregisterReceiver(ekran)
        bekle()
        kapsam.cancel()
        super.onDestroy()
    }

    companion object {
        private const val KAPAT = "kapat"
        private const val KANAL = "canli_widget"

        /** Son başlatma denemesi sistemce engellendiyse true; Batarya sekmesindeki kart gösterir. */
        val baslamadi = MutableStateFlow(false)

        private val ana by lazy { Handler(Looper.getMainLooper()) }
        private var denetim: Runnable? = null

        /** Arka plana geçiş anı; ön plandayken null. Etkinlik hiç açılmamış süreçte bekleme dolmuş sayılır. */
        private var arkaPlanAni: Long? = -CANLI_BEKLEME_MS

        private fun gerekli(c: Context) = canliGerekli(Motor.durum.value.canliWidget, MiniWidget.varMi(c), PanoWidget.varMi(c),
            arkaPlanAni?.let { SystemClock.elapsedRealtime() - it })

        fun onPlanaGecti(c: Context) {
            denetim?.let { ana.removeCallbacks(it) }
            arkaPlanAni = null
            dene(c)
        }

        /** Ekleme bitene kadar widget henüz yok sayılabilir; 2 dakikalık bekleme servisi ayakta tutar. */
        fun widgetEkleniyor(c: Context) { arkaPlanaGecti(c); dene(c) }

        /** 2 dakika sonra hâlâ widget yoksa servis kapanır. */
        fun arkaPlanaGecti(c: Context) {
            val uygulama = c.applicationContext
            arkaPlanAni = SystemClock.elapsedRealtime()
            denetim?.let { ana.removeCallbacks(it) }
            denetim = Runnable { gereksizseDurdur(uygulama) }.also { ana.postDelayed(it, CANLI_BEKLEME_MS) }
        }

        /** Widget türlerinden birinin sonuncusu kaldırılınca: diğeri ekrandaysa servis sürer. */
        fun gereksizseDurdur(c: Context) {
            Motor.hazirla(c)
            if (!gerekli(c)) durdur(c)
        }

        /** [canliGerekli] ise servisi başlatır; sistem engellerse [baslamadi] işaretlenir. */
        fun dene(c: Context) {
            runCatching {
                Motor.hazirla(c)
                if (gerekli(c)) ContextCompat.startForegroundService(c, Intent(c, CanliWidgetServisi::class.java))
            }.onFailure { baslamadi.value = true }
        }

        fun durdur(c: Context) { c.stopService(Intent(c, CanliWidgetServisi::class.java)) }
    }
}

/** Telefon yeniden başlayınca ve uygulama güncellenince canlı widget'ı geri açar. */
class CanliWidgetBaslatici : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action == Intent.ACTION_BOOT_COMPLETED || i.action == Intent.ACTION_MY_PACKAGE_REPLACED) CanliWidgetServisi.dene(c)
    }
}

/** Ekrandaki bütün widget'ları yeni ölçümle bir kez günceller. */
suspend fun widgetlariYenile(c: Context) {
    runCatching { if (MiniWidget.varMi(c)) MiniWidget.guncelle(c, zorla = true) }
    runCatching { if (PanoWidget.varMi(c)) PanoWidget.guncelle(c, zorla = true) }
    runCatching { GucWidget.guncelle(c) }
}

/**
 * Widget eklenirken açılıp hemen kapanan saydam ekran. Android arka plandaki uygulamaya servis başlatmaz;
 * widget eklenirken uygulama arka planda olduğu için canlı yenileme buradan, ön plandan başlatılır.
 */
class WidgetKurulumu : Activity() {
    private var bitti = false

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val no = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, no))
    }

    override fun onResume() {
        super.onResume()
        if (bitti) return
        bitti = true
        CanliWidgetServisi.widgetEkleniyor(this)
        val c = applicationContext
        CoroutineScope(Dispatchers.Default).launch { delay(700); widgetlariYenile(c) }
        // Servis startForeground çağırana kadar ekran önde kalsın
        Handler(Looper.getMainLooper()).postDelayed({ finish() }, 400)
    }
}
