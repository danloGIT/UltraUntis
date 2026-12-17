package com.sapuseven.untis.feature.login

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.journeyapps.barcodescanner.ScanContract
import com.sapuseven.untis.core.model.timetable.School
import com.sapuseven.untis.core.ui.R
import com.sapuseven.untis.core.ui.branding.BrandWideWordmark
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.branding.LocalIsOledTheme
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraGlassIconButton
import com.sapuseven.untis.core.ui.common.UltraGlassScaffold
import com.sapuseven.untis.core.ui.common.UltraGlassTopAppBar
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.rememberDeviceCornerRadii
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraDuration
import com.sapuseven.untis.core.ui.common.ultraGlowGradientSurface
import com.sapuseven.untis.core.ui.functional.None
import com.sapuseven.untis.core.ui.glass.LocalBackdrop
import com.sapuseven.untis.core.ui.glass.ultraLiquidGlass
import com.sapuseven.untis.feature.login.schoolsearch.SchoolSearchResults
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Back
import top.yukonga.miuix.kmp.icon.glass.Close
import top.yukonga.miuix.kmp.icon.glass.Scan
import top.yukonga.miuix.kmp.icon.glass.Search
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LoginScreen(
	onDemoClick: () -> Unit,
	onManualDataInputClick: () -> Unit,
	onSchoolSelected: (School) -> Unit,
	onSetSchoolUri: (String) -> Unit,
	viewModel: LoginViewModel = hiltViewModel(),
) {
	val focusManager = LocalFocusManager.current
	val isDark = LocalIsDarkTheme.current
	val performHaptic = rememberUltraHaptics()

	val scanLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
		result.contents?.let { uri ->
			performHaptic(UltraHaptic.Confirm)
			onSetSchoolUri(uri)
		}
	}
	SideEffect {
		viewModel.setCodeScanLauncher(scanLauncher)
	}

	var showSchoolSearch by rememberSaveable { mutableStateOf(false) }
	var schoolSearchText by rememberSaveable { mutableStateOf("") }

	LaunchedEffect(showSchoolSearch) {
		if (!showSchoolSearch) focusManager.clearFocus()
	}

	BackHandler(showSchoolSearch) {
		showSchoolSearch = false
		schoolSearchText = ""
	}

	Box(modifier = Modifier.fillMaxSize()) {
		AnimatedLoginGradientBackground(modifier = Modifier.fillMaxSize())

		UltraGlassScaffold(
			containerColor = Color.Transparent,
			ambientBackground = false,
			topBar = {
				if (showSchoolSearch) {
					UltraGlassTopAppBar(
						title = stringResource(id = R.string.logindatainput_school),
						expandable = false,
						progressiveBlur = false,
						isContentScrolled = false,
						navigationIcon = {
							UltraGlassIconButton(onClick = {
								showSchoolSearch = false
								schoolSearchText = ""
							}) {
								Icon(
									imageVector = MiuixIcons.Glass.Back,
									contentDescription = stringResource(id = R.string.all_back),
									tint = UltraPalette.textPrimary(isDark),
								)
							}
						},
						actions = {
							UltraGlassIconButton(onClick = { viewModel.onCodeScanClick(onSetSchoolUri) }) {
								Icon(
									imageVector = MiuixIcons.Glass.Scan,
									contentDescription = stringResource(id = R.string.login_scan_code),
									tint = UltraPalette.textPrimary(isDark),
								)
							}
						}
					)
				} else {
					Row(
						horizontalArrangement = Arrangement.Start,
						verticalAlignment = Alignment.CenterVertically,
						modifier = Modifier
							.fillMaxWidth()
							.statusBarsPadding()
							.padding(horizontal = 24.dp, vertical = 20.dp)
					) {
						BrandWideWordmark(height = 24.dp)
					}
				}
			},
			bottomBar = {
				LoginGlassDock(
					query = schoolSearchText,
					showActions = !showSchoolSearch,
					isDark = isDark,
					onQueryChange = { schoolSearchText = it },
					onSearchFocus = {
						if (!showSchoolSearch) {
							performHaptic(UltraHaptic.Tap)
							showSchoolSearch = true
						}
					},
					onClearQuery = {
						performHaptic(UltraHaptic.Tick)
						schoolSearchText = ""
					},
					onManualClick = onManualDataInputClick,
					onScanQrClick = { viewModel.onCodeScanClick(onSetSchoolUri) },
					onDemoClick = onDemoClick,
				)
			},
			contentWindowInsets = WindowInsets.None,
		) { innerPadding ->
			if (!showSchoolSearch) {
				Column(
					verticalArrangement = Arrangement.spacedBy(24.dp),
					modifier = Modifier
						.fillMaxSize()
						.verticalScroll(rememberScrollState())
						.padding(
							start = 24.dp,
							end = 24.dp,
							top = innerPadding.calculateTopPadding() + 8.dp,
							bottom = innerPadding.calculateBottomPadding() + 24.dp,
						)
				) {
					Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
						Text(
							text = stringResource(id = R.string.login_welcome),
							style = MiuixTheme.textStyles.headline1.copy(
								fontWeight = FontWeight.SemiBold,
								letterSpacing = (-0.5).sp,
							),
							color = UltraPalette.textPrimary(isDark),
						)
						Text(
							text = stringResource(id = R.string.login_search_by_school_name_or_address),
							style = MiuixTheme.textStyles.body2,
							color = UltraPalette.textSecondary(isDark),
						)
					}

					TimetableWeekVignette(isDark = isDark)
				}
			} else {
				SchoolSearchResults(
					modifier = Modifier.fillMaxSize(),
					query = schoolSearchText,
					contentPadding = PaddingValues(
						start = 12.dp,
						end = 12.dp,
						top = innerPadding.calculateTopPadding() + 8.dp,
						bottom = innerPadding.calculateBottomPadding() + 12.dp,
					),
					onSchoolSelected = onSchoolSelected,
				)
			}
		}
	}
}

