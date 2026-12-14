package com.sapuseven.untis.feature.automute.activity

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.sapuseven.untis.core.ui.theme.AppTheme
import com.sapuseven.untis.feature.automute.ui.AutoMuteSettings
import dagger.hilt.android.AndroidEntryPoint
import com.sapuseven.untis.core.ui.common.UltraText

@AndroidEntryPoint
class AutoMuteConfigurationActivity : ComponentActivity() {
	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)

		enableEdgeToEdge()

		setContent {
			AppTheme {
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
					AutoMuteSettings { finish() }
				} else {
					UltraText("Auto-Mute is not supported on this device.")
				}
			}
		}
	}
}
