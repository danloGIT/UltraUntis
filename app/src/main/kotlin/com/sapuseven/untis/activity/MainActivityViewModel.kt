package com.sapuseven.untis.activity

import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sapuseven.untis.core.datastore.GlobalSettingsDataSource
import com.sapuseven.untis.core.datastore.UserSettingsDataSource
import com.sapuseven.untis.core.datastore.model.DarkTheme
import com.sapuseven.untis.core.datastore.model.UserSettings
import com.sapuseven.untis.core.domain.repository.UserRepository
import com.sapuseven.untis.core.domain.updater.AppUpdateState
import com.sapuseven.untis.core.domain.updater.AppUpdater
import com.sapuseven.untis.core.ui.branding.AppBrand
import com.sapuseven.untis.core.ui.common.MainNavBarConfig
import com.sapuseven.untis.core.ui.common.parseMainNavBarOrder
import com.sapuseven.untis.core.ui.common.snapAnimationSpeedMultiplier
import com.sapuseven.untis.core.ui.dev.CURRENT_PERFORMANCE_BENCHMARK_VERSION
import com.sapuseven.untis.core.ui.dev.PerformanceTuningRecommendation
import com.sapuseven.untis.core.ui.glass.LiquidGlassConfig
import com.sapuseven.untis.core.ui.theme.UntisAubergine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainActivityViewModel @Inject constructor(
	userRepository: UserRepository,
	private val userSettingsDataSource: UserSettingsDataSource,
	private val globalSettingsDataSource: GlobalSettingsDataSource,
	internal val appUpdater: AppUpdater,
) : ViewModel() {
	val updateState: StateFlow<AppUpdateState> = appUpdater.state

	fun checkForUpdatesIfDue() = viewModelScope.launch {
		appUpdater.checkForUpdatesIfDue()
	}

	val needsAutoPerformanceBenchmark: StateFlow<Boolean> = globalSettingsDataSource.getSettings()
		.map {
			val doneVersion = if (it.hasPerformanceBenchmarkVersion()) it.performanceBenchmarkVersion else 0
			doneVersion < CURRENT_PERFORMANCE_BENCHMARK_VERSION
		}
		.stateIn(
			scope = viewModelScope,
			initialValue = false,
			started = SharingStarted.WhileSubscribed(5_000),
		)

	val needsNavigationTutorial: StateFlow<Boolean> = globalSettingsDataSource.getSettings()
		.map {
			val completed = if (it.hasNavigationTutorialCompleted()) it.navigationTutorialCompleted else false
			!completed
		}
		.stateIn(
			scope = viewModelScope,
			initialValue = false,
			started = SharingStarted.WhileSubscribed(5_000),
		)

	fun completeNavigationTutorial() = viewModelScope.launch {
		globalSettingsDataSource.updateSettings {
			this.navigationTutorialCompleted = true
		}
	}

	fun applyAutoBenchmarkRecommendation(recommendation: PerformanceTuningRecommendation) = viewModelScope.launch {
		globalSettingsDataSource.updateSettings {
			this.liquidGlassEnable = recommendation.liquidGlassEnable
			this.liquidGlassBlur = recommendation.liquidGlassBlurDp.coerceIn(0f, 28f)
			this.dynamicBlurEnable = recommendation.dynamicBlurEnable
			this.dynamicBlurIntensity = recommendation.dynamicBlurIntensityDp.coerceIn(0f, 28f)
			this.fastAnimations = recommendation.fastAnimations
			this.animationSpeedScale = if (recommendation.fastAnimations) 0.75f else 1.0f
			this.performanceBenchmarkVersion = CURRENT_PERFORMANCE_BENCHMARK_VERSION
			this.performanceBenchmarkTier = recommendation.tier.id
			this.liquidGlassRenderScale = recommendation.liquidGlassRenderScale.coerceIn(0.35f, 1.0f)
		}
		userSettingsDataSource.updateSettings {
			this.lessonCancelledGlowEnable = recommendation.lessonCancelledGlowEnable
			this.enableSharedTransitions = recommendation.enableSharedTransitions
		}
	}

	val demoModeEnabled: StateFlow<Boolean> = globalSettingsDataSource.getSettings()
		.map { if (it.hasDemoModeEnable()) it.demoModeEnable else false }
		.stateIn(
			scope = viewModelScope,
			initialValue = false,
			started = SharingStarted.WhileSubscribed(5_000),
		)
	val appBrand: StateFlow<AppBrand> = globalSettingsDataSource.getSettings()
		.map {
			val variant = if (it.hasUntisLogoVariant()) it.untisLogoVariant else 2
			AppBrand.fromSettings(it.disguiseAsUntis, variant)
		}
		.stateIn(
			scope = viewModelScope,
			initialValue = AppBrand.ULTRA_UNTIS,
			started = SharingStarted.WhileSubscribed(5_000),
		)

	val liquidGlassConfig: StateFlow<LiquidGlassConfig> = globalSettingsDataSource.getSettings()
		.map {
			LiquidGlassConfig(
				enabled = it.liquidGlassEnable,
				blurDp = (if (it.hasLiquidGlassBlur()) it.liquidGlassBlur else 5f).coerceIn(0f, 28f),
				dynamicBlurEnabled = if (it.hasDynamicBlurEnable()) it.dynamicBlurEnable else true,
				dynamicBlurDp = (if (it.hasDynamicBlurIntensity()) it.dynamicBlurIntensity else 20f).coerceIn(0f, 28f),
				renderScale = (if (it.hasLiquidGlassRenderScale()) it.liquidGlassRenderScale else 1.0f).coerceIn(0.35f, 1.0f),
			)
		}
		.stateIn(
			scope = viewModelScope,
			initialValue = LiquidGlassConfig(),
			started = SharingStarted.WhileSubscribed(5_000),
		)

	val fastAnimations: StateFlow<Boolean> = globalSettingsDataSource.getSettings()
		.map { it.fastAnimations }
		.stateIn(
			scope = viewModelScope,
			initialValue = false,
			started = SharingStarted.WhileSubscribed(5_000),
		)

	val animationSpeedMultiplier: StateFlow<Float> = globalSettingsDataSource.getSettings()
		.map {
			if (it.hasAnimationSpeedScale() && it.animationSpeedScale > 0f) {
				snapAnimationSpeedMultiplier(it.animationSpeedScale)
			} else if (it.fastAnimations) {
				0.75f
			} else {
				1.0f
			}
		}
		.stateIn(
			scope = viewModelScope,
			initialValue = 1.0f,
			started = SharingStarted.WhileSubscribed(5_000),
		)

	val softOuterRingStyle: StateFlow<Boolean> = globalSettingsDataSource.getSettings()
		.map { if (it.hasSoftOuterRingStyle()) it.softOuterRingStyle else false }
		.stateIn(
			scope = viewModelScope,
			initialValue = false,
			started = SharingStarted.WhileSubscribed(5_000),
		)

	val mainNavBarConfig: StateFlow<MainNavBarConfig> = globalSettingsDataSource.getSettings()
		.map {
			MainNavBarConfig(
				showFreeRoomsInMainBar = if (it.hasNavBarShowFreeRooms()) it.navBarShowFreeRooms else false,
				order = parseMainNavBarOrder(if (it.hasNavBarOrder()) it.navBarOrder else null),
			)
		}
		.stateIn(
			scope = viewModelScope,
			initialValue = MainNavBarConfig(),
			started = SharingStarted.WhileSubscribed(5_000),
		)

	val uiState = combine(
		userRepository.observeActiveUser(),
		userSettingsDataSource.getSettings(),
		globalSettingsDataSource.getSettings(),
	) { activeUserId, userSettings, globalSettings ->
		val variant = if (globalSettings.hasUntisLogoVariant()) globalSettings.untisLogoVariant else 2
		val brand = AppBrand.fromSettings(globalSettings.disguiseAsUntis, variant)
		if (activeUserId != null) {
			val tutorialCompleted = if (globalSettings.hasNavigationTutorialCompleted()) {
				globalSettings.navigationTutorialCompleted
			} else {
				false
			}
			MainActivityUiState.Success(userSettings, brand.defaultThemeColor, tutorialCompleted)
		} else {
			MainActivityUiState.Login(brand.defaultThemeColor)
		}
	}
		.stateIn(
			scope = viewModelScope,
			initialValue = MainActivityUiState.Loading,
			started = SharingStarted.WhileSubscribed(5_000),
		)
}

