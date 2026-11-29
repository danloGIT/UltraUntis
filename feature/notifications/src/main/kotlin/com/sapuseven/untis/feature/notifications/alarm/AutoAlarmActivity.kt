package com.sapuseven.untis.feature.notifications.alarm

import android.app.KeyguardManager
import android.content.Context
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.lifecycleScope
import com.sapuseven.untis.core.domain.repository.UserRepository
import com.sapuseven.untis.core.domain.service.AutoAlarmService
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraPressScale
import com.sapuseven.untis.core.ui.theme.AppTheme
import com.sapuseven.untis.core.ui.theme.UntisAubergine
import com.sapuseven.untis.core.ui.theme.UntisCoral
import com.sapuseven.untis.feature.notifications.R
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import javax.inject.Inject

@AndroidEntryPoint
class AutoAlarmActivity : ComponentActivity() {
	@Inject
	lateinit var userRepository: UserRepository

	@Inject
	lateinit var autoAlarmService: AutoAlarmService

	@Inject
	lateinit var autoAlarmRepository: AutoAlarmRepository

	private var ringtone: Ringtone? = null
	private var vibrator: Vibrator? = null

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)

		enableEdgeToEdge(
			statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
			navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
		)

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
			setShowWhenLocked(true)
			setTurnScreenOn(true)
			(getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager)?.requestDismissKeyguard(this, null)
		} else {
			@Suppress("DEPRECATION")
			window.addFlags(
				WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
					WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
			)
		}
		window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

		val userId = intent.getLongExtra(AutoAlarmReceiver.EXTRA_LONG_USER_ID, -1L)
		val subject = intent.getStringExtra(AutoAlarmReceiver.EXTRA_STRING_SUBJECT).orEmpty().ifBlank { "First lesson" }
		val room = intent.getStringExtra(AutoAlarmReceiver.EXTRA_STRING_ROOM).orEmpty()
		val lessonStart = intent.getStringExtra(AutoAlarmReceiver.EXTRA_STRING_LESSON_START).orEmpty()

		startAlarmFeedback()

		setContent {
			AppTheme(darkTheme = true, darkThemeOled = false, themeColor = UntisAubergine) {
				AlarmRingScreen(
					subject = subject,
					room = room,
					lessonStart = lessonStart,
					onSnooze = {
						stopAlarmFeedback()
						if (userId > 0L) {
							NotificationManagerCompat.from(this).cancel(autoAlarmRepository.notificationIdForUser(userId))
							autoAlarmRepository.scheduleAlarm(
								userId = userId,
								triggerEpochMillis = System.currentTimeMillis() + 10 * 60 * 1000L,
								subject = subject,
								room = room,
								lessonStartText = lessonStart,
							)
						}
						finish()
					},
					onDismiss = {
						stopAlarmFeedback()
						if (userId > 0L) {
							NotificationManagerCompat.from(this).cancel(autoAlarmRepository.notificationIdForUser(userId))
							lifecycleScope.launch {
								userRepository.getUserById(userId)?.let { autoAlarmService.syncAlarmForUser(it) }
							}
						}
						finish()
					}
				)
			}
		}
	}

	private fun startAlarmFeedback() {
		runCatching {
			val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
				?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
			ringtone = RingtoneManager.getRingtone(this, uri)?.apply {
				audioAttributes = AudioAttributes.Builder()
					.setUsage(AudioAttributes.USAGE_ALARM)
					.setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
					.build()
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
					isLooping = true
				}
				play()
			}
		}

		runCatching {
			val pattern = longArrayOf(0, 600, 400, 600, 800)
			vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
				(getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
			} else {
				@Suppress("DEPRECATION")
				getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
			}
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
				vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
			} else {
				@Suppress("DEPRECATION")
				vibrator?.vibrate(pattern, 0)
			}
		}
	}

	private fun stopAlarmFeedback() {
		runCatching { ringtone?.stop() }
		runCatching { vibrator?.cancel() }
		ringtone = null
		vibrator = null
	}

	override fun onDestroy() {
		stopAlarmFeedback()
		super.onDestroy()
	}
}

