package com.myg.poweranalyzer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock

/** Uygulama kapalıyken geçmişe 5 dakikada bir tek nokta yazar; yeniden başlatma ve güncelleme sonrası alarmı geri kurar. */
class GecmisAlici : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val olcumZamani = i.action == OLC
        if (!olcumZamani && i.action != Intent.ACTION_BOOT_COMPLETED && i.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        Motor.hazirla(c)
        if (!Motor.durum.value.arkaPlanGecmis) return
        sonrakiniKur(c) // önce kurulur: ölçüm hata verse de zincir kopmaz
        // Döngü çalışıyorsa dakikalık noktayı o yazar
        if (!olcumZamani || Motor.calisiyor) return
        runCatching {
            Motor.anlik(c)?.let { o -> DakikaToplayici().apply { ekle(o) }.bosalt()?.let(GucGecmisi::ekle) }
        }
    }

    companion object {
        private const val OLC = "com.myg.poweranalyzer.GECMIS_OLC"
        private const val ARALIK_MS = 5 * 60_000L

        private fun niyet(c: Context, bayrak: Int): PendingIntent? = PendingIntent.getBroadcast(
            c, 0, Intent(c, GecmisAlici::class.java).setAction(OLC), bayrak or PendingIntent.FLAG_IMMUTABLE,
        )

        private fun sonrakiniKur(c: Context) {
            val pi = niyet(c, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
            c.getSystemService(AlarmManager::class.java)
                .setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + ARALIK_MS, pi)
        }

        /** Ayar açıksa ve alarm kurulu değilse kurar. */
        fun gerekirseKur(c: Context) {
            Motor.hazirla(c)
            if (Motor.durum.value.arkaPlanGecmis && niyet(c, PendingIntent.FLAG_NO_CREATE) == null) sonrakiniKur(c)
        }

        fun iptal(c: Context) {
            val pi = niyet(c, PendingIntent.FLAG_NO_CREATE) ?: return
            c.getSystemService(AlarmManager::class.java).cancel(pi)
            pi.cancel()
        }
    }
}
