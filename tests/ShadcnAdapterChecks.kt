package checks

import System.DateOnly
import System.Threading.Tasks.Task
import WowUI.Core.EventKind
import WowUI.Core.KeyModifiers
import WowUI.Core.VirtualKey
import WowUI.Layout.LayoutStyleTable
import WowUI.Platform.Abstractions.TextInputKeyboardType
import WowUI.Platform.Abstractions.NodeTextInputOptionsTable
import WowUI.Style.StyleResolver
import WowUI.Style.CssLength
import shadcn.kwow.*
import wowui.kotlin.*
import wowui.kotlin.hosting.headless

private class LayoutAdapters : View() {
    var sizes by state(listOf(120f, 35f, 40f))
    var folded by state(false)
    var folds = 0
    var expands = 0
    var position by state(ScrollPosition.Start)
    lateinit var split: shadcn.ResizablePanelGroup
    lateinit var narrow: shadcn.Field
    lateinit var wide: shadcn.Field
    lateinit var slides: shadcn.Carousel
    lateinit var free: shadcn.Carousel
    override fun body() = ui {
        VStack(8) {
            ResizablePanelGroup(layout = ::sizes) {
                ResizablePanel(sizeUnit = PanelUnit.Pixels, minSize = 90f, maxSize = 160f) { Text("A") }
                ResizablePanel(minSize = 15f) { Text("B") }
                ResizablePanel(minSize = 20f, collapsible = true, collapsed = ::folded,
                    onCollapse = { folds++ }, onExpand = { expands++ }) { Text("C") }
            }.id("mix").Ref { split = it }.style { Width(496f).Height(42f) }
            FieldSet("Narrow", labelWidth = 84) {
                Field("A") { Text("short") }.Ref { narrow = it }
            }.style { Width(280f) }
            FieldSet("Wide", labelWidth = 84) {
                Field("B") { Text("long") }.Ref { wide = it }
            }.style { Width(CssLength.Vw(70f)) }
            MessageScrollerProvider(scrollPosition = ::position, height = 90, autoScroll = false) {
                for (i in 0..9) MessageScrollerItem("m-$i", scrollAnchor = i == 4) { Text("row $i") }.height(28)
            }.id("viewport")
            Carousel(items = listOf("A","B","C","D","E"), opts = CarouselOptions(startIndex = 1, slidesToScroll = 2,
                slidesInView = 3, align = SlideAlign.Center, loop = true)).id("strip").Ref { slides = it }
            Carousel(items = listOf("First", "Second", "Third"), controls = false,
                opts = CarouselOptions(dragFree = true, duration = 0f, dragThreshold = 3f))
                .id("free").Ref { free = it }.style { Width(420f) }
        }.fillWidth().padding(8)
    }
}

