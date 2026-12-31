using WowUI.Core;

namespace shadcn;

public abstract class ShadChoiceGroup : ShadControl
{
    internal NodeId ListNodeCore { get => ListNode; set => ListNode = value; }
    internal NodeId[] OptionsCore { get => Options; set => Options = value; }
    internal void SelectCore(int index) => Select(index);
    internal void UpdateChoicesCore(ShadTheme theme) => UpdateChoices(theme);

    public string[] Items { get; set; } = [];
    public int SelectedIndex { get; set; }
    public int[] DisabledIndices { get; set; } = [];
    public bool Vertical { get; set; }
    public bool Loop { get; set; } = true;
    public bool ManualActivation { get; set; }
    public bool RovingFocus { get; set; } = true;
    public Action<int>? SelectionChanged { get; set; }

    protected override ElementTag Tag => impl.SelectionKt.shadChoiceGroupTag(this);
    protected NodeId ListNode { get; private set; }
    protected NodeId[] Options { get; private set; } = [];

    protected override bool IsDisabled(NodeId node) =>
        impl.SelectionKt.shadChoiceGroupIsDisabled(this, node);

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables) =>
        impl.SelectionKt.shadChoiceGroupCompose(this, ref ctx, root, ref disposables);

    protected virtual void Select(int index) =>
        impl.SelectionKt.shadChoiceGroupSelect(this, index);

    protected sealed override void Update(ShadTheme theme) =>
        impl.SelectionKt.shadChoiceGroupUpdate(this, theme);

    protected abstract void UpdateChoices(ShadTheme theme);
}

public sealed partial class Tabs : ShadChoiceGroup
{
    internal void BaseTabsCompose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables) =>
        base.Compose(ref ctx, root, ref disposables);

    public bool UnmountOnHide { get; set; } = true;
    public int[] ForceMount { get; set; } = [];
    public bool Stretch { get; set; }

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables) =>
        logic.compose(this, ref ctx, root, ref disposables);

    protected override void UpdateChoices(ShadTheme t) =>
        logic.updateChoices(this, t);
}

public sealed partial class RadioGroup : ShadChoiceGroup
{
    internal void BaseRadioGroupCompose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables) =>
        base.Compose(ref ctx, root, ref disposables);
    internal void BaseRadioGroupSelect(int index) => base.Select(index);

    public RadioGroup() => logic.initializeDefaults(this);
    public bool Buttons { get; set; }
    public Action<int>? ItemSelected { get; set; }

    protected override void Select(int index) =>
        logic.select(this, index);

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables) =>
        logic.compose(this, ref ctx, root, ref disposables);

    protected override void UpdateChoices(ShadTheme t) =>
        logic.updateChoices(this, t);
}

public sealed partial class Collapsible : ShadControl
{
    public string Title { get; set; } = "";
    public PartAttributes ContentAttributes { get; } = new();
    public Action<WowUI.Controls.InlineStyleBuilder>? ContentStyle { get; set; }

    protected override void CustomizePart(NodeId node, WowUI.Controls.InlineStyleBuilder style) =>
        logic.customizePart(this, node, style);
    public bool UnmountOnHide { get; set; } = true;
    public string? Content { get; set; }
    public bool Open { get; set; }
    public Action<bool>? OpenChanged { get; set; }

    protected override ElementTag Tag => logic.tag(this);

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables) =>
        logic.compose(this, ref ctx, root, ref disposables);

    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
}
