using WowUI.Core;
using WowUI.Style;

namespace shadcn;

public abstract class MultiChoice : ShadControl
{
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
    protected override ElementTag Tag => ElementTag.Div;
    protected NodeId[] Triggers { get; private set; } = [];

    protected override bool IsDisabled(NodeId node)
    {
        var index = Array.IndexOf(Triggers, node);
        return Disabled || DisabledIndices.Contains(index) || (Multiple && Selected.Length >= Max && !Selected.Contains(index));
    }

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        Triggers = new NodeId[Items.Length];
        for (var i = 0; i < Items.Length; i++)
        {
            var index = i;
            var trigger = Triggers[i] = ActionNode(ref ctx, root, $"item-{i}", Items[i], () => ToggleIndex(index));
            if (HasSlot($"label-{i}")) Arena.SetText(trigger, null);
            Arena.AddEventListener(trigger, EventKind.KeyDown, e =>
            {
                var delta = (VirtualKey)e.KeyCode switch
                {
                    VirtualKey.Up or VirtualKey.Left => -1, VirtualKey.Down or VirtualKey.Right => 1, _ => 0
                };
                if (!RovingFocus || delta == 0 || Disabled) return;
                Consume(e);
                for (var j = 1; j <= Triggers.Length; j++)
                {
                    var target = index + delta * j;
                    if (!Loop && (target < 0 || target >= Triggers.Length)) break;
                    target = (target + Triggers.Length) % Triggers.Length;
                    if (!IsDisabled(Triggers[target])) { Window?.Focus.Focus(Triggers[target], FocusOrigin.Keyboard); break; }
                }
            });
            MountSlot($"label-{i}", ref ctx, trigger, ref d);
            AfterItem(ref ctx, root, ref d, i);
        }
    }

    protected virtual void AfterItem(ref ComponentMountContext ctx, NodeId parent, ref DisposableBag d, int index) { }

    private void ToggleIndex(int index)
    {
        if (Selected.Contains(index))
        {
            if (!Collapsible && Selected.Length == 1) return;
            Selected = Selected.Where(i => i != index).ToArray();
        }
        else Selected = Multiple ? [.. Selected, index] : [index];
        OnParametersUpdated();
        SelectionChanged?.Invoke(Selected);
    }

    protected override void Update(ShadTheme t)
    {
        if (Items.Length != Triggers.Length || Max < 1) throw new ArgumentException("Rebuild the group when item count changes. Max must be positive.");
        Style(RootNode, s => (Vertical ? s.FlexColumn() : s.FlexRow().AlignCenter()).Gap(Spacing));
        var focus = Array.FindIndex(Triggers, n => !IsDisabled(n));
        if (Selected.Length > 0 && (uint)Selected[0] < Triggers.Length && !IsDisabled(Triggers[Selected[0]])) focus = Selected[0];
        for (var i = 0; i < Triggers.Length; i++)
        {
            Arena.SetTabIndex(Triggers[i], !RovingFocus || i == focus ? 0 : -1);
            DrawItem(t, i, Selected.Contains(i));
        }
    }
    protected abstract void DrawItem(ShadTheme t, int index, bool selected);
}

