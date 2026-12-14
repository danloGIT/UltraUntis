package com.sapuseven.untis.core.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.ui.coui.LocalCouiBlurEnabled
import com.sapuseven.untis.core.ui.coui.ProvideCouiBlur
import com.sapuseven.untis.core.ui.coui.ProvideCouiSlotBlur
import com.sapuseven.untis.core.ui.coui.rememberCouiPageBackdrop
import com.sapuseven.untis.core.ui.glass.Backdrop
import io.github.suqi8.coui.kmp.basic.BasicComponent
import io.github.suqi8.coui.kmp.basic.BasicComponentDefaults
import io.github.suqi8.coui.kmp.basic.Button
import io.github.suqi8.coui.kmp.basic.ButtonDefaults
import io.github.suqi8.coui.kmp.basic.COUIScrollBehavior
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardDefaults
import io.github.suqi8.coui.kmp.basic.Checkbox
import io.github.suqi8.coui.kmp.basic.CheckboxDefaults
import io.github.suqi8.coui.kmp.basic.ColorPicker
import io.github.suqi8.coui.kmp.basic.HorizontalDivider
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.InfiniteProgressIndicator
import io.github.suqi8.coui.kmp.basic.LinearProgressIndicator
import io.github.suqi8.coui.kmp.basic.ProgressIndicatorDefaults
import io.github.suqi8.coui.kmp.basic.Scaffold
import io.github.suqi8.coui.kmp.basic.ScrollBehavior
import io.github.suqi8.coui.kmp.basic.Slider
import io.github.suqi8.coui.kmp.basic.SmallTitle
import io.github.suqi8.coui.kmp.basic.Surface
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.TextButton
import io.github.suqi8.coui.kmp.basic.TextField
import io.github.suqi8.coui.kmp.basic.TextFieldDefaults
import io.github.suqi8.coui.kmp.basic.TopAppBar
import io.github.suqi8.coui.kmp.basic.TopAppBarSearchBar
import io.github.suqi8.coui.kmp.basic.TopAppBarSearchState
import io.github.suqi8.coui.kmp.basic.glowScrollOffsetPx
import io.github.suqi8.coui.kmp.basic.rememberTopAppBarSearchState
import io.github.suqi8.coui.kmp.basic.topAppBarSearchContent
import io.github.suqi8.coui.kmp.basic.topAppBarSearchResults
import io.github.suqi8.coui.kmp.blur.TopAppBarGlow
import io.github.suqi8.coui.kmp.blur.isRuntimeShaderSupported
import io.github.suqi8.coui.kmp.blur.layerBackdrop
import io.github.suqi8.coui.kmp.preference.ArrowPreference
import io.github.suqi8.coui.kmp.preference.CheckboxPreference
import io.github.suqi8.coui.kmp.preference.PreferenceCategory
import io.github.suqi8.coui.kmp.preference.SliderPreference
import io.github.suqi8.coui.kmp.theme.COUITheme

enum class UltraFabPosition {
	Start, Center, End, EndOverlay
}

enum class UltraToolbarPosition {
	TopStart, TopCenter, TopEnd, BottomStart, BottomCenter, BottomEnd
}

@Stable
class UltraScrollBehavior internal constructor(
	internal val coui: ScrollBehavior,
) {
	val nestedScrollConnection: NestedScrollConnection
		get() = coui.nestedScrollConnection
}

@Stable
class UltraTopAppBarSearchState internal constructor(
	internal val coui: TopAppBarSearchState,
) {
	val isActive: Boolean get() = coui.isActive
	val isContentVisible: Boolean get() = coui.isContentVisible
	val isResultsVisible: Boolean get() = coui.isResultsVisible
}

@Immutable
data class UltraCardColors(
	val containerColor: Color,
	val contentColor: Color,
	val pressedColor: Color,
)

@Immutable
data class UltraButtonColors(
	val color: Color,
	val disabledColor: Color,
	val contentColor: Color,
	val disabledContentColor: Color,
)

@Immutable
data class UltraTextButtonColors(
	val color: Color,
	val disabledColor: Color,
	val textColor: Color,
	val disabledTextColor: Color,
)

@Immutable
data class UltraProgressIndicatorColors(
	val foregroundColor: Color,
	val disabledForegroundColor: Color,
	val backgroundColor: Color,
	val disabledBackgroundColor: Color,
)

@Immutable
data class UltraCheckboxColors(
	val checkedForegroundColor: Color,
	val disabledCheckedForegroundColor: Color,
	val checkedBackgroundColor: Color,
	val uncheckedBackgroundColor: Color,
	val disabledCheckedBackgroundColor: Color,
	val disabledUncheckedBackgroundColor: Color,
)

