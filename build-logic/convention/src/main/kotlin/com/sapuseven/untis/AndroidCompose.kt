package com.sapuseven.untis

import com.android.build.api.dsl.CommonExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.jetbrains.kotlin.compose.compiler.gradle.ComposeCompilerGradlePluginExtension

internal fun Project.configureAndroidCompose(
	commonExtension: CommonExtension,
) {
	commonExtension.apply {
		buildFeatures.apply {
			buildConfig = true
			compose = true
		}

		dependencies {
			val bom = libs.findLibrary("androidx-compose-bom").get()
			"implementation"(platform(bom))
			"androidTestImplementation"(platform(bom))
			"implementation"(libs.findLibrary("androidx-compose-ui-tooling-preview").get())
			"debugImplementation"(libs.findLibrary("androidx-compose-ui-tooling").get())
		}

		testOptions.apply {
			unitTests.apply {
				// For Robolectric
				isIncludeAndroidResources = true
			}
		}
	}

	extensions.configure<ComposeCompilerGradlePluginExtension> {
		stabilityConfigurationFiles.add(
			rootProject.layout.projectDirectory.file("compose-stability.conf")
		)
	}
}
