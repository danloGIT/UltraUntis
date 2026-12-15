package com.sapuseven.untis.activity

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.sapuseven.untis.core.ui.branding.LocalAppBrand
import com.sapuseven.untis.core.ui.common.DEFAULT_ANIMATION_SPEED_SCALE
import com.sapuseven.untis.core.ui.common.FAST_ANIMATION_SPEED_SCALE
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.dev.DeveloperStressCoordinator
import com.sapuseven.untis.core.ui.dev.FpsOverlayHud
import com.sapuseven.untis.core.ui.dev.LocalDemoMode
import com.sapuseven.untis.core.ui.dev.StressTestTarget
import com.sapuseven.untis.core.ui.glass.LocalLiquidGlassConfig
import com.sapuseven.untis.core.ui.locale.AppLocaleManager
import com.sapuseven.untis.core.ui.theme.AppTheme
import com.sapuseven.untis.feature.login.navigation.LoginDataInputRoute
import com.sapuseven.untis.feature.login.navigation.LoginRoute
import com.sapuseven.untis.feature.login.navigation.WelcomeRoute
import com.sapuseven.untis.feature.timetable.navigation.TimetableBaseRoute
import com.sapuseven.untis.ui.HiddenPerformanceBenchmarkHost
import com.sapuseven.untis.ui.MainApp
import com.sapuseven.untis.updater.UltraUpdateDialog
import com.sapuseven.untis.util.isSystemInDarkTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
	private val viewModel: MainActivityViewModel by viewModels()

	override fun attachBaseContext(newBase: Context) {
		super.attachBaseContext(AppLocaleManager.wrapContext(newBase))
	}

	override fun onCreate(savedInstanceState: Bundle?) {
		val splashScreen = installSplashScreen()
		super.onCreate(savedInstanceState)

		var themeSettings by mutableStateOf(
			ThemeSettings(
				darkTheme = resources.configuration.isSystemInDarkTheme,
				darkThemeOled = MainActivityUiState.Loading.shouldUseDarkThemeOled,
				themeColor = MainActivityUiState.Loading.customThemeColor,
				followSystemDark = MainActivityUiState.Loading.followSystemDark,
			),
		)

		lifecycleScope.launch {
			lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
				combine(
					isSystemInDarkTheme(),
					viewModel.uiState,
				) { systemDark, uiState ->
					ThemeSettings(
						darkTheme = uiState.shouldUseDarkTheme(systemDark),
						darkThemeOled = uiState.shouldUseDarkThemeOled,
						themeColor = uiState.customThemeColor,
						followSystemDark = uiState.followSystemDark,
					)
				}
					.onEach { themeSettings = it }
					.map { it.darkTheme to (it.darkTheme && it.darkThemeOled) }
					.distinctUntilChanged()
					.collect { (darkTheme, darkOled) ->
						enableEdgeToEdge(
							statusBarStyle = SystemBarStyle.auto(
								lightScrim = android.graphics.Color.TRANSPARENT,
								darkScrim = android.graphics.Color.TRANSPARENT,
							) { darkTheme },
							navigationBarStyle = SystemBarStyle.auto(
								lightScrim = lightScrim,
								darkScrim = if (darkOled) android.graphics.Color.TRANSPARENT else darkScrim,
							) { darkTheme },
						)
					}
			}
		}

		splashScreen.setKeepOnScreenCondition { viewModel.uiState.value.shouldKeepSplashScreen() }

		setContent {
			val uiState by viewModel.uiState.collectAsStateWithLifecycle()
			val appBrand by viewModel.appBrand.collectAsStateWithLifecycle()
			val liquidGlassConfig by viewModel.liquidGlassConfig.collectAsStateWithLifecycle()
			val fastAnimations by viewModel.fastAnimations.collectAsStateWithLifecycle()
			val demoModeEnabled by viewModel.demoModeEnabled.collectAsStateWithLifecycle()
			val updateState by viewModel.updateState.collectAsStateWithLifecycle()
			val animationSpeedScale = if (fastAnimations) FAST_ANIMATION_SPEED_SCALE else DEFAULT_ANIMATION_SPEED_SCALE

			LaunchedEffect(Unit) {
				viewModel.checkForUpdatesIfDue()
			}

			if (!uiState.shouldKeepSplashScreen()) {
				val initialStartDestination = remember {
					when (uiState) {
						is MainActivityUiState.Success -> TimetableBaseRoute
						else -> LoginRoute
					}
				}

				CompositionLocalProvider(
					LocalAppBrand provides appBrand,
					LocalLiquidGlassConfig provides liquidGlassConfig,
					LocalAnimationSpeedScale provides animationSpeedScale,
					LocalDemoMode provides demoModeEnabled,
				) {
					AppTheme(
						darkTheme = themeSettings.darkTheme,
						darkThemeOled = themeSettings.darkThemeOled,
						themeColor = themeSettings.themeColor,
						followSystemDark = themeSettings.followSystemDark,
					) {
						Box(modifier = Modifier.fillMaxSize()) {
							val navController = rememberNavController()
							val backStackEntry by navController.currentBackStackEntryAsState()
							val devState by DeveloperStressCoordinator.state.collectAsStateWithLifecycle()
							val needsAutoBenchmark by viewModel.needsAutoPerformanceBenchmark.collectAsStateWithLifecycle()
							val dest = backStackEntry?.destination
							val isInAuthFlow = dest?.hasRoute<LoginRoute>() == true ||
								dest?.hasRoute<WelcomeRoute>() == true ||
								dest?.hasRoute<LoginDataInputRoute>() == true
							val isInMainApp = uiState is MainActivityUiState.Success && dest != null && !isInAuthFlow

							MainApp(
								navController = navController,
								startDestination = initialStartDestination,
							)
							HiddenPerformanceBenchmarkHost(
								shouldRun = isInMainApp && needsAutoBenchmark && devState.activeTest == StressTestTarget.NONE,
								onCompleted = viewModel::applyAutoBenchmarkRecommendation,
							)
							FpsOverlayHud(modifier = Modifier.align(Alignment.TopEnd))
							UltraUpdateDialog(
								state = updateState,
								updater = viewModel.appUpdater,
							)
						}
					}
				}
			}
		}
	}

	override fun onNewIntent(intent: Intent) {
		super.onNewIntent(intent)
		handleIntent(intent)
	}

	private fun handleIntent(intent: Intent) {
		when {
			Intent.ACTION_VIEW == intent.action && intent.data?.host == "setschool" -> {
				// Reserved for deep-link handling
			}
		}
	}
}

private val lightScrim = android.graphics.Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val darkScrim = android.graphics.Color.argb(0x80, 0x1b, 0x1b, 0x1b)

data class ThemeSettings(
	val darkTheme: Boolean,
	val darkThemeOled: Boolean,
	val themeColor: Color? = null,
	val followSystemDark: Boolean = true,
)
