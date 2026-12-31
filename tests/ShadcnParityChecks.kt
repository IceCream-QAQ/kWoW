package checks

import System.DateOnly
import WowUI.Core.KeyModifiers
import WowUI.Core.VirtualKey
import WowUI.Reactive.ReactiveScheduler
import shadcn.kwow.*
import shadcn.kwow.Button
import wowui.kotlin.*
import wowui.kotlin.hosting.headless

private class SelectionCases : View() {
    var city by state("N")
    var flag by state(false)
    var checkState by state(CheckState.Indeterminate)
    var section by state(false)
    var selected by state("east")
    var query by state("")
    var picks by state(listOf("east"))
    var inspected = ""
    var entered = 0
    var navigated = ""
    private val options = listOf(Option("north", "North"), Option("east", "East"))
    override fun body() = ui {
        VStack(8) {
            Select(::city, options, by = { a, b -> a.first().lowercaseChar() == b.first().lowercaseChar() },
                renderValue = { current -> Text(current.single().label).id("selected-value") },
                contentProps = { Width = 180f }).id("place")
            DropdownMenu<String>("Options", onNavigate = { navigated = it }) {
                MenuItem("flag", "Flag", checked = ::flag)
                SubMenu("sub", "More", open = ::section) {
                    MenuItem("help", "Help", href = "/help", renderShortcut = { Text("F1").id("hint") })
                }
                MenuGroup("Direction", type = MenuGroupType.RadioGroup, modelValue = ::selected) {
                    MenuItem("north", "North")
                    MenuItem("east", "East")
                }
                MenuItem("mixed", "Mixed", checkedState = ::checkState)
            }.id("popup")
            Command(options = options, search = ::query, onEntryFocus = { entered++ },
                onSelect = { inspected = it }, renderEmpty = { Text("None").id("none") }).id("cmd")
            CommandDialog<String>(title = "Pick", trigger = "Show", options = options, modelValue = ::picks,
                multiple = true, max = 1, selectionBehavior = SelectionBehavior.Replace,
                renderOption = { option -> Text(option.label).id("dialog-" + option.value) }).id("commands")
        }.fillWidth().padding(20)
    }
}

private fun selectionParity() {
    val page = SelectionCases()
    headless(page, 520, 680, configure = { shadcn() }) {
        RenderFrame(16.0)
        check(Arena.GetText(element("selected-value")) == "North")
        click("place")
        check(Arena.GetBoxModel(element("place-portal")).BorderBox.Width == 180f)
        click("place-option-1")
        check(page.city == "east" && Arena.GetText(element("selected-value")) == "East")
        click("popup")
        checkLucide("popup-check-5", "minus")
        click("popup-option-5")
        check(page.checkState == CheckState.Checked)
        checkLucide("popup-check-5", "check")
        click("popup-option-0")
        check(page.flag)
        click("popup-option-3")
        check(page.selected == "north")
        click("popup-option-1")
        check(page.section && !element("hint").IsNone)
        click("popup-option-2")
        check(page.navigated == "/help")
        click("cmd-query")
        Input.OnTextInput("Nor")
        RenderFrame(16.0)
        check(page.entered > 0 && page.query == "Nor")
        Input.OnVirtualKeyDown(VirtualKey.Enter, KeyModifiers.None)
        RenderFrame(16.0)
        check(page.inspected == "north")
        click("commands")
        click("dialog-north")
        check(page.picks == listOf("north"))
        Input.OnVirtualKeyDown(VirtualKey.Escape, KeyModifiers.None)
        RenderFrame(16.0)
        check(Context.Overlays.Count == 0)
    }
}

private class SurveyCases : View() {
    var answers = emptyList<QuestionAnswer>()
    var invalid = -1
    var skipped by state(false)
    var status = QuestionStatus.Unanswered
    override fun body() = ui {
        Questionnaire(items = listOf(
            QuestionItem("ports", "Ports", required = true, multiple = true, choices = listOf(
                QuestionChoice("A"), QuestionChoice("B", disabled = true), QuestionChoice("C")),
                onUpdateStatus = { status = it }),
            QuestionItem("email", inputProps = QuestionInput(type = InputType.Email), skipped = ::skipped)
        ), slots = QuestionSlots(renderError = { q -> Text(q.item.error).id("survey-error") },
            renderChoice = { c -> Text(c.choice.label).id("answer-" + c.choice.value) }),
            onAnswers = { answers = it }, onInvalid = { invalid = it }, onSubmit = {}).id("survey")
    }
}

