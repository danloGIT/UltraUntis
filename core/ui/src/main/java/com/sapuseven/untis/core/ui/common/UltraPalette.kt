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
