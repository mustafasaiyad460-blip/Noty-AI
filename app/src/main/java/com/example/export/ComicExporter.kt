package com.example.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.ComicPanel
import com.example.data.model.NarrationStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

data class ExportResult(
    val displayName: String,
    val shareUri: Uri,
    val savedToGallery: Boolean
)

object ComicExporter {

    suspend fun exportSinglePanel(
        context: Context,
        panel: ComicPanel,
        includeOverlays: Boolean,
        narrationStyle: NarrationStyle
    ): ExportResult = withContext(Dispatchers.IO) {
        val path = panel.localImagePath
            ?: throw IOException("Panel #${panel.number} has no generated image yet.")
        val source = BitmapFactory.decodeFile(path)
            ?: throw IOException("Unable to read image for Panel #${panel.number}.")

        val output = if (includeOverlays) {
            renderPanelWithOverlays(context, source, panel, narrationStyle, drawPanelBadge = false)
        } else {
            source.copy(Bitmap.Config.ARGB_8888, false)
        }
        val fileName = "comic_panel_${panel.number}_${System.currentTimeMillis()}.png"
        val result = persistAndShare(context, output, fileName)
        if (output !== source) output.recycle()
        source.recycle()
        result
    }

    suspend fun exportFullStrip(
        context: Context,
        title: String,
        panels: List<ComicPanel>,
        includeOverlays: Boolean,
        narrationStyle: NarrationStyle
    ): ExportResult = withContext(Dispatchers.IO) {
        val readyPanels = panels.filter {
            !it.localImagePath.isNullOrBlank() && File(it.localImagePath).exists()
        }
        if (readyPanels.isEmpty()) {
            throw IOException("Generate at least one panel image before exporting a strip.")
        }

        val targetWidth = 960
        val outerPad = 36
        val gutter = 28
        val headerHeight = 148
        val footerHeight = 64

        val renderedPanels = mutableListOf<Bitmap>()
        try {
            readyPanels.forEach { panel ->
                val raw = BitmapFactory.decodeFile(panel.localImagePath) ?: return@forEach
                val scaledH = ((targetWidth - outerPad * 2).toFloat() / raw.width.toFloat() * raw.height).toInt()
                    .coerceAtLeast(320)
                val scaled = Bitmap.createScaledBitmap(raw, targetWidth - outerPad * 2, scaledH, true)
                raw.recycle()
                val rendered = if (includeOverlays) {
                    renderPanelWithOverlays(context, scaled, panel, narrationStyle, drawPanelBadge = true)
                } else {
                    renderPanelFrameOnly(context, scaled, panel.number)
                }
                scaled.recycle()
                renderedPanels.add(rendered)
            }

            if (renderedPanels.isEmpty()) {
                throw IOException("Could not decode panel images for export.")
            }

            val contentHeight = renderedPanels.sumOf { it.height } + gutter * (renderedPanels.size - 1)
            val totalHeight = headerHeight + contentHeight + footerHeight
            val strip = Bitmap.createBitmap(targetWidth, totalHeight, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(strip)

            // Dark comic page background
            canvas.drawColor(Color.parseColor("#0E0F14"))

            val titleTypeface = ResourcesCompat.getFont(context, R.font.bangers) ?: Typeface.DEFAULT_BOLD
            val bodyTypeface = ResourcesCompat.getFont(context, R.font.inter) ?: Typeface.DEFAULT

            // Title banner
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F5A623")
                textSize = 62f
                typeface = titleTypeface
                textAlign = Paint.Align.CENTER
                letterSpacing = 0.06f
            }
            val cleanTitle = title.trim().ifBlank { "COMIC STUDIO" }.uppercase()
            canvas.drawText(cleanTitle, targetWidth / 2f, 82f, titlePaint)

            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#A6AFC3")
                textSize = 24f
                typeface = bodyTypeface
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("${renderedPanels.size}-Panel Strip • Created with Comic Studio", targetWidth / 2f, 118f, subPaint)

            var currentY = headerHeight
            renderedPanels.forEach { panelBmp ->
                canvas.drawBitmap(panelBmp, outerPad.toFloat(), currentY.toFloat(), null)
                currentY += panelBmp.height + gutter
            }

            // Footer watermark
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#6F788E")
                textSize = 20f
                typeface = bodyTypeface
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("COMIC STUDIO • POWERED BY AI HORDE", targetWidth / 2f, totalHeight - 24f, footerPaint)

            val safeName = cleanTitle.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "comic" }
            val fileName = "${safeName}_strip_${System.currentTimeMillis()}.png"
            val result = persistAndShare(context, strip, fileName)
            strip.recycle()
            result
        } finally {
            renderedPanels.forEach { if (!it.isRecycled) it.recycle() }
        }
    }

    private fun renderPanelFrameOnly(context: Context, image: Bitmap, panelNumber: Int): Bitmap {
        val result = image.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(result)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111216")
            style = Paint.Style.STROKE
            strokeWidth = 10f
        }
        canvas.drawRect(5f, 5f, result.width - 5f, result.height - 5f, borderPaint)
        drawPanelNumberBadge(context, canvas, panelNumber)
        return result
    }

    private fun renderPanelWithOverlays(
        context: Context,
        image: Bitmap,
        panel: ComicPanel,
        narrationStyle: NarrationStyle,
        drawPanelBadge: Boolean
    ): Bitmap {
        val result = image.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(result)
        val w = result.width
        val h = result.height
        val pad = (w * 0.04f).coerceAtLeast(18f)

        val comicTypeface = ResourcesCompat.getFont(context, R.font.comic_neue) ?: Typeface.DEFAULT_BOLD
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111216")
            style = Paint.Style.STROKE
            strokeWidth = (w * 0.012f).coerceAtLeast(6f)
        }

        // Narration caption box at top
        if (panel.narration.isNotBlank()) {
            val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (narrationStyle == NarrationStyle.YELLOW) Color.parseColor("#111216") else Color.parseColor("#F5F6FA")
                textSize = (w * 0.036f).coerceIn(18f, 34f)
                typeface = Typeface.create(comicTypeface, Typeface.BOLD)
            }
            val maxBoxWidth = (w - pad * 2 - 28f).toInt().coerceAtLeast(100)
            val layout = buildStaticLayout(panel.narration.trim(), textPaint, maxBoxWidth)
            val boxW = (getMaxLineWidth(layout) + 32f).coerceAtMost(w - pad * 2)
            val boxH = layout.height + 22f
            val left = if (drawPanelBadge) pad + 62f else pad
            val rect = RectF(left, pad, (left + boxW).coerceAtMost(w - pad), pad + boxH)

            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (narrationStyle == NarrationStyle.YELLOW) Color.parseColor("#FDE047") else Color.parseColor("#E614161E")
                style = Paint.Style.FILL
            }
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (narrationStyle == NarrationStyle.YELLOW) Color.parseColor("#111216") else Color.parseColor("#F5A623")
                style = Paint.Style.STROKE
                strokeWidth = 4f
            }
            canvas.drawRoundRect(rect, 8f, 8f, fillPaint)
            canvas.drawRoundRect(rect, 8f, 8f, strokePaint)
            canvas.save()
            canvas.translate(rect.left + 16f, rect.top + 11f)
            layout.draw(canvas)
            canvas.restore()
        }

        // Speech bubble at bottom
        if (panel.dialogue.isNotBlank()) {
            val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111216")
                textSize = (w * 0.038f).coerceIn(19f, 36f)
                typeface = Typeface.create(comicTypeface, Typeface.BOLD)
            }
            val maxWidth = (w - pad * 2 - 48f).toInt().coerceAtLeast(100)
            val layout = buildStaticLayout(panel.dialogue.trim(), textPaint, maxWidth)
            val bubbleW = (getMaxLineWidth(layout) + 48f).coerceAtMost(w - pad * 2)
            val bubbleH = layout.height + 32f
            val bottom = h - pad - 14f
            val top = (bottom - bubbleH).coerceAtLeast(pad)
            val left = (w - bubbleW) / 2f
            val rect = RectF(left, top, left + bubbleW, top + bubbleH)

            val bubbleFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FFFDF7")
                style = Paint.Style.FILL
            }
            val bubbleStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111216")
                style = Paint.Style.STROKE
                strokeWidth = 5f
                strokeJoin = Paint.Join.ROUND
            }
            val cornerRadius = (bubbleH * 0.36f).coerceAtMost(38f)

            // Draw bubble shadow
            val shadowRect = RectF(rect.left + 4f, rect.top + 5f, rect.right + 4f, rect.bottom + 5f)
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#66000000")
            }
            canvas.drawRoundRect(shadowRect, cornerRadius, cornerRadius, shadowPaint)

            // Draw bubble tail pointer
            val tailPath = Path().apply {
                moveTo(rect.centerX() - 18f, rect.bottom - 3f)
                lineTo(rect.centerX() - 28f, rect.bottom + 18f)
                lineTo(rect.centerX() + 6f, rect.bottom - 3f)
                close()
            }
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, bubbleFill)
            canvas.drawPath(tailPath, bubbleFill)
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, bubbleStroke)
            canvas.drawPath(tailPath, bubbleStroke)
            // Cover interior seam of tail
            val coverLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FFFDF7")
                strokeWidth = 6f
            }
            canvas.drawLine(rect.centerX() - 15f, rect.bottom - 2f, rect.centerX() + 3f, rect.bottom - 2f, coverLine)

            canvas.save()
            canvas.translate(rect.left + 24f, rect.top + 16f)
            layout.draw(canvas)
            canvas.restore()
        }

        // Outer comic ink border
        val half = borderPaint.strokeWidth / 2f
        canvas.drawRect(half, half, w - half, h - half, borderPaint)

        if (drawPanelBadge) {
            drawPanelNumberBadge(context, canvas, panel.number)
        }
        return result
    }

    private fun drawPanelNumberBadge(context: Context, canvas: Canvas, number: Int) {
        val badgeRect = RectF(16f, 16f, 68f, 56f)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F5A623") }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111216")
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawRoundRect(badgeRect, 8f, 8f, fill)
        canvas.drawRoundRect(badgeRect, 8f, 8f, stroke)

        val typeface = ResourcesCompat.getFont(context, R.font.bangers) ?: Typeface.DEFAULT_BOLD
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#111216")
            textSize = 28f
            this.typeface = typeface
            textAlign = Paint.Align.CENTER
        }
        val bounds = Rect()
        val label = number.toString()
        textPaint.getTextBounds(label, 0, label.length, bounds)
        canvas.drawText(label, badgeRect.centerX(), badgeRect.centerY() + bounds.height() / 2f, textPaint)
    }

    private fun buildStaticLayout(text: String, paint: TextPaint, width: Int): StaticLayout {
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
            .build()
    }

    private fun getMaxLineWidth(layout: StaticLayout): Float {
        var max = 0f
        for (i in 0 until layout.lineCount) {
            max = maxOf(max, layout.getLineWidth(i))
        }
        return max
    }

    private fun persistAndShare(context: Context, bitmap: Bitmap, fileName: String): ExportResult {
        // Save to cache for FileProvider sharing
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val shareFile = File(exportDir, fileName)
        FileOutputStream(shareFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val shareUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            shareFile
        )

        // Also save to Gallery via MediaStore
        val savedToGallery = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/ComicStudio")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@runCatching false
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                true
            } else {
                val picDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "ComicStudio"
                ).apply { mkdirs() }
                val outFile = File(picDir, fileName)
                FileOutputStream(outFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                true
            }
        }.getOrDefault(false)

        return ExportResult(
            displayName = fileName,
            shareUri = shareUri,
            savedToGallery = savedToGallery
        )
    }

    fun launchShareIntent(context: Context, uri: Uri, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share Comic")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
