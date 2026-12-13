package com.example.data.model

import android.graphics.drawable.Drawable

enum class IconShape(val labelVi: String) {
    SQUIRCLE("Bo góc mềm"),
    CIRCLE("Tròn"),
    ROUNDED_SQUARE("Vuông bo"),
    TEARDROP("Giọt nước"),
    HEXAGON("Lục giác")
}

enum class ClockStyle(val labelVi: String) {
    MINIMAL("Tối giản"),
    EDITORIAL("Tạp chí"),
    NEON("Kỹ thuật số"),
    GLASS("Kính mờ")
}

enum class ThemeSource(val labelVi: String) {
    BUILT_IN("Có sẵn"),
    EXTERNAL_ZIP("Gói .zip/.theme"),
    EXTERNAL_MTZ("Theme MIUI .mtz"),
    EXTERNAL_JSON("Tệp .json"),
    CUSTOM_USER("Tự thiết kế")
}

enum class ApplyTarget(val labelVi: String) {
    HOME_AND_LOCK("Màn hình chính & Khóa"),
    HOME_ONLY("Chỉ Màn hình chính"),
    LOCK_ONLY("Chỉ Màn hình khóa")
}

data class ThemePack(
    val id: String,
    val name: String,
    val author: String,
    val version: String,
    val description: String,
    val category: String,
    val source: ThemeSource,
    val primaryHex: String,
    val secondaryHex: String,
    val accentHex: String,
    val surfaceHex: String,
    val isDark: Boolean,
    val iconShape: IconShape,
    val clockStyle: ClockStyle,
    val homeWallpaperPath: String? = null,
    val lockWallpaperPath: String? = null,
    val originalMtzPath: String? = null,
    val bundledDrawableKey: String? = null,
    val customIconCount: Int = 0,
    val customIconsDir: String? = null,
    val packageSizeBytes: Long = 0L,
    val isInstalled: Boolean = false,
    val installedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class LauncherAppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
    val icon: Drawable
)
