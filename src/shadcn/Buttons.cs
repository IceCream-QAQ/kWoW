using WowUI.Core;
using WowUI.Style;

namespace shadcn;

public enum Variant { Default, Secondary, Outline, Ghost, Destructive, Link, Success, Warning, Info, Muted, Tinted, Exception }
public enum Size { Default, Xs, Sm, Lg, Icon, IconXs, IconSm, IconLg }
public enum ButtonType { Button, Submit, Reset }

public sealed class Button : ShadControl
{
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
    private double _copiedFor;
    private ConditionalSlot _loader = null!;
    private NodeId _label;
    protected override bool IsDisabled(NodeId node) => Disabled || Loading;

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables)
    {
        Activate(root, () =>
        {
            if (CopyValue != null && WowUI.Platform.Abstractions.InputServicesAmbient.TryGetClipboard(Arena)?.SetText(CopyValue) == true)
            {
                _copiedFor = 1500;
                Copied = true;
                OnParametersUpdated();
                CopiedChanged?.Invoke(true);
            }
            OnClick?.Invoke();
            if (RootNode.IsNone) return;
            if (Type == ButtonType.Reset) { Ancestor<Form>()?.Reset(); OnReset?.Invoke(); }
            if (Type == ButtonType.Submit)
            {
                if (Ancestor<Form>() is { } form) form.Submit(valid =>
                {
                    if (valid) OnSubmit?.Invoke(); else OnInvalid?.Invoke();
                });
                else OnSubmit?.Invoke();
            }
        });
        _loader = Branch(root, ref disposables);
        if (!MountSlot(ref ctx, root, ref disposables))
            _label = ctx.CreateText(root, Text, Key("label"));
        _loader.SetTrailingNode(Arena.GetTopology(root).FirstChild);
    }

    private void LoadingIcon(ref ComponentMountContext ctx, NodeId parent, NodeId before, ref DisposableBag d)
    {
        var icon = MountIcon(ref ctx, parent, ref d, "loader", LucideLoaderCircle.Data, 14, before);
        icon.Spin = true;
    }

    protected override void OnMounted()
    {
        base.OnMounted();
        if (CopyValue != null) WatchFrames(ms =>
        {
            if ((_copiedFor -= ms) > 0) return;
            Copied = false;
            OnParametersUpdated();
            CopiedChanged?.Invoke(false);
        }, () => _copiedFor > 0);
    }

    protected override void Update(ShadTheme theme)
    {
        var hover = Hovered(RootNode);
        var (background, color, border) = VariantColors(theme, Variant, hover);
        var metrics = theme.Metrics;
        var height = metrics.Heights.For(Size);
        var font = Size switch
        {
            Size.Xs or Size.IconXs => theme.Style == ShadStyle.Mira ? 10 : 12,
            Size.Sm or Size.IconSm when theme.Style == ShadStyle.Nova => 12.8f,
            _ => theme.LabelSize
        };
        SetControlState(RootNode, SemanticsRole.Button, AriaLabel ?? Text);
        Arena.SetStateFlag(RootNode, ElementStateFlags.Loading, Loading);
        _loader.Update(Loading, LoadingIcon);
        UpdateText(_label, Copied ? Local("已复制", "Copied") : theme.Caption(Text));
        Style(RootNode, s =>
        {
            s.FlexRow().AlignCenter().JustifyCenter().Gap(height <= 28 ? 4 : 6).Height(height)
                .FontWeight(theme.LabelWeight).FontSize(font).Color(color)
                .Background(background).BorderRadius(Math.Min(height / 2, theme.ControlRadius));
            if (Size is Size.Icon or Size.IconXs or Size.IconSm or Size.IconLg)
                s.Width(height);
            else
                s.Padding(0, metrics.Padding.For(Size));
            if (border) s.Border(1, theme.IsDark ? theme.Input : theme.Border);
            if (Ancestor<ButtonGroup>() is { Separated: false, RenderSeparator: null } group && !group.HasSlot("separator"))
            {
                var edge = Arena.GetTopology(RootNode);
                if (!edge.PrevSibling.IsNone)
                {
                    s.Declaration.BorderTopLeftRadius = 0;
                    if (group.Vertical) s.Declaration.BorderTopRightRadius = 0;
                    else s.Declaration.BorderBottomLeftRadius = 0;
                    if (border) s.Declaration.Border = group.Vertical ? new EdgeInsets(0,1,1,1) : new EdgeInsets(1,1,1,0);
                }
                if (!edge.NextSibling.IsNone)
                {
                    s.Declaration.BorderBottomRightRadius = 0;
                    if (group.Vertical) s.Declaration.BorderBottomLeftRadius = 0;
                    else s.Declaration.BorderTopRightRadius = 0;
                }
            }
            if (border && theme.Style == ShadStyle.Vega) s.BoxShadow(Shadow);
            if (theme.Editorial) s.Declaration.LetterSpacing = 1.2f;
            if (Variant == Variant.Link && hover) s.Declaration.TextDecorationLine = CssTextDecorationLine.Underline;
            FocusRing(s, theme, RootNode);
        });
    }

    internal static (ColorRgba Background, ColorRgba Color, bool Border) VariantColors(
        ShadTheme t, Variant variant, bool hover) => variant switch
    {
        Variant.Secondary => (hover ? t.Muted : t.Secondary, t.SecondaryForeground, false),
        Variant.Outline => (t.IsDark || t.Style == ShadStyle.Maia
            ? t.TintInput(hover ? 0.5f : 0.3f) : hover ? t.Muted : t.Background, t.Foreground, true),
        Variant.Ghost => (hover ? t.Accent : default, hover ? t.AccentForeground : t.Foreground, false),
        Variant.Destructive => (t.Destructive.WithAlpha((t.IsDark ? 0.2f : 0.1f) + (hover ? 0.1f : 0)), t.Destructive, false),
        Variant.Link => (default, t.Primary, false),
        Variant.Success or Variant.Warning or Variant.Info => (t.Status(variant), new ColorRgba(255,255,255), false),
        _ => (hover ? t.Primary.WithAlpha(0.8f) : t.Primary, t.PrimaryForeground, false)
    };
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
    public string Label { get; set; } = "";
    public bool Checked { get; set; }
    public Action<bool>? CheckedChanged { get; set; }
    public Func<bool, bool, bool>? BeforeChange { get; set; }
    public string? Value { get; set; }
    public Func<bool, bool, Task<bool>>? BeforeChangeAsync { get; set; }
    public bool Pending { get; private set; }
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

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables)
    {
        Activate(root, () =>
        {
            if (Pending) return;
            var previous = Checked;
            try { if (BeforeChange?.Invoke(!previous, previous) == false) return; }
            catch (Exception ex) when (ChangeError != null) { ChangeError(ex); return; }
            if (BeforeChangeAsync is not { } guard) { Apply(!previous); return; }
            Pending = true;
            OnParametersUpdated();
            var scheduler = Window?.Scheduler ?? WowUI.Reactive.ReactiveScheduler.Current;
            RunAsync(async Task (CancellationToken token) =>
            {
                Exception? error = null;
                var allowed = false;
                try { allowed = await guard(!previous, previous).WaitAsync(token); }
                catch (Exception ex) { error = ex; }
                scheduler.PostToFrame(() =>
                {
                    if (token.IsCancellationRequested) return;
                    Pending = false;
                    if (allowed && !Disabled && Checked == previous) Apply(!previous);
                    else OnParametersUpdated();
                    if (error != null) ChangeError?.Invoke(error);
                });
            });
        });
    }

    private void Apply(bool value)
    {
        Checked = value;
        if (this is Checkbox check) check.Indeterminate = false;
        OnParametersUpdated();
        CheckedChanged?.Invoke(value);
    }

    protected override void OnUnmounting()
    {
        Pending = false;
        base.OnUnmounting();
    }

    protected sealed override void Update(ShadTheme theme)
    {
        SetControlState(RootNode, SemanticsRole.CheckBox, AriaLabel ?? Label, Checked, Value);
        Arena.SetStateFlag(RootNode, ElementStateFlags.Loading, Pending);
        UpdateCheck(theme);
    }

    protected abstract void UpdateCheck(ShadTheme theme);
}

