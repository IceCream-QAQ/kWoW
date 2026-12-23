package wowui.kotlin.antdesign

import WowUI.AntDesign.AntControlSize
import WowUI.AntDesign.AntIconName
import WowUI.AntDesign.AntLocale
import WowUI.AntDesign.AntSpaceDirection
import WowUI.AntDesign.AntSpaceSize
import WowUI.AntDesign.AntSplitterLayout
import WowUI.AntDesign.AntSplitterPanel as Panel
import WowUI.Controls.ScrollViewController
import WowUI.Style.ThemeConfig
import wowui.kotlin.UiDsl
import wowui.kotlin.UiScope
import wowui.kotlin.children
import wowui.kotlin.slot
import wowui.kotlin.view

fun UiScope.AntApp(content: UiScope.() -> Unit) =
    component(WowUI.AntDesign.AntApp()).Configure { it.OverlayManager = antWindow()?.Overlays }
        .children(content)

fun UiScope.AntConfigProvider(theme: ThemeConfig? = null, locale: AntLocale? = null,
                              size: AntControlSize = AntControlSize.Middle, content: UiScope.() -> Unit) =
    component(WowUI.AntDesign.AntConfigProvider()).Configure {
        it.Theme = theme
        it.Locale = locale
        it.ComponentSize = size
    }.children(content)

fun UiScope.AntSpace(spacing: Int = 8, vertical: Boolean = false, content: UiScope.() -> Unit) =
    component(WowUI.AntDesign.AntSpace()).Configure {
        it.Size = AntSpaceSize.FromPixels(spacing.toFloat())
        it.Direction = if (vertical) AntSpaceDirection.Vertical else AntSpaceDirection.Horizontal
    }.children(content)

fun UiScope.AntSpaceCompact(vertical: Boolean = false, content: UiScope.() -> Unit) =
    component(WowUI.AntDesign.AntSpaceCompact()).Configure {
        it.Direction = if (vertical) AntSpaceDirection.Vertical else AntSpaceDirection.Horizontal
    }.children(content)

fun UiScope.AntFlex(spacing: Int = 8, vertical: Boolean = false, content: UiScope.() -> Unit) =
    component(WowUI.AntDesign.AntFlex()).Configure {
        it.Vertical = vertical
        it.Gap = AntSpaceSize.FromPixels(spacing.toFloat())
    }.children(content)

fun UiScope.AntRow(gutter: Int = 0, content: UiScope.() -> Unit) =
    component(WowUI.AntDesign.AntRow()).Configure {
        it.GutterHorizontal = gutter.toFloat()
        it.GutterVertical = gutter.toFloat()
    }.children(content)

fun UiScope.AntCol(span: Int, offset: Int = 0, content: UiScope.() -> Unit) =
    component(WowUI.AntDesign.AntCol()).Configure {
        require(span in 0..24 && offset in 0..24)
        it.Span = span
        it.Offset = offset
    }.children(content)

fun UiScope.AntLayout(hasSider: Boolean = false, content: UiScope.() -> Unit) =
    component(WowUI.AntDesign.AntLayout()).Configure { it.HasSider = hasSider }.children(content)

fun UiScope.AntLayoutHeader(content: UiScope.() -> Unit) =
    component(WowUI.AntDesign.AntLayoutHeader()).children(content)

fun UiScope.AntLayoutContent(content: UiScope.() -> Unit) =
    component(WowUI.AntDesign.AntLayoutContent()).children(content)

fun UiScope.AntLayoutFooter(content: UiScope.() -> Unit) =
    component(WowUI.AntDesign.AntLayoutFooter()).children(content)

fun UiScope.AntLayoutSider(width: Int = 200, collapsible: Boolean = false, content: UiScope.() -> Unit) =
    component(WowUI.AntDesign.AntLayoutSider()).Configure {
        it.Width = width.toFloat()
        it.Collapsible = collapsible
    }.children(content)

fun UiScope.AntWindowTitleBar(title: String, icon: AntIconName = AntIconName.None,
                              actions: UiScope.() -> Unit = {}) =
    component(WowUI.AntDesign.AntWindowTitleBar()).Configure {
        it.Title = title
        it.Icon = icon
    }.slot("actions", actions)

fun UiScope.AntAffix(offset: Int = 0, target: ScrollViewController? = null, content: UiScope.() -> Unit) =
    component(WowUI.AntDesign.AntAffix()).Configure {
        it.TargetScrollView = target
        it.OffsetTop = offset.toFloat()
    }.children(content)

fun <T> UiScope.AntMasonry(items: List<T>, columns: Int = 3, gutter: Int = 12,
                            height: (T) -> Int, content: UiScope.(T) -> Unit) =
    component(WowUI.AntDesign.AntMasonry<T>()).Configure { masonry ->
        require(columns > 0)
        masonry.Columns = columns
        masonry.Gutter = gutter.toFloat()
        masonry.Items = items.antItems()
        masonry.EstimateHeight = { height(it).toFloat() }
        masonry.ItemRenderer = { item, _ -> view { content(item) } }
    }

@UiDsl
class SplitterScope internal constructor() {
    internal val panels = mutableListOf<Panel>()
    internal val slots = mutableListOf<UiScope.() -> Unit>()

    fun AntSplitterPanel(size: Int? = null, min: Int = 0, collapsible: Boolean = false,
                         content: UiScope.() -> Unit) {
        val panel = Panel()
        panel.DefaultSize = size?.toFloat()
        panel.Min = min.toFloat()
        panel.Collapsible = collapsible
        panels.add(panel)
        slots.add(content)
    }
}

/** WowUI owns the panels directly. Forward each named slot before it mounts the panel. */
fun UiScope.AntSplitter(size: Int, vertical: Boolean = false, content: SplitterScope.() -> Unit) =
    component(WowUI.AntDesign.AntSplitter()).also { node ->
        val spec = SplitterScope().apply(content)
        require(spec.panels.size >= 2) { "AntSplitter needs at least two panels" }
        node.Configure { split ->
            split.ContainerSize = size.toFloat()
            split.Layout = if (vertical) AntSplitterLayout.Vertical else AntSplitterLayout.Horizontal
            for (panel in spec.panels) split.Panels.Add(panel)
        }
        for (i in spec.slots.indices) node.slot("panel-$i", spec.slots[i])
        node.Bind { split ->
            for (i in spec.panels.indices) spec.panels[i].DefaultSlot = split.GetSlot("panel-$i")
        }
    }

fun UiScope.AntSplitterPanel(content: UiScope.() -> Unit) = component(Panel()).children(content)