public class CheckboxGroup : MultiChoice
{
    public string? ParentLabel { get; set; }
    public int[]? AllValues { get; set; }
    private Checkbox? _parent;
    private NodeId[] _boxes = [], _checks = [], _labels = [];
    private int[] Selectable => (AllValues ?? Enumerable.Range(0, Items.Length).ToArray())
        .Where(i => i >= 0 && i < Items.Length && !DisabledIndices.Contains(i)).Distinct().ToArray();

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        if (ParentLabel != null)
        {
            _parent = ctx.MountChild(new Checkbox
            {
                Label = ParentLabel, Id = Key("parent"), ButtonAppearance = Buttons,
                CheckedChanged = all =>
                {
                    var enabled = Selectable;
                    var keep = Selected.Except(enabled);
                    Selected = (all ? keep.Concat(enabled) : keep).Take(Max).ToArray();
                    OnParametersUpdated();
                    SelectionChanged?.Invoke(Selected);
                }
            }, root, ref d);
        }
        _boxes = new NodeId[Items.Length];
        _checks = new NodeId[Items.Length];
        _labels = new NodeId[Items.Length];
        base.Compose(ref ctx, root, ref d);
    }
    protected override void AfterItem(ref ComponentMountContext ctx, NodeId parent, ref DisposableBag d, int index)
    {
        if (Buttons) return;
        var row = Triggers[index];
        var first = Arena.GetTopology(row).FirstChild;
        Arena.SetText(row, null);
        var box = _boxes[index] = Child(ref ctx, row, Key($"box-{index}"));
        if (!first.IsNone) Arena.MoveBefore(row, box, first);
        _checks[index] = MountIcon(ref ctx, box, ref d, $"check-{index}", LucideCheck.Data, 13).RootNode;
        if (!HasSlot($"label-{index}")) _labels[index] = ctx.CreateText(row, Items[index], Key($"label-{index}"));
    }
    protected override void Update(ShadTheme t)
    {
        base.Update(t);
        if (_parent == null) return;
        var options = Selectable;
        var count = options.Count(i => Selected.Contains(i));
        _parent.Theme = t;
        _parent.Disabled = Disabled || options.Length == 0;
        _parent.Checked = count > 0 && count == options.Length;
        _parent.Indeterminate = count > 0 && count < options.Length;
        _parent.OnParametersUpdated();
    }
    public bool Buttons { get; set; }
    public Size[] ItemSizes { get; set; } = [];
    public Variant[] ItemVariants { get; set; } = [];
    public Size Size { get; set; }
    public Variant Variant { get; set; } = Variant.Outline;
    public CheckboxGroup() => Vertical = true;
    protected override void DrawItem(ShadTheme t, int index, bool selected)
    {
        var node = Triggers[index];
        if (!_boxes[index].IsNone)
        {
            CheckBoxStyle(_boxes[index], node, t, selected);
            Show(_checks[index], selected);
            UpdateText(_labels[index], Items[index]);
        }
        else if (!HasSlot($"label-{index}")) Arena.SetText(node, Items[index]);
        SetControlState(node, SemanticsRole.CheckBox, Items[index], selected);
        var size = index < ItemSizes.Length ? ItemSizes[index] : Size;
        var variant = index < ItemVariants.Length ? ItemVariants[index] : Variant;
        if (Buttons) Style(node, s =>
        {
            s.FlexRow().AlignCenter().JustifyCenter().Height(t.Metrics.Heights.For(size)).Padding(0, t.Metrics.Padding.For(size))
                .Color(selected ? t.PrimaryForeground : t.Foreground).FontSize(t.LabelSize).FontWeight(500)
                .Background(selected ? t.Primary : Hovered(node) ? t.Muted : default).BorderRadius(t.ControlRadius);
            if (variant == Variant.Outline) s.Border(1, t.Input);
            FocusRing(s, t, node);
        });
        else Style(node, s =>
        {
            s.FlexRow().AlignCenter().Height(26).Gap(8).FontSize(t.LabelSize)
                .Color(t.Foreground).BorderRadius(t.ControlRadius).Opacity(IsDisabled(node) ? 0.5f : 1);
        });
    }
}

public sealed class ToggleGroup : CheckboxGroup
{
    public ToggleGroup() { Buttons = true; Vertical = false; Spacing = 0; Variant = Variant.Default; }
}

public class Accordion : MultiChoice
{
    private readonly List<ConditionalSlot> _panels = [];
    public bool UnmountOnHide { get; set; } = true;
    public int[] ForceMount { get; set; } = [];
    public int[] UnmountItems { get; set; } = [];
    private readonly List<LucideIcon?> _icons = [];
    public Accordion() { Vertical = true; Multiple = false; RovingFocus = false; }

    protected override void AfterItem(ref ComponentMountContext ctx, NodeId parent, ref DisposableBag d, int index)
    {
        var trigger = Triggers[index];
        if (!HasSlot($"label-{index}"))
        {
            Arena.SetText(trigger, null);
            var label = ctx.CreateText(trigger, Items[index], Key($"label-{index}"));
            Style(label, s => s.FlexGrow(1));
        }
        _icons.Add(MountSlot($"icon-{index}", ref ctx, trigger, ref d) ? null :
            MountIcon(ref ctx, trigger, ref d, $"icon-{index}", LucideChevronDown.Data));
        var container = Child(ref ctx, parent, Key($"panel-{index}"));
        _panels.Add(Branch(container, ref d));
    }
    protected override void DrawItem(ShadTheme t, int index, bool selected)
    {
        var node = Triggers[index];
        SetControlState(node, SemanticsRole.Button, Items[index], value: selected ? "expanded" : "collapsed");
        if (_icons[index] is { } icon)
        {
            icon.Icon = selected ? LucideChevronUp.Data : LucideChevronDown.Data;
            icon.Color = t.MutedForeground;
        }
        Style(node, s =>
        {
            s.FlexRow().AlignCenter().Height(t.Metrics.Heights.Default).Padding(0, 6).Color(t.Foreground)
                .FontWeight(500).FontSize(t.LabelSize).BorderColor(t.Border);
            s.Declaration.Border = new EdgeInsets(0, 0, 1, 0);
            if (Hovered(node)) s.Background(t.Accent);
            FocusRing(s, t, node);
        });
        var panel = _panels[index];
        panel.Update(selected || !UnmountOnHide && !UnmountItems.Contains(index) || ForceMount.Contains(index), GetSlot($"content-{index}"));
        Region(panel.Parent, t);
        Show(panel.Parent, selected);
    }
    protected override void OnUnmounting()
    {
        _panels.Clear();
        _icons.Clear();
        base.OnUnmounting();
    }
}

