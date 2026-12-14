plugins {
	alias(libs.plugins.ultrauntis.android.library)
	alias(libs.plugins.ultrauntis.android.library.compose)
}

android {
	namespace = "com.sapuseven.untis.core.ui"
}

dependencies {
	implementation(projects.core.datastore)
	implementation(projects.core.model)
	implementation(projects.materialColorUtils)

	api(libs.sapuseven.protostore)
	implementation(libs.coui.ui)
	implementation(libs.coui.preference)
	implementation(libs.coui.icons)
	implementation(libs.coui.blur)
	implementation(libs.coui.squircle)
	api(libs.androidx.compose.foundation)
	api(libs.androidx.compose.material.icons)
	api(libs.material)

	implementation(libs.accompanist.flowlayout)
	implementation(libs.androidx.activity.compose)
	api(libs.androidx.compose.ui)
}
