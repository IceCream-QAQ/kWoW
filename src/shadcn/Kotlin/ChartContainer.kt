package shadcn

import System.Math
import WowUI.Controls.InlineStyleBuilder
import WowUI.Controls.OverlayPositioner
import WowUI.Core.*
import WowUI.Layout.AlignItems
import WowUI.Layout.JustifyContent
import WowUI.Layout.LayoutLength
import WowUI.Layout.LayoutStyleTable
import WowUI.Layout.PositionType
import WowUI.Lucide.Icons.LucideDot
import WowUI.Style.ColorRgba
import WowUI.Style.CssLength
import WowUI.Style.Optional
import kotlin.clr.ClrRef
import kotlin.clr.byref

@kotlin.clr.ClrEnum
enum class ChartSnapMode(value: Int) {
    X(0),
    XY(1),
}

data class ChartScale(
    val Min: Float,
    val Max: Float,
    val Start: Float,
    val End: Float,
    val Transform: System.Func2<Float, Float>?,
) {
    fun Map(value: Float): Float {
        val ratio = Transform?.invoke(value) ?: if (Max == Min) 0.5f else (value - Min) / (Max - Min)
        if (!ratio.isFinite()) throw System.ArgumentException("A chart scale must return a finite fraction.")
        return Start + (End - Start) * ratio
    }
}

data class ChartPoint(
    val Index: Int,
    val Series: Int,
    val X: Float,
    val Y: Float,
    val XScale: ChartScale,
    val YScale: ChartScale,
)

class ChartCircle {
    var X: Float? = null
    var Y: Float? = null
    var Radius: Float = 3f
    var Color: ColorRgba? = null
    var Hidden: Boolean = false
}

class ChartCrosshair {
    var ScaleX: System.Func2<Float, Float>? = null
    var ScaleY: System.Func2<Float, Float>? = null
    var Circles: System.Func2<ChartPoint, Array<ChartCircle>>? = null
    var SnapMode: ChartSnapMode = shadcn.ChartSnapMode.X
    var X: System.Func2<Int, Float>? = null
    var Y: System.Func3<Int, Int, Float>? = null
    var YCount: Int = 0
    var Color: System.Func3<Int, Int, ColorRgba>? = null
    var GetCircles: System.Func3<Int, Int, ChartCircle>? = null
    var Id: System.Func2<Int, String>? = null
    var ColorKeys: Array<String> = emptyArray()
    var Tooltip: ChartTooltip? = null
    var Template: System.Func2<Int, String>? = null
    var StrokeColor: ColorRgba? = null
    var StrokeWidth: Float = 1f
    var CircleRadius: Float = 3f
    var ShowHorizontalLine: Boolean = false
    var SnapToData: Boolean = true
    var HideWhenFarFromPointer: Boolean = false
    var HideWhenFarFromPointerDistance: Float = 40f
    var ForceShowAt: Int = -1
    var SkipRangeCheck: Boolean = false
    var VisibilityThreshold: Float = Float.NEGATIVE_INFINITY
    var Duration: Int = 0
    var RadiusFor: System.Func2<Int, Float>? = null
    var OnCrosshairMove: System.Action3<Int, Float, Float>? = null
}

class ChartTooltip {
    internal val Events: Array<EventKind>
        get() = triggers.map { it.kind }.distinct().toTypedArray()

    internal val HasRules: Boolean
        get() = triggers.isNotEmpty()

    var FollowCursor: Boolean = false
    var Trigger: System.Func2<Int, Boolean>? = null
    var Content: System.Func2<Int, String>? = null
    var AllowHover: Boolean = false
    var ShowDelay: Int = 0
    var HideDelay: Int = 80
    var HorizontalShift: Float = 8f
    var VerticalShift: Float = 8f
    var HorizontalPlacement: Side = shadcn.Side.Right
    var VerticalPlacement: Side = shadcn.Side.Top
    var HideLabel: Boolean = false
    var HideIndicator: Boolean = false
    var Indicator: String? = null
    var LabelFormatter: System.Func2<String, String>? = null
    var RenderItem: System.Func3<Int, Float, String>? = null

