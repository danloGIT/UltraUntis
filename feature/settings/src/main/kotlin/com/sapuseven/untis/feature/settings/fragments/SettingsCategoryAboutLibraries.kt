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
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Back
import top.yukonga.miuix.kmp.theme.MiuixTheme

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
									style = MiuixTheme.textStyles.footnote1,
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
