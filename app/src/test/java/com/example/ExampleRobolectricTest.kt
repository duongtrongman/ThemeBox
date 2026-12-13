package com.example

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BuiltInThemesSeed
import com.example.data.model.IconShape
import com.example.data.model.ThemeSource
import com.example.data.packageio.ExternalThemeManager
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches ThemeBox`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("ThemeBox", appName)
    }

    @Test
    fun `export and re-import external theme package works`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = ExternalThemeManager(context)
        val seed = BuiltInThemesSeed.getSeeds().first()

        val exported = manager.exportThemeToCacheFile(seed).getOrThrow()
        assertTrue(exported.exists())
        assertTrue(exported.length() > 0)

        val imported = manager.importExternalTheme(Uri.fromFile(exported)).getOrThrow()
        assertEquals(seed.name, imported.name)
        assertEquals(seed.primaryHex, imported.primaryHex)
        assertEquals(IconShape.SQUIRCLE, imported.iconShape)
        assertEquals(ThemeSource.EXTERNAL_ZIP, imported.source)
        assertTrue(imported.homeWallpaperPath?.let { File(it).exists() } == true)
    }

    @Test
    fun `import external json theme config works`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = ExternalThemeManager(context)
        val jsonFile = File(context.cacheDir, "cyber_pack.json")
        jsonFile.writeText(
            """
            {
              "name": "Cyber Pack 2077",
              "author": "NightCity",
              "primaryColor": "#FF00AA",
              "secondaryColor": "#00EEFF",
              "accentColor": "#FFE600",
              "isDark": true,
              "iconShape": "HEXAGON",
              "clockStyle": "NEON"
            }
            """.trimIndent()
        )

        val imported = manager.importExternalTheme(Uri.fromFile(jsonFile)).getOrThrow()
        assertEquals("Cyber Pack 2077", imported.name)
        assertEquals("NightCity", imported.author)
        assertEquals(IconShape.HEXAGON, imported.iconShape)
        assertEquals(ThemeSource.EXTERNAL_JSON, imported.source)
        assertTrue(imported.homeWallpaperPath?.let { File(it).exists() } == true)
    }
}
