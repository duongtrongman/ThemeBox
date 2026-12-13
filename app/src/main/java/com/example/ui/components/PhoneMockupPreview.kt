package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ClockStyle
import com.example.data.model.ThemePack
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.parseHexColor

@Composable
fun PhoneMockupPreview(
    theme: ThemePack,
    showLockScreen: Boolean,
    resolveDrawable: (String?) -> Int?,
    modifier: Modifier = Modifier
) {
    val primary = parseHexColor(theme.primaryHex)
    val secondary = parseHexColor(theme.secondaryHex)
    val accent = parseHexColor(theme.accentHex)
    val surface = parseHexColor(theme.surfaceHex)
    val iconShape = theme.iconShape.toComposeShape()

    Box(
        modifier = modifier
            .width(236.dp)
            .aspectRatio(9f / 19f)
            .clip(RoundedCornerShape(34.dp))
            .background(Color(0xFF0A0B10))
            .border(4.dp, Color(0xFF282C3E), RoundedCornerShape(34.dp))
            .padding(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(28.dp))
        ) {
            ThemeWallpaperImage(
                theme = theme,
                resolveDrawable = resolveDrawable,
                useLockScreen = showLockScreen,
                modifier = Modifier.fillMaxSize()
            )

            // Scrim for legibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.35f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.48f)
                            )
                        )
                    )
            )

            // Camera punch-hole & status bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "09:41",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = PlusJakartaFontFamily
                )
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color.Black)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.SignalCellularAlt, null, tint = Color.White, modifier = Modifier.size(11.dp))
                    Icon(Icons.Rounded.Wifi, null, tint = Color.White, modifier = Modifier.size(11.dp))
                    Icon(Icons.Rounded.BatteryFull, null, tint = Color.White, modifier = Modifier.size(11.dp))
                }
            }

            Crossfade(
                targetState = showLockScreen,
                label = "phone_preview_mode",
                modifier = Modifier.fillMaxSize()
            ) { isLock ->
                if (isLock) {
                    LockScreenOverlay(theme = theme, accent = accent, surface = surface)
                } else {
                    HomeScreenOverlay(
                        theme = theme,
                        primary = primary,
                        secondary = secondary,
                        accent = accent,
                        surface = surface,
                        iconShape = iconShape
                    )
                }
            }

            // Gesture pill
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
                    .width(72.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.75f))
            )
        }
    }
}

@Composable
private fun LockScreenOverlay(
    theme: ThemePack,
    accent: Color,
    surface: Color
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 42.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Chủ Nhật, 13 Tháng 12",
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 11.sp,
                fontFamily = PlusJakartaFontFamily
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "09:41",
                color = when (theme.clockStyle) {
                    ClockStyle.NEON -> accent
                    else -> Color.White
                },
                fontSize = if (theme.clockStyle == ClockStyle.EDITORIAL) 54.sp else 48.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = SpaceGroteskFontFamily,
                letterSpacing = (-1.5).sp
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = surface.copy(alpha = 0.65f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.WbSunny, null, tint = accent, modifier = Modifier.size(12.dp))
                    Text(
                        text = "24°C • ${theme.name}",
                        color = Color.White,
                        fontSize = 10.sp
                    )
                }
            }
        }

        // Bottom lockscreen shortcuts
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf(Icons.Rounded.Call, Icons.Rounded.CameraAlt).forEach { icon ->
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun HomeScreenOverlay(
    theme: ThemePack,
    primary: Color,
    secondary: Color,
    accent: Color,
    surface: Color,
    iconShape: androidx.compose.ui.graphics.Shape
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 38.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Themed Clock Widget preview
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = surface.copy(alpha = 0.78f)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Text(
                    text = theme.name.uppercase(),
                    color = accent,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "09:41",
                    color = if (theme.isDark) Color.White else Color(0xFF151724),
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = SpaceGroteskFontFamily
                )
                Text(
                    text = "Widget ThemeBox • 24°C",
                    color = if (theme.isDark) Color.White.copy(alpha = 0.75f) else Color(0xFF475569),
                    fontSize = 10.sp
                )
            }
        }

        // App icon pack grid preview
        val gridIcons: List<Pair<String, ImageVector>> = listOf(
            "Ảnh" to Icons.Rounded.PhotoLibrary,
            "Nhạc" to Icons.Rounded.MusicNote,
            "Web" to Icons.Rounded.Explore,
            "Cài đặt" to Icons.Rounded.Settings
        )
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                gridIcons.forEachIndexed { idx, (label, icon) ->
                    val bg = when (idx % 3) {
                        0 -> primary
                        1 -> secondary
                        else -> accent
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(iconShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(surface.copy(alpha = 0.92f), bg.copy(alpha = 0.85f))
                                    )
                                )
                                .border(1.dp, accent.copy(alpha = 0.7f), iconShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        Text(
                            text = label,
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Dock
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = surface.copy(alpha = 0.62f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf(
                        Icons.Rounded.Call to primary,
                        Icons.Rounded.ChatBubble to secondary,
                        Icons.Rounded.Explore to accent,
                        Icons.Rounded.CameraAlt to primary
                    ).forEach { (icon, tintColor) ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(iconShape)
                                .background(tintColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}
