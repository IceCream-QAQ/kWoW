package shadcn.impl

import System.Math
import WowUI.Controls.OverlayPositioner
import WowUI.Core.*
import WowUI.Layout.*
import WowUI.Lucide.Icons.LucideArrowDown
import WowUI.Style.Optional
import kotlin.clr.ClrRef
import kotlin.clr.byref
import shadcn.*

fun Container.containerCompose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
    MountSlot(ctx, root, d)
}

class ConfigProviderState {
    private var _revision = 0
    private var _lastRevision = 0

    fun translationChanged() {
        _revision++
    }

    private val _translations =
        System.Collections.Generic.Dictionary<String, String>(System.StringComparer.OrdinalIgnoreCase)
    private var _last: String? = null

    fun ConfigProvider.setTranslation(key: String, value: String) {
        _translations[key] = value
        _revision++
    }

    fun ConfigProvider.resolve(key: String, fallback: String): String? {
        fun read(id: String): String? = if (_translations.ContainsKey(id)) _translations[id] else null
        val value =
            read(key) ?: read("reka.$key") ?: read("messages.$key") ?: read(fallback) ?: Translate?.invoke(fallback)
        return value ?: Provider?.Resolve(key, fallback)
    }

    fun ConfigProvider.update(t: ShadTheme) {
        region(RootNode, t)
        if (_last == Locale && _lastRevision == _revision) return
        _lastRevision = _revision
        _last = Locale
        // A parent provider can finish mounting after all the components in its default slot.
        // Resolve the nearest scope first, then refresh descendants with inheritance in place.
        val mounted =
            HostArena.mounted()
                .filterIsInstance<shadcn.ShadComponent>()
                .filter { c -> !c.RootNode.IsNone }
                .toTypedArray()
        val providers = mounted.filterIsInstance<shadcn.ConfigProvider>().associateBy { it.RootNode }.toMutableMap()
        providers[RootNode] = this
        val descendants = System.Collections.Generic.List<shadcn.ShadComponent>()
        for (child in mounted) {
            if (child == this) continue
            var nearest: shadcn.ConfigProvider? = null
            var node = HostArena.GetTopology(child.RootNode).Parent
            while (!node.IsNone) {
                nearest = nearest ?: providers[node]
                if (node != RootNode) {
                    node = HostArena.GetTopology(node).Parent
                    continue
                }
                child.Provider = nearest
                if (child !is shadcn.ConfigProvider) descendants.Add(child)
                break
            }
        }
        for (child in descendants) {
            val tooltip = child as? shadcn.Tooltip
            if (tooltip != null) child.Provider?.TooltipDefaults?.Apply(tooltip)
            child.OnParametersUpdated()
        }
    }

    fun ConfigProvider.onUnmounting() {
        _last = null
        BaseConfigProviderOnUnmounting()
    }

    fun ConfigProvider.initializeDefaults() {
        Locale = "zh-CN"
    }
}

fun AspectRatio.aspectRatioUpdate(t: ShadTheme) {
    if (!(Ratio).isFinite() || Ratio <= 0f) throw System.ArgumentOutOfRangeException("Ratio")
    region(RootNode, t, 0f)
    Interop.Ratio(HostArena, RootNode, Ratio)
    HostArena.MarkDirty(RootNode, DirtyFlags.Layout)
}

fun ButtonGroup.buttonGroupOnMounted() {
    BaseButtonGroupOnMounted()
    for (b in HostArena.mounted().filterIsInstance<shadcn.Button>().toTypedArray()) {
        if (!b.RootNode.IsNone && HostArena.GetTopology(b.RootNode).Parent == RootNode) b.OnParametersUpdated()
    }
}

