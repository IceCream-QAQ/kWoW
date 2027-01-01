# WowUI.Kotlin.Icons

Display Lucide icons in [kWoW](https://github.com/IceCream-QAQ/kWoW) views by name or typed icon data. The icon catalog and vector rendering come from WowUI.Lucide.Icons.

Reference `WowUI.Kotlin.Icons` in a `net11.0` project using `DotKt.Sdk/0.9.44`.

```sh
dotnet package add WowUI.Kotlin.Icons --version 0.1.0-preview.2
```

```kotlin
import wowui.kotlin.*
import wowui.kotlin.icons.*

fun UiScope.BoatLabel() {
    HStack(spacing = 8) {
        Icon("sailboat", 20, Color.blue)
        Text("Harbor")
    }
}
```

Use `Icons.find(name)` for optional lookups, `Icons.names` to inspect available names or `Icon({ name })` for a reactive binding. See the [icon guide](https://github.com/IceCream-QAQ/kWoW/blob/master/docs/guide.md).
