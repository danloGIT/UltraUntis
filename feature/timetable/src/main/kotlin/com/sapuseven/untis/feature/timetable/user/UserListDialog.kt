package com.sapuseven.untis.feature.timetable.user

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraGlassIconButton
import com.sapuseven.untis.core.ui.common.UltraGlassScaffold
import com.sapuseven.untis.core.ui.common.UltraGlassTopAppBar
import com.sapuseven.untis.core.ui.common.UltraSurfaceCard
import com.sapuseven.untis.core.ui.common.ultraGlowGradientSurface
import com.sapuseven.untis.core.ui.dev.DemoDataMasker
import com.sapuseven.untis.core.ui.dev.LocalDemoMode
import com.sapuseven.untis.core.ui.functional.None
import com.sapuseven.untis.feature.timetable.R
import com.sapuseven.untis.feature.timetable.UserProfileAvatar
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Add
import top.yukonga.miuix.kmp.icon.glass.Close
import top.yukonga.miuix.kmp.icon.glass.Delete
import top.yukonga.miuix.kmp.icon.glass.Info
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun UserListDialogContent(
	viewModel: UserListViewModel = hiltViewModel(),
	onBackClick: () -> Unit,
	onUserEdit: (userId: Long?) -> Unit,
	onUserDelete: (userId: Long) -> Unit,
) {
	val uiState by viewModel.uiState.collectAsStateWithLifecycle()
	val isDark = LocalIsDarkTheme.current
	val isDemoMode = LocalDemoMode.current

	UltraGlassScaffold(
		topBar = {
			UltraGlassTopAppBar(
				title = stringResource(id = R.string.feature_timetable_user_list),
				expandable = false,
				navigationIcon = {
					UltraGlassIconButton(onClick = onBackClick) {
						Icon(
							imageVector = MiuixIcons.Glass.Close,
							contentDescription = stringResource(id = R.string.feature_timetable_close),
							tint = MiuixTheme.colorScheme.onSurface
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
				UltraSurfaceCard(
					cornerRadius = 16.dp,
					modifier = Modifier.fillMaxWidth()
				) {
					Row(
						verticalAlignment = Alignment.CenterVertically,
						modifier = Modifier
							.fillMaxWidth()
							.padding(16.dp)
					) {
						Icon(
							imageVector = MiuixIcons.Glass.Info,
							contentDescription = null,
							tint = MiuixTheme.colorScheme.primary,
							modifier = Modifier.size(22.dp)
						)
						Spacer(Modifier.width(12.dp))
						Text(
							text = stringResource(R.string.feature_timetable_user_edit_hint),
							style = MiuixTheme.textStyles.body2,
							color = MiuixTheme.colorScheme.onSurfaceVariantSummary
						)
					}
				}
			}

			items(uiState.users, key = { it.id }) { user ->
				val displayName = if (isDemoMode) DemoDataMasker.maskUserName(user.displayName, user.id) else user.displayName
				UltraSurfaceCard(
					cornerRadius = 16.dp,
					onClick = { onUserEdit(user.id) },
					modifier = Modifier
						.fillMaxWidth()
						.animateItem()
				) {
					Row(
						verticalAlignment = Alignment.CenterVertically,
						modifier = Modifier
							.fillMaxWidth()
							.padding(horizontal = 16.dp, vertical = 14.dp)
					) {
						UserProfileAvatar(
							displayName = displayName,
							imageUrl = uiState.userProfileImageUrls[user.id],
							isDemoMode = isDemoMode,
							isDark = isDark,
							size = 38.dp,
							fontSize = 14.sp,
						)
						Spacer(Modifier.width(14.dp))
						Column(modifier = Modifier.weight(1f)) {
							Text(
								text = displayName,
								style = MiuixTheme.textStyles.body1,
								fontWeight = FontWeight.Medium,
								color = MiuixTheme.colorScheme.onSurface
							)
							Text(
								text = user.school.displayName,
								style = MiuixTheme.textStyles.body2,
								color = MiuixTheme.colorScheme.onSurfaceVariantSummary
							)
						}
						IconButton(
							onClick = { onUserDelete(user.id) },
							modifier = Modifier.ultraGlowGradientSurface(
								shape = CircleShape,
								accentColor = MiuixTheme.colorScheme.error,
								isPrimary = false,
								isDark = isDark,
								intensity = 0.72f,
							)
						) {
							Icon(
								imageVector = MiuixIcons.Glass.Delete,
								contentDescription = stringResource(id = R.string.feature_timetable_delete),
								tint = MiuixTheme.colorScheme.error
							)
						}
					}
				}
			}

			item(key = 0) {
				val addCardShape = remember { SquircleShape(16.dp) }
				UltraSurfaceCard(
					cornerRadius = 16.dp,
					onClick = { onUserEdit(null) },
					modifier = Modifier
						.fillMaxWidth()
						.ultraGlowGradientSurface(
							shape = addCardShape,
							isPrimary = true,
							isDark = isDark,
							intensity = 0.90f,
						)
						.animateItem()
				) {
					Row(
						verticalAlignment = Alignment.CenterVertically,
						modifier = Modifier
							.fillMaxWidth()
							.padding(horizontal = 16.dp, vertical = 16.dp)
					) {
						Icon(
							imageVector = MiuixIcons.Glass.Add,
							contentDescription = null,
							tint = MiuixTheme.colorScheme.primary,
							modifier = Modifier.size(22.dp)
						)
						Spacer(Modifier.width(14.dp))
						Text(
							text = stringResource(id = R.string.feature_timetable_user_add),
							style = MiuixTheme.textStyles.body1,
							fontWeight = FontWeight.SemiBold,
							color = MiuixTheme.colorScheme.primary
						)
					}
				}
			}
		}
	}
}
