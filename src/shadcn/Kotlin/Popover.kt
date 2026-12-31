package shadcn

import System.Globalization.CultureInfo
import System.Globalization.NumberStyles
import System.Math
import WowUI.Controls.OverlayKind
import WowUI.Core.*
import WowUI.Layout.JustifyContent
import WowUI.Lucide.Icons.LucideX
import WowUI.Style.CssTextAlign
import WowUI.Style.Optional
import kotlin.clr.ClrRef
import kotlin.clr.byref

private class Snap(val key: String, val size: Float)

open class Popover : Popup() {
    var Title: String? = null
    var Description: String? = null
    var Content: String? = null
    var Footer: String? = null
    var ShowCloseButton: Boolean = true
    var CloseLabel: String? = null
    protected override val PopupHeight: Float
        get() {
            if (Height > 0f) return Height
            val header = Title != null || HasSlot("title") || IsDialog && ShowCloseButton
            val description = Description != null || HasSlot("description")
            val footer = Footer != null || HasSlot("footer")
            val gap = if (IsDialog) 12f else 8f
            var result = if (IsDialog) 32f else 20f
            if (header) result += 20f + gap
            if (description) result += 20f + gap
            result +=
                when {
                    HasSlot("content") || HasSlot() -> 32f
                    Content != null -> 20f
                    else -> -gap
                }
            if (footer) result += 36f + gap
            if (this is AlertDialog && !footer) {
                val button = CurrentTheme.metrics.heights.normal
                result += 39f + button
                if (Viewport.Width < 640f && ShowCancel) result += button + 8f
            }
            if (this is Drawer) result += 15f
            return maxOf(40f, result)
        }

    private var _title = NodeId.None
    private var _description = NodeId.None
    private var _content = NodeId.None
    private var _footer = NodeId.None
    private var _close = NodeId.None

    protected override fun BuildPanel(ctx: ClrRef<ComponentMountContext>, panel: NodeId, d: ClrRef<DisposableBag>) {
        val header = CreateChild(ctx, panel, PartId("header"))
        _close = NodeId.None
        _title = MountPart(ctx, header, d, "title", Title, PartId("title"))
        if (
            ShowCloseButton && (IsDialog || Kind == OverlayKind.Toast) || (this is shadcn.Toast && this.Message != null)
        ) {
            _close = CreateIconAction(ctx, header, d, "close", LucideX.Data, { Close() }, "close-icon")
            if ((this is shadcn.Toast && this.CloseOnLeft == true) && !_title.IsNone)
                HostArena.MoveBefore(header, _close, _title)
        }
        if (_close.IsNone && _title.IsNone) ShowNode(header, false)
        StyleNode(header) { s -> s.FlexRow().AlignCenter().Gap(8f) }
        _description =
            MountPart(
                ctx,
                panel,
                d,
                "description",
                Description ?: (if ((this is shadcn.Toast && this.Message != null)) "" else null),
                PartId("description"),
            )
        _content = MountPart(ctx, panel, d, "content", Content, PartId("content"), true)
        _footer = MountPart(ctx, panel, d, "footer", Footer, PartId("footer"))
    }

    protected override fun DrawPanel(t: ShadTheme) {
        super.DrawPanel(t)
        SetPartText(_title, Title)
        SetPartText(_description, Description)
        SetPartText(_content, Content)
        SetPartText(_footer, Footer)
        if (this is shadcn.Toast) {
            if (!_description.IsNone) ShowNode(_description, Description != null || HasSlot("description"))
            if (!_close.IsNone) ShowNode(_close, ShowCloseButton)
        }
        val centered = Viewport.Width < 640f && (this is shadcn.Dialog || this is shadcn.Drawer)
        if (!_title.IsNone)
            StyleNode(_title) { s ->
                s.FlexGrow(1f).FontSize(if (IsDialog) 16f else 14f).FontWeight(600)
                if (centered) {
                    s.FlexRow().AlignCenter().JustifyCenter()
                    s.Declaration.TextAlign = Optional<CssTextAlign>(true, CssTextAlign.Center)
                }
                val toast = this as? shadcn.Toast
                if (toast != null) {
                    toast.TitleStyle?.invoke(s)
                    toast.Message?.TitleStyle?.invoke(s)
                }
            }
        if (!_description.IsNone)
            StyleNode(_description) { s ->
                s.FontSize(14f).Color(t.MutedForeground)
                val toast = this as? shadcn.Toast
                if (toast != null) {
                    toast.DescriptionStyle?.invoke(s)
                    toast.Message?.DescriptionStyle?.invoke(s)
                }
                if (centered) {
                    s.FlexRow().AlignCenter().JustifyCenter()
                    s.Declaration.TextAlign = Optional<CssTextAlign>(true, CssTextAlign.Center)
                }
            }
        if (!_close.IsNone) {
            ApplyControlState(_close, SemanticsRole.Button, CloseLabel ?: local("关闭", "Close"))
            StyleNode(_close) { s ->
                s.FlexRow().Width(20f).Height(20f).AlignCenter().JustifyCenter().FontSize(17f).Color(t.MutedForeground)
                focusRing(s, t, _close)
            }
        }
        if (!_footer.IsNone) StyleNode(_footer) { s -> s.FlexRow().AlignCenter().Gap(8f) }
    }

