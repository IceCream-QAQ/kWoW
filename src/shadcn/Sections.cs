using WowUI.Core;
using WowUI.Style;

namespace shadcn;

internal sealed class FieldLayout(bool horizontal, int labelWidth, bool responsive) : Container
{
    internal void BaseFieldLayoutOnMounted() => base.OnMounted();

    internal bool Responsive => responsive;
    internal bool Horizontal { get; set; } = !responsive && horizontal;
    internal bool Wide => impl.FormKt.fieldLayoutWide(this); // md container, 28rem
    protected override void OnMounted() =>
        impl.FormKt.fieldLayoutOnMounted(this);
    internal int LabelWidth => labelWidth;
    protected override void Update(ShadTheme t) =>
        impl.FormKt.fieldLayoutUpdate(this, t);
}

public sealed partial class Field : ShadComponent
{
    internal void BaseFieldOnMounted() => base.OnMounted();
    internal void BaseFieldOnUnmounting() => base.OnUnmounting();

    public static Container CreateSet(bool horizontal, int labelWidth, bool responsive) =>
        new FieldLayout(horizontal, labelWidth, responsive);
    public bool ValidateOnModelUpdate { get; set; }
    public bool? KeepValue { get; set; }
    public object? ModelValue { get; set; }
    public Action<object?>? RestoreValue { get; set; }
    public Action? ResetValue { get; set; }
    internal FieldLayout? LayoutGroup => logic.layoutGroup(this);
    internal void AttachLayout(FieldLayout layout) =>
        logic.attachLayout(this, layout);
    public bool IsHorizontal => logic.isHorizontal(this);
    public string Label { get; set; } = "";
    public string? Description { get; set; }
    public string? Error { get; set; }
    public bool Horizontal { get; set; }
    public Func<string?>? Validator { get; set; }
    public string? ControlId { get; set; }
    public string[] Errors { get; set; } = [];
    public bool ValidateOnBlur { get; set; }
    public bool ValidateOnInput { get; set; }
    public bool ValidateOnChange { get; set; }
    public bool Bails { get; set; } = true;
    public Func<string?>[] Rules { get; set; } = [];
    public bool ValidateOnMount { get; set; }
    public bool Standalone { get; set; }
    public bool Touched { get; set; }
    public int LabelWidth { get; set; }

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);
    protected override void OnMounted() =>
        logic.onMounted(this);
    internal bool ValidateRules() =>
        logic.validateRules(this);
    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
}

public sealed partial class Form : ShadControl
{
    internal void BaseFormOnMounted() => base.OnMounted();
    internal void BaseFormOnUnmounting() => base.OnUnmounting();

    public Func<string, string?>? InitialError { get; set; }
    public Func<string, bool>? InitiallyTouched { get; set; }
    public bool KeepValues { get; set; } = true;
    public string? SubmitLabel { get; set; }
    public bool ValidateOnMount { get; set; }
    public Action? OnReset { get; set; }
    public void Reset() =>
        logic.reset(this);
    protected override void OnMounted() =>
        logic.onMounted(this);

    public Func<bool>? Validate { get; set; }
    public Action? OnSubmit { get; set; }
    public Action? OnInvalid { get; set; }

    protected override ElementTag Tag => logic.tag(this);

    public IReadOnlyDictionary<string, string[]> SubmittedValues() => logic.submittedValues(this);

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);
    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
}

public sealed partial class Message : ShadComponent
{
    public string? Header { get; set; }
    public string? Avatar { get; set; }
    public string? Content { get; set; }
    public string? Time { get; set; }
    public string? Footer { get; set; }
    public bool End { get; set; }

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);
    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
}

public sealed partial class Bubble : ShadComponent
{
    public string? Content { get; set; }
    public bool End { get; set; }
    public bool Muted { get; set; }
    public string? Reactions { get; set; }
    public Side ReactionsSide { get; set; } = Side.Bottom;
    public bool ReactionsEnd { get; set; }
    public Variant Variant { get; set; }

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);
    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
}

public sealed partial class Marker : ShadComponent
{
    public string Text { get; set; } = "";
    public string? Icon { get; set; }
    public bool Separator { get; set; }
    public bool Bordered { get; set; }

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);
    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
}

public sealed class ChartSeries
{
    public string Key { get; set; } = "";
    public string Label { get; set; } = "";
    public float[] Values { get; set; } = [];
    public ColorRgba? Color { get; set; }
    public ColorRgba? DarkColor { get; set; }
    public Action<int, WowUI.Controls.InlineStyleBuilder>? Style { get; set; }
}

public sealed class ChartLegend
{
    public string? NameKey { get; set; }
    public PartAttributes Attributes { get; } = new();
    public Action<int>? OnSelect { get; set; }
    public bool HideIcon { get; set; }
    public bool Top { get; set; }
    public bool Vertical { get; set; }
    public float Gap { get; set; } = 6;
    public Func<string, string>? FormatLabel { get; set; }
}

public sealed partial class ChartContainer : ShadControl
{
    internal void BaseChartContainerOnMounted() => base.OnMounted();

    public ChartSeries[] Config { get; set; } = [];
    public ChartLegend LegendProps { get; set; } = new();
    internal float ProjectY(float value) =>
        logic.projectY(this, value);
    internal void BarGeometry(WowUI.Controls.InlineStyleBuilder style, float value) =>
        logic.barGeometry(this, style, value);
    internal int SeriesCount => logic.seriesCount(this);
    internal float Datum(int i, int series) => logic.datum(this, i, series);
    internal ColorRgba SeriesInk(int series, ShadTheme theme) =>
        logic.seriesInk(this, series, theme);
    public string[] Labels { get; set; } = [];
    public float[] Values { get; set; } = [];
    public float Height { get; set; } = 132;
    public bool ShowValues { get; set; }
    public bool Cursor { get; set; } = true;
    public string? Series { get; set; }
    public ColorRgba? SeriesColor { get; set; }
    public Func<int, string>? ValueFormatter { get; set; }
    public Action<int>? HighlightChanged { get; set; }
    public bool Legend { get; set; } = true;
    public Action<int>? OnSelect { get; set; }

    protected override ElementTag Tag => logic.tag(this);
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);
    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
}
