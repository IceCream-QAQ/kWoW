using System.Globalization;
using WowUI.Core;
using WowUI.Hosting;
using WowUI.Platform.Abstractions;
using WowUI.Reactive;

namespace shadcn;

public partial class InputOtp : ShadControl
{
    internal bool SeparateCore => Separate;

    public string Placeholder { get; set; } = "";
    public int MinLength { get; set; }
    public bool Valid => logic.valid(this);
    public Action<int>? Selected { get; set; }
    public Action<string>? OnChange { get; set; }
    public Action<string>? OnPaste { get; set; }
    public int MaxLength { get; set; } = 6;
    public string TextAlign { get; set; } = "center";
    public float CellWidth { get; set; }
    public float CellHeight { get; set; }
    public int ActiveCell => logic.activeCell(this);
    public bool Mask { get; set; }
    public bool ReadOnly { get; set; }
    public bool RequireComplete { get; set; }
    public InputType Type { get; set; } = InputType.Number;
    public bool Numeric
    {
        get => Type == InputType.Number;
        set { if (value) Type = InputType.Number; else if (Numeric) Type = InputType.Text; }
    }
    internal bool Masked => logic.masked(this);
    public int[] Groups { get; set; } = [];
    public Func<string, string>? PasteTransformer { get; set; }
    public Action<string>? InputChanged { get; set; }
    public Action? Invalid { get; set; }
    public string? Pattern { get; set; }
    public string Value { get; set; } = "";
    public Action<string>? ValueChanged { get; set; }
    public Action<string>? Completed { get; set; }

    protected virtual bool Separate => logic.separate(this);
    protected override ElementTag Tag => logic.tag(this);

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);

    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
}

public sealed class PinInput : InputOtp
{
    public PinInput() => impl.EditorsKt.pinInputDefaults(this);
    protected override bool Separate => impl.EditorsKt.pinInputSeparate(this);
}

public sealed partial class NumberField : ShadControl
{
    public double Value { get; set; }
    public double Min { get; set; } = double.MinValue;
    public double Max { get; set; } = double.MaxValue;
    public double Step { get; set; } = 1;
    public Action<double>? ValueChanged { get; set; }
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
    internal CultureInfo Culture => logic.culture(this);
    public double? StartingValue { get; set; }

    protected override bool IsDisabled(NodeId node) =>
        logic.isDisabled(this, node);
    protected override ElementTag Tag => logic.tag(this);

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);
    internal string DisplayValue() => logic.displayValue(this);

    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
}

public sealed partial class TagsInput : ShadControl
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

    protected override ElementTag Tag => logic.tag(this);

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);

    public void Paste(string text) =>
        logic.paste(this, text);

    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
}

public sealed partial class Upload : ShadControl
{
    internal void BaseUploadOnUnmounting() => base.OnUnmounting();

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
    public void SetFiles(SelectedFileInfo[] files) =>
        logic.setFiles(this, files);
    public int Pending => logic.pending();
    public Action<SelectedFileInfo>? OnRemove { get; set; }
    public Action<string>? OnError { get; set; }
    public IReadOnlyList<SelectedFileInfo> Files => logic.files();
    protected override ElementTag Tag => logic.tag(this);

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);
    public Func<SelectedFileInfo, string?>? ContentType { get; set; }
    public OpenFileDialogOptions DialogOptions() => logic.dialogOptions(this);

    // Only the native dialog and Task/CancellationToken boundary live here.
    internal void PickFiles(WowUIContext window, Action<SelectedFileInfo[]?, string?> complete)
    {
        RunAsync(async Task (CancellationToken token) =>
        {
            SelectedFileInfo[]? result = null;
            string? error = null;
            try { result = (await window.FileDialogs.ShowOpenFileDialogAsync(DialogOptions(), token)).ToArray(); }
            catch (OperationCanceledException) when (token.IsCancellationRequested) { return; }
            catch (Exception ex) { error = ex.Message; }
            window.Scheduler.PostToFrame(() =>
            {
                if (!token.IsCancellationRequested) complete(result, error);
            });
        });
    }

    internal CancellationTokenSource LinkCancellation() => CancellationTokenSource.CreateLinkedTokenSource(UnmountToken);

    internal void BeginRequest(SelectedFileInfo file, CancellationTokenSource cancellation, Action<Exception?> complete)
    {
        var request = Request!;
        var scheduler = Window?.Scheduler ?? ReactiveScheduler.Current;
        RunAsync(async Task (CancellationToken token) =>
        {
            Exception? failure = null;
            try { await request(file, cancellation.Token); }
            catch (Exception ex) { failure = ex; }
            scheduler.PostToFrame(() =>
            {
                if (!token.IsCancellationRequested) complete(failure);
            });
        });
    }
    public bool AddFile(SelectedFileInfo file) =>
        logic.addFile(this, file);
    public bool Retry(int index) =>
        logic.retry(this, index);
    public void Remove(int index) =>
        logic.remove(this, index);
    protected override void OnUnmounting() =>
        logic.onUnmounting(this);

    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
}
