package com.sapuseven.untis.core.ui.common

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.ChevronForward
import top.yukonga.miuix.kmp.theme.MiuixTheme

enum class InAppTutorialStep(val index: Int, val target: InAppTutorialTarget?) {
	TIMETABLE_HEADER(0, InAppTutorialTarget.TIMETABLE_NAME_PILL),
	DOCK_DRAG_TO_INFO(1, InAppTutorialTarget.FLOATING_DOCK),
	INFOCENTER_SWIPE(2, InAppTutorialTarget.FLOATING_DOCK),
	SETTINGS_PULL_SEARCH(3, InAppTutorialTarget.SETTINGS_TOP_AREA),
	SETTINGS_HOLD_PEEK(4, InAppTutorialTarget.SETTINGS_FIRST_OPTION),
}

enum class InAppTutorialTarget {
	TIMETABLE_NAME_PILL,
	FLOATING_DOCK,
	SETTINGS_TOP_AREA,
	SETTINGS_FIRST_OPTION,
}

@Stable
class InAppTutorialState {
	var isActive by mutableStateOf(false)
		private set
	var currentStep by mutableStateOf(InAppTutorialStep.TIMETABLE_HEADER)
		private set
	var isPausedForModal by mutableStateOf(false)
		private set
	private var sawSwitcherOpen = false

	val targetBounds = mutableStateMapOf<InAppTutorialTarget, Rect>()

	fun start() {
		sawSwitcherOpen = false
		currentStep = InAppTutorialStep.TIMETABLE_HEADER
		isPausedForModal = false
		isActive = true
	}

	fun finish() {
		sawSwitcherOpen = false
		isPausedForModal = false
		isActive = false
	}

	fun advanceTo(step: InAppTutorialStep) {
		sawSwitcherOpen = false
		isPausedForModal = false
		currentStep = step
	}

	fun nextStep() {
		when (currentStep) {
			InAppTutorialStep.TIMETABLE_HEADER -> advanceTo(InAppTutorialStep.DOCK_DRAG_TO_INFO)
			InAppTutorialStep.DOCK_DRAG_TO_INFO -> advanceTo(InAppTutorialStep.INFOCENTER_SWIPE)
			InAppTutorialStep.INFOCENTER_SWIPE -> advanceTo(InAppTutorialStep.SETTINGS_PULL_SEARCH)
			InAppTutorialStep.SETTINGS_PULL_SEARCH -> advanceTo(InAppTutorialStep.SETTINGS_HOLD_PEEK)
			InAppTutorialStep.SETTINGS_HOLD_PEEK -> finish()
		}
	}

	fun onTimetableSwitcherVisibilityChanged(visible: Boolean) {
		if (!isActive || currentStep != InAppTutorialStep.TIMETABLE_HEADER) return
		if (visible) {
			sawSwitcherOpen = true
			isPausedForModal = true
		} else if (sawSwitcherOpen) {
			sawSwitcherOpen = false
			isPausedForModal = false
			currentStep = InAppTutorialStep.DOCK_DRAG_TO_INFO
		}
	}

	fun onNavigatedToInfoCenter() {
		if (!isActive || currentStep != InAppTutorialStep.DOCK_DRAG_TO_INFO) return
		advanceTo(InAppTutorialStep.INFOCENTER_SWIPE)
	}

	fun onNavigatedToSettings() {
		if (!isActive || currentStep != InAppTutorialStep.INFOCENTER_SWIPE) return
		advanceTo(InAppTutorialStep.SETTINGS_PULL_SEARCH)
	}

	fun onSettingsSearchRevealed() {
		if (!isActive || currentStep != InAppTutorialStep.SETTINGS_PULL_SEARCH) return
		advanceTo(InAppTutorialStep.SETTINGS_HOLD_PEEK)
	}

	fun onSettingsPreviewVisibilityChanged(visible: Boolean) {
		if (!isActive || currentStep != InAppTutorialStep.SETTINGS_HOLD_PEEK) return
		isPausedForModal = visible
	}

	fun reportTarget(target: InAppTutorialTarget, bounds: Rect) {
		if (bounds.width > 0f && bounds.height > 0f) {
			targetBounds[target] = bounds
		}
	}

	fun clearTarget(target: InAppTutorialTarget) {
		targetBounds.remove(target)
	}
}

