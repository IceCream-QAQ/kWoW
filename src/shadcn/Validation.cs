using WowUI.Reactive;

namespace shadcn;

/// <summary>One validation pass. External validators may complete synchronously or from a worker.</summary>
public sealed class ValidationRequest
{
    private readonly Dictionary<string, List<string>> _errors = [];
    private readonly ReactiveScheduler _scheduler;
    private Action<ValidationRequest>? _finish;
    private int _done;
    private readonly int _thread = Environment.CurrentManagedThreadId;
    internal ValidationRequest(ReactiveScheduler scheduler, Action<ValidationRequest> finish)
    {
        _scheduler = scheduler;
        _finish = finish;
    }
    public bool Cancelled { get; private set; }
    public bool Valid => _errors.Count == 0;
    public void AddError(string field, string message)
    {
        if (string.IsNullOrWhiteSpace(message)) return;
        lock (_errors)
        {
            if (_done != 0) return;
            if (!_errors.TryGetValue(field, out var messages)) _errors[field] = messages = [];
            messages.Add(message);
        }
    }
    internal string[] For(string name) => _errors.TryGetValue(name, out var errors) ? [..errors] : [];
    internal string[] All => _errors.Values.SelectMany(v => v).ToArray();
    internal void Cancel() { Cancelled = true; _finish = null; Interlocked.Exchange(ref _done, 1); }
    public void Reject(string message) { AddError("", message); Complete(); }
    public void Complete()
    {
        lock (_errors) if (Interlocked.Exchange(ref _done, 1) != 0) return;
        void Finish() { var finish = _finish; _finish = null; finish?.Invoke(this); }
        if (_thread == Environment.CurrentManagedThreadId) Finish();
        else _scheduler.PostToFrame(Finish);
    }
}

public sealed partial class Field
{
    public Action<ValidationRequest>? AsyncRule { get; set; }
    public bool Pending => logic.pending(this);
    public string[] SchemaErrors { get; internal set; } = [];
    public string[] Messages => logic.messages(this);
    internal void CancelValidation() =>
        logic.cancelValidation(this);
    protected override void OnUnmounting() =>
        logic.onUnmounting(this);
    public bool Validate() =>
        logic.validate(this);
    internal bool Validate(Action<bool>? completed, Action? aborted) =>
        logic.validate(this, completed, aborted);

    // String and dictionary forms share the same rule dispatcher. Custom rules use the typed Kotlin API.
    public static bool CheckRule(string name, string argument, string text) =>
        impl.FormKt.checkRule(name, argument, text);
}

public sealed partial class Form
{
    private object? _value;
    public object? SchemaValue
    {
        get => _value;
        set { if (!Equals(value, _value)) { _value = value; InvalidateValidation(); } }
    }
    public Action<ValidationRequest>? ValidationSchema { get; set; }
    public bool Pending { get; internal set; }
    public string[] SchemaErrors { get; internal set; } = [];
    public void InvalidateValidation() =>
        logic.invalidateValidation(this);
    protected override void OnUnmounting() =>
        logic.onUnmounting(this);
    public bool ValidateAll() =>
        logic.validateAll(this);
    public bool Submit() =>
        logic.submit(this);
    public bool Submit(Action<bool>? completed) =>
        logic.submit(this, completed);
}
