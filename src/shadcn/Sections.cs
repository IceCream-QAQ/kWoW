using WowUI.Core;
using WowUI.Style;

namespace shadcn;

internal sealed class FieldLayout(bool horizontal, int labelWidth, bool responsive) : Container
{
    internal bool Horizontal { get; private set; } = !responsive && horizontal;
    private bool Wide => Arena.GetBoxModel(RootNode).ContentBox.Width >= 448; // @md container, 28rem
    protected override void OnMounted()
    {
        base.OnMounted();
        // Nested components can finish mounting before their parent has a RootNode.
        foreach (var field in Arena.MountedComponents.OfType<Field>().ToArray()) field.AttachLayout(this);
        if (responsive) WatchFrames(_ =>
        {
            Horizontal = Wide;
            foreach (var field in Arena.MountedComponents.OfType<Field>().Where(f => f.LayoutGroup == this).ToArray())
                field.OnParametersUpdated();
        }, () => Horizontal != Wide);
    }
    internal int LabelWidth => labelWidth;
    protected override void Update(ShadTheme t) => Region(RootNode, t, 12);
}

public sealed partial class Field : ShadComponent
{
    public static Container CreateSet(bool horizontal, int labelWidth, bool responsive) =>
        new FieldLayout(horizontal, labelWidth, responsive);
    public bool ValidateOnModelUpdate { get; set; }
    public bool? KeepValue { get; set; }
    public object? ModelValue { get; set; }
    public Action<object?>? RestoreValue { get; set; }
    public Action? ResetValue { get; set; }
    private object? _lastModel;
    private bool _hasModel;
    private FieldLayout? _layout;
    internal FieldLayout? LayoutGroup => _layout;
    internal void AttachLayout(FieldLayout layout)
    {
        if (_layout == layout || Ancestor<FieldLayout>() != layout) return;
        _layout = layout;
        OnParametersUpdated();
    }
    public bool IsHorizontal => Horizontal || _layout?.Horizontal == true;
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
    private LucideIcon _required = null!;
    private NodeId _labelRow;
    private NodeId _label, _body, _description, _error;

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        _labelRow = Child(ref ctx, root, Key("label-row"));
        _required = MountIcon(ref ctx, _labelRow, ref d, "required", LucideAsterisk.Data, 12);
        _label = Part(ref ctx, _labelRow, ref d, "label", Label, Key("label"));
        Arena.AddEventListener(_labelRow, EventKind.Click, e => { if (ControlId != null) FocusControl(ControlId); });
        _body = Child(ref ctx, root, Key("body"));
        if (!MountSlot("control", ref ctx, _body, ref d)) MountSlot(ref ctx, _body, ref d);
        Arena.AddEventListener(_body, EventKind.Blur, e => { Touched = true; if (ValidateOnBlur) Validate(); }, true);
        void AfterChange(RoutedEvent e)
        {
            if (!(e.Kind == EventKind.TextInput ? ValidateOnInput : ValidateOnChange)) return;
            var held = RootNode;
            (Window?.Scheduler ?? WowUI.Reactive.ReactiveScheduler.Current).PostToFrame(() =>
            {
                if (!held.IsNone && held == RootNode) Validate();
            });
        }
        Arena.AddEventListener(_body, EventKind.TextInput, AfterChange, true);
        Arena.AddEventListener(_body, EventKind.Click, AfterChange, true);
        _description = Part(ref ctx, _body, ref d, "description", Description, Key("description"));
        _error = Part(ref ctx, _body, ref d, "error", "", Key("error"));
    }
    protected override void OnMounted()
    {
        _layout = Ancestor<FieldLayout>();
        _hasModel = false;
        base.OnMounted();
        if (ValidateOnMount) Validate();
    }
    private bool ValidateRules()
    {
        if (Validator != null) Error = Validator();
        if (Rules.Length != 0)
        {
            var errors = new List<string>();
            foreach (var rule in Rules)
            {
                var message = rule();
                if (string.IsNullOrEmpty(message)) continue;
                errors.Add(message);
                if (Bails) break;
            }
            Errors = errors.ToArray();
        }
        OnParametersUpdated();
        return string.IsNullOrEmpty(Error) && Errors.Length == 0;
    }
    protected override void Update(ShadTheme t)
    {
        var changed = _hasModel && !Equals(_lastModel, ModelValue);
        _hasModel = true;
        _lastModel = ModelValue;
        if (changed)
        {
            CancelValidation();
            SchemaErrors = [];
            if (!Standalone) Ancestor<Form>()?.InvalidateValidation();
        }
        if (changed && ValidateOnModelUpdate) { Validate(); return; }
        var horizontal = IsHorizontal;
        var labelWidth = LabelWidth != 0 ? LabelWidth : _layout?.LabelWidth ?? 0;
        Style(RootNode, s => (horizontal ? s.FlexRow() : s.FlexColumn()).Gap(8));
        Style(_body, s => s.FlexColumn().Gap(6).FlexGrow(horizontal ? 1 : 0));
        Style(_labelRow, s =>
        {
            s.FlexRow().AlignCenter().Gap(4);
            if (horizontal && labelWidth > 0) s.Width(labelWidth);
        });
        Show(_required.RootNode, Required);
        _required.Color = t.Destructive;
        UpdateText(_label, Label);
        TextStyle(_label, t.Foreground, t.LabelSize, t.LabelWeight);
        UpdateText(_description, Description);
        TextStyle(_description, t.MutedForeground, 13);
        var displayed = Messages;
        UpdateText(_error, string.Join("\n", displayed));
        TextStyle(_error, t.Destructive, 13);
        Show(_error, displayed.Length > 0 || HasSlot("error") && Error == null);
    }
}

