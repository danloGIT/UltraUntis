plugins {
	alias(libs.plugins.betteruntis.android.library)
	alias(libs.plugins.betteruntis.android.library.compose)
	//alias(libs.plugins.betteruntis.hilt)
}

android {
	namespace = "com.sapuseven.untis.core.ui"
}

dependencies {
	implementation(projects.core.datastore)
	implementation(projects.core.model)
	implementation(projects.materialColorUtils)

	api(libs.sapuseven.protostore)
	api(libs.miuix.ui)
	api(libs.miuix.preference)
	api(libs.miuix.glass.icons)
	api(libs.miuix.squircle)
	api(libs.miuix.icons)
	api(libs.androidx.compose.material.icons)
	api(libs.material)

	implementation(libs.accompanist.flowlayout)
	implementation(libs.androidx.activity.compose)
	implementation(libs.androidx.compose.ui)
}
