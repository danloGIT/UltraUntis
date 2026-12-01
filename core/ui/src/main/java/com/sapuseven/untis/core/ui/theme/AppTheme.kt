package com.sapuseven.untis.core.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.branding.LocalIsOledTheme
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.LocalUltraPaletteColors
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraPaletteColors
import com.sapuseven.untis.core.ui.common.ultraDuration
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

	val speedScale = LocalAnimationSpeedScale.current
	val fadeSpec = remember(speedScale) {
		tween<Color>(durationMillis = ultraDuration(260, speedScale), easing = FastOutSlowInEasing)
	}
	val safeOnBackground = UltraPalette.ensureReadableTextColor(targetColors.onBackground, targetColors.background, targetColors.background)
	val safeOnSurface = UltraPalette.ensureReadableTextColor(targetColors.onSurface, targetColors.surface, targetColors.surface)
	val safeOnPrimary = UltraPalette.ensureReadableTextColor(targetColors.onPrimary, targetColors.primary, targetColors.surface)
	val safeOnPrimaryContainer = UltraPalette.ensureReadableTextColor(targetColors.onPrimaryContainer, targetColors.primaryContainer, targetColors.surface)
	val safeOnSecondaryContainer = UltraPalette.ensureReadableTextColor(targetColors.onSecondaryContainer, targetColors.secondaryContainer, targetColors.surface)
	val safeOnTertiaryContainer = UltraPalette.ensureReadableTextColor(targetColors.onTertiaryContainer, targetColors.tertiaryContainer, targetColors.surface)
	val safeOnErrorContainer = UltraPalette.ensureReadableTextColor(targetColors.onErrorContainer, targetColors.errorContainer, targetColors.surface)

	val animOnBackground by animateColorAsState(safeOnBackground, fadeSpec, label = "onBg")
	val animOnSurface by animateColorAsState(safeOnSurface, fadeSpec, label = "onSurf")
	val animOnSurfaceSecondary by animateColorAsState(targetColors.onSurfaceSecondary, fadeSpec, label = "onSurfSec")
	val animOnSurfaceVarSummary by animateColorAsState(targetColors.onSurfaceVariantSummary, fadeSpec, label = "onSurfVarSum")
	val animOnSurfaceVarActions by animateColorAsState(targetColors.onSurfaceVariantActions, fadeSpec, label = "onSurfVarAct")
	val animOnPrimary by animateColorAsState(safeOnPrimary, fadeSpec, label = "onPri")
	val animOnPrimaryContainer by animateColorAsState(safeOnPrimaryContainer, fadeSpec, label = "onPriCont")
	val animOnSecondaryContainer by animateColorAsState(safeOnSecondaryContainer, fadeSpec, label = "onSecCont")
	val animOnTertiaryContainer by animateColorAsState(safeOnTertiaryContainer, fadeSpec, label = "onTerCont")
	val animOnErrorContainer by animateColorAsState(safeOnErrorContainer, fadeSpec, label = "onErrCont")

	val animTextPrimary by animateColorAsState(UltraPalette.staticTextPrimary(darkTheme), fadeSpec, label = "ultraTextPrimary")
	val animTextSecondary by animateColorAsState(UltraPalette.staticTextSecondary(darkTheme), fadeSpec, label = "ultraTextSecondary")
	val animTextMuted by animateColorAsState(UltraPalette.staticTextMuted(darkTheme), fadeSpec, label = "ultraTextMuted")
	val ultraPaletteColors = remember(animTextPrimary, animTextSecondary, animTextMuted) {
		UltraPaletteColors(
			textPrimary = animTextPrimary,
			textSecondary = animTextSecondary,
			textMuted = animTextMuted,
		)
	}

	val resolvedColors = targetColors.copy(
		onBackground = animOnBackground,
		onSurface = animOnSurface,
		onSurfaceSecondary = animOnSurfaceSecondary,
		onSurfaceVariantSummary = animOnSurfaceVarSummary,
		onSurfaceVariantActions = animOnSurfaceVarActions,
		onPrimary = animOnPrimary,
		onPrimaryContainer = animOnPrimaryContainer,
		onSecondaryContainer = animOnSecondaryContainer,
		onTertiaryContainer = animOnTertiaryContainer,
		onErrorContainer = animOnErrorContainer,
	)

	MiuixTheme(colors = resolvedColors) {
		CompositionLocalProvider(
			LocalIsDarkTheme provides darkTheme,
			LocalIsOledTheme provides isOled,
			LocalUltraPaletteColors provides ultraPaletteColors,
			LocalContentColor provides animOnSurface,
		) {
			content()
		}
	}
}
