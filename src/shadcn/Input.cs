using WowUI.Core;
using WowUI.Platform.Abstractions;

namespace shadcn;

public enum InputType { Text, Password, Search, Email, Url, Tel, Number, Date, DateTimeLocal, Month, Week, Time, Color }

public sealed class Input : ShadTextField
{
    public Action? OnSubmit { get; set; }

    protected override void Submit() =>
        impl.InputKt.inputSubmit(this);
}

public sealed class Textarea : ShadTextField
{
    protected override bool Multiline => impl.InputKt.textareaMultiline(this);
}

public abstract partial class ShadTextField : ShadControl
{
    internal bool MultilineCore => Multiline;
    internal void SubmitCore() => Submit();
    internal void BaseShadTextFieldOnMounted() => base.OnMounted();
    internal void BaseShadTextFieldOnUnmounting() => base.OnUnmounting();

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
    public bool Masked => logic.masked(this);

    public void SetControlValue(string value) =>
        logic.setControlValue(this, value);
    public bool Valid => logic.valid(this);
    public Action<string>? InputChanged { get; set; }
    public Action<string>? Committed { get; set; }
    public Action? Cancelled { get; set; }
    public Action? InvalidInput { get; set; }
    public Action? Copied { get; set; }
    public Action? Cut { get; set; }
    public Action? Pasted { get; set; }
    public Action? SelectionChanged { get; set; }
    public NodeId InputNode { get; internal set; }

    protected override NodeId EventTarget => logic.eventTarget(this);
    internal bool HasPicker => logic.hasPicker(this);
    public TextInputOptions KeyboardOptions => logic.keyboardOptions(this);

    protected override ElementTag Tag => logic.tag(this);
    protected virtual bool Multiline => logic.multiline(this);
    protected virtual void Submit() =>
        logic.submit(this);

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables) =>
        logic.compose(this, ref ctx, root, ref disposables);

    // Edit the segment under the caret. Keep the wire format independent of the display locale.
    public bool Step(int delta) =>
        logic.step(this, delta);

    internal LayoutRect CaretRect() => logic.caretRect(this);

    protected override void Update(ShadTheme t) =>
        logic.update(this, t);

    protected override void OnMounted() =>
        logic.onMounted(this);

    protected override void OnUnmounting() =>
        logic.onUnmounting(this);
}
