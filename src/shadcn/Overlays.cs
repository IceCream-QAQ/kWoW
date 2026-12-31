using WowUI.Controls;
using WowUI.Core;
using WowUI.Style;
using WowUI.Layout;

namespace shadcn;

public enum Side { Left, Right, Top, Bottom }

/// <summary>The trigger stays in flow. The portal manager owns the open subtree and focus restoration.</summary>
public abstract class Popup : ShadControl
{
    public bool Open { get; set; }
    public Action<bool>? OpenChanged { get; set; }
    public string Trigger { get; set; } = "";
    public float Width { get; set; } = 280;
    public float Height { get; set; } = 160;
    public bool DismissOnOutside { get; set; } = true;
    public Side Side { get; set; } = Side.Bottom;
    public OverlayEntry? Entry { get; private set; }
    protected virtual OverlayKind Kind => OverlayKind.Popover;
    public bool Modal { get; set; }
    public bool DismissOnEscape { get; set; } = true;
    public bool Scrollable { get; set; } = true;
    public bool Centered { get; set; } = true;
    public bool AutoFocusFirst { get; set; } = true;
    public float MaxWidth { get; set; } = float.PositiveInfinity;
    public float Offset { get; set; } = 4;
    public float ViewportPadding { get; set; } = 8;
    public bool AutoFlip { get; set; } = true;
    public bool AutoShift { get; set; } = true;
    public bool RestoreFocus { get; set; } = true;
    public bool BlockOutsideInput { get; set; }
    public int? ZIndex { get; set; }
    public OverlayPlacement? AnchorPlacement { get; set; }
    public PartAttributes ContentAttributes { get; } = new();
    public bool AutoSizeWidth { get; set; }
    public bool AutoSizeHeight { get; set; }
    public bool MatchAnchorWidth { get; set; }
    public float MinPopupWidth { get; set; }
    public bool AllowAnchorPointerEvents { get; set; }
    public bool AlignToAnchorOrigin { get; set; }
    public NodeId InitialFocusNode { get; set; }
    public Action<OverlayEntry, OverlayDismissReason>? OnDismissing { get; set; }
    public Action<OverlayEntry, OverlayDismissReason>? OverlayClosed { get; set; }
    public string? ContentId { get; set; }
    public string? ContentClass { get; set; }
    public string? ContentAriaLabel { get; set; }
    public Action? OpenAutoFocus { get; set; }
    public Action? CloseAutoFocus { get; set; }
    public Action? OutsideClick { get; set; }
    private readonly List<(EventKind Kind, Action<RoutedEvent> Handler, bool Capture)> _contentEvents = [];
    public void OnContent(EventKind kind, Action<RoutedEvent> handler, bool capture = false) =>
        _contentEvents.Add((kind, handler, capture));
    public Action<InlineStyleBuilder>? ContentStyle { get; set; }
    protected override void CustomizePart(NodeId node, InlineStyleBuilder style)
    {
        if (node != Panel) return;
        ContentStyle?.Invoke(style);
        ContentAttributes.Customize(style);
    }
    public Action<OverlayDismissReason>? OnClosed { get; set; }
    public Action<bool>? OpenComplete { get; set; }
    public Action? EscapeKeyDown { get; set; }
    public int OpenDelay { get; set; }
    public int CloseDelay { get; set; } = 140;
    public bool DisableHoverableContent { get; set; }
    public bool IgnoreNonKeyboardFocus { get; set; }
    public bool EnableTouch { get; set; }
    public bool DisableClosingTrigger { get; set; }
    public int PressOpenDelay { get; set; } = 500;
    public NodeId AnchorNode { get; set; }
    protected bool IsDialog => Kind is OverlayKind.Modal or OverlayKind.Drawer;
    protected virtual bool ShowBackdrop => Modal;
    protected virtual byte BackdropAlpha => 26;
    protected virtual float PopupWidth => Width;
    protected virtual OverlayPlacement Placement => Side switch
    {
        Side.Left => OverlayPlacement.Left, Side.Right => OverlayPlacement.Right,
        Side.Top => OverlayPlacement.Top, _ => OverlayPlacement.Bottom
    };
    protected virtual bool Hover => false;
    protected virtual bool ContextOnly => false;
    protected virtual NodeId Anchor => !AnchorNode.IsNone && Arena.IsAlive(AnchorNode) ? AnchorNode :
        !_slotAnchor.IsNone ? _slotAnchor : RootNode;
    protected virtual float PopupHeight => Height;
    protected virtual string Caption => Trigger;
    protected virtual bool ShowTrigger => HasSlot("trigger") || HasSlot("trigger-label") || Caption.Length != 0;
    protected virtual bool Inline => false;
    public bool UnmountOnHide { get; set; } = true;
    protected virtual bool ClickOpens => true;
    protected override ElementTag Tag => Inline || HasSlot("trigger") || !ShowTrigger ? ElementTag.Div : ElementTag.Button;
    protected NodeId Panel { get; private set; }
    private bool _detaching, _closingHover, _transition, _openingHover, _pending;
    private double _delay;
    private NodeId _slotAnchor;
    private LayoutRect? _assigned;
    private LayoutRect? _pointer;
    private NodeId _retained;

