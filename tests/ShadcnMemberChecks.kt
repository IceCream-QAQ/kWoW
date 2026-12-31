package checks

import System.DateOnly
import System.InvalidOperationException
import System.Threading.Tasks.Task
import WowUI.Core.EventKind
import WowUI.Core.KeyModifiers
import WowUI.Core.VirtualKey
import WowUI.Platform.Abstractions.SelectedFileInfo
import WowUI.Reactive.ReactiveScheduler
import shadcn.kwow.*
import shadcn.kwow.Button
import wowui.kotlin.*
import wowui.kotlin.hosting.headless

private class MemberForm : View() {
    var visible by state(true)
    var value by state("")
    var allow = false
    var notices = 0
    var clicks = 0
    var errors = 0
    var submits = 0
    var range by state(listOf(10f, 50f))
    var committed = 0
    var tags by state(emptyList<String>())
    var invalid = 0
    var pasted = 0
    var removed = 0
    var changeErrors = 0
    var locked by state(false)
    lateinit var field: shadcn.Input
    lateinit var entry: shadcn.TagsInput

    override fun body() = ui {
        VStack(8) {
            Alert("Hello", closable = true, visible = ::visible, onClose = { notices++ }).id("notice")
            Form(onInvalid = { errors++ }, onSubmit = { submits++ }) {
                Field("Name", controlId = "name", validateOnInput = true, validate = {
                    if (value.length < 2) "Two letters" else null
                }) {
                    Input(::value, clearable = true, showCount = true, maxlength = 3,
                        onBeforeClear = { allow }).id("name").Ref { field = it }
                }.id("field")
                Button("Send", type = ButtonType.Submit).id("send").on(EventKind.Click) { clicks++ }
            }
            Slider(values = ::range, minStepsBetweenThumbs = 2, step = 10f, onValueCommit = { committed++ }).id("range")
            TagsInput(::tags, max = 2, addOnPaste = true, delimiter = ";", convertValue = { it.uppercase() },
                onInvalid = { invalid++ }, onAddTag = { pasted++ }, onRemoveTag = { removed++ }).id("tags").Ref { entry = it }
            Switch(::locked, beforeChange = { _, _ -> error("denied") }, onChangeError = { changeErrors++ }).id("guard")
        }.fillWidth().padding(16)
    }
}

private fun changedFields() {
    val page = MemberForm()
    headless(page, 520, 600, configure = { shadcn() }) {
        click("notice-close")
        check(!page.visible && page.notices == 1)
        click("send")
        check(page.errors == 1 && page.clicks == 1)
        click("field-label")
        check(Context.Focus.FocusedNode == page.field.InputNode)
        Input.OnTextInput("ABCD")
        RenderFrame(16.0)
        check(page.value == "ABC" && Arena.GetText(element("shad-input-count")) == "3/3")
        check(Arena.GetText(element("field-error")).isNullOrBlank())
        click("send")
        check(page.submits == 1 && page.clicks == 2)
        click("name-clear")
        check(page.value == "ABC")
        page.allow = true
        click("name-clear")
        check(page.value == "")
        click("shad-slider-thumb")
        Input.OnVirtualKeyDown(VirtualKey.End, KeyModifiers.None)
        RenderFrame(16.0)
        check(page.range == listOf(30f, 50f) && page.committed >= 1)
        page.entry.Paste("day;day;night")
        RenderFrame(16.0)
        check(page.tags == listOf("DAY","NIGHT") && page.invalid == 1 && page.pasted == 2)
        click("tags-remove-0")
        check(page.removed == 1 && page.tags == listOf("NIGHT"))
        click("guard")
        check(page.changeErrors == 1 && !page.locked)
    }
}

private class LayerCases : View() {
    var closed = 0
    var confirmed = 0
    var rejected = 0
    var success = 0
    var expanded by state(false)
    var selected by state("north")
    lateinit var uploader: shadcn.Upload
    override fun body() = ui {
        VStack(10) {
            Select(::selected, defaultOpen = true, clearable = true, clearValue = "none") {
                OptionGroup("Ports") {
                    Option("north", "North harbour observation station")
                    Option("west", "West")
                }
            }.id("ports").style { Width(130f) }
            Dialog("Edit", title = "Details", unmountOnHide = false, onClosed = { closed++ }) {
                Input(defaultValue = "A").id("kept-input")
            }.id("kept")
            AlertDialog("Save", title = "Sure?", showCancel = false, onConfirm = { confirmed++ }).id("sure")
            Tooltip("Help", "Hover", delayDuration = 80, closeDelay = 60).id("help")
            Collapsible(::expanded, "More", unmountOnHide = false) { Input().id("inner") }
            Upload(accept = "image/*,.txt", onReject = { _, _ -> rejected++ },
                onSuccess = { success++ }).Ref { uploader = it }.id("files")
        }.fillWidth().padding(32)
    }
}