public sealed partial class Form : ShadControl
{
    public Func<string, string?>? InitialError { get; set; }
    public Func<string, bool>? InitiallyTouched { get; set; }
    public bool KeepValues { get; set; } = true;
    private readonly Dictionary<string, (string? Error, bool Touched, object? Value)> _remembered = [];
    public string? SubmitLabel { get; set; }
    public bool ValidateOnMount { get; set; }
    public Action? OnReset { get; set; }
    public void Reset()
    {
        InvalidateValidation();
        _remembered.Clear();
        OnReset?.Invoke();
        foreach (var field in Fields())
        {
            field.CancelValidation();
            field.SchemaErrors = [];
            field.ResetValue?.Invoke();
            field.Touched = false;
            field.Error = null;
            field.Errors = [];
            field.OnParametersUpdated();
        }
    }
    protected override void OnMounted()
    {
        base.OnMounted();
        var arena = Arena;
        void Register(NodeArena owner, WowComponent component)
        {
            if (component is Field field && field.Name != null && Fields().Contains(field))
                Initialize(field);
        }
        void Remember(NodeArena owner, WowComponent component)
        {
            if (component is Field field && !field.Standalone && field.Name != null && !field.RootNode.IsNone)
            {
                var node = field.RootNode;
                while (!node.IsNone && node != RootNode) node = owner.GetTopology(node).Parent;
                if (node != RootNode) return;
                if (Pending) InvalidateValidation();
                if (field.KeepValue ?? KeepValues) _remembered[field.Name] = (field.Error, field.Touched, field.ModelValue);
                else _remembered.Remove(field.Name);
            }
        }
        foreach (var field in Fields()) Initialize(field);
        arena.ComponentMounted += Register;
        arena.ComponentUnmounting += Remember;
        AddDisposable(new ActionDisposable(() =>
        {
            arena.ComponentMounted -= Register;
            arena.ComponentUnmounting -= Remember;
        }));
        if (ValidateOnMount) ValidateAll();
    }
    private void Initialize(Field field)
    {
        var name = field.Name ?? field.Id;
        if (name == null) return;
        if ((field.KeepValue ?? KeepValues) && _remembered.TryGetValue(name, out var saved))
        {
            field.RestoreValue?.Invoke(saved.Value);
            field.Error = saved.Error;
            field.Touched = saved.Touched;
        }
        else
        {
            field.Error ??= InitialError?.Invoke(name);
            field.Touched = InitiallyTouched?.Invoke(name) == true;
        }
        field.OnParametersUpdated();
    }
    public Func<bool>? Validate { get; set; }
    public Action? OnSubmit { get; set; }
    public Action? OnInvalid { get; set; }
    protected override ElementTag Tag => ElementTag.Div;
    private NodeId _submit;

