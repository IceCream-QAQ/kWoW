using System.Globalization;
using WowUI.Controls;
using WowUI.Style;
using WowUI.Core;
using WowUI.Platform.Abstractions;

namespace shadcn;

public enum InputType { Text, Password, Search, Email, Url, Tel, Number, Date, DateTimeLocal, Month, Week, Time, Color }

internal static class InputHints
{
    internal static TextInputOptions For(InputType type, bool masked, bool multiline, bool readOnly, bool otp = false)
    {
        var keyboard = masked ? TextInputKeyboardType.Password : multiline ? TextInputKeyboardType.Multiline : type switch
        {
            InputType.Email => TextInputKeyboardType.Email,
            InputType.Tel => TextInputKeyboardType.Phone,
            InputType.Url => TextInputKeyboardType.Url,
            InputType.Search => TextInputKeyboardType.Search,
            InputType.Number => otp ? TextInputKeyboardType.Number : TextInputKeyboardType.Decimal,
            InputType.Time or InputType.Date or InputType.DateTimeLocal or InputType.Month or InputType.Week => TextInputKeyboardType.Number,
            _ => TextInputKeyboardType.Text
        };
        var action = keyboard switch
        {
            TextInputKeyboardType.Search => TextInputActionKind.Search,
            TextInputKeyboardType.Url => TextInputActionKind.Go,
            TextInputKeyboardType.Multiline => TextInputActionKind.NewLine,
            _ => TextInputActionKind.Done
        };
        var natural = !otp && keyboard is TextInputKeyboardType.Text or TextInputKeyboardType.Multiline;
        return new(keyboard, action, natural, natural, readOnly);
    }
}

public sealed class Input : ShadTextField
{
    public Action? OnSubmit { get; set; }
    protected override void Submit() => OnSubmit?.Invoke();
}

public sealed class Textarea : ShadTextField
{
    protected override bool Multiline => true;
}

public abstract class ShadTextField : ShadControl
{
    private TextEditModel _edit = null!;
    private bool _settingValue;
    private bool _editing;
    public string Value { get; set; } = "";
    public string Placeholder { get; set; } = "";
    public bool ReadOnly { get; set; }
    public bool Invalid { get; set; }
    public Action<string>? ValueChanged { get; set; }

    public string? Prefix { get; set; }
    public string? Suffix { get; set; }
    public string? Top { get; set; }
    public string? Bottom { get; set; }
    public bool ShowCount { get; set; }
    public bool Clearable { get; set; }
    public Action? OnClear { get; set; }
    public Func<bool>? BeforeClear { get; set; }
    public Func<string, bool>? BeforeInput { get; set; }
    public string? ClearLabel { get; set; }
    public int? MaxLength { get; set; }
    public int MinLength { get; set; }
    public int Rows { get; set; } = 3;
    public bool Autosize { get; set; }
    public int MaxRows { get; set; } = 10;
    public bool Wrap { get; set; } = true;
    public bool Password { get; set; }
    public bool Borderless { get; set; }
    public string? Pattern { get; set; }
    public int Columns { get; set; }
    public float Width { get; set; }
    public float Height { get; set; }
    public InputType Type { get; set; }
    public bool Masked => Password || Type == InputType.Password;