@Composable
fun rememberUltraScrollBehavior(): UltraScrollBehavior {
	val sb = COUIScrollBehavior()
	return remember(sb) { UltraScrollBehavior(sb) }
}

/**
 * Root host wrapping the entire application in a COUI [Scaffold] + [ProvideCouiBlur] +
 * [UltraOverlayHost] so root dialogs and feature overlays render cleanly.
 */
@Composable
fun UltraRootOverlayHost(
	modifier: Modifier = Modifier,
	content: @Composable () -> Unit,
) {
	val couiBackdrop = rememberCouiPageBackdrop()
	ProvideCouiBlur(backdrop = couiBackdrop, enabled = LocalCouiBlurEnabled.current) {
		Scaffold(
			modifier = modifier.fillMaxSize(),
			containerColor = Color.Transparent,
			contentWindowInsets = WindowInsets(0, 0, 0, 0),
		) { _ ->
			UltraOverlayHost(modifier = Modifier.fillMaxSize()) {
				Box(
					modifier = Modifier
						.fillMaxSize()
						.then(if (couiBackdrop != null) Modifier.layerBackdrop(couiBackdrop) else Modifier)
				) {
					content()
				}
			}
		}
	}
}

@Composable
fun UltraScaffold(
	modifier: Modifier = Modifier,
	topBar: @Composable () -> Unit = {},
	bottomBar: @Composable () -> Unit = {},
	floatingActionButton: @Composable () -> Unit = {},
	floatingActionButtonPosition: UltraFabPosition = UltraFabPosition.End,
	floatingToolbar: @Composable () -> Unit = {},
	floatingToolbarPosition: UltraToolbarPosition = UltraToolbarPosition.BottomCenter,
	snackbarHost: @Composable () -> Unit = {},
	containerColor: Color = UltraTheme.colorScheme.background,
	contentWindowInsets: WindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
	enableBackdrop: Boolean = true,
	ambientBackground: Boolean = true,
	backdropOverride: Backdrop? = null,
	content: @Composable (PaddingValues) -> Unit,
) = UltraGlassScaffold(
	modifier = modifier,
	topBar = topBar,
	bottomBar = bottomBar,
	floatingActionButton = floatingActionButton,
	floatingActionButtonPosition = floatingActionButtonPosition,
	floatingToolbar = floatingToolbar,
	floatingToolbarPosition = floatingToolbarPosition,
	snackbarHost = snackbarHost,
	containerColor = containerColor,
	contentWindowInsets = contentWindowInsets,
	enableBackdrop = enableBackdrop,
	ambientBackground = ambientBackground,
	backdropOverride = backdropOverride,
	content = content,
)

@Composable
fun UltraTopBar(
	title: String,
	modifier: Modifier = Modifier,
	expandable: Boolean = true,
	progressiveBlur: Boolean = false,
	isContentScrolled: Boolean? = null,
	largeTitle: String = title,
	subtitle: String = "",
	scrollBehavior: UltraScrollBehavior? = null,
	defaultWindowInsetsPadding: Boolean = true,
	navigationIcon: @Composable () -> Unit = {},
	actions: @Composable RowScope.() -> Unit = {},
	bottomContent: @Composable () -> Unit = {},
) = UltraGlassTopAppBar(
	title = title,
	modifier = modifier,
	expandable = expandable,
	progressiveBlur = progressiveBlur,
	isContentScrolled = isContentScrolled,
	largeTitle = largeTitle,
	subtitle = subtitle,
	scrollBehavior = scrollBehavior,
	defaultWindowInsetsPadding = defaultWindowInsetsPadding,
	navigationIcon = navigationIcon,
	actions = actions,
	bottomContent = bottomContent,
)

/**
 * ColorOS 17 Settings Home scaffold with collapsing 40sp large title, linked [TopAppBarSearchBar],
 * and backdrop-aware [TopAppBarGlow].
 */
