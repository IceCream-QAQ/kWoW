# kWoW

A declarative Kotlin DSL for [WowUI](https://github.com/joesdu/wow-ui) on .NET 11, inspired by [kAwA](https://github.com/IceCream-QAQ/kAwA). DotKt builds the Kotlin sources into .NET assemblies. WowUI owns the retained nodes, signal graph, layout and rendering.

Kotlin projects use [DotKt.Sdk 0.9.44](https://github.com/tmyt/dotkt/releases/tag/v0.9.44) and WowUI 0.2.1 from NuGet.org. Rebuild Kotlin libraries and their consumers together when upgrading. Compiling Kotlin requires Java 21+, the .NET 11 SDK and the .NET 10 runtime (10.0.12 or later patch). NuGet supplies `DotKt.Stdlib` transitively. The compiler toolchain stays in the build environment.

| NuGet package | Import | Features |
| --- | --- | --- |
| WowUI.Kotlin | `wowui.kotlin.*` | Views, signals, bindings, layout, input, slots and keyed lists |
| WowUI.Kotlin.Hosting | `wowui.kotlin.hosting.*` | Desktop applications, windows and headless sessions |
| WowUI.Kotlin.AntDesign | `wowui.kotlin.antdesign.*` | All 102 public WowComponent types in WowUI.AntDesign 0.2.1, including forms, tables, overlays and hosts |
| WowUI.Kotlin.Icons | `wowui.kotlin.icons.*` | Lucide descriptors and name lookup |
| WowUI.Kotlin.Localization | `wowui.kotlin.localization.*` | Reactive messages and locale fallback |
| WowUI.Kotlin.Router | `wowui.kotlin.router.*` | Routes, links and outlets |
| WowUI.Shadcn | C# `using shadcn;` | 78 native WowUI controls with Lucide icons, eight styles and 24 color themes. Independent of Kotlin and Ant Design |
| WowUI.Kotlin.Shadcn | `shadcn.kwow.*` | Kotlin bindings for 78 groups, named slots, value models, keyboard and pointer events |

With the core and hosting packages installed, create `Main.kt` in a DotKt executable project.

```kotlin
import wowui.kotlin.*
import wowui.kotlin.hosting.*

class Counter : View() {
    private var count by state(0)

    override fun body() = ui {
        VStack(spacing = 16) {
            Text { "Clicks: $count" }.font(Font.title).bold()
            Button("Add one") { count++ }.height(40)
                .foregroundColor(Color.white).background(Color.blue).cornerRadius(8)
        }.padding(24).fillWidth()
    }
}

fun main(args: Array<String>) {
    application(args) {
        window("kWoW") {
            size(320, 160)
            content { Counter() }
        }
    }
}
```

Run with `dotnet run` or use `dotnet run -- --headless` for a three-frame smoke test. When embedding in a custom host, call `arena.enableKotlinLayouts()` before mounting views that use grid, overlay stacks, scrolling, viewport units or extended layout properties.

The desktop DSL defaults to WowUI.Gpu on all platforms, including macOS. Use `gpu { ... }` to configure it or `impeller { ... }` to select Impeller in the application block.

For shadcn, reference `WowUI.Kotlin.Shadcn` and call `builder.shadcn()` inside `application`. Import components such as `shadcn.kwow.Card` and `shadcn.kwow.Button` directly. Use `import wowui.kotlin.Button as CoreButton` to use both buttons in one file. Recompile previous core consumers after the move from a member to an extension. The default is Nova with Neutral colors. Use `builder.shadcn { shadTheme(ShadStyle.Mira, ShadColor.Blue, dark = dark) }` to observe a dark mode signal. C# applications can reference only `WowUI.Shadcn` and use `using shadcn;` with `builder.UseShadcn()`. The API follows the [Vue component catalog](https://shadcn.icecreamqaq.com/components/) conventions for named slots and values. The 78 groups cover native use cases, with platform-specific differences for browser widgets, uploads, forms and tables. The native package includes the upstream MIT notice for the adapted [shadcn/ui](https://github.com/shadcn-ui/ui) styles and palettes.

For Ant Design, reference `WowUI.Kotlin.AntDesign`, import `wowui.kotlin.antdesign.*` and call `builder.antDesign()` inside `application`. This registers the native design system and connects overlays to the active window. Use `AntSlider(::level)` with a Float property delegated to `state`, or `AntProgress { level }` to track changes. The typed nodes expose `Configure`, `Bind`, `Ref` and slot APIs. The package includes a small CLR adapter for nullable date and time range callbacks.

The core package supplies a build target for DotKt 0.9.44 that skips Kotlin metadata projection for Sdcb.SimdCodecs 2.1.0. The CLR compile and runtime dependencies remain intact.
