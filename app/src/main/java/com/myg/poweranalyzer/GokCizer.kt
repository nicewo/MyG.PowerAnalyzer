package com.myg.poweranalyzer

import android.content.Context
import android.graphics.*
import android.graphics.drawable.Drawable
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max

/** Ekranda görünen her şey; eşitse eski bitmap geçerlidir. [birim] taslaktaki 1 px'in, [dp] 1 dp'nin px karşılığı. */
data class GokCizim(
    val plan: PanoPlan, val dp: Float, val birim: Float,
    val konum: YayKonum?, val simge: HavaSimgesi?, val derece: String?,
    /** Ekran okuyucuya; açık havada simge çizilmese de dolu. */
    val aciklama: String?,
)

// Yazıların XML'deki gölgesiyle aynı, px
private const val GOLGE = 0xE6000000.toInt()
private const val GOLGE_YARICAP = 6f
private const val GOLGE_KAYMA = 2f

/** Yay (varsa), gök cismi, simge ve derece. Yatayda bitmap'in ortası yazı bloğunun ortasına denk gelir. */
fun gokCiz(c: Context, z: GokCizim, gok: GokDurumu, adet: Int): Bitmap {
    val ekran = c.resources.displayMetrics
    val yay = z.konum != null
    val yazi = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD); textSize = DERECE_BOY * z.birim; color = Color.WHITE }
    val yaziEn = z.derece?.let { yazi.measureText(it) } ?: 0f
    val simgeEn = if (z.simge == null) 0f else SIMGE_EN * z.birim
    val icEn = simgeEn + yaziEn + if (simgeEn > 0 && yaziEn > 0) SIMGE_ARA * z.birim else 0f

    // Taban çizgisinden yukarı, aşağı ve yanlara gereken yer
    val golgePay = GOLGE_YARICAP + GOLGE_KAYMA + 1
    val kenar = if (yay) max(z.plan.hale * z.dp, AY_R * z.birim + golgePay) else golgePay
    val yukari = (if (yay) YAY_BOY else SIMGE_BOY) * z.birim + kenar
    val yarimEn = max(if (yay) YAY_YARI_EN * z.birim else 0f, icEn / 2) + kenar
    val taban = z.plan.taban * z.dp
    val yarimBoy = max(yukari - taban, kenar + taban)
    val en = 2 * yarimEn
    val boy = if (z.plan.dikey) yukari + kenar else 2 * yarimBoy
    val tabanY = if (z.plan.dikey) yukari else yarimBoy + taban

    val s = bitmapOlcegi(en, boy, adet, ekran.widthPixels.toLong() * ekran.heightPixels)
    fun bos() = Bitmap.createBitmap(ceil(en * s).toInt().coerceAtLeast(1), ceil(boy * s).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
    fun Canvas.yerlestir() { scale(s, s); translate(yarimEn, tabanY) }

    val icerik = bos()
    Canvas(icerik).run {
        yerlestir()
        if (yay) yayCiz(this, z.birim, gok)
        if (z.simge != null) c.getDrawable(z.simge.cizim)?.let {
            simgeCiz(this, it, RectF(-icEn / 2, -SIMGE_BOY * z.birim, -icEn / 2 + simgeEn, 0f))
        }
        if (z.derece != null) drawText(z.derece, icEn / 2 - yaziEn, 0f, yazi)
    }

    val sonuc = bos()
    Canvas(sonuc).run {
        golgeCiz(this, icerik, GOLGE_YARICAP * s, GOLGE_KAYMA * s)
        save()
        yerlestir()
        if (yay) haleCiz(this, z, gok)
        restore()
        drawBitmap(icerik, 0f, 0f, null)
    }
    icerik.recycle()
    sonuc.density = (ekran.densityDpi * s).toInt()
    return sonuc
}

