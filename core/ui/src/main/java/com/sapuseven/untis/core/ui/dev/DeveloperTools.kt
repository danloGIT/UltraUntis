package com.sapuseven.untis.core.ui.dev

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.model.timetable.Period
import com.sapuseven.untis.core.ui.common.SquircleShape
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

val LocalDemoMode = staticCompositionLocalOf { false }

object DemoDataMasker {
	private val studentNames = listOf(
		"Max Mustermann",
		"Sophie Weber",
		"Jonas Becker",
		"Mia Hoffmann",
	)
	private val classCodes = listOf("10a", "10b", "Q11", "Q12", "9c", "11d")
	private val teacherPairs = listOf(
		"Mül" to "Hr. Müller",
		"Sch" to "Fr. Schmidt",
		"Web" to "Hr. Weber",
		"Bec" to "Fr. Becker",
		"Hof" to "Hr. Hoffmann",
		"Schä" to "Fr. Schäfer",
		"Koc" to "Hr. Koch",
		"Bau" to "Fr. Bauer",
		"Kle" to "Hr. Klein",
		"Wol" to "Fr. Wolf",
	)
	private val roomPairs = listOf(
		"R 204" to "Raum 204",
		"R 112" to "Raum 112",
		"PH 1" to "Physiksaal 1",
		"CH 2" to "Chemiesaal 2",
		"BI 1" to "Biologiesaal 1",
		"INF 3" to "Informatikraum 3",
		"R 305" to "Raum 305",
		"SH 1" to "Sporthalle 1",
		"MU 2" to "Musikraum 2",
		"KU 1" to "Kunstraum 1",
	)

	private fun stableIndex(seed: Long, fallback: String, size: Int): Int {
		val value = if (seed != 0L) seed else fallback.hashCode().toLong()
		return (abs(value) % size.toLong()).toInt()
	}

	fun maskUserName(name: String?, userId: Long = 0L): String {
		val idx = stableIndex(userId, name.orEmpty(), studentNames.size)
		return studentNames[idx]
	}

	fun maskTeacherDisplayName(name: String?, userId: Long = 0L): String {
		val idx = stableIndex(userId, name.orEmpty(), teacherPairs.size)
		return teacherPairs[idx].second
	}

	fun maskRoomLabel(raw: String?): String? {
		val trimmed = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return raw
		val idx = stableIndex(0L, trimmed, roomPairs.size)
		return roomPairs[idx].second
	}

	fun maskElement(element: Element): Element = when (element.type) {
		ElementType.CLASS -> {
			val code = classCodes[stableIndex(element.id, element.shortName, classCodes.size)]
			element.copy(shortName = code, longName = "Klasse $code")
		}
		ElementType.TEACHER -> {
			val (short, long) = teacherPairs[stableIndex(element.id, element.shortName, teacherPairs.size)]
			element.copy(shortName = short, longName = long)
		}
		ElementType.ROOM -> {
			val (short, long) = roomPairs[stableIndex(element.id, element.shortName, roomPairs.size)]
			element.copy(shortName = short, longName = long)
		}
		ElementType.STUDENT -> {
			val name = studentNames[stableIndex(element.id, element.shortName, studentNames.size)]
			element.copy(shortName = name, longName = name)
		}
		ElementType.SUBJECT -> element
	}

	fun maskElements(elements: List<Element>): List<Element> = elements.map(::maskElement)

	fun maskElementsMap(map: Map<ElementType, List<Element>>): Map<ElementType, List<Element>> =
		map.mapValues { (_, list) -> maskElements(list) }

	fun maskPeriod(period: Period): Period =
		period.copy(elements = period.elements.map(::maskElement))
}

enum class StressTestTarget(val label: String) {
	NONE("Idle"),
	TIMETABLE("Timetable Fling"),
	INFOCENTER("Info Center Scroll"),
	ULTRA_GLASS("Ultra Glass Benchmark"),
}

data class StressTestSummary(
	val target: StressTestTarget,
	val totalFrames: Int,
	val avgFps: Float,
	val minFps: Float,
	val p95FrameMs: Float,
	val jankFrames: Int,
)

