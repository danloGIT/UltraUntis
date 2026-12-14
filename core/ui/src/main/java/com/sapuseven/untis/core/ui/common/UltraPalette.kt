package com.sapuseven.untis.core.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.branding.LocalIsOledTheme
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.LocalContentColor as CouiLocalContentColor

@Immutable
data class UltraPaletteColors(
	val textPrimary: Color,
	val textSecondary: Color,
	val textMuted: Color,
)

val LocalUltraPaletteColors = compositionLocalOf<UltraPaletteColors?> { null }

/**
 * Swiss-timetable & graphite / OLED-black / warm-paper neutral ramp.
 * All tokens react live to both dark mode and true `#000000` OLED mode.
 */
object UltraPalette {
	@Composable
	fun canvas(isDark: Boolean, isOled: Boolean = LocalIsOledTheme.current): Color = when {
		isDark && isOled -> Color.Black
		isDark -> Color(0xFF121214)
		else -> Color(0xFFF6F6F3)
	}

	@Composable
	fun rail(isDark: Boolean, isOled: Boolean = LocalIsOledTheme.current): Color = when {
		isDark && isOled -> Color.Black
		isDark -> Color(0xFF0E0E10)
		else -> Color(0xFFEFEFEC)
	}

	@Composable
	fun card(isDark: Boolean, isOled: Boolean = LocalIsOledTheme.current): Color = when {
		isDark && isOled -> Color(0xFF0C0C0F)
		isDark -> Color(0xFF1A1A1E)
		else -> Color(0xFFFFFFFF)
	}

	@Composable
	fun raised(isDark: Boolean, isOled: Boolean = LocalIsOledTheme.current): Color = when {
		isDark && isOled -> Color(0xFF16161C)
		isDark -> Color(0xFF242429)
		else -> Color(0xFFECECE8)
	}

	@Composable
	fun hairline(isDark: Boolean, isOled: Boolean = LocalIsOledTheme.current): Color = when {
		isDark && isOled -> Color.White.copy(alpha = 0.11f)
		isDark -> Color.White.copy(alpha = 0.08f)
		else -> Color.Black.copy(alpha = 0.08f)
	}

	internal fun staticTextPrimary(isDark: Boolean): Color =
		if (isDark) Color(0xFFEFEFF2) else Color(0xFF161618)

	internal fun staticTextSecondary(isDark: Boolean): Color =
		if (isDark) Color(0xFFA8A8B2) else Color(0xFF4E4E56)

	internal fun staticTextMuted(isDark: Boolean): Color =
		if (isDark) Color(0xFF83838D) else Color(0xFF6B6B74)

	@Composable
	fun textPrimary(isDark: Boolean): Color =
		if (isDark == LocalIsDarkTheme.current) {
			LocalUltraPaletteColors.current?.textPrimary ?: staticTextPrimary(isDark)
		} else {
			staticTextPrimary(isDark)
		}

	@Composable
	fun textSecondary(isDark: Boolean): Color =
		if (isDark == LocalIsDarkTheme.current) {
			LocalUltraPaletteColors.current?.textSecondary ?: staticTextSecondary(isDark)
		} else {
			staticTextSecondary(isDark)
		}

	@Composable
	fun textMuted(isDark: Boolean): Color =
		if (isDark == LocalIsDarkTheme.current) {
			LocalUltraPaletteColors.current?.textMuted ?: staticTextMuted(isDark)
		} else {
			staticTextMuted(isDark)
		}

	/**
	 * Guarantees readable contrast against [background] (composited over [surface]) so text
	 * never becomes unreadable or dark-on-dark / light-on-light.
	 */
	fun ensureReadableTextColor(
		preferred: Color? = null,
		background: Color,
		surface: Color,
	): Color {
		val opaqueSurface = surface.copy(alpha = 1f)
		val resolvedBg = if (background == Color.Transparent) {
			opaqueSurface
		} else {
			background.compositeOver(opaqueSurface)
		}
		val bgArgb = resolvedBg.toArgb()
		if (preferred != null && preferred != Color.Unspecified) {
			val preferredArgb = preferred.copy(alpha = 1f).toArgb()
			if (ColorUtils.calculateContrast(preferredArgb, bgArgb) >= 4.5) {
				return preferred.copy(alpha = 1f)
			}
		}
		val darkInk = Color(0xFF141414)
		val lightInk = Color.White
		val darkContrast = ColorUtils.calculateContrast(darkInk.toArgb(), bgArgb)
		val lightContrast = ColorUtils.calculateContrast(lightInk.toArgb(), bgArgb)
		return if (darkContrast >= lightContrast) darkInk else lightInk
	}
}

val LocalUltraContentColor get() = CouiLocalContentColor

