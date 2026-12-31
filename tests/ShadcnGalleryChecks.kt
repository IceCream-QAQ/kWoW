package checks

import System.Type
import WowUI.Core.ActionDisposable
import WowUI.Core.EventKind
import WowUI.Core.KeyModifiers
import WowUI.Core.VirtualKey
import WowUI.Desktop.WowUIDesktopSession
import WowUI.Platform.Abstractions.SelectedFileInfo
import WowUI.Reactive.ReactiveScheduler
import samples.ShadcnGallery
import shadcn.ShadComponent
import shadcn.kwow.Orientation
import shadcn.kwow.shadcn
import wowui.kotlin.hosting.headless
import wowui.kotlin.hosting.application

// Public root exports of @icecreamqaq/shadcn 0.7.1 (f0cb775a3f), with the Vue S prefix removed.
internal val reference = setOf(
    "Accordion", "AlertDialog", "Alert", "AspectRatio", "Attachment", "Avatar", "Badge",
    "Breadcrumb", "Bubble", "ButtonGroup", "Button", "Calendar", "Card", "Carousel",
    "ChartContainer", "CheckboxGroup", "Checkbox", "CodeBlock", "Collapsible", "Combobox", "Command",
    "ConfigProvider", "ContextMenu", "DataTable", "DatePicker", "Dialog", "Drawer", "DropdownMenu",
    "Empty", "Field", "Form", "HoverCard", "ImageViewer", "InputOtp", "Input",
    "Item", "Kbd", "Label", "Marker", "Menu", "Menubar", "MessageScroller",
    "Message", "NativeSelect", "NavigationMenu", "NumberField", "Pagination", "PinInput", "Popover",
    "Progress", "Questionnaire", "RadioGroup", "RangeCalendar", "ResizablePanelGroup", "ScrollArea", "Select",
    "Separator", "Sheet", "Sidebar", "Skeleton", "Slider", "Toaster", "Spinner",
    "Stepper", "Switch", "Table", "Tabs", "TagsInput", "Textarea", "Toast",
    "ToggleGroup", "Toggle", "Tooltip", "Tour", "Trace", "Typography", "Upload",
    "Watermark"
)

private fun WowUIDesktopSession.control(id: String): ShadComponent {
    val node = element(id)
    for (i in 0 until Arena.MountedComponents.Count) {
        val component = Arena.MountedComponents[i]
        if (component.RootNode == node) return component as ShadComponent
    }
    error("Not a mounted component: $id")
}

private fun WowUIDesktopSession.press(key: VirtualKey) {
    Input.OnVirtualKeyDown(key, KeyModifiers.None)
    RenderFrame(16.0)
}

private fun WowUIDesktopSession.testFields() {
    click("profile-form-submit")
    check(Arena.GetText(element("gallery-status")) == "请填写姓名")
    click("profile-name-control")
    Input.OnTextInput("林舟")
    press(VirtualKey.Enter)
    check(Arena.GetText(element("gallery-status")) == "已保存  林舟")
    click("quantity-plus")
    check((control("quantity") as shadcn.NumberField).Value == 4.0)
    click("tags-editor")
    Input.OnTextInput("CLR")
    press(VirtualKey.Enter)
    check((control("tags") as shadcn.TagsInput).Value.size == 3)
    click("tags-remove-2")
    check((control("tags") as shadcn.TagsInput).Value.size == 2)
    click("otp-digit-0")
    Input.OnTextInput("0x12345")
    RenderFrame(16.0)
    check((control("otp") as shadcn.InputOtp).Value == "012345")
    click("pin-digit-0")
    Input.OnTextInput("2048")
    RenderFrame(16.0)
    check(Arena.GetText(element("pin-digit-3")) == "•")
}

