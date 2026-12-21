plugins {
	alias(libs.plugins.ultrauntis.android.feature)
	alias(libs.plugins.ultrauntis.android.library.compose)
}

android {
	namespace = "com.sapuseven.untis.feature.infocenter"
}

dependencies {
	implementation(projects.core.domain)
	implementation(projects.feature.roomfinder)
	implementation(libs.coil)
	lintChecks(projects.core.lint)
}