    protected LayoutRect Viewport
    {
        get
        {
            var root = RootNode;
            if (root.IsNone) return new LayoutRect(0, 0, Window?.ViewportWidth ?? 800, Window?.ViewportHeight ?? 600);
            while (!Arena.GetTopology(root).Parent.IsNone) root = Arena.GetTopology(root).Parent;
            var rect = Arena.GetBoxModel(root).BorderBox;
            return new(0, 0, rect.Width > 0 ? rect.Width : Window?.ViewportWidth ?? 800,
                rect.Height > 0 ? rect.Height : Window?.ViewportHeight ?? 600);
        }
    }

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        _detaching = false;
        _slotAnchor = NodeId.None;
        _pointer = null;
        _pending = _openingHover = _closingHover = false;
        _retained = NodeId.None;
        if (Inline)
        {
            Panel = root;
            BuildPanel(ref ctx, root, ref d);
            return;
        }
        if (!UnmountOnHide)
        {
            _retained = Child(ref ctx, root, Key("retained"));
            Show(_retained, false);
            RenderPanel(ref ctx, _retained, NodeId.None, ref d);
        }
        if (HasSlot("anchor"))
        {
            _slotAnchor = Child(ref ctx, root, Key("anchor"));
            MountSlot("anchor", ref ctx, _slotAnchor, ref d);
        }
        if (!MountSlot("trigger", ref ctx, root, ref d) && HasSlot("trigger-label"))
            MountSlot("trigger-label", ref ctx, root, ref d);
        if (ContextOnly)
        {
            Arena.SetTabIndex(root, 0);
            Arena.AddEventListener(root, EventKind.PointerDown, e =>
            {
                if (Disabled || e.PointerButton != 0) return;
                _pointer = new LayoutRect(e.PointerX, e.PointerY, 1, 1);
                ScheduleOpen(PressOpenDelay);
            });
            foreach (var k in new[] { EventKind.PointerLeave, EventKind.PointerCancel, EventKind.PointerUp })
                Arena.AddEventListener(root, k, e => _openingHover = false);
            Arena.AddEventListener(root, EventKind.ContextMenu, e =>
            {
                if (Disabled) return;
                Consume(e);
                _pointer = new LayoutRect(e.PointerX, e.PointerY, 1, 1);
                SetOpen(true);
            });
            Arena.AddEventListener(root, EventKind.KeyDown, e =>
            {
                if (Disabled || (VirtualKey)e.KeyCode != VirtualKey.Enter) return;
                _pointer = null;
                SetOpen(true);
                Consume(e);
            });
        }
        else if (Hover)
        {
            Arena.SetTabIndex(root, 0);
            Arena.AddEventListener(root, EventKind.PointerEnter, e =>
                ScheduleOpen(this is Tooltip tip && tip.Settings?.Skip == true ? 0 : OpenDelay));
            Arena.AddEventListener(root, EventKind.Click, e =>
            {
                if (EnableTouch) SetOpen(!Open);
                else if (!DisableClosingTrigger) Close();
            });
            Arena.AddEventListener(root, EventKind.PointerLeave, e => ScheduleClose());
            Arena.AddEventListener(root, EventKind.Focus, e =>
            {
                if (!IgnoreNonKeyboardFocus || Window?.Focus.LastFocusOrigin == FocusOrigin.Keyboard) ScheduleOpen(0);
            }, true);
            Arena.AddEventListener(root, EventKind.Blur, e => ScheduleClose(), true);
        }
        else if (ShowTrigger) Activate(root, () => { if (ClickOpens) SetOpen(!Open); });
    }

    private void ScheduleOpen(int delay)
    {
        _closingHover = false;
        if (Open || Disabled) return;
        _openingHover = delay > 0;
        _delay = delay;
        if (!_openingHover) SetOpen(true);
    }
    private void ScheduleClose()
    {
        _openingHover = false;
        _closingHover = Open;
        _delay = CloseDelay;
        if (CloseDelay == 0) Close();
    }
    protected override void OnMounted()
    {
        base.OnMounted();
        WatchFrames(ms =>
        {
            if (_openingHover || _closingHover)
            {
                _delay -= ms;
                if (_delay <= 0)
                {
                    var next = _openingHover;
                    _openingHover = _closingHover = false;
                    SetOpen(next);
                }
            }
            if (_pending && Open) OnParametersUpdated();
            if (Entry is { IsOpen: true, AssignedRect: { } nextRect } entry && _assigned != nextRect)
            {
                _assigned = nextRect;
                Arena.MarkDirty(entry.ContentNode, DirtyFlags.Layout | DirtyFlags.Paint);
            }
        }, () => _pending || _openingHover || _closingHover || Entry?.AssignedRect != _assigned);
    }

    public void SetOpen(bool value)
    {
        if (value == Open || value && Disabled) return;
        Open = value;
        OnParametersUpdated();
        OpenChanged?.Invoke(value);
    }
    public void Close() => SetOpen(false);

    private void Closed(OverlayEntry entry, OverlayDismissReason reason)
    {
        Entry = null;
        _assigned = null;
        if (_retained.IsNone) Panel = NodeId.None;
        _closingHover = false;
        if (this is Tooltip tip) tip.Settings?.Remember();
        if (this is Toast notification) notification.Finish();
        if (!_detaching && Open)
        {
            Open = false;
            OpenChanged?.Invoke(false);
            if (reason == OverlayDismissReason.EscapeKey) EscapeKeyDown?.Invoke();
            if (reason is OverlayDismissReason.ClickOutside or OverlayDismissReason.BackdropClick) OutsideClick?.Invoke();
        }
        if (!_detaching)
        {
            if (RestoreFocus && !Hover && Kind != OverlayKind.Toast) CloseAutoFocus?.Invoke();
            OpenComplete?.Invoke(false);
            OnClosed?.Invoke(reason);
        }
    }

    protected virtual LayoutRect ToastBounds(LayoutRect view, float width, float height) =>
        new(view.Width - width - 16, 16, width, height);

    protected virtual LayoutRect AdjustBounds(LayoutRect bounds) => bounds;

    private void ShowPopup()
    {
        var overlays = Window?.Overlays ?? PortalOverlayManager.TryGetForArena(Arena)
            ?? throw new InvalidOperationException("Mount popups in a WowUI host with a PortalOverlayManager.");
        var viewport = Viewport;
        var width = Math.Min(Math.Min(PopupWidth, MaxWidth), Math.Max(1, viewport.Width - (IsDialog ? 32 : 16)));
        var height = Math.Min(PopupHeight, Math.Max(1, viewport.Height - 16));
        var edge = Kind == OverlayKind.Drawer;
        var toast = Kind == OverlayKind.Toast;
        var center = Kind == OverlayKind.Modal && Centered;
        var anchor = Anchor;
        var rect = _pointer ?? OverlayPositioner.ComputeNodeViewportRect(Arena, anchor);
        // An initially open portal can mount before the anchor has a box. Do not
        // commit a top-left placement and let it intercept its own trigger.
        if (!IsDialog && !toast && Window != null && ShowTrigger && rect.Width <= 0 && rect.Height <= 0)
        {
            _pending = true;
            return;
        }
        _pending = false;
        LayoutRect? fixedRect = toast ? ToastBounds(viewport, width, height)
            : Kind == OverlayKind.Modal && !Centered ? new((viewport.Width - width) / 2, 16, width, height)
            : edge ? Side switch
            {
                Side.Left => new(0, 0, width, viewport.Height),
                Side.Right => new(viewport.Width - width, 0, width, viewport.Height),
                Side.Top => new(0, 0, viewport.Width, height),
                _ => new(0, viewport.Height - height, viewport.Width, height)
            } : null;
        Entry = overlays.Open(new OverlayOptions
        {
            Kind = Kind, DebugName = Key("portal"), ShowBackdrop = ShowBackdrop,
            BackdropColor = new ColorRgba(0, 0, 0, BackdropAlpha), DismissOnEscape = DismissOnEscape,
            ExplicitZIndex = ZIndex, BlockUnderlyingPointerEvents = Modal || BlockOutsideInput, DismissOnClickOutside = DismissOnOutside && !toast,
            RestoreFocusOnClose = RestoreFocus && !Hover && !toast, AutoFocusFirstTabbable = AutoFocusFirst && !Hover && !toast,
            CenterInViewport = center, Width = width, Height = height, InitialRect = fixedRect is { } box ? AdjustBounds(box) : null,
            AnchorNode = _pointer != null || fixedRect != null || center ? NodeId.None : anchor,
            AnchorPlacement = center || fixedRect != null ? null : new OverlayPlacementRequest(rect, width, height, viewport, AnchorPlacement ?? Placement, Offset, ViewportPadding, AutoFlip, AutoShift),
            AutoSizeWidth = AutoSizeWidth, AutoSizeHeight = AutoSizeHeight, MatchAnchorWidth = MatchAnchorWidth,
            MinPopupWidth = MinPopupWidth, AllowAnchorPointerEvents = AllowAnchorPointerEvents,
            AlignToAnchorOrigin = AlignToAnchorOrigin, InitialFocusNode = InitialFocusNode,
            OnDismissing = (entry, reason) =>
            {
                OnDismissing?.Invoke(entry, reason);
                if (_retained.IsNone || !Arena.IsAlive(_retained) || !Arena.IsAlive(Panel)) return;
                Arena.DetachFromParent(Panel);
                Arena.AppendChild(_retained, Panel);
            },
            OnClosed = (entry, reason) => { Closed(entry, reason); OverlayClosed?.Invoke(entry, reason); }
        }, MountPanel);
        _assigned = Entry.AssignedRect;
        if (IsDialog && !Entry.BackdropNode.IsNone)
        {
            Style(Entry.BackdropNode, s =>
            {
                s.Background(new ColorRgba(0, 0, 0, BackdropAlpha));
                s.Declaration.BackdropBlurRadius = 4f;
            });
        }
        if (AutoFocusFirst && this is AlertDialog alert) alert.FocusCancel();
        if (AutoFocusFirst && !Hover && !toast) OpenAutoFocus?.Invoke();
        if (this is Toast notice) notice.RestartTimer();
        OpenComplete?.Invoke(true);
    }

    private void MountPanel(ref ComponentMountContext ctx, NodeId parent, NodeId before, ref DisposableBag d)
    {
        if (_retained.IsNone) RenderPanel(ref ctx, parent, before, ref d);
        else
        {
            // The manager destroys all direct children recorded by its AnchorSlot,
            // even after reparenting. Only this short-lived container belongs to it.
            var host = Child(ref ctx, parent, Key("mount"));
            Style(host, s => s.FlexColumn().FlexGrow(1).Width(CssLength.Percent(100)).Height(CssLength.Percent(100)));
            Arena.DetachFromParent(Panel);
            Arena.AppendChild(host, Panel);
            DrawPanel(Palette);
        }
    }

    private void RenderPanel(ref ComponentMountContext ctx, NodeId parent, NodeId before, ref DisposableBag d)
    {
        Panel = Child(ref ctx, parent, ContentAttributes.Id ?? ContentId ?? Key("panel"));
        foreach (var name in (ContentClass ?? "").Split(' ', StringSplitOptions.RemoveEmptyEntries))
            Arena.ToggleClass(Panel, CssAtomRegistry.Intern(name), true);
        foreach (var (kind, handler, capture) in _contentEvents) Arena.AddEventListener(Panel, kind, handler, capture);
        if (Hover && !DisableHoverableContent)
        {
            Arena.AddEventListener(Panel, EventKind.PointerEnter, e => _closingHover = false);
            Arena.AddEventListener(Panel, EventKind.PointerLeave, e => ScheduleClose());
        }
        if (IsDialog || ContentAriaLabel != null) SemanticsTree.SetSemantics(Arena, Panel,
            new SemanticsOverride(IsDialog ? SemanticsRole.Dialog : SemanticsRole.Group, ContentAriaLabel ?? AriaLabel ?? Caption));
        ContentAttributes.Attach(Arena, Panel, ref d);
        BuildPanel(ref ctx, Panel, ref d);
        if (!RootNode.IsNone) DrawPanel(Palette);
    }

    protected void FillPanel(InlineStyleBuilder style)
    {
        if (!AutoSizeWidth) style.Width(CssLength.Percent(100));
        if (!AutoSizeHeight) style.Height(CssLength.Percent(100)).FlexGrow(1);
    }
    protected abstract void BuildPanel(ref ComponentMountContext ctx, NodeId panel, ref DisposableBag d);
    protected virtual void DrawPanel(ShadTheme t)
    {
        Style(Panel, s =>
        {
            var radius = IsDialog ? t.Radius * t.Metrics.CardRadius : t.Radius;
            FillPanel(s);
            s.FlexColumn().Gap(IsDialog ? 12 : 8).Padding(IsDialog ? 16 : 10).Background(t.Popover).Color(t.PopoverForeground).FontSize(t.Metrics.Text)
                .Border(1, t.Border).BorderRadius(Kind == OverlayKind.Drawer ? 0 : radius).BoxShadow(Shadow);
            if (this is not Drawer) return;
            s.Declaration.BorderTopLeftRadius = Side is Side.Bottom or Side.Right ? radius : 0;
            s.Declaration.BorderTopRightRadius = Side is Side.Bottom or Side.Left ? radius : 0;
            s.Declaration.BorderBottomLeftRadius = Side is Side.Top or Side.Right ? radius : 0;
            s.Declaration.BorderBottomRightRadius = Side is Side.Top or Side.Left ? radius : 0;
        });
        if (Scrollable) Scroll(Panel);
    }

    protected override void Update(ShadTheme t)
    {
        if (Inline) { DrawPanel(t); return; }
        if (!ShowTrigger) Show(RootNode, false);
        else if (HasSlot("trigger") || HasSlot("trigger-label")) Region(RootNode, t, 0);
        else
        {
            Arena.SetText(RootNode, Caption);
            ActionStyle(RootNode, outline: true, name: AriaLabel ?? Caption);
        }
        DrawTrigger(t);
        // Open and Close move keyboard focus synchronously. The resulting blur/focus
        // events repaint the trigger before the manager returns the new entry.
        if (_transition || _detaching) return;
        _transition = true;
        try
        {
            if (!Open) { _pending = false; Entry?.Close(); }
            else if (Entry == null) ShowPopup();
            else if (Entry.IsOpen && Arena.IsAlive(Panel)) DrawPanel(t);
        }
        finally { _transition = false; }
    }

    protected virtual void DrawTrigger(ShadTheme t) { }

    protected override void OnUnmounting()
    {
        _detaching = true;
        _contentEvents.Clear();
        Entry?.Close();
        base.OnUnmounting();
    }
}

