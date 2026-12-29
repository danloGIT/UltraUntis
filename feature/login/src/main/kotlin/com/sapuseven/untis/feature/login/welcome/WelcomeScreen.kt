package com.sapuseven.untis.feature.login.welcome

import android.Manifest
import android.graphics.BlurMaskFilter
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.nativePaint
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.sapuseven.untis.core.ui.branding.AppBrand
import com.sapuseven.untis.core.ui.branding.AppIdentityManager
import com.sapuseven.untis.core.ui.branding.BrandWideWordmark
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.AmbientGlassCanvas
import com.sapuseven.untis.core.ui.common.EdgeSpecular
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraSwitch
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraButtonEdgeGlow
import com.sapuseven.untis.core.ui.common.ultraDuration
import com.sapuseven.untis.core.ui.common.ultraGlowGradientSurface
import com.sapuseven.untis.core.ui.common.ultraNoBounceSpring
import com.sapuseven.untis.core.ui.common.ultraPressBounce
import com.sapuseven.untis.core.ui.common.ultraPressScale
import com.sapuseven.untis.core.ui.common.ultraSpring
import com.sapuseven.untis.core.ui.common.ultraTween
import com.sapuseven.untis.core.ui.glass.layerBackdrop
import com.sapuseven.untis.core.ui.glass.rememberLayerBackdrop
import com.sapuseven.untis.core.ui.glass.ultraFrostedBar
import com.sapuseven.untis.core.ui.glass.ultraLiquidGlass
import com.sapuseven.untis.feature.login.R
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun WelcomeScreen(
	onComplete: () -> Unit,
	viewModel: WelcomeViewModel = hiltViewModel(),
) {
	val state by viewModel.uiState.collectAsStateWithLifecycle()
	val isDark = LocalIsDarkTheme.current
	val speedScale = LocalAnimationSpeedScale.current
	val welcomeSpeedScale = speedScale * 1.65f
	val context = LocalContext.current
	val performHaptic = rememberUltraHaptics()
	val scope = rememberCoroutineScope()
	val backdrop = rememberLayerBackdrop()
	val pagerState = rememberPagerState(pageCount = { 4 })

	val notifPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
		rememberPermissionState(Manifest.permission.POST_NOTIFICATIONS)
	} else null

	val requestNotificationPermissionIfNeeded = {
		if (notifPermission != null && !notifPermission.status.isGranted) {
			notifPermission.launchPermissionRequest()
		}
	}

	val infiniteTransition = rememberInfiniteTransition(label = "welcomeHeroFloat")
	val floatY by infiniteTransition.animateFloat(
		initialValue = -5f,
		targetValue = 5f,
		animationSpec = infiniteRepeatable(
			animation = tween(ultraDuration(4600, welcomeSpeedScale), easing = FastOutSlowInEasing),
			repeatMode = RepeatMode.Reverse,
		),
		label = "welcomeFloatY",
	)

	Box(modifier = Modifier.fillMaxSize()) {
		AmbientGlassCanvas(
			modifier = Modifier
				.fillMaxSize()
				.layerBackdrop(backdrop)
		)
		Column(
			modifier = Modifier
				.fillMaxSize()
				.statusBarsPadding()
				.navigationBarsPadding()
		) {
				Row(
					horizontalArrangement = Arrangement.SpaceBetween,
					verticalAlignment = Alignment.CenterVertically,
					modifier = Modifier
						.fillMaxWidth()
						.padding(horizontal = 20.dp, vertical = 12.dp)
				) {
					Row(
						horizontalArrangement = Arrangement.spacedBy(6.dp),
						verticalAlignment = Alignment.CenterVertically,
					) {
						repeat(4) { idx ->
							val selected = pagerState.currentPage == idx
							val dotWidth by animateDpAsState(
								targetValue = if (selected) 24.dp else 7.dp,
								animationSpec = ultraSpring(dampingRatio = 0.86f, baseStiffness = 170f, speedScale = welcomeSpeedScale),
								label = "welcomeDot$idx",
							)
							val dotColor by animateColorAsState(
								targetValue = if (selected) MiuixTheme.colorScheme.primary else UltraPalette.textMuted(isDark).copy(alpha = 0.36f),
								animationSpec = ultraTween(420, welcomeSpeedScale),
								label = "welcomeDotColor$idx",
							)
							Box(
								modifier = Modifier
									.height(7.dp)
									.width(dotWidth)
									.clip(CircleShape)
									.background(dotColor)
							)
						}
					}

					Box(
						modifier = Modifier
							.clip(SquircleShape(14.dp))
							.ultraPressBounce(pressedScale = 0.94f, shape = SquircleShape(14.dp)) {
								viewModel.finishOnboarding(onComplete)
							}
							.padding(horizontal = 12.dp, vertical = 6.dp)
					) {
						Text(
							text = stringResource(R.string.welcome_skip),
							fontSize = 14.sp,
							fontWeight = FontWeight.Medium,
							color = UltraPalette.textSecondary(isDark),
						)
					}
				}

				val headerProgress = (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, 1f)
				val easedHeader = FastOutSlowInEasing.transform(headerProgress)
				val density = LocalDensity.current

				BoxWithConstraints(
					modifier = Modifier
						.weight(1f)
						.fillMaxWidth()
				) {
					val heroStartY = (maxHeight * 0.24f).coerceIn(64.dp, 136.dp)
					val pinnedY = 4.dp
					val headerTranslationYPx = with(density) { lerp(heroStartY, pinnedY, easedHeader).toPx() }
					val headerScale = lerp(1f, 0.60f, easedHeader)
					val stickyBandAlpha = ((easedHeader - 0.30f) / 0.70f).coerceIn(0f, 1f)

					HorizontalPager(
						state = pagerState,
						contentPadding = PaddingValues(horizontal = 18.dp),
						pageSpacing = 14.dp,
						modifier = Modifier.fillMaxSize()
					) { page ->
						val cardScale by animateFloatAsState(
							targetValue = if (pagerState.currentPage == page) 1f else 0.96f,
							animationSpec = ultraSpring(dampingRatio = 0.88f, baseStiffness = 160f, speedScale = welcomeSpeedScale),
							label = "welcomePageScale$page",
						)
						Box(
							modifier = Modifier
								.fillMaxSize()
								.graphicsLayer {
									scaleX = cardScale
									scaleY = cardScale
								}
						) {
							when (page) {
								0 -> WelcomeIntroPage(
									state = state,
									isDark = isDark,
									headerReserveTop = heroStartY + 58.dp,
								)
								1 -> WelcomeVisualsPage(
									state = state,
									isDark = isDark,
									backdrop = backdrop,
									topStickyClearance = 46.dp,
									onToggleUltraGlass = viewModel::setUltraGlassEnabled,
									onBlurChange = viewModel::setUltraGlassBlur,
									onToggleOutlines = viewModel::setLessonOutlinesEnabled,
									onToggleCancelledGlow = viewModel::setCancelledGlowEnabled,
									onToggleSoftOuterRing = viewModel::setSoftOuterRingStyle,
								)
								2 -> WelcomeNotificationsPage(
									state = state,
									isDark = isDark,
									backdrop = backdrop,
									topStickyClearance = 46.dp,
									onToggleAutoAlarm = viewModel::setAutoAlarmEnabled,
									onToggleAutoAlarmNotif = {
										if (it) requestNotificationPermissionIfNeeded()
										viewModel.setAutoAlarmNextNotificationEnabled(it)
									},
									onToggleExam = {
										if (it) requestNotificationPermissionIfNeeded()
										viewModel.setExamNotificationsEnabled(it)
									},
									onToggleCancelled = {
										if (it) requestNotificationPermissionIfNeeded()
										viewModel.setCancelledNotificationsEnabled(it)
									},
									onToggleIrregular = {
										if (it) requestNotificationPermissionIfNeeded()
										viewModel.setIrregularNotificationsEnabled(it)
									},
									onToggleHomework = {
										if (it) requestNotificationPermissionIfNeeded()
										viewModel.setHomeworkNotificationsEnabled(it)
									},
									onToggleInfoCenter = {
										if (it) requestNotificationPermissionIfNeeded()
										viewModel.setInfoCenterNotificationsEnabled(it)
									},
								)
								else -> WelcomeIdentityPage(
									state = state,
									isDark = isDark,
									backdrop = backdrop,
									topStickyClearance = 46.dp,
									onToggleDisguise = { enabled ->
										viewModel.setDisguiseAsUntis(enabled)
										AppIdentityManager.applyBrand(
											context,
											AppBrand.fromSettings(enabled, untisLogoVariant = 2),
										)
									},
								)
							}
						}
					}

					if (stickyBandAlpha > 0.01f) {
						Box(
							modifier = Modifier
								.align(Alignment.TopCenter)
								.fillMaxWidth()
								.height(44.dp)
								.graphicsLayer { alpha = stickyBandAlpha }
								.ultraFrostedBar(
									backdrop = backdrop,
									shape = RectangleShape,
									blurRadius = 12.dp,
									darkAlpha = 0.42f,
									lightAlpha = 0.56f,
									edge = EdgeSpecular.Bottom,
								)
						)
					}

					Box(
						contentAlignment = Alignment.Center,
						modifier = Modifier
							.align(Alignment.TopCenter)
							.fillMaxWidth()
							.graphicsLayer {
								translationY = headerTranslationYPx + floatY * (1f - easedHeader)
								scaleX = headerScale
								scaleY = headerScale
							}
							.padding(horizontal = 24.dp)
					) {
						BrandWideWordmark(height = 46.dp)
					}
				}

				Row(
					horizontalArrangement = Arrangement.spacedBy(12.dp),
					verticalAlignment = Alignment.CenterVertically,
					modifier = Modifier
						.fillMaxWidth()
						.padding(horizontal = 20.dp, vertical = 16.dp)
				) {
					if (pagerState.currentPage > 0) {
						val backInteraction = remember { MutableInteractionSource() }
						val backShape = remember { RoundedCornerShape(18.dp) }
						Box(
							contentAlignment = Alignment.Center,
							modifier = Modifier
								.height(50.dp)
								.weight(0.38f)
								.ultraPressScale(backInteraction, pressedScale = 0.96f)
								.ultraLiquidGlass(
									backdrop = backdrop,
									shape = backShape,
									reactive = true,
									allowTilt = false,
									fallbackColor = UltraPalette.card(isDark),
								)
								.ultraButtonEdgeGlow(
									shape = backShape,
									glowColor = UltraPalette.textSecondary(isDark),
									isDark = isDark,
									intensity = 0.72f,
								)
								.clickable(
									interactionSource = backInteraction,
									indication = LocalIndication.current,
								) {
									performHaptic(UltraHaptic.Tap)
									scope.launch {
										pagerState.animateScrollToPage(
											page = pagerState.currentPage - 1,
											animationSpec = tween(
												durationMillis = ultraDuration(560, welcomeSpeedScale),
												easing = FastOutSlowInEasing,
											),
										)
									}
								}
						) {
							Text(
								text = stringResource(R.string.welcome_back),
								fontSize = 15.sp,
								fontWeight = FontWeight.Medium,
								color = UltraPalette.textPrimary(isDark),
							)
						}
					}

					val nextInteraction = remember { MutableInteractionSource() }
					val nextShape = remember { RoundedCornerShape(18.dp) }
					val isLast = pagerState.currentPage == 3
					Box(
						contentAlignment = Alignment.Center,
						modifier = Modifier
							.height(50.dp)
							.weight(1f)
							.ultraPressScale(nextInteraction, pressedScale = 0.97f)
							.clip(nextShape)
							.background(MiuixTheme.colorScheme.primary)
							.ultraButtonEdgeGlow(
								shape = nextShape,
								glowColor = MiuixTheme.colorScheme.primary,
								isDark = isDark,
								intensity = 1.15f,
							)
							.clickable(
								interactionSource = nextInteraction,
								indication = LocalIndication.current,
							) {
								performHaptic(UltraHaptic.Confirm)
								if (isLast) {
									viewModel.finishOnboarding(onComplete)
								} else {
									scope.launch {
										pagerState.animateScrollToPage(
											page = pagerState.currentPage + 1,
											animationSpec = tween(
												durationMillis = ultraDuration(560, welcomeSpeedScale),
												easing = FastOutSlowInEasing,
											),
										)
									}
								}
							}
					) {
						AnimatedContent(
							targetState = isLast,
							transitionSpec = {
								(fadeIn(ultraTween(420, welcomeSpeedScale)) + scaleIn(ultraNoBounceSpring(baseStiffness = 220f, speedScale = welcomeSpeedScale), initialScale = 0.94f)) togetherWith
									(fadeOut(ultraTween(300, welcomeSpeedScale)) + scaleOut(ultraTween(300, welcomeSpeedScale), targetScale = 0.94f))
							},
							label = "welcomeCtaText",
						) { finish ->
							Text(
								text = stringResource(
									if (finish) R.string.welcome_finish else R.string.welcome_next
								),
								fontSize = 15.sp,
								fontWeight = FontWeight.SemiBold,
								color = UltraPalette.ensureReadableTextColor(
									preferred = MiuixTheme.colorScheme.onPrimary,
									background = MiuixTheme.colorScheme.primary,
									surface = UltraPalette.canvas(isDark),
								),
							)
						}
				}
			}
		}
	}
}

