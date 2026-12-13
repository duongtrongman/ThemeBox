package com.example.data.system

import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.provider.Settings
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.core.graphics.drawable.toBitmap
import com.example.data.model.ApplyTarget
import com.example.data.model.IconShape
import com.example.data.model.LauncherAppInfo
import com.example.data.model.ThemePack
import com.example.data.packageio.ExternalThemeManager
import com.example.widget.ThemeClockWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

class PhoneThemeInstaller(
    private val context: Context,
    private val externalThemeManager: ExternalThemeManager
) {
    suspend fun applyWallpaper(theme: ThemePack, target: ApplyTarget): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val wm = WallpaperManager.getInstance(context)
                val homeBitmap = loadThemeBitmap(theme.homeWallpaperPath, theme.bundledDrawableKey)
                    ?: error("Không tìm thấy hình nền màn hình chính trong gói theme.")
                val lockBitmap = if (!theme.lockWallpaperPath.isNullOrBlank() &&
                    theme.lockWallpaperPath != theme.homeWallpaperPath
                ) {
                    loadThemeBitmap(theme.lockWallpaperPath, null) ?: homeBitmap
                } else {
                    homeBitmap
                }

                try {
                    when (target) {
                        ApplyTarget.HOME_ONLY -> {
                            wm.setBitmap(homeBitmap, null, true, WallpaperManager.FLAG_SYSTEM)
                        }

                        ApplyTarget.LOCK_ONLY -> {
                            wm.setBitmap(lockBitmap, null, true, WallpaperManager.FLAG_LOCK)
                        }

                        ApplyTarget.HOME_AND_LOCK -> {
                            if (homeBitmap === lockBitmap) {
                                wm.setBitmap(
                                    homeBitmap,
                                    null,
                                    true,
                                    WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
                                )
                            } else {
                                wm.setBitmap(homeBitmap, null, true, WallpaperManager.FLAG_SYSTEM)
                                wm.setBitmap(lockBitmap, null, true, WallpaperManager.FLAG_LOCK)
                            }
                        }
                    }
                } finally {
                    if (lockBitmap !== homeBitmap) {
                        lockBitmap.recycle()
                    }
                    homeBitmap.recycle()
                }
                Unit
            }
        }

    fun shareMtzForThemes(theme: ThemePack): Boolean {
        val path = theme.originalMtzPath ?: return false
        val file = File(path)
        if (!file.isFile) return false
        return runCatching {
            val uri = androidx.core.content.FileProvider.getUriForFile(
                context, "${context.packageName}.fileprovider", file
            )
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "application/octet-stream"
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = android.content.ClipData.newUri(context.contentResolver, file.name, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(send, "Gửi MTZ sang Xiaomi Themes hoặc lưu tệp")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
        }.getOrDefault(false)
    }

    fun updateWidgetTheme(theme: ThemePack) {
        context.getSharedPreferences(ThemeClockWidgetProvider.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(ThemeClockWidgetProvider.KEY_THEME_NAME, theme.name)
            .putString(ThemeClockWidgetProvider.KEY_ACCENT_HEX, theme.accentHex)
            .putString(ThemeClockWidgetProvider.KEY_SURFACE_HEX, theme.surfaceHex)
            .putBoolean(ThemeClockWidgetProvider.KEY_IS_DARK, theme.isDark)
            .apply()
        ThemeClockWidgetProvider.updateAllWidgets(context)
    }

    fun requestPinClockWidget(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        val provider = ComponentName(context, ThemeClockWidgetProvider::class.java)
        return manager.requestPinAppWidget(provider, null, null)
    }

    suspend fun loadInstalledLauncherApps(): List<LauncherAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
        resolveInfos
            .filter { it.activityInfo.packageName != context.packageName }
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                LauncherAppInfo(
                    packageName = info.activityInfo.packageName,
                    activityName = info.activityInfo.name,
                    label = info.loadLabel(pm).toString(),
                    icon = info.loadIcon(pm)
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    fun loadCustomIcons(theme: ThemePack): List<File> {
        val dirPath = theme.customIconsDir ?: return emptyList()
        val dir = File(dirPath)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return dir.listFiles()
            ?.filter { file ->
                val name = file.name.lowercase()
                file.isFile && (name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".webp"))
            }
            ?.sortedBy { it.name }
            ?: emptyList()
    }

    fun pinThemedAppShortcut(
        app: LauncherAppInfo,
        theme: ThemePack,
        customIconFile: File? = null
    ): Boolean {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false
        val iconBitmap = renderThemedIconBitmap(app, theme, customIconFile)
        val launchIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(app.packageName, app.activityName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }

        val shortcut = ShortcutInfoCompat.Builder(
            context,
            "themebox_${theme.id}_${app.packageName}_${System.currentTimeMillis()}"
        )
            .setShortLabel(app.label)
            .setLongLabel("${app.label} (${theme.name})")
            .setIcon(IconCompat.createWithBitmap(iconBitmap))
            .setIntent(launchIntent)
            .build()

        return ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
    }

    fun openSystemWallpaperAndStyle(): Boolean {
        val wallpaperChooser = Intent(Intent.ACTION_SET_WALLPAPER)
        return runCatching {
            context.startActivity(
                Intent.createChooser(wallpaperChooser, "Chọn ứng dụng hình nền")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
        }.getOrElse {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_DISPLAY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                true
            }.getOrDefault(false)
        }
    }

    private fun renderThemedIconBitmap(
        app: LauncherAppInfo,
        theme: ThemePack,
        customIconFile: File?
    ): Bitmap {
        val size = 192
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val primary = runCatching { Color.parseColor(theme.primaryHex) }.getOrDefault(Color.BLUE)
        val accent = runCatching { Color.parseColor(theme.accentHex) }.getOrDefault(Color.CYAN)
        val surface = runCatching { Color.parseColor(theme.surfaceHex) }.getOrDefault(Color.DKGRAY)

        val shapePath = buildShapePath(theme.iconShape, size.toFloat(), 10f)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, size.toFloat(), size.toFloat(),
                intArrayOf(surface, primary),
                floatArrayOf(0.25f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(shapePath, bgPaint)

        // Draw foreground icon clipped inside shape
        val saveCount = canvas.saveLayer(0f, 0f, size.toFloat(), size.toFloat(), null)
        canvas.clipPath(shapePath)

        val rawFg = if (customIconFile != null && customIconFile.exists()) {
            BitmapFactory.decodeFile(customIconFile.absolutePath)
        } else {
            app.icon.toBitmap(128, 128, Bitmap.Config.ARGB_8888)
        }

        if (rawFg != null) {
            val padding = if (customIconFile != null) 20f else 36f
            val destRect = RectF(padding, padding, size - padding, size - padding)
            canvas.drawBitmap(rawFg, null, destRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            rawFg.recycle()
        }
        canvas.restoreToCount(saveCount)

        // Crisp accent border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            color = accent
            alpha = 210
        }
        canvas.drawPath(shapePath, borderPaint)

        return output
    }

    private fun buildShapePath(shape: IconShape, size: Float, inset: Float): Path {
        val path = Path()
        val left = inset
        val top = inset
        val right = size - inset
        val bottom = size - inset
        val w = right - left
        val h = bottom - top
        val cx = size / 2f
        val cy = size / 2f

        when (shape) {
            IconShape.CIRCLE -> {
                path.addCircle(cx, cy, w / 2f, Path.Direction.CW)
            }

            IconShape.ROUNDED_SQUARE -> {
                path.addRoundRect(RectF(left, top, right, bottom), w * 0.24f, h * 0.24f, Path.Direction.CW)
            }

            IconShape.SQUIRCLE -> {
                path.addRoundRect(RectF(left, top, right, bottom), w * 0.38f, h * 0.38f, Path.Direction.CW)
            }

            IconShape.TEARDROP -> {
                val r = w * 0.45f
                path.addRoundRect(
                    RectF(left, top, right, bottom),
                    floatArrayOf(r, r, r, r, 16f, 16f, r, r),
                    Path.Direction.CW
                )
            }

            IconShape.HEXAGON -> {
                val radius = w / 2f
                for (i in 0 until 6) {
                    val angle = Math.toRadians((60 * i - 30).toDouble())
                    val x = cx + (radius * cos(angle)).toFloat()
                    val y = cy + (radius * sin(angle)).toFloat()
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
            }
        }
        return path
    }

    private fun loadThemeBitmap(filePath: String?, drawableKey: String?): Bitmap? {
        if (!filePath.isNullOrBlank()) {
            val file = File(filePath)
            if (file.exists()) {
                return decodeSampledBitmapFromFile(file.absolutePath, 1440, 2560)
            }
        }
        val resId = externalThemeManager.resolveBundledDrawableRes(drawableKey) ?: return null
        return decodeSampledBitmapFromResource(resId, 1440, 2560)
    }

    private fun decodeSampledBitmapFromFile(path: String, reqWidth: Int, reqHeight: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, opts)
        opts.inSampleSize = calculateInSampleSize(opts, reqWidth, reqHeight)
        opts.inJustDecodeBounds = false
        return BitmapFactory.decodeFile(path, opts)
    }

    private fun decodeSampledBitmapFromResource(resId: Int, reqWidth: Int, reqHeight: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, opts)
        opts.inSampleSize = calculateInSampleSize(opts, reqWidth, reqHeight)
        opts.inJustDecodeBounds = false
        return BitmapFactory.decodeResource(context.resources, resId, opts)
    }

    private fun calculateInSampleSize(
        options: BitmapFactory.Options,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        val (height: Int, width: Int) = options.outHeight to options.outWidth
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}
