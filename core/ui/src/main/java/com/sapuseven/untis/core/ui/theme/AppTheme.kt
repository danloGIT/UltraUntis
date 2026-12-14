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
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.ColorSchemeMode
import io.github.suqi8.coui.kmp.theme.LocalContentColor
import io.github.suqi8.coui.kmp.theme.ThemeController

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
				backgroundElevated = Color(0xFF0A0A0D),
				backgroundElevatedWithCard = Color.Black,
				backgroundWithCard = Color.Black,
				surfaceTop = Color.Black,
				surfaceWithCard = Color.Black,
				bar = Color.Black,
				bottomBar = Color.Black,
				card = Color(0xFF0C0C0F),
				cardBackground = Color(0xFF0C0C0F),
				cardPressed = Color(0xFF16161C),
			)
		} else {
			baseColors
		}
	}

	val speedScale = LocalAnimationSpeedScale.current
	val fadeSpec = remember(speedScale) {
		tween<Color>(durationMillis = ultraDuration(260, speedScale), easing = FastOutSlowInEasing)
	}
	val safeLabelPrimary = UltraPalette.ensureReadableTextColor(targetColors.labelPrimary, targetColors.backgroundWithCard, targetColors.backgroundWithCard)
	val safeOnPrimary = UltraPalette.ensureReadableTextColor(targetColors.onPrimary, targetColors.primary, targetColors.backgroundWithCard)
	val safePrimaryText = UltraPalette.ensureReadableTextColor(targetColors.primaryText, targetColors.secondary, targetColors.backgroundWithCard)

	val animLabelPrimary by animateColorAsState(safeLabelPrimary, fadeSpec, label = "labelPrimary")
	val animLabelSecondary by animateColorAsState(targetColors.labelSecondary, fadeSpec, label = "labelSecondary")
	val animLabelSecondaryVar by animateColorAsState(targetColors.labelSecondaryVariant, fadeSpec, label = "labelSecVar")
	val animLabelTertiary by animateColorAsState(targetColors.labelTertiary, fadeSpec, label = "labelTertiary")
	val animOnPrimary by animateColorAsState(safeOnPrimary, fadeSpec, label = "onPri")
	val animPrimaryText by animateColorAsState(safePrimaryText, fadeSpec, label = "priText")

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
		labelPrimary = animLabelPrimary,
		labelSecondary = animLabelSecondary,
		labelSecondaryVariant = animLabelSecondaryVar,
		labelTertiary = animLabelTertiary,
		onPrimary = animOnPrimary,
		primaryText = animPrimaryText,
	)

	COUITheme(colors = resolvedColors) {
		CompositionLocalProvider(
			LocalIsDarkTheme provides darkTheme,
			LocalIsOledTheme provides isOled,
			LocalUltraPaletteColors provides ultraPaletteColors,
			LocalContentColor provides animLabelPrimary,
		) {
			content()
		}
	}
}