@Composable
fun UltraSettingsSearchScaffold(
	title: String,
	query: String,
	onQueryChange: (String) -> Unit,
	searching: Boolean,
	onSearchingChange: (Boolean) -> Unit,
	searchPlaceholder: String,
	cancelText: String,
	onBackPressed: () -> Unit,
	modifier: Modifier = Modifier,
	navigationIcon: @Composable () -> Unit = {
		UltraGlassIconButton(onClick = onBackPressed) {
			UltraIcon(
				imageVector = UltraIcons.Back,
				contentDescription = null,
				tint = UltraTheme.colorScheme.onSurface,
			)
		}
	},
	content: @Composable (
		innerPadding: PaddingValues,
		scrollBehavior: UltraScrollBehavior,
		searchState: UltraTopAppBarSearchState,
		listContentModifier: Modifier,
		searchResultsModifier: Modifier,
	) -> Unit,
) {
	val couiBackdrop = rememberCouiPageBackdrop()
	val couiScrollBehavior = COUIScrollBehavior()
	val couiSearchState = rememberTopAppBarSearchState(active = searching)
	val ultraScrollBehavior = remember(couiScrollBehavior) { UltraScrollBehavior(couiScrollBehavior) }
	val ultraSearchState = remember(couiSearchState) { UltraTopAppBarSearchState(couiSearchState) }
	val colors = COUITheme.colorScheme
	val hasBlur = couiBackdrop != null && LocalCouiBlurEnabled.current && isRuntimeShaderSupported()
	val barColor = if (hasBlur) Color.Transparent else colors.backgroundWithCard
	val glow: (@Composable BoxScope.() -> Unit)? = if (hasBlur && couiBackdrop != null) {
		{
			TopAppBarGlow(
				backdrop = couiBackdrop,
				scrollOffsetPx = couiScrollBehavior.glowScrollOffsetPx(),
				isDark = colors.isDark,
				baseColor = colors.backgroundWithCard,
				enabled = true,
			)
		}
	} else {
		null
	}

	ProvideCouiBlur(backdrop = couiBackdrop, enabled = LocalCouiBlurEnabled.current) {
		Scaffold(
			modifier = modifier.fillMaxSize(),
			containerColor = colors.backgroundWithCard,
			topBar = {
				ProvideCouiSlotBlur(backdrop = couiBackdrop) {
					TopAppBar(
						title = title,
						color = barColor,
						scrollBehavior = couiScrollBehavior,
						expandedHeight = 116.dp,
						largeTitleFontSize = 40.sp,
						titlePadding = 24.dp,
						largeTitleBottomMargin = 18.dp,
						glow = glow,
						navigationIcon = navigationIcon,
						searchState = couiSearchState,
						bottomContent = {
							TopAppBarSearchBar(
								query = query,
								onQueryChange = onQueryChange,
								expanded = searching,
								onExpandedChange = onSearchingChange,
								cancelText = cancelText,
								label = searchPlaceholder,
							)
						},
					)
				}
			},
		) { innerPadding ->
			Box(
				modifier = Modifier
					.fillMaxSize()
					.then(if (couiBackdrop != null) Modifier.layerBackdrop(couiBackdrop) else Modifier)
					.nestedScroll(couiScrollBehavior.nestedScrollConnection)
			) {
				content(
					innerPadding,
					ultraScrollBehavior,
					ultraSearchState,
					Modifier.topAppBarSearchContent(couiSearchState),
					Modifier.topAppBarSearchResults(couiSearchState),
				)
			}
		}
	}
}

@Composable
fun UltraFloatingDock(
	items: List<UltraDockItem>,
	selectedIndex: Int,
	onSelect: (Int) -> Unit,
	modifier: Modifier = Modifier,
	backdrop: Backdrop? = LocalBackdrop.current,
) = UltraGlassFloatingDock(
	items = items,
	selectedIndex = selectedIndex,
	onSelect = onSelect,
	modifier = modifier,
	backdrop = backdrop,
)

@Composable
fun UltraSheet(
	show: Boolean,
	onDismissRequest: (() -> Unit)? = null,
	modifier: Modifier = Modifier,
	title: String? = null,
	startAction: @Composable (() -> Unit)? = null,
	endAction: @Composable (() -> Unit)? = null,
	insideMargin: DpSize = DpSize(16.dp, 8.dp),
	allowDismiss: Boolean = true,
	showEdgeBlur: Boolean = true,
	useGlass: Boolean = true,
	content: @Composable () -> Unit,
) = UltraBottomSheet(
	show = show,
	onDismissRequest = onDismissRequest,
	modifier = modifier,
	title = title,
	startAction = startAction,
	endAction = endAction,
	insideMargin = insideMargin,
	allowDismiss = allowDismiss,
	showEdgeBlur = showEdgeBlur,
	useGlass = useGlass,
	content = content,
)

