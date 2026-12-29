import java.io.FileInputStream
import java.util.Properties

plugins {
	alias(libs.plugins.ultrauntis.android.application)
	alias(libs.plugins.ultrauntis.android.application.compose)
	alias(libs.plugins.ultrauntis.android.flavors)
	alias(libs.plugins.ultrauntis.hilt)

	alias(libs.plugins.mikepenz.aboutlibraries)
	alias(libs.plugins.mannodermaus.android.junit5)
	alias(libs.plugins.kotlin.parcelize)
	alias(libs.plugins.kotlin.serialization)
}

fun computeVersionCode(versionName: String): Int {
	val parts = versionName.trim().removePrefix("v").split("-", limit = 2)
	val semver = parts[0].split(".")
	val major = semver.getOrNull(0)?.toIntOrNull() ?: 0
	val minor = semver.getOrNull(1)?.toIntOrNull() ?: 0
	val patch = semver.getOrNull(2)?.toIntOrNull() ?: 0
	val preSlot = if (parts.size < 2 || parts[1].isBlank()) {
		99 // Stable release always outranks all pre-releases of the same major.minor.patch
	} else {
		val pre = parts[1].lowercase()
		val num = Regex("\\d+").find(pre)?.value?.toIntOrNull() ?: 0
		when {
			pre.startsWith("alpha") -> 10 + num.coerceIn(0, 19)
			pre.startsWith("beta") || pre.startsWith("pre") -> 30 + num.coerceIn(0, 29)
			pre.startsWith("rc") -> 60 + num.coerceIn(0, 29)
			else -> 5
		}
	}
	// Strictly > legacy 31_010_007 (v1.0.7-pre.1): 310_000_000 + M*1_000_000 + mm*10_000 + pp*100 + rr
	return 310_000_000 + major * 1_000_000 + minor * 10_000 + patch * 100 + preSlot
}

val appVersionName = "1.0.8"
val defaultVersionCode = computeVersionCode(appVersionName) // 311_000_899

android {
	namespace = "com.sapuseven.untis"

	defaultConfig {
		applicationId = "org.kardani.ultrauntis"
		versionCode = providers.gradleProperty("versionCode").map(String::toInt).getOrElse(defaultVersionCode)
		versionName = appVersionName

		testInstrumentationRunner = "com.sapuseven.untis.HiltTestRunner"
	}

	signingConfigs {
		val propertiesFile = file("signing.properties")

		val signingProperties = Properties()
		if (propertiesFile.exists()) {
			signingProperties.load(FileInputStream(propertiesFile))
		}

		if (file("UltraUntis.jks").exists()) {
			create("release") {
				storeFile = file("UltraUntis.jks")
				storePassword = signingProperties["keystorePassword"] as String? ?: System.getenv("KEYSTORE_PASSWORD")
				keyAlias = "release"
				keyPassword = signingProperties["keyReleasePassword"] as String? ?: System.getenv("KEY_RELEASE_PASSWORD")
			}

			getByName("debug") {
				storeFile = file("UltraUntis.jks")
				storePassword = signingProperties["keystorePassword"] as String? ?: System.getenv("KEYSTORE_PASSWORD")
				keyAlias = "debug"
				keyPassword = signingProperties["keyDebugPassword"] as String? ?: System.getenv("KEY_DEBUG_PASSWORD")
			}
		}
	}

	buildTypes {
		debug {
			applicationIdSuffix = ".debug"
			versionNameSuffix = "-DEBUG"

			if (file("UltraUntis.jks").exists()) {
				signingConfig = signingConfigs.getByName("debug")
			}
		}

		release {
			isMinifyEnabled = true
			isShrinkResources = true
			proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")

			signingConfig = if (file("UltraUntis.jks").exists()) {
				signingConfigs.getByName("release")
			} else {
				signingConfigs.getByName("debug")
			}
		}
	}

	packaging {
		resources.excludes.add("META-INF/gradle/incremental.annotation.processors")
	}

	lint {
		disable += listOf("MissingTranslation", "ExtraTranslation", "ResourceName", "MissingDefaultResource")
	}
}

aboutLibraries {
	collect.includePlatform = false
	library.duplicationMode = com.mikepenz.aboutlibraries.plugin.DuplicateMode.MERGE
}

dependencies {
	//implementation(projects.feature.glance)
	implementation(projects.feature.automute)
	implementation(projects.feature.infocenter)
	implementation(projects.feature.login)
	implementation(projects.feature.notifications)
	implementation(projects.feature.roomfinder)
	implementation(projects.feature.settings)
	implementation(projects.feature.timetable)

	implementation(projects.core.api)
	implementation(projects.core.data)
	implementation(projects.core.database)
	implementation(projects.core.datastore)
	implementation(projects.core.domain)
	implementation(projects.core.ui)

	implementation(libs.androidx.activity.compose)
	implementation(libs.androidx.core.splashscreen)
	implementation(libs.androidx.hilt.navigation.compose)
	implementation(libs.androidx.hilt.work)
	implementation(libs.androidx.lifecycle)
	implementation(libs.androidx.navigation.compose)
	implementation(libs.androidx.profileinstaller)
	implementation(libs.androidx.work)
	implementation(libs.material)
	implementation(libs.coil)
	implementation(libs.kotlinx.serialization.json)

	ksp(libs.hilt.compiler)
	ksp(libs.androidx.hilt.compiler)

	kspTest(libs.hilt.compiler)

	// TODO: Move to feature module
	implementation(libs.mikepenz.aboutlibraries.core)

	// TODO: Move to relevant modules
	implementation(libs.ktor.client.cio)
	implementation(libs.ktor.client.content.negotiation)
	implementation(libs.ktor.serialization)

	// TODO: Move to relevant modules
	implementation(libs.andrew0000.cache)

	testImplementation(libs.kotlin.test)
	testImplementation(libs.junit)
	testImplementation(libs.junit.jupiter.api)
	testRuntimeOnly(libs.junit.jupiter.engine)
	testRuntimeOnly(libs.junit.vintage.engine)
	testImplementation(libs.kotlinx.coroutines.test)
	testImplementation(libs.ktor.client.mock)
	testImplementation(libs.mock)
}
