package shadcn

import System.Math
import WowUI.Controls.InlineStyleBuilder
import WowUI.Controls.OverlayPositioner
import WowUI.Core.*
import WowUI.Layout.OverflowMode
import WowUI.Lucide.Icons.LucideGripHorizontal
import WowUI.Lucide.Icons.LucideGripVertical
import WowUI.Lucide.Icons.LucideIcon
import WowUI.Style.Optional
import kotlin.clr.ClrRef

class ResizablePanelGroup : ShadControl() {
    var Size: Float = 50f
    var MinSize: Float = 10f
    var MaxSize: Float = 90f
    var Vertical: Boolean = false
    var SizeChanged: System.Action1<Float>? = null
    var KeyboardResizeBy: Float = 5f
    var HandleTabIndex: Int = 0
    var HitAreaMargin: Float = 0f
    var Pixels: Boolean = false
    var ReverseOrder: Boolean = false
    var HandleStyle: System.Action1<InlineStyleBuilder>? = null
    val HandleExtent: Float
        get() = 8f + 2f * Math.Max(0f, HitAreaMargin)

    internal val Available: Float
        get() = available()

    val Layout: FloatArray
        get() = layout()

    var Collapsible: Boolean = false
    var Collapsed: Boolean = false
    var CollapsedSize: Float = 0f
    var WithHandle: Boolean = false
    var AutoSaveId: String? = null
    var RestoreSize: PanelSizeReader? = null
    var StoreSize: System.Action2<String, Float>? = null
    var Dragging: System.Action1<Boolean>? = null
    var CollapsedChanged: System.Action1<Boolean>? = null
    var LayoutChanged: System.Action1<FloatArray>? = null
    var ResizeChanged: System.Action2<Float, Float>? = null
    protected override val Tag: ElementTag
        get() = ElementTag.Div

    var Panes: Array<PanelSpec> = emptyArray()
    var RequestedLayout: FloatArray = floatArrayOf()

    private var _first = NodeId.None
    private var _last = NodeId.None
    private var _handle = NodeId.None
    private var _grip: LucideIcon? = null
    private var _sizes = floatArrayOf()
    private var _resolved = floatArrayOf()
    private var _lastRequest = floatArrayOf()
    private var _panels: Array<NodeId> = emptyArray()
    private var _handles: Array<NodeId> = emptyArray()
    private var _extent = 0f
    private var _handleSpace = 0f

    private fun measureExtent(): Float {
        val box = HostArena.GetBoxModel(RootNode).ContentBox
        return System.MathF.Max(0f, (if (Vertical) box.Height else box.Width) - _handleSpace)
    }

    private fun toPixels(i: Int, size: Float): Float = if (Panes[i].Pixels) size else size * (_extent / 100f)

    private fun fromPixels(i: Int, px: Float): Float = if (Panes[i].Pixels) px else px * 100f / _extent

    private fun lower(i: Int): Float = toPixels(i, if (Panes[i].Collapsed) Panes[i].CollapsedSize else Panes[i].Min)

    private fun upper(i: Int): Float =
        if (Panes[i].Collapsed) lower(i) else Math.Min(_extent, toPixels(i, Panes[i].Max))

