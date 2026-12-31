using WowUI.Core;
using WowUI.Style;

namespace shadcn;

/// <summary>Guide and tooltip settings for the native categorical X axis and numeric Y axis.</summary>
public enum ChartSnapMode { X, XY }

public sealed record ChartScale(float Min, float Max, float Start, float End, Func<float, float>? Transform)
{
    public float Map(float value) => impl.ChartContainerKt.mapValue(this, value);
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

public sealed partial class ChartTooltip
{
    public void On(string selector, EventKind kind, Func<int, int, string?> render) => logic.on(selector, kind, render);
    internal bool Handles(EventKind kind) => logic.handles(kind);
    internal EventKind[] Events => logic.events();
    internal bool HasRules => logic.hasRules();
    internal string? Match(EventKind kind, int row, int series, string key, string? id) =>
        logic.match(kind, row, series, key, id);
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
    public int HighlightedIndex { get; internal set; } = -1;
    internal int GuideCount => logic.guideCount(this);
    internal void PrepareScales() =>
        logic.prepareScales(this);

    public string? HighlightedId => logic.highlightedId(this);
    internal void CreateCursor(ref ComponentMountContext ctx, ref DisposableBag d) =>
        logic.createCursor(this, ref ctx, ref d);

    protected override void OnMounted() =>
        logic.onMounted(this);

    internal void Highlight(int index, RoutedEvent? e) =>
        logic.highlight(this, index, e);

    internal void DrawCursor(ShadTheme theme) =>
        logic.drawCursor(this, theme);
}
