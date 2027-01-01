# kWoW

用 Kotlin 写 [WowUI](https://github.com/joesdu/wow-ui) 桌面应用。C# 项目也可以独立使用原生 shadcn 控件。

**[从 NuGet.org 安装 0.1.0-preview.2](docs/nuget.md)** · [C# 快速开始](#c-快速开始) · [Kotlin 计数器](#写一个计数器) · [8 个包](#模块) · [运行源码示例](#运行示例)

kWoW 沿用 [kAwA](https://github.com/IceCream-QAQ/kAwA) 的声明式写法。`View` 定义组件，`ui` 组合原生节点，`state` 和 `computed` 分别使用 WowUI 的 `Signal` 和 `Computed`。界面与事件处理用 Kotlin 编写，[DotKt](https://github.com/tmyt/dotkt) 将它们编译为 .NET 程序集，WowUI 负责布局、输入和绘制。

## shadcn

[78 组组件](docs/shadcn-components.md)覆盖 [@icecreamqaq/shadcn 0.7.1 的组件目录](https://shadcn.icecreamqaq.com/components/)。每组都提供 [WowUI 原生控件](src/shadcn)和 [Kotlin DSL](src/shadcn.kwow)。运行 `dotnet run --project tools/Build -- run shadcn --route=/components` 打开 10 页交互图鉴。右上角可切换 8 种风格和 24 套配色，默认使用 **Nova + Neutral（中性灰）**。

| [组件图鉴](samples/ShadcnGallery.kt) | [表格与图表](docs/shadcn-components.md#表格与图表) |
| :--- | :--- |
| ![shadcn 基础与排版组件图鉴](docs/gallery/shadcn-components.png) | ![深色模式下的柱状图、可排序表格与实时筛选](docs/gallery/shadcn-tables.png) |

| [活动邀请](samples/ShadcnDemo.kt) | [风格与配色](docs/shadcn.md#主题) |
| :--- | :--- |
| ![Nova 和中性灰的活动邀请编辑器](docs/gallery/shadcn.png) | ![深色模式下的 8 种风格和 24 套配色](docs/gallery/shadcn-themes.png) |

原生包可以直接用于 C# 项目。组件 API 参考 [@icecreamqaq/shadcn](https://shadcn.icecreamqaq.com/guide/component-api.html)，通过简单属性和同名插槽提供内容。样式和配色参考 [shadcn/ui 官方注册表](https://github.com/shadcn-ui/ui/tree/00d00f6a6c64c5854dcfa5be1351d9f00c57383c/apps/v4/registry)。[接入示例](docs/shadcn.md) · [桌面版差异](docs/shadcn-components.md#桌面实现的约定) · [覆盖与交互检查](tests/ShadcnGalleryChecks.kt)

[成员核对表](docs/shadcn-api.md)逐组列出 2,889 个属性、事件和插槽的支持情况。[341 项组件专属差异复核](docs/shadcn-341.md)可按原始成员名查找桌面端写法和仍有差异的行为。[渲染对比](docs/shadcn-render.md)记录了 78 组组件的浅色和深色截图测量结果。按[复测说明](scripts/shadcn/README.md)可生成离线页面，搜索成员、并排查看修复前后截图，或使用叠图和像素差异图定位问题。

[![Vue 和 WowUI 图片查看器修复前后的实测截图](docs/gallery/shadcn-comparison.png)](docs/shadcn-render.md)

## Ant Design 控件图鉴

[16 个交互页面](samples/catalog)覆盖 WowUI.AntDesign 0.2.1 中全部 **102 个公开、可实例化的控件类型**。在侧栏输入「日期范围」或 `AntRangePicker`，选择搜索结果，页面会展示控件和 Kotlin 调用示例。也可以从每页下方的控件列表查看用法。

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/gallery/dark.png">
  <img src="docs/gallery/light.png" alt="kWoW 控件图鉴，左侧为分组导航，右侧为可调整日落、帆船、太阳高度和天气的海岸工作室">
</picture>

| [选择与评分](samples/catalog/Choices.kt) | [导航与步骤](samples/catalog/Navigation.kt) |
| :--- | :--- |
| ![选择器、颜色、评分和级联选择](docs/gallery/choices.png) | ![菜单、锚点、步骤条和标签页](docs/gallery/navigation.png) |

以上四张预览由 [WowUI 0.2.1](https://github.com/joesdu/wow-ui/releases/tag/v0.2.1) 的 WowUI.Gpu 后端直接从 macOS 窗口的 Metal 渲染表面导出。可在应用内切换深浅主题、中英文、返回上一页或重置当前示例。

[102 项控件索引和调用示例](docs/ant-design.md) · [开发指南](docs/guide.md) · [覆盖检查](tests/AntDesignChecks.kt)

## 从 NuGet.org 安装

8 个包的公开预览版为 **`0.1.0-preview.2`**，面向 `net11.0`，依赖 WowUI 0.2.1。可以在仓库外直接创建项目。从 IDE 安装时勾选「包括预发行版」。[安装指南](docs/nuget.md)列出了每个包的命令和依赖关系。

### C# 快速开始

标准 C# 项目只需 .NET 11 SDK 和 [WowUI.Shadcn](https://www.nuget.org/packages/WowUI.Shadcn/0.1.0-preview.2)。[78 组组件](src/shadcn/Kotlin)由 Kotlin 直接导出到 `shadcn.dll`。NuGet 自动还原 `DotKt.Stdlib` 0.9.44，C# 端无需安装 Kotlin 编译器或 Java。

```sh
dotnet new console -n SwitchDemo -f net11.0
cd SwitchDemo
dotnet package add WowUI.Shadcn --version 0.1.0-preview.2
```

用下面的代码替换 `Program.cs`，运行 `dotnet run`。示例在内存里挂载开关，派发一次点击后，`CheckedChanged` 回调会输出 `True`。

```csharp
using System;
using WowUI.Core;
using shadcn;

var arena = new NodeArena();
using var toggle = new Switch
{
    Label = "接收提醒",
    Theme = ShadTheme.Companion.Light.WithRadius(8f),
    CheckedChanged = enabled => Console.WriteLine(enabled)
};
var node = toggle.Mount(arena, NodeId.None);
arena.DispatchEvent(node, EventKind.Click);
toggle.Unmount(arena);
```

**从 `0.1.0-preview.1` 升级**　请重新编译应用和引用这些组件的类库。C# 桌面应用改用 `ShadHosting.INSTANCE.UseShadcn(builder)` 注册默认主题。主题工厂和可空委托的变化见[迁移说明](docs/shadcn.md#组件实现与兼容性)。

如果 C# 需要访问 Kotlin 绑定层的类型，例如 `ProgressScope`，请引用 [WowUI.Kotlin.Shadcn](docs/nuget.md#c-调用-kotlin-绑定)。它会自动引入原生包。

### 写一个计数器

编译 Kotlin 需要 .NET 11 SDK、.NET 10 运行时（10.0.12 或更新的 10.0 补丁）和 Java 21+。在空目录创建 `CounterApp.csproj`。`WowUI.Kotlin.Hosting` 会自动引入核心库 `WowUI.Kotlin`。

```xml
<Project Sdk="DotKt.Sdk/0.9.44">
  <PropertyGroup>
    <TargetFramework>net11.0</TargetFramework>
    <OutputType>Exe</OutputType>
  </PropertyGroup>
  <ItemGroup>
    <PackageReference Include="WowUI.Kotlin.Hosting" Version="[0.1.0-preview.2]" />
  </ItemGroup>
</Project>
```

将以下内容保存为同目录的 `Main.kt`，运行 `dotnet run` 打开窗口。没有桌面环境时可用 `dotnet run -- --headless` 运行三帧。

```kotlin
import wowui.kotlin.*
import wowui.kotlin.hosting.*

class Counter : View() {
    private var count by state(0)

    override fun body() = ui {
        VStack(spacing = 16) {
            Text { "已点击 $count 次" }.font(Font.title).bold()
            HStack(spacing = 8) {
                Button("加一") { count++ }
                Button("清零") { count = 0 }
            }
        }.padding(24).fillWidth()
    }
}

fun main(args: Array<String>) {
    application(args) {
        window("kWoW 计数器") {
            size(320, 160)
            content { Counter() }
        }
    }
}
```

`body()` 在挂载时构建界面。`Text { ... }` 在 WowUI 的绑定中读取计数，点击按钮后原地更新文字。`Text("已点击 $count 次")` 只读取构建时的值。要动态增删子树，用 `If`、`ForEachReactive` 或 `Dynamic`。[开发指南](docs/guide.md) 说明了这些写法的更新范围。

要在计数器中使用 shadcn，保留 Hosting 并在项目目录运行 `dotnet package add WowUI.Kotlin.Shadcn --version 0.1.0-preview.2`。显式导入 `shadcn.kwow.Button` 和 `shadcn.kwow.shadcn`，在 `application` 中调用 `builder.shadcn()`。完整示例见 [Kotlin 提醒设置](docs/nuget.md#kotlin-桌面应用)。

## 模块

在项目目录中[按需添加包](docs/nuget.md#按需安装)。要给上面的计数器添加图标支持，可运行 `dotnet package add WowUI.Kotlin.Icons --version 0.1.0-preview.2`。下表的包名链接到 NuGet.org，导入语句链接到源码。

| NuGet 包 | 导入与源码 | 主要功能 |
| --- | --- | --- |
| [WowUI.Kotlin](https://www.nuget.org/packages/WowUI.Kotlin/0.1.0-preview.2) | [`wowui.kotlin.*`](src/WowUI.Kotlin) | 组件、状态、生命周期、布局、样式、输入、插槽和列表 |
| [WowUI.Kotlin.Hosting](https://www.nuget.org/packages/WowUI.Kotlin.Hosting/0.1.0-preview.2) | [`wowui.kotlin.hosting.*`](src/WowUI.Kotlin.Hosting) | 桌面窗口、多窗口和无窗口测试 |
| [WowUI.Shadcn](https://www.nuget.org/packages/WowUI.Shadcn/0.1.0-preview.2) | [C# `using shadcn;`](src/shadcn) | 原生组件、交互行为、风格与配色，可独立于 kWoW DSL 使用 |
| [WowUI.Kotlin.Shadcn](https://www.nuget.org/packages/WowUI.Kotlin.Shadcn/0.1.0-preview.2) | [`shadcn.kwow.*`](src/shadcn.kwow) | shadcn 组件的类型化 DSL、插槽和双向绑定，传递引入原生包 |
| [WowUI.Kotlin.AntDesign](https://www.nuget.org/packages/WowUI.Kotlin.AntDesign/0.1.0-preview.2) | [`wowui.kotlin.antdesign.*`](src/WowUI.Kotlin.AntDesign) | 全部 102 个桌面 Ant Design 控件、窗口浮层、表单和主题 |
| [WowUI.Kotlin.Icons](https://www.nuget.org/packages/WowUI.Kotlin.Icons/0.1.0-preview.2) | [`wowui.kotlin.icons.*`](src/WowUI.Kotlin.Icons) | Lucide 原生图标、名称查询和响应式替换 |
| [WowUI.Kotlin.Router](https://www.nuget.org/packages/WowUI.Kotlin.Router/0.1.0-preview.2) | [`wowui.kotlin.router.*`](src/WowUI.Kotlin.Router) | 路由表、参数、重定向、链接和页面出口 |
| [WowUI.Kotlin.Localization](https://www.nuget.org/packages/WowUI.Kotlin.Localization/0.1.0-preview.2) | [`wowui.kotlin.localization.*`](src/WowUI.Kotlin.Localization) | 语言回退、命名参数、复数和动态切换 |

## 运行示例

在仓库根目录用 [Kotlin 构建工具](tools/Build/README.md) 启动示例。首次使用请准备 .NET 11 SDK、.NET 10 运行时和 JDK 21+。如果只安装了仓库本地 SDK，先将 `.tools/dotnet` 目录加入 `PATH`，确保能直接运行 `dotnet --version`。

```sh
dotnet run --project tools/Build -- run shadcn
dotnet run --project tools/Build -- run shadcn --route=/components
dotnet run --project tools/Build -- run shadcn --route=/components/tables --dark
dotnet run --project tools/Build -- run shadcn --route=/themes --dark
dotnet run --project tools/Build -- run catalog
dotnet run --project tools/Build -- run catalog --dark
dotnet run --project tools/Build -- run catalog --renderer impeller --theme dark-compact
dotnet run --project tools/Build -- run catalog --route=/table
dotnet run --project tools/Build -- run postcard
dotnet run --project tools/Build -- run counter
dotnet run --project tools/Build -- run todo
```

| 示例 | 可以试试 |
| --- | --- |
| [shadcn 图鉴](samples/ShadcnGallery.kt) | 在 10 个页面中试用表单、筛选、菜单、日期、图表、通知、图像预览和问卷。 |
| [活动邀请](samples/ShadcnDemo.kt) | 输入活动名称，切换邀请函预览，拖动人数上限滑块，尝试不同的 shadcn 风格和配色。 |
| [控件图鉴](samples/catalog/Gallery.kt) | 把天气切换到「薄雾」体验背景模糊，拖动分隔条、校验表单、排序万行表格或打开浮层。图片解码和上传示例使用本地数据。 |
| [计数器](samples/Counter.kt) | 加减、清零。数字变成负数时文字变红，父组件只构建一次。 |
| [今日清单](samples/Todo.kt) | 在输入框里按回车添加任务。打开一行的删除确认，再反转顺序，确认框会跟着那条任务移动。 |
| [海岸来信](samples/Catalog.kt) | 编辑寄语、调整字号、切换[灯塔的日景和落日](samples/Coast.kt)。在图标页搜索邮戳，选择后回到明信片。语言可以随时切换。 |

从源码构建 Kotlin 工程时安装 **.NET 11 SDK**、**.NET 10 运行时**（10.0.12 或更新的 10.0 补丁）和 **Java 21+**。[DotKt 0.9.44](https://github.com/tmyt/dotkt/releases/tag/v0.9.44) 和 WowUI 均由 NuGet.org 提供。[global.json](global.json)、[Directory.Build.props](Directory.Build.props) 和各工程的锁文件确定版本。升级前编译的 Kotlin 库和应用需要一起重新构建。

已有 `dotnet` 环境也可直接运行，包括 Windows。去掉 `--headless` 可打开桌面窗口。

```sh
dotnet restore kWoW.slnx --locked-mode
dotnet run --project samples -- catalog --headless
```

所有桌面平台默认使用 WowUI.Gpu。WowUI 0.2.1 已修复 macOS 上的中文换行和字形问题。需要 Impeller 时可传入 `--renderer impeller`。详见[渲染器选择与验证](docs/verification.md)。

## 本地打包与使用

[构建工具](tools/Build/README.md)与组件库分开编译。日常构建、headless 回归和打包只需要 .NET、Java 和 Git。

```sh
dotnet run --project tools/Build -- test
dotnet run --project tools/Build -- verify
```

`test` 运行无窗口测试。`verify` 还会将 `0.1.0-dev` 的 8 个包和 `SHA256SUMS` 写入 `artifacts/packages/`，再用独立项目验证安装。加上 `--nuget-org` 可从官方源重新还原第三方依赖，kWoW 的包仍来自本地构建。真实窗口验证可在有图形桌面的机器上另加 `--desktop`。

[本地包源设置](docs/releasing.md#使用本地开发包) · [NuGet 发布指南](docs/releasing.md) · [开发指南](docs/guide.md) · [构建与验证范围](docs/verification.md) · [Apache 2.0](LICENSE)