internal fun WowUIDesktopSession.checkSelectChevron(id: String, inset: Float = 9f) {
    checkLucide("$id-chevron", "chevron-down")
    val trigger = Arena.GetBoxModel(element(id)).BorderBox
    val icon = Arena.GetBoxModel(element("$id-chevron")).BorderBox
    val value = Arena.GetBoxModel(element("$id-value")).BorderBox
    check(icon.Width == 16f && icon.Height == 16f)
    check(kotlin.math.abs(trigger.X + trigger.Width - icon.X - icon.Width - inset) < 1f) { "$id chevron moved away from the right edge" }
    check(kotlin.math.abs(trigger.Y + trigger.Height / 2 - icon.Y - icon.Height / 2) < 1f) { "$id chevron is off center" }
    check(value.X + value.Width <= icon.X)
}

private fun WowUIDesktopSession.testChoices() {
    checkSelectChevron("port")
    checkSelectChevron("native-port", 11f)
    checkSelectChevron("search-port")
    click("port-chevron")
    check(Context.Overlays.HasOpenOverlays)
    checkLucide("port-check-0", "check")
    click("port-option-1")
    check(!Context.Overlays.HasOpenOverlays && (control("native-port") as shadcn.NativeSelect).SelectedIndex == 1)
    click("search-port")
    click("search-port-query")
    Input.OnTextInput("北")
    press(VirtualKey.Enter)
    check((control("port") as shadcn.Select).SelectedIndex == 2)
    click("ports-item-0")
    check(Arena.GetText(element("selection-count")) == "已选  2 项")
    check(!Arena.IsFocusable(element("ports-item-1")))
    click("port-toggles-item-0")
    check(Arena.GetText(element("selection-count")) == "已选  1 项")
    click("port-multi")
    click("port-multi-option-1")
    check(Context.Overlays.Count == 1 && !Arena.IsFocusable(element("port-multi-option-0")))
    press(VirtualKey.Escape)
    check(Arena.GetText(element("selection-count")) == "已选  2 项")
    click("command")
    click("command-option-2")
    check(Arena.GetText(element("gallery-status")) == "执行  archive")
}

private fun WowUIDesktopSession.testOverlays() {
    click("dialog")
    check(Context.Overlays.Count == 1)
    click("dialog-done")
    check(Context.Overlays.Count == 0)
    click("confirm")
    check(Context.Focus.FocusedNode == element("confirm-cancel"))
    press(VirtualKey.Enter)
    check(Context.Overlays.Count == 0 && Arena.GetText(element("gallery-status")) != "已归档")
    click("confirm")
    click("confirm-confirm")
    check(Arena.GetText(element("gallery-status")) == "已归档")
    for (id in listOf("drawer", "sheet", "popover")) {
        click(id)
        check(Context.Overlays.Count == 1) { "Failed to open $id" }
        if (id == "drawer") {
            val grip = Arena.GetBoxModel(element("drawer-grip")).BorderBox
            val handle = Arena.GetBoxModel(element("drawer-handle")).BorderBox
            check(grip.Width == 100f && grip.Height == 4f && handle.Width > grip.Width)
            check(kotlin.math.abs(grip.X + grip.Width / 2 - handle.X - handle.Width / 2) < 1f)
        }
        press(VirtualKey.Escape)
        check(Context.Overlays.Count == 0)
    }
    click("popover")
    Input.OnPointerDown(1f, 1f)
    Input.OnPointerUp(1f, 1f)
    RenderFrame(16.0)
    check(Context.Overlays.Count == 0)
    for (id in listOf("hover", "tip")) {
        val box = Arena.GetBoxModel(element(id)).BorderBox
        Input.OnPointerMoved(box.X + 10, box.Y + 10)
        RenderFrame(16.0)
        check(Context.Overlays.Count == 1)
        Input.OnPointerMoved(1f, 1f)
        repeat(12) { RenderFrame(16.0) }
        check(Context.Overlays.Count == 0)
    }
    click("toast")
    check(Context.Overlays.Count == 1)
    repeat(20) { RenderFrame(100.0) }
    check(Context.Overlays.Count == 0)
    click("notify")
    click("toaster-close")
    RenderFrame(16.0)
    check(Arena.GetText(element("toaster-title")) == "完成")
    click("toaster-close")
    click("tour")
    click("tour-next")
    check((control("tour") as shadcn.Tour).Step == 1)
    click("tour-next")
    check(Context.Overlays.Count == 0)
}

