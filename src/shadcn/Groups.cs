using WowUI.Core;

namespace shadcn;

public abstract class MultiChoice : ShadControl
{
    internal void AfterItemCore(ref ComponentMountContext ctx, NodeId parent, ref DisposableBag d, int index) =>
        AfterItem(ref ctx, parent, ref d, index);
    internal void DrawItemCore(ShadTheme t, int index, bool selected) => DrawItem(t, index, selected);
    internal NodeId[] TriggersCore { get => Triggers; set => Triggers = value; }

    public string[] Items { get; set; } = [];
    public int[] Selected { get; set; } = [];
    public int[] DisabledIndices { get; set; } = [];
    public int Max { get; set; } = int.MaxValue;
    public bool Multiple { get; set; } = true;
    public bool Collapsible { get; set; } = true;
    public bool Vertical { get; set; }
    public bool Loop { get; set; } = true;
    public bool RovingFocus { get; set; } = true;
    public float Spacing { get; set; } = 6;
    public Action<int[]>? SelectionChanged { get; set; }

    protected override ElementTag Tag => impl.GroupsKt.multiChoiceTag(this);
    protected NodeId[] Triggers { get; private set; } = [];

    protected override bool IsDisabled(NodeId node) =>
        impl.GroupsKt.multiChoiceIsDisabled(this, node);

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        impl.GroupsKt.multiChoiceCompose(this, ref ctx, root, ref d);

    protected virtual void AfterItem(ref ComponentMountContext ctx, NodeId parent, ref DisposableBag d, int index) =>
        impl.GroupsKt.multiChoiceAfterItem(this, ref ctx, parent, ref d, index);

    protected override void Update(ShadTheme t) =>
        impl.GroupsKt.multiChoiceUpdate(this, t);
    protected abstract void DrawItem(ShadTheme t, int index, bool selected);
}

public partial class CheckboxGroup : MultiChoice
{
    internal void BaseCheckboxGroupCompose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        base.Compose(ref ctx, root, ref d);
    internal void BaseCheckboxGroupUpdate(ShadTheme t) => base.Update(t);

    public string? ParentLabel { get; set; }
    public int[]? AllValues { get; set; }
    internal int[] Selectable => logic.selectable(this);

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);
    protected override void AfterItem(ref ComponentMountContext ctx, NodeId parent, ref DisposableBag d, int index) =>
        logic.afterItem(this, ref ctx, parent, ref d, index);
    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
    public bool Buttons { get; set; }
    public Size[] ItemSizes { get; set; } = [];
    public Variant[] ItemVariants { get; set; } = [];
    public Size Size { get; set; }
    public Variant Variant { get; set; } = Variant.Outline;
    public CheckboxGroup() => logic.initializeDefaults(this);
    protected override void DrawItem(ShadTheme t, int index, bool selected) =>
        logic.drawItem(this, t, index, selected);
}

public sealed class ToggleGroup : CheckboxGroup
{
    public ToggleGroup() => impl.GroupsKt.toggleGroupDefaults(this);
}

public partial class Accordion : MultiChoice
{
    internal void BaseAccordionOnUnmounting() => base.OnUnmounting();

    public bool UnmountOnHide { get; set; } = true;
    public int[] ForceMount { get; set; } = [];
    public int[] UnmountItems { get; set; } = [];
    public Accordion() => logic.initializeDefaults(this);

    protected override void AfterItem(ref ComponentMountContext ctx, NodeId parent, ref DisposableBag d, int index) =>
        logic.afterItem(this, ref ctx, parent, ref d, index);
    protected override void DrawItem(ShadTheme t, int index, bool selected) =>
        logic.drawItem(this, t, index, selected);
    protected override void OnUnmounting() =>
        logic.onUnmounting(this);
}

public sealed class Trace : Accordion
{
    public Trace() => impl.GroupsKt.traceDefaults(this);
}

public sealed class Breadcrumb : ShadChoiceGroup
{
    internal void BaseBreadcrumbCompose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables) =>
        base.Compose(ref ctx, root, ref disposables);
    internal void BaseBreadcrumbSelect(int index) => base.Select(index);

    public string? Separator { get; set; }
    public string[] Hrefs { get; set; } = [];
    public Action<string>? Navigate { get; set; }

    protected override void Select(int index) =>
        impl.GroupsKt.breadcrumbSelect(this, index);
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        impl.GroupsKt.breadcrumbCompose(this, ref ctx, root, ref d);
    protected override void UpdateChoices(ShadTheme t) =>
        impl.GroupsKt.breadcrumbUpdateChoices(this, t);
}

public sealed partial class Stepper : ShadChoiceGroup
{
    internal void BaseStepperCompose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables) =>
        base.Compose(ref ctx, root, ref disposables);
    internal bool BaseStepperIsDisabled(NodeId node) => base.IsDisabled(node);

    public bool Linear { get; set; }
    public bool Announce { get; set; } = true;
    public int[] Completed { get; set; } = [];
    public string[] Descriptions { get; set; } = [];

    protected override bool IsDisabled(NodeId node) =>
        logic.isDisabled(this, node);

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);
    protected override void UpdateChoices(ShadTheme t) =>
        logic.updateChoices(this, t);
}

public sealed partial class Pagination : ShadControl
{
    public int Total { get; set; }
    public int ItemsPerPage { get; set; } = 10;
    public int Page { get; set; } = 1;
    public int SiblingCount { get; set; } = 2;
    public bool ShowFirstLast { get; set; }
    public bool ShowEdges { get; set; }
    public bool ShowTotal { get; set; }
    public bool ClampPage { get; set; } = true;
    public int[] PageSizes { get; set; } = [];
    public string? PageSizeLabel { get; set; }
    public Action<int>? ItemsPerPageChanged { get; set; }
    public Action<int>? PageChanged { get; set; }
    public int PageCount => logic.pageCount(this);
    public Func<int, bool, WowComponent>? RenderPage { get; set; }
    public Func<int, WowComponent>? RenderEllipsis { get; set; }

    protected override ElementTag Tag => logic.tag(this);

    public void Go(int page) =>
        logic.go(this, page);
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);

    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
}
