package com.myg.poweranalyzer

import android.os.Bundle
import java.io.File
import kotlin.system.exitProcess

/** Shizuku'nun shell kullanıcısıyla çalıştırdığı servis. Yalnızca /sys/class/power_supply/<ad>/uevent okur. */
class GucOkuyucuServisi : IGucOkuyucu.Stub() {
    override fun destroy() { exitProcess(0) }

    override fun oku() = Bundle().apply {
        val kok = File("/sys/class/power_supply")
        kok.list().orEmpty().forEach { ad -> runCatching { putString(ad, File(kok, "$ad/uevent").readText()) } }
    }
}
