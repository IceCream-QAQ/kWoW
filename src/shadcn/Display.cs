using WowUI.Core;

namespace shadcn;

public sealed partial class Card : ShadComponent
{
    public string? Header { get; set; }
    public string? Title { get; set; }
    public string? Description { get; set; }
    public string? Actions { get; set; }
    public string? Content { get; set; }
    public string? Footer { get; set; }
    public bool Compact { get; set; }

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables) =>
        logic.compose(this, ref ctx, root, ref disposables);

    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
}

public sealed partial class Alert : ShadControl
{
    protected override ElementTag Tag => logic.tag(this);
    public bool Closable { get; set; }
    public bool Visible { get; set; } = true;
    public string? CloseLabel { get; set; }
    public Action<bool>? VisibleChanged { get; set; }
    public Action? OnClose { get; set; }
    public string? Title { get; set; }
    public string? Description { get; set; }
    public string? Icon { get; set; }
    public bool Destructive { get; set; }

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables) =>
        logic.compose(this, ref ctx, root, ref disposables);

    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
}

public abstract class ShadTextContent : ShadComponent
{
    public string Text { get; set; } = "";

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables) =>
        impl.DisplayKt.shadTextContentCompose(this, ref ctx, root, ref disposables);
}

public sealed class Badge : ShadTextContent
{
    public Variant Variant { get; set; }

    protected override void Update(ShadTheme t) =>
        impl.DisplayKt.badgeUpdate(this, t);
}

public sealed class Kbd : ShadTextContent
{
    protected override void Update(ShadTheme t) =>
        impl.DisplayKt.kbdUpdate(this, t);
}

public sealed class Label : ShadTextContent
{
    internal void BaseLabelCompose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables) =>
        base.Compose(ref ctx, root, ref disposables);

    public string? For { get; set; }

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        impl.DisplayKt.labelCompose(this, ref ctx, root, ref d);
    public bool Muted { get; set; }

    protected override ElementTag Tag => impl.DisplayKt.labelTag(this);

    protected override void Update(ShadTheme t) =>
        impl.DisplayKt.labelUpdate(this, t);
}

public sealed class Separator : ShadComponent
{
    public bool Vertical { get; set; }

    protected override void Update(ShadTheme t) =>
        impl.DisplayKt.separatorUpdate(this, t);
}

public sealed partial class Progress : ShadComponent
{
    public Variant Status { get; set; }
    public Func<float, float, string>? GetValueLabel { get; set; }
    public Func<float, float, string>? GetValueText { get; set; }
    public float Value { get; set; }
    public float Max { get; set; } = 100;
    public bool ShowText { get; set; }

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables) =>
        logic.compose(this, ref ctx, root, ref disposables);

    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
}
