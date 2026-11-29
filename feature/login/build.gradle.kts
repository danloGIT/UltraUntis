plugins {
	alias(libs.plugins.ultrauntis.android.feature)
	alias(libs.plugins.ultrauntis.android.flavors)
	alias(libs.plugins.ultrauntis.android.library.compose)
}

android {
	namespace = "com.sapuseven.untis.feature.login"
}

dependencies {
	implementation(projects.core.domain)
	implementation(projects.core.datastore)
	implementation(libs.accompanist.permissions)
	implementation(libs.zxing)

	gmsImplementation(libs.gms.code.scanner)
}
