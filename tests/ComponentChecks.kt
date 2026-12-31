package checks

import WowUI.Controls.Ui
import WowUI.Core.EventKind
import WowUI.Desktop.HeadlessDesktopWindow
import WowUI.Reactive.ReactiveScheduler
import wowui.kotlin.*
import wowui.kotlin.hosting.*

private class Frame : View() {
    override fun body() = ui {
        VStack {
            Slot("header")
            Slot()
        }
    }
}

private class Probe : View() {
    var mounts = 0
    var unmounts = 0
    var cleanups = 0
    var observations = 0
    var clicks = 0
    val cell = state(0)
    var count by cell
    var other by state(0)
    val target = ref()

    override fun onAppear() { mounts++ }
    override fun onDisappear() { unmounts++ }

    override fun body() = ui {
        effect {
            observations = count + untracked { other }
        }
        onDispose { cleanups++ }
        component(Frame()).slot("header") {
            Text("Header").id("header")
        }.children {
            Text { "Value: $count" }.ref(target)
            Dynamic {
                Text("Build: $count").id("dynamic")
            }
        }
        ZStack {
            Text("bottom").id("bottom")
            Text("top").id("top")
        }.width(100).height(40)
        Button("Guarded") { clicks++ }.id("guard").disabled { count == 0 }
        node(Ui.Text("Native").DebugName("native"))
    }
}

fun componentChecks() {
    val before = ReactiveScheduler.Current.ActiveEffectsCount
    val view = Probe()
    headless(view) {
        check(view.mounts == 1 && view.unmounts == 0)
        check(Arena.GetText(element("header")) == "Header")
        check(Arena.GetText(element("native")) == "Native")
        val bottom = Arena.GetBoxModel(element("bottom")).BorderBox
        val top = Arena.GetBoxModel(element("top")).BorderBox
        check(bottom.X == top.X && bottom.Y == top.Y)
        val label = view.target.Current
        val dynamic = element("dynamic")
        Arena.DispatchEvent(element("guard"), EventKind.Click)
        check(view.clicks == 0)
        view.other = 7
        RenderFrame(16.0)
        check(view.observations == 0 && Arena.IsAlive(dynamic))
        batch {
            view.count = 1
            view.count = 2
        }
        RenderFrame(16.0)
        check(view.observations == 9)
        check(label == view.target.Current && Arena.GetText(label) == "Value: 2")
        check(!Arena.IsAlive(dynamic) && Arena.GetText(element("dynamic")) == "Build: 2")
        Arena.DispatchEvent(element("guard"), EventKind.Click)
        check(view.clicks == 1)
    }
    check(view.unmounts == 1 && view.cleanups == 1)
    check(view.target.Current.IsNone && view.cell.SubscriberCount == 0)
    check(ReactiveScheduler.Current.ActiveEffectsCount == before)
}

fun windowChecks() {
    var first: Probe? = null
    var second: Probe? = null
    check(application(arrayOf("--headless")) {
        gpu { MaxTextureCacheBytes = 8L * 1024 * 1024 }
        window("First") {
            size(320, 240)
            content { Probe().also { first = it } }
        }
        window("Second") {
            activateOnShow = false
            opacity(0.8f)
            options { check(Opacity == 0.8f) }
            size(360, 260)
            content { Probe().also { second = it } }
        }
        onWindowsReady {
            val primary = checkNotNull(MainWindow)
            val secondary = OpenWindows[1]
            check(ActiveWindow === primary && !secondary.IsActive)
            check(secondary.TryActivate() && ActiveWindow === secondary)
            check(ActivationHistory[0] === secondary && !primary.IsActive)
            check(primary.TryActivate() && ActiveWindow === primary)
            val native = secondary.Window as HeadlessDesktopWindow
            native.SupportsWindowOpacity = true
            check(native.TrySetWindowOpacity(0.6f) && native.WindowOpacity == 0.6f)
        }
    } == 0)
    val main = checkNotNull(first)
    val child = checkNotNull(second)
    check(main.cell.Scheduler !== child.cell.Scheduler)
    check(main.mounts == 1 && child.mounts == 1)
    check(main.cleanups == 1 && child.cleanups == 1)
}