    internal fun ComposePanes(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        if (Panes.size < 2) throw System.ArgumentException("At least two panels are required.")
        _panels = Array<NodeId>(Panes.size) { NodeId.None }
        _handles = Array<NodeId>(Panes.size - 1) { NodeId.None }
        _sizes = Panes.map { p -> p.Initial }.toFloatArray()
        _resolved = FloatArray(Panes.size)
        _lastRequest = floatArrayOf()
        _extent = 0f
        _handleSpace = Panes.take(Panes.size - 1).map { p -> p.Handle }.sum()
        for (i in 0 until Panes.size) {
            val pane = Panes[i]
            if (
                !(pane.Min >= 0f &&
                    pane.Max >= pane.Min &&
                    (pane.Max).isFinite() &&
                    pane.CollapsedSize >= 0f &&
                    (pane.CollapsedSize).isFinite())
            )
                throw System.ArgumentException("Invalid panel constraints.")
            pane.WasCollapsed = pane.Collapsed
            pane.Saved = if (RequestedLayout.size == Panes.size) RequestedLayout[i] else pane.Initial
            _panels[i] = CreateChild(ctx, root, PartId("pane-${i}"))
            MountSlot("pane-${i}", ctx, _panels[i], d)
            Interop.Overflow(HostArena, _panels[i], OverflowMode.Hidden, OverflowMode.Hidden)
            if (i == Panes.size - 1) continue
            _handles[i] = CreateChild(ctx, root, PartId("handle-${i}"), ElementTag.Button)
            val handle = _handles[i]
            MountSlot("handle-${i}", ctx, handle, d)
            wireHandle(i, handle)
        }
    }

    protected override fun OnMounted() {
        super.OnMounted()
        if (Panes.size > 0)
            WatchAnimationFrames({ _ -> OnParametersUpdated() }) { Math.Abs(measureExtent() - _extent) > 0.05f }
    }

    private fun wireHandle(i: Int, handle: NodeId) {
        watchInteraction(handle)
        var last = 0f
        fun coordinate(e: RoutedEvent): Float = if (Vertical) e.PointerY else e.PointerX
        fun toggle(trailing: Boolean) {
            val index = if (trailing || !Panes[i].Collapsible) i + 1 else i
            SetCollapsed(index, !Panes[index].Collapsed)
        }
        HostArena.AddEventListener(
            handle,
            EventKind.DoubleClick,
            { e -> toggle((e.Modifiers and KeyModifiers.Shift) != KeyModifiers.None) },
        )
        HostArena.AddEventListener(
            handle,
            EventKind.PointerDown,
            handler@{ e ->
                if (Disabled) return@handler
                last = coordinate(e)
                HostArena.SetPointerCapture(handle, e.PointerId)
                Dragging?.invoke(true)
            },
        )
        HostArena.AddEventListener(
            handle,
            EventKind.PointerMove,
            handler@{ e ->
                if (Disabled || !HostArena.HasPointerCapture(handle, e.PointerId)) return@handler
                val next = coordinate(e)
                MoveHandle(i, next - last)
                last = next
            },
        )
        for (kind in arrayOf<EventKind>(EventKind.PointerUp, EventKind.PointerCancel)) {
            HostArena.AddEventListener(
                handle,
                kind,
                { e -> if (HostArena.ReleasePointerCapture(handle, e.PointerId)) Dragging?.invoke(false) },
            )
        }
        HostArena.AddEventListener(
            handle,
            EventKind.KeyDown,
            handler@{ e ->
                if (Disabled) return@handler
                val step = toPixels(i, KeyboardResizeBy)
                when {
                    Interop.Key(e.KeyCode) == VirtualKey.Enter -> {
                        toggle((e.Modifiers and KeyModifiers.Shift) != KeyModifiers.None)
                    }
                    Interop.Key(e.KeyCode) == VirtualKey.Home -> {
                        MoveHandle(i, -_resolved[i])
                    }
                    Interop.Key(e.KeyCode) == VirtualKey.End -> {
                        MoveHandle(i, _resolved[i + 1])
                    }
                    Interop.Key(e.KeyCode) == VirtualKey.Left || Interop.Key(e.KeyCode) == VirtualKey.Up -> {
                        MoveHandle(i, -step)
                    }
                    Interop.Key(e.KeyCode) == VirtualKey.Right || Interop.Key(e.KeyCode) == VirtualKey.Down -> {
                        MoveHandle(i, step)
                    }
                    else -> {
                        return@handler
                    }
                }
                ConsumeEvent(e)
            },
        )
    }

