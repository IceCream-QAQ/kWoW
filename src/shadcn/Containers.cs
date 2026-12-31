using WowUI.Core;
using WowUI.Layout;
using WowUI.Style;

namespace shadcn;

public abstract class Container : ShadComponent
{
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        MountSlot(ref ctx, root, ref d);
}

public sealed class ConfigProvider : Container
{
    public ConfigProvider() => Locale = "zh-CN";
    private Func<string, string?>? _translate;
    public Func<string, string?>? Translate
    {
        get => _translate;
        set { _translate = value; _revision++; }
    }
    private readonly Dictionary<string, string> _translations = new(StringComparer.OrdinalIgnoreCase);
    private int _revision, _lastRevision;
    public void SetTranslation(string key, string value)
    {
        _translations[key] = value;
        _revision++;
    }
    public string? Resolve(string key, string fallback)
    {
        var value = _translations.GetValueOrDefault(key)
            ?? _translations.GetValueOrDefault("reka." + key) ?? _translations.GetValueOrDefault("messages." + key)
            ?? _translations.GetValueOrDefault(fallback) ?? Translate?.Invoke(fallback);
        return value ?? Provider?.Resolve(key, fallback);
    }
    public TooltipSettings? TooltipDefaults { get; set; }
    private string? _last;

    protected override void Update(ShadTheme t)
    {
        Region(RootNode, t);
        if (_last == Locale && _lastRevision == _revision) return;
        _lastRevision = _revision;
        _last = Locale;
        // A parent provider can finish mounting after all the components in its default slot.
        // Resolve the nearest scope first, then refresh descendants with inheritance in place.
        var mounted = Arena.MountedComponents.OfType<ShadComponent>().Where(c => !c.RootNode.IsNone).ToArray();
        var providers = mounted.OfType<ConfigProvider>().ToDictionary(p => p.RootNode);
        providers[RootNode] = this;
        var descendants = new List<ShadComponent>();
        foreach (var child in mounted)
        {
            if (child == this) continue;
            ConfigProvider? nearest = null;
            for (var node = Arena.GetTopology(child.RootNode).Parent; !node.IsNone; node = Arena.GetTopology(node).Parent)
            {
                nearest ??= providers.GetValueOrDefault(node);
                if (node != RootNode) continue;
                child.Provider = nearest;
                if (child is not ConfigProvider) descendants.Add(child);
                break;
            }
        }
        foreach (var child in descendants)
        {
            if (child is Tooltip tooltip) child.Provider?.TooltipDefaults?.Apply(tooltip);
            child.OnParametersUpdated();
        }
    }

    protected override void OnUnmounting()
    {
        _last = null;
        base.OnUnmounting();
    }
}

public sealed class AspectRatio : Container
{
    public float Ratio { get; set; } = 16f / 9f;

    protected override void Update(ShadTheme t)
    {
        if (!float.IsFinite(Ratio) || Ratio <= 0) throw new ArgumentOutOfRangeException(nameof(Ratio));
        Region(RootNode, t, 0);
        LayoutStyleTable.Edit(Arena, RootNode).AspectRatio = Ratio;
        Arena.MarkDirty(RootNode, DirtyFlags.Layout);
    }
}

public sealed class ButtonGroup : Container
{
    protected override void OnMounted()
    {
        base.OnMounted();
        foreach (var b in Arena.MountedComponents.OfType<Button>().ToArray())
            if (!b.RootNode.IsNone && Arena.GetTopology(b.RootNode).Parent == RootNode) b.OnParametersUpdated();
    }
    public bool Vertical { get; set; }
    public bool Separated { get; set; }
    public Func<int, WowComponent>? RenderSeparator { get; set; }
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        base.Compose(ref ctx, root, ref d);
        if (!HasSlot("separator") && RenderSeparator == null) return;
        var index = 0;
        var item = Arena.GetTopology(root).FirstChild;
        while (!item.IsNone)
        {
            var next = Arena.GetTopology(item).NextSibling;
            if (!next.IsNone && !MountSlot("separator", ref ctx, root, ref d, next) && RenderSeparator != null)
                ctx.MountChild(RenderSeparator(index++), root, ref d, next);
            item = next;
        }
    }
    protected override void Update(ShadTheme t) => Style(RootNode, s =>
        (Vertical ? s.FlexColumn() : s.FlexRow().AlignCenter()).Gap(Separated ? 6 : 0));
}

