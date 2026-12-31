using WowUI.Controls;
using WowUI.Core;
using WowUI.Layout;
using WowUI.Style;

namespace shadcn;

public sealed class PanelSpec
{
    public float Min { get; set; }
    public float Max { get; set; } = float.MaxValue;
    public float Initial { get; set; }
    public bool Pixels { get; set; }
    public bool Collapsible { get; set; }
    public float CollapsedSize { get; set; }
    public bool Collapsed { get; set; }
    public bool CollapseControlled { get; set; }
    public Action<bool>? Changed { get; set; }
    public float HitMargin { get; set; }
    public int TabIndex { get; set; }
    public Action<InlineStyleBuilder>? HandleStyle { get; set; }
    internal float Handle => 8 + Math.Max(0, HitMargin) * 2;
    internal float Saved;
    internal bool WasCollapsed;
}

public sealed partial class ResizablePanelGroup
{
    // The public vector uses each pane's declared unit. All constraints and drag distances
    // are resolved in one coordinate system, excluding the space occupied by handles.
    public PanelSpec[] Panes { get; set; } = [];
    public float[] RequestedLayout { get; set; } = [];
    private float[] _sizes = [], _resolved = [], _lastRequest = [];
    private NodeId[] _panels = [], _handles = [];
    private float _extent;
    private float _handleSpace;
    private float MeasureExtent()
    {
        var box = Arena.GetBoxModel(RootNode).ContentBox;
        return MathF.Max(0, (Vertical ? box.Height : box.Width) - _handleSpace);
    }
    private float ToPixels(int i, float size) => Panes[i].Pixels ? size : size * (_extent / 100);
    private float FromPixels(int i, float px) => Panes[i].Pixels ? px : px * 100 / _extent;
    private float Lower(int i) => ToPixels(i, Panes[i].Collapsed ? Panes[i].CollapsedSize : Panes[i].Min);
    private float Upper(int i) => Panes[i].Collapsed ? Lower(i) : Math.Min(_extent, ToPixels(i, Panes[i].Max));

    private void ComposePanes(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        if (Panes.Length < 2) throw new ArgumentException("At least two panels are required.");
        _panels = new NodeId[Panes.Length];
        _handles = new NodeId[Panes.Length - 1];
        _sizes = Panes.Select(p => p.Initial).ToArray();
        _resolved = new float[Panes.Length];
        _lastRequest = [];
        _extent = 0;
        _handleSpace = Panes.Take(Panes.Length - 1).Sum(p => p.Handle);
        for (var i = 0; i < Panes.Length; i++)
        {
            var pane = Panes[i];
            if (!(pane.Min >= 0 && pane.Max >= pane.Min && float.IsFinite(pane.Max) &&
                pane.CollapsedSize >= 0 && float.IsFinite(pane.CollapsedSize))) throw new ArgumentException("Invalid panel constraints.");
            pane.WasCollapsed = pane.Collapsed;
            pane.Saved = RequestedLayout.Length == Panes.Length ? RequestedLayout[i] : pane.Initial;
            _panels[i] = Child(ref ctx, root, Key($"pane-{i}"));
            MountSlot($"pane-{i}", ref ctx, _panels[i], ref d);
            LayoutStyleTable.Edit(Arena, _panels[i]).SetOverflow(OverflowMode.Hidden, OverflowMode.Hidden);
            if (i == Panes.Length - 1) continue;
            var handle = _handles[i] = Child(ref ctx, root, Key($"handle-{i}"), ElementTag.Button);
            MountSlot($"handle-{i}", ref ctx, handle, ref d);
            WireHandle(i, handle);
        }
    }

    protected override void OnMounted()
    {
        base.OnMounted();
        if (Panes.Length > 0) WatchFrames(_ => OnParametersUpdated(), () => Math.Abs(MeasureExtent() - _extent) > 0.05f);
    }

