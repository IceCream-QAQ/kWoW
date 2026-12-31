using WowUI.Controls;
using WowUI.Core;
using WowUI.Style;
using WowUI.Layout;

namespace shadcn;

public enum SelectionBehavior { Toggle, Replace }

public class Select : Popup
{
    public bool Horizontal { get; set; }
    public SelectionBehavior SelectionBehavior { get; set; }
    public bool Invalid { get; set; }
    public string? Title { get; set; }
    public string NullableValue { get; set; } = "";
    public string[] FormValues { get; set; } = [];
    public string[] SubmittedValues => Multiple ? SelectedIndices.Select(FormValue).ToArray() :
        [(uint)SelectedIndex < Items.Length ? FormValue(SelectedIndex) : NullableValue];
    private string FormValue(int index) => index < FormValues.Length ? FormValues[index] : Items[index];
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
    private LucideIcon?[] _branches = [];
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
    private LucideIcon?[] _indicators = [];
    public string[] Links { get; set; } = [];
    public Action<string>? Navigate { get; set; }
    public string? ClearLabel { get; set; }
    public Size Size { get; set; }
    public Func<bool>? BeforeClear { get; set; }
    public Action? OnClear { get; set; }
    public Action<int>? Highlight { get; set; }
    public Action? EntryFocus { get; set; }
    public Action? Leave { get; set; }
    private NodeId _clear, _caption;
    private LucideIcon? _chevron;
    private NodeId[] _groups = [], _checks = [], _shortcuts = [], _contents = [];
    protected override bool ClickOpens => OpenOnClick;
    protected override OverlayPlacement Placement => Side == Side.Bottom ? OverlayPlacement.BottomLeft : base.Placement;
    public Select() { Width = 144; }
    public Action<string>? SearchChanged { get; set; }
    public Action<int>? SelectionChanged { get; set; }
    protected virtual bool Searchable => false;
    protected override OverlayKind Kind => OverlayKind.Dropdown;
    protected override float PopupHeight => Math.Min(320, 10 + Math.Max(1, Horizontal ? 1 : Items.Length) * 28 + (Searchable ? 36 : 0)
        + GroupLabels.Count(g => g.Length > 0) * 24);
    protected override bool ShowTrigger => !Inline;
    protected override string Caption => Trigger.Length > 0 ? Trigger :
        Multiple && SelectedIndices.Length > 0 ? string.Join(" · ", SelectedIndices.Select(i => Items[i])) :
        (uint)SelectedIndex < Items.Length ? Items[SelectedIndex] : Placeholder ?? Local("请选择", "Select");
    private NodeId[] _rows = [];
    private NodeId _empty;
    private Input? _query;
    private int _active;

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        base.Compose(ref ctx, root, ref d);
        if (Inline) return;
        if (!string.IsNullOrWhiteSpace(Title))
        {
            var help = ctx.MountChild(new Tooltip { Content = Title, AnchorNode = root, Side = Side.Top }, root, ref d);
            Arena.AddEventListener(root, EventKind.PointerEnter, _ => { if (!Open && !Disabled) help.SetOpen(true); });
            Arena.AddEventListener(root, EventKind.PointerLeave, _ => help.Close());
            Arena.AddEventListener(root, EventKind.PointerDown, _ => help.Close(), true);
            Arena.AddEventListener(root, EventKind.KeyDown, _ => help.Close(), true);
        }
        if (this is not DropdownMenu && this is not Command && !HasSlot("trigger") && !HasSlot("trigger-label"))
        {
            LayoutStyleTable.Edit(Arena, root).AlignSelf = AlignSelf.Start;
            _caption = Part(ref ctx, root, ref d, "value", Caption, Key("value"));
            LayoutStyleTable.Edit(Arena, _caption).SetOverflow(OverflowMode.Hidden, OverflowMode.Hidden);
            if (Clearable)
            {
                _clear = IconAction(ref ctx, root, ref d, "clear", LucideX.Data, Clear, size: 14);
                Arena.GetLayoutSpec(_clear).FlexShrink = 0;
                Arena.AddEventListener(_clear, EventKind.Click, e => e.StopPropagation());
            }
            _chevron = MountIcon(ref ctx, root, ref d, "chevron", LucideChevronDown.Data);
        }
        Arena.AddEventListener(root, EventKind.Focus, e =>
        {
            OnFocus?.Invoke();
            if (OpenOnFocus && Entry == null) SetOpen(true);
        });
        Arena.AddEventListener(root, EventKind.Blur, e =>
        {
            if (ResetSearchTermOnBlur && !Open) ResetSearch();
            OnBlur?.Invoke();
        });
        Arena.AddEventListener(root, EventKind.KeyDown, e =>
        {
            if (Disabled || (VirtualKey)e.KeyCode is not (VirtualKey.Up or VirtualKey.Down)) return;
            Consume(e);
            SetOpen(true);
        });
    }

    protected override void DrawTrigger(ShadTheme t)
    {
        if (_chevron == null) return;
        Arena.SetText(RootNode, null);
        UpdateText(_caption, Caption);
        Style(_caption, s =>
        {
            s.FlexRow().AlignCenter().FlexGrow(1);
            s.Declaration.WhiteSpace = CssWhiteSpace.NoWrap;
            s.Declaration.TextOverflow = CssTextOverflow.Ellipsis;
        });
        _chevron.Color = t.MutedForeground;
        Style(RootNode, s =>
        {
            s.FlexRow().AlignCenter().Gap(6).Height(Size == Size.Sm ? t.Metrics.Heights.Sm : t.Metrics.Heights.Default)
                .Border(1, Invalid ? t.Destructive : t.Input).BorderRadius(t.ControlRadius).FontSize(t.LabelSize).Color(t.Foreground);
            s.Declaration.Padding = new EdgeInsets(0, this is NativeSelect ? 10 : 8, 0, 10);
            if (this is Combobox) s.Width(200);
            FocusRing(s, t, RootNode);
        });
        if (!_clear.IsNone)
        {
            Show(_clear, SelectedIndex >= 0 || SelectedIndices.Length != 0 || Search.Length > 0);
            SetControlState(_clear, SemanticsRole.Button, ClearLabel ?? Local("清空", "Clear"));
            Style(_clear, s => s.Width(18).Height(18).AlignCenter().JustifyCenter());
        }
    }

    private void ResetSearch()
    {
        if (Search.Length == 0) return;
        Search = "";
        SearchChanged?.Invoke("");
    }
    public void Clear()
    {
        if (Disabled || BeforeClear?.Invoke() == false) return;
        ResetSearch();
        if (ResetModelValueOnClear)
        {
            SelectedIndex = -1;
            SelectedIndices = [];
            if (Multiple) SelectionsChanged?.Invoke([]); else SelectionChanged?.Invoke(-1);
        }
        OnParametersUpdated();
        OnClear?.Invoke();
    }
    protected void Pick(int i)
    {
        if (Disabled || DisabledIndices.Contains(i) || !Match(i)) return;
        if (Parents.Contains(i))
        {
            var expand = !Expanded.Contains(i);
            Expanded = expand ? [..Expanded, i] : Expanded.Where(v => v != i).ToArray();
            OnParametersUpdated();
            ExpandedChanged?.Invoke(i, expand);
            return;
        }
        if (BeforeSelect?.Invoke(i) == false) return;
        if (Blocked(i)) { InvalidSelection?.Invoke(i); return; }
        if (ResetSearchTermOnSelect) ResetSearch();
        if (i < Links.Length && Links[i].Length > 0) Navigate?.Invoke(Links[i]);
        if (CheckableIndices.Contains(i))
        {
            var radio = i < RadioGroups.Length ? RadioGroups[i] : -1;
            var check = radio >= 0 || IndeterminateIndices.Contains(i) || !CheckedIndices.Contains(i);
            IndeterminateIndices = IndeterminateIndices.Where(c => c != i).ToArray();
            CheckedIndices = CheckedIndices.Where(c => c != i && (radio < 0 || c >= RadioGroups.Length || RadioGroups[c] != radio)).ToArray();
            if (check) CheckedIndices = [..CheckedIndices, i];
            CheckedChanged?.Invoke(i, check);
            ItemSelected?.Invoke(i);
            OnParametersUpdated();
            return;
        }
        if (Multiple)
        {
            if (SelectionBehavior == SelectionBehavior.Replace) SelectedIndices = [i];
            else if (SelectedIndices.Contains(i)) SelectedIndices = SelectedIndices.Where(index => index != i).ToArray();
            else if (SelectedIndices.Length < Max) SelectedIndices = [.. SelectedIndices, i];
            else { InvalidSelection?.Invoke(i); return; }
            OnParametersUpdated();
            if (KeepFocusOnValueChange && _query != null) Window?.Focus.Focus(_query.InputNode);
            SelectionsChanged?.Invoke(SelectedIndices);
            ItemSelected?.Invoke(i);
            return;
        }
        SelectedIndex = i;
        if (!Inline) Close();
        else if (KeepFocusOnValueChange && _query != null) Window?.Focus.Focus(_query.InputNode);
        OnParametersUpdated();
        SelectionChanged?.Invoke(i);
        ItemSelected?.Invoke(i);
    }

    private bool Match(int i)
    {
        for (var j = i; j < Parents.Length && Parents[j] >= 0; j = Parents[j])
        {
            if (Parents[j] >= j) throw new ArgumentException("Menu parents must precede their children.");
            if (!Expanded.Contains(Parents[j])) return false;
        }
        return !Searchable || IgnoreFilter ||
            (i < SearchTerms.Length && SearchTerms[i].Length != 0 ? SearchTerms[i] : Items[i])
                .Contains(Search.Trim(), StringComparison.OrdinalIgnoreCase);
    }
    private int Find(int start, int delta)
    {
        for (var count = 0; count < Items.Length; count++)
        {
            if (!Loop && (start + delta < 0 || start + delta >= Items.Length)) return -1;
            start = (start + delta + Items.Length) % Items.Length;
            if (!Blocked(start) && Match(start)) return start;
        }
        return -1;
    }

    private bool Blocked(int index) => Separators.Contains(index) || DisabledIndices.Contains(index)
        || (Multiple && SelectionBehavior == SelectionBehavior.Toggle && SelectedIndices.Length >= Max && !SelectedIndices.Contains(index));

    protected override void BuildPanel(ref ComponentMountContext ctx, NodeId panel, ref DisposableBag d)
    {
        _active = Find(Math.Max(0, SelectedIndex) - 1, 1);
        MountSlot("options", ref ctx, panel, ref d);
        bool Inside(NodeId node)
        {
            while (!node.IsNone && Arena.IsAlive(node))
            {
                if (node == panel) return true;
                node = Arena.GetTopology(node).Parent;
            }
            return false;
        }
        Arena.AddEventListener(panel, EventKind.Focus, e => { if (!Inside(e.RelatedTarget)) EntryFocus?.Invoke(); }, true);
        Arena.AddEventListener(panel, EventKind.Blur, e =>
        {
            if (Inside(e.RelatedTarget)) return;
            if (ResetSearchTermOnBlur) ResetSearch();
            Leave?.Invoke();
        }, true);
        if (Searchable)
        {
            _query = ctx.MountChild(new Input
            {
                Id = Key("query"), Value = Search, Placeholder = SearchPlaceholder ?? Local("搜索…", "Search…"),
                ValueChanged = query =>
                {
                    Search = query;
                    _active = Find(-1, 1);
                    Highlight?.Invoke(_active);
                    DrawPanel(Palette);
                    SearchChanged?.Invoke(query);
                },
                OnSubmit = () => { if (_active >= 0) Pick(_active); }
            }, panel, ref d);
        }
        var list = panel;
        if (Horizontal)
        {
            list = Child(ref ctx, panel, Key("list"));
            Style(list, s => s.FlexRow().AlignCenter().Gap(4));
            Scroll(list, true);
        }
        _rows = new NodeId[Items.Length];
        _branches = new LucideIcon?[Items.Length];
        _checks = new NodeId[Items.Length];
        _indicators = new LucideIcon?[Items.Length];
        _shortcuts = new NodeId[Items.Length];
        _contents = new NodeId[Items.Length];
        _groups = new NodeId[Items.Length];
        for (var i = 0; i < Items.Length; i++)
        {
            var index = i;
            if (Separators.Contains(i))
            {
                _rows[i] = Child(ref ctx, list, Key($"separator-{i}"));
                continue;
            }
            if (i < GroupLabels.Length && (GroupLabels[i].Length > 0 || HasSlot($"group-label-{i}")))
            {
                var key = GroupKeys.ElementAtOrDefault(i);
                _groups[i] = Part(ref ctx, list, ref d, $"group-label-{i}", GroupLabels[i],
                    Key(string.IsNullOrEmpty(key) ? $"group-{i}" : $"group-{key}"));
            }
            var row = _rows[i] = ActionNode(ref ctx, list, $"option-{i}", "", () => Pick(index));
            if (!MountSlot($"label-{i}", ref ctx, row, ref d))
            {
                var label = ctx.CreateText(row, Items[i], Key($"label-{i}"));
                Style(label, s => s.FlexGrow(1).FontSize(14));
            }
            if (this is not DropdownMenu || CheckableIndices.Contains(i))
            {
                var mark = _indicators[i] = MountIcon(ref ctx, row, ref d, $"check-{i}", LucideCheck.Data);
                _checks[i] = mark.RootNode;
            }
            if (Parents.Contains(i))
                _branches[i] = MountIcon(ref ctx, row, ref d, $"expand-{i}", LucideChevronRight.Data, 14);
            _shortcuts[i] = Part(ref ctx, row, ref d, $"shortcut-{i}",
                i < Shortcuts.Length && Shortcuts[i].Length > 0 ? Shortcuts[i] : null, Key($"shortcut-{i}"));
            _contents[i] = Part(ref ctx, Parents.Contains(i) ? list : row, ref d, $"content-{i}", null, Key($"content-{i}"));
            Arena.AddEventListener(row, EventKind.Click, e =>
            {
                if (!Disabled && Blocked(index) && !DisabledIndices.Contains(index)) InvalidSelection?.Invoke(index);
            }, true);
            Arena.AddEventListener(row, EventKind.PointerEnter, e =>
            {
                if (!HighlightOnHover || Blocked(index) || _active == index) return;
                _active = index;
                Highlight?.Invoke(index);
                DrawPanel(Palette);
            });
        }
        _empty = Part(ref ctx, panel, ref d, "empty", Local("没有匹配项", "No results"), Key("empty"));
        Arena.AddEventListener(panel, EventKind.KeyDown, e =>
        {
            var key = (VirtualKey)e.KeyCode;
            if (this is DropdownMenu && key is VirtualKey.Left or VirtualKey.Right)
            {
                var item = Array.IndexOf(_rows, e.Target);
                if (item < 0) item = _active;
                if (item >= 0 && key == VirtualKey.Right && Parents.Contains(item))
                {
                    Consume(e);
                    if (!Expanded.Contains(item)) Pick(item);
                    var child = Find(item, 1);
                    if (child >= 0 && Parents[child] == item) Window?.Focus.Focus(_rows[_active = child], FocusOrigin.Keyboard);
                }
                else if ((uint)item < Parents.Length && key == VirtualKey.Left && Parents[item] >= 0)
                {
                    Consume(e);
                    var parent = Parents[item];
                    if (Expanded.Contains(parent)) Pick(parent);
                    Window?.Focus.Focus(_rows[_active = parent], FocusOrigin.Keyboard);
                }
                else if (Ancestor<Menubar>() is { } bar)
                {
                    Consume(e);
                    bar.Switch(this, key == VirtualKey.Left ? -1 : 1);
                }
                return;
            }
            if (Horizontal ? key is not (VirtualKey.Left or VirtualKey.Right) : key is not (VirtualKey.Up or VirtualKey.Down)) return;
            Consume(e);
            var from = Array.IndexOf(_rows, e.Target);
            var next = Find(from < 0 ? _active : from, key is VirtualKey.Up or VirtualKey.Left ? -1 : 1);
            if (next < 0) return;
            _active = next;
            Highlight?.Invoke(next);
            if (_active >= 0 && !Searchable) Window?.Focus.Focus(_rows[_active], FocusOrigin.Keyboard);
            DrawPanel(Palette);
        }, true);
    }

    protected override void DrawPanel(ShadTheme t)
    {
        Style(Panel, s =>
        {
            s.FlexColumn().Padding(4).Color(t.PopoverForeground).FontSize(14).Background(t.Popover).BorderRadius(t.Radius);
            if (!Inline) FillPanel(s);
            if (!Inline) s.Border(1, t.Border).BoxShadow(new BoxShadowLayer(0, 3, 7, 0, new ColorRgba(0, 0, 0, 28)));
        });
        Scroll(Panel);
        if (_query != null && _query.Value != Search)
        {
            _query.Value = Search;
            _query.OnParametersUpdated();
            _active = Find(-1, 1);
        }
        var any = false;
        for (var i = 0; i < _rows.Length; i++)
        {
            var match = Match(i);
            Show(_rows[i], match);
            if (Separators.Contains(i))
            {
                Style(_rows[i], s => s.Height(1).Margin(4, 0).Background(t.Border));
                continue;
            }
            any |= match;
            var checkedItem = CheckableIndices.Contains(i);
            var selected = checkedItem ? CheckedIndices.Contains(i) : Multiple ? SelectedIndices.Contains(i) : i == SelectedIndex;
            if (!_groups[i].IsNone)
            {
                var groupVisible = match;
                for (var j = i + 1; j < _rows.Length && _groups[j].IsNone && !groupVisible; j++) groupVisible |= Match(j);
                Show(_groups[i], groupVisible);
                Style(_groups[i], s =>
                {
                    s.FlexRow().AlignCenter().Padding(0, 6).Height(24).Color(t.MutedForeground).FontSize(12).FontWeight(500);
                    if (Dividers.Contains(i)) { s.BorderColor(t.Border); s.Declaration.Border = new EdgeInsets(1, 0, 0, 0); }
                });
            }
            if (_branches[i] is { } arrow)
            {
                var expanded = Expanded.Contains(i);
                arrow.Icon = expanded ? LucideChevronDown.Data : LucideChevronRight.Data;
                if (!_contents[i].IsNone) Show(_contents[i], match && expanded);
            }
            var mixed = checkedItem && IndeterminateIndices.Contains(i);
            if (_indicators[i] is { } mark) mark.Icon = mixed ? LucideMinus.Data : LucideCheck.Data;
            var showCheck = (selected || mixed) && !_checks[i].IsNone;
            if (!_checks[i].IsNone) Show(_checks[i], showCheck);
            if (!_shortcuts[i].IsNone)
            {
                Show(_shortcuts[i], !showCheck);
                UpdateText(_shortcuts[i], Shortcuts.ElementAtOrDefault(i));
                TextStyle(_shortcuts[i], t.MutedForeground, 12);
            }
            SetControlState(_rows[i], checkedItem ? SemanticsRole.CheckBox : SemanticsRole.Button, Items[i], mixed ? null : selected, mixed ? Local("部分选中", "Mixed") : null);
            Arena.SetStateFlag(_rows[i], ElementStateFlags.Disabled, Disabled || Blocked(i) || !match);
            Style(_rows[i], s => s.FlexRow().Gap(8).AlignCenter().Padding(0, 6).Height(28)
                .Color(DestructiveIndices.Contains(i) ? t.Destructive : t.PopoverForeground)
                .BorderRadius(t.ControlRadius * 0.75f).Opacity(Blocked(i) ? 0.5f : 1)
                .Background(_active == i || ActiveIndices.Contains(i) || Focused(_rows[i]) ? t.Accent : default));
        }
        Show(_empty, !any);
        TextStyle(_empty, t.MutedForeground, 13);
    }
}

