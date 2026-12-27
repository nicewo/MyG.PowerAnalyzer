package com.myg.poweranalyzer

import org.junit.Assert.*
import org.junit.Test

class GuncelleyiciTest {
    @Test fun etiketCozulur() {
        assertEquals(42, surumCoz("build-42"))
        listOf("", "build-", "v42", "build-4a", "build-42-rc", "build--1", "build-99999999999").forEach { assertNull(it, surumCoz(it)) }
    }

    @Test fun yalnizYeniSurumOnerilir() {
        assertTrue(guncellemeVarMi(8, 7))
        assertFalse(guncellemeVarMi(7, 7))
        assertFalse(guncellemeVarMi(6, 7))
    }

    @Test fun yerelDerlemeyeOnerilmez() = assertFalse(guncellemeVarMi(50, 1))

    @Test fun githubAdresleriKabul() {
        assertTrue(adresUygun("https://github.com/nicewo/MyG.PowerAnalyzer/releases/download/build-2/myg-guc-analizi.apk"))
        assertTrue(adresUygun("https://release-assets.githubusercontent.com/x?sig=a%2Fb"))
        assertTrue(adresUygun("https://objects.githubusercontent.com:443/x"))
    }

    @Test fun digerAdreslerRed() = listOf(
        "http://github.com/x", "https://api.github.com.evil.com/x", "https://evilgithub.com/x", "https://githubusercontent.com/x",
        "https://evilgithubusercontent.com/x", "https://github.com@evil.com/x", "https://evil.com@github.com/x",
        "https://github.com:8443/x", "https://evil.com/github.com", "file:///sdcard/a.apk", "/yol", "bozuk adres",
    ).forEach { assertFalse(it, adresUygun(it)) }

    @Test fun altiSaatteBir() {
        val saat = 3_600_000L
        assertFalse(denetimZamani(10 * saat, 15 * saat))
        assertTrue(denetimZamani(10 * saat, 16 * saat))
        assertTrue(denetimZamani(10 * saat, 9 * saat))
    }
}
