package com.example.game

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.opengl.GLES20
import android.opengl.GLUtils
import androidx.core.content.res.ResourcesCompat
import com.example.R

object PersianSignTexture {
    fun createHighwaySignTextures(context: Context, signTexts: List<String>): IntArray {
        val list = if (signTexts.isEmpty()) listOf("ایران • بزرگراه") else signTexts
        return IntArray(list.size) { index ->
            createHighwaySignTexture(
                context = context,
                signText = list[index],
                isWarningStyle = index == 3,
            )
        }
    }

    fun createHighwaySignTexture(
        context: Context,
        signText: String,
        isWarningStyle: Boolean = false,
    ): Int {
        val width = 640
        val height = 180
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val topColor = if (isWarningStyle) Color.rgb(18, 62, 128) else Color.rgb(10, 108, 62)
        val botColor = if (isWarningStyle) Color.rgb(10, 38, 86) else Color.rgb(7, 74, 42)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, height.toFloat(), topColor, botColor, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(RectF(4f, 4f, width - 4f, height - 4f), 18f, 18f, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isWarningStyle) Color.rgb(255, 208, 56) else Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawRoundRect(RectF(12f, 12f, width - 12f, height - 12f), 14f, 14f, borderPaint)

        val typeface = ResourcesCompat.getFont(context, R.font.vazirmatn)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 36f
            textAlign = Paint.Align.CENTER
            this.typeface = typeface
            isFakeBoldText = true
            setShadowLayer(4f, 0f, 2f, Color.argb(160, 0, 0, 0))
        }
        val fm = textPaint.fontMetrics
        val centerY = height * 0.48f - (fm.ascent + fm.descent) * 0.5f
        canvas.drawText(signText, width * 0.5f, centerY, textPaint)

        val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(255, 214, 64)
            textSize = 24f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        canvas.drawText("▼           ▼           ▼           ▼", width * 0.5f, height - 22f, arrowPaint)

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
