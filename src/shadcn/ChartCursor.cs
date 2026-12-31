using WowUI.Controls;
using WowUI.Core;
using WowUI.Layout;
using WowUI.Style;

namespace shadcn;

/// <summary>Guide and tooltip settings for the native categorical X axis and numeric Y axis.</summary>
public enum ChartSnapMode { X, XY }

public sealed record ChartScale(float Min, float Max, float Start, float End, Func<float, float>? Transform)
{
    public float Map(float value)
    {
        var ratio = Transform?.Invoke(value) ?? (Max == Min ? 0.5f : (value - Min) / (Max - Min));
        if (!float.IsFinite(ratio)) throw new ArgumentException("A chart scale must return a finite fraction.");
        return Start + (End - Start) * ratio;
    }
}

public sealed record ChartPoint(int Index, int Series, float X, float Y, ChartScale XScale, ChartScale YScale);

public sealed class ChartCircle
{
    public float? X { get; set; }
    public float? Y { get; set; }
    public float Radius { get; set; } = 3;
    public ColorRgba? Color { get; set; }
    public bool Hidden { get; set; }
}

public sealed class ChartCrosshair
{
    public Func<float, float>? ScaleX { get; set; }
    public Func<float, float>? ScaleY { get; set; }
    public Func<ChartPoint, ChartCircle[]>? Circles { get; set; }
    public ChartSnapMode SnapMode { get; set; }
    public Func<int, float>? X { get; set; }
    public Func<int, int, float>? Y { get; set; }
    public int YCount { get; set; }
    public Func<int, int, ColorRgba>? Color { get; set; }
    public Func<int, int, ChartCircle>? GetCircles { get; set; }
    public Func<int, string>? Id { get; set; }
    public string[] ColorKeys { get; set; } = [];
    public ChartTooltip? Tooltip { get; set; }
    public Func<int, string>? Template { get; set; }
    public ColorRgba? StrokeColor { get; set; }
    public float StrokeWidth { get; set; } = 1;
    public float CircleRadius { get; set; } = 3;
    public bool ShowHorizontalLine { get; set; }
    public bool SnapToData { get; set; } = true;
    public bool HideWhenFarFromPointer { get; set; }
    public float HideWhenFarFromPointerDistance { get; set; } = 40;
    public int ForceShowAt { get; set; } = -1;
    public bool SkipRangeCheck { get; set; }
    public float VisibilityThreshold { get; set; } = float.NegativeInfinity;
    public int Duration { get; set; }
    public Func<int, float>? RadiusFor { get; set; }
    public Action<int, float, float>? OnCrosshairMove { get; set; }
}

public sealed class ChartTooltip
{
    private readonly List<(string Selector, EventKind Event, Func<int, int, string?> Render)> _triggers = [];
    public void On(string selector, EventKind kind, Func<int, int, string?> render) => _triggers.Add((selector,kind,render));
    internal bool Handles(EventKind kind) => _triggers.Any(r => r.Event == kind);
    internal IEnumerable<EventKind> Events => _triggers.Select(r => r.Event).Distinct();
    internal bool HasRules => _triggers.Count != 0;
    internal string? Match(EventKind kind, int row, int series, string key, string? id)
    {
        foreach (var rule in _triggers)
        {
            if (rule.Event != kind || !(rule.Selector is "*" or "column" || rule.Selector == "#" + id ||
                series >= 0 && (rule.Selector == "bar" || rule.Selector == "." + key))) continue;
            return rule.Render(row, series);
        }
        return null;
    }
    public bool FollowCursor { get; set; }
    public Func<int, bool>? Trigger { get; set; }
    public Func<int, string>? Content { get; set; }
    public bool AllowHover { get; set; }
    public int ShowDelay { get; set; }
    public int HideDelay { get; set; } = 80;
    public float HorizontalShift { get; set; } = 8;
    public float VerticalShift { get; set; } = 8;
    public Side HorizontalPlacement { get; set; } = Side.Right;
    public Side VerticalPlacement { get; set; } = Side.Top;
    public bool HideLabel { get; set; }
    public bool HideIndicator { get; set; }
    public string? Indicator { get; set; }
    public Func<string, string>? LabelFormatter { get; set; }
    public Func<int, float, string>? RenderItem { get; set; }
}