private fun layoutAdapters() {
    val page = LayoutAdapters()
    headless(page, 746, 760, configure = { shadcn() }) {
        repeat(5) { RenderFrame(16.0) }
        val first = Arena.GetBoxModel(element("mix-pane-0")).BorderBox
        check(first.Width in 119.8f..120.2f) { "Fixed pane width " + first.Width }
        check(!page.narrow.IsHorizontal && page.wide.IsHorizontal) { "FieldSet must query its own container" }
        check(Window.SetClientSize(604, 760))
        repeat(4) { RenderFrame(16.0) }
        check(!page.wide.IsHorizontal)
        check(Window.SetClientSize(746, 760))
        repeat(4) { RenderFrame(16.0) }
        check(page.wide.IsHorizontal)
        page.split.MoveHandle(0, 500f)
        repeat(3) { RenderFrame(16.0) }
        check(page.sizes.first() in 159.8f..160.2f) { "Maximum panel constraint " + page.sizes }
        val last = page.sizes.last()
        page.split.SetCollapsed(2, true)
        repeat(3) { RenderFrame(16.0) }
        check(page.folded && page.folds == 1 && page.sizes.last() == 0f)
        page.folded = false
        repeat(3) { RenderFrame(16.0) }
        check(page.expands == 1 && kotlin.math.abs(page.sizes.last() - last) < 0.1f)
        page.sizes = listOf(96f, 40f, 40f)
        repeat(3) { RenderFrame(16.0) }
        check(Arena.GetBoxModel(element("mix-pane-0")).BorderBox.Width in 95.8f..96.2f)
        check(page.slides.VisibleIndices.toList() == listOf(0,1,2))
        page.slides.Forward()
        RenderFrame(16.0)
        check(page.slides.VisibleIndices.toList() == listOf(2,3,4))
        page.slides.Forward()
        check(page.slides.VisibleIndices.toList() == listOf(4,0,1))
        val strip = Arena.GetBoxModel(element("free-panel")).BorderBox
        val y = strip.Y + strip.Height / 2f
        check(strip.Height > 0f && strip.Width > 0f)
        Input.OnPointerDown(strip.X + strip.Width * 0.75f, y)
        Input.OnPointerMoved(strip.X + strip.Width * 0.4f, y)
        Input.OnPointerUp(strip.X + strip.Width * 0.4f, y)
        repeat(2) { RenderFrame(16.0) }
        check(page.free.SlidePosition in 0.3f..0.4f) { "Free scroll " + page.free.SlidePosition }
        check(page.free.VisibleIndices.toList() == listOf(0, 1))
        page.free.Forward()
        check(page.free.SlidePosition == 1f)
        val viewport = element("viewport")
        page.position = ScrollPosition.LastAnchor
        repeat(3) { RenderFrame(16.0) }
        val middle = LayoutStyleTable.GetScrollBounds(Arena, viewport)
        check(middle.ScrollOffsetY > 40f && middle.ScrollOffsetY < middle.MaxScrollY) { "Anchor offset " + middle.ScrollOffsetY }
        page.position = ScrollPosition.End
        repeat(3) { RenderFrame(16.0) }
        val end = LayoutStyleTable.GetScrollBounds(Arena, viewport)
        check(end.ScrollOffsetY == end.MaxScrollY && end.MaxScrollY > 0f)
        LayoutStyleTable.SetScrollOffset(Arena, viewport, 0f, 45f)
        repeat(3) { RenderFrame(16.0) }
        check(page.position.Offset == 45f)
    }
}

private class InputAdapters : View() {
    lateinit var calendar: shadcn.Calendar
    lateinit var drawer: shadcn.Drawer
    lateinit var upload: shadcn.Upload
    lateinit var phone: shadcn.Input
    lateinit var day: shadcn.Input
    var name by state("")
    var custom by state("")
    val changes = mutableListOf<QuestionStatus>()
    val other = mutableListOf<QuestionStatus>()
    override fun body() = ui {
        VStack(5) {
            Calendar(defaultValue = DateOnly(2026, 3, 1), layout = CalendarLayout.Year).id("years").Ref { calendar = it }
            Drawer("Drawer", snapPoints = listOf(0.5f, "1px", "12rem", "bad")) { Text("Test") }.id("drawer").Ref { drawer = it }
            Upload(accept = "image/jpeg, .PDF", multiple = true).Ref { upload = it }
            Input(type = InputType.Tel, size = 10).id("phone").Ref { phone = it }
            Input(type = InputType.Date, defaultValue = "2024-02-29").id("day").Ref { day = it }
            InputOtp(type = PinType.Tel).id("digits")
            Questionnaire(onSubmit = {}) {
                QuestionnaireItem("Main", inputProps = QuestionInput(::name), onUpdateStatus = { changes.add(it) })
                QuestionnaireItem("Custom", onUpdateStatus = { other.add(it) }) {
                    QuestionnaireInput(::custom, type = InputType.Email)
                }
            }.id("questions")
        }.fillWidth().padding(12)
    }
}

