using System.Globalization;
using WowUI.Core;
using WowUI.Platform.Abstractions;
using WowUI.Reactive;

namespace shadcn;

public class InputOtp : ShadControl
{
    public string Placeholder { get; set; } = "";
    public int MinLength { get; set; }
    public bool Valid => Value.Length >= MinLength && (!Required || Value.Length != 0) && (!RequireComplete || Value.Length == MaxLength);
    public Action<int>? Selected { get; set; }
    public Action<string>? OnChange { get; set; }
    public Action<string>? OnPaste { get; set; }
    public int MaxLength { get; set; } = 6;
    public string TextAlign { get; set; } = "center";
    public float CellWidth { get; set; }
    public float CellHeight { get; set; }
    public int ActiveCell => Array.FindIndex(_cells, Focused);
    public bool Mask { get; set; }
    public bool ReadOnly { get; set; }
    public bool RequireComplete { get; set; }
    public InputType Type { get; set; } = InputType.Number;
    public bool Numeric
    {
        get => Type == InputType.Number;
        set { if (value) Type = InputType.Number; else if (Numeric) Type = InputType.Text; }
    }
    private bool Masked => Mask || Type == InputType.Password;
    public int[] Groups { get; set; } = [];
    public Func<string, string>? PasteTransformer { get; set; }
    public Action<string>? InputChanged { get; set; }
    public Action? Invalid { get; set; }
    public string? Pattern { get; set; }
    private readonly HashSet<int> _breaks = [];
    public string Value { get; set; } = "";
    public Action<string>? ValueChanged { get; set; }
    public Action<string>? Completed { get; set; }
    protected virtual bool Separate => false;
    protected override ElementTag Tag => ElementTag.Div;
    private NodeId[] _cells = [];
    private int _cursor;

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        if (MaxLength is < 1 or > 64) throw new ArgumentOutOfRangeException(nameof(MaxLength));
        _breaks.Clear();
        if (Groups.Length > 0 && (Groups.Any(n => n <= 0) || Groups.Sum() != MaxLength))
            throw new ArgumentException("Group sizes must add up to the input length.");
        var split = 0;
        foreach (var length in Groups) _breaks.Add(split += length);
        _cells = new NodeId[MaxLength];
        for (var i = 0; i < MaxLength; i++)
        {
            var index = i;
            if (_breaks.Contains(i) && !MountSlot($"separator-{i}", ref ctx, root, ref d))
                MountIcon(ref ctx, root, ref d, $"separator-{i}", LucideMinus.Data);
            var cell = _cells[i] = Child(ref ctx, root, Key($"digit-{i}"), ElementTag.Input);
            MountSlot($"cell-{i}", ref ctx, cell, ref d);
            Arena.SetTabIndex(cell, i == 0 ? 0 : -1);
            WatchInteraction(cell);
            Arena.AddEventListener(cell, EventKind.Focus, e => { _cursor = Math.Min(index, Value.Length); Selected?.Invoke(index); });
            Arena.AddEventListener(cell, EventKind.Blur, e =>
            {
                if (_cells.Contains(e.RelatedTarget)) return;
                if (!Valid) Invalid?.Invoke(); else OnChange?.Invoke(Value);
            });
            Arena.AddEventListener(cell, EventKind.PointerDown, e => Move(Separate ? index : Value.Length));
            Arena.AddEventListener(cell, EventKind.TextInput, e =>
            {
                if (!Disabled && !ReadOnly && !string.IsNullOrEmpty(e.Text)) Insert(e.Text);
                Consume(e);
            });
            Arena.AddEventListener(cell, EventKind.KeyDown, e =>
            {
                if (Disabled || ReadOnly) return;
                switch ((VirtualKey)e.KeyCode)
                {
                    case VirtualKey.Left: Move(_cursor - 1); break;
                    case VirtualKey.Right: Move(_cursor + 1); break;
                    case VirtualKey.Backspace when _cursor > 0:
                        Change(Value.Remove(_cursor - 1, 1), _cursor - 1); break;
                    case VirtualKey.Delete when _cursor < Value.Length:
                        Change(Value.Remove(_cursor, 1), _cursor); break;
                    case VirtualKey.V when (e.Modifiers & (KeyModifiers.Control | KeyModifiers.Meta)) != 0:
                        if (InputServicesAmbient.TryGetClipboard(Arena)?.TryGetText(out var paste) == true)
                        {
                            OnPaste?.Invoke(paste);
                            Insert(PasteTransformer?.Invoke(paste) ?? paste);
                        }
                        break;
                    default: return;
                }
                Consume(e);
            });
        }
    }

    private void Move(int index)
    {
        _cursor = Math.Clamp(index, 0, Value.Length);
        Window?.Focus.Focus(_cells[Math.Min(_cursor, MaxLength - 1)]);
    }
    private void Insert(string text)
    {
        var digits = new string(text.Where(c => Numeric ? char.IsAsciiDigit(c) : !char.IsControl(c) && !char.IsSurrogate(c)).Take(MaxLength).ToArray());
        if (digits.Length == 0) return;
        var at = digits.Length == MaxLength ? 0 : _cursor;
        var end = Math.Min(MaxLength, at + digits.Length);
        Change(Value[..at] + digits[..(end - at)] + Value[Math.Min(Value.Length, end)..], end);
    }
    private void Change(string next, int cursor)
    {
        if (Pattern != null && !System.Text.RegularExpressions.Regex.IsMatch(next, Pattern,
                System.Text.RegularExpressions.RegexOptions.None, TimeSpan.FromMilliseconds(50)))
        { Invalid?.Invoke(); return; }
        var changed = Value != next;
        Value = next;
        OnParametersUpdated();
        Move(cursor);
        if (!changed) return;
        InputChanged?.Invoke(next);
        ValueChanged?.Invoke(next);
        if (next.Length == MaxLength) Completed?.Invoke(next);
    }
    protected override void Update(ShadTheme t)
    {
        if (Value.Length > _cells.Length || Numeric && Value.Any(c => !char.IsAsciiDigit(c))) throw new ArgumentException("Expected digits within the configured length.");
        _cursor = Math.Min(_cursor, Value.Length);
        Style(RootNode, s => s.FlexRow().Gap(0).AlignCenter());
        for (var i = 0; i < _cells.Length; i++)
        {
            var cell = _cells[i];
            NodeTextInputOptionsTable.SetOptions(Arena, cell, InputHints.For(Type, Masked, false, ReadOnly || Disabled, true));
            if (!HasSlot($"cell-{i}")) Arena.SetText(cell, i >= Value.Length ?
                Placeholder.Length == 0 ? "" : Placeholder[i % Placeholder.Length].ToString() : Masked ? "•" : Value[i].ToString());
            SetControlState(cell, SemanticsRole.TextBox, Local($"{AriaLabel ?? "PIN"} {i + 1}", $"{AriaLabel ?? "PIN"} {i + 1}",
                "pinInputLabelIndexed").Replace("{index}", (i + 1).ToString()).Replace("{total}", MaxLength.ToString()));
            Style(cell, s =>
            {
                var size = Separate ? 36 : t.Metrics.Heights.Default;
                var first = i == 0 || _breaks.Contains(i);
                var last = i == MaxLength - 1 || _breaks.Contains(i + 1);
                s.FlexRow().AlignCenter().Width(CellWidth > 0 ? CellWidth : size).Height(CellHeight > 0 ? CellHeight : size)
                    .FontSize(14).Color(t.Foreground).Border(1, Focused(cell) ? t.Ring : t.Input);
                s.Declaration.JustifyContent = (byte)(TextAlign == "left" ? 0 : TextAlign == "right" ? 2 : 1);
                s.Declaration.Border = new EdgeInsets(1, 1, 1, first ? 1 : 0);
                s.Declaration.BorderTopLeftRadius = s.Declaration.BorderBottomLeftRadius = first ? t.ControlRadius : 0;
                s.Declaration.BorderTopRightRadius = s.Declaration.BorderBottomRightRadius = last ? t.ControlRadius : 0;
                FocusRing(s, t, cell);
            });
        }
    }
}