public class Popover : Popup
{
    public string? Title { get; set; }
    public string? Description { get; set; }
    public string? Content { get; set; }
    public string? Footer { get; set; }
    public bool ShowCloseButton { get; set; } = true;
    public string? CloseLabel { get; set; }
    private NodeId _title, _description, _content, _footer, _close;
    public Popover() { Width = 288; Height = 0; }
    protected override float PopupHeight
    {
        get
        {
            if (Height > 0) return Height;
            var header = Title != null || HasSlot("title") || IsDialog && ShowCloseButton;
            var descr = Description != null || HasSlot("description");
            var body = HasSlot("content") || HasSlot();
            var footer = Footer != null || HasSlot("footer");
            var pad = IsDialog ? 32 : 20;
            var gap = IsDialog ? 12 : 8;
            var actions = this is AlertDialog alert && !footer
                ? 39 + Palette.Metrics.Heights.Default + (Viewport.Width < 640 && alert.ShowCancel ? Palette.Metrics.Heights.Default + 8 : 0)
                : 0;
            return Math.Max(40, pad + (header ? 20 + gap : 0) + (descr ? 20 + gap : 0) +
                (body ? 32 : Content != null ? 20 : -gap) + (footer ? 36 + gap : 0) +
                (this is Drawer ? 15 : 0) + actions);
        }
    }
    protected override void BuildPanel(ref ComponentMountContext ctx, NodeId panel, ref DisposableBag d)
    {
        var header = Child(ref ctx, panel, Key("header"));
        _close = NodeId.None;
        _title = Part(ref ctx, header, ref d, "title", Title, Key("title"));
        if (ShowCloseButton && (IsDialog || Kind == OverlayKind.Toast) || this is Toast { Message: not null })
        {
            _close = IconAction(ref ctx, header, ref d, "close", LucideX.Data, Close, "close-icon");
            if (this is Toast { CloseOnLeft: true } && !_title.IsNone) Arena.MoveBefore(header, _close, _title);
        }
        if (_close.IsNone && _title.IsNone) Show(header, false);
        Style(header, s => s.FlexRow().AlignCenter().Gap(8));
        _description = Part(ref ctx, panel, ref d, "description", Description ?? (this is Toast { Message: not null } ? "" : null), Key("description"));
        _content = Part(ref ctx, panel, ref d, "content", Content, Key("content"), true);
        _footer = Part(ref ctx, panel, ref d, "footer", Footer, Key("footer"));
    }
    protected override void DrawPanel(ShadTheme t)
    {
        base.DrawPanel(t);
        UpdateText(_title, Title);
        UpdateText(_description, Description);
        UpdateText(_content, Content);
        UpdateText(_footer, Footer);
        if (this is Toast)
        {
            if (!_description.IsNone) Show(_description, Description != null || HasSlot("description"));
            if (!_close.IsNone) Show(_close, ShowCloseButton);
        }
        var centered = Viewport.Width < 640 && this is Dialog or Drawer;
        if (!_title.IsNone) Style(_title, s =>
        {
            s.FlexGrow(1).FontSize(IsDialog ? 16 : 14).FontWeight(600);
            if (centered) { s.FlexRow().AlignCenter().JustifyCenter(); s.Declaration.TextAlign = CssTextAlign.Center; }
            if (this is Toast toast)
            {
                toast.TitleStyle?.Invoke(s);
                toast.Message?.TitleStyle?.Invoke(s);
            }
        });
        if (!_description.IsNone) Style(_description, s =>
        {
            s.FontSize(14).Color(t.MutedForeground);
            if (this is Toast toast)
            {
                toast.DescriptionStyle?.Invoke(s);
                toast.Message?.DescriptionStyle?.Invoke(s);
            }
            if (centered) { s.FlexRow().AlignCenter().JustifyCenter(); s.Declaration.TextAlign = CssTextAlign.Center; }
        });
        if (!_close.IsNone)
        {
            SetControlState(_close, SemanticsRole.Button, CloseLabel ?? Local("关闭", "Close"));
            Style(_close, s =>
            {
                s.FlexRow().Width(20).Height(20).AlignCenter().JustifyCenter().FontSize(17).Color(t.MutedForeground);
                FocusRing(s, t, _close);
            });
        }
        if (!_footer.IsNone) Style(_footer, s => s.FlexRow().AlignCenter().Gap(8));
    }
}

