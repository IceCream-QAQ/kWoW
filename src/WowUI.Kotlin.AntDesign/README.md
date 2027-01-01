# WowUI.Kotlin.AntDesign

Use 102 native Ant Design desktop controls in [kWoW](https://github.com/IceCream-QAQ/kWoW), including date pickers, tables, form inputs, notifications and overlays.

Reference `WowUI.Kotlin.AntDesign` in a `net11.0` project using `DotKt.Sdk/0.9.44`. For desktop windows also reference `WowUI.Kotlin.Hosting` and call `builder.antDesign()` in the application block.

```sh
dotnet package add WowUI.Kotlin.AntDesign --version 0.1.0-preview.2
```

```kotlin
import wowui.kotlin.*
import wowui.kotlin.antdesign.*

class DownloadPanel : View() {
    private var percent by state(0f)
    override fun body() = ui {
        VStack(spacing = 12) {
            AntProgress { percent }
            AntButton("Finish") { percent = 100f }
        }
    }
}
```

The package includes the CLR adapter for nullable date and time ranges. See the [control catalog](https://github.com/IceCream-QAQ/kWoW/blob/master/docs/ant-design.md).
