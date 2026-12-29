package com.example.game

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.opengl.GLES20
import android.opengl.GLUtils
import kotlin.math.cos
import kotlin.math.sin

/**
 * Generates crisp procedural OpenGL ES 2.0 Bitmap textures for CYBERCLUB Ultra Evolution 4.0.
 * Supplies anime facial expressions (irises, lashes, blush, circuit decals), pleated/patterned fabrics,
 * gothic botanical prints, lolita lace, and brushed carbon-fiber material maps.
 */
class CyberTextureAtlas {
    var whiteTex: Int = 0; private set
    var faceDefaultTex: Int = 0; private set
    var faceKurohaTex: Int = 0; private set
    var faceAetherisTex: Int = 0; private set
    var faceLilithTex: Int = 0; private set
    var faceLuminaTex: Int = 0; private set
    var kurohaVestTex: Int = 0; private set
    var kurohaSkirtTex: Int = 0; private set
    var aetherisSuitTex: Int = 0; private set
    var lilithDressTex: Int = 0; private set
    var lilithTightsTex: Int = 0; private set
    var luminaBodiceTex: Int = 0; private set
    var luminaSkirtTex: Int = 0; private set
    var luminaStockingsTex: Int = 0; private set
    var cyberArmorTex: Int = 0; private set

    fun initAll() {
        whiteTex = uploadBitmap(buildSolidWhite())
        faceDefaultTex = uploadBitmap(buildAnimeFace(0xFF00E5FF, 0xFF00E5FF, 0xFFE2B490, hasCircuits = false, blushAlpha = 55))
        faceKurohaTex = uploadBitmap(buildAnimeFace(0xFFB45309, 0xFFB45309, 0xFFFADDD0, hasCircuits = false, blushAlpha = 95))
        faceAetherisTex = uploadBitmap(buildAnimeFace(0xFF22C55E, 0xFF0EA5E9, 0xFFFCE0D5, hasCircuits = true, blushAlpha = 45))
        faceLilithTex = uploadBitmap(buildAnimeFace(0xFFBE123C, 0xFFBE123C, 0xFFFCDBD0, hasCircuits = false, blushAlpha = 65))
        faceLuminaTex = uploadBitmap(buildAnimeFace(0xFF2563EB, 0xFF2563EB, 0xFFFCE2D6, hasCircuits = false, blushAlpha = 110))
        kurohaVestTex = uploadBitmap(buildKurohaVest())
        kurohaSkirtTex = uploadBitmap(buildKurohaSkirt())
        aetherisSuitTex = uploadBitmap(buildAetherisSuit())
        lilithDressTex = uploadBitmap(buildLilithDress())
        lilithTightsTex = uploadBitmap(buildLilithTights())
        luminaBodiceTex = uploadBitmap(buildLuminaBodice())
        luminaSkirtTex = uploadBitmap(buildLuminaSkirt())
        luminaStockingsTex = uploadBitmap(buildLuminaStockings())
        cyberArmorTex = uploadBitmap(buildCyberArmor())
    }