public class Dialog : Popover
{
    public Dialog() { Width = 480; Height = 0; Modal = true; }
    protected override OverlayKind Kind => OverlayKind.Modal;
}

public sealed class AlertDialog : Dialog
{
    public string? ConfirmLabel { get; set; }
    public string? CancelLabel { get; set; }
    public Action? OnConfirm { get; set; }
    public Action? OnCancel { get; set; }
    private NodeId _confirm, _cancel, _actions;
    public bool ShowCancel { get; set; } = true;
    public bool Anchored { get; set; }
    protected override OverlayKind Kind => Anchored ? OverlayKind.Popover : OverlayKind.Modal;
    public AlertDialog() { DismissOnOutside = false; ShowCloseButton = false; Width = 320; }
    internal void FocusCancel()
    {
        if (ShowCancel && !_cancel.IsNone && Arena.IsAlive(_cancel))
        {
            Window?.Focus.Focus(_cancel, FocusOrigin.Keyboard);
            ActionStyle(_cancel, outline: true);
            ActionStyle(_confirm, selected: true);
        }
    }
    protected override void BuildPanel(ref ComponentMountContext ctx, NodeId panel, ref DisposableBag d)
    {
        base.BuildPanel(ref ctx, panel, ref d);
        if (HasSlot("footer") || Footer != null) return;
        var row = _actions = Child(ref ctx, panel, Key("actions"));
        var stack = Viewport.Width < 640;
        _cancel = ActionNode(ref ctx, row, "cancel", "", () => { Close(); OnCancel?.Invoke(); });
        _confirm = ActionNode(ref ctx, row, "confirm", "", () => { Close(); OnConfirm?.Invoke(); });
        if (stack) Arena.MoveBefore(row, _confirm, _cancel);
        MountSlot("confirm-label", ref ctx, _confirm, ref d);
        MountSlot("cancel-label", ref ctx, _cancel, ref d);
    }
    protected override void DrawPanel(ShadTheme t)
    {
        base.DrawPanel(t);
        if (_cancel.IsNone) return;
        Style(_actions, s =>
        {
            if (Viewport.Width < 640) s.FlexColumn();
            else { s.FlexRow().AlignCenter(); s.Declaration.JustifyContent = 2; }
            s.Gap(Viewport.Width < 640 ? 16 : 8).Padding(16).BorderColor(t.Border);
            s.Declaration.Margin = new EdgeInsets(6, -16, -16, -16);
            s.Declaration.Border = new EdgeInsets(1, 0, 0, 0);
            if (t.Style == ShadStyle.Nova) s.Background(t.Muted.WithAlpha(0.5f));
        });
        if (!HasSlot("cancel-label")) Arena.SetText(_cancel, CancelLabel ?? Local("取消", "Cancel"));
        if (!HasSlot("confirm-label")) Arena.SetText(_confirm, ConfirmLabel ?? Local("确认", "Confirm"));
        Show(_cancel, ShowCancel);
        ActionStyle(_cancel, outline: true);
        ActionStyle(_confirm, selected: true);
    }
}