private fun surveyParity() {
    val survey = SurveyCases()
    headless(survey, 460, 460, configure = { shadcn() }) {
        click("survey-next")
        check(survey.invalid == 0 && !element("survey-error").IsNone)
        click("ports-item-0")
        click("ports-item-2")
        check(survey.status == QuestionStatus.Answered)
        click("survey-next")
        click("email")
        Input.OnTextInput("a@example.org")
        RenderFrame(16.0)
        click("survey-previous")
        click("survey-next")
        click("survey-next")
        check(survey.answers[0].selections == listOf("A","C"))
        check(survey.answers[1].text == "a@example.org")
        click("survey-skip")
        check(survey.skipped && survey.answers[1].status == QuestionStatus.Skipped)
    }
}

private class ParameterCases : View() {
    var otp by state("12")
    var count by state(12.5)
    var answer by state("")
    var allowed by state(false)
    var period = ""
    var changed = 0
    var saved = ""
    var pages by state(2)
    lateinit var field: shadcn.Field
    lateinit var form: shadcn.Form
    lateinit var guard: shadcn.Switch
    override fun body() = ui {
        VStack(10) {
            Form(submitLabel = "Save", onSubmit = { saved = answer }) {
                FieldSet("Person", orientation = Orientation.Horizontal, labelWidth = 95, renderLegend = { Text("About") }) {
                    FormField("person", defaultValue = "", modelValue = ::answer,
                        rules = listOf({ v: String -> if (v.length < 3) "Too short" else null }),
                        onUpdateModelValue = { changed++ }) { binding ->
                        Input(binding::value, width = 150, height = 36).id("person")
                    }.Ref { field = it }
                }
            }.id("details").Ref { form = it }
            Switch(::allowed, value = "yes", beforeChangeAsync = { _, _, finish -> finish(false) }).id("permission").Ref { guard = it }
            InputOtp(::otp, maxlength = 4, groups = listOf(2, 2), width = 38,
                renderCell = { cell -> Text(cell.char ?: "_").id("content-" + cell.index) },
                renderSeparator = { Text("or").id("split-otp") }).id("otp")
            NumberField(::count, formatLocale = "de-DE", format = "N2").id("numeric")
            Pagination(total = 200, page = ::pages, showEdges = true,
                renderPage = { n, selected -> Text(if (selected) "active" else n.toString()).id("number-" + n) },
                renderEllipsis = { Text("more").id("more") }).id("pager")
            DateRangePicker(defaultValue = Pair(DateOnly(2026,1,2), DateOnly(2026,1,3)), shortcuts = listOf(
                DateShortcut("One", DateOnly(2026,3,1), DateOnly(2026,3,4))),
                renderShortcut = { Text(it.label).id("period-select") },
                onUpdateModelValue = { a, b -> period = a.toString() + b.toString() }).id("period")
        }.fillWidth().padding(12)
    }
}

private fun parameterParity() {
    val page = ParameterCases()
    headless(page, 580, 840, configure = { shadcn() }) {
        click("person")
        Input.OnTextInput("Al")
        repeat(2) { RenderFrame(16.0) }
        check(page.answer == "Al" && page.changed == 1 && page.field.Error == "Too short")
        Input.OnTextInput("i")
        repeat(2) { RenderFrame(16.0) }
        check(page.form.Submit() && page.saved == "Ali")
        check(Arena.GetBoxModel(element("person")).BorderBox.Width == 150f)
        check(Arena.GetText(element("content-0")) == "1" && !element("split-otp").IsNone)
        page.otp = "39"
        RenderFrame(16.0)
        check(Arena.GetText(element("content-1")) == "9")
        check(Arena.GetText(element("numeric-value")) == "12,50")
        click("permission")
        repeat(3) { RenderFrame(16.0) }
        check(!page.guard.Pending && !page.allowed)
        check(Arena.GetText(element("number-2")) == "active" && !element("more").IsNone)
        click("pager-number-3")
        check(page.pages == 3 && Arena.GetText(element("number-3")) == "active")
        click("period")
        click("period-select")
        check(page.period.isNotEmpty() && Context.Overlays.Count == 0)
    }
}