@Composable
internal fun AnimatedLoginGradientBackground(
	modifier: Modifier = Modifier,
) {
	val isDark = LocalIsDarkTheme.current
	val isOled = LocalIsOledTheme.current
	val speedScale = LocalAnimationSpeedScale.current
	val transition = rememberInfiniteTransition(label = "loginAmbientGradient")
	val driftA by transition.animateFloat(
		initialValue = 0f,
		targetValue = (2f * PI).toFloat(),
		animationSpec = infiniteRepeatable(
			animation = tween(durationMillis = ultraDuration(16000, speedScale), easing = LinearEasing),
			repeatMode = RepeatMode.Restart,
		),
		label = "loginDriftA",
	)
	val driftB by transition.animateFloat(
		initialValue = 0f,
		targetValue = (2f * PI).toFloat(),
		animationSpec = infiniteRepeatable(
			animation = tween(durationMillis = ultraDuration(22000, speedScale), easing = LinearEasing),
			repeatMode = RepeatMode.Restart,
		),
		label = "loginDriftB",
	)

	val baseStops = remember(isDark, isOled) {
		when {
			isDark && isOled -> listOf(Color(0xFF040205), Color(0xFF100412), Color(0xFF180519))
			isDark -> listOf(Color(0xFF0C040E), Color(0xFF1B0719), Color(0xFF2B0A26))
			else -> listOf(Color(0xFFFAF6F8), Color(0xFFF6EEF3), Color(0xFFF2E7EE))
		}
	}

	Canvas(modifier = modifier) {
		drawRect(
			brush = Brush.linearGradient(
				colors = baseStops,
				start = Offset.Zero,
				end = Offset(size.width * 0.85f, size.height),
			)
		)

		val warmCenter = Offset(
			x = size.width * (0.28f + 0.14f * cos(driftA)),
			y = size.height * (0.22f + 0.10f * sin(driftA)),
		)
		drawCircle(
			brush = Brush.radialGradient(
				colors = listOf(
					Color(0xFFFF5E3D).copy(alpha = if (isDark) (if (isOled) 0.13f else 0.17f) else 0.11f),
					Color.Transparent,
				),
				center = warmCenter,
				radius = size.maxDimension * 0.56f,
			),
			radius = size.maxDimension * 0.56f,
			center = warmCenter,
		)

		val plumCenter = Offset(
			x = size.width * (0.74f + 0.14f * sin(driftB)),
			y = size.height * (0.64f + 0.12f * cos(driftB)),
		)
		drawCircle(
			brush = Brush.radialGradient(
				colors = listOf(
					Color(0xFF9A2370).copy(alpha = if (isDark) (if (isOled) 0.16f else 0.22f) else 0.10f),
					Color.Transparent,
				),
				center = plumCenter,
				radius = size.maxDimension * 0.62f,
			),
			radius = size.maxDimension * 0.62f,
			center = plumCenter,
		)
	}
}

