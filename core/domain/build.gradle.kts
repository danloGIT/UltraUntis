
plugins {
	alias(libs.plugins.ultrauntis.android.library)
	id("com.google.devtools.ksp")
}

android {
	namespace = "com.sapuseven.untis.core.domain"
}

dependencies {
	api(projects.core.model)
	api(projects.core.datastore)

	implementation(libs.kotlinx.coroutines)
	implementation(libs.javax.inject)
}