@Composable
fun UltraText(
	text: String,
	modifier: Modifier = Modifier,
	color: Color = Color.Unspecified,
	fontSize: TextUnit = TextUnit.Unspecified,
	fontStyle: FontStyle? = null,
	fontWeight: FontWeight? = null,
	fontFamily: FontFamily? = null,
	letterSpacing: TextUnit = TextUnit.Unspecified,
	textDecoration: TextDecoration? = null,
	textAlign: TextAlign? = null,
	lineHeight: TextUnit = TextUnit.Unspecified,
	overflow: TextOverflow = TextOverflow.Clip,
	softWrap: Boolean = true,
	maxLines: Int = Int.MAX_VALUE,
	minLines: Int = 1,
	onTextLayout: ((TextLayoutResult) -> Unit)? = null,
	style: TextStyle = COUITheme.textStyles.bodyL,
) = Text(
	text = text,
	modifier = modifier,
	color = color,
	fontSize = fontSize,
	fontStyle = fontStyle,
	fontWeight = fontWeight,
	fontFamily = fontFamily,
	letterSpacing = letterSpacing,
	textDecoration = textDecoration,
	textAlign = textAlign,
	lineHeight = lineHeight,
	overflow = overflow,
	softWrap = softWrap,
	maxLines = maxLines,
	minLines = minLines,
	onTextLayout = onTextLayout ?: {},
	style = style,
)

@Composable
fun UltraText(
	text: AnnotatedString,
	modifier: Modifier = Modifier,
	color: Color = Color.Unspecified,
	fontSize: TextUnit = TextUnit.Unspecified,
	fontStyle: FontStyle? = null,
	fontWeight: FontWeight? = null,
	fontFamily: FontFamily? = null,
	letterSpacing: TextUnit = TextUnit.Unspecified,
	textDecoration: TextDecoration? = null,
	textAlign: TextAlign? = null,
	lineHeight: TextUnit = TextUnit.Unspecified,
	overflow: TextOverflow = TextOverflow.Clip,
	softWrap: Boolean = true,
	maxLines: Int = Int.MAX_VALUE,
	minLines: Int = 1,
	inlineContent: Map<String, InlineTextContent> = emptyMap(),
	onTextLayout: ((TextLayoutResult) -> Unit)? = null,
	style: TextStyle = COUITheme.textStyles.bodyL,
) {
	if (inlineContent.isEmpty()) {
		Text(
			text = text,
			modifier = modifier,
			color = color,
			fontSize = fontSize,
			fontStyle = fontStyle,
			fontWeight = fontWeight,
			fontFamily = fontFamily,
			letterSpacing = letterSpacing,
			textDecoration = textDecoration,
			textAlign = textAlign,
			lineHeight = lineHeight,
			overflow = overflow,
			softWrap = softWrap,
			maxLines = maxLines,
			minLines = minLines,
			onTextLayout = onTextLayout ?: {},
			style = style,
		)
	} else {
		val textColor = color.takeOrElse { style.color.takeOrElse { LocalUltraContentColor.current } }
		BasicText(
			text = text,
			modifier = modifier,
			style = style.merge(
				TextStyle(
					color = textColor,
					fontSize = fontSize,
					fontWeight = fontWeight,
					textAlign = textAlign ?: TextAlign.Unspecified,
					lineHeight = lineHeight,
					fontFamily = fontFamily,
					textDecoration = textDecoration,
					fontStyle = fontStyle,
					letterSpacing = letterSpacing,
				)
			),
			onTextLayout = onTextLayout,
			overflow = overflow,
			softWrap = softWrap,
			maxLines = maxLines,
			minLines = minLines,
			inlineContent = inlineContent,
		)
	}
}

@Composable
fun UltraIcon(
	imageVector: ImageVector,
	contentDescription: String?,
	modifier: Modifier = Modifier,
	tint: Color = LocalUltraContentColor.current,
) = Icon(
	imageVector = imageVector,
	contentDescription = contentDescription,
	modifier = modifier,
	tint = tint,
)

@Composable
fun UltraIcon(
	painter: Painter,
	contentDescription: String?,
	modifier: Modifier = Modifier,
	tint: Color = LocalUltraContentColor.current,
) = Icon(
	painter = painter,
	contentDescription = contentDescription,
	modifier = modifier,
	tint = tint,
)

@Composable
fun UltraIconButton(
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	enabled: Boolean = true,
	holdDownState: Boolean = false,
	content: @Composable () -> Unit,
) = IconButton(
	onClick = onClick,
	modifier = modifier,
	enabled = enabled,
	holdDownState = holdDownState,
	content = content,
)

object UltraButtonDefaults {
	@Composable
	fun buttonColors(
		color: Color = COUITheme.colorScheme.secondaryButton,
		disabledColor: Color = COUITheme.colorScheme.disabledSecondaryButton,
		contentColor: Color = COUITheme.colorScheme.labelPrimary,
		disabledContentColor: Color = COUITheme.colorScheme.disabledOnSecondaryButton,
	): UltraButtonColors = UltraButtonColors(
		color = color,
		disabledColor = disabledColor,
		contentColor = contentColor,
		disabledContentColor = disabledContentColor,
	)