@Composable
private fun LoginGlassDock(
	query: String,
	showActions: Boolean,
	isDark: Boolean,
	onQueryChange: (String) -> Unit,
	onSearchFocus: () -> Unit,
	onClearQuery: () -> Unit,
	onManualClick: () -> Unit,
	onScanQrClick: () -> Unit,
	onDemoClick: () -> Unit,
) {
	val deviceCorners = rememberDeviceCornerRadii()
	val dockRadius = deviceCorners.sheetBottomRadius(inset = 12.dp, fallback = 28.dp, min = 24.dp, max = 36.dp)
	val dockInnerPadding = 10.dp
	val innerCornerRadius = (dockRadius - dockInnerPadding).coerceIn(18.dp, 26.dp)
	val dockShape = remember(dockRadius) { SquircleShape(dockRadius) }
	val innerSquircle = remember(innerCornerRadius) { SquircleShape(innerCornerRadius) }

	Box(
		modifier = Modifier
			.fillMaxWidth()
			.windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
			.padding(horizontal = 12.dp, vertical = 10.dp)
	) {
		Column(
			verticalArrangement = Arrangement.spacedBy(10.dp),
			modifier = Modifier
				.fillMaxWidth()
				.ultraLiquidGlass(
					backdrop = LocalBackdrop.current,
					shape = dockShape,
					blurRadius = 14.dp,
					refractionHeight = 20.dp,
					refractionAmount = 28.dp,
					chromaticAberration = true,
					isOverlay = false,
					fallbackColor = UltraPalette.card(isDark).copy(alpha = 0.96f),
				)
				.padding(dockInnerPadding)
		) {
			TextField(
				value = query,
				onValueChange = onQueryChange,
				singleLine = true,
				cornerRadius = innerCornerRadius,
				label = stringResource(id = R.string.login_search_by_school_name_or_address),
				useLabelAsPlaceholder = true,
				leadingIcon = {
					Icon(
						imageVector = MiuixIcons.Glass.Search,
						contentDescription = null,
						tint = UltraPalette.textSecondary(isDark),
						modifier = Modifier
							.padding(start = 12.dp, end = 6.dp)
							.size(18.dp),
					)
				},
				trailingIcon = if (query.isNotEmpty()) {
					{
						IconButton(onClick = onClearQuery) {
							Icon(
								imageVector = MiuixIcons.Glass.Close,
								contentDescription = null,
								tint = UltraPalette.textMuted(isDark),
								modifier = Modifier.size(16.dp),
							)
						}
					}
				} else {
					null
				},
				modifier = Modifier
					.fillMaxWidth()
					.ultraGlowGradientSurface(
						shape = innerSquircle,
						isPrimary = false,
						hasStarkContrast = true,
						isDark = isDark,
						intensity = 0.72f,
					)
					.onFocusChanged { if (it.isFocused) onSearchFocus() }
			)

			AnimatedVisibility(visible = showActions) {
				val performHaptic = rememberUltraHaptics()
				Row(
					horizontalArrangement = Arrangement.spacedBy(8.dp),
					modifier = Modifier.fillMaxWidth()
				) {
					TextButton(
						text = stringResource(id = R.string.login_manual_data_input),
						colors = ButtonDefaults.textButtonColorsPrimary(),
						cornerRadius = innerCornerRadius,
						onClick = {
							performHaptic(UltraHaptic.Tap)
							onManualClick()
						},
						modifier = Modifier
							.weight(1f)
							.ultraGlowGradientSurface(
								shape = innerSquircle,
								isPrimary = true,
								isDark = isDark,
							),
					)
					TextButton(
						text = stringResource(id = R.string.login_scan_code),
						colors = ButtonDefaults.textButtonColors(),
						cornerRadius = innerCornerRadius,
						onClick = {
							performHaptic(UltraHaptic.Tap)
							onScanQrClick()
						},
						modifier = Modifier
							.weight(0.85f)
							.ultraGlowGradientSurface(
								shape = innerSquircle,
								isPrimary = false,
								hasStarkContrast = true,
								isDark = isDark,
								intensity = 0.78f,
							),
					)
				}
			}

			AnimatedVisibility(visible = showActions) {
				val performHaptic = rememberUltraHaptics()
				TextButton(
					text = stringResource(id = R.string.login_test_mode),
					colors = ButtonDefaults.textButtonColors(),
					cornerRadius = innerCornerRadius,
					onClick = {
						performHaptic(UltraHaptic.Tap)
						onDemoClick()
					},
					modifier = Modifier
						.fillMaxWidth()
						.ultraGlowGradientSurface(
							shape = innerSquircle,
							isPrimary = false,
							hasStarkContrast = true,
							isDark = isDark,
							intensity = 0.6f,
						),
				)
			}
		}
	}
}