public class Sheet : Popover
{
    public Sheet() { Side = Side.Right; Width = 384; Height = 280; Modal = true; }
    protected override float PopupWidth => Math.Min(Width, Viewport.Width * 0.75f);
    protected override OverlayKind Kind => OverlayKind.Drawer;
}

public sealed class Drawer : Sheet
{
    public float[] SnapPoints { get; set; } = [];
    public string[] SnapLengths { get; set; } = [];
    public string? ActiveSnapLength { get; set; }
    public Action<string>? SnapLengthChanged { get; set; }
    public float RootFontSize { get; set; } = 16;

    public float ResolveSnapLength(string length, float viewport)
    {
        var token = length.Trim();
        var rem = token.EndsWith("rem", StringComparison.OrdinalIgnoreCase);
        var px = token.EndsWith("px", StringComparison.OrdinalIgnoreCase);
        var number = rem ? token[..^3] : px ? token[..^2] : token;
        if (!float.TryParse(number, System.Globalization.NumberStyles.Float, System.Globalization.CultureInfo.InvariantCulture,
                out var value) || value < 0 || !float.IsFinite(value)) return float.NaN;
        value *= rem ? RootFontSize : px || value > 1 ? 1 : viewport;
        return float.IsFinite(value) && value >= 0 ? MathF.Round(value, MidpointRounding.AwayFromZero) : float.NaN;
    }
    private static string Token(float n) => n.ToString(System.Globalization.CultureInfo.InvariantCulture);
    private (string Key, float Size)[] Points
    {
        get
        {
            var extent = Extent;
            var points = new List<(string Key, float Size)>();
            foreach (var key in SnapLengths.Concat(SnapPoints.Select(Token)))
            {
                var size = Math.Min(extent, ResolveSnapLength(key, extent));
                if (float.IsFinite(size) && !points.Any(point => Math.Abs(point.Size - size) <= 1))
                    points.Add((key, size));
            }
            return points.OrderBy(p => p.Size).ToArray();
        }
    }
    private float CurrentSize
    {
        get
        {
            var size = ResolveSnapLength(ActiveSnapLength ?? Token(SnapPoint), Extent);
            return float.IsFinite(size) ? Math.Min(Extent, size) : Extent;
        }
    }
    public float SnapPoint { get; set; } = 1;
    public Action<float>? SnapPointChanged { get; set; }
    public bool SnapToSequentialPoints { get; set; }
    private LayoutRect _full;
    private NodeId _grip;
    private float Extent => Side is Side.Left or Side.Right ? Viewport.Width : Viewport.Height;
    protected override LayoutRect AdjustBounds(LayoutRect box)
    {
        _full = box;
        if (Points.Length == 0) return box;
        var size = CurrentSize;
        return Side switch
        {
            Side.Left => new(0, 0, size, box.Height),
            Side.Right => new(Extent - size, 0, size, box.Height),
            Side.Top => new(0, 0, box.Width, size),
            _ => new(0, Extent - size, box.Width, size)
        };
    }
    protected override void DrawPanel(ShadTheme t)
    {
        base.DrawPanel(t);
        Style(_grip, s => s.Width(100).Height(t.Style == ShadStyle.Maia ? 6 : 4).Background(t.Muted).BorderRadius(4));
        if (Entry != null && Points.Length != 0)
        {
            Window?.Overlays.SetOverlayRect(Entry, AdjustBounds(_full));
            Arena.MarkDirty(Entry.ContentNode, DirtyFlags.Layout);
        }
    }
    public Drawer() { Side = Side.Bottom; ShowCloseButton = false; Height = 0; }
    protected override void BuildPanel(ref ComponentMountContext ctx, NodeId panel, ref DisposableBag d)
    {
        var handle = Child(ref ctx, panel, Key("handle"));
        // Keep a full-width drag target separate from the small visual indicator.
        Style(handle, s => s.FlexColumn().AlignCenter().Height(8));
        _grip = Child(ref ctx, handle, Key("grip"));
        Arena.SetBoundaries(_grip, NodeBoundaryFlags.IgnoreHitTest);
        var start = 0f;
        float Position(RoutedEvent e) => Side switch
        {
            Side.Left => -e.PointerX, Side.Right => e.PointerX, Side.Top => -e.PointerY, _ => e.PointerY
        };
        Arena.AddEventListener(handle, EventKind.PointerDown, e =>
        {
            start = Position(e);
            Arena.SetPointerCapture(handle, e.PointerId);
        });
        Arena.AddEventListener(handle, EventKind.PointerUp, e =>
        {
            if (!Arena.ReleasePointerCapture(handle, e.PointerId)) return;
            var delta = Position(e) - start;
            var points = Points;
            if (points.Length == 0) { if (delta > 48) Close(); return; }
            var current = CurrentSize;
            if (delta > 48 && current <= points[0].Size) { Close(); return; }
            var nearest = points.MinBy(p => Math.Abs(p.Size - (current - delta)));
            if (SnapToSequentialPoints && Math.Abs(delta) > 16)
            {
                var index = Array.IndexOf(points, points.MinBy(p => Math.Abs(p.Size - current)));
                nearest = points[Math.Clamp(index - Math.Sign(delta), 0, points.Length - 1)];
            }
            if (nearest.Key == (ActiveSnapLength ?? Token(SnapPoint))) return;
            if (SnapLengths.Length > 0 || ActiveSnapLength != null) ActiveSnapLength = nearest.Key;
            SnapLengthChanged?.Invoke(nearest.Key);
            SnapPoint = float.TryParse(nearest.Key, System.Globalization.NumberStyles.Float,
                System.Globalization.CultureInfo.InvariantCulture, out var value) ? value : nearest.Size;
            SnapPointChanged?.Invoke(SnapPoint);
            OnParametersUpdated();
        });
        base.BuildPanel(ref ctx, panel, ref d);
    }
}

