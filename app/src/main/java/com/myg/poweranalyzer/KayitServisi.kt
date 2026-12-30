package com.myg.poweranalyzer

import android.app.*
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.*

class KayitServisi : Service() {
    private val kapsam = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var kilit: PowerManager.WakeLock? = null
    private var acik = false

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int {
        if (i?.action == DUR) { stopSelf(); return START_NOT_STICKY }
        val nm = getSystemService(NotificationManager::class.java)
        val kanallar = NotificationManagerCompat.from(this)
        kanallar.createNotificationChannel(NotificationChannelCompat.Builder(KANAL, NotificationManagerCompat.IMPORTANCE_LOW).setName("Güç kaydı").build())
        ServiceCompat.startForeground(this, 1, bildirim(), if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0)
        if (acik) return START_NOT_STICKY
        acik = true
        Motor.basla(this); Motor.kayitBaslat()
        kilit = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MyG:kayit").apply { setReferenceCounted(false) }
        kanallar.createNotificationChannel(NotificationChannelCompat.Builder(UYARI_KANALI, NotificationManagerCompat.IMPORTANCE_HIGH).setName("Şarj uyarıları").build())
        kapsam.launch {
            val karar = UyariKarari()
            Motor.durum.collect { d ->
                // Önceki açılıştan kalan bayat ölçümle uyarma
                val o = d.son?.takeIf { SystemClock.elapsedRealtime() - it.sayac < 5000 } ?: return@collect
                karar.ekle(o, d.uyari).forEach { nm.notify(10 + it.ordinal, uyariBildirimi(it, o, d.uyari)) }
            }
        }
        kapsam.launch {
            var tur = 0
            while (isActive) {
                delay(3000)
                // 5 tur = 15 sn
                if (tur++ % 5 == 0) runCatching { GucWidget.guncelle(this@KayitServisi) }
                // Yalnız fişteyken uyanık tut; bataryadayken ölçümün kendisi tüketimi bozmasın
                if (Motor.durum.value.son?.takili == true) kilit?.acquire(60_000) else if (kilit?.isHeld == true) kilit?.release()
                nm.notify(1, bildirim())
            }
        }
        return START_NOT_STICKY
    }

    private fun uyariBildirimi(u: Uyari, o: Olcum, a: UyariAyar): Notification {
        val (baslik, metin) = when (u) {
            Uyari.HEDEF -> "Hedef seviyeye ulaşıldı" to "Batarya %${o.seviye} (hedef %${a.hedef}). Fişi çekebilirsin."
            Uyari.SICAKLIK -> "Batarya sıcak" to "${o.sicaklik.tr(1)} °C (sınır ${a.sicaklik} °C)"
            Uyari.BOSALMA -> "Fiş takılı ama batarya boşalıyor" to "Kaynak, telefonun tüketimini karşılamıyor."
        }
        val ac = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, UYARI_KANALI).setSmallIcon(R.drawable.ic_batarya)
            .setContentTitle(baslik).setContentText(metin).setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true).setContentIntent(ac).build()
    }

    private fun bildirim(): Notification {
        val d = Motor.durum.value
        val w = d.ortW
        val ac = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val dur = PendingIntent.getService(this, 1, Intent(this, KayitServisi::class.java).setAction(DUR), PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, KANAL).setSmallIcon(R.drawable.ic_canli)
            .setContentTitle(if (w == null) "Ölçülüyor" else "${w.tr(1)} W · %${d.son?.seviye}")
            .setContentText(d.son?.let { "${it.mA?.tr(0) ?: "?"} mA · ${it.mV} mV · ${it.sicaklik.tr(1)} °C" } ?: "Güç kaydı")
            .setOngoing(true).setOnlyAlertOnce(true).setContentIntent(ac).addAction(0, "Kaydı bitir", dur).build()
    }

    override fun onDestroy() {
        kapsam.cancel()
        if (acik) { Motor.kayitBitir(); Motor.birak() }
        if (kilit?.isHeld == true) kilit?.release()
        super.onDestroy()
    }

    companion object { const val DUR = "dur"; private const val KANAL = "kayit"; private const val UYARI_KANALI = "uyari" }
}