private fun WowUIDesktopSession.exercise(route: String) {
    when (route) {
        "basics" -> {
            checkSelectChevron("gallery-style")
            checkSelectChevron("gallery-color")
            check(Arena.GetText(element("gallery-style-value")) == "Nova")
            click("gallery-style-chevron")
            click("gallery-style-option-1")
            check(Arena.GetBoxModel(element("gallery-style")).BorderBox.Height == 36f)
            checkSelectChevron("gallery-style")
            checkSelectChevron("gallery-color")
            click("gallery-style")
            click("gallery-style-option-0")
            click("gallery-theme")
            click("gallery-theme")
        }
        "inputs" -> testFields()
        "choices" -> testChoices()
        "layout" -> {
            val first = Arena.GetBoxModel(element("Watermark-mark-0")).BorderBox
            check(Arena.GetBoxModel(element("Watermark-mark-1")).BorderBox.X > first.X)
            check(Arena.GetBoxModel(element("Watermark-mark-3")).BorderBox.Y > first.Y)
            checkLucide("questions-icon-1", "chevron-down")
            click("questions-icon-1")
            checkLucide("questions-icon-1", "chevron-up")
            check((control("questions") as shadcn.Accordion).Selected.single() == 1)
            click("under-mark")
            check(Arena.GetText(element("gallery-status")) == "已打开概览")
            click("slides-next")
            check((control("slides") as shadcn.Carousel).Index == 1)
            click("split-handle")
            press(VirtualKey.Right)
            check((control("split") as shadcn.ResizablePanelGroup).Size == 55f)
        }
        "menus" -> {
            click("drop")
            click("drop-option-2")
            click("tree-0")
            checkLucide("tree-expand-0", "chevron-down")
            click("tree-2")
            check((control("side") as shadcn.Sidebar).SelectedIndex == 1)
            click("side-toggle")
            check(!(control("side") as shadcn.Sidebar).Open)
            click("pages-page-5")
            check((control("pages") as shadcn.Pagination).Page == 2)
            Arena.DispatchEvent(element("context"), EventKind.ContextMenu)
            RenderFrame(16.0)
            check(Context.Overlays.HasOpenOverlays)
            press(VirtualKey.Escape)
        }
        "dates" -> {
            val old = Arena.GetText(element("month-month"))
            click("locale")
            check(Arena.GetText(element("month-month")) != old)
            click("month-next")
            checkLucide("month-next-icon", "chevron-right")
            check((control("month") as shadcn.Calendar).Month.Year == 2027)
            click("range-day-4")
            click("range-day-7")
            val range = control("range") as shadcn.RangeCalendar
            check(checkNotNull(range.End).DayNumber - checkNotNull(range.Value).DayNumber == 3)
            click("booking")
            click("booking-calendar-day-5")
            check(!Context.Overlays.HasOpenOverlays && (control("booking") as shadcn.DatePicker).Value != null)
        }
        "tables" -> {
            click("counts-sort-1")
            checkLucide("counts-sort-icon-1", "arrow-up")
            check((control("counts") as shadcn.Table).VisibleRows.first() == 1)
            click("counts-sort-1")
            checkLucide("counts-sort-icon-1", "arrow-down")
            check((control("counts") as shadcn.Table).VisibleRows.first() == 2)
            click("counts-row-2")
            check(Arena.GetText(element("gallery-status")) == "东港")
            click("places-search-control")
            Input.OnTextInput("北")
            RenderFrame(16.0)
            check((control("places") as shadcn.DataTable).VisibleRows.single() == 1)
        }
        "overlays" -> testOverlays()
        "media" -> {
            val upload = control("upload") as shadcn.Upload
            check(upload.AddFile(SelectedFileInfo("example.txt", "example.txt", 0L, null)))
            RenderFrame(16.0)
            click("upload-remove-0")
            check(upload.Files.Count == 0)
            click("attachment")
            check(Arena.GetText(element("gallery-status")) == "已预览摘要")
            click("viewer")
            checkLucide("viewer-zoom-in-icon", "zoom-in")
            checkLucide("viewer-rotate-icon", "rotate-cw")
            click("viewer-zoom-in-icon")
            click("viewer-rotate")
            val viewer = control("viewer") as shadcn.ImageViewer
            check(viewer.Zoom > 1f && viewer.Rotation == 90)
            click("viewer-next")
            check(viewer.Index == 1 && viewer.Zoom == 1f)
            // Leave this open to check portal disposal on route change.
        }
        "survey" -> {
            check(!Context.Overlays.HasOpenOverlays)
            click("survey-next")
            check(Arena.GetText(element("gallery-status")) == "请先填写名称")
            click("answer")
            Input.OnTextInput("Ada")
            RenderFrame(16.0)
            click("survey-next")
            click("subscribe")
            click("survey-next")
            check(Arena.GetText(element("gallery-status")) == "提交成功")
            click("trace-item-1")
            check((control("trace") as shadcn.Trace).Selected.size == 2)
        }
    }
}

