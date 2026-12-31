package shadcn

import System.Math
import WowUI.Core.*
import WowUI.Layout.LayoutStyleTable
import WowUI.Layout.ScrollBounds
import WowUI.Layout.ScrollBoundsChangedCallback
import WowUI.Style.ColorRgba
import kotlin.clr.ClrRef

internal class CalendarYears : Select() {
    companion object {
        internal const val RowHeight = 28
        internal const val PoolSize = 16
    }

    private var _min = 0
    private var _first = 0
    private var _activeYear = 0
    private var _above = NodeId.None
    private var _below = NodeId.None
    private var _yearRows: Array<NodeId> = emptyArray()

    internal fun SetRange(min: Int, max: Int) {
        if (_min == min && Items.size == max - min + 1) return
        if (Open) Close()
        _min = min
        Items = (min until min + max - min + 1).map { y -> y.toString() }.toTypedArray()
    }

    private fun choose(index: Int) {
        if (Disabled || index.toUInt() >= Items.size.toUInt()) return
        SelectedIndex = index
        Close()
        SelectionChanged?.invoke(index)
    }

    protected override fun BuildPanel(ctx: ClrRef<ComponentMountContext>, panel: NodeId, d: ClrRef<DisposableBag>) {
        _activeYear = Math.Clamp(SelectedIndex, 0, Items.size - 1)
        _first = Math.Clamp(_activeYear - 6, 0, Math.Max(0, Items.size - shadcn.CalendarYears.PoolSize))
        _above = CreateChild(ctx, panel, PartId("above"))
        _yearRows = Array<NodeId>(Math.Min(shadcn.CalendarYears.PoolSize, Items.size)) { NodeId.None }
        for (i in 0 until _yearRows.size) {
            val j = i
            _yearRows[i] = CreateAction(ctx, panel, "option-${i}", "") { choose(_first + j) }
            val row = _yearRows[i]
            Interop.NoShrink(HostArena, row)
        }
        _below = CreateChild(ctx, panel, PartId("below"))
        Interop.NoShrink(HostArena, _below)
        Interop.NoShrink(HostArena, _above)
        val arena = HostArena
        var initial = true
        fun windowStart(y: Float): Int =
            Math.Clamp(((y / shadcn.CalendarYears.RowHeight)).toInt() - 2, 0, Items.size - _yearRows.size)
        fun sync(bounds: ScrollBounds, clamped: Boolean) {
            if (bounds.ViewportHeight <= 0f) return
            val offset =
                if (initial)
                    Math.Clamp(
                        _activeYear * shadcn.CalendarYears.RowHeight - bounds.ViewportHeight / 2f,
                        0f,
                        bounds.MaxScrollY,
                    )
                else bounds.ScrollOffsetY
            if (initial) {
                initial = false
                LayoutStyleTable.SetScrollOffset(arena, panel, 0f, offset)
            }
            val start = windowStart(offset)
            if (_first == start) return
            _first = start
            DrawPanel(CurrentTheme)
            if (
                Window != null &&
                    _yearRows.contains(Window!!.Focus.FocusedNode) &&
                    ((_activeYear - start)).toUInt() < _yearRows.size.toUInt()
            )
                Window!!.Focus.Focus(_yearRows[_activeYear - start], FocusOrigin.Keyboard)
        }
        val listener = ScrollBoundsChangedCallback { bounds, clamped -> sync(bounds, clamped) }
        LayoutStyleTable.AddScrollBoundsListener(arena, panel, listener)
        Interop.Own(d, ActionDisposable({ LayoutStyleTable.RemoveScrollBoundsListener(arena, panel, listener) }))
        if (Window != null)
            Interop.Own(
                d,
                Window!!.RegisterFrameDriver({ _ -> sync(LayoutStyleTable.GetScrollBounds(arena, panel), false) }) {
                    Open &&
                        arena.IsAlive(panel) &&
                        (initial || windowStart(LayoutStyleTable.GetScrollBounds(arena, panel).ScrollOffsetY) != _first)
                },
            )
        HostArena.AddEventListener(
            panel,
            EventKind.KeyDown,
            handler@{ e ->
                val key = Interop.Key(e.KeyCode)
                val next =
                    when {
                        key == VirtualKey.Up -> _activeYear - 1
                        key == VirtualKey.Down -> _activeYear + 1
                        key == VirtualKey.PageUp -> _activeYear - 10
                        key == VirtualKey.PageDown -> _activeYear + 10
                        key == VirtualKey.Home -> 0
                        key == VirtualKey.End -> Items.size - 1
                        else -> -2
                    }
                if (next == -2) return@handler
                ConsumeEvent(e)
                _activeYear = Math.Clamp(next, 0, Items.size - 1)
                val bounds = LayoutStyleTable.GetScrollBounds(arena, panel)
                val top = _activeYear * shadcn.CalendarYears.RowHeight
                val offset =
                    Math.Clamp(
                        bounds.ScrollOffsetY,
                        Math.Max(
                            0f,
                            top + shadcn.CalendarYears.RowHeight -
                                Math.Max(shadcn.CalendarYears.RowHeight.toFloat(), bounds.ViewportHeight),
                        ),
                        top.toFloat(),
                    )
                LayoutStyleTable.SetScrollOffset(arena, panel, 0f, offset)
                sync(LayoutStyleTable.GetScrollBounds(arena, panel), false)
                DrawPanel(CurrentTheme)
                if (((_activeYear - _first)).toUInt() < _yearRows.size.toUInt())
                    Window?.Focus?.Focus(_yearRows[_activeYear - _first], FocusOrigin.Keyboard)
            },
            true,
        )
    }

    protected override fun DrawPanel(t: ShadTheme) {
        StyleNode(Panel) { s ->
            s.FlexColumn().Padding(4f).Border(1f, t.Border).BorderRadius(t.Radius).Background(t.Popover).FlexGrow(1f)
        }
        MakeScrollable(Panel)
        StyleNode(_above) { s -> s.Height((_first * shadcn.CalendarYears.RowHeight).toFloat()) }
        StyleNode(_below) { s ->
            s.Height(((Items.size - _first - _yearRows.size) * shadcn.CalendarYears.RowHeight).toFloat())
        }
        for (i in 0 until _yearRows.size) {
            val index = i + _first
            val row = _yearRows[i]
            HostArena.SetTabIndex(row, if (index == _activeYear) 0 else -1)
            HostArena.SetText(row, Items[index])
            ApplyControlState(row, SemanticsRole.Button, Items[index])
            StyleNode(row) { s ->
                s.Height(shadcn.CalendarYears.RowHeight.toFloat())
                    .AlignCenter()
                    .JustifyCenter()
                    .FontSize(14f)
                    .BorderRadius(t.controlRadius)
                    .Color(t.Foreground)
                    .Background(
                        if (index == SelectedIndex || IsNodeHovered(row) || IsNodeFocused(row)) t.Accent
                        else ColorRgba(0u, 0u, 0u, 0u)
                    )
            }
        }
    }
}