    private bool ValidType() => Value.Length == 0 || Type switch
    {
        InputType.Number => double.TryParse(Value, NumberStyles.Float, CultureInfo.InvariantCulture, out var n) && double.IsFinite(n),
        InputType.Email => System.Net.Mail.MailAddress.TryCreate(Value, out var address) && Value == address.Address,
        InputType.Url => Uri.TryCreate(Value, UriKind.Absolute, out _),
        InputType.Date => DateOnly.TryParseExact(Value, "yyyy-MM-dd", CultureInfo.InvariantCulture, DateTimeStyles.None, out _),
        InputType.Month => DateOnly.TryParseExact(Value + "-01", "yyyy-MM-dd", CultureInfo.InvariantCulture, DateTimeStyles.None, out _),
        InputType.Week => Value.Length == 8 && Value[4..6] == "-W" && int.TryParse(Value[..4], out var year) && year >= 1 &&
            int.TryParse(Value[6..], out var week) && week >= 1 && week <= ISOWeek.GetWeeksInYear(year),
        InputType.Time => TimeOnly.TryParseExact(Value, ["HH:mm", "HH:mm:ss", "HH:mm:ss.FFF"], CultureInfo.InvariantCulture, DateTimeStyles.None, out _),
        InputType.DateTimeLocal => DateTime.TryParseExact(Value, ["yyyy-MM-dd'T'HH:mm", "yyyy-MM-dd'T'HH:mm:ss", "yyyy-MM-dd'T'HH:mm:ss.FFF"],
            CultureInfo.InvariantCulture, DateTimeStyles.None, out _),
        InputType.Color => Value.Length == 7 && Value[0] == '#' && Value.Skip(1).All(Uri.IsHexDigit),
        _ => true
    };

    public void SetControlValue(string value)
    {
        if (Disabled || ReadOnly || RootNode.IsNone) return;
        _edit.SetText(value, recordUndo: true);
    }
    public bool Valid => ValidType() && (!Required || Value.Length > 0) && (Value.Length == 0 || Value.Length >= MinLength)
        && (MaxLength == null || Value.Length <= MaxLength) && (Pattern == null || Value.Length == 0 ||
            System.Text.RegularExpressions.Regex.IsMatch(Value, "^(?:" + Pattern + ")$", System.Text.RegularExpressions.RegexOptions.None, TimeSpan.FromMilliseconds(50)));
    public Action<string>? InputChanged { get; set; }
    public Action<string>? Committed { get; set; }
    public Action? Cancelled { get; set; }
    public Action? InvalidInput { get; set; }
    public Action? Copied { get; set; }
    public Action? Cut { get; set; }
    public Action? Pasted { get; set; }
    public Action? SelectionChanged { get; set; }
    private string _focusedValue = "";
    public NodeId InputNode { get; private set; }
    protected override NodeId EventTarget => InputNode;
    private NodeId _top, _bottom, _prefix, _suffix, _count, _row;
    private ConditionalSlot? _clear;
    private InputPicker? _picker;
    private bool HasPicker => !Masked && !Multiline && !HasSlot("control") &&
        Type is InputType.Date or InputType.DateTimeLocal or InputType.Month or InputType.Week or InputType.Time or InputType.Color;
    public TextInputOptions KeyboardOptions => InputHints.For(Type, Masked, Multiline, Disabled || ReadOnly);

