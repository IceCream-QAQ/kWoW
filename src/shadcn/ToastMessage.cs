using WowUI.Controls;
using WowUI.Reactive;

namespace shadcn;

/// <summary>Local, observable notification. Update the same object to preserve its queue slot.</summary>
public sealed class ToastMessage
{
    public ToastMessage(string title, string? id = null) { Title = title; Id = id ?? Guid.NewGuid().ToString("N"); }
    public string Id { get; }
    public string Title { get; set; }
    public string? Description { get; set; }
    public Variant? Variant { get; set; }
    public double? Duration { get; set; }
    public bool? CloseButton { get; set; }
    public bool? Swipe { get; set; }
    public bool Loading { get; set; }
    public bool CloseOnAction { get; set; } = true;
    public string? ActionLabel { get; set; }
    public string? ActionAlt { get; set; }
    public string? CancelLabel { get; set; }
    public Action? OnAction { get; set; }
    public Action? OnCancel { get; set; }
    public Action? OnClose { get; set; }
    public Action? OnRemove { get; set; }
    public Action<InlineStyleBuilder>? Style { get; set; }
    public Action<InlineStyleBuilder>? ActionStyle { get; set; }
    public Action<InlineStyleBuilder>? CancelStyle { get; set; }
    public Action<InlineStyleBuilder>? TitleStyle { get; set; }
    public Action<InlineStyleBuilder>? DescriptionStyle { get; set; }
    public object? Data { get; set; }
    public bool Open { get; private set; } = true;
    public bool Paused { get; private set; }
    public double Remaining { get; internal set; }
    public int UpdateKey { get; private set; }
    internal event Action? Changed;
    internal bool Removed { get; private set; }
    public void Update()
    {
        if (Removed) return;
        ++UpdateKey;
        Changed?.Invoke();
    }
    public void Pause() { if (!Paused && Open) { Paused = true; Changed?.Invoke(); } }
    public void Resume() { if (Paused && Open) { Paused = false; Changed?.Invoke(); } }
    public void Dismiss()
    {
        if (!Open) return;
        Open = false;
        OnClose?.Invoke();
        Changed?.Invoke();
    }
    internal void Remove()
    {
        if (Removed) return;
        Removed = true;
        Dismiss();
        OnRemove?.Invoke();
    }
    internal void Merge(ToastMessage next)
    {
        if (!ReferenceEquals(this, next))
        {
            Title = next.Title;
            Description = next.Description;
            Loading = next.Loading;
            Variant = next.Variant ?? Variant;
            Duration = next.Duration ?? Duration;
            CloseButton = next.CloseButton ?? CloseButton;
            Swipe = next.Swipe ?? Swipe;
            ActionLabel = next.ActionLabel ?? ActionLabel;
            ActionAlt = next.ActionAlt ?? ActionAlt;
            CancelLabel = next.CancelLabel ?? CancelLabel;
            CloseOnAction = next.CloseOnAction;
            OnAction = next.OnAction ?? OnAction;
            OnCancel = next.OnCancel ?? OnCancel;
            OnClose = next.OnClose ?? OnClose;
            OnRemove = next.OnRemove ?? OnRemove;
            Style = next.Style ?? Style;
            TitleStyle = next.TitleStyle ?? TitleStyle;
            DescriptionStyle = next.DescriptionStyle ?? DescriptionStyle;
            ActionStyle = next.ActionStyle ?? ActionStyle;
            CancelStyle = next.CancelStyle ?? CancelStyle;
            Data = next.Data ?? Data;
        }
        Update();
    }
}

public sealed class ToastManager
{
    private readonly List<ToastMessage> _pending = [];
    private Toaster? _host;
    public void Notify(string title, string? description = null, Variant variant = Variant.Default) =>
        Add(new ToastMessage(title) { Description = description, Variant = variant });
    public ToastMessage Add(ToastMessage message)
    {
        if (_host != null) return _host.Add(message);
        if (_pending.FirstOrDefault(m => m.Id == message.Id && m.Open) is { } found) { found.Merge(message); return found; }
        _pending.Add(message);
        return message;
    }
    /// <summary>Track a background operation without replacing a newer update to the same notification.</summary>
    public ToastMessage Track(ToastMessage message, Task operation, string success, string error)
    {
        var scheduler = _host?.Window?.Scheduler ?? ReactiveScheduler.Current;
        message.Loading = true;
        var active = Add(message);
        var version = active.UpdateKey;
        _ = Complete();
        return active;
        async Task Complete()
        {
            Exception? failure = null;
            try { await operation.ConfigureAwait(false); }
            catch (Exception ex) { failure = ex; }
            scheduler.PostToFrame(() =>
            {
                if (!active.Open || active.UpdateKey != version) return;
                if (operation.IsCanceled) { active.Dismiss(); return; }
                active.Loading = false;
                active.Variant = failure == null ? Variant.Success : Variant.Destructive;
                active.Title = failure == null ? success : error;
                active.Update();
            });
        }
    }
    public void Dismiss(string? id = null)
    {
        foreach (var m in _pending.Where(m => id == null || m.Id == id).ToArray()) { _pending.Remove(m); m.Remove(); }
        _host?.Dismiss(id);
    }
    internal void Attach(Toaster host)
    {
        _host = host;
        foreach (var item in _pending.ToArray()) host.Add(item);
        _pending.Clear();
    }
    internal void Detach(Toaster host) { if (_host == host) _host = null; }
}
