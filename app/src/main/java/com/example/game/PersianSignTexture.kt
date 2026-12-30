package com.example.game

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.opengl.GLES20
import android.opengl.GLUtils
import androidx.core.content.res.ResourcesCompat
import com.example.R

object PersianSignTexture {
    fun createHighwaySignTexture(context: Context, signText: String): Int {
        val width = 512
        val height = 160
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // Authentic Iranian green highway sign
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(12, 92, 54)
        }
        canvas.drawRoundRect(RectF(4f, 4f, width - 4f, height - 4f), 16f, 16f, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawRoundRect(RectF(10f, 10f, width - 10f, height - 10f), 12f, 12f, borderPaint)

        val typeface = ResourcesCompat.getFont(context, R.font.vazirmatn)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 42f
            textAlign = Paint.Align.CENTER
            this.typeface = typeface
            isFakeBoldText = true
        }
        val fm = textPaint.fontMetrics
        val centerY = height * 0.52f - (fm.ascent + fm.descent) * 0.5f
        canvas.drawText(signText, width * 0.5f, centerY, textPaint)

        // Subtle downward highway lane arrows
        val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 210, 60)
            textSize = 26f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("▼            ▼            ▼", width * 0.5f, height - 20f, arrowPaint)

        val texIds = IntArray(1)
        GLES20.glGenTextures(1, texIds, 0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texIds[0])
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        bmp.recycle()
        return texIds[0]
    }
}
