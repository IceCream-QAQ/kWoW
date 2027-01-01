# 在 WowUI 和 kWoW 中使用 shadcn

[项目首页](../README.md) · [NuGet 安装](nuget.md) · [Kotlin DSL](#kotlin-dsl) · [直接使用 C#](#直接使用-c) · [78 组组件索引](shadcn-components.md) · [成员核对表](shadcn-api.md) · [341 项复核](shadcn-341.md) · [渲染对比](shadcn-render.md) · [交互图鉴](../samples/ShadcnGallery.kt) · [覆盖测试](../tests/ShadcnGalleryChecks.kt)

在仓库根目录运行 `dotnet run --project tools/Build -- run shadcn --route=/components` 打开组件图鉴。使用 `--route=/components/overlays` 直接体验对话框、抽屉、通知和分步引导。

运行 `dotnet run --project tools/Build -- run shadcn`，点击窗口右上角的 **Nova · Neutral** 切换风格和配色。也可以用 `dotnet run --project tools/Build -- run shadcn --route=/themes --dark` 直接查看深色主题面板。编辑活动名称时按回车即可保存本次会话的草稿。

| 模块 | NuGet 包 | 使用方式 |
| --- | --- | --- |
| [shadcn](../src/shadcn) | [WowUI.Shadcn](https://www.nuget.org/packages/WowUI.Shadcn/0.1.0-preview.2) | C# 工程用 `using shadcn;`。直接使用原生控件，无需 kWoW DSL |
| [shadcn.kwow](../src/shadcn.kwow) | [WowUI.Kotlin.Shadcn](https://www.nuget.org/packages/WowUI.Kotlin.Shadcn/0.1.0-preview.2) | 按名称导入，例如 `import shadcn.kwow.Card`。自动引入 `WowUI.Shadcn` 和 `WowUI.Kotlin` |

两个包都已在 NuGet.org 发布 `0.1.0-preview.2`，目标为 .NET 11 和 WowUI 0.2.1。NuGet 自动还原 `DotKt.Stdlib` 0.9.44。C# 工程使用标准 .NET SDK，Kotlin 工程使用 `DotKt.Sdk/0.9.44`。从 `0.1.0-preview.1` 升级请先阅读[迁移说明](#组件实现与兼容性)。

内置图标由 [WowUI.Lucide.Icons](../src/shadcn/Kotlin/Lifecycle.kt) 绘制。图标跟随主题颜色，尺寸使用逻辑像素。按钮负责焦点、点击和可访问名称。自定义 `indicator`、`close-icon`、`calendar-prev-icon` 等插槽会替换对应的默认图标。Kotlin 调用方可以继续显式传入自定义分隔符和按钮文字。

## 内置图标

| 组件或操作 | Lucide 图标 |
| --- | --- |
| Select、NativeSelect、Combobox 的下拉、清空与选中状态 | ChevronDown、X、Check |
| Checkbox、CheckboxGroup、Stepper 的勾选和半选状态 | Check、Minus |
| Accordion、Trace、树形菜单、侧栏折叠与侧栏按钮 | ChevronUp、ChevronDown、ChevronLeft、ChevronRight、PanelLeft |
| Breadcrumb、Pagination、日历的层级、翻页和跳转 | ChevronLeft、ChevronRight、ChevronsLeft、ChevronsRight、Ellipsis |
| DatePicker、DateRangePicker 的日期按钮 | Calendar |
| NumberField、Collapsible、验证码分组和快捷键分隔符 | Plus、Minus |
| Input、Textarea、TagsInput、Upload、Alert、对话框和通知的清空、移除或关闭按钮 | X |
| 表格排序、消息滚动和横竖轮播 | ArrowUp、ArrowDown、ArrowLeft、ArrowRight |
| ImageViewer 的导航、缩放、旋转、移除和关闭按钮 | ChevronLeft、ChevronRight、ZoomOut、ZoomIn、RotateCw、Trash2、X |
| Button、Spinner、Upload 的加载状态 | LoaderCircle |
| ResizablePanelGroup 的拖动柄、Field 的必填标记、图表提示标记 | GripVertical、GripHorizontal、Asterisk、Dot |

密码掩码、日期范围之间的短横线和快捷键的键名仍按文本显示。为 `Breadcrumb`、`Kbd`、`ChartTooltipContent`、`SidebarTrigger` 或 `MessageScrollerButton` 指定分隔符、指示符或按钮文字时，控件使用传入的内容。省略这些参数或传入 `null` 时使用默认图标。

## Kotlin DSL

新建项目可直接使用[安装指南中的 `Reminder.csproj`](nuget.md#kotlin-桌面应用)。已有 `DotKt.Sdk/0.9.44` 项目可按需添加以下两个包。

```sh
dotnet package add WowUI.Kotlin.Hosting --version 0.1.0-preview.2
dotnet package add WowUI.Kotlin.Shadcn --version 0.1.0-preview.2
```

将下面的代码保存为 `Main.kt`，运行 `dotnet run` 打开设置窗口，或运行 `dotnet run -- --headless` 做无窗口检查。在 `application` 中调用 `builder.shadcn()` 采用默认主题。下面的主题回调读取 `page.dark`，随开关切换明暗，并用 `WithRadius(8f)` 设置基础圆角。

```kotlin
import shadcn.kwow.Button
import shadcn.kwow.Card
import shadcn.kwow.Checkbox
import shadcn.kwow.Input
import shadcn.kwow.Switch
import shadcn.kwow.Variant
import shadcn.kwow.disabled
import shadcn.kwow.shadTheme
import shadcn.kwow.shadcn
import wowui.kotlin.*
import wowui.kotlin.hosting.*

class Preferences : View() {
    var dark by state(false)
    private var name by state("")
    private var alerts by state(true)

    override fun body() = ui {
        VStack {
            Card(title = "账户设置", description = "设置显示名称和通知") {
                Input(::name, placeholder = "显示名称", clearable = true)
                Checkbox(::alerts, label = "接收提醒")
            }.slot("actions") {
                Switch(::dark, label = "深色模式")
            }.slot("footer") {
                Button("清空名称", Variant.Outline) { name = "" }.disabled { name.isEmpty() }
            }
        }.padding(24).fillWidth()
    }
}

fun main(args: Array<String>) {
    val page = Preferences()
    application(args) {
        builder.shadcn { shadTheme(dark = page.dark).WithRadius(8f) }
        window("设置") {
            size(460, 320)
            content { page }
        }
    }
}
```

DSL 返回原生的 `UiComponentNode<T>`。`Configure` 在挂载前设置属性，`Bind` 在依赖变化时更新，`Ref` 捕获组件实例。可用 `.id("save")` 标记根节点，`.style { Height(44f) }` 调整原生内联样式。交互控件还支持 `.disabled()` 和 `.disabled { ... }`。

## 属性、插槽和状态

组件的公开接口参考 [@icecreamqaq/shadcn 0.7.1 的状态与渲染约定](https://shadcn.icecreamqaq.com/guide/component-api.html)。原生类型和 Kotlin 入口都直接使用组件名。Kotlin 中显式导入 `shadcn.kwow.Button` 可以在 `wowui.kotlin.*` 同时存在时选择 shadcn 按钮。一个文件里需要两种按钮时，可额外导入 `wowui.kotlin.Button as CoreButton`。

- **展示内容**常用文本直接传给属性。命名插槽优先于同名属性。例如 `Card(title = "账户", footer = "已保存")` 可以追加 `.slot("footer") { Button("保存") { save() } }`。不需要手动组装 `CardFooter`。
- **卡片**用 `header` 覆盖标题与描述，`actions` 独立显示。正文依次采用 `content` 插槽、默认内容块、`content` 文字。提示框的 `description` 和复选框、开关的 `label` 也支持默认内容块。
- **双向绑定**用 `Switch(::dark)` 让父级持有值。父级有权拒绝或规范化更新。用 `Switch(defaultValue = true, onUpdateModelValue = { ... })` 让控件自行保存状态。折叠区的对应参数为 `open`、`defaultOpen`、`onUpdateOpen`。默认值只在挂载时应用。
- **集合**按业务值选择条目。可以用 `items` 或 `options` 传数组式配置，也可在构建块里声明条目。两种同时出现时以声明式条目为准。同组的值必须唯一。方向键和 Home、End 跳过禁用项。

```kotlin
// selected 由 state("profile") 委托。标签顺序改变时仍根据业务值定位。
Tabs(::selected) {
    TabPane("profile", "资料") { Text("个人资料") }
    TabPane("security", "安全", disabled = true) { Text("安全设置") }
}
RadioGroup(::plan, options = listOf(Option(10, "个人"), Option(30, "团队")))
Collapsible(defaultOpen = true) {
    Text("详细内容")
}.slot("trigger") { Text("更多设置") }
```

## 主题

默认值是 **Nova + Neutral（中性灰）**。风格决定间距、字号、圆角、描边、阴影和控件尺寸，配色决定前景、背景、主色等语义色。切换主题时，已挂载的控件就地更新，后挂载的插槽或条件分支也会读取当前窗口的主题。

| 风格 `ShadStyle` | 默认按钮高度 | 常规卡片内边距 | 特征 |
| --- | ---: | ---: | --- |
| Nova | 32 | 16 | 紧凑布局，卡片底栏带分隔线和浅底色 |
| Vega | 36 | 24 | 经典圆角和轻阴影 |
| Maia | 36 | 24 | 胶囊按钮，较宽的滑动轨道 |
| Lyra | 32 | 16 | 直角、小字号、等宽字体栈 |
| Mira | 28 | 16 | 小尺寸控件，适合高密度表单 |
| Luma | 36 | 24 | 大圆角、柔和阴影和宽滑块 |
| Sera | 40 | 32 | 直角、大写拉丁标题、下划线输入框 |
| Rhea | 32 | 20 | 圆润的紧凑控件和填充式输入框 |

`ShadTheme.Styles`、`ShadTheme.Colors` 和 `ShadTheme.BaseColors` 可枚举所有选项。

- 7 种基础色为 Neutral、Stone、Zinc、Mauve、Olive、Mist、Taupe。每种都能作为完整配色使用。
- 17 种彩色主题为 Amber、Blue、Cyan、Emerald、Fuchsia、Green、Indigo、Lime、Orange、Pink、Purple、Red、Rose、Sky、Teal、Violet、Yellow。选择彩色主题时，会在指定基础色上覆盖相应的色值。
- 例如 `shadTheme(ShadStyle.Mira, ShadColor.Blue, dark = true, baseColor = ShadColor.Mist)`。示例中可以先点 Mist 再点 Blue。默认图表颜色跟随配色，也可用 `.WithCharts(ShadColor.Orange)` 单独指定。
- `ShadTheme.Light` 和 `ShadTheme.Dark` 都使用 Nova 与 Neutral。给单个组件设置 `Theme` 可以覆盖窗口主题。在 `0.1.0-preview.2` 中可通过 `WithColor` 修改颜色、通过 `WithRadius` 调整基础圆角。

## 常用控件

完整目录见 [78 组组件及其 Kotlin 调用、原生实现与参考页面](shadcn-components.md)。

| Kotlin 入口 | 绑定与插槽 |
| --- | --- |
| `Button`、`Badge` | Default、Secondary、Outline、Ghost、Destructive、Link。按钮支持文字或自定义内容，以及常规和图标尺寸 |
| `Card`、`Alert` | 卡片支持 header、title、description、actions、content、footer。提示框支持 icon、title、description |
| `Label`、`Kbd`、`Separator` | 标签、快捷键、水平或垂直分隔线 |
| `Input`、`Textarea` | `String` 属性引用，复用 WowUI 的文本编辑、剪贴板和输入法服务。支持 prefix、suffix、top、bottom 文字及插槽，clearable 和 showCount。单行框支持回车提交 |
| `Checkbox`、`Switch`、`Toggle`、`Collapsible` | `Boolean` 属性引用。折叠区默认关闭时卸载内容 |
| `Slider`、`Progress` | 滑块通过 `Float` 属性引用双向绑定，进度条通过函数读取数值。默认范围为 0 至 100 |
| `RadioGroup`、`Tabs` | `Option` 或 `RadioGroupItem`、`RadioButton`，`TabItem` 或 `TabPane`。值类型随模型推导 |

默认插槽和命名插槽的结构在构建时确定。改变选项数或插槽结构时，用 `Dynamic` 重建对应子树。标签栏默认按内容宽度排列，用 `stretch = true` 平分可用宽度。`Tabs`、`Collapsible` 和 `Dialog` 默认会卸载隐藏内容。用 `unmountOnHide = false` 保留控件的本地状态，也可用 `TabPane(forceMount = true, ...)` 只保留指定面板。

问卷会保留已访问题目的本地答案。`QuestionnaireItem(required = true, ...)` 可以检查文本、单选框等原生输入。业务组件可通过 `validate` 提供自定义规则。调用 `Reset()` 会重建题目并恢复初始跳过状态，外部绑定的值由应用在 `onReset` 里还原。

## 组合组件和作用域插槽

[周报示例源码](examples/WeeklyReport.kt)可作为引用 `WowUI.Kotlin.Hosting` 和 `WowUI.Kotlin.Shadcn` 的 Kotlin 桌面工程入口。示例使用本地数据，切换日期范围会更新图表和表格。提交问卷只改变窗口状态。

![多系列柱状图、分组表头、步骤条、问卷和代码块的 Metal 渲染截图](gallery/shadcn-bindings.png)

以下片段位于 `View` 的 `ui` 构建块中。示例使用 `shadcn.kwow.*` 和 `wowui.kotlin.*`。更多可运行用例见 [ShadcnParityChecks.kt](../tests/ShadcnParityChecks.kt)。

### 选择值和面板

`by` 比较选项业务值。`renderValue` 接收当前选项列表，清空时列表为空。面板的宽度和触发器宽度可独立设置。表单提交时，未选中的具名下拉框通过 `nullableValue` 提供空值。清空后写回模型的值由 `clearValue` 决定。

```kotlin
Select(
    ::city, listOf(Option("north", "北港"), Option("east", "东岸")),
    by = { a, b -> a.lowercase() == b.lowercase() },
    renderValue = { items -> Text(items.firstOrNull()?.label ?: "选择站点") },
    contentProps = { Width = 240f }
).style { Width(160f) }
```

### 字段和问卷

`FormField` 的 `rules` 逐条接收当前值。返回 `null` 表示通过。用 `keepValue` 保留本地字段值，受控字段的当前值由父级属性决定。提交时可从原生 `Form.SubmittedValues()` 读取具名控件值。

```kotlin
FormField("name", defaultValue = "", rules = listOf({ value: String ->
    if (value.isBlank()) "请填写姓名" else null
})) { field ->
    Input(field::value, placeholder = "姓名").id("name")
}

Questionnaire(
    items = listOf(
        QuestionItem("ports", "常用站点", multiple = true, required = true,
            choices = listOf(QuestionChoice("north", "北港"), QuestionChoice("east", "东岸"))),
        QuestionItem("contact", "联系邮箱", inputProps = QuestionInput(type = InputType.Email))
    ),
    onAnswers = { answers -> saveAnswers(answers) },
    onSubmit = {}
)
```

### 分组表头和多系列图表

`TableColumnGroup` 的末级列决定取值和排序。固定列可设置 `fixedSide`，横向滚动时建议指定宽度。`ChartSeries` 用同一批记录生成各系列的数值，`renderTooltip` 同时收到业务行和当前各系列的内容。

```kotlin
Table(records, stickyHeader = true, maxHeight = 280) {
    TableColumnGroup("访问量") {
        TableColumn("日期", width = 120, fixedSide = FixedColumn.Left) { it.date }
        TableColumn("网页", sortable = true) { it.web.toString() }
        TableColumn("桌面", sortable = true) { it.desktop.toString() }
    }
}
ChartContainer(
    data = records, label = { it.date },
    config = listOf(
        ChartSeries<Record>("web", "网页") { it.web.toFloat() },
        ChartSeries<Record>("desktop", "桌面") { it.desktop.toFloat() }
    ),
    renderTooltip = { row, values ->
        VStack { Label(row.date); for (value in values) Text(value.config.label + " " + value.value) }
    }
)
```

### 原生适配

- 开关的异步检查通过 `beforeChangeAsync` 接收候选值、原值和完成函数。调用完成函数返回允许或拒绝，等待期间重复点击会被忽略。原生 C# 也可提供 `Task<bool>`。
- 消息列表可用 `MessageScrollerItem(messageId, scrollAnchor = true)` 声明锚点。使用 `initialPosition = ScrollOrigin.LastAnchor` 控制初始位置，`onVisibilityChange` 返回锚点和可见消息标识。
- 面板使用 `PanelStorage` 注入布局存储。两面板可用 `first` 和 `second` 插槽，多面板可在 `ResizablePanelGroup` 中声明 `ResizablePanel` 和 `ResizableHandle`。
- 新增可选参数改变了 Kotlin 默认参数的编译签名。更新本地开发包后需重新编译调用方。

### 组件层可选配置

[原生适配测试](../tests/ShadcnAdapterChecks.kt)包含以下配置的可运行示例。Vue 和第三方库的配置由 Kotlin 属性、类型化回调、命名插槽或宿主服务承接。

#### 多面板和消息定位

```kotlin
var widths by state(listOf(180f, 40f, 30f))
var collapsed by state(false)
var position by state(ScrollPosition.LastAnchor)

// 在 ui 中声明
ResizablePanelGroup(layout = ::widths) {
    ResizablePanel(sizeUnit = PanelUnit.Pixels, minSize = 120f) { Text("目录") }
    ResizablePanel(minSize = 20f) { Text("正文") }
    ResizablePanel(collapsible = true, collapsed = ::collapsed) { Text("详情") }
}
MessageScrollerProvider(scrollPosition = ::position, height = 220) {
    for (i in 1..12) MessageScrollerItem("row-$i", scrollAnchor = i == 8) { Text("消息 $i") }
}
```

布局向量按 `order` 排序。每项沿用面板声明的单位。分隔柄占用的空间先从容器中扣除，像素项优先保留，百分比项在约束内按比例分配余量。可用空间不足以容纳全部最小值时，保留最小值。分隔柄的方向键调整大小，Enter 折叠或展开相邻可折叠面板，Shift + Enter 指定后一块。

`ScrollPosition.Start`、`End`、`LastAnchor` 和 `At(120f)` 可作为初值或在运行中写入。手动滚动回写端点或逻辑像素偏移。末尾没有锚点时，最后锚点回退到末尾。

#### 菜单、轮播和问卷

```kotlin
Menubar(
    options = listOf(
        Option("file", "文件", children = listOf(
            Option("save", "保存", shortcut = "Ctrl+S"),
            Option("recent", "最近打开", children = recentFiles)
        )),
        Option("view", "视图", children = listOf(
            Option("sidebar", "显示侧栏", menu = MenuOptions(checked = ::showSidebar))
        ))
    ),
    onSelect = { key -> handleCommand(key) }
)
```

`recentFiles` 为 `List<Option<String>>`。顶层键决定打开的菜单，条目键交给 `onSelect`。勾选、单选、禁用与子菜单展开状态可分别绑定。`MenuOptions(group = MenuGroupType.RadioGroup, modelValue = ::choice)` 创建单选组。

`CarouselOptions(slidesInView = 3, slidesToScroll = 2, align = SlideAlign.Center)` 每次跨两项。启用 `dragFree` 后，手势可以停在两项之间，`SlidePosition` 给出视口起点，`VisibleIndices` 包含部分可见的项。速度和缓动由原生组件计算，动画曲线与 Embla 可能有别。

`QuestionnaireItem.onUpdateStatus` 只在未答、已答、跳过三种状态间切换时触发。外部模型与自定义正文内的输入框、勾选框等也参与检测。表单验证是否通过由独立的 `onStatus` 报告。

#### 表单校验

```kotlin
Form(defaultValue = "", modelValue = ::email, asyncSchema = { value, request ->
    checkEmail(value) { error ->
        if (error != null) request.AddError("email", error)
        request.Complete()
    }
}, onSubmit = { save(it) }) {
    FormField("email", "", ::email, rules = rules<String>("required|email")) { field ->
        Input(field::value, type = InputType.Email)
    }
}
```

示例中的 `checkEmail` 和 `save` 是应用回调。同步校验可用 `validationSchema` 和 `fieldErrors`。字段可使用函数列表、`rules<String>(mapOf("min" to 3))` 或 `asyncRule`。异步请求需完成一次，调用 `Complete()` 或 `Reject(message)`。重置、改值、再次提交或卸载会让旧结果失效。C# 的 `Submit()` 只在同步通过时返回 true，异步结果看 `Pending` 和提交回调。

只在 `FieldSet` 上设置 `labelWidth = 84` 时，字段组按自身内容宽度在 448 逻辑像素处切换排列。显式指定 `orientation` 可固定方向。

#### 弹层、输入和通知

- `contentProps` 中可设 `ContentAttributes`、`InitialFocusNode`、`AutoSizeWidth`、`AutoSizeHeight`、`MatchAnchorWidth`、`MinPopupWidth`、`AllowAnchorPointerEvents`、`AlignToAnchorOrigin`、`OnDismissing` 和 `OverlayClosed`。定位参数在打开时读取。固定居中和停靠弹层保留自身的定位方式。
- `part { ... }` 提供标识、类名、样式、方向、焦点顺序、语义、事件及挂载回调。可传入消息列表的 `viewportAttributes`、`contentAttributes`、`spacerAttributes`。头像可配置 `ImageAttributes`、`SrcSet`、`SourceWidth` 和 `ResolveSource`，附件预览使用 `PreviewAttributes`。
- `Drawer(snapPoints = listOf(0.5f, "240px", "24rem"))` 可用 `activeSnapLength` 绑定字符串，保留原始单位。默认根字号为 16，数值 1 表示整个视口，字符串 `"1px"` 表示一个逻辑像素。
- 输入框按 `size` 和字体测量设置宽度。日期、周、月份、时间和颜色可用方向键调整当前段，Alt + ↓ 打开编辑器。软键盘提示和系统文件筛选的实际外观取决于设备。
- `ToastManager.Add(ToastMessage("上传中", "upload"))` 返回当前通知。设置 `Loading`、`Title`、`Variant` 后调用 `Update()`，或者以同一标识再次添加。可调用 `Pause()`、`Resume()`、`Dismiss()`。手动更新在窗口线程执行。使用 `manager.Track(message, task, "已上传", "上传失败")` 时，任务完成后自动切回窗口线程，已关闭或已更新的通知会忽略旧结果。
- 图表的 `scaleX`、`scaleY` 将数据映射到 0 至 1 的比例。`circles` 返回绘图区内的逻辑像素坐标。`triggerMap` 可按 `column`、`bar`、`.系列键`、`#节点标识` 或 `*` 匹配。图例支持明暗配色、图标和标签插槽。

#### 格式与语言

- `ConfigProvider(translations = mapOf("reka" to mapOf("calendarNext" to "下一月")))` 可以读取 `reka` 和 `messages` 字典。嵌套时优先使用最近提供的键。
- `NumberFormatOptions(locale = "zh-CN", maximumFractionDigits = 2, notation = NumberNotation.Compact)` 使用中文紧凑单位。其他区域的特殊单位或货币名称可通过 `formatValue` 和 `parseValue` 自定义。原生格式器基于 .NET 区域设置，未内置完整的 Intl 数据。
- `CodeToken("val", htmlStyle = mapOf("--shiki-light" to "#b91c1c", "--shiki-dark" to "#fca5a5"))` 使用当前主题对应的颜色。只解释单个标记的样式，不执行 HTML 或 JavaScript。

## 直接使用 C#

在已有的 `net11.0` 项目中运行 `dotnet package add WowUI.Shadcn --version 0.1.0-preview.2` 即可。新建项目时，也可以直接在空目录中保存以下 `Notifications.csproj` 和 `Program.cs`。

```xml
<Project Sdk="Microsoft.NET.Sdk">
  <PropertyGroup>
    <TargetFramework>net11.0</TargetFramework>
    <OutputType>Exe</OutputType>
  </PropertyGroup>
  <ItemGroup>
    <PackageReference Include="WowUI.Shadcn" Version="[0.1.0-preview.2]" />
  </ItemGroup>
</Project>
```

`Program.cs` 在内存中挂载开关并派发一次点击。运行 `dotnet run` 后，回调和开关状态都应为 `True`。

```csharp
using System;
using WowUI.Core;
using shadcn;

var arena = new NodeArena();
var theme = ShadTheme.Companion.Create(ShadStyle.Nova, ShadColor.Neutral, false, ShadColor.Neutral)
    .WithRadius(8f);
var enabled = false;
using var control = new Switch
{
    Label = "Notifications",
    Theme = theme,
    CheckedChanged = value => enabled = value
};
var node = control.Mount(arena, NodeId.None);
arena.DispatchEvent(node, EventKind.Click);
if (!enabled || !control.Checked) throw new InvalidOperationException();
Console.WriteLine($"回调={enabled}, 开关={control.Checked}");
control.Unmount(arena);
```

在 WowUI 桌面应用中调用 `ShadHosting.INSTANCE.UseShadcn(builder)` 注册默认主题。要使用上面创建的主题，可传入 `ShadHosting.INSTANCE.UseShadcn(builder, () => theme)`。

如果 C# 还需要 Kotlin 绑定中的公开类型，可以改为引用 `WowUI.Kotlin.Shadcn`。两种方式都无需安装 `DotKt.Sdk`、`DotKt.Toolchain` 或 Java。参见 [C# 读取 Kotlin 计算属性](nuget.md#c-调用-kotlin-绑定)。

通过 `Ui.Component(control).Bind(...)` 绑定参数时，WowUI 会在信号更新后自动调用 `OnParametersUpdated()`。直接修改已挂载实例的属性时，手动调用一次该方法即可刷新。

## 组件实现与兼容性

`0.1.0-preview.2` 使用 DotKt 将 [78 组组件](shadcn-components.md) 的 Kotlin 声明和实现直接编译到 `shadcn.dll`。C# 仍然使用 `using shadcn;`。kWoW 仍然导入 [`shadcn.kwow`](../src/shadcn.kwow) 中的 DSL，已有示例可以原样重新编译。

**从 `0.1.0-preview.1` 升级时，重新编译应用及依赖这些类型的库。** `0.1.0-preview.2` 调整了 CLR 元数据。普通属性、对象初始化器、事件回调及挂载方式仍然可用。C# 调用方需要留意以下变化。

| 操作 | `0.1.0-preview.2` 的 C# 写法 |
| --- | --- |
| 注册设计系统 | `ShadHosting.INSTANCE.UseShadcn(builder)` |
| 默认主题 | `ShadTheme.Companion.Light` 和 `ShadTheme.Companion.Dark` |
| 创建主题 | `var theme = ShadTheme.Companion.Create(ShadStyle.Vega, ShadColor.Blue, false, ShadColor.Neutral);` |
| 自定义主题 | `theme.WithColor(ColorToken.Primary, color).WithRadius(8f).WithCharts(ShadColor.Orange)` |
| 窗口主题回调 | `ShadHosting.INSTANCE.UseShadcn(builder, () => theme)` |
| 其他原静态工厂 | `Field.Companion.CreateSet(...)`、`Field.Companion.CheckRule(...)`、`ScrollPosition.Companion.At(50f)` |
| 日期和面板委托 | `DateChanged`、`DateRangeChanged`、`PanelSizeReader` 保留可空值。可直接传 lambda，持有旧 `Action` 或 `Func` 的代码可用 lambda 转接。 |

`ChartScale`、`ChartPoint`、`ScrollPosition` 和 `ShadChartColors` 改为 Kotlin 数据类。`ShadChartColors` 现在是引用类型。使用构造函数或上表中的主题方法创建副本，原有 C# record 的 `with` 和自动解构语法需要调整。

`WowUI.Shadcn` 自动还原 `DotKt.Stdlib` 0.9.44，同包带有 [`shadcn.interop.dll`](../src/shadcn/Interop/Clr.cs)，负责带可空值的 CLR 委托、宿主注册、结构体和数值转换、异步取消和帧调度。直接复制 DLL 时要同时部署这些文件。若在仓库中使用 `ProjectReference` 直接访问组件的委托类型，也需像[绑定工程](../src/shadcn.kwow/shadcn.kwow.csproj)一样引用 `Shadcn.Interop.csproj`。通过 NuGet 消费时只需一个组件包。

## 来源与范围

组件继承 WowUI 的 `WowComponent`，事件分发、布局、焦点和绘制由 WowUI 执行。视觉参考来自 [shadcn/ui 官方 React 项目](https://github.com/shadcn-ui/ui/tree/00d00f6a6c64c5854dcfa5be1351d9f00c57383c/apps/v4/registry)，固定在 `00d00f6a6c`。范围对应这一版注册表中的 [8 种风格](https://github.com/shadcn-ui/ui/blob/00d00f6a6c64c5854dcfa5be1351d9f00c57383c/apps/v4/registry/styles.tsx) 和 [24 套配色](https://github.com/shadcn-ui/ui/blob/00d00f6a6c64c5854dcfa5be1351d9f00c57383c/apps/v4/registry/themes.ts)。

[Styles.kt](../src/shadcn/Kotlin/Styles.kt) 和各控件把相应样式表映射为原生布局与样式。字体由系统提供，实际字形、抗锯齿、动效等与浏览器会有差别。组件范围以 Vue 参考库 0.7.1 的 78 组为准，参见[桌面实现的约定](shadcn-components.md#桌面实现的约定)。

[Kotlin 配色生成器](../tools/Build/Shadcn/Colors.kt) 把官方 OKLCH 值转换为 8 位 sRGB，超出范围的通道会裁剪。同步时将上游 `apps/v4/registry/themes.ts` 保存到本机，运行 `dotnet run --project tools/Build -- shadcn colors /path/to/themes.ts`，检查 [Palettes.g.kt](../src/shadcn/Kotlin/Palettes.g.kt) 的差异。加上 `--check` 可只比较结果。生成文件随仓库提交，常规构建无需 Node.js。随原生包分发的 [MIT 许可](../src/shadcn/SHADCN-LICENSE.txt) 适用于源自 shadcn/ui 的部分。
