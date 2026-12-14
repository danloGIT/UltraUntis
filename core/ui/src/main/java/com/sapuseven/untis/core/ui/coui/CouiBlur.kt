package com.sapuseven.untis.core.ui.coui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import io.github.suqi8.coui.kmp.blur.Backdrop
import io.github.suqi8.coui.kmp.blur.LayerBackdrop
import io.github.suqi8.coui.kmp.blur.MaterialBlendMode
import io.github.suqi8.coui.kmp.blur.MaterialBlurStyle
import io.github.suqi8.coui.kmp.blur.ViewBlurStyle
import io.github.suqi8.coui.kmp.blur.couiMaterialBlur
import io.github.suqi8.coui.kmp.blur.couiViewBlur
import io.github.suqi8.coui.kmp.blur.isRuntimeShaderSupported
import io.github.suqi8.coui.kmp.blur.rememberLayerBackdrop
import io.github.suqi8.coui.kmp.effect.LocalCOUIMaterialEffectEnabled
import io.github.suqi8.coui.kmp.effect.LocalMaterialBackdrop
import io.github.suqi8.coui.kmp.effect.LocalPopupMaterialBlur
import io.github.suqi8.coui.kmp.effect.MaterialBackdropProvider
import io.github.suqi8.coui.kmp.effect.MaterialBackdropSpec
import io.github.suqi8.coui.kmp.effect.MaterialBlurBlendMode
import io.github.suqi8.coui.kmp.effect.MaterialBlurProvider
import io.github.suqi8.coui.kmp.effect.MaterialBlurSpec
import io.github.suqi8.coui.kmp.theme.COUITheme

/** Whether COUI 17 runtime material blur is enabled across the UI. */
val LocalCouiBlurEnabled = staticCompositionLocalOf { true }

/** The COUI [LayerBackdrop] recording the current page so bars, dialogs, sheets, and menus can blur it. */
val LocalCouiBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }

/** Returns a backdrop recording a page over the window background, or null when COUI blur is off/unsupported. */
@Composable
fun rememberCouiPageBackdrop(): LayerBackdrop? {
	if (!LocalCouiBlurEnabled.current || !isRuntimeShaderSupported()) return null
	val background = COUITheme.colorScheme.backgroundWithCard
	return rememberLayerBackdrop {
		drawRect(background)
		drawContent()
	}
}

/** Bridges a backdrop to COUI's `LocalMaterialBackdrop` (buttons, floating bars, FAB, toolbar). */
@Composable
fun rememberMaterialBackdropProvider(backdrop: Backdrop?): MaterialBackdropProvider? {
	val active = LocalCouiBlurEnabled.current && backdrop != null && isRuntimeShaderSupported()
	return remember(backdrop, active) {
		if (active && backdrop != null) {
			MaterialBackdropProvider { spec, shape ->
				Modifier.couiViewBlur(backdrop = backdrop, style = spec.toViewBlurStyle(), shape = shape)
			}
		} else {
			null
		}
	}
}

/** Bridges a backdrop to COUI's `LocalPopupMaterialBlur` (dropdowns, list popups, context menus). */
@Composable
fun rememberPopupMaterialBlur(backdrop: Backdrop?): MaterialBlurProvider? {
	val active = LocalCouiBlurEnabled.current && backdrop != null && isRuntimeShaderSupported()
	return remember(backdrop, active) {
		if (active && backdrop != null) {
			MaterialBlurProvider { spec, shape ->
				Modifier.couiMaterialBlur(backdrop = backdrop, style = spec.toMaterialBlurStyle(), shape = shape)
			}
		} else {
			null
		}
	}
}

/** Provides COUI 17 material blur locals for pages and floating overlays. */
@Composable
fun ProvideCouiBlur(
	backdrop: LayerBackdrop?,
	enabled: Boolean = LocalCouiBlurEnabled.current,
	content: @Composable () -> Unit,
) {
	val materialBackdrop = if (enabled) rememberMaterialBackdropProvider(backdrop) else null
	val popupBlur = if (enabled) rememberPopupMaterialBlur(backdrop) else null
	CompositionLocalProvider(
		LocalCouiBlurEnabled provides enabled,
		LocalCouiBackdrop provides backdrop,
		LocalCOUIMaterialEffectEnabled provides enabled,
		LocalMaterialBackdrop provides materialBackdrop,
		LocalPopupMaterialBlur provides popupBlur,
	) {
		content()
	}
}

/** Provides material/popup blur only for slots sitting outside the recorded page layer. */
@Composable
fun ProvideCouiSlotBlur(
	backdrop: LayerBackdrop?,
	content: @Composable () -> Unit,
) {
	val enabled = LocalCouiBlurEnabled.current
	val materialBackdrop = if (enabled) rememberMaterialBackdropProvider(backdrop) else null
	val popupBlur = if (enabled) rememberPopupMaterialBlur(backdrop) else null
	CompositionLocalProvider(
		LocalCouiBackdrop provides backdrop,
		LocalMaterialBackdrop provides materialBackdrop,
		LocalPopupMaterialBlur provides popupBlur,
	) {
		content()
	}
}

@Immutable
class PanelBlur(
	val backgroundModifier: Modifier,
	val backgroundColor: Color,
)

/**
 * Returns the COUI 17 blurred panel configuration for dialogs/sheets using [LocalCouiBackdrop],
 * or null when blur is unavailable (caller keeps opaque COUI surface).
 */
@Composable
fun panelBlur(style: (isDark: Boolean) -> MaterialBlurStyle): PanelBlur? {
	val backdrop = LocalCouiBackdrop.current
	if (!LocalCouiBlurEnabled.current || backdrop == null || !isRuntimeShaderSupported()) return null
	return PanelBlur(
		backgroundModifier = Modifier.couiMaterialBlur(
			backdrop = backdrop,
			style = style(COUITheme.colorScheme.isDark),
		),
		backgroundColor = Color.Transparent,
	)
}

private fun MaterialBackdropSpec.toViewBlurStyle(): ViewBlurStyle = ViewBlurStyle(
	blurRadiusPx = blurRadiusPx,
	layer1 = layer1,
	mode1 = mode1,
	layer2 = layer2,
	mode2 = mode2,
)

private fun MaterialBlurSpec.toMaterialBlurStyle(): MaterialBlurStyle = MaterialBlurStyle(
	blurRadiusPx = blurRadiusPx,
	mixColor = mixColor,
	blendColor = blendColor,
	blendMode = when (blendMode) {
		MaterialBlurBlendMode.Overlay -> MaterialBlendMode.Overlay
		MaterialBlurBlendMode.ColorDodge -> MaterialBlendMode.ColorDodge
		MaterialBlurBlendMode.GlowOverlay -> MaterialBlendMode.GlowOverlay
		MaterialBlurBlendMode.GlowColorDodge -> MaterialBlendMode.GlowColorDodge
	},
)