public sealed partial class ChartContainer
{
    public ChartCrosshair Crosshair { get; set; } = new();
    public ChartTooltip? Tooltip { get; set; } = new();
    public int HighlightedIndex { get; private set; } = -1;
    private NodeId _vertical, _horizontal, _tip;
    private NodeId[] _dots = [];
    private ConditionalSlot _markers = null!;
    private float _xmin, _xmax, _ymin, _ymax;
    private string? _triggerText;
    private int GuideCount => Crosshair.Y != null && Crosshair.YCount > 0 ? Crosshair.YCount : SeriesCount;
    private void PrepareScales()
    {
        var guide = Crosshair;
        var xs = Enumerable.Range(0, Values.Length).Select(i => guide.X?.Invoke(i) ?? i).ToArray();
        if (xs.Any(v => !float.IsFinite(v))) throw new ArgumentException("X values must be finite.");
        _xmin = xs.DefaultIfEmpty().Min();
        _xmax = xs.DefaultIfEmpty().Max();
        _ymin = _minimum;
        _ymax = _maximum;
        if (guide.Y == null) return;
        _ymin = _ymax = 0;
        for (var i = 0; i < Values.Length; i++)
            for (var k = 0; k < GuideCount; k++)
            {
                var y = guide.Y(i,k);
                if (!float.IsFinite(y)) throw new ArgumentException("Y values must be finite.");
                _ymin = Math.Min(_ymin,y);
                _ymax = Math.Max(_ymax,y);
            }
    }
    private void Markers(ref ComponentMountContext ctx, NodeId parent, NodeId before, ref DisposableBag d)
    {
        for (var j = 0; j < _dots.Length; j++)
        {
            var node = _dots[j] = ctx.CreateElement(ElementTag.Div, Key(j == 0 ? "point" : $"point-{j}"));
            ctx.AttachChild(parent, node, before);
            LayoutStyleTable.Edit(Arena, node).Position = PositionType.Absolute;
            Arena.SetBoundaries(node, NodeBoundaryFlags.IgnoreHitTest);
        }
    }
    public string? HighlightedId => HighlightedIndex < 0 ? null : Crosshair.Id?.Invoke(HighlightedIndex) ?? Labels[HighlightedIndex];
    private NodeId _tipIndicator, _tipText;
    private ConditionalSlot _tooltipContent = null!;
    private int _target = -1;
    private double _timer;
    private float _x, _y;
    private float _lastX, _lastY, _fromX, _fromY;
    private double _elapsed;
    private bool _pointing;
    private void CreateCursor(ref ComponentMountContext ctx, ref DisposableBag d)
    {
        LayoutStyleTable.Edit(Arena, _plot).Position = PositionType.Relative;
        _vertical = Child(ref ctx, _plot, Key("vertical"));
        _horizontal = Child(ref ctx, _plot, Key("horizontal"));
        _dots = [];
        _markers = Branch(_plot, ref d);
        _tip = Child(ref ctx, _plot, Key("tip"));
        var indicator = MountIcon(ref ctx, _tip, ref d, "tip-indicator", LucideDot.Data, 12);
        indicator.StrokeWidth = 12;
        _tipIndicator = indicator.RootNode;
        _tipText = ctx.CreateText(_tip, "", Key("tip-text"));
        _tooltipContent = Branch(_tip, ref d);
        foreach (var n in new[] { _vertical, _horizontal, _tip })
        {
            LayoutStyleTable.Edit(Arena, n).Position = PositionType.Absolute;
            Arena.SetBoundaries(n, NodeBoundaryFlags.IgnoreHitTest);
        }
        Arena.AddEventListener(_tip, EventKind.PointerEnter, e => _timer = 0);
        Arena.AddEventListener(_tip, EventKind.PointerLeave, e => Highlight(-1, e));
        _timer = 0;
        HighlightedIndex = _target = -1;
    }

    protected override void OnMounted()
    {
        base.OnMounted();
        WatchFrames(ms =>
        {
            if (_timer > 0)
            {
                _timer -= ms;
                if (_timer <= 0) ApplyHighlight();
            }
            if (_elapsed < Crosshair.Duration)
            {
                _elapsed += ms;
                DrawCursor(Palette);
            }
        }, () => _timer > 0 || _elapsed < Crosshair.Duration);
    }

