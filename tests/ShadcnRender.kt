package checks

import System.DateOnly
import System.IO.Directory
import System.IO.File
import kotlin.clr.byref
import samples.catalog.seascape
import shadcn.kwow.*
import shadcn.kwow.Button
import wowui.kotlin.*
import wowui.kotlin.hosting.application

/** Paired with scripts/shadcn/vue.mjs. One viewport, one component group, no gallery chrome. */
private class RenderFixture : View() {
    var current by state("")
    var dark by state(false)
    private val stamp = DateOnly(2026, 12, 15)
    private val referenceDay = DateOnly(2026, 12, 30)
    private var start by state<DateOnly?>(stamp)
    private var end by state<DateOnly?>(DateOnly(2026, 12, 18))
    private val ports = listOf(Option("west", "西岸"), Option("east", "东港"), Option("north", "北岛"))
    private val labels = ports.map { it.label }
    val image by lazy { seascape(0x95dbe5, 0x168993, 0x176572, 152) }
    private val items = (1..3).toList()

    override fun body() = ui {
        VStack {
            Dynamic {
                val name = current
                if (name.isNotEmpty()) {
                    VStack { example(name) }.width(416).id("stage")
                }
            }
        }.fillWidth().fillHeight().padding(32)
            .background { Color(shadTheme(dark = dark).Background) }
            .foregroundColor { Color(shadTheme(dark = dark).Foreground) }
    }

    private fun UiScope.example(name: String) {
        when (name) {
            "Accordion" -> Accordion(defaultValue = listOf("west")) {
                AccordionItem("west", "西岸") { Label("观测站") }
                AccordionItem("east", "东港") { Label("观测站") }
            }
            "Alert" -> Alert("已保存", "工作区已更新。")
            "AlertDialog" -> AlertDialog("归档", "确认归档？", "可以稍后恢复。", onConfirm = {}, defaultOpen = true)
            "AspectRatio" -> AspectRatio(2f) { Text("2 : 1").centered().expanded().background(Color("#737373")).foregroundColor(Color.white) }
            "Attachment" -> Attachment("Report.kt", "12 KB", previewable = false)
            "Avatar" -> HStack { Avatar("SD", size = 32) }
            "Badge" -> HStack(8) { Badge("已发布"); Badge("草稿", Variant.Secondary); Badge("只读", Variant.Outline) }
            "Breadcrumb" -> Breadcrumb(ports)
            "Bubble" -> Bubble("工作区已更新。", muted = true)
            "Button" -> HStack(8) {
                Button("保存") {}
                Button("取消", Variant.Outline) {}
                Button("更多", Variant.Secondary) {}
                Button("删除", Variant.Destructive) {}
            }
            "ButtonGroup" -> ButtonGroup { for (label in labels) Button(label, Variant.Outline) {} }
            "Calendar" -> Calendar(defaultValue = stamp).Configure { it.Today = referenceDay }
            "Card" -> Card("观测站", "工作区已更新。") { Label("西岸") }.slot("footer") { Button("保存") {} }
            "Carousel" -> Carousel { for (label in labels) CarouselItem { Label(label) } }
            "ChartContainer" -> ChartContainer(labels, listOf(21f, 9f, 32f), series = "访问量", showValues = false)
            "Checkbox" -> Checkbox(defaultValue = true, label = "接收通知")
            "CheckboxGroup" -> CheckboxGroup(options = ports, defaultValue = listOf("west"))
            "CodeBlock" -> CodeBlock("val site = \"West\"\nval visits = 21", "Report.kt", lineNumbers = true)
            "Collapsible" -> Collapsible(trigger = "西岸", content = "观测站", defaultOpen = true)
            "Combobox" -> Combobox(options = ports, defaultValue = "west", defaultOpen = true)
            "Command" -> Command(options = ports, searchPlaceholder = "搜索命令…")
            "ConfigProvider" -> ConfigProvider("en-US") { DatePicker() }
            "ContextMenu" -> ContextMenu("操作", options = ports, defaultOpen = true)
            "DataTable" -> DataTable(items) { TableColumn("站点") { labels[it - 1] }; TableColumn("编号") { it.toString() } }
            "DatePicker" -> DatePicker(defaultValue = stamp)
            "Dialog" -> Dialog("编辑", "观测站", "工作区已更新。", defaultOpen = true) { Input(defaultValue = "Ada") }
            "Drawer" -> Drawer("编辑", "观测站", "工作区已更新。", defaultOpen = true)
            "DropdownMenu" -> DropdownMenu("操作", options = ports, defaultOpen = true)
            "Empty" -> Empty("暂无记录", "请稍后再试。")
            "Field" -> Field("姓名", "请输入姓名", required = true) { Input(defaultValue = "Ada") }
            "Form" -> Form(onSubmit = {}) { Field("姓名") { Input(defaultValue = "Ada") } }
            "HoverCard" -> HoverCard("查看", defaultOpen = true) { Text("工作区已更新。") }
            "ImageViewer" -> ImageViewer(listOf(image), "预览", defaultOpen = true)
            "Input" -> Input(defaultValue = "Ada", placeholder = "姓名", prefix = "@", clearable = true)
            "InputOtp" -> InputOtp(defaultValue = "0123")
            "Item" -> Item("Report.kt", "工作区已更新。", outline = true)
            "Kbd" -> Kbd(listOf("⌘", "K"))
            "Label" -> Label("显示名称")
            "Marker" -> Marker("今天")
            "Menu" -> Menu(options = ports)
            "Menubar" -> Menubar { DropdownMenu("文件", options = ports); DropdownMenu("视图", options = ports) }
            "Message" -> Message("林舟", "工作区已更新。", time = "10:15")
            "MessageScroller" -> MessageScroller(124) { for (label in labels) Bubble(label, muted = true) }
            "NativeSelect" -> NativeSelect(options = ports, defaultValue = "west")
            "NavigationMenu" -> NavigationMenu(options = ports)
            "NumberField" -> NumberField(defaultValue = 3.0)
            "Pagination" -> Pagination(total = 95, defaultPage = 3)
            "PinInput" -> PinInput(defaultValue = "0123", mask = true)
            "Popover" -> Popover("查看", defaultOpen = true) { Text("工作区已更新。") }
            "Progress" -> Progress(60f, showText = true)
            "Questionnaire" -> Questionnaire(onSubmit = {}) {
                QuestionnaireItem("姓名") { QuestionnaireInput(defaultValue = "Ada") }
                QuestionnaireItem("邮箱") { QuestionnaireInput() }
            }
            "RadioGroup" -> RadioGroup(options = ports, defaultValue = "west")
            "RangeCalendar" -> RangeCalendar(::start, ::end).Configure { it.Today = referenceDay }
            "ResizablePanelGroup" -> ResizablePanelGroup(defaultSize = 40f, first = { Label("西岸") }, second = { Label("东港") }).style { Height(120f) }
            "ScrollArea" -> ScrollArea(120) { for (i in 1..10) Label("观测站 $i") }
            "Select" -> Select(options = ports, defaultValue = "west", defaultOpen = true)
            "Separator" -> Separator()
            "Sheet" -> Sheet("编辑", "观测站", "工作区已更新。", defaultOpen = true)
            "Sidebar" -> Sidebar(options = ports)
            "Skeleton" -> Skeleton(height = 32, animate = false)
            "Slider" -> Slider(defaultValue = 60f)
            "Spinner" -> Spinner()
            "Stepper" -> Stepper(items = ports)
            "Switch" -> Switch(defaultValue = true, label = "接收通知")
            "Table" -> Table(items) { TableColumn("站点") { labels[it - 1] }; TableColumn("编号") { it.toString() } }
            "Tabs" -> Tabs(defaultValue = "west") { for (port in ports) TabPane(port.value, port.label) { Label("观测站") } }
            "TagsInput" -> TagsInput(defaultValue = listOf("Kotlin", "Vue"), placeholder = "添加标签")
            "Textarea" -> Textarea(defaultValue = "工作区已更新。")
            "Toast" -> Toast(title = "已保存", description = "工作区已更新。", defaultOpen = true)
            "Toaster" -> Toaster().Ref { it.Notify("已保存", "工作区已更新。") }
            "Toggle" -> HStack { Toggle(label = "西岸", defaultValue = true) }
            "ToggleGroup" -> ToggleGroup(options = ports, defaultValue = listOf("west"))
            "Tooltip" -> Tooltip("工作区已更新。", "查看", Side.Bottom).Configure { it.Open = true }
            "Tour" -> Tour(listOf(TourStep("target", "工作区已更新。")), "查看", defaultOpen = true).id("target")
            "Trace" -> Trace(defaultValue = listOf("west")) { TraceLine("west", "西岸", "工作区已更新。") }
            "Typography" -> Typography("沿海观测站", TypographyVariant.H3)
            "Upload" -> Upload("选择文件") {}
            "Watermark" -> Watermark("预览") { Label("工作区已更新。") }.style { Height(160f) }
            else -> error(name)
        }
    }
}