    private class TooltipRule(val selector: String, val kind: EventKind, val render: System.Func3<Int, Int, String?>)

    private val triggers = mutableListOf<TooltipRule>()

    fun On(selector: String, kind: EventKind, render: System.Func3<Int, Int, String?>) {
        triggers.add(TooltipRule(selector, kind, render))
    }

    internal fun Handles(kind: EventKind): Boolean = triggers.any { it.kind == kind }

    internal fun Match(kind: EventKind, row: Int, series: Int, key: String, id: String?): String? {
        for (rule in triggers) {
            if (rule.kind != kind) continue
            val selector = rule.selector
            if (
                selector == "*" ||
                    selector == "column" ||
                    selector == "#" + id.orEmpty() ||
                    series >= 0 && (selector == "bar" || selector == ".$key")
            )
                return rule.render(row, series)
        }
        return null
    }
}

class ChartContainer : ShadControl() {
    var Config: Array<ChartSeries> = emptyArray()
    var LegendProps: ChartLegend = ChartLegend()

    internal val SeriesCount: Int
        get() = Math.Max(Config.size, 1)

    var Labels: Array<String> = emptyArray()
    var Values: FloatArray = floatArrayOf()
    var Height: Float = 132f
    var ShowValues: Boolean = false
    var Cursor: Boolean = true
    var Series: String? = null
    var SeriesColor: ColorRgba? = null
    var ValueFormatter: System.Func2<Int, String>? = null
    var HighlightChanged: System.Action1<Int>? = null
    var Legend: Boolean = true
    var OnSelect: System.Action1<Int>? = null
    protected override val Tag: ElementTag
        get() = ElementTag.Div

    var Crosshair: ChartCrosshair = ChartCrosshair()
    var Tooltip: ChartTooltip? = ChartTooltip()
    var HighlightedIndex: Int = -1
        internal set

    internal val GuideCount: Int
        get() = guideCount()

    val HighlightedId: String?
        get() = highlightedId()

    internal fun Highlight(index: Int, e: RoutedEvent?) = highlight(index, e)

    private fun highlightedId(): String? =
        if (HighlightedIndex < 0) null else Crosshair.Id?.invoke(HighlightedIndex) ?: Labels[HighlightedIndex]

    private var _barRows: Array<NodeId> = emptyArray()
    private var _legends: Array<NodeId> = emptyArray()
    private var _keys: Array<NodeId> = emptyArray()
    private var _grouped: Array<Array<NodeId>> = emptyArray()
    private var _minimum = 0f
    private var _maximum = 0f
    private var _plot = NodeId.None
    private var _legend = NodeId.None
    private var _swatch = NodeId.None
    private var _legendLabel = NodeId.None
    private var _columns: Array<NodeId> = emptyArray()
    private var _bars: Array<NodeId> = emptyArray()
    private var _names: Array<NodeId> = emptyArray()
    private var _values: Array<NodeId> = emptyArray()
    private var _vertical = NodeId.None
    private var _horizontal = NodeId.None
    private var _tip = NodeId.None
    private var _dots: Array<NodeId> = emptyArray()
    private lateinit var _markers: ConditionalSlot
    private var _xmin = 0f
    private var _xmax = 0f
    private var _ymin = 0f
    private var _ymax = 0f
    private var _triggerText: String? = null
    private var _tipIndicator = NodeId.None
    private var _tipText = NodeId.None
    private lateinit var _tooltipContent: ConditionalSlot
    private var _target = -1
    private var _timer = 0.0
    private var _x = 0f
    private var _y = 0f
    private var _lastX = 0f
    private var _lastY = 0f
    private var _fromX = 0f
    private var _fromY = 0f
    private var _elapsed = 0.0
    private var _pointing = false