    private IEnumerable<Field> Fields()
    {
        foreach (var field in Arena.MountedComponents.OfType<Field>().ToArray())
        {
            if (field.Standalone) continue;
            var node = field.RootNode;
            while (!node.IsNone && node != RootNode) node = Arena.GetTopology(node).Parent;
            if (node == RootNode) yield return field;
        }
    }
    public IReadOnlyDictionary<string, string[]> SubmittedValues()
    {
        var values = new Dictionary<string, List<string>>();
        foreach (var control in Arena.MountedComponents.OfType<ShadControl>())
        {
            if (control.Name is not { Length: > 0 } name || control.Disabled || control.RootNode.IsNone) continue;
            var parent = Arena.GetTopology(control.RootNode).Parent;
            while (!parent.IsNone && parent != RootNode) parent = Arena.GetTopology(parent).Parent;
            if (parent.IsNone) continue;
            string[] field = control switch
            {
                Select s => s.SubmittedValues,
                ShadTextField t => [t.Value],
                ShadCheckable { Checked: true } check => [check.Value ?? "on"],
                InputOtp pin => [pin.Value],
                TagsInput tags => tags.Value,
                NumberField number => [number.Value.ToString(System.Globalization.CultureInfo.InvariantCulture)],
                _ => []
            };
            if (field.Length == 0) continue;
            if (!values.TryGetValue(name, out var list)) values[name] = list = [];
            list.AddRange(field);
        }
        return values.ToDictionary(pair => pair.Key, pair => pair.Value.ToArray());
    }

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        MountSlot(ref ctx, root, ref d);
        if (SubmitLabel != null) _submit = ActionNode(ref ctx, root, "submit", SubmitLabel, () => Submit());
        Arena.AddEventListener(root, EventKind.KeyDown, e =>
        {
            if (!e.IsDefaultPrevented && (VirtualKey)e.KeyCode == VirtualKey.Enter && Arena.GetTag(e.Target) == ElementTag.Input)
            {
                Consume(e);
                Submit();
            }
        });
    }
    protected override void Update(ShadTheme t)
    {
        Region(RootNode, t, 14);
        if (_submit.IsNone) return;
        Arena.SetText(_submit, SubmitLabel);
        ActionStyle(_submit, true);
    }
}

public sealed class Message : ShadComponent
{
    public string? Header { get; set; }
    public string? Avatar { get; set; }
    public string? Content { get; set; }
    public string? Time { get; set; }
    public string? Footer { get; set; }
    public bool End { get; set; }
    private NodeId _avatar, _body, _header, _content, _time;
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        if (!End) _avatar = Part(ref ctx, root, ref d, "avatar", Avatar, Key("avatar"));
        _body = Child(ref ctx, root, Key("body"));
        _header = Part(ref ctx, _body, ref d, "header", Header, Key("header"));
        _content = Part(ref ctx, _body, ref d, "content", Content, Key("content"), true);
        _time = Part(ref ctx, _body, ref d, HasSlot("footer") ? "footer" : "time", Footer ?? Time, Key("time"));
        MountSlot("actions", ref ctx, _body, ref d);
        if (End) _avatar = Part(ref ctx, root, ref d, "avatar", Avatar, Key("avatar"));
    }
    protected override void Update(ShadTheme t)
    {
        Style(RootNode, s => { s.FlexRow().Gap(10).Color(t.Foreground); s.Declaration.JustifyContent = (byte)(End ? 2 : 0); });
        Style(_body, s => { s.FlexColumn().Gap(4); s.Declaration.AlignItems = (byte)(End ? 3 : 1); });
        UpdateText(_avatar, Avatar);
        UpdateText(_header, Header);
        UpdateText(_time, Footer ?? Time);
        UpdateText(_content, Content);
        TextStyle(_header, t.Foreground, 13, 600);
        TextStyle(_time, t.MutedForeground, 12);
    }
}

