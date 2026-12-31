package shadcn

import System.Math
import WowUI.Controls.*
import WowUI.Core.*
import WowUI.Style.ColorRgba
import WowUI.Style.CssAtomRegistry
import WowUI.Style.CssLength
import WowUI.Style.Optional
import kotlin.clr.ClrRef

@kotlin.clr.ClrEnum
enum class Side(value: Int) {
    Left(0),
    Right(1),
    Top(2),
    Bottom(3),
}

@kotlin.clr.ClrEnum
enum class ToastPlacement(value: Int) {
    TopLeft(0),
    TopCenter(1),
    TopRight(2),
    BottomLeft(3),
    BottomCenter(4),
    BottomRight(5),
}

@kotlin.clr.ClrEnum
enum class ToastPriority(value: Int) {
    Foreground(0),
    Background(1),
}

abstract class Popup : ShadControl() {
    var Open: Boolean = false
    var OpenChanged: System.Action1<Boolean>? = null
    var Trigger: String = ""
    var Width: Float = 280f
    var Height: Float = 160f
    var DismissOnOutside: Boolean = true
    var Side: Side = shadcn.Side.Bottom
    var Entry: OverlayEntry? = null
        internal set

    protected open val Kind: OverlayKind
        get() = OverlayKind.Popover

    var Modal: Boolean = false
    var DismissOnEscape: Boolean = true
    var Scrollable: Boolean = true
    var Centered: Boolean = true
    var AutoFocusFirst: Boolean = true
    var MaxWidth: Float = Float.POSITIVE_INFINITY
    var Offset: Float = 4f
    var ViewportPadding: Float = 8f
    var AutoFlip: Boolean = true
    var AutoShift: Boolean = true
    var RestoreFocus: Boolean = true
    var BlockOutsideInput: Boolean = false
    var ZIndex: Int? = null
    var AnchorPlacement: OverlayPlacement? = null
    val ContentAttributes: PartAttributes = PartAttributes()
    var AutoSizeWidth: Boolean = false
    var AutoSizeHeight: Boolean = false
    var MatchAnchorWidth: Boolean = false
    var MinPopupWidth: Float = 0f
    var AllowAnchorPointerEvents: Boolean = false
    var AlignToAnchorOrigin: Boolean = false
    var InitialFocusNode: NodeId = NodeId.None
    var OnDismissing: System.Action2<OverlayEntry, OverlayDismissReason>? = null
    var OverlayClosed: System.Action2<OverlayEntry, OverlayDismissReason>? = null
    var ContentId: String? = null
    var ContentClass: String? = null
    var ContentAriaLabel: String? = null
    var OpenAutoFocus: System.Action? = null
    var CloseAutoFocus: System.Action? = null
    var OutsideClick: System.Action? = null

    var ContentStyle: System.Action1<InlineStyleBuilder>? = null

    var OnClosed: System.Action1<OverlayDismissReason>? = null
    var OpenComplete: System.Action1<Boolean>? = null
    var EscapeKeyDown: System.Action? = null
    var OpenDelay: Int = 0
    var CloseDelay: Int = 140
    var DisableHoverableContent: Boolean = false
    var IgnoreNonKeyboardFocus: Boolean = false
    var EnableTouch: Boolean = false
    var DisableClosingTrigger: Boolean = false
    var PressOpenDelay: Int = 500
    var AnchorNode: NodeId = NodeId.None
    protected val IsDialog: Boolean
        get() = (Kind == OverlayKind.Modal || Kind == OverlayKind.Drawer)

    protected open val ShowBackdrop: Boolean
        get() = Modal

    protected open val BackdropAlpha: UByte
        get() = 26u

    protected open val PopupWidth: Float
        get() = Width

    protected open val Placement: OverlayPlacement
        get() = placement()

    protected open val Hover: Boolean
        get() = false

    protected open val ContextOnly: Boolean
        get() = false

    protected open val Anchor: NodeId
        get() = anchor()

    protected open val PopupHeight: Float
        get() = Height

    protected open val Caption: String
        get() = Trigger

    protected open val ShowTrigger: Boolean
        get() = HasSlot("trigger") || HasSlot("trigger-label") || Caption.length != 0

    protected open val Inline: Boolean
        get() = false

    var UnmountOnHide: Boolean = true
    protected open val ClickOpens: Boolean
        get() = true

    protected override val Tag: ElementTag
        get() = tag()

    protected var Panel: NodeId = NodeId.None
        private set