fun ButtonGroup.buttonGroupCompose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
    BaseButtonGroupCompose(ctx, root, d)
    if (!HasSlot("separator") && RenderSeparator == null) return
    var index = 0
    var item = HostArena.GetTopology(root).FirstChild
    while (!item.IsNone) {
        val next = HostArena.GetTopology(item).NextSibling
        if (!next.IsNone && !MountSlot("separator", ctx, root, d, next) && RenderSeparator != null)
            ctx.value.MountChild(RenderSeparator!!.invoke(index++), root, d, next)
        item = next
    }
}

fun ButtonGroup.buttonGroupUpdate(t: ShadTheme) {
    StyleNode(RootNode) { s ->
        (if (Vertical) s.FlexColumn() else s.FlexRow().AlignCenter()).Gap(if (Separated) 6f else 0f)
    }
}

class ScrollAreaState {
    private var _spacer = NodeId.None
    private var _yBar = NodeId.None
    private var _xBar = NodeId.None
    private var _bounds = ScrollBounds(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)
    private var _hideAfter = 0.0
    private var _inside = false

    fun ScrollArea.compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        ViewportAttributes?.Attach(HostArena, root, d)
        ScrollContentCore =
            if (ContentStyle == null && ContentAttributes == null) root
            else CreateChild(ctx, root, ContentAttributes?.Id ?: PartId("scroll-content"))
        ContentAttributes?.Attach(HostArena, ScrollContentCore, d)
        MountSlot(ctx, ScrollContentCore, d)
        if (SpacerAttributes != null) {
            _spacer = CreateChild(ctx, ScrollContentCore, SpacerAttributes!!.Id ?: PartId("spacer"))
            SpacerAttributes!!.Attach(HostArena, _spacer, d)
            Interop.NoShrink(HostArena, _spacer)
        }
        _yBar = CreateChild(ctx, root, PartId("scrollbar-y"))
        _xBar = CreateChild(ctx, root, PartId("scrollbar-x"))
        Interop.Position(HostArena, root, PositionType.Relative)
        for (bar in arrayOf<NodeId>(_yBar, _xBar)) {
            HostArena.SetBoundaries(bar, NodeBoundaryFlags.IgnoreHitTest)
            var layout by byref(LayoutStyleTable.Edit(HostArena, bar))
            layout.Position = PositionType.Absolute
            layout.SetZIndex(1)
        }
        HostArena.AddEventListener(
            root,
            EventKind.PointerEnter,
            { e ->
                _inside = true
                drawBars()
            },
        )
        HostArena.AddEventListener(
            root,
            EventKind.PointerLeave,
            { e ->
                _inside = false
                if (Type == shadcn.ScrollbarMode.Hover) _hideAfter = ScrollHideDelay.toDouble()
                drawBars()
            },
        )
    }

    fun ScrollArea.onMounted() {
        BaseScrollAreaOnMounted()
        val arena = HostArena
        val root = RootNode
        fun onBounds(bounds: ScrollBounds, clamped: Boolean) {
            if (
                Type == shadcn.ScrollbarMode.Scroll &&
                    (bounds.ScrollOffsetX != _bounds.ScrollOffsetX || bounds.ScrollOffsetY != _bounds.ScrollOffsetY)
            )
                _hideAfter = ScrollHideDelay.toDouble()
            _bounds = bounds
            drawBars()
        }
        val listener = ScrollBoundsChangedCallback { bounds, clamped -> onBounds(bounds, clamped) }
        LayoutStyleTable.AddScrollBoundsListener(arena, root, listener)
        AddDisposable(ActionDisposable({ LayoutStyleTable.RemoveScrollBoundsListener(arena, root, listener) }))
        WatchAnimationFrames({ ms ->
            _hideAfter -= ms
            if (_hideAfter <= 0.0) drawBars()
        }) {
            _hideAfter > 0.0
        }
    }

    private fun ScrollArea.drawBars() {
        if (RootNode.IsNone) return
        val visible =
            Type != shadcn.ScrollbarMode.Hidden &&
                ((Type == shadcn.ScrollbarMode.Always || Type == shadcn.ScrollbarMode.Auto) ||
                    _hideAfter > 0.0 ||
                    Type == shadcn.ScrollbarMode.Hover && _inside)
        fun bar(bar: NodeId, vertical: Boolean, extent: Float, max: Float, offset: Float) {
            val show = visible && max > 0f && extent > 0f
            ShowNode(bar, show)
            if (!show) return
            val size = Math.Min(extent, Math.Max(18f, extent * extent / (extent + max)))
            val shift = (extent - size) * offset / max
            var layout by byref(LayoutStyleTable.Edit(HostArena, bar))
            layout.InsetLeft =
                LayoutLength.Px(_bounds.ScrollOffsetX + (if (vertical) _bounds.ViewportWidth - 6f else shift))
            layout.InsetTop =
                LayoutLength.Px(_bounds.ScrollOffsetY + (if (vertical) shift else _bounds.ViewportHeight - 6f))
            StyleNode(bar) { s ->
                s.Width(if (vertical) 4f else size)
                    .Height(if (vertical) size else 4f)
                    .BorderRadius(2f)
                    .Background(CurrentTheme.MutedForeground.WithAlpha(0.45f))
            }
        }
        bar(_yBar, true, _bounds.ViewportHeight, _bounds.MaxScrollY, _bounds.ScrollOffsetY)
        bar(_xBar, false, _bounds.ViewportWidth, _bounds.MaxScrollX, _bounds.ScrollOffsetX)
    }

    fun ScrollArea.update(t: ShadTheme) {
        StyleNode(RootNode) { s ->
            s.FlexColumn().Height(Height).Gap(Gap).Color(t.Foreground)
            ViewportStyle?.invoke(s)
            ViewportAttributes?.Customize(s)
        }
        if (ScrollContentCore != RootNode) {
            Interop.NoShrink(HostArena, ScrollContentCore)
            StyleNode(ScrollContentCore) { s ->
                s.FlexColumn().Gap(Gap)
                ContentStyle?.invoke(s)
                ContentAttributes?.Customize(s)
            }
        }
        if (SpacerAttributes != null) StyleNode(_spacer) { s -> SpacerAttributes!!.Customize(s) }
        Interop.Overflow(
            HostArena,
            RootNode,
            if (Horizontal) OverflowMode.Scroll else OverflowMode.Hidden,
            if (Vertical) OverflowMode.Scroll else OverflowMode.Hidden,
        )
        drawBars()
    }

    fun ScrollArea.scrollToEnd() {
        if (RootNode.IsNone) return
        val bounds = LayoutStyleTable.GetScrollBounds(HostArena, RootNode)
        LayoutStyleTable.SetScrollOffset(HostArena, RootNode, bounds.ScrollOffsetX, bounds.MaxScrollY)
    }

    fun ScrollArea.rootAttributes(): shadcn.PartAttributes? = ViewportAttributes

    fun ScrollArea.tag(): ElementTag = ElementTag.ScrollView
}

