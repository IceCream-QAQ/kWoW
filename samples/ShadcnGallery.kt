package samples

import System.DateOnly
import samples.catalog.seascape
import shadcn.kwow.*
import shadcn.kwow.Button
import wowui.kotlin.*
import wowui.kotlin.icons.Icon

class ShadcnGallery(initialDark: Boolean = false, route: String = "") : View() {
    val routes = listOf("basics", "inputs", "choices", "layout", "menus", "dates", "tables", "overlays", "media", "survey")
    private val sections = listOf("基础与排版", "输入与校验", "选择与命令", "布局与容器", "菜单与导航",
        "日历与日期", "表格与图表", "浮层与反馈", "消息与文件", "问卷与步骤")
    private val icons = listOf("type", "text-cursor-input", "list-filter", "panels-top-left", "compass",
        "calendar-days", "chart-column", "layers", "paperclip", "list-checks")
    private var page by state(if (route.isEmpty()) 0 else routes.indexOf(route).also { require(it >= 0) })
    private var dark by state(initialDark)
    private var visual by state(ShadStyle.Nova)
    private var color by state(ShadColor.Neutral)
    private val theme by computed { shadTheme(visual, color, dark) }
    private var status by state("就绪")
    private var name by state("")
    private var notes by state("")
    private var enabled by state(true)
    private var partial by state(40f)
    private var quantity by state(3.0)
    private var tags by state(listOf("WowUI", "Kotlin"))
    private var location by state("west")
    private var choices by state(listOf("north"))
    private var panels by state(listOf("one"))
    private var expanded by state(false)
    private var selected by state("inbox")
    private var month by state(DateOnly(2026, 12, 15))
    private var start by state<DateOnly?>(DateOnly(2026, 12, 7))
    private var end by state<DateOnly?>(DateOnly(2026, 12, 11))
    private var day by state<DateOnly?>(null)
    private var english by state(false)
    private var query by state("")
    private var dialog by state(false)
    private var accepted by state(false)
    private var answer by state("")
    private lateinit var toaster: shadcn.Toaster
    private val images by lazy {
        listOf(seascape(0x95dbe5, 0x168993, 0x176572, 152), seascape(0xf7ad7c, 0xa57284, 0x653e66, 112))
    }
    private val directions = listOf(Option("west", "西岸"), Option("east", "东港"), Option("north", "北岛"))
    private val mail = listOf(Option("inbox", "收件箱"), Option("star", "星标"), Option("archive", "归档"))

    fun palette() = theme
    fun show(index: Int) { page = index; status = "就绪" }

    override fun body() = ui {
        HStack {
            VStack(spacing = 8) {
                HStack(spacing = 8) {
                    Icon("layers", 20).Bind { it.Color = palette().Foreground }
                    Text("shadcn").fontSize(20).fontWeight(700)
                    Badge("78", Variant.Secondary)
                }.height(54)
                Separator()
                for (i in sections.indices) {
                    Button(sections[i], onClick = { show(i) }) {
                        Icon(icons[i], 16).Bind { it.Color = if (page == i) palette().PrimaryForeground else palette().Foreground }
                        Text(sections[i]).fontSize(14)
                        Spacer()
                    }.Bind { it.Variant = if (page == i) Variant.Default else Variant.Ghost }
                        .style { Height(38f) }.id("section-$i")
                }
                Spacer()
                Separator()
                Switch(::dark, "深色模式").id("gallery-theme")
            }.padding(18).width(204).fillHeight().background { Color(palette().Muted) }
            VStack(spacing = 18) {
                HStack(spacing = 12) {
                    Text { sections[page] }.fontSize(24).fontWeight(650).id("section-title")
                    Spacer()
                    Text { status }.fontSize(13).foregroundColor { Color(palette().MutedForeground) }.id("gallery-status")
                    Select(::visual, ShadTheme.Styles.map { Option(it, it.toString()) }).id("gallery-style")
                        .Configure { it.Width = 160f; it.AriaLabel = "风格" }.style { Width(108f) }
                    Combobox(::color, ShadTheme.Colors.map { Option(it, it.toString()) }, searchPlaceholder = "搜索配色")
                        .id("gallery-color").Configure { it.Width = 180f; it.AriaLabel = "配色"; it.Side = Side.Bottom }
                        .style { Width(128f) }
                }
                Separator()
                Dynamic {
                    val current = routes[page]
                    ScrollView(spacing = 16) {
                        when (current) {
                            "basics" -> basics()
                            "inputs" -> inputs()
                            "choices" -> choices()
                            "layout" -> layoutExamples()
                            "menus" -> menus()
                            "dates" -> dates()
                            "tables" -> tables()
                            "overlays" -> overlays()
                            "media" -> media()
                            "survey" -> survey()
                        }
                    }.id("gallery-$current").expanded()
                }
            }.expanded().fillHeight().padding(26)
        }.fillWidth().fillHeight().background { Color(palette().Background) }.foregroundColor { Color(palette().Foreground) }
    }

