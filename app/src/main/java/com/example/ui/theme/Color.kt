package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.model.ThemePreset

val IndigoAccent = Color(0xFF4F46E5)
val EmeraldSuccess = Color(0xFF10B981)
val AmberReward = Color(0xFFF59E0B)
val RoseAlert = Color(0xFFE11D48)
val VioletBonus = Color(0xFF7C3AED)
val CyanWorkflow = Color(0xFF0891B2)
val SkyMakeup = Color(0xFF0284C7)

val WorkBlue = Color(0xFF3B82F6)
val StudyViolet = Color(0xFF8B5CF6)
val HealthEmerald = Color(0xFF10B981)
val PersonalAmber = Color(0xFFF59E0B)

fun presetGradientColors(preset: ThemePreset): List<Color> = when (preset) {
    ThemePreset.CLEAN -> listOf(Color(0xFFF8FAFC), Color(0xFFF1F5F9))
    ThemePreset.AURORA -> listOf(Color(0xFFEEF2FF), Color(0xFFF5F3FF), Color(0xFFE0F2FE))
    ThemePreset.SUNSET -> listOf(Color(0xFFFEF3C7), Color(0xFFFFEDD5), Color(0xFFFFE4E6))
    ThemePreset.FOREST -> listOf(Color(0xFFD1FAE5), Color(0xFFECFDF5), Color(0xFFCFFAFE))
    ThemePreset.MIDNIGHT -> listOf(Color(0xFF0F172A), Color(0xFF1E1B4B), Color(0xFF0F172A))
}