    fun SetCollapsed(index: Int, collapsed: Boolean) {
        val pane = Panes[index]
        if (Disabled || !pane.Collapsible || pane.Collapsed == collapsed) return
        pane.Collapsed = collapsed
        OnParametersUpdated()
    }

    fun MoveHandle(index: Int, delta: Float) {
        if (Disabled || _extent <= 0f || !(delta).isFinite() || delta == 0f) return
        if (index.toUInt() >= _handles.size.toUInt()) throw System.ArgumentOutOfRangeException("index")
        val growing = if (delta > 0f) index else index + 1
        val shrinking = if (delta > 0f) index + 1 else index
        if (Panes[growing].Collapsed) {
            SetCollapsed(growing, false)
            return
        }
        if (
            Panes[shrinking].Collapsible &&
                !Panes[shrinking].Collapsed &&
                _resolved[shrinking] - Math.Abs(delta) <=
                    (lower(shrinking) + toPixels(shrinking, Panes[shrinking].CollapsedSize)) / 2f
        ) {
            SetCollapsed(shrinking, true)
            return
        }
        val left = (0 until index + 1).reversed()
        val right = (index + 1 until index + 1 + Panes.size - index - 1)
        val grow = if (delta > 0f) left else right
        val shrink = if (delta > 0f) right else left
        val amount =
            Math.Min(
                Math.Abs(delta),
                Math.Min(
                    grow.map { i -> Math.Max(0f, upper(i) - _resolved[i]) }.sum(),
                    shrink.map { i -> Math.Max(0f, _resolved[i] - lower(i)) }.sum(),
                ),
            )
        if (amount <= 0f) return
        fun transfer(indices: Iterable<Int>, distanceInput: Float) {
            var distance = distanceInput
            for (i in indices) {
                val change =
                    Math.Clamp(distance, Math.Min(0f, lower(i) - _resolved[i]), Math.Max(0f, upper(i) - _resolved[i]))
                _resolved[i] += change
                distance -= change
                if (Math.Abs(distance) < 0.001f) break
            }
        }
        transfer(grow, amount)
        transfer(shrink, -amount)
        publish()
        OnParametersUpdated()
    }

    private fun publish(normalizeInput: Boolean = false) {
        val next = _resolved.mapIndexed { i, v -> fromPixels(i, v) }.toFloatArray()
        fun same(a: FloatArray, b: FloatArray): Boolean =
            a.size == b.size && a.indices.all { i -> Math.Abs(a[i] - b[i]) < 0.001f }
        if (same(next, _sizes) && (!normalizeInput || same(next, RequestedLayout))) return
        _sizes = next
        LayoutChanged?.invoke(Layout)
    }