sealed interface MainActivityUiState {
	data object Loading : MainActivityUiState

	data class Login(val brandDefaultColor: Color = UntisAubergine) : MainActivityUiState {
		override val customThemeColor: Color = brandDefaultColor
	}

	data class Success(
		val userSettings: UserSettings,
		val brandDefaultColor: Color = UntisAubergine,
		val navigationTutorialCompleted: Boolean = true,
	) : MainActivityUiState {
		override val customThemeColor: Color? = when {
			userSettings.hasThemeColor() -> Color(userSettings.themeColor)
			userSettings.useSystemThemeColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> null
			else -> brandDefaultColor
		}

		override val shouldUseDarkThemeOled = userSettings.darkThemeOled

		override val followSystemDark =
			userSettings.darkTheme == DarkTheme.AUTO || userSettings.darkTheme == DarkTheme.UNRECOGNIZED

		override fun shouldUseDarkTheme(isSystemDarkTheme: Boolean) =
			when (userSettings.darkTheme) {
				DarkTheme.AUTO, DarkTheme.UNRECOGNIZED -> isSystemDarkTheme
				DarkTheme.LIGHT -> false
				DarkTheme.DARK -> true
			}
	}

	/**
	 * Returns `true` if the state wasn't loaded yet and it should keep showing the splash screen.
	 */
	fun shouldKeepSplashScreen() = this is Loading

	/**
	 * Returns the theme base color to be used.
	 * Defaults to [UntisAubergine] unless overridden by user selection or system dynamic color.
	 */
	val customThemeColor: Color? get() = UntisAubergine

	/**
	 * Returns `true` if dark theme with total black background should be used.
	 */
	val shouldUseDarkThemeOled: Boolean get() = false

	/**
	 * Returns `true` if theme follows the system light/dark mode.
	 */
	val followSystemDark: Boolean get() = true

	/**
	 * Returns `true` if dark theme should be used.
	 */
	fun shouldUseDarkTheme(isSystemDarkTheme: Boolean) = isSystemDarkTheme
}