public enum ScrollbarMode { Auto, Always, Hover, Scroll, Hidden }

public class ScrollArea : Container
{
    public float Height { get; set; } = 180;
    public Action<WowUI.Controls.InlineStyleBuilder>? ViewportStyle { get; set; }
    public Action<WowUI.Controls.InlineStyleBuilder>? ContentStyle { get; set; }
    public PartAttributes? ViewportAttributes { get; set; }
    public PartAttributes? ContentAttributes { get; set; }
    public PartAttributes? SpacerAttributes { get; set; }
    protected override PartAttributes? RootAttributes => ViewportAttributes;
    private NodeId _spacer;
    protected NodeId ScrollContent { get; private set; }
    public float Gap { get; set; } = 8;
    public bool Horizontal { get; set; }
    public bool Vertical { get; set; } = true;
    public ScrollbarMode Type { get; set; } = ScrollbarMode.Hover;
    public int ScrollHideDelay { get; set; } = 600;
    private NodeId _yBar, _xBar;
    private ScrollBounds _bounds;
    private double _hideAfter;
    private bool _inside;

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        ViewportAttributes?.Attach(Arena, root, ref d);
        ScrollContent = ContentStyle == null && ContentAttributes == null ? root :
            Child(ref ctx, root, ContentAttributes?.Id ?? Key("scroll-content"));
        ContentAttributes?.Attach(Arena, ScrollContent, ref d);
        MountSlot(ref ctx, ScrollContent, ref d);
        if (SpacerAttributes != null)
        {
            _spacer = Child(ref ctx, ScrollContent, SpacerAttributes.Id ?? Key("spacer"));
            SpacerAttributes.Attach(Arena, _spacer, ref d);
            Arena.GetLayoutSpec(_spacer).FlexShrink = 0;
        }
        _yBar = Child(ref ctx, root, Key("scrollbar-y"));
        _xBar = Child(ref ctx, root, Key("scrollbar-x"));
        LayoutStyleTable.Edit(Arena, root).Position = PositionType.Relative;
        foreach (var bar in new[] { _yBar, _xBar })
        {
            Arena.SetBoundaries(bar, NodeBoundaryFlags.IgnoreHitTest);
            ref var layout = ref LayoutStyleTable.Edit(Arena, bar);
            layout.Position = PositionType.Absolute;
            layout.SetZIndex(1);
        }
        Arena.AddEventListener(root, EventKind.PointerEnter, e => { _inside = true; DrawBars(); });
        Arena.AddEventListener(root, EventKind.PointerLeave, e => { _inside = false; if (Type == ScrollbarMode.Hover) _hideAfter = ScrollHideDelay; DrawBars(); });
    }

    protected override void OnMounted()
    {
        base.OnMounted();
        var arena = Arena;
        var root = RootNode;
        void OnBounds(ScrollBounds bounds, bool clamped)
        {
            if (Type == ScrollbarMode.Scroll && (bounds.ScrollOffsetX != _bounds.ScrollOffsetX || bounds.ScrollOffsetY != _bounds.ScrollOffsetY))
                _hideAfter = ScrollHideDelay;
            _bounds = bounds;
            DrawBars();
        }
        LayoutStyleTable.AddScrollBoundsListener(arena, root, OnBounds);
        AddDisposable(new ActionDisposable(() => LayoutStyleTable.RemoveScrollBoundsListener(arena, root, OnBounds)));
        WatchFrames(ms => { _hideAfter -= ms; if (_hideAfter <= 0) DrawBars(); }, () => _hideAfter > 0);
    }
    private void DrawBars()
    {
        if (RootNode.IsNone) return;
        var visible = Type != ScrollbarMode.Hidden && (Type is ScrollbarMode.Always or ScrollbarMode.Auto ||
            _hideAfter > 0 || Type == ScrollbarMode.Hover && _inside);
        void Bar(NodeId bar, bool vertical, float extent, float max, float offset)
        {
            var show = visible && max > 0 && extent > 0;
            Show(bar, show);
            if (!show) return;
            var size = Math.Min(extent, Math.Max(18, extent * extent / (extent + max)));
            var shift = (extent - size) * offset / max;
            ref var layout = ref LayoutStyleTable.Edit(Arena, bar);
            layout.InsetLeft = LayoutLength.Px(_bounds.ScrollOffsetX + (vertical ? _bounds.ViewportWidth - 6 : shift));
            layout.InsetTop = LayoutLength.Px(_bounds.ScrollOffsetY + (vertical ? shift : _bounds.ViewportHeight - 6));
            Style(bar, s => s.Width(vertical ? 4 : size).Height(vertical ? size : 4)
                .BorderRadius(2).Background(Palette.MutedForeground.WithAlpha(0.45f)));
        }
        Bar(_yBar, true, _bounds.ViewportHeight, _bounds.MaxScrollY, _bounds.ScrollOffsetY);
        Bar(_xBar, false, _bounds.ViewportWidth, _bounds.MaxScrollX, _bounds.ScrollOffsetX);
    }
    protected override ElementTag Tag => ElementTag.ScrollView;
    protected override void Update(ShadTheme t)
    {
        Style(RootNode, s =>
        {
            s.FlexColumn().Height(Height).Gap(Gap).Color(t.Foreground);
            ViewportStyle?.Invoke(s);
            ViewportAttributes?.Customize(s);
        });
        if (ScrollContent != RootNode)
        {
            Arena.GetLayoutSpec(ScrollContent).FlexShrink = 0;
            Style(ScrollContent, s => { s.FlexColumn().Gap(Gap); ContentStyle?.Invoke(s); ContentAttributes?.Customize(s); });
        }
        if (SpacerAttributes != null) Style(_spacer, s => SpacerAttributes.Customize(s));
        LayoutStyleTable.Edit(Arena, RootNode).SetOverflow(Horizontal ? OverflowMode.Scroll : OverflowMode.Hidden,
            Vertical ? OverflowMode.Scroll : OverflowMode.Hidden);
        DrawBars();
    }
    public void ScrollToEnd()
    {
        if (RootNode.IsNone) return;
        var bounds = LayoutStyleTable.GetScrollBounds(Arena, RootNode);
        LayoutStyleTable.SetScrollOffset(Arena, RootNode, bounds.ScrollOffsetX, bounds.MaxScrollY);
    }
}