    private fun uploadBitmap(bmp: Bitmap): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        bmp.recycle()
        return id
    }

    private fun buildSolidWhite(): Bitmap =
        Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }

    private fun buildAnimeFace(
        leftIrisHex: Long,
        rightIrisHex: Long,
        skinHex: Long,
        hasCircuits: Boolean,
        blushAlpha: Int
    ): Bitmap {
        val w = 256
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(skinHex.toInt())

        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Subtle forehead & chin shading
        p.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), Color.argb(24, 0, 0, 0), Color.argb(14, 0, 0, 0), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null

        // Rosy cheek blush
        fun drawBlush(cx: Float, cy: Float) {
            p.shader = RadialGradient(cx, cy, 24f, Color.argb(blushAlpha, 255, 115, 140), Color.TRANSPARENT, Shader.TileMode.CLAMP)
            c.drawCircle(cx, cy, 24f, p)
            p.shader = null
        }
        drawBlush(78f, 152f)
        drawBlush(178f, 152f)

        // Glowing cyan temple/cheek cyber circuits (Aetheris)
        if (hasCircuits) {
            p.color = Color.argb(215, 0, 246, 255)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 3f
            c.drawLine(36f, 126f, 54f, 134f, p)
            c.drawLine(54f, 134f, 54f, 156f, p)
            c.drawLine(220f, 126f, 202f, 134f, p)
            c.drawLine(202f, 134f, 202f, 156f, p)
            p.style = Paint.Style.FILL
            c.drawCircle(54f, 158f, 3.5f, p)
            c.drawCircle(202f, 158f, 3.5f, p)
        }

        // Expressive anime eyes
        fun drawEye(cx: Float, cy: Float, irisHex: Long) {
            // Sclera
            p.color = Color.rgb(250, 252, 255)
            p.style = Paint.Style.FILL
            c.drawOval(RectF(cx - 21f, cy - 17f, cx + 21f, cy + 16f), p)

            // Iris gradient
            val baseCol = irisHex.toInt()
            val darkCol = Color.rgb(
                (Color.red(baseCol) * 0.45f).toInt(),
                (Color.green(baseCol) * 0.45f).toInt(),
                (Color.blue(baseCol) * 0.45f).toInt()
            )
            val glowCol = Color.rgb(
                (Color.red(baseCol) + 75).coerceAtMost(255),
                (Color.green(baseCol) + 75).coerceAtMost(255),
                (Color.blue(baseCol) + 75).coerceAtMost(255)
            )
            p.shader = LinearGradient(cx, cy - 14f, cx, cy + 14f, darkCol, glowCol, Shader.TileMode.CLAMP)
            c.drawOval(RectF(cx - 13f, cy - 14f, cx + 13f, cy + 14f), p)
            p.shader = null

            // Deep pupil
            p.color = Color.rgb(18, 16, 28)
            c.drawOval(RectF(cx - 6f, cy - 7f, cx + 6f, cy + 6f), p)

            // Crisp specular catchlights
            p.color = Color.WHITE
            c.drawCircle(cx - 6f, cy - 6f, 4.4f, p)
            c.drawCircle(cx + 5f, cy + 6f, 2.2f, p)

            // Upper curved dark lash line
            p.color = Color.rgb(24, 18, 30)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 4.6f
            c.drawArc(RectF(cx - 22f, cy - 18f, cx + 22f, cy + 14f), 192f, 156f, false, p)
            // Delicate brow
            p.strokeWidth = 2.6f
            c.drawArc(RectF(cx - 18f, cy - 32f, cx + 18f, cy - 14f), 205f, 130f, false, p)
            p.style = Paint.Style.FILL
        }

        drawEye(88f, 128f, leftIrisHex)
        drawEye(168f, 128f, rightIrisHex)

        // Small anime nose dot & subtle smile
        p.color = Color.argb(115, 160, 95, 85)
        c.drawCircle(128f, 154f, 2.1f, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 2.6f
        p.color = Color.rgb(175, 92, 92)
        c.drawArc(RectF(114f, 165f, 142f, 179f), 20f, 140f, false, p)
        return bmp
    }

    private fun buildKurohaVest(): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(28, 32, 56))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Subtle woven knit lines
        p.color = Color.argb(32, 255, 255, 255)
        p.strokeWidth = 2f
        for (x in 0 until w step 8) c.drawLine(x.toFloat(), 0f, x.toFloat(), h.toFloat(), p)
        // V-neck shirt opening on front center (u near 0.75 or 0.25 -> draw pale shirt triangle on front & ribs at hem)
        p.color = Color.rgb(205, 218, 245)
        val vPath = Path().apply {
            moveTo(96f, 0f); lineTo(160f, 0f); lineTo(128f, 76f); close()
        }
        c.drawPath(vPath, p)
        // Gold sweater hem lines
        p.color = Color.rgb(250, 204, 21)
        p.strokeWidth = 6f
        c.drawLine(0f, h - 18f, w.toFloat(), h - 18f, p)
        p.strokeWidth = 3f
        c.drawLine(0f, h - 8f, w.toFloat(), h - 8f, p)
        return bmp
    }

    private fun buildKurohaSkirt(): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(24, 28, 50))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val pleats = 16
        val step = w / pleats.toFloat()
        for (i in 0 until pleats) {
            val x = i * step
            p.color = if (i % 2 == 0) Color.rgb(34, 39, 68) else Color.rgb(16, 18, 34)
            c.drawRect(x, 0f, x + step, h.toFloat(), p)
            // Gold vertical pinstripe inside every 2nd pleat
            p.color = Color.rgb(250, 204, 21)
            p.strokeWidth = 3f
            c.drawLine(x + step * 0.82f, 20f, x + step * 0.82f, h - 6f, p)
        }
        // Gold waistband trim
        p.color = Color.rgb(245, 190, 20)
        c.drawRect(0f, 0f, w.toFloat(), 14f, p)
        return bmp
    }

    private fun buildAetherisSuit(): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), Color.rgb(37, 99, 235), Color.rgb(25, 23, 72), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null
        // Bright cyan chevron & cyber seams
        p.color = Color.rgb(0, 246, 255)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 7f
        val chev = Path().apply {
            moveTo(20f, 62f); lineTo(128f, 128f); lineTo(236f, 62f)
            moveTo(46f, 175f); lineTo(128f, 224f); lineTo(210f, 175f)
        }
        c.drawPath(chev, p)
        p.color = Color.argb(180, 125, 211, 252)
        p.strokeWidth = 3f
        c.drawLine(128f, 128f, 128f, 224f, p)
        return bmp
    }

    private fun buildLilithDress(): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Rich indigo-violet fabric
        p.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), Color.rgb(38, 34, 88), Color.rgb(86, 78, 175), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null

        // Silver gothic chest filigree scrollwork at upper region
        p.color = Color.rgb(220, 228, 245)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3f
        for (x in 24..232 step 34) {
            c.drawCircle(x.toFloat(), 32f, 11f, p)
            c.drawArc(RectF(x - 14f, 18f, x + 14f, 52f), 0f, 180f, false, p)
        }

        // Crimson-black botanical leaf & berry silhouettes along lower skirt
        p.style = Paint.Style.FILL
        p.color = Color.rgb(92, 10, 32)
        for (i in 0 until 8) {
            val bx = 18f + i * 31f
            val leaf = Path().apply {
                moveTo(bx, 250f)
                quadTo(bx - 14f, 210f, bx + 6f, 178f)
                quadTo(bx + 18f, 212f, bx, 250f)
                close()
            }
            c.drawPath(leaf, p)
            // Berries
            c.drawCircle(bx - 8f, 198f, 4.5f, p)
            c.drawCircle(bx + 10f, 186f, 4.2f, p)
            c.drawCircle(bx + 2f, 168f, 3.8f, p)
        }
        return bmp
    }

    private fun buildLilithTights(): Bitmap {
        val w = 128; val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(26, 22, 36))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.argb(120, 12, 10, 18)
        p.strokeWidth = 2f
        for (i in -128..128 step 16) {
            c.drawLine(i.toFloat(), 0f, (i + 128).toFloat(), 128f, p)
            c.drawLine((i + 128).toFloat(), 0f, i.toFloat(), 128f, p)
        }
        return bmp
    }

    private fun buildLuminaBodice(): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(252, 240, 246))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Pastel pink center diamond bib + vertical lace ruffles
        p.color = Color.rgb(238, 160, 210)
        val diamond = Path().apply {
            moveTo(128f, 24f); lineTo(164f, 92f); lineTo(128f, 165f); lineTo(92f, 92f); close()
        }
        c.drawPath(diamond, p)
        p.color = Color.rgb(218, 130, 190)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3.5f
        for (y in 20..220 step 22) {
            c.drawArc(RectF(66f, y.toFloat(), 84f, y + 20f), 90f, 180f, false, p)
            c.drawArc(RectF(172f, y.toFloat(), 190f, y + 20f), 270f, 180f, false, p)
        }
        // Gold corset buttons near waist
        p.style = Paint.Style.FILL
        p.color = Color.rgb(245, 196, 65)
        for (bx in listOf(102f, 154f)) {
            c.drawCircle(bx, 192f, 6.5f, p)
            c.drawCircle(bx, 224f, 6.5f, p)
        }
        return bmp
    }

    private fun buildLuminaSkirt(): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), Color.rgb(236, 174, 218), Color.rgb(250, 222, 242), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null
        // White scalloped lace trim + floral swirls at bottom hem
        p.color = Color.rgb(255, 250, 253)
        for (x in 0..w step 32) {
            c.drawCircle(x.toFloat(), h - 18f, 18f, p)
        }
        p.color = Color.rgb(218, 128, 185)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3f
        for (x in 16..w step 32) {
            c.drawArc(RectF(x - 12f, h - 62f, x + 12f, h - 30f), 180f, 180f, false, p)
        }
        return bmp
    }

    private fun buildLuminaStockings(): Bitmap {
        val w = 128; val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(250, 222, 236))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // White scalloped lace cuff + gold cross motifs at top
        p.color = Color.rgb(255, 248, 252)
        c.drawRect(0f, 0f, w.toFloat(), 22f, p)
        p.color = Color.rgb(230, 178, 56)
        p.strokeWidth = 2.6f
        for (x in 16 until w step 32) {
            c.drawLine(x.toFloat(), 26f, x.toFloat(), 40f, p)
            c.drawLine(x - 5f, 32f, x + 5f, 32f, p)
        }
        return bmp
    }

    private fun buildCyberArmor(): Bitmap {
        val w = 128; val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(238, 242, 248))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.argb(38, 40, 60, 110)
        p.strokeWidth = 1.6f
        for (i in -128..128 step 12) {
            c.drawLine(i.toFloat(), 0f, (i + 128).toFloat(), 128f, p)
            c.drawLine((i + 128).toFloat(), 0f, i.toFloat(), 128f, p)
        }
        p.color = Color.argb(45, 255, 255, 255)
        for (y in 0..128 step 16) c.drawLine(0f, y.toFloat(), 128f, y.toFloat(), p)
        return bmp
    }

    fun release() {
        val ids = intArrayOf(
            whiteTex, faceDefaultTex, faceKurohaTex, faceAetherisTex, faceLilithTex, faceLuminaTex,
            kurohaVestTex, kurohaSkirtTex, aetherisSuitTex, lilithDressTex, lilithTightsTex,
            luminaBodiceTex, luminaSkirtTex, luminaStockingsTex, cyberArmorTex
        ).filter { it != 0 }.toIntArray()
        if (ids.isNotEmpty()) GLES20.glDeleteTextures(ids.size, ids, 0)
    }
}