    private fun initializeDefaults() {
        Width = 288f
        Height = 0f
    }

    init {
        initializeDefaults()
    }
}

open class Dialog : Popover() {
    protected override val Kind: OverlayKind
        get() = OverlayKind.Modal

    private fun dialogDefaults() {
        Width = 480f
        Height = 0f
        Modal = true
    }

    init {
        dialogDefaults()
    }
}

class AlertDialog : Dialog() {
    var ConfirmLabel: String? = null
    var CancelLabel: String? = null
    var OnConfirm: System.Action? = null
    var OnCancel: System.Action? = null
    var ShowCancel: Boolean = true
    var Anchored: Boolean = false
    protected override val Kind: OverlayKind
        get() = if (Anchored) OverlayKind.Popover else OverlayKind.Modal

    private var _confirm = NodeId.None
    private var _cancel = NodeId.None
    private var _actions = NodeId.None

    internal fun FocusCancel() {
        if (ShowCancel && !_cancel.IsNone && HostArena.IsAlive(_cancel)) {
            Window?.Focus?.Focus(_cancel, FocusOrigin.Keyboard)
            actionStyle(_cancel, false, true)
            actionStyle(_confirm, true)
        }
    }

    protected override fun BuildPanel(ctx: ClrRef<ComponentMountContext>, panel: NodeId, d: ClrRef<DisposableBag>) {
        super.BuildPanel(ctx, panel, d)
        if (HasSlot("footer") || Footer != null) return
        _actions = CreateChild(ctx, panel, PartId("actions"))
        val row = _actions
        val stack = Viewport.Width < 640f
        _cancel =
            CreateAction(
                ctx,
                row,
                "cancel",
                "",
                {
                    Close()
                    OnCancel?.invoke()
                },
            )
        _confirm =
            CreateAction(
                ctx,
                row,
                "confirm",
                "",
                {
                    Close()
                    OnConfirm?.invoke()
                },
            )
        if (stack) HostArena.MoveBefore(row, _confirm, _cancel)
        MountSlot("confirm-label", ctx, _confirm, d)
        MountSlot("cancel-label", ctx, _cancel, d)
    }

    protected override fun DrawPanel(t: ShadTheme) {
        super.DrawPanel(t)
        if (_cancel.IsNone) return
        StyleNode(_actions) { s ->
            if (Viewport.Width < 640f) s.FlexColumn()
            else {
                s.FlexRow().AlignCenter()
                s.Declaration.JustifyContent = Optional<UByte>(true, 2u)
            }
            s.Gap(if (Viewport.Width < 640f) 16f else 8f).Padding(16f).BorderColor(t.Border)
            s.Declaration.Margin =
                Optional<EdgeInsets>(true, EdgeInsets(6f, (-16).toFloat(), (-16).toFloat(), (-16).toFloat()))
            s.Declaration.Border = Optional<EdgeInsets>(true, EdgeInsets(1f, 0f, 0f, 0f))
            if (t.Style == shadcn.ShadStyle.Nova) s.Background(t.Muted.WithAlpha(0.5f))
        }
        if (!HasSlot("cancel-label")) HostArena.SetText(_cancel, CancelLabel ?: local("取消", "Cancel"))
        if (!HasSlot("confirm-label")) HostArena.SetText(_confirm, ConfirmLabel ?: local("确认", "Confirm"))
        ShowNode(_cancel, ShowCancel)
        actionStyle(_cancel, false, true)
        actionStyle(_confirm, true)
    }

    private fun initializeDefaults() {
        DismissOnOutside = false
        ShowCloseButton = false
        Width = 320f
    }

    init {
        initializeDefaults()
    }
}

