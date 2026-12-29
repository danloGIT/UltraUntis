package com.sapuseven.untis.core.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.branding.LocalIsOledTheme
import com.sapuseven.untis.core.ui.common.LocalUltraPaletteColors
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraPaletteColors
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

@Composable
fun AppTheme(
	darkTheme: Boolean = isSystemInDarkTheme(),
	darkThemeOled: Boolean = false,
	themeColor: Color? = null,
	followSystemDark: Boolean = false,
	content: @Composable () -> Unit
) {
	val mode = when {
		followSystemDark -> ColorSchemeMode.MonetSystem
		darkTheme -> ColorSchemeMode.MonetDark
		else -> ColorSchemeMode.MonetLight
	}

	val effectiveKeyColor = themeColor
		?: if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) UntisAubergine else null

	val controller = remember(mode, effectiveKeyColor) {
		ThemeController(
			colorSchemeMode = mode,
			keyColor = effectiveKeyColor,
		)
	}
	val isOled = darkTheme && darkThemeOled

	val baseColors = controller.currentColors()
	val targetColors = remember(baseColors, isOled) {
		if (isOled) {
			baseColors.copy(
				background = Color.Black,
				surface = Color.Black,
				surfaceVariant = Color(0xFF0E0E12),
				surfaceContainer = Color(0xFF0A0A0D),
				surfaceContainerHigh = Color(0xFF121217),
				surfaceContainerHighest = Color(0xFF1A1A21),
			)
		} else {
			baseColors
		}
	}

	val resolvedColors = remember(targetColors) {
		targetColors.copy(
			onBackground = UltraPalette.ensureReadableTextColor(targetColors.onBackground, targetColors.background, targetColors.background),
			onSurface = UltraPalette.ensureReadableTextColor(targetColors.onSurface, targetColors.surface, targetColors.surface),
			onPrimary = UltraPalette.ensureReadableTextColor(targetColors.onPrimary, targetColors.primary, targetColors.surface),
			onPrimaryContainer = UltraPalette.ensureReadableTextColor(targetColors.onPrimaryContainer, targetColors.primaryContainer, targetColors.surface),
			onSecondaryContainer = UltraPalette.ensureReadableTextColor(targetColors.onSecondaryContainer, targetColors.secondaryContainer, targetColors.surface),
			onTertiaryContainer = UltraPalette.ensureReadableTextColor(targetColors.onTertiaryContainer, targetColors.tertiaryContainer, targetColors.surface),
			onErrorContainer = UltraPalette.ensureReadableTextColor(targetColors.onErrorContainer, targetColors.errorContainer, targetColors.surface),
		)
	}

	val ultraPaletteColors = remember(darkTheme) {
		UltraPaletteColors(
			textPrimary = UltraPalette.staticTextPrimary(darkTheme),
			textSecondary = UltraPalette.staticTextSecondary(darkTheme),
			textMuted = UltraPalette.staticTextMuted(darkTheme),
		)
	}

	MiuixTheme(colors = resolvedColors) {
		CompositionLocalProvider(
			LocalIsDarkTheme provides darkTheme,
			LocalIsOledTheme provides isOled,
			LocalUltraPaletteColors provides ultraPaletteColors,
			LocalContentColor provides resolvedColors.onSurface,
		) {
			content()
		}
	}
}
