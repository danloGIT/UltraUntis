package com.sapuseven.untis.feature.login.schoolsearch

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import com.sapuseven.untis.core.ui.common.UltraProgressiveBlurContainer
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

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
		val listState = rememberLazyListState()
		UltraProgressiveBlurContainer(
			showTopBlur = listState.canScrollBackward,
			showBottomBlur = listState.canScrollForward,
			topBlurHeight = 18.dp,
			bottomBlurHeight = 20.dp,
			modifier = modifier,
		) {
			LazyColumn(
				state = listState,
				verticalArrangement = Arrangement.spacedBy(8.dp),
				contentPadding = contentPadding,
				modifier = Modifier.fillMaxWidth()
			) {
				items(uiState.results) { school ->
					Card(
						cornerRadius = 16.dp,
						insideMargin = PaddingValues(0.dp),
						modifier = Modifier.fillMaxWidth()
					) {
						Column(
							verticalArrangement = Arrangement.spacedBy(2.dp),
							modifier = Modifier
								.fillMaxWidth()
								.clickable { onSchoolSelected(school) }
								.padding(16.dp)
						) {
							Text(
								text = school.displayName,
								style = MiuixTheme.textStyles.body1,
								fontWeight = FontWeight.Medium,
								color = UltraPalette.textPrimary(isDark)
							)
							school.address?.let { address ->
								Text(
									text = address,
									style = MiuixTheme.textStyles.body2,
									color = UltraPalette.textSecondary(isDark)
								)
							}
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
				InfiniteProgressIndicator(color = MiuixTheme.colorScheme.primary)
			} else if (uiState.errorResId != null) {
				Text(
					text = stringResource(id = uiState.errorResId!!),
					style = MiuixTheme.textStyles.body1,
					color = MiuixTheme.colorScheme.onSurfaceVariantSummary
				)
			} else if (uiState.errorRaw != null) {
				Text(
					text = uiState.errorRaw!!,
					style = MiuixTheme.textStyles.body1,
					color = MiuixTheme.colorScheme.error
				)
			} else if (uiState.results.isEmpty()) {
				Text(
					text = stringResource(id = R.string.login_no_results),
					style = MiuixTheme.textStyles.body1,
					color = MiuixTheme.colorScheme.onSurfaceVariantSummary
				)
			}
		}
	}
}
