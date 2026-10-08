package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.model.VisualPostType
import java.io.File
import java.io.FileOutputStream

object ImageShareUtil {

    fun generateVisualBitmap(
        context: Context,
        visualType: VisualPostType,
        title: String,
        watermark: String,
        profileType: String
    ): Bitmap {
        val width = 1080
        val height = 1080
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Background Gradient
        val bgPaint = Paint().apply { isAntiAlias = true }
        val shader = when (visualType) {
            VisualPostType.FLOWCHART -> LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                Color.rgb(4, 47, 46), Color.rgb(15, 23, 42), Shader.TileMode.CLAMP
            )
            VisualPostType.GRAPH -> LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                Color.rgb(15, 23, 42), Color.rgb(30, 41, 59), Shader.TileMode.CLAMP
            )
            VisualPostType.ROADMAP -> LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                Color.rgb(46, 16, 101), Color.rgb(15, 23, 42), Shader.TileMode.CLAMP
            )
            VisualPostType.INFOGRAPHIC -> LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                Color.rgb(6, 78, 59), Color.rgb(6, 40, 32), Shader.TileMode.CLAMP
            )
            VisualPostType.CHEATSHEET -> LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                Color.rgb(15, 23, 42), Color.rgb(30, 41, 59), Shader.TileMode.CLAMP
            )
        }
        bgPaint.setShader(shader)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Outer Border
        val borderPaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.STROKE
            strokeWidth = 4f
            color = Color.rgb(51, 65, 85)
        }
        canvas.drawRoundRect(RectF(30f, 30f, width - 30f, height - 30f), 32f, 32f, borderPaint)

        // Main Title (Multi-line word wrapped & auto-fitted so it never goes off screen)
        val lastTitleY = drawWrappedTitle(
            canvas = canvas,
            title = title,
            x = 70f,
            maxWidth = width - 140f, // 940px maximum printable width
            maxLines = 3
        )

        // Draw Content Area Box (Adaptive top position based on title height)
        val contentBoxTop = (lastTitleY + 25f).coerceAtLeast(175f).coerceAtMost(240f)
        val contentBoxPaint = Paint().apply {
            isAntiAlias = true
            color = Color.argb(160, 15, 23, 42)
        }
        canvas.drawRoundRect(RectF(70f, contentBoxTop, width - 70f, height - 130f), 24f, 24f, contentBoxPaint)

        val itemTextPaint = Paint().apply {
            isAntiAlias = true
            color = Color.WHITE
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subTextPaint = Paint().apply {
            isAntiAlias = true
            color = Color.rgb(148, 163, 184)
            textSize = 26f
        }

        when (visualType) {
            VisualPostType.FLOWCHART -> {
                val steps = listOf(
                    Pair("1. Problem Discovery", "Identify core revenue & user bottlenecks"),
                    Pair("2. Full-Stack Architecture", "Next.js frontend + FastAPI + Postgres DB"),
                    Pair("3. Gemini AI Pipeline", "Fast structured model outputs with caching"),
                    Pair("4. Production & CI/CD", "Automated deployment, tests & user analytics")
                )
                steps.forEachIndexed { i, (stepTitle, sub) ->
                    val yTop = 300f + (i * 135f)
                    val nodePaint = Paint().apply {
                        isAntiAlias = true
                        color = Color.rgb(30, 41, 59)
                    }
                    canvas.drawRoundRect(RectF(100f, yTop, width - 100f, yTop + 105f), 16f, 16f, nodePaint)

                    val circlePaint = Paint().apply {
                        isAntiAlias = true
                        color = Color.rgb(2, 132, 199)
                    }
                    canvas.drawCircle(150f, yTop + 52f, 32f, circlePaint)

                    val numPaint = Paint().apply {
                        isAntiAlias = true
                        color = Color.WHITE
                        textSize = 28f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        textAlign = Paint.Align.CENTER
                    }
                    canvas.drawText("${i + 1}", 150f, yTop + 62f, numPaint)

                    canvas.drawText(stepTitle, 205f, yTop + 45f, itemTextPaint)
                    canvas.drawText(sub, 205f, yTop + 85f, subTextPaint)
                }
            }
            VisualPostType.GRAPH -> {
                val bars = listOf(
                    Triple("Value-Based Retainers", 0.94f, "94% Retention"),
                    Triple("Speed with Modern Stacks", 0.86f, "+180% Velocity"),
                    Triple("Client Conversion Rate", 0.78f, "3.8x Higher"),
                    Triple("Legacy Hourly Billing", 0.32f, "32% Baseline")
                )
                bars.forEachIndexed { i, (label, pct, display) ->
                    val y = 320f + (i * 135f)
                    canvas.drawText(label, 110f, y, itemTextPaint)
                    val accentPaint = Paint().apply {
                        isAntiAlias = true
                        color = Color.rgb(56, 189, 248)
                        textSize = 32f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        textAlign = Paint.Align.RIGHT
                    }
                    canvas.drawText(display, width - 110f, y, accentPaint)

                    // Track
                    val trackPaint = Paint().apply {
                        isAntiAlias = true
                        color = Color.rgb(51, 65, 85)
                    }
                    canvas.drawRoundRect(RectF(110f, y + 20f, width - 110f, y + 55f), 18f, 18f, trackPaint)

                    // Filled Bar
                    val fillPaint = Paint().apply {
                        isAntiAlias = true
                        setShader(
                            LinearGradient(
                                110f, y + 20f, 110f + ((width - 220f) * pct), y + 55f,
                                Color.rgb(2, 132, 199), Color.rgb(56, 189, 248), Shader.TileMode.CLAMP
                            )
                        )
                    }
                    canvas.drawRoundRect(RectF(110f, y + 20f, 110f + ((width - 220f) * pct), y + 55f), 18f, 18f, fillPaint)
                }
            }
            VisualPostType.ROADMAP -> {
                val phases = listOf(
                    Triple("Phase 1: Foundations", "TypeScript Strict Mode, Async JS, DOM", "Mastered"),
                    Triple("Phase 2: Modern Frontend", "Next.js 15, React 19, Server Actions", "Active"),
                    Triple("Phase 3: Backend & DBs", "PostgreSQL, Supabase, Prisma ORM", "Next Up"),
                    Triple("Phase 4: AI & Vector DBs", "Gemini API, RAG Pipelines, Agents", "Goal")
                )
                phases.forEachIndexed { i, (phaseTitle, sub, badge) ->
                    val y = 310f + (i * 135f)
                    val circlePaint = Paint().apply {
                        isAntiAlias = true
                        color = if (i == 0) Color.rgb(16, 185, 129) else Color.rgb(14, 165, 233)
                    }
                    canvas.drawCircle(140f, y + 40f, 26f, circlePaint)

                    val numPaint = Paint().apply {
                        isAntiAlias = true
                        color = Color.WHITE
                        textSize = 24f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        textAlign = Paint.Align.CENTER
                    }
                    canvas.drawText("${i + 1}", 140f, y + 48f, numPaint)

                    canvas.drawText(phaseTitle, 190f, y + 35f, itemTextPaint)
                    canvas.drawText(sub, 190f, y + 75f, subTextPaint)
                }
            }
            VisualPostType.INFOGRAPHIC -> {
                val stats = listOf(
                    Pair("12 Days", "Average Full-Stack MVP Turnaround"),
                    Pair("4.8x", "Faster Client Feature Delivery with AI"),
                    Pair("94%", "Audience Satisfaction & Retention")
                )
                stats.forEachIndexed { i, (metric, label) ->
                    val xLeft = 100f + (i * 295f)
                    val cardPaint = Paint().apply {
                        isAntiAlias = true
                        color = Color.rgb(30, 41, 59)
                    }
                    canvas.drawRoundRect(RectF(xLeft, 340f, xLeft + 280f, 620f), 20f, 20f, cardPaint)

                    val metricPaint = Paint().apply {
                        isAntiAlias = true
                        color = Color.rgb(52, 211, 153)
                        textSize = 54f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        textAlign = Paint.Align.CENTER
                    }
                    canvas.drawText(metric, xLeft + 140f, 440f, metricPaint)

                    val labelPaint = Paint().apply {
                        isAntiAlias = true
                        color = Color.rgb(148, 163, 184)
                        textSize = 24f
                        textAlign = Paint.Align.CENTER
                    }
                    canvas.drawText(label.take(20), xLeft + 140f, 520f, labelPaint)
                }

                // Callout banner
                val calloutPaint = Paint().apply {
                    isAntiAlias = true
                    color = Color.rgb(6, 78, 59)
                }
                canvas.drawRoundRect(RectF(100f, 680f, width - 100f, 850f), 16f, 16f, calloutPaint)

                val bannerText = Paint().apply {
                    isAntiAlias = true
                    color = Color.rgb(167, 243, 208)
                    textSize = 28f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawText("💡 High-Velocity Delivery: 100% of top creators & devs", 130f, 745f, bannerText)
                canvas.drawText("focus on clear outcomes and real projects rather than theory.", 130f, 795f, bannerText)
            }
            VisualPostType.CHEATSHEET -> {
                val rules = listOf(
                    Pair("✅ Modern Next.js App Router", "❌ Over-engineered microfrontends"),
                    Pair("✅ Clear practical project tutorials", "❌ Endless theory without code"),
                    Pair("✅ Gemini API structured output", "❌ Unvalidated hallucinating prompts"),
                    Pair("✅ Automated CI/CD deployments", "❌ Manual Friday night FTP deploys")
                )
                rules.forEachIndexed { i, (doItem, dontItem) ->
                    val y = 300f + (i * 135f)

                    val doBox = Paint().apply { isAntiAlias = true; color = Color.argb(120, 6, 78, 59) }
                    canvas.drawRoundRect(RectF(100f, y, 520f, y + 105f), 12f, 12f, doBox)

                    val doPaint = Paint().apply {
                        isAntiAlias = true
                        color = Color.rgb(167, 243, 208)
                        textSize = 26f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    canvas.drawText(doItem, 115f, y + 60f, doPaint)

                    val dontBox = Paint().apply { isAntiAlias = true; color = Color.argb(120, 127, 29, 29) }
                    canvas.drawRoundRect(RectF(560f, y, width - 100f, y + 105f), 12f, 12f, dontBox)

                    val dontPaint = Paint().apply {
                        isAntiAlias = true
                        color = Color.rgb(254, 202, 202)
                        textSize = 26f
                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    }
                    canvas.drawText(dontItem, 575f, y + 60f, dontPaint)
                }
            }
        }

        // Bottom Footer Watermark
        val wmBoxPaint = Paint().apply {
            isAntiAlias = true
            color = Color.rgb(30, 41, 59)
        }
        canvas.drawRoundRect(RectF(width - 440f, height - 120f, width - 70f, height - 60f), 14f, 14f, wmBoxPaint)

        val wmPaint = Paint().apply {
            isAntiAlias = true
            color = Color.WHITE
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val wmText = watermark.ifBlank { "@MyProfile" }
        canvas.drawText("💎 $wmText", width - 410f, height - 80f, wmPaint)

        return bitmap
    }

    fun saveImageToGallery(
        context: Context,
        visualType: VisualPostType,
        title: String,
        watermark: String,
        profileType: String
    ) {
        try {
            val bitmap = generateVisualBitmap(context, visualType, title, watermark, profileType)
            val filename = "SocialPost_${System.currentTimeMillis()}.png"
            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/LinkedInPostMaker")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)

            if (uri != null) {
                resolver.openOutputStream(uri)?.use { outputStream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentValues.clear()
                    contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, contentValues, null, null)
                }
                Toast.makeText(context, "💾 Image successfully saved to device Gallery / Photos!", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(context, "Failed to create image entry in gallery.", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Error saving image: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun sharePostWithImage(
        context: Context,
        postText: String,
        visualType: VisualPostType,
        title: String,
        watermark: String,
        profileType: String
    ) {
        try {
            val bitmap = generateVisualBitmap(context, visualType, title, watermark, profileType)
            val cachePath = File(context.cacheDir, "shared_images")
            if (!cachePath.exists()) cachePath.mkdirs()

            val imageFile = File(cachePath, "post_${System.currentTimeMillis()}.png")
            val stream = FileOutputStream(imageFile)
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            stream.close()

            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                imageFile
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_TEXT, postText)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(shareIntent, "Ready to Post to LinkedIn, Instagram or Facebook")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Error sharing post image: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun copyToClipboard(context: Context, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("Post Content", text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, "📋 Post copied! Ready to paste into LinkedIn/IG/FB.", Toast.LENGTH_SHORT).show()
    }

    private fun drawWrappedTitle(
        canvas: Canvas,
        title: String,
        x: Float,
        maxWidth: Float,
        maxLines: Int = 3
    ): Float {
        val cleanTitle = title.ifBlank { "Modern Web & AI Architecture" }.trim()

        // Adaptive typography sizing: scales down if the title has many characters
        val targetSize = when {
            cleanTitle.length > 80 -> 34f
            cleanTitle.length > 50 -> 38f
            cleanTitle.length > 28 -> 42f
            else -> 46f
        }

        val titlePaint = Paint().apply {
            isAntiAlias = true
            color = Color.WHITE
            textSize = targetSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val words = cleanTitle.split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        var currentLine = ""

        for (word in words) {
            val candidate = if (currentLine.isEmpty()) word else "$currentLine $word"
            if (titlePaint.measureText(candidate) <= maxWidth) {
                currentLine = candidate
            } else {
                if (currentLine.isNotEmpty()) {
                    lines.add(currentLine)
                    currentLine = word
                } else {
                    // Extremely long single word: truncate it safely so it never crosses the margin
                    var subWord = word
                    while (subWord.isNotEmpty() && titlePaint.measureText("$subWord...") > maxWidth) {
                        subWord = subWord.dropLast(1)
                    }
                    lines.add(if (subWord.isNotEmpty()) "$subWord..." else word)
                    currentLine = ""
                }
            }
        }
        if (currentLine.isNotEmpty()) {
            lines.add(currentLine)
        }

        // Limit to maxLines and add ellipsis if needed so it never invades the diagram space
        val displayLines = if (lines.size > maxLines) {
            val trimmed = lines.take(maxLines).toMutableList()
            var last = trimmed.last()
            while (last.isNotEmpty() && titlePaint.measureText("$last...") > maxWidth) {
                last = last.dropLast(1).trimEnd()
            }
            trimmed[trimmed.size - 1] = "$last..."
            trimmed
        } else {
            lines
        }

        val lineHeight = targetSize * 1.28f
        val startY = when (displayLines.size) {
            1 -> 125f
            2 -> 100f
            else -> 85f
        }

        var currentY = startY
        for (line in displayLines) {
            canvas.drawText(line, x, currentY, titlePaint)
            currentY += lineHeight
        }

        return currentY
    }
}
