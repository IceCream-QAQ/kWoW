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
    public bool Open { get; internal set; } = true;
    public bool Paused { get; internal set; }
    public double Remaining { get; internal set; }
    public int UpdateKey { get; internal set; }
    internal event Action? Changed;
    internal bool Removed { get; set; }
    internal void SignalChanged() => Changed?.Invoke();
    public void Update() => impl.NotificationsKt.updateMessage(this);
    public void Pause() => impl.NotificationsKt.pause(this);
    public void Resume() => impl.NotificationsKt.resume(this);
    public void Dismiss() => impl.NotificationsKt.dismiss(this);
    internal void Remove() => impl.NotificationsKt.remove(this);
    internal void Merge(ToastMessage next) => impl.NotificationsKt.merge(this, next);
}

public sealed partial class ToastManager
{
    public void Notify(string title, string? description = null, Variant variant = Variant.Default) =>
        logic.notify(this, title, description, variant);
    public ToastMessage Add(ToastMessage message) => logic.add(this, message);
    public void Dismiss(string? id = null) => logic.dismiss(this, id);
    internal void Attach(Toaster host) => logic.attach(this, host);
    internal void Detach(Toaster host) => logic.detach(this, host);

    /// <summary>Track a background operation without replacing a newer update to the same notification.</summary>
    public ToastMessage Track(ToastMessage message, Task operation, string success, string error) =>
        logic.track(this, message, operation, success, error);

    internal static async Task Observe(Task operation, ReactiveScheduler scheduler, Action<bool, bool> complete)
    {
        bool succeeded;
        try { await operation.ConfigureAwait(false); succeeded = true; }
        catch (Exception) { succeeded = false; }
        scheduler.PostToFrame(() => complete(operation.IsCanceled, succeeded));
    }
}