private fun inputAdapters() {
    val page = InputAdapters()
    headless(page, 640, 1060, configure = { shadcn() }) {
        check(page.drawer.SnapPoints.single() == 0.5f && page.drawer.SnapLengths.toList() == listOf("1px", "12rem"))
        check(page.drawer.ResolveSnapLength("1px", 600f) == 1f)
        check(page.drawer.ResolveSnapLength("1", 600f) == 600f)
        check(page.drawer.ResolveSnapLength("12rem", 600f) == 192f)
        check(page.drawer.ResolveSnapLength("-1px", 600f).isNaN())
        check(page.upload.DialogOptions().Filters.Count == 1 && page.upload.DialogOptions().AllowMultiple)
        check(page.phone.KeyboardOptions.KeyboardType == TextInputKeyboardType.Phone)
        check(NodeTextInputOptionsTable.ResolveOrDefault(Arena, element("digits-digit-0")).KeyboardType == TextInputKeyboardType.Phone)
        check(Arena.GetBoxModel(element("phone")).BorderBox.Width in 40f..190f)
        check(page.day.Step(1) && page.day.Valid && page.day.Value != "2024-02-29")
        click("day-picker")
        check(!element("day-picker-calendar").IsNone)
        Input.OnVirtualKeyDown(VirtualKey.Escape, KeyModifiers.None)
        RenderFrame(16.0)
        click("years-year-picker")
        repeat(4) { RenderFrame(16.0) }
        Input.OnVirtualKeyDown(VirtualKey.End, KeyModifiers.None)
        RenderFrame(16.0)
        Input.OnVirtualKeyDown(VirtualKey.Enter, KeyModifiers.None)
        RenderFrame(16.0)
        check(page.calendar.Month.Year == 9999) { "Year " + page.calendar.Month.Year }
        click("years-year-picker")
        repeat(3) { RenderFrame(16.0) }
        Input.OnVirtualKeyDown(VirtualKey.Home, KeyModifiers.None)
        RenderFrame(16.0)
        Input.OnVirtualKeyDown(VirtualKey.Enter, KeyModifiers.None)
        RenderFrame(16.0)
        check(page.calendar.Month.Year == 1)
        page.name = "anna"
        repeat(2) { RenderFrame(16.0) }
        page.name = "anna2"
        repeat(2) { RenderFrame(16.0) }
        check(page.changes == listOf(QuestionStatus.Answered)) { "Question status " + page.changes }
        click("questions-next")
        page.custom = "a@example.com"
        repeat(4) { RenderFrame(16.0) }
        check(page.other == listOf(QuestionStatus.Answered)) { "Custom answer " + page.other }
        page.custom = ""
        repeat(4) { RenderFrame(16.0) }
        check(page.other.last() == QuestionStatus.Unanswered)
    }
}

