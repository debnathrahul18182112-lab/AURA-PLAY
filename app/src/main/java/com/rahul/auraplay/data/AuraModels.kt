package com.rahul.auraplay.data

import android.net.Uri

enum class AuraThemeMode(
    val id: String,
    val displayName: String,
    val subtitle: String
) {
    GLASSMORPHISM(
        id = "glassmorphism",
        displayName = "Glassmorphism",
        subtitle = "Frosted floating glass & cyan-blue glow"
    ),
    OLED_MINIMAL(
        id = "oled_minimal",
        displayName = "OLED Minimal",
        subtitle = "True #000000 black, crisp edges & pure white"
    ),
    NEON_CYBER(
        id = "neon_cyber",
        displayName = "Neon Cyber",
        subtitle = "Matrix HUD brackets, Orbitron & neon pulse"
    ),
    AMBIENT_CINEMA(
        id = "ambient_cinema",
        displayName = "Ambient Cinema",
        subtitle = "Warm theater gradient & animated amber aura"
    );

    companion object {
        fun fromId(id: String?): AuraThemeMode {
            return entries.firstOrNull { it.id == id } ?: GLASSMORPHISM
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
        description = "Hardware decoding with FFmpeg/AV1 fallback for MKV, AC3, DTS"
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
    val saturation: Float
) {
    OFF("Off", 0f, 0f, 0f),
    VIVID("Vivid", 6f, 0.18f, 32f),
    CINEMA("Cinema", -4f, 0.14f, -8f),
    ANIME_SHARP("Anime Sharp", 8f, 0.24f, 44f),
    NIGHT("Night", -14f, 0.08f, -18f)
}

data class VideoEnhanceConfig(
    val preset: VideoEnhancePreset = VideoEnhancePreset.OFF,
    // Range: -50f..50f (mapped to Media3 HslAdjustment lightness)
    val brightness: Float = 0f,
    // Range: -0.5f..0.5f (mapped to Media3 Contrast within [-1f, 1f])
    val contrast: Float = 0f,
    // Range: -60f..60f (mapped to Media3 HslAdjustment saturation)
    val saturation: Float = 0f
) {
    val isActive: Boolean
        get() = preset != VideoEnhancePreset.OFF ||
            brightness != 0f ||
            contrast != 0f ||
            saturation != 0f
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
