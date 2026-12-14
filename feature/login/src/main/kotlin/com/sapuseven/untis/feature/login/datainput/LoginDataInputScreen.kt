package com.sapuseven.untis.feature.login.datainput

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.journeyapps.barcodescanner.ScanContract
import com.sapuseven.untis.core.ui.R
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.EdgeSpecular
import com.sapuseven.untis.core.ui.common.LocalBackdrop
import com.sapuseven.untis.core.ui.common.MessageBubble
import com.sapuseven.untis.core.ui.common.SmallCircularProgressIndicator
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraDialog
import com.sapuseven.untis.core.ui.common.UltraGlassIconButton
import com.sapuseven.untis.core.ui.common.UltraGlassScaffold
import com.sapuseven.untis.core.ui.common.UltraGlassTopAppBar
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraSurfaceCard
import com.sapuseven.untis.core.ui.common.UltraSwitchPreference
import com.sapuseven.untis.core.ui.common.ifNotNull
import com.sapuseven.untis.core.ui.common.liquidGlassBar
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.functional.None
import com.sapuseven.untis.feature.login.schoolsearch.SchoolSearchResults
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.sapuseven.untis.core.ui.common.UltraButtonDefaults
import com.sapuseven.untis.core.ui.common.UltraHorizontalDivider
import com.sapuseven.untis.core.ui.common.UltraIcon
import com.sapuseven.untis.core.ui.common.UltraIconButton
import com.sapuseven.untis.core.ui.common.UltraTheme
import com.sapuseven.untis.core.ui.common.UltraSmallTitle
import com.sapuseven.untis.core.ui.common.UltraText
import com.sapuseven.untis.core.ui.common.UltraTextButton
import com.sapuseven.untis.core.ui.common.UltraTextField
import com.sapuseven.untis.core.ui.common.UltraIcons

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun LoginDataInputScreen(
	onBackClick: () -> Unit,
	onComplete: () -> Unit,
	onWelcome: () -> Unit = onComplete,
	viewModel: LoginDataInputViewModel = hiltViewModel()
) {
	val performHaptic = rememberUltraHaptics()
	viewModel.setCodeScanLauncher(rememberLauncherForActivityResult(ScanContract()) { result ->
		result.contents?.let { viewModel.onCodeScanned(it) }
	})

	val uiState by viewModel.uiState.collectAsStateWithLifecycle()

	LaunchedEffect(uiState.isLoggedIn) {
		if (uiState.isLoggedIn) {
			if (uiState.shouldShowWelcome) {
				onWelcome()
			} else {
				onComplete()
			}
		}
	}

	var showSchoolSearch by rememberSaveable { mutableStateOf(false) }
	var showAdvanced by rememberSaveable { mutableStateOf(false) }

	LaunchedEffect(Unit) {
		snapshotFlow { uiState.formData.apiUrl }.first { it.isNotEmpty() }
		showAdvanced = true
	}

	BackHandler(showSchoolSearch) {
		showSchoolSearch = false
	}

	if (uiState.showProfileUpdate) {
		ProfileUpdateScreen()
	} else {
		val isDark = LocalIsDarkTheme.current

		UltraGlassScaffold(
			contentWindowInsets = WindowInsets.None,
			bottomBar = {
				if (!showSchoolSearch) {
					Box(
						modifier = Modifier
							.fillMaxWidth()
							.liquidGlassBar(
								backdrop = LocalBackdrop.current,
								shape = RectangleShape,
								blurRadius = 30.dp,
								darkAlpha = 0.74f,
								lightAlpha = 0.80f,
								edge = EdgeSpecular.Top,
							)
							.windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
							.padding(horizontal = 16.dp, vertical = 12.dp)
					) {
						Box(
							contentAlignment = Alignment.Center,
							modifier = Modifier
								.fillMaxWidth()
								.height(48.dp)
								.clip(RoundedCornerShape(18.dp))
								.background(UltraPalette.textPrimary(isDark))
								.clickable(enabled = !uiState.isLoading) {
									performHaptic(UltraHaptic.Confirm)
									viewModel.onLoginClick()
								}
								.padding(horizontal = 16.dp)
						) {
							Row(
								verticalAlignment = Alignment.CenterVertically,
								horizontalArrangement = Arrangement.spacedBy(8.dp)
							) {
								if (uiState.isLoading) {
									SmallCircularProgressIndicator(color = UltraPalette.canvas(isDark))
								}
								UltraText(
									text = stringResource(id = R.string.logindatainput_login),
									fontSize = 15.sp,
									fontWeight = FontWeight.SemiBold,
									color = UltraPalette.canvas(isDark)
								)
							}
						}
					}
				}
			},
			topBar = {
				UltraGlassTopAppBar(
					title = if (uiState.isExistingUser)
						stringResource(id = R.string.logindatainput_title_edit)
					else
						stringResource(id = R.string.logindatainput_title_add),
					expandable = !showSchoolSearch,
					progressiveBlur = false,
					isContentScrolled = if (showSchoolSearch) false else null,
					scrollBehavior = null,
					navigationIcon = {
						UltraGlassIconButton(
							onClick = {
								if (showSchoolSearch) showSchoolSearch = false
								else onBackClick()
							}
						) {
							UltraIcon(
								imageVector = UltraIcons.Back,
								contentDescription = stringResource(id = R.string.all_back),
								tint = UltraTheme.colorScheme.onSurface
							)
						}
					},
					actions = {
						UltraGlassIconButton(onClick = { viewModel.onCodeScanClick() }) {
							UltraIcon(
								imageVector = UltraIcons.Scan,
								contentDescription = stringResource(id = R.string.login_scan_code),
								tint = UltraTheme.colorScheme.onSurface
							)
						}
					}
				)
			}
		) { innerPadding ->
			val schoolNameFocusRequester = remember { FocusRequester() }
			val secondFactorFocusRequester = remember { FocusRequester() }
			val focusManager = LocalFocusManager.current

			LaunchedEffect(uiState.isSecondFactorRequired) {
				if (uiState.isSecondFactorRequired) secondFactorFocusRequester.requestFocus()
			}

			if (showSchoolSearch) {
				Column(
					modifier = Modifier.fillMaxSize()
				) {
					SchoolSearchResults(
						modifier = Modifier
							.fillMaxWidth()
							.weight(1f),
						query = uiState.formData.schoolName,
						contentPadding = PaddingValues(
							start = 12.dp,
							end = 12.dp,
							top = innerPadding.calculateTopPadding() + 8.dp,
							bottom = 8.dp,
						),
						onSchoolSelected = {
							viewModel.onSchoolNameChanged(it.name)
							showSchoolSearch = false
						}
					)

					UltraSurfaceCard(
						cornerRadius = 20.dp,
						insideMargin = PaddingValues(12.dp),
						modifier = Modifier
							.fillMaxWidth()
							.windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
							.padding(horizontal = 12.dp, vertical = 8.dp)
					) {
						InputField(
							value = uiState.formData.schoolName,
							onValueChange = viewModel.onSchoolNameChanged,
							label = stringResource(id = R.string.logindatainput_school),
							enabled = !uiState.isLoading,
							valid = !uiState.validate || uiState.formData.isSchoolNameValid,
							errorText = stringResource(id = R.string.logindatainput_error_field_empty),
							trailingIcon = {
								UltraIconButton(
									enabled = !uiState.isLoading,
									onClick = { showSchoolSearch = true }
								) {
									UltraIcon(
										imageVector = UltraIcons.Search,
										contentDescription = stringResource(R.string.login_search_by_school_name_or_address),
										tint = UltraTheme.colorScheme.onSurface
									)
								}
							},
							focusManager = focusManager,
							modifier = Modifier.focusRequester(schoolNameFocusRequester)
						)
					}

					LaunchedEffect(Unit) {
						schoolNameFocusRequester.requestFocus()
					}
				}
			} else {
				Column(
					modifier = Modifier
						.fillMaxSize()
						.windowInsetsPadding(WindowInsets.ime)
						.verticalScroll(rememberScrollState())
				) {
					Spacer(Modifier.height(innerPadding.calculateTopPadding() + 8.dp))

					MessageBubble(
						modifier = Modifier
							.fillMaxWidth()
							.padding(horizontal = 12.dp, vertical = 6.dp),
						icon = {
							UltraIcon(
								painter = painterResource(id = R.drawable.core_ui_error),
								contentDescription = stringResource(id = R.string.all_error)
							)
						},
						messageText = if (uiState.isSecondFactorRequired) R.string.errormessagedictionary_second_factor_requried else uiState.errorText,
						messageTextRaw = uiState.errorTextRaw
					)

					UltraSmallTitle(
						text = stringResource(id = R.string.logindatainput_school),
						textColor = UltraPalette.textSecondary(isDark),
						insideMargin = PaddingValues(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 8.dp),
					)
					UltraSurfaceCard(
						cornerRadius = 16.dp,
						insideMargin = PaddingValues(16.dp),
						modifier = Modifier
							.fillMaxWidth()
							.padding(horizontal = 12.dp)
					) {
						Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
							InputField(
								value = uiState.formData.profileName,
								onValueChange = viewModel.onProfileNameChanged,
								label = stringResource(id = R.string.logindatainput_profilename),
								enabled = !uiState.isLoading,
								focusManager = focusManager
							)
							InputField(
								value = uiState.formData.schoolName,
								onValueChange = viewModel.onSchoolNameChanged,
								label = stringResource(id = R.string.logindatainput_school),
								enabled = !uiState.isLoading,
								valid = !uiState.validate || uiState.formData.isSchoolNameValid,
								errorText = stringResource(id = R.string.logindatainput_error_field_empty),
								trailingIcon = {
									UltraIconButton(
										enabled = !uiState.isLoading,
										onClick = { showSchoolSearch = true }
									) {
										UltraIcon(
											imageVector = UltraIcons.Search,
											contentDescription = stringResource(R.string.login_search_by_school_name_or_address),
											tint = UltraTheme.colorScheme.onSurface
										)
									}
								},
								focusManager = focusManager
							)
						}
					}

					Spacer(Modifier.height(12.dp))

					UltraSmallTitle(
						text = stringResource(id = R.string.logindatainput_username),
						textColor = UltraPalette.textSecondary(isDark),
						insideMargin = PaddingValues(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 8.dp),
					)
					UltraSurfaceCard(
						cornerRadius = 16.dp,
						insideMargin = PaddingValues(0.dp),
						modifier = Modifier
							.fillMaxWidth()
							.padding(horizontal = 12.dp)
					) {
						Column {
							UltraSwitchPreference(
								title = stringResource(id = R.string.logindatainput_anonymous_login),
								checked = uiState.formData.anonymous,
								enabled = !uiState.isLoading,
								onCheckedChange = { checked ->
									performHaptic(if (checked) UltraHaptic.ToggleOn else UltraHaptic.ToggleOff)
									viewModel.onAnonymousToggled(checked)
								},
							)

							AnimatedVisibility(visible = !uiState.formData.anonymous) {
								Column {
									UltraHorizontalDivider(
										color = UltraPalette.hairline(isDark),
										modifier = Modifier.padding(horizontal = 16.dp)
									)
									Column(
										verticalArrangement = Arrangement.spacedBy(12.dp),
										modifier = Modifier.padding(16.dp)
									) {
										InputField(
											value = uiState.formData.username,
											onValueChange = viewModel.onUsernameChanged,
											label = stringResource(id = R.string.logindatainput_username),
											enabled = !uiState.isLoading,
											valid = !uiState.validate || uiState.formData.isUsernameValid,
											errorText = stringResource(id = R.string.logindatainput_error_field_empty),
											contentType = ContentType.Username,
											focusManager = focusManager
										)
										InputField(
											value = uiState.formData.password,
											onValueChange = viewModel.onPasswordChanged,
											type = KeyboardType.Password,
											label = if (uiState.formData.storedPassword != null)
												stringResource(id = R.string.logindatainput_key_saved)
											else
												stringResource(id = R.string.logindatainput_key),
											enabled = !uiState.isLoading,
											contentType = ContentType.Password,
											focusManager = focusManager
										)
										AnimatedVisibility(visible = uiState.isSecondFactorRequired) {
											InputField(
												value = uiState.formData.secondFactor,
												onValueChange = viewModel.onSecondFactorChanged,
												type = KeyboardType.NumberPassword,
												label = stringResource(id = R.string.logindatainput_2fa),
												enabled = !uiState.isLoading,
												focusManager = focusManager,
												modifier = Modifier.focusRequester(secondFactorFocusRequester)
											)
										}
									}
								}
							}
						}
					}

					Spacer(Modifier.height(12.dp))

					UltraSurfaceCard(
						cornerRadius = 16.dp,
						insideMargin = PaddingValues(0.dp),
						modifier = Modifier
							.fillMaxWidth()
							.padding(horizontal = 12.dp)
					) {
						Column {
							UltraSwitchPreference(
								title = stringResource(id = R.string.logindatainput_show_advanced),
								checked = showAdvanced,
								enabled = !uiState.isLoading,
								onCheckedChange = { checked ->
									performHaptic(if (checked) UltraHaptic.ToggleOn else UltraHaptic.ToggleOff)
									showAdvanced = checked
								},
							)

							AnimatedVisibility(visible = showAdvanced) {
								Column {
									UltraHorizontalDivider(
										color = UltraPalette.hairline(isDark),
										modifier = Modifier.padding(horizontal = 16.dp)
									)
									Column(modifier = Modifier.padding(16.dp)) {
										InputField(
											value = uiState.formData.apiUrl,
											onValueChange = viewModel.onApiUrlChanged,
											type = KeyboardType.Uri,
											label = stringResource(id = R.string.logindatainput_api_url),
											enabled = !uiState.isLoading,
											valid = !uiState.validate || uiState.formData.isApiUrlValid,
											errorText = stringResource(id = R.string.logindatainput_error_invalid_url),
											focusManager = focusManager
										)
									}
								}
							}
						}
					}

					Spacer(Modifier.height(innerPadding.calculateBottomPadding() + 16.dp))
					Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.systemBars))

					UltraDialog(
						show = uiState.showQrError,
						title = stringResource(id = R.string.logindatainput_dialog_qrcodeinvalid_title),
						summary = stringResource(id = R.string.logindatainput_dialog_qrcodeinvalid_text),
						onDismissRequest = { viewModel.dismissQrCodeError() }
					) {
						UltraTextButton(
							text = stringResource(id = R.string.all_ok),
							colors = UltraButtonDefaults.textButtonColorsPrimary(),
							onClick = { viewModel.dismissQrCodeError() },
							modifier = Modifier.fillMaxWidth()
						)
					}
				}
			}
		}
	}
}

