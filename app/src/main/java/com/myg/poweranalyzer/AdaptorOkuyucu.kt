package com.myg.poweranalyzer

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import android.os.SystemClock
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import rikka.shizuku.Shizuku

enum class ShizukuDurumu { YOK, IZIN_YOK, BAGLANIYOR, BAGLI }

/**
 * Shizuku ile adaptör girişini okur. Kendi döngüsünde çalışır: Shizuku yoksa, izin yoksa ya da servis
 * takılırsa ana ölçüm etkilenmez, yalnızca [taze] null döner.
 */
object AdaptorOkuyucu {
    val durum = MutableStateFlow(ShizukuDurumu.YOK)
    private val kapsam = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var dongu: Job? = null
    private var args: Shizuku.UserServiceArgs? = null
    @Volatile private var sonBaglanma = 0L
    @Volatile private var servis: IGucOkuyucu? = null
    @Volatile private var son: Pair<Long, AdaptorGirisi>? = null

    private val baglanti = object : ServiceConnection {
        override fun onServiceConnected(ad: ComponentName, b: IBinder?) { servis = b?.let(IGucOkuyucu.Stub::asInterface) }
        override fun onServiceDisconnected(ad: ComponentName) { servis = null }
    }

    @Synchronized fun basla(c: Context) {
        val a = args ?: Shizuku.UserServiceArgs(ComponentName(c.packageName, GucOkuyucuServisi::class.java.name))
            .daemon(false).processNameSuffix("guc").version(1).also { args = it }
        sonBaglanma = 0
        dongu?.cancel()
        dongu = kapsam.launch {
            while (isActive) {
                val d = runCatching { adim(a) }.getOrElse { servis = null; ShizukuDurumu.YOK }
                if (isActive) durum.value = d
                delay(1000)
            }
        }
    }

    @Synchronized fun birak() {
        dongu?.cancel(); dongu = null
        servis = null; son = null
        val a = args ?: return
        runCatching { if (Shizuku.pingBinder()) Shizuku.unbindUserService(a, baglanti, true) }
    }

    fun izinIste() { runCatching { Shizuku.requestPermission(1) } }

    /** Son 3 saniyede okunan değer. */
    fun taze(): AdaptorGirisi? = son?.takeIf { SystemClock.elapsedRealtime() - it.first < 3000 }?.second

    private fun adim(a: Shizuku.UserServiceArgs): ShizukuDurumu {
        if (!Shizuku.pingBinder() || Shizuku.isPreV11()) { servis = null; return ShizukuDurumu.YOK }
        if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) { servis = null; return ShizukuDurumu.IZIN_YOK }
        val s = servis?.takeIf { it.asBinder().isBinderAlive }
        if (s == null) {
            // Bağlanma eşzamansızdır; servis ölürse de buradan yeniden kurulur
            val simdi = SystemClock.elapsedRealtime()
            if (sonBaglanma == 0L || simdi - sonBaglanma > 10_000) { sonBaglanma = simdi; Shizuku.bindUserService(a, baglanti) }
            return ShizukuDurumu.BAGLANIYOR
        }
        val b = s.oku()
        val g = Uevent.sec(b.keySet().associateWith { b.getString(it).orEmpty() })
        son = g?.let { SystemClock.elapsedRealtime() to it }
        return ShizukuDurumu.BAGLI
    }
}