class MessageScrollerState {
    private var _motion = 0.0
    private var _origin = 0f
    private var _destination = 0f
    private var _lastAnchor: String? = null
    private var _anchorTop: Float? = null
    private var _applied: shadcn.ScrollPosition? = null
    private var _lastMax = 0f
    private var _lastY = -1f
    private var _button = NodeId.None

    private fun MessageScroller.resolve(position: shadcn.ScrollPosition, bounds: ScrollBounds): Float {
        val top = _anchorTop
        return when {
            position.Origin == shadcn.ScrollOrigin.Start -> 0f
            position.Origin == shadcn.ScrollOrigin.End -> bounds.MaxScrollY
            position.Origin == shadcn.ScrollOrigin.LastAnchor ->
                if (top != null && top < bounds.MaxScrollY) Math.Max(0f, top - ScrollMargin - ScrollPreviousItemPeek)
                else bounds.MaxScrollY
            else -> Math.Clamp(position.Offset, 0f, bounds.MaxScrollY)
        }
    }

    fun MessageScroller.scrollTo(target: Float, smooth: Boolean) {
        if (RootNode.IsNone) return
        val bounds = LayoutStyleTable.GetScrollBounds(HostArena, RootNode)
        _origin = bounds.ScrollOffsetY
        _destination = Math.Clamp(target, 0f, bounds.MaxScrollY)
        _motion = if (smooth) 180.0 else 0.0
        if (!smooth) LayoutStyleTable.SetScrollOffset(HostArena, RootNode, bounds.ScrollOffsetX, _destination)
    }

