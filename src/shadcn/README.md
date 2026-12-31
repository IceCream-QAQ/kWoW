# shadcn for WowUI

`evil-kt.shadcn` provides 78 native WowUI component groups for .NET 11. It includes eight styles and 24 color palettes, with Nova and Neutral selected by default.

## C# quick start

Add `evil-kt.shadcn` to a standard `Microsoft.NET.Sdk` project targeting `net11.0`. NuGet resolves WowUI.Hosting and WowUI.Lucide.Icons. No Kotlin runtime, DotKt build tools or Java installation is required.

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
toggle.Unmount(arena);
```

For desktop applications, register the design system with `builder.UseShadcn()`. To supply your own theme, call `builder.UseShadcn(() => ShadTheme.Create(ShadStyle.Vega, ShadColor.Blue))`.

The optional `evil-kt.shadcn.kwow` package adds the Kotlin DSL, the kWoW core library and DotKt.Stdlib.

The package includes the MIT notice for the adapted [shadcn/ui](https://github.com/shadcn-ui/ui) styles and palettes.
