package com.example.data.repository

import android.net.Uri
import com.example.data.local.BuiltInThemesSeed
import com.example.data.local.ThemeDao
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.model.ClockStyle
import com.example.data.model.IconShape
import com.example.data.model.ThemePack
import com.example.data.packageio.ExternalThemeManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File

class ThemeRepository(
    private val themeDao: ThemeDao,
    private val externalThemeManager: ExternalThemeManager
) {
    val themes: Flow<List<ThemePack>> = themeDao.observeAllThemes().map { list ->
        list.map { it.toDomain() }
    }

    fun observeTheme(id: String): Flow<ThemePack?> =
        themeDao.observeThemeById(id).map { it?.toDomain() }

    suspend fun ensureSeeded() {
        if (themeDao.countThemes() == 0) {
            val seeds = BuiltInThemesSeed.getSeeds().mapIndexed { index, theme ->
                theme.copy(isInstalled = index == 0, installedAt = if (index == 0) System.currentTimeMillis() else null).toEntity()
            }
            themeDao.insertThemes(seeds)
        }
    }

    suspend fun importExternalTheme(uri: Uri): Result<ThemePack> {
        val result = externalThemeManager.importExternalTheme(uri)
        result.getOrNull()?.let { pack ->
            themeDao.insertTheme(pack.toEntity())
        }
        return result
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
    ): Result<ThemePack> {
        val result = externalThemeManager.createCustomTheme(
            name = name,
            author = author,
            primaryHex = primaryHex,
            secondaryHex = secondaryHex,
            accentHex = accentHex,
            isDark = isDark,
            iconShape = iconShape,
            clockStyle = clockStyle,
            pickedImageUri = pickedImageUri
        )
        result.getOrNull()?.let { pack ->
            themeDao.insertTheme(pack.toEntity())
        }
        return result
    }

    suspend fun markThemeInstalled(themeId: String) {
        themeDao.setActiveTheme(themeId)
    }

    suspend fun deleteTheme(theme: ThemePack) {
        externalThemeManager.deleteThemeFiles(theme)
        themeDao.deleteById(theme.id)
    }

    suspend fun exportThemeToUri(theme: ThemePack, uri: Uri): Result<Unit> =
        externalThemeManager.exportThemeToUri(theme, uri)

    suspend fun exportThemeToCacheFile(theme: ThemePack): Result<File> =
        externalThemeManager.exportThemeToCacheFile(theme)

    fun resolveBundledDrawableRes(key: String?): Int? =
        externalThemeManager.resolveBundledDrawableRes(key)
}
