import com.google.devtools.ksp.gradle.KspAATask
import org.gradle.internal.extensions.stdlib.capitalized
import org.gradle.kotlin.dsl.named

plugins {
	alias(libs.plugins.betteruntis.android.library)
	alias(libs.plugins.betteruntis.hilt)
	alias(libs.plugins.protobuf)
	id("kotlinx-serialization")
}

android {
	namespace = "com.sapuseven.untis.core.datastore"

	defaultConfig {
		consumerProguardFiles("consumer-proguard-rules.pro")
	}
}

protobuf {
	protoc {
		artifact = libs.protobuf.protoc.get().toString()
	}

	generateProtoTasks {
		all().configureEach {
			builtins {
				register("kotlin") {
					option("lite")
				}
				register("java") {
					option("lite")
				}
			}
		}
	}

	androidComponents {
		onVariants(selector().all()) { variant ->
			afterEvaluate {
				val capName = variant.name.capitalized()
				val generateProtoTask = tasks.named("generate${capName}Proto")
				tasks.named<KspAATask>("ksp${capName}Kotlin") {
					dependsOn(generateProtoTask)
					kspConfig.javaSourceRoots.from(generateProtoTask.map { it.outputs.files })
					kspConfig.sourceRoots.from(generateProtoTask.map { it.outputs.files })
				}
			}
		}
	}
}

dependencies {
	implementation(libs.kotlinx.serialization.json)

	api(libs.androidx.datastore)
	api(libs.protobuf.kotlin.lite)
	api(libs.sapuseven.protostore)
	api(projects.core.model)
	/*
	api(projects.core.datastoreProto)

	implementation(projects.core.common)*/
}
