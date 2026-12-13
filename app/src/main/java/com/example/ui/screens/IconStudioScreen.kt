package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.LauncherAppInfo
import com.example.data.model.ThemePack
import com.example.ui.components.toComposeShape
import com.example.ui.theme.parseHexColor
import java.io.File

@Composable
fun IconStudioScreen(
    themes: List<ThemePack>,
    activeTheme: ThemePack?,
    launcherApps: List<LauncherAppInfo>,
    loadCustomIcons: (ThemePack) -> List<File>,
    onPinAppShortcut: (LauncherAppInfo, ThemePack, File?) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedThemeId by remember(activeTheme?.id) { mutableStateOf(activeTheme?.id) }
    val currentTheme = themes.firstOrNull { it.id == selectedThemeId } ?: activeTheme ?: themes.firstOrNull()
    var searchQuery by remember { mutableStateOf("") }
    var selectedCustomIcon by remember(currentTheme?.id) { mutableStateOf<File?>(null) }

    val customIcons = remember(currentTheme?.id) {
        currentTheme?.let { loadCustomIcons(it) } ?: emptyList()
    }

    val filteredApps = remember(launcherApps, searchQuery) {
        if (searchQuery.isBlank()) {
            launcherApps
        } else {
            launcherApps.filter { it.label.contains(searchQuery.trim(), ignoreCase = true) }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Bộ Biểu Tượng",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Biến đổi & ghim biểu tượng ứng dụng theo gói theme ra Màn hình chính",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (themes.isNotEmpty()) {
                item {
                    Text(
                        text = "Chọn phong cách theme",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(themes, key = { it.id }) { theme ->
                            FilterChip(
                                selected = currentTheme?.id == theme.id,
                                onClick = { selectedThemeId = theme.id },
                                label = { Text(theme.name) },
                                leadingIcon = if (currentTheme?.id == theme.id) {
                                    { Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp)) }
                                } else null
                            )
                        }
                    }
                }
            }

            if (customIcons.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Icon trích xuất từ gói ngoài (${customIcons.size})",
                                style = MaterialTheme.typography.labelLarge
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selectedCustomIcon == null) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (selectedCustomIcon == null) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                        ),
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { selectedCustomIcon = null }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text("Mặc định", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                                items(customIcons, key = { it.absolutePath }) { iconFile ->
                                    val isSelected = selectedCustomIcon?.absolutePath == iconFile.absolutePath
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(
                                            if (isSelected) 2.dp else 1.dp,
                                            if (isSelected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                        ),
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { selectedCustomIcon = iconFile }
                                    ) {
                                        AsyncImage(
                                            model = iconFile,
                                            contentDescription = iconFile.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.padding(6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Tìm ứng dụng trên điện thoại...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("icon_search_input")
                )
            }

            if (filteredApps.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Apps, null, modifier = Modifier.size(36.dp))
                            Text(
                                text = "Không tìm thấy ứng dụng phù hợp",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            } else if (currentTheme != null) {
                items(filteredApps, key = { it.packageName }) { app ->
                    AppIconPinRow(
                        app = app,
                        theme = currentTheme,
                        customIconFile = selectedCustomIcon,
                        onPin = { onPinAppShortcut(app, currentTheme, selectedCustomIcon) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AppIconPinRow(
    app: LauncherAppInfo,
    theme: ThemePack,
    customIconFile: File?,
    onPin: () -> Unit
) {
    val primary = parseHexColor(theme.primaryHex)
    val accent = parseHexColor(theme.accentHex)
    val surface = parseHexColor(theme.surfaceHex)
    val shape = theme.iconShape.toComposeShape()
    val iconBitmap = remember(app.packageName) { drawableToBitmap(app.icon) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live themed icon preview
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(shape)
                    .background(Brush.linearGradient(listOf(surface, primary)))
                    .border(1.5.dp, accent.copy(alpha = 0.85f), shape),
                contentAlignment = Alignment.Center
            ) {
                if (customIconFile != null) {
                    AsyncImage(
                        model = customIconFile,
                        contentDescription = app.label,
                        modifier = Modifier.size(34.dp),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Image(
                        bitmap = iconBitmap.asImageBitmap(),
                        contentDescription = app.label,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${theme.iconShape.labelVi} • ${theme.name}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = onPin,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .height(44.dp)
                    .testTag("pin_app_${app.packageName}")
            ) {
                Icon(Icons.Rounded.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Ghim", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

private fun drawableToBitmap(drawable: Drawable): Bitmap {
    val w = drawable.intrinsicWidth.coerceAtLeast(96).coerceAtMost(144)
    val h = drawable.intrinsicHeight.coerceAtLeast(96).coerceAtMost(144)
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap
}
