package shadcn.kwow

import WowUI.Controls.InlineStyleBuilder
import wowui.kotlin.*
import kotlin.reflect.KMutableProperty0

data class PanelScope(val index: Int, val layout: List<Float>)
class HandleOptions(val hitAreaMargins: Float = 0f, val tabIndex: Int = 0,
                    val style: (InlineStyleBuilder.() -> Unit)? = null,
                    val render: (UiScope.(PanelScope) -> Unit)? = null)

internal class Pane(val order: Int, val initial: Float, val min: Float, val max: Float, val unit: PanelUnit,
    val collapsible: Boolean, val collapsedSize: Float, val collapsed: KMutableProperty0<Boolean>?, val collapse: (() -> Unit)?,
    val expand: (() -> Unit)?, val body: UiScope.() -> Unit)

@UiDsl
class PanelGroupScope internal constructor() {
    internal val panes = mutableListOf<Pane>()
    internal val handles = mutableMapOf<Int, HandleOptions>()

    fun ResizablePanel(order: Int? = null, defaultSize: Float = 0f, minSize: Float = 0f, maxSize: Float = Float.MAX_VALUE,
                       sizeUnit: PanelUnit = PanelUnit.Percent, collapsible: Boolean = false, collapsedSize: Float = 0f,
                       collapsed: KMutableProperty0<Boolean>? = null, onCollapse: (() -> Unit)? = null,
                       onExpand: (() -> Unit)? = null, body: UiScope.() -> Unit) {
        panes.add(Pane(order ?: panes.size, defaultSize, minSize, maxSize, sizeUnit, collapsible, collapsedSize, collapsed, onCollapse, onExpand, body))
    }
    fun ResizableHandle(hitAreaMargins: Float = 0f, tabIndex: Int = 0,
                        style: (InlineStyleBuilder.() -> Unit)? = null, content: (UiScope.(PanelScope) -> Unit)? = null) {
        handles[panes.lastIndex] = HandleOptions(hitAreaMargins, tabIndex, style, content)
    }
}

fun UiScope.ResizablePanelGroup(layout: KMutableProperty0<List<Float>>? = null,
    defaultLayout: List<Float>? = null, direction: Orientation = Orientation.Horizontal, keyboardResizeBy: Float = 5f,
    autoSaveId: String? = null, storage: PanelStorage? = null, handleProps: ((Int) -> HandleOptions)? = null,
    onLayout: ((List<Float>) -> Unit)? = null, onUpdateLayout: ((List<Float>) -> Unit)? = null,
    body: PanelGroupScope.() -> Unit): WowUI.Controls.UiComponentNode<shadcn.ResizablePanelGroup> {
    val spec = PanelGroupScope().apply(body)
    val panes = spec.panes.sortedBy { it.order }
    require(panes.size >= 2)
    val handles = (0 until panes.lastIndex).map { spec.handles[it] ?: handleProps?.invoke(it) ?: HandleOptions() }
    val saved = if (autoSaveId != null) storage?.restore(autoSaveId) else null
    val sizes = layout?.get() ?: saved?.takeIf { it.size == panes.size } ?: defaultLayout
    require(sizes == null || sizes.size == panes.size)
    val node = component(shadcn.ResizablePanelGroup()).Configure { group ->
        group.Vertical = direction == Orientation.Vertical
        group.KeyboardResizeBy = keyboardResizeBy
        group.Panes = panes.mapIndexed { i, pane ->
            val handle = handles.getOrNull(i)
            val native = shadcn.PanelSpec()
            native.Min = pane.min
            native.Max = pane.max
            native.Pixels = pane.unit == PanelUnit.Pixels
            native.Initial = pane.initial
            native.Collapsible = pane.collapsible
            native.CollapsedSize = pane.collapsedSize
            native.CollapseControlled = pane.collapsed != null
            native.Collapsed = pane.collapsed?.get() ?: false
            native.Changed = { next ->
                if (pane.collapsed?.get() != next) pane.collapsed?.set(next)
                if (next) pane.collapse?.invoke() else pane.expand?.invoke()
            }
            if (handle != null) {
                native.HitMargin = handle.hitAreaMargins
                native.TabIndex = handle.tabIndex
                if (handle.style != null) native.HandleStyle = { style -> handle.style.invoke(style) }
            }
            native
        }.toTypedArray()
        if (sizes != null) group.RequestedLayout = sizes.toFloatArray()
        group.LayoutChanged = { vector ->
            val next = vector.toList()
            layout?.set(next)
            onLayout?.invoke(next)
            onUpdateLayout?.invoke(next)
            if (storage != null && autoSaveId != null) storage.save(autoSaveId, next)
        }
    }
    for (i in panes.indices) {
        node.slot("pane-$i", panes[i].body)
        val draw = handles.getOrNull(i)?.render
        if (draw != null) node.scopedSlot("handle-$i", { PanelScope(i, it.Layout.toList()) }, draw)
    }
    if (layout != null || panes.any { it.collapsed != null }) node.Bind { group ->
        if (layout != null) group.RequestedLayout = layout.get().toFloatArray()
        for (i in panes.indices) {
            val binding = panes[i].collapsed
            if (binding != null) group.Panes[i].Collapsed = binding.get()
        }
    }
    return node
}
