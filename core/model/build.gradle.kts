plugins {
	alias(libs.plugins.ultrauntis.jvm.library)
	id("kotlinx-serialization")
}

dependencies {
	implementation(libs.kotlinx.serialization.json)
	api(libs.kotlinx.datetime)
}