@Immutable
data class UltraColorScheme(
	val primary: Color,
	val onPrimary: Color,
	val primaryContainer: Color,
	val onPrimaryContainer: Color,
	val secondary: Color,
	val secondaryVariant: Color,
	val secondaryContainer: Color,
	val onSecondaryContainer: Color,
	val tertiaryContainer: Color,
	val onTertiaryContainer: Color,
	val background: Color,
	val onBackground: Color,
	val surface: Color,
	val onSurface: Color,
	val surfaceVariant: Color,
	val surfaceContainer: Color,
	val surfaceContainerHigh: Color,
	val surfaceContainerHighest: Color,
	val onSurfaceSecondary: Color,
	val onSurfaceVariantSummary: Color,
	val onSurfaceVariantActions: Color,
	val disabledOnSurface: Color,
	val dividerLine: Color,
	val outline: Color,
	val error: Color,
	val onError: Color,
	val errorContainer: Color,
	val onErrorContainer: Color,
	val windowDimming: Color,
	val cardBackground: Color,
	val backgroundWithCard: Color,
	val isDark: Boolean,
)

@Immutable
data class UltraTextStyles(
	val displayS: androidx.compose.ui.text.TextStyle,
	val displayXS: androidx.compose.ui.text.TextStyle,
	val headlineL: androidx.compose.ui.text.TextStyle,
	val headlineM: androidx.compose.ui.text.TextStyle,
	val headlineS: androidx.compose.ui.text.TextStyle,
	val headlineXS: androidx.compose.ui.text.TextStyle,
	val bodyXL: androidx.compose.ui.text.TextStyle,
	val bodyL: androidx.compose.ui.text.TextStyle,
	val bodyM: androidx.compose.ui.text.TextStyle,
	val bodyS: androidx.compose.ui.text.TextStyle,
	val bodyXS: androidx.compose.ui.text.TextStyle,
	val buttonL: androidx.compose.ui.text.TextStyle,
	val buttonM: androidx.compose.ui.text.TextStyle,
	val buttonS: androidx.compose.ui.text.TextStyle,
	val description: androidx.compose.ui.text.TextStyle,
	val caption: androidx.compose.ui.text.TextStyle,
	val tag: androidx.compose.ui.text.TextStyle,
) {
	val body1 get() = bodyL
	val body2 get() = bodyM
	val footnote1 get() = bodyS
	val footnote2 get() = bodyXS
	val subtitle get() = buttonM
	val title2 get() = displayXS
	val title3 get() = headlineM
	val title4 get() = headlineS
}

/**
 * Skin-agnostic palette and typography facade currently backed by COUI 17 ([COUITheme]).
 */
object UltraTheme {
	val colorScheme: UltraColorScheme
		@Composable get() {
			val c = COUITheme.colorScheme
			val isOled = LocalIsOledTheme.current && c.isDark
			return UltraColorScheme(
				primary = c.primary,
				onPrimary = c.onPrimary,
				primaryContainer = c.secondary,
				onPrimaryContainer = c.primaryText,
				secondary = c.labelSecondary,
				secondaryVariant = c.secondaryVariant,
				secondaryContainer = c.secondaryContainer,
				onSecondaryContainer = c.primaryText,
				tertiaryContainer = c.secondary,
				onTertiaryContainer = c.primaryText,
				background = if (isOled) Color.Black else c.backgroundWithCard,
				onBackground = c.labelPrimary,
				surface = if (isOled) Color.Black else c.backgroundWithCard,
				onSurface = c.labelPrimary,
				surfaceVariant = if (isOled) Color(0xFF0E0E12) else c.card,
				surfaceContainer = if (isOled) Color(0xFF0C0C0F) else c.cardBackground,
				surfaceContainerHigh = if (isOled) Color(0xFF14141A) else c.backgroundElevated,
				surfaceContainerHighest = if (isOled) Color(0xFF1C1C24) else c.cardPressed,
				onSurfaceSecondary = c.labelSecondary,
				onSurfaceVariantSummary = c.labelSecondaryVariant,
				onSurfaceVariantActions = c.labelTertiary,
				disabledOnSurface = c.disabledNeutral,
				dividerLine = c.divider,
				outline = c.outline,
				error = c.error,
				onError = c.onError,
				errorContainer = c.errorTextBg,
				onErrorContainer = c.error,
				windowDimming = c.mask,
				cardBackground = if (isOled) Color(0xFF0C0C0F) else c.cardBackground,
				backgroundWithCard = if (isOled) Color.Black else c.backgroundWithCard,
				isDark = c.isDark,
			)
		}

	val textStyles: UltraTextStyles
		@Composable get() {
			val t = COUITheme.textStyles
			return UltraTextStyles(
				displayS = t.displayS,
				displayXS = t.displayXS,
				headlineL = t.headlineL,
				headlineM = t.headlineM,
				headlineS = t.headlineS,
				headlineXS = t.headlineXS,
				bodyXL = t.bodyXL,
				bodyL = t.bodyL,
				bodyM = t.bodyM,
				bodyS = t.bodyS,
				bodyXS = t.bodyXS,
				buttonL = t.buttonL,
				buttonM = t.buttonM,
				buttonS = t.buttonS,
				description = t.description,
				caption = t.caption,
				tag = t.tag,
			)
		}
}
