package com.sapuseven.untis.core.ui.branding

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.ui.R
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.LocalUltraCardBorderEnabled
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraPressScale
import com.sapuseven.untis.core.ui.common.ultraSmoothSpring
import com.sapuseven.untis.core.ui.common.ultraSpring
import com.sapuseven.untis.core.ui.theme.UntisAubergine
import com.sapuseven.untis.core.ui.theme.UntisClassicOrange
import com.sapuseven.untis.core.ui.theme.UntisSunburstOrange
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.ChevronForward
import top.yukonga.miuix.kmp.theme.MiuixTheme

enum class AppBrand(
	val isOfficialUntis: Boolean,
	val logoVariant: Int,
	val defaultThemeColor: Color,
	@StringRes val appNameRes: Int,
	val aliasClassName: String,
) {
	ULTRA_UNTIS(
		isOfficialUntis = false,
		logoVariant = -1,
		defaultThemeColor = UntisAubergine,
		appNameRes = R.string.app_name_ultrauntis,
		aliasClassName = "com.sapuseven.untis.LauncherUltraUntis",
	),
	OFFICIAL_UNTIS_CLASSIC(
		isOfficialUntis = true,
		logoVariant = 0,
		defaultThemeColor = UntisClassicOrange,
		appNameRes = R.string.app_name_untis,
		aliasClassName = "com.sapuseven.untis.LauncherOfficialUntisClassic",
	),
	OFFICIAL_UNTIS_SUNBURST(
		isOfficialUntis = true,
		logoVariant = 1,
		defaultThemeColor = UntisSunburstOrange,
		appNameRes = R.string.app_name_untis,
		aliasClassName = "com.sapuseven.untis.LauncherOfficialUntisSunburst",
	),
	OFFICIAL_UNTIS(
		isOfficialUntis = true,
		logoVariant = 2,
		defaultThemeColor = UntisAubergine,
		appNameRes = R.string.app_name_untis,
		aliasClassName = "com.sapuseven.untis.LauncherOfficialUntis",
	);

	val isClassicUntisLogo: Boolean get() = logoVariant == 0

	companion object {
		fun fromSettings(disguiseAsUntis: Boolean, untisLogoVariant: Int): AppBrand = when {
			!disguiseAsUntis -> ULTRA_UNTIS
			untisLogoVariant == 0 -> OFFICIAL_UNTIS_CLASSIC
			untisLogoVariant == 1 -> OFFICIAL_UNTIS_SUNBURST
			else -> OFFICIAL_UNTIS
		}

		fun fromDisguiseFlag(disguiseAsUntis: Boolean): AppBrand =
			fromSettings(disguiseAsUntis, untisLogoVariant = 2)
	}
}

val LocalAppBrand = compositionLocalOf { AppBrand.ULTRA_UNTIS }
val LocalIsDarkTheme = compositionLocalOf { false }
val LocalIsOledTheme = compositionLocalOf { false }

@Composable
fun AppBrand.displayName(): String = stringResource(appNameRes)

