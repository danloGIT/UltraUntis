package com.sapuseven.untis.feature.timetable

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.domain.navigation.FeatureRouteItem
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraDockItem
import com.sapuseven.untis.core.ui.common.UltraGlassFloatingDock
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraButtonEdgeGlow
import com.sapuseven.untis.core.ui.common.ultraGlowGradientSurface
import com.sapuseven.untis.core.ui.common.ultraNoBounceSpring
import com.sapuseven.untis.core.ui.common.ultraPressScale
import com.sapuseven.untis.core.ui.common.ultraSmoothSpring
import com.sapuseven.untis.core.ui.common.ultraTween
import com.sapuseven.untis.core.ui.functional.bottomInsets
import com.sapuseven.untis.core.ui.glass.Backdrop
import com.sapuseven.untis.core.ui.glass.ultraLiquidGlass
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.ChevronForward
import top.yukonga.miuix.kmp.icon.glass.Date
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun BoxScope.TimetableErrorCard(
	pageError: String,
	startPadding: Dp,
	backdrop: Backdrop?,
	isDark: Boolean,
	showPersonalTimetableButton: Boolean,
	onRetry: () -> Unit,
	onSelectTimetable: () -> Unit,
	onOpenPersonalTimetable: () -> Unit,
) {
	Box(
		modifier = Modifier
			.align(Alignment.Center)
			.padding(start = startPadding + 12.dp, end = 12.dp)
			.ultraLiquidGlass(
				backdrop = backdrop,
				shape = RoundedCornerShape(22.dp),
				blurRadius = 20.dp,
				refractionHeight = 12.dp,
				refractionAmount = 16.dp,
				chromaticAberration = false,
				isOverlay = true,
				fallbackColor = UltraPalette.card(isDark).copy(alpha = 0.94f),
			)
			.padding(20.dp)
	) {
		Column(
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(10.dp),
			modifier = Modifier.fillMaxWidth()
		) {
			Text(
				text = stringResource(id = R.string.feature_timetable_loading_failed),
				fontSize = 16.sp,
				fontWeight = FontWeight.SemiBold,
				color = MiuixTheme.colorScheme.error
			)
			Text(
				text = pageError,
				fontSize = 13.sp,
				textAlign = TextAlign.Center,
				color = UltraPalette.textSecondary(isDark)
			)
			TextButton(
				text = stringResource(id = R.string.feature_timetable_reload),
				colors = ButtonDefaults.textButtonColorsPrimary(),
				onClick = onRetry,
				modifier = Modifier
					.fillMaxWidth()
					.ultraButtonEdgeGlow(shape = RoundedCornerShape(14.dp), isDark = isDark)
			)
			TextButton(
				text = stringResource(id = R.string.feature_timetable_elementpicker_timetable_select),
				onClick = onSelectTimetable,
				modifier = Modifier
					.fillMaxWidth()
					.ultraGlowGradientSurface(isPrimary = false, isDark = isDark)
			)
			if (showPersonalTimetableButton) {
				TextButton(
					text = stringResource(id = R.string.feature_timetable_personal_timetable),
					onClick = onOpenPersonalTimetable,
					modifier = Modifier
						.fillMaxWidth()
						.ultraGlowGradientSurface(isPrimary = false, isDark = isDark)
				)
			}
		}
	}
}

