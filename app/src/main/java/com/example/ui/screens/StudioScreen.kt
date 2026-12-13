package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.ClockStyle
import com.example.data.model.IconShape
import com.example.ui.theme.parseHexColor

private data class PalettePreset(
    val title: String,
    val primary: String,
    val secondary: String,
    val accent: String,
    val isDark: Boolean
)

private val studioPresets = listOf(
    PalettePreset("Indigo Đêm", "#5B4CF5", "#00C49A", "#38BDF8", true),
    PalettePreset("Hồng Hoàng Hôn", "#F43F5E", "#FB923C", "#FACC15", true),
    PalettePreset("Rừng Xanh Mát", "#10B981", "#0EA5E9", "#A3E635", true),
    PalettePreset("Kem Tối Giản", "#D97706", "#0D9488", "#E11D48", false),
    PalettePreset("Tím Oải Hương", "#8B5CF6", "#EC4899", "#06B6D4", false)
)

@Composable
fun StudioScreen(
    onSaveTheme: (
        name: String,
        author: String,
        primaryHex: String,
        secondaryHex: String,
        accentHex: String,
        isDark: Boolean,
        iconShape: IconShape,
        clockStyle: ClockStyle,
        pickedImageUri: Uri?,
        installImmediately: Boolean
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("Tôi thiết kế") }
    var selectedPreset by remember { mutableStateOf(studioPresets.first()) }
    var isDark by remember { mutableStateOf(true) }
    var selectedShape by remember { mutableStateOf(IconShape.SQUIRCLE) }
    var selectedClock by remember { mutableStateOf(ClockStyle.GLASS) }
    var pickedImageUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pickedImageUri = uri
    }

    val pColor = parseHexColor(selectedPreset.primary)
    val sColor = parseHexColor(selectedPreset.secondary)
    val aColor = parseHexColor(selectedPreset.accent)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Tạo gói Theme mới",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Kết hợp hình nền, bảng màu và kiểu biểu tượng để cài hoặc xuất thành gói .theme",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Live wallpaper & palette preview card
            Surface(
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (pickedImageUri != null) {
                        AsyncImage(
                            model = pickedImageUri,
                            contentDescription = "Ảnh nền đã chọn",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            if (isDark) Color(0xFF0E101A) else Color(0xFFF7F6F2),
                                            pColor,
                                            sColor
                                        )
                                    )
                                )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.25f))
                            .padding(16.dp)
                    ) {
                        Column(modifier = Modifier.align(Alignment.BottomStart)) {
                            Text(
                                text = name.ifBlank { "Theme Studio Mới" },
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = "${selectedShape.labelVi} • ${selectedClock.labelVi}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }

                        Row(
                            modifier = Modifier.align(Alignment.TopEnd),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(pColor, sColor, aColor).forEach { color ->
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                        .border(1.5.dp, Color.White, CircleShape)
                                )
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("studio_pick_photo_button")
            ) {
                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (pickedImageUri == null) "Chọn ảnh làm hình nền (tùy chọn)"
                    else "Đổi ảnh hình nền khác"
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Tên gói theme") },
                placeholder = { Text("Ví dụ: Midnight Neon") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("studio_name_input")
            )

            OutlinedTextField(
                value = author,
                onValueChange = { author = it },
                label = { Text("Tác giả") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("studio_author_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Bảng màu chủ đạo", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(studioPresets) { preset ->
                        val active = selectedPreset.title == preset.title
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                if (active) 2.dp else 1.dp,
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .clickable {
                                    selectedPreset = preset
                                    isDark = preset.isDark
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(parseHexColor(preset.primary))
                                )
                                Text(preset.title, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Nền tối (Dark Mode)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Tối ưu độ tương phản cho Widget & Icon",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = isDark, onCheckedChange = { isDark = it })
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Hình dáng biểu tượng", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(IconShape.entries) { shape ->
                        FilterChip(
                            selected = selectedShape == shape,
                            onClick = { selectedShape = shape },
                            label = { Text(shape.labelVi) },
                            leadingIcon = if (selectedShape == shape) {
                                { Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp)) }
                            } else null
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Phong cách đồng hồ", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ClockStyle.entries) { style ->
                        FilterChip(
                            selected = selectedClock == style,
                            onClick = { selectedClock = style },
                            label = { Text(style.labelVi) },
                            leadingIcon = if (selectedClock == style) {
                                { Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp)) }
                            } else null
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onSaveTheme(
                            name,
                            author,
                            selectedPreset.primary,
                            selectedPreset.secondary,
                            selectedPreset.accent,
                            isDark,
                            selectedShape,
                            selectedClock,
                            pickedImageUri,
                            false
                        )
                    },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("create_theme_save_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Lưu gói")
                }

                Button(
                    onClick = {
                        onSaveTheme(
                            name,
                            author,
                            selectedPreset.primary,
                            selectedPreset.secondary,
                            selectedPreset.accent,
                            isDark,
                            selectedShape,
                            selectedClock,
                            pickedImageUri,
                            true
                        )
                    },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1.25f)
                        .height(50.dp)
                        .testTag("create_theme_install_button")
                ) {
                    Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tạo & Cài ngay")
                }
            }
        }
    }
}