public sealed class PinInput : InputOtp
{
    public PinInput() => MaxLength = 4;
    protected override bool Separate => true;
}

public sealed class NumberField : ShadControl
{
    public double Value { get; set; }
    public double Min { get; set; } = double.MinValue;
    public double Max { get; set; } = double.MaxValue;
    public double Step { get; set; } = 1;
    public Action<double>? ValueChanged { get; set; }
    private Input _input = null!;
    public string? Unit { get; set; }
    public bool ReadOnly { get; set; }
    public bool StepSnapping { get; set; }
    public bool AllowInvalid { get; set; }
    public bool KeepValueOnUnparsableInput { get; set; }
    public bool FocusOnChange { get; set; }
    public bool DisableWheelChange { get; set; }
    public bool InvertWheelChange { get; set; }
    public string Format { get; set; } = "G15";
    public string? FormatLocale { get; set; }
    public NumberFormat? FormatOptions { get; set; }
    public string? CurrencySymbol { get; set; }
    public bool UseGrouping { get; set; } = true;
    public bool AlwaysSign { get; set; }
    public Action<Input>? InputProps { get; set; }
    public Func<double, string>? FormatValue { get; set; }
    public Func<string, double>? ParseValue { get; set; }
    private CultureInfo Culture
    {
        get
        {
            var culture = FormatLocale == null ? CultureInfo.InvariantCulture : CultureInfo.GetCultureInfo(FormatLocale);
            if (UseGrouping && CurrencySymbol == null) return culture;
            var copy = (CultureInfo)culture.Clone();
            if (CurrencySymbol != null) copy.NumberFormat.CurrencySymbol = CurrencySymbol;
            if (!UseGrouping)
            {
                copy.NumberFormat.NumberGroupSizes = [0];
                copy.NumberFormat.PercentGroupSizes = [0];
                copy.NumberFormat.CurrencyGroupSizes = [0];
            }
            return copy;
        }
    }
    public double? StartingValue { get; set; }
    private NodeId _minus, _plus, _unit;
    protected override bool IsDisabled(NodeId node) => Disabled || ReadOnly;
    protected override ElementTag Tag => ElementTag.Div;

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        _minus = IconAction(ref ctx, root, ref d, "minus", LucideMinus.Data, () => Change(Value - Step), "decrement");
        if (StartingValue.HasValue) Value = StartingValue.Value;
        _input = new Input { Id = Key("value"), OnSubmit = Commit, Borderless = true };
        InputProps?.Invoke(_input);
        _input.Customize(s => s.FlexGrow(1).Width(0).JustifyCenter().Height(Palette.Metrics.Heights.Default - 2));
        ctx.MountChild(_input, root, ref d);
        Arena.AddEventListener(_input.RootNode, EventKind.Blur, e => Commit());
        _unit = Part(ref ctx, root, ref d, "unit", Unit, Key("unit"));
        _plus = IconAction(ref ctx, root, ref d, "plus", LucidePlus.Data, () => Change(Value + Step), "increment");
        Arena.AddEventListener(root, EventKind.Scroll, e =>
        {
            if (DisableWheelChange || Disabled || ReadOnly || !Focused(_input.RootNode) || e.DeltaY == 0) return;
            Change(Value + Math.Sign(e.DeltaY) * Step * (InvertWheelChange ? -1 : 1));
            Consume(e);
        });
        Arena.AddEventListener(root, EventKind.KeyDown, e =>
        {
            var key = (VirtualKey)e.KeyCode;
            if (Disabled || ReadOnly || key is not (VirtualKey.Up or VirtualKey.Down)) return;
            Consume(e);
            Change(Value + (key == VirtualKey.Up ? Step : -Step));
        });
    }
    private string DisplayValue() => FormatValue?.Invoke(Value) ?? FormatOptions?.Format(Value, Culture) ??
        ((AlwaysSign && Value >= 0 ? Culture.NumberFormat.PositiveSign : "") + Value.ToString(Format, Culture));
    private void Commit()
    {
        if (Disabled || ReadOnly || _input.Value == DisplayValue()) return;
        var text = _input.Value;
        var percent = Format.StartsWith("P", StringComparison.OrdinalIgnoreCase);
        if (percent) text = text.Replace(Culture.NumberFormat.PercentSymbol, "").Trim();
        double? normalized = ParseValue != null ? ParseValue(_input.Value) : FormatOptions != null ? FormatOptions.Parse(_input.Value, Culture) :
            double.TryParse(text, NumberStyles.Currency | NumberStyles.AllowExponent, Culture, out var parsed) ? parsed / (percent ? 100 : 1) : null;
        if (normalized is double next && double.IsFinite(next)) Change(next);
        else if (!KeepValueOnUnparsableInput) OnParametersUpdated();
    }
    private void Change(double next)
    {
        var previous = Value;
        var start = Min == double.MinValue ? 0 : Min;
        if (StepSnapping) next = start + Math.Round((next - start) / Step, MidpointRounding.AwayFromZero) * Step;
        Value = AllowInvalid ? next : Math.Clamp(next, Min, Max);
        OnParametersUpdated();
        if (Value != previous)
        {
            ValueChanged?.Invoke(Value);
            if (FocusOnChange) Window?.Focus.Focus(_input.RootNode);
        }
    }
    protected override void Update(ShadTheme t)
    {
        if (Min > Max || !double.IsFinite(Step) || Step <= 0 || !double.IsFinite(Value)) throw new ArgumentOutOfRangeException(nameof(Value));
        if (!AllowInvalid) Value = Math.Clamp(Value, Min, Max);
        Style(RootNode, s => s.FlexRow().AlignCenter().Border(1, t.Input).BorderRadius(t.ControlRadius)
            .Background(t.IsDark ? t.TintInput(0.3f) : default).Color(t.Foreground).FontSize(t.LabelSize));
        void StepButton(NodeId node, bool limit)
        {
            SetControlState(node, SemanticsRole.Button, node == _minus ? Local("减少", "Decrease") : Local("增加", "Increase"));
            Arena.SetStateFlag(node, ElementStateFlags.Disabled, limit || Disabled || ReadOnly);
            Style(node, s => s.FlexRow().AlignCenter().JustifyCenter().Width(32).Height(t.Metrics.Heights.Default - 2)
                .Opacity(limit || Disabled || ReadOnly ? 0.5f : 1).Background(Hovered(node) ? t.Muted : default));
        }
        StepButton(_minus, Value <= Min);
        StepButton(_plus, Value >= Max);
        UpdateText(_unit, Unit);
        _input.Disabled = Disabled;
        _input.ReadOnly = ReadOnly;
        _input.Value = DisplayValue();
        _input.Theme = t;
        _input.OnParametersUpdated();
    }
}

