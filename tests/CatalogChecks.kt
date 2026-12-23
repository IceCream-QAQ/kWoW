package checks

import WowUI.Layout.LayoutStyleTable
import WowUI.Reactive.ReactiveScheduler
import WowUI.Style.NodeVectorPathSpec
import WowUI.Style.VectorPathTable
import kotlin.clr.byref
import samples.Catalog
import wowui.kotlin.hosting.headless
import wowui.kotlin.icons.Icons

fun catalogChecks() {
    val baseline = ReactiveScheduler.Current.ActiveEffectsCount
    val model = Catalog()
    check(Icons.names.size == 2199)
    check(Icons.find("not-a-lucide-key") == null && Icons.find("SAILBOAT") != null)
    headless(model, 932, 508, { model.install(this) }) {
        val canvas = Arena.GetBoxModel(element("day")).BorderBox
        check(canvas.Width == 480f && canvas.Height == 260f)
        var illustration: NodeVectorPathSpec? = null
        val paths = checkNotNull(VectorPathTable.TryGetFor(Arena))
        check(paths.TryGet(Arena, element("day"), byref(illustration)))
        check(checkNotNull(illustration).Layers.size >= 10)
        click("language")
        check(Arena.GetText(element("heading")) == "Coastal post")
        val label = element("greeting")
        click("ant-input-clear-btn")
        check(model.greeting.isEmpty())
        click("ant-input")
        Input.OnTextInput("Sea breeze")
        RenderFrame(16.0)
        check(Arena.GetText(label) == "Sea breeze")
        click("ant-checkbox-inner")
        check(!model.showStamp && Arena.find(Context.Root, "stamp").IsNone)
        click("ant-switch-handle")
        check(model.sunset && !element("evening").IsNone && Arena.find(Context.Root, "day").IsNone)
        model.size = 30f
        RenderFrame(16.0)
        check(Arena.GetVisualStyle(label).FontSize == 30f)
        click("icons")
        check(!Arena.IsAlive(label))
        val grid = element("icon-grid")
        check(LayoutStyleTable.GetStyle(Arena, grid).GridTemplateColumns.Count > 0)
        check(Arena.GetBoxModel(element("icon-sun")).BorderBox.X >
            Arena.GetBoxModel(element("icon-cloud-sun")).BorderBox.X)
        click("ant-input-clear-btn")
        check(Arena.GetText(element("page")) == "1 / 92")
        click("next")
        check(Arena.GetText(element("page")) == "2 / 92")
        click("ant-input")
        Input.OnTextInput("anchor")
        RenderFrame(16.0)
        check(Arena.GetText(element("page")) == "1 / 1")
        click("icon-anchor")
        check(model.stamp == "anchor" && model.showStamp)
        click("compose")
        check(Arena.GetText(element("greeting")) == "Sea breeze")
        check(!element("evening").IsNone && !element("stamp").IsNone)
        check(Arena.GetText(element("heading")) == "Coastal post")
        click("ant-btn-label")
        check(!model.sunset && model.size == 24f && model.stamp == "sailboat")
        check(Arena.GetText(element("ant-input")) == model.greeting)
    }
    check(ReactiveScheduler.Current.ActiveEffectsCount == baseline)
}