private class DataCases : View() {
    var split by state(listOf(35f, 65f))
    var step by state(1)
    var anchor = ""
    var stored = emptyList<Float>()
    lateinit var chart: shadcn.ChartContainer
    lateinit var scroller: shadcn.MessageScroller
    private val storage = object : PanelStorage {
        override fun restore(id: String): List<Float>? = null
        override fun save(id: String, layout: List<Float>) { stored = layout }
    }
    override fun body() = ui {
        VStack(8) {
            ChartContainer(data = listOf(1, 2), label = { "Week " + it }, config = listOf(
                ChartSeries<Int>("sales") { it * 5f }, ChartSeries<Int>("stock") { it * 10f }
            ), height = 72, crosshair = ChartCrosshair(listOf(1, 2), id = { "row-" + it },
                snapMode = ChartSnapMode.XY), renderTooltip = { row, values ->
                Text("row-" + row + "-" + values.size).id("chart-tooltip")
            }).id("series").Ref { chart = it }
            Table(listOf("abc", "def"), stickyHeader = true,
                renderOverflow = { cell -> Text(cell.value).id("full-cell") }) {
                TableColumnGroup("Codes") {
                    TableColumn("ID", width = 120, prop = { it.length }, fixedSide = FixedColumn.Left)
                    TableColumn("Name", showOverflowTooltip = true) { it }
                }
            }.id("groups")
            ResizablePanelGroup(layout = ::split, autoSaveId = "test", storage = storage, hitAreaMargins = 2f,
                first = { Label("A") }, second = { Label("B") }).id("panels")
            MessageScroller(height = 80, autoScroll = false, scrollPreviousItemPeek = 4f,
                onVisibilityChange = { id, _ -> anchor = id ?: "" }) {
                for (i in 0..6) MessageScrollerItem("message-" + i, scrollAnchor = true) { Text("Line " + i) }.height(28)
            }.id("messages").Ref { scroller = it }
            Stepper(::step) {
                StepperItem(1, "First")
                StepperItem(2, "Second") { s -> Text(if (s.active) "yes" else "no").id("second-state") }
            }.id("steps")
            CodeBlock(listOf(CodeLine(listOf(CodeToken("val", bold = true), CodeToken(" x")), LineVariant.Added)),
                renderToken = { token, i, _ -> Text(token.text).id("token-" + i) }).id("code")
        }.fillWidth().padding(14)
    }
}

private fun dataParity() {
    val page = DataCases()
    headless(page, 610, 900, configure = { shadcn() }) {
        repeat(3) { RenderFrame(16.0) }
        check(Arena.GetText(element("groups-group-0-0")) == "Codes")
        check(Arena.GetText(element("groups-cell-0-0")) == "3")
        val a = Arena.GetBoxModel(element("series-bar-0-0")).BorderBox
        val b = Arena.GetBoxModel(element("series-bar-0-1")).BorderBox
        check(b.X > a.X && b.Height > a.Height && a.Height > 0f)
        Input.OnPointerMoved(b.X + 2, b.Y + 2)
        repeat(3) { RenderFrame(16.0) }
        check(page.chart.HighlightedId == "row-1" && Arena.GetText(element("chart-tooltip")) == "row-1-2")
        click("panels-handle")
        Input.OnVirtualKeyDown(VirtualKey.Right, KeyModifiers.None)
        RenderFrame(16.0)
        check(page.split == listOf(40f,60f) && page.stored == page.split)
        page.scroller.ScrollToEdge(true, true)
        repeat(16) { RenderFrame(16.0) }
        check(page.anchor.isNotEmpty() && page.scroller.VisibleMessageIds.contains("message-6"))
        click("steps-1")
        RenderFrame(16.0)
        check(page.step == 2 && Arena.GetText(element("second-state")) == "yes")
        check(Arena.GetText(element("token-0")) == "val")
    }
}