public sealed class Bubble : ShadComponent
{
    public string? Content { get; set; }
    public bool End { get; set; }
    public bool Muted { get; set; }
    public string? Reactions { get; set; }
    public Side ReactionsSide { get; set; } = Side.Bottom;
    public bool ReactionsEnd { get; set; }
    public Variant Variant { get; set; }
    private NodeId _surface, _content, _reactions;
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        _surface = Child(ref ctx, root, Key("surface"));
        _content = Part(ref ctx, _surface, ref d, "content", Content, Key("content"), true);
        _reactions = Part(ref ctx, root, ref d, "reactions", Reactions, Key("reactions"));
        if (!_reactions.IsNone && ReactionsSide is Side.Left or Side.Top) Arena.MoveBefore(root, _reactions, _surface);
    }
    protected override void Update(ShadTheme t)
    {
        Style(RootNode, s =>
        {
            if (ReactionsSide is Side.Left or Side.Right)
            {
                s.FlexRow().AlignCenter().Gap(4);
                s.Declaration.JustifyContent = (byte)(End ? 2 : 0);
            }
            else { s.FlexColumn().Gap(4); s.Declaration.AlignItems = (byte)(End ? 3 : 1); }
        });
        UpdateText(_reactions, Reactions);
        if (!_reactions.IsNone) Style(_reactions, s =>
        {
            s.FlexRow().Gap(4).FontSize(12).Color(t.MutedForeground);
            if (ReactionsEnd) s.Declaration.JustifyContent = 2;
            WowUI.Layout.LayoutStyleTable.Edit(Arena, _reactions).AlignSelf = ReactionsEnd ? WowUI.Layout.AlignSelf.End : WowUI.Layout.AlignSelf.Start;
        });
        Style(_surface, s =>
        {
            var neutral = Muted || Variant is Variant.Muted or Variant.Secondary;
            var plain = Variant is Variant.Outline or Variant.Ghost;
            s.FlexColumn().Padding(12, 13).BorderRadius(t.Radius * 1.5f)
                .Background(plain ? default : neutral ? t.Muted : Variant == Variant.Tinted ? t.Primary.WithAlpha(0.12f)
                    : Variant == Variant.Destructive ? t.Destructive : t.Primary)
                .Color(plain || neutral || Variant == Variant.Tinted ? t.Foreground : Variant == Variant.Destructive ? new(255,255,255) : t.PrimaryForeground).FontSize(t.Metrics.Text);
            if (Variant == Variant.Outline) s.Border(1, t.Border);
        });
        UpdateText(_content, Content);
    }
}

