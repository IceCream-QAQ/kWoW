package checks

import System.Type
import System.Threading.Thread
import WowUI.AntDesign.AntButton as NativeButton
import WowUI.Core.EventKind
import WowUI.Core.VirtualKey
import WowUI.Core.KeyModifiers
import WowUI.AntDesign.AntModal as NativeModal
import WowUI.AntDesign.AntTimeRangePicker as NativeTimeRange
import WowUI.AntDesign.AntRangePicker as NativeRange
import WowUI.AntDesign.AntSelect as NativeSelect
import WowUI.AntDesign.AntSplitter as NativeSplitter
import WowUI.AntDesign.AntImagePreviewGroup as NativeGroup
import WowUI.AntDesign.AntUploadDragger as NativeDragger
import WowUI.AntDesign.AntTour as NativeTour
import WowUI.AntDesign.AntTooltip as NativeTooltip
import WowUI.Style.StyleResolver
import WowUI.AntDesign.AntImage as NativeImage
import WowUI.AntDesign.AntForm as NativeForm
import System.DateOnly
import System.TimeOnly
import WowUI.Desktop.WowUIDesktopSession
import WowUI.Core.WowComponent
import WowUI.Reactive.ReactiveScheduler
import samples.catalog.AntCatalog
import wowui.kotlin.*
import wowui.kotlin.antdesign.*
import wowui.kotlin.hosting.headless

private fun nativeControls(): Set<String> {
    val base = WowComponent::class as Type
    return (NativeButton::class as Type).Assembly.GetExportedTypes()
        .filter { !it.IsAbstract && it.IsSubclassOf(base) }
        .map { it.Name.substringBefore('`') }.toSet()
}

private fun kotlinControls(): Set<String> {
    val assembly = (AntWindowServices::class as Type).Assembly
    return assembly.GetTypes().filter { it.Name.endsWith("Kt") }
        .flatMap { it.GetMethods().toList() }
        .filter { it.IsStatic && it.Name.startsWith("Ant") }
        .map { it.Name }.toSet()
}

private class GalleryProbe(val gallery: AntCatalog) : View() {
    val mounted = mutableSetOf<String>()
    val controls = mutableMapOf<String, WowComponent>()

    override fun body() = ui {
        val arena = checkNotNull(antWindow()).Arena
        val subscription = arena.ComponentMounted.subscribe { _, component ->
            val type = component::class as Type
            if (type.Namespace == "WowUI.AntDesign") {
                val name = type.Name.substringBefore('`')
                mounted.add(name)
                // Keep the standalone preview target before ImagePreviewGroup mounts
                // its non-interactive AntImage thumbnails.
                if (name !in controls) controls[name] = component
            }
        }
        onDispose { subscription.close() }
        VStack { node(gallery) }.fillWidth().fillHeight()
    }
}


private fun WowUIDesktopSession.studioChecks(gallery: AntCatalog, probe: GalleryProbe) {
    val coast = element("coast")
    click("ant-switch-handle")
    check(!Arena.IsAlive(coast))
    click("ant-select-selection")
    val select = probe.controls.getValue("AntSelect") as NativeSelect<*>
    check(select.IsOpen && Context.Overlays.HasOpenOverlays) { "Select popup not open" }
    check(select.SelectOption(1))
    RenderFrame(16.0)
    check(Arena.GetText(element("ant-select-selection")) == "薄雾")
    check(StyleResolver.GetComputedStyle(Arena, element("fog-banner")).BackdropBlurRadius == 10f)
    click("show-code")
    check(Arena.find(Context.Root, "code").IsNone)
    click("show-code")
    click("nav-layout")
    check(gallery.path == "/layout")
    val split = probe.controls.getValue("AntSplitter") as NativeSplitter
    val width = split.PanelSizes[0]
    check(split.BeginDrag(0, 100f))
    split.UpdateDrag(160f)
    split.EndDrag()
    RenderFrame(16.0)
    check(split.PanelSizes[0] > width)
    click("back")
    check(gallery.path == "/studio")
    check(Arena.GetText(element("ant-select-selection")) == "薄雾")
    click("reset")
    check(Arena.GetText(element("ant-select-selection")) == "晴朗")
    click("ant-input")
    Input.OnTextInput("日期范围")
    RenderFrame(16.0)
    click("find-AntRangePicker")
    check(gallery.path == "/dates")
    check(Arena.GetText(element("selected-code"))!!.contains("AntRangePicker"))
    click("ant-input-clear-btn")
    click("dismiss-api")
    val range = probe.controls.getValue("AntRangePicker") as NativeRange
    range.SetRange(DateOnly(2026, 8, 20), DateOnly(2026, 8, 16))
    val times = probe.controls.getValue("AntTimeRangePicker") as NativeTimeRange
    times.SetRange(TimeOnly(11, 30), TimeOnly(13, 30))
    RenderFrame(16.0)
    check(Arena.GetText(element("date-range")) == "2026-08-16  —  2026-08-20")
    check(Arena.GetText(element("time-range")) == "11:30  —  13:30")
    range.SetRange(null, null)
    times.SetRange(null, null)
    RenderFrame(16.0)
    check(Arena.GetText(element("date-range")) == "…  —  …")
    check(Arena.GetText(element("time-range")) == "…  —  …")
}

