# 从 NuGet.org 安装 kWoW

[项目首页](../README.md) · [开发指南](guide.md) · [shadcn 组件](shadcn.md) · [Ant Design 控件](ant-design.md)

kWoW 的 8 个包已在 NuGet.org 公开发布，版本为 **`0.1.0-preview.2`**，目标框架为 `net11.0`，使用 WowUI 0.2.1。可以直接在自己的项目里安装，无需克隆仓库。使用 IDE 的包管理器时请勾选「包括预发行版」。

| 想做什么 | 直接引用 | 构建环境 |
| --- | --- | --- |
| [C# 使用原生控件](#c-使用原生控件) | `WowUI.Shadcn` | .NET 11 SDK |
| [C# 调用 Kotlin 绑定](#c-调用-kotlin-绑定) | `WowUI.Kotlin.Shadcn` | .NET 11 SDK |
| [Kotlin 桌面应用](#kotlin-桌面应用) | `WowUI.Kotlin.Hosting`，使用 shadcn 时再加 `WowUI.Kotlin.Shadcn` | .NET 11 SDK、.NET 10 运行时（10.0.12 或更新的 10.0 补丁）、Java 21+ |

## 按需安装

在 `.csproj` 所在目录运行所需的 [`dotnet package add` 命令](https://learn.microsoft.com/zh-cn/dotnet/core/tools/dotnet-package-add)。新项目可以先跟着下面的 C# 或 Kotlin 示例运行，再按需添加可选模块。

| 包和用途 | 安装命令 |
| --- | --- |
| [WowUI.Kotlin](https://www.nuget.org/packages/WowUI.Kotlin/0.1.0-preview.2) · 核心 DSL、状态与布局 | `dotnet package add WowUI.Kotlin --version 0.1.0-preview.2` |
| [WowUI.Kotlin.Hosting](https://www.nuget.org/packages/WowUI.Kotlin.Hosting/0.1.0-preview.2) · 桌面窗口与无窗口测试 | `dotnet package add WowUI.Kotlin.Hosting --version 0.1.0-preview.2` |
| [WowUI.Shadcn](https://www.nuget.org/packages/WowUI.Shadcn/0.1.0-preview.2) · C# 原生控件 | `dotnet package add WowUI.Shadcn --version 0.1.0-preview.2` |
| [WowUI.Kotlin.Shadcn](https://www.nuget.org/packages/WowUI.Kotlin.Shadcn/0.1.0-preview.2) · shadcn 的 Kotlin 绑定 | `dotnet package add WowUI.Kotlin.Shadcn --version 0.1.0-preview.2` |
| [WowUI.Kotlin.AntDesign](https://www.nuget.org/packages/WowUI.Kotlin.AntDesign/0.1.0-preview.2) · [Ant Design](guide.md#ant-design) | `dotnet package add WowUI.Kotlin.AntDesign --version 0.1.0-preview.2` |
| [WowUI.Kotlin.Icons](https://www.nuget.org/packages/WowUI.Kotlin.Icons/0.1.0-preview.2) · [Lucide 图标](guide.md#图标) | `dotnet package add WowUI.Kotlin.Icons --version 0.1.0-preview.2` |
| [WowUI.Kotlin.Router](https://www.nuget.org/packages/WowUI.Kotlin.Router/0.1.0-preview.2) · [路由与导航](guide.md#路由) | `dotnet package add WowUI.Kotlin.Router --version 0.1.0-preview.2` |
| [WowUI.Kotlin.Localization](https://www.nuget.org/packages/WowUI.Kotlin.Localization/0.1.0-preview.2) · [本地化](guide.md#本地化) | `dotnet package add WowUI.Kotlin.Localization --version 0.1.0-preview.2` |

`WowUI.Kotlin.Hosting` 会引入 `WowUI.Kotlin`。`WowUI.Kotlin.Shadcn` 会引入 `WowUI.Kotlin` 和 `WowUI.Shadcn`。因此，使用全部模块的 Kotlin 桌面应用只需直接引用 Hosting、Shadcn 绑定、AntDesign、Icons、Router 和 Localization 六个包。建议这批包使用相同版本。

## C# 使用原生控件

在空目录创建标准控制台项目。这个示例在内存里挂载按钮并派发一次点击，适合在没有桌面的机器上试用。

```sh
dotnet new console -n NativeButton -f net11.0
cd NativeButton
dotnet package add WowUI.Shadcn --version 0.1.0-preview.2
```

用以下内容替换 `Program.cs`，运行 `dotnet run`，应输出 `已保存`。

```csharp
using System;
using WowUI.Core;
using shadcn;

var arena = new NodeArena();
using var save = new Button
{
    Text = "保存",
    Theme = ShadTheme.Companion.Light.WithRadius(8f),
    OnClick = () => Console.WriteLine("已保存")
};
var node = save.Mount(arena, NodeId.None);
arena.DispatchEvent(node, EventKind.Click);
save.Unmount(arena);
```

`WowUI.Shadcn` 0.1.0-preview.2 由 Kotlin 直接导出控件。包内包含 `shadcn.dll` 和 `shadcn.interop.dll`，NuGet 会自动引入 `DotKt.Stdlib` 0.9.44。标准 C# 项目使用 `Microsoft.NET.Sdk`，无需 Java、Kotlin 编译器或 kWoW DSL。

已有 WowUI 桌面宿主的应用可调用 `ShadHosting.INSTANCE.UseShadcn(builder)` 注册默认主题。从 `0.1.0-preview.1` 升级时，请[调整主题和回调写法](shadcn.md#组件实现与兼容性)，并重新编译应用和依赖这些控件的类库。

## C# 调用 Kotlin 绑定

以下示例在独立的标准 C# 项目中使用 `shadcn.kwow` 的 `ProgressScope`。只需安装绑定包，它会自动引入 `WowUI.Shadcn` 和 `WowUI.Kotlin`。

```sh
dotnet new console -n BindingDemo -f net11.0
cd BindingDemo
dotnet package add WowUI.Kotlin.Shadcn --version 0.1.0-preview.2
```

将 `Program.cs` 替换为以下内容。运行 `dotnet run`，Kotlin 计算属性 `percent` 将给出 `25%`。

```csharp
using System;
using shadcn;
using shadcn.kwow;

var progress = new ProgressScope(3f, 12f, Variant.Default);
Console.WriteLine($"{progress.percent}%");
```

## Kotlin 桌面应用

在新的空目录中创建 `Reminder.csproj` 和 `Main.kt`。DotKt 使用 `.csproj` 管理 .NET 依赖，应用代码写在 `.kt` 文件中。下面的项目直接指定 `DotKt.Sdk/0.9.44`，无需额外的 `global.json`。

**`Reminder.csproj`**

```xml
<Project Sdk="DotKt.Sdk/0.9.44">
  <PropertyGroup>
    <OutputType>Exe</OutputType>
    <TargetFramework>net11.0</TargetFramework>
  </PropertyGroup>
  <ItemGroup>
    <PackageReference Include="WowUI.Kotlin.Hosting" Version="[0.1.0-preview.2]" />
    <PackageReference Include="WowUI.Kotlin.Shadcn" Version="[0.1.0-preview.2]" />
  </ItemGroup>
</Project>
```

**`Main.kt`**

```kotlin
import shadcn.kwow.Button
import shadcn.kwow.Card
import shadcn.kwow.Switch
import shadcn.kwow.shadcn
import wowui.kotlin.*
import wowui.kotlin.hosting.*

class Reminder : View() {
    private var enabled by state(true)

    override fun body() = ui {
        VStack(spacing = 12) {
            Card(title = "通知偏好") {
                Switch(::enabled, label = "接收提醒")
                Text { if (enabled) "提醒已开启" else "提醒已关闭" }
            }
            Button("恢复默认") { enabled = true }
        }.padding(16)
    }
}

fun main(args: Array<String>) {
    application(args) {
        builder.shadcn()
        window("提醒设置") {
            size(360, 240)
            content { Reminder() }
        }
    }
}
```

运行 `dotnet run` 打开窗口。关闭开关后，文字会变为「提醒已关闭」。点击「恢复默认」会同步更新开关和文字。`builder.shadcn()` 使用 Nova 风格和 Neutral 中性灰。显式导入 `shadcn.kwow.Button` 可以在同时导入 `wowui.kotlin.*` 时选用 shadcn 按钮。

在无图形桌面的环境运行 `dotnet run -- --headless`，程序会在三帧后自动退出。要验证事件和状态，可用 [`headless` 测试会话](guide.md#桌面与测试)。

## 确认包来源

可以在项目目录中运行以下命令，查看启用的包源和实际解析出的传递依赖。

```sh
dotnet nuget list source
dotnet package list --include-transitive
```

如果此前用过本地开发包，请检查项目和上级目录的 `NuGet.Config`。确认已启用 `https://api.nuget.org/v3/index.json`。如果配置了 `packageSourceMapping`，请确保 `WowUI.Kotlin`、`WowUI.Kotlin.*` 和 `WowUI.Shadcn` 没有被限定到本地包源。新项目可以参考仓库的 [NuGet.Config](../NuGet.Config)。本地开发版本 `0.1.0-dev` 的配置见[本地打包与使用](../README.md#本地打包与使用)。