object AppIdentityManager {
	fun applyBrand(context: Context, brand: AppBrand) {
		val pm = context.packageManager
		val packageName = context.packageName
		val targetComponent = ComponentName(packageName, brand.aliasClassName)

		val targetState = pm.getComponentEnabledSetting(targetComponent)
		val targetEffectivelyEnabled = targetState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
			(brand == AppBrand.ULTRA_UNTIS && targetState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)

		// Enable target first so the user is never left without a launcher entry.
		if (!targetEffectivelyEnabled) {
			pm.setComponentEnabledSetting(
				targetComponent,
				PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
				PackageManager.DONT_KILL_APP,
			)
		}

		AppBrand.entries.filter { it != brand }.forEach { otherBrand ->
			val otherComponent = ComponentName(packageName, otherBrand.aliasClassName)
			val otherState = pm.getComponentEnabledSetting(otherComponent)
			val otherEffectivelyDisabled = otherState == PackageManager.COMPONENT_ENABLED_STATE_DISABLED ||
				(otherBrand != AppBrand.ULTRA_UNTIS && otherState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
			if (!otherEffectivelyDisabled) {
				pm.setComponentEnabledSetting(
					otherComponent,
					PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
					PackageManager.DONT_KILL_APP,
				)
			}
		}
	}
}

@Composable
fun BrandWordmark(
	modifier: Modifier = Modifier,
	brand: AppBrand = LocalAppBrand.current,
	iconSize: Dp = 32.dp,
	wordmarkHeight: Dp = 30.dp,
	textSize: TextUnit = 22.sp,
	isDarkTheme: Boolean = LocalIsDarkTheme.current,
	showIconWithOfficialLogo: Boolean = false,
	textColor: Color = MiuixTheme.colorScheme.onBackground,
) {
	if (brand.isOfficialUntis) {
		Row(
			modifier = modifier,
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.spacedBy(10.dp),
		) {
			if (showIconWithOfficialLogo) {
				val iconRes = when (brand.logoVariant) {
					0 -> R.drawable.ic_brand_untis_classic_icon
					1 -> R.drawable.ic_brand_untis_sunburst_icon
					else -> R.drawable.ic_brand_untis_aubergine_icon
				}
				Image(
					painter = painterResource(id = iconRes),
					contentDescription = null,
					modifier = Modifier.size(iconSize),
				)
			}
			val logoRes = if (isDarkTheme) {
				R.drawable.ic_brand_untis_wordmark_light
			} else {
				R.drawable.ic_brand_untis_wordmark_aubergine
			}
			Image(
				painter = painterResource(id = logoRes),
				contentDescription = stringResource(brand.appNameRes),
				contentScale = ContentScale.FillHeight,
				modifier = Modifier.height(wordmarkHeight),
			)
		}
	} else {
		Row(
			modifier = modifier,
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.spacedBy(10.dp),
		) {
			Image(
				painter = painterResource(id = R.drawable.ic_brand_ultrauntis_icon),
				contentDescription = null,
				modifier = Modifier.size(iconSize),
			)
			Text(
				text = stringResource(brand.appNameRes),
				fontSize = textSize,
				fontWeight = FontWeight.Bold,
				color = textColor,
			)
		}
	}
}

/**
 * Modern wide vector wordmark matching the About / Settings editorial banner (`ultrauntis` or disguised `untis`).
 */
@Composable
fun BrandWideWordmark(
	modifier: Modifier = Modifier,
	brand: AppBrand = LocalAppBrand.current,
	isDarkTheme: Boolean = LocalIsDarkTheme.current,
	height: Dp = 36.dp,
) {
	val wordmarkRes = when {
		brand.isOfficialUntis && isDarkTheme -> R.drawable.ic_brand_untis_wordmark_light
		brand.isOfficialUntis -> R.drawable.ic_brand_untis_wordmark_aubergine
		isDarkTheme -> R.drawable.ic_brand_ultrauntis_wordmark_light
		else -> R.drawable.ic_brand_ultrauntis_wordmark_aubergine
	}
	Image(
		painter = painterResource(id = wordmarkRes),
		contentDescription = stringResource(brand.appNameRes),
		contentScale = ContentScale.FillHeight,
		modifier = modifier.height(height),
	)
}

/**
 * Wide editorial brand banner displaying the full custom wide `ultrauntis` (or official `untis`)
 * vector wordmark spanning cleanly across the Settings header and About screen.
 */
@Composable
fun BrandHeroBanner(
	modifier: Modifier = Modifier,
	subtitle: String = "Schedule · Ultra Glass · Identity",
	brand: AppBrand = LocalAppBrand.current,
	isDarkTheme: Boolean = LocalIsDarkTheme.current,
	isOledTheme: Boolean = LocalIsOledTheme.current,
	onClick: (() -> Unit)? = null,
	onHoldPreview: (() -> Unit)? = null,
	showChevron: Boolean = onClick != null,
	chevronOffsetX: Dp = 0.dp,
) {
	val layoutDirection = LocalLayoutDirection.current
	val speedScale = LocalAnimationSpeedScale.current
	val showCardBorder = LocalUltraCardBorderEnabled.current
	val heroShape = remember { SquircleShape(26.dp) }
	val baseCard = UltraPalette.card(isDarkTheme, isOledTheme)
	val hairline = UltraPalette.hairline(isDarkTheme, isOledTheme)
	val wordmarkRes = when {
		brand.isOfficialUntis && isDarkTheme -> R.drawable.ic_brand_untis_wordmark_light
		brand.isOfficialUntis -> R.drawable.ic_brand_untis_wordmark_aubergine
		isDarkTheme -> R.drawable.ic_brand_ultrauntis_wordmark_light
		else -> R.drawable.ic_brand_ultrauntis_wordmark_aubergine
	}
	val logoHeight = if (brand.isOfficialUntis) 48.dp else 44.dp
	val performHaptic = rememberUltraHaptics()
	val interactionSource = remember { MutableInteractionSource() }
	val isPressed by interactionSource.collectIsPressedAsState()
	val holdArrowOffset = remember { Animatable(0f) }
	var holdPreviewTriggered by remember { mutableStateOf(false) }

	LaunchedEffect(isPressed, onClick, onHoldPreview) {
		if (isPressed && onClick != null) {
			holdPreviewTriggered = false
			if (onHoldPreview != null) {
				val nudgeJob = launch {
					holdArrowOffset.animateTo(
						targetValue = 4.5f,
						animationSpec = ultraSpring(dampingRatio = 0.72f, baseStiffness = 520f, speedScale = speedScale),
					)
					holdArrowOffset.animateTo(
						targetValue = 8.5f,
						animationSpec = tween(durationMillis = 1750, easing = LinearOutSlowInEasing),
					)
				}
				delay(1900L)
				nudgeJob.cancel()
				holdPreviewTriggered = true
				performHaptic(UltraHaptic.Confirm)
				onHoldPreview()
			} else {
				holdArrowOffset.animateTo(
					targetValue = 4.5f,
					animationSpec = ultraSpring(dampingRatio = 0.72f, baseStiffness = 520f, speedScale = speedScale),
				)
			}
		} else {
			holdArrowOffset.animateTo(
				targetValue = 0f,
				animationSpec = ultraSmoothSpring(speedScale = speedScale),
			)
		}
	}

	Box(
		modifier = modifier
			.fillMaxWidth()
			.then(
				if (onClick != null) Modifier.ultraPressScale(interactionSource, pressedScale = 0.985f, bouncy = false)
				else Modifier
			)
			.clip(heroShape)
			.background(baseCard)
			.drawBehind {
				val primaryAccent = brand.defaultThemeColor
				val aubergineGlow = primaryAccent.copy(alpha = if (isOledTheme) 0.16f else if (isDarkTheme) 0.26f else 0.10f)
				val coralGlow = Color(0xFFFF5E3D).copy(alpha = if (isOledTheme) 0.09f else if (isDarkTheme) 0.14f else 0.07f)
				drawCircle(
					brush = Brush.radialGradient(
						colors = listOf(coralGlow, Color.Transparent),
						center = Offset(size.width * 0.18f, size.height * 0.25f),
						radius = size.width * 0.55f,
					),
					radius = size.width * 0.55f,
					center = Offset(size.width * 0.18f, size.height * 0.25f),
				)
				drawCircle(
					brush = Brush.radialGradient(
						colors = listOf(aubergineGlow, Color.Transparent),
						center = Offset(size.width * 0.85f, size.height * 0.78f),
						radius = size.width * 0.60f,
					),
					radius = size.width * 0.60f,
					center = Offset(size.width * 0.85f, size.height * 0.78f),
				)
			}
			.then(
				if (onClick != null) {
					Modifier.clickable(
						interactionSource = interactionSource,
						indication = LocalIndication.current,
						onClick = {
							if (holdPreviewTriggered) {
								holdPreviewTriggered = false
								return@clickable
							}
							performHaptic(UltraHaptic.Tap)
							onClick()
						},
					)
				} else {
					Modifier
				}
			)
			.then(if (showCardBorder) Modifier.border(0.75.dp, hairline, heroShape) else Modifier)
			.padding(horizontal = 20.dp, vertical = 22.dp)
	) {
		Column(
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(12.dp),
			modifier = Modifier.fillMaxWidth()
		) {
			Image(
				painter = painterResource(id = wordmarkRes),
				contentDescription = stringResource(brand.appNameRes),
				contentScale = ContentScale.Fit,
				modifier = Modifier
					.fillMaxWidth()
					.height(logoHeight),
			)

			Row(
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.spacedBy(6.dp),
			) {
				Text(
					text = subtitle,
					fontSize = 12.sp,
					fontWeight = FontWeight.Medium,
					color = UltraPalette.textSecondary(isDarkTheme),
				)
				if (showChevron) {
					val resolvedChevronOffset = chevronOffsetX + holdArrowOffset.value.dp
					Icon(
						imageVector = MiuixIcons.Glass.ChevronForward,
						contentDescription = null,
						tint = UltraPalette.textMuted(isDarkTheme),
						modifier = Modifier
							.size(13.dp)
							.graphicsLayer {
								translationX = resolvedChevronOffset.toPx() * if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
							},
					)
				}
			}
		}
	}
}