@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
private fun InputField(
	value: String,
	onValueChange: (String) -> Unit,
	type: KeyboardType = KeyboardType.Text,
	label: String,
	enabled: Boolean = true,
	valid: Boolean = true,
	errorText: String = "",
	contentType: ContentType? = null,
	trailingIcon: @Composable (() -> Unit)? = null,
	focusManager: FocusManager? = null,
	modifier: Modifier = Modifier
) {
	val bringIntoViewRequester = remember { BringIntoViewRequester() }
	val coroutineScope = rememberCoroutineScope()

	Column(
		modifier = Modifier
			.fillMaxWidth()
			.bringIntoViewRequester(bringIntoViewRequester)
	) {
		UltraTextField(
			value = value,
			onValueChange = onValueChange,
			singleLine = true,
			cornerRadius = 18.dp,
			keyboardOptions = KeyboardOptions(
				keyboardType = type,
				imeAction = if (focusManager == null) ImeAction.Unspecified else ImeAction.Next
			),
			keyboardActions = KeyboardActions(
				onNext = {
					focusManager?.moveFocus(FocusDirection.Next)
				}
			),
			visualTransformation = if (type == KeyboardType.Password) PasswordVisualTransformation() else VisualTransformation.None,
			label = label,
			useLabelAsPlaceholder = true,
			enabled = enabled,
			trailingIcon = trailingIcon,
			modifier = modifier
				.fillMaxWidth()
				.onFocusChanged {
					if (it.isFocused) {
						coroutineScope.launch {
							bringIntoViewRequester.bringIntoView()
						}
					}
				}
				.ifNotNull(contentType) {
					semantics { this.contentType = it }
				}
		)

		AnimatedVisibility(visible = !valid) {
			UltraText(
				modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
				color = UltraTheme.colorScheme.error,
				style = UltraTheme.textStyles.body2,
				text = errorText
			)
		}
	}
}
