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
	implementation(libs.androidx.work)
	implementation(libs.androidx.hilt.work)
	ksp(libs.androidx.hilt.compiler)
	lintChecks(projects.core.lint)

	testImplementation(libs.kotlinx.coroutines.test)
	testImplementation(libs.mock)
}
