package com.sapuseven.untis.feature.login

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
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
import com.sapuseven.untis.core.ui.branding.LocalAppBrand
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraGlassIconButton
import com.sapuseven.untis.core.ui.common.UltraGlassScaffold
import com.sapuseven.untis.core.ui.common.UltraGlassTopAppBar
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraSurfaceCard
import com.sapuseven.untis.core.ui.common.rememberDeviceCornerRadii
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraPressScale
import com.sapuseven.untis.core.ui.functional.None
import com.sapuseven.untis.core.ui.glass.LocalBackdrop
import com.sapuseven.untis.core.ui.glass.ultraLiquidGlass
import com.sapuseven.untis.feature.login.schoolsearch.SchoolSearchResults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Back
import top.yukonga.miuix.kmp.icon.glass.Close
import top.yukonga.miuix.kmp.icon.glass.Scan
import top.yukonga.miuix.kmp.icon.glass.Search

@Composable
fun LoginScreen(
	@Suppress("UNUSED_PARAMETER") onDemoClick: () -> Unit,
	onManualDataInputClick: () -> Unit,
	onSchoolSelected: (School) -> Unit,
	onSetSchoolUri: (String) -> Unit,
	viewModel: LoginViewModel = hiltViewModel(),
) {
	val focusManager = LocalFocusManager.current
	val isDark = LocalIsDarkTheme.current
	val appBrand = LocalAppBrand.current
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

	UltraGlassScaffold(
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
					horizontalArrangement = Arrangement.SpaceBetween,
					verticalAlignment = Alignment.CenterVertically,
					modifier = Modifier
						.fillMaxWidth()
						.statusBarsPadding()
						.padding(horizontal = 24.dp, vertical = 16.dp)
				) {
					val wordmarkRes = when {
						appBrand.isOfficialUntis && isDark -> R.drawable.ic_brand_untis_wordmark_light
						appBrand.isOfficialUntis -> R.drawable.ic_brand_untis_wordmark_aubergine
						isDark -> R.drawable.ic_brand_ultrauntis_wordmark_light
						else -> R.drawable.ic_brand_ultrauntis_wordmark_aubergine
					}
					Image(
						painter = painterResource(id = wordmarkRes),
						contentDescription = stringResource(appBrand.appNameRes),
						contentScale = ContentScale.FillHeight,
						modifier = Modifier.height(24.dp),
					)
					Text(
						text = "v1.0.0",
						style = TextStyle(fontFeatureSettings = "tnum", fontSize = 12.sp, fontWeight = FontWeight.Medium),
						color = UltraPalette.textMuted(isDark),
					)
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
			)
		},
		contentWindowInsets = WindowInsets.None,
	) { innerPadding ->
		if (!showSchoolSearch) {
			Column(
				verticalArrangement = Arrangement.spacedBy(20.dp),
				modifier = Modifier
					.fillMaxSize()
					.verticalScroll(rememberScrollState())
					.padding(
						start = 24.dp,
						end = 24.dp,
						top = innerPadding.calculateTopPadding() + 12.dp,
						bottom = innerPadding.calculateBottomPadding() + 20.dp,
					)
			) {
				Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
					Text(
						text = "Connect your school",
						style = TextStyle(
							fontSize = 28.sp,
							lineHeight = 34.sp,
							fontWeight = FontWeight.SemiBold,
							letterSpacing = (-0.4).sp,
						),
						color = UltraPalette.textPrimary(isDark),
					)
					Text(
						text = "Search for your WebUntis school, scan a login QR code, or enter credentials manually",
						fontSize = 15.sp,
						lineHeight = 22.sp,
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
) {
	val deviceCorners = rememberDeviceCornerRadii()
	val dockRadius = deviceCorners.concentricBottomRadius(12.dp, min = 26.dp, max = 34.dp)
	val dockInnerPadding = 10.dp
	val innerCornerRadius = (dockRadius - dockInnerPadding).coerceIn(18.dp, 26.dp)
	val dockShape = remember(dockRadius) { RoundedCornerShape(dockRadius) }
	val btnShape = remember(innerCornerRadius) { RoundedCornerShape(innerCornerRadius) }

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
					.onFocusChanged { if (it.isFocused) onSearchFocus() }
			)

			AnimatedVisibility(visible = showActions) {
				val performHaptic = rememberUltraHaptics()
				val manualInteraction = remember { MutableInteractionSource() }
				val qrInteraction = remember { MutableInteractionSource() }
				Row(
					horizontalArrangement = Arrangement.spacedBy(8.dp),
					modifier = Modifier.fillMaxWidth()
				) {
					Box(
						contentAlignment = Alignment.Center,
						modifier = Modifier
							.weight(1f)
							.height(46.dp)
							.ultraPressScale(manualInteraction, pressedScale = 0.97f)
							.clip(btnShape)
							.background(UltraPalette.textPrimary(isDark))
							.clickable(
								interactionSource = manualInteraction,
								indication = LocalIndication.current,
								onClick = {
									performHaptic(UltraHaptic.Tap)
									onManualClick()
								},
							)
							.padding(horizontal = 12.dp)
					) {
						Text(
							text = stringResource(id = R.string.login_manual_data_input),
							fontSize = 14.sp,
							fontWeight = FontWeight.SemiBold,
							color = UltraPalette.canvas(isDark),
							maxLines = 1,
							overflow = TextOverflow.Ellipsis,
						)
					}

					Row(
						verticalAlignment = Alignment.CenterVertically,
						horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
						modifier = Modifier
							.weight(0.85f)
							.height(46.dp)
							.ultraPressScale(qrInteraction, pressedScale = 0.97f)
							.clip(btnShape)
							.background(UltraPalette.raised(isDark).copy(alpha = if (isDark) 0.72f else 0.85f))
							.clickable(
								interactionSource = qrInteraction,
								indication = LocalIndication.current,
								onClick = {
									performHaptic(UltraHaptic.Tap)
									onScanQrClick()
								},
							)
							.padding(horizontal = 12.dp)
					) {
						Icon(
							imageVector = MiuixIcons.Glass.Scan,
							contentDescription = null,
							tint = UltraPalette.textPrimary(isDark),
							modifier = Modifier.size(16.dp),
						)
						Text(
							text = stringResource(id = R.string.login_scan_code),
							fontSize = 14.sp,
							fontWeight = FontWeight.Medium,
							color = UltraPalette.textPrimary(isDark),
							maxLines = 1,
							overflow = TextOverflow.Ellipsis,
						)
					}
				}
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

	UltraSurfaceCard(
		cornerRadius = 18.dp,
		insideMargin = PaddingValues(16.dp),
		modifier = Modifier.fillMaxWidth()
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
