using WowUI.Controls;
using WowUI.Core;

namespace shadcn;

public enum Side { Left, Right, Top, Bottom }

/// <summary>The trigger stays in flow. The portal manager owns the open subtree and focus restoration.</summary>
public abstract partial class Popup : ShadControl
{
    internal LayoutRect AdjustBoundsCore(LayoutRect bounds) => AdjustBounds(bounds);
    internal NodeId AnchorCore => Anchor;
    internal byte BackdropAlphaCore => BackdropAlpha;
    internal void BuildPanelCore(ref ComponentMountContext ctx, NodeId panel, ref DisposableBag d) =>
        BuildPanel(ref ctx, panel, ref d);
    internal string CaptionCore => Caption;
    internal bool ClickOpensCore => ClickOpens;
    internal bool ContextOnlyCore => ContextOnly;
    internal void DrawPanelCore(ShadTheme t) => DrawPanel(t);
    internal void DrawTriggerCore(ShadTheme t) => DrawTrigger(t);
    internal void FillPanelCore(InlineStyleBuilder style) => FillPanel(style);
    internal bool HoverCore => Hover;
    internal bool InlineCore => Inline;
    internal bool IsDialogCore => IsDialog;
    internal OverlayKind KindCore => Kind;
    internal NodeId PanelCore { get => Panel; set => Panel = value; }
    internal OverlayPlacement PlacementCore => Placement;
    internal float PopupHeightCore => PopupHeight;
    internal float PopupWidthCore => PopupWidth;
    internal bool ShowBackdropCore => ShowBackdrop;
    internal bool ShowTriggerCore => ShowTrigger;
    internal LayoutRect ToastBoundsCore(LayoutRect view, float width, float height) => ToastBounds(view, width, height);
    internal LayoutRect ViewportCore => Viewport;
    internal void BasePopupOnMounted() => base.OnMounted();
    internal void BasePopupOnUnmounting() => base.OnUnmounting();

    public bool Open { get; set; }
    public Action<bool>? OpenChanged { get; set; }
    public string Trigger { get; set; } = "";
    public float Width { get; set; } = 280;
    public float Height { get; set; } = 160;
    public bool DismissOnOutside { get; set; } = true;
    public Side Side { get; set; } = Side.Bottom;
    public OverlayEntry? Entry { get; internal set; }

    protected virtual OverlayKind Kind => logic.kind(this);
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
    public void OnContent(EventKind kind, Action<RoutedEvent> handler, bool capture = false) =>
        logic.onContent(this, kind, handler, capture);
    public Action<InlineStyleBuilder>? ContentStyle { get; set; }

    protected override void CustomizePart(NodeId node, InlineStyleBuilder style) =>
        logic.customizePart(this, node, style);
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
    protected bool IsDialog => logic.isDialog(this);
    protected virtual bool ShowBackdrop => logic.showBackdrop(this);
    protected virtual byte BackdropAlpha => logic.backdropAlpha(this);
    protected virtual float PopupWidth => logic.popupWidth(this);
    protected virtual OverlayPlacement Placement => logic.placement(this);
    protected virtual bool Hover => logic.hover(this);
    protected virtual bool ContextOnly => logic.contextOnly(this);
    protected virtual NodeId Anchor => logic.anchor(this);
    protected virtual float PopupHeight => logic.popupHeight(this);
    protected virtual string Caption => logic.caption(this);
    protected virtual bool ShowTrigger => logic.showTrigger(this);
    protected virtual bool Inline => logic.inline(this);
    public bool UnmountOnHide { get; set; } = true;

    protected virtual bool ClickOpens => logic.clickOpens(this);
    protected override ElementTag Tag => logic.tag(this);
    protected NodeId Panel { get; private set; }

    protected LayoutRect Viewport => logic.viewport(this);

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);

    protected override void OnMounted() =>
        logic.onMounted(this);

    public void SetOpen(bool value) =>
        logic.setOpen(this, value);
    public void Close() =>
        logic.close(this);

    protected virtual LayoutRect ToastBounds(LayoutRect view, float width, float height) =>
        logic.toastBounds(this, view, width, height);

    protected virtual LayoutRect AdjustBounds(LayoutRect bounds) =>
        logic.adjustBounds(this, bounds);

    protected void FillPanel(InlineStyleBuilder style) =>
        logic.fillPanel(this, style);
    protected abstract void BuildPanel(ref ComponentMountContext ctx, NodeId panel, ref DisposableBag d);
    protected virtual void DrawPanel(ShadTheme t) =>
        logic.drawPanel(this, t);

    protected override void Update(ShadTheme t) =>
        logic.update(this, t);

    protected virtual void DrawTrigger(ShadTheme t) =>
        logic.drawTrigger(this, t);

    protected override void OnUnmounting() =>
        logic.onUnmounting(this);
}