@Composable
private fun TimetableWeekVignette(isDark: Boolean) {
	val tnum = TextStyle(fontFeatureSettings = "tnum")
	val muted = UltraPalette.textMuted(isDark)
	val hairline = UltraPalette.hairline(isDark)
	val coral = Color(0xFFFF5E3D)
	val cardShape = remember { SquircleShape(16.dp) }

	Card(
		cornerRadius = 16.dp,
		insideMargin = PaddingValues(16.dp),
		modifier = Modifier
			.fillMaxWidth()
			.ultraGlowGradientSurface(
				shape = cardShape,
				isPrimary = false,
				surfaceColor = UltraPalette.card(isDark),
				backgroundColor = UltraPalette.canvas(isDark),
				isDark = isDark,
				intensity = 0.68f,
			)
	) {
		Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
			Row(
				horizontalArrangement = Arrangement.SpaceBetween,
				verticalAlignment = Alignment.CenterVertically,
				modifier = Modifier.fillMaxWidth()
			) {
				Text(
					text = "Mon 14 · Tue 15",
					fontSize = 13.sp,
					fontWeight = FontWeight.SemiBold,
					color = UltraPalette.textPrimary(isDark),
				)
				Text(
					text = "08:00 – 13:05",
					style = tnum.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
					color = muted,
				)
			}

			HorizontalDivider(color = hairline)

			VignetteSlotRow(
				period = "1",
				time = "08:00",
				isDark = isDark,
			) {
				VignetteLessonTile(
					subject = "Math",
					meta = "204 · Weber",
					containerColor = if (isDark) Color(0xFF2B2418) else Color(0xFFFBF3E4),
					accentColor = if (isDark) Color(0xFFE59D2C) else Color(0xFFC97A00),
					textColor = if (isDark) Color(0xFFF6EDE0) else Color(0xFF2D2006),
					secondaryColor = if (isDark) Color(0xFFB5A68E) else Color(0xFF70582C),
					modifier = Modifier.weight(1f),
				)
				VignetteLessonTile(
					subject = "Chemistry",
					meta = "Lab 1 · Braun",
					containerColor = if (isDark) Color(0xFF192B24) else Color(0xFFE7F5ED),
					accentColor = if (isDark) Color(0xFF56B881) else Color(0xFF237A4B),
					textColor = if (isDark) Color(0xFFE4F4EC) else Color(0xFF0E3320),
					secondaryColor = if (isDark) Color(0xFF8FB8A2) else Color(0xFF3E6E52),
					modifier = Modifier.weight(1f),
				)
			}

			Box(modifier = Modifier.fillMaxWidth()) {
				VignetteSlotRow(
					period = "2",
					time = "09:45",
					isDark = isDark,
				) {
					VignetteLessonTile(
						subject = "Physics",
						meta = "Lab 2 · Room change",
						containerColor = if (isDark) Color(0xFF231E33) else Color(0xFFF1EDFA),
						accentColor = if (isDark) Color(0xFF9C84EB) else Color(0xFF6B46C1),
						textColor = if (isDark) Color(0xFFECE8FA) else Color(0xFF241447),
						secondaryColor = if (isDark) Color(0xFFABA1CC) else Color(0xFF5D468F),
						showDot = true,
						dotColor = if (isDark) Color(0xFF9C84EB) else Color(0xFF6B46C1),
						modifier = Modifier.weight(1f),
					)
					VignetteLessonTile(
						subject = "English",
						meta = "108 · Klein",
						containerColor = if (isDark) Color(0xFF1A2533) else Color(0xFFE9F1FC),
						accentColor = if (isDark) Color(0xFF5C9CE6) else Color(0xFF2665B5),
						textColor = if (isDark) Color(0xFFE6EFFA) else Color(0xFF102A4A),
						secondaryColor = if (isDark) Color(0xFF94ADC9) else Color(0xFF42628A),
						modifier = Modifier.weight(1f),
					)
				}

				Row(
					verticalAlignment = Alignment.CenterVertically,
					modifier = Modifier
						.align(Alignment.BottomEnd)
						.fillMaxWidth()
						.padding(start = 44.dp)
				) {
					Spacer(Modifier.weight(1f))
					Box(
						modifier = Modifier
							.weight(1f)
							.padding(start = 4.dp)
					) {
						Row(verticalAlignment = Alignment.CenterVertically) {
							Box(
								modifier = Modifier
									.size(6.dp)
									.clip(CircleShape)
									.background(coral)
							)
							Box(
								modifier = Modifier
									.weight(1f)
									.height(1.5.dp)
									.background(coral)
							)
						}
					}
				}
			}

			VignetteSlotRow(
				period = "3",
				time = "11:30",
				isDark = isDark,
			) {
				VignetteLessonTile(
					subject = "History",
					meta = "302 · Richter",
					containerColor = if (isDark) Color(0xFF301D22) else Color(0xFFFCECEF),
					accentColor = coral,
					textColor = if (isDark) Color(0xFFFAEAEF) else Color(0xFF47121E),
					secondaryColor = if (isDark) Color(0xFFC498A2) else Color(0xFF82414E),
					modifier = Modifier.weight(1f),
				)
				VignetteLessonTile(
					subject = "Math",
					meta = "204 · Weber",
					containerColor = if (isDark) Color(0xFF2B2418) else Color(0xFFFBF3E4),
					accentColor = if (isDark) Color(0xFFE59D2C) else Color(0xFFC97A00),
					textColor = if (isDark) Color(0xFFF6EDE0) else Color(0xFF2D2006),
					secondaryColor = if (isDark) Color(0xFFB5A68E) else Color(0xFF70582C),
					modifier = Modifier.weight(1f),
				)
			}
		}
	}
}