public enum ScrollOrigin { Start, End, LastAnchor }

public sealed record ScrollPosition(ScrollOrigin? Origin, float Offset)
{
    public static ScrollPosition Start { get; } = new(ScrollOrigin.Start, 0);
    public static ScrollPosition End { get; } = new(ScrollOrigin.End, 0);
    public static ScrollPosition LastAnchor { get; } = new(ScrollOrigin.LastAnchor, 0);
    public static ScrollPosition At(float offset) => new(null, float.IsFinite(offset) ? Math.Max(0, offset) : 0);
}

public sealed class MessageScroller : ScrollArea
{
    public bool AutoScroll { get; set; } = true;
    public float ScrollPreviousItemPeek { get; set; }
    public ScrollOrigin? InitialPosition { get; set; }
    public string? CurrentAnchorId { get; private set; }
    public string[] VisibleMessageIds { get; private set; } = [];
    public Action<string?, string[]>? VisibilityChanged { get; set; }
    private static readonly ushort MessageClass = CssAtomRegistry.Intern("shad-message");
    private static readonly ushort AnchorClass = CssAtomRegistry.Intern("shad-message-anchor");
    private double _motion;
    private float _origin, _destination;
    private string? _lastAnchor;
    private float? _anchorTop;
    public ScrollPosition? Position { get; set; }
    public Action<ScrollPosition>? PositionChanged { get; set; }
    private ScrollPosition? _applied;

