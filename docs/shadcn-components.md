# shadcn 组件索引

[接入 kWoW 和 C#](shadcn.md) · [成员核对表](shadcn-api.md) · [341 项复核](shadcn-341.md) · [渲染对比](shadcn-render.md) · [图鉴源码](../samples/ShadcnGallery.kt) · [交互测试](../tests/ShadcnGalleryChecks.kt)

以下按 [@icecreamqaq/shadcn v0.7.1 组件目录](https://shadcn.icecreamqaq.com/components/) 的 78 组公开入口整理。名称链接到对应的 Vue 参考页，后两列分别链接到直接导出 C# API 的 Kotlin 类和 kWoW DSL 绑定。计数以组件组为单位，`TabPane`、`TableColumn`、`MenuItem` 等条目声明由父级管理。

运行 `dotnet run --project tools/Build -- run shadcn --route=/components`，从左侧选择页面。右上角可切换风格和配色，左下角控制深色模式。也可以直接运行 `dotnet run --project tools/Build -- run shadcn --route=/components/tables --dark` 查看深色表格页。

片段省略了外层 `ui` 块、属性声明和业务回调。`::name` 等表示与 `state` 委托属性双向绑定，`...` 表示自定义的插槽内容。需要同名按钮时显式导入 `shadcn.kwow.Button`。

## 基础与排版

`--route=/components/basics`

| 组件 | Kotlin 调用 | 组件声明与实现 | 绑定 |
| --- | --- | --- | --- |
| [Button](https://shadcn.icecreamqaq.com/components/button.html) | `Button("保存", Variant.Default) { save() }` | [Kotlin](../src/shadcn/Kotlin/Buttons.kt#L80) | [DSL](../src/shadcn.kwow/Controls.kt#L87) |
| [ButtonGroup](https://shadcn.icecreamqaq.com/components/button-group.html) | `ButtonGroup(separated = true) { Button("上一页") { back() } }` | [Kotlin](../src/shadcn/Kotlin/Containers.kt#L130) | [DSL](../src/shadcn.kwow/Content.kt#L48) |
| [Badge](https://shadcn.icecreamqaq.com/components/badge.html) | `Badge("草稿", Variant.Secondary)` | [Kotlin](../src/shadcn/Kotlin/Display.kt#L201) | [DSL](../src/shadcn.kwow/Display.kt#L39) |
| [Kbd](https://shadcn.icecreamqaq.com/components/kbd.html) | `Kbd(listOf("⌘", "K"))` | [Kotlin](../src/shadcn/Kotlin/Display.kt#L231) | [DSL](../src/shadcn.kwow/Display.kt#L46) |
| [Card](https://shadcn.icecreamqaq.com/components/card.html) | `Card(title = "账户", description = "个人资料") { Text("内容") }` | [Kotlin](../src/shadcn/Kotlin/Display.kt#L12) | [DSL](../src/shadcn.kwow/Display.kt#L9) |
| [Typography](https://shadcn.icecreamqaq.com/components/typography.html) | `Typography("观测站", TypographyVariant.H2)` | [Kotlin](../src/shadcn/Kotlin/Content.kt#L39) | [DSL](../src/shadcn.kwow/Content.kt#L165) |
| [Label](https://shadcn.icecreamqaq.com/components/label.html) | `Label("显示名称")` | [Kotlin](../src/shadcn/Kotlin/Display.kt#L249) | [DSL](../src/shadcn.kwow/Display.kt#L61) |
| [Separator](https://shadcn.icecreamqaq.com/components/separator.html) | `Separator()` | [Kotlin](../src/shadcn/Kotlin/Display.kt#L271) | [DSL](../src/shadcn.kwow/Display.kt#L70) |
| [Avatar](https://shadcn.icecreamqaq.com/components/avatar.html) | `Avatar(fallback = "林", size = 36)` | [Kotlin](../src/shadcn/Kotlin/Content.kt#L86) | [DSL](../src/shadcn.kwow/Content.kt#L169) |
| [Skeleton](https://shadcn.icecreamqaq.com/components/skeleton.html) | `Skeleton(height = 16)` | [Kotlin](../src/shadcn/Kotlin/Content.kt#L218) | [DSL](../src/shadcn.kwow/Content.kt#L181) |
| [Spinner](https://shadcn.icecreamqaq.com/components/spinner.html) | `Spinner("加载中")` | [Kotlin](../src/shadcn/Kotlin/Content.kt#L246) | [DSL](../src/shadcn.kwow/Content.kt#L188) |
| [Alert](https://shadcn.icecreamqaq.com/components/alert.html) | `Alert("本地预览", "无需联网")` | [Kotlin](../src/shadcn/Kotlin/Display.kt#L122) | [DSL](../src/shadcn.kwow/Display.kt#L22) |

## 输入与校验

`--route=/components/inputs`

| 组件 | Kotlin 调用 | 组件声明与实现 | 绑定 |
| --- | --- | --- | --- |
| [Form](https://shadcn.icecreamqaq.com/components/form.html) | `Form(submitLabel = "保存", onSubmit = { save() }) { ... }` | [Kotlin](../src/shadcn/Kotlin/Form.kt#L293) | [DSL](../src/shadcn.kwow/Content.kt#L310) |
| [Field](https://shadcn.icecreamqaq.com/components/field.html) | `Field("姓名", validate = { if (name.isBlank()) "请填写姓名" else null }) { Input(::name) }` | [Kotlin](../src/shadcn/Kotlin/Form.kt#L88) | [DSL](../src/shadcn.kwow/Content.kt#L290) |
| [Input](https://shadcn.icecreamqaq.com/components/input.html) | `Input(::name, placeholder = "姓名", clearable = true)` | [Kotlin](../src/shadcn/Kotlin/Input.kt#L77) | [DSL](../src/shadcn.kwow/Controls.kt#L192) |
| [Textarea](https://shadcn.icecreamqaq.com/components/textarea.html) | `Textarea(::note, showCount = true)` | [Kotlin](../src/shadcn/Kotlin/Input.kt#L85) | [DSL](../src/shadcn.kwow/Controls.kt#L222) |
| [NumberField](https://shadcn.icecreamqaq.com/components/number-field.html) | `NumberField(::amount, min = 0.0, max = 100.0, step = 0.5)` | [Kotlin](../src/shadcn/Kotlin/Editors.kt#L298) | [DSL](../src/shadcn.kwow/Data.kt#L271) |
| [TagsInput](https://shadcn.icecreamqaq.com/components/tags-input.html) | `TagsInput(::tags, max = 4)` | [Kotlin](../src/shadcn/Kotlin/Editors.kt#L469) | [DSL](../src/shadcn.kwow/Data.kt#L307) |
| [InputOtp](https://shadcn.icecreamqaq.com/components/input-otp.html) | `InputOtp(::code, maxlength = 6)` | [Kotlin](../src/shadcn/Kotlin/Editors.kt#L57) | [DSL](../src/shadcn.kwow/Data.kt#L190) |
| [PinInput](https://shadcn.icecreamqaq.com/components/pin-input.html) | `PinInput(::pin, length = 4, mask = true)` | [Kotlin](../src/shadcn/Kotlin/Editors.kt#L285) | [DSL](../src/shadcn.kwow/Data.kt#L214) |
| [Checkbox](https://shadcn.icecreamqaq.com/components/checkbox.html) | `Checkbox(::enabled, label = "启用")` | [Kotlin](../src/shadcn/Kotlin/Buttons.kt#L338) | [DSL](../src/shadcn.kwow/Controls.kt#L115) |
| [Switch](https://shadcn.icecreamqaq.com/components/switch.html) | `Switch(::enabled, label = "同步")` | [Kotlin](../src/shadcn/Kotlin/Buttons.kt#L394) | [DSL](../src/shadcn.kwow/Controls.kt#L146) |
| [Toggle](https://shadcn.icecreamqaq.com/components/toggle.html) | `Toggle(::enabled, "加粗", Variant.Outline)` | [Kotlin](../src/shadcn/Kotlin/Buttons.kt#L305) | [DSL](../src/shadcn.kwow/Controls.kt#L163) |
| [Slider](https://shadcn.icecreamqaq.com/components/slider.html) | `Slider(::level, step = 5f)` | [Kotlin](../src/shadcn/Kotlin/Slider.kt#L9) | [DSL](../src/shadcn.kwow/Controls.kt#L246) |
| [Progress](https://shadcn.icecreamqaq.com/components/progress.html) | `Progress(showText = true) { level }` | [Kotlin](../src/shadcn/Kotlin/Display.kt#L282) | [DSL](../src/shadcn.kwow/Display.kt#L76) |

## 选择与命令

`--route=/components/choices`

| 组件 | Kotlin 调用 | 组件声明与实现 | 绑定 |
| --- | --- | --- | --- |
| [Select](https://shadcn.icecreamqaq.com/components/select.html) | `Select(::port, options = locations)` | [Kotlin](../src/shadcn/Kotlin/Menus.kt#L24) | [DSL](../src/shadcn.kwow/Menus.kt#L135) |
| [NativeSelect](https://shadcn.icecreamqaq.com/components/native-select.html) | `NativeSelect(::port, options = locations)` | [Kotlin](../src/shadcn/Kotlin/Menus.kt#L655) | [DSL](../src/shadcn.kwow/Menus.kt#L175) |
| [Combobox](https://shadcn.icecreamqaq.com/components/combobox.html) | `Combobox(::port, options = locations, search = ::query)` | [Kotlin](../src/shadcn/Kotlin/Menus.kt#L622) | [DSL](../src/shadcn.kwow/Menus.kt#L198) |
| [Command](https://shadcn.icecreamqaq.com/components/command.html) | `Command("搜索命令", options = actions, onSelect = { runAction(it) })` | [Kotlin](../src/shadcn/Kotlin/Menus.kt#L636) | [DSL](../src/shadcn.kwow/Menus.kt#L247) |
| [RadioGroup](https://shadcn.icecreamqaq.com/components/radio-group.html) | `RadioGroup(::port, options = locations)` | [Kotlin](../src/shadcn/Kotlin/Selection.kt#L159) | [DSL](../src/shadcn.kwow/Selection.kt#L153) |
| [CheckboxGroup](https://shadcn.icecreamqaq.com/components/checkbox-group.html) | `CheckboxGroup(::ports, locations, max = 2)` | [Kotlin](../src/shadcn/Kotlin/Groups.kt#L107) | [DSL](../src/shadcn.kwow/Groups.kt#L158) |
| [ToggleGroup](https://shadcn.icecreamqaq.com/components/toggle-group.html) | `ToggleGroup(::ports, locations)` | [Kotlin](../src/shadcn/Kotlin/Groups.kt#L235) | [DSL](../src/shadcn.kwow/Groups.kt#L183) |

## 布局与容器

`--route=/components/layout`

| 组件 | Kotlin 调用 | 组件声明与实现 | 绑定 |
| --- | --- | --- | --- |
| [Accordion](https://shadcn.icecreamqaq.com/components/accordion.html) | `Accordion(::opened) { AccordionItem("help", "帮助") { Text("说明") } }` | [Kotlin](../src/shadcn/Kotlin/Groups.kt#L248) | [DSL](../src/shadcn.kwow/Groups.kt#L274) |
| [Collapsible](https://shadcn.icecreamqaq.com/components/collapsible.html) | `Collapsible(::open, trigger = "详情") { Text("更多") }` | [Kotlin](../src/shadcn/Kotlin/Selection.kt#L260) | [DSL](../src/shadcn.kwow/Selection.kt#L175) |
| [Carousel](https://shadcn.icecreamqaq.com/components/carousel.html) | `Carousel(loop = true) { CarouselItem { Text("第一页") } }` | [Kotlin](../src/shadcn/Kotlin/Pages.kt#L24) | [DSL](../src/shadcn.kwow/Groups.kt#L459) |
| [AspectRatio](https://shadcn.icecreamqaq.com/components/aspect-ratio.html) | `AspectRatio(16f / 9f) { ... }` | [Kotlin](../src/shadcn/Kotlin/Containers.kt#L119) | [DSL](../src/shadcn.kwow/Content.kt#L45) |
| [Watermark](https://shadcn.icecreamqaq.com/components/watermark.html) | `Watermark("预览") { ... }` | [Kotlin](../src/shadcn/Kotlin/Containers.kt#L530) | [DSL](../src/shadcn.kwow/Content.kt#L96) |
| [ResizablePanelGroup](https://shadcn.icecreamqaq.com/components/resizable.html) | `ResizablePanelGroup(::width, first = { ... }, second = { ... })` | [Kotlin](../src/shadcn/Kotlin/Panels.kt#L14) | [DSL](../src/shadcn.kwow/Content.kt#L107) |
| [ScrollArea](https://shadcn.icecreamqaq.com/components/scroll-area.html) | `ScrollArea(height = 240) { ... }` | [Kotlin](../src/shadcn/Kotlin/Containers.kt#L162) | [DSL](../src/shadcn.kwow/Content.kt#L57) |
| [Item](https://shadcn.icecreamqaq.com/components/item.html) | `Item("日报", description = "点击查看", outline = true)` | [Kotlin](../src/shadcn/Kotlin/Content.kt#L506) | [DSL](../src/shadcn.kwow/Content.kt#L249) |
| [Empty](https://shadcn.icecreamqaq.com/components/empty.html) | `Empty("暂无数据", "请稍后再试")` | [Kotlin](../src/shadcn/Kotlin/Content.kt#L495) | [DSL](../src/shadcn.kwow/Content.kt#L237) |

## 菜单与导航

`--route=/components/menus`

| 组件 | Kotlin 调用 | 组件声明与实现 | 绑定 |
| --- | --- | --- | --- |
| [Menubar](https://shadcn.icecreamqaq.com/components/menubar.html) | `Menubar { DropdownMenu("文件", options = actions) }` | [Kotlin](../src/shadcn/Kotlin/Menus.kt#L994) | [DSL](../src/shadcn.kwow/Menus.kt#L583) |
| [DropdownMenu](https://shadcn.icecreamqaq.com/components/dropdown-menu.html) | `DropdownMenu("操作", options = actions, onSelect = { runAction(it) })` | [Kotlin](../src/shadcn/Kotlin/Menus.kt#L676) | [DSL](../src/shadcn.kwow/Menus.kt#L284) |
| [ContextMenu](https://shadcn.icecreamqaq.com/components/context-menu.html) | `ContextMenu("右键打开", options = actions)` | [Kotlin](../src/shadcn/Kotlin/Menus.kt#L695) | [DSL](../src/shadcn.kwow/Menus.kt#L305) |
| [NavigationMenu](https://shadcn.icecreamqaq.com/components/navigation-menu.html) | `NavigationMenu(::active, destinations)` | [Kotlin](../src/shadcn/Kotlin/Menus.kt#L858) | [DSL](../src/shadcn.kwow/Menus.kt#L542) |
| [Menu](https://shadcn.icecreamqaq.com/components/menu.html) | `Menu(::active) { SubMenu("all", "全部") { MenuItem("docs", "资料") } }` | [Kotlin](../src/shadcn/Kotlin/Menus.kt#L700) | [DSL](../src/shadcn.kwow/Menus.kt#L535) |
| [Sidebar](https://shadcn.icecreamqaq.com/components/sidebar.html) | `Sidebar(::active, destinations, open = ::expanded)` | [Kotlin](../src/shadcn/Kotlin/Menus.kt#L942) | [DSL](../src/shadcn.kwow/Menus.kt#L564) |
| [Breadcrumb](https://shadcn.icecreamqaq.com/components/breadcrumb.html) | `Breadcrumb(destinations, ::active)` | [Kotlin](../src/shadcn/Kotlin/Groups.kt#L333) | [DSL](../src/shadcn.kwow/Groups.kt#L310) |
| [Tabs](https://shadcn.icecreamqaq.com/components/tabs.html) | `Tabs(::active) { TabPane("docs", "资料") { ... } }` | [Kotlin](../src/shadcn/Kotlin/Selection.kt#L100) | [DSL](../src/shadcn.kwow/Selection.kt#L97) |
| [Stepper](https://shadcn.icecreamqaq.com/components/stepper.html) | `Stepper(::active, destinations, linear = true)` | [Kotlin](../src/shadcn/Kotlin/Groups.kt#L376) | [DSL](../src/shadcn.kwow/Groups.kt#L345) |
| [Pagination](https://shadcn.icecreamqaq.com/components/pagination.html) | `Pagination(total = 95, page = ::page, itemsPerPage = 10)` | [Kotlin](../src/shadcn/Kotlin/Groups.kt#L478) | [DSL](../src/shadcn.kwow/Groups.kt#L376) |

## 日历与日期

`--route=/components/dates`

| 组件 | Kotlin 调用 | 组件声明与实现 | 绑定 |
| --- | --- | --- | --- |
| [ConfigProvider](https://shadcn.icecreamqaq.com/components/config-provider.html) | `ConfigProvider(locale = "en-US") { ... }` | [Kotlin](../src/shadcn/Kotlin/Containers.kt#L36) | [DSL](../src/shadcn.kwow/Content.kt#L32) |
| [Calendar](https://shadcn.icecreamqaq.com/components/calendar.html) | `Calendar(::date, weekStartsOn = 1)` | [Kotlin](../src/shadcn/Kotlin/Dates.kt#L58) | [DSL](../src/shadcn.kwow/Data.kt#L55) |
| [RangeCalendar](https://shadcn.icecreamqaq.com/components/range-calendar.html) | `RangeCalendar(::start, ::end, maximumDays = 14)` | [Kotlin](../src/shadcn/Kotlin/Dates.kt#L476) | [DSL](../src/shadcn.kwow/Data.kt#L127) |
| [DatePicker](https://shadcn.icecreamqaq.com/components/date-picker.html) | `DatePicker(::day, placeholder = "选择日期")` | [Kotlin](../src/shadcn/Kotlin/Dates.kt#L538) | [DSL](../src/shadcn.kwow/Data.kt#L86) |

## 表格与图表

`--route=/components/tables`

| 组件 | Kotlin 调用 | 组件声明与实现 | 绑定 |
| --- | --- | --- | --- |
| [Table](https://shadcn.icecreamqaq.com/components/table.html) | `Table(rows) { TableColumn("姓名", sortable = true) { it.name } }` | [Kotlin](../src/shadcn/Kotlin/Tables.kt#L16) | [DSL](../src/shadcn.kwow/Data.kt#L471) |
| [DataTable](https://shadcn.icecreamqaq.com/components/data-table.html) | `DataTable(rows, query = ::query) { TableColumn("姓名") { it.name } }` | [Kotlin](../src/shadcn/Kotlin/Tables.kt#L382) | [DSL](../src/shadcn.kwow/Data.kt#L480) |
| [ChartContainer](https://shadcn.icecreamqaq.com/components/chart.html) | `ChartContainer(listOf("一", "二"), listOf(8f, 13f))` | [Kotlin](../src/shadcn/Kotlin/ChartContainer.kt#L134) | [DSL](../src/shadcn.kwow/Content.kt#L356) |

## 浮层与反馈

`--route=/components/overlays`

| 组件 | Kotlin 调用 | 组件声明与实现 | 绑定 |
| --- | --- | --- | --- |
| [Dialog](https://shadcn.icecreamqaq.com/components/dialog.html) | `Dialog("资料", title = "编辑资料", open = ::open) { ... }` | [Kotlin](../src/shadcn/Kotlin/Popover.kt#L139) | [DSL](../src/shadcn.kwow/Overlays.kt#L31) |
| [AlertDialog](https://shadcn.icecreamqaq.com/components/alert-dialog.html) | `AlertDialog("归档", "确认归档？", onConfirm = { archive() })` | [Kotlin](../src/shadcn/Kotlin/Popover.kt#L154) | [DSL](../src/shadcn.kwow/Overlays.kt#L53) |
| [Drawer](https://shadcn.icecreamqaq.com/components/drawer.html) | `Drawer("打开", "阅读偏好", side = Side.Bottom) { ... }` | [Kotlin](../src/shadcn/Kotlin/Popover.kt#L261) | [DSL](../src/shadcn.kwow/Overlays.kt#L71) |
| [Sheet](https://shadcn.icecreamqaq.com/components/sheet.html) | `Sheet("更多", "通知设置", side = Side.Right) { ... }` | [Kotlin](../src/shadcn/Kotlin/Popover.kt#L242) | [DSL](../src/shadcn.kwow/Overlays.kt#L104) |
| [Popover](https://shadcn.icecreamqaq.com/components/popover.html) | `Popover("摘要", title = "最近七天") { ... }` | [Kotlin](../src/shadcn/Kotlin/Popover.kt#L17) | [DSL](../src/shadcn.kwow/Overlays.kt#L117) |
| [HoverCard](https://shadcn.icecreamqaq.com/components/hover-card.html) | `HoverCard("用户", title = "林舟", description = "维护者")` | [Kotlin](../src/shadcn/Kotlin/Popover.kt#L412) | [DSL](../src/shadcn.kwow/Overlays.kt#L129) |
| [Tooltip](https://shadcn.icecreamqaq.com/components/tooltip.html) | `Tooltip("保存到本地", trigger = "帮助")` | [Kotlin](../src/shadcn/Kotlin/Popover.kt#L452) | [DSL](../src/shadcn.kwow/Overlays.kt#L141) |
| [Toast](https://shadcn.icecreamqaq.com/components/toast.html) | `Toast("提示", "已保存", duration = 1800)` | [Kotlin](../src/shadcn/Kotlin/Toast.kt#L9) | [DSL](../src/shadcn.kwow/Overlays.kt#L161) |
| [Toaster](https://shadcn.icecreamqaq.com/components/sonner.html) | `Toaster().Ref { toaster = it }` | [Kotlin](../src/shadcn/Kotlin/Toast.kt#L370) | [DSL](../src/shadcn.kwow/Overlays.kt#L181) |
| [Tour](https://shadcn.icecreamqaq.com/components/tour.html) | `Tour(listOf(TourStep("target-id", "操作提示")), "开始引导")` | [Kotlin](../src/shadcn/Kotlin/Preview.kt#L21) | [DSL](../src/shadcn.kwow/Overlays.kt#L226) |

## 消息与文件

`--route=/components/media`

| 组件 | Kotlin 调用 | 组件声明与实现 | 绑定 |
| --- | --- | --- | --- |
| [MessageScroller](https://shadcn.icecreamqaq.com/components/message-scroller.html) | `MessageScroller(height = 240, autoScroll = true) { ... }` | [Kotlin](../src/shadcn/Kotlin/Containers.kt#L325) | [DSL](../src/shadcn.kwow/Content.kt#L68) |
| [Marker](https://shadcn.icecreamqaq.com/components/marker.html) | `Marker("今天")` | [Kotlin](../src/shadcn/Kotlin/Messages.kt#L115) | [DSL](../src/shadcn.kwow/Content.kt#L352) |
| [Message](https://shadcn.icecreamqaq.com/components/message.html) | `Message(header = "林舟", time = "10:15") { ... }` | [Kotlin](../src/shadcn/Kotlin/Messages.kt#L11) | [DSL](../src/shadcn.kwow/Content.kt#L326) |
| [Bubble](https://shadcn.icecreamqaq.com/components/bubble.html) | `Bubble("收到", end = true)` | [Kotlin](../src/shadcn/Kotlin/Messages.kt#L53) | [DSL](../src/shadcn.kwow/Content.kt#L338) |
| [Attachment](https://shadcn.icecreamqaq.com/components/attachment.html) | `Attachment("记录.txt", "12 KB") { preview() }` | [Kotlin](../src/shadcn/Kotlin/Content.kt#L508) | [DSL](../src/shadcn.kwow/Content.kt#L269) |
| [Upload](https://shadcn.icecreamqaq.com/components/upload.html) | `Upload(multiple = true, limit = 3) { file -> enqueue(file) }` | [Kotlin](../src/shadcn/Kotlin/Editors.kt#L641) | [DSL](../src/shadcn.kwow/Data.kt#L337) |
| [ImageViewer](https://shadcn.icecreamqaq.com/components/image-viewer.html) | `ImageViewer(images, trigger = "预览")` | [Kotlin](../src/shadcn/Kotlin/Preview.kt#L191) | [DSL](../src/shadcn.kwow/Overlays.kt#L248) |
| [CodeBlock](https://shadcn.icecreamqaq.com/components/code-block.html) | `CodeBlock(source, title = "Main.kt", lineNumbers = true)` | [Kotlin](../src/shadcn/Kotlin/Content.kt#L271) | [DSL](../src/shadcn.kwow/Content.kt#L191) |

## 问卷与步骤

`--route=/components/survey`

| 组件 | Kotlin 调用 | 组件声明与实现 | 绑定 |
| --- | --- | --- | --- |
| [Questionnaire](https://shadcn.icecreamqaq.com/components/questionnaire.html) | `Questionnaire(onSubmit = { save() }) { QuestionnaireItem("姓名") { Input(::name) } }` | [Kotlin](../src/shadcn/Kotlin/Pages.kt#L390) | [DSL](../src/shadcn.kwow/Groups.kt#L493) |
| [Trace](https://shadcn.icecreamqaq.com/components/trace.html) | `Trace(defaultValue = listOf("read")) { TraceLine("read", "读取", "完成") }` | [Kotlin](../src/shadcn/Kotlin/Groups.kt#L323) | [DSL](../src/shadcn.kwow/Groups.kt#L290) |

## 桌面实现的约定

- **选项与集合**　`Option(value, label, disabled)` 保留值类型。多选使用 `Select(::ports, multiple = true, options = locations, max = 2)`，模型为 `List<T>`。折叠组用键列表表示打开的条目。条目数量或结构变化时用 `Dynamic` 重建对应组。
- **日期与文本**　日期使用 `System.DateOnly`。范围开始和结束是两个可空属性，第一次点击会清除结束日期。验证码和 PIN 以数字字符串存储，可保留前导零。遮挡只作用于显示。
- **表格与图表**　`TableColumn` 的取值函数返回文本，排序优先识别整列数字，筛选和排序后的回调仍然传递原始记录。可自定义单元格并设置行列跨度。`DataTable` 提供本地筛选，`ChartContainer` 提供单系列和多系列非负数柱状图、图例、十字线和提示框，也能接收自定义图表内容。
- **浮层与通知**　`Dialog`、`Drawer`、`Sheet` 等允许用 `.slot("trigger") { ... }` 替换触发器。可在 `footer` 插槽里把绑定的 `open` 属性改为 `false` 来关闭。通过 `Toaster().Ref { toaster = it }` 捕获实例后调用 `toaster.Notify("已保存", "更改已生效")` 排队显示通知。
- **平台服务**　`NativeSelect` 使用 WowUI 浮层和键盘定位。图片通过宿主图片管线加载。`Upload` 调用系统文件选择器，把 `SelectedFileInfo` 逐个传给同步 `request`。异步传输可设置原生 `Request(file, token)`，返回 `Task`。控件跟踪进行中的任务，支持失败重试并在移除时请求取消。应用负责实际传输、响应取消令牌和报告字节进度。
- **范围**　这里对齐组件组、常用交互和插槽语义。表单使用本地验证回调。没有直接运行 Reka UI、VeeValidate、TanStack Table 或浏览器 DOM，也没有逐项移植参考组件的全部可选属性、动效及 Web 专用事件。