@Composable
private fun WelcomeIntroPage(
	state: WelcomeUiState,
	isDark: Boolean,
	headerReserveTop: androidx.compose.ui.unit.Dp,
) {
	Column(
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.Top,
		modifier = Modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(top = headerReserveTop, bottom = 16.dp)
	) {
		val greeting = if (state.userName.isNotBlank()) {
			stringResource(R.string.welcome_title_named, state.userName)
		} else {
			stringResource(R.string.welcome_title_default)
		}
		Text(
			text = greeting,
			fontSize = 27.sp,
			fontWeight = FontWeight.Bold,
			textAlign = TextAlign.Center,
			color = UltraPalette.textPrimary(isDark),
		)

		if (state.schoolName.isNotBlank()) {
			Spacer(Modifier.height(8.dp))
			Text(
				text = state.schoolName,
				fontSize = 14.sp,
				fontWeight = FontWeight.Medium,
				textAlign = TextAlign.Center,
				color = MiuixTheme.colorScheme.primary,
			)
		}

		Spacer(Modifier.height(14.dp))
		Text(
			text = stringResource(R.string.welcome_subtitle_intro),
			fontSize = 14.5.sp,
			lineHeight = 21.sp,
			textAlign = TextAlign.Center,
			color = UltraPalette.textSecondary(isDark),
			modifier = Modifier.padding(horizontal = 16.dp),
		)
	}
}