    private float Resolve(ScrollPosition position, ScrollBounds bounds)
    {
        return position.Origin switch
        {
            ScrollOrigin.Start => 0,
            ScrollOrigin.End => bounds.MaxScrollY,
            ScrollOrigin.LastAnchor => _anchorTop is { } top && top < bounds.MaxScrollY
                ? Math.Max(0, top - ScrollMargin - ScrollPreviousItemPeek) : bounds.MaxScrollY,
            _ => Math.Clamp(position.Offset, 0, bounds.MaxScrollY)
        };
    }

    public void ScrollTo(float target, bool smooth = false)
    {
        if (RootNode.IsNone) return;
        var bounds = LayoutStyleTable.GetScrollBounds(Arena, RootNode);
        _origin = bounds.ScrollOffsetY;
        _destination = Math.Clamp(target, 0, bounds.MaxScrollY);
        _motion = smooth ? 180 : 0;
        if (!smooth) LayoutStyleTable.SetScrollOffset(Arena, RootNode, bounds.ScrollOffsetX, _destination);
    }

    public void ScrollToEdge(bool end, bool smooth = false) => ScrollTo(end ? float.MaxValue : 0, smooth);

    private float? UpdateMessages(ScrollBounds bounds)
    {
        string? anchor = null, last = null;
        float? lastTop = null;
        var visible = new List<string>();
        var viewport = WowUI.Controls.OverlayPositioner.ComputeNodeViewportRect(Arena, RootNode);
        for (var item = Arena.GetTopology(ScrollContent).FirstChild; !item.IsNone; item = Arena.GetTopology(item).NextSibling)
        {
            if (!Arena.HasClassAtom(item, MessageClass) || Arena.GetDebugName(item) is not { } name) continue;
            var box = WowUI.Controls.OverlayPositioner.ComputeNodeViewportRect(Arena, item);
            var top = box.Y - viewport.Y;
            if (top < bounds.ViewportHeight && top + box.Height > 0) visible.Add(name);
            if (!Arena.HasClassAtom(item, AnchorClass)) continue;
            if (top <= ScrollMargin + ScrollPreviousItemPeek + 1) anchor = name;
            last = name;
            lastTop = top + bounds.ScrollOffsetY;
        }
        if (CurrentAnchorId != anchor || !visible.SequenceEqual(VisibleMessageIds))
        {
            CurrentAnchorId = anchor;
            VisibleMessageIds = visible.ToArray();
            VisibilityChanged?.Invoke(anchor, VisibleMessageIds);
        }
        _anchorTop = lastTop;
        var next = last != _lastAnchor ? lastTop : null;
        _lastAnchor = last;
        return next;
    }
    public float EdgeThreshold { get; set; } = 1;
    public bool PreserveScrollOnPrepend { get; set; }
    public float ScrollMargin { get; set; }
    public float? ScrollPosition { get; set; }
    public Action<float>? ScrollPositionChanged { get; set; }
    public bool ShowScrollButton { get; set; }
    private float _lastMax, _lastY = -1;
    private NodeId _button;
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        _lastY = -1;
        _lastMax = 0;
        _lastAnchor = null;
        _applied = null;
        _anchorTop = null;
        _motion = 0;
        base.Compose(ref ctx, root, ref d);
        if (!MountSlot("controls", ref ctx, root, ref d) && ShowScrollButton)
        {
            _button = Child(ref ctx, root, Key("end"), ElementTag.Button);
            MountIcon(ref ctx, _button, ref d, "end-icon", LucideArrowDown.Data);
            SemanticsTree.SetSemantics(Arena, _button, new SemanticsOverride(SemanticsRole.Button, Local("滚动到底部", "Scroll to bottom")));
            Arena.AddEventListener(_button, EventKind.Click, e => ScrollToEnd());
            Arena.AddEventListener(_button, EventKind.KeyDown, e =>
            {
                if ((VirtualKey)e.KeyCode is VirtualKey.Space or VirtualKey.Enter) ScrollToEnd();
            });
        }
    }
    protected override void Update(ShadTheme t)
    {
        base.Update(t);
        if (!_button.IsNone)
            Style(_button, s => s.Width(26).Height(26).BorderRadius(13).Background(t.Muted).Color(t.Foreground).AlignCenter().JustifyCenter());
        if (_lastY >= 0 && Position != null && Position != _applied)
        {
            _applied = Position;
            var bounds = LayoutStyleTable.GetScrollBounds(Arena, RootNode);
            UpdateMessages(bounds);
            ScrollTo(Resolve(Position, bounds));
        }
        else if (ScrollPosition.HasValue && _lastY >= 0 && Math.Abs(ScrollPosition.Value - _lastY) > 0.1f)
            LayoutStyleTable.SetScrollOffset(Arena, RootNode, 0, ScrollPosition.Value);
    }
    protected override void OnMounted()
    {
        base.OnMounted();
        var arena = Arena;
        var node = RootNode;
        WatchFrames(ms =>
        {
            _motion = Math.Max(0, _motion - ms);
            var fraction = 1 - Math.Pow(_motion / 180, 3);
            LayoutStyleTable.SetScrollOffset(arena, node, 0, _origin + (float)fraction * (_destination - _origin));
        }, () => _motion > 0);
        Arena.AddEventListener(node, EventKind.PointerDown, _ => _motion = 0, true);
        Arena.AddEventListener(node, EventKind.Scroll, _ => _motion = 0, true);
        void OnBounds(ScrollBounds bounds, bool clamped)
        {
            var anchor = UpdateMessages(bounds);
            var delta = bounds.MaxScrollY - _lastMax;
            var follow = AutoScroll && bounds.ScrollOffsetY >= _lastMax - EdgeThreshold && delta > 0;
            var fromModel = Position != null && (_lastY < 0 || Position != _applied ||
                delta != 0 && Position.Origin is ScrollOrigin.End or ScrollOrigin.LastAnchor);
            var target = fromModel ? Resolve(Position!, bounds) :
                _lastY < 0 && ScrollPosition != null ? ScrollPosition.Value :
                _lastY < 0 && InitialPosition == ScrollOrigin.Start ? 0 :
                _lastY < 0 && InitialPosition == ScrollOrigin.End ? bounds.MaxScrollY :
                _lastY < 0 && InitialPosition == ScrollOrigin.LastAnchor ? Resolve(shadcn.ScrollPosition.LastAnchor, bounds) :
                follow && anchor != null ? anchor.Value - ScrollMargin - ScrollPreviousItemPeek :
                follow ? Math.Max(0, bounds.MaxScrollY - ScrollMargin) :
                PreserveScrollOnPrepend && delta > 0 && _lastY > 0 ? bounds.ScrollOffsetY + delta : bounds.ScrollOffsetY;
            _lastMax = bounds.MaxScrollY;
            target = Math.Clamp(target, 0f, bounds.MaxScrollY);
            if (fromModel) _applied = Position;
            var changed = Math.Abs(_lastY - target) > 0.1f;
            _lastY = target;
            if (Math.Abs(target - bounds.ScrollOffsetY) > 0.1f)
                LayoutStyleTable.SetScrollOffset(arena, node, bounds.ScrollOffsetX, target);
            if (!changed) return;
            if (PositionChanged != null && !fromModel)
            {
                _applied = Position = target <= 0.1f ? shadcn.ScrollPosition.Start :
                    target >= bounds.MaxScrollY - 0.1f ? shadcn.ScrollPosition.End : shadcn.ScrollPosition.At(target);
                PositionChanged(Position);
            }
            if (ScrollPosition != null) ScrollPosition = target;
            ScrollPositionChanged?.Invoke(target);
        }
        LayoutStyleTable.AddScrollBoundsListener(arena, node, OnBounds);
        AddDisposable(new ActionDisposable(() => LayoutStyleTable.RemoveScrollBoundsListener(arena, node, OnBounds)));
        // Changing only the scroll offset invalidates paint. It does not trigger a layout bounds notification.
        WatchFrames(_ => OnBounds(LayoutStyleTable.GetScrollBounds(arena, node), false),
            () => _lastY >= 0 && Math.Abs(LayoutStyleTable.GetScrollBounds(arena, node).ScrollOffsetY - _lastY) > 0.1f);
    }
}