    internal fun PrepareScales() {
        val guide = Crosshair
        val xs = (0 until Values.size).map { i -> guide.X?.invoke(i) ?: i.toFloat() }.toFloatArray()
        if (xs.any { v -> !(v).isFinite() }) throw System.ArgumentException("X values must be finite.")
        _xmin = xs.minOrNull() ?: 0f
        _xmax = xs.maxOrNull() ?: 0f
        _ymin = _minimum
        _ymax = _maximum
        if (guide.Y == null) return
        _ymax = 0f
        _ymin = _ymax
        for (i in 0 until Values.size) {
            for (k in 0 until GuideCount) {
                val y = guide.Y!!.invoke(i, k)
                if (!(y).isFinite()) throw System.ArgumentException("Y values must be finite.")
                _ymin = Math.Min(_ymin, y)
                _ymax = Math.Max(_ymax, y)
            }
        }
    }

    private fun markers(ctx: ClrRef<ComponentMountContext>, parent: NodeId, before: NodeId, d: ClrRef<DisposableBag>) {
        for (j in 0 until _dots.size) {
            _dots[j] = ctx.value.CreateElement(ElementTag.Div, PartId(if (j == 0) "point" else "point-${j}"))
            val node = _dots[j]
            ctx.value.AttachChild(parent, node, before)
            Interop.Position(HostArena, node, PositionType.Absolute)
            HostArena.SetBoundaries(node, NodeBoundaryFlags.IgnoreHitTest)
        }
    }

    internal fun CreateCursor(ctx: ClrRef<ComponentMountContext>, d: ClrRef<DisposableBag>) {
        Interop.Position(HostArena, _plot, PositionType.Relative)
        _vertical = CreateChild(ctx, _plot, PartId("vertical"))
        _horizontal = CreateChild(ctx, _plot, PartId("horizontal"))
        _dots = emptyArray<NodeId>()
        _markers = NewBranch(_plot, d)
        _tip = CreateChild(ctx, _plot, PartId("tip"))
        val indicator = MountPartIcon(ctx, _tip, d, "tip-indicator", LucideDot.Data, 12f)
        indicator.StrokeWidth = 12f
        _tipIndicator = indicator.RootNode
        _tipText = ctx.value.CreateText(_tip, "", PartId("tip-text"))
        _tooltipContent = NewBranch(_tip, d)
        for (n in arrayOf<NodeId>(_vertical, _horizontal, _tip)) {
            Interop.Position(HostArena, n, PositionType.Absolute)
            HostArena.SetBoundaries(n, NodeBoundaryFlags.IgnoreHitTest)
        }
        HostArena.AddEventListener(_tip, EventKind.PointerEnter, { e -> _timer = 0.0 })
        HostArena.AddEventListener(_tip, EventKind.PointerLeave, { e -> Highlight(-1, e) })
        _timer = 0.0
        _target = -1
        HighlightedIndex = _target
    }

    protected override fun OnMounted() {
        super.OnMounted()
        WatchAnimationFrames({ ms ->
            if (_timer > 0.0) {
                _timer -= ms
                if (_timer <= 0.0) applyHighlight()
            }
            if (_elapsed < Crosshair.Duration) {
                _elapsed += ms
                DrawCursor(CurrentTheme)
            }
        }) {
            _timer > 0.0 || _elapsed < Crosshair.Duration
        }
    }

    private fun highlight(indexInput: Int, e: RoutedEvent?) {
        var index = indexInput
        if (!Cursor || Disabled) return
        _pointing =
            (((((e?.Kind == EventKind.PointerMove || e?.Kind == EventKind.PointerEnter) ||
                e?.Kind == EventKind.PointerDown) || e?.Kind == EventKind.PointerUp) || e?.Kind == EventKind.Click) ||
                e?.Kind == EventKind.DoubleClick)
        if (index != _target) _triggerText = null
        val rules = (Crosshair.Tooltip ?: Tooltip)
        if (index >= 0 && e != null && (rules != null && rules.HasRules == true)) {
            var series = -1
            for (k in 0 until SeriesCount) {
                if ((if (Config.size > 0) _grouped[index][k] else _bars[index]) == e.Target) series = k
            }
            if (rules.Handles(e.Kind))
                _triggerText =
                    rules.Match(
                        e.Kind,
                        index,
                        series,
                        if (series >= 0 && Config.size != 0) Config[series].Key else "",
                        HostArena.GetDebugName(e.Target),
                    )
        }
        if (index >= 0 && e != null && _pointing) {
            val plot = OverlayPositioner.ComputeNodeViewportRect(HostArena, _plot)
            _x = e.PointerX - plot.X
            _y = e.PointerY - plot.Y
        }
        if (index >= 0 && _pointing && Crosshair.HideWhenFarFromPointer) {
            val scale = verticalScale()
            var near = false
            var k = 0
            while (k < GuideCount && !near) {
                near =
                    Math.Abs(scale.Map(Crosshair.Y?.invoke(index, k) ?: Datum(index, k)) - _y) <=
                        Crosshair.HideWhenFarFromPointerDistance
                k++
            }
            if (!near) index = -1
        }
        if (_target != index || e?.Kind == EventKind.PointerLeave) {
            _target = index
            val tooltip = Crosshair.Tooltip ?: Tooltip
            _timer = if (index < 0) (tooltip?.HideDelay ?: 0).toDouble() else (tooltip?.ShowDelay ?: 0).toDouble()
        }
        if (_timer <= 0.0) applyHighlight()
    }