    private fun UiScope.basics() {
        Card("按钮与徽标", "Button · ButtonGroup · Badge · Kbd") {
            ButtonGroup(separated = true) {
                for (style in listOf(Variant.Default, Variant.Secondary, Variant.Outline, Variant.Ghost, Variant.Destructive, Variant.Link)) {
                    Button(style.toString(), style) { status = "当前按钮  $style" }
                }
            }
            HStack(spacing = 12) {
                Badge("已发布")
                Badge("草稿", Variant.Secondary)
                Badge("只读", Variant.Outline)
                Spacer()
                Kbd(listOf("⌘", "K"))
            }
        }
        Grid(2, spacing = 16) {
            Card("文字与层级", "Typography · Label · Separator") {
                Typography("沿海观测站", TypographyVariant.H2)
                Typography("每周记录潮汐、温度和能见度。", TypographyVariant.Lead)
                Separator()
                Label("更新于今天", muted = true)
                Typography("station.report()", TypographyVariant.Code)
            }
            Card("加载与占位", "Avatar · Skeleton · Spinner") {
                HStack(spacing = 12) {
                    Avatar("林")
                    Avatar("SD", size = 44)
                    Avatar("K", size = 52)
                }
                HStack(spacing = 12) {
                    Skeleton(40, circle = true)
                    VStack(spacing = 6) { Skeleton(14); Skeleton(12) }.expanded()
                }
                Spinner("正在同步观测记录", 14)
            }
        }
        Alert("已连接本地数据", "示例可离线运行。使用左侧目录查看其他组件。").slot("icon") {
            Icon("info", 16).Bind { it.Color = palette().Foreground }
        }
    }

    private fun UiScope.inputs() {
        Grid(2, spacing = 16) {
            Card("个人资料", "Form · Field · Input · Textarea") {
                Form("保存", onInvalid = { status = "请填写姓名" }, onSubmit = { status = "已保存  $name" }) {
                    Field("显示名称", required = true, validate = { if (name.isBlank()) "姓名不能为空" else null }) {
                        Input(::name, "姓名", clearable = true).id("profile-name")
                    }.id("profile-field")
                    Field("个人简介") { Textarea(::notes, "写一句介绍", showCount = true) }
                }.id("profile-form")
            }
            Card("输入控件", "NumberField · TagsInput · InputOtp · PinInput") {
                NumberField(::quantity, min = 1.0, max = 10.0).id("quantity")
                TagsInput(::tags, max = 4).id("tags")
                Label("六位验证码")
                InputOtp(onComplete = { status = "验证码输入完成" }).id("otp")
                PinInput().id("pin")
            }
        }
        Card("控件联动", "Checkbox · Switch · Toggle · Slider · Progress") {
            HStack(spacing = 14) {
                Checkbox(::enabled, "启用")
                Switch(::enabled, "同步")
                Toggle(::enabled, "高亮", Variant.Outline)
            }
            Slider(::partial).disabled { !enabled }
            Progress(showText = true) { partial }
        }
    }