public partial class Popover : Popup
{
    internal void BasePopoverDrawPanel(ShadTheme t) => base.DrawPanel(t);

    public string? Title { get; set; }
    public string? Description { get; set; }
    public string? Content { get; set; }
    public string? Footer { get; set; }
    public bool ShowCloseButton { get; set; } = true;
    public string? CloseLabel { get; set; }
    public Popover() => logic.initializeDefaults(this);
    protected override float PopupHeight => logic.popupHeight(this);

    protected override void BuildPanel(ref ComponentMountContext ctx, NodeId panel, ref DisposableBag d) =>
        logic.buildPanel(this, ref ctx, panel, ref d);
    protected override void DrawPanel(ShadTheme t) =>
        logic.drawPanel(this, t);
}

public class Dialog : Popover
{
    public Dialog() => impl.PopoverKt.dialogDefaults(this);
    protected override OverlayKind Kind => impl.PopoverKt.dialogKind(this);
}

public sealed partial class AlertDialog : Dialog
{
    internal void BaseAlertDialogBuildPanel(ref ComponentMountContext ctx, NodeId panel, ref DisposableBag d) =>
        base.BuildPanel(ref ctx, panel, ref d);
    internal void BaseAlertDialogDrawPanel(ShadTheme t) => base.DrawPanel(t);

    public string? ConfirmLabel { get; set; }
    public string? CancelLabel { get; set; }
    public Action? OnConfirm { get; set; }
    public Action? OnCancel { get; set; }
    public bool ShowCancel { get; set; } = true;
    public bool Anchored { get; set; }

    protected override OverlayKind Kind => logic.kind(this);
    public AlertDialog() => logic.initializeDefaults(this);
    internal void FocusCancel() =>
        logic.focusCancel(this);
    protected override void BuildPanel(ref ComponentMountContext ctx, NodeId panel, ref DisposableBag d) =>
        logic.buildPanel(this, ref ctx, panel, ref d);
    protected override void DrawPanel(ShadTheme t) =>
        logic.drawPanel(this, t);
}

public class Sheet : Popover
{
    public Sheet() => impl.PopoverKt.sheetDefaults(this);
    protected override float PopupWidth => impl.PopoverKt.sheetPopupWidth(this);
    protected override OverlayKind Kind => impl.PopoverKt.sheetKind(this);
}

public sealed partial class Drawer : Sheet
{
    internal void BaseDrawerBuildPanel(ref ComponentMountContext ctx, NodeId panel, ref DisposableBag d) =>
        base.BuildPanel(ref ctx, panel, ref d);
    internal void BaseDrawerDrawPanel(ShadTheme t) => base.DrawPanel(t);

    public float[] SnapPoints { get; set; } = [];
    public string[] SnapLengths { get; set; } = [];
    public string? ActiveSnapLength { get; set; }
    public Action<string>? SnapLengthChanged { get; set; }
    public float RootFontSize { get; set; } = 16;

    public float ResolveSnapLength(string length, float viewport) =>
        logic.resolveSnapLength(this, length, viewport);
    internal static string Token(float n) => n.ToString(System.Globalization.CultureInfo.InvariantCulture);
    public float SnapPoint { get; set; } = 1;
    public Action<float>? SnapPointChanged { get; set; }
    public bool SnapToSequentialPoints { get; set; }
    internal float Extent => logic.extent(this);
    protected override LayoutRect AdjustBounds(LayoutRect box) =>
        logic.adjustBounds(this, box);
    protected override void DrawPanel(ShadTheme t) =>
        logic.drawPanel(this, t);
    public Drawer() => logic.initializeDefaults(this);
    protected override void BuildPanel(ref ComponentMountContext ctx, NodeId panel, ref DisposableBag d) =>
        logic.buildPanel(this, ref ctx, panel, ref d);
}

public sealed class HoverCard : Popover
{
    public HoverCard() => impl.PopoverKt.hoverCardDefaults(this);
    protected override bool Hover => impl.PopoverKt.hoverCardHover(this);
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
    internal void Apply(Tooltip tooltip) => impl.PopoverKt.applyTooltip(this, tooltip);
}

