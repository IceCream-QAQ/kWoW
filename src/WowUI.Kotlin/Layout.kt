package wowui.kotlin

import System.Runtime.CompilerServices.ConditionalWeakTable
import WowUI.Controls.Ui
import WowUI.Controls.UiElement
import WowUI.Core.NodeArena
import WowUI.Layout.ExtendedLayoutCssApplier
import WowUI.Layout.ExtendedLayoutStyle
import WowUI.Layout.LayoutStyleTable
import WowUI.Layout.OverflowMode
import WowUI.Layout.ScrollBounds
import WowUI.Layout.ScrollBoundsChangedCallback
import kotlin.clr.byref

// UiElement.Layout receives the arena's table and NodeId. The public editing API
// also requires its owning arena. Key by table, never by thread or NodeId.
private val owners = ConditionalWeakTable<LayoutStyleTable, NodeArena>()

/** Call before mounting when embedding in a custom host. kWoW.Hosting does this automatically. */
fun NodeArena.enableKotlinLayouts() {
    owners.AddOrUpdate(LayoutStyleTable.For(this), this)
}

private fun LayoutStyleTable.owner() =
    owners.GetValue(this) { error("Call arena.enableKotlinLayouts() before mounting") }

private fun UiElement.applyLayout(transform: (ExtendedLayoutStyle) -> ExtendedLayoutStyle): UiElement = Layout { table, id ->
    val arena = table.owner()
    var style = transform(table.Get(arena, id))
    table.Set(arena, id, byref(style))
}

/** ExtendedLayoutStyle is a CLR value type. Return the edited value to commit it. */
fun <N : Stylable> N.layout(transform: (ExtendedLayoutStyle) -> ExtendedLayoutStyle): N =
    modify { applyLayout(transform) }

/** Parse one extended layout property with WowUI's native CSS parser at mount. */
fun <N : Stylable> N.layout(property: String, value: String): N = modify {
    Layout { table, id ->
        val arena = table.owner()
        var spec = table.Get(arena, id)
        require(ExtendedLayoutCssApplier.TryApply(arena, id, byref(spec), property, value)) {
            "Invalid WowUI layout property: $property = $value"
        }
        table.Set(arena, id, byref(spec))
    }
}

/** Notifies after layout when scrollable content or viewport size changes, including clamping. */
fun <N : Stylable> N.onScrollBoundsChanged(action: (ScrollBounds, Boolean) -> Unit): N = modify {
    Layout { table, id ->
        val arena = table.owner()
        val listener = ScrollBoundsChangedCallback { bounds, clamped -> action(bounds, clamped) }
        LayoutStyleTable.AddScrollBoundsListener(arena, id, listener)
        var detach: (() -> Unit)? = null
        val subscription = arena.NodeDestroyed.subscribe { destroyed ->
            if (destroyed == id) {
                LayoutStyleTable.RemoveScrollBoundsListener(arena, id, listener)
                detach?.invoke()
            }
        }
        detach = { subscription.close() }
    }
}

fun <N : Stylable> N.verticalScroll(): N = layout { style ->
    style.SetOverflow(OverflowMode.Hidden, OverflowMode.Scroll)
    style
}

fun UiScope.Grid(columns: Int, spacing: Int = 0, content: UiScope.() -> Unit): Element {
    require(columns > 0) { "Grid needs at least one column" }
    return VStack(spacing, content).layout { style ->
        style.SetGridTemplateColumns("repeat($columns, 1fr)")
        style.SetGap(spacing.toFloat())
        style
    }
}

fun UiScope.ZStack(content: UiScope.() -> Unit): Element {
    val stack = Ui.Div().applyLayout { style ->
        style.SetGridTemplateColumns("1fr")
        style.SetGridTemplateRows("1fr")
        style
    }
    for (child in collect(content)) {
        val layer = if (child is UiElement) child else Ui.Div().Child(child)
        stack.Child(layer.applyLayout { style ->
            style.SetGridColumn("1")
            style.SetGridRow("1")
            style
        })
    }
    return element(stack)
}
