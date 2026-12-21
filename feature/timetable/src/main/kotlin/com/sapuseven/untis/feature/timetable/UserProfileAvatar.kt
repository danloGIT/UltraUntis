package com.sapuseven.untis.feature.timetable

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.ultraGlowGradientSurface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun UserProfileAvatar(
	displayName: String,
	imageUrl: String?,
	isDemoMode: Boolean,
	isDark: Boolean,
	modifier: Modifier = Modifier,
	size: Dp = 34.dp,
	fontSize: TextUnit = 13.sp,
	selected: Boolean = false,
	contentDescription: String? = displayName,
) {
	val context = LocalContext.current
	val resolvedUrl = if (isDemoMode) null else imageUrl?.takeIf { it.isNotBlank() }
	val avatarPainter = resolvedUrl?.let { url ->
		val request = remember(context, url) {
			ImageRequest.Builder(context)
				.data(url)
				.crossfade(true)
				.build()
		}
		rememberAsyncImagePainter(
			model = request,
			contentScale = ContentScale.Crop,
		)
	}
	val showPhoto = avatarPainter?.state is AsyncImagePainter.State.Success
	val initial = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "U"

	Box(
		contentAlignment = Alignment.Center,
		modifier = modifier
			.size(size)
			.clip(CircleShape)
			.background(
				if (selected) MiuixTheme.colorScheme.primary
				else UltraPalette.raised(isDark).copy(alpha = 0.72f)
			)
			.ultraGlowGradientSurface(
				shape = CircleShape,
				isPrimary = selected,
				hasStarkContrast = selected,
				isDark = isDark,
				intensity = 0.75f,
			)
	) {
		if (!showPhoto) {
			Text(
				text = initial,
				fontSize = fontSize,
				fontWeight = FontWeight.SemiBold,
				color = if (selected) MiuixTheme.colorScheme.onPrimary else UltraPalette.textPrimary(isDark),
			)
		}
		if (avatarPainter != null) {
			Image(
				painter = avatarPainter,
				contentDescription = contentDescription,
				contentScale = ContentScale.Crop,
				modifier = Modifier.fillMaxSize(),
			)
		}
	}
}