public sealed class HoverCard : Popover
{
    public HoverCard() => Width = 256;
    protected override bool Hover => true;
}

public sealed class TooltipSettings
{
    public int DelayDuration { get; set; }
    public int SkipDelayDuration { get; set; } = 300;
    public bool DisableHoverableContent { get; set; }
    public bool DisableClosingTrigger { get; set; }
    public bool IgnoreNonKeyboardFocus { get; set; }
    public bool Disabled { get; set; }
    public string? Content { get; set; }
    private long _lastClosed;
    internal bool Skip => _lastClosed > 0 && Environment.TickCount64 - _lastClosed < SkipDelayDuration;
    internal void Remember() => _lastClosed = Environment.TickCount64;
    internal void Apply(Tooltip tooltip)
    {
        tooltip.Settings = this;
        tooltip.OpenDelay = DelayDuration;
        tooltip.DisableHoverableContent = DisableHoverableContent;
        tooltip.DisableClosingTrigger = DisableClosingTrigger;
        tooltip.IgnoreNonKeyboardFocus = IgnoreNonKeyboardFocus;
        tooltip.Disabled = Disabled || tooltip.Disabled;
        if (string.IsNullOrEmpty(tooltip.Content)) tooltip.Content = Content;
    }
}

public sealed class Tooltip : Popover
{
    internal TooltipSettings? Settings { get; set; }
    public Tooltip() { Width = 0; Height = 28; Offset = 12; Side = Side.Top; }
    protected override float PopupWidth => Width > 0 ? Width : Math.Clamp(24 + (Content ?? "").Sum(c => c < 128 ? 7 : 12), 48, 360);
    protected override bool Hover => true;
    protected override OverlayKind Kind => OverlayKind.Tooltip;
    protected override void DrawPanel(ShadTheme t)
    {
        base.DrawPanel(t);
        Style(Panel, s => s.FlexColumn().FlexGrow(1).JustifyCenter().AlignCenter().Padding(2, 8).FontSize(12)
            .BorderRadius(t.ControlRadius).Background(t.Foreground).Color(t.Background));
    }
}

public enum ToastPlacement { TopLeft, TopCenter, TopRight, BottomLeft, BottomCenter, BottomRight }
public enum ToastPriority { Foreground, Background }

public class Toast : Popover
{
    public ToastPlacement? PlacementOverride { get; set; }
    public ToastPriority Priority { get; set; }
    public bool CloseOnLeft { get; set; }
    public Side[] SwipeDirections { get; set; } = [Side.Left, Side.Right];
    public string? ContainerAriaLabel { get; set; }
    public bool Loading { get; set; }
    public double Duration { get; set; } = 3500;
    public Variant Variant { get; set; }
    public bool PauseOnHover { get; set; } = true;
    public bool Swipe { get; set; } = true;
    public float SwipeThreshold { get; set; } = 48;
    public float Margin { get; set; } = 16;
    internal float StackOffset { get; set; }
    public string? ActionLabel { get; set; }
    public Action? OnAction { get; set; }
    public Action? OnPause { get; set; }
    public Action? OnResume { get; set; }
    public Action? SwipeStart { get; set; }
    public Action<float>? SwipeMove { get; set; }
    public Action? SwipeCancel { get; set; }
    public Action? SwipeEnd { get; set; }
    private bool _paused;
    private NodeId _action, _cancel;
    private ConditionalSlot? _icon;
    private double _remaining;
    public ToastMessage? Message { get; set; }
    public string? CancelLabel { get; set; }
    public Action? OnCancel { get; set; }
    public Action<InlineStyleBuilder>? TitleStyle { get; set; }
    public Action<InlineStyleBuilder>? DescriptionStyle { get; set; }
    public Action<InlineStyleBuilder>? ActionStyleOverride { get; set; }
    public Action<InlineStyleBuilder>? CancelStyle { get; set; }
    private int _key;
    private Action? _detach;
    private Action? _restore;

