# shadcn for WowUI

`WowUI.Shadcn` is the native C# component library from [kWoW](https://github.com/IceCream-QAQ/kWoW). It provides 78 WowUI component groups for .NET 11, with eight styles and 24 color palettes. Nova and Neutral are selected by default.

## C# quick start

Add `WowUI.Shadcn` to a standard `Microsoft.NET.Sdk` project targeting `net11.0`. NuGet resolves WowUI.Hosting and WowUI.Lucide.Icons. No Kotlin runtime, DotKt build tools or Java installation is required.

This example mounts a switch in memory and dispatches a click.

```csharp
using System;
using WowUI.Core;
using shadcn;

var arena = new NodeArena();
using var toggle = new Switch { Label = "Notifications" };
var node = toggle.Mount(arena, NodeId.None);
arena.DispatchEvent(node, EventKind.Click);
Console.WriteLine(toggle.Checked);
if (!toggle.Checked) throw new InvalidOperationException();
toggle.Unmount(arena);
```

For desktop applications, register the design system with `builder.UseShadcn()`. To supply your own theme, call `builder.UseShadcn(() => ShadTheme.Create(ShadStyle.Vega, ShadColor.Blue))`.

The optional `WowUI.Kotlin.Shadcn` package adds the Kotlin DSL, the kWoW core library and DotKt.Stdlib.

The package includes the MIT notice for the adapted [shadcn/ui](https://github.com/shadcn-ui/ui) styles and palettes.
