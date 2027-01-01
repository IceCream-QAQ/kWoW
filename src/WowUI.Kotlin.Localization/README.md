# WowUI.Kotlin.Localization

Use reactive language changes, fallbacks, named parameters and plural forms in [kWoW](https://github.com/IceCream-QAQ/kWoW) views.

Reference `WowUI.Kotlin.Localization` in a `net11.0` project using `DotKt.Sdk/0.9.44`.

```sh
dotnet package add WowUI.Kotlin.Localization --version 0.1.0-preview.2
```

```kotlin
import wowui.kotlin.*
import wowui.kotlin.localization.*

fun UiScope.WelcomeMessage() {
    val messages = translations("en", fallback = "en") {
        language("en") { this["hello"] = "Welcome" }
        language("zh") { this["hello"] = "欢迎" }
    }
    LocalizedText(messages, "hello")
    Button("中文") { messages.language = "zh" }
}
```

Call `messages.format("welcome", "name", userName)` for named parameters or `messages.plural("items", count)` for plural forms. See the [localization guide](https://github.com/IceCream-QAQ/kWoW/blob/master/docs/guide.md).