@Composable
private fun VignetteSlotRow(
	period: String,
	time: String,
	isDark: Boolean,
	content: @Composable RowScope.() -> Unit,
) {
	Row(
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(8.dp),
		modifier = Modifier.fillMaxWidth()
	) {
		Column(
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.Center,
			modifier = Modifier.width(36.dp)
		) {
			Text(
				text = period,
				style = TextStyle(fontFeatureSettings = "tnum", fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
				color = UltraPalette.textPrimary(isDark),
			)
			Text(
				text = time,
				style = TextStyle(fontFeatureSettings = "tnum", fontSize = 10.sp),
				color = UltraPalette.textMuted(isDark),
			)
		}
		Row(
			horizontalArrangement = Arrangement.spacedBy(8.dp),
			modifier = Modifier.weight(1f)
		) {
			content()
		}
	}
}

@Composable
private fun VignetteLessonTile(
	subject: String,
	meta: String,
	containerColor: Color,
	accentColor: Color,
	textColor: Color,
	secondaryColor: Color,
	modifier: Modifier = Modifier,
	showDot: Boolean = false,
	dotColor: Color = accentColor,
) {
	Row(
		verticalAlignment = Alignment.CenterVertically,
		modifier = modifier
			.clip(SquircleShape(10.dp))
			.background(containerColor)
			.padding(horizontal = 6.dp, vertical = 8.dp)
	) {
		Box(
			modifier = Modifier
				.width(3.dp)
				.height(28.dp)
				.clip(CircleShape)
				.background(accentColor)
		)
		Spacer(Modifier.width(8.dp))
		Column(
			verticalArrangement = Arrangement.spacedBy(2.dp),
			modifier = Modifier.weight(1f)
		) {
			Row(
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.SpaceBetween,
				modifier = Modifier.fillMaxWidth()
			) {
				Text(
					text = subject,
					fontSize = 13.sp,
					fontWeight = FontWeight.SemiBold,
					color = textColor,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
					modifier = Modifier.weight(1f),
				)
				if (showDot) {
					Box(
						modifier = Modifier
							.size(5.dp)
							.clip(CircleShape)
							.background(dotColor)
					)
				}
			}
			Text(
				text = meta,
				fontSize = 11.sp,
				color = secondaryColor,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis,
			)
		}
	}
}