@Composable
private fun WelcomeVisualsPage(
	state: WelcomeUiState,
	isDark: Boolean,
	backdrop: com.sapuseven.untis.core.ui.glass.Backdrop,
	topStickyClearance: androidx.compose.ui.unit.Dp,
	onToggleUltraGlass: (Boolean) -> Unit,
	onBlurChange: (Float) -> Unit,
	onToggleOutlines: (Boolean) -> Unit,
	onToggleCancelledGlow: (Boolean) -> Unit,
	onToggleSoftOuterRing: (Boolean) -> Unit,
) {
	Column(
		verticalArrangement = Arrangement.spacedBy(14.dp),
		modifier = Modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(top = topStickyClearance, bottom = 8.dp)
	) {
		Text(
			text = stringResource(R.string.welcome_visuals_title),
			fontSize = 23.sp,
			fontWeight = FontWeight.Bold,
			color = UltraPalette.textPrimary(isDark),
		)
		Text(
			text = stringResource(R.string.welcome_visuals_desc),
			fontSize = 13.sp,
			color = UltraPalette.textSecondary(isDark),
		)

		// Live mini preview of exam, irregular & cancelled lesson outlines
		Row(
			horizontalArrangement = Arrangement.spacedBy(8.dp),
			modifier = Modifier.fillMaxWidth()
		) {
			MiniOutlinePreviewCard(
				label = stringResource(R.string.welcome_preview_exam),
				borderColor = if (state.lessonOutlinesEnabled) {
					if (isDark) Color(0xFFFFD60A) else Color(0xFFEAB308)
				} else null,
				hasGlow = false,
				softOuterRingStyle = state.softOuterRingStyle,
				isDark = isDark,
				modifier = Modifier.weight(1f),
			)
			MiniOutlinePreviewCard(
				label = stringResource(R.string.welcome_preview_irregular),
				borderColor = if (state.lessonOutlinesEnabled) {
					if (isDark) Color(0xFFA855F7) else Color(0xFF9333EA)
				} else null,
				hasGlow = false,
				softOuterRingStyle = state.softOuterRingStyle,
				isDark = isDark,
				modifier = Modifier.weight(1f),
			)
			MiniOutlinePreviewCard(
				label = stringResource(R.string.welcome_preview_cancelled),
				borderColor = if (state.lessonOutlinesEnabled) Color(0xFFFF3B30) else null,
				hasGlow = state.cancelledGlowEnabled,
				isCancelled = true,
				softOuterRingStyle = state.softOuterRingStyle,
				isDark = isDark,
				modifier = Modifier.weight(1f),
			)
		}

		val glassCardShape = remember { SquircleShape(22.dp) }
		Box(
			modifier = Modifier
				.fillMaxWidth()
				.ultraLiquidGlass(
					backdrop = backdrop,
					shape = glassCardShape,
					reactive = true,
					reactiveStrength = 0.70f,
					allowTilt = false,
					fallbackColor = UltraPalette.card(isDark),
				)
				.ultraGlowGradientSurface(
					shape = glassCardShape,
					isPrimary = false,
					hasStarkContrast = true,
					isDark = isDark,
					intensity = 0.85f,
				)
				.padding(16.dp)
		) {
			Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
				WelcomeToggleRow(
					title = stringResource(R.string.welcome_feature_ultraglass),
					subtitle = stringResource(R.string.welcome_feature_ultraglass_desc),
					checked = state.ultraGlassEnabled,
					isDark = isDark,
					onCheckedChange = onToggleUltraGlass,
				)

				if (state.ultraGlassEnabled) {
					Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
						Row(
							horizontalArrangement = Arrangement.SpaceBetween,
							modifier = Modifier.fillMaxWidth()
						) {
							Text(
								text = stringResource(R.string.welcome_feature_ultraglass_blur),
								fontSize = 13.sp,
								fontWeight = FontWeight.Medium,
								color = UltraPalette.textSecondary(isDark),
							)
							Text(
								text = "${state.ultraGlassBlur.roundToInt()} dp",
								fontSize = 13.sp,
								fontWeight = FontWeight.SemiBold,
								color = MiuixTheme.colorScheme.primary,
							)
						}
						Slider(
							value = state.ultraGlassBlur,
							onValueChange = onBlurChange,
							valueRange = 0f..28f,
							steps = 27,
							modifier = Modifier.fillMaxWidth(),
						)
					}
				}

				WelcomeToggleRow(
					title = stringResource(R.string.welcome_feature_outlines),
					subtitle = stringResource(R.string.welcome_feature_outlines_desc),
					checked = state.lessonOutlinesEnabled,
					isDark = isDark,
					onCheckedChange = onToggleOutlines,
				)

				WelcomeToggleRow(
					title = stringResource(R.string.welcome_feature_cancelled_glow),
					subtitle = stringResource(R.string.welcome_feature_cancelled_glow_desc),
					checked = state.cancelledGlowEnabled,
					isDark = isDark,
					onCheckedChange = onToggleCancelledGlow,
				)

				WelcomeToggleRow(
					title = stringResource(R.string.welcome_feature_soft_outer_ring),
					subtitle = stringResource(R.string.welcome_feature_soft_outer_ring_desc),
					checked = state.softOuterRingStyle,
					isDark = isDark,
					onCheckedChange = onToggleSoftOuterRing,
				)
			}
		}
	}
}