@Composable
private fun AlarmRingScreen(
	subject: String,
	room: String,
	lessonStart: String,
	onSnooze: () -> Unit,
	onDismiss: () -> Unit,
) {
	val performHaptic = rememberUltraHaptics()
	val timeText = remember {
		LocalTime.now().format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
	}
	val lessonText = if (room.isNotBlank()) {
		stringResource(R.string.feature_notifications_alarm_lesson_info_room, subject, room, lessonStart)
	} else {
		stringResource(R.string.feature_notifications_alarm_lesson_info, subject, lessonStart)
	}

	Box(
		modifier = Modifier
			.fillMaxSize()
			.background(Color(0xFF0E0810))
			.drawBehind {
				drawCircle(
					brush = Brush.radialGradient(
						colors = listOf(UntisCoral.copy(alpha = 0.28f), Color.Transparent),
						center = Offset(size.width * 0.2f, size.height * 0.22f),
						radius = size.width * 0.75f,
					),
					radius = size.width * 0.75f,
					center = Offset(size.width * 0.2f, size.height * 0.22f),
				)
				drawCircle(
					brush = Brush.radialGradient(
						colors = listOf(UntisAubergine.copy(alpha = 0.55f), Color.Transparent),
						center = Offset(size.width * 0.8f, size.height * 0.78f),
						radius = size.width * 0.85f,
					),
					radius = size.width * 0.85f,
					center = Offset(size.width * 0.8f, size.height * 0.78f),
				)
			}
			.statusBarsPadding()
			.navigationBarsPadding()
			.padding(horizontal = 24.dp, vertical = 32.dp)
	) {
		Column(
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.Center,
			modifier = Modifier
				.align(Alignment.Center)
				.fillMaxWidth()
		) {
			top.yukonga.miuix.kmp.basic.Text(
				text = stringResource(R.string.feature_notifications_alarm_title),
				fontSize = 16.sp,
				fontWeight = FontWeight.Medium,
				color = UntisCoral,
			)
			Spacer(Modifier.height(12.dp))
			top.yukonga.miuix.kmp.basic.Text(
				text = timeText,
				style = TextStyle(
					fontFeatureSettings = "tnum",
					fontSize = 68.sp,
					fontWeight = FontWeight.Bold,
					letterSpacing = (-2).sp,
				),
				color = UltraPalette.textPrimary(isDark = true),
			)
			Spacer(Modifier.height(12.dp))
			top.yukonga.miuix.kmp.basic.Text(
				text = lessonText,
				fontSize = 18.sp,
				fontWeight = FontWeight.Medium,
				color = UltraPalette.textSecondary(isDark = true),
				textAlign = TextAlign.Center,
			)
		}

		Row(
			horizontalArrangement = Arrangement.spacedBy(12.dp),
			modifier = Modifier
				.align(Alignment.BottomCenter)
				.fillMaxWidth()
		) {
			val snoozeInteraction = remember { MutableInteractionSource() }
			val dismissInteraction = remember { MutableInteractionSource() }
			val btnShape = RoundedCornerShape(24.dp)
			Box(
				contentAlignment = Alignment.Center,
				modifier = Modifier
					.weight(1f)
					.height(56.dp)
					.ultraPressScale(snoozeInteraction, pressedScale = 0.96f)
					.clip(btnShape)
					.background(Color.White.copy(alpha = 0.14f))
					.clickable(
						interactionSource = snoozeInteraction,
						indication = LocalIndication.current,
						onClick = {
							performHaptic(UltraHaptic.Tap)
							onSnooze()
						},
					)
			) {
				top.yukonga.miuix.kmp.basic.Text(
					text = stringResource(R.string.feature_notifications_alarm_snooze),
					fontSize = 15.sp,
					fontWeight = FontWeight.SemiBold,
					color = UltraPalette.textPrimary(isDark = true),
				)
			}

			Box(
				contentAlignment = Alignment.Center,
				modifier = Modifier
					.weight(1f)
					.height(56.dp)
					.ultraPressScale(dismissInteraction, pressedScale = 0.96f)
					.clip(btnShape)
					.background(UntisCoral)
					.clickable(
						interactionSource = dismissInteraction,
						indication = LocalIndication.current,
						onClick = {
							performHaptic(UltraHaptic.Confirm)
							onDismiss()
						},
					)
			) {
				top.yukonga.miuix.kmp.basic.Text(
					text = stringResource(R.string.feature_notifications_alarm_dismiss),
					fontSize = 15.sp,
					fontWeight = FontWeight.SemiBold,
					color = Color.White,
				)
			}
		}
	}
}