    private void WireHandle(int i, NodeId handle)
    {
        WatchInteraction(handle);
        var last = 0f;
        float Coordinate(RoutedEvent e) => Vertical ? e.PointerY : e.PointerX;
        void Toggle(bool trailing)
        {
            var index = trailing || !Panes[i].Collapsible ? i + 1 : i;
            SetCollapsed(index, !Panes[index].Collapsed);
        }
        Arena.AddEventListener(handle, EventKind.DoubleClick, e => Toggle((e.Modifiers & KeyModifiers.Shift) != 0));
        Arena.AddEventListener(handle, EventKind.PointerDown, e =>
        {
            if (Disabled) return;
            last = Coordinate(e);
            Arena.SetPointerCapture(handle, e.PointerId);
            Dragging?.Invoke(true);
        });
        Arena.AddEventListener(handle, EventKind.PointerMove, e =>
        {
            if (Disabled || !Arena.HasPointerCapture(handle, e.PointerId)) return;
            var next = Coordinate(e);
            MoveHandle(i, next - last);
            last = next;
        });
        foreach (var kind in new[] { EventKind.PointerUp, EventKind.PointerCancel })
            Arena.AddEventListener(handle, kind, e => { if (Arena.ReleasePointerCapture(handle, e.PointerId)) Dragging?.Invoke(false); });
        Arena.AddEventListener(handle, EventKind.KeyDown, e =>
        {
            if (Disabled) return;
            var step = ToPixels(i, KeyboardResizeBy);
            switch ((VirtualKey)e.KeyCode)
            {
                case VirtualKey.Enter: Toggle((e.Modifiers & KeyModifiers.Shift) != 0); break;
                case VirtualKey.Home: MoveHandle(i, -_resolved[i]); break;
                case VirtualKey.End: MoveHandle(i, _resolved[i + 1]); break;
                case VirtualKey.Left when !Vertical: case VirtualKey.Up when Vertical: MoveHandle(i, -step); break;
                case VirtualKey.Right when !Vertical: case VirtualKey.Down when Vertical: MoveHandle(i, step); break;
                default: return;
            }
            Consume(e);
        });
    }

    public void SetCollapsed(int index, bool collapsed)
    {
        var pane = Panes[index];
        if (Disabled || !pane.Collapsible || pane.Collapsed == collapsed) return;
        pane.Collapsed = collapsed;
        OnParametersUpdated();
    }

    public void MoveHandle(int index, float delta)
    {
        if (Disabled || _extent <= 0 || !float.IsFinite(delta) || delta == 0) return;
        if ((uint)index >= _handles.Length) throw new ArgumentOutOfRangeException(nameof(index));
        var growing = delta > 0 ? index : index + 1;
        var shrinking = delta > 0 ? index + 1 : index;
        if (Panes[growing].Collapsed) { SetCollapsed(growing, false); return; }
        if (Panes[shrinking].Collapsible && !Panes[shrinking].Collapsed &&
            _resolved[shrinking] - Math.Abs(delta) <= (Lower(shrinking) + ToPixels(shrinking, Panes[shrinking].CollapsedSize)) / 2)
        { SetCollapsed(shrinking, true); return; }
        var left = Enumerable.Range(0, index + 1).Reverse();
        var right = Enumerable.Range(index + 1, Panes.Length - index - 1);
        var grow = delta > 0 ? left : right;
        var shrink = delta > 0 ? right : left;
        var amount = Math.Min(Math.Abs(delta), Math.Min(grow.Sum(i => Math.Max(0, Upper(i) - _resolved[i])),
            shrink.Sum(i => Math.Max(0, _resolved[i] - Lower(i)))));
        if (amount <= 0) return;
        void Transfer(IEnumerable<int> indices, float distance)
        {
            foreach (var i in indices)
            {
                var change = Math.Clamp(distance, Math.Min(0, Lower(i) - _resolved[i]), Math.Max(0, Upper(i) - _resolved[i]));
                _resolved[i] += change;
                distance -= change;
                if (Math.Abs(distance) < 0.001f) break;
            }
        }
        Transfer(grow, amount);
        Transfer(shrink, -amount);
        Publish();
        OnParametersUpdated();
    }

    private void Publish(bool normalizeInput = false)
    {
        var next = _resolved.Select((v, i) => FromPixels(i, v)).ToArray();
        static bool Same(float[] a, float[] b) => a.Length == b.Length && a.Zip(b).All(p => Math.Abs(p.First - p.Second) < 0.001f);
        if (Same(next, _sizes) && (!normalizeInput || Same(next, RequestedLayout))) return;
        _sizes = next;
        LayoutChanged?.Invoke(Layout);
    }