public sealed class Combobox : Select
{
    public Combobox() { Width = 200; ResetSearchTermOnSelect = true; }
    protected override bool Searchable => true;
}

public sealed class Command : Select
{
    protected override bool Inline => Trigger.Length == 0 && !HasSlot("trigger");
    protected override bool Searchable => true;
    protected override string Caption => Trigger.Length > 0 ? Trigger : Local("搜索命令…", "Search commands…");
    public Command() => Width = 380;
}

public sealed class NativeSelect : Select
{
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        base.Compose(ref ctx, root, ref d);
        Arena.AddEventListener(root, EventKind.TextInput, e =>
        {
            if (Disabled || string.IsNullOrEmpty(e.Text)) return;
            for (var j = 1; j <= Items.Length; j++)
            {
                var i = (SelectedIndex + j) % Items.Length;
                if (!DisabledIndices.Contains(i) && Items[i].StartsWith(e.Text, StringComparison.OrdinalIgnoreCase))
                {
                    Pick(i);
                    Consume(e);
                    return;
                }
            }
        });
    }
}

public class DropdownMenu : Select
{
    public DropdownMenu() { Width = 128; }
    protected override OverlayPlacement Placement => Side == Side.Bottom ? OverlayPlacement.Bottom : base.Placement;
    protected override string Caption => Trigger.Length > 0 ? Trigger : Local("操作", "Actions");
}

