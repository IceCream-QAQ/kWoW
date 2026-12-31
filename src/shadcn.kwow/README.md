# WowUI.Kotlin.Shadcn

Compose the 78 native shadcn component groups in [kWoW](https://github.com/IceCream-QAQ/kWoW). The default style is Nova with the Neutral palette.

Add `WowUI.Kotlin.Shadcn` and `WowUI.Kotlin.Hosting` to a `net11.0` executable using `DotKt.Sdk/0.9.44`. The binding brings in `WowUI.Shadcn`, `WowUI.Kotlin` and DotKt.Stdlib.

```kotlin
import shadcn.kwow.Button
import shadcn.kwow.Card
import shadcn.kwow.shadcn
import wowui.kotlin.*
import wowui.kotlin.hosting.*

fun main(args: Array<String>) {
    application(args) {
        builder.shadcn()
        window("Preferences") {
            size(400, 220)
            content {
                view {
                    Card(title = "Notifications") {
                        Button("Save") { println("Saved") }
                    }
                }
            }
        }
    }
}
```

Use explicit imports for names such as `Button` that also exist in the core DSL. See the [component index](https://github.com/IceCream-QAQ/kWoW/blob/master/docs/shadcn-components.md) and the [theme and binding guide](https://github.com/IceCream-QAQ/kWoW/blob/master/docs/shadcn.md).