public sealed class Trace : Accordion
{
    public Trace() => Multiple = true;
}

public sealed class Breadcrumb : ShadChoiceGroup
{
    public string? Separator { get; set; }
    public string[] Hrefs { get; set; } = [];
    public Action<string>? Navigate { get; set; }
    protected override void Select(int index)
    {
        base.Select(index);
        if (index < Hrefs.Length && !string.IsNullOrEmpty(Hrefs[index])) Navigate?.Invoke(Hrefs[index]);
    }
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        base.Compose(ref ctx, root, ref d);
        for (var i = 0; i < Options.Length; i++)
        {
            if (i > 0 && !MountSlot($"separator-{i}", ref ctx, ListNode, ref d, Options[i]))
            {
                if (Separator == null)
                    MountIcon(ref ctx, ListNode, ref d, $"separator-{i}", LucideChevronRight.Data, 14, Options[i]);
                else ctx.CreateTextBefore(ListNode, Options[i], Separator);
            }
            MountSlot($"label-{i}", ref ctx, Options[i], ref d);
        }
    }
    protected override void UpdateChoices(ShadTheme t)
    {
        Region(RootNode, t);
        Style(ListNode, s => s.FlexRow().AlignCenter().Gap(6));
        for (var i = 0; i < Options.Length; i++)
        {
            var node = Options[i];
            var current = SelectedIndex == i;
            if (!HasSlot($"label-{i}")) Arena.SetText(node, Items[i]);
            SetControlState(node, SemanticsRole.Button, Items[i]);
            Style(node, s =>
            {
                var link = i < Hrefs.Length && Hrefs[i].Length > 0;
                s.FlexRow().AlignCenter().Height(20).FontSize(t.LabelSize).Color(!link || current || Hovered(node) ? t.Foreground : t.MutedForeground);
                FocusRing(s, t, node);
            });
        }
    }
}

public sealed class Stepper : ShadChoiceGroup
{
    public bool Linear { get; set; }
    public bool Announce { get; set; } = true;
    public int[] Completed { get; set; } = [];
    public string[] Descriptions { get; set; } = [];
    private NodeId[] _marks = [], _titles = [], _hints = [], _lines = [], _numbers = [], _checks = [];

