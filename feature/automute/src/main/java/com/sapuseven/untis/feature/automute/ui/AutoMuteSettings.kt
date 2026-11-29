package com.sapuseven.untis.feature.automute.ui

import android.content.Intent
import android.os.Build
import android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sapuseven.untis.core.ui.common.UltraGlassIconButton
import com.sapuseven.untis.core.ui.common.UltraGlassScaffold
import com.sapuseven.untis.core.ui.common.UltraGlassTopAppBar
import com.sapuseven.untis.core.ui.functional.None
import com.sapuseven.untis.core.ui.preferences.PreferenceGroup
import com.sapuseven.untis.core.ui.preferences.SliderPreference
import com.sapuseven.untis.core.ui.preferences.SwitchPreference
import com.sapuseven.untis.feature.automute.R
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Back
import top.yukonga.miuix.kmp.theme.MiuixTheme

@RequiresApi(Build.VERSION_CODES.M)
@Composable
fun AutoMuteSettings(
	viewModel: AutoMuteSettingsViewModel = hiltViewModel(),
	onNavigateBack: () -> Unit = {}
) {
	val user by viewModel.user.collectAsStateWithLifecycle()

	UltraGlassScaffold(
		topBar = {
			UltraGlassTopAppBar(
				title = stringResource(R.string.feature_automute_title),
				expandable = false,
				navigationIcon = {
					UltraGlassIconButton(onClick = onNavigateBack) {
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
		val permissionLauncher =
			rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
				viewModel.enableAutoMute()
			}

		LazyColumn(
			modifier = Modifier.fillMaxSize(),
			contentPadding = PaddingValues(
				top = innerPadding.calculateTopPadding() + 8.dp,
				bottom = innerPadding.calculateBottomPadding() + 16.dp,
			),
		) {
			item {
				PreferenceGroup(title = user?.name) {
					SwitchPreference(
						title = stringResource(R.string.feature_automute_enable),
						settingsDataSource = viewModel.userSettingsDataSource,
						value = { it.automuteEnable },
						onValueChange = {
							if (it) {
								if (viewModel.autoMuteService.isPermissionGranted()) {
									viewModel.autoMuteService.autoMuteEnable()
									automuteEnable = true
								} else {
									permissionLauncher.launch(Intent(ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
									automuteEnable = false
								}
							} else {
								viewModel.autoMuteService.autoMuteDisable()
								automuteEnable = false
							}
						}
					)

					SwitchPreference(
						title = stringResource(R.string.feature_automute_cancelled_lessons),
						settingsDataSource = viewModel.userSettingsDataSource,
						value = { it.automuteCancelledLessons },
						onValueChange = { automuteCancelledLessons = it },
						enabledCondition = { it.automuteEnable },
					)

					SliderPreference(
						valueRange = 0f..20f,
						steps = 19,
						title = stringResource(R.string.feature_automute_minimum_break_length),
						summary = stringResource(R.string.feature_automute_minimum_break_length_summary),
						showSeekBarValue = true,
						settingsDataSource = viewModel.userSettingsDataSource,
						value = { it.automuteMinimumBreakLength },
						onValueChange = { automuteMinimumBreakLength = it },
						enabledCondition = { it.automuteEnable },
					)
				}
			}
		}
	}
}
