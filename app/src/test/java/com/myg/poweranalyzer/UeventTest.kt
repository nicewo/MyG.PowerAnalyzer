package com.myg.poweranalyzer

import org.junit.Assert.*
import org.junit.Test

class UeventTest {
    // TECNO LK7k'da shell ile okunan gerçek değerler
    private val dvchg = "POWER_SUPPLY_NAME=primary_dvchg\nPOWER_SUPPLY_VOLTAGE_NOW=8485000\nPOWER_SUPPLY_CURRENT_NOW=1762000\n"
    private val chg = "POWER_SUPPLY_NAME=primary_chg\nPOWER_SUPPLY_INPUT_CURRENT_LIMIT=2000000\nPOWER_SUPPLY_CONSTANT_CHARGE_CURRENT_MAX=3225000\n"

    private fun uevent(v: Long, a: Long) = "POWER_SUPPLY_VOLTAGE_NOW=$v\nPOWER_SUPPLY_CURRENT_NOW=$a\n"
    private fun olcum(mA: Double?, g: AdaptorGirisi?) =
        Olcum(0, 0, mA, 4000, 50, 30.0, true, "Adaptör", "Şarj oluyor", true, g)

    @Test fun lk7kOrnegi() {
        val g = Uevent.sec(mapOf("battery" to uevent(4_100_000, 3_000_000), "primary_chg" to chg, "primary_dvchg" to dvchg))!!
        assertEquals(8.485, g.volt, 1e-6)
        assertEquals(1.762, g.amper, 1e-6)
        assertEquals(14.95, g.watt, 0.01)
    }

    @Test fun onekAtilirBozukSatirAtlanir() {
        assertEquals(
            mapOf("INPUT_CURRENT_LIMIT" to "2000000", "TYPE" to "USB"),
            Uevent.coz("POWER_SUPPLY_INPUT_CURRENT_LIMIT=2000000\r\n\nbozuk\nTYPE=USB"),
        )
    }

    @Test fun mantiksizDegerGosterilmez() {
        listOf(
            0L to 1_000_000L, 5_000_000L to 0L, -5_000_000L to 1_000_000L, 5_000_000L to -1_000_000L,
            30_000_001L to 1_000_000L, 5_000_000L to 12_000_001L,
        ).forEach { (v, a) -> assertNull("$v $a", Uevent.giris(Uevent.coz(uevent(v, a)))) }
        assertNotNull(Uevent.giris(Uevent.coz(uevent(30_000_000, 12_000_000))))
        assertNull(Uevent.giris(Uevent.coz("POWER_SUPPLY_VOLTAGE_NOW=abc\nPOWER_SUPPLY_CURRENT_NOW=1")))
    }

    @Test fun bataryaVeSinirlarGirisSayilmaz() {
        assertNull(Uevent.sec(mapOf("battery" to uevent(4_100_000, 3_000_000), "primary_chg" to chg)))
    }

    @Test fun gecersizKaynaktanSonrakineGecilir() {
        val g = Uevent.sec(mapOf("primary_dvchg" to uevent(5_000_000, 0), "usb" to uevent(5_000_000, 1_000_000)))!!
        assertEquals(5.0, g.watt, 1e-6)
    }

    @Test fun verim() {
        val g = AdaptorGirisi(10.0, 1.0)
        assertEquals(0.8, Uevent.ozet(List(3) { olcum(2000.0, g) })!!.verim!!, 1e-6)
        assertNull(Uevent.ozet(listOf(olcum(-100.0, g)))!!.verim)
        assertNull(Uevent.ozet(listOf(olcum(4000.0, g)))!!.verim) // 16 W > 10 W
        assertNull(Uevent.ozet(listOf(olcum(null, g)))!!.verim)
        assertNull(Uevent.ozet(listOf(olcum(2000.0, g), olcum(2000.0, null))))
    }
}