public sealed class ContextMenu : DropdownMenu
{
    protected override bool ContextOnly => true;
}

public class Menu : ShadChoiceGroup
{
    private LucideIcon?[] _arrows = [];
    private NodeId[] _labels = [];
    public int[] Parents { get; set; } = [];
    public int[] Expanded { get; set; } = [];
    public Action<int[]>? ExpandedChanged { get; set; }
    public string[] Links { get; set; } = [];
    public Action<string>? Navigate { get; set; }
    public Action<int>? ItemSelected { get; set; }
    public bool UnmountOnHide { get; set; } = true;
    public bool ViewportContent { get; set; } = true;
    public string[] Tooltips { get; set; } = [];
    private readonly List<(int Index, ConditionalSlot Slot)> _contents = [];
    protected virtual bool AllowClick => true;
    protected virtual bool Collapsed => false;
    protected virtual bool Indicate => false;
    public Menu() => Vertical = true;

    private int Parent(int index) => index >= 0 && index < Parents.Length ? Parents[index] : -1;
    private bool Visible(int index)
    {
        while (Parent(index) >= 0)
        {
            if (Parent(index) >= index) throw new ArgumentException("A parent must precede its children.");
            index = Parent(index);
            if (!Expanded.Contains(index) || Collapsed) return false;
        }
        return true;
    }
    protected override bool IsDisabled(NodeId node) => base.IsDisabled(node) || !Visible(Array.IndexOf(Options, node));

