package com.sapuseven.untis.feature.settings.fragments

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library
import com.sapuseven.untis.core.ui.common.UltraDialog
import com.sapuseven.untis.core.ui.common.UltraGlassIconButton
import com.sapuseven.untis.core.ui.common.UltraGlassScaffold
import com.sapuseven.untis.core.ui.common.UltraGlassTopAppBar
import com.sapuseven.untis.core.ui.functional.None
import com.sapuseven.untis.feature.settings.R
import com.sapuseven.untis.core.ui.common.UltraButtonDefaults
import com.sapuseven.untis.core.ui.common.UltraCard
import com.sapuseven.untis.core.ui.common.UltraIcon
import com.sapuseven.untis.core.ui.common.UltraTheme
import com.sapuseven.untis.core.ui.common.UltraText
import com.sapuseven.untis.core.ui.common.UltraTextButton
import com.sapuseven.untis.core.ui.common.UltraIcons

@Composable
fun SettingsCategoryAboutLibraries(navController: NavController) {
	val context = LocalContext.current
	val libraries = remember(context) {
		val resId = context.resources.getIdentifier("aboutlibraries", "raw", context.packageName)
		if (resId != 0) {
			runCatching {
				val json = context.resources.openRawResource(resId).bufferedReader().use { it.readText() }
				Libs.Builder().withJson(json).build().libraries
			}.getOrDefault(emptyList())
		} else emptyList()
	}
	var selectedLibrary by remember { mutableStateOf<Library?>(null) }

	UltraGlassScaffold(
		topBar = {
			UltraGlassTopAppBar(
				title = stringResource(id = R.string.feature_settings_preference_info_libraries),
				expandable = false,
				navigationIcon = {
					UltraGlassIconButton(onClick = { navController.navigateUp() }) {
						UltraIcon(
							imageVector = UltraIcons.Back,
							contentDescription = stringResource(id = com.sapuseven.untis.core.ui.R.string.all_back),
							tint = UltraTheme.colorScheme.onSurface
						)
					}
				}
			)
		},
		contentWindowInsets = WindowInsets.None
	) { innerPadding ->
		val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
		LazyColumn(
			verticalArrangement = Arrangement.spacedBy(8.dp),
			contentPadding = PaddingValues(
				start = 12.dp,
				end = 12.dp,
				top = innerPadding.calculateTopPadding() + 8.dp,
				bottom = innerPadding.calculateBottomPadding() + bottomInset + 20.dp
			),
			modifier = Modifier.fillMaxSize()
		) {
			items(libraries, key = { it.uniqueId }) { lib ->
				UltraCard(modifier = Modifier.fillMaxWidth()) {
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
							UltraText(
								text = lib.name,
								style = UltraTheme.textStyles.body1,
								fontWeight = FontWeight.SemiBold,
								color = UltraTheme.colorScheme.onSurface,
								modifier = Modifier.weight(1f)
							)
							lib.artifactVersion?.let { version ->
								UltraText(
									text = version,
									style = UltraTheme.textStyles.footnote1,
									color = UltraTheme.colorScheme.primary
								)
							}
						}

						val licenseNames = lib.licenses.joinToString(", ") { it.name }
						if (licenseNames.isNotBlank()) {
							UltraText(
								text = licenseNames,
								style = UltraTheme.textStyles.body2,
								color = UltraTheme.colorScheme.onSurfaceVariantSummary
							)
						}
					}
				}
			}
		}
	}

	selectedLibrary?.let { lib ->
		UltraDialog(
			show = true,
			title = lib.name,
			onDismissRequest = { selectedLibrary = null }
		) {
			Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
				Column(
					verticalArrangement = Arrangement.spacedBy(8.dp),
					modifier = Modifier
						.fillMaxWidth()
						.heightIn(max = 360.dp)
						.verticalScroll(rememberScrollState())
				) {
					lib.licenses.forEach { license ->
						UltraText(
							text = license.name,
							style = UltraTheme.textStyles.title4,
							fontWeight = FontWeight.SemiBold,
							color = UltraTheme.colorScheme.primary
						)
						license.licenseContent?.let { content ->
							UltraText(
								text = content,
								style = UltraTheme.textStyles.footnote1,
								color = UltraTheme.colorScheme.onSurfaceVariantSummary
							)
						}
					}
				}

				UltraTextButton(
					text = stringResource(id = com.sapuseven.untis.core.ui.R.string.all_close),
					colors = UltraButtonDefaults.textButtonColorsPrimary(),
					onClick = { selectedLibrary = null },
					modifier = Modifier.fillMaxWidth()
				)
			}
		}
	}
}
