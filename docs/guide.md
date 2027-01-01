# kWoW 开发指南

[项目首页](../README.md) · [从 NuGet.org 安装](nuget.md) · [源码示例](../samples) · [验证范围](verification.md)

## 建立 Kotlin 项目

从[计数器](../README.md#写一个计数器)开始，只需一个使用 `DotKt.Sdk/0.9.44` 的 `net11.0` 可执行项目和 `WowUI.Kotlin.Hosting`。Hosting 会引入核心 DSL。要同时使用 shadcn，可以直接复制[提醒设置项目](nuget.md#kotlin-桌面应用)的 `.csproj` 和 `Main.kt`。

下文的可选模块都使用 NuGet.org 上的 `0.1.0-preview.2`。在同一个项目中按需执行[对应的安装命令](nuget.md#按需安装)。每个包含 `fun main` 的示例都可以单独替换 `Main.kt`，用 `dotnet run -- --headless` 检查挂载。

## 从 kAwA 迁移

保留 `class Counter : View()`、`override fun body() = ui { ... }` 和 `var count by state(0)`。导入改为 `wowui.kotlin.*`，桌面入口再导入 `wowui.kotlin.hosting.*`。项目目标改为 `net11.0`。

WowUI 的 `DeclarativeComponent.Render()` 在挂载时运行。需要连续更新的值应当在绑定里读取。

| 写法 | 更新范围 |
| --- | --- |
| `Text(title)`、普通 Kotlin `if`、`for` | 在当前构建时求值 |
| `Text { title }`、`.background { ... }` | 原地更新文本或样式 |
| `If({ active }) { ... }` | 条件改变时挂载或卸载分支 |
| `Dynamic { ... }` | 直接读取的信号改变时重建这个块 |
| `ForEach({ items }, key = { it.id }) { item -> ... }` | 以键管理行，适合行对象自身持有信号的列表 |
| `ForEachReactive({ items }, key = { it.id }) { item, index -> ... }` | 同一键对应的新数据和新位置通过两个只读信号传给原来的行 |

`state` 返回 `Signal<T>`，可直接使用其 `Value`，也可以委托给 Kotlin 属性。`computed` 建立派生信号。`batch { ... }` 合并写入，`untracked { ... }` 读取无需跟踪的值。界面在调度器处理下一帧时更新。更新集合时赋予新值，例如 `tasks = tasks + task`，原地修改可变集合不会调用信号的 setter。

## 自定义组件与插槽

```kotlin
import wowui.kotlin.*

class Card : View() {
    override fun body() = ui {
        VStack(spacing = 8) {
            Slot("title")
            Slot()
        }.padding().background(Color.white).cornerRadius(12)
    }
}

class Welcome : View() {
    private var name by state("Ada")

    override fun body() = ui {
        component(Card()).slot("title") {
            Text { "你好，$name" }.bold()
        }.children {
            TextField(::name).height(40).border(Color.gray)
        }
    }
}
```

在 `ui` 代码块里调用 `Welcome()` 会把组件加入当前父节点。已创建的实例可用 `node(existing)` 插入。一个实例对应一个挂载位置。只有一个普通元素时，`ui` 直接返回该元素。多个根、子组件或动态分支会获得一个稳定的纵向容器，以满足 WowUI 的单根挂载约定。

`KComponent<P>` 通过 `props` 暴露构造参数。需要让父组件持续推送数据时，可以传只读信号或读取函数，见 [TaskRow](../samples/Todo.kt)。`onAppear()` 和 `onDisappear()` 对应原生挂载与卸载。可在 `body()` 或 `onAppear()` 注册 `effect { ... }` 和 `onDispose { ... }`。不要在会反复执行的 `Dynamic` 内容中重复注册组件级副作用。

## 布局、样式与事件

- `VStack`、`HStack` 采用 Flexbox。`Spacer()` 和 `.expanded()` 利用剩余空间。`Grid(columns = 3, spacing = 8)` 生成等宽轨道，`ZStack` 将子项放在同一个网格单元里。
- `ScrollView` 设置纵向滚动和横向裁剪。给它指定高度或让它在有界容器内 `.expanded()`。
- `onScrollBoundsChanged { bounds, clamped -> ... }` 在布局后提供视口、内容尺寸和最大滚动距离。内容缩短导致当前位置被限制时，`clamped` 为真。监听随节点销毁解除。
- `width(CssLength.Vw(50f))` 使用视口宽度的 50%。`width` 和 `height` 都接受 `WowUI.Style.CssLength`。使用 `layout("max-width", "480px")` 等写法可在挂载时调用 WowUI 的扩展布局解析器，属性或值无效时会报错。
- `fontFamily("Menlo, Consolas, monospace")` 指定回退字体，`fontWeight(600)` 设置字重，`lineHeight(1.5f)` 设置行高倍数。文字的测量和绘制使用同一套排版设置。
- 在半透明元素上使用 `backdropBlur(10f)` 或 `backdropBlur { radius }` 模糊背后的图像。图鉴首页的「薄雾」天气使用了这个效果。
- `style { ... }` 和 `styleWhen { ... }` 接收 WowUI 的 `InlineStyleBuilder`。动态样式在静态样式基础上重新计算。同一属性同时出现时，以动态值为准。
- `id("save")` 设置节点的调试名称，`ref()` 创建随卸载清空的 `NodeRef`。可用 `onTapGesture`、`onHover`、`onFocusChange` 或 `on(EventKind.KeyDown) { ... }` 处理路由事件。
- `TextField(::draft)` 支持基本输入、退格和双向同步。`onSubmit { ... }` 响应回车。需要占位符、清空按钮或完整编辑模型时，使用 `AntInput`。

## 原生互操作

```kotlin
import WowUI.Controls.Ui
import wowui.kotlin.*

fun notice() = view {
    VStack(spacing = 8) {
        node(Ui.Text("原生节点"))
        element(Ui.Div()).height(1).background(Color.gray)
        Text("详情").modify { Data("role", "caption") }
    }
}
```

`node` 接受原生 `UiNode`，`element` 把原生 `UiElement` 接入链式修饰符，`component` 接受 `WowComponent`。它返回带原生类型参数的 `UiComponentNode<T>`，可继续调用 `Configure`、`Bind`、`Ref`、`children` 和 `slot`。自定义宿主直接调用 WowUI 的 `Mount` 前，需要执行一次 `arena.enableKotlinLayouts()` 来关联扩展布局表。kWoW 的 `application` 和 `headless` 自动处理这一步。

## 可选模块

### Ant Design

在桌面应用中同时引用 `WowUI.Kotlin.Hosting` 和 `WowUI.Kotlin.AntDesign`。在 `application` 中调用 `builder.antDesign()`。使用 `headless` 时传 `configure = { antDesign() }`。注册后，控件会使用当前窗口的浮层、焦点和主题服务。表单绑定接受指向可写属性的 `::property`，属性应由 `state` 或其他原生信号驱动。

```kotlin
import wowui.kotlin.*
import wowui.kotlin.antdesign.*
import wowui.kotlin.hosting.*

class Settings : View() {
    private var volume by state(40f)
    private var muted by state(false)

    override fun body() = ui {
        AntCard("音量") {
            VStack(spacing = 12) {
                AntCheckbox("静音", ::muted)
                AntSlider(::volume, step = 5f).Bind { it.Disabled = muted }
                AntProgress { if (muted) 0f else volume }
            }
        }
    }
}

fun main(args: Array<String>) {
    application(args) {
        builder.antDesign()
        window("音量设置") {
            size(460, 320)
            content { Settings() }
        }
    }
}
```

在[控件索引](ant-design.md)里可以找到全部 102 个类型的用法和实现。运行 `dotnet run --project tools/Build -- run catalog` 打开 16 页图鉴，或用 `dotnet run --project tools/Build -- run catalog --route=/dates` 直接打开日期页。原来的明信片与 Lucide 邮戳示例改用 `dotnet run --project tools/Build -- run postcard`。

| 需求 | 用法和示例 |
| --- | --- |
| 选择项或清空 | `AntSelect` 绑定可空属性，例如 `var weather by state<String?>("clear")`。[海岸工作室](../samples/catalog/Studio.kt) |
| 表单校验 | 向 `AntForm` 传入 `AntFormController`。用 `AntFormItem` 登记字段，再调用 `Validate()` 或 `ResetFields()`。[表单示例](../samples/catalog/Inputs.kt) |
| 日期和时间范围 | `AntRangePicker` 的两个端点为 `System.DateOnly?`，`AntTimeRangePicker` 则使用 `System.TimeOnly?`。清空时端点为 `null`。[日期示例](../samples/catalog/Choices.kt) |
| 大表格 | `AntTable` 接收数据读取函数和稳定键。列可传 `compare` 来启用原生排序。用 `height` 限制表体视口。[万行示例](../samples/catalog/Records.kt) |
| 浮层 | `AntModal`、`AntDrawer` 和 `AntTour` 通过可写的布尔属性控制开关。需要调用原生 API 的消息宿主可用 `.Ref` 获取。[反馈示例](../samples/catalog/Feedback.kt) |
| 提示框 | `AntTooltip("提示内容", maxWidth = 192) { Text("悬停") }` 让 WowUI 根据字体和内容计算尺寸，达到宽度上限后换行。省略 `maxWidth` 时使用主题默认值。 |
| 嵌套容器 | 在 `AntSplitter` 块内使用 `AntSplitterPanel`，每个面板可分别指定初始尺寸、最小尺寸和是否允许折叠。[布局示例](../samples/catalog/Basics.kt) |

通过 `builder.antDesign { Theme = antTheme(dark = true, compact = true) }` 可设置初始主题。在 UI 线程上可通过 `antProvider()` 取得上下文中的 `ConfigProvider`，调用 `provider.UpdateTheme(antTheme(dark), provider.ButtonOverride)` 动态切换。图鉴的页面状态存放在路由出口之外，返回页面时保留上次调整的参数。

### 图标

添加 `WowUI.Kotlin.Icons` 并导入 `wowui.kotlin.icons.*`。在 `ui` 块中使用 [`Icon`](../src/WowUI.Kotlin.Icons/README.md) 即可。

`Icon("sailboat", 24, Color.blue)` 按名称加载，`Icon({ name }, 24)` 会追踪名称变化。可用 `Icons.names` 列出规范名称，`Icons.find(name)` 查找名称及别名，未找到时返回 `null`。直接传入 `LucideIconData` 可以避开完整目录查找。图标来自 WowUI.Lucide.Icons 包，参见[上游许可说明](https://github.com/joesdu/wow-ui/blob/c75cf9f8facfec4cf363bb0f5d126acf7ec26062/src/WowUI.Lucide.Icons/THIRD-PARTY-NOTICES.md)。

### 路由

在桌面项目中添加 `WowUI.Kotlin.Router`。下例将首页重定向到第一篇笔记，点击链接可切换到第二篇。

```kotlin
import wowui.kotlin.*
import wowui.kotlin.hosting.*
import wowui.kotlin.router.*

fun main(args: Array<String>) {
    application(args) {
        builder.router {
            redirect("/", "/notes/1")
            route("/notes/:id:int") { ctx ->
                view { Text(ctx.Params.GetString("id", "")) }
            }
            fallback { view { Text("404") } }
        }
        window("笔记") {
            content {
                view {
                    RouterLink("第二篇", "/notes/2")
                    RouterOutlet()
                }
            }
        }
    }
}
```

路由表由 WowUI 管理。可通过 `route(..., configure = { ... })` 注册原生守卫和子路由。切换页面可能卸载当前页面，需要跨页保留的状态放在出口上层，参见 [Catalog](../samples/Catalog.kt)。

### 本地化

添加 `WowUI.Kotlin.Localization`，在视图外定义语言表，也可以把它保存在视图模型中。

```kotlin
import wowui.kotlin.localization.*

val messages = translations("zh-CN", fallback = "en") {
    language("zh") { this["items"] = "{count} 条" }
    language("en") { this["items"] = "No items|One item|{count} items" }
}
```

在 `Text { messages.plural("items", count) }` 里读取，修改 `messages.language` 即可切换显示。普通文案可用 `LocalizedText(messages, "title")`。命名占位符使用 `messages.format("welcome", "name", userName)`。

### shadcn

项目引用 `WowUI.Kotlin.Shadcn`，导入 `shadcn.kwow.*`。需要使用 shadcn 按钮时显式导入 `shadcn.kwow.Button`，然后在 `application` 块里调用 `builder.shadcn()`。默认使用 Nova 风格和 Neutral 中性灰。在 `ui` 块里可以直接用 `Input(::name, placeholder = "名称")`、`Switch(::dark, "深色模式")` 或 `Progress { percent }`。详见 [78 组组件索引](shadcn-components.md)和[主题设置](shadcn.md)。

核心库的 `Button` 已从 `UiScope` 成员移到同包的扩展函数。已有 `import wowui.kotlin.*` 的代码重新编译即可。使用逐项导入时，请补上 `import wowui.kotlin.Button`。同时使用两种按钮时可以给其中一个导入取别名。

## 桌面与测试

第一个 `window` 是主窗口，后续窗口由 WowUI 窗口管理器创建，主循环结束时一起清理。每个次窗口有独立的调度器，请在各自的 `content` 里创建组件和信号。需要铺满客户区时在根上使用 `.fillWidth().fillHeight()`。

单窗口应用默认绘制完首帧才显示窗口，可在 `window` 中用 `options { DeferShow = false }` 关闭。次窗口设置 `activateOnShow = false` 可以保留主窗口焦点。`opacity(0.9f)` 设置初始窗口透明度，支持程度取决于平台。通过 `onWindowsReady` 访问已挂载的窗口，回调执行时主事件循环尚未开始。

```kotlin
application {
    window("主窗口") { content { view { Text("编辑区") } } }
    window("工具") {
        size(300, 200)
        activateOnShow = false
        opacity(0.95f)
        content { view { Text("工具面板") } }
    }
    onWindowsReady {
        println(OpenWindows.Count)
    }
}
```

kWoW 在所有桌面平台上默认使用 WowUI.Gpu。在 `application` 块里调用 `gpu { MaxTextureCacheBytes = 32L * 1024 * 1024 }` 可配置纹理缓存，调用 `impeller()` 可切换到 Impeller。两种渲染器在 macOS 上都使用 Metal，详见[验证记录](verification.md)。

所有示例均接受 `--renderer impeller` 和 `--renderer gpu`，也支持上游别名 `--engine`。图鉴支持 `--theme light`、`--theme dark` 和 `--theme dark-compact`。保留了 `--dark` 简写。切换明暗时保留紧凑布局。可组合参数直接检查某一页。

```sh
dotnet run --project tools/Build -- run catalog --renderer impeller --theme dark-compact --route=/table
dotnet run --project tools/Build -- run shadcn --dark --route=/themes
dotnet run --project tools/Build -- run shadcn --route=/components
```

`headless` 会挂载组件并运行首帧，测试结束或抛出异常时释放会话与应用。可以在测试块内使用 `Input` 派发事件，用 `RenderFrame(16.0)` 推进一帧，再从 `Arena` 读取节点。具体见 [Checks.kt](../tests/Checks.kt) 和 [CatalogChecks.kt](../tests/CatalogChecks.kt)。