public sealed class Tooltip : Popover
{
    internal void BaseTooltipDrawPanel(ShadTheme t) => base.DrawPanel(t);

    internal TooltipSettings? Settings { get; set; }
    public Tooltip() => impl.PopoverKt.tooltipDefaults(this);
    protected override float PopupWidth => impl.PopoverKt.tooltipPopupWidth(this);
    protected override bool Hover => impl.PopoverKt.tooltipHover(this);
    protected override OverlayKind Kind => impl.PopoverKt.tooltipKind(this);
    protected override void DrawPanel(ShadTheme t) =>
        impl.PopoverKt.tooltipDrawPanel(this, t);
}

public enum ToastPlacement { TopLeft, TopCenter, TopRight, BottomLeft, BottomCenter, BottomRight }
public enum ToastPriority { Foreground, Background }

public partial class Toast : Popover
{
    internal void BaseToastBuildPanel(ref ComponentMountContext ctx, NodeId panel, ref DisposableBag d) =>
        base.BuildPanel(ref ctx, panel, ref d);
    internal void BaseToastCustomizePart(NodeId node, InlineStyleBuilder style) => base.CustomizePart(node, style);
    internal void BaseToastDrawPanel(ShadTheme t) => base.DrawPanel(t);
    internal void BaseToastOnMounted() => base.OnMounted();
    internal void BaseToastOnUnmounting() => base.OnUnmounting();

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
    public ToastMessage? Message { get; set; }
    public string? CancelLabel { get; set; }
    public Action? OnCancel { get; set; }
    public Action<InlineStyleBuilder>? TitleStyle { get; set; }
    public Action<InlineStyleBuilder>? DescriptionStyle { get; set; }
    public Action<InlineStyleBuilder>? ActionStyleOverride { get; set; }
    public Action<InlineStyleBuilder>? CancelStyle { get; set; }

    protected override void CustomizePart(NodeId node, InlineStyleBuilder style) =>
        logic.customizePart(this, node, style);
    internal Action? StackChanged { get; set; }
    internal void AttachMessage(ToastMessage item, bool rich = true) =>
        logic.attachMessage(this, item, rich);
    internal void Finish() =>
        logic.finish(this);
    internal float Extent => logic.extent(this);
    internal void Reposition() =>
        logic.reposition(this);
    internal void RestartTimer() =>
        logic.restartTimer(this);
    public Toast() => logic.initializeDefaults(this);
    protected override float PopupHeight => logic.popupHeight(this);
    protected override LayoutRect ToastBounds(LayoutRect view, float width, float height) =>
        logic.toastBounds(this, view, width, height);
    protected override void DrawPanel(ShadTheme t) =>
        logic.drawPanel(this, t);
    protected override float PopupWidth => logic.popupWidth(this);
    protected override OverlayKind Kind => logic.kind(this);
    protected override void BuildPanel(ref ComponentMountContext ctx, NodeId panel, ref DisposableBag d) =>
        logic.buildPanel(this, ref ctx, panel, ref d);
    protected override void OnMounted() =>
        logic.onMounted(this);
    protected override void OnUnmounting() =>
        logic.onUnmounting(this);
}

public sealed partial class Toaster : Toast
{
    internal void BaseToasterOnMounted() => base.OnMounted();
    internal void BaseToasterOnUnmounting() => base.OnUnmounting();

    public Toaster() => logic.initializeDefaults(this);
    public bool RichColors { get; set; } = true;
    public ToastManager? Manager { get; set; }
    public bool Invert { get; set; }
    public bool Expand { get; set; }
    public int VisibleToasts { get; set; } = 1;
    public int Gap { get; set; } = 8;
    public VirtualKey Hotkey { get; set; } = VirtualKey.None;
    public KeyModifiers HotkeyModifiers { get; set; } = KeyModifiers.None;
    public Action<Toast>? ToastOptions { get; set; }

    public void Notify(string title, string? description = null) =>
        logic.notify(this, title, description);
    public void Notify(string title, string? description, Variant variant) =>
        logic.notify(this, title, description, variant);
    public ToastMessage Add(ToastMessage item) =>
        logic.add(this, item);
    public void Dismiss(string? id = null) =>
        logic.dismiss(this, id);

    protected override void OnMounted() =>
        logic.onMounted(this);
    protected override void OnUnmounting() =>
        logic.onUnmounting(this);
}
