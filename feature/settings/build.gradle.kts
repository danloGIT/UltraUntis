plugins {
	alias(libs.plugins.ultrauntis.android.feature)
	alias(libs.plugins.ultrauntis.android.library.compose)
}

android {
	namespace = "com.sapuseven.untis.feature.settings"
}

dependencies {
	implementation(projects.core.domain)
	implementation(libs.accompanist.permissions)
	implementation(libs.coil)
	implementation(libs.fornewid.material.motion.compose.core)
	implementation(libs.kotlinx.serialization.json)
	implementation(libs.mikepenz.aboutlibraries.core)
	lintChecks(projects.core.lint)
}