    protected override void CustomizePart(NodeId node, InlineStyleBuilder style)
    {
        base.CustomizePart(node, style);
        if (node == Panel) Message?.Style?.Invoke(style);
        if (node == _action) { ActionStyleOverride?.Invoke(style); Message?.ActionStyle?.Invoke(style); }
        if (node == _cancel) { CancelStyle?.Invoke(style); Message?.CancelStyle?.Invoke(style); }
    }
    internal Action? StackChanged { get; set; }
    internal void AttachMessage(ToastMessage item, bool rich = true)
    {
        _detach?.Invoke();
        Message = item;
        var duration = Duration;
        var showClose = ShowCloseButton;
        var swipe = Swipe;
        var action = ActionLabel;
        var cancel = CancelLabel;
        var variant = Variant;
        var loading = Loading;
        _restore = () =>
        {
            Duration = duration; ShowCloseButton = showClose; Swipe = swipe;
            ActionLabel = action; CancelLabel = cancel; Variant = variant; Loading = loading;
        };
        void Apply()
        {
            Duration = item.Duration ?? duration;
            Variant = rich ? item.Variant ?? variant : Variant.Default;
            Loading = item.Loading;
            Swipe = item.Swipe ?? swipe;
            ShowCloseButton = item.CloseButton ?? showClose;
            Title = item.Title;
            Description = item.Description;
            ActionLabel = item.ActionLabel ?? action;
            CancelLabel = item.CancelLabel ?? cancel;
            _key = item.UpdateKey;
            RestartTimer();
            item.Remaining = _remaining;
        }
        void UpdateNotification()
        {
            if (!item.Open) { Close(); return; }
            if (_key != item.UpdateKey) Apply();
            if (_paused != item.Paused)
            {
                _paused = item.Paused;
                if (_paused) OnPause?.Invoke(); else OnResume?.Invoke();
            }
            OnParametersUpdated();
            if (Entry != null) Reposition();
            StackChanged?.Invoke();
        }
        Apply();
        item.Changed += UpdateNotification;
        _detach = () => item.Changed -= UpdateNotification;
    }
    internal void Finish()
    {
        var item = Message;
        if (item == null) return;
        _detach?.Invoke();
        _detach = null;
        _restore?.Invoke();
        _restore = null;
        Message = null;
        item.Remove();
        StackChanged?.Invoke();
    }
    internal float Extent => PopupHeight;
    internal void Reposition()
    {
        if (Entry != null) Window?.Overlays.SetOverlayRect(Entry, ToastBounds(Viewport, PopupWidth, PopupHeight));
    }
    internal void RestartTimer() { _paused = Message?.Paused == true; _remaining = Duration; }
    public Toast() { Width = 448; Height = 76; Side = Side.Top; }
    protected override float PopupHeight => Height + (ActionLabel != null || HasSlot("action") ? 40 : 0) + (CancelLabel != null ? 40 : 0);
    protected override LayoutRect ToastBounds(LayoutRect view, float width, float height)
    {
        var corner = PlacementOverride ?? (Side == Side.Top ? ToastPlacement.TopRight :
            Side == Side.Left ? ToastPlacement.BottomLeft : ToastPlacement.BottomRight);
        var top = corner is ToastPlacement.TopLeft or ToastPlacement.TopCenter or ToastPlacement.TopRight;
        var x = corner switch
        {
            ToastPlacement.TopLeft or ToastPlacement.BottomLeft => Margin,
            ToastPlacement.TopCenter or ToastPlacement.BottomCenter => (view.Width - width) / 2,
            _ => view.Width - width - Margin
        };
        return new(Math.Clamp(x, 0, Math.Max(0, view.Width - width)),
            Math.Clamp(top ? Margin + StackOffset : view.Height - height - Margin - StackOffset, 0, Math.Max(0, view.Height - height)), width, height);
    }
    protected override void DrawPanel(ShadTheme t)
    {
        base.DrawPanel(t);
        _icon?.Update(Loading ? -10 : (int)Variant, GetSlot(Loading ? "loading-icon" : Variant switch
        {
            Variant.Success => "success-icon", Variant.Warning => "warning-icon",
            Variant.Destructive => "error-icon", _ => "info-icon"
        }));
        if (!_action.IsNone)
        {
            Arena.SetText(_action, ActionLabel);
            Show(_action, ActionLabel != null);
            ActionStyle(_action, outline: true, name: Message?.ActionAlt ?? ActionLabel);
        }
        if (!_cancel.IsNone)
        {
            Arena.SetText(_cancel, CancelLabel);
            Show(_cancel, CancelLabel != null);
            ActionStyle(_cancel);
        }
        SemanticsTree.SetSemantics(Arena, Panel, new SemanticsOverride(SemanticsRole.Group, ContainerAriaLabel ?? Title,
            Description, Priority == ToastPriority.Foreground ? Local("通知", "Notification") : Local("后台通知", "Background notification")));
        if (Variant != Variant.Default)
        {
            Style(Panel, s => s.FlexColumn().Gap(8).FlexGrow(1).Padding(12).BorderRadius(t.Radius)
                .Color(t.Foreground).Background(t.Popover).Border(1, t.Status(Variant)).BoxShadow(Shadow));
        }
    }
    protected override float PopupWidth => Math.Min(Width, Viewport.Width - 32);
    protected override OverlayKind Kind => OverlayKind.Toast;
    protected override void BuildPanel(ref ComponentMountContext ctx, NodeId panel, ref DisposableBag d)
    {
        _remaining = Duration;
        _paused = false;
        _action = NodeId.None;
        base.BuildPanel(ref ctx, panel, ref d);
        _icon = Branch(panel, ref d);
        _cancel = NodeId.None;
        if (!MountSlot("action", ref ctx, panel, ref d) && (ActionLabel != null || Message != null))
            _action = ActionNode(ref ctx, panel, "action", ActionLabel ?? "", () =>
            {
                var handler = Message?.OnAction ?? OnAction;
                if (Message?.CloseOnAction != false) Close();
                handler?.Invoke();
            });
        if (CancelLabel != null || Message != null)
            _cancel = ActionNode(ref ctx, panel, "cancel", CancelLabel ?? "", () =>
            {
                var handler = Message?.OnCancel ?? OnCancel;
                Close();
                handler?.Invoke();
            });
        Arena.AddEventListener(panel, EventKind.PointerEnter, e =>
        {
            if (!_paused && PauseOnHover) { if (Message != null) Message.Pause(); else { _paused = true; OnPause?.Invoke(); } }
        });
        Arena.AddEventListener(panel, EventKind.PointerLeave, e =>
        {
            if (_paused) { if (Message != null) Message.Resume(); else { _paused = false; OnResume?.Invoke(); } }
        });
        float start = 0, startY = 0;
        float Distance(RoutedEvent e)
        {
            var dx = e.PointerX - start;
            var dy = e.PointerY - startY;
            var direction = Math.Abs(dx) >= Math.Abs(dy) ? (dx > 0 ? Side.Right : Side.Left) : dy > 0 ? Side.Bottom : Side.Top;
            return SwipeDirections.Contains(direction) ? (direction is Side.Left or Side.Right ? dx : dy) : 0;
        }
        Arena.AddEventListener(panel, EventKind.PointerDown, e =>
        {
            if (!Swipe || Arena.GetTag(e.Target) == ElementTag.Button) return;
            startY = e.PointerY;
            start = e.PointerX;
            Arena.SetPointerCapture(panel, e.PointerId);
            SwipeStart?.Invoke();
        });
        Arena.AddEventListener(panel, EventKind.PointerMove, e =>
        {
            if (Arena.HasPointerCapture(panel, e.PointerId)) SwipeMove?.Invoke(Distance(e));
        });
        Arena.AddEventListener(panel, EventKind.PointerCancel, e => { Arena.ReleasePointerCapture(panel, e.PointerId); SwipeCancel?.Invoke(); });
        Arena.AddEventListener(panel, EventKind.PointerUp, e =>
        {
            if (!Arena.ReleasePointerCapture(panel, e.PointerId)) return;
            if (Math.Abs(Distance(e)) < SwipeThreshold) SwipeCancel?.Invoke();
            else { SwipeEnd?.Invoke(); Close(); }
        });
    }
    protected override void OnMounted()
    {
        if (Message != null && _detach == null) { AttachMessage(Message); Open = Message.Open; }
        base.OnMounted();
        WatchFrames(ms =>
        {
            _remaining = Math.Max(0, _remaining - ms);
            if (Message != null) Message.Remaining = _remaining;
            if (_remaining <= 0) Close();
        }, () => Open && !Loading && Duration > 0 && double.IsFinite(Duration) && !_paused);
    }
    protected override void OnUnmounting()
    {
        Finish();
        base.OnUnmounting();
    }
}