	@Composable
	fun buttonColorsPrimary(
		color: Color = COUITheme.colorScheme.primary,
		disabledColor: Color = COUITheme.colorScheme.disable,
		contentColor: Color = COUITheme.colorScheme.onPrimary,
		disabledContentColor: Color = COUITheme.colorScheme.disabledOnPrimaryButton,
	): UltraButtonColors = UltraButtonColors(
		color = color,
		disabledColor = disabledColor,
		contentColor = contentColor,
		disabledContentColor = disabledContentColor,
	)

	@Composable
	fun textButtonColors(
		color: Color = COUITheme.colorScheme.secondaryButton,
		disabledColor: Color = COUITheme.colorScheme.disabledSecondaryButton,
		textColor: Color = COUITheme.colorScheme.labelPrimary,
		disabledTextColor: Color = COUITheme.colorScheme.disabledOnSecondaryButton,
	): UltraTextButtonColors = UltraTextButtonColors(
		color = color,
		disabledColor = disabledColor,
		textColor = textColor,
		disabledTextColor = disabledTextColor,
	)

	@Composable
	fun textButtonColorsPrimary(
		color: Color = COUITheme.colorScheme.primary,
		disabledColor: Color = COUITheme.colorScheme.disable,
		textColor: Color = COUITheme.colorScheme.onPrimary,
		disabledTextColor: Color = COUITheme.colorScheme.disabledOnPrimaryButton,
	): UltraTextButtonColors = UltraTextButtonColors(
		color = color,
		disabledColor = disabledColor,
		textColor = textColor,
		disabledTextColor = disabledTextColor,
	)
}

@Composable
fun UltraButton(
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	enabled: Boolean = true,
	cornerRadius: Dp = ButtonDefaults.CornerRadius,
	minWidth: Dp = ButtonDefaults.MinWidth,
	minHeight: Dp = ButtonDefaults.MinHeight,
	colors: UltraButtonColors = UltraButtonDefaults.buttonColors(),
	insideMargin: PaddingValues = ButtonDefaults.InsideMargin,
	content: @Composable RowScope.() -> Unit,
) = Button(
	onClick = onClick,
	modifier = modifier,
	enabled = enabled,
	cornerRadius = cornerRadius,
	minWidth = minWidth,
	minHeight = minHeight,
	colors = ButtonDefaults.buttonColors(
		color = colors.color,
		disabledColor = colors.disabledColor,
		contentColor = colors.contentColor,
		disabledContentColor = colors.disabledContentColor,
	),
	insideMargin = insideMargin,
	content = content,
)

@Composable
fun UltraTextButton(
	text: String,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	enabled: Boolean = true,
	cornerRadius: Dp = ButtonDefaults.CornerRadius,
	minWidth: Dp = ButtonDefaults.MinWidth,
	minHeight: Dp = ButtonDefaults.MinHeight,
	colors: UltraTextButtonColors = UltraButtonDefaults.textButtonColors(),
	insideMargin: PaddingValues = ButtonDefaults.InsideMargin,
) = TextButton(
	text = text,
	onClick = onClick,
	modifier = modifier,
	enabled = enabled,
	cornerRadius = cornerRadius,
	minWidth = minWidth,
	minHeight = minHeight,
	colors = ButtonDefaults.textButtonColors(
		color = colors.color,
		disabledColor = colors.disabledColor,
		textColor = colors.textColor,
		disabledTextColor = colors.disabledTextColor,
	),
	insideMargin = insideMargin,
)

@Composable
fun UltraTextField(
	value: String,
	onValueChange: (String) -> Unit,
	modifier: Modifier = Modifier,
	cornerRadius: Dp = TextFieldDefaults.CornerRadius,
	label: String = "",
	useLabelAsPlaceholder: Boolean = false,
	enabled: Boolean = true,
	readOnly: Boolean = false,
	isError: Boolean = false,
	showClearButton: Boolean = false,
	textStyle: TextStyle = COUITheme.textStyles.bodyL,
	keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
	keyboardActions: KeyboardActions = KeyboardActions.Default,
	leadingIcon: @Composable (() -> Unit)? = null,
	trailingIcon: @Composable (() -> Unit)? = null,
	singleLine: Boolean = false,
	maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
	minLines: Int = 1,
	visualTransformation: VisualTransformation = VisualTransformation.None,
	onTextLayout: ((TextLayoutResult) -> Unit)? = null,
	interactionSource: MutableInteractionSource? = null,
	cursorBrush: Brush = SolidColor(COUITheme.colorScheme.primary),
) = TextField(
	value = value,
	onValueChange = onValueChange,
	modifier = modifier,
	cornerRadius = cornerRadius,
	label = label,
	useLabelAsPlaceholder = useLabelAsPlaceholder,
	enabled = enabled,
	readOnly = readOnly,
	isError = isError,
	showClearButton = showClearButton,
	textStyle = textStyle,
	keyboardOptions = keyboardOptions,
	keyboardActions = keyboardActions,
	leadingIcon = leadingIcon,
	trailingIcon = trailingIcon,
	singleLine = singleLine,
	maxLines = maxLines,
	minLines = minLines,
	visualTransformation = visualTransformation,
	onTextLayout = onTextLayout ?: {},
	interactionSource = interactionSource,
	cursorBrush = cursorBrush,
)