private fun WowUIDesktopSession.mediaChecks(probe: GalleryProbe) {
    val image = probe.controls.getValue("AntImage") as NativeImage
    // Decode is asynchronous. Pump the real pipeline until it delivers the pixels.
    var frames = 0
    while (!image.IsLoaded && frames++ < 200) {
        Thread.Sleep(5)
        RenderFrame(16.0)
    }
    check(image.IsLoaded && image.Preview) { "The standalone image should decode and support preview" }
    image.OpenPreview()
    image.ZoomIn()
    check(image.IsPreviewOpen && image.PreviewScale > 1f)
    image.ClosePreview()
    val group = probe.controls.getValue("AntImagePreviewGroup") as NativeGroup
    group.OpenPreviewAt(0)
    group.Next()
    check(group.IsPreviewOpen && group.CurrentIndex == 1)
    group.ClosePreview()
    check(!Context.Overlays.HasOpenOverlays)
}

private fun WowUIDesktopSession.overlayChecks(probe: GalleryProbe) {
    val tooltip = probe.controls.getValue("AntTooltip") as NativeTooltip
    check(tooltip.MaxWidth == 192f)
    tooltip.Open = true
    RenderFrame(16.0)
    val rect = Arena.GetBoxModel(tooltip.TooltipNode).BorderBox
    check(rect.Width in 1f..192f && rect.Height > 30f) { "Expected a wrapped tooltip, got $rect" }
    tooltip.Open = false
    RenderFrame(16.0)
    check(!Context.Overlays.HasOpenOverlays)
    click("open-modal")
    val modal = probe.controls.getValue("AntModal") as NativeModal
    check(modal.Open && Context.Overlays.HasOpenOverlays)
    check(Arena.IsAlive(element("modal-body")))
    Arena.DispatchEvent(modal.OkButtonNode, EventKind.Click)
    RenderFrame(16.0)
    check(!modal.Open && !Context.Overlays.HasOpenOverlays)
    check(Arena.GetText(element("overlay-status"))!!.contains("1"))
    // Open after a resize so a viewport captured at mount would misplace the drawer.
    check(Window.SetClientSize(1240, 872))
    RenderFrame(16.0)
    click("open-drawer")
    check(Context.Overlays.HasOpenOverlays && Arena.IsAlive(element("drawer-body")))
    val drawer = Arena.GetBoxModel(element("ant-drawer-content")).BorderBox
    check(drawer.Right == Window.LogicalWidth && drawer.Height == Window.LogicalHeight) {
        "Drawer does not match the resized viewport: $drawer"
    }
    Input.OnVirtualKeyDown(VirtualKey.Escape, KeyModifiers.None)
    RenderFrame(16.0)
    check(!Context.Overlays.HasOpenOverlays)
    check(Window.SetClientSize(1184, 824))
    RenderFrame(16.0)
    click("open-tour")
    val tour = probe.controls.getValue("AntTour") as NativeTour
    check(tour.IsActive)
    tour.Next()
    RenderFrame(16.0)
    check(tour.ActiveCurrent == 1)
    tour.CloseTour()
    RenderFrame(16.0)
    check(!Context.Overlays.HasOpenOverlays)
}