    protected override bool IsDisabled(NodeId node) =>
        base.IsDisabled(node) || (Linear && Array.IndexOf(Options, node) > SelectedIndex + 1);

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        base.Compose(ref ctx, root, ref d);
        _marks = new NodeId[Items.Length]; _titles = new NodeId[Items.Length];
        _numbers = new NodeId[Items.Length]; _checks = new NodeId[Items.Length];
        _hints = new NodeId[Items.Length]; _lines = new NodeId[Items.Length];
        for (var i = 0; i < Items.Length; i++)
        {
            var item = Options[i];
            if (!MountSlot($"step-{i}", ref ctx, item, ref d))
            {
                _marks[i] = Child(ref ctx, item, Key($"indicator-{i}"));
                if (!MountSlot($"icon-{i}", ref ctx, _marks[i], ref d))
                {
                    _numbers[i] = ctx.CreateText(_marks[i], (i + 1).ToString());
                    _checks[i] = MountIcon(ref ctx, _marks[i], ref d, $"check-{i}", LucideCheck.Data).RootNode;
                }
                _titles[i] = Part(ref ctx, item, ref d, HasSlot($"label-{i}") ? $"label-{i}" : $"title-{i}", Items[i], Key($"title-{i}"));
                _hints[i] = Part(ref ctx, item, ref d, $"description-{i}", Descriptions.ElementAtOrDefault(i), Key($"description-{i}"));
            }
            if (i+1 < Items.Length)
            {
                _lines[i] = Child(ref ctx, ListNode, Key($"line-{i}"));
                Arena.MoveBefore(ListNode, _lines[i], Options[i+1]);
            }
        }
    }
    protected override void UpdateChoices(ShadTheme t)
    {
        Region(RootNode, t);
        if (Announce) SemanticsTree.SetSemantics(Arena, RootNode, new SemanticsOverride(SemanticsRole.Group,
            AriaLabel, Value: $"{SelectedIndex + 1} / {Items.Length}"));
        Style(ListNode, s => (Vertical ? s.FlexColumn() : s.FlexRow().AlignCenter()).Gap(8));
        for (var i = 0; i < Options.Length; i++)
        {
            var selected = i == SelectedIndex;
            var done = Completed.Contains(i) || i < SelectedIndex;
            var node = Options[i];
            SetControlState(node, SemanticsRole.Button, Items[i], selected);
            Style(node, s =>
            {
                (Vertical ? s.FlexRow() : s.FlexColumn()).AlignCenter().Padding(4).Gap(4).BorderRadius(t.ControlRadius);
                FocusRing(s, t, node);
            });
            if (!_checks[i].IsNone)
            {
                Show(_numbers[i], !done);
                Show(_checks[i], done);
            }
            if (!_marks[i].IsNone) Style(_marks[i], s => s.Width(32).Height(32).FlexRow().AlignCenter().JustifyCenter()
                .BorderRadius(16).FontSize(14).Background(selected || done ? t.Primary : t.Muted)
                .Color(selected || done ? t.PrimaryForeground : t.MutedForeground));
            UpdateText(_titles[i], Items[i]);
            TextStyle(_titles[i], selected ? t.Foreground : t.MutedForeground, t.LabelSize, 500);
            TextStyle(_hints[i], t.MutedForeground, 12);
            if (!_lines[i].IsNone) Style(_lines[i], s => (Vertical ? s.Width(1).Height(18) : s.Width(24).Height(1))
                .Background(done ? t.Primary : t.Border));
        }
    }
}