open class Sheet : Popover() {
    protected override val PopupWidth: Float
        get() = Math.Min(Width, Viewport.Width * 0.75f)

    protected override val Kind: OverlayKind
        get() = OverlayKind.Drawer

    private fun sheetDefaults() {
        Side = shadcn.Side.Right
        Width = 384f
        Height = 280f
        Modal = true
    }

    init {
        sheetDefaults()
    }
}

class Drawer : Sheet() {
    var SnapPoints: FloatArray = floatArrayOf()
    var SnapLengths: Array<String> = emptyArray()
    var ActiveSnapLength: String? = null
    var SnapLengthChanged: System.Action1<String>? = null
    var RootFontSize: Float = 16f

    var SnapPoint: Float = 1f
    var SnapPointChanged: System.Action1<Float>? = null
    var SnapToSequentialPoints: Boolean = false
    internal val Extent: Float
        get() = extent()

    private fun points(): List<Snap> {
        val extent = Extent
        val result = mutableListOf<Snap>()
        for (key in SnapLengths.toList() + SnapPoints.map { Interop.Token(it) }) {
            val size = minOf(extent, ResolveSnapLength(key, extent))
            if (size.isFinite() && result.none { Math.Abs(it.size - size) <= 1f }) result.add(Snap(key, size))
        }
        return result.sortedBy { it.size }
    }

    private fun currentSize(): Float {
        val size = ResolveSnapLength(ActiveSnapLength ?: Interop.Token(SnapPoint), Extent)
        return if (size.isFinite()) minOf(Extent, size) else Extent
    }

    private var _full = LayoutRect(0f, 0f, 0f, 0f)
    private var _grip = NodeId.None

    fun ResolveSnapLength(length: String, viewport: Float): Float {
        val token = length.trim()
        val rem = token.endsWith("rem", ignoreCase = true)
        val px = token.endsWith("px", ignoreCase = true)
        val number =
            if (rem) token.substring(0, token.length - 3) else if (px) token.substring(0, token.length - 2) else token
        var value: Float = 0f
        if (
            !System.Single.TryParse(number, NumberStyles.Float, CultureInfo.InvariantCulture, byref(value)) ||
                value < 0f ||
                !(value).isFinite()
        )
            return System.Single.NaN
        value *= if (rem) RootFontSize else if (px || value > 1f) 1f else viewport
        return if ((value).isFinite() && value >= 0f) System.MathF.Round(value, System.MidpointRounding.AwayFromZero)
        else System.Single.NaN
    }

    protected override fun AdjustBounds(bounds: LayoutRect): LayoutRect {
        _full = bounds
        if (points().size == 0) return bounds
        val size = currentSize()
        return when {
            Side == shadcn.Side.Left -> LayoutRect(0f, 0f, size, bounds.Height)
            Side == shadcn.Side.Right -> LayoutRect(Extent - size, 0f, size, bounds.Height)
            Side == shadcn.Side.Top -> LayoutRect(0f, 0f, bounds.Width, size)
            else -> LayoutRect(0f, Extent - size, bounds.Width, size)
        }
    }

    protected override fun DrawPanel(t: ShadTheme) {
        super.DrawPanel(t)
        StyleNode(_grip) { s ->
            s.Width(100f).Height(if (t.Style == shadcn.ShadStyle.Maia) 6f else 4f).Background(t.Muted).BorderRadius(4f)
        }
        if (Entry != null && points().size != 0) {
            Window?.Overlays?.SetOverlayRect(Entry!!, AdjustBounds(_full))
            HostArena.MarkDirty(Entry!!.ContentNode, DirtyFlags.Layout)
        }
    }