val LocalInAppTutorial = compositionLocalOf<InAppTutorialState?> { null }

@Composable
fun Modifier.tutorialTarget(target: InAppTutorialTarget): Modifier {
	val tutorialState = LocalInAppTutorial.current
	if (tutorialState == null || !tutorialState.isActive) return this
	DisposableEffect(tutorialState, target) {
		onDispose { tutorialState.clearTarget(target) }
	}
	return this.onGloballyPositioned { coords ->
		tutorialState.reportTarget(target, coords.boundsInRoot())
	}
}

@Composable
fun InAppTutorialOverlay(
	state: InAppTutorialState,
	@Suppress("UNUSED_PARAMETER") onNavigateToTimetable: () -> Unit,
	onNavigateToInfoCenter: () -> Unit,
	onNavigateToSettings: () -> Unit,
	onFinish: () -> Unit,
	modifier: Modifier = Modifier,
) {
	if (!state.isActive || state.isPausedForModal) return

	val isDark = LocalIsDarkTheme.current
	val density = LocalDensity.current
	val performHaptic = rememberUltraHaptics()
	val primaryColor = MiuixTheme.colorScheme.primary
	val scrimColor = Color.Black.copy(alpha = if (isDark) 0.62f else 0.44f)
	val step = state.currentStep
	val targetKey = step.target
	val rawTarget = targetKey?.let { state.targetBounds[it] }
	var rootOffset by remember { mutableStateOf(Offset.Zero) }

	val pulseTransition = rememberInfiniteTransition(label = "tutorialPulse")
	val nudgeFloat by pulseTransition.animateFloat(
		initialValue = 0f,
		targetValue = 1f,
		animationSpec = infiniteRepeatable(
			animation = tween(durationMillis = 820),
			repeatMode = RepeatMode.Reverse,
		),
		label = "tutorialArrowNudge",
	)

	BoxWithConstraints(
		modifier = modifier
			.fillMaxSize()
			.onGloballyPositioned { rootOffset = it.positionInRoot() }
	) {
		val fullWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
		val fullHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
		val padPx = with(density) { 8.dp.toPx() }
		val cornerPx = with(density) {
			when (step) {
				InAppTutorialStep.DOCK_DRAG_TO_INFO, InAppTutorialStep.INFOCENTER_SWIPE -> 30.dp.toPx()
				InAppTutorialStep.SETTINGS_PULL_SEARCH -> 26.dp.toPx()
				else -> 18.dp.toPx()
			}
		}

		val desiredSpotlight = rawTarget?.let { r ->
			Rect(
				left = (r.left - rootOffset.x - padPx).coerceAtLeast(0f),
				top = (r.top - rootOffset.y - padPx).coerceAtLeast(0f),
				right = (r.right - rootOffset.x + padPx).coerceAtMost(fullWidthPx),
				bottom = (r.bottom - rootOffset.y + padPx).coerceAtMost(fullHeightPx),
			)
		} ?: Rect(
			left = fullWidthPx * 0.5f,
			top = fullHeightPx * 0.5f,
			right = fullWidthPx * 0.5f,
			bottom = fullHeightPx * 0.5f,
		)

		val animatedSpotlight by animateRectAsState(
			targetValue = desiredSpotlight,
			animationSpec = spring(dampingRatio = 0.86f, stiffness = 340f),
			label = "tutorialSpotlightRect",
		)

		// Pass-through spotlight scrim: ZERO clickable / ZERO pointerInput so real UI receives every touch!
		Canvas(modifier = Modifier.fillMaxSize()) {
			val fullPath = Path().apply {
				addRect(Rect(Offset.Zero, Size(size.width, size.height)))
			}
			val hasCutout = animatedSpotlight.width > 4f && animatedSpotlight.height > 4f
			if (hasCutout) {
				val cutoutPath = Path().apply {
					addRoundRect(
						RoundRect(
							rect = animatedSpotlight,
							cornerRadius = CornerRadius(cornerPx, cornerPx),
						)
					)
				}
				val combined = Path.combine(PathOperation.Difference, fullPath, cutoutPath)
				drawPath(combined, color = scrimColor)
				drawRoundRect(
					color = primaryColor.copy(alpha = 0.72f + 0.24f * nudgeFloat),
					topLeft = Offset(animatedSpotlight.left, animatedSpotlight.top),
					size = Size(animatedSpotlight.width, animatedSpotlight.height),
					cornerRadius = CornerRadius(cornerPx, cornerPx),
					style = Stroke(width = 2.dp.toPx()),
				)
			} else {
				drawPath(fullPath, color = scrimColor)
			}
		}

		val isTargetInLowerHalf = animatedSpotlight.center.y > fullHeightPx * 0.52f
		val tooltipAlignment = if (isTargetInLowerHalf) Alignment.BottomCenter else Alignment.TopCenter
		val tooltipOffsetPx = if (isTargetInLowerHalf) {
			-((fullHeightPx - animatedSpotlight.top) + with(density) { 14.dp.toPx() }).coerceAtLeast(with(density) { 120.dp.toPx() })
		} else {
			(animatedSpotlight.bottom + with(density) { 14.dp.toPx() }).coerceAtLeast(with(density) { 112.dp.toPx() })
		}.coerceIn(-fullHeightPx * 0.72f, fullHeightPx * 0.62f)

		val cardShape = remember { SquircleShape(24.dp) }
		val badgeShape = remember { SquircleShape(8.dp) }
		val title = when (step) {
			InAppTutorialStep.TIMETABLE_HEADER -> "Switch timetables anytime"
			InAppTutorialStep.DOCK_DRAG_TO_INFO -> "Glide across the dock"
			InAppTutorialStep.INFOCENTER_SWIPE -> "Swipe through Info Center"
			InAppTutorialStep.SETTINGS_PULL_SEARCH -> "Pull down to search Settings"
			InAppTutorialStep.SETTINGS_HOLD_PEEK -> "Hold any option to peek"
		}
		val description = when (step) {
			InAppTutorialStep.TIMETABLE_HEADER -> "Tap your name pill above to switch profiles, bookmarks, or classes. It hides while the sheet is open."
			InAppTutorialStep.DOCK_DRAG_TO_INFO -> "Drag the selection bubble over the dock — or tap Info Center — to move between screens with live refraction."
			InAppTutorialStep.INFOCENTER_SWIPE -> "Swipe left or right between Messages, Events, and more. When you're ready, open Settings on the dock."
			InAppTutorialStep.SETTINGS_PULL_SEARCH -> "Pull straight down from the top of Settings to reveal the rounded Search bar and jump to any toggle or alarm."
			InAppTutorialStep.SETTINGS_HOLD_PEEK -> "Press and hold any Settings row for 2 seconds to open a quick live preview without leaving the list."
		}
		val ctaLabel = when (step) {
			InAppTutorialStep.TIMETABLE_HEADER -> "Next"
			InAppTutorialStep.DOCK_DRAG_TO_INFO -> "Open Info Center"
			InAppTutorialStep.INFOCENTER_SWIPE -> "Open Settings"
			InAppTutorialStep.SETTINGS_PULL_SEARCH -> "Next"
			InAppTutorialStep.SETTINGS_HOLD_PEEK -> "Done"
		}
		val hintRotation = when (step) {
			InAppTutorialStep.TIMETABLE_HEADER -> -90f
			InAppTutorialStep.DOCK_DRAG_TO_INFO -> 0f
			InAppTutorialStep.INFOCENTER_SWIPE -> 0f
			InAppTutorialStep.SETTINGS_PULL_SEARCH -> 90f
			InAppTutorialStep.SETTINGS_HOLD_PEEK -> 0f
		}

		Box(
			contentAlignment = tooltipAlignment,
			modifier = Modifier
				.fillMaxSize()
				.statusBarsPadding()
				.navigationBarsPadding()
				.padding(horizontal = 16.dp),
		) {
			Box(
				modifier = Modifier
					.fillMaxWidth()
					.offset { IntOffset(0, if (isTargetInLowerHalf) tooltipOffsetPx.roundToInt() else tooltipOffsetPx.roundToInt() - with(density) { 40.dp.toPx() }.roundToInt()) }
					.shadow(
						elevation = 18.dp,
						shape = cardShape,
						ambientColor = Color.Black.copy(alpha = 0.34f),
						spotColor = Color.Black.copy(alpha = 0.42f),
					)
					.clip(cardShape)
					.background(UltraPalette.card(isDark))
					.padding(horizontal = 18.dp, vertical = 16.dp),
			) {
				AnimatedContent(
					targetState = step,
					transitionSpec = {
						fadeIn(tween(220)) togetherWith fadeOut(tween(150))
					},
					label = "tutorialCardStep",
				) { activeStep ->
					Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
						Row(
							verticalAlignment = Alignment.CenterVertically,
							horizontalArrangement = Arrangement.SpaceBetween,
							modifier = Modifier.fillMaxWidth(),
						) {
							Text(
								text = "${activeStep.index + 1} / ${InAppTutorialStep.entries.size}",
								fontSize = 11.sp,
								fontWeight = FontWeight.Bold,
								color = primaryColor,
								modifier = Modifier
									.clip(badgeShape)
									.background(primaryColor.copy(alpha = 0.14f))
									.padding(horizontal = 8.dp, vertical = 3.dp),
							)
							Icon(
								imageVector = MiuixIcons.Glass.ChevronForward,
								contentDescription = null,
								tint = primaryColor,
								modifier = Modifier
									.size(16.dp)
									.graphicsLayer {
										rotationZ = hintRotation
										val shift = 5.dp.toPx() * nudgeFloat
										when (activeStep) {
											InAppTutorialStep.TIMETABLE_HEADER -> translationY = -shift
											InAppTutorialStep.SETTINGS_PULL_SEARCH -> translationY = shift
											else -> translationX = shift
										}
									},
							)
						}

						Text(
							text = title,
							fontSize = 17.sp,
							fontWeight = FontWeight.SemiBold,
							color = UltraPalette.textPrimary(isDark),
						)

						Text(
							text = description,
							fontSize = 13.5.sp,
							lineHeight = 19.sp,
							color = UltraPalette.textSecondary(isDark),
						)

						Spacer(Modifier.height(2.dp))

						Row(
							verticalAlignment = Alignment.CenterVertically,
							horizontalArrangement = Arrangement.SpaceBetween,
							modifier = Modifier.fillMaxWidth(),
						) {
							val skipInteraction = remember { MutableInteractionSource() }
							Text(
								text = "Skip",
								fontSize = 13.5.sp,
								fontWeight = FontWeight.Medium,
								color = UltraPalette.textMuted(isDark),
								modifier = Modifier
									.clip(SquircleShape(12.dp))
									.clickable(
										interactionSource = skipInteraction,
										indication = LocalIndication.current,
									) {
										performHaptic(UltraHaptic.Tap)
										state.finish()
										onFinish()
									}
									.padding(horizontal = 10.dp, vertical = 7.dp),
							)

							val nextInteraction = remember { MutableInteractionSource() }
							Box(
								contentAlignment = Alignment.Center,
								modifier = Modifier
									.ultraPressScale(nextInteraction, pressedScale = 0.95f)
									.clip(CircleShape)
									.background(primaryColor)
									.clickable(
										interactionSource = nextInteraction,
										indication = LocalIndication.current,
									) {
										performHaptic(UltraHaptic.Tap)
										when (activeStep) {
											InAppTutorialStep.TIMETABLE_HEADER -> state.nextStep()
											InAppTutorialStep.DOCK_DRAG_TO_INFO -> {
												onNavigateToInfoCenter()
												state.advanceTo(InAppTutorialStep.INFOCENTER_SWIPE)
											}
											InAppTutorialStep.INFOCENTER_SWIPE -> {
												onNavigateToSettings()
												state.advanceTo(InAppTutorialStep.SETTINGS_PULL_SEARCH)
											}
											InAppTutorialStep.SETTINGS_PULL_SEARCH -> state.nextStep()
											InAppTutorialStep.SETTINGS_HOLD_PEEK -> {
												state.finish()
												onFinish()
											}
										}
									}
									.padding(horizontal = 16.dp, vertical = 8.dp),
							) {
								Text(
									text = ctaLabel,
									fontSize = 13.5.sp,
									fontWeight = FontWeight.SemiBold,
									color = UltraPalette.ensureReadableTextColor(
										preferred = MiuixTheme.colorScheme.onPrimary,
										background = primaryColor,
										surface = UltraPalette.card(isDark),
									),
								)
							}
						}
					}
				}
			}
		}
	}
}