    private void ResolveLayout(float extent)
    {
        var initial = _extent <= 0;
        _extent = extent;
        if (_extent <= 0) return;
        var count = Panes.Length;
        var changed = !RequestedLayout.SequenceEqual(_lastRequest);
        if (changed && RequestedLayout.Length != count) throw new ArgumentException("Supply one size for each panel.");
        var sizes = changed ? RequestedLayout : _sizes;
        if (sizes.Any(v => !float.IsFinite(v) || v < 0)) throw new ArgumentException("Panel sizes must be finite and nonnegative.");
        _lastRequest = [..RequestedLayout];
        var restoring = new HashSet<int>();
        var unspecified = new List<int>();
        var transitions = new List<PanelSpec>();
        for (var i = 0; i < count; i++)
        {
            var pane = Panes[i];
            var size = sizes[i];
            if (changed && pane.Collapsible && !pane.CollapseControlled && pane.Collapsed == pane.WasCollapsed)
                pane.Collapsed = size <= pane.CollapsedSize + 0.001f;
            if (pane.Collapsed != pane.WasCollapsed)
            {
                if (pane.Collapsed)
                {
                    if (_sizes[i] > pane.CollapsedSize) pane.Saved = _sizes[i];
                }
                else
                {
                    if (!changed || size <= pane.CollapsedSize) size = pane.Saved;
                    if (size <= pane.CollapsedSize) size = FromPixels(i, extent / count);
                    restoring.Add(i);
                }
                transitions.Add(pane);
                pane.WasCollapsed = pane.Collapsed;
            }
            if (initial && !changed && size == 0 && !pane.Collapsed) unspecified.Add(i);
            _resolved[i] = Math.Clamp(ToPixels(i, size), Lower(i), Math.Max(Lower(i), Upper(i)));
        }
        // Distribute surplus or deficit by weight, removing saturated panes at each pass.
        void Balance(IEnumerable<int> candidates)
        {
            var indices = candidates.ToArray();
            for (var pass = 0; pass < indices.Length; pass++)
            {
                var delta = extent - _resolved.Sum();
                if (Math.Abs(delta) < 0.001f) return;
                var free = indices.Where(i => delta > 0 ? _resolved[i] < Upper(i) : _resolved[i] > Lower(i)).ToArray();
                if (free.Length == 0) return;
                var weight = free.Sum(i => _resolved[i]);
                foreach (var i in free)
                {
                    var share = weight > 0 ? _resolved[i] / weight : 1f / free.Length;
                    _resolved[i] = Math.Clamp(_resolved[i] + share * delta, Lower(i), Math.Max(Lower(i), Upper(i)));
                }
            }
        }
        var all = Enumerable.Range(0, count);
        Balance(unspecified);
        Balance(all.Where(i => !restoring.Contains(i) && !Panes[i].Pixels));
        Balance(all.Where(i => !restoring.Contains(i)));
        Balance(all);
        Publish(changed);
        foreach (var pane in transitions) pane.Changed?.Invoke(pane.Collapsed);
    }

    private void UpdatePanes(ShadTheme t)
    {
        var extent = MeasureExtent();
        if (Math.Abs(extent - _extent) > 0.05f || !_lastRequest.SequenceEqual(RequestedLayout) || Panes.Any(p => p.Collapsed != p.WasCollapsed))
            ResolveLayout(extent);
        Style(RootNode, s => (Vertical ? s.FlexColumn().Height(200) : s.FlexRow()).Color(t.Foreground));
        for (var i = 0; i < Panes.Length; i++)
        {
            var pane = Panes[i];
            var size = _resolved[i];
            Show(_panels[i], !pane.Collapsed || size > 0);
            Style(_panels[i], s => (Vertical ? s.Height(size) : s.Width(size)).FlexColumn().FlexGrow(_extent == 0 ? 1 : 0));
            Arena.GetLayoutSpec(_panels[i]).FlexShrink = 0;
            if (i >= _handles.Length) continue;
            var handle = _handles[i];
            Arena.SetTabIndex(handle, pane.TabIndex);
            Arena.GetLayoutSpec(handle).FlexShrink = 0;
            SetControlState(handle, SemanticsRole.Button, AriaLabel ?? Local("调整面板", "Resize panels"), value: $"{_sizes[i]:0.##}{(pane.Pixels ? "px" : "%")}");
            Style(handle, s =>
            {
                (Vertical ? s.Height(pane.Handle) : s.Width(pane.Handle)).AlignCenter().JustifyCenter().Color(t.MutedForeground);
                s.BorderColor(Hovered(handle) || Focused(handle) ? t.Ring : t.Border);
                s.Declaration.Border = Vertical ? new EdgeInsets(1,0,0,0) : new EdgeInsets(0,0,0,1);
                pane.HandleStyle?.Invoke(s);
            });
        }
    }
}