@Composable
private fun WelcomeNotificationsPage(
	state: WelcomeUiState,
	isDark: Boolean,
	backdrop: com.sapuseven.untis.core.ui.glass.Backdrop,
	topStickyClearance: androidx.compose.ui.unit.Dp,
	onToggleAutoAlarm: (Boolean) -> Unit,
	onToggleAutoAlarmNotif: (Boolean) -> Unit,
	onToggleExam: (Boolean) -> Unit,
	onToggleCancelled: (Boolean) -> Unit,
	onToggleIrregular: (Boolean) -> Unit,
	onToggleHomework: (Boolean) -> Unit,
	onToggleInfoCenter: (Boolean) -> Unit,
) {
	Column(
		verticalArrangement = Arrangement.spacedBy(12.dp),
		modifier = Modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(top = topStickyClearance, bottom = 8.dp)
	) {
		Text(
			text = stringResource(R.string.welcome_alerts_title),
			fontSize = 23.sp,
			fontWeight = FontWeight.Bold,
			color = UltraPalette.textPrimary(isDark),
		)
		Text(
			text = stringResource(R.string.welcome_alerts_desc),
			fontSize = 13.sp,
			color = UltraPalette.textSecondary(isDark),
		)

		val glassCardShape = remember { SquircleShape(22.dp) }
		Box(
			modifier = Modifier
				.fillMaxWidth()
				.ultraLiquidGlass(
					backdrop = backdrop,
					shape = glassCardShape,
					reactive = true,
					reactiveStrength = 0.70f,
					allowTilt = false,
					fallbackColor = UltraPalette.card(isDark),
				)
				.ultraGlowGradientSurface(
					shape = glassCardShape,
					isPrimary = false,
					hasStarkContrast = true,
					isDark = isDark,
					intensity = 0.85f,
				)
				.padding(16.dp)
		) {
			Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
				WelcomeToggleRow(
					title = stringResource(R.string.welcome_feature_autoalarm),
					subtitle = stringResource(R.string.welcome_feature_autoalarm_desc),
					checked = state.autoAlarmEnabled,
					isDark = isDark,
					onCheckedChange = onToggleAutoAlarm,
				)
				WelcomeToggleRow(
					title = stringResource(R.string.welcome_feature_next_alarm_notif),
					subtitle = stringResource(R.string.welcome_feature_next_alarm_notif_desc),
					checked = state.autoAlarmNextNotificationEnabled,
					isDark = isDark,
					onCheckedChange = onToggleAutoAlarmNotif,
				)
				WelcomeToggleRow(
					title = stringResource(R.string.welcome_feature_homework_notif),
					subtitle = stringResource(R.string.welcome_feature_homework_notif_desc),
					checked = state.homeworkNotificationsEnabled,
					isDark = isDark,
					onCheckedChange = onToggleHomework,
				)
				WelcomeToggleRow(
					title = stringResource(R.string.welcome_feature_exam_notif),
					subtitle = stringResource(R.string.welcome_feature_exam_notif_desc),
					checked = state.examNotificationsEnabled,
					isDark = isDark,
					onCheckedChange = onToggleExam,
				)
				WelcomeToggleRow(
					title = stringResource(R.string.welcome_feature_cancelled_notif),
					subtitle = stringResource(R.string.welcome_feature_cancelled_notif_desc),
					checked = state.cancelledNotificationsEnabled,
					isDark = isDark,
					onCheckedChange = onToggleCancelled,
				)
				WelcomeToggleRow(
					title = stringResource(R.string.welcome_feature_irregular_notif),
					subtitle = stringResource(R.string.welcome_feature_irregular_notif_desc),
					checked = state.irregularNotificationsEnabled,
					isDark = isDark,
					onCheckedChange = onToggleIrregular,
				)
				WelcomeToggleRow(
					title = stringResource(R.string.welcome_feature_infocenter_notif),
					subtitle = stringResource(R.string.welcome_feature_infocenter_notif_desc),
					checked = state.infoCenterNotificationsEnabled,
					isDark = isDark,
					onCheckedChange = onToggleInfoCenter,
				)
			}
		}
	}
}

