package com.example.game

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.opengl.GLES20
import android.opengl.GLUtils
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class TexId {
    MARBLE,
    FLOOR_MOSAIC,
    BRASS,
    DARK_STEEL,
    CREAM_GOLD,
    ACID_COBALT,
    BARREL_GOLD,
    CRATE_WALNUT,
    VAULT_SLATE,
    VALVE_RED,
}

class ProceduralTextures(private val size: Int = 256) {
    private val ids = IntArray(TexId.entries.size)

    fun get(id: TexId): Int = ids[id.ordinal]

    fun buildAll() {
        TexId.entries.forEachIndexed { idx, texId ->
            val bmp = generateBitmap(texId, size)
            ids[idx] = uploadTexture(bmp, texId == TexId.CREAM_GOLD || texId == TexId.FLOOR_MOSAIC || texId == TexId.MARBLE || texId == TexId.VAULT_SLATE || texId == TexId.BRASS)
            bmp.recycle()
        }
    }

    fun release() {
        GLES20.glDeleteTextures(ids.size, ids, 0)
    }

    private fun uploadTexture(bmp: Bitmap, repeat: Boolean): Int {
        val tex = IntArray(1)
        GLES20.glGenTextures(1, tex, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex[0])
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        val wrap = if (repeat) GLES20.GL_REPEAT else GLES20.GL_REPEAT
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        return tex[0]
    }

