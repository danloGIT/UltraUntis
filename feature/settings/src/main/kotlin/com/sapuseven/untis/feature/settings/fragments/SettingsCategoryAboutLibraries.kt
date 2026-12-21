package com.sapuseven.untis.feature.settings.fragments

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Transition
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.UltraDialog
import com.sapuseven.untis.core.ui.common.UltraGlassIconButton
import com.sapuseven.untis.core.ui.common.UltraGlassScaffold
import com.sapuseven.untis.core.ui.common.UltraGlassTopAppBar
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraProgressiveBlurContainer
import com.sapuseven.untis.core.ui.functional.None
import com.sapuseven.untis.feature.settings.R
import com.sapuseven.untis.feature.settings.SettingsExpandBlurContainer
import com.sapuseven.untis.feature.settings.navigation.SettingsTransitionState
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Back
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SettingsCategoryAboutLibraries(
	navController: NavController,
	routeKey: String,
	entryId: String,
	transition: Transition<EnterExitState>,
	transitionState: SettingsTransitionState,
) {
	val context = LocalContext.current
	val isDark = LocalIsDarkTheme.current
	val libraries = remember(context) {
		val resId = context.resources.getIdentifier("aboutlibraries", "raw", context.packageName)
			.takeIf { it != 0 }
			?: context.resources.getIdentifier("aboutlibraries", "raw", "com.sapuseven.untis")
		if (resId != 0) {
			runCatching {
				val json = context.resources.openRawResource(resId).bufferedReader().use { it.readText() }
				Libs.Builder().withJson(json).build().libraries
					.sortedBy { it.name.lowercase() }
			}.getOrDefault(emptyList())
		} else emptyList()
	}
	var searchQuery by remember { mutableStateOf("") }
	val filteredLibraries = remember(libraries, searchQuery) {
		val trimmed = searchQuery.trim().lowercase()
		if (trimmed.isEmpty()) libraries
		else libraries.filter {
			it.name.lowercase().contains(trimmed) ||
				it.uniqueId.lowercase().contains(trimmed) ||
				it.licenses.any { lic -> lic.name.lowercase().contains(trimmed) }
		}
	}
	var selectedLibrary by remember { mutableStateOf<Library?>(null) }
	val listState = rememberLazyListState()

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
				title = stringResource(id = R.string.feature_settings_preference_info_libraries),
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
		if (libraries.isEmpty()) {
			Box(
				contentAlignment = Alignment.Center,
				modifier = Modifier
					.fillMaxSize()
					.padding(innerPadding)
					.padding(24.dp)
			) {
				Text(
					text = "Open-source license metadata unavailable in this build.",
					style = MiuixTheme.textStyles.body1,
					color = UltraPalette.textSecondary(isDark),
				)
			}
		} else {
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
					item(key = "libraries_search_header") {
						Column(
							verticalArrangement = Arrangement.spacedBy(8.dp),
							modifier = Modifier
								.fillMaxWidth()
								.padding(bottom = 4.dp)
						) {
							TextField(
								value = searchQuery,
								onValueChange = { searchQuery = it },
								singleLine = true,
								cornerRadius = 16.dp,
								label = "Search ${libraries.size} libraries",
								useLabelAsPlaceholder = true,
								modifier = Modifier.fillMaxWidth(),
							)
							Text(
								text = "${filteredLibraries.size} libraries",
								style = MiuixTheme.textStyles.footnote1.merge(TextStyle(fontFeatureSettings = "tnum")),
								color = UltraPalette.textMuted(isDark),
								modifier = Modifier.padding(horizontal = 4.dp),
							)
						}
					}

					items(filteredLibraries, key = { it.uniqueId }) { lib ->
						Card(modifier = Modifier.fillMaxWidth()) {
							Column(
								verticalArrangement = Arrangement.spacedBy(4.dp),
								modifier = Modifier
									.fillMaxWidth()
									.clickable { selectedLibrary = lib }
									.padding(16.dp)
							) {
								Row(
									horizontalArrangement = Arrangement.SpaceBetween,
									modifier = Modifier.fillMaxWidth()
								) {
									Text(
										text = lib.name,
										style = MiuixTheme.textStyles.body1,
										fontWeight = FontWeight.SemiBold,
										color = MiuixTheme.colorScheme.onSurface,
										modifier = Modifier.weight(1f)
									)
									lib.artifactVersion?.let { version ->
										Text(
											text = version,
											style = MiuixTheme.textStyles.footnote1.merge(TextStyle(fontFeatureSettings = "tnum")),
											color = MiuixTheme.colorScheme.primary
										)
									}
								}

								val licenseNames = lib.licenses.joinToString(", ") { it.name }
								if (licenseNames.isNotBlank()) {
									Text(
										text = licenseNames,
										style = MiuixTheme.textStyles.body2,
										color = MiuixTheme.colorScheme.onSurfaceVariantSummary
									)
								}
							}
						}
					}
				}
			}
		}
	}

	selectedLibrary?.let { lib ->
		val dialogScroll = rememberScrollState()
		UltraDialog(
			show = true,
			title = lib.name,
			showEdgeBlur = false,
			onDismissRequest = { selectedLibrary = null }
		) {
			Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
				UltraProgressiveBlurContainer(
					showTopBlur = dialogScroll.canScrollBackward,
					showBottomBlur = dialogScroll.canScrollForward,
					topBlurHeight = 14.dp,
					bottomBlurHeight = 14.dp,
					modifier = Modifier.fillMaxWidth(),
				) {
					Column(
						verticalArrangement = Arrangement.spacedBy(8.dp),
						modifier = Modifier
							.fillMaxWidth()
							.heightIn(max = 360.dp)
							.verticalScroll(dialogScroll)
					) {
						lib.licenses.forEach { license ->
							Text(
								text = license.name,
								style = MiuixTheme.textStyles.title4,
								fontWeight = FontWeight.SemiBold,
								color = MiuixTheme.colorScheme.primary
							)
							license.licenseContent?.let { content ->
								Text(
									text = content,
									style = MiuixTheme.textStyles.footnote1,
									color = MiuixTheme.colorScheme.onSurfaceVariantSummary
								)
							}
						}
					}
				}

				TextButton(
					text = stringResource(id = com.sapuseven.untis.core.ui.R.string.all_close),
					colors = ButtonDefaults.textButtonColorsPrimary(),
					onClick = { selectedLibrary = null },
					modifier = Modifier.fillMaxWidth()
				)
			}
		}
	}
	}
}
