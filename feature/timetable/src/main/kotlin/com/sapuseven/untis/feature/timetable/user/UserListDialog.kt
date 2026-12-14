package com.sapuseven.untis.feature.timetable.user

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sapuseven.untis.core.ui.common.UltraGlassIconButton
import com.sapuseven.untis.core.ui.common.UltraGlassScaffold
import com.sapuseven.untis.core.ui.common.UltraGlassTopAppBar
import com.sapuseven.untis.core.ui.functional.None
import com.sapuseven.untis.feature.timetable.R
import com.sapuseven.untis.core.ui.common.UltraCard
import com.sapuseven.untis.core.ui.common.UltraIcon
import com.sapuseven.untis.core.ui.common.UltraIconButton
import com.sapuseven.untis.core.ui.common.UltraIcons
import com.sapuseven.untis.core.ui.common.UltraText
import com.sapuseven.untis.core.ui.common.UltraTheme

@Composable
fun UserListDialogContent(
	viewModel: UserListViewModel = hiltViewModel(),
	onBackClick: () -> Unit,
	onUserEdit: (userId: Long?) -> Unit,
	onUserDelete: (userId: Long) -> Unit,
) {
	val uiState by viewModel.uiState.collectAsStateWithLifecycle()

	UltraGlassScaffold(
		topBar = {
			UltraGlassTopAppBar(
				title = stringResource(id = R.string.feature_timetable_user_list),
				expandable = false,
				navigationIcon = {
					UltraGlassIconButton(onClick = onBackClick) {
						UltraIcon(
							imageVector = UltraIcons.Close,
							contentDescription = stringResource(id = R.string.feature_timetable_close),
							tint = UltraTheme.colorScheme.onSurface
						)
					}
				}
			)
		},
		contentWindowInsets = WindowInsets.None
	) { innerPadding ->
		LazyColumn(
			modifier = Modifier
				.fillMaxSize()
				.padding(horizontal = 12.dp),
			verticalArrangement = Arrangement.spacedBy(10.dp),
			contentPadding = PaddingValues(
				top = innerPadding.calculateTopPadding() + 8.dp,
				bottom = innerPadding.calculateBottomPadding() + 16.dp
			)
		) {
			item {
				UltraCard(modifier = Modifier.fillMaxWidth()) {
					Row(
						verticalAlignment = Alignment.CenterVertically,
						modifier = Modifier
							.fillMaxWidth()
							.padding(16.dp)
					) {
						UltraIcon(
							imageVector = UltraIcons.Info,
							contentDescription = null,
							tint = UltraTheme.colorScheme.primary,
							modifier = Modifier.size(22.dp)
						)
						Spacer(Modifier.width(12.dp))
						UltraText(
							text = stringResource(R.string.feature_timetable_user_edit_hint),
							style = UltraTheme.textStyles.body2,
							color = UltraTheme.colorScheme.onSurfaceVariantSummary
						)
					}
				}
			}

			items(uiState.users, key = { it.id }) { user ->
				UltraCard(
					modifier = Modifier
						.fillMaxWidth()
						.animateItem()
				) {
					Row(
						verticalAlignment = Alignment.CenterVertically,
						modifier = Modifier
							.fillMaxWidth()
							.clickable { onUserEdit(user.id) }
							.padding(horizontal = 16.dp, vertical = 14.dp)
					) {
						UltraIcon(
							imageVector = UltraIcons.ContactsCircle,
							contentDescription = null,
							tint = UltraTheme.colorScheme.primary,
							modifier = Modifier.size(24.dp)
						)
						Spacer(Modifier.width(14.dp))
						Column(modifier = Modifier.weight(1f)) {
							UltraText(
								text = user.displayName,
								style = UltraTheme.textStyles.body1,
								fontWeight = FontWeight.Medium,
								color = UltraTheme.colorScheme.onSurface
							)
							UltraText(
								text = user.school.displayName,
								style = UltraTheme.textStyles.body2,
								color = UltraTheme.colorScheme.onSurfaceVariantSummary
							)
						}
						UltraIconButton(onClick = { onUserDelete(user.id) }) {
							UltraIcon(
								imageVector = UltraIcons.Delete,
								contentDescription = stringResource(id = R.string.feature_timetable_delete),
								tint = UltraTheme.colorScheme.error
							)
						}
					}
				}
			}

			item(key = 0) {
				UltraCard(
					modifier = Modifier
						.fillMaxWidth()
						.animateItem()
				) {
					Row(
						verticalAlignment = Alignment.CenterVertically,
						modifier = Modifier
							.fillMaxWidth()
							.clickable { onUserEdit(null) }
							.padding(horizontal = 16.dp, vertical = 16.dp)
					) {
						UltraIcon(
							imageVector = UltraIcons.Add,
							contentDescription = null,
							tint = UltraTheme.colorScheme.primary,
							modifier = Modifier.size(22.dp)
						)
						Spacer(Modifier.width(14.dp))
						UltraText(
							text = stringResource(id = R.string.feature_timetable_user_add),
							style = UltraTheme.textStyles.body1,
							fontWeight = FontWeight.SemiBold,
							color = UltraTheme.colorScheme.primary
						)
					}
				}
			}
		}
	}
}
