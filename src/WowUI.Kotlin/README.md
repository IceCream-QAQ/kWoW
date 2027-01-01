# WowUI.Kotlin

Build reactive [WowUI](https://github.com/joesdu/wow-ui) views with the core [kWoW](https://github.com/IceCream-QAQ/kWoW) DSL. Views expose native nodes, typed bindings, named slots, keyed lists and flex or grid layouts.

Reference `WowUI.Kotlin` in a `net11.0` project using `DotKt.Sdk/0.9.44`. Desktop projects can reference `WowUI.Kotlin.Hosting` to bring in this package transitively.

```sh
dotnet package add WowUI.Kotlin --version 0.1.0-preview.2
```

```kotlin
import wowui.kotlin.*

class ClickCounter : View() {
    private var count by state(0)

    override fun body() = ui {
        VStack(spacing = 12) {
            Text { "Clicks: $count" }
            Button("Add one") { count++ }
        }.padding(16)
    }
}
```

When using a custom host, call `arena.enableKotlinLayouts()` before mounting views with extended layouts. The desktop host handles this automatically.

See the [development guide](https://github.com/IceCream-QAQ/kWoW/blob/master/docs/guide.md). DotKt 0.9.44 skips the Kotlin metadata projection of Sdcb.SimdCodecs 2.1.0 through the included build target. Runtime image decoding remains available.