    protected override fun BuildPanel(ctx: ClrRef<ComponentMountContext>, panel: NodeId, d: ClrRef<DisposableBag>) {
        val handle = CreateChild(ctx, panel, PartId("handle"))
        // Keep a full-width drag target separate from the small visual indicator.
        StyleNode(handle) { s -> s.FlexColumn().AlignCenter().Height(8f) }
        _grip = CreateChild(ctx, handle, PartId("grip"))
        HostArena.SetBoundaries(_grip, NodeBoundaryFlags.IgnoreHitTest)
        var start = 0f
        fun position(e: RoutedEvent): Float =
            when {
                Side == shadcn.Side.Left -> -e.PointerX
                Side == shadcn.Side.Right -> e.PointerX
                Side == shadcn.Side.Top -> -e.PointerY
                else -> e.PointerY
            }
        HostArena.AddEventListener(
            handle,
            EventKind.PointerDown,
            { e ->
                start = position(e)
                HostArena.SetPointerCapture(handle, e.PointerId)
            },
        )
        HostArena.AddEventListener(
            handle,
            EventKind.PointerUp,
            handler@{ e ->
                if (!HostArena.ReleasePointerCapture(handle, e.PointerId)) return@handler
                val delta = position(e) - start
                val points = points()
                if (points.size == 0) {
                    if (delta > 48f) Close()
                    return@handler
                }
                val current = currentSize()
                if (delta > 48f && current <= points[0].size) {
                    Close()
                    return@handler
                }
                var nearest = points.minBy { p -> Math.Abs(p.size - (current - delta)) }
                if (SnapToSequentialPoints && Math.Abs(delta) > 16f) {
                    val index = points.indexOf(points.minBy { p -> Math.Abs(p.size - current) })
                    nearest = points[Math.Clamp(index - Math.Sign(delta), 0, points.size - 1)]
                }
                if (nearest.key == (ActiveSnapLength ?: Interop.Token(SnapPoint))) return@handler
                if (SnapLengths.size > 0 || ActiveSnapLength != null) ActiveSnapLength = nearest.key
                SnapLengthChanged?.invoke(nearest.key)
                var value: Float = 0f
                SnapPoint =
                    if (
                        System.Single.TryParse(
                            nearest.key,
                            NumberStyles.Float,
                            CultureInfo.InvariantCulture,
                            byref(value),
                        )
                    )
                        value
                    else nearest.size
                SnapPointChanged?.invoke(SnapPoint)
                OnParametersUpdated()
            },
        )
        super.BuildPanel(ctx, panel, d)
    }

    private fun extent(): Float =
        if ((Side == shadcn.Side.Left || Side == shadcn.Side.Right)) Viewport.Width else Viewport.Height

    private fun initializeDefaults() {
        Side = shadcn.Side.Bottom
        ShowCloseButton = false
        Height = 0f
    }

    init {
        initializeDefaults()
    }
}

class HoverCard : Popover() {
    protected override val Hover: Boolean
        get() = true

    private fun hoverCardDefaults() {
        Width = 256f
    }

    init {
        hoverCardDefaults()
    }
}

class TooltipSettings {
    var DelayDuration: Int = 0
    var SkipDelayDuration: Int = 300
    var DisableHoverableContent: Boolean = false
    var DisableClosingTrigger: Boolean = false
    var IgnoreNonKeyboardFocus: Boolean = false
    var Disabled: Boolean = false
    var Content: String? = null
    private var _lastClosed = 0L
    internal val Skip: Boolean
        get() = _lastClosed > 0 && System.Environment.TickCount64 - _lastClosed < SkipDelayDuration

    internal fun Remember() {
        _lastClosed = System.Environment.TickCount64
    }

    internal fun Apply(tooltip: Tooltip) {
        tooltip.Settings = this
        tooltip.OpenDelay = DelayDuration
        tooltip.DisableHoverableContent = DisableHoverableContent
        tooltip.DisableClosingTrigger = DisableClosingTrigger
        tooltip.IgnoreNonKeyboardFocus = IgnoreNonKeyboardFocus
        tooltip.Disabled = Disabled || tooltip.Disabled
        if (tooltip.Content.isNullOrEmpty()) tooltip.Content = Content
    }
}

class Tooltip : Popover() {
    internal var Settings: TooltipSettings? = null
    protected override val PopupWidth: Float
        get() = tooltipPopupWidth()

    protected override val Hover: Boolean
        get() = true

    protected override val Kind: OverlayKind
        get() = OverlayKind.Tooltip

    protected override fun DrawPanel(t: ShadTheme) {
        super.DrawPanel(t)
        StyleNode(Panel) { s ->
            s.FlexColumn()
                .FlexGrow(1f)
                .JustifyCenter()
                .AlignCenter()
                .Padding(2f, 8f)
                .FontSize(12f)
                .BorderRadius(t.controlRadius)
                .Background(t.Foreground)
                .Color(t.Background)
        }
    }

    private fun tooltipDefaults() {
        Width = 0f
        Height = 28f
        Offset = 12f
        Side = shadcn.Side.Top
    }

    private fun tooltipPopupWidth(): Float =
        if (Width > 0f) Width
        else (Math.Clamp(24 + (Content ?: "").map { c -> if (c.code < 128) 7 else 12 }.sum(), 48, 360)).toFloat()

    init {
        tooltipDefaults()
    }
}