fun captureShadcn(path: String, cases: List<String>) {
    val fixture = RenderFixture()
    Directory.CreateDirectory(path)
    File.WriteAllText("$path/image.txt", fixture.image)
    val names = cases.ifEmpty { reference.sorted() }
    check(application {
        builder.shadcn { shadTheme(dark = fixture.dark) }
        window("kWoW · shadcn render tests") {
            size(480, 420)
            options { AutoExitAfterFrames = 1 }
            content { fixture }
        }
        onWindowsReady {
            val session = checkNotNull(MainWindow)
            for (theme in listOf("light", "dark")) {
                fixture.dark = theme == "dark"
                for (name in names) {
                    fixture.current = name
                    repeat(5) { session.RenderFrame(16.0) }
                    if (name == "ImageViewer") {
                        val controls = session.Arena.MountedComponents
                        val viewer = (0 until controls.Count).map { controls[it] }.filterIsInstance<shadcn.ImageViewer>().first()
                        var frames = 0
                        while (!viewer.IsLoaded && frames++ < 200) {
                            System.Threading.Thread.Sleep(5)
                            session.RenderFrame(16.0)
                        }
                        check(viewer.IsLoaded) { "Image viewer did not load" }
                    }
                    session.element("stage")
                    if (name in listOf("Select", "Combobox", "Tooltip", "AlertDialog", "Dialog", "Drawer", "Sheet",
                            "Tour", "DropdownMenu", "Popover", "ImageViewer", "Toast")) {
                        val portal = checkNotNull(session.Context.Overlays.Topmost) { "$name didn't open" }
                        val bounds = session.Arena.GetBoxModel(portal.ContentNode).BorderBox
                        check(bounds.Width > 0 && bounds.Height > 0) { "$name empty portal" }
                    }
                    // The GPU worker may still be presenting the trigger-only frame.
                    // Drain it before requesting a capture of the open popup.
                    session.Backend.Flush()
                    var failure: String? = null
                    check(session.TryCaptureRenderedFrameBmp("$path/$theme-$name.bmp", byref(failure))) { "$name: $failure" }
                    println("capture $theme $name")
                }
            }
        }
    } == 0)
}
