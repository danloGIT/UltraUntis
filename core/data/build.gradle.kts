plugins {
	alias(libs.plugins.ultrauntis.android.library)
	alias(libs.plugins.ultrauntis.hilt)
	id("kotlinx-serialization")
}

android {
	namespace = "com.sapuseven.untis.core.data"
	testOptions {
		unitTests {
			isIncludeAndroidResources = true
		}
	}
}

dependencies {
	api(projects.core.model)
	implementation(projects.core.api)
	implementation(projects.core.domain)
	implementation(projects.core.database)
	implementation(projects.core.datastore)

	implementation(libs.andrew0000.cache)
	implementation(libs.kotlinx.serialization.cbor)
	implementation(libs.kotlinx.serialization.json)
	implementation(libs.ktor.client.auth)
	implementation(libs.ktor.client.cio)
	implementation(libs.ktor.client.core)
	implementation(libs.ktor.client.content.negotiation)
	implementation(libs.ktor.serialization)

	testImplementation(libs.kotlinx.coroutines.test)
	testImplementation(libs.ktor.client.mock)
}