    private fun resolveLayout(extent: Float) {
        val initial = _extent <= 0f
        _extent = extent
        if (_extent <= 0f) return
        val count = Panes.size
        val changed = !RequestedLayout.contentEquals(_lastRequest)
        if (changed && RequestedLayout.size != count) throw System.ArgumentException("Supply one size for each panel.")
        val sizes = if (changed) RequestedLayout else _sizes
        if (sizes.any { v -> !(v).isFinite() || v < 0f })
            throw System.ArgumentException("Panel sizes must be finite and nonnegative.")
        _lastRequest = floatArrayOf(*RequestedLayout)
        val restoring = System.Collections.Generic.HashSet<Int>()
        val unspecified = System.Collections.Generic.List<Int>()
        val transitions = System.Collections.Generic.List<shadcn.PanelSpec>()
        for (i in 0 until count) {
            val pane = Panes[i]
            var size = sizes[i]
            if (changed && pane.Collapsible && !pane.CollapseControlled && pane.Collapsed == pane.WasCollapsed)
                pane.Collapsed = size <= pane.CollapsedSize + 0.001f
            if (pane.Collapsed != pane.WasCollapsed) {
                if (pane.Collapsed) {
                    if (_sizes[i] > pane.CollapsedSize) pane.Saved = _sizes[i]
                } else {
                    if (!changed || size <= pane.CollapsedSize) size = pane.Saved
                    if (size <= pane.CollapsedSize) size = fromPixels(i, extent / count)
                    restoring.Add(i)
                }
                transitions.Add(pane)
                pane.WasCollapsed = pane.Collapsed
            }
            if (initial && !changed && size == 0f && !pane.Collapsed) unspecified.Add(i)
            _resolved[i] = Math.Clamp(toPixels(i, size), lower(i), Math.Max(lower(i), upper(i)))
        }
        // Distribute surplus or deficit by weight, removing saturated panes at each pass.
        fun balance(candidates: Iterable<Int>) {
            val indices = candidates.toList().toIntArray()
            for (pass in 0 until indices.size) {
                val delta = extent - _resolved.sum()
                if (Math.Abs(delta) < 0.001f) return
                val free =
                    indices
                        .filter { i -> if (delta > 0f) _resolved[i] < upper(i) else _resolved[i] > lower(i) }
                        .toIntArray()
                if (free.size == 0) return
                val weight = free.map { i -> _resolved[i] }.sum()
                for (i in free) {
                    val share = if (weight > 0f) _resolved[i] / weight else 1f / free.size
                    _resolved[i] = Math.Clamp(_resolved[i] + share * delta, lower(i), Math.Max(lower(i), upper(i)))
                }
            }
        }
        val all = (0 until count)
        balance(unspecified.asItems())
        balance(all.filter { i -> !restoring.Contains(i) && !Panes[i].Pixels })
        balance(all.filter { i -> !restoring.Contains(i) })
        balance(all)
        publish(changed)
        for (pane in transitions) {
            pane.Changed?.invoke(pane.Collapsed)
        }
    }

