package com.sapuseven.untis.feature.settings.fragments

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Transition
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil.compose.SubcomposeAsyncImage
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.UltraGlassIconButton
import com.sapuseven.untis.core.ui.common.UltraGlassScaffold
import com.sapuseven.untis.core.ui.common.UltraGlassTopAppBar
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraProgressiveBlurContainer
import com.sapuseven.untis.core.ui.functional.None
import com.sapuseven.untis.feature.settings.ContributorsUiState
import com.sapuseven.untis.feature.settings.R
import com.sapuseven.untis.feature.settings.SettingsExpandBlurContainer
import com.sapuseven.untis.feature.settings.SettingsViewModel
import com.sapuseven.untis.feature.settings.navigation.SettingsTransitionState
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Back
import top.yukonga.miuix.kmp.icon.glass.ChevronForward
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SettingsCategoryAboutContributors(
	navController: NavController,
	routeKey: String,
	entryId: String,
	transition: Transition<EnterExitState>,
	transitionState: SettingsTransitionState,
) {
	val viewModel: SettingsViewModel = hiltViewModel()
	val state by viewModel.contributorsState.collectAsStateWithLifecycle()
	val uriHandler = LocalUriHandler.current
	val isDark = LocalIsDarkTheme.current
	val scope = rememberCoroutineScope()

	LaunchedEffect(Unit) {
		viewModel.loadContributors()
	}

	SettingsExpandBlurContainer(
		routeKey = routeKey,
		navController = navController,
		entryId = entryId,
		transition = transition,
		transitionState = transitionState,
	) {
	UltraGlassScaffold(
		topBar = {
			UltraGlassTopAppBar(
				title = stringResource(id = R.string.feature_settings_preference_info_contributors),
				expandable = false,
				navigationIcon = {
					UltraGlassIconButton(onClick = { navController.navigateUp() }) {
						Icon(
							imageVector = MiuixIcons.Glass.Back,
							contentDescription = stringResource(id = com.sapuseven.untis.core.ui.R.string.all_back),
							tint = MiuixTheme.colorScheme.onSurface
						)
					}
				}
			)
		},
		contentWindowInsets = WindowInsets.None
	) { innerPadding ->
		val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
		when (val uiState = state) {
			ContributorsUiState.Loading -> {
				Box(
					contentAlignment = Alignment.Center,
					modifier = Modifier
						.fillMaxSize()
						.padding(innerPadding)
				) {
					InfiniteProgressIndicator(color = MiuixTheme.colorScheme.primary)
				}
			}

			is ContributorsUiState.Success -> {
				val listState = rememberLazyListState()
				UltraProgressiveBlurContainer(
					showTopBlur = listState.canScrollBackward,
					showBottomBlur = listState.canScrollForward,
					topBlurHeight = 20.dp,
					bottomBlurHeight = 24.dp,
					modifier = Modifier.fillMaxSize(),
				) {
					LazyColumn(
						state = listState,
						verticalArrangement = Arrangement.spacedBy(8.dp),
						contentPadding = PaddingValues(
							start = 12.dp,
							end = 12.dp,
							top = innerPadding.calculateTopPadding() + 8.dp,
							bottom = innerPadding.calculateBottomPadding() + bottomInset + 20.dp
						),
						modifier = Modifier.fillMaxSize()
					) {
						if (uiState.isFallback) {
							item(key = "fallback_notice") {
								Card(modifier = Modifier.fillMaxWidth()) {
									Row(
										verticalAlignment = Alignment.CenterVertically,
										horizontalArrangement = Arrangement.spacedBy(12.dp),
										modifier = Modifier
											.fillMaxWidth()
											.padding(horizontal = 16.dp, vertical = 12.dp)
									) {
										Text(
											text = "Offline preview — connect to load live GitHub stats",
											style = MiuixTheme.textStyles.body2,
											color = UltraPalette.textSecondary(isDark),
											modifier = Modifier.weight(1f),
										)
										TextButton(
											text = "Retry",
											colors = ButtonDefaults.textButtonColors(),
											onClick = { scope.launch { viewModel.loadContributors(force = true) } },
										)
									}
								}
							}
						}

						items(uiState.contributors, key = { it.login }) { contributor ->
							Card(modifier = Modifier.fillMaxWidth()) {
								Row(
									verticalAlignment = Alignment.CenterVertically,
									horizontalArrangement = Arrangement.spacedBy(14.dp),
									modifier = Modifier
										.fillMaxWidth()
										.clickable { uriHandler.openUri(contributor.htmlUrl) }
										.padding(horizontal = 16.dp, vertical = 12.dp)
								) {
									val initial = contributor.login.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
									val avatarFallback: @Composable () -> Unit = {
										Box(
											contentAlignment = Alignment.Center,
											modifier = Modifier
												.fillMaxSize()
												.background(MiuixTheme.colorScheme.primary.copy(alpha = 0.16f))
										) {
											Text(
												text = initial,
												fontSize = 16.sp,
												fontWeight = FontWeight.SemiBold,
												color = MiuixTheme.colorScheme.primary,
											)
										}
									}
									SubcomposeAsyncImage(
										model = contributor.avatarUrl,
										contentDescription = contributor.login,
										contentScale = ContentScale.Crop,
										loading = { avatarFallback() },
										error = { avatarFallback() },
										modifier = Modifier
											.size(44.dp)
											.clip(CircleShape)
									)

									Column(
										verticalArrangement = Arrangement.spacedBy(2.dp),
										modifier = Modifier.weight(1f)
									) {
										Text(
											text = contributor.login,
											style = MiuixTheme.textStyles.body1,
											fontWeight = FontWeight.SemiBold,
											color = UltraPalette.textPrimary(isDark),
										)
										val roleText = when {
											contributor.login.equals("danloGIT", ignoreCase = true) && uiState.isFallback ->
												"Maintainer · UltraUntis"
											contributor.login.equals("SapuSeven", ignoreCase = true) && uiState.isFallback ->
												"BetterUntis Foundation"
											else ->
												pluralStringResource(
													id = R.plurals.feature_settings_preferences_contributors_contributions,
													count = contributor.contributions,
													contributor.contributions,
												)
										}
										Text(
											text = roleText,
											style = MiuixTheme.textStyles.body2.merge(TextStyle(fontFeatureSettings = "tnum")),
											color = UltraPalette.textSecondary(isDark),
										)
									}

									Icon(
										imageVector = MiuixIcons.Glass.ChevronForward,
										contentDescription = null,
										tint = UltraPalette.textMuted(isDark),
										modifier = Modifier.size(18.dp),
									)
								}
							}
						}
					}
				}
			}
		}
	}
	}
}
