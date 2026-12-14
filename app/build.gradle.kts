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

val appVersionName = "1.0.6"
val defaultVersionCode = 31_010_006 // 31_000_000 + major * 10_000 + minor * 100 + patch (strictly > legacy epoch-minute codes)

android {
	namespace = "com.sapuseven.untis"

	defaultConfig {
		applicationId = "org.kardani.ultrauntis"
		applicationIdSuffix = ".coui"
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

listOf(
	"assembleGmsRelease" to Triple("gms", "release", "UltraUntis-v$appVersionName-gms.apk"),
	"assembleFossRelease" to Triple("foss", "release", "UltraUntis-v$appVersionName-foss.apk"),
	"assembleGmsDebug" to Triple("gms", "debug", "UltraUntis-v$appVersionName-gms-debug.apk"),
	"assembleFossDebug" to Triple("foss", "debug", "UltraUntis-v$appVersionName-foss-debug.apk"),
).forEach { (taskName, info) ->
	val (flavor, buildType, targetName) = info
	tasks.matching { it.name == taskName }.configureEach {
		doLast {
			val outDir = layout.buildDirectory.dir("outputs/apk/$flavor/$buildType").get().asFile
			val srcApk = outDir.listFiles()?.firstOrNull {
				it.extension == "apk" && !it.name.startsWith("UltraUntis-v")
			} ?: outDir.listFiles()?.firstOrNull { it.extension == "apk" }
			if (srcApk != null && srcApk.name != targetName) {
				srcApk.copyTo(File(outDir, targetName), overwrite = true)
			}
		}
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
	implementation(libs.androidx.compose.foundation)
	implementation(libs.androidx.core.splashscreen)
	implementation(libs.androidx.hilt.navigation.compose)
	implementation(libs.androidx.hilt.work)
	implementation(libs.androidx.lifecycle)
	implementation(libs.androidx.navigation.compose)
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
