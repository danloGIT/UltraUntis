plugins {
	alias(libs.plugins.ultrauntis.android.feature)
	alias(libs.plugins.ultrauntis.android.library.compose)
}

android {
	namespace = "com.sapuseven.untis.feature.notifications"
}

dependencies {
	implementation(projects.core.data)
	implementation(projects.core.domain)
	lintChecks(projects.core.lint)
}
