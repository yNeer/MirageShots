package com.mirageshots.app.data

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.mirageshots.app.ai.MirageAnalysisResult
import com.mirageshots.app.ai.MirageBox
import com.mirageshots.app.ai.MirageOcrLine
import com.mirageshots.app.ai.MirageVisionEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

class ScreenshotRepository(
    private val context: Context,
    private val dao: ScreenshotDao,
    private val engine: MirageVisionEngine
) {
    fun observeFolders(): Flow<List<FolderEntity>> = dao.observeFolders()
    fun observeAllScreenshots(): Flow<List<ScreenshotEntity>> = dao.observeAllScreenshots()
    fun observeScreenshotsInFolder(folderId: String): Flow<List<ScreenshotEntity>> =
        dao.observeScreenshotsInFolder(folderId)

    fun searchScreenshots(query: String): Flow<List<ScreenshotEntity>> =
        dao.searchScreenshots(query)

    suspend fun ensureDefaultFolders() {
        val defaults = listOf(
            FolderEntity("receipts", "Receipts & Pay", "Bills, UPI & orders", "receipt", 0xFF34C759, true, 1),
            FolderEntity("code", "Code & Terminal", "Snippets, logs & Git", "terminal", 0xFF5E5CE6, true, 2),
            FolderEntity("chats", "Chats & Social", "Messages & threads", "chat", 0xFF007AFF, true, 3),
            FolderEntity("design", "Design & UI", "Screens & inspiration", "palette", 0xFFFF2D55, true, 4),
            FolderEntity("travel", "Tickets & Travel", "Passes & itineraries", "flight", 0xFFFF9500, true, 5),
            FolderEntity("notes", "Saved & Notes", "Articles & misc", "bookmark", 0xFFAF52DE, true, 6)
        )
        dao.insertFolders(defaults)
    }

    suspend fun createCustomFolder(name: String, subtitle: String, accentHex: Long) {
        val id = name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
            .ifEmpty { "folder_${System.currentTimeMillis()}" }
        dao.upsertFolder(
            FolderEntity(
                id = id,
                name = name,
                subtitle = subtitle.ifBlank { "Custom card folder" },
                iconName = "folder",
                accentHex = accentHex,
                isSmartFolder = false,
                sortOrder = 50
            )
        )
    }

    suspend fun moveToFolder(screenshotId: String, folderId: String) {
        dao.moveToFolder(screenshotId, folderId)
    }

    suspend fun toggleStar(screenshotId: String, currentStarred: Boolean) {
        dao.setStarred(screenshotId, !currentStarred)
    }

    suspend fun deleteScreenshot(screenshotId: String) {
        dao.deleteById(screenshotId)
    }

    suspend fun syncMediaStoreScreenshots(onProgress: (Int, Int) -> Unit = { _, _ -> }): Int =
        withContext(Dispatchers.IO) {
            ensureDefaultFolders()
            engine.initialize()

            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }

            val projection = arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.DATE_ADDED,
                MediaStore.Images.Media.WIDTH,
                MediaStore.Images.Media.HEIGHT
            )

            val selection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?"
            } else {
                "${MediaStore.Images.Media.DATA} LIKE ?"
            }
            val selectionArgs = arrayOf("%Screenshots%")

            var newlyIndexed = 0
            runCatching {
                context.contentResolver.query(
                    collection,
                    projection,
                    selection,
                    selectionArgs,
                    "${MediaStore.Images.Media.DATE_ADDED} DESC"
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                    val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                    val wCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
                    val hCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)

                    val total = cursor.count.coerceAtMost(60)
                    var processed = 0

                    while (cursor.moveToNext() && processed < total) {
                        processed++
                        onProgress(processed, total)
                        val mediaId = cursor.getLong(idCol)
                        val rowId = "ms_$mediaId"
                        if (dao.exists(rowId)) continue

                        val contentUri = ContentUris.withAppendedId(collection, mediaId)
                        val displayName = cursor.getString(nameCol) ?: "Screenshot_$mediaId.png"
                        val dateAddedMs = cursor.getLong(dateCol) * 1000L
                        val width = cursor.getInt(wCol).coerceAtLeast(1080)
                        val height = cursor.getInt(hCol).coerceAtLeast(2400)

                        val bitmap = decodeSampledBitmap(contentUri) ?: continue
                        val analysis = engine.analyzeScreenshot(bitmap, displayName)
                        dao.upsertScreenshot(
                            toEntity(
                                id = rowId,
                                uriString = contentUri.toString(),
                                displayName = displayName,
                                capturedAtMillis = dateAddedMs,
                                width = width,
                                height = height,
                                result = analysis
                            )
                        )
                        newlyIndexed++
                    }
                }
            }
            newlyIndexed
        }

    /**
     * Generates realistic sample screenshots in app-private storage if the user hasn't
     * granted storage access yet or has zero screenshots on an emulator.
     */
    suspend fun seedDemoScreenshotsIfEmpty() = withContext(Dispatchers.IO) {
        ensureDefaultFolders()
        engine.initialize()

        val demoDir = File(context.filesDir, "demo_shots").apply { mkdirs() }
        val specs = listOf(
            DemoSpec("demo_receipt_1", "Screenshot_UPI_Receipt_BlueTokai.png", "Payment Successful", "₹1,450.00 · Blue Tokai", 0xFF0E2A1F, 0xFF1F7A4C, "receipts"),
            DemoSpec("demo_receipt_2", "Screenshot_Order_Invoice_Store.png", "Order #8841 Confirmed", "Apple Care · ₹12,900", 0xFF141E30, 0xFF243B55, "receipts"),
            DemoSpec("demo_code_1", "Screenshot_Kotlin_Mirage_Code.png", "fun MirageCardFolder()", "cactus_load(\"mirage.cact\")", 0xFF11131C, 0xFF282C44, "code"),
            DemoSpec("demo_code_2", "Screenshot_Terminal_Build_Log.png", "BUILD SUCCESSFUL", "74 ms NPU · 22 MB VLM", 0xFF0D1117, 0xFF1F2937, "code"),
            DemoSpec("demo_chat_1", "Screenshot_Chat_Mirage_AI.png", "Mirage 22MB Vision", "74ms offline OCR & tags!", 0xFF0A192F, 0xFF1D4ED8, "chats"),
            DemoSpec("demo_design_1", "Screenshot_iOS_Card_UI_Design.png", "Glass Card Folders", "24dp Squircle · Spring UI", 0xFF2D0A2E, 0xFF9D174D, "design"),
            DemoSpec("demo_travel_1", "Screenshot_Flight_Boarding_Pass.png", "BLR → DEL · Gate A14", "Seat 12A · Boarding 06:45", 0xFF2B1B0E, 0xFFD97706, "travel"),
            DemoSpec("demo_note_1", "Screenshot_Notes_Visual_Index.png", "On-Device Privacy", "100% Local Visual Index", 0xFF1E1035, 0xFF6D28D9, "notes")
        )

        val now = System.currentTimeMillis()
        for ((index, spec) in specs.withIndex()) {
            if (dao.exists(spec.id)) continue
            val file = File(demoDir, "${spec.id}.png")
            if (!file.exists()) {
                val bmp = renderDemoScreenshotBitmap(spec)
                FileOutputStream(file).use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 92, out)
                }
            }
            val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: continue
            val analysis = engine.analyzeScreenshot(bmp, spec.filename)
            dao.upsertScreenshot(
                toEntity(
                    id = spec.id,
                    uriString = Uri.fromFile(file).toString(),
                    displayName = spec.filename,
                    capturedAtMillis = now - (index * 3_600_000L),
                    width = bmp.width,
                    height = bmp.height,
                    result = analysis
                )
            )
        }
    }

    private fun decodeSampledBitmap(uri: Uri): Bitmap? {
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
            var sample = 1
            while (opts.outWidth / sample > 640 || opts.outHeight / sample > 1280) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            }
        }.getOrNull()
    }

    private fun toEntity(
        id: String,
        uriString: String,
        displayName: String,
        capturedAtMillis: Long,
        width: Int,
        height: Int,
        result: MirageAnalysisResult
    ): ScreenshotEntity {
        val ocrJson = JSONArray().apply {
            result.ocrLines.forEach { line ->
                put(JSONObject().apply {
                    put("text", line.text)
                    put("x1", line.x1)
                    put("y1", line.y1)
                    put("x2", line.x2)
                    put("y2", line.y2)
                    put("conf", line.confidence.toDouble())
                })
            }
        }.toString()

        val objectsJson = JSONArray().apply {
            result.objects.forEach { box ->
                put(JSONObject().apply {
                    put("label", box.label)
                    put("x1", box.x1)
                    put("y1", box.y1)
                    put("x2", box.x2)
                    put("y2", box.y2)
                    put("conf", box.confidence.toDouble())
                    put("attrs", JSONArray(box.attributes))
                })
            }
        }.toString()

        val relsJson = JSONArray(result.relationships).toString()

        return ScreenshotEntity(
            id = id,
            uriString = uriString,
            displayName = displayName,
            folderId = result.predictedCategory,
            capturedAtMillis = capturedAtMillis,
            width = width,
            height = height,
            aiDescription = result.description,
            ocrText = result.fullOcrText,
            ocrLinesJson = ocrJson,
            objectsJson = objectsJson,
            relationshipsJson = relsJson,
            categoryConfidence = result.categoryConfidence,
            inferenceTimeMs = result.inferenceTimeMs,
            backendLabel = result.backendLabel
        )
    }

    private data class DemoSpec(
        val id: String,
        val filename: String,
        val headline: String,
        val subline: String,
        val startColor: Long,
        val endColor: Long,
        val category: String
    )

    private fun renderDemoScreenshotBitmap(spec: DemoSpec): Bitmap {
        val w = 540
        val h = 960
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                spec.startColor.toInt(), spec.endColor.toInt(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Frosted inner card
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(46, 255, 255, 255)
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.argb(75, 255, 255, 255)
        }
        val cardRect = RectF(42f, 150f, w - 42f, 470f)
        canvas.drawRoundRect(cardRect, 36f, 36f, cardPaint)
        canvas.drawRoundRect(cardRect, 36f, 36f, borderPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 38f
            isFakeBoldText = true
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 235, 240, 255)
            textSize = 26f
        }
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(65, 255, 255, 255)
        }
        canvas.drawRoundRect(RectF(72f, 185f, 240f, 230f), 22f, 22f, pillPaint)

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            isFakeBoldText = true
        }
        canvas.drawText(spec.category.uppercase(), 96f, 215f, badgePaint)
        canvas.drawText(spec.headline, 72f, 300f, titlePaint)
        canvas.drawText(spec.subline, 72f, 355f, subPaint)

        // Secondary bottom card
        val bottomRect = RectF(42f, 520f, w - 42f, 830f)
        canvas.drawRoundRect(bottomRect, 36f, 36f, cardPaint)
        canvas.drawRoundRect(bottomRect, 36f, 36f, borderPaint)
        canvas.drawText("Mirage 22MB · On-Device", 72f, 595f, subPaint)

        return bmp
    }

    companion object {
        fun parseObjects(objectsJson: String): List<MirageBox> {
            val result = mutableListOf<MirageBox>()
            val arr = runCatching { JSONArray(objectsJson) }.getOrNull() ?: return result
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val attrs = mutableListOf<String>()
                val attrArr = obj.optJSONArray("attrs")
                if (attrArr != null) {
                    for (j in 0 until attrArr.length()) attrs += attrArr.optString(j)
                }
                result += MirageBox(
                    x1 = obj.optInt("x1"),
                    y1 = obj.optInt("y1"),
                    x2 = obj.optInt("x2"),
                    y2 = obj.optInt("y2"),
                    label = obj.optString("label"),
                    confidence = obj.optDouble("conf", 0.8).toFloat(),
                    attributes = attrs
                )
            }
            return result
        }

        fun parseOcrLines(ocrLinesJson: String): List<MirageOcrLine> {
            val result = mutableListOf<MirageOcrLine>()
            val arr = runCatching { JSONArray(ocrLinesJson) }.getOrNull() ?: return result
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                result += MirageOcrLine(
                    text = obj.optString("text"),
                    x1 = obj.optInt("x1"),
                    y1 = obj.optInt("y1"),
                    x2 = obj.optInt("x2"),
                    y2 = obj.optInt("y2"),
                    confidence = obj.optDouble("conf", 0.8).toFloat()
                )
            }
            return result
        }
    }
}