    private fun generateBitmap(id: TexId, s: Int): Bitmap {
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(id.ordinal * 7919 + 42)
        when (id) {
            TexId.MARBLE -> {
                canvas.drawColor(Color.rgb(228, 214, 190))
                // Soft cloudy patches
                for (i in 0 until 24) {
                    val cx = rng.nextFloat() * s
                    val cy = rng.nextFloat() * s
                    val r = s * (0.14f + rng.nextFloat() * 0.22f)
                    val tone = 205 + rng.nextInt(38)
                    p.shader = RadialGradient(cx, cy, r, Color.argb(65, tone, tone - 14, tone - 34), Color.TRANSPARENT, Shader.TileMode.CLAMP)
                    canvas.drawCircle(cx, cy, r, p)
                }
                p.shader = null
                // Warm marble veins
                p.style = Paint.Style.STROKE
                for (i in 0 until 12) {
                    p.color = Color.argb(50 + rng.nextInt(35), 148, 118, 84)
                    p.strokeWidth = 1f + rng.nextFloat() * 2.4f
                    var x = rng.nextFloat() * s
                    var y = 0f
                    val path = android.graphics.Path()
                    path.moveTo(x, y)
                    for (step in 1..8) {
                        x += (rng.nextFloat() - 0.5f) * s * 0.24f
                        y = s * step / 8f
                        path.lineTo(x, y)
                    }
                    canvas.drawPath(path, p)
                }
                // Carved block mortar seams + gold filigree line
                p.style = Paint.Style.STROKE
                p.strokeWidth = 3f
                p.color = Color.argb(120, 120, 96, 68)
                canvas.drawLine(0f, s * 0.5f, s.toFloat(), s * 0.5f, p)
                canvas.drawLine(s * 0.5f, 0f, s * 0.5f, s * 0.5f, p)
                canvas.drawLine(0f, 0f, 0f, s.toFloat(), p)
                canvas.drawLine(0f, 0f, s.toFloat(), 0f, p)
                p.strokeWidth = 1.5f
                p.color = Color.argb(95, 224, 174, 82)
                canvas.drawRect(6f, 6f, s - 6f, s * 0.5f - 6f, p)
                canvas.drawRect(6f, s * 0.5f + 6f, s - 6f, s - 6f, p)
            }

            TexId.FLOOR_MOSAIC -> {
                canvas.drawColor(Color.rgb(214, 198, 172))
                val half = s / 2f
                // Alternating warm travertine & espresso inlaid squares
                p.color = Color.rgb(66, 52, 38)
                val diamond = android.graphics.Path().apply {
                    moveTo(half, 14f)
                    lineTo(s - 14f, half)
                    lineTo(half, s - 14f)
                    lineTo(14f, half)
                    close()
                }
                canvas.drawPath(diamond, p)
                p.color = Color.rgb(236, 222, 196)
                val inner = android.graphics.Path().apply {
                    moveTo(half, 34f)
                    lineTo(s - 34f, half)
                    lineTo(half, s - 34f)
                    lineTo(34f, half)
                    close()
                }
                canvas.drawPath(inner, p)
                // Brass inlay frame
                p.style = Paint.Style.STROKE
                p.strokeWidth = 5f
                p.color = Color.rgb(206, 152, 58)
                canvas.drawPath(diamond, p)
                canvas.drawRect(3f, 3f, s - 3f, s - 3f, p)
                // Center brass rosette
                p.style = Paint.Style.FILL
                p.color = Color.rgb(220, 168, 66)
                canvas.drawCircle(half, half, 18f, p)
                p.color = Color.rgb(122, 86, 40)
                canvas.drawCircle(half, half, 8f, p)
            }

            TexId.BRASS -> {
                p.shader = LinearGradient(0f, 0f, s.toFloat(), s.toFloat(), Color.rgb(198, 140, 56), Color.rgb(142, 90, 32), Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, s.toFloat(), s.toFloat(), p)
                p.shader = null
                // Brushed horizontal grain
                for (y in 0 until s step 2) {
                    val alpha = rng.nextInt(32)
                    p.color = if (rng.nextBoolean()) Color.argb(alpha, 255, 226, 160) else Color.argb(alpha, 70, 42, 14)
                    canvas.drawLine(0f, y.toFloat(), s.toFloat(), y.toFloat(), p)
                }
                // Hammered panel seam & rivets
                p.style = Paint.Style.STROKE
                p.strokeWidth = 4f
                p.color = Color.argb(140, 74, 44, 16)
                canvas.drawRect(4f, 4f, s - 4f, s - 4f, p)
                p.style = Paint.Style.FILL
                val inset = 18f
                val rivets = listOf(
                    inset to inset, s - inset to inset, inset to s - inset, s - inset to s - inset,
                    s * 0.5f to inset, s * 0.5f to s - inset, inset to s * 0.5f, s - inset to s * 0.5f,
                )
                for ((rx, ry) in rivets) {
                    p.color = Color.rgb(72, 42, 14)
                    canvas.drawCircle(rx + 1.5f, ry + 1.5f, 5.5f, p)
                    p.color = Color.rgb(245, 204, 118)
                    canvas.drawCircle(rx, ry, 5f, p)
                }
            }

            TexId.DARK_STEEL -> {
                canvas.drawColor(Color.rgb(34, 29, 25))
                val step = s / 8
                p.style = Paint.Style.STROKE
                for (i in 0..8) {
                    val pos = i * step.toFloat()
                    p.strokeWidth = 2f
                    p.color = Color.rgb(66, 55, 44)
                    canvas.drawLine(pos, 0f, pos, s.toFloat(), p)
                    canvas.drawLine(0f, pos, s.toFloat(), pos, p)
                }
                p.strokeWidth = 3f
                p.color = Color.argb(120, 212, 158, 60)
                canvas.drawRect(6f, 6f, s - 6f, s - 6f, p)
                // Diagonal grip ticks
                for (y in 0 until s step 32) {
                    for (x in 0 until s step 32) {
                        p.color = Color.argb(75, 92, 76, 60)
                        canvas.drawLine(x + 6f, y + 6f, x + 22f, y + 22f, p)
                    }
                }
            }

            TexId.CREAM_GOLD -> {
                val px = IntArray(s * s)
                for (y in 0 until s) {
                    val fy = y.toFloat() / s * 6.28318f
                    for (x in 0 until s) {
                        val fx = x.toFloat() / s * 6.28318f
                        val swirl = sin(fx * 2f + sin(fy * 2f)) * 0.5f + cos(fy * 3f - fx) * 0.5f
                        val t = ((swirl + 1f) * 0.5f).coerceIn(0f, 1f)
                        val r = (224 + t * 31).toInt().coerceIn(0, 255)
                        val g = (158 + t * 78).toInt().coerceIn(0, 255)
                        val b = (56 + t * 145).toInt().coerceIn(0, 255)
                        px[y * s + x] = Color.rgb(r, g, b)
                    }
                }
                bmp.setPixels(px, 0, s, 0, 0, s, s)
            }

            TexId.ACID_COBALT -> {
                canvas.drawColor(Color.rgb(20, 44, 62))
                p.style = Paint.Style.STROKE
                p.strokeWidth = 3f
                val r = s / 6f
                for (row in -1..7) {
                    for (col in -1..7) {
                        val cx = col * r * 1.5f
                        val cy = row * r * 1.73f + (if (col % 2 == 0) 0f else r * 0.86f)
                        p.color = Color.argb(145, 72, 198, 224)
                        canvas.drawCircle(cx, cy, r * 0.48f, p)
                    }
                }
                p.style = Paint.Style.FILL
                p.color = Color.argb(120, 100, 232, 255)
                canvas.drawRect(0f, s * 0.46f, s.toFloat(), s * 0.54f, p)
            }

            TexId.BARREL_GOLD -> {
                p.shader = LinearGradient(0f, 0f, 0f, s.toFloat(), Color.rgb(232, 148, 38), Color.rgb(154, 62, 24), Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, s.toFloat(), s.toFloat(), p)
                p.shader = null
                // Dark hazard bands
                p.color = Color.rgb(42, 30, 22)
                canvas.drawRect(0f, s * 0.14f, s.toFloat(), s * 0.25f, p)
                canvas.drawRect(0f, s * 0.75f, s.toFloat(), s * 0.86f, p)
                // Diagonal bright warning stripes
                p.color = Color.rgb(255, 206, 82)
                for (x in -s until s * 2 step 34) {
                    val path = android.graphics.Path().apply {
                        moveTo(x.toFloat(), s * 0.44f)
                        lineTo(x + 16f, s * 0.44f)
                        lineTo(x + 36f, s * 0.56f)
                        lineTo(x + 20f, s * 0.56f)
                        close()
                    }
                    canvas.drawPath(path, p)
                }
            }

            TexId.CRATE_WALNUT -> {
                canvas.drawColor(Color.rgb(98, 66, 38))
                for (y in 0 until s step 32) {
                    p.color = Color.argb(40 + rng.nextInt(40), 50, 30, 16)
                    canvas.drawRect(0f, y.toFloat(), s.toFloat(), (y + 3).toFloat(), p)
                }
                p.style = Paint.Style.STROKE
                p.strokeWidth = 14f
                p.color = Color.rgb(198, 148, 60)
                canvas.drawRect(7f, 7f, s - 7f, s - 7f, p)
                p.strokeWidth = 8f
                canvas.drawLine(14f, 14f, s - 14f, s - 14f, p)
                canvas.drawLine(s - 14f, 14f, 14f, s - 14f, p)
            }

            TexId.VAULT_SLATE -> {
                canvas.drawColor(Color.rgb(34, 46, 60))
                for (i in 0 until 20) {
                    val cx = rng.nextFloat() * s
                    val cy = rng.nextFloat() * s
                    val r = s * (0.12f + rng.nextFloat() * 0.2f)
                    p.shader = RadialGradient(cx, cy, r, Color.argb(65, 58, 86, 114), Color.TRANSPARENT, Shader.TileMode.CLAMP)
                    canvas.drawCircle(cx, cy, r, p)
                }
                p.shader = null
                p.style = Paint.Style.STROKE
                p.strokeWidth = 3f
                p.color = Color.argb(120, 18, 28, 38)
                canvas.drawRect(2f, 2f, s - 2f, s * 0.5f - 2f, p)
                canvas.drawRect(2f, s * 0.5f + 2f, s - 2f, s - 2f, p)
                p.color = Color.argb(70, 72, 184, 208)
                p.strokeWidth = 2f
                canvas.drawLine(0f, s * 0.5f, s.toFloat(), s * 0.5f, p)
            }

            TexId.VALVE_RED -> {
                canvas.drawColor(Color.rgb(206, 64, 42))
                p.style = Paint.Style.STROKE
                p.strokeWidth = 10f
                p.color = Color.rgb(245, 198, 92)
                canvas.drawCircle(s * 0.5f, s * 0.5f, s * 0.34f, p)
                p.style = Paint.Style.FILL
                p.color = Color.rgb(255, 232, 178)
                canvas.drawCircle(s * 0.5f, s * 0.5f, s * 0.12f, p)
                for (i in 0 until 4) {
                    val a = i * 1.5708f
                    val dx = cos(a) * s * 0.34f
                    val dy = sin(a) * s * 0.34f
                    p.color = Color.rgb(245, 198, 92)
                    p.strokeWidth = 12f
                    canvas.drawLine(s * 0.5f, s * 0.5f, s * 0.5f + dx, s * 0.5f + dy, p)
                }
                abs(0)
            }
        }
        return bmp
    }
}