public sealed class TagsInput : ShadControl
{
    public string[] Value { get; set; } = [];
    public int Max { get; set; } = 20;
    public string? Placeholder { get; set; }
    public Action<string[]>? ValueChanged { get; set; }
    public bool AddOnPaste { get; set; }
    public bool AddOnTab { get; set; }
    public bool AddOnBlur { get; set; }
    public bool Duplicate { get; set; }
    public string Delimiter { get; set; } = ",";
    public Func<string, string>? ConvertValue { get; set; }
    public Func<string, string>? DisplayValue { get; set; }
    public Func<string, string>? RemoveLabel { get; set; }
    public Action<string>? Invalid { get; set; }
    public Action<string>? AddTag { get; set; }
    public Action<string>? RemoveTag { get; set; }
    public Action<Input>? InputProps { get; set; }
    public Func<string, int, WowComponent>? RenderTag { get; set; }
    public Func<string, int, WowComponent>? RenderRemove { get; set; }
    private Input _input = null!;
    private ConditionalSlot _tags = null!;
    private string[]? _previous;
    private int _revision;
    protected override ElementTag Tag => ElementTag.Div;

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        var tags = Child(ref ctx, root, Key("tags"));
        Style(tags, s => s.FlexRow().AlignCenter().Gap(4));
        _tags = Branch(tags, ref d);
        _previous = null;
        _input = new Input { Id = Key("editor"), OnSubmit = Add, Borderless = true };
        InputProps?.Invoke(_input);
        _input.Customize(s => s.FlexGrow(1).Width(0).Height(28).Padding(0, 4));
        ctx.MountChild(_input, root, ref d);
        Arena.AddEventListener(root, EventKind.KeyDown, e =>
        {
            if (e.Target != _input.InputNode || Disabled) return;
            if (AddOnTab && (VirtualKey)e.KeyCode == VirtualKey.Tab) Add();
            if (AddOnPaste && (VirtualKey)e.KeyCode == VirtualKey.V && (e.Modifiers & (KeyModifiers.Control | KeyModifiers.Meta)) != 0
                && InputServicesAmbient.TryGetClipboard(Arena)?.TryGetText(out var clipboard) == true)
            {
                e.StopImmediatePropagation();
                Paste(clipboard);
            }
            if (_input.Value.Length == 0 && Value.Length > 0 && (VirtualKey)e.KeyCode == VirtualKey.Backspace)
            {
                Consume(e);
                Remove(Value.Length - 1);
            }
        }, true);
        Arena.AddEventListener(_input.InputNode, EventKind.Blur, e =>
        {
            if (AddOnBlur || AddOnTab && Window?.Focus.LastFocusOrigin == FocusOrigin.Keyboard) Add();
        });
        Arena.AddEventListener(root, EventKind.TextInput, e =>
        {
            if (Disabled || string.IsNullOrEmpty(e.Text) || Delimiter.Length == 0 || !e.Text.Contains(Delimiter)) return;
            e.StopImmediatePropagation();
            Paste(_input.Value + e.Text);
        }, true);
    }

    public void Paste(string text)
    {
        if (Disabled) return;
        foreach (var tag in text.Split([Delimiter, "\n", "\r"], StringSplitOptions.RemoveEmptyEntries))
            TryAdd(tag);
    }
    private void Add() => TryAdd(_input.Value);
    private void TryAdd(string raw)
    {
        var next = ConvertValue?.Invoke(raw.Trim()) ?? raw.Trim();
        if (Disabled || next.Length == 0) return;
        if (Value.Length >= Max || !Duplicate && Value.Contains(next)) { Invalid?.Invoke(next); return; }
        _input.Value = "";
        Value = [.. Value, next];
        OnParametersUpdated();
        ValueChanged?.Invoke(Value);
        AddTag?.Invoke(next);
    }
    private void Remove(int index)
    {
        if (Disabled) return;
        var removed = Value[index];
        Value = Value.Where((_, i) => i != index).ToArray();
        RemoveTag?.Invoke(removed);
        OnParametersUpdated();
        ValueChanged?.Invoke(Value);
    }
    private void BuildTags(ref ComponentMountContext ctx, NodeId parent, NodeId before, ref DisposableBag d)
    {
        for (var i = 0; i < Value.Length; i++)
        {
            var index = i;
            var text = DisplayValue?.Invoke(Value[i]) ?? Value[i];
            var tag = ActionNode(ref ctx, parent, $"remove-{i}", "", () => Remove(index));
            if (!MountSlot($"tag-{i}", ref ctx, tag, ref d))
            {
                if (RenderTag != null) ctx.MountChild(RenderTag(Value[i], i), tag, ref d);
                else ctx.CreateText(tag, text);
            }
            if (!MountSlot($"remove-{i}", ref ctx, tag, ref d))
            {
                if (RenderRemove != null) ctx.MountChild(RenderRemove(Value[i], i), tag, ref d);
                else MountIcon(ref ctx, tag, ref d, $"remove-{i}-icon", LucideX.Data, 12);
            }
        }
    }
    protected override void Update(ShadTheme t)
    {
        Style(RootNode, s => s.FlexRow().Gap(4).AlignCenter().Padding(2, 7).BorderRadius(t.ControlRadius).Border(1, t.Input));
        if (_previous == null || !_previous.SequenceEqual(Value))
        {
            _previous = Value.ToArray();
            _tags.Update(++_revision, BuildTags);
        }
        for (var i = 0; i < _tags.ActiveNodes.Count; i++)
        {
            var tag = _tags.ActiveNodes[i];
            SetControlState(tag, SemanticsRole.Button, RemoveLabel?.Invoke(Value[i]) ?? Local($"移除 {Value[i]}", $"Remove {Value[i]}"));
            Style(tag, s =>
            {
                s.FlexRow().Height(20).AlignCenter().Gap(5).Padding(0, 8).Background(t.Secondary)
                    .Color(t.SecondaryForeground).BorderRadius(10).FontSize(12);
                FocusRing(s, t, tag);
            });
        }
        _input.Placeholder = Placeholder ?? Local("输入后按回车", "Press Enter to add");
        _input.Disabled = Disabled;
        _input.Theme = t;
        _input.OnParametersUpdated();
    }
}