private class DataAdapters : View() {
    var name by state("first")
    lateinit var field: shadcn.Field
    lateinit var form: shadcn.Form
    lateinit var request: ValidationRequest
    lateinit var schema: ValidationRequest
    var valid = 0
    var invalid = 0
    var circles = 0
    var clicked = 0
    var messages = ToastManager()
    var count = 0
    var removed = 0
    override fun body() = ui {
        VStack(8) {
            Form("", ::name, asyncSchema = { _, r -> schema = r }, onSubmit = { valid++ }, onInvalidSubmit = { invalid++ }) {
                FormField("username", "", ::name, rules = rules<String>("required|min:2"),
                    asyncRule = { _, r -> request = r }, validateOnModelUpdate = false) { binding ->
                    Input(binding::value)
                }.Ref { field = it }
            }.Ref { form = it }
            NumberField(defaultValue = 1234.567, formatOptions = NumberFormatOptions(locale = "en-US",
                minimumFractionDigits = 1, maximumFractionDigits = 2, signDisplay = SignDisplay.Always, unit = "kg")).id("measure")
            val rows = listOf(4, -2, 1)
            ChartContainer(data = rows, label = { it.toString() }, config = listOf(ChartSeries<Int>("gain") { it.toFloat() }),
                legendProps = { NameKey = "metric"; OnSelect = { clicked++ } },
                crosshair = ChartCrosshair(rows, x = { it.toFloat() },
                    y = listOf({ n: Int -> n.toFloat() }, { n: Int -> n * 3f }), circles = { _, point ->
                    check(point.XScale.Min == -2f && point.XScale.Max == 4f)
                    check(point.YScale.Min == -6f && point.YScale.Max == 12f)
                    circles++
                    listOf(ChartCircle().apply { X = point.XScale.Map(0f); Y = point.YScale.Map(1f) }, ChartCircle())
                }), tooltip = ChartTooltip(rows, triggerMap = mapOf("column" to { v, _ -> "Value" + v }))).id("graph")
            CodeBlockToken(CodeToken("value", htmlStyle = mapOf("--shiki-light" to "#dc0000", "font-weight" to "700"))).id("color")
            Toaster(toastManager = messages, toastOptions = { Duration = 500.0; CancelLabel = "Cancel" }).id("feed")
        }.fillWidth().padding(12)
    }
}

private fun dataAdapters() {
    val page = DataAdapters()
    headless(page, 550, 810, configure = { shadcn() }) {
        check(StyleResolver.GetComputedStyle(Arena, element("color")).FontWeight == 700)
        check(!page.form.Submit() && page.form.Pending && page.field.Pending)
        val stale = page.request
        val expired = page.schema
        page.name = "next"
        repeat(3) { RenderFrame(16.0) }
        check(stale.Cancelled && expired.Cancelled && !page.form.Pending)
        stale.Reject("stale")
        expired.Reject("stale")
        page.form.Submit()
        page.request.Complete()
        page.schema.AddError("username", "taken")
        page.schema.Complete()
        check(page.invalid == 1 && page.field.Messages.single() == "taken")
        page.form.Submit()
        page.schema.Complete()
        page.request.Complete()
        check(page.valid == 1 && page.field.Messages.isEmpty())
        page.form.Submit()
        page.form.Reset()
        check(!page.form.Pending && page.request.Cancelled && page.schema.Cancelled)
        check(rules<String>(mapOf("min" to 4)).single()("abc") != null)
        check(Arena.GetText(element("measure-value")) == "+1,234.57 kg") { "Number formatting " + Arena.GetText(element("measure-value")) }
        click("metric-gain")
        check(page.clicked == 1)
        val bar = Arena.GetBoxModel(element("graph-bar-1-0")).BorderBox
        check(bar.Height > 0f)
        Input.OnPointerMoved(bar.X + 2, bar.Y + 2)
        repeat(3) { RenderFrame(16.0) }
        check(page.circles > 0 && !element("graph-point-1").IsNone)
        check(Arena.GetText(element("graph-tip-text"))?.contains("Value-2") == true)
        val notice = ToastMessage("Pending", "task")
        notice.Loading = true
        notice.OnClose = { page.count++ }
        notice.OnRemove = { page.removed++ }
        page.messages.Add(notice)
        repeat(8) { RenderFrame(100.0) }
        check(notice.Open && !element("feed-cancel").IsNone)
        page.messages.Add(ToastMessage("Complete", "task"))
        repeat(2) { RenderFrame(16.0) }
        check(Arena.GetText(element("feed-title")) == "Complete" && notice.UpdateKey == 1)
        notice.Pause()
        repeat(8) { RenderFrame(100.0) }
        check(notice.Open)
        notice.Resume()
        repeat(8) { RenderFrame(100.0) }
        check(!notice.Open && page.count == 1 && page.removed == 1)
        val job = page.messages.Track(ToastMessage("Saving", "save"), Task.CompletedTask, "Saved", "Failed")
        repeat(3) { RenderFrame(16.0) }
        check(!job.Loading && job.Title == "Saved" && Arena.GetText(element("feed-title")) == "Saved")
        page.messages.Dismiss("save")
        check(!job.Open)
    }
}

