# WowUI.Kotlin.Hosting

Run [kWoW](https://github.com/IceCream-QAQ/kWoW) views in one or more native desktop windows, or exercise them in a headless test session.

Reference `WowUI.Kotlin.Hosting` in a `net11.0` executable using `DotKt.Sdk/0.9.44`. It brings in `WowUI.Kotlin` and WowUI.Desktop 0.2.1. Compiling Kotlin requires the .NET 11 SDK, .NET 10 runtime (10.0.12 or a later patch) and Java 21+.

```sh
dotnet package add WowUI.Kotlin.Hosting --version 0.1.0-preview.2
```

```kotlin
import wowui.kotlin.*
import wowui.kotlin.hosting.*

fun main(args: Array<String>) {
    application(args) {
        window("kWoW") {
            size(360, 200)
            content { view { Text("Ready").padding(24) } }
        }
    }
}
```

Run `dotnet run -- --headless` for a three-frame smoke test. The default renderer is WowUI.Gpu. Call `impeller()` in the application block to select Impeller.

See the [desktop examples](https://github.com/IceCream-QAQ/kWoW/blob/master/docs/guide.md).