public sealed class Pagination : ShadControl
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
    public int PageCount => Math.Max(1, (int)Math.Ceiling(Total / (double)ItemsPerPage));
    private NodeId _total;
    private Select? _sizes;
    public Func<int, bool, WowComponent>? RenderPage { get; set; }
    public Func<int, WowComponent>? RenderEllipsis { get; set; }
    private int _ellipsis;
    private readonly List<(NodeId Node, string Slot, int Target)> _buttons = [];
    private ConditionalSlot _pages = null!;
    private (int Count, int Page, int Siblings, bool FirstLast, bool Edges) _layout;
    private int _revision;
    protected override ElementTag Tag => ElementTag.Div;

    public void Go(int page)
    {
        if (Disabled || page < 1 || page > PageCount || Page == page) return;
        Page = page;
        OnParametersUpdated();
        PageChanged?.Invoke(page);
    }
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        _layout = default;
        _total = Part(ref ctx, root, ref d, "total", ShowTotal ? "" : null, Key("total"));
        _pages = Branch(Child(ref ctx, root, Key("list")), ref d);
        if (PageSizes.Length > 0)
        {
            if (PageSizes.Any(v => v <= 0)) throw new ArgumentException("Page sizes must be positive.");
            _sizes = ctx.MountChild(new Select
            {
                Id = Key("sizes"),
                Items = PageSizes.Select(n => n.ToString()).ToArray(),
                SelectionChanged = index =>
                {
                    var before = Page;
                    ItemsPerPage = PageSizes[index];
                    OnParametersUpdated();
                    ItemsPerPageChanged?.Invoke(ItemsPerPage);
                    if (before != Page) PageChanged?.Invoke(Page);
                }
            }, root, ref d);
        }
    }
    private void Add(ref ComponentMountContext ctx, NodeId parent, ref DisposableBag d,
                     string slot, int target, string name, LucideIconData? icon = null)
    {
        var part = HasSlot($"{slot}-{target}") ? $"{slot}-{target}" : slot;
        var node = ActionNode(ref ctx, parent, name, "", () => Go(target));
        if (!MountSlot(part, ref ctx, node, ref d))
        {
            if (slot == "page" && RenderPage != null) ctx.MountChild(RenderPage(target, target == Page), node, ref d);
            else if (slot == "ellipsis" && RenderEllipsis != null) ctx.MountChild(RenderEllipsis(_ellipsis++), node, ref d);
            else if (icon != null) MountIcon(ref ctx, node, ref d, $"{name}-icon", icon);
            else Arena.SetText(node, target.ToString());
        }
        _buttons.Add((node, slot, target));
    }
    private void BuildPages(ref ComponentMountContext ctx, NodeId parent, NodeId before, ref DisposableBag d)
    {
        _buttons.Clear();
        _ellipsis = 0;
        var count = Math.Min(PageCount, 1 + SiblingCount * 2);
        var start = Math.Clamp(Page - SiblingCount, 1, PageCount - count + 1);
        var end = start + count - 1;
        if (ShowFirstLast) Add(ref ctx, parent, ref d, "first", 1, "page-0", LucideChevronsLeft.Data);
        Add(ref ctx, parent, ref d, "prev", Page - 1, "page-1", LucideChevronLeft.Data);
        if (ShowEdges && start > 1) Add(ref ctx, parent, ref d, "page", 1, "edge-first");
        if (ShowEdges && start > 2) Add(ref ctx, parent, ref d, "ellipsis", start - 1, "ellipsis-left", LucideEllipsis.Data);
        for (var page = start; page <= end; page++)
        {
            Add(ref ctx, parent, ref d, "page", page, $"number-{page}");
            if (page == int.MaxValue) break;
        }
        if (ShowEdges && end < PageCount - 1) Add(ref ctx, parent, ref d, "ellipsis", end + 1, "ellipsis-right", LucideEllipsis.Data);
        if (ShowEdges && end < PageCount) Add(ref ctx, parent, ref d, "page", PageCount, "edge-last");
        Add(ref ctx, parent, ref d, "next", Page + 1, "page-5", LucideChevronRight.Data);
        if (ShowFirstLast) Add(ref ctx, parent, ref d, "last", PageCount, "page-6", LucideChevronsRight.Data);
    }
    protected override void Update(ShadTheme t)
    {
        if (ItemsPerPage <= 0 || Total < 0 || SiblingCount is < 0 or > 100) throw new ArgumentOutOfRangeException(nameof(ItemsPerPage));
        if (ClampPage) Page = Math.Clamp(Page, 1, PageCount);
        Style(RootNode, s => s.FlexRow().AlignCenter().JustifyCenter().Gap(8));
        UpdateText(_total, Local($"共 {Total} 条", $"{Total} items", "total").Replace("{count}", Total.ToString()));
        TextStyle(_total, t.MutedForeground, 13);
        Style(_pages.Parent, s => s.FlexRow().AlignCenter().Gap(2));
        var next = (PageCount, Page, SiblingCount, ShowFirstLast, ShowEdges);
        if (_layout != next)
        {
            _layout = next;
            _pages.Update(++_revision, BuildPages);
        }
        foreach (var (node, slot, page) in _buttons)
        {
            var current = slot == "page" && page == Page;
            var blocked = Disabled || page < 1 || page > PageCount || (slot is "first" or "last" && page == Page);
            SetControlState(node, SemanticsRole.Button, slot switch
            {
                "first" => Local("首页", "First page"),
                "prev" => Local("上一页", "Previous page"),
                "next" => Local("下一页", "Next page"),
                "last" => Local("末页", "Last page"),
                _ => Local($"第 {page} 页", $"Page {page}", "paginationPage").Replace("{page}", page.ToString())
            });
            Arena.SetStateFlag(node, ElementStateFlags.Disabled, blocked);
            Arena.SetStateFlag(node, ElementStateFlags.Selected, current);
            Style(node, s =>
            {
                s.FlexRow().AlignCenter().JustifyCenter().Width(36).Height(36).FontSize(14).Color(t.Foreground)
                    .BorderRadius(t.ControlRadius).Opacity(blocked ? 0.45f : 1);
                if (current) s.Border(1, t.Border).BoxShadow(Shadow);
                if (Hovered(node) && !blocked) s.Background(t.Accent);
            });
        }
        if (_sizes != null)
        {
            _sizes.SelectedIndex = Array.IndexOf(PageSizes, ItemsPerPage);
            _sizes.AriaLabel = PageSizeLabel ?? Local("每页条数", "Page size");
            _sizes.Theme = t;
            _sizes.Disabled = Disabled;
            _sizes.OnParametersUpdated();
        }
    }
}
