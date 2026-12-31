using WowUI.Core;
using WowUI.Reactive;

namespace shadcn;

public enum Variant { Default, Secondary, Outline, Ghost, Destructive, Link, Success, Warning, Info, Muted, Tinted, Exception }
public enum Size { Default, Xs, Sm, Lg, Icon, IconXs, IconSm, IconLg }
public enum ButtonType { Button, Submit, Reset }

public sealed partial class Button : ShadControl
{
    internal void BaseButtonOnMounted() => base.OnMounted();

    public ButtonType Type { get; set; }
    public string? Value { get; set; }
    public Action? OnSubmit { get; set; }
    public Action? OnReset { get; set; }
    public Action? OnInvalid { get; set; }
    public string Text { get; set; } = "";
    public Variant Variant { get; set; }
    public Size Size { get; set; }
    public Action? OnClick { get; set; }
    public bool Loading { get; set; }
    public string? CopyValue { get; set; }
    public bool Copied { get; set; }
    public Action<bool>? CopiedChanged { get; set; }

    protected override bool IsDisabled(NodeId node) =>
        logic.isDisabled(this, node);

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables) =>
        logic.compose(this, ref ctx, root, ref disposables);

    protected override void OnMounted() =>
        logic.onMounted(this);

    protected override void Update(ShadTheme theme) =>
        logic.update(this, theme);
}

public sealed class ChangeRequest
{
    private readonly TaskCompletionSource<bool> _result = new(TaskCreationOptions.RunContinuationsAsynchronously);
    internal Task<bool> Result => _result.Task;
    public void Complete(bool allow) => _result.TrySetResult(allow);
    public void Fail(Exception reason) => _result.TrySetException(reason);
}

public abstract class ShadCheckable : ShadControl
{
    internal void UpdateCheckCore(ShadTheme theme) => UpdateCheck(theme);
    internal void BaseShadCheckableOnUnmounting() => base.OnUnmounting();

    public string Label { get; set; } = "";
    public bool Checked { get; set; }
    public Action<bool>? CheckedChanged { get; set; }
    public Func<bool, bool, bool>? BeforeChange { get; set; }
    public string? Value { get; set; }
    public Func<bool, bool, Task<bool>>? BeforeChangeAsync { get; set; }
    public bool Pending { get; internal set; }
    public void SetChangeGuard(Action<bool, bool, ChangeRequest> guard)
    {
        BeforeChangeAsync = (next, previous) =>
        {
            var request = new ChangeRequest();
            guard(next, previous, request);
            return request.Result;
        };
    }
    public Action<Exception>? ChangeError { get; set; }

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables) =>
        impl.ButtonsKt.setupCheckable(this, root);

    // RunAsync binds the CLR Task to the native unmount token.
    internal void AwaitGuard(bool previous, Action<bool, Exception?> complete)
    {
        var guard = BeforeChangeAsync!;
        var scheduler = Window?.Scheduler ?? ReactiveScheduler.Current;
        RunAsync(async Task (CancellationToken token) =>
        {
            Exception? error = null;
            var allowed = false;
            try { allowed = await guard(!previous, previous).WaitAsync(token); }
            catch (Exception ex) { error = ex; }
            scheduler.PostToFrame(() =>
            {
                if (!token.IsCancellationRequested) complete(allowed, error);
            });
        });
    }

    protected override void OnUnmounting() =>
        impl.ButtonsKt.shadCheckableOnUnmounting(this);

    protected sealed override void Update(ShadTheme theme) =>
        impl.ButtonsKt.shadCheckableUpdate(this, theme);

    protected abstract void UpdateCheck(ShadTheme theme);
}

public sealed class Toggle : ShadCheckable
{
    internal void BaseToggleCompose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables) =>
        base.Compose(ref ctx, root, ref disposables);

    public bool Outline { get; set; }
    public Size Size { get; set; }

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables) =>
        impl.ButtonsKt.toggleCompose(this, ref ctx, root, ref disposables);

    protected override void UpdateCheck(ShadTheme theme) =>
        impl.ButtonsKt.toggleUpdateCheck(this, theme);
}

public sealed partial class Checkbox : ShadCheckable
{
    internal void BaseCheckboxCompose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables) =>
        base.Compose(ref ctx, root, ref disposables);

    public bool Indeterminate { get; set; }
    public bool ButtonAppearance { get; set; }

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables) =>
        logic.compose(this, ref ctx, root, ref disposables);

    protected override void UpdateCheck(ShadTheme theme) =>
        logic.updateCheck(this, theme);
}

public sealed partial class Switch : ShadCheckable
{
    internal void BaseSwitchCompose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables) =>
        base.Compose(ref ctx, root, ref disposables);

    public string? LeftLabel { get; set; }
    public Size Size { get; set; }

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables) =>
        logic.compose(this, ref ctx, root, ref disposables);

    protected override void UpdateCheck(ShadTheme theme) =>
        logic.updateCheck(this, theme);
}
