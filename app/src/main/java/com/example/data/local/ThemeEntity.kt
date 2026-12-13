package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.ClockStyle
import com.example.data.model.IconShape
import com.example.data.model.ThemePack
import com.example.data.model.ThemeSource

@Entity(tableName = "themes")
data class ThemeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val author: String,
    val version: String,
    val description: String,
    val category: String,
    val source: String,
    val primaryHex: String,
    val secondaryHex: String,
    val accentHex: String,
    val surfaceHex: String,
    val isDark: Boolean,
    val iconShape: String,
    val clockStyle: String,
    val homeWallpaperPath: String?,
    val lockWallpaperPath: String?,
    val originalMtzPath: String?,
    val bundledDrawableKey: String?,
    val customIconCount: Int,
    val customIconsDir: String?,
    val packageSizeBytes: Long,
    val isInstalled: Boolean,
    val installedAt: Long?,
    val createdAt: Long
)

fun ThemeEntity.toDomain(): ThemePack = ThemePack(
    id = id,
    name = name,
    author = author,
    version = version,
    description = description,
    category = category,
    source = runCatching { ThemeSource.valueOf(source) }.getOrDefault(ThemeSource.EXTERNAL_ZIP),
    primaryHex = primaryHex,
    secondaryHex = secondaryHex,
    accentHex = accentHex,
    surfaceHex = surfaceHex,
    isDark = isDark,
    iconShape = runCatching { IconShape.valueOf(iconShape) }.getOrDefault(IconShape.SQUIRCLE),
    clockStyle = runCatching { ClockStyle.valueOf(clockStyle) }.getOrDefault(ClockStyle.MINIMAL),
    homeWallpaperPath = homeWallpaperPath,
    lockWallpaperPath = lockWallpaperPath,
    originalMtzPath = originalMtzPath,
    bundledDrawableKey = bundledDrawableKey,
    customIconCount = customIconCount,
    customIconsDir = customIconsDir,
    packageSizeBytes = packageSizeBytes,
    isInstalled = isInstalled,
    installedAt = installedAt,
    createdAt = createdAt
)

fun ThemePack.toEntity(): ThemeEntity = ThemeEntity(
    id = id,
    name = name,
    author = author,
    version = version,
    description = description,
    category = category,
    source = source.name,
    primaryHex = primaryHex,
    secondaryHex = secondaryHex,
    accentHex = accentHex,
    surfaceHex = surfaceHex,
    isDark = isDark,
    iconShape = iconShape.name,
    clockStyle = clockStyle.name,
    homeWallpaperPath = homeWallpaperPath,
    lockWallpaperPath = lockWallpaperPath,
    originalMtzPath = originalMtzPath,
    bundledDrawableKey = bundledDrawableKey,
    customIconCount = customIconCount,
    customIconsDir = customIconsDir,
    packageSizeBytes = packageSizeBytes,
    isInstalled = isInstalled,
    installedAt = installedAt,
    createdAt = createdAt
)