    private fun UiScope.choices() {
        Grid(2, spacing = 16) {
            Card("共享选中值", "Select · NativeSelect · Combobox · RadioGroup") {
                Select(::location, directions).id("port")
                NativeSelect(::location, directions).id("native-port")
                Combobox(::location, directions, searchPlaceholder = "搜索地点").id("search-port")
                RadioGroup(::location, directions).id("radio-port")
            }
            Card("多选与命令", "CheckboxGroup · ToggleGroup · Command") {
                CheckboxGroup(::choices, directions, max = 2).id("ports")
                ToggleGroup(::choices, directions).id("port-toggles")
                Select(::choices, multiple = true, options = directions, max = 2).id("port-multi")
                Command("查找邮箱", options = mail, onSelect = { status = "执行  $it" }).id("command")
                Text { "已选  ${choices.size} 项" }.id("selection-count")
            }
        }
    }

    private fun UiScope.layoutExamples() {
        Grid(2, spacing = 16) {
            Card("展开与收起", "Accordion · Collapsible") {
                Accordion(::panels) {
                    AccordionItem("one", "如何选择风格？") { Label("在窗口右上角选择风格和配色。") }
                    AccordionItem("two", "默认配色是什么？") { Label("Neutral 中性灰。") }
                }.id("questions")
                Collapsible(::expanded, "显示更多") { Text("支持浅色与深色。") }
            }
            Card("内容轮播", "Carousel · AspectRatio · Watermark") {
                Carousel(loop = true) {
                    CarouselItem {
                        AspectRatio(2.4f) {
                            Watermark("内部预览") { Button("项目概览") { status = "已打开概览" }.id("under-mark") }
                                .style { FlexGrow(1f).JustifyCenter() }
                        }.id("wide")
                    }
                    CarouselItem { Empty("暂无记录", "切换到上一页继续浏览。") }
                }.id("slides")
            }
        }
        Card("可调布局", "ResizablePanelGroup · ScrollArea · Item · Empty") {
            ResizablePanelGroup(first = {
                ScrollArea(154) {
                    for (i in 1..8) Item("第 $i 期", "周报与更新")
                }.id("files-scroll")
            }, second = { Empty("请选择一条记录", "拖动中间分隔柄改变左右比例。") }).id("split")
        }
    }

    private fun UiScope.menus() {
        Card("工作区", "Menubar · DropdownMenu · ContextMenu · NavigationMenu") {
            Menubar {
                DropdownMenu("文件", options = mail, onSelect = { status = it }).id("drop")
                DropdownMenu("视图", options = directions, onSelect = { status = it })
            }
            NavigationMenu(::selected, mail)
            ContextMenu("右键或按回车打开菜单", options = mail, onSelect = { selected = it }).id("context")
        }
        Grid(2, spacing = 16) {
            Card("分组导航", "Menu · Sidebar · Breadcrumb") {
                Breadcrumb(mail, ::selected)
                HStack(spacing = 14) {
                    Menu(::selected) {
                        SubMenu("all", "所有邮件") {
                            MenuItem("inbox", "收件箱")
                            MenuItem("star", "星标")
                        }
                        MenuItem("archive", "归档")
                    }.id("tree")
                    Sidebar(::selected, mail).id("side")
                }
            }
            Card("切换页面", "Tabs · Stepper · Pagination") {
                Tabs(::selected) { for (entry in mail) TabPane(entry.value, entry.label) { Label(entry.label) } }
                Stepper(::selected, mail).id("steps")
                Pagination(95, onUpdatePage = { status = "第 $it 页" }).id("pages")
            }
        }
    }

    private fun UiScope.dates() {
        ConfigProvider {
            Switch(::english, "English").id("locale")
            Grid(2, spacing = 16) {
                Card("单日", "Calendar") { Calendar(::month).id("month") }
                Card("日期范围", "RangeCalendar") { RangeCalendar(::start, ::end, maximumDays = 14).id("range") }
            }
            DatePicker(::day, "选择预约日期", minValue = DateOnly(2026, 12, 1)).id("booking")
        }.Bind { it.Locale = if (english) "en-US" else "zh-CN" }
    }

