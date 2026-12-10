package com.rahmanyazgan.pyvakitci.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

data class AppColors(
    val background: Color,
    val surface: Color,
    val primary: Color,
    val text: Color,
    val cardBorder: Color,
    val subtleText: Color = DefaultLightSubtleText,
    val activeCardBg: Color = DefaultLightActiveCardBg,
    val activeCardBorder: Color = DefaultLightActiveCardBorder,
    val activeTimeColor: Color = ActiveTimeLight,
    val countdownColor: Color = CountdownLight,
    val isDark: Boolean = false,
    val themeKey: String = "varsayilan"
)

fun getAppColors(themeKey: String): AppColors {
    return when (themeKey.lowercase()) {
        "koyu" -> AppColors(
            background = DarkBg,
            surface = DarkSurface,
            primary = DarkPrimary,
            text = DarkText,
            cardBorder = DarkCardBorder,
            subtleText = DarkSubtleText,
            activeCardBg = DarkActiveCardBg,
            activeCardBorder = DarkActiveCardBorder,
            activeTimeColor = ActiveTimeDark,
            countdownColor = CountdownDark,
            isDark = true,
            themeKey = "koyu"
        )
        "gece_mavisi" -> AppColors(
            background = NightBlueBg,
            surface = NightBlueSurface,
            primary = NightBluePrimary,
            text = NightBlueText,
            cardBorder = NightBlueCardBorder,
            subtleText = NightBlueSubtleText,
            activeCardBg = NightBlueActiveCardBg,
            activeCardBorder = NightBlueActiveCardBorder,
            activeTimeColor = ActiveTimeDark,
            countdownColor = CountdownDark,
            isDark = true,
            themeKey = "gece_mavisi"
        )
        "zumrut" -> AppColors(
            background = EmeraldBg,
            surface = EmeraldSurface,
            primary = EmeraldPrimary,
            text = EmeraldText,
            cardBorder = EmeraldCardBorder,
            subtleText = EmeraldSubtleText,
            activeCardBg = EmeraldActiveCardBg,
            activeCardBorder = EmeraldActiveCardBorder,
            activeTimeColor = ActiveTimeDark,
            countdownColor = CountdownDark,
            isDark = true,
            themeKey = "zumrut"
        )
        "kehribar" -> AppColors(
            background = AmberBg,
            surface = AmberSurface,
            primary = AmberPrimary,
            text = AmberText,
            cardBorder = AmberCardBorder,
            subtleText = AmberSubtleText,
            activeCardBg = AmberActiveCardBg,
            activeCardBorder = AmberActiveCardBorder,
            activeTimeColor = ActiveTimeDark,
            countdownColor = CountdownDark,
            isDark = true,
            themeKey = "kehribar"
        )
        else -> AppColors(
            background = DefaultLightBg,
            surface = DefaultLightSurface,
            primary = DefaultLightPrimary,
            text = DefaultLightText,
            cardBorder = DefaultLightCardBorder,
            subtleText = DefaultLightSubtleText,
            activeCardBg = DefaultLightActiveCardBg,
            activeCardBorder = DefaultLightActiveCardBorder,
            activeTimeColor = ActiveTimeLight,
            countdownColor = CountdownLight,
            isDark = false,
            themeKey = "varsayilan"
        )
    }
}

@Composable
fun PyVakitciTheme(
    themeKey: String = "varsayilan",
    content: @Composable () -> Unit
) {
    val appColors = getAppColors(themeKey)
    val colorScheme = if (!appColors.isDark) {
        lightColorScheme(
            primary = appColors.primary,
            onPrimary = Color.White,
            background = appColors.background,
            surface = appColors.surface,
            surfaceVariant = appColors.activeCardBg,
            outline = appColors.cardBorder,
            onBackground = appColors.text,
            onSurface = appColors.text
        )
    } else {
        darkColorScheme(
            primary = appColors.primary,
            onPrimary = Color.White,
            background = appColors.background,
            surface = appColors.surface,
            surfaceVariant = appColors.activeCardBg,
            outline = appColors.cardBorder,
            onBackground = appColors.text,
            onSurface = appColors.text
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