    private void Highlight(int index, RoutedEvent? e)
    {
        if (!Cursor || Disabled) return;
        _pointing = e?.Kind is EventKind.PointerMove or EventKind.PointerEnter or EventKind.PointerDown
            or EventKind.PointerUp or EventKind.Click or EventKind.DoubleClick;
        if (index != _target) _triggerText = null;
        if (index >= 0 && e != null && (Crosshair.Tooltip ?? Tooltip) is { HasRules: true } rules)
        {
            var series = -1;
            for (var k = 0; k < SeriesCount; k++)
                if ((Config.Length > 0 ? _grouped[index,k] : _bars[index]) == e.Target) series = k;
            if (rules.Handles(e.Kind))
                _triggerText = rules.Match(e.Kind, index, series, series >= 0 && Config.Length != 0 ? Config[series].Key : "", Arena.GetDebugName(e.Target));
        }
        if (index >= 0 && e != null && _pointing)
        {
            var plot = OverlayPositioner.ComputeNodeViewportRect(Arena, _plot);
            _x = e.PointerX - plot.X;
            _y = e.PointerY - plot.Y;

        }
        if (index >= 0 && _pointing && Crosshair.HideWhenFarFromPointer)
        {
            var scale = VerticalScale();
            var near = false;
            for (var k = 0; k < GuideCount && !near; k++)
                near = Math.Abs(scale.Map(Crosshair.Y?.Invoke(index, k) ?? Datum(index, k)) - _y) <= Crosshair.HideWhenFarFromPointerDistance;
            if (!near) index = -1;
        }
        if (_target != index || e?.Kind == EventKind.PointerLeave)
        {
            _target = index;
            var tooltip = Crosshair.Tooltip ?? Tooltip;
            _timer = index < 0 ? tooltip?.HideDelay ?? 0 : tooltip?.ShowDelay ?? 0;
        }
        if (_timer <= 0) ApplyHighlight();
    }

    private void ApplyHighlight()
    {
        var changed = HighlightedIndex != _target;
        if (changed)
        {
            _fromX = _lastX;
            _fromY = _lastY;
            _elapsed = HighlightedIndex < 0 || _target < 0 ? Crosshair.Duration : 0;
        }
        HighlightedIndex = _target;
        DrawCursor(Palette);
        if (changed) HighlightChanged?.Invoke(HighlightedIndex);
    }

    private void Locate(NodeId node, float left, float top)
    {
        ref var layout = ref LayoutStyleTable.Edit(Arena, node);
        layout.InsetLeft = LayoutLength.Px(left);
        layout.InsetTop = LayoutLength.Px(top);
        layout.SetZIndex(2);
        Arena.MarkDirty(node, DirtyFlags.Layout);
    }

    private ChartScale VerticalScale()
    {
        var offset = ShowValues ? 20 : 0;
        return new ChartScale(_ymin, _ymax == _ymin ? _ymin + 1 : _ymax, Height + offset, offset, Crosshair.ScaleY);
    }