    protected override void Select(int index)
    {
        if (!AllowClick) return;
        if (!Parents.Contains(index))
        {
            base.Select(index);
            ItemSelected?.Invoke(index);
            if (index < Links.Length && Links[index].Length > 0) Navigate?.Invoke(Links[index]);
            return;
        }
        Expanded = Expanded.Contains(index) ? Expanded.Where(i => i != index).ToArray() : [.. Expanded, index];
        OnParametersUpdated();
        ExpandedChanged?.Invoke(Expanded);
    }
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        MountSlot("header", ref ctx, root, ref d);
        base.Compose(ref ctx, root, ref d);
        _contents.Clear();
        _arrows = new LucideIcon?[Options.Length];
        _labels = new NodeId[Options.Length];
        for (var i = 0; i < Options.Length; i++)
        {
            var row = Options[i];
            MountSlot($"icon-{i}", ref ctx, row, ref d);
            _labels[i] = Part(ref ctx, row, ref d, $"label-{i}", Items[i], Key($"label-{i}"));
            MountSlot($"badge-{i}", ref ctx, row, ref d);
            MountSlot($"action-{i}", ref ctx, row, ref d);
            if (Parents.Contains(i)) _arrows[i] = MountIcon(ref ctx, row, ref d, $"expand-{i}", LucideChevronRight.Data, 15);
            if (i < Tooltips.Length && Tooltips[i].Length > 0 || HasSlot($"tooltip-{i}"))
            {
                var tip = new Tooltip { AnchorNode = row, Content = Tooltips.ElementAtOrDefault(i), Side = Side.Right };
                if (HasSlot($"tooltip-{i}")) { tip.SetSlot("content", GetSlot($"tooltip-{i}")); tip.Width = 180; }
                ctx.MountChild(tip, root, ref d);
                Arena.AddEventListener(row, EventKind.PointerEnter, _ => tip.SetOpen(true));
                Arena.AddEventListener(row, EventKind.PointerLeave, _ => tip.Close());
                Arena.AddEventListener(row, EventKind.Focus, _ => tip.SetOpen(true));
                Arena.AddEventListener(row, EventKind.Blur, _ => tip.Close());
            }
            if (HasSlot($"content-{i}"))
            {
                var host = Child(ref ctx, ViewportContent ? root : ListNode, Key($"content-{i}"));
                if (!ViewportContent && i + 1 < Options.Length) Arena.MoveBefore(ListNode, host, Options[i + 1]);
                _contents.Add((i, Branch(host, ref d)));
            }
        }
        if (HasSlot("content")) _contents.Add((-1, Branch(Child(ref ctx, root, Key("content")), ref d)));
        MountSlot("footer", ref ctx, root, ref d);
    }
    protected override void UpdateChoices(ShadTheme t)
    {
        Region(RootNode, t);
        Style(ListNode, s => (Vertical ? s.FlexColumn() : s.FlexRow().AlignCenter()).Gap(4));
        foreach (var (index, content) in _contents)
        {
            var active = !Collapsed && (index == -1 ? this is Sidebar || SelectedIndex >= 0 && !HasSlot($"content-{SelectedIndex}")
                : Parents.Contains(index) ? Expanded.Contains(index) : SelectedIndex == index);
            content.Update(active || !UnmountOnHide, GetSlot(index == -1 ? "content" : $"content-{index}"));
            Region(content.Parent, t);
            Show(content.Parent, active);
        }
        for (var i = 0; i < Items.Length; i++)
        {
            var row = Options[i];
            var visible = Visible(i);
            Show(row, visible);
            if (!visible) continue;
            var active = SelectedIndex == i;
            UpdateText(_labels[i], Collapsed ? System.Globalization.StringInfo.GetNextTextElement(Items[i]) : Items[i]);
            if (_arrows[i] is { } arrow)
            {
                Show(arrow.RootNode, !Collapsed);
                arrow.Icon = Expanded.Contains(i) ? LucideChevronDown.Data : LucideChevronRight.Data;
                Style(_labels[i], s => s.FlexRow().AlignCenter().FlexGrow(Vertical ? 1 : 0));
            }
            SetControlState(row, SemanticsRole.Button, Items[i]);
            Style(row, s =>
            {
                s.FlexRow().AlignCenter().Gap(6).Height(t.Metrics.Heights.Default).Padding(0, 10).FontSize(t.LabelSize)
                    .BorderRadius(t.ControlRadius).Background(active || Hovered(row) ? t.Accent : default)
                    .Color(active ? t.Primary : t.Foreground).FontWeight(active ? 600 : 400);
                if (Parent(i) >= 0 && Vertical) s.Declaration.Margin = new EdgeInsets(0, 0, 0, 16);
                if (Indicate && active)
                {
                    s.Declaration.Border = new EdgeInsets(0, 0, 2, 0);
                    s.BorderColor(t.Primary);
                }
                FocusRing(s, t, row);
            });
        }
    }
}

