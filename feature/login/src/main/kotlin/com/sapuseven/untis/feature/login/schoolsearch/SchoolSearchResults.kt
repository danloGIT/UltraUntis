package com.sapuseven.untis.feature.login.schoolsearch

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sapuseven.untis.core.model.timetable.School
import com.sapuseven.untis.core.ui.R
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraSurfaceCard
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import com.sapuseven.untis.core.ui.common.UltraInfiniteProgressIndicator
import com.sapuseven.untis.core.ui.common.UltraTheme
import com.sapuseven.untis.core.ui.common.UltraText

@OptIn(FlowPreview::class)
@Composable
fun SchoolSearchResults(
	modifier: Modifier,
	query: String,
	onSchoolSelected: (School) -> Unit,
	contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
	viewModel: SchoolSearchViewModel = hiltViewModel()
) {
	val uiState by viewModel.uiState.collectAsStateWithLifecycle()
	val isDark = LocalIsDarkTheme.current

	LaunchedEffect(query) {
		snapshotFlow { query }
			.debounce(300)
			.distinctUntilChanged()
			.collect { input ->
				viewModel.searchSchools(input)
			}
	}

	if (uiState.results.isNotEmpty()) {
		LazyColumn(
			verticalArrangement = Arrangement.spacedBy(8.dp),
			contentPadding = contentPadding,
			modifier = modifier
		) {
			items(uiState.results) { school ->
				UltraSurfaceCard(
					cornerRadius = 14.dp,
					insideMargin = PaddingValues(16.dp),
					onClick = { onSchoolSelected(school) },
					modifier = Modifier.fillMaxWidth()
				) {
					Column(
						verticalArrangement = Arrangement.spacedBy(2.dp),
						modifier = Modifier.fillMaxWidth()
					) {
						UltraText(
							text = school.displayName,
							style = UltraTheme.textStyles.body1,
							fontWeight = FontWeight.Medium,
							color = UltraPalette.textPrimary(isDark)
						)
						school.address?.let { address ->
							UltraText(
								text = address,
								style = UltraTheme.textStyles.body2,
								color = UltraPalette.textSecondary(isDark)
							)
						}
					}
				}
			}
		}
	} else {
		Column(
			verticalArrangement = Arrangement.Center,
			horizontalAlignment = Alignment.CenterHorizontally,
			modifier = modifier
		) {
			if (uiState.isLoading) {
				UltraInfiniteProgressIndicator(color = UltraTheme.colorScheme.primary)
			} else if (uiState.errorResId != null) {
				UltraText(
					text = stringResource(id = uiState.errorResId!!),
					style = UltraTheme.textStyles.body1,
					color = UltraTheme.colorScheme.onSurfaceVariantSummary
				)
			} else if (uiState.errorRaw != null) {
				UltraText(
					text = uiState.errorRaw!!,
					style = UltraTheme.textStyles.body1,
					color = UltraTheme.colorScheme.error
				)
			} else if (uiState.results.isEmpty()) {
				UltraText(
					text = stringResource(id = R.string.login_no_results),
					style = UltraTheme.textStyles.body1,
					color = UltraTheme.colorScheme.onSurfaceVariantSummary
				)
			}
		}
	}
}
