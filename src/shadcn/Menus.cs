using WowUI.Controls;
using WowUI.Core;

namespace shadcn;

public enum SelectionBehavior { Toggle, Replace }

public partial class Select : Popup
{
    internal OverlayPlacement BaseSelectPlacement => base.Placement;
    internal void PickCore(int i) => Pick(i);
    internal bool SearchableCore => Searchable;
    internal void BaseSelectCompose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        base.Compose(ref ctx, root, ref d);

    public bool Horizontal { get; set; }
    public SelectionBehavior SelectionBehavior { get; set; }
    public bool Invalid { get; set; }
    public string? Title { get; set; }
    public string NullableValue { get; set; } = "";
    public string[] FormValues { get; set; } = [];
    public string[] SubmittedValues => logic.submittedValues(this);
    internal string FormValue(int index) =>
        logic.formValue(this, index);
    public int[] Separators { get; set; } = [];
    public int[] Dividers { get; set; } = [];
    public int[] ActiveIndices { get; set; } = [];
    public int[] DestructiveIndices { get; set; } = [];
    public int[] Parents { get; set; } = [];
    public int[] Expanded { get; set; } = [];
    public Action<int, bool>? ExpandedChanged { get; set; }
    public int[] RadioGroups { get; set; } = [];
    public Func<int, bool>? BeforeSelect { get; set; }
    public Action? OnFocus { get; set; }
    public Action? OnBlur { get; set; }
    public string[] Items { get; set; } = [];
    public int[] DisabledIndices { get; set; } = [];
    public int SelectedIndex { get; set; } = -1;
    public bool Multiple { get; set; }
    public int[] SelectedIndices { get; set; } = [];
    public int Max { get; set; } = int.MaxValue;
    public Action<int[]>? SelectionsChanged { get; set; }
    public string? Placeholder { get; set; }
    public string? SearchPlaceholder { get; set; }
    public string Search { get; set; } = "";
    public string[] SearchTerms { get; set; } = [];
    public string[] GroupKeys { get; set; } = [];
    public string[] GroupLabels { get; set; } = [];
    public string[] Shortcuts { get; set; } = [];
    public bool Clearable { get; set; }
    public bool Loop { get; set; } = true;
    public bool OpenOnFocus { get; set; }
    public bool OpenOnClick { get; set; } = true;
    public bool HighlightOnHover { get; set; } = true;
    public bool IgnoreFilter { get; set; }
    public bool ResetSearchTermOnBlur { get; set; }
    public bool ResetSearchTermOnSelect { get; set; }
    public bool ResetModelValueOnClear { get; set; } = true;
    public bool KeepFocusOnValueChange { get; set; } = true;
    public Action<int>? InvalidSelection { get; set; }
    public Action<int>? ItemSelected { get; set; }
    public int[] CheckedIndices { get; set; } = [];
    public Action<int, bool>? CheckedChanged { get; set; }
    public int[] CheckableIndices { get; set; } = [];
    public int[] IndeterminateIndices { get; set; } = [];
    public string[] Links { get; set; } = [];
    public Action<string>? Navigate { get; set; }
    public string? ClearLabel { get; set; }
    public Size Size { get; set; }
    public Func<bool>? BeforeClear { get; set; }
    public Action? OnClear { get; set; }
    public Action<int>? Highlight { get; set; }
    public Action? EntryFocus { get; set; }
    public Action? Leave { get; set; }

    protected override bool ClickOpens => logic.clickOpens(this);
    protected override OverlayPlacement Placement => logic.placement(this);
    public Select() => logic.initializeDefaults(this);
    public Action<string>? SearchChanged { get; set; }
    public Action<int>? SelectionChanged { get; set; }

    protected virtual bool Searchable => logic.searchable(this);
    protected override OverlayKind Kind => logic.kind(this);
    protected override float PopupHeight => logic.popupHeight(this);
    protected override bool ShowTrigger => logic.showTrigger(this);
    protected override string Caption => logic.caption(this);

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);

    protected override void DrawTrigger(ShadTheme t) =>
        logic.drawTrigger(this, t);

    public void Clear() =>
        logic.clear(this);
    protected void Pick(int i) =>
        logic.pick(this, i);

    protected override void BuildPanel(ref ComponentMountContext ctx, NodeId panel, ref DisposableBag d) =>
        logic.buildPanel(this, ref ctx, panel, ref d);

    protected override void DrawPanel(ShadTheme t) =>
        logic.drawPanel(this, t);
}

public sealed class Combobox : Select
{
    public Combobox() => impl.MenusKt.comboboxDefaults(this);
    protected override bool Searchable => impl.MenusKt.comboboxSearchable(this);
}

