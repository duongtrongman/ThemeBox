package com.example.data.local

import com.example.data.model.ClockStyle
import com.example.data.model.IconShape
import com.example.data.model.ThemePack
import com.example.data.model.ThemeSource

object BuiltInThemesSeed {
    fun getSeeds(): List<ThemePack> = listOf(
        ThemePack(
            id = "builtin_aurora",
            name = "Aurora Borealis",
            author = "Nordic Studio",
            version = "2.1",
            description = "Cực quang xanh ngọc bích trên nền núi tối sâu thẳm, tối ưu cho màn hình OLED.",
            category = "Thiên nhiên",
            source = ThemeSource.BUILT_IN,
            primaryHex = "#00D1B2",
            secondaryHex = "#5B4CF5",
            accentHex = "#38BDF8",
            surfaceHex = "#0B1220",
            isDark = true,
            iconShape = IconShape.SQUIRCLE,
            clockStyle = ClockStyle.GLASS,
            bundledDrawableKey = "aurora",
            customIconCount = 12,
            packageSizeBytes = 3_420_000L,
            createdAt = 1_700_000_004L
        ),
        ThemePack(
            id = "builtin_cyber",
            name = "Obsidian Neon",
            author = "Kuro Lab",
            version = "1.8",
            description = "Dải kính đen bóng bẩy kết hợp đường viền neon tím và xanh điện tử sắc nét.",
            category = "Tối giản",
            source = ThemeSource.BUILT_IN,
            primaryHex = "#8B5CF6",
            secondaryHex = "#06B6D4",
            accentHex = "#EC4899",
            surfaceHex = "#0F101A",
            isDark = true,
            iconShape = IconShape.HEXAGON,
            clockStyle = ClockStyle.NEON,
            bundledDrawableKey = "cyber",
            customIconCount = 16,
            packageSizeBytes = 2_890_000L,
            createdAt = 1_700_000_003L
        ),
        ThemePack(
            id = "builtin_sakura",
            name = "Kyoto Sakura",
            author = "Hana Atelier",
            version = "1.4",
            description = "Hoàng hôn hoa anh đào dịu nhẹ với bảng màu hồng đào, tím oải hương và kem ấm.",
            category = "Pastel",
            source = ThemeSource.BUILT_IN,
            primaryHex = "#E16A8A",
            secondaryHex = "#A78BFA",
            accentHex = "#F59E0B",
            surfaceHex = "#FFF6F7",
            isDark = false,
            iconShape = IconShape.CIRCLE,
            clockStyle = ClockStyle.EDITORIAL,
            bundledDrawableKey = "sakura",
            customIconCount = 10,
            packageSizeBytes = 2_450_000L,
            createdAt = 1_700_000_002L
        ),
        ThemePack(
            id = "builtin_terracotta",
            name = "Bauhaus Clay",
            author = "Studio Tierra",
            version = "1.2",
            description = "Hình khối Bauhaus đất nung ấm áp trên chất liệu giấy mịn, thanh lịch và tinh tế.",
            category = "Nghệ thuật",
            source = ThemeSource.BUILT_IN,
            primaryHex = "#C2593F",
            secondaryHex = "#6B7B58",
            accentHex = "#D99B52",
            surfaceHex = "#F7F2EA",
            isDark = false,
            iconShape = IconShape.ROUNDED_SQUARE,
            clockStyle = ClockStyle.MINIMAL,
            bundledDrawableKey = "terracotta",
            customIconCount = 8,
            packageSizeBytes = 2_180_000L,
            createdAt = 1_700_000_001L
        )
    )
}