public sealed class Toggle : ShadCheckable
{
    public bool Outline { get; set; }
    public Size Size { get; set; }

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables)
    {
        base.Compose(ref ctx, root, ref disposables);
        MountSlot(ref ctx, root, ref disposables);
    }

    protected override void UpdateCheck(ShadTheme theme)
    {
        if (!HasSlot()) Arena.SetText(RootNode, theme.Caption(Label));
        var height = theme.Metrics.Heights.For(Size);
        Style(RootNode, s =>
        {
            s.FlexRow().AlignCenter().JustifyCenter().Height(height)
                .Padding(0, theme.Metrics.Padding.For(Size)).FontSize(theme.LabelSize).FontWeight(theme.LabelWeight)
                .BorderRadius(Math.Min(theme.ControlRadius, height / 2)).Color(Checked ? theme.AccentForeground : theme.Foreground)
                .Background(Checked ? theme.Primary : Hovered(RootNode) ? theme.Muted : default);
            if (Checked) s.Color(theme.PrimaryForeground);
            if (Outline) s.Border(1, theme.Input);
            FocusRing(s, theme, RootNode);
        });
    }
}

public sealed class Checkbox : ShadCheckable
{
    public bool Indeterminate { get; set; }
    public bool ButtonAppearance { get; set; }
    private NodeId _box, _text;
    private ConditionalSlot? _indicator;
    private LucideIcon? _mark;

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables)
    {
        base.Compose(ref ctx, root, ref disposables);
        _box = Child(ref ctx, root, "shad-checkbox-box");
        _text = Part(ref ctx, root, ref disposables, "label", Label.Length > 0 ? Label : null, "shad-checkbox-label", true);
        if (HasSlot("indicator")) _indicator = Branch(_box, ref disposables);
        else _mark = MountIcon(ref ctx, _box, ref disposables, "mark", LucideCheck.Data, 13);
    }

    protected override void UpdateCheck(ShadTheme theme)
    {
        if (_mark != null)
        {
            _mark.Icon = Indeterminate ? LucideMinus.Data : LucideCheck.Data;
            Show(_mark.RootNode, Checked || Indeterminate);
        }
        _indicator?.Update(Checked || Indeterminate, GetSlot("indicator"));
        UpdateText(_text, theme.Caption(Label));
        Style(RootNode, s => s.FlexRow().Gap(_text.IsNone ? 0 : 9).AlignCenter().Height(24)
            .FontWeight(theme.LabelWeight).FontSize(theme.LabelSize).Color(theme.Foreground).Opacity(Disabled ? 0.5f : 1f));
        Show(_box, !ButtonAppearance);
        if (ButtonAppearance)
            Style(RootNode, s =>
            {
                s.FlexRow().AlignCenter().JustifyCenter().Height(theme.Metrics.Heights.Default).Padding(0, theme.Metrics.Padding.Default)
                    .Background(Checked || Indeterminate ? theme.Primary : Hovered(RootNode) ? theme.Accent : default)
                    .Color(Checked || Indeterminate ? theme.PrimaryForeground : theme.Foreground)
                    .FontSize(theme.LabelSize).BorderRadius(theme.ControlRadius).Border(1, theme.Border);
                FocusRing(s, theme, RootNode);
            });
        else CheckBoxStyle(_box, RootNode, theme, Checked || Indeterminate);
    }
}