@Composable
internal fun BoxScope.TimetableJumpToTodayPill(
	visible: Boolean,
	pageOffset: Int = 1,
	backdrop: Backdrop?,
	isDark: Boolean,
	onJumpToToday: () -> Unit,
) {
	val speedScale = LocalAnimationSpeedScale.current
	var lastDirectionOffset by remember { mutableIntStateOf(if (pageOffset != 0) pageOffset else 1) }
	if (pageOffset != 0) {
		lastDirectionOffset = pageOffset
	}
	val todayIsToRight = lastDirectionOffset < 0
	AnimatedVisibility(
		visible = visible,
		enter = scaleIn(
			initialScale = 0.90f,
			animationSpec = ultraSmoothSpring(speedScale = speedScale),
		) + slideInVertically(animationSpec = ultraSmoothSpring(speedScale = speedScale)) { it / 2 } + fadeIn(ultraTween(200, speedScale)),
		exit = scaleOut(targetScale = 0.90f, animationSpec = ultraTween(160, speedScale)) +
			slideOutVertically(animationSpec = ultraTween(180, speedScale)) { it / 2 } +
			fadeOut(ultraTween(150, speedScale)),
		modifier = Modifier
			.align(Alignment.BottomCenter)
			.bottomInsets()
			.padding(bottom = 74.dp),
	) {
		val todayInteraction = remember { MutableInteractionSource() }
		val performTodayHaptic = rememberUltraHaptics()
		val todayShape = remember { RoundedCornerShape(50) }
		val leftArrowAlpha by animateFloatAsState(
			targetValue = if (!todayIsToRight) 1f else 0f,
			animationSpec = ultraTween(160, speedScale),
			label = "todayLeftChevronAlpha",
		)
		val rightArrowAlpha by animateFloatAsState(
			targetValue = if (todayIsToRight) 1f else 0f,
			animationSpec = ultraTween(160, speedScale),
			label = "todayRightChevronAlpha",
		)
		Row(
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
			modifier = Modifier
				// Keep shadow padding inside AnimatedVisibility's layer so its halo never clips into a box while fading in
				.padding(16.dp)
				.widthIn(min = 108.dp)
				.ultraPressScale(todayInteraction, pressedScale = 0.94f)
				.ultraLiquidGlass(
					backdrop = backdrop,
					shape = todayShape,
					blurRadius = 5.dp,
					refractionHeight = 16.dp,
					refractionAmount = 26.dp,
					chromaticAberration = true,
					allowTilt = false,
					fallbackColor = UltraPalette.raised(isDark).copy(alpha = 0.94f),
				)
				.clip(todayShape)
				.clickable(
					interactionSource = todayInteraction,
					indication = LocalIndication.current,
					onClick = {
						performTodayHaptic(UltraHaptic.Tap)
						onJumpToToday()
					},
				)
				.padding(horizontal = 14.dp, vertical = 8.dp)
		) {
			Box(
				contentAlignment = Alignment.Center,
				modifier = Modifier.size(14.dp),
			) {
				Icon(
					imageVector = MiuixIcons.Glass.ChevronForward,
					contentDescription = null,
					tint = MiuixTheme.colorScheme.primary,
					modifier = Modifier
						.size(14.dp)
						.graphicsLayer {
							alpha = leftArrowAlpha
							rotationZ = 180f
						},
				)
			}
			Text(
				text = stringResource(id = R.string.feature_timetable_dialog_datepicker_button_today),
				fontSize = 12.sp,
				fontWeight = FontWeight.SemiBold,
				color = MiuixTheme.colorScheme.primary,
			)
			Box(
				contentAlignment = Alignment.Center,
				modifier = Modifier.size(14.dp),
			) {
				Icon(
					imageVector = MiuixIcons.Glass.ChevronForward,
					contentDescription = null,
					tint = MiuixTheme.colorScheme.primary,
					modifier = Modifier
						.size(14.dp)
						.graphicsLayer {
							alpha = rightArrowAlpha
						},
				)
			}
		}
	}
}