private class MenuAdapters : View() {
    var checked by state(false)
    var selected = ""
    var opened = ""
    var lifecycle = 0
    var previews = 0
    lateinit var avatar: shadcn.Avatar
    lateinit var config: shadcn.ConfigProvider
    lateinit var child: shadcn.ConfigProvider
    override fun body() = ui {
        ConfigProvider(translations = mapOf("reka" to mapOf("calendarNext" to "Later"))) {
            Menubar(listOf(Option("file", children = listOf(
                Option("pin", menu = MenuOptions(checked = ::checked)),
                Option("recent", children = listOf(Option("item")))
            )), Option("edit", children = listOf(Option("copy")))), onUpdateModelValue = { opened = it },
                onSelect = { selected = it })
            Select<String>(options = listOf(Option("one")), contentProps = {
                MatchAnchorWidth = true
                MinPopupWidth = 208f
                ContentAttributes.Id = "matched-content"
            }).id("matched")
            Dialog("Open", contentProps = {
                ContentAttributes.Id = "body"
                ContentAttributes.Unmounted = { lifecycle++ }
                OnDismissing = { _, _ -> lifecycle++ }
                OverlayClosed = { _, _ -> lifecycle++ }
            }) { Text("Hi") }.id("dialog")
            Collapsible(defaultOpen = true, contentAttributes = { Id = "child"; ClassName = "details" }) { Text("content") }
            MessageScroller(height = 64, viewportAttributes = part { Id = "pane" }, contentAttributes = part { Id = "inside" },
                spacerAttributes = part { Id = "pad"; Style = { it.Height(12f) } }) { Text("message") }
            Attachment("File", previewProps = { PreviewAttributes.On(EventKind.Click, { previews++ }, false) })
                .id("attachment")
            ConfigProvider(translations = mapOf("reka" to mapOf("calendarPrev" to "Earlier"))) {
                Avatar("AB", imageProps = { SrcSet = "low.png 1x, high.png 2x"; ImageAttributes.Id = "portrait" })
                    .Ref { avatar = it }
            }.Ref { child = it }
        }.Ref { config = it }.style { Width(480f).Padding(12f) }
    }
}

private fun menuAdapters() {
    val page = MenuAdapters()
    headless(page, 580, 760, configure = { shadcn() }) {
        check(page.config.Resolve("calendarNext", "Next month") == "Later")
        check(page.child.Resolve("calendarNext", "Next month") == "Later")
        check(page.child.Resolve("calendarPrev", "Previous month") == "Earlier")
        check(page.avatar.SourceFor(1.5f) == "high.png" && !element("portrait").IsNone)
        page.avatar.SrcSet = "small.png 48w, big.png 96w"
        check(page.avatar.SourceFor(1f) == "small.png" && page.avatar.SourceFor(2f) == "big.png")
        check(!element("child").IsNone && !element("pane").IsNone && !element("inside").IsNone)
        check(Arena.GetBoxModel(element("pad")).BorderBox.Height == 12f)
        click("menubar-file")
        check(page.opened == "file")
        click("menubar-file-option-0")
        check(page.checked && page.selected == "pin")
        click("menubar-file-option-1")
        click("menubar-file-option-2")
        check(page.selected == "item")
        click("matched")
        repeat(3) { RenderFrame(16.0) }
        check(Arena.GetBoxModel(element("matched-content")).BorderBox.Width >= 208f)
        click("matched-option-0")
        click("dialog")
        check(!element("body").IsNone)
        click("dialog-close")
        check(page.lifecycle == 3)
        click("attachment")
        check(page.previews == 1)
    }
}

internal fun shadcnAdapterChecks() {
    layoutAdapters()
    inputAdapters()
    dataAdapters()
    menuAdapters()
    println("shadcn native adapters passed")
}
