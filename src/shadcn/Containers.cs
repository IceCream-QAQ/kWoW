using WowUI.Core;
using WowUI.Style;

namespace shadcn;

public abstract class Container : ShadComponent
{
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        impl.ContainersKt.containerCompose(this, ref ctx, root, ref d);
}

public sealed partial class ConfigProvider : Container
{
    internal void BaseConfigProviderOnUnmounting() => base.OnUnmounting();

    public ConfigProvider() => logic.initializeDefaults(this);
    private Func<string, string?>? _translate;
    public Func<string, string?>? Translate
    {
        get => _translate;
        set { _translate = value; logic.translationChanged(); }
    }
    public void SetTranslation(string key, string value) =>
        logic.setTranslation(this, key, value);
    public string? Resolve(string key, string fallback) =>
        logic.resolve(this, key, fallback);
    public TooltipSettings? TooltipDefaults { get; set; }

    protected override void Update(ShadTheme t) =>
        logic.update(this, t);

    protected override void OnUnmounting() =>
        logic.onUnmounting(this);
}

public sealed class AspectRatio : Container
{
    public float Ratio { get; set; } = 16f / 9f;

    protected override void Update(ShadTheme t) =>
        impl.ContainersKt.aspectRatioUpdate(this, t);
}

public sealed class ButtonGroup : Container
{
    internal void BaseButtonGroupCompose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        base.Compose(ref ctx, root, ref d);
    internal void BaseButtonGroupOnMounted() => base.OnMounted();

    protected override void OnMounted() =>
        impl.ContainersKt.buttonGroupOnMounted(this);
    public bool Vertical { get; set; }
    public bool Separated { get; set; }
    public Func<int, WowComponent>? RenderSeparator { get; set; }

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        impl.ContainersKt.buttonGroupCompose(this, ref ctx, root, ref d);
    protected override void Update(ShadTheme t) =>
        impl.ContainersKt.buttonGroupUpdate(this, t);
}

public enum ScrollbarMode { Auto, Always, Hover, Scroll, Hidden }

public partial class ScrollArea : Container
{
    internal NodeId ScrollContentCore { get => ScrollContent; set => ScrollContent = value; }
    internal void BaseScrollAreaOnMounted() => base.OnMounted();

    public float Height { get; set; } = 180;
    public Action<WowUI.Controls.InlineStyleBuilder>? ViewportStyle { get; set; }
    public Action<WowUI.Controls.InlineStyleBuilder>? ContentStyle { get; set; }
    public PartAttributes? ViewportAttributes { get; set; }
    public PartAttributes? ContentAttributes { get; set; }
    public PartAttributes? SpacerAttributes { get; set; }

    protected override PartAttributes? RootAttributes => logic.rootAttributes(this);
    protected NodeId ScrollContent { get; private set; }
    public float Gap { get; set; } = 8;
    public bool Horizontal { get; set; }
    public bool Vertical { get; set; } = true;
    public ScrollbarMode Type { get; set; } = ScrollbarMode.Hover;
    public int ScrollHideDelay { get; set; } = 600;

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);

    protected override void OnMounted() =>
        logic.onMounted(this);

    protected override ElementTag Tag => logic.tag(this);
    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
    public void ScrollToEnd() =>
        logic.scrollToEnd(this);
}

public enum ScrollOrigin { Start, End, LastAnchor }

public sealed record ScrollPosition(ScrollOrigin? Origin, float Offset)
{
    public static ScrollPosition Start { get; } = new(ScrollOrigin.Start, 0);
    public static ScrollPosition End { get; } = new(ScrollOrigin.End, 0);
    public static ScrollPosition LastAnchor { get; } = new(ScrollOrigin.LastAnchor, 0);
    public static ScrollPosition At(float offset) => new(null, float.IsFinite(offset) ? Math.Max(0, offset) : 0);
}

public sealed partial class MessageScroller : ScrollArea
{
    internal void BaseMessageScrollerCompose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        base.Compose(ref ctx, root, ref d);
    internal void BaseMessageScrollerOnMounted() => base.OnMounted();
    internal void BaseMessageScrollerUpdate(ShadTheme t) => base.Update(t);

    public bool AutoScroll { get; set; } = true;
    public float ScrollPreviousItemPeek { get; set; }
    public ScrollOrigin? InitialPosition { get; set; }
    public string? CurrentAnchorId { get; internal set; }
    public string[] VisibleMessageIds { get; internal set; } = [];
    public Action<string?, string[]>? VisibilityChanged { get; set; }
    internal static readonly ushort MessageClass = CssAtomRegistry.Intern("shad-message");
    internal static readonly ushort AnchorClass = CssAtomRegistry.Intern("shad-message-anchor");
    public ScrollPosition? Position { get; set; }
    public Action<ScrollPosition>? PositionChanged { get; set; }

    public void ScrollTo(float target, bool smooth = false) =>
        logic.scrollTo(this, target, smooth);

    public void ScrollToEdge(bool end, bool smooth = false) =>
        logic.scrollToEdge(this, end, smooth);

    public float EdgeThreshold { get; set; } = 1;
    public bool PreserveScrollOnPrepend { get; set; }
    public float ScrollMargin { get; set; }
    public float? ScrollPosition { get; set; }
    public Action<float>? ScrollPositionChanged { get; set; }
    public bool ShowScrollButton { get; set; }

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);
    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
    protected override void OnMounted() =>
        logic.onMounted(this);
}

public sealed partial class Watermark : Container
{
    internal void BaseWatermarkCompose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        base.Compose(ref ctx, root, ref d);
    internal void BaseWatermarkOnMounted() => base.OnMounted();

    public string Text { get; set; } = "";
    public bool Visible { get; set; } = true;
    public bool Fullscreen { get; set; }
    public float Rotate { get; set; } = -24;
    public int TileWidth { get; set; }
    public int TileHeight { get; set; }

    protected override void OnMounted() =>
        logic.onMounted(this);

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);

    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
}

public sealed partial class ResizablePanelGroup : ShadControl
{
    internal void BaseResizablePanelGroupOnMounted() => base.OnMounted();

    public float Size { get; set; } = 50;
    public float MinSize { get; set; } = 10;
    public float MaxSize { get; set; } = 90;
    public bool Vertical { get; set; }
    public Action<float>? SizeChanged { get; set; }
    public float KeyboardResizeBy { get; set; } = 5;
    public int HandleTabIndex { get; set; }
    public float HitAreaMargin { get; set; }
    public bool Pixels { get; set; }
    public bool ReverseOrder { get; set; }
    public Action<WowUI.Controls.InlineStyleBuilder>? HandleStyle { get; set; }
    public float HandleExtent => logic.handleExtent(this);
    internal float Available => logic.available(this);
    public float[] Layout => logic.layout(this);
    public bool Collapsible { get; set; }
    public bool Collapsed { get; set; }
    public float CollapsedSize { get; set; }
    public bool WithHandle { get; set; }
    public string? AutoSaveId { get; set; }
    internal float? ReadSavedSize(string id) => RestoreSize?.Invoke(id);
    public Func<string, float?>? RestoreSize { get; set; }
    public Action<string,float>? StoreSize { get; set; }
    public Action<bool>? Dragging { get; set; }
    public Action<bool>? CollapsedChanged { get; set; }
    public Action<float[]>? LayoutChanged { get; set; }
    public Action<float,float>? ResizeChanged { get; set; }

    protected override ElementTag Tag => logic.tag(this);

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);

    public void ToggleCollapsed() =>
        logic.toggleCollapsed(this);

    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
}