    fun MessageScroller.scrollToEdge(end: Boolean, smooth: Boolean) {
        ScrollTo(if (end) System.Single.MaxValue else 0f, smooth)
    }

    private fun MessageScroller.updateMessages(bounds: ScrollBounds): Float? {
        var anchor: String? = null
        var last: String? = null
        var lastTop: Float? = null
        val visible = System.Collections.Generic.List<String>()
        val viewport = OverlayPositioner.ComputeNodeViewportRect(HostArena, RootNode)
        var item = HostArena.GetTopology(ScrollContentCore).FirstChild
        while (!item.IsNone) {
            val current = item
            item = HostArena.GetTopology(current).NextSibling
            val name = HostArena.GetDebugName(current)
            if (!HostArena.HasClassAtom(current, shadcn.MessageScroller.MessageClass) || name == null) continue
            val box = OverlayPositioner.ComputeNodeViewportRect(HostArena, current)
            val top = box.Y - viewport.Y
            if (top < bounds.ViewportHeight && top + box.Height > 0f) visible.Add(name)
            if (!HostArena.HasClassAtom(current, shadcn.MessageScroller.AnchorClass)) continue
            if (top <= ScrollMargin + ScrollPreviousItemPeek + 1f) anchor = name
            last = name
            lastTop = top + bounds.ScrollOffsetY
        }
        if (CurrentAnchorId != anchor || !visible.ToArray().contentEquals(VisibleMessageIds)) {
            CurrentAnchorId = anchor
            VisibleMessageIds = visible.ToArray()
            VisibilityChanged?.invoke(anchor, VisibleMessageIds)
        }
        _anchorTop = lastTop
        val next = if (last != _lastAnchor) lastTop else null
        _lastAnchor = last
        return next
    }