public sealed class Marker : ShadComponent
{
    public string Text { get; set; } = "";
    public string? Icon { get; set; }
    public bool Separator { get; set; }
    public bool Bordered { get; set; }
    private NodeId _left, _label, _right, _icon;
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        _left = Child(ref ctx, root, Key("left"));
        _icon = Part(ref ctx, root, ref d, "icon", Icon, Key("icon"));
        _label = Part(ref ctx, root, ref d, "label", Text, Key("label"), true);
        _right = Child(ref ctx, root, Key("right"));
    }
    protected override void Update(ShadTheme t)
    {
        Style(RootNode, s => s.FlexRow().AlignCenter().Gap(10).FontSize(12).Color(t.MutedForeground));
        if (Bordered) Style(_label, s => s.FlexRow().AlignCenter().Padding(3, 8).Border(1, t.Border).BorderRadius(t.Radius));
        Show(_left, Separator);
        Show(_right, Separator);
        UpdateText(_icon, Icon);
        foreach (var rule in new[] { _left, _right }) Style(rule, s => s.FlexGrow(1).Height(1).Background(t.Border));
        UpdateText(_label, Text);
    }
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
    public ChartSeries[] Config { get; set; } = [];
    public ChartLegend LegendProps { get; set; } = new();
    private NodeId[] _barRows = [], _legends = [], _keys = [];
    private NodeId[,] _grouped = new NodeId[0,0];
    private float _minimum, _maximum;
    private float ProjectY(float value) => _maximum == _minimum ? Height :
        Height * (1 - (value - _minimum) / (_maximum - _minimum));
    private void BarGeometry(WowUI.Controls.InlineStyleBuilder style, float value)
    {
        var zero = ProjectY(0);
        var end = ProjectY(value);
        style.Height(Math.Abs(zero - end));
        style.Declaration.Margin = new EdgeInsets(0, 0, Math.Max(0, Height - Math.Max(zero, end)), 0);
    }
    private int SeriesCount => Math.Max(Config.Length, 1);
    private float Datum(int i, int series) => Config.Length == 0 ? Values[i] : Config[series].Values[i];
    private ColorRgba SeriesInk(int series, ShadTheme theme) => Config.Length == 0 ? SeriesColor ?? theme.Primary :
        (theme.IsDark ? Config[series].DarkColor : null) ?? Config[series].Color ?? (series % 5) switch
        {
            1 => theme.Charts.Chart2, 2 => theme.Charts.Chart3, 3 => theme.Charts.Chart4, 4 => theme.Charts.Chart5,
            _ => theme.Charts.Chart1
        };
    public string[] Labels { get; set; } = [];
    public float[] Values { get; set; } = [];
    public float Height { get; set; } = 132;
    public bool ShowValues { get; set; }
    public bool Cursor { get; set; } = true;
    public string? Series { get; set; }
    public ColorRgba? SeriesColor { get; set; }
    public Func<int, string>? ValueFormatter { get; set; }
    public Action<int>? HighlightChanged { get; set; }
    private NodeId _plot, _legend, _swatch, _legendLabel;
    public bool Legend { get; set; } = true;
    public Action<int>? OnSelect { get; set; }
    private NodeId[] _columns = [], _bars = [], _names = [], _values = [];
    protected override ElementTag Tag => ElementTag.Div;
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        if (Config.Length > 0)
        {
            if (Config.Any(s => s.Values.Length != Labels.Length)) throw new ArgumentException("Each series needs a value per label.");
            Values = Config[0].Values;
        }
        if (Values.Length != Labels.Length) throw new ArgumentException("One value per label is required.");
        _plot = Child(ref ctx, root, Key("plot"));
        MountSlot(ref ctx, _plot, ref d);
        _legend = Child(ref ctx, root, LegendProps.Attributes.Id ?? Key("legend"));
        LegendProps.Attributes.Attach(Arena, _legend, ref d);
        if (LegendProps.Top) Arena.MoveBefore(root, _legend, _plot);
        _legends = new NodeId[Config.Length];
        _keys = new NodeId[Config.Length];
        _barRows = new NodeId[Labels.Length];
        _grouped = new NodeId[Labels.Length, Config.Length];
        if (!MountSlot("legend", ref ctx, _legend, ref d) && Config.Length > 0)
        {
            for (var k = 0; k < Config.Length; k++)
            {
                var series = k;
                var name = LegendProps.NameKey == null ? Key($"legend-row-{k}") : $"{LegendProps.NameKey}-{Config[k].Key}";
                var row = Child(ref ctx, _legend, name, LegendProps.OnSelect == null ? ElementTag.Div : ElementTag.Button);
                if (LegendProps.OnSelect != null) Activate(row, () => LegendProps.OnSelect(series));
                Style(row, s => s.FlexRow().AlignCenter().Gap(4));
                _keys[k] = Child(ref ctx, row, Key($"legend-key-{k}"));
                if (!LegendProps.HideIcon) MountSlot($"legend-icon-{k}", ref ctx, _keys[k], ref d);
                _legends[k] = Part(ref ctx, row, ref d, HasSlot($"legend-item-{k}") ? $"legend-item-{k}" : $"legend-label-{k}", Config[k].Label, Key($"legend-text-{k}"));
            }
        }
        else if (!HasSlot("legend"))
        {
            _swatch = Child(ref ctx, _legend, Key("swatch"));
            _legendLabel = Part(ref ctx, _legend, ref d, "legend-item", "", Key("series"));
        }
        _columns = new NodeId[Labels.Length];
        _names = new NodeId[Labels.Length];
        _values = new NodeId[Labels.Length];
        _bars = new NodeId[Labels.Length];
        for (var i = 0; i < _columns.Length; i++)
        {
            var index = i;
            var column = _columns[i] = ActionNode(ref ctx, _plot, $"column-{i}", "", () => OnSelect?.Invoke(index));
            Arena.AddEventListener(column, EventKind.PointerEnter, e => Highlight(index, e));
            Arena.AddEventListener(column, EventKind.PointerMove, e => Highlight(index, e));
            Arena.AddEventListener(column, EventKind.PointerLeave, e => Highlight(-1, e));
            Arena.AddEventListener(column, EventKind.Focus, e => Highlight(index, e));
            if ((Crosshair.Tooltip ?? Tooltip) is { HasRules: true } tooltip)
                foreach (var kind in tooltip.Events)
                {
                    if (kind is EventKind.PointerEnter or EventKind.PointerMove or EventKind.PointerLeave or EventKind.Focus or EventKind.Blur) continue;
                    Arena.AddEventListener(column, kind, e => Highlight(index, e));
                }
            Arena.AddEventListener(column, EventKind.Blur, e => Highlight(-1, null));
            _values[i] = ctx.CreateText(column);
            if (Config.Length == 0) _bars[i] = Child(ref ctx, column, Key($"bar-{i}"));
            else
            {
                var row = _barRows[i] = Child(ref ctx, column, Key($"bars-{i}"));
                for (var k = 0; k < Config.Length; k++) _grouped[i,k] = Child(ref ctx, row, Key($"bar-{i}-{k}"));
                _bars[i] = _grouped[i,0];
            }
            _names[i] = ctx.CreateText(column);
        }
        CreateCursor(ref ctx, ref d);
    }
    protected override void Update(ShadTheme t)
    {
        if (Values.Length != _columns.Length || Labels.Length != Values.Length || Values.Any(v => !float.IsFinite(v)))
            throw new ArgumentException("Use finite values. Rebuild the chart when the label count changes.");
        if (Config.Length != _keys.Length || Config.Any(s => s.Values.Length != Labels.Length || s.Values.Any(v => !float.IsFinite(v))))
            throw new ArgumentException("Rebuild when changing the number of series. Values must be finite.");
        if (Config.Length > 0) Values = Config[0].Values;
        var values = Config.Length == 0 ? Values : Config.SelectMany(s => s.Values);
        _maximum = Math.Max(0, values.DefaultIfEmpty().Max());
        _minimum = Math.Min(0, values.DefaultIfEmpty().Min());
        PrepareScales();
        var color = SeriesColor ?? t.Primary;
        Region(RootNode, t, 56);
        Style(_plot, s => s.FlexRow().Height(Height + 24 + (ShowValues ? 20 : 0)));
        Show(_legend, Legend && (Config.Length > 0 || Series != null || HasSlot("legend") || HasSlot("legend-item")));
        Style(_legend, s =>
        {
            (LegendProps.Vertical ? s.FlexColumn() : s.FlexRow()).Gap(LegendProps.Gap).AlignCenter().JustifyCenter().FontSize(12);
            LegendProps.Attributes.Customize(s);
        });
        for (var k = 0; k < _keys.Length; k++)
        {
            if (_keys[k].IsNone) continue;
            Show(_keys[k], !HasSlot($"legend-item-{k}"));
            if (!LegendProps.HideIcon && HasSlot($"legend-icon-{k}")) Style(_keys[k], s => s.Width(12).Height(12).Color(SeriesInk(k,t)));
            else Style(_keys[k], s => s.Width(8).Height(8).Background(SeriesInk(k, t)).BorderRadius(2));
            UpdateText(_legends[k], LegendProps.FormatLabel?.Invoke(Config[k].Label) ?? Config[k].Label);
        }
        if (!_swatch.IsNone) Show(_swatch, !LegendProps.HideIcon);
        if (!_swatch.IsNone) Style(_swatch, s => s.Width(8).Height(8).Background(color).BorderRadius(2));
        UpdateText(_legendLabel, Series != null ? LegendProps.FormatLabel?.Invoke(Series) ?? Series : null);
        for (var i = 0; i < _columns.Length; i++)
        {
            var col = _columns[i];
            SetControlState(col, SemanticsRole.Button, Labels[i], value: Values[i].ToString());
            Style(col, s =>
            {
                s.FlexColumn().Gap(4).FlexGrow(1).Width(0).AlignCenter().BorderRadius(t.ControlRadius);
                s.Declaration.JustifyContent = 2;
                if (_columns.Length > 1 && !ShowValues)
                    s.Declaration.AlignItems = (byte)(i == 0 ? 1 : i == _columns.Length - 1 ? 3 : 2);
                if (Cursor && Hovered(col)) s.Background(t.Muted);
                FocusRing(s, t, col);
            });
            Arena.SetText(_values[i], ValueFormatter?.Invoke(i) ?? Values[i].ToString("0.##"));
            Show(_values[i], ShowValues);
            Arena.SetText(_names[i], Labels[i]);
            Show(_names[i], true);
            Style(_names[i], s => s.FlexRow().AlignCenter().JustifyCenter().Width(CssLength.Percent(71))
                .Height(20).FontSize(12).Color(t.MutedForeground));
            TextStyle(_values[i], t.Foreground, 12, 500);
            if (Config.Length == 0)
                Style(_bars[i], s => { s.Width(CssLength.Percent(71)).BorderRadius(2).Background(color); BarGeometry(s, Values[i]); });
            else
            {
                Style(_barRows[i], s =>
                {
                    s.FlexRow().Gap(3).Width(CssLength.Percent(78)).Height(Height);
                    s.Declaration.AlignItems = 3;
                });
                for (var k = 0; k < Config.Length; k++)
                    Style(_grouped[i,k], s =>
                    {
                        s.Width(0).FlexGrow(1).BorderRadius(2).Background(SeriesInk(k,t));
                        BarGeometry(s, Datum(i,k));
                        Config[k].Style?.Invoke(i, s);
                    });
            }
        }
        DrawCursor(t);
    }
}
