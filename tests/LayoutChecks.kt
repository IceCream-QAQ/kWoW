package checks

import WowUI.Layout.LayoutStyleTable
import WowUI.Style.CssLength
import WowUI.Style.StyleResolver
import wowui.kotlin.*
import wowui.kotlin.hosting.headless

private class ResizeProbe : View() {
    var tall by state(true)
    var visible by state(true)
    var blur by state(8f)
    var notifications = 0
    var maxScroll = 0f
    var clamped = false

    override fun body() = ui {
        VStack {
            VStack {
                Text("北岬 · Cape Light").id("label")
            }.fontFamily("Menlo, monospace").fontWeight(600).lineHeight(1.8f)
                .width(CssLength.Vw(50f)).id("panel")
                .background { if (tall) Color.blue else Color.green }
                .backdropBlur { blur }
            If({ visible }) {
                ScrollView {
                    VStack {}.styleWhen { Height(if (tall) 300f else 20f) }
                }.id("scroll").height(80).layout("max-width", "180px")
                    .onScrollBoundsChanged { bounds, wasClamped ->
                        notifications++
                        maxScroll = bounds.MaxScrollY
                        clamped = wasClamped
                    }
            }
        }.fillWidth()
    }
}

fun layoutChecks() {
    val probe = ResizeProbe()
    headless(probe, 480, 320) {
        val label = StyleResolver.GetComputedStyle(Arena, element("label"))
        check(label.FontWeight == 600 && label.LineHeight == 1.8f)
        check(label.FontFamily?.contains("Menlo") == true)
        val panel = element("panel")
        check(StyleResolver.GetComputedStyle(Arena, panel).BackdropBlurRadius == 8f)
        val scroll = element("scroll")
        val panelWidth = Arena.GetBoxModel(panel).BorderBox.Width
        val scrollWidth = Arena.GetBoxModel(scroll).BorderBox.Width
        check(panelWidth == 240f && scrollWidth == 180f) {
            "Expected 50vw and max-width: 180px at 480px. Actual widths $panelWidth, $scrollWidth"
        }
        check(probe.notifications > 0 && probe.maxScroll == 220f) {
            "Initial scroll metrics: ${probe.notifications} notifications, max Y ${probe.maxScroll}"
        }
        val before = probe.notifications
        RenderFrame(16.0)
        check(probe.notifications == before)
        check(LayoutStyleTable.SetScrollOffset(Arena, scroll, 0f, 200f))
        probe.tall = false
        probe.blur = 4f
        RenderFrame(16.0)
        check(probe.clamped && probe.maxScroll == 0f) { "Scroll did not clamp: ${probe.maxScroll}" }
        check(StyleResolver.GetComputedStyle(Arena, panel).BackdropBlurRadius == 4f)
        probe.visible = false
        RenderFrame(16.0)
        check(!Arena.IsAlive(scroll))
        val detached = probe.notifications
        check(Window.SetClientSize(600, 360))
        RenderFrame(16.0)
        val newWidth = Arena.GetBoxModel(panel).BorderBox.Width
        check(newWidth == 300f) { "Expected 50vw at 600px, got $newWidth" }
        check(probe.notifications == detached)
    }
}