    fun MessageScroller.compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        _lastY = -1f
        _lastMax = 0f
        _lastAnchor = null
        _applied = null
        _anchorTop = null
        _motion = 0.0
        BaseMessageScrollerCompose(ctx, root, d)
        if (!MountSlot("controls", ctx, root, d) && ShowScrollButton) {
            _button = CreateChild(ctx, root, PartId("end"), ElementTag.Button)
            MountPartIcon(ctx, _button, d, "end-icon", LucideArrowDown.Data)
            Interop.Semantics(
                HostArena,
                _button,
                SemanticsOverride(SemanticsRole.Button, local("滚动到底部", "Scroll to bottom")),
            )
            HostArena.AddEventListener(_button, EventKind.Click, { e -> ScrollToEnd() })
            HostArena.AddEventListener(
                _button,
                EventKind.KeyDown,
                { e ->
                    if ((Interop.Key(e.KeyCode) == VirtualKey.Space || Interop.Key(e.KeyCode) == VirtualKey.Enter))
                        ScrollToEnd()
                },
            )
        }
    }

    fun MessageScroller.update(t: ShadTheme) {
        BaseMessageScrollerUpdate(t)
        if (!_button.IsNone)
            StyleNode(_button) { s ->
                s.Width(26f)
                    .Height(26f)
                    .BorderRadius(13f)
                    .Background(t.Muted)
                    .Color(t.Foreground)
                    .AlignCenter()
                    .JustifyCenter()
            }
        if (_lastY >= 0f && Position != null && Position != _applied) {
            _applied = Position
            val bounds = LayoutStyleTable.GetScrollBounds(HostArena, RootNode)
            updateMessages(bounds)
            ScrollTo(resolve(Position!!, bounds))
        } else if (ScrollPosition != null && _lastY >= 0f && Math.Abs(ScrollPosition!! - _lastY) > 0.1f)
            LayoutStyleTable.SetScrollOffset(HostArena, RootNode, 0f, ScrollPosition!!)
    }

    fun MessageScroller.onMounted() {
        BaseMessageScrollerOnMounted()
        val arena = HostArena
        val node = RootNode
        WatchAnimationFrames({ ms ->
            _motion = Math.Max(0.0, _motion - ms)
            val fraction = 1.0 - Math.Pow(_motion / 180.0, 3.0)
            LayoutStyleTable.SetScrollOffset(arena, node, 0f, _origin + fraction.toFloat() * (_destination - _origin))
        }) {
            _motion > 0.0
        }
        HostArena.AddEventListener(node, EventKind.PointerDown, { _ -> _motion = 0.0 }, true)
        HostArena.AddEventListener(node, EventKind.Scroll, { _ -> _motion = 0.0 }, true)
        fun onBounds(bounds: ScrollBounds, clamped: Boolean) {
            val anchor = updateMessages(bounds)
            val delta = bounds.MaxScrollY - _lastMax
            val follow = AutoScroll && bounds.ScrollOffsetY >= _lastMax - EdgeThreshold && delta > 0f
            val fromModel =
                Position != null &&
                    (_lastY < 0f ||
                        Position != _applied ||
                        delta != 0f &&
                            (Position!!.Origin == shadcn.ScrollOrigin.End ||
                                Position!!.Origin == shadcn.ScrollOrigin.LastAnchor))
            var target =
                if (fromModel) resolve(Position!!, bounds)
                else if (_lastY < 0f && ScrollPosition != null) ScrollPosition!!
                else if (_lastY < 0f && InitialPosition == shadcn.ScrollOrigin.Start) 0f
                else if (_lastY < 0f && InitialPosition == shadcn.ScrollOrigin.End) bounds.MaxScrollY
                else if (_lastY < 0f && InitialPosition == shadcn.ScrollOrigin.LastAnchor)
                    resolve(shadcn.ScrollPosition.LastAnchor, bounds)
                else if (follow && anchor != null) anchor - ScrollMargin - ScrollPreviousItemPeek
                else if (follow) Math.Max(0f, bounds.MaxScrollY - ScrollMargin)
                else if (PreserveScrollOnPrepend && delta > 0f && _lastY > 0f) bounds.ScrollOffsetY + delta
                else bounds.ScrollOffsetY
            _lastMax = bounds.MaxScrollY
            target = Math.Clamp(target, 0f, bounds.MaxScrollY)
            if (fromModel) _applied = Position
            val changed = Math.Abs(_lastY - target) > 0.1f
            _lastY = target
            if (Math.Abs(target - bounds.ScrollOffsetY) > 0.1f)
                LayoutStyleTable.SetScrollOffset(arena, node, bounds.ScrollOffsetX, target)
            if (!changed) return
            if (PositionChanged != null && !fromModel) {
                Position =
                    if (target <= 0.1f) shadcn.ScrollPosition.Start
                    else if (target >= bounds.MaxScrollY - 0.1f) shadcn.ScrollPosition.End
                    else shadcn.ScrollPosition.At(target)
                _applied = Position
                PositionChanged?.invoke(Position!!)
            }
            if (ScrollPosition != null) ScrollPosition = target
            ScrollPositionChanged?.invoke(target)
        }
        val listener = ScrollBoundsChangedCallback { bounds, clamped -> onBounds(bounds, clamped) }
        LayoutStyleTable.AddScrollBoundsListener(arena, node, listener)
        AddDisposable(ActionDisposable({ LayoutStyleTable.RemoveScrollBoundsListener(arena, node, listener) }))
        // Changing only the scroll offset invalidates paint. It does not trigger a layout bounds notification.
        WatchAnimationFrames({ _ -> onBounds(LayoutStyleTable.GetScrollBounds(arena, node), false) }) {
            _lastY >= 0f && Math.Abs(LayoutStyleTable.GetScrollBounds(arena, node).ScrollOffsetY - _lastY) > 0.1f
        }
    }
}

