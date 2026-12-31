using WowUI.Controls;
using WowUI.Core;
using WowUI.Rendering.Abstractions;

namespace shadcn;

public enum TypographyVariant { P, H1, H2, H3, H4, Lead, Large, Small, Muted, Code, Blockquote }

public sealed class Typography : ShadTextContent
{
    public TokenStyle? Token { get; set; }
    public TypographyVariant Variant { get; set; }

    protected override ElementTag Tag => impl.ContentKt.typographyTag(this);
    protected override void Update(ShadTheme t) =>
        impl.ContentKt.typographyUpdate(this, t);
}

public sealed partial class Avatar : ShadComponent
{
    internal void BaseAvatarOnMounted() => base.OnMounted();
    internal void BaseAvatarOnUnmounting() => base.OnUnmounting();

    public string? Src { get; set; }
    public string Fallback { get; set; } = "";
    public float Size { get; set; } = 36;
    public string? Alt { get; set; }
    public int DelayMs { get; set; }
    public ImageFit Fit { get; set; } = ImageFit.Cover;
    public PartAttributes ImageAttributes { get; } = new();
    public string? SrcSet { get; set; }
    public float SourceWidth { get; set; }
    public Func<string, string?>? ResolveSource { get; set; }
    public Action? LoadedImage { get; set; }
    public Action? ImageError { get; set; }
    internal float DisplayWidth => logic.displayWidth(this);
    public string? SourceFor(float scale) => logic.sourceFor(this, scale);
    public Action<InlineStyleBuilder>? ImageStyle { get; set; }
    public Action<string>? LoadingStatusChange { get; set; }

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);
    protected override void OnMounted() =>
        logic.onMounted(this);

    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
    protected override void OnUnmounting() =>
        logic.onUnmounting(this);
}

public sealed partial class Skeleton : ShadComponent
{
    internal void BaseSkeletonOnMounted() => base.OnMounted();

    public float Height { get; set; } = 20;
    public bool Circle { get; set; }
    public bool Animate { get; set; } = true;

    protected override void OnMounted() =>
        logic.onMounted(this);
    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
}

public sealed partial class Spinner : ShadComponent
{
    public float Size { get; set; } = 18;
    public string Label { get; set; } = "";

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);
    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
}

public sealed partial class CodeBlock : ShadControl
{
    internal void BaseCodeBlockOnMounted() => base.OnMounted();

    public string Code { get; set; } = "";
    public string Title { get; set; } = "";
    public bool LineNumbers { get; set; }
    public int StartLine { get; set; } = 1;
    public bool Wrap { get; set; }
    public bool CopyButton { get; set; } = true;
    public bool Muted { get; set; }
    public Size Size { get; set; }
    public string? Header { get; set; }
    public string? Footer { get; set; }
    public string? Actions { get; set; }
    public string[]? Lines { get; set; }
    public bool Destructive { get; set; }
    public string[] LineVariants { get; set; } = [];
    internal string Source => logic.source(this);
    public Action? OnCopy { get; set; }

    protected override ElementTag Tag => logic.tag(this);
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);
    protected override void OnMounted() =>
        logic.onMounted(this);
    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
}

public enum MediaVariant { Default, Icon, Image }

public abstract partial class SummaryRow : ShadComponent
{
    internal string ActionSlotCore => ActionSlot;
    internal bool CenteredCore => Centered;
    internal string MediaSlotCore => MediaSlot;
    internal void BaseSummaryRowOnUnmounting() => base.OnUnmounting();

    public string? Title { get; set; }
    public string? Description { get; set; }
    public string? Media { get; set; }
    public string? Header { get; set; }
    public string? Content { get; set; }
    public string? Footer { get; set; }
    public Size Size { get; set; }
    public bool Vertical { get; set; }
    public bool Muted { get; set; }
    public bool IconMedia { get; set; }
    public MediaVariant MediaVariant { get; set; }
    public string? Actions { get; set; }
    public bool Outline { get; set; }

    protected virtual bool Centered => logic.centered(this);
    protected virtual string MediaSlot => logic.mediaSlot(this);
    protected virtual string ActionSlot => logic.actionSlot(this);

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);

    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
    protected override void OnUnmounting() =>
        logic.onUnmounting(this);
}

public sealed class Empty : SummaryRow
{
    protected override bool Centered => impl.ContentKt.emptyCentered(this);
    protected override string MediaSlot => impl.ContentKt.emptyMediaSlot(this);
    protected override string ActionSlot => impl.ContentKt.emptyActionSlot(this);
}

public sealed class Item : SummaryRow { }

public sealed partial class Attachment : SummaryRow
{
    internal void BaseAttachmentCompose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        base.Compose(ref ctx, root, ref d);
    internal void BaseAttachmentUpdate(ShadTheme t) => base.Update(t);

    protected override PartAttributes RootAttributes => logic.rootAttributes(this);
    public PartAttributes PreviewAttributes { get; } = new();
    protected override void CustomizePart(NodeId node, InlineStyleBuilder style) =>
        logic.customizePart(this, node, style);
    public bool Previewable { get; set; }
    public bool PreviewDisabled { get; set; }
    internal bool CanPreview => logic.canPreview(this);
    internal string? StateText => logic.stateText(this);
    public Action? OnPreview { get; set; }
    public string? State { get; set; }

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);
    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
}