fun antDesignChecks() {
    val types = nativeControls()
    val kotlin = kotlinControls()
    val catalog = AntCatalog()
    check(types == kotlin) { "Wrapper mismatch. Missing ${types - kotlin}, unexpected ${kotlin - types}" }
    check(types == catalog.inventory.toSet()) { "Gallery mismatch: ${types - catalog.inventory.toSet()}" }
    val probe = GalleryProbe(catalog)
    val baseline = ReactiveScheduler.Current.ActiveEffectsCount
    headless(probe, 1184, 824, { catalog.install(this) }) {
        val version = (NativeButton::class as Type).Assembly.GetName().Version!!.ToString(3)
        check(Arena.GetText(element("engine-version")) == "WowUI  $version")
        println("Testing the studio, navigation and search")
        studioChecks(catalog, probe)
        for (path in catalog.destinations) {
            probe.controls.clear()
            catalog.go(path)
            RenderFrame(16.0)
            RenderFrame(16.0)
            check(catalog.path == path)
            val root = element("demo-" + path.drop(1))
            val box = Arena.GetBoxModel(root).BorderBox
            check(box.Width > 0 && box.Height > 0 && box.Right <= 1185f) { "Page bounds $path $box" }
            when (path) {
                "/table" -> {
                    click("AntTableTh:temp")
                    check(Arena.GetText(element("AntTableCellText:temp")) == "15 °C")
                    click("AntTableTh:temp")
                    check(Arena.GetText(element("AntTableCellText:temp")) == "32 °C")
                    click("AntTableCellText:id")
                    check(Arena.GetText(element("row-selection"))!!.contains("#"))
                    Arena.DispatchEvent(element("ant-checkbox-inner"), EventKind.Click)
                    RenderFrame(16.0)
                }
                "/forms" -> {
                    val form = probe.controls.getValue("AntForm") as NativeForm
                    check(!form.Controller.Validate())
                    val input = Arena.find(root, "ant-input")
                    Context.Focus.Focus(input)
                    Input.OnTextInput("Cape")
                    RenderFrame(16.0)
                    check(form.Controller.Validate())
                    val dragger = probe.controls.getValue("AntUploadDragger") as NativeDragger
                    checkNotNull(dragger.UploadRef).TriggerSelect()
                    RenderFrame(16.0)
                    check(Arena.GetText(element("file-list"))!!.contains(".csv"))
                }
                "/media" -> mediaChecks(probe)
                "/overlays" -> overlayChecks(probe)
            }
            val expected = catalog.controlsFor(path)
            val missing = expected.filter { !probe.controls.containsKey(it) }
            check(missing.isEmpty()) { "Missing on $path: $missing" }
            for (name in expected) {
                Arena.DispatchEvent(element("api-$name"), EventKind.Click)
                RenderFrame(16.0)
                val code = checkNotNull(Arena.GetText(element("selected-code")))
                check(code.startsWith("$name(") || code.startsWith("$name {")) { "Unexpected example for $name: $code" }
                click("dismiss-api")
            }
            println("$path  ${expected.size} controls")
        }
        check(types == probe.mounted)
        val theme = Context.ActiveTheme!!.ThemeHash
        click("theme")
        RenderFrame(16.0)
        check(Context.ActiveTheme!!.ThemeHash != theme)
        click("language")
        check(Arena.GetText(element("page-title")) == "Messages")
        check(Arena.GetBoxModel(element("nav-messages")).BorderBox.Bottom <=
            Arena.GetBoxModel(element("sidebar-pages")).BorderBox.Bottom + 1f)
        println("Ant Design ${types.size} native types, ${kotlin.size} Kotlin APIs, ${probe.mounted.size} mounted")
    }
    check(antWindow() == null)
    check(ReactiveScheduler.Current.ActiveEffectsCount == baseline) { "Gallery leaked effects" }
}