public sealed class NavigationMenu : Menu
{
    public NavigationMenu() => Vertical = false;
    public bool Indicator { get; set; } = true;
    public bool DisableClickTrigger { get; set; }
    public bool DisableHoverTrigger { get; set; }
    public bool DisablePointerLeaveClose { get; set; }
    public int DelayDuration { get; set; } = 180;
    public int SkipDelayDuration { get; set; } = 300;
    protected override bool Indicate => Indicator;
    protected override bool AllowClick => !DisableClickTrigger;
    private int _next = -1;
    private double _wait, _grace;

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        base.Compose(ref ctx, root, ref d);
        for (var i = 0; i < Options.Length; i++)
        {
            var index = i;
            Arena.AddEventListener(Options[i], EventKind.PointerEnter, e =>
            {
                if (DisableHoverTrigger || IsDisabled(Options[index])) return;
                _next = index;
                _wait = _grace > 0 ? 0 : DelayDuration;
            });
        }
        Arena.AddEventListener(root, EventKind.PointerLeave, e =>
        {
            _next = -1;
            if (DisablePointerLeaveClose || DisableHoverTrigger) return;
            _grace = SkipDelayDuration;
            if (Expanded.Length > 0) { Expanded = []; ExpandedChanged?.Invoke(Expanded); }
            if (SelectedIndex >= 0 && HasSlot($"content-{SelectedIndex}")) SelectedIndex = -1;
            OnParametersUpdated();
        });
    }
    protected override void OnMounted()
    {
        base.OnMounted();
        WatchFrames(ms =>
        {
            _grace -= ms;
            if (_next < 0 || (_wait -= ms) > 0) return;
            var i = _next;
            _next = -1;
            if (Parents.Contains(i))
            {
                if (!Expanded.Contains(i))
                {
                    Expanded = [..Expanded, i];
                    ExpandedChanged?.Invoke(Expanded);
                    OnParametersUpdated();
                }
            }
            else if (HasSlot($"content-{i}")) { SelectedIndex = i; OnParametersUpdated(); SelectionChanged?.Invoke(i); }
        }, () => _next >= 0 || _grace > 0);
    }
}