@Composable
private fun WelcomeIdentityPage(
	state: WelcomeUiState,
	isDark: Boolean,
	backdrop: com.sapuseven.untis.core.ui.glass.Backdrop,
	topStickyClearance: androidx.compose.ui.unit.Dp,
	onToggleDisguise: (Boolean) -> Unit,
) {
	Column(
		verticalArrangement = Arrangement.spacedBy(16.dp),
		modifier = Modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(top = topStickyClearance, bottom = 8.dp)
	) {
		Text(
			text = stringResource(R.string.welcome_ready_title),
			fontSize = 24.sp,
			fontWeight = FontWeight.Bold,
			color = UltraPalette.textPrimary(isDark),
		)
		Text(
			text = stringResource(R.string.welcome_ready_desc),
			fontSize = 14.sp,
			lineHeight = 20.sp,
			color = UltraPalette.textSecondary(isDark),
		)

		val glassCardShape = remember { SquircleShape(22.dp) }
		Box(
			modifier = Modifier
				.fillMaxWidth()
				.ultraLiquidGlass(
					backdrop = backdrop,
					shape = glassCardShape,
					reactive = true,
					reactiveStrength = 0.70f,
					allowTilt = false,
					fallbackColor = UltraPalette.card(isDark),
				)
				.ultraGlowGradientSurface(
					shape = glassCardShape,
					isPrimary = false,
					hasStarkContrast = true,
					isDark = isDark,
					intensity = 0.85f,
				)
				.padding(16.dp)
		) {
			WelcomeToggleRow(
				title = stringResource(R.string.welcome_feature_disguise),
				subtitle = stringResource(R.string.welcome_feature_disguise_desc),
				checked = state.disguiseAsUntis,
				isDark = isDark,
				onCheckedChange = onToggleDisguise,
			)
		}
	}
}