@Composable
fun UltraTextField(
	value: TextFieldValue,
	onValueChange: (TextFieldValue) -> Unit,
	modifier: Modifier = Modifier,
	cornerRadius: Dp = TextFieldDefaults.CornerRadius,
	label: String = "",
	useLabelAsPlaceholder: Boolean = false,
	enabled: Boolean = true,
	readOnly: Boolean = false,
	isError: Boolean = false,
	showClearButton: Boolean = false,
	textStyle: TextStyle = COUITheme.textStyles.bodyL,
	keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
	keyboardActions: KeyboardActions = KeyboardActions.Default,
	leadingIcon: @Composable (() -> Unit)? = null,
	trailingIcon: @Composable (() -> Unit)? = null,
	singleLine: Boolean = false,
	maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
	minLines: Int = 1,
	visualTransformation: VisualTransformation = VisualTransformation.None,
	onTextLayout: ((TextLayoutResult) -> Unit)? = null,
	interactionSource: MutableInteractionSource? = null,
	cursorBrush: Brush = SolidColor(COUITheme.colorScheme.primary),
) = TextField(
	value = value,
	onValueChange = onValueChange,
	modifier = modifier,
	cornerRadius = cornerRadius,
	label = label,
	useLabelAsPlaceholder = useLabelAsPlaceholder,
	enabled = enabled,
	readOnly = readOnly,
	isError = isError,
	showClearButton = showClearButton,
	textStyle = textStyle,
	keyboardOptions = keyboardOptions,
	keyboardActions = keyboardActions,
	leadingIcon = leadingIcon,
	trailingIcon = trailingIcon,
	singleLine = singleLine,
	maxLines = maxLines,
	minLines = minLines,
	visualTransformation = visualTransformation,
	onTextLayout = onTextLayout ?: {},
	interactionSource = interactionSource,
	cursorBrush = cursorBrush,
)

@Composable
fun UltraHorizontalDivider(
	modifier: Modifier = Modifier,
	thickness: Dp = 0.75.dp,
	color: Color = COUITheme.colorScheme.divider,
) = HorizontalDivider(
	modifier = modifier,
	thickness = thickness,
	color = color,
)

@Composable
fun UltraSmallTitle(
	text: String,
	modifier: Modifier = Modifier,
	textColor: Color = COUITheme.colorScheme.labelSecondary,
	insideMargin: PaddingValues = PaddingValues(28.dp, 8.dp),
) = SmallTitle(
	text = text,
	modifier = modifier,
	textColor = textColor,
	insideMargin = insideMargin,
)

@Composable
fun UltraSurface(
	modifier: Modifier = Modifier,
	shape: Shape = RectangleShape,
	color: Color = COUITheme.colorScheme.surface,
	contentColor: Color = COUITheme.colorScheme.labelPrimary,
	border: BorderStroke? = null,
	shadowElevation: Dp = 0.dp,
	content: @Composable () -> Unit,
) = Surface(
	modifier = modifier,
	shape = shape,
	color = color,
	contentColor = contentColor,
	border = border,
	shadowElevation = shadowElevation,
	content = content,
)

@Composable
fun UltraSurface(
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	enabled: Boolean = true,
	shape: Shape = RectangleShape,
	color: Color = COUITheme.colorScheme.surface,
	contentColor: Color = COUITheme.colorScheme.labelPrimary,
	border: BorderStroke? = null,
	shadowElevation: Dp = 0.dp,
	content: @Composable () -> Unit,
) = Surface(
	onClick = onClick,
	modifier = modifier,
	enabled = enabled,
	shape = shape,
	color = color,
	contentColor = contentColor,
	border = border,
	shadowElevation = shadowElevation,
	content = content,
)

object UltraCardDefaults {
	@Composable
	fun defaultColors(
		containerColor: Color = UltraTheme.colorScheme.cardBackground,
		contentColor: Color = UltraTheme.colorScheme.onSurface,
		pressedColor: Color = UltraTheme.colorScheme.surfaceContainerHighest,
	): UltraCardColors = UltraCardColors(
		containerColor = containerColor,
		contentColor = contentColor,
		pressedColor = pressedColor,
	)
}