    protected override ElementTag Tag => HasPicker || HasSlot("control") || Clearable || ShowCount || HasSlot("count")
        || Prefix != null || Suffix != null || Top != null || Bottom != null
        || HasSlot("prefix") || HasSlot("suffix") || HasSlot("top") || HasSlot("bottom")
            ? ElementTag.Div : ElementTag.Input;
    protected virtual bool Multiline => false;
    protected virtual void Submit() { }

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables)
    {
        InputNode = root;
        if (Arena.GetTag(root) == ElementTag.Div)
        {
            _top = Part(ref ctx, root, ref disposables, "top", Top, "shad-input-top");
            _row = Child(ref ctx, root, "shad-input-row");
            _bottom = Part(ref ctx, root, ref disposables, "bottom", Bottom, "shad-input-bottom");
            _prefix = Part(ref ctx, _row, ref disposables, "prefix", Prefix, "shad-input-prefix");
            InputNode = Child(ref ctx, _row, $"{Id ?? GetType().Name}-control", HasSlot("control") ? ElementTag.Div : ElementTag.Input);
            MountSlot("control", ref ctx, InputNode, ref disposables);
            _suffix = Part(ref ctx, _row, ref disposables, "suffix", Suffix, "shad-input-suffix");
            _count = Part(ref ctx, _row, ref disposables, "count", ShowCount ? "" : null, "shad-input-count");
            if (HasPicker)
                _picker = ctx.MountChild(new InputPicker(this) { Id = Key("picker") }, _row, ref disposables);
            if (Clearable)
            {
                _clear = new ConditionalSlot(Arena, _row);
                disposables.Add(_clear);
            }
        }

        _edit = new TextEditModel(Value, Multiline) { MaxLength = MaxLength };
        Arena.AddEventListener(InputNode, EventKind.Focus, e => _focusedValue = Value);
        Arena.AddEventListener(InputNode, EventKind.Blur, e =>
        {
            if (_focusedValue != Value) Committed?.Invoke(Value);
            if (!Valid) InvalidInput?.Invoke();
        });
        WatchInteraction(InputNode);
        _edit.TextChanged += () =>
        {
            if (_settingValue) return;
            Value = _edit.Text;
            OnParametersUpdated();
            InputChanged?.Invoke(Value);
            ValueChanged?.Invoke(Value);
        };
        _edit.SelectionChanged += () =>
        {
            if (RootNode.IsNone || InputNode.IsNone) return;
            SyncCaret();
            if (!_settingValue) SelectionChanged?.Invoke();
        };
        _edit.CompositionChanged += OnParametersUpdated;
        if (HasSlot("control")) return;
        if (InputServicesAmbient.TryGetImeBridge(Arena) is { } ime)
            disposables.Add(_edit.AttachImeBridge(ime, CaretRect, () => _editing));
        Arena.AddEventListener(InputNode, EventKind.TextInput, e =>
        {
            if (Disabled || ReadOnly || e.IsDefaultPrevented) return;
            if (BeforeInput?.Invoke(e.Text ?? "") == false) { Consume(e); return; }
            if (e.IsIncrementalTextInput) _edit.HandleTextInput(e.Text ?? "");
            else _edit.SetText(e.Text, recordUndo: true);
            Consume(e);
        });
        Arena.AddEventListener(InputNode, EventKind.KeyDown, e =>
        {
            if (Disabled || _edit.IsComposing || e.IsDefaultPrevented) return;
            var key = (VirtualKey)e.KeyCode;
            if (_picker != null && key == VirtualKey.Down && (e.Modifiers & KeyModifiers.Alt) != 0)
            { Consume(e); _picker.SetOpen(true); return; }
            if (key == VirtualKey.Escape && Cancelled != null) { Consume(e); Cancelled(); return; }
            if (!ReadOnly && key is VirtualKey.Up or VirtualKey.Down && Step(key == VirtualKey.Up ? 1 : -1))
            {
                Consume(e);
                return;
            }
            if (!Multiline && key == VirtualKey.Enter)
            {
                if (this is Input { OnSubmit: null }) return;
                Consume(e);
                Submit();
                return;
            }
            var shortcut = (e.Modifiers & (KeyModifiers.Control | KeyModifiers.Meta)) != 0;
            if (shortcut && Masked && key is VirtualKey.C or VirtualKey.X) { Consume(e); return; }
            if (_edit.HandleKeyDown(key, e.Modifiers, InputServicesAmbient.TryGetClipboard(Arena)))
            {
                Consume(e);
                if (shortcut && key == VirtualKey.C) Copied?.Invoke();
                if (shortcut && key == VirtualKey.X) Cut?.Invoke();
                if (shortcut && key == VirtualKey.V) Pasted?.Invoke();
            }
        });
        Arena.AddEventListener(InputNode, EventKind.PointerDown, e =>
        {
            if (Disabled || InputServicesAmbient.TryGetTextMeasurer(Arena) is not { } measurer) return;
            var box = Arena.GetBoxModel(InputNode);
            var rect = OverlayPositioner.ComputeNodeViewportRect(Arena, InputNode);
            var x = e.PointerX - rect.X - box.Border.Left - box.Padding.Left;
            var y = e.PointerY - rect.Y - box.Border.Top - box.Padding.Top;
            var size = Arena.GetVisualStyle(InputNode).FontSize;
            var extend = (e.Modifiers & KeyModifiers.Shift) != 0;
            if (Multiline && _edit.Text.Contains('\n'))
            {
                var lines = _edit.Text.Split('\n');
                var line = Math.Clamp((int)(y / (size * 1.4f)), 0, lines.Length - 1);
                var index = new TextEditModel(lines[line]).HitTestCaretIndex(measurer, x, size);
                for (var i = 0; i < line; i++) index += lines[i].Length + 1;
                _edit.SetSelection(extend ? _edit.SelectionAnchor : index, index);
            }
            else _edit.MoveCaretToX(measurer, x, size, extend);
        });
    }

    // Edit the segment under the caret. Keep the wire format independent of the display locale.
    public bool Step(int delta)
    {
        if (ReadOnly || Disabled || RootNode.IsNone || Masked || delta == 0) return false;
        var caret = _edit.CaretIndex;
        var culture = CultureInfo.InvariantCulture;
        var date = DateTime.Today;
        var valid = Value.Length > 0 && ValidType();
        string next;
        try
        {
            switch (Type)
            {
                case InputType.Number:
                    decimal.TryParse(Value, NumberStyles.Float, culture, out var n);
                    next = (n + delta).ToString(culture);
                    break;
                case InputType.Week:
                    if (valid) date = ISOWeek.ToDateTime(int.Parse(Value[..4], culture), int.Parse(Value[6..], culture), DayOfWeek.Monday);
                    date = date.AddDays(7d * delta);
                    next = FormattableString.Invariant($"{ISOWeek.GetYear(date):0000}-W{ISOWeek.GetWeekOfYear(date):00}");
                    break;
                case InputType.Month:
                case InputType.Date:
                case InputType.DateTimeLocal:
                case InputType.Time:
                    if (valid) date = DateTime.Parse(Type == InputType.Month ? Value + "-01" : Value, culture);
                    var time = Type == InputType.Time ? caret : caret - 11;
                    date = Type == InputType.Time || Type == InputType.DateTimeLocal && time >= 0
                        ? time <= 2 ? date.AddHours(delta) : time <= 5 ? date.AddMinutes(delta) : date.AddSeconds(delta)
                        : caret <= 4 && valid ? date.AddYears(delta)
                        : Type == InputType.Month || caret <= 7 && valid ? date.AddMonths(delta) : date.AddDays(delta);
                    var clock = Value.Contains('.') ? "HH:mm:ss.fff" : Value.Count(ch => ch == ':') > 1 ? "HH:mm:ss" : "HH:mm";
                    next = date.ToString(Type switch
                    {
                        InputType.Month => "yyyy-MM", InputType.Date => "yyyy-MM-dd",
                        InputType.Time => clock, _ => "yyyy-MM-dd'T'" + clock
                    }, culture);
                    break;
                case InputType.Color:
                    var color = valid ? Value : "#000000";
                    var start = 1 + 2 * Math.Clamp((caret - 2) / 2, 0, 2);
                    var channel = int.Parse(color.AsSpan(start, 2), NumberStyles.HexNumber, culture);
                    next = color[..start] + Math.Clamp((long)channel + delta, 0, 255).ToString("x2", culture) + color[(start + 2)..];
                    break;
                default: return false;
            }
        }
        catch (ArgumentOutOfRangeException) { return true; }
        catch (OverflowException) { return true; }
        if (BeforeInput?.Invoke(next) == false) return true;
        _edit.SetText(next, recordUndo: true);
        if (valid) _edit.SetSelection(Math.Min(caret, _edit.Text.Length), Math.Min(caret, _edit.Text.Length));
        return true;
    }

    private void ClearButton(ref ComponentMountContext ctx, NodeId parent, NodeId before, ref DisposableBag disposables)
    {
        var button = ctx.CreateElement(ElementTag.Button, $"{Id ?? GetType().Name}-clear");
        ctx.AttachChild(parent, button, before);
        MountIcon(ref ctx, button, ref disposables, "clear-icon", LucideX.Data, 14);
        SetControlState(button, SemanticsRole.Button, ClearLabel ?? Local("清空", "Clear"));
        Style(button, s => s.FlexRow().JustifyCenter().AlignCenter().Width(20).Height(20).FontSize(16));
        Activate(button, () =>
        {
            if (ReadOnly || BeforeClear?.Invoke() == false) return;
            Window?.Focus.Focus(InputNode);
            _edit.SetText("", recordUndo: true);
            OnClear?.Invoke();
        });
    }

    private LayoutRect CaretRect()
    {
        var rect = OverlayPositioner.ComputeNodeViewportRect(Arena, InputNode);
        var box = Arena.GetBoxModel(InputNode);
        var size = Arena.GetVisualStyle(InputNode).FontSize;
        var offset = InputServicesAmbient.TryGetTextMeasurer(Arena) is { } measurer
            ? _edit.GetDisplayCaretX(measurer, size) : 0;
        return new LayoutRect(rect.X + box.Padding.Left + box.Border.Left + offset,
            rect.Y + box.Padding.Top + box.Border.Top + _edit.GetDisplayCaretLineIndex() * size * 1.4f, 1, size * 1.4f);
    }

    private void SyncCaret()
    {
        var caret = _edit.DisplayCaretIndex;
        TextInputStateTable.For(Arena).UpdateCaretAndSelection(Arena, InputNode, caret,
            _edit.IsComposing ? caret : _edit.SelectionStart, _edit.IsComposing ? caret : _edit.SelectionEnd,
            _edit.DisplayText.Length == 0 && Placeholder.Length != 0, ReadOnly || Disabled);
    }

    protected override void Update(ShadTheme t)
    {
        _edit.IsReadOnly = ReadOnly || Disabled;
        _edit.MaxLength = MaxLength;
        NodeTextInputOptionsTable.SetOptions(Arena, InputNode, KeyboardOptions);
        if (_picker != null)
        {
            _picker.Disabled = Disabled || ReadOnly;
            _picker.Theme = t;
            _picker.OnParametersUpdated();
        }
        var columnWidth = Columns > 0 ? InputServicesAmbient.TryGetTextMeasurer(Arena)?.Measure(
            new WowUI.Layout.TextMeasureRequest("0", t.Metrics.Text)).Width ?? 0 : 0;
        if (columnWidth <= 0) columnWidth = t.Metrics.Text * 0.56f;
        var lineCount = Math.Max(1, Rows);
        if (Multiline && Autosize)
        {
            var width = Width > 0 ? Width : Arena.GetBoxModel(RootNode).BorderBox.Width;
            var available = Math.Max(1, width - 2 * (t.Metrics.Padding.Default + 1));
            if (width <= 0 && Columns > 0) available = Columns * columnWidth;
            var measure = InputServicesAmbient.TryGetTextMeasurer(Arena);
            var lines = 0;
            foreach (var line in Value.Split('\n'))
            {
                var request = new WowUI.Layout.TextMeasureRequest(line, t.Metrics.Text, available, LineHeight: 1.4f,
                    OverflowWrap: CssOverflowWrap.Anywhere);
                lines += Wrap && available > 1 && measure != null ? Math.Max(1, measure.Measure(request).LineCount) : 1;
            }
            lineCount = Math.Clamp(lines, lineCount, Math.Max(lineCount, MaxRows));
        }
        var textHeight = Math.Max(32, MathF.Ceiling(lineCount * t.Metrics.Text * 1.4f) + 5);
        var editing = !_edit.IsReadOnly && Focused(InputNode);
        if (_editing != editing && InputServicesAmbient.TryGetImeBridge(Arena) is { } ime)
        {
            _editing = editing;
            if (editing) ime.BeginTextInput(CaretRect());
            else
            {
                _edit.EndComposition();
                ime.EndTextInput();
            }
        }
        if (_edit.Text != Value)
        {
            _settingValue = true;
            try { _edit.SetText(Value); }
            finally { _settingValue = false; }
        }
        var empty = _edit.DisplayText.Length == 0;
        var display = Masked ? new string('•', _edit.DisplayText.Length) : _edit.DisplayText;
        if (!HasSlot("control")) Arena.SetText(InputNode, empty ? Placeholder : display);
        SetControlState(InputNode, SemanticsRole.TextBox, AriaLabel ?? Placeholder, value: Masked ? display : _edit.Text);
        var decorated = RootNode != InputNode;
        if (decorated)
        {
            UpdateText(_top, Top);
            UpdateText(_prefix, Prefix);
            UpdateText(_suffix, Suffix);
            UpdateText(_bottom, Bottom);
            UpdateText(_count, MaxLength == null ? _edit.Text.Length.ToString() : $"{_edit.Text.Length}/{MaxLength}");
            _clear?.Update(!Disabled && !ReadOnly && !empty, ClearButton);
            Style(_row, s => s.FlexRow().AlignCenter().Gap(8).Height(Multiline ? textHeight : t.Metrics.Heights.Default - 2));
            Style(InputNode, s =>
            {
                s.Width(0).FlexGrow(1).Height(Multiline ? textHeight : t.Metrics.Heights.Default - 2)
                    .FontSize(t.Metrics.Text).LineHeight(1.4f).Color(empty ? t.MutedForeground : t.Foreground);
                if (!Multiline) s.FlexRow().AlignCenter();
            });
        }
        Style(RootNode, s =>
        {
            var horizontal = t.Editorial ? 0 : t.Style == ShadStyle.Rhea ? 10 : t.Metrics.Padding.Default;
            var radius = Multiline && t.Style == ShadStyle.Maia ? t.Radius * 1.4f
                : Multiline && t.Filled ? t.Radius * 1.8f : t.ControlRadius;
            var fill = t.Filled ? 0.5f : t.IsDark || t.Style == ShadStyle.Maia ? 0.3f : t.Style == ShadStyle.Mira ? 0.2f : 0;
            if (decorated) s.FlexColumn().Gap(6).Color(t.MutedForeground);
            else
            {
                s.Height(Multiline ? textHeight : t.Metrics.Heights.Default).Color(empty ? t.MutedForeground : t.Foreground);
                if (!Multiline) s.FlexRow().AlignCenter();
            }
            var vertical = t.Style is ShadStyle.Maia or ShadStyle.Luma or ShadStyle.Sera ? 12 : 8;
            s.Padding(Multiline || !_top.IsNone || !_bottom.IsNone ? vertical : 0, horizontal)
                .FontSize(t.Metrics.Text).LineHeight(1.4f).BorderRadius(radius).Background(t.TintInput(fill))
                .Border(1, Invalid ? t.Destructive : Focused(InputNode) ? t.Ring : t.Filled ? default : t.Input);
            if (Width > 0) s.Width(Width);
            else if (Columns > 0) s.Width(Columns * columnWidth + 2 * horizontal + 2);
            if (Height > 0) s.Height(Height);
            if (!Wrap) s.Declaration.WhiteSpace = CssWhiteSpace.NoWrap;
            if (t.Editorial) s.Declaration.Border = new EdgeInsets(0, 0, 1, 0);
            if (t.Style == ShadStyle.Vega) s.BoxShadow(Shadow);
            if (Borderless) s.Border(0, default).Background(default).BoxShadow(default(BoxShadowToken));
            else FocusRing(s, t, InputNode);
        });
        if (!HasSlot("control")) SyncCaret();
    }

    private float _measuredWidth;
    protected override void OnMounted()
    {
        base.OnMounted();
        if (Multiline && Autosize && Wrap && Width <= 0)
            WatchFrames(_ =>
            {
                _measuredWidth = Arena.GetBoxModel(RootNode).BorderBox.Width;
                OnParametersUpdated();
            }, () => Math.Abs(Arena.GetBoxModel(RootNode).BorderBox.Width - _measuredWidth) > 0.1f);
    }

    protected override void OnUnmounting()
    {
        if (_editing) InputServicesAmbient.TryGetImeBridge(Arena)?.EndTextInput();
        _editing = false;
        TextInputStateTable.For(Arena).Clear(Arena, InputNode);
        InputNode = NodeId.None;
        _clear = null;
        _picker = null;
        base.OnUnmounting();
    }
}