    private fun applyHighlight() {
        val changed = HighlightedIndex != _target
        if (changed) {
            _fromX = _lastX
            _fromY = _lastY
            _elapsed = if (HighlightedIndex < 0 || _target < 0) Crosshair.Duration.toDouble() else 0.0
        }
        HighlightedIndex = _target
        DrawCursor(CurrentTheme)
        if (changed) HighlightChanged?.invoke(HighlightedIndex)
    }

    private fun locate(node: NodeId, left: Float, top: Float) {
        var layout by byref(LayoutStyleTable.Edit(HostArena, node))
        layout.InsetLeft = LayoutLength.Px(left)
        layout.InsetTop = LayoutLength.Px(top)
        layout.SetZIndex(2)
        HostArena.MarkDirty(node, DirtyFlags.Layout)
    }

    private fun verticalScale(): shadcn.ChartScale {
        val offset = if (ShowValues) 20 else 0
        return shadcn.ChartScale(
            _ymin,
            if (_ymax == _ymin) _ymin + 1f else _ymax,
            Height + offset,
            offset.toFloat(),
            Crosshair.ScaleY,
        )
    }

    internal fun DrawCursor(theme: ShadTheme) {
        val guide = Crosshair
        val tip = guide.Tooltip ?: Tooltip
        var i = if (guide.ForceShowAt >= 0) guide.ForceShowAt else HighlightedIndex
        if (guide.SkipRangeCheck && i >= Values.size) i = Values.size - 1
        val visible = Cursor && i.toUInt() < Values.size.toUInt() && Values[i] >= guide.VisibilityThreshold
        ShowNode(_vertical, visible)
        ShowNode(_horizontal, visible && guide.ShowHorizontalLine)
        for (dot in _dots) {
            ShowNode(dot, visible)
        }
        val showTooltip =
            visible && tip != null && (!tip.HasRules || _triggerText != null) && (tip.Trigger?.invoke(i) ?: true)
        ShowNode(_tip, showTooltip)
        if (!visible) return
        val color = guide.StrokeColor ?: theme.MutedForeground
        val radius = Math.Max(0f, guide.RadiusFor?.invoke(i) ?: guide.CircleRadius)
        val bounds = HostArena.GetBoxModel(_plot).BorderBox
        val width = bounds.Width
        val bar = HostArena.GetBoxModel(_bars[i]).BorderBox
        var cx = if (bar.Width > 0f) bar.X - bounds.X + bar.Width / 2f else (i + 0.5f) * width / Values.size
        val xScale = shadcn.ChartScale(_xmin, _xmax, 0f, width, guide.ScaleX)
        val yScale = verticalScale()
        if (guide.X != null || guide.ScaleX != null) cx = xScale.Map(guide.X?.invoke(i) ?: i.toFloat())
        fun pointY(k: Int): Float = yScale.Map(guide.Y?.invoke(i, k) ?: Datum(i, k))
        val nearest =
            if (_pointing && guide.SnapMode == shadcn.ChartSnapMode.XY)
                (0 until GuideCount).minBy { k -> Math.Abs(pointY(k) - _y) }
            else 0
        val cy = pointY(nearest)
        var x = if (_pointing && !guide.SnapToData) _x else cx
        var y = if (_pointing && !guide.SnapToData) _y else cy
        if (_elapsed < guide.Duration && guide.Duration > 0) {
            val amount = ((_elapsed / guide.Duration)).toFloat()
            x = _fromX + (x - _fromX) * amount
            y = _fromY + (y - _fromY) * amount
        }
        _lastX = x
        _lastY = y
        locate(_vertical, x, 0f)
        locate(_horizontal, 0f, y)
        val points = guide.Circles?.invoke(shadcn.ChartPoint(i, nearest, x, y, xScale, yScale))
        val count = points?.size ?: GuideCount
        if (_dots.size != count) {
            _dots = Array<NodeId>(count) { NodeId.None }
            _markers.Update(count, WowSlot { p0, p1, p2, p3 -> markers(p0, p1, p2, p3) })
        }
        for (j in 0 until _dots.size) {
            val k = j % GuideCount
            val spec = points?.get(j) ?: guide.GetCircles?.invoke(i, k)
            val r = Math.Max(0f, spec?.Radius ?: radius)
            val dot = _dots[j]
            val key = guide.ColorKeys.getOrNull(k)
            val mapped = if (key == null) -1 else System.Array.FindIndex(Config) { s -> s.Key == key }
            val ink =
                spec?.Color
                    ?: (guide.Color?.invoke(i, k)
                        ?: (if (Config.size == 0) color
                        else SeriesInk(if (mapped < 0) k % SeriesCount else mapped, theme)))
            val show =
                spec?.Hidden != true && (points != null || guide.SnapMode != shadcn.ChartSnapMode.XY || k == nearest)
            ShowNode(dot, show)
            if (!show) continue
            var mx = x
            if (k < Config.size && guide.X == null && guide.ScaleX == null) {
                val marker = HostArena.GetBoxModel(_grouped[i][k]).BorderBox
                mx = marker.X - bounds.X + marker.Width / 2f
            }
            locate(dot, (spec?.X ?: mx) - r, (spec?.Y ?: (y + pointY(k) - cy)) - r)
            StyleNode(dot) { s -> s.Width(r * 2f).Height(r * 2f).BorderRadius(r).Background(ink) }
        }
        StyleNode(_vertical) { s -> s.Width(guide.StrokeWidth).Height(Height).Background(color) }
        StyleNode(_horizontal) { s -> s.Width(width).Height(guide.StrokeWidth).Background(color) }
        if (_pointing) guide.OnCrosshairMove?.invoke(i, x, y)
        if (tip == null || !showTooltip) return
        HostArena.SetBoundaries(_tip, if (tip.AllowHover) NodeBoundaryFlags.None else NodeBoundaryFlags.IgnoreHitTest)
        val px = if (tip.FollowCursor && _pointing) _x else x
        val py = if (tip.FollowCursor && _pointing) _y else y
        locate(
            _tip,
            Math.Clamp(
                px + tip.HorizontalShift - (if (tip.HorizontalPlacement == shadcn.Side.Left) 132f else 0f),
                0f,
                Math.Max(0f, width - 132f),
            ),
            Math.Clamp(
                py + tip.VerticalShift - (if (tip.VerticalPlacement == shadcn.Side.Top) 48f else 0f),
                0f,
                Math.Max(0f, Height - 36f),
            ),
        )
        val slot = GetSlot("tooltip-${i}") ?: GetSlot("tooltip")
        _tooltipContent.Update(i, slot)
        val label = if (tip.HideLabel) "" else (tip.LabelFormatter?.invoke(Labels[i]) ?: Labels[i]) + "  "
        val item =
            (if (tip.HasRules) _triggerText else null)
                ?: (tip.Content?.invoke(i)
                    ?: (guide.Template?.invoke(i)
                        ?: (tip.RenderItem?.invoke(i, guide.Y?.invoke(i, nearest) ?: Datum(i, nearest))
                            ?: (ValueFormatter?.invoke(i)
                                ?: (if (Config.size == 0) Interop.Format(Values[i], "0.##")
                                else
                                    Config.joinToString("  ") { s ->
                                        "${s.Label} ${Interop.Format(s.Values[i], "0.##")}"
                                    })))))
        ShowNode(_tipIndicator, slot == null && !tip.HideIndicator && tip.Indicator == null)
        ShowNode(_tipText, slot == null)
        HostArena.SetText(
            _tipText,
            (if (tip.HideIndicator || tip.Indicator == null) "" else tip.Indicator + "  ") + label + item,
        )
        StyleNode(_tip) { s ->
            s.FlexRow()
                .AlignCenter()
                .Gap(4f)
                .Width(132f)
                .Padding(8f)
                .Background(theme.Popover)
                .Border(1f, theme.Border)
                .Color(theme.PopoverForeground)
                .FontSize(13f)
                .BorderRadius(theme.controlRadius)
                .BoxShadow(DefaultShadow)
        }
    }

