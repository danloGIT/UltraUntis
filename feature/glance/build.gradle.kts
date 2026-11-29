plugins {
	alias(libs.plugins.ultrauntis.android.feature)
	alias(libs.plugins.ultrauntis.android.library.compose)
}

android {
	namespace = "com.sapuseven.untis.glance"
}

dependencies {
	implementation(libs.androidx.glance)
	implementation(libs.androidx.glance.material3)

	implementation(projects.core.database)
	implementation(projects.core.ui)
	implementation(projects.materialColorUtils)
}