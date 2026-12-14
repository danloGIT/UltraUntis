package com.sapuseven.untis.feature.timetable

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.domain.navigation.FeatureRouteItem
import com.sapuseven.untis.core.ui.common.UltraDockItem
import com.sapuseven.untis.core.ui.common.UltraGlassFloatingDock
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraButtonEdgeGlow
import com.sapuseven.untis.core.ui.common.ultraPressScale
import com.sapuseven.untis.core.ui.functional.bottomInsets
import com.sapuseven.untis.core.ui.glass.Backdrop
import com.sapuseven.untis.core.ui.glass.ultraSurface
import com.sapuseven.untis.core.ui.common.UltraButtonDefaults
import com.sapuseven.untis.core.ui.common.UltraIcon
import com.sapuseven.untis.core.ui.common.UltraIcons
import com.sapuseven.untis.core.ui.common.UltraText
import com.sapuseven.untis.core.ui.common.UltraTextButton
import com.sapuseven.untis.core.ui.common.UltraTheme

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
			.ultraSurface(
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
			UltraText(
				text = stringResource(id = R.string.feature_timetable_loading_failed),
				fontSize = 16.sp,
				fontWeight = FontWeight.SemiBold,
				color = UltraTheme.colorScheme.error
			)
			UltraText(
				text = pageError,
				fontSize = 13.sp,
				textAlign = TextAlign.Center,
				color = UltraPalette.textSecondary(isDark)
			)
			UltraTextButton(
				text = stringResource(id = R.string.feature_timetable_reload),
				colors = UltraButtonDefaults.textButtonColorsPrimary(),
				onClick = onRetry,
				modifier = Modifier
					.fillMaxWidth()
					.ultraButtonEdgeGlow(shape = RoundedCornerShape(14.dp), isDark = isDark)
			)
			UltraTextButton(
				text = stringResource(id = R.string.feature_timetable_elementpicker_timetable_select),
				onClick = onSelectTimetable,
				modifier = Modifier.fillMaxWidth()
			)
			if (showPersonalTimetableButton) {
				UltraTextButton(
					text = stringResource(id = R.string.feature_timetable_personal_timetable),
					onClick = onOpenPersonalTimetable,
					modifier = Modifier.fillMaxWidth()
				)
			}
		}
	}
}

@Composable
internal fun BoxScope.TimetableJumpToTodayPill(
	visible: Boolean,
	backdrop: Backdrop?,
	isDark: Boolean,
	onJumpToToday: () -> Unit,
) {
	AnimatedVisibility(
		visible = visible,
		enter = scaleIn(
			initialScale = 0.85f,
			animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f),
		) + slideInVertically { it / 2 } + fadeIn(),
		exit = scaleOut(targetScale = 0.85f) + slideOutVertically { it / 2 } + fadeOut(),
		modifier = Modifier
			.align(Alignment.BottomCenter)
			.bottomInsets()
			.padding(bottom = 74.dp),
	) {
		val todayInteraction = remember { MutableInteractionSource() }
		val performTodayHaptic = rememberUltraHaptics()
		val todayShape = remember { RoundedCornerShape(50) }
		Row(
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.spacedBy(6.dp),
			modifier = Modifier
				// Keep shadow padding inside AnimatedVisibility's layer so its halo never clips into a box while fading in
				.padding(16.dp)
				.ultraPressScale(todayInteraction, pressedScale = 0.94f)
				.ultraSurface(
					backdrop = backdrop,
					shape = todayShape,
					blurRadius = 5.dp,
					refractionHeight = 16.dp,
					refractionAmount = 26.dp,
					chromaticAberration = true,
					isOverlay = true,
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
				.padding(horizontal = 16.dp, vertical = 8.dp)
		) {
			UltraIcon(
				imageVector = UltraIcons.Date,
				contentDescription = stringResource(id = R.string.feature_timetable_dialog_datepicker_button_today),
				tint = UltraTheme.colorScheme.primary,
				modifier = Modifier.size(14.dp)
			)
			UltraText(
				text = stringResource(id = R.string.feature_timetable_dialog_datepicker_button_today),
				fontSize = 12.sp,
				fontWeight = FontWeight.SemiBold,
				color = UltraTheme.colorScheme.primary
			)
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
				icon = { tint ->
					UltraIcon(
						imageVector = UltraIcons.Date,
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
					icon = { tint ->
						UltraIcon(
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
