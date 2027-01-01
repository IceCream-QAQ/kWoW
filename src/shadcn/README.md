# shadcn for WowUI

`WowUI.Shadcn` provides 78 native WowUI component groups with a C# API and a Kotlin implementation for .NET 11. The [kWoW](https://github.com/IceCream-QAQ/kWoW) library ships eight styles and 24 color palettes. Nova and Neutral are selected by default.

## C# quick start

Add `WowUI.Shadcn` to a standard `Microsoft.NET.Sdk` project targeting `net11.0`. NuGet resolves WowUI.Hosting, WowUI.Lucide.Icons and DotKt.Stdlib. The Kotlin component implementations run on the CLR. C# consumers do not need Java, the DotKt compiler or the kWoW DSL.

```sh
dotnet package add WowUI.Shadcn --version 0.1.0-preview.2
```

Replace `Program.cs` with the following code and run `dotnet run`. The switch is mounted in memory. Its callback prints `True` after the click.

```csharp
using System;
using WowUI.Core;
using shadcn;

var arena = new NodeArena();
using var toggle = new Switch
{
    Label = "Notifications",
    Theme = ShadTheme.Companion.Light.WithRadius(8f),
    CheckedChanged = enabled => Console.WriteLine(enabled)
};
var node = toggle.Mount(arena, NodeId.None);
arena.DispatchEvent(node, EventKind.Click);
if (!toggle.Checked) throw new InvalidOperationException();
toggle.Unmount(arena);
```

For desktop applications, register the design system with `ShadHosting.INSTANCE.UseShadcn(builder)`. Access the default theme through `ShadTheme.Companion.Light` or create one with `ShadTheme.Companion.Create(ShadStyle.Vega, ShadColor.Blue, false, ShadColor.Neutral)`. Use `WithColor`, `WithRadius` and `WithCharts` to derive custom themes.

The controls are exported directly by Kotlin in `shadcn.dll`. Version `0.1.0-preview.2` changes the CLR API from `0.1.0-preview.1`. Rebuild consuming applications and keep the bundled `shadcn.interop.dll` with the main assembly. The date callbacks and panel size reader use named CLR delegates so that C# retains nullable value types.

The optional `WowUI.Kotlin.Shadcn` package adds the Kotlin DSL and the kWoW core library.

The package includes the MIT notice for the adapted [shadcn/ui](https://github.com/shadcn-ui/ui) styles and palettes.