@Composable
internal fun BoxScope.TimetableFloatingDock(
	routes: List<FeatureRouteItem>,
	currentPage: Int,
	backdrop: Backdrop?,
	onJumpToToday: () -> Unit,
	onOpenSwitcherSheet: () -> Unit,
	onNavigate: (Any) -> Unit,
) {
	val scheduleLabel = stringResource(id = R.string.feature_timetable_dock_schedule)
	val dockItems = buildList {
		add(
			UltraDockItem(
				label = scheduleLabel,
				showPressHighlight = false,
				icon = { tint ->
					Icon(
						imageVector = MiuixIcons.Glass.Date,
						contentDescription = scheduleLabel,
						tint = tint,
						modifier = Modifier.size(20.dp)
					)
				}
			)
		)
		routes.forEach { routeItem ->
			val labelText = stringResource(routeItem.label)
			add(
				UltraDockItem(
					label = labelText,
					showPressHighlight = true,
					icon = { tint ->
						Icon(
							painter = painterResource(routeItem.icon),
							contentDescription = labelText,
							tint = tint,
							modifier = Modifier.size(20.dp)
						)
					}
				)
			)
		}
	}

	UltraGlassFloatingDock(
		items = dockItems,
		selectedIndex = 0,
		onSelect = { index ->
			if (index == 0) {
				if (currentPage != 0) {
					onJumpToToday()
				} else {
					onOpenSwitcherSheet()
				}
			} else {
				routes.getOrNull(index - 1)?.let { onNavigate(it.route) }
			}
		},
		backdrop = backdrop,
		modifier = Modifier
			.align(Alignment.BottomCenter)
			.fillMaxWidth()
			.bottomInsets()
			.padding(horizontal = 16.dp, vertical = 12.dp)
	)
}

@Composable
internal fun BoxScope.TimetableResetTesterBar(
	visible: Boolean,
	backdrop: Backdrop?,
	isDark: Boolean,
	onBlurAll: () -> Unit,
	onDone: () -> Unit,
) {
	val speedScale = LocalAnimationSpeedScale.current
	AnimatedVisibility(
		visible = visible,
		enter = scaleIn(
			initialScale = 0.94f,
			animationSpec = ultraNoBounceSpring(speedScale = speedScale),
		) + slideInVertically(animationSpec = ultraNoBounceSpring(speedScale = speedScale)) { it / 2 } + fadeIn(ultraTween(200, speedScale)),
		exit = scaleOut(targetScale = 0.94f, animationSpec = ultraTween(160, speedScale)) +
			slideOutVertically(animationSpec = ultraTween(180, speedScale)) { it / 2 } +
			fadeOut(ultraTween(150, speedScale)),
		modifier = Modifier
			.align(Alignment.BottomCenter)
			.bottomInsets()
			.padding(start = 16.dp, end = 16.dp, bottom = 84.dp),
	) {
		val pillShape = remember { SquircleShape(22.dp) }
		Row(
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.spacedBy(8.dp),
			modifier = Modifier
				.fillMaxWidth()
				.ultraLiquidGlass(
					backdrop = backdrop,
					shape = pillShape,
					blurRadius = 14.dp,
					refractionHeight = 16.dp,
					refractionAmount = 24.dp,
					chromaticAberration = true,
					reactive = true,
					reactiveStrength = 0.60f,
					allowTilt = false,
					fallbackColor = UltraPalette.card(isDark).copy(alpha = 0.96f),
				)
				.padding(horizontal = 12.dp, vertical = 8.dp)
		) {
			Column(modifier = Modifier.weight(1f)) {
				Text(
					text = "Reset Tester",
					fontSize = 13.sp,
					fontWeight = FontWeight.SemiBold,
					color = MiuixTheme.colorScheme.primary,
				)
				Text(
					text = "Tap any lesson to preview blur",
					fontSize = 11.5.sp,
					color = UltraPalette.textSecondary(isDark),
				)
			}
			TextButton(
				text = "Blur All",
				colors = ButtonDefaults.textButtonColors(),
				onClick = onBlurAll,
				modifier = Modifier.ultraGlowGradientSurface(isPrimary = false, isDark = isDark),
			)
			TextButton(
				text = "Done",
				colors = ButtonDefaults.textButtonColorsPrimary(),
				onClick = onDone,
				modifier = Modifier.ultraGlowGradientSurface(isPrimary = true, isDark = isDark),
			)
		}
	}
}
