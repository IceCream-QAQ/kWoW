using WowUI.Controls;
using WowUI.Core;
using WowUI.Layout;
using WowUI.Rendering.Abstractions;
using WowUI.Style;

namespace shadcn;

public sealed class Tour : Popup
{
    public Tour() { Width = 288; Height = 108; Offset = 10; }
    protected override bool ShowBackdrop => true;
    protected override byte BackdropAlpha => 0;
    public Action? OnFinish { get; set; }
    public string[] Targets { get; set; } = [];
    public string[] Steps { get; set; } = [];
    public int Step { get; set; }
    public Action<int>? StepChanged { get; set; }
    public string[] Titles { get; set; } = [];
    public Side[] Sides { get; set; } = [];
    private ConditionalSlot _titleContent = null!, _stepContent = null!;
    private NodeId _heading, _instructions, _prev, _next, _progress;
    private readonly NodeId[] _shades = new NodeId[4];
    private NodeId _backdrop;
    private LayoutRect _targetBox, _viewport;
    private int _displayed = -1;

    protected override NodeId Anchor
    {
        get
        {
            if (Step >= Targets.Length || Window == null) return RootNode;
            NodeId Find(NodeId parent)
            {
                if (Arena.GetDebugName(parent) == Targets[Step]) return parent;
                for (var node = Arena.GetTopology(parent).FirstChild; !node.IsNone; node = Arena.GetTopology(node).NextSibling)
                {
                    var match = Find(node);
                    if (!match.IsNone) return match;
                }
                return NodeId.None;
            }
            var target = Find(Window.Root);
            return target.IsNone ? RootNode : target;
        }
    }
    private void Advance(int next)
    {
        if (next >= Steps.Length) { Close(); OnFinish?.Invoke(); return; }
        if (next < 0) return;
        Step = next;
        OnParametersUpdated();
        StepChanged?.Invoke(next);
    }
    protected override void BuildPanel(ref ComponentMountContext ctx, NodeId panel, ref DisposableBag d)
    {
        _displayed = Step;
        _heading = Child(ref ctx, panel, Key("heading"));
        _titleContent = Branch(_heading, ref d);
        _instructions = Child(ref ctx, panel, Key("step"));
        _stepContent = Branch(_instructions, ref d);
        var bar = Child(ref ctx, panel, Key("bar"));
        Style(bar, s => s.FlexRow().AlignCenter().Gap(8));
        _progress = ctx.CreateText(bar, "", Key("progress"));
        _prev = ActionNode(ref ctx, bar, "previous", "", () => { if (Step == 0) Close(); else Advance(Step - 1); });
        _next = ActionNode(ref ctx, bar, "next", "", () => Advance(Step + 1));
    }
    protected override void Update(ShadTheme t)
    {
        if ((uint)Step >= Steps.Length) throw new ArgumentOutOfRangeException(nameof(Step));
        if (Step < Sides.Length) Side = Sides[Step];
        base.Update(t);
        if (Entry is { IsOpen: true }) Highlight();
    }
    protected override void OnMounted()
    {
        base.OnMounted();
        WatchFrames(_ => Highlight(), () => Entry is { IsOpen: true } entry &&
            (Viewport != _viewport || Arena.IsAlive(entry.AnchorNode) &&
                OverlayPositioner.ComputeNodeViewportRect(Arena, entry.AnchorNode) != _targetBox));
    }
    private void Highlight()
    {
        if (Entry is not { IsOpen: true } entry || entry.BackdropNode.IsNone) return;
        var anchor = entry.AnchorNode;
        var box = Arena.IsAlive(anchor) ? OverlayPositioner.ComputeNodeViewportRect(Arena, anchor) : default;
        var view = Viewport;
        if (entry.BackdropNode != _backdrop)
        {
            // Keep the portal's hit testing and lifetime, but leave its target visible.
            _backdrop = entry.BackdropNode;
            for (var i = 0; i < _shades.Length; i++)
            {
                var node = _shades[i] = Arena.CreateNode(ElementTag.Div, Key($"shade-{i}"));
                Arena.AppendChild(_backdrop, node);
                Arena.SetBoundaries(node, NodeBoundaryFlags.IgnoreHitTest);
                LayoutStyleTable.Edit(Arena, node).Position = PositionType.Absolute;
                Style(node, s => s.Background(new ColorRgba(0, 0, 0, 115)));
            }
        }
        else if (_viewport == view && _targetBox == box) return;
        _targetBox = box;
        _viewport = view;
        var left = Math.Clamp(box.X - 4, 0, view.Width);
        var right = Math.Clamp(box.X + box.Width + 4, left, view.Width);
        var top = Math.Clamp(box.Y - 4, 0, view.Height);
        var bottom = Math.Clamp(box.Y + box.Height + 4, top, view.Height);
        Shade(0, 0, 0, view.Width, top);
        Shade(1, 0, bottom, view.Width, view.Height - bottom);
        Shade(2, 0, top, left, bottom - top);
        Shade(3, right, top, view.Width - right, bottom - top);
    }
    private void Shade(int index, float x, float y, float width, float height)
    {
        var node = _shades[index];
        ref var layout = ref LayoutStyleTable.Edit(Arena, node);
        layout.InsetLeft = LayoutLength.Px(x);
        layout.InsetTop = LayoutLength.Px(y);
        layout.Width = LayoutLength.Px(width);
        layout.Height = LayoutLength.Px(height);
        Arena.MarkDirty(node, DirtyFlags.Layout | DirtyFlags.Paint);
    }
    protected override void DrawPanel(ShadTheme t)
    {
        base.DrawPanel(t);
        var title = GetSlot($"title-{Step}") ?? GetSlot("title");
        var description = GetSlot($"description-{Step}") ?? GetSlot("description") ?? DefaultSlot;
        _titleContent.Update(Step, title);
        _stepContent.Update(Step, description);
        Arena.SetText(_heading, title != null ? null : Step < Titles.Length && Titles[Step].Length > 0 ? Titles[Step] : Local($"第 {Step + 1} 步", $"Step {Step + 1}"));
        TextStyle(_heading, t.Foreground, 14, 600);
        Arena.SetText(_instructions, description == null ? Steps[Step] : null);
        TextStyle(_instructions, t.MutedForeground, 14);
        Arena.SetText(_progress, $"{Step + 1} / {Steps.Length}");
        Style(_progress, s => s.FlexGrow(1).FontSize(12).Color(t.MutedForeground));
        Arena.SetText(_prev, Step == 0 ? Local("关闭", "Close") : Local("上一步", "Back"));
        Arena.SetText(_next, Step == Steps.Length - 1 ? Local("完成", "Done") : Local("下一步", "Next"));
        ActionStyle(_prev, outline: true);
        ActionStyle(_next, selected: true);
        if (Entry != null && _displayed != Step)
        {
            _displayed = Step;
            Entry.AnchorNode = Anchor;
            Window?.Overlays.RepositionToAnchor(Entry, Viewport, Placement);
        }
    }
}

