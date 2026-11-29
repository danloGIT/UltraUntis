import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
	`kotlin-dsl`
	//alias(libs.plugins.android.lint)
}

group = "com.sapuseven.untis.buildlogic"

// Configure the build-logic plugins to target JDK 17
// This matches the JDK used to build the project, and is not related to what is running on device.
java {
	sourceCompatibility = JavaVersion.VERSION_17
	targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
	compilerOptions {
		jvmTarget = JvmTarget.JVM_17
		freeCompilerArgs.add("-Xskip-metadata-version-check")
	}
}

dependencies {
	compileOnly(libs.plugin.android)
//	compileOnly(libs.android.tools.common)
	compileOnly(libs.plugin.compose)
	compileOnly(libs.plugin.kotlin)
	compileOnly(libs.plugin.ksp)
	compileOnly(libs.plugin.room)
	compileOnly(libs.plugin.sentry)
//	implementation(libs.truth)
//	lintChecks(libs.androidx.lint.gradle)
}

tasks {
	validatePlugins {
		enableStricterValidation = true
		failOnWarning = true
	}
}

gradlePlugin {
	plugins {
		register("androidApplication") {
			id = libs.plugins.ultrauntis.android.application.asProvider().get().pluginId
			implementationClass = "AndroidApplicationConventionPlugin"
		}
		register("androidApplicationCompose") {
			id = libs.plugins.ultrauntis.android.application.compose.get().pluginId
			implementationClass = "AndroidApplicationComposeConventionPlugin"
		}
		register("androidApplicationSentry") {
			id = libs.plugins.ultrauntis.android.application.sentry.get().pluginId
			implementationClass = "AndroidApplicationSentryConventionPlugin"
		}
//		register("androidApplicationJacoco") {
//			id = libs.plugins.ultrauntis.android.application.jacoco.get().pluginId
//			implementationClass = "AndroidApplicationJacocoConventionPlugin"
//		}
		register("androidFeature") {
			id = libs.plugins.ultrauntis.android.feature.get().pluginId
			implementationClass = "AndroidFeatureConventionPlugin"
		}
		register("androidLibrary") {
			id = libs.plugins.ultrauntis.android.library.asProvider().get().pluginId
			implementationClass = "AndroidLibraryConventionPlugin"
		}
		register("androidLibraryCompose") {
			id = libs.plugins.ultrauntis.android.library.compose.get().pluginId
			implementationClass = "AndroidLibraryComposeConventionPlugin"
		}
//		register("androidLibraryJacoco") {
//			id = libs.plugins.ultrauntis.android.library.jacoco.get().pluginId
//			implementationClass = "AndroidLibraryJacocoConventionPlugin"
//		}
//		register("androidTest") {
//			id = libs.plugins.ultrauntis.android.test.get().pluginId
//			implementationClass = "AndroidTestConventionPlugin"
//		}
		register("hilt") {
			id = libs.plugins.ultrauntis.hilt.get().pluginId
			implementationClass = "HiltConventionPlugin"
		}
		register("androidRoom") {
			id = libs.plugins.ultrauntis.android.room.get().pluginId
			implementationClass = "AndroidRoomConventionPlugin"
		}
		register("androidFlavors") {
			id = libs.plugins.ultrauntis.android.flavors.get().pluginId
			implementationClass = "AndroidFlavorsConventionPlugin"
		}
		register("androidLint") {
			id = libs.plugins.ultrauntis.android.lint.get().pluginId
			implementationClass = "AndroidLintConventionPlugin"
		}
		register("jvmLibrary") {
			id = libs.plugins.ultrauntis.jvm.library.get().pluginId
			implementationClass = "JvmLibraryConventionPlugin"
		}
	}
}