private class ExtraCases : View() {
    var hidden by state(false)
    var mixed by state(CheckState.Indeterminate)
    var close = 0
    var month = 0
    var opened = -1
    var choice = ""
    var records = emptyList<Float>()
    var selected by state("one")
    val messages = ToastManager()
    lateinit var form: shadcn.Form
    lateinit var monthPicker: shadcn.Calendar
    override fun body() = ui {
        VStack(8) {
            Form(keepValues = true, onSubmit = {}) {
                If({ !hidden }) {
                    FormField("memo", defaultValue = "", keepValue = true) { model ->
                        Input(model::value).id("memo")
                    }
                }
                Select<String>(options = listOf(Option("one", "One")), nullableValue = "none")
                    .Configure { it.Name = "value" }.id("null-choice")
            }.id("form-state").Ref { form = it }
            CheckboxButton(::mixed, label = "Mixed").id("mixed")
            Dialog("Open", defaultOpen = false, contentProps = {
                ContentId = "custom-dialog"
                Width = 270f
                CloseAutoFocus = { close++ }
            }) { Label("Hello") }.id("panel")
            ImageViewer(imageItems = listOf(ViewerImage("first.bmp", "First"), ViewerImage("second.bmp", "Second")),
                onUpdateIndex = { opened = it }, renderImage = { image, i -> Text(image.alt).id("thumbnail-" + i) }).id("pictures")
            Calendar(defaultValue = DateOnly(2026, 3, 1), layout = CalendarLayout.MonthAndYear, yearRange = 2024..2029,
                onUpdatePlaceholder = { month = it.Month }).id("month").Ref { monthPicker = it }
            ResizablePanelGroup(defaultLayout = listOf(30f, 30f, 40f), onLayout = { records = it }) {
                ResizablePanel(order = 3) { Text("last").id("last-pane") }
                ResizableHandle(hitAreaMargins = 2f) { Text("move").id("grip") }
                ResizablePanel(order = 1) { Text("first").id("first-pane") }
                ResizablePanel(order = 2) { Text("mid").id("mid-pane") }
            }
            RadioGroup(::selected) {
                RadioButton("one", "One")
                RadioButton("two", "Two", onSelect = { choice = it })
            }.id("radio")
            ToastToaster(limit = 2, label = "Messages", toastManager = messages).id("notices")
        }.fillWidth().padding(16)
    }
}

private fun extraParity() {
    val page = ExtraCases()
    headless(page, 620, 1060, configure = { shadcn() }) {
        click("memo")
        Input.OnTextInput("Save")
        RenderFrame(16.0)
        page.hidden = true
        RenderFrame(16.0)
        page.hidden = false
        repeat(3) { RenderFrame(16.0) }
        check(Arena.GetText(element("memo")) == "Save") { "Field value was not retained" }
        check(page.form.SubmittedValues()["value"].first() == "none")
        click("mixed")
        check(page.mixed == CheckState.Checked)
        click("panel")
        check(Arena.GetBoxModel(element("custom-dialog")).BorderBox.Width == 270f)
        click("panel-close")
        check(page.close == 1)
        click("thumbnail-1")
        check(page.opened == 1)
        click("pictures-close")
        click("month-month-picker")
        click("month-month-picker-option-4")
        check(page.monthPicker.Month.Month == 5 && page.month == 5)
        check(Arena.GetBoxModel(element("first-pane")).BorderBox.X < Arena.GetBoxModel(element("mid-pane")).BorderBox.X)
        click("grip")
        Input.OnVirtualKeyDown(VirtualKey.Right, KeyModifiers.None)
        RenderFrame(16.0)
        check(page.records.size == 3 && page.records.first() > 30f)
        click("radio-1")
        check(page.choice == "two")
        page.messages.Notify("Hello")
        RenderFrame(16.0)
        check(Arena.GetText(element("notices-title")) == "Hello")
        click("notices-close")
        check(Context.Overlays.Count == 0)
    }
}

fun shadcnParityChecks() {
    val baseline = ReactiveScheduler.Current.ActiveEffectsCount
    selectionParity()
    surveyParity()
    parameterParity()
    dataParity()
    extraParity()
    check(ReactiveScheduler.Current.ActiveEffectsCount == baseline)
}