public sealed class Upload : ShadControl
{
    public string? Trigger { get; set; }
    public int Limit { get; set; } = 1;
    public bool Multiple { get; set; }
    public string? Accept { get; set; }
    public bool ReadOnly { get; set; }
    public Action<SelectedFileInfo>? OnSelect { get; set; }
    public Action<SelectedFileInfo, string>? OnReject { get; set; }
    public Action<SelectedFileInfo>? OnSuccess { get; set; }
    public Action<int>? PendingChanged { get; set; }
    public Action<SelectedFileInfo[]>? FilesChanged { get; set; }
    public Func<SelectedFileInfo, CancellationToken, Task>? Request { get; set; }
    public SelectedFileInfo[] InitialFiles { get; set; } = [];
    public Func<SelectedFileInfo, int, WowComponent>? RenderFile { get; set; }
    public void SetFiles(SelectedFileInfo[] files)
    {
        if (RootNode.IsNone) { InitialFiles = files; return; }
        if (_files.SequenceEqual(files)) return;
        var before = Pending;
        foreach (var file in _files.Except(files).ToArray())
        {
            if (_pending.Remove(file, out var job)) { job.Cancel(); job.Dispose(); }
            _failed.Remove(file);
        }
        _files.Clear();
        _files.AddRange(files);
        _revision++;
        if (before != Pending) PendingChanged?.Invoke(Pending);
        OnParametersUpdated();
    }
    private readonly Dictionary<SelectedFileInfo, CancellationTokenSource> _pending = [];
    private readonly HashSet<SelectedFileInfo> _failed = [];
    public int Pending => _pending.Count;
    public Action<SelectedFileInfo>? OnRemove { get; set; }
    public Action<string>? OnError { get; set; }
    private readonly List<SelectedFileInfo> _files = [];
    public IReadOnlyList<SelectedFileInfo> Files => _files;
    private NodeId _pick, _error;
    private string? _message;
    private ConditionalSlot _list = null!;
    private int _revision;
    private bool _busy;
    protected override ElementTag Tag => ElementTag.Div;

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        _files.Clear();
        _files.AddRange(InitialFiles);
        _failed.Clear();
        _busy = false;
        _pick = ActionNode(ref ctx, root, "pick", "", Pick);
        MountSlot("trigger", ref ctx, _pick, ref d);
        _list = Branch(Child(ref ctx, root, Key("files")), ref d);
        _error = ctx.CreateText(root, "", Key("error"));
    }
    private void Pick()
    {
        if (_busy || Disabled || ReadOnly) return;
        var window = Window;
        if (window?.FileDialogs.IsSupported != true) { Error(Local("文件选择不可用", "File picker unavailable")); return; }
        _busy = true;
        OnParametersUpdated();
        RunAsync(async Task (CancellationToken token) =>
        {
            try
            {
                var files = await window.FileDialogs.ShowOpenFileDialogAsync(DialogOptions(), token);
                window.Scheduler.PostToFrame(() =>
                {
                    if (token.IsCancellationRequested) return;
                    _busy = false;
                    foreach (var file in files) AddFile(file);
                    OnParametersUpdated();
                });
            }
            catch (OperationCanceledException) when (token.IsCancellationRequested) { }
            catch (Exception ex)
            {
                window.Scheduler.PostToFrame(() => { if (!token.IsCancellationRequested) { _busy = false; Error(ex.Message); } });
            }
        });
    }
    private void Error(string message)
    {
        _message = message;
        OnParametersUpdated();
        OnError?.Invoke(message);
    }
    public Func<SelectedFileInfo, string?>? ContentType { get; set; }
    private static readonly Dictionary<string,string> Types = new(StringComparer.OrdinalIgnoreCase)
    {
        ["jpg"]="image/jpeg", ["jpeg"]="image/jpeg", ["svg"]="image/svg+xml", ["png"]="image/png",
        ["gif"]="image/gif", ["webp"]="image/webp", ["bmp"]="image/bmp", ["avif"]="image/avif",
        ["heic"]="image/heic", ["tif"]="image/tiff", ["tiff"]="image/tiff", ["pdf"]="application/pdf",
        ["json"]="application/json", ["csv"]="text/csv", ["txt"]="text/plain", ["md"]="text/markdown",
        ["mp4"]="video/mp4", ["mp3"]="audio/mpeg", ["m4a"]="audio/mp4", ["wav"]="audio/wav",
        ["webm"]="video/webm", ["mov"]="video/quicktime", ["ogg"]="audio/ogg", ["flac"]="audio/flac",
        ["mkv"]="video/x-matroska", ["zip"]="application/zip", ["html"]="text/html", ["htm"]="text/html",
        ["docx"]="application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        ["xlsx"]="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    };
    private string[] Accepted => (Accept ?? "").ToLowerInvariant().Split(',', StringSplitOptions.RemoveEmptyEntries | StringSplitOptions.TrimEntries);
    private static bool Matches(string token, string mime) =>
        token.Equals(mime, StringComparison.OrdinalIgnoreCase) ||
        token.EndsWith("/*") && mime.StartsWith(token[..^1], StringComparison.OrdinalIgnoreCase);
    public OpenFileDialogOptions DialogOptions()
    {
        var options = new OpenFileDialogOptions { AllowMultiple = Multiple };
        var tokens = Accepted;
        if (tokens.Any(t => t is "*" or "*/*" or "*.*")) return options;
        var extensions = new List<string>();
        foreach (var token in tokens)
        {
            var known = Types.Where(pair => Matches(token, pair.Value)).Select(pair => "." + pair.Key).ToArray();
            if (known.Length > 0) extensions.AddRange(known);
            else if (token.Contains('/')) return options; // Unknown MIME requires the caller's resolver after selection.
            else extensions.Add(token);
        }
        options.Filters = FileDialogFilter.FromAcceptString(string.Join(",", extensions));
        return options;
    }
    private bool Accepts(SelectedFileInfo file)
    {
        var tokens = Accepted;
        if (tokens.Length == 0) return true;
        var ext = Path.GetExtension(file.Name).TrimStart('.');
        var mime = (ContentType?.Invoke(file) ?? Types.GetValueOrDefault(ext, "")).Split(';')[0].Trim();
        return tokens.Any(a => a is "*" or "*/*" or "*.*" ||
            !a.Contains('/') && file.Name.EndsWith("." + a.TrimStart('*', '.'), StringComparison.OrdinalIgnoreCase) ||
            mime != "" && Matches(a, mime));
    }
    public bool AddFile(SelectedFileInfo file)
    {
        if (Disabled || ReadOnly || RootNode.IsNone) return false;
        var rejection = _files.Count >= Limit ? Local("文件数量已达上限", "File limit reached") :
            _files.Contains(file) ? Local("文件重复", "Duplicate file") :
            !Accepts(file) ? Local("文件类型不支持", "Unsupported file type") : null;
        if (rejection != null) { OnReject?.Invoke(file, rejection); Error(rejection); return false; }
        _files.Add(file);
        FilesChanged?.Invoke(_files.ToArray());
        Start(file);
        return true;
    }
    private void Start(SelectedFileInfo file)
    {
        _message = null;
        _failed.Remove(file);
        _revision++;
        var request = Request;
        if (request == null)
        {
            OnParametersUpdated();
            try { OnSelect?.Invoke(file); OnSuccess?.Invoke(file); }
            catch (Exception ex) { _failed.Add(file); _revision++; Error(ex.Message); }
            return;
        }
        var scheduler = Window?.Scheduler ?? ReactiveScheduler.Current;
        var cancellation = CancellationTokenSource.CreateLinkedTokenSource(UnmountToken);
        _pending.Add(file, cancellation);
        PendingChanged?.Invoke(Pending);
        OnParametersUpdated();
        RunAsync(async Task (CancellationToken token) =>
        {
            Exception? failure = null;
            try { await request(file, cancellation.Token); }
            catch (Exception ex) { failure = ex; }
            scheduler.PostToFrame(() =>
            {
                if (token.IsCancellationRequested || !_pending.TryGetValue(file, out var current) || current != cancellation) return;
                _pending.Remove(file);
                cancellation.Dispose();
                PendingChanged?.Invoke(Pending);
                _revision++;
                if (failure != null) { _failed.Add(file); Error(failure.Message); }
                else { OnParametersUpdated(); OnSuccess?.Invoke(file); }
            });
        });
    }
    public bool Retry(int index)
    {
        if (Disabled || ReadOnly || (uint)index >= _files.Count || !_failed.Contains(_files[index])) return false;
        Start(_files[index]);
        return true;
    }
    public void Remove(int index)
    {
        if (ReadOnly || Disabled || (uint)index >= _files.Count) return;
        var file = _files[index];
        _files.RemoveAt(index);
        _failed.Remove(file);
        if (_pending.Remove(file, out var request))
        {
            request.Cancel();
            request.Dispose();
            PendingChanged?.Invoke(Pending);
        }
        _message = null;
        _revision++;
        OnParametersUpdated();
        FilesChanged?.Invoke(_files.ToArray());
        OnRemove?.Invoke(file);
    }
    protected override void OnUnmounting()
    {
        foreach (var job in _pending.Values) { job.Cancel(); job.Dispose(); }
        _pending.Clear();
        base.OnUnmounting();
    }
    private void BuildFiles(ref ComponentMountContext ctx, NodeId parent, NodeId before, ref DisposableBag d)
    {
        for (var i = 0; i < _files.Count; i++)
        {
            var index = i;
            var file = _files[i];
            var remove = ActionNode(ref ctx, parent, $"remove-{index}", "", () => Remove(index));
            if (!MountSlot($"file-{index}", ref ctx, remove, ref d))
            {
                if (RenderFile != null) ctx.MountChild(RenderFile(file, index), remove, ref d);
                else
                {
                    ctx.CreateText(remove, file.Name);
                    if (_pending.ContainsKey(file))
                        MountIcon(ref ctx, remove, ref d, $"pending-{index}", LucideLoaderCircle.Data, 14).Spin = true;
                    if (!ReadOnly) MountIcon(ref ctx, remove, ref d, $"remove-{index}-icon", LucideX.Data, 14);
                }
            }
            SemanticsTree.SetSemantics(Arena, remove, new SemanticsOverride(SemanticsRole.Button,
                ReadOnly ? file.Name : Local($"移除 {file.Name}", $"Remove {file.Name}")));
            if (_failed.Contains(file)) ActionNode(ref ctx, parent, $"retry-{index}", Local("重试", "Retry"), () => Retry(index));
        }
    }
    protected override void Update(ShadTheme t)
    {
        Region(RootNode, t);
        if (!HasSlot("trigger")) Arena.SetText(_pick, Trigger ?? Local("选择文件", "Choose file"));
        ActionStyle(_pick, outline: true, disabled: ReadOnly || _busy || _files.Count >= Limit);
        _list.Update(_revision, BuildFiles);
        foreach (var node in _list.ActiveNodes)
        {
            SemanticsTree.TryGetOverride(Arena, node, out var semantics);
            ActionStyle(node, disabled: ReadOnly, name: semantics.Name);
        }
        Arena.SetText(_error, _message);
        Show(_error, _message != null);
        TextStyle(_error, t.Destructive, 13);
    }
}
