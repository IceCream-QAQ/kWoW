package shadcn.impl

import System.Math
import WowUI.Controls.*
import WowUI.Core.*
import WowUI.Style.ColorRgba
import WowUI.Style.CssAtomRegistry
import WowUI.Style.CssLength
import WowUI.Style.Optional
import kotlin.clr.ClrRef
import shadcn.*

class PopupState {
    private data class ContentEvent(
        val kind: EventKind,
        val handler: System.Action1<RoutedEvent>,
        val capture: Boolean,
    )

    fun Popup.viewport(): LayoutRect {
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

    fun Popup.onContent(kind: EventKind, handler: System.Action1<RoutedEvent>, capture: Boolean) {
        _contentEvents.add(ContentEvent(kind, handler, capture))
    }

    fun Popup.customizePart(node: NodeId, style: InlineStyleBuilder) {
        if (node != PanelCore) return
        ContentStyle?.invoke(style)
        ContentAttributes.Customize(style)
    }

    fun Popup.compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        _detaching = false
        _slotAnchor = NodeId.None
        _pointer = null
        _closingHover = false
        _openingHover = _closingHover
        _pending = _openingHover
        _retained = NodeId.None
        if (InlineCore) {
            PanelCore = root
            BuildPanelCore(ctx, root, d)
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
        if (ContextOnlyCore) {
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
        } else if (HoverCore) {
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
        } else if (ShowTriggerCore) activate(root, { if (ClickOpensCore) SetOpen(!Open) })
    }

    private fun Popup.scheduleOpen(delay: Int) {
        _closingHover = false
        if (Open || Disabled) return
        _openingHover = delay > 0
        _delay = delay.toDouble()
        if (!_openingHover) SetOpen(true)
    }

    private fun Popup.scheduleClose() {
        _openingHover = false
        _closingHover = Open
        _delay = CloseDelay.toDouble()
        if (CloseDelay == 0) Close()
    }

    fun Popup.onMounted() {
        BasePopupOnMounted()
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

    fun Popup.setOpen(value: Boolean) {
        if (value == Open || value && Disabled) return
        Open = value
        OnParametersUpdated()
        OpenChanged?.invoke(value)
    }

    fun Popup.close() {
        SetOpen(false)
    }

    private fun Popup.closed(entry: OverlayEntry, reason: OverlayDismissReason) {
        Entry = null
        _assigned = null
        if (_retained.IsNone) PanelCore = NodeId.None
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
            if (RestoreFocus && !HoverCore && KindCore != OverlayKind.Toast) CloseAutoFocus?.invoke()
            OpenComplete?.invoke(false)
            OnClosed?.invoke(reason)
        }
    }

    fun Popup.toastBounds(view: LayoutRect, width: Float, height: Float): LayoutRect =
        LayoutRect(view.Width - width - 16f, 16f, width, height)

    fun Popup.adjustBounds(bounds: LayoutRect): LayoutRect = bounds

    private fun Popup.showPopup() {
        val overlays =
            Window?.Overlays
                ?: (PortalOverlayManager.TryGetForArena(HostArena)
                    ?: throw System.InvalidOperationException(
                        "Mount popups in a WowUI host with a PortalOverlayManager."
                    ))
        val viewport = ViewportCore
        val width =
            Math.Min(
                Math.Min(PopupWidthCore, MaxWidth),
                Math.Max(1f, viewport.Width - (if (IsDialogCore) 32f else 16f)),
            )
        val height = Math.Min(PopupHeightCore, Math.Max(1f, viewport.Height - 16f))
        val edge = KindCore == OverlayKind.Drawer
        val toast = KindCore == OverlayKind.Toast
        val center = KindCore == OverlayKind.Modal && Centered
        val anchor = AnchorCore
        val rect = _pointer ?: OverlayPositioner.ComputeNodeViewportRect(HostArena, anchor)
        // An initially open portal can mount before the anchor has a box. Do not
        // commit a top-left placement and let it intercept its own trigger.
        if (!IsDialogCore && !toast && Window != null && ShowTriggerCore && rect.Width <= 0f && rect.Height <= 0f) {
            _pending = true
            return
        }
        _pending = false
        val fixedRect =
            if (toast) ToastBoundsCore(viewport, width, height)
            else if (KindCore == OverlayKind.Modal && !Centered)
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
                    it.Kind = KindCore
                    it.DebugName = PartId("portal")
                    it.ShowBackdrop = ShowBackdropCore
                    it.BackdropColor = ColorRgba(0u, 0u, 0u, BackdropAlphaCore)
                    it.DismissOnEscape = DismissOnEscape
                    it.ExplicitZIndex = ZIndex
                    it.BlockUnderlyingPointerEvents = Modal || BlockOutsideInput
                    it.DismissOnClickOutside = DismissOnOutside && !toast
                    it.RestoreFocusOnClose = RestoreFocus && !HoverCore && !toast
                    it.AutoFocusFirstTabbable = AutoFocusFirst && !HoverCore && !toast
                    it.CenterInViewport = center
                    it.Width = width
                    it.Height = height
                    it.InitialRect = if (fixedRect != null) AdjustBoundsCore(box) else null
                    it.AnchorNode = if (_pointer != null || fixedRect != null || center) NodeId.None else anchor
                    it.AnchorPlacement =
                        if (center || fixedRect != null) null
                        else
                            OverlayPlacementRequest(
                                rect,
                                width,
                                height,
                                viewport,
                                AnchorPlacement ?: PlacementCore,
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
                        if (_retained.IsNone || !HostArena.IsAlive(_retained) || !HostArena.IsAlive(PanelCore))
                            return@handler
                        HostArena.DetachFromParent(PanelCore)
                        HostArena.AppendChild(_retained, PanelCore)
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
        if (IsDialogCore && !opened.BackdropNode.IsNone) {
            StyleNode(opened.BackdropNode) { s ->
                s.Background(ColorRgba(0u, 0u, 0u, BackdropAlphaCore))
                s.Declaration.BackdropBlurRadius = Optional<Float>(true, 4f)
            }
        }
        val alert = this as? shadcn.AlertDialog
        if (AutoFocusFirst && alert != null) alert.FocusCancel()
        if (AutoFocusFirst && !HoverCore && !toast) OpenAutoFocus?.invoke()
        val notice = this as? shadcn.Toast
        if (notice != null) notice.RestartTimer()
        OpenComplete?.invoke(true)
    }

    private fun Popup.mountPanel(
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
            HostArena.DetachFromParent(PanelCore)
            HostArena.AppendChild(host, PanelCore)
            DrawPanelCore(CurrentTheme)
        }
    }

    private fun Popup.renderPanel(
        ctx: ClrRef<ComponentMountContext>,
        parent: NodeId,
        before: NodeId,
        d: ClrRef<DisposableBag>,
    ) {
        PanelCore = CreateChild(ctx, parent, ContentAttributes.Id ?: (ContentId ?: PartId("panel")))
        for (name in (ContentClass ?: "").split(' ').filter { it.isNotEmpty() }) {
            HostArena.ToggleClass(PanelCore, CssAtomRegistry.Intern(name), true)
        }
        for (part in _contentEvents) {
            val kind = part.kind
            val handler = part.handler
            val capture = part.capture
            HostArena.AddEventListener(PanelCore, kind, handler, capture)
        }
        if (HoverCore && !DisableHoverableContent) {
            HostArena.AddEventListener(PanelCore, EventKind.PointerEnter, { e -> _closingHover = false })
            HostArena.AddEventListener(PanelCore, EventKind.PointerLeave, { e -> scheduleClose() })
        }
        if (IsDialogCore || ContentAriaLabel != null)
            Interop.Semantics(
                HostArena,
                PanelCore,
                SemanticsOverride(
                    if (IsDialogCore) SemanticsRole.Dialog else SemanticsRole.Group,
                    ContentAriaLabel ?: (AriaLabel ?: CaptionCore),
                ),
            )
        ContentAttributes.Attach(HostArena, PanelCore, d)
        BuildPanelCore(ctx, PanelCore, d)
        if (!RootNode.IsNone) DrawPanelCore(CurrentTheme)
    }

    fun Popup.fillPanel(style: InlineStyleBuilder) {
        if (!AutoSizeWidth) style.Width(CssLength.Percent(100f))
        if (!AutoSizeHeight) style.Height(CssLength.Percent(100f)).FlexGrow(1f)
    }

    fun Popup.drawPanel(t: ShadTheme) {
        StyleNode(
            PanelCore,
            handler@{ s ->
                val radius = if (IsDialogCore) t.Radius * t.metrics.cardRadius else t.Radius
                FillPanelCore(s)
                s.FlexColumn()
                    .Gap(if (IsDialogCore) 12f else 8f)
                    .Padding(if (IsDialogCore) 16f else 10f)
                    .Background(t.Popover)
                    .Color(t.PopoverForeground)
                    .FontSize(t.metrics.text)
                    .Border(1f, t.Border)
                    .BorderRadius(if (KindCore == OverlayKind.Drawer) 0f else radius)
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
        if (Scrollable) MakeScrollable(PanelCore)
    }

    fun Popup.update(t: ShadTheme) {
        if (InlineCore) {
            DrawPanelCore(t)
            return
        }
        if (!ShowTriggerCore) ShowNode(RootNode, false)
        else if (HasSlot("trigger") || HasSlot("trigger-label")) region(RootNode, t, 0f)
        else {
            HostArena.SetText(RootNode, CaptionCore)
            actionStyle(RootNode, false, true, false, false, AriaLabel ?: CaptionCore)
        }
        DrawTriggerCore(t)
        // Open and Close move keyboard focus synchronously. The resulting blur/focus
        // events repaint the trigger before the manager returns the new entry.
        if (_transition || _detaching) return
        _transition = true
        try {
            if (!Open) {
                _pending = false
                Entry?.Close()
            } else if (Entry == null) showPopup()
            else if (Entry!!.IsOpen && HostArena.IsAlive(PanelCore)) DrawPanelCore(t)
        } finally {
            _transition = false
        }
    }

    fun Popup.drawTrigger(t: ShadTheme) {}

    fun Popup.onUnmounting() {
        _detaching = true
        _contentEvents.clear()
        Entry?.Close()
        BasePopupOnUnmounting()
    }

    fun Popup.kind(): OverlayKind = OverlayKind.Popover

    fun Popup.isDialog(): Boolean = (KindCore == OverlayKind.Modal || KindCore == OverlayKind.Drawer)

    fun Popup.showBackdrop(): Boolean = Modal

    fun Popup.backdropAlpha(): UByte = 26u

    fun Popup.popupWidth(): Float = Width

    fun Popup.placement(): OverlayPlacement =
        when {
            Side == shadcn.Side.Left -> OverlayPlacement.Left
            Side == shadcn.Side.Right -> OverlayPlacement.Right
            Side == shadcn.Side.Top -> OverlayPlacement.Top
            else -> OverlayPlacement.Bottom
        }

    fun Popup.hover(): Boolean = false

    fun Popup.contextOnly(): Boolean = false

    fun Popup.anchor(): NodeId =
        if (!AnchorNode.IsNone && HostArena.IsAlive(AnchorNode)) AnchorNode
        else if (!_slotAnchor.IsNone) _slotAnchor else RootNode

    fun Popup.popupHeight(): Float = Height

    fun Popup.caption(): String = Trigger

    fun Popup.showTrigger(): Boolean = HasSlot("trigger") || HasSlot("trigger-label") || CaptionCore.length != 0

    fun Popup.inline(): Boolean = false

    fun Popup.clickOpens(): Boolean = true

    fun Popup.tag(): ElementTag =
        if (InlineCore || HasSlot("trigger") || !ShowTriggerCore) ElementTag.Div else ElementTag.Button
}