@Composable
fun UltraCard(
	modifier: Modifier = Modifier,
	cornerRadius: Dp = CardDefaults.CornerRadius,
	insideMargin: PaddingValues = CardDefaults.InsideMargin,
	colors: UltraCardColors = UltraCardDefaults.defaultColors(),
	content: @Composable ColumnScope.() -> Unit,
) = Card(
	modifier = modifier,
	cornerRadius = cornerRadius,
	insideMargin = insideMargin,
	colors = CardDefaults.defaultColors(
		color = colors.containerColor,
		contentColor = colors.contentColor,
		pressedColor = colors.pressedColor,
	),
	content = content,
)

object UltraCheckboxDefaults {
	@Composable
	fun checkboxColors(
		checkedForegroundColor: Color = COUITheme.colorScheme.onPrimary,
		disabledCheckedForegroundColor: Color = COUITheme.colorScheme.disabledOnPrimaryButton,
		checkedBackgroundColor: Color = COUITheme.colorScheme.primary,
		uncheckedBackgroundColor: Color = COUITheme.colorScheme.secondaryContainer,
		disabledCheckedBackgroundColor: Color = COUITheme.colorScheme.disable,
		disabledUncheckedBackgroundColor: Color = COUITheme.colorScheme.disabledSecondaryVariant,
	): UltraCheckboxColors = UltraCheckboxColors(
		checkedForegroundColor = checkedForegroundColor,
		disabledCheckedForegroundColor = disabledCheckedForegroundColor,
		checkedBackgroundColor = checkedBackgroundColor,
		uncheckedBackgroundColor = uncheckedBackgroundColor,
		disabledCheckedBackgroundColor = disabledCheckedBackgroundColor,
		disabledUncheckedBackgroundColor = disabledUncheckedBackgroundColor,
	)
}

@Composable
fun UltraCheckbox(
	checked: Boolean,
	onCheckedChange: ((Boolean) -> Unit)?,
	modifier: Modifier = Modifier,
	colors: UltraCheckboxColors = UltraCheckboxDefaults.checkboxColors(),
	enabled: Boolean = true,
) = Checkbox(
	state = if (checked) ToggleableState.On else ToggleableState.Off,
	onClick = { onCheckedChange?.invoke(!checked) },
	modifier = modifier,
	colors = CheckboxDefaults.checkboxColors(
		checkedForegroundColor = colors.checkedForegroundColor,
		disabledCheckedForegroundColor = colors.disabledCheckedForegroundColor,
		checkedBackgroundColor = colors.checkedBackgroundColor,
		uncheckedBackgroundColor = colors.uncheckedBackgroundColor,
		disabledCheckedBackgroundColor = colors.disabledCheckedBackgroundColor,
		disabledUncheckedBackgroundColor = colors.disabledUncheckedBackgroundColor,
	),
	enabled = enabled,
)

@Composable
fun UltraSlider(
	value: Float,
	onValueChange: (Float) -> Unit,
	modifier: Modifier = Modifier,
	enabled: Boolean = true,
	valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
	steps: Int = 0,
	onValueChangeFinished: (() -> Unit)? = null,
) = Slider(
	value = value,
	onValueChange = onValueChange,
	modifier = modifier,
	enabled = enabled,
	valueRange = valueRange,
	steps = steps,
	onValueChangeFinished = onValueChangeFinished,
)

object UltraProgressIndicatorDefaults {
	@Composable
	fun progressIndicatorColors(
		foregroundColor: Color = COUITheme.colorScheme.primary,
		disabledForegroundColor: Color = COUITheme.colorScheme.disable,
		backgroundColor: Color = COUITheme.colorScheme.secondaryContainer,
		disabledBackgroundColor: Color = COUITheme.colorScheme.disabledSecondaryVariant,
	): UltraProgressIndicatorColors = UltraProgressIndicatorColors(
		foregroundColor = foregroundColor,
		disabledForegroundColor = disabledForegroundColor,
		backgroundColor = backgroundColor,
		disabledBackgroundColor = disabledBackgroundColor,
	)
}

@Composable
fun UltraLinearProgressIndicator(
	progress: Float? = null,
	modifier: Modifier = Modifier,
	enabled: Boolean = true,
	colors: UltraProgressIndicatorColors = UltraProgressIndicatorDefaults.progressIndicatorColors(),
) = LinearProgressIndicator(
	modifier = modifier,
	progress = progress,
	enabled = enabled,
	colors = ProgressIndicatorDefaults.progressIndicatorColors(
		foregroundColor = colors.foregroundColor,
		disabledForegroundColor = colors.disabledForegroundColor,
		backgroundColor = colors.backgroundColor,
		disabledBackgroundColor = colors.disabledBackgroundColor,
	),
)

