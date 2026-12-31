package com.example.game

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.opengl.GLES20
import android.opengl.GLUtils
import com.example.data.model.EnvironmentType
import com.example.data.model.WeatherType
import kotlin.random.Random

/**
 * Procedural high-craft OpenGL ES 2.0 texture atlas generator (zero APK bloat):
 * - Detailed repeating highway asphalt with tire tracks, lane lines, curbs & wet sheen
 * - Painterly sky dome gradient with clouds, stars, sun/moon glow
 * - Soft alpha-blended car ground shadow & radial siren/headlight glow sprites
 */
object GameTextures {

    fun createRoadTexture(env: EnvironmentType, weather: WeatherType): Int {
        val w = 512
        val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val baseColor = env.roadTintHex.toInt()
        val br = Color.red(baseColor)
        val bg = Color.green(baseColor)
        val bb = Color.blue(baseColor)
        val asphaltDark = Color.rgb((br * 0.78f).toInt(), (bg * 0.78f).toInt(), (bb * 0.80f).toInt())
        val asphaltLight = Color.rgb((br * 1.15f).coerceAtMost(255f).toInt(), (bg * 1.15f).coerceAtMost(255f).toInt(), (bb * 1.18f).coerceAtMost(255f).toInt())

        // Base asphalt fill
        canvas.drawColor(baseColor)

        // Subtle longitudinal road shading across width (crown effect)
        val crownPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), 0f,
                intArrayOf(asphaltDark, asphaltLight, asphaltDark, asphaltLight, asphaltDark),
                floatArrayOf(0f, 0.25f, 0.5f, 0.75f, 1f),
                Shader.TileMode.CLAMP,
            )
            alpha = 110
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), crownPaint)

        // Fine asphalt tarmac grain / aggregate noise
        val rng = Random(env.ordinal * 313 + 7)
        val speckPaint = Paint()
        for (i in 0 until 4500) {
            val sx = rng.nextFloat() * w
            val sy = rng.nextFloat() * h
            val bright = rng.nextBoolean()
            val v = if (bright) 225 else 18
            speckPaint.color = Color.argb(if (bright) 26 else 36, v, v, v)
            canvas.drawRect(sx, sy, sx + 2.5f, sy + 4f, speckPaint)
        }

        // Subtle dark rubber tire wear tracks inside the 4 lanes
        val trackPaint = Paint().apply {
            color = Color.argb(if (weather == WeatherType.RAINY) 65 else 44, 10, 12, 18)
        }
        val laneCenters = floatArrayOf(0.148f, 0.380f, 0.620f, 0.852f)
        for (lc in laneCenters) {
            val cx = lc * w
            canvas.drawRect(cx - 26f, 0f, cx - 12f, h.toFloat(), trackPaint)
            canvas.drawRect(cx + 12f, 0f, cx + 26f, h.toFloat(), trackPaint)
        }

        // Rainy highway wet streaks for crisp reflections
        if (weather == WeatherType.RAINY) {
            val wetPaint = Paint().apply {
                color = Color.argb(38, 170, 205, 240)
            }
            for (i in 0 until 26) {
                val wx = 28f + rng.nextFloat() * (w - 56f)
                val wy = rng.nextFloat() * h
                canvas.drawRect(wx, wy, wx + 4f + rng.nextFloat() * 6f, wy + 70f + rng.nextFloat() * 90f, wetPaint)
            }
        }

        // Outer solid reflective shoulder edge lines
        val whiteLine = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(235, 245, 248, 252) }
        canvas.drawRect(24f, 0f, 34f, h.toFloat(), whiteLine)
        canvas.drawRect(w - 34f, 0f, w - 24f, h.toFloat(), whiteLine)

        // Dashed white lane dividers at 1/4 and 3/4
        for (xFrac in floatArrayOf(0.264f, 0.736f)) {
            val lx = xFrac * w
            canvas.drawRect(lx - 4.5f, 36f, lx + 4.5f, 210f, whiteLine)
            canvas.drawRect(lx - 4.5f, 292f, lx + 4.5f, 466f, whiteLine)
        }

        // Authentic Iranian highway double amber-gold center divider line
        val goldLine = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(242, 255, 198, 42) }
        canvas.drawRect(w * 0.5f - 10f, 0f, w * 0.5f - 3f, h.toFloat(), goldLine)
        canvas.drawRect(w * 0.5f + 3f, 0f, w * 0.5f + 10f, h.toFloat(), goldLine)

        // Painted red/white (or red/yellow) curb bands along left & right edges
        val curbRed = Paint().apply { color = Color.rgb(214, 38, 44) }
        val curbAlt = Paint().apply {
            color = if (env == EnvironmentType.DESERT_HIGHWAY) Color.rgb(248, 206, 56) else Color.rgb(238, 242, 248)
        }
        val curbSlices = 4
        val sliceH = h / curbSlices.toFloat()
        for (s in 0 until curbSlices) {
            val p = if (s % 2 == 0) curbRed else curbAlt
            canvas.drawRect(0f, s * sliceH, 20f, (s + 1) * sliceH, p)
            canvas.drawRect(w - 20f, s * sliceH, w.toFloat(), (s + 1) * sliceH, p)
        }

        return uploadBitmapToGL(bmp, repeat = true)
    }

    fun createSkyTexture(env: EnvironmentType, weather: WeatherType): Int {
        val w = 512
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val colors = when (weather) {
            WeatherType.DAY -> when (env) {
                EnvironmentType.NORTH_FOREST_FOG -> intArrayOf(
                    Color.rgb(62, 102, 128),
                    Color.rgb(122, 158, 178),
                    Color.rgb(184, 206, 212),
                )
                EnvironmentType.DESERT_HIGHWAY -> intArrayOf(
                    Color.rgb(26, 98, 198),
                    Color.rgb(92, 168, 232),
                    Color.rgb(238, 216, 176),
                )
                else -> intArrayOf(
                    Color.rgb(18, 78, 178),
                    Color.rgb(74, 152, 228),
                    Color.rgb(182, 220, 248),
                )
            }
            WeatherType.SUNSET -> intArrayOf(
                Color.rgb(28, 22, 68),
                Color.rgb(156, 56, 78),
                Color.rgb(248, 134, 54),
                Color.rgb(255, 208, 118),
            )
            WeatherType.NIGHT -> intArrayOf(
                Color.rgb(4, 8, 22),
                Color.rgb(10, 20, 48),
                Color.rgb(22, 38, 78),
            )
            WeatherType.RAINY -> intArrayOf(
                Color.rgb(26, 36, 52),
                Color.rgb(54, 68, 90),
                Color.rgb(84, 98, 120),
            )
        }

        val skyPaint = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), colors, null, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), skyPaint)

        // Stars & Moon at night
        if (weather == WeatherType.NIGHT) {
            val rng = Random(91)
            val starPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            for (i in 0 until 75) {
                val sx = rng.nextFloat() * w
                val sy = rng.nextFloat() * h * 0.68f
                val r = 0.8f + rng.nextFloat() * 1.5f
                starPaint.color = Color.argb(140 + rng.nextInt(115), 225, 238, 255)
                canvas.drawCircle(sx, sy, r, starPaint)
            }
            drawCelestialDisc(canvas, w * 0.72f, h * 0.30f, 18f, Color.rgb(232, 240, 255), Color.argb(120, 140, 180, 255))
        }

        // Sun glow for Day & Sunset
        if (weather == WeatherType.DAY || weather == WeatherType.SUNSET) {
            val sunX = if (weather == WeatherType.SUNSET) w * 0.54f else w * 0.28f
            val sunY = if (weather == WeatherType.SUNSET) h * 0.74f else h * 0.34f
            val core = if (weather == WeatherType.SUNSET) Color.rgb(255, 232, 160) else Color.rgb(255, 252, 228)
            val halo = if (weather == WeatherType.SUNSET) Color.argb(180, 255, 130, 48) else Color.argb(135, 255, 230, 140)
            drawCelestialDisc(canvas, sunX, sunY, if (weather == WeatherType.SUNSET) 26f else 19f, core, halo)
        }

        // Soft painted clouds
        if (weather != WeatherType.NIGHT) {
            val cloudAlpha = when (weather) {
                WeatherType.RAINY -> 92
                WeatherType.SUNSET -> 88
                else -> 68
            }
            val cloudBase = when (weather) {
                WeatherType.SUNSET -> Color.argb(cloudAlpha, 255, 174, 128)
                WeatherType.RAINY -> Color.argb(cloudAlpha, 120, 136, 158)
                else -> Color.argb(cloudAlpha, 250, 253, 255)
            }
            val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cloudBase }
            val rng = Random(202)
            for (c in 0 until 14) {
                val cx = rng.nextFloat() * w
                val cy = h * (0.20f + rng.nextFloat() * 0.45f)
                val rx = 38f + rng.nextFloat() * 48f
                val ry = 10f + rng.nextFloat() * 14f
                canvas.drawOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), cloudPaint)
                canvas.drawOval(RectF(cx - rx * 0.55f, cy - ry * 1.6f, cx + rx * 0.45f, cy + ry * 0.4f), cloudPaint)
            }
        }

        return uploadBitmapToGL(bmp, repeat = false)
    }

    private fun drawCelestialDisc(canvas: Canvas, cx: Float, cy: Float, radius: Float, coreColor: Int, haloColor: Int) {
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, radius * 4.2f,
                intArrayOf(haloColor, Color.argb(0, Color.red(haloColor), Color.green(haloColor), Color.blue(haloColor))),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(cx, cy, radius * 4.2f, haloPaint)
        val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = coreColor }
        canvas.drawCircle(cx, cy, radius, corePaint)
    }

    fun createShadowTexture(): Int {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                size * 0.5f, size * 0.5f, size * 0.48f,
                intArrayOf(
                    Color.argb(210, 4, 6, 12),
                    Color.argb(145, 4, 6, 12),
                    Color.argb(0, 4, 6, 12),
                ),
                floatArrayOf(0f, 0.58f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        return uploadBitmapToGL(bmp, repeat = false)
    }

    fun createRadialGlowTexture(): Int {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                size * 0.5f, size * 0.5f, size * 0.49f,
                intArrayOf(
                    Color.argb(255, 255, 255, 255),
                    Color.argb(135, 255, 255, 255),
                    Color.argb(0, 255, 255, 255),
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        return uploadBitmapToGL(bmp, repeat = false)
    }

    private fun uploadBitmapToGL(bmp: Bitmap, repeat: Boolean): Int {
        val texIds = IntArray(1)
        GLES20.glGenTextures(1, texIds, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texIds[0])
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        val wrap = if (repeat) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        bmp.recycle()
        return texIds[0]
    }
}
