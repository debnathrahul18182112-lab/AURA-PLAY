package com.rahul.auraplay.data

import android.net.Uri

enum class AuraThemeMode(
    val id: String,
    val displayName: String,
    val subtitle: String
) {
    LIQUID_GLASS(
        id = "liquid_glass",
        displayName = "Liquid Glass",
        subtitle = "Frosted glass capsules & cyan-ice specular glow"
    ),
    AURORA(
        id = "aurora",
        displayName = "Aurora",
        subtitle = "Deep space ultraviolet prism & mint radial halo"
    ),
    NEON_GLOW(
        id = "neon_glow",
        displayName = "Neon Glow",
        subtitle = "Hot pink glass capsules & neon violet aura"
    ),
    NEON_MIDNIGHT(
        id = "neon_midnight",
        displayName = "Neon Midnight",
        subtitle = "Deep midnight navy & electric blue radiance"
    ),
    EMERALD_GLOW(
        id = "emerald_glow",
        displayName = "Emerald Glow",
        subtitle = "Dark obsidian glass & cyber jade-mint pulse"
    ),
    OBSIDIAN(
        id = "obsidian",
        displayName = "Obsidian",
        subtitle = "Pure #000000 AMOLED black & crisp silver borders"
    ),
    SAKURA(
        id = "sakura",
        displayName = "Sakura",
        subtitle = "Soft dark plum & cherry blossom rose glow"
    ),
    SUNSET(
        id = "sunset",
        displayName = "Sunset",
        subtitle = "Deep warm charcoal & crimson-amber horizon"
    ),
    VIOLET(
        id = "violet",
        displayName = "Violet",
        subtitle = "Rich dark violet & ultraviolet orbital halo"
    );

    companion object {
        fun fromId(id: String?): AuraThemeMode {
            return when (id) {
                "glassmorphism" -> LIQUID_GLASS
                "oled_minimal" -> OBSIDIAN
                "neon_cyber" -> EMERALD_GLOW
                "ambient_cinema" -> SUNSET
                else -> entries.firstOrNull { it.id == id } ?: LIQUID_GLASS
            }
        }
    }
}

enum class DecoderMode(
    val id: String,
    val badge: String,
    val title: String,
    val description: String
) {
    HW(
        id = "hw",
        badge = "HW",
        title = "Hardware (HW)",
        description = "Platform MediaCodec only for lowest battery usage"
    ),
    HW_PLUS(
        id = "hw_plus",
        badge = "HW+",
        title = "Hardware+ (HW+)",
        description = "Hardware decoding with HDR tonemapping + FFmpeg fallback for MKV/AC3/DTS"
    ),
    SW(
        id = "sw",
        badge = "SW",
        title = "Software (SW)",
        description = "Prefer FFmpeg & dav1d software decoders for maximum compatibility"
    );

    fun next(): DecoderMode = when (this) {
        HW -> HW_PLUS
        HW_PLUS -> SW
        SW -> HW
    }

    companion object {
        fun fromId(id: String?): DecoderMode {
            return entries.firstOrNull { it.id == id } ?: HW_PLUS
        }
    }
}

enum class AspectRatioMode(val label: String) {
    FIT("Fit"),
    FILL("Fill"),
    ZOOM("Zoom"),
    RATIO_16_9("16:9"),
    RATIO_4_3("4:3");

    fun next(): AspectRatioMode {
        val list = entries
        return list[(ordinal + 1) % list.size]
    }
}

enum class LoopMode(val label: String) {
    OFF("Loop Off"),
    ONE("Loop One"),
    ALL("Loop All");

    fun next(): LoopMode = when (this) {
        OFF -> ONE
        ONE -> ALL
        ALL -> OFF
    }
}

enum class SortOption(val label: String) {
    DATE_ADDED("Date Added"),
    NAME("Name"),
    SIZE("Size"),
    DURATION("Duration")
}

enum class VideoEnhancePreset(
    val label: String,
    val brightness: Float,
    val contrast: Float,
    val saturation: Float,
    val sharpness: Float
) {
    OFF("Off", 0f, 0f, 0f, 0f),
    VIVID("Vivid", 0.04f, 0.16f, 0.28f, 0.35f),
    CINEMA("Cinema", -0.02f, 0.12f, -0.06f, 0.15f),
    ANIME_SHARP("Anime Sharp", 0.05f, 0.20f, 0.36f, 0.65f),
    NIGHT("Night", -0.10f, 0.08f, -0.14f, 0.10f)
}

data class VideoEnhanceConfig(
    val preset: VideoEnhancePreset = VideoEnhancePreset.OFF,
    // Range: -0.35f..0.35f
    val brightness: Float = 0f,
    // Range: -0.45f..0.45f
    val contrast: Float = 0f,
    // Range: -0.60f..0.60f
    val saturation: Float = 0f,
    // Range: 0f..1.0f (3x3 unsharp-mask sharpen strength)
    val sharpness: Float = 0f
) {
    val isActive: Boolean
        get() = preset != VideoEnhancePreset.OFF ||
            brightness != 0f ||
            contrast != 0f ||
            saturation != 0f ||
            sharpness > 0.01f
}

data class VideoItem(
    val id: Long,
    val uri: Uri,
    val title: String,
    val displayName: String,
    val folderId: String,
    val folderName: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val width: Int,
    val height: Int,
    val mimeType: String
)

data class VideoFolder(
    val id: String,
    val name: String,
    val videoCount: Int,
    val totalSizeBytes: Long,
    val latestThumbnailUri: Uri?,
    val videos: List<VideoItem>
)

data class TrackOption(
    val id: String,
    val label: String,
    val language: String?,
    val groupIndex: Int,
    val trackIndex: Int,
    val isSelected: Boolean,
    val isOffOption: Boolean = false
)

data class EqualizerBandUi(
    val index: Int,
    val centerFreqHz: Int,
    val levelMb: Int,
    val minLevelMb: Int,
    val maxLevelMb: Int
)

data class EqualizerUiState(
    val isEnabled: Boolean = false,
    val presetNames: List<String> = emptyList(),
    val selectedPresetIndex: Int = -1,
    val bands: List<EqualizerBandUi> = emptyList()
)

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "00:00"
    val totalSeconds = ms / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format("%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format("%.2f GB", gb)
        mb >= 1.0 -> String.format("%.1f MB", mb)
        kb >= 1.0 -> String.format("%.0f KB", kb)
        else -> "$bytes B"
    }
}
