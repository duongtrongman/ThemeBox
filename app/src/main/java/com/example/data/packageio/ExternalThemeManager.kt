package com.example.data.packageio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import android.provider.OpenableColumns
import com.example.R
import com.example.data.model.ClockStyle
import com.example.data.model.IconShape
import com.example.data.model.ThemePack
import com.example.data.model.ThemeSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.FileInputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class ExternalThemeManager(private val context: Context) {

    fun resolveBundledDrawableRes(key: String?): Int? = when (key) {
        "aurora" -> R.drawable.img_theme_aurora_1797165867470
        "sakura" -> R.drawable.img_theme_sakura_1797165867629
        "cyber" -> R.drawable.img_theme_cyber_1797165867497
        "terracotta" -> R.drawable.img_theme_terracotta_1797165869062
        else -> null
    }

    suspend fun importExternalTheme(uri: Uri): Result<ThemePack> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = queryDisplayName(uri) ?: "external_theme_${System.currentTimeMillis()}"
            val mime = context.contentResolver.getType(uri).orEmpty().lowercase(Locale.ROOT)
            val lowerName = fileName.lowercase(Locale.ROOT)
            val themeId = "ext_${UUID.randomUUID().toString().take(8)}"
            val themeDir = File(context.filesDir, "themes/$themeId").apply { mkdirs() }

            when {
                lowerName.endsWith(".mtz") -> importMtzTheme(themeId, themeDir, fileName, uri)

                lowerName.endsWith(".json") || mime.contains("json") -> {
                    val jsonText = context.contentResolver.openInputStream(uri)?.use {
                        it.bufferedReader().readText()
                    } ?: error("Không thể đọc nội dung tệp JSON.")
                    parseJsonTheme(
                        themeId = themeId,
                        themeDir = themeDir,
                        fallbackName = fileName.substringBeforeLast('.'),
                        jsonText = jsonText,
                        packageSize = jsonText.toByteArray().size.toLong()
                    )
                }

                lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg") ||
                    lowerName.endsWith(".png") || lowerName.endsWith(".webp") ||
                    mime.startsWith("image/") -> {
                    importImageAsTheme(themeId, themeDir, fileName, uri)
                }

                else -> {
                    // Treat as zip-based external theme (.zip, .theme, .thmx, .mtz)
                    importZipTheme(themeId, themeDir, fileName, uri)
                }
            }
        }
    }

    /** Keeps the original MIUI package byte-for-byte; extracted assets are preview-only. */
    private fun importMtzTheme(
        themeId: String,
        themeDir: File,
        fileName: String,
        uri: Uri
    ): ThemePack {
        val safeFileName = fileName.replace('\\', '/').substringAfterLast('/')
            .replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "theme.mtz" }
        val original = File(themeDir, safeFileName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(original).use { output ->
                val buffer = ByteArray(8192)
                var total = 0L
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= 120L * 1024 * 1024) { "File MTZ lớn hơn giới hạn 120 MB." }
                    output.write(buffer, 0, count)
                }
            }
        } ?: error("Không thể đọc file MTZ.")

        var description = ""
        var previewFile: File? = null
        var totalUnpacked = 0L
        FileInputStream(original).use { fileInput ->
            ZipInputStream(BufferedInputStream(fileInput)).use { zis ->
                var entry = zis.nextEntry
                var count = 0
                while (entry != null && count < 600) {
                    count++
                    if (!entry.isDirectory) {
                        val name = entry.name.replace('\\', '/')
                        val lower = name.lowercase(Locale.ROOT)
                        if (lower.endsWith("description.xml") || lower == "theme.xml") {
                            val bytes = readBoundedBytes(zis, 512 * 1024)
                            description = bytes.toString(Charsets.UTF_8)
                            totalUnpacked += bytes.size
                        } else if (isImageExtension(lower) &&
                            (lower.contains("preview") || lower.contains("wallpaper") ||
                                lower.contains("lockscreen") || lower.contains("cover"))) {
                            val bytes = readBoundedBytes(zis, 12 * 1024 * 1024)
                            totalUnpacked += bytes.size
                            if (previewFile == null || lower.contains("preview")) {
                                val candidate = File(themeDir, "mtz_preview_${count}_${File(name).name}")
                                candidate.writeBytes(bytes)
                                val decoded = BitmapFactory.decodeFile(candidate.absolutePath)
                                if (decoded != null) {
                                    decoded.recycle()
                                    previewFile?.takeIf { it.name.startsWith("mtz_preview_") }?.delete()
                                    previewFile = candidate
                                } else candidate.delete()
                            }
                        } else {
                            // Drain entry safely without extracting executable or unknown content.
                            val scratch = ByteArray(8192)
                            while (zis.read(scratch) >= 0) { /* skip unknown MTZ resource */ }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }

        val title = Regex("<title>\\s*(.*?)\\s*</title>", RegexOption.IGNORE_CASE)
            .find(description)?.groupValues?.getOrNull(1)?.replace(Regex("&amp;"), "&")
        val author = Regex("<author>\\s*(.*?)\\s*</author>", RegexOption.IGNORE_CASE)
            .find(description)?.groupValues?.getOrNull(1)
        val version = Regex("<version>\\s*(.*?)\\s*</version>", RegexOption.IGNORE_CASE)
            .find(description)?.groupValues?.getOrNull(1)
        val palette = previewFile?.let { extractPaletteFromImageFile(it) }
        val dark = palette?.fourth ?: true
        val fallbackName = fileName.substringBeforeLast('.').ifBlank { "MIUI Theme" }
        val fallbackWallpaper = File(themeDir, "mtz_preview_placeholder.jpg")
        val wallpaper = previewFile ?: fallbackWallpaper.also {
            generateGradientWallpaperFile(it, "#5B4CF5", "#00C49A", "#10121C")
        }
        return ThemePack(
            id = themeId,
            name = title?.takeIf { it.isNotBlank() } ?: fallbackName,
            author = author?.takeIf { it.isNotBlank() } ?: "Tác giả trong MTZ",
            version = version?.takeIf { it.isNotBlank() } ?: "Không rõ",
            description = "Gói MIUI MTZ gốc được giữ nguyên. ThemeBox chỉ đọc thông tin và ảnh xem trước; hãy gửi file sang ứng dụng Themes để nhập và áp dụng.",
            category = "Theme MIUI",
            source = ThemeSource.EXTERNAL_MTZ,
            primaryHex = palette?.first ?: "#5B4CF5",
            secondaryHex = palette?.second ?: "#00C49A",
            accentHex = palette?.third ?: "#FF6B6B",
            surfaceHex = if (dark) "#10121C" else "#F8F7F4",
            isDark = dark,
            iconShape = IconShape.SQUIRCLE,
            clockStyle = ClockStyle.GLASS,
            homeWallpaperPath = wallpaper.absolutePath,
            lockWallpaperPath = wallpaper.absolutePath,
            originalMtzPath = original.absolutePath,
            packageSizeBytes = original.length().coerceAtLeast(totalUnpacked)
        )
    }

    private fun importZipTheme(
        themeId: String,
        themeDir: File,
        fileName: String,
        uri: Uri
    ): ThemePack {
        val canonicalRoot = themeDir.canonicalFile
        var manifestJson: String? = null
        var homeFile: File? = null
        var lockFile: File? = null
        val imageFiles = mutableListOf<File>()
        val iconsDir = File(themeDir, "icons").apply { mkdirs() }
        var iconCount = 0
        var totalSize = 0L

        val inputStream = context.contentResolver.openInputStream(uri)
            ?: error("Không thể mở tệp gói theme.")

        inputStream.use { raw ->
            ZipInputStream(BufferedInputStream(raw)).use { zis ->
                var entry = zis.nextEntry
                var entryCount = 0
                while (entry != null && entryCount < 250) {
                    entryCount++
                    if (!entry.isDirectory) {
                        val safeName = entry.name.replace('\\', '/')
                        val target = File(themeDir, safeName)
                        if (!target.canonicalFile.path.startsWith(canonicalRoot.path + File.separator)) {
                            throw SecurityException("Đường dẫn tệp không hợp lệ trong gói zip.")
                        }
                        target.parentFile?.mkdirs()
                        val bytes = readBoundedBytes(zis, maxBytes = 15 * 1024 * 1024)
                        totalSize += bytes.size

                        val entryLower = safeName.lowercase(Locale.ROOT)
                        when {
                            entryLower.endsWith("theme.json") || entryLower.endsWith("manifest.json") -> {
                                manifestJson = bytes.toString(Charsets.UTF_8)
                            }

                            isImageExtension(entryLower) -> {
                                if (entryLower.contains("icon/") || entryLower.contains("icons/")) {
                                    val iconTarget = File(iconsDir, File(safeName).name)
                                    iconTarget.writeBytes(bytes)
                                    iconCount++
                                } else {
                                    target.writeBytes(bytes)
                                    imageFiles.add(target)
                                    val base = File(safeName).nameWithoutExtension.lowercase(Locale.ROOT)
                                    when {
                                        base.contains("lock") -> lockFile = target
                                        base.contains("home") || base.contains("wall") || base.contains("bg") -> {
                                            if (homeFile == null) homeFile = target
                                        }
                                    }
                                }
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }

        if (homeFile == null && imageFiles.isNotEmpty()) {
            homeFile = imageFiles.first()
        }
        if (lockFile == null) {
            lockFile = imageFiles.getOrNull(1) ?: homeFile
        }

        if (manifestJson == null && homeFile == null && iconCount == 0) {
            themeDir.deleteRecursively()
            error("Gói tệp không chứa theme.json hoặc hình ảnh hợp lệ (.zip / .theme).")
        }

        val jsonObj = manifestJson?.let { runCatching { JSONObject(it) }.getOrNull() }
        val fallbackTitle = fileName.substringBeforeLast('.').ifBlank { "Theme Ngoài" }
        val extractedColors = homeFile?.let { extractPaletteFromImageFile(it) }

        val primary = normalizeHex(jsonObj?.optString("primaryColor"), extractedColors?.first ?: "#5B4CF5")
        val secondary = normalizeHex(jsonObj?.optString("secondaryColor"), extractedColors?.second ?: "#00C49A")
        val accent = normalizeHex(jsonObj?.optString("accentColor"), extractedColors?.third ?: "#FF6B6B")
        val isDark = jsonObj?.optBoolean("isDark", extractedColors?.fourth ?: true) ?: true
        val surface = normalizeHex(
            jsonObj?.optString("surfaceColor"),
            if (isDark) "#0F111A" else "#F8F7F4"
        )

        val finalHome = homeFile ?: File(themeDir, "wallpaper_generated.png").also { out ->
            generateGradientWallpaperFile(out, primary, secondary, surface)
        }

        return ThemePack(
            id = themeId,
            name = jsonObj?.optString("name")?.takeIf { it.isNotBlank() } ?: fallbackTitle,
            author = jsonObj?.optString("author")?.takeIf { it.isNotBlank() } ?: "Gói ngoài",
            version = jsonObj?.optString("version")?.takeIf { it.isNotBlank() } ?: "1.0",
            description = jsonObj?.optString("description")?.takeIf { it.isNotBlank() }
                ?: "Gói theme nhập từ tệp $fileName.",
            category = jsonObj?.optString("category")?.takeIf { it.isNotBlank() } ?: "Theme ngoài",
            source = ThemeSource.EXTERNAL_ZIP,
            primaryHex = primary,
            secondaryHex = secondary,
            accentHex = accent,
            surfaceHex = surface,
            isDark = isDark,
            iconShape = parseEnum(jsonObj?.optString("iconShape"), IconShape.SQUIRCLE),
            clockStyle = parseEnum(jsonObj?.optString("clockStyle"), ClockStyle.GLASS),
            homeWallpaperPath = finalHome.absolutePath,
            lockWallpaperPath = (lockFile ?: finalHome).absolutePath,
            customIconCount = iconCount,
            customIconsDir = if (iconCount > 0) iconsDir.absolutePath else null,
            packageSizeBytes = totalSize.coerceAtLeast(1024L)
        )
    }

    private fun parseJsonTheme(
        themeId: String,
        themeDir: File,
        fallbackName: String,
        jsonText: String,
        packageSize: Long
    ): ThemePack {
        val json = JSONObject(jsonText)
        val primary = normalizeHex(json.optString("primaryColor"), "#5B4CF5")
        val secondary = normalizeHex(json.optString("secondaryColor"), "#06B6D4")
        val accent = normalizeHex(json.optString("accentColor"), "#F43F5E")
        val isDark = json.optBoolean("isDark", true)
        val surface = normalizeHex(
            json.optString("surfaceColor"),
            if (isDark) "#0E1018" else "#F7F6F2"
        )

        val wallpaperFile = File(themeDir, "wallpaper_json.png")
        generateGradientWallpaperFile(wallpaperFile, primary, secondary, surface)

        return ThemePack(
            id = themeId,
            name = json.optString("name").takeIf { it.isNotBlank() } ?: fallbackName,
            author = json.optString("author").takeIf { it.isNotBlank() } ?: "Cộng đồng",
            version = json.optString("version").takeIf { it.isNotBlank() } ?: "1.0",
            description = json.optString("description").takeIf { it.isNotBlank() }
                ?: "Cấu hình bảng màu và giao diện nhập từ tệp JSON.",
            category = json.optString("category").takeIf { it.isNotBlank() } ?: "Cấu hình JSON",
            source = ThemeSource.EXTERNAL_JSON,
            primaryHex = primary,
            secondaryHex = secondary,
            accentHex = accent,
            surfaceHex = surface,
            isDark = isDark,
            iconShape = parseEnum(json.optString("iconShape"), IconShape.SQUIRCLE),
            clockStyle = parseEnum(json.optString("clockStyle"), ClockStyle.MINIMAL),
            homeWallpaperPath = wallpaperFile.absolutePath,
            lockWallpaperPath = wallpaperFile.absolutePath,
            customIconCount = 0,
            packageSizeBytes = packageSize.coerceAtLeast(512L)
        )
    }

    private fun importImageAsTheme(
        themeId: String,
        themeDir: File,
        fileName: String,
        uri: Uri
    ): ThemePack {
        val dest = File(themeDir, "wallpaper_home.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(dest).use { output -> input.copyTo(output) }
        } ?: error("Không thể đọc ảnh đã chọn.")

        val palette = extractPaletteFromImageFile(dest)
        val isDark = palette?.fourth ?: true
        return ThemePack(
            id = themeId,
            name = fileName.substringBeforeLast('.').ifBlank { "Theme Hình nền" },
            author = "Từ thư viện ảnh",
            version = "1.0",
            description = "Gói theme tự trích xuất bảng màu hài hòa từ hình nền ngoài.",
            category = "Ảnh ngoài",
            source = ThemeSource.EXTERNAL_ZIP,
            primaryHex = palette?.first ?: "#5B4CF5",
            secondaryHex = palette?.second ?: "#00C49A",
            accentHex = palette?.third ?: "#FF6B6B",
            surfaceHex = if (isDark) "#0E1018" else "#F7F6F2",
            isDark = isDark,
            iconShape = IconShape.SQUIRCLE,
            clockStyle = ClockStyle.GLASS,
            homeWallpaperPath = dest.absolutePath,
            lockWallpaperPath = dest.absolutePath,
            packageSizeBytes = dest.length()
        )
    }

    suspend fun createCustomTheme(
        name: String,
        author: String,
        primaryHex: String,
        secondaryHex: String,
        accentHex: String,
        isDark: Boolean,
        iconShape: IconShape,
        clockStyle: ClockStyle,
        pickedImageUri: Uri?
    ): Result<ThemePack> = withContext(Dispatchers.IO) {
        runCatching {
            val themeId = "custom_${UUID.randomUUID().toString().take(8)}"
            val themeDir = File(context.filesDir, "themes/$themeId").apply { mkdirs() }
            val surfaceHex = if (isDark) "#10121C" else "#F8F7F4"
            val wallpaperFile = File(themeDir, "wallpaper_home.jpg")

            if (pickedImageUri != null) {
                context.contentResolver.openInputStream(pickedImageUri)?.use { input ->
                    FileOutputStream(wallpaperFile).use { out -> input.copyTo(out) }
                } ?: generateGradientWallpaperFile(wallpaperFile, primaryHex, secondaryHex, surfaceHex)
            } else {
                generateGradientWallpaperFile(wallpaperFile, primaryHex, secondaryHex, surfaceHex)
            }

            ThemePack(
                id = themeId,
                name = name.trim().ifBlank { "Theme của tôi" },
                author = author.trim().ifBlank { "Người dùng" },
                version = "1.0",
                description = "Gói theme cá nhân hóa với phong cách ${iconShape.labelVi} & đồng hồ ${clockStyle.labelVi}.",
                category = "Tự thiết kế",
                source = ThemeSource.CUSTOM_USER,
                primaryHex = primaryHex,
                secondaryHex = secondaryHex,
                accentHex = accentHex,
                surfaceHex = surfaceHex,
                isDark = isDark,
                iconShape = iconShape,
                clockStyle = clockStyle,
                homeWallpaperPath = wallpaperFile.absolutePath,
                lockWallpaperPath = wallpaperFile.absolutePath,
                customIconCount = 8,
                packageSizeBytes = wallpaperFile.length().coerceAtLeast(2048L)
            )
        }
    }

    suspend fun exportThemeToUri(theme: ThemePack, destinationUri: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                    writeThemeZip(theme, out)
                } ?: error("Không thể ghi tệp xuất.")
            }
        }

    suspend fun exportThemeToCacheFile(theme: ThemePack): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
                val safeFileName = theme.name.lowercase(Locale.ROOT)
                    .replace(Regex("[^a-z0-9]+"), "_")
                    .trim('_')
                    .ifBlank { "themebox_pack" }
                val file = File(exportDir, "${safeFileName}.theme")
                FileOutputStream(file).use { out -> writeThemeZip(theme, out) }
                file
            }
        }

    private fun writeThemeZip(theme: ThemePack, outputStream: OutputStream) {
        val json = JSONObject().apply {
            put("name", theme.name)
            put("author", theme.author)
            put("version", theme.version)
            put("description", theme.description)
            put("category", theme.category)
            put("primaryColor", theme.primaryHex)
            put("secondaryColor", theme.secondaryHex)
            put("accentColor", theme.accentHex)
            put("surfaceColor", theme.surfaceHex)
            put("isDark", theme.isDark)
            put("iconShape", theme.iconShape.name)
            put("clockStyle", theme.clockStyle.name)
        }

        ZipOutputStream(outputStream).use { zos ->
            zos.putNextEntry(ZipEntry("theme.json"))
            zos.write(json.toString(2).toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            val homeBytes = readThemeImageBytes(theme.homeWallpaperPath, theme.bundledDrawableKey)
            if (homeBytes != null) {
                zos.putNextEntry(ZipEntry("wallpaper_home.jpg"))
                zos.write(homeBytes)
                zos.closeEntry()
            }

            if (!theme.lockWallpaperPath.isNullOrBlank() && theme.lockWallpaperPath != theme.homeWallpaperPath) {
                val lockBytes = readThemeImageBytes(theme.lockWallpaperPath, null)
                if (lockBytes != null) {
                    zos.putNextEntry(ZipEntry("wallpaper_lock.jpg"))
                    zos.write(lockBytes)
                    zos.closeEntry()
                }
            }

            theme.customIconsDir?.let { dirPath ->
                val dir = File(dirPath)
                if (dir.exists() && dir.isDirectory) {
                    dir.listFiles()?.forEach { iconFile ->
                        if (iconFile.isFile) {
                            zos.putNextEntry(ZipEntry("icons/${iconFile.name}"))
                            zos.write(iconFile.readBytes())
                            zos.closeEntry()
                        }
                    }
                }
            }
        }
    }

    private fun readThemeImageBytes(path: String?, drawableKey: String?): ByteArray? {
        if (!path.isNullOrBlank()) {
            val file = File(path)
            if (file.exists()) return file.readBytes()
        }
        val resId = resolveBundledDrawableRes(drawableKey) ?: return null
        val bmp = BitmapFactory.decodeResource(context.resources, resId) ?: return null
        val baos = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 92, baos)
        bmp.recycle()
        return baos.toByteArray()
    }

    fun deleteThemeFiles(theme: ThemePack) {
        if (theme.source == ThemeSource.BUILT_IN) return
        File(context.filesDir, "themes/${theme.id}").deleteRecursively()
    }

    private fun generateGradientWallpaperFile(
        outFile: File,
        primaryHex: String,
        secondaryHex: String,
        surfaceHex: String
    ) {
        val width = 1080
        val height = 1920
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val c1 = runCatching { Color.parseColor(surfaceHex) }.getOrDefault(Color.DKGRAY)
        val c2 = runCatching { Color.parseColor(primaryHex) }.getOrDefault(Color.BLUE)
        val c3 = runCatching { Color.parseColor(secondaryHex) }.getOrDefault(Color.CYAN)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(c1, c2, c3, c1),
                floatArrayOf(0f, 0.38f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        FileOutputStream(outFile).use { out ->
            bmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        bmp.recycle()
    }

    private data class Quad(
        val first: String,
        val second: String,
        val third: String,
        val fourth: Boolean
    )

    private fun extractPaletteFromImageFile(file: File): Quad? {
        val opts = BitmapFactory.Options().apply { inSampleSize = 16 }
        val bmp = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
        return try {
            val w = bmp.width.coerceAtLeast(1)
            val h = bmp.height.coerceAtLeast(1)
            val p1 = bmp.getPixel(w / 4, h / 4)
            val p2 = bmp.getPixel((w * 3) / 4, h / 2)
            val p3 = bmp.getPixel(w / 2, (h * 3) / 4)
            val center = bmp.getPixel(w / 2, h / 2)
            val luma = (0.299 * Color.red(center) + 0.587 * Color.green(center) + 0.114 * Color.blue(center)) / 255.0
            Quad(
                first = String.format("#%06X", 0xFFFFFF and p1),
                second = String.format("#%06X", 0xFFFFFF and p2),
                third = String.format("#%06X", 0xFFFFFF and p3),
                fourth = luma < 0.55
            )
        } finally {
            bmp.recycle()
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            } ?: uri.lastPathSegment?.substringAfterLast('/')
    }

    private fun readBoundedBytes(input: InputStream, maxBytes: Int): ByteArray {
        val buffer = ByteArrayOutputStream()
        val data = ByteArray(8192)
        var total = 0
        while (true) {
            val read = input.read(data)
            if (read == -1) break
            total += read
            if (total > maxBytes) error("Tệp bên trong gói theme vượt quá kích thước cho phép.")
            buffer.write(data, 0, read)
        }
        return buffer.toByteArray()
    }

    private fun isImageExtension(name: String): Boolean =
        name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".png") || name.endsWith(".webp")

    private fun normalizeHex(raw: String?, fallback: String): String {
        if (raw.isNullOrBlank()) return fallback
        val clean = if (raw.startsWith("#")) raw else "#$raw"
        return if (runCatching { Color.parseColor(clean) }.isSuccess) clean else fallback
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return runCatching { enumValueOf<T>(raw.trim().uppercase(Locale.ROOT)) }.getOrDefault(fallback)
    }
}
