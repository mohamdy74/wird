package com.wird.quran.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/**
 * Generates a clean, serene, watermark-free vertical image of an ayah + surah reference.
 */
object AyahShareImageGenerator {
    fun renderAyahBitmap(ayahText: String, surahNameAr: String, ayahNumber: Int): Bitmap {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Warm parchment background
        canvas.drawColor(Color.parseColor("#FAF7F2"))

        // Delicate emerald & antique gold frame
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#165A43")
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawRoundRect(RectF(56f, 56f, width - 56f, height - 56f), 36f, 36f, borderPaint)

        val innerGoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B48A3E")
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRoundRect(RectF(74f, 74f, width - 74f, height - 74f), 28f, 28f, innerGoldPaint)

        // Ayah text centered
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1C211E")
            textSize = 54f
            typeface = Typeface.SERIF
        }
        val contentWidth = width - 220
        val layout = StaticLayout.Builder.obtain(ayahText, 0, ayahText.length, textPaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(16f, 1.35f)
            .build()

        canvas.save()
        val textTop = ((height - layout.height) / 2f) - 40f
        canvas.translate(110f, textTop.coerceAtLeast(180f))
        layout.draw(canvas)
        canvas.restore()

        // Surah & Ayah reference at bottom
        val refPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#165A43")
            textSize = 36f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("سورة $surahNameAr • آية $ayahNumber", width / 2f, height - 150f, refPaint)

        return bitmap
    }

    fun shareAyahAsText(context: Context, ayahText: String, surahNameAr: String, ayahNumber: Int) {
        val shareText = "﴿$ayahText﴾\n— سورة $surahNameAr، آية $ayahNumber"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة الآية"))
    }
}