public sealed class Watermark : Container
{
    public string Text { get; set; } = "";
    public bool Visible { get; set; } = true;
    public bool Fullscreen { get; set; }
    public float Rotate { get; set; } = -24;
    public int TileWidth { get; set; }
    public int TileHeight { get; set; }
    private NodeId _layer;
    private NodeId[] _marks = [];
    private ConditionalSlot _tiles = null!;
    private (int Columns, int Rows, int Width, int Height) _lastGrid;
    private int _revision;

    private (int Columns, int Rows, int Width, int Height) GridSize()
    {
        var area = Arena.GetBoxModel(_layer).BorderBox;
        static int Count(float extent, int step, int fallback) =>
            step <= 0 ? fallback : Math.Clamp((int)MathF.Ceiling(extent / step), 1, 128);
        return (Count(area.Width, TileWidth, 3), Count(area.Height, TileHeight, 2), TileWidth, TileHeight);
    }

    protected override void OnMounted()
    {
        base.OnMounted();
        WatchFrames(_ => OnParametersUpdated(), () => Visible && GridSize() != _lastGrid);
    }

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        base.Compose(ref ctx, root, ref d);
        LayoutStyleTable.Edit(Arena, root).Position = PositionType.Relative;
        _layer = Child(ref ctx, root, Key("marks"));
        Arena.SetBoundaries(_layer, NodeBoundaryFlags.IgnoreHitTest);
        ref var layer = ref LayoutStyleTable.Edit(Arena, _layer);
        layer.Position = Fullscreen ? PositionType.Fixed : PositionType.Absolute;
        layer.InsetTop = layer.InsetLeft = layer.InsetBottom = layer.InsetRight = LayoutLength.Px(0);
        layer.SetOverflow(OverflowMode.Hidden, OverflowMode.Hidden);
        _lastGrid = default;
        _tiles = Branch(_layer, ref d);
    }

    private void Tiles(ref ComponentMountContext ctx, NodeId parent, NodeId before, ref DisposableBag d)
    {
        var (cols, rows, width, height) = _lastGrid;
        ref var layer = ref LayoutStyleTable.Edit(Arena, parent);
        layer.SetGridTemplateColumns($"repeat({cols}, {(width > 0 ? $"{width}px" : "1fr")})");
        layer.SetGridTemplateRows($"repeat({rows}, {(height > 0 ? $"{height}px" : "1fr")})");
        _marks = new NodeId[cols * rows];
        for (var i = 0; i < _marks.Length; i++)
            _marks[i] = Child(ref ctx, parent, Key($"mark-{i}"));
    }

    protected override void Update(ShadTheme t)
    {
        Region(RootNode, t);
        var grid = GridSize();
        if (grid != _lastGrid)
        {
            _lastGrid = grid;
            _tiles.Update(++_revision, Tiles);
        }
        LayoutStyleTable.Edit(Arena, _layer).Display = Visible ? LayoutDisplayMode.Grid : LayoutDisplayMode.None;
        Arena.MarkDirty(_layer, DirtyFlags.Layout);
        foreach (var mark in _marks)
        {
            Arena.SetText(mark, Text);
            Style(mark, s => { s.AlignCenter().JustifyCenter().FontSize(13).Color(t.Foreground.WithAlpha(0.16f)); s.Declaration.RotationDeg = Rotate; });
        }
    }
}

