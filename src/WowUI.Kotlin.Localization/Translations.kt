package wowui.kotlin.localization

import WowUI.Core.LocalizationFormatter
import WowUI.Hosting.WowLocalizationOptions
import WowUI.Hosting.WowLocalizationService
import WowUI.Reactive.ReactiveScheduler
import wowui.kotlin.UiScope

@DslMarker
annotation class CatalogDsl

@CatalogDsl
class Catalog internal constructor(private val options: WowLocalizationOptions) {
    fun language(tag: String, entries: Messages.() -> Unit) {
        Messages(tag, options).entries()
    }

    fun json(catalog: String) {
        options.AddJsonCatalog(catalog)
    }
}

@CatalogDsl
class Messages internal constructor(private val tag: String, private val options: WowLocalizationOptions) {
    operator fun set(key: String, value: String) {
        options.AddString(tag, key, value)
    }
}

/** Separate catalogs can coexist in the same component tree. */
class Translations(val native: WowLocalizationService) {
    var language: String
        get() = native.Culture
        set(value) { native.SetCulture(value, null) }

    operator fun get(key: String): String = native.GetString(key)

    fun format(key: String, name: String, value: String) = native.Format(key, name, value)

    fun plural(key: String, count: Int) = LocalizationFormatter.FormatPlural(this[key], count.toLong())
}

fun translations(initial: String, fallback: String = initial, content: Catalog.() -> Unit): Translations {
    val options = WowLocalizationOptions()
    options.DefaultCulture = initial
    options.FallbackCulture = fallback
    Catalog(options).content()
    return Translations(WowLocalizationService(options, ReactiveScheduler.Current))
}

fun UiScope.LocalizedText(messages: Translations, key: String) = Text { messages[key] }
