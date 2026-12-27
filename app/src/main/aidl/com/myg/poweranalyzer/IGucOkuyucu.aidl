package com.myg.poweranalyzer;

import android.os.Bundle;

// Bilerek parametresiz: çağıran yol, komut veya değer gönderemez.
interface IGucOkuyucu {
    // Shizuku'nun servisi kapatırken çağırdığı sabit numara
    void destroy() = 16777114;
    // Kaynak adı -> uevent içeriği
    Bundle oku() = 1;
}