public sealed class Switch : ShadCheckable
{
    public string? LeftLabel { get; set; }
    public Size Size { get; set; }
    private NodeId _left, _right, _track, _thumb;

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables)
    {
        base.Compose(ref ctx, root, ref disposables);
        _left = Part(ref ctx, root, ref disposables, "left-label", LeftLabel, "shad-switch-left-label");
        var labeled = !_left.IsNone || Label.Length > 0 || HasSlot("label") || HasSlot();
        _track = labeled ? Child(ref ctx, root, "shad-switch-track") : root;
        _thumb = Child(ref ctx, _track, "shad-switch-thumb");
        MountSlot("thumb", ref ctx, _thumb, ref disposables);
        _right = Part(ref ctx, root, ref disposables, "label", Label.Length > 0 ? Label : null, "shad-switch-label", true);
    }

    protected override void UpdateCheck(ShadTheme theme)
    {
        var m = theme.Metrics;
        var small = Size == Size.Sm;
        var width = small ? 24 : m.SwitchWidth;
        var height = small ? 14 : m.SwitchHeight;
        var size = small ? 12 : m.SwitchThumb;
        if (_track != RootNode)
        {
            UpdateText(_left, LeftLabel);
            UpdateText(_right, Label);
            Style(RootNode, s => s.FlexRow().Gap(8).AlignCenter().FontSize(theme.LabelSize)
                .FontWeight(theme.LabelWeight).Color(theme.Foreground).Opacity(Disabled ? 0.5f : 1f));
        }
        Style(_track, s =>
        {
            s.FlexRow().AlignCenter().Width(width).Height(height).Padding((height - size) / 2)
                .BorderRadius(theme.Editorial ? 0 : height / 2)
                .Background(Checked ? theme.Primary : Hovered(RootNode) ? theme.Ring : theme.Input);
            s.Declaration.JustifyContent = (byte)(Checked ? 2 : 0);
            if (!Disabled || _track == RootNode) FocusRing(s, theme, RootNode);
        });
        Style(_thumb, s => s.FlexRow().AlignCenter().JustifyCenter()
            .Width(!small && theme.Style == ShadStyle.Luma ? 24 : size).Height(size)
            .BorderRadius(theme.Editorial ? 0 : size / 2).BoxShadow(Shadow)
            .Background(Checked ? theme.PrimaryForeground : theme.IsDark ? theme.Foreground : theme.Background));
    }
}