public sealed class Sidebar : Menu
{
    public bool Open { get; set; } = true;
    public Action<bool>? OpenChanged { get; set; }
    public bool Collapsible { get; set; } = true;
    public bool Rail { get; set; } = true;
    public bool Right { get; set; }
    public bool Floating { get; set; }
    public bool Inset { get; set; }
    public float Width { get; set; } = 220;
    protected override bool Collapsed => Collapsible && !Open;
    private NodeId _toggle;
    private LucideIcon _toggleIcon = null!;
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        _toggle = ActionNode(ref ctx, root, "toggle", "", () =>
        {
            Open = !Open;
            OnParametersUpdated();
            OpenChanged?.Invoke(Open);
        });
        _toggleIcon = MountIcon(ref ctx, _toggle, ref d, "toggle-icon", LucideChevronLeft.Data);
        base.Compose(ref ctx, root, ref d);
    }
    protected override void UpdateChoices(ShadTheme t)
    {
        base.UpdateChoices(t);
        Style(RootNode, s =>
        {
            s.FlexColumn().Width(Collapsed ? 52 : Width).Gap(6).Padding(6).Background(t.Sidebar).Color(t.SidebarForeground);
            if (Floating) s.Border(1, t.SidebarBorder).BorderRadius(t.Radius).BoxShadow(Shadow);
            if (Inset) s.Margin(8, 8).BorderRadius(t.Radius).Background(t.Card).BoxShadow(Shadow);
            if (Right) s.Declaration.AlignItems = 3;
        });
        LayoutStyleTable.Edit(Arena, RootNode).AlignSelf = Right ? AlignSelf.End : AlignSelf.Start;
        Show(_toggle, Rail && Collapsible);
        _toggleIcon.Icon = Open != Right ? LucideChevronLeft.Data : LucideChevronRight.Data;
        ActionStyle(_toggle, name: Local("切换侧栏", "Toggle sidebar"));
    }
}

