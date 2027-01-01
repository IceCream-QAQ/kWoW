# Ant Design 控件索引

[项目首页](../README.md) · [NuGet 安装](nuget.md) · [开发指南](guide.md) · [图鉴源码](../samples/catalog)

运行 `dotnet run --project tools/Build -- run catalog` 打开图鉴。左侧支持按 Kotlin 函数名或中文控件名搜索，点击结果可在页面顶部查看调用片段。每页都有重置按钮、可折叠代码和本页控件索引。切换页面、主题或语言会保留由页面模型持有的状态。

下表覆盖 [WowUI.AntDesign 0.2.1](https://github.com/joesdu/wow-ui/tree/c75cf9f8facfec4cf363bb0f5d126acf7ec26062/src/WowUI.AntDesign) 中 102 个公开、非抽象的 `WowComponent` 子类。泛型类型按声明计一次，复合组件的面板、表单项和宿主分别计入。Mobile、Charts、X 和 Web3 是独立的包。

## 使用约定

已有 [Kotlin 桌面项目](../README.md#写一个计数器)可以在 `.csproj` 所在目录安装 [WowUI.Kotlin.AntDesign](https://www.nuget.org/packages/WowUI.Kotlin.AntDesign/0.1.0-preview.2)，然后将 `Main.kt` 替换为[音量设置示例](guide.md#ant-design)。

```sh
dotnet package add WowUI.Kotlin.AntDesign --version 0.1.0-preview.2
```

在应用启动时调用 `builder.antDesign()`，在视图文件中导入 `wowui.kotlin.antdesign.*`。表格中的片段展示调用形式，参数、状态属性和回调由所在视图提供。点击控件名可查看封装源码，点击页面标题可查看完整示例。

- 普通参数在挂载时读取。使用 `::property` 进行双向绑定，使用 `.Bind { ... }` 将其他信号同步到原生属性。原生枚举和选项记录仍使用 `WowUI.AntDesign` 命名空间。
- 对返回的节点调用 `.Configure { ... }` 指定额外参数，或用 `.Ref { ... }` 获取挂载后的实例。`AntSplitter` 的嵌套 `AntSplitterPanel` 使用专用作用域。
- `antItems()` 把 Kotlin 集合转成 CLR 列表。创建树节点、级联子选项等嵌套记录时也可使用它。
- `AntMessageHost` 和 `AntNotificationHost` 管理通知。`AntApp` 也会提供自己的上下文。上传控件提供文件选择和回调，图鉴中的 `FileSelector` 使用本地样例。

## [海岸工作室](../samples/catalog/Studio.kt)

`dotnet run --project tools/Build -- run catalog --route=/studio`

调整右侧控件，看看灯塔、帆船和海面的变化。

| 控件 | 中文名 | Kotlin 调用片段 |
| --- | --- | --- |
| [`AntSwitch`](../src/WowUI.Kotlin.AntDesign/Controls.kt) | 开关 | `AntSwitch(::sunset)` |
| [`AntCheckbox`](../src/WowUI.Kotlin.AntDesign/Controls.kt) | 复选框 | `AntCheckbox("Sailboat", ::boat)` |
| [`AntSlider`](../src/WowUI.Kotlin.AntDesign/Controls.kt) | 滑动输入条 | `AntSlider(::altitude, min = 0f, max = 100f)` |
| [`AntSelect`](../src/WowUI.Kotlin.AntDesign/Selection.kt) | 选择器 | `AntSelect(options, ::weather, search = true)` |
| [`AntTag`](../src/WowUI.Kotlin.AntDesign/Display.kt) | 标签 | `AntTag("Online", AntTagColor.Success)` |
| [`AntDivider`](../src/WowUI.Kotlin.AntDesign/Display.kt) | 分割线 | `AntDivider("Details", dashed = true)` |

## [按钮与排版](../samples/catalog/Basics.kt)

`dotnet run --project tools/Build -- run catalog --route=/basics`

试用不同层级的文字与操作，点击任一按钮可查看响应。

| 控件 | 中文名 | Kotlin 调用片段 |
| --- | --- | --- |
| [`AntTitle`](../src/WowUI.Kotlin.AntDesign/Presentation.kt) | 标题 | `AntTitle("Cape Light", level = 3)` |
| [`AntText`](../src/WowUI.Kotlin.AntDesign/Presentation.kt) | 文本 | `AntText("Ready", strong = true)` |
| [`AntParagraph`](../src/WowUI.Kotlin.AntDesign/Presentation.kt) | 段落 | `AntParagraph("Inspection log", ellipsis = true)` |
| [`AntIcon`](../src/WowUI.Kotlin.AntDesign/Presentation.kt) | 图标 | `AntIcon(AntIconName.Home, size = 20)` |
| [`AntButton`](../src/WowUI.Kotlin.AntDesign/Controls.kt) | 按钮 | `AntButton("Save", AntButtonType.Primary) { saved++ }` |
| [`AntLink`](../src/WowUI.Kotlin.AntDesign/Controls.kt) | 链接 | `AntLink("Details") { showDetails = true }` |
| [`AntFloatButton`](../src/WowUI.Kotlin.AntDesign/Presentation.kt) | 悬浮按钮 | `AntFloatButton(AntIconName.Heart) { favorite = true }` |
| [`AntFloatButtonGroup`](../src/WowUI.Kotlin.AntDesign/Presentation.kt) | 悬浮按钮组 | `AntFloatButtonGroup { AntFloatButton(AntIconName.Edit) { edit() } }` |
| [`AntBackTop`](../src/WowUI.Kotlin.AntDesign/Navigation.kt) | 回到顶部 | `AntBackTop(target = controller, threshold = 200)` |

## [布局与栅格](../samples/catalog/Basics.kt)

`dotnet run --project tools/Build -- run catalog --route=/layout`

拖动分隔条调整面板宽度，对比 24 栅格和瀑布流。

| 控件 | 中文名 | Kotlin 调用片段 |
| --- | --- | --- |
| [`AntSpace`](../src/WowUI.Kotlin.AntDesign/Layout.kt) | 间距 | `AntSpace(12) { AntText("A"); AntText("B") }` |
| [`AntSpaceCompact`](../src/WowUI.Kotlin.AntDesign/Layout.kt) | 紧凑排列 | `AntSpaceCompact { AntButton("−") { n-- }; AntButton("+") { n++ } }` |
| [`AntFlex`](../src/WowUI.Kotlin.AntDesign/Layout.kt) | 弹性布局 | `AntFlex(16, vertical = true) { AntText("Hello") }` |
| [`AntRow`](../src/WowUI.Kotlin.AntDesign/Layout.kt) | 栅格行 | `AntRow(gutter = 10) { AntCol(8) { Text("8 / 24") } }` |
| [`AntCol`](../src/WowUI.Kotlin.AntDesign/Layout.kt) | 栅格列 | `AntCol(16, offset = 4) { Text("16 / 24") }` |
| [`AntSplitter`](../src/WowUI.Kotlin.AntDesign/Layout.kt) | 分隔面板 | `AntSplitter(720) { AntSplitterPanel { left() }; AntSplitterPanel { right() } }` |
| [`AntSplitterPanel`](../src/WowUI.Kotlin.AntDesign/Layout.kt) | 分隔子面板 | `AntSplitterPanel(size = 300, min = 100) { Text("Pane") }` |
| [`AntMasonry`](../src/WowUI.Kotlin.AntDesign/Layout.kt) | 瀑布流 | `AntMasonry(items, height = { it.height }) { item -> Text(item.name) }` |

## [窗口与页面](../samples/catalog/Basics.kt)

`dotnet run --project tools/Build -- run catalog --route=/window`

在嵌入式窗口中收起侧栏，切换局部控件尺寸。

| 控件 | 中文名 | Kotlin 调用片段 |
| --- | --- | --- |
| [`AntLayout`](../src/WowUI.Kotlin.AntDesign/Layout.kt) | 页面布局 | `AntLayout(hasSider = true) { AntLayoutSider { Text("Menu") } }` |
| [`AntLayoutSider`](../src/WowUI.Kotlin.AntDesign/Layout.kt) | 侧边栏 | `AntLayoutSider(160, collapsible = true) { Text("Menu") }` |
| [`AntLayoutHeader`](../src/WowUI.Kotlin.AntDesign/Layout.kt) | 页头 | `AntLayoutHeader { Text("Header") }` |
| [`AntLayoutContent`](../src/WowUI.Kotlin.AntDesign/Layout.kt) | 内容区 | `AntLayoutContent { Text("Body") }` |
| [`AntLayoutFooter`](../src/WowUI.Kotlin.AntDesign/Layout.kt) | 页脚 | `AntLayoutFooter { Text("Footer") }` |
| [`AntWindowTitleBar`](../src/WowUI.Kotlin.AntDesign/Layout.kt) | 窗口标题栏 | `AntWindowTitleBar("kWoW", AntIconName.Appstore)` |
| [`AntAffix`](../src/WowUI.Kotlin.AntDesign/Layout.kt) | 固钉 | `AntAffix(offset = 8, target = controller) { AntTag("Pinned") }` |
| [`AntConfigProvider`](../src/WowUI.Kotlin.AntDesign/Layout.kt) | 全局配置 | `AntConfigProvider(size = AntControlSize.Small) { AntInput("Name", ::name) }` |

## [导航与步骤](../samples/catalog/Navigation.kt)

`dotnet run --project tools/Build -- run catalog --route=/navigation`

点击菜单或锚点切换站点，体验不同的操作入口。

| 控件 | 中文名 | Kotlin 调用片段 |
| --- | --- | --- |
| [`AntAnchor`](../src/WowUI.Kotlin.AntDesign/Navigation.kt) | 锚点 | `AntAnchor(items, ::anchor)` |
| [`AntBreadcrumb`](../src/WowUI.Kotlin.AntDesign/Navigation.kt) | 面包屑 | `AntBreadcrumb(items) { selected = it.Title }` |
| [`AntMenu`](../src/WowUI.Kotlin.AntDesign/Navigation.kt) | 菜单 | `AntMenu(items, ::selected, AntMenuMode.Horizontal)` |
| [`AntDropdown`](../src/WowUI.Kotlin.AntDesign/Navigation.kt) | 下拉菜单 | `AntDropdown(items, { action = it.Key }) { Text("Options") }` |
| [`AntDropdownButton`](../src/WowUI.Kotlin.AntDesign/Navigation.kt) | 下拉按钮 | `AntDropdownButton("Save", items, { action = it.Key }) { save() }` |
| [`AntSteps`](../src/WowUI.Kotlin.AntDesign/Navigation.kt) | 步骤条 | `AntSteps(steps, ::current)` |
| [`AntTabs`](../src/WowUI.Kotlin.AntDesign/Data.kt) | 标签页 | `AntTabs(listOf(tab("info", "Info", "Cape Light")), ::active)` |

## [输入与联想](../samples/catalog/Inputs.kt)

`dotnet run --project tools/Build -- run catalog --route=/inputs`

输入城市名获得建议，输入 @ 提及成员。密码和验证码仅用于演示。

| 控件 | 中文名 | Kotlin 调用片段 |
| --- | --- | --- |
| [`AntInput`](../src/WowUI.Kotlin.AntDesign/Controls.kt) | 输入框 | `AntInput("Station", ::name, clearable = true)` |
| [`AntInputNumber`](../src/WowUI.Kotlin.AntDesign/Inputs.kt) | 数字输入框 | `AntInputNumber(::amount, 1.0, 99.0, step = 0.5)` |
| [`AntInputOtp`](../src/WowUI.Kotlin.AntDesign/Inputs.kt) | 验证码 | `AntInputOtp(::code, length = 6, masked = true)` |
| [`AntInputPassword`](../src/WowUI.Kotlin.AntDesign/Inputs.kt) | 密码框 | `AntInputPassword("Password", ::password)` |
| [`AntInputSearch`](../src/WowUI.Kotlin.AntDesign/Inputs.kt) | 搜索框 | `AntInputSearch("Search", ::query) { result = it }` |
| [`AntTextArea`](../src/WowUI.Kotlin.AntDesign/Inputs.kt) | 多行文本 | `AntTextArea("Notes", ::notes, rows = 3, maxLength = 120)` |
| [`AntAutoComplete`](../src/WowUI.Kotlin.AntDesign/Inputs.kt) | 自动完成 | `AntAutoComplete(::city, options, "City")` |
| [`AntMentions`](../src/WowUI.Kotlin.AntDesign/Inputs.kt) | 提及 | `AntMentions(::text, members, "Type @")` |

## [选择与评分](../samples/catalog/Choices.kt)

`dotnet run --project tools/Build -- run catalog --route=/choices`

选择巡检时段、任务与标记颜色，观察下方的绑定值。

| 控件 | 中文名 | Kotlin 调用片段 |
| --- | --- | --- |
| [`AntRadio`](../src/WowUI.Kotlin.AntDesign/Selection.kt) | 单选框 | `AntRadio("Priority", ::priority)` |
| [`AntRadioGroup`](../src/WowUI.Kotlin.AntDesign/Selection.kt) | 单选框组 | `AntRadioGroup(options, ::choice)` |
| [`AntCheckboxGroup`](../src/WowUI.Kotlin.AntDesign/Selection.kt) | 复选框组 | `AntCheckboxGroup(options, ::selected)` |
| [`AntSegmented`](../src/WowUI.Kotlin.AntDesign/Selection.kt) | 分段控制器 | `AntSegmented(options, ::mode)` |
| [`AntColorPicker`](../src/WowUI.Kotlin.AntDesign/Selection.kt) | 颜色选择器 | `AntColorPicker(::color, showText = true)` |
| [`AntRate`](../src/WowUI.Kotlin.AntDesign/Controls.kt) | 评分 | `AntRate(::rating, count = 5, allowHalf = true)` |
| [`AntCascader`](../src/WowUI.Kotlin.AntDesign/Selection.kt) | 级联选择 | `AntCascader(options, ::path, "Region")` |
| [`AntTreeSelect`](../src/WowUI.Kotlin.AntDesign/Selection.kt) | 树选择 | `AntTreeSelect(nodes, ::selected, multiple = true)` |

## [日期与时间](../samples/catalog/Choices.kt)

`dotnet run --project tools/Build -- run catalog --route=/dates`

选择出发时间，再调整日历和巡检范围。

| 控件 | 中文名 | Kotlin 调用片段 |
| --- | --- | --- |
| [`AntCalendar`](../src/WowUI.Kotlin.AntDesign/Dates.kt) | 日历 | `AntCalendar(::day, fullscreen = false)` |
| [`AntDatePicker`](../src/WowUI.Kotlin.AntDesign/Dates.kt) | 日期选择器 | `AntDatePicker(::date, "Date")` |
| [`AntTimePicker`](../src/WowUI.Kotlin.AntDesign/Dates.kt) | 时间选择器 | `AntTimePicker(::time, "Time")` |
| [`AntRangePicker`](../src/WowUI.Kotlin.AntDesign/Dates.kt) | 日期范围 | `AntRangePicker(::start, ::end)` |
| [`AntTimeRangePicker`](../src/WowUI.Kotlin.AntDesign/Dates.kt) | 时间范围 | `AntTimeRangePicker(::from, ::until)` |

## [表单与上传](../samples/catalog/Inputs.kt)

`dotnet run --project tools/Build -- run catalog --route=/forms`

填写站名并提交校验。附件使用本地示例数据，不会上传文件。

| 控件 | 中文名 | Kotlin 调用片段 |
| --- | --- | --- |
| [`AntForm`](../src/WowUI.Kotlin.AntDesign/Inputs.kt) | 表单 | `AntForm(controller, AntFormLayout.Vertical) { fields() }` |
| [`AntFormItem`](../src/WowUI.Kotlin.AntDesign/Inputs.kt) | 表单项 | `AntFormItem("name", "Name", ::name, rules) { AntInput("", ::name) }` |
| [`AntUpload`](../src/WowUI.Kotlin.AntDesign/Inputs.kt) | 上传 | `AntUpload(".csv", multiple = true) { files -> show(files) }` |
| [`AntUploadDragger`](../src/WowUI.Kotlin.AntDesign/Inputs.kt) | 拖拽上传 | `AntUploadDragger("Drop files", accept = ".csv") { files -> show(files) }` |

## [卡片与标签](../samples/catalog/Cards.kt)

`dotnet run --project tools/Build -- run catalog --route=/cards`

点击关注标签、展开折叠面板，查看站点信息。

| 控件 | 中文名 | Kotlin 调用片段 |
| --- | --- | --- |
| [`AntCard`](../src/WowUI.Kotlin.AntDesign/Display.kt) | 卡片 | `AntCard("Team") { AntText("North Cape") }` |
| [`AntCardGrid`](../src/WowUI.Kotlin.AntDesign/Presentation.kt) | 卡片网格 | `AntCardGrid { AntText("Details") }` |
| [`AntCardMeta`](../src/WowUI.Kotlin.AntDesign/Presentation.kt) | 卡片信息 | `AntCardMeta("North Cape", "Station 01", "NC")` |
| [`AntAvatar`](../src/WowUI.Kotlin.AntDesign/Presentation.kt) | 头像 | `AntAvatar("AL", background = Color.blue)` |
| [`AntAvatarGroup`](../src/WowUI.Kotlin.AntDesign/Presentation.kt) | 头像组 | `AntAvatarGroup(team, max = 3)` |
| [`AntBadge`](../src/WowUI.Kotlin.AntDesign/Presentation.kt) | 徽标数 | `AntBadge(5) { AntAvatar("AL") }` |
| [`AntBadgeRibbon`](../src/WowUI.Kotlin.AntDesign/Presentation.kt) | 缎带 | `AntBadgeRibbon("New") { AntCard("Report") { Text("Ready") } }` |
| [`AntCheckableTag`](../src/WowUI.Kotlin.AntDesign/Presentation.kt) | 可选标签 | `AntCheckableTag("Follow", ::following)` |
| [`AntDescriptions`](../src/WowUI.Kotlin.AntDesign/Presentation.kt) | 描述列表 | `AntDescriptions(items, columns = 2, bordered = true)` |
| [`AntCollapse`](../src/WowUI.Kotlin.AntDesign/Presentation.kt) | 折叠面板 | `AntCollapse(items, ::openKeys, accordion = true)` |
| [`AntTimeline`](../src/WowUI.Kotlin.AntDesign/Presentation.kt) | 时间线 | `AntTimeline(events, reverse = true)` |

## [图片与媒体](../samples/catalog/Media.kt)

`dotnet run --project tools/Build -- run catalog --route=/media`

点击图片打开预览，使用轮播箭头切换海岸时刻。

| 控件 | 中文名 | Kotlin 调用片段 |
| --- | --- | --- |
| [`AntCarousel`](../src/WowUI.Kotlin.AntDesign/Presentation.kt) | 走马灯 | `AntCarousel(slides, height = 160, autoplay = true)` |
| [`AntImage`](../src/WowUI.Kotlin.AntDesign/Presentation.kt) | 图片 | `AntImage(source, "Cape Light", 240, 132)` |
| [`AntImagePreviewGroup`](../src/WowUI.Kotlin.AntDesign/Presentation.kt) | 图片预览组 | `AntImagePreviewGroup(images, 124, 78)` |
| [`AntQRCode`](../src/WowUI.Kotlin.AntDesign/Presentation.kt) | 二维码 | `AntQRCode("https://github.com/joesdu/wow-ui", 128)` |
| [`AntWatermark`](../src/WowUI.Kotlin.AntDesign/Feedback.kt) | 水印 | `AntWatermark("kWoW") { Text("Report") }` |

## [表格与列表](../samples/catalog/Records.kt)

`dotnet run --project tools/Build -- run catalog --route=/table`

点击 ID 或气温排序，点击行选择站点。

| 控件 | 中文名 | Kotlin 调用片段 |
| --- | --- | --- |
| [`AntTable`](../src/WowUI.Kotlin.AntDesign/Data.kt) | 表格 | `AntTable({ rows }, { it.id }) { column("name", "Name") { it.name } }` |
| [`AntList`](../src/WowUI.Kotlin.AntDesign/Data.kt) | 列表 | `AntList({ rows }, { it.id }) { it.name }` |
| [`AntPagination`](../src/WowUI.Kotlin.AntDesign/Navigation.kt) | 分页 | `AntPagination(total, ::page, pageSize = 4)` |
| [`AntEmpty`](../src/WowUI.Kotlin.AntDesign/Presentation.kt) | 空状态 | `AntEmpty("No records")` |

## [树形与穿梭](../samples/catalog/Choices.kt)

`dotnet run --project tools/Build -- run catalog --route=/tree`

展开目录，选择站点，或把检查项目移动到右侧。

| 控件 | 中文名 | Kotlin 调用片段 |
| --- | --- | --- |
| [`AntTree`](../src/WowUI.Kotlin.AntDesign/Presentation.kt) | 树形控件 | `AntTree(nodes, ::selected, expandAll = true)` |
| [`AntDirectoryTree`](../src/WowUI.Kotlin.AntDesign/Presentation.kt) | 目录树 | `AntDirectoryTree(nodes, true) { keys -> show(keys) }` |
| [`AntTransfer`](../src/WowUI.Kotlin.AntDesign/Selection.kt) | 穿梭框 | `AntTransfer(items, ::target, search = true)` |

## [统计与加载](../samples/catalog/Feedback.kt)

`dotnet run --project tools/Build -- run catalog --route=/status`

拖动滑块改变进度，切换加载状态对比内容和骨架屏。

| 控件 | 中文名 | Kotlin 调用片段 |
| --- | --- | --- |
| [`AntStatistic`](../src/WowUI.Kotlin.AntDesign/Presentation.kt) | 统计数值 | `AntStatistic("Progress", "64", "%")` |
| [`AntStatisticCountdown`](../src/WowUI.Kotlin.AntDesign/Presentation.kt) | 倒计时 | `AntStatisticCountdown("Next reading", 300) { refresh() }` |
| [`AntProgress`](../src/WowUI.Kotlin.AntDesign/Display.kt) | 进度条 | `AntProgress { percent }` |
| [`AntSkeleton`](../src/WowUI.Kotlin.AntDesign/Feedback.kt) | 骨架屏 | `AntSkeleton({ loading }, rows = 2) { Text("Ready") }` |
| [`AntSpin`](../src/WowUI.Kotlin.AntDesign/Feedback.kt) | 加载中 | `AntSpin({ loading }, tip = "Loading") { Text("Report") }` |
| [`AntAlert`](../src/WowUI.Kotlin.AntDesign/Display.kt) | 警告提示 | `AntAlert("Online", AntAlertType.Success)` |
| [`AntResult`](../src/WowUI.Kotlin.AntDesign/Feedback.kt) | 结果 | `AntResult("Done", "All clear", AntResultStatus.Success)` |

## [弹窗与引导](../samples/catalog/Feedback.kt)

`dotnet run --project tools/Build -- run catalog --route=/overlays`

试试悬停、点击和确认。按 Esc 可关闭最上层浮窗。

| 控件 | 中文名 | Kotlin 调用片段 |
| --- | --- | --- |
| [`AntModal`](../src/WowUI.Kotlin.AntDesign/Feedback.kt) | 对话框 | `AntModal("Save", ::open, onOk = { save() }) { Text("Confirm?") }` |
| [`AntDrawer`](../src/WowUI.Kotlin.AntDesign/Feedback.kt) | 抽屉 | `AntDrawer("Detail", ::open) { Text("Cape Light") }` |
| [`AntPopconfirm`](../src/WowUI.Kotlin.AntDesign/Feedback.kt) | 气泡确认框 | `AntPopconfirm("Remove?", { remove() }) { Text("Remove") }` |
| [`AntPopover`](../src/WowUI.Kotlin.AntDesign/Feedback.kt) | 气泡卡片 | `AntPopover("Station", "North Cape") { Text("Details") }` |
| [`AntTooltip`](../src/WowUI.Kotlin.AntDesign/Feedback.kt) | 文字提示 | `AntTooltip("More information", maxWidth = 192) { Text("Hover") }` |
| [`AntTour`](../src/WowUI.Kotlin.AntDesign/Feedback.kt) | 漫游式引导 | `AntTour(steps, ::open)` |

## [消息与通知](../samples/catalog/Feedback.kt)

`dotnet run --project tools/Build -- run catalog --route=/messages`

触发短消息、角落通知或应用级对话框。

| 控件 | 中文名 | Kotlin 调用片段 |
| --- | --- | --- |
| [`AntMessageHost`](../src/WowUI.Kotlin.AntDesign/Feedback.kt) | 全局提示 | `AntMessageHost().Ref { messages = it }` |
| [`AntNotificationHost`](../src/WowUI.Kotlin.AntDesign/Feedback.kt) | 通知提醒 | `AntNotificationHost().Ref { notifications = it }` |
| [`AntApp`](../src/WowUI.Kotlin.AntDesign/Layout.kt) | 应用上下文 | `AntApp { AntButton("Info") { showInfo() } }` |