@Composable
private fun MiniOutlinePreviewCard(
	label: String,
	borderColor: Color?,
	hasGlow: Boolean,
	softOuterRingStyle: Boolean,
	isDark: Boolean,
	modifier: Modifier = Modifier,
	isCancelled: Boolean = false,
) {
	val bg = if (isDark) Color(0xFF2B2418) else Color(0xFFFBF3E4)
	val textColor = UltraPalette.ensureReadableTextColor(
		background = bg,
		surface = UltraPalette.canvas(isDark),
	)
	val tileShape = remember { SquircleShape(14.dp) }
	val outerShape = remember { SquircleShape(15.25.dp) }
	Box(
		contentAlignment = Alignment.Center,
		modifier = modifier
			.height(54.dp)
			.drawWithCache {
				if (softOuterRingStyle) {
					if (isCancelled && borderColor != null) {
						val ringWidthPx = 2.5.dp.toPx()
						val ringExpandPx = ringWidthPx * 0.5f
						val outerOutline = outerShape.createOutline(
							Size(size.width + ringExpandPx * 2f, size.height + ringExpandPx * 2f),
							layoutDirection,
							this,
						)
						val ringColor = borderColor.copy(alpha = if (isDark) 0.44f else 0.32f)
						val ringStroke = Stroke(width = ringWidthPx)
						onDrawBehind {
							translate(-ringExpandPx, -ringExpandPx) {
								drawOutline(outline = outerOutline, color = ringColor, style = ringStroke)
							}
						}
					} else {
						onDrawBehind {}
					}
				} else if (hasGlow && borderColor != null) {
					val outline = tileShape.createOutline(size, layoutDirection, this)
					val wideGlowPaint = Paint().apply {
						style = PaintingStyle.Stroke
						strokeWidth = 10.dp.toPx()
						color = borderColor.copy(alpha = if (isDark) 0.52f else 0.36f)
						nativePaint.maskFilter = BlurMaskFilter(11.dp.toPx().coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
					}
					val coreGlowPaint = Paint().apply {
						style = PaintingStyle.Stroke
						strokeWidth = 4.5.dp.toPx()
						color = lerpColor(borderColor, Color.White, 0.16f).copy(alpha = if (isDark) 0.74f else 0.52f)
						nativePaint.maskFilter = BlurMaskFilter(5.dp.toPx().coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
					}
					onDrawBehind {
						drawContext.canvas.drawOutline(outline, wideGlowPaint)
						drawContext.canvas.drawOutline(outline, coreGlowPaint)
					}
				} else {
					val outline = tileShape.createOutline(size, layoutDirection, this)
					val shadowOffsetY = 3.5.dp.toPx()
					val shadowPaint = Paint().apply {
						style = PaintingStyle.Fill
						color = Color.Black.copy(alpha = if (isDark) 0.28f else 0.13f)
						nativePaint.maskFilter = BlurMaskFilter(6.dp.toPx().coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
					}
					onDrawBehind {
						translate(0.5.dp.toPx(), shadowOffsetY) {
							drawContext.canvas.drawOutline(outline, shadowPaint)
						}
					}
				}
			}
			.clip(tileShape)
			.background(bg)
			.drawWithCache {
				val outline = tileShape.createOutline(size, layoutDirection, this)
				val borderStroke = Stroke(width = 3.dp.toPx())
				val innerGlowPaint = if (!softOuterRingStyle && hasGlow && borderColor != null) {
					Paint().apply {
						style = PaintingStyle.Stroke
						strokeWidth = 5.dp.toPx()
						color = borderColor.copy(alpha = if (isDark) 0.42f else 0.26f)
						nativePaint.maskFilter = BlurMaskFilter(4.5.dp.toPx().coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
					}
				} else {
					null
				}
				onDrawWithContent {
					drawContent()
					innerGlowPaint?.let { drawContext.canvas.drawOutline(outline, it) }
					if (borderColor != null) {
						drawOutline(outline = outline, color = borderColor, style = borderStroke)
					}
				}
			}
			.padding(horizontal = 6.dp)
	) {
		Text(
			text = label,
			fontSize = 11.5.sp,
			fontWeight = FontWeight.SemiBold,
			color = textColor,
			textAlign = TextAlign.Center,
		)
	}
}

@Composable
private fun WelcomeToggleRow(
	title: String,
	subtitle: String,
	checked: Boolean,
	isDark: Boolean,
	onCheckedChange: (Boolean) -> Unit,
) {
	val performHaptic = rememberUltraHaptics()
	Row(
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(12.dp),
		modifier = Modifier.fillMaxWidth()
	) {
		Column(modifier = Modifier.weight(1f)) {
			Text(
				text = title,
				fontSize = 14.5.sp,
				fontWeight = FontWeight.SemiBold,
				color = UltraPalette.textPrimary(isDark),
			)
			Text(
				text = subtitle,
				fontSize = 12.sp,
				lineHeight = 16.sp,
				color = UltraPalette.textSecondary(isDark),
			)
		}
		UltraSwitch(
			checked = checked,
			hapticOnToggle = false,
			onCheckedChange = {
				performHaptic(if (it) UltraHaptic.ToggleOn else UltraHaptic.ToggleOff)
				onCheckedChange(it)
			},
		)
	}
}
