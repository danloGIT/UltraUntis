package com.sapuseven.untis.feature.login.welcome

import android.Manifest
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.sapuseven.untis.core.ui.branding.AppBrand
import com.sapuseven.untis.core.ui.branding.AppIdentityManager
import com.sapuseven.untis.core.ui.branding.BrandWordmark
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.AmbientGlassCanvas
import com.sapuseven.untis.core.ui.common.LocalBackdrop
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraSwitch
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraPressBounce
import com.sapuseven.untis.core.ui.common.ultraPressScale
import com.sapuseven.untis.core.ui.glass.layerBackdrop
import com.sapuseven.untis.core.ui.glass.rememberLayerBackdrop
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
			animation = tween(2800, easing = FastOutSlowInEasing),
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
								animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
								label = "welcomeDot$idx",
							)
							Box(
								modifier = Modifier
									.height(7.dp)
									.width(dotWidth)
									.clip(CircleShape)
									.background(
										if (selected) MiuixTheme.colorScheme.primary
										else UltraPalette.textMuted(isDark).copy(alpha = 0.36f)
									)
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

				HorizontalPager(
					state = pagerState,
					contentPadding = PaddingValues(horizontal = 18.dp),
					pageSpacing = 14.dp,
					modifier = Modifier
						.weight(1f)
						.fillMaxWidth()
				) { page ->
					val cardScale by animateFloatAsState(
						targetValue = if (pagerState.currentPage == page) 1f else 0.96f,
						animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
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
								floatY = floatY,
								isDark = isDark,
								backdrop = backdrop,
							)
							1 -> WelcomeVisualsPage(
								state = state,
								isDark = isDark,
								backdrop = backdrop,
								onToggleUltraGlass = viewModel::setUltraGlassEnabled,
								onBlurChange = viewModel::setUltraGlassBlur,
								onToggleOutlines = viewModel::setLessonOutlinesEnabled,
								onToggleCancelledGlow = viewModel::setCancelledGlowEnabled,
							)
							2 -> WelcomeNotificationsPage(
								state = state,
								isDark = isDark,
								backdrop = backdrop,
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
							)
							else -> WelcomeIdentityPage(
								state = state,
								isDark = isDark,
								backdrop = backdrop,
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

				Row(
					horizontalArrangement = Arrangement.spacedBy(12.dp),
					verticalAlignment = Alignment.CenterVertically,
					modifier = Modifier
						.fillMaxWidth()
						.padding(horizontal = 20.dp, vertical = 16.dp)
				) {
					if (pagerState.currentPage > 0) {
						val backInteraction = remember { MutableInteractionSource() }
						Box(
							contentAlignment = Alignment.Center,
							modifier = Modifier
								.height(50.dp)
								.weight(0.38f)
								.ultraPressScale(backInteraction, pressedScale = 0.96f)
								.ultraLiquidGlass(
									backdrop = backdrop,
									shape = RoundedCornerShape(18.dp),
									fallbackColor = UltraPalette.card(isDark),
								)
								.clickable(
									interactionSource = backInteraction,
									indication = LocalIndication.current,
								) {
									performHaptic(UltraHaptic.Tap)
									scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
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
					val isLast = pagerState.currentPage == 3
					Box(
						contentAlignment = Alignment.Center,
						modifier = Modifier
							.height(50.dp)
							.weight(1f)
							.ultraPressScale(nextInteraction, pressedScale = 0.97f)
							.clip(RoundedCornerShape(18.dp))
							.background(MiuixTheme.colorScheme.primary)
							.clickable(
								interactionSource = nextInteraction,
								indication = LocalIndication.current,
							) {
								performHaptic(UltraHaptic.Confirm)
								if (isLast) {
									viewModel.finishOnboarding(onComplete)
								} else {
									scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
								}
							}
					) {
						AnimatedContent(
							targetState = isLast,
							transitionSpec = {
								(fadeIn(tween(200)) + scaleIn(initialScale = 0.94f)) togetherWith
									(fadeOut(tween(150)) + scaleOut(targetScale = 0.94f))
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
	floatY: Float,
	isDark: Boolean,
	backdrop: com.sapuseven.untis.core.ui.glass.Backdrop,
) {
	Column(
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.Center,
		modifier = Modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(vertical = 8.dp)
	) {
		Box(
			contentAlignment = Alignment.Center,
			modifier = Modifier
				.graphicsLayer { translationY = floatY }
				.ultraLiquidGlass(
					backdrop = backdrop,
					shape = RoundedCornerShape(26.dp),
					fallbackColor = UltraPalette.card(isDark),
				)
				.padding(horizontal = 24.dp, vertical = 20.dp)
		) {
			BrandWordmark(
				iconSize = 42.dp,
				textSize = 26.sp,
				showIconWithOfficialLogo = true,
			)
		}

		Spacer(Modifier.height(24.dp))

		val greeting = if (state.userName.isNotBlank()) {
			stringResource(R.string.welcome_title_named, state.userName)
		} else {
			stringResource(R.string.welcome_title_default)
		}
		Text(
			text = greeting,
			fontSize = 26.sp,
			fontWeight = FontWeight.Bold,
			textAlign = TextAlign.Center,
			color = UltraPalette.textPrimary(isDark),
		)

		if (state.schoolName.isNotBlank()) {
			Spacer(Modifier.height(6.dp))
			Text(
				text = state.schoolName,
				fontSize = 14.sp,
				fontWeight = FontWeight.Medium,
				textAlign = TextAlign.Center,
				color = MiuixTheme.colorScheme.primary,
			)
		}

		Spacer(Modifier.height(12.dp))
		Text(
			text = stringResource(R.string.welcome_subtitle_intro),
			fontSize = 14.sp,
			lineHeight = 20.sp,
			textAlign = TextAlign.Center,
			color = UltraPalette.textSecondary(isDark),
			modifier = Modifier.padding(horizontal = 12.dp),
		)

		Spacer(Modifier.height(22.dp))
		Box(
			modifier = Modifier
				.fillMaxWidth()
				.ultraLiquidGlass(
					backdrop = backdrop,
					shape = RoundedCornerShape(22.dp),
					fallbackColor = UltraPalette.card(isDark),
				)
				.padding(18.dp)
		) {
			Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
				WelcomeBullet(stringResource(R.string.welcome_highlight_glass), isDark)
				WelcomeBullet(stringResource(R.string.welcome_highlight_alerts), isDark)
				WelcomeBullet(stringResource(R.string.welcome_highlight_outlines), isDark)
			}
		}
	}
}

@Composable
private fun WelcomeVisualsPage(
	state: WelcomeUiState,
	isDark: Boolean,
	backdrop: com.sapuseven.untis.core.ui.glass.Backdrop,
	onToggleUltraGlass: (Boolean) -> Unit,
	onBlurChange: (Float) -> Unit,
	onToggleOutlines: (Boolean) -> Unit,
	onToggleCancelledGlow: (Boolean) -> Unit,
) {
	Column(
		verticalArrangement = Arrangement.spacedBy(14.dp),
		modifier = Modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(vertical = 8.dp)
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
				isDark = isDark,
				modifier = Modifier.weight(1f),
			)
			MiniOutlinePreviewCard(
				label = stringResource(R.string.welcome_preview_irregular),
				borderColor = if (state.lessonOutlinesEnabled) {
					if (isDark) Color(0xFFA855F7) else Color(0xFF9333EA)
				} else null,
				hasGlow = false,
				isDark = isDark,
				modifier = Modifier.weight(1f),
			)
			MiniOutlinePreviewCard(
				label = stringResource(R.string.welcome_preview_cancelled),
				borderColor = if (state.lessonOutlinesEnabled) Color(0xFFFF3B30) else null,
				hasGlow = state.cancelledGlowEnabled,
				isDark = isDark,
				modifier = Modifier.weight(1f),
			)
		}

		Box(
			modifier = Modifier
				.fillMaxWidth()
				.ultraLiquidGlass(
					backdrop = backdrop,
					shape = RoundedCornerShape(22.dp),
					fallbackColor = UltraPalette.card(isDark),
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
			}
		}
	}
}

@Composable
private fun WelcomeNotificationsPage(
	state: WelcomeUiState,
	isDark: Boolean,
	backdrop: com.sapuseven.untis.core.ui.glass.Backdrop,
	onToggleAutoAlarm: (Boolean) -> Unit,
	onToggleAutoAlarmNotif: (Boolean) -> Unit,
	onToggleExam: (Boolean) -> Unit,
	onToggleCancelled: (Boolean) -> Unit,
	onToggleIrregular: (Boolean) -> Unit,
	onToggleHomework: (Boolean) -> Unit,
) {
	Column(
		verticalArrangement = Arrangement.spacedBy(12.dp),
		modifier = Modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(vertical = 8.dp)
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

		Box(
			modifier = Modifier
				.fillMaxWidth()
				.ultraLiquidGlass(
					backdrop = backdrop,
					shape = RoundedCornerShape(22.dp),
					fallbackColor = UltraPalette.card(isDark),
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
			}
		}
	}
}

@Composable
private fun WelcomeIdentityPage(
	state: WelcomeUiState,
	isDark: Boolean,
	backdrop: com.sapuseven.untis.core.ui.glass.Backdrop,
	onToggleDisguise: (Boolean) -> Unit,
) {
	Column(
		verticalArrangement = Arrangement.spacedBy(16.dp),
		modifier = Modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(vertical = 8.dp)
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

		Box(
			modifier = Modifier
				.fillMaxWidth()
				.ultraLiquidGlass(
					backdrop = backdrop,
					shape = RoundedCornerShape(22.dp),
					fallbackColor = UltraPalette.card(isDark),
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
private fun WelcomeBullet(text: String, isDark: Boolean) {
	Row(
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(10.dp),
	) {
		Box(
			modifier = Modifier
				.size(8.dp)
				.clip(CircleShape)
				.background(MiuixTheme.colorScheme.primary)
		)
		Text(
			text = text,
			fontSize = 13.5.sp,
			color = UltraPalette.textPrimary(isDark),
		)
	}
}

@Composable
private fun MiniOutlinePreviewCard(
	label: String,
	borderColor: Color?,
	hasGlow: Boolean,
	isDark: Boolean,
	modifier: Modifier = Modifier,
) {
	val bg = if (isDark) Color(0xFF2B2418) else Color(0xFFFBF3E4)
	val textColor = UltraPalette.ensureReadableTextColor(
		background = bg,
		surface = UltraPalette.canvas(isDark),
	)
	Box(
		contentAlignment = Alignment.Center,
		modifier = modifier
			.height(54.dp)
			.drawBehind {
				if (hasGlow && borderColor != null) {
					drawRoundRect(
						color = borderColor.copy(alpha = 0.24f),
						cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
						style = Stroke(width = 16f),
					)
				}
			}
			.clip(SquircleShape(14.dp))
			.background(bg)
			.drawBehind {
				if (borderColor != null) {
					drawRoundRect(
						color = borderColor,
						cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
						style = Stroke(width = 8f),
					)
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