class WatermarkState {
    private data class Grid(val columns: Int, val rows: Int, val width: Int, val height: Int)

    private var _layer = NodeId.None

    private fun Watermark.gridSize(): Grid {
        val area = HostArena.GetBoxModel(_layer).BorderBox
        fun count(extent: Float, step: Int, fallback: Int) =
            if (step <= 0) fallback else Math.Clamp(System.MathF.Ceiling(extent / step).toInt(), 1, 128)
        return Grid(count(area.Width, TileWidth, 3), count(area.Height, TileHeight, 2), TileWidth, TileHeight)
    }

    private var _marks: Array<NodeId> = emptyArray()
    private lateinit var _tiles: ConditionalSlot
    private var _lastGrid = Grid(0, 0, 0, 0)
    private var _revision = 0

    fun Watermark.onMounted() {
        BaseWatermarkOnMounted()
        WatchAnimationFrames({ _ -> OnParametersUpdated() }) { Visible && gridSize() != _lastGrid }
    }

    fun Watermark.compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        BaseWatermarkCompose(ctx, root, d)
        Interop.Position(HostArena, root, PositionType.Relative)
        _layer = CreateChild(ctx, root, PartId("marks"))
        HostArena.SetBoundaries(_layer, NodeBoundaryFlags.IgnoreHitTest)
        var layer by byref(LayoutStyleTable.Edit(HostArena, _layer))
        layer.Position = if (Fullscreen) PositionType.Fixed else PositionType.Absolute
        layer.InsetRight = LayoutLength.Px(0f)
        layer.InsetBottom = layer.InsetRight
        layer.InsetLeft = layer.InsetBottom
        layer.InsetTop = layer.InsetLeft
        layer.SetOverflow(OverflowMode.Hidden, OverflowMode.Hidden)
        _lastGrid = Grid(0, 0, 0, 0)
        _tiles = NewBranch(_layer, d)
    }

    private fun Watermark.tiles(
        ctx: ClrRef<ComponentMountContext>,
        parent: NodeId,
        before: NodeId,
        d: ClrRef<DisposableBag>,
    ) {
        val parts = _lastGrid
        val cols = parts.columns
        val rows = parts.rows
        val width = parts.width
        val height = parts.height
        var layer by byref(LayoutStyleTable.Edit(HostArena, parent))
        layer.SetGridTemplateColumns("repeat(${cols}, ${(if (width > 0) "${width}px" else "1fr")})")
        layer.SetGridTemplateRows("repeat(${rows}, ${(if (height > 0) "${height}px" else "1fr")})")
        _marks = Array<NodeId>(cols * rows) { NodeId.None }
        for (i in 0 until _marks.size) {
            _marks[i] = CreateChild(ctx, parent, PartId("mark-${i}"))
        }
    }

    fun Watermark.update(t: ShadTheme) {
        region(RootNode, t)
        val grid = gridSize()
        if (grid != _lastGrid) {
            _lastGrid = grid
            _tiles.Update(++_revision, WowSlot { p0, p1, p2, p3 -> tiles(p0, p1, p2, p3) })
        }
        Interop.Display(HostArena, _layer, if (Visible) LayoutDisplayMode.Grid else LayoutDisplayMode.None)
        HostArena.MarkDirty(_layer, DirtyFlags.Layout)
        for (mark in _marks) {
            HostArena.SetText(mark, Text)
            StyleNode(mark) { s ->
                s.AlignCenter().JustifyCenter().FontSize(13f).Color(t.Foreground.WithAlpha(0.16f))
                s.Declaration.RotationDeg = Optional<Float>(true, Rotate)
            }
        }
    }
}
