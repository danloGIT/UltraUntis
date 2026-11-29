
import com.android.build.api.dsl.LibraryExtension
import com.sapuseven.untis.configureKotlinAndroid
import com.sapuseven.untis.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class AndroidLibraryConventionPlugin : Plugin<Project> {
	override fun apply(target: Project) {
		with(target) {
			apply(plugin = "com.android.library")
			apply(plugin = "org.jetbrains.kotlin.android")
			apply(plugin = "betteruntis.android.lint")

			extensions.configure<LibraryExtension> {
				configureKotlinAndroid(this)
				defaultConfig.minSdk = 24
				testOptions.targetSdk = 36
				defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
				testOptions.animationsDisabled = true
				//configureFlavors(this)
				//configureGradleManagedDevices(this)
				// The resource prefix is derived from the module name,
				// so resources inside ":core:module1" must be prefixed with "core_module1_"
				resourcePrefix =
					path.split("""\W""".toRegex()).drop(1).distinct().joinToString(separator = "_")
						.lowercase() + "_"
			}
			/*extensions.configure<LibraryAndroidComponentsExtension> {
				configurePrintApksTask(this)
				disableUnnecessaryAndroidTests(target)
			}*/
			dependencies {
				"testImplementation"(libs.findLibrary("kotlin.test").get())
				"testImplementation"(libs.findLibrary("junit.jupiter.params").get())
				"androidTestImplementation"(libs.findLibrary("kotlin.test").get())

				//"implementation"(libs.findLibrary("androidx.tracing.ktx").get())
			}
		}
	}
}
