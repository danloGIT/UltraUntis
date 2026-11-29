package com.sapuseven.untis

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.ApplicationProductFlavor
import com.android.build.api.dsl.CommonExtension
import com.android.build.api.dsl.LibraryExtension
import com.android.build.api.dsl.ProductFlavor


@Suppress("EnumEntryName")
enum class FlavorDimension {
	dependencies
}

@Suppress("EnumEntryName")
enum class Flavor(val dimension: FlavorDimension, val isDefault: Boolean? = false) {
	gms(FlavorDimension.dependencies, isDefault = true),
	foss(FlavorDimension.dependencies),
}

fun configureFlavors(
	commonExtension: CommonExtension,
	flavorConfigurationBlock: ProductFlavor.(flavor: Flavor) -> Unit = {},
) {
	commonExtension.apply {
		FlavorDimension.values().forEach { flavorDimension ->
			flavorDimensions += flavorDimension.name
		}

		when (this) {
			is ApplicationExtension -> {
				productFlavors {
					Flavor.values().forEach { flavor ->
						register(flavor.name) {
							dimension = flavor.dimension.name
							flavorConfigurationBlock(this, flavor)
							if (flavor.isDefault != null) {
								isDefault = flavor.isDefault
							}
						}
					}
				}
			}

			is LibraryExtension -> {
				productFlavors {
					Flavor.values().forEach { flavor ->
						register(flavor.name) {
							dimension = flavor.dimension.name
							flavorConfigurationBlock(this, flavor)
						}
					}
				}
			}
		}
	}
}
