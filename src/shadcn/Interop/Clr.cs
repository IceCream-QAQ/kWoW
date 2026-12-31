using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.DependencyInjection.Extensions;
using WowUI.Core;
using WowUI.Hosting;
using WowUI.Platform.Abstractions;
using WowUI.Reactive;

namespace shadcn;

// DotKt 0.9.44 boxes Nullable<T> inside generic delegates. Named CLR delegates
// preserve the actual nullable date and float signatures for C# and Kotlin.
public delegate void DateChanged(DateOnly? date);
public delegate void DateRangeChanged(DateOnly? start, DateOnly? end);
public delegate float? PanelSizeReader(string id);

public static class Clr
{
    public static void Register(IWowUIBuilder builder, IWowUIDesignSystem system) =>
        builder.Services.TryAddEnumerable(ServiceDescriptor.Singleton(system));

    public static void MergeSemantics(NodeArena arena, NodeId id, SemanticsRole? role,
        string? label, string? help, bool hidden)
    {
        SemanticsTree.TryGetOverride(arena, id, out var current);
        SemanticsTree.SetSemantics(arena, id, current with
        {
            Role = role ?? current.Role, Name = label ?? current.Name,
            HelpText = help ?? current.HelpText, IsHidden = hidden
        });
    }

    // Avoid boxing on the keyboard event path and preserve .NET numeric format strings verbatim.
    public static VirtualKey Key(ushort code) => (VirtualKey)code;
    public static int Code(VirtualKey key) => (int)key;
    public static string Format(double value, string? format, IFormatProvider culture) =>
        value.ToString(format, culture);
    public static string FormatSingle(float value, string format) => value.ToString(format);

    // WowComponent.RunAsync supplies the unmount token. All completions go back
    // through the native frame scheduler, including synchronous exceptions.
    public static Func<CancellationToken, Task> Guard(Func<bool, bool, Task<bool>> guard, bool previous,
        ReactiveScheduler scheduler, Action<bool, Exception?> complete) => async token =>
    {
        Exception? error = null;
        var allowed = false;
        try { allowed = await guard(!previous, previous).WaitAsync(token); }
        catch (Exception ex) { error = ex; }
        scheduler.PostToFrame(() =>
        {
            if (!token.IsCancellationRequested) complete(allowed, error);
        });
    };

    public static Func<CancellationToken, Task> Pick(WowUIContext window, OpenFileDialogOptions options,
        Action<SelectedFileInfo[]?, string?> complete) => async token =>
    {
        SelectedFileInfo[]? result = null;
        string? error = null;
        try { result = (await window.FileDialogs.ShowOpenFileDialogAsync(options, token)).ToArray(); }
        catch (OperationCanceledException) when (token.IsCancellationRequested) { return; }
        catch (Exception ex) { error = ex.Message; }
        window.Scheduler.PostToFrame(() =>
        {
            if (!token.IsCancellationRequested) complete(result, error);
        });
    };

    public static Func<CancellationToken, Task> Upload(Func<SelectedFileInfo, CancellationToken, Task> request,
        SelectedFileInfo file, CancellationTokenSource cancellation, ReactiveScheduler scheduler,
        Action<Exception?> complete) => async token =>
    {
        Exception? failure = null;
        try { await request(file, cancellation.Token); }
        catch (Exception ex) { failure = ex; }
        scheduler.PostToFrame(() =>
        {
            if (!token.IsCancellationRequested) complete(failure);
        });
    };

    public static async Task Observe(Task operation, ReactiveScheduler scheduler, Action<bool, bool> complete)
    {
        bool succeeded;
        try { await operation.ConfigureAwait(false); succeeded = true; }
        catch (Exception) { succeeded = false; }
        scheduler.PostToFrame(() => complete(operation.IsCanceled, succeeded));
    }
}