/** Dikey düzendeki küçük satırın simgesi, kare. */
fun kucukSimge(c: Context, simge: HavaSimgesi, px: Int): Bitmap {
    val icerik = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
    val pay = px * 0.08f
    val boy = (px - 2 * pay) * SIMGE_BOY / SIMGE_EN
    c.getDrawable(simge.cizim)?.let { simgeCiz(Canvas(icerik), it, RectF(pay, (px - boy) / 2, px - pay, (px + boy) / 2)) }
    val sonuc = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
    Canvas(sonuc).run { golgeCiz(this, icerik, pay.coerceAtLeast(1f), pay / 2); drawBitmap(icerik, 0f, 0f, null) }
    icerik.recycle()
    sonuc.density = c.resources.displayMetrics.densityDpi
    return sonuc
}

private fun simgeCiz(t: Canvas, d: Drawable, r: RectF) {
    // Vektör, tam boyda çizilip yerine taşınır; kesirli konum korunur
    d.setBounds(0, 0, ceil(r.width()).toInt(), ceil(r.height()).toInt())
    t.save(); t.translate(r.left, r.top); d.draw(t); t.restore()
}

private fun golgeCiz(t: Canvas, icerik: Bitmap, yaricap: Float, kayma: Float) {
    val yer = IntArray(2)
    val golge = icerik.extractAlpha(Paint().apply { maskFilter = BlurMaskFilter(yaricap, BlurMaskFilter.Blur.NORMAL) }, yer)
    t.drawBitmap(golge, yer[0].toFloat(), yer[1] + kayma, Paint().apply { color = GOLGE })
    golge.recycle()
}

private fun haleCiz(t: Canvas, z: GokCizim, gok: GokDurumu) {
    val r = z.plan.hale * z.dp
    if (r <= 0) return
    val x = yayX(gok.oran, YAY_YARI_EN * z.birim)
    val y = -yayY(gok.oran, YAY_BOY * z.birim)
    val renk = if (gok.gunduz) 0xFFE08A else 0xC9D8FF
    val kalem = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(x, y, r, intArrayOf(renk or (0x80 shl 24), renk or (0x38 shl 24), renk), floatArrayOf(0.25f, 0.6f, 1f), Shader.TileMode.CLAMP)
    }
    t.drawCircle(x, y, r, kalem)
}

private fun yayCiz(t: Canvas, u: Float, gok: GokDurumu) {
    val a = YAY_YARI_EN * u
    val b = YAY_BOY * u
    val x = yayX(gok.oran, a)
    val y = -yayY(gok.oran, b)

    val nokta = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x61FFFFFF }
    for (n in kalanNoktalar(gok.oran)) t.drawCircle(yayX(n, a), -yayY(n, b), NOKTA_CAP / 2 * u, nokta)

    val (bas, son) = if (gok.gunduz) 0x40FF7A1A to 0xFFFFE08A.toInt() else 0x405B7CFF to 0xFFC9D8FF.toInt()
    val yol = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = YAY_KALINLIK * u; strokeCap = Paint.Cap.ROUND
        shader = LinearGradient(-a, 0f, max(x, -a + 1), 0f, bas, son, Shader.TileMode.CLAMP)
    }
    if (gok.oran > 0) t.drawArc(RectF(-a, -b, a, b), 180f, (180 * gok.oran).toFloat(), false, yol)

    val cisim = Paint(Paint.ANTI_ALIAS_FLAG)
    if (gok.gunduz) {
        cisim.color = 0xFFFFE9A8.toInt()
        t.drawCircle(x, y, GUNES_R * u, cisim)
    } else {
        val r = AY_R * u
        t.save()
        t.translate(x, y)
        cisim.color = 0xFF2B3550.toInt()
        t.drawCircle(0f, 0f, r, cisim)
        // Büyürken sağ taraf aydınlık; küçülürken ayna görüntüsü
        if (gok.evre >= 0.5) t.scale(-1f, 1f)
        val k = cos(2 * PI * gok.evre).toFloat()
        val sinir = (abs(k) * r).coerceAtLeast(0.01f)
        cisim.color = 0xFFF3F0DF.toInt()
        t.drawPath(Path().apply {
            arcTo(RectF(-r, -r, r, r), -90f, 180f, true)
            arcTo(RectF(-sinir, -r, sinir, r), 90f, if (k > 0) -180f else 180f, false)
            close()
        }, cisim)
        t.restore()
    }
}