private fun changedLayers() {
    val page = LayerCases()
    headless(page, 480, 560, configure = { shadcn() }) {
        repeat(4) { RenderFrame(16.0) }
        val trigger = Arena.GetBoxModel(element("ports")).BorderBox
        val portal = Arena.GetBoxModel(element("ports-portal")).BorderBox
        check(portal.Y >= trigger.Y + trigger.Height && portal.X >= trigger.X - 1f) { "Initial anchor placement" }
        check(Arena.GetText(element("ports-group-0")) == "Ports")
        checkSelectChevron("ports")
        Input.OnVirtualKeyDown(VirtualKey.Escape, KeyModifiers.None)
        RenderFrame(16.0)
        click("ports-clear")
        check(page.selected == "none" && Context.Overlays.Count == 0)
        checkSelectChevron("ports")
        click("kept")
        val input = element("kept-input")
        click("kept-input")
        Input.OnTextInput("B")
        RenderFrame(16.0)
        Input.OnVirtualKeyDown(VirtualKey.Escape, KeyModifiers.None)
        RenderFrame(16.0)
        check(page.closed == 1 && Context.Overlays.Count == 0 && Arena.IsAlive(input))
        click("kept")
        check(input == element("kept-input") && Arena.GetText(input) == "AB")
        click("kept-close")
        check(page.closed == 2)
        click("sure")
        click("sure-confirm")
        check(page.confirmed == 1 && Context.Overlays.Count == 0)
        val box = Arena.GetBoxModel(element("help")).BorderBox
        Input.OnPointerMoved(box.X + 3, box.Y + 3)
        RenderFrame(20.0)
        check(Context.Overlays.Count == 0)
        RenderFrame(80.0)
        check(Context.Overlays.Count == 1)
        Input.OnPointerMoved(1f, 1f)
        RenderFrame(90.0)
        check(Context.Overlays.Count == 0)
        val child = element("inner")
        page.expanded = true
        RenderFrame(16.0)
        check(element("inner") == child)
        check(!page.uploader.AddFile(SelectedFileInfo("a.csv", "a.csv", 5L, null)))
        check(page.uploader.AddFile(SelectedFileInfo("b.txt", "b.txt", 3L, null)))
        check(page.success == 1 && page.rejected == 1)
    }
}

private class Questions : View() {
    lateinit var form: shadcn.Questionnaire
    lateinit var answer: shadcn.Input
    var invalid = 0
    var submits = 0
    override fun body() = ui {
        VStack(12) {
            Questionnaire(onInvalid = { invalid++ }, onSubmit = { submits++ }) {
                QuestionnaireItem("Name", required = true) {
                    QuestionnaireInput().id("name").Ref { answer = it }
                }
                QuestionnaireItem("Hidden", disabled = true) { Label("Skipped") }
                QuestionnaireItem("Team", defaultSkipped = true) {
                    RadioGroup(defaultValue = 1) {
                        RadioGroupItem(1, "A", indicator = { Text("a").id("first-indicator") })
                        RadioGroupItem(2, "B", indicator = { Text("b").id("second-indicator") })
                    }.id("choices")
                }
            }.id("quiz").Ref { form = it }.slot("submit-label") { Text("Save").id("save-label") }
        }.fillWidth().padding(18)
    }
}

private fun questionNavigation() {
    val page = Questions()
    headless(page, 480, 420, configure = { shadcn() }) {
        click("quiz-next")
        check(page.form.Index == 0 && page.invalid == 1)
        click("name")
        Input.OnTextInput("Ada")
        RenderFrame(16.0)
        check(Arena.GetBoxModel(element("name")).BorderBox.Height == 44f)
        click("quiz-next")
        check(page.form.Index == 2 && page.form.IsSkipped(2))
        check(!element("first-indicator").IsNone && !element("save-label").IsNone)
        click("choices-1")
        check(Arena.find(Context.Root, "first-indicator").IsNone && !element("second-indicator").IsNone)
        click("quiz-previous")
        check(page.form.Index == 0 && page.answer.Value == "Ada")
        click("quiz-next")
        click("quiz-next")
        check(page.submits == 1 && !page.form.IsSkipped(2))
        page.form.Reset()
        RenderFrame(16.0)
        check(page.form.Index == 0 && page.answer.Value == "" && page.form.IsSkipped(2))
    }
}

private class DateCases : View() {
    var date by state(DateOnly(2026, 12, 15))
    var visibleMonth by state(DateOnly(2026, 12, 1))
    var page by state(3)
    var perPage by state(5)
    var collapsed by state(false)
    var tab by state("A")
    var rangeStart by state<DateOnly?>(DateOnly(2026, 12, 2))
    var rangeEnd by state<DateOnly?>(DateOnly(2026, 12, 6))
    var completed = 0
    override fun body() = ui {
        VStack(8) {
            Calendar(::date, placeholder = ::visibleMonth, numberOfMonths = 2, pagedNavigation = true).id("cal")
            DateRangePicker(::rangeStart, ::rangeEnd, clearable = true).id("period")
            Pagination(52, ::page, pageSizes = listOf(5, 20), pageSize = ::perPage, showTotal = true).id("nav")
            ResizablePanelGroup(collapsible = true, collapsed = ::collapsed, onLayout = { completed++ },
                first = { Text("L") }, second = { Text("R") }).id("pane")
            Tabs(::tab, unmountOnHide = false, manualActivation = true) {
                TabPane("A") { Input().id("A-input") }
                TabPane("B") { Text("B") }
            }.id("tabs")
        }.padding(12).fillWidth()
    }
}