public sealed class Command : Select
{
    protected override bool Inline => impl.MenusKt.commandInline(this);
    protected override bool Searchable => impl.MenusKt.commandSearchable(this);
    protected override string Caption => impl.MenusKt.commandCaption(this);
    public Command() => impl.MenusKt.commandDefaults(this);
}

public sealed class NativeSelect : Select
{
    internal void BaseNativeSelectCompose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        base.Compose(ref ctx, root, ref d);

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        impl.MenusKt.nativeSelectCompose(this, ref ctx, root, ref d);
}

public class DropdownMenu : Select
{
    internal OverlayPlacement BaseDropdownMenuPlacement => base.Placement;
    public DropdownMenu() => impl.MenusKt.dropdownMenuDefaults(this);
    protected override OverlayPlacement Placement => impl.MenusKt.dropdownMenuPlacement(this);
    protected override string Caption => impl.MenusKt.dropdownMenuCaption(this);
}

public sealed class ContextMenu : DropdownMenu
{
    protected override bool ContextOnly => impl.MenusKt.contextMenuContextOnly(this);
}

public partial class Menu : ShadChoiceGroup
{
    internal bool AllowClickCore => AllowClick;
    internal bool CollapsedCore => Collapsed;
    internal bool IndicateCore => Indicate;
    internal void BaseMenuCompose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables) =>
        base.Compose(ref ctx, root, ref disposables);
    internal bool BaseMenuIsDisabled(NodeId node) => base.IsDisabled(node);
    internal void BaseMenuSelect(int index) => base.Select(index);

    public int[] Parents { get; set; } = [];
    public int[] Expanded { get; set; } = [];
    public Action<int[]>? ExpandedChanged { get; set; }
    public string[] Links { get; set; } = [];
    public Action<string>? Navigate { get; set; }
    public Action<int>? ItemSelected { get; set; }
    public bool UnmountOnHide { get; set; } = true;
    public bool ViewportContent { get; set; } = true;
    public string[] Tooltips { get; set; } = [];

    protected virtual bool AllowClick => logic.allowClick(this);
    protected virtual bool Collapsed => logic.collapsed(this);
    protected virtual bool Indicate => logic.indicate(this);
    public Menu() => logic.initializeDefaults(this);

    protected override bool IsDisabled(NodeId node) =>
        logic.isDisabled(this, node);

    protected override void Select(int index) =>
        logic.select(this, index);
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);
    protected override void UpdateChoices(ShadTheme t) =>
        logic.updateChoices(this, t);
}

public sealed partial class NavigationMenu : Menu
{
    internal void BaseNavigationMenuCompose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        base.Compose(ref ctx, root, ref d);
    internal void BaseNavigationMenuOnMounted() => base.OnMounted();

    public NavigationMenu() => logic.initializeDefaults(this);
    public bool Indicator { get; set; } = true;
    public bool DisableClickTrigger { get; set; }
    public bool DisableHoverTrigger { get; set; }
    public bool DisablePointerLeaveClose { get; set; }
    public int DelayDuration { get; set; } = 180;
    public int SkipDelayDuration { get; set; } = 300;

    protected override bool Indicate => logic.indicate(this);
    protected override bool AllowClick => logic.allowClick(this);

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);
    protected override void OnMounted() =>
        logic.onMounted(this);
}

public sealed partial class Sidebar : Menu
{
    internal void BaseSidebarCompose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        base.Compose(ref ctx, root, ref d);
    internal void BaseSidebarUpdateChoices(ShadTheme t) => base.UpdateChoices(t);

    public bool Open { get; set; } = true;
    public Action<bool>? OpenChanged { get; set; }
    public bool Collapsible { get; set; } = true;
    public bool Rail { get; set; } = true;
    public bool Right { get; set; }
    public bool Floating { get; set; }
    public bool Inset { get; set; }
    public float Width { get; set; } = 220;

    protected override bool Collapsed => logic.collapsed(this);
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);
    protected override void UpdateChoices(ShadTheme t) =>
        logic.updateChoices(this, t);
}

public sealed class Menubar : Container
{
    internal void BaseMenubarCompose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        base.Compose(ref ctx, root, ref d);
    internal void BaseMenubarOnMounted() => base.OnMounted();

    public bool Loop { get; set; } = true;

    internal void Switch(Select current, int step) =>
        impl.MenusKt.menubarSwitch(this, current, step);
    protected override void OnMounted() =>
        impl.MenusKt.menubarOnMounted(this);
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        impl.MenusKt.menubarCompose(this, ref ctx, root, ref d);
    protected override void Update(ShadTheme t) =>
        impl.MenusKt.menubarUpdate(this, t);
}
