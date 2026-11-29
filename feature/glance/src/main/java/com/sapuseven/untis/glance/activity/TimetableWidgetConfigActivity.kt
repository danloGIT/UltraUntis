package com.sapuseven.untis.glance.activity

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.sapuseven.untis.core.ui.theme.AppTheme
import dagger.hilt.android.AndroidEntryPoint
import top.yukonga.miuix.kmp.basic.Text

@AndroidEntryPoint
class TimetableWidgetConfigActivity : ComponentActivity() {
	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)

		setContent {
			AppTheme {
				Text("TODO")
			}
		}
	}
}