    internal fun UpdatePanes(t: ShadTheme) {
        val extent = measureExtent()
        if (
            Math.Abs(extent - _extent) > 0.05f ||
                !_lastRequest.contentEquals(RequestedLayout) ||
                Panes.any { p -> p.Collapsed != p.WasCollapsed }
        )
            resolveLayout(extent)
        StyleNode(RootNode) { s -> (if (Vertical) s.FlexColumn().Height(200f) else s.FlexRow()).Color(t.Foreground) }
        for (i in 0 until Panes.size) {
            val pane = Panes[i]
            val size = _resolved[i]
            ShowNode(_panels[i], !pane.Collapsed || size > 0f)
            StyleNode(_panels[i]) { s ->
                (if (Vertical) s.Height(size) else s.Width(size)).FlexColumn().FlexGrow(if (_extent == 0f) 1f else 0f)
            }
            Interop.NoShrink(HostArena, _panels[i])
            if (i >= _handles.size) continue
            val handle = _handles[i]
            HostArena.SetTabIndex(handle, pane.TabIndex)
            Interop.NoShrink(HostArena, handle)
            ApplyControlState(
                handle,
                SemanticsRole.Button,
                AriaLabel ?: local("调整面板", "Resize panels"),
                null,
                Interop.Format(_sizes[i], "0.##") + if (pane.Pixels) "px" else "%",
            )
            StyleNode(handle) { s ->
                (if (Vertical) s.Height(pane.Handle) else s.Width(pane.Handle))
                    .AlignCenter()
                    .JustifyCenter()
                    .Color(t.MutedForeground)
                s.BorderColor(if (IsNodeHovered(handle) || IsNodeFocused(handle)) t.Ring else t.Border)
                s.Declaration.Border =
                    Optional<EdgeInsets>(true, if (Vertical) EdgeInsets(1f, 0f, 0f, 0f) else EdgeInsets(0f, 0f, 0f, 1f))
                pane.HandleStyle?.invoke(s)
            }
        }
    }

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        if (Panes.size != 0) {
            ComposePanes(ctx, root, d)
            return
        }
        _first = CreateChild(ctx, root, PartId("first"))
        MountSlot("first", ctx, _first, d)
        _handle = CreateChild(ctx, root, PartId("handle"), ElementTag.Button)
        _last = CreateChild(ctx, root, PartId("second"))
        MountSlot("second", ctx, _last, d)
        if (ReverseOrder) {
            HostArena.MoveBefore(root, _last, _first)
            HostArena.MoveBefore(root, _handle, _first)
        }
        val saved = AutoSaveId?.let { RestoreSize?.invoke(it) }
        if (AutoSaveId != null && (saved != null)) Size = saved
        if (!MountSlot("handle", ctx, _handle, d))
            _grip = MountPartIcon(ctx, _handle, d, "grip", LucideGripVertical.Data, 12f)
        watchInteraction(_handle)
        HostArena.AddEventListener(_handle, EventKind.DoubleClick, { e -> ToggleCollapsed() })
        HostArena.AddEventListener(
            _handle,
            EventKind.PointerDown,
            { e ->
                if (!Disabled) {
                    HostArena.SetPointerCapture(_handle, e.PointerId)
                    Dragging?.invoke(true)
                }
            },
        )
        HostArena.AddEventListener(
            _handle,
            EventKind.PointerMove,
            handler@{ e ->
                if (Disabled || !HostArena.HasPointerCapture(_handle, e.PointerId)) return@handler
                val rect = OverlayPositioner.ComputeNodeViewportRect(HostArena, root)
                val total = (if (Vertical) rect.Height else rect.Width) - HandleExtent
                var pos = (if (Vertical) e.PointerY - rect.Y else e.PointerX - rect.X) - HandleExtent / 2f
                if (ReverseOrder) pos = total - pos
                if (total > 0f) resize(if (Pixels) pos else 100f * pos / total)
            },
        )
        for (kind in arrayOf<EventKind>(EventKind.PointerUp, EventKind.PointerCancel)) {
            HostArena.AddEventListener(
                _handle,
                kind,
                { e -> if (HostArena.ReleasePointerCapture(_handle, e.PointerId)) Dragging?.invoke(false) },
            )
        }
        HostArena.AddEventListener(
            _handle,
            EventKind.KeyDown,
            handler@{ e ->
                if (Disabled) return@handler
                when {
                    (Interop.Key(e.KeyCode) == VirtualKey.Left || Interop.Key(e.KeyCode) == VirtualKey.Up) -> {
                        resize(Size - (if (ReverseOrder) (-1).toFloat() else 1f) * KeyboardResizeBy)
                    }
                    (Interop.Key(e.KeyCode) == VirtualKey.Right || Interop.Key(e.KeyCode) == VirtualKey.Down) -> {
                        resize(Size + (if (ReverseOrder) (-1).toFloat() else 1f) * KeyboardResizeBy)
                    }
                    Interop.Key(e.KeyCode) == VirtualKey.Enter -> {
                        ToggleCollapsed()
                    }
                    Interop.Key(e.KeyCode) == VirtualKey.Home -> {
                        resize(MinSize)
                    }
                    Interop.Key(e.KeyCode) == VirtualKey.End -> {
                        resize(MaxSize)
                    }
                    else -> {
                        return@handler
                    }
                }
                ConsumeEvent(e)
            },
        )
    }

    fun ToggleCollapsed() {
        if (Disabled || !Collapsible) return
        Collapsed = !Collapsed
        OnParametersUpdated()
        CollapsedChanged?.invoke(Collapsed)
        LayoutChanged?.invoke(Layout)
    }

    private fun resize(value: Float) {
        if (Collapsed && value > CollapsedSize) ToggleCollapsed()
        if (!Collapsed && Collapsible && value < MinSize / 2f) {
            ToggleCollapsed()
            return
        }
        val previous = Size
        val next = Math.Clamp(value, MinSize, if (Pixels) Math.Max(MinSize, Math.Min(Available, MaxSize)) else MaxSize)
        if (Size == next) return
        Size = next
        OnParametersUpdated()
        SizeChanged?.invoke(next)
        ResizeChanged?.invoke(next, previous)
        LayoutChanged?.invoke(Layout)
        if (AutoSaveId != null) StoreSize?.invoke(AutoSaveId!!, next)
    }

    protected override fun Update(theme: ShadTheme) {
        if (Panes.size != 0) {
            UpdatePanes(theme)
            return
        }
        if (!(MinSize >= 0f && (Pixels || MaxSize <= 100f) && MinSize < MaxSize && (Size).isFinite()))
            throw System.ArgumentOutOfRangeException("MinSize")
        val first = if (Collapsed) Math.Clamp(CollapsedSize, 0f, 100f) else Math.Clamp(Size, MinSize, MaxSize)
        StyleNode(RootNode) { s ->
            (if (Vertical) s.FlexColumn().Height(200f) else s.FlexRow()).Color(theme.Foreground)
        }
        for (pane in arrayOf<NodeId>(_first, _last)) {
            StyleNode(pane) { s ->
                val fixedSize = if (Pixels && pane == _first) first else 0f
                (if (Vertical) s.Height(fixedSize) else s.Width(fixedSize))
                    .FlexColumn()
                    .FlexGrow(
                        if (Pixels) (if (pane == _first) 0f else 1f) else if (pane == _first) first else 100f - first
                    )
            }
            Interop.Overflow(HostArena, pane, OverflowMode.Hidden, OverflowMode.Hidden)
        }
        HostArena.SetTabIndex(_handle, HandleTabIndex)
        ApplyControlState(
            _handle,
            SemanticsRole.Button,
            AriaLabel ?: local("调整面板", "Resize panels"),
            null,
            Interop.Format(first, "0") + if (Pixels) "px" else "%",
        )
        if (_grip != null) {
            _grip!!.Icon = if (Vertical) LucideGripHorizontal.Data else LucideGripVertical.Data
            ShowNode(_grip!!.RootNode, WithHandle)
        }
        StyleNode(_handle) { s ->
            (if (Vertical) s.Height(HandleExtent) else s.Width(HandleExtent))
                .AlignCenter()
                .JustifyCenter()
                .FontSize(10f)
                .Color(theme.MutedForeground)
            s.BorderColor(if (IsNodeHovered(_handle) || IsNodeFocused(_handle)) theme.Ring else theme.Border)
            s.Declaration.Border =
                Optional<EdgeInsets>(true, if (Vertical) EdgeInsets(1f, 0f, 0f, 0f) else EdgeInsets(0f, 0f, 0f, 1f))
            HandleStyle?.invoke(s)
        }
    }

    private fun available(): Float =
        Math.Max(
            1f,
            (if (Vertical) HostArena.GetBoxModel(RootNode).ContentBox.Height
            else HostArena.GetBoxModel(RootNode).ContentBox.Width) - HandleExtent,
        )

    private fun layout(): FloatArray =
        if (Panes.size > 0) floatArrayOf(*_sizes)
        else
            floatArrayOf(
                if (Collapsed) CollapsedSize else Size,
                Math.Max(0f, (if (Pixels) Available else 100f) - (if (Collapsed) CollapsedSize else Size)),
            )
}

class PanelSpec {
    var Min: Float = 0f
    var Max: Float = Float.MAX_VALUE
    var Initial: Float = 0f
    var Pixels: Boolean = false
    var Collapsible: Boolean = false
    var CollapsedSize: Float = 0f
    var Collapsed: Boolean = false
    var CollapseControlled: Boolean = false
    var Changed: System.Action1<Boolean>? = null
    var HitMargin: Float = 0f
    var TabIndex: Int = 0
    var HandleStyle: System.Action1<InlineStyleBuilder>? = null
    internal val Handle: Float
        get() = 8f + Math.Max(0f, HitMargin) * 2f

    internal var Saved: Float = 0f
    internal var WasCollapsed: Boolean = false
}