    private fun UiScope.tables() {
        val places = listOf("西岸", "北岛", "东港")
        val counts = listOf(21, 9, 32)
        Card("访问量", "ChartContainer") {
            ChartContainer(places, counts.map { it.toFloat() }, 110) { status = places[it] }.id("chart")
        }
        Grid(2, spacing = 16) {
            Card("点击表头排序", "Table") {
                Table(places.indices.toList(), onRowClick = { status = places[it] }) {
                    TableColumn("站点") { places[it] }
                    TableColumn("访问量", sortable = true) { counts[it].toString() }
                }.id("counts")
            }
            Card("输入关键词筛选", "DataTable") {
                DataTable(places, query = ::query) { TableColumn("地点") { it } }.id("places")
            }
        }
    }

    private fun UiScope.overlays() {
        Grid(2, spacing = 16) {
            Card("对话框与边栏", "Dialog · AlertDialog · Drawer · Sheet") {
                Dialog("编辑资料", title = "个人资料", open = ::dialog) {
                    Input(::name, "姓名").id("dialog-name")
                }.slot("footer") { Button("完成") { dialog = false }.id("dialog-done") }.id("dialog")
                AlertDialog("确认归档", "归档这条记录？", "可以稍后恢复。",
                    onConfirm = { status = "已归档" }).id("confirm")
                Drawer("底部抽屉", "阅读偏好") { Switch(::enabled, "开启提醒") }.id("drawer")
                Sheet("右侧面板", "通知设置") { Checkbox(::enabled, "项目动态") }.id("sheet")
            }
            Card("悬浮内容", "Popover · HoverCard · Tooltip") {
                Popover("显示摘要", "摘要", "包含近一周的站点记录。").id("popover")
                HoverCard("悬停查看成员", "林舟", "维护者").id("hover")
                Tooltip("将当前内容加入收藏", "悬停查看提示").id("tip")
            }
        }
        Card("通知与引导", "Toast · Toaster · Tour") {
            Toast("显示通知", "已保存", "更改已保存在当前窗口。", duration = 1800).id("toast")
            Toaster().Ref { toaster = it }.id("toaster")
            Button("连续通知", Variant.Outline) {
                toaster.Notify("正在处理", "任务已加入队列。")
                toaster.Notify("完成", "本地任务已结束。")
            }.id("notify")
            Tour(listOf(TourStep("dialog", "从这里编辑个人资料。"), TourStep("sheet", "在此管理通知。")), "开始引导").id("tour")
        }
    }

    private fun UiScope.media() {
        Grid(2, spacing = 16) {
            Card("消息时间线", "MessageScroller · Marker · Message · Bubble · Attachment") {
                MessageScroller(height = 330) {
                    Marker("今天")
                    Message("林舟", time = "10:15") { Bubble("请看今天的观测记录。", muted = true) }
                        .slot("avatar") { Avatar("林") }
                    Attachment("观测摘要.txt", "12 KB", "已就绪") { status = "已预览摘要" }.id("attachment")
                    Message("我", end = true) { Bubble("收到，谢谢。", end = true) }
                }
            }
            Card("本地文件", "Upload · ImageViewer · CodeBlock") {
                Upload(limit = 2, multiple = true) { status = "已选择  ${it.Name}" }.id("upload")
                ImageViewer(images, "查看两张海景图").id("viewer")
                CodeBlock("val site = \"West\"\nval visits = 21", title = "Report.kt", lineNumbers = true).id("code")
            }
        }
    }

    private fun UiScope.survey() {
        Card("两步问卷", "Questionnaire") {
            Questionnaire(onInvalid = { status = "请先填写名称" }, onSubmit = { status = "提交成功" }) {
                QuestionnaireItem("显示名称", validate = { answer.isNotBlank() }) { Input(::answer, "输入名称").id("answer") }
                QuestionnaireItem("偏好设置") { Checkbox(::accepted, "订阅观测简报").id("subscribe") }
            }.id("survey")
        }
        Card("任务记录", "Trace") {
            Trace(defaultValue = listOf("read")) {
                TraceLine("read", "读取数据", "已读取 3 个站点的记录。")
                TraceLine("export", "导出摘要", "请在表格页确认数据。")
            }.id("trace")
        }
    }
}