    private void DrawCursor(ShadTheme theme)
    {
        var guide = Crosshair;
        var tip = guide.Tooltip ?? Tooltip;
        var i = guide.ForceShowAt >= 0 ? guide.ForceShowAt : HighlightedIndex;
        if (guide.SkipRangeCheck && i >= Values.Length) i = Values.Length - 1;
        var visible = Cursor && (uint)i < Values.Length && Values[i] >= guide.VisibilityThreshold;
        Show(_vertical, visible);
        Show(_horizontal, visible && guide.ShowHorizontalLine);
        foreach (var dot in _dots) Show(dot, visible);
        var showTooltip = visible && tip != null && (!tip.HasRules || _triggerText != null) && (tip.Trigger?.Invoke(i) ?? true);
        Show(_tip, showTooltip);
        if (!visible) return;
        var color = guide.StrokeColor ?? theme.MutedForeground;
        var radius = Math.Max(0, guide.RadiusFor?.Invoke(i) ?? guide.CircleRadius);
        var bounds = Arena.GetBoxModel(_plot).BorderBox;
        var width = bounds.Width;
        var bar = Arena.GetBoxModel(_bars[i]).BorderBox;
        var cx = bar.Width > 0 ? bar.X - bounds.X + bar.Width / 2 : (i + 0.5f) * width / Values.Length;
        var xScale = new ChartScale(_xmin, _xmax, 0, width, guide.ScaleX);
        var yScale = VerticalScale();
        if (guide.X != null || guide.ScaleX != null) cx = xScale.Map(guide.X?.Invoke(i) ?? i);
        float PointY(int k) => yScale.Map(guide.Y?.Invoke(i,k) ?? Datum(i,k));
        var nearest = _pointing && guide.SnapMode == ChartSnapMode.XY ?
            Enumerable.Range(0, GuideCount).MinBy(k => Math.Abs(PointY(k) - _y)) : 0;
        var cy = PointY(nearest);
        var x = _pointing && !guide.SnapToData ? _x : cx;
        var y = _pointing && !guide.SnapToData ? _y : cy;
        if (_elapsed < guide.Duration && guide.Duration > 0)
        {
            var amount = (float)(_elapsed / guide.Duration);
            x = _fromX + (x - _fromX) * amount;
            y = _fromY + (y - _fromY) * amount;
        }
        _lastX = x;
        _lastY = y;
        Locate(_vertical, x, 0);
        Locate(_horizontal, 0, y);
        var points = guide.Circles?.Invoke(new ChartPoint(i, nearest, x, y, xScale, yScale));
        var count = points?.Length ?? GuideCount;
        if (_dots.Length != count)
        {
            _dots = new NodeId[count];
            _markers.Update(count, Markers);
        }
        for (var j = 0; j < _dots.Length; j++)
        {
            var k = j % GuideCount;
            var spec = points?[j] ?? guide.GetCircles?.Invoke(i,k);
            var r = Math.Max(0, spec?.Radius ?? radius);
            var dot = _dots[j];
            var key = guide.ColorKeys.ElementAtOrDefault(k);
            var mapped = key == null ? -1 : Array.FindIndex(Config, s => s.Key == key);
            var ink = spec?.Color ?? guide.Color?.Invoke(i,k) ?? (Config.Length == 0 ? color : SeriesInk(mapped < 0 ? k % SeriesCount : mapped, theme));
            var show = spec?.Hidden != true && (points != null || guide.SnapMode != ChartSnapMode.XY || k == nearest);
            Show(dot, show);
            if (!show) continue;
            var mx = x;
            if (k < Config.Length && guide.X == null && guide.ScaleX == null)
            {
                var marker = Arena.GetBoxModel(_grouped[i,k]).BorderBox;
                mx = marker.X - bounds.X + marker.Width / 2;
            }
            Locate(dot, (spec?.X ?? mx) - r, (spec?.Y ?? (y + PointY(k) - cy)) - r);
            Style(dot, s => s.Width(r * 2).Height(r * 2).BorderRadius(r).Background(ink));
        }
        Style(_vertical, s => s.Width(guide.StrokeWidth).Height(Height).Background(color));
        Style(_horizontal, s => s.Width(width).Height(guide.StrokeWidth).Background(color));
        if (_pointing) guide.OnCrosshairMove?.Invoke(i, x, y);
        if (tip == null || !showTooltip) return;
        Arena.SetBoundaries(_tip, tip.AllowHover ? NodeBoundaryFlags.None : NodeBoundaryFlags.IgnoreHitTest);
        var px = tip.FollowCursor && _pointing ? _x : x;
        var py = tip.FollowCursor && _pointing ? _y : y;
        Locate(_tip, Math.Clamp(px + tip.HorizontalShift - (tip.HorizontalPlacement == Side.Left ? 132 : 0), 0, Math.Max(0, width - 132)),
            Math.Clamp(py + tip.VerticalShift - (tip.VerticalPlacement == Side.Top ? 48 : 0), 0, Math.Max(0, Height - 36)));
        var slot = GetSlot($"tooltip-{i}") ?? GetSlot("tooltip");
        _tooltipContent.Update(i, slot);
        var label = tip.HideLabel ? "" : (tip.LabelFormatter?.Invoke(Labels[i]) ?? Labels[i]) + "  ";
        var item = (tip.HasRules ? _triggerText : null) ?? tip.Content?.Invoke(i) ?? guide.Template?.Invoke(i) ?? tip.RenderItem?.Invoke(i, guide.Y?.Invoke(i,nearest) ?? Datum(i,nearest)) ??
            ValueFormatter?.Invoke(i) ?? (Config.Length == 0 ? Values[i].ToString("0.##") :
                string.Join("  ", Config.Select(s => $"{s.Label} {s.Values[i]:0.##}")));
        Show(_tipIndicator, slot == null && !tip.HideIndicator && tip.Indicator == null);
        Show(_tipText, slot == null);
        Arena.SetText(_tipText, (tip.HideIndicator || tip.Indicator == null ? "" : tip.Indicator + "  ") + label + item);
        Style(_tip, s => s.FlexRow().AlignCenter().Gap(4).Width(132).Padding(8).Background(theme.Popover).Border(1, theme.Border)
            .Color(theme.PopoverForeground).FontSize(13).BorderRadius(theme.ControlRadius).BoxShadow(Shadow));
    }
}