public sealed class Menubar : Container
{
    public bool Loop { get; set; } = true;
    private DropdownMenu[] Menus() => Arena.MountedComponents.OfType<DropdownMenu>()
        .Where(m => !m.Disabled && !m.RootNode.IsNone && Arena.GetTopology(m.RootNode).Parent == RootNode).ToArray();
    internal void Switch(Select current, int step)
    {
        var menus = Menus();
        var index = Array.FindIndex(menus, m => m == current);
        if (index < 0 || menus.Length < 2) return;
        var next = index + step;
        if (!Loop && (uint)next >= menus.Length) return;
        var target = menus[(next + menus.Length) % menus.Length];
        current.Close();
        Window?.Focus.Focus(target.RootNode, FocusOrigin.Keyboard);
        target.SetOpen(true);
    }
    protected override void OnMounted()
    {
        base.OnMounted();
        foreach (var menu in Menus())
            Arena.AddEventListener(menu.RootNode, EventKind.PointerEnter, e =>
            {
                var active = Menus().FirstOrDefault(m => m.Open);
                if (active == null || active == menu) return;
                active.Close();
                menu.SetOpen(true);
            });
    }
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        base.Compose(ref ctx, root, ref d);
        Arena.AddEventListener(root, EventKind.KeyDown, e =>
        {
            if (Window == null || (VirtualKey)e.KeyCode is not (VirtualKey.Left or VirtualKey.Right)) return;
            var items = Window.Focus.GetTabOrder(root);
            if (items.Length == 0) return;
            var next = Array.IndexOf(items, Window.Focus.FocusedNode) + ((VirtualKey)e.KeyCode == VirtualKey.Left ? -1 : 1);
            if (!Loop && (next < 0 || next >= items.Length)) return;
            Window.Focus.Focus(items[(next + items.Length) % items.Length], FocusOrigin.Keyboard);
            e.PreventDefault();
        });
    }
    protected override void Update(ShadTheme t) =>
        Style(RootNode, s => s.FlexRow().Gap(3).AlignCenter().Border(1, t.Border).Padding(3).BorderRadius(t.ControlRadius));
}