public sealed class Toaster : Toast
{
    public Toaster() { Side = Side.Bottom; }
    public bool RichColors { get; set; } = true;
    public ToastManager? Manager { get; set; }
    public bool Invert { get; set; }
    public bool Expand { get; set; }
    public int VisibleToasts { get; set; } = 1;
    public int Gap { get; set; } = 8;
    public VirtualKey Hotkey { get; set; } = VirtualKey.None;
    public KeyModifiers HotkeyModifiers { get; set; } = KeyModifiers.None;
    public Action<Toast>? ToastOptions { get; set; }
    private readonly List<Toast> _siblings = [];
    private readonly Queue<ToastMessage> _queue = new();
    private int _serial;
    private bool _restack;
    private void QueueRestack() => _restack = true;
    public void Notify(string title, string? description = null) => Notify(title, description, Variant.Default);
    public void Notify(string title, string? description, Variant variant) =>
        Add(new ToastMessage(title) { Description = description, Variant = variant });
    private IEnumerable<ToastMessage> Messages() => _queue.Concat(_siblings.Prepend(this).Select(t => t.Message).OfType<ToastMessage>());
    public ToastMessage Add(ToastMessage item)
    {
        if (Messages().FirstOrDefault(m => m.Id == item.Id && m.Open) is { } found) { found.Merge(item); return found; }
        _queue.Enqueue(item);
        if (!Open || _siblings.Count + 1 < VisibleToasts) Next();
        return item;
    }
    public void Dismiss(string? id = null)
    {
        foreach (var item in Messages().Where(m => id == null || m.Id == id).ToArray())
        {
            if (_queue.Contains(item)) item.Remove();
            else item.Dismiss();
        }
    }
    private void Next()
    {
        if (RootNode.IsNone) return;
        while (_queue.TryPeek(out var closed) && !closed.Open) _queue.Dequeue().Remove();
        if (!_queue.TryDequeue(out var message)) return;
        if (Open)
        {
            var child = new Toast
            {
                Title = message.Title, Description = message.Description, Side = Side,
                Id = Key($"toast-{_serial++}"), Theme = Theme, Duration = _defaults.Duration,
                ShowCloseButton = _defaults.CloseButton, StackChanged = QueueRestack,
                StackOffset = (_siblings.Count + 1) * (Expand ? Height + Gap : 14), Margin = Margin,
                PauseOnHover = PauseOnHover, Swipe = _defaults.Swipe, SwipeThreshold = SwipeThreshold,
                SwipeDirections = SwipeDirections, Priority = Priority, CloseOnLeft = CloseOnLeft,
                ContainerAriaLabel = ContainerAriaLabel, PlacementOverride = PlacementOverride
            };
            foreach (var part in new[] { "success-icon", "warning-icon", "error-icon", "info-icon", "loading-icon", "close-icon" })
                if (HasSlot(part)) child.SetSlot(part, GetSlot(part));
            ToastOptions?.Invoke(child);
            child.AttachMessage(message, RichColors);
            _siblings.Add(child);
            MountChild(child, Arena, RootNode);
            child.SetOpen(true);
            Restack();
            return;
        }
        AttachMessage(message, RichColors);
        SetOpen(true);
        Restack();
    }
    private void Restack()
    {
        _restack = false;
        float offset = Open ? Expand ? Extent + Gap : 14 : 0;
        foreach (var child in _siblings.Where(t => t.Open))
        {
            child.StackOffset = offset;
            child.Reposition();
            offset += Expand ? child.Extent + Gap : 14;
        }
    }
    private (double Duration, bool CloseButton, bool Swipe) _defaults;
    protected override void OnMounted()
    {
        if (Invert) Theme = Palette.IsDark ? ShadTheme.Light : ShadTheme.Dark;
        StackChanged = QueueRestack;
        _defaults = (Duration, ShowCloseButton, Swipe);
        ToastOptions?.Invoke(this);
        base.OnMounted();
        Manager?.Attach(this);
        if (Window is { } window)
        {
            var arena = Arena;
            void OnKey(RoutedEvent e)
            {
                if (!Open || Hotkey == VirtualKey.None || (VirtualKey)e.KeyCode != Hotkey || e.Modifiers != HotkeyModifiers) return;
                var order = window.Focus.GetTabOrder(Panel);
                if (order.Length > 0) { Consume(e); window.Focus.Focus(order[0], FocusOrigin.Keyboard); }
            }
            arena.AddEventListener(window.Root, EventKind.KeyDown, OnKey, true);
            AddDisposable(new ActionDisposable(() => arena.RemoveEventListener(window.Root, EventKind.KeyDown, OnKey, true)));
        }
        WatchFrames(ms =>
        {
            foreach (var child in _siblings.Where(x => !x.Open).ToArray())
            {
                _siblings.Remove(child);
                UnmountChild(child, Arena);
            }
            Restack();
            if (!Open || _siblings.Count + 1 < VisibleToasts) Next();
        }, () => _restack || _siblings.Any(x => !x.Open) || _queue.Count > 0 && (!Open || _siblings.Count + 1 < VisibleToasts));
    }
    protected override void OnUnmounting()
    {
        Manager?.Detach(this);
        _siblings.Clear();
        while (_queue.TryDequeue(out var item)) item.Remove();
        base.OnUnmounting();
    }
}
