package com.sapuseven.untis.feature.settings.preference

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.google.protobuf.MessageLite
import com.sapuseven.compose.protostore.data.SettingsDataSource
import com.sapuseven.untis.core.datastore.model.TimetableElement
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.ui.dialogs.ElementPickerDialog
import com.sapuseven.untis.core.ui.preferences.Preference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import com.sapuseven.untis.core.ui.common.UltraText

@Composable
fun <Model : MessageLite, ModelBuilder : MessageLite.Builder> ElementPickerPreference(
	title: String,
	summary: String? = null,
	leadingContent: (@Composable () -> Unit)? = null,
	settingsDataSource: SettingsDataSource<Model, ModelBuilder>,
	value: (Model) -> TimetableElement,
	scope: CoroutineScope = rememberCoroutineScope(),
	enabledCondition: (Model) -> Boolean = { true },
	highlight: Boolean = false,
	onValueChange: (ModelBuilder.(value: TimetableElement) -> Unit)? = null,
	elements: Map<ElementType, List<Element>>,
) {
	val selectedTypeState: State<ElementType?> = remember {
		settingsDataSource.getSettings().map { settings ->
			ElementType.entries.firstOrNull { it.ordinal == value(settings).elementType }
		}
	}.collectAsState(initial = null)
	var showDialog by remember { mutableStateOf(false) }

	Preference(
		title = title,
		summary = summary,
		supportingSummary = { currentValue ->
			currentValue.toElementEntity(elements)?.shortName
		},
		leadingContent = leadingContent,
		settingsDataSource = settingsDataSource,
		value = value,
		enabledCondition = enabledCondition,
		highlight = highlight,
		onClick = { showDialog = true }
	)

	if (showDialog) {
		ElementPickerDialog(
			title = { UltraText(title) },
			elements = elements,
			onDismiss = { showDialog = false },
			onSelect = { element ->
				showDialog = false
				scope.launch {
					settingsDataSource.updateSettings {
						onValueChange?.invoke(
							this,
							element?.toTimetableElement() ?: TimetableElement.getDefaultInstance()
						)
					}
				}
			},
			initialType = selectedTypeState.value
		)
	}
}

fun TimetableElement.toElementEntity(elements: Map<ElementType, List<Element>>): Element? =
	elements[ElementType.entries.firstOrNull { it.ordinal == elementType }]?.firstOrNull { it.id == elementId }

fun Element.toTimetableElement(): TimetableElement =
	TimetableElement.newBuilder().apply {
		elementId = id
		elementType = type.ordinal
	}.build()
