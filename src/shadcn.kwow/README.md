# WowUI.Kotlin.Shadcn

Compose the 78 native shadcn component groups in [kWoW](https://github.com/IceCream-QAQ/kWoW). The default style is Nova with the Neutral palette.

Add `WowUI.Kotlin.Shadcn` and `WowUI.Kotlin.Hosting` to a `net11.0` executable using `DotKt.Sdk/0.9.44`. The binding brings in `WowUI.Shadcn`, `WowUI.Kotlin` and DotKt.Stdlib.

```sh
dotnet package add WowUI.Kotlin.Hosting --version 0.1.0-preview.2
dotnet package add WowUI.Kotlin.Shadcn --version 0.1.0-preview.2
```

```kotlin
import shadcn.kwow.Switch
import shadcn.kwow.Card
import shadcn.kwow.shadTheme
import shadcn.kwow.shadcn
import wowui.kotlin.*
import wowui.kotlin.hosting.*

class Preferences : View() {
    var dark by state(false)

    override fun body() = ui {
        Card(title = "Appearance") {
            Switch(::dark, label = "Dark mode")
        }
    }
}

fun main(args: Array<String>) {
    val page = Preferences()
    application(args) {
        builder.shadcn { shadTheme(dark = page.dark).WithRadius(8f) }
        window("Preferences") {
            size(400, 220)
            content { page }
        }
    }
}
```

Save the example as `Main.kt` and run `dotnet run`. Toggle the switch to change the window theme. To check mounting without a window, run `dotnet run -- --headless`.

See the [component index](https://github.com/IceCream-QAQ/kWoW/blob/master/docs/shadcn-components.md) and the [theme and binding guide](https://github.com/IceCream-QAQ/kWoW/blob/master/docs/shadcn.md).