    protected val Viewport: LayoutRect
        get() {
            val width = Window?.ViewportWidth ?: 800f
            val height = Window?.ViewportHeight ?: 600f
            var root = RootNode
            if (root.IsNone) return LayoutRect(0f, 0f, width, height)
            while (!HostArena.GetTopology(root).Parent.IsNone) root = HostArena.GetTopology(root).Parent
            val rect = HostArena.GetBoxModel(root).BorderBox
            return LayoutRect(
                0f,
                0f,
                if (rect.Width > 0f) rect.Width else width,
                if (rect.Height > 0f) rect.Height else height,
            )
        }

    protected abstract fun BuildPanel(ctx: ClrRef<ComponentMountContext>, panel: NodeId, d: ClrRef<DisposableBag>)

    private data class ContentEvent(
        val kind: EventKind,
        val handler: System.Action1<RoutedEvent>,
        val capture: Boolean,
    )

    private val _contentEvents = mutableListOf<ContentEvent>()
    private var _detaching = false
    private var _closingHover = false
    private var _transition = false
    private var _openingHover = false
    private var _pending = false
    private var _delay = 0.0
    private var _slotAnchor = NodeId.None
    private var _assigned: LayoutRect? = null
    private var _pointer: LayoutRect? = null
    private var _retained = NodeId.None

    fun OnContent(kind: EventKind, handler: System.Action1<RoutedEvent>, capture: Boolean = false) {
        _contentEvents.add(ContentEvent(kind, handler, capture))
    }