private fun changedDates() {
    val page = DateCases()
    headless(page, 760, 760, configure = { shadcn() }) {
        check(Arena.GetText(element("cal-weekday-0-0")) == "一" && Arena.GetText(element("cal-weekday-0-6")) == "日")
        click("cal-next")
        check(page.visibleMonth == DateOnly(2027, 2, 1))
        click("period")
        click("period-clear")
        check(page.rangeStart == null && page.rangeEnd == null)
        click("nav-sizes")
        click("nav-sizes-option-1")
        check(page.perPage == 20 && page.page == 3)
        click("pane-handle")
        Input.OnVirtualKeyDown(VirtualKey.Enter, KeyModifiers.None)
        RenderFrame(16.0)
        check(page.collapsed && page.completed == 1)
        val child = element("A-input")
        click("tabs-0")
        Input.OnVirtualKeyDown(VirtualKey.Right, KeyModifiers.None)
        RenderFrame(16.0)
        check(page.tab == "A" && Context.Focus.FocusedNode == element("tabs-1"))
        Input.OnVirtualKeyDown(VirtualKey.Enter, KeyModifiers.None)
        RenderFrame(16.0)
        check(page.tab == "B" && Arena.IsAlive(child))
    }
}

private class RichSlots : View() {
    var selected by state(listOf(1))
    var moves = 0
    var failures = 0
    var successes = 0
    var attempts = 0
    lateinit var upload: shadcn.Upload

    override fun body() = ui {
        VStack(10) {
            CheckboxGroup(::selected, listOf(Option(1, "A"), Option(2, "B"), Option(3, "C", true)),
                parentLabel = "All").id("all")
            Table(listOf("A","B","C"), rowSpan = { row, col -> if (row == "A" && col == 0) 2 else 1 },
                rowKey = { it }, caption = "Span") {
                TableColumn("Group", width = 120, renderHeader = { Text("Group").id("custom-head") }) { it }
                TableColumn("Data") { it }
            }.id("merged").slot("footer") { Text("Total").id("custom-foot") }
            ChartContainer(listOf("A","B"), listOf(10f, 20f), series = "Scores",
                crosshair = { ShowHorizontalLine = true; OnCrosshairMove = { _, _, _ -> moves++ } },
                tooltip = { ShowDelay = 15; HideDelay = 20 }).id("plot")
                .slot("tooltip-0") { Text("First").id("first-tip") }
            Upload(onError = { failures++ }, onSuccess = { successes++ }).id("job")
                .Configure { c ->
                    c.Request = { file, token ->
                        attempts++
                        if (file.Name == "wait") Task.Delay(-1, token)
                        else if (attempts == 1) Task.FromException(InvalidOperationException("test"))
                        else Task.CompletedTask
                    }
                }.Ref { upload = it }
        }.padding(16).fillWidth()
    }
}

private fun changedSlots() {
    val page = RichSlots()
    headless(page, 620, 820, configure = { shadcn() }) {
        click("all-parent")
        check(page.selected == listOf(1, 2))
        click("all-parent")
        check(page.selected.isEmpty())
        check(!element("custom-head").IsNone && !element("custom-foot").IsNone)
        val spanning = Arena.GetBoxModel(element("merged-cell-0-0")).BorderBox
        val single = Arena.GetBoxModel(element("merged-cell-0-1")).BorderBox
        check(spanning.Height > single.Height * 1.9f && spanning.Width == 120f)
        check(Arena.find(Context.Root, "merged-cell-1-0").IsNone)
        val bar = Arena.GetBoxModel(element("plot-column-0")).BorderBox
        Input.OnPointerMoved(bar.X + bar.Width/2, bar.Y + 24)
        repeat(3) { RenderFrame(16.0) }
        check(page.moves > 0 && !element("first-tip").IsNone)
        val sample = SelectedFileInfo("a", "a", 1L, null)
        check(page.upload.AddFile(sample))
        repeat(3) { RenderFrame(16.0) }
        check(page.failures == 1 && page.upload.Pending == 0)
        click("job-retry-0")
        RenderFrame(16.0)
        check(page.successes == 1 && page.attempts == 2)
        checkLucide("job-remove-0-icon", "x")
        click("job-remove-0-icon")
        check(page.upload.AddFile(SelectedFileInfo("wait", "wait", 0L, null)))
        check(page.upload.Pending == 1)
        RenderFrame(16.0)
        checkLucide("job-pending-0", "loader-circle")
        page.upload.Remove(0)
        RenderFrame(16.0)
        check(page.upload.Pending == 0 && page.upload.Files.Count == 0)
    }
}

fun shadcnMemberChecks() {
    val baseline = ReactiveScheduler.Current.ActiveEffectsCount
    changedFields()
    changedLayers()
    questionNavigation()
    changedDates()
    changedSlots()
    check(ReactiveScheduler.Current.ActiveEffectsCount == baseline)
}