data class DeveloperRuntimeState(
	val showFpsOverlay: Boolean = false,
	val activeTest: StressTestTarget = StressTestTarget.NONE,
	val timetableResetTesterActive: Boolean = false,
	val currentFps: Float = 0f,
	val avgFrameMs: Float = 0f,
	val p95FrameMs: Float = 0f,
	val jankFrameCount: Int = 0,
	val progressFraction: Float = 0f,
	val lastSummary: StressTestSummary? = null,
)

object DeveloperStressCoordinator {
	private const val ROLLING_WINDOW = 60
	private const val JANK_THRESHOLD_MS = 18.0f

	private val _state = MutableStateFlow(DeveloperRuntimeState())
	val state: StateFlow<DeveloperRuntimeState> = _state.asStateFlow()

	private val rollingSamples = ArrayDeque<Float>(ROLLING_WINDOW)
	private val runSamples = mutableListOf<Float>()
	private var totalJankFrames = 0

	fun setFpsOverlayEnabled(enabled: Boolean) {
		if (enabled) rollingSamples.clear()
		_state.update { it.copy(showFpsOverlay = enabled) }
	}

	fun setTimetableResetTesterActive(enabled: Boolean) {
		_state.update { it.copy(timetableResetTesterActive = enabled) }
	}

	fun startTimetableStressTest() {
		startStressTest(StressTestTarget.TIMETABLE)
	}

	fun startInfoCenterStressTest() {
		startStressTest(StressTestTarget.INFOCENTER)
	}

	fun startUltraGlassBenchmark() {
		startStressTest(StressTestTarget.ULTRA_GLASS)
	}

	private fun startStressTest(target: StressTestTarget) {
		synchronized(this) {
			rollingSamples.clear()
			runSamples.clear()
			totalJankFrames = 0
		}
		_state.update {
			it.copy(
				showFpsOverlay = true,
				activeTest = target,
				currentFps = 0f,
				avgFrameMs = 0f,
				p95FrameMs = 0f,
				jankFrameCount = 0,
				progressFraction = 0f,
			)
		}
	}

	fun updateProgress(fraction: Float) {
		_state.update {
			it.copy(progressFraction = fraction.coerceIn(0f, 1f))
		}
	}

	fun recordFrame(deltaMs: Float) {
		if (deltaMs <= 0.1f || deltaMs > 250f) return
		val snapshot: Triple<Float, Float, Float>
		val jank: Int
		synchronized(this) {
			if (rollingSamples.size >= ROLLING_WINDOW) {
				rollingSamples.removeFirst()
			}
			rollingSamples.addLast(deltaMs)
			if (_state.value.activeTest != StressTestTarget.NONE) {
				runSamples.add(deltaMs)
			}
			if (deltaMs > JANK_THRESHOLD_MS) {
				totalJankFrames++
			}
			val avg = rollingSamples.average().toFloat().coerceAtLeast(0.1f)
			val fps = (1000f / avg).coerceIn(0f, 240f)
			val sorted = rollingSamples.sorted()
			val p95 = sorted[((sorted.size - 1) * 0.95f).roundToInt().coerceIn(0, sorted.lastIndex)]
			snapshot = Triple(fps, avg, p95)
			jank = totalJankFrames
		}
		_state.update {
			it.copy(
				currentFps = snapshot.first,
				avgFrameMs = snapshot.second,
				p95FrameMs = snapshot.third,
				jankFrameCount = jank,
			)
		}
	}

	fun finishStressTest() {
		val currentTarget = _state.value.activeTest
		if (currentTarget == StressTestTarget.NONE) return

		val summary = synchronized(this) {
			val samples = if (runSamples.isNotEmpty()) runSamples.toList() else rollingSamples.toList()
			if (samples.isEmpty()) {
				null
			} else {
				val sorted = samples.sorted()
				val avg = samples.average().toFloat().coerceAtLeast(0.1f)
				val maxMs = sorted.last().coerceAtLeast(0.1f)
				val p95 = sorted[((sorted.size - 1) * 0.95f).roundToInt().coerceIn(0, sorted.lastIndex)]
				val jankCount = samples.count { it > JANK_THRESHOLD_MS }
				StressTestSummary(
					target = currentTarget,
					totalFrames = samples.size,
					avgFps = (1000f / avg).coerceIn(0f, 240f),
					minFps = (1000f / maxMs).coerceIn(0f, 240f),
					p95FrameMs = p95,
					jankFrames = jankCount,
				)
			}
		}

		_state.update {
			it.copy(
				activeTest = StressTestTarget.NONE,
				progressFraction = 1f,
				lastSummary = summary ?: it.lastSummary,
			)
		}
	}