    protected override fun CustomizePart(node: NodeId, style: InlineStyleBuilder) {
        if (node != Panel) return
        ContentStyle?.invoke(style)
        ContentAttributes.Customize(style)
    }

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        _detaching = false
        _slotAnchor = NodeId.None
        _pointer = null
        _closingHover = false
        _openingHover = _closingHover
        _pending = _openingHover
        _retained = NodeId.None
        if (Inline) {
            Panel = root
            BuildPanel(ctx, root, d)
            return
        }
        if (!UnmountOnHide) {
            _retained = CreateChild(ctx, root, PartId("retained"))
            ShowNode(_retained, false)
            renderPanel(ctx, _retained, NodeId.None, d)
        }
        if (HasSlot("anchor")) {
            _slotAnchor = CreateChild(ctx, root, PartId("anchor"))
            MountSlot("anchor", ctx, _slotAnchor, d)
        }
        if (!MountSlot("trigger", ctx, root, d) && HasSlot("trigger-label")) MountSlot("trigger-label", ctx, root, d)
        if (ContextOnly) {
            HostArena.SetTabIndex(root, 0)
            HostArena.AddEventListener(
                root,
                EventKind.PointerDown,
                handler@{ e ->
                    if (Disabled || e.PointerButton != 0) return@handler
                    _pointer = LayoutRect(e.PointerX, e.PointerY, 1f, 1f)
                    scheduleOpen(PressOpenDelay)
                },
            )
            for (k in arrayOf<EventKind>(EventKind.PointerLeave, EventKind.PointerCancel, EventKind.PointerUp)) {
                HostArena.AddEventListener(root, k, { e -> _openingHover = false })
            }
            HostArena.AddEventListener(
                root,
                EventKind.ContextMenu,
                handler@{ e ->
                    if (Disabled) return@handler
                    ConsumeEvent(e)
                    _pointer = LayoutRect(e.PointerX, e.PointerY, 1f, 1f)
                    SetOpen(true)
                },
            )
            HostArena.AddEventListener(
                root,
                EventKind.KeyDown,
                handler@{ e ->
                    if (Disabled || Interop.Key(e.KeyCode) != VirtualKey.Enter) return@handler
                    _pointer = null
                    SetOpen(true)
                    ConsumeEvent(e)
                },
            )
        } else if (Hover) {
            HostArena.SetTabIndex(root, 0)
            HostArena.AddEventListener(
                root,
                EventKind.PointerEnter,
                { e -> scheduleOpen(if (this is shadcn.Tooltip && Settings?.Skip == true) 0 else OpenDelay) },
            )
            HostArena.AddEventListener(
                root,
                EventKind.Click,
                { e -> if (EnableTouch) SetOpen(!Open) else if (!DisableClosingTrigger) Close() },
            )
            HostArena.AddEventListener(root, EventKind.PointerLeave, { e -> scheduleClose() })
            HostArena.AddEventListener(
                root,
                EventKind.Focus,
                { e ->
                    if (!IgnoreNonKeyboardFocus || Window?.Focus?.LastFocusOrigin == FocusOrigin.Keyboard)
                        scheduleOpen(0)
                },
                true,
            )
            HostArena.AddEventListener(root, EventKind.Blur, { e -> scheduleClose() }, true)
        } else if (ShowTrigger) activate(root, { if (ClickOpens) SetOpen(!Open) })
    }

    private fun scheduleOpen(delay: Int) {
        _closingHover = false
        if (Open || Disabled) return
        _openingHover = delay > 0
        _delay = delay.toDouble()
        if (!_openingHover) SetOpen(true)
    }

    private fun scheduleClose() {
        _openingHover = false
        _closingHover = Open
        _delay = CloseDelay.toDouble()
        if (CloseDelay == 0) Close()
    }

    protected override fun OnMounted() {
        super.OnMounted()
        WatchAnimationFrames({ ms ->
            if (_openingHover || _closingHover) {
                _delay -= ms
                if (_delay <= 0.0) {
                    val next = _openingHover
                    _closingHover = false
                    _openingHover = _closingHover
                    SetOpen(next)
                }
            }
            if (_pending && Open) OnParametersUpdated()
            val entry = Entry
            val nextRect = entry?.AssignedRect
            if ((entry != null && entry.IsOpen && nextRect != null) && _assigned != nextRect) {
                _assigned = nextRect
                HostArena.MarkDirty(entry.ContentNode, DirtyFlags.Layout or DirtyFlags.Paint)
            }
        }) {
            _pending || _openingHover || _closingHover || Entry?.AssignedRect != _assigned
        }
    }

    fun SetOpen(value: Boolean) {
        if (value == Open || value && Disabled) return
        Open = value
        OnParametersUpdated()
        OpenChanged?.invoke(value)
    }

    fun Close() {
        SetOpen(false)
    }

    private fun closed(entry: OverlayEntry, reason: OverlayDismissReason) {
        Entry = null
        _assigned = null
        if (_retained.IsNone) Panel = NodeId.None
        _closingHover = false
        val tip = this as? shadcn.Tooltip
        if (tip != null) tip.Settings?.Remember()
        val notification = this as? shadcn.Toast
        if (notification != null) notification.Finish()
        if (!_detaching && Open) {
            Open = false
            OpenChanged?.invoke(false)
            if (reason == OverlayDismissReason.EscapeKey) EscapeKeyDown?.invoke()
            if ((reason == OverlayDismissReason.ClickOutside || reason == OverlayDismissReason.BackdropClick))
                OutsideClick?.invoke()
        }
        if (!_detaching) {
            if (RestoreFocus && !Hover && Kind != OverlayKind.Toast) CloseAutoFocus?.invoke()
            OpenComplete?.invoke(false)
            OnClosed?.invoke(reason)
        }
    }

    protected open fun ToastBounds(view: LayoutRect, width: Float, height: Float): LayoutRect =
        LayoutRect(view.Width - width - 16f, 16f, width, height)

    protected open fun AdjustBounds(bounds: LayoutRect): LayoutRect = bounds

    private fun showPopup() {
        val overlays =
            Window?.Overlays
                ?: (PortalOverlayManager.TryGetForArena(HostArena)
                    ?: throw System.InvalidOperationException(
                        "Mount popups in a WowUI host with a PortalOverlayManager."
                    ))
        val viewport = Viewport
        val width =
            Math.Min(Math.Min(PopupWidth, MaxWidth), Math.Max(1f, viewport.Width - (if (IsDialog) 32f else 16f)))
        val height = Math.Min(PopupHeight, Math.Max(1f, viewport.Height - 16f))
        val edge = Kind == OverlayKind.Drawer
        val toast = Kind == OverlayKind.Toast
        val center = Kind == OverlayKind.Modal && Centered
        val anchor = Anchor
        val rect = _pointer ?: OverlayPositioner.ComputeNodeViewportRect(HostArena, anchor)
        // An initially open portal can mount before the anchor has a box. Do not
        // commit a top-left placement and let it intercept its own trigger.
        if (!IsDialog && !toast && Window != null && ShowTrigger && rect.Width <= 0f && rect.Height <= 0f) {
            _pending = true
            return
        }
        _pending = false
        val fixedRect =
            if (toast) ToastBounds(viewport, width, height)
            else if (Kind == OverlayKind.Modal && !Centered)
                LayoutRect((viewport.Width - width) / 2f, 16f, width, height)
            else if (edge)
                when {
                    Side == shadcn.Side.Left -> LayoutRect(0f, 0f, width, viewport.Height)
                    Side == shadcn.Side.Right -> LayoutRect(viewport.Width - width, 0f, width, viewport.Height)
                    Side == shadcn.Side.Top -> LayoutRect(0f, 0f, viewport.Width, height)
                    else -> LayoutRect(0f, viewport.Height - height, viewport.Width, height)
                }
            else null
        val box = fixedRect
        Entry =
            overlays.Open(
                OverlayOptions().also {
                    it.Kind = Kind
                    it.DebugName = PartId("portal")
                    it.ShowBackdrop = ShowBackdrop
                    it.BackdropColor = ColorRgba(0u, 0u, 0u, BackdropAlpha)
                    it.DismissOnEscape = DismissOnEscape
                    it.ExplicitZIndex = ZIndex
                    it.BlockUnderlyingPointerEvents = Modal || BlockOutsideInput
                    it.DismissOnClickOutside = DismissOnOutside && !toast
                    it.RestoreFocusOnClose = RestoreFocus && !Hover && !toast
                    it.AutoFocusFirstTabbable = AutoFocusFirst && !Hover && !toast
                    it.CenterInViewport = center
                    it.Width = width
                    it.Height = height
                    it.InitialRect = if (fixedRect != null) AdjustBounds(box) else null
                    it.AnchorNode = if (_pointer != null || fixedRect != null || center) NodeId.None else anchor
                    it.AnchorPlacement =
                        if (center || fixedRect != null) null
                        else
                            OverlayPlacementRequest(
                                rect,
                                width,
                                height,
                                viewport,
                                AnchorPlacement ?: Placement,
                                Offset,
                                ViewportPadding,
                                AutoFlip,
                                AutoShift,
                            )
                    it.AutoSizeWidth = AutoSizeWidth
                    it.AutoSizeHeight = AutoSizeHeight
                    it.MatchAnchorWidth = MatchAnchorWidth
                    it.MinPopupWidth = MinPopupWidth
                    it.AllowAnchorPointerEvents = AllowAnchorPointerEvents
                    it.AlignToAnchorOrigin = AlignToAnchorOrigin
                    it.InitialFocusNode = InitialFocusNode
                    it.OnDismissing = handler@{ entry, reason ->
                        OnDismissing?.invoke(entry, reason)
                        if (_retained.IsNone || !HostArena.IsAlive(_retained) || !HostArena.IsAlive(Panel))
                            return@handler
                        HostArena.DetachFromParent(Panel)
                        HostArena.AppendChild(_retained, Panel)
                    }
                    it.OnClosed = { entry, reason ->
                        closed(entry, reason)
                        OverlayClosed?.invoke(entry, reason)
                    }
                }
            ) { p0, p1, p2, p3 ->
                mountPanel(p0, p1, p2, p3)
            }
        val opened = checkNotNull(Entry)
        _assigned = opened.AssignedRect
        if (IsDialog && !opened.BackdropNode.IsNone) {
            StyleNode(opened.BackdropNode) { s ->
                s.Background(ColorRgba(0u, 0u, 0u, BackdropAlpha))
                s.Declaration.BackdropBlurRadius = Optional<Float>(true, 4f)
            }
        }
        val alert = this as? shadcn.AlertDialog
        if (AutoFocusFirst && alert != null) alert.FocusCancel()
        if (AutoFocusFirst && !Hover && !toast) OpenAutoFocus?.invoke()
        val notice = this as? shadcn.Toast
        if (notice != null) notice.RestartTimer()
        OpenComplete?.invoke(true)
    }

    private fun mountPanel(
        ctx: ClrRef<ComponentMountContext>,
        parent: NodeId,
        before: NodeId,
        d: ClrRef<DisposableBag>,
    ) {
        if (_retained.IsNone) renderPanel(ctx, parent, before, d)
        else {
            // The manager destroys all direct children recorded by its AnchorSlot,
            // even after reparenting. Only this short-lived container belongs to it.
            val host = CreateChild(ctx, parent, PartId("mount"))
            StyleNode(host) { s ->
                s.FlexColumn().FlexGrow(1f).Width(CssLength.Percent(100f)).Height(CssLength.Percent(100f))
            }
            HostArena.DetachFromParent(Panel)
            HostArena.AppendChild(host, Panel)
            DrawPanel(CurrentTheme)
        }
    }

    private fun renderPanel(
        ctx: ClrRef<ComponentMountContext>,
        parent: NodeId,
        before: NodeId,
        d: ClrRef<DisposableBag>,
    ) {
        Panel = CreateChild(ctx, parent, ContentAttributes.Id ?: (ContentId ?: PartId("panel")))
        for (name in (ContentClass ?: "").split(' ').filter { it.isNotEmpty() }) {
            HostArena.ToggleClass(Panel, CssAtomRegistry.Intern(name), true)
        }
        for (part in _contentEvents) {
            val kind = part.kind
            val handler = part.handler
            val capture = part.capture
            HostArena.AddEventListener(Panel, kind, handler, capture)
        }
        if (Hover && !DisableHoverableContent) {
            HostArena.AddEventListener(Panel, EventKind.PointerEnter, { e -> _closingHover = false })
            HostArena.AddEventListener(Panel, EventKind.PointerLeave, { e -> scheduleClose() })
        }
        if (IsDialog || ContentAriaLabel != null)
            Interop.Semantics(
                HostArena,
                Panel,
                SemanticsOverride(
                    if (IsDialog) SemanticsRole.Dialog else SemanticsRole.Group,
                    ContentAriaLabel ?: (AriaLabel ?: Caption),
                ),
            )
        ContentAttributes.Attach(HostArena, Panel, d)
        BuildPanel(ctx, Panel, d)
        if (!RootNode.IsNone) DrawPanel(CurrentTheme)
    }

    protected fun FillPanel(style: InlineStyleBuilder) {
        if (!AutoSizeWidth) style.Width(CssLength.Percent(100f))
        if (!AutoSizeHeight) style.Height(CssLength.Percent(100f)).FlexGrow(1f)
    }

    protected open fun DrawPanel(t: ShadTheme) {
        StyleNode(
            Panel,
            handler@{ s ->
                val radius = if (IsDialog) t.Radius * t.metrics.cardRadius else t.Radius
                FillPanel(s)
                s.FlexColumn()
                    .Gap(if (IsDialog) 12f else 8f)
                    .Padding(if (IsDialog) 16f else 10f)
                    .Background(t.Popover)
                    .Color(t.PopoverForeground)
                    .FontSize(t.metrics.text)
                    .Border(1f, t.Border)
                    .BorderRadius(if (Kind == OverlayKind.Drawer) 0f else radius)
                    .BoxShadow(DefaultShadow)
                if (this !is shadcn.Drawer) return@handler
                s.Declaration.BorderTopLeftRadius =
                    Optional<Float>(true, if ((Side == shadcn.Side.Bottom || Side == shadcn.Side.Right)) radius else 0f)
                s.Declaration.BorderTopRightRadius =
                    Optional<Float>(true, if ((Side == shadcn.Side.Bottom || Side == shadcn.Side.Left)) radius else 0f)
                s.Declaration.BorderBottomLeftRadius =
                    Optional<Float>(true, if ((Side == shadcn.Side.Top || Side == shadcn.Side.Right)) radius else 0f)
                s.Declaration.BorderBottomRightRadius =
                    Optional<Float>(true, if ((Side == shadcn.Side.Top || Side == shadcn.Side.Left)) radius else 0f)
            },
        )
        if (Scrollable) MakeScrollable(Panel)
    }

    protected override fun Update(theme: ShadTheme) {
        if (Inline) {
            DrawPanel(theme)
            return
        }
        if (!ShowTrigger) ShowNode(RootNode, false)
        else if (HasSlot("trigger") || HasSlot("trigger-label")) region(RootNode, theme, 0f)
        else {
            HostArena.SetText(RootNode, Caption)
            actionStyle(RootNode, false, true, false, false, AriaLabel ?: Caption)
        }
        DrawTrigger(theme)
        // Open and Close move keyboard focus synchronously. The resulting blur/focus
        // events repaint the trigger before the manager returns the new entry.
        if (_transition || _detaching) return
        _transition = true
        try {
            if (!Open) {
                _pending = false
                Entry?.Close()
            } else if (Entry == null) showPopup() else if (Entry!!.IsOpen && HostArena.IsAlive(Panel)) DrawPanel(theme)
        } finally {
            _transition = false
        }
    }

    protected open fun DrawTrigger(theme: ShadTheme) {}

    protected override fun OnUnmounting() {
        _detaching = true
        _contentEvents.clear()
        Entry?.Close()
        super.OnUnmounting()
    }

    private fun placement(): OverlayPlacement =
        when {
            Side == shadcn.Side.Left -> OverlayPlacement.Left
            Side == shadcn.Side.Right -> OverlayPlacement.Right
            Side == shadcn.Side.Top -> OverlayPlacement.Top
            else -> OverlayPlacement.Bottom
        }

    private fun anchor(): NodeId =
        if (!AnchorNode.IsNone && HostArena.IsAlive(AnchorNode)) AnchorNode
        else if (!_slotAnchor.IsNone) _slotAnchor else RootNode

    private fun tag(): ElementTag =
        if (Inline || HasSlot("trigger") || !ShowTrigger) ElementTag.Div else ElementTag.Button
}