public sealed partial class ResizablePanelGroup : ShadControl
{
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
    public float HandleExtent => 8 + 2 * Math.Max(0, HitAreaMargin);
    private float Available => Math.Max(1, (Vertical ? Arena.GetBoxModel(RootNode).ContentBox.Height : Arena.GetBoxModel(RootNode).ContentBox.Width) - HandleExtent);
    public float[] Layout => Panes.Length > 0 ? [.. _sizes] : [Collapsed ? CollapsedSize : Size, Math.Max(0, (Pixels ? Available : 100) - (Collapsed ? CollapsedSize : Size))];
    public bool Collapsible { get; set; }
    public bool Collapsed { get; set; }
    public float CollapsedSize { get; set; }
    public bool WithHandle { get; set; }
    public string? AutoSaveId { get; set; }
    public Func<string, float?>? RestoreSize { get; set; }
    public Action<string,float>? StoreSize { get; set; }
    public Action<bool>? Dragging { get; set; }
    public Action<bool>? CollapsedChanged { get; set; }
    public Action<float[]>? LayoutChanged { get; set; }
    public Action<float,float>? ResizeChanged { get; set; }
    private NodeId _first, _last, _handle;
    private LucideIcon? _grip;
    protected override ElementTag Tag => ElementTag.Div;

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        if (Panes.Length != 0) { ComposePanes(ref ctx, root, ref d); return; }
        _first = Child(ref ctx, root, Key("first"));
        MountSlot("first", ref ctx, _first, ref d);
        _handle = Child(ref ctx, root, Key("handle"), ElementTag.Button);
        _last = Child(ref ctx, root, Key("second"));
        MountSlot("second", ref ctx, _last, ref d);
        if (ReverseOrder)
        {
            Arena.MoveBefore(root, _last, _first);
            Arena.MoveBefore(root, _handle, _first);
        }
        if (AutoSaveId != null && RestoreSize?.Invoke(AutoSaveId) is { } saved) Size = saved;
        if (!MountSlot("handle", ref ctx, _handle, ref d))
            _grip = MountIcon(ref ctx, _handle, ref d, "grip", LucideGripVertical.Data, 12);
        WatchInteraction(_handle);
        Arena.AddEventListener(_handle, EventKind.DoubleClick, e => ToggleCollapsed());
        Arena.AddEventListener(_handle, EventKind.PointerDown, e =>
        {
            if (!Disabled) { Arena.SetPointerCapture(_handle, e.PointerId); Dragging?.Invoke(true); }
        });
        Arena.AddEventListener(_handle, EventKind.PointerMove, e =>
        {
            if (Disabled || !Arena.HasPointerCapture(_handle, e.PointerId)) return;
            var rect = WowUI.Controls.OverlayPositioner.ComputeNodeViewportRect(Arena, root);
            var total = (Vertical ? rect.Height : rect.Width) - HandleExtent;
            var pos = (Vertical ? e.PointerY - rect.Y : e.PointerX - rect.X) - HandleExtent / 2;
            if (ReverseOrder) pos = total - pos;
            if (total > 0) Resize(Pixels ? pos : 100 * pos / total);
        });
        foreach (var kind in new[] { EventKind.PointerUp, EventKind.PointerCancel })
            Arena.AddEventListener(_handle, kind, e => { if (Arena.ReleasePointerCapture(_handle, e.PointerId)) Dragging?.Invoke(false); });
        Arena.AddEventListener(_handle, EventKind.KeyDown, e =>
        {
            if (Disabled) return;
            switch ((VirtualKey)e.KeyCode)
            {
                case VirtualKey.Left or VirtualKey.Up: Resize(Size - (ReverseOrder ? -1 : 1) * KeyboardResizeBy); break;
                case VirtualKey.Right or VirtualKey.Down: Resize(Size + (ReverseOrder ? -1 : 1) * KeyboardResizeBy); break;
                case VirtualKey.Enter: ToggleCollapsed(); break;
                case VirtualKey.Home: Resize(MinSize); break;
                case VirtualKey.End: Resize(MaxSize); break;
                default: return;
            }
            Consume(e);
        });
    }

    public void ToggleCollapsed()
    {
        if (Disabled || !Collapsible) return;
        Collapsed = !Collapsed;
        OnParametersUpdated();
        CollapsedChanged?.Invoke(Collapsed);
        LayoutChanged?.Invoke(Layout);
    }
    private void Resize(float value)
    {
        if (Collapsed && value > CollapsedSize) ToggleCollapsed();
        if (!Collapsed && Collapsible && value < MinSize / 2) { ToggleCollapsed(); return; }
        var previous = Size;
        var next = Math.Clamp(value, MinSize, Pixels ? Math.Max(MinSize, Math.Min(Available, MaxSize)) : MaxSize);
        if (Size == next) return;
        Size = next;
        OnParametersUpdated();
        SizeChanged?.Invoke(next);
        ResizeChanged?.Invoke(next, previous);
        LayoutChanged?.Invoke(Layout);
        if (AutoSaveId != null) StoreSize?.Invoke(AutoSaveId, next);
    }

    protected override void Update(ShadTheme t)
    {
        if (Panes.Length != 0) { UpdatePanes(t); return; }
        if (!(MinSize >= 0 && (Pixels || MaxSize <= 100) && MinSize < MaxSize && float.IsFinite(Size)))
            throw new ArgumentOutOfRangeException(nameof(MinSize));
        var first = Collapsed ? Math.Clamp(CollapsedSize, 0, 100) : Math.Clamp(Size, MinSize, MaxSize);
        Style(RootNode, s => (Vertical ? s.FlexColumn().Height(200) : s.FlexRow()).Color(t.Foreground));
        foreach (var pane in new[] { _first, _last })
        {
            Style(pane, s =>
            {
                var fixedSize = Pixels && pane == _first ? first : 0;
                (Vertical ? s.Height(fixedSize) : s.Width(fixedSize)).FlexColumn()
                    .FlexGrow(Pixels ? pane == _first ? 0 : 1 : pane == _first ? first : 100 - first);
            });
            LayoutStyleTable.Edit(Arena, pane).SetOverflow(OverflowMode.Hidden, OverflowMode.Hidden);
        }
        Arena.SetTabIndex(_handle, HandleTabIndex);
        SetControlState(_handle, SemanticsRole.Button, AriaLabel ?? Local("调整面板", "Resize panels"),
            value: Pixels ? $"{first:0}px" : $"{first:0}%");
        if (_grip != null)
        {
            _grip.Icon = Vertical ? LucideGripHorizontal.Data : LucideGripVertical.Data;
            Show(_grip.RootNode, WithHandle);
        }
        Style(_handle, s =>
        {
            (Vertical ? s.Height(HandleExtent) : s.Width(HandleExtent)).AlignCenter().JustifyCenter().FontSize(10).Color(t.MutedForeground);
            s.BorderColor(Hovered(_handle) || Focused(_handle) ? t.Ring : t.Border);
            s.Declaration.Border = Vertical ? new EdgeInsets(1,0,0,0) : new EdgeInsets(0,0,0,1);
            HandleStyle?.Invoke(s);
        });
    }
}
