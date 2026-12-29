package com.sapuseven.untis.feature.timetable

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.ui.common.AmbientGlassCanvas
import com.sapuseven.untis.core.ui.common.InAppTutorialTarget
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraSurfaceCard
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.tutorialTarget
import com.sapuseven.untis.core.ui.common.ultraGlowGradientSurface
import com.sapuseven.untis.core.ui.common.ultraPressBounce
import com.sapuseven.untis.core.ui.common.ultraPressScale
import com.sapuseven.untis.core.ui.common.ultraSpring
import com.sapuseven.untis.core.ui.glass.Backdrop
import com.sapuseven.untis.core.ui.glass.LayerBackdrop
import com.sapuseven.untis.core.ui.glass.layerBackdrop
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.ChevronForward
import top.yukonga.miuix.kmp.icon.glass.Search
import java.time.LocalDate
import java.time.temporal.WeekFields

@Composable
internal fun TimetableAnonymousPlaceholder(
	backdrop: Backdrop?,
	isDark: Boolean,
	onSelectTimetable: () -> Unit,
) {
	val layerBackdropTarget = backdrop as? LayerBackdrop
	Box(
		modifier = Modifier
			.fillMaxSize()
			.then(if (layerBackdropTarget != null) Modifier.layerBackdrop(layerBackdropTarget) else Modifier)
	) {
		AmbientGlassCanvas(modifier = Modifier.fillMaxSize())
	}

	Box(
		contentAlignment = Alignment.Center,
		modifier = Modifier
			.fillMaxSize()
			.padding(24.dp)
	) {
		UltraSurfaceCard(
			cornerRadius = 20.dp,
			insideMargin = PaddingValues(20.dp),
			modifier = Modifier.fillMaxWidth()
		) {
			Column(
				horizontalAlignment = Alignment.CenterHorizontally,
				verticalArrangement = Arrangement.spacedBy(16.dp),
				modifier = Modifier.fillMaxWidth()
			) {
				Text(
					text = stringResource(id = R.string.feature_timetable_main_anonymous_login_info_text),
					fontSize = 15.sp,
					textAlign = TextAlign.Center,
					color = UltraPalette.textSecondary(isDark)
				)
				val anonCtaInteraction = remember { MutableInteractionSource() }
				val anonCtaShape = remember { SquircleShape(12.dp) }
				val performAnonHaptic = rememberUltraHaptics()
				Box(
					contentAlignment = Alignment.Center,
					modifier = Modifier
						.fillMaxWidth()
						.height(46.dp)
						.ultraPressScale(anonCtaInteraction, pressedScale = 0.96f)
						.clip(anonCtaShape)
						.background(UltraPalette.textPrimary(isDark))
						.ultraGlowGradientSurface(shape = anonCtaShape, isPrimary = true, isDark = isDark)
						.clickable(
							interactionSource = anonCtaInteraction,
							indication = LocalIndication.current,
							onClick = {
								performAnonHaptic(UltraHaptic.Tap)
								onSelectTimetable()
							},
						)
				) {
					Text(
						text = stringResource(id = R.string.feature_timetable_elementpicker_timetable_select),
						fontSize = 14.sp,
						fontWeight = FontWeight.SemiBold,
						color = UltraPalette.canvas(isDark)
					)
				}
			}
		}
	}
}

