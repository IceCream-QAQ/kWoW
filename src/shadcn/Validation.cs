using System.Globalization;
using System.Text.RegularExpressions;
using WowUI.Core;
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
    public bool Pending => _validation != null;
    public string[] SchemaErrors { get; internal set; } = [];
    public string[] Messages => new[] { Error }.Concat(Errors).Concat(SchemaErrors).Where(s => !string.IsNullOrEmpty(s)).OfType<string>().Distinct().ToArray();
    private ValidationRequest? _validation;
    private Action? _aborted;
    internal void CancelValidation()
    {
        _validation?.Cancel();
        _validation = null;
        var aborted = _aborted;
        _aborted = null;
        aborted?.Invoke();
    }
    protected override void OnUnmounting() { CancelValidation(); base.OnUnmounting(); }
    public bool Validate() => Validate(null, null);
    internal bool Validate(Action<bool>? completed, Action? aborted)
    {
        CancelValidation();
        if (AsyncRule != null) Errors = [];
        var valid = ValidateRules();
        if (AsyncRule == null || !valid && Bails)
        {
            completed?.Invoke(valid);
            return valid;
        }
        _aborted = aborted;
        var request = _validation = new ValidationRequest(Window?.Scheduler ?? ReactiveScheduler.Current, result =>
        {
            _validation = null;
            _aborted = null;
            Errors = [..Errors, ..result.All];
            valid &= result.Valid;
            OnParametersUpdated();
            completed?.Invoke(valid);
        });
        try { AsyncRule(request); }
        catch (Exception ex) when (Pending) { request.Reject(ex.Message); }
        return !Pending && valid;
    }

    // String and dictionary forms share the same rule dispatcher. Custom rules use the typed Kotlin API.
    public static bool CheckRule(string name, string argument, string text)
    {
        var value = text.Trim();
        if (name == "required") return value.Length != 0;
        if (value.Length == 0) return true;
        int.TryParse(argument, out var length);
        bool Numeric(out double number) => double.TryParse(value, NumberStyles.Float, CultureInfo.InvariantCulture, out number) && double.IsFinite(number);
        bool Limit(out double limit) => double.TryParse(argument, NumberStyles.Float, CultureInfo.InvariantCulture, out limit);
        return name switch
        {
            "email" => System.Net.Mail.MailAddress.TryCreate(value, out var mail) && mail.Address == value,
            "url" => Uri.TryCreate(value, UriKind.Absolute, out _),
            "length" => text.Length == length, "min" => text.Length >= length, "max" => text.Length <= length,
            "digits" => value.Length == length && value.All(char.IsAsciiDigit),
            "numeric" => value.All(char.IsAsciiDigit), "integer" => long.TryParse(value, out _),
            "decimal" => Numeric(out _),
            "min_value" => Numeric(out var min) && Limit(out var lo) && min >= lo,
            "max_value" => Numeric(out var max) && Limit(out var hi) && max <= hi,
            "alpha" => value.All(char.IsLetter), "alpha_num" => value.All(char.IsLetterOrDigit),
            "is" or "confirmed" => value == argument, "is_not" => value != argument,
            "one_of" => argument.Split(',').Contains(value),
            "regex" => Regex.IsMatch(value, argument, RegexOptions.None, TimeSpan.FromMilliseconds(100)),
            _ => throw new ArgumentException($"Unknown validation rule: {name}")
        };
    }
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
    public bool Pending { get; private set; }
    public string[] SchemaErrors { get; private set; } = [];
    private ValidationRequest? _schema;
    private int _pass;
    private Field[] _validating = [];
    public void InvalidateValidation()
    {
        ++_pass;
        var fields = _validating;
        _validating = [];
        foreach (var field in fields) field.CancelValidation();
        _schema?.Cancel();
        _schema = null;
        SchemaErrors = [];
        Pending = false;
    }
    protected override void OnUnmounting() { InvalidateValidation(); base.OnUnmounting(); }
    public bool ValidateAll() => RunValidation(null);
    public bool Submit() => Submit(null);
    public bool Submit(Action<bool>? completed)
    {
        if (Disabled || RootNode.IsNone) return false;
        return RunValidation(valid =>
        {
            if (valid) OnSubmit?.Invoke(); else OnInvalid?.Invoke();
            completed?.Invoke(valid);
        });
    }
    private bool RunValidation(Action<bool>? done)
    {
        InvalidateValidation();
        var pass = _pass;
        var fields = _validating = Fields().ToArray();
        var remaining = fields.Length + 1;
        var valid = true;
        Pending = true;
        void Collect(bool ok)
        {
            if (_pass != pass) return;
            valid &= ok;
            if (--remaining > 0) return;
            Pending = false;
            _validating = [];
            done?.Invoke(valid);
        }
        foreach (var field in fields)
        {
            field.SchemaErrors = [];
            field.Validate(Collect, () => { if (_pass == pass) InvalidateValidation(); });
        }
        valid &= Validate?.Invoke() ?? true;
        if (ValidationSchema == null) Collect(true);
        else
        {
            var request = _schema = new ValidationRequest(Window?.Scheduler ?? ReactiveScheduler.Current, result =>
            {
                if (_pass != pass) return;
                _schema = null;
                SchemaErrors = result.All;
                foreach (var field in fields)
                {
                    if (field.RootNode.IsNone) continue;
                    field.SchemaErrors = result.For(field.Name ?? field.ControlId ?? "");
                    field.OnParametersUpdated();
                }
                Collect(result.Valid);
            });
            try { ValidationSchema(request); }
            catch (Exception ex) when (_schema == request) { request.Reject(ex.Message); }
        }
        return _pass == pass && !Pending && valid;
    }
}
