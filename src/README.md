# kWoW

A declarative Kotlin DSL for [WowUI](https://github.com/joesdu/wow-ui) on .NET 11, inspired by [kAwA](https://github.com/IceCream-QAQ/kAwA). DotKt builds the Kotlin sources into .NET assemblies. WowUI owns the retained nodes, signal graph, layout and rendering.

Kotlin projects use [DotKt.Sdk 0.9.44](https://github.com/tmyt/dotkt/releases/tag/v0.9.44) and WowUI 0.2.1 from NuGet.org. Rebuild Kotlin libraries and their consumers together when upgrading. Compiling Kotlin requires Java 21+, the .NET 11 SDK and the .NET 10 runtime (10.0.12 or later patch). NuGet supplies `DotKt.Stdlib` transitively. The compiler toolchain stays in the build environment.

## Install from NuGet.org

The eight packages below are available as `0.1.0-preview.1` for `net11.0`. Select **Include prerelease** in your IDE or specify the version on the command line. See the [installation guide](../docs/nuget.md) for all eight commands and examples.

| NuGet package | Import | Features |
| --- | --- | --- |
| [WowUI.Kotlin](https://www.nuget.org/packages/WowUI.Kotlin/0.1.0-preview.1) | `wowui.kotlin.*` | Views, signals, bindings, layout, input, slots and keyed lists |
| [WowUI.Kotlin.Hosting](https://www.nuget.org/packages/WowUI.Kotlin.Hosting/0.1.0-preview.1) | `wowui.kotlin.hosting.*` | Desktop applications, windows and headless sessions |
| [WowUI.Kotlin.AntDesign](https://www.nuget.org/packages/WowUI.Kotlin.AntDesign/0.1.0-preview.1) | `wowui.kotlin.antdesign.*` | All 102 public WowComponent types in WowUI.AntDesign 0.2.1, including forms, tables, overlays and hosts |
| [WowUI.Kotlin.Icons](https://www.nuget.org/packages/WowUI.Kotlin.Icons/0.1.0-preview.1) | `wowui.kotlin.icons.*` | Lucide descriptors and name lookup |
| [WowUI.Kotlin.Localization](https://www.nuget.org/packages/WowUI.Kotlin.Localization/0.1.0-preview.1) | `wowui.kotlin.localization.*` | Reactive messages and locale fallback |
| [WowUI.Kotlin.Router](https://www.nuget.org/packages/WowUI.Kotlin.Router/0.1.0-preview.1) | `wowui.kotlin.router.*` | Routes, links and outlets |
| [WowUI.Shadcn](https://www.nuget.org/packages/WowUI.Shadcn/0.1.0-preview.1) | C# `using shadcn;` | 78 native WowUI controls with Lucide icons, eight styles and 24 color themes. Independent of the kWoW DSL and Ant Design |
| [WowUI.Kotlin.Shadcn](https://www.nuget.org/packages/WowUI.Kotlin.Shadcn/0.1.0-preview.1) | `shadcn.kwow.*` | Kotlin bindings for 78 groups, named slots, value models, keyboard and pointer events |

## C# with native shadcn controls

In a standard .NET 11 console project, run `dotnet package add WowUI.Shadcn --version 0.1.0-preview.1`. Replace `Program.cs` with this example and run `dotnet run`. It prints `True` after a click.

```csharp
using System;
using WowUI.Core;
using shadcn;

var arena = new NodeArena();
using var toggle = new Switch { Label = "Notifications" };
var node = toggle.Mount(arena, NodeId.None);
arena.DispatchEvent(node, EventKind.Click);
Console.WriteLine(toggle.Checked);
toggle.Unmount(arena);
```

The published `0.1.0-preview.1` native package has no DotKt dependency. The source tree now exports all 78 [Kotlin components](shadcn/Kotlin) directly from `shadcn.dll`. Rebuild applications and check the [C# migration notes](../docs/shadcn.md#组件实现与兼容性) when switching from the published preview. Local builds of `WowUI.Shadcn` now pull in `DotKt.Stdlib` 0.9.44 automatically. To access [Kotlin binding types from C#](../docs/nuget.md#c-调用-kotlin-绑定), reference `WowUI.Kotlin.Shadcn`. Both C# projects build with `Microsoft.NET.Sdk` without Java or the Kotlin compiler.

## Kotlin desktop application

Create `CounterApp.csproj` in an empty directory. Hosting brings in the core DSL.

```xml
<Project Sdk="DotKt.Sdk/0.9.44">
  <PropertyGroup>
    <OutputType>Exe</OutputType>
    <TargetFramework>net11.0</TargetFramework>
  </PropertyGroup>
  <ItemGroup>
    <PackageReference Include="WowUI.Kotlin.Hosting" Version="[0.1.0-preview.1]" />
  </ItemGroup>
</Project>
```

Save this code as `Main.kt` next to the project file.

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