    private fun guideCount(): Int = if (Crosshair.Y != null && Crosshair.YCount > 0) Crosshair.YCount else SeriesCount

    internal fun ProjectY(value: Float): Float =
        if (_maximum == _minimum) Height else Height * (1f - (value - _minimum) / (_maximum - _minimum))

    internal fun SeriesInk(series: Int, theme: ShadTheme): ColorRgba =
        if (Config.size == 0) SeriesColor ?: theme.Primary
        else
            (if (theme.IsDark) Config[series].DarkColor else null)
                ?: (Config[series].Color
                    ?: (when {
                        (series % 5) == 1 -> theme.Charts.Chart2
                        (series % 5) == 2 -> theme.Charts.Chart3
                        (series % 5) == 3 -> theme.Charts.Chart4
                        (series % 5) == 4 -> theme.Charts.Chart5
                        else -> theme.Charts.Chart1
                    }))

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        if (Config.size > 0) {
            if (Config.any { s -> s.Values.size != Labels.size })
                throw System.ArgumentException("Each series needs a value per label.")
            Values = Config[0].Values
        }
        if (Values.size != Labels.size) throw System.ArgumentException("One value per label is required.")
        _plot = CreateChild(ctx, root, PartId("plot"))
        MountSlot(ctx, _plot, d)
        _legend = CreateChild(ctx, root, LegendProps.Attributes.Id ?: PartId("legend"))
        LegendProps.Attributes.Attach(HostArena, _legend, d)
        if (LegendProps.Top) HostArena.MoveBefore(root, _legend, _plot)
        _legends = Array<NodeId>(Config.size) { NodeId.None }
        _keys = Array<NodeId>(Config.size) { NodeId.None }
        _barRows = Array<NodeId>(Labels.size) { NodeId.None }
        _grouped = Array(Labels.size) { Array(Config.size) { NodeId.None } }
        if (!MountSlot("legend", ctx, _legend, d) && Config.size > 0) {
            for (k in 0 until Config.size) {
                val series = k
                val name =
                    if (LegendProps.NameKey == null) PartId("legend-row-${k}")
                    else "${LegendProps.NameKey}-${Config[k].Key}"
                val row =
                    CreateChild(
                        ctx,
                        _legend,
                        name,
                        if (LegendProps.OnSelect == null) ElementTag.Div else ElementTag.Button,
                    )
                if (LegendProps.OnSelect != null) activate(row) { LegendProps.OnSelect!!.invoke(series) }
                StyleNode(row) { s -> s.FlexRow().AlignCenter().Gap(4f) }
                _keys[k] = CreateChild(ctx, row, PartId("legend-key-${k}"))
                if (!LegendProps.HideIcon) MountSlot("legend-icon-${k}", ctx, _keys[k], d)
                _legends[k] =
                    MountPart(
                        ctx,
                        row,
                        d,
                        if (HasSlot("legend-item-${k}")) "legend-item-${k}" else "legend-label-${k}",
                        Config[k].Label,
                        PartId("legend-text-${k}"),
                    )
            }
        } else if (!HasSlot("legend")) {
            _swatch = CreateChild(ctx, _legend, PartId("swatch"))
            _legendLabel = MountPart(ctx, _legend, d, "legend-item", "", PartId("series"))
        }
        _columns = Array<NodeId>(Labels.size) { NodeId.None }
        _names = Array<NodeId>(Labels.size) { NodeId.None }
        _values = Array<NodeId>(Labels.size) { NodeId.None }
        _bars = Array<NodeId>(Labels.size) { NodeId.None }
        for (i in 0 until _columns.size) {
            val index = i
            _columns[i] = CreateAction(ctx, _plot, "column-${i}", "") { OnSelect?.invoke(index) }
            val column = _columns[i]
            HostArena.AddEventListener(column, EventKind.PointerEnter, { e -> Highlight(index, e) })
            HostArena.AddEventListener(column, EventKind.PointerMove, { e -> Highlight(index, e) })
            HostArena.AddEventListener(column, EventKind.PointerLeave, { e -> Highlight(-1, e) })
            HostArena.AddEventListener(column, EventKind.Focus, { e -> Highlight(index, e) })
            val tooltip = (Crosshair.Tooltip ?: Tooltip)
            if ((tooltip != null && tooltip.HasRules == true)) {
                for (kind in tooltip.Events) {
                    if (
                        ((((kind == EventKind.PointerEnter || kind == EventKind.PointerMove) ||
                            kind == EventKind.PointerLeave) || kind == EventKind.Focus) || kind == EventKind.Blur)
                    )
                        continue
                    HostArena.AddEventListener(column, kind, { e -> Highlight(index, e) })
                }
            }
            HostArena.AddEventListener(column, EventKind.Blur, { e -> Highlight(-1, null) })
            _values[i] = ctx.value.CreateText(column)
            if (Config.size == 0) _bars[i] = CreateChild(ctx, column, PartId("bar-${i}"))
            else {
                _barRows[i] = CreateChild(ctx, column, PartId("bars-${i}"))
                val row = _barRows[i]
                for (k in 0 until Config.size) {
                    _grouped[i][k] = CreateChild(ctx, row, PartId("bar-${i}-${k}"))
                }
                _bars[i] = _grouped[i][0]
            }
            _names[i] = ctx.value.CreateText(column)
        }
        CreateCursor(ctx, d)
    }

    protected override fun Update(theme: ShadTheme) {
        if (Values.size != _columns.size || Labels.size != Values.size || Values.any { v -> !(v).isFinite() })
            throw System.ArgumentException("Use finite values. Rebuild the chart when the label count changes.")
        if (
            Config.size != _keys.size ||
                Config.any { s -> s.Values.size != Labels.size || s.Values.any { v -> !(v).isFinite() } }
        )
            throw System.ArgumentException("Rebuild when changing the number of series. Values must be finite.")
        if (Config.size > 0) Values = Config[0].Values
        val values = if (Config.size == 0) Values else Config.flatMap { it.Values.toList() }.toFloatArray()
        _maximum = Math.Max(0f, values.maxOrNull() ?: 0f)
        _minimum = Math.Min(0f, values.minOrNull() ?: 0f)
        PrepareScales()
        val color = SeriesColor ?: theme.Primary
        region(RootNode, theme, 56f)
        StyleNode(_plot) { s -> s.FlexRow().Height(Height + 24f + (if (ShowValues) 20f else 0f)) }
        ShowNode(_legend, Legend && (Config.size > 0 || Series != null || HasSlot("legend") || HasSlot("legend-item")))
        StyleNode(_legend) { s ->
            (if (LegendProps.Vertical) s.FlexColumn() else s.FlexRow())
                .Gap(LegendProps.Gap)
                .AlignCenter()
                .JustifyCenter()
                .FontSize(12f)
            LegendProps.Attributes.Customize(s)
        }
        for (k in 0 until _keys.size) {
            if (_keys[k].IsNone) continue
            ShowNode(_keys[k], !HasSlot("legend-item-${k}"))
            if (!LegendProps.HideIcon && HasSlot("legend-icon-${k}"))
                StyleNode(_keys[k]) { s -> s.Width(12f).Height(12f).Color(SeriesInk(k, theme)) }
            else StyleNode(_keys[k]) { s -> s.Width(8f).Height(8f).Background(SeriesInk(k, theme)).BorderRadius(2f) }
            SetPartText(_legends[k], LegendProps.FormatLabel?.invoke(Config[k].Label) ?: Config[k].Label)
        }
        if (!_swatch.IsNone) ShowNode(_swatch, !LegendProps.HideIcon)
        if (!_swatch.IsNone) StyleNode(_swatch) { s -> s.Width(8f).Height(8f).Background(color).BorderRadius(2f) }
        SetPartText(_legendLabel, if (Series != null) LegendProps.FormatLabel?.invoke(Series!!) ?: Series else null)
        for (i in 0 until _columns.size) {
            val col = _columns[i]
            ApplyControlState(col, SemanticsRole.Button, Labels[i], null, Values[i].toString())
            StyleNode(col) { s ->
                s.FlexColumn().Gap(4f).FlexGrow(1f).Width(0f).AlignCenter().BorderRadius(theme.controlRadius)
                s.Declaration.JustifyContent = Optional<UByte>(true, 2u)
                if (_columns.size > 1 && !ShowValues)
                    s.Declaration.AlignItems =
                        Optional<UByte>(true, ((if (i == 0) 1 else if (i == _columns.size - 1) 3 else 2)).toUByte())
                if (Cursor && IsNodeHovered(col)) s.Background(theme.Muted)
                focusRing(s, theme, col)
            }
            HostArena.SetText(_values[i], ValueFormatter?.invoke(i) ?: Interop.Format(Values[i], "0.##"))
            ShowNode(_values[i], ShowValues)
            HostArena.SetText(_names[i], Labels[i])
            ShowNode(_names[i], true)
            StyleNode(_names[i]) { s ->
                s.FlexRow()
                    .AlignCenter()
                    .JustifyCenter()
                    .Width(CssLength.Percent(71f))
                    .Height(20f)
                    .FontSize(12f)
                    .Color(theme.MutedForeground)
            }
            textStyle(_values[i], theme.Foreground, 12f, 500)
            if (Config.size == 0)
                StyleNode(_bars[i]) { s ->
                    s.Width(CssLength.Percent(71f)).BorderRadius(2f).Background(color)
                    BarGeometry(s, Values[i])
                }
            else {
                StyleNode(_barRows[i]) { s ->
                    s.FlexRow().Gap(3f).Width(CssLength.Percent(78f)).Height(Height)
                    s.Declaration.AlignItems = Optional<UByte>(true, 3u)
                }
                for (k in 0 until Config.size) {
                    StyleNode(_grouped[i][k]) { s ->
                        s.Width(0f).FlexGrow(1f).BorderRadius(2f).Background(SeriesInk(k, theme))
                        BarGeometry(s, Datum(i, k))
                        Config[k].Style?.invoke(i, s)
                    }
                }
            }
        }
        DrawCursor(theme)
    }

    internal fun BarGeometry(style: InlineStyleBuilder, value: Float) {
        val zero = ProjectY(0f)
        val end = ProjectY(value)
        style.Height(Math.Abs(zero - end))
        style.Declaration.Margin =
            Optional<EdgeInsets>(true, EdgeInsets(0f, 0f, Math.Max(0f, Height - Math.Max(zero, end)), 0f))
    }

    internal fun Datum(i: Int, series: Int): Float = if (Config.size == 0) Values[i] else Config[series].Values[i]
}

class ChartSeries {
    var Key: String = ""
    var Label: String = ""
    var Values: FloatArray = floatArrayOf()
    var Color: ColorRgba? = null
    var DarkColor: ColorRgba? = null
    var Style: System.Action2<Int, InlineStyleBuilder>? = null
}

class ChartLegend {
    var NameKey: String? = null
    val Attributes: PartAttributes = PartAttributes()
    var OnSelect: System.Action1<Int>? = null
    var HideIcon: Boolean = false
    var Top: Boolean = false
    var Vertical: Boolean = false
    var Gap: Float = 6f
    var FormatLabel: System.Func2<String, String>? = null
}