fun shadcnGalleryChecks() {
    val base = ShadComponent::class as Type
    val native = base.Assembly.GetExportedTypes().filter { !it.IsAbstract && it.IsSubclassOf(base) }
        .map { it.Name }.toSet()
    val bindings = (Orientation::class as Type).Assembly.GetTypes()
        .filter { it.Namespace == "shadcn.kwow" && it.Name.endsWith("Kt") }
        .flatMap { it.GetMethods().toList() }
        .filter { it.IsStatic && it.Name in reference }.map { it.Name }.toSet()
    check(reference.size == 78 && native == reference && bindings == reference) {
        "Missing native ${reference - native}, missing bindings ${reference - bindings}, extra ${native - reference}"
    }
    val effects = ReactiveScheduler.Current.ActiveEffectsCount
    val gallery = ShadcnGallery()
    val mounted = mutableSetOf<String>()
    headless(gallery, 1120, 800, configure = { shadcn { gallery.palette() } }) {
        for (i in gallery.routes.indices) {
            val route = gallery.routes[i]
            println("shadcn /$route")
            if (route == "survey") gallery.show(i) else click("section-$i")
            RenderFrame(16.0)
            check(!element("gallery-$route").IsNone)
            for (n in 0 until Arena.MountedComponents.Count) {
                val component = Arena.MountedComponents[n]
                if (component is ShadComponent) mounted.add((component::class as Type).Name)
            }
            exercise(route)
        }
    }
    check(mounted == reference) { "Missing from gallery: ${reference - mounted}" }
    check(ReactiveScheduler.Current.ActiveEffectsCount == effects)
    println("shadcn ${native.size} native types, ${bindings.size} Kotlin APIs, ${mounted.size} mounted")
}

fun desktopShadcnChecks(renderer: String?) {
    val gallery = ShadcnGallery()
    val visited = mutableListOf<String>()
    val count = gallery.routes.size
    val code = application {
        if (renderer == "impeller") impeller()
        builder.shadcn { gallery.palette() }
        window("kWoW · shadcn") {
            size(1120, 800)
            options { AutoExitAfterFrames = count * 3 }
            content { gallery }
        }
        onWindowsReady {
            val session = checkNotNull(MainWindow)
            check(session.Backend.IsNativeGpuActive)
            val start = session.FrameStarting.subscribe {
                val index = session.RenderedFrames / 3
                if (index < count && session.RenderedFrames % 3 == 0) gallery.show(index)
            }
            val end = session.FrameRendered.subscribe { metrics ->
                if (session.RenderedFrames % 3 == 0) {
                    val route = gallery.routes[visited.size]
                    session.element("gallery-$route")
                    check(metrics.DrawCommands > 0)
                    visited.add(route)
                }
            }
            gallery.AddDisposable(ActionDisposable { start.close(); end.close() })
        }
    }
    check(code == 0 && visited == gallery.routes) { "shadcn desktop pages $visited" }
}