public sealed class ImageViewer : Popup
{
    public string[] Images { get; set; } = [];
    public string[] ImageKeys { get; set; } = [];
    public string[] AltTexts { get; set; } = [];
    public int Index { get; set; }
    public Action<int>? IndexChanged { get; set; }
    public Action<string[]>? ImagesChanged { get; set; }
    public Action<string, int>? Removed { get; set; }
    public bool Editable { get; set; }
    public bool IsLoaded { get; private set; }
    public bool LoadFailed { get; private set; }
    public ImageFit Fit { get; set; } = ImageFit.None;
    private NodeId _caption, _remove, _loading;
    protected override bool ShowTrigger => HasSlot("thumbnail") || base.ShowTrigger;
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        if (!HasSlot("trigger") && HasSlot("thumbnail")) SetSlot("trigger", GetSlot("thumbnail"));
        base.Compose(ref ctx, root, ref d);
    }
    public void OpenAt(int index)
    {
        if (Disabled || (uint)index >= Images.Length) return;
        var changed = Index != index;
        Index = index;
        Reset();
        SetOpen(true);
        if (changed) IndexChanged?.Invoke(index);
    }
    public bool ThumbnailButtons { get; set; }
    protected override bool ClickOpens => !ThumbnailButtons;
    public void RemoveCurrent()
    {
        if (!Editable || (uint)Index >= Images.Length) return;
        var index = Index;
        var item = Images[index];
        Images = Images.Where((_, i) => i != index).ToArray();
        AltTexts = AltTexts.Where((_, i) => i != index).ToArray();
        ImageKeys = ImageKeys.Where((_, i) => i != index).ToArray();
        Index = Math.Min(Index, Math.Max(0, Images.Length - 1));
        if (Images.Length == 0) { Close(); OnParametersUpdated(); }
        else Reset();
        Removed?.Invoke(item, index);
        ImagesChanged?.Invoke(Images);
        if (Index != index) IndexChanged?.Invoke(Index);
    }
    public float Zoom { get; private set; } = 1;
    public int Rotation { get; private set; }
    private float _x, _y;
    private NodeId _image;
    private NodeId[] _buttons = [];
    private string? _src;
    protected override OverlayKind Kind => OverlayKind.Modal;
    public ImageViewer() { Modal = true; Width = 600; Height = 340; }
    private void Move(int delta)
    {
        Index = (Index + delta + Images.Length) % Images.Length;
        Reset();
        IndexChanged?.Invoke(Index);
    }
    public void Reset() { Zoom = 1; Rotation = 0; _x = _y = 0; OnParametersUpdated(); }
    protected override void BuildPanel(ref ComponentMountContext ctx, NodeId panel, ref DisposableBag d)
    {
        var heading = ctx.CreateText(panel, Local("图片查看器", "Image viewer"), Key("heading"));
        Style(heading, s => { s.FlexRow().AlignCenter().JustifyCenter().FontSize(16).FontWeight(600); s.Declaration.TextAlign = WowUI.Style.CssTextAlign.Center; });
        var frame = Child(ref ctx, panel, Key("frame"));
        Style(frame, s => s.FlexColumn().FlexGrow(1).Height(0).Background(Palette.Muted));
        LayoutStyleTable.Edit(Arena, frame).SetOverflow(OverflowMode.Hidden, OverflowMode.Hidden);
        var image = _image = Child(ref ctx, frame, Key("image"), ElementTag.Image);
        _loading = ctx.CreateText(frame, "", Key("loading"));
        var arena = Arena;
        _src = null;
        d.Add(new ActionDisposable(() => NodeImageBinding.Unbind(arena, image)));
        float startX = 0, startY = 0;
        Arena.AddEventListener(frame, EventKind.PointerDown, e =>
        {
            startX = e.PointerX - _x; startY = e.PointerY - _y;
            Arena.SetPointerCapture(frame, e.PointerId);
        });
        Arena.AddEventListener(frame, EventKind.PointerMove, e =>
        {
            if (!Arena.HasPointerCapture(frame, e.PointerId)) return;
            _x = e.PointerX - startX; _y = e.PointerY - startY;
            Transform();
        });
        Arena.AddEventListener(frame, EventKind.PointerUp, e => Arena.ReleasePointerCapture(frame, e.PointerId));
        var bar = Child(ref ctx, panel, Key("controls"));
        Style(bar, s => s.FlexRow().AlignCenter().JustifyCenter().Gap(6));
        _caption = ctx.CreateText(bar, "", Key("caption"));
        _remove = IconAction(ref ctx, bar, ref d, "remove", LucideTrash2.Data, RemoveCurrent);
        _buttons = [
            IconAction(ref ctx, bar, ref d, "prev", LucideChevronLeft.Data, () => Move(-1)),
            IconAction(ref ctx, bar, ref d, "zoom-out", LucideZoomOut.Data, () => { Zoom = Math.Max(0.25f, Zoom / 1.25f); Transform(); }),
            ActionNode(ref ctx, bar, "reset", "100%", Reset),
            IconAction(ref ctx, bar, ref d, "zoom-in", LucideZoomIn.Data, () => { Zoom = Math.Min(5, Zoom * 1.25f); Transform(); }),
            IconAction(ref ctx, bar, ref d, "rotate", LucideRotateCw.Data, () => { Rotation = (Rotation + 90) % 360; Transform(); }),
            IconAction(ref ctx, bar, ref d, "next", LucideChevronRight.Data, () => Move(1)),
            IconAction(ref ctx, bar, ref d, "close", LucideX.Data, Close)
        ];
    }
    private void Transform()
    {
        Style(_image, s =>
        {
            s.Width(WowUI.Style.CssLength.Percent(100)).Height(WowUI.Style.CssLength.Percent(100)).Translate(_x, _y);
            s.Declaration.ScaleX = s.Declaration.ScaleY = Zoom;
            s.Declaration.RotationDeg = Rotation;
        });
        Arena.SetText(_buttons[2], $"{Zoom * 100:0}%");
    }
    protected override void DrawPanel(ShadTheme t)
    {
        base.DrawPanel(t);
        if ((uint)Index >= Images.Length) throw new ArgumentOutOfRangeException(nameof(Index));
        Arena.SetText(_caption, $"{Index + 1} / {Images.Length}");
        var alt = AltTexts.ElementAtOrDefault(Index);
        SemanticsTree.SetSemantics(Arena, _image, new SemanticsOverride(SemanticsRole.Text,
            string.IsNullOrEmpty(alt) ? Local($"图片 {Index+1}", $"Image {Index+1}") : alt));
        TextStyle(_caption, t.MutedForeground, 12);
        for (var i = 0; i < _buttons.Length; i++)
        {
            var button = _buttons[i];
            SetControlState(button, SemanticsRole.Button, i switch
            {
                0 => Local("上一张", "Previous image"),
                1 => Local("缩小", "Zoom out"),
                2 => Local("重置视图", "Reset view"),
                3 => Local("放大", "Zoom in"),
                4 => Local("顺时针旋转", "Rotate clockwise"),
                5 => Local("下一张", "Next image"),
                _ => Local("关闭", "Close")
            });
            Style(button, s =>
            {
                s.FlexRow().AlignCenter().JustifyCenter().Padding(0, 6).Height(28).FontSize(13)
                    .BorderRadius(t.ControlRadius).Background(Hovered(button) ? t.Muted : default);
                FocusRing(s, t, button);
            });
        }
        Show(_buttons[0], Images.Length > 1);
        Show(_buttons[5], Images.Length > 1);
        Show(_remove, Editable);
        if (Editable) ActionStyle(_remove, outline: true, name: Local("移除", "Remove"));
        if (_src != Images[Index])
        {
            _src = Images[Index];
            IsLoaded = LoadFailed = false;
            Arena.SetText(_loading, Local("加载中…", "Loading…"));
            Show(_loading, true);
            Show(_image, false);
            var source = _src;
            var image = _image;
            void Loaded(bool success)
            {
                if (RootNode.IsNone || image != _image || source != _src || !Arena.IsAlive(image)) return;
                IsLoaded = success;
                LoadFailed = !success;
                if (!success) Arena.SetText(_loading, Local("图片加载失败", "Image unavailable"));
                Show(_loading, !success);
                Show(_image, success);
            }
            NodeImageBinding.BindSource(Arena, _image, _src, Fit, onLoaded: (_, _) => Loaded(true), onError: () => Loaded(false));
        }
        Transform();
    }
}