@Composable
fun UltraInfiniteProgressIndicator(
	modifier: Modifier = Modifier,
	color: Color = COUITheme.colorScheme.primary,
	size: Dp = ProgressIndicatorDefaults.DefaultInfiniteProgressIndicatorSize,
	strokeWidth: Dp = ProgressIndicatorDefaults.DefaultInfiniteProgressIndicatorStrokeWidth,
) = InfiniteProgressIndicator(
	modifier = modifier,
	color = color,
	size = size,
	strokeWidth = strokeWidth,
)

@Composable
fun UltraColorPicker(
	color: Color,
	onColorChanged: (Color) -> Unit,
	modifier: Modifier = Modifier,
	showPreview: Boolean = true,
) = ColorPicker(
	color = color,
	onColorChanged = onColorChanged,
	modifier = modifier,
	showPreview = showPreview,
)

@Composable
fun UltraPreferenceCategory(
	title: String,
	modifier: Modifier = Modifier,
) = PreferenceCategory(
	title = title,
	modifier = modifier,
)

@Composable
fun UltraBasicComponent(
	modifier: Modifier = Modifier,
	title: String? = null,
	summary: String? = null,
	startAction: @Composable (() -> Unit)? = null,
	endActions: @Composable RowScope.() -> Unit = {},
	bottomAction: (@Composable () -> Unit)? = null,
	insideMargin: PaddingValues = BasicComponentDefaults.InsideMargin,
	onClick: (() -> Unit)? = null,
	holdDownState: Boolean = false,
	enabled: Boolean = true,
) = BasicComponent(
	modifier = modifier,
	title = title,
	summary = summary,
	startAction = startAction,
	endActions = endActions,
	bottomAction = bottomAction,
	insideMargin = insideMargin,
	onClick = onClick,
	holdDownState = holdDownState,
	enabled = enabled,
)

@Composable
fun UltraPreferenceRow(
	title: String,
	modifier: Modifier = Modifier,
	summary: String? = null,
	startAction: @Composable (() -> Unit)? = null,
	endActions: @Composable RowScope.() -> Unit = {},
	onClick: (() -> Unit)? = null,
	enabled: Boolean = true,
) = UltraBasicComponent(
	modifier = modifier,
	title = title,
	summary = summary,
	startAction = startAction,
	endActions = endActions,
	onClick = onClick,
	enabled = enabled,
)

@Composable
fun UltraArrowPreference(
	title: String,
	modifier: Modifier = Modifier,
	summary: String? = null,
	startAction: @Composable (() -> Unit)? = null,
	endActions: @Composable RowScope.() -> Unit = {},
	insideMargin: PaddingValues = BasicComponentDefaults.InsideMargin,
	onClick: (() -> Unit)? = null,
	holdDownState: Boolean = false,
	enabled: Boolean = true,
) = ArrowPreference(
	title = title,
	modifier = modifier,
	summary = summary,
	startAction = startAction,
	endActions = endActions,
	insideMargin = insideMargin,
	onClick = onClick,
	holdDownState = holdDownState,
	enabled = enabled,
)

@Composable
fun UltraCheckboxPreference(
	title: String,
	checked: Boolean,
	onCheckedChange: (Boolean) -> Unit,
	modifier: Modifier = Modifier,
	summary: String? = null,
	startAction: @Composable (() -> Unit)? = null,
	endActions: @Composable RowScope.() -> Unit = {},
	insideMargin: PaddingValues = BasicComponentDefaults.InsideMargin,
	holdDownState: Boolean = false,
	enabled: Boolean = true,
) = CheckboxPreference(
	title = title,
	checked = checked,
	onCheckedChange = onCheckedChange,
	modifier = modifier,
	summary = summary,
	startAction = startAction,
	endActions = endActions,
	insideMargin = insideMargin,
	holdDownState = holdDownState,
	enabled = enabled,
)

@Composable
fun UltraCouiSliderPreference(
	value: Float,
	onValueChange: (Float) -> Unit,
	modifier: Modifier = Modifier,
	title: String? = null,
	summary: String? = null,
	valueText: String? = null,
	startAction: @Composable (() -> Unit)? = null,
	enabled: Boolean = true,
	valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
	steps: Int = 0,
	onValueChangeFinished: (() -> Unit)? = null,
) = SliderPreference(
	value = value,
	onValueChange = onValueChange,
	modifier = modifier,
	title = title,
	summary = summary,
	valueText = valueText,
	startAction = startAction,
	enabled = enabled,
	valueRange = valueRange,
	steps = steps,
	onValueChangeFinished = onValueChangeFinished,
)
