# kWoW

用 Kotlin 写 [WowUI](https://github.com/joesdu/wow-ui) 桌面应用。

kWoW 沿用 [kAwA](https://github.com/IceCream-QAQ/kAwA) 的声明式写法。`View` 定义组件，`ui` 组合原生节点，`state` 和 `computed` 分别使用 WowUI 的 `Signal` 和 `Computed`。界面与事件处理用 Kotlin 编写，[DotKt](https://github.com/tmyt/dotkt) 将它们编译为 .NET 程序集，WowUI 负责布局、输入和绘制。

## shadcn

[78 组组件](docs/shadcn-components.md)覆盖 [@icecreamqaq/shadcn 0.7.1 的组件目录](https://shadcn.icecreamqaq.com/components/)。每组都提供 [WowUI 原生控件](src/shadcn)和 [Kotlin DSL](src/shadcn.kwow)。运行 `./scripts/run.sh shadcn --route=/components` 打开 10 页交互图鉴。右上角可切换 8 种风格和 24 套配色，默认使用 **Nova + Neutral（中性灰）**。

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

## 运行示例

在项目根目录运行以下任一命令。脚本优先使用项目内的 `.tools/dotnet`，也支持已安装的 .NET SDK。

```sh
./scripts/run.sh shadcn
./scripts/run.sh shadcn --route=/components
./scripts/run.sh shadcn --route=/components/tables --dark
./scripts/run.sh shadcn --route=/themes --dark
./scripts/run.sh catalog
./scripts/run.sh catalog --dark
./scripts/run.sh catalog --renderer impeller --theme dark-compact
./scripts/run.sh catalog --route=/table
./scripts/run.sh postcard
./scripts/run.sh counter
./scripts/run.sh todo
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

## 写一个计数器

```kotlin
import wowui.kotlin.*
import wowui.kotlin.hosting.*

class Counter : View() {
    private var count by state(0)

    override fun body() = ui {
        VStack(spacing = 16) {
            Text { "已点击 $count 次" }.font(Font.title).bold()
            Button("加一") { count++ }.height(40)
                .foregroundColor(Color.white).background(Color.blue).cornerRadius(8)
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

## 模块

kWoW 的 8 个 NuGet 包使用 `WowUI.Kotlin` 系列和 `WowUI.Shadcn` 这两组名称。当前本地开发版为 `0.1.0-dev`，依赖 WowUI **0.2.1**。桌面应用引用 `WowUI.Kotlin.Hosting` 即可传递引入核心库。

| NuGet 包 | 导入 | 主要功能 |
| --- | --- | --- |
| [WowUI.Kotlin](src/WowUI.Kotlin) | `wowui.kotlin.*` | 组件、状态、生命周期、布局、样式、输入、插槽和列表 |
| [WowUI.Kotlin.Hosting](src/WowUI.Kotlin.Hosting) | `wowui.kotlin.hosting.*` | 桌面窗口、多窗口和无窗口测试 |
| [WowUI.Shadcn](src/shadcn) | C# `using shadcn;` | 原生组件、交互行为、风格与配色，无 Kotlin 依赖 |
| [WowUI.Kotlin.Shadcn](src/shadcn.kwow) | `shadcn.kwow.*` | shadcn 组件的类型化 DSL、插槽和双向绑定，传递引入原生包 |
| [WowUI.Kotlin.AntDesign](src/WowUI.Kotlin.AntDesign) | `wowui.kotlin.antdesign.*` | 全部 102 个桌面 Ant Design 控件、窗口浮层、表单和主题 |
| [WowUI.Kotlin.Icons](src/WowUI.Kotlin.Icons) | `wowui.kotlin.icons.*` | Lucide 原生图标、名称查询和响应式替换 |
| [WowUI.Kotlin.Router](src/WowUI.Kotlin.Router) | `wowui.kotlin.router.*` | 路由表、参数、重定向、链接和页面出口 |
| [WowUI.Kotlin.Localization](src/WowUI.Kotlin.Localization) | `wowui.kotlin.localization.*` | 语言回退、命名参数、复数和动态切换 |

## 本地打包与使用

[NuGet 发布指南](docs/releasing.md)说明版本号、隔离安装、校验清单和 GitHub Actions 的配置。默认只验证，手动运行也不会向 NuGet.org 上传文件。

普通 C# 项目使用 `Microsoft.NET.Sdk` 和 `net11.0`，只需引用 `WowUI.Shadcn`。该包没有 Kotlin 标准库依赖。[C# 接入示例](docs/shadcn.md#直接使用-c)展示了如何挂载控件和处理点击。

Kotlin DSL 使用 `WowUI.Kotlin.Shadcn`，它会传递引入原生包、kWoW 核心包和 `DotKt.Stdlib`。引用编译好的绑定包也不需要在 C# 工程中安装 Kotlin 编译器。

```sh
./scripts/verify.sh
./scripts/verify.sh --version 0.1.0-preview.1 --nuget-org
```

打包验证还需 Bash、Python 3、Git 和 unzip。第一条命令将开发包写入 `artifacts/packages/`，第二条将演练包写入 `artifacts/releases/0.1.0-preview.1/`。每个目录包含 8 个包和 `SHA256SUMS`。脚本运行[交互测试](tests)、六个无窗口示例入口，并在独立目录里验证 C#、Kotlin、包内示例和完整图鉴。传入 `--nuget-org` 可从官方源重新获取外部依赖。

在有图形桌面的开发机上运行 `./scripts/verify.sh --desktop`，会依次打开原生窗口，渲染 Ant Design 的 16 页和 shadcn 的 10 页后自动关闭。加上 `--nuget-org` 可在同一轮中从官方源验证外部依赖。

在另一个空目录里复制本仓库的 `NuGet.Config`，在 `packageSources` 中加入本地包目录，并在 `packageSourceMapping` 中加入以下规则。只将本项目的包映射到本地目录，让 `WowUI.Controls` 等上游依赖继续从 NuGet.org 还原。将示例路径替换为实际的绝对路径。

```xml
<!-- packageSources -->
<add key="kwow" value="/path/to/kWoW/artifacts/packages" />

<!-- packageSourceMapping -->
<packageSource key="kwow">
  <package pattern="WowUI.Kotlin" />
  <package pattern="WowUI.Kotlin.*" />
  <package pattern="WowUI.Shadcn" />
</packageSource>
```

新建 `CounterApp.csproj`，将上面的 Kotlin 示例保存为同目录的 `Main.kt`，运行 `dotnet run`。

```xml
<Project Sdk="DotKt.Sdk/0.9.44">
  <PropertyGroup>
    <TargetFramework>net11.0</TargetFramework>
    <OutputType>Exe</OutputType>
  </PropertyGroup>
  <ItemGroup>
    <PackageReference Include="WowUI.Kotlin.Hosting" Version="[0.1.0-dev]" />
  </ItemGroup>
</Project>
```

[开发指南](docs/guide.md) · [构建与验证范围](docs/verification.md) · [Apache 2.0](LICENSE)