@Composable
internal fun TimetableTopChromeHeader(
	topBarTitle: String,
	weekRangeSubtitle: String,
	displayUserName: String,
	userDisplayNameForContentDescription: String?,
	userProfileImageUrl: String?,
	isDemoMode: Boolean,
	isDark: Boolean,
	visibleStartDate: LocalDate,
	gutterWidth: Dp,
	isSwitcherOpen: Boolean = false,
	onShowSwitcherSheet: () -> Unit,
	onShowElementPicker: () -> Unit,
	onShowProfileSheet: () -> Unit,
	onOpenDatePicker: () -> Unit,
	weekdayStrip: @Composable () -> Unit,
) {
	val isoWeek = remember(visibleStartDate) {
		visibleStartDate.get(WeekFields.ISO.weekOfWeekBasedYear())
	}

	Column(
		modifier = Modifier
			.fillMaxWidth()
			.statusBarsPadding()
	) {
		Row(
			verticalAlignment = Alignment.CenterVertically,
			modifier = Modifier
				.fillMaxWidth()
				.padding(horizontal = 12.dp, vertical = 6.dp)
		) {
			val performTopHaptic = rememberUltraHaptics()
			val speedScale = LocalAnimationSpeedScale.current
			val switcherInteraction = remember { MutableInteractionSource() }
			val isSwitcherPressed by switcherInteraction.collectIsPressedAsState()
			val arrowRotationZ by animateFloatAsState(
				targetValue = if (isSwitcherOpen) -90f else 90f,
				animationSpec = ultraSpring(dampingRatio = 0.72f, baseStiffness = 460f, speedScale = speedScale),
				label = "timetableHeaderArrowRot",
			)
			val arrowTranslationY by animateFloatAsState(
				targetValue = when {
					isSwitcherPressed && isSwitcherOpen -> -3.5f
					isSwitcherPressed -> 3.5f
					else -> 0f
				},
				animationSpec = ultraSpring(dampingRatio = 0.70f, baseStiffness = 520f, speedScale = speedScale),
				label = "timetableHeaderArrowNudge",
			)
			val switcherShape = remember { SquircleShape(14.dp) }
			Box(modifier = Modifier.weight(1f)) {
				Row(
					verticalAlignment = Alignment.CenterVertically,
					horizontalArrangement = Arrangement.spacedBy(8.dp),
					modifier = Modifier
						.tutorialTarget(InAppTutorialTarget.TIMETABLE_NAME_PILL)
						.ultraPressScale(switcherInteraction, pressedScale = 0.97f)
						.clip(switcherShape)
						.background(UltraPalette.raised(isDark).copy(alpha = 0.52f))
						.ultraGlowGradientSurface(
							shape = switcherShape,
							isPrimary = false,
							surfaceColor = UltraPalette.raised(isDark).copy(alpha = 0.52f),
							backgroundColor = UltraPalette.canvas(isDark),
							isDark = isDark,
							intensity = 0.72f,
						)
						.clickable(
							interactionSource = switcherInteraction,
							indication = LocalIndication.current,
							onClick = {
								performTopHaptic(UltraHaptic.Tap)
								onShowSwitcherSheet()
							},
						)
						.padding(horizontal = 12.dp, vertical = 6.dp)
				) {
					Column(modifier = Modifier.weight(1f, fill = false)) {
						Text(
							text = topBarTitle,
							fontSize = 15.sp,
							fontWeight = FontWeight.SemiBold,
							color = UltraPalette.textPrimary(isDark),
							maxLines = 1,
							overflow = TextOverflow.Ellipsis
						)
						Text(
							text = weekRangeSubtitle,
							style = TextStyle(fontFeatureSettings = "tnum", fontSize = 11.sp),
							color = UltraPalette.textSecondary(isDark),
							maxLines = 1,
							overflow = TextOverflow.Ellipsis
						)
					}
					Icon(
						imageVector = MiuixIcons.Glass.ChevronForward,
						contentDescription = null,
						tint = UltraPalette.textSecondary(isDark),
						modifier = Modifier
							.size(14.dp)
							.graphicsLayer {
								translationY = arrowTranslationY.dp.toPx()
								rotationZ = arrowRotationZ
							}
					)
				}
			}

			Spacer(Modifier.width(8.dp))

			Row(
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.spacedBy(8.dp)
			) {
				Box(
					contentAlignment = Alignment.Center,
					modifier = Modifier
						.size(36.dp)
						.ultraPressBounce(
							pressedScale = 0.90f,
							shape = SquircleShape(10.dp),
						) {
							onShowElementPicker()
						}
				) {
					Icon(
						imageVector = MiuixIcons.Glass.Search,
						contentDescription = stringResource(id = R.string.feature_timetable_elementpicker_timetable_select),
						tint = UltraPalette.textPrimary(isDark),
						modifier = Modifier.size(20.dp)
					)
				}

				val avatarInteraction = remember { MutableInteractionSource() }
				Box(
					contentAlignment = Alignment.Center,
					modifier = Modifier
						.size(34.dp)
						.ultraPressScale(avatarInteraction, pressedScale = 0.90f)
						.clip(CircleShape)
						.clickable(
							interactionSource = avatarInteraction,
							indication = LocalIndication.current,
							onClick = {
								performTopHaptic(UltraHaptic.Tap)
								onShowProfileSheet()
							},
						)
				) {
					UserProfileAvatar(
						displayName = displayUserName,
						imageUrl = userProfileImageUrl,
						isDemoMode = isDemoMode,
						isDark = isDark,
						size = 34.dp,
						fontSize = 13.sp,
						contentDescription = userDisplayNameForContentDescription,
					)
				}
			}
		}

		val dayStripHairline = UltraPalette.hairline(isDark)
		Row(
			verticalAlignment = Alignment.CenterVertically,
			modifier = Modifier
				.fillMaxWidth()
				.height(IntrinsicSize.Min)
				.background(if (isDark) Color(0x420B0E14) else Color(0x36FFFFFF))
				.drawWithContent {
					drawContent()
					drawLine(
						color = dayStripHairline,
						start = Offset(0f, 0f),
						end = Offset(size.width, 0f),
						strokeWidth = 0.75.dp.toPx(),
					)
				}
		) {
			val performHaptic = rememberUltraHaptics()
			val weekInteraction = remember { MutableInteractionSource() }
			val weekShape = remember { SquircleShape(8.dp) }
			Box(
				contentAlignment = Alignment.Center,
				modifier = Modifier
					.width(gutterWidth)
					.fillMaxHeight()
					.background(UltraPalette.rail(isDark).copy(alpha = 0.78f))
					.drawWithContent {
						drawContent()
						drawLine(
							color = dayStripHairline,
							start = Offset(size.width - 0.5.dp.toPx(), 0f),
							end = Offset(size.width - 0.5.dp.toPx(), size.height),
							strokeWidth = 0.75.dp.toPx(),
						)
					}
					.ultraPressScale(weekInteraction, pressedScale = 0.92f)
					.clip(weekShape)
					.clickable(
						interactionSource = weekInteraction,
						indication = LocalIndication.current,
					) {
						performHaptic(UltraHaptic.Tap)
						onOpenDatePicker()
					}
					.padding(vertical = 8.dp)
			) {
				Text(
					text = "W$isoWeek",
					style = TextStyle(
						fontFeatureSettings = "tnum",
						fontSize = 11.sp,
						fontWeight = FontWeight.Medium,
					),
					color = UltraPalette.textMuted(isDark),
				)
			}
			Box(
				modifier = Modifier
					.weight(1f)
					.clipToBounds()
			) {
				weekdayStrip()
			}
		}
	}
}