	fun stopStressTest() {
		finishStressTest()
	}
}

@Composable
fun FpsOverlayHud(modifier: Modifier = Modifier) {
	val devState by DeveloperStressCoordinator.state.collectAsStateWithLifecycle()
	val visible = devState.showFpsOverlay || devState.activeTest != StressTestTarget.NONE
	if (!visible) return

	LaunchedEffect(visible) {
		var lastNanos = 0L
		while (true) {
			withFrameNanos { frameNanos ->
				if (lastNanos != 0L) {
					val deltaMs = (frameNanos - lastNanos) / 1_000_000f
					DeveloperStressCoordinator.recordFrame(deltaMs)
				}
				lastNanos = frameNanos
			}
		}
	}

	var offsetX by remember { mutableFloatStateOf(0f) }
	var offsetY by remember { mutableFloatStateOf(0f) }

	val fpsColor = when {
		devState.currentFps >= 55f -> Color(0xFF30D158)
		devState.currentFps >= 40f -> Color(0xFFFFD60A)
		else -> Color(0xFFFF453A)
	}
	val shape = SquircleShape(14.dp)

	Box(
		modifier = modifier
			.statusBarsPadding()
			.padding(top = 62.dp, end = 12.dp)
			.offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
			.pointerInput(Unit) {
				detectDragGestures { change, dragAmount ->
					change.consume()
					offsetX += dragAmount.x
					offsetY += dragAmount.y
				}
			}
	) {
		Column(
			verticalArrangement = Arrangement.spacedBy(6.dp),
			modifier = Modifier
				.widthIn(min = 188.dp, max = 250.dp)
				.clip(shape)
				.background(Color(0xE0111319))
				.border(1.dp, Color.White.copy(alpha = 0.16f), shape)
				.padding(horizontal = 12.dp, vertical = 9.dp)
		) {
			Row(
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.SpaceBetween,
				modifier = Modifier.fillMaxWidth()
			) {
				Row(
					verticalAlignment = Alignment.CenterVertically,
					horizontalArrangement = Arrangement.spacedBy(6.dp),
				) {
					Box(
						modifier = Modifier
							.size(8.dp)
							.clip(CircleShape)
							.background(fpsColor)
					)
					Text(
						text = String.format(Locale.US, "%.0f FPS", devState.currentFps),
						style = TextStyle(
							fontFamily = FontFamily.Monospace,
							fontWeight = FontWeight.Bold,
							fontSize = 13.sp,
							fontFeatureSettings = "tnum",
						),
						color = fpsColor,
					)
				}
				val actionText = if (devState.activeTest != StressTestTarget.NONE) "STOP" else "HIDE"
				Text(
					text = actionText,
					style = TextStyle(
						fontFamily = FontFamily.Monospace,
						fontWeight = FontWeight.SemiBold,
						fontSize = 10.sp,
					),
					color = Color.White.copy(alpha = 0.88f),
					modifier = Modifier
						.clip(SquircleShape(6.dp))
						.background(Color.White.copy(alpha = 0.14f))
						.clickable {
							if (devState.activeTest != StressTestTarget.NONE) {
								DeveloperStressCoordinator.stopStressTest()
							} else {
								DeveloperStressCoordinator.setFpsOverlayEnabled(false)
							}
						}
						.padding(horizontal = 7.dp, vertical = 3.dp)
				)
			}

			Text(
				text = String.format(
					Locale.US,
					"avg %.1fms  p95 %.1fms  jank %d",
					devState.avgFrameMs,
					devState.p95FrameMs,
					devState.jankFrameCount,
				),
				style = TextStyle(
					fontFamily = FontFamily.Monospace,
					fontSize = 10.5.sp,
					fontFeatureSettings = "tnum",
				),
				color = Color.White.copy(alpha = 0.80f),
			)

			if (devState.activeTest != StressTestTarget.NONE) {
				Text(
					text = "Running ${devState.activeTest.label}…",
					fontSize = 11.sp,
					fontWeight = FontWeight.Medium,
					color = Color(0xFF64D2FF),
				)
				LinearProgressIndicator(
					progress = devState.progressFraction,
					modifier = Modifier.fillMaxWidth(),
				)
			}
		}
	}
}
