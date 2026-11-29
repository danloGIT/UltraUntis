package com.sapuseven.untis.core.ui.locale

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.core.content.edit
import java.util.Locale

data class SupportedLanguage(
	val tag: String,
	val nativeLabel: String,
)

object AppLocaleManager {
	private const val PREFS_NAME = "ultrauntis_locale"
	private const val KEY_LANGUAGE_TAG = "app_language_tag"

	val supportedLanguages = listOf(
		SupportedLanguage("de", "Deutsch"),
		SupportedLanguage("en", "English"),
		SupportedLanguage("fr", "Français"),
		SupportedLanguage("es", "Español"),
		SupportedLanguage("nl", "Nederlands"),
		SupportedLanguage("pl", "Polski"),
		SupportedLanguage("tr", "Türkçe"),
		SupportedLanguage("uk", "Українська"),
	)

	fun getCurrentLanguageTag(context: Context): String {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
			val localeManager = context.getSystemService(LocaleManager::class.java)
			val first = localeManager?.applicationLocales?.takeIf { !it.isEmpty }?.get(0)
			if (first != null) {
				val tag = first.toLanguageTag()
				return if (tag.startsWith("ru", ignoreCase = true)) "" else tag
			}
		}
		val stored = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
			.getString(KEY_LANGUAGE_TAG, "")
			.orEmpty()
		return if (stored.startsWith("ru", ignoreCase = true)) "" else stored
	}

	fun applyLanguage(context: Context, tag: String) {
		context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
			putString(KEY_LANGUAGE_TAG, tag)
		}
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
			val localeManager = context.getSystemService(LocaleManager::class.java)
			localeManager?.applicationLocales = if (tag.isBlank()) {
				LocaleList.getEmptyLocaleList()
			} else {
				LocaleList.forLanguageTags(tag)
			}
		} else {
			findActivity(context)?.recreate()
		}
	}

	fun wrapContext(base: Context): Context {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
		val tag = base.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
			.getString(KEY_LANGUAGE_TAG, "")
			.orEmpty()
		if (tag.isBlank() || tag.startsWith("ru", ignoreCase = true)) return base
		val locale = Locale.forLanguageTag(tag)
		Locale.setDefault(locale)
		val config = Configuration(base.resources.configuration)
		config.setLocale(locale)
		config.setLocales(LocaleList(locale))
		return base.createConfigurationContext(config)
	}

	private fun findActivity(context: Context): Activity? {
		var current: Context? = context
		while (current is ContextWrapper) {
			if (current is Activity) return current
			current = current.baseContext
		}
		return null
	}
}
