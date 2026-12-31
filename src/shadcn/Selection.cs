using WowUI.Core;

namespace shadcn;

public abstract class ShadChoiceGroup : ShadControl
{
    public string[] Items { get; set; } = [];
    public int SelectedIndex { get; set; }
    public int[] DisabledIndices { get; set; } = [];
    public bool Vertical { get; set; }
    public bool Loop { get; set; } = true;
    public bool ManualActivation { get; set; }
    public bool RovingFocus { get; set; } = true;
    public Action<int>? SelectionChanged { get; set; }

    protected override ElementTag Tag => ElementTag.Div;
    protected NodeId ListNode { get; private set; }
    protected NodeId[] Options { get; private set; } = [];

    protected override bool IsDisabled(NodeId node) =>
        Disabled || (DisabledIndices.Length > 0 && DisabledIndices.Contains(Array.IndexOf(Options, node)));

    private int NextEnabled(int start, int step)
    {
        for (var n = 0; n < Options.Length; n++)
        {
            if (!Loop && (start + step < 0 || start + step >= Options.Length)) return -1;
            start = (start + step + Options.Length) % Options.Length;
            if (!IsDisabled(Options[start])) return start;
        }
        return -1;
    }

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables)
    {
        ListNode = Child(ref ctx, root, "shad-options");
        Options = new NodeId[Items.Length];
        for (var i = 0; i < Items.Length; i++)
        {
            var index = i;
            var item = Options[i] = Child(ref ctx, ListNode, $"{Id ?? GetType().Name}-{i}", ElementTag.Button);
            Activate(item, () => Select(index));
            Arena.AddEventListener(item, EventKind.KeyDown, e =>
            {
                if (IsDisabled(item)) return;
                var target = (VirtualKey)e.KeyCode switch
                {
                    VirtualKey.Right or VirtualKey.Down => NextEnabled(index, 1),
                    VirtualKey.Left or VirtualKey.Up => NextEnabled(index, -1),
                    VirtualKey.Home => NextEnabled(-1, 1),
                    VirtualKey.End => NextEnabled(Options.Length, -1),
                    _ => -1
                };
                if (target < 0) return;
                Consume(e);
                Window?.Focus.Focus(Options[target], FocusOrigin.Keyboard);
                if (!ManualActivation) Select(target);
            });
        }
    }

    protected virtual void Select(int index)
    {
        if (index == SelectedIndex) return;
        SelectedIndex = index;
        OnParametersUpdated();
        SelectionChanged?.Invoke(index);
    }

    protected sealed override void Update(ShadTheme theme)
    {
        if (Items.Length != Options.Length) throw new InvalidOperationException("Rebuild the group to change its item count.");
        if (SelectedIndex < -1 || SelectedIndex >= Options.Length) throw new ArgumentOutOfRangeException(nameof(SelectedIndex));
        var tabbable = SelectedIndex < 0 || DisabledIndices.Contains(SelectedIndex) ? NextEnabled(-1, 1) : SelectedIndex;
        for (var i = 0; i < Options.Length; i++)
        {
            Arena.SetTabIndex(Options[i], !RovingFocus || i == tabbable ? 0 : -1);
            Arena.SetStateFlag(Options[i], ElementStateFlags.Selected, i == SelectedIndex);
        }
        UpdateChoices(theme);
    }

    protected abstract void UpdateChoices(ShadTheme theme);
}

public sealed class Tabs : ShadChoiceGroup
{
    public bool UnmountOnHide { get; set; } = true;
    public int[] ForceMount { get; set; } = [];
    public bool Stretch { get; set; }
    private readonly List<ConditionalSlot> _panels = [];

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables)
    {
        base.Compose(ref ctx, root, ref disposables);
        for (var i = 0; i < Options.Length; i++)
            MountSlot($"label-{i}", ref ctx, Options[i], ref disposables);
        _panels.Clear();
        for (var i = 0; i < Items.Length; i++)
            _panels.Add(Branch(Child(ref ctx, root, Key($"panel-{i}")), ref disposables));
    }

    protected override void UpdateChoices(ShadTheme t)
    {
        var height = t.Metrics.TabHeight;
        var padding = t.Editorial || t.Style == ShadStyle.Luma ? 4 : 3;
        var radius = Math.Min(height / 2, t.Radius * t.Metrics.TabRadius);
        WowUI.Layout.LayoutStyleTable.Edit(Arena, ListNode).AlignSelf = Stretch ? WowUI.Layout.AlignSelf.Stretch : WowUI.Layout.AlignSelf.Start;
        Style(RootNode, s => (Vertical ? s.FlexRow() : s.FlexColumn()).Gap(8));
        Style(ListNode, s =>
        {
            if (Vertical) s.FlexColumn();
            else s.FlexRow().AlignCenter().Height(height);
            s.Gap(3).Padding(padding).Background(t.Muted).BorderRadius(radius);
        });
        SemanticsTree.SetSemantics(Arena, ListNode, new SemanticsOverride(SemanticsRole.Tab, AriaLabel));
        for (var i = 0; i < Options.Length; i++)
        {
            var item = Options[i];
            var selected = i == SelectedIndex;
            if (!HasSlot($"label-{i}")) Arena.SetText(item, t.Caption(Items[i]));
            SetControlState(item, SemanticsRole.TabItem, Items[i], selected);
            Style(item, s =>
            {
                s.FlexRow().AlignCenter().JustifyCenter().FlexGrow(Vertical || !Stretch ? 0 : 1).Height(height - padding * 2).Padding(0, 6)
                    .BorderRadius(Math.Max(0, radius - 2)).FontSize(t.LabelSize).FontWeight(t.LabelWeight)
                    .Color(selected || Hovered(item) ? t.Foreground : t.MutedForeground);
                if (selected) s.Background(t.Card).BoxShadow(Shadow);
                FocusRing(s, t, item);
            });
        }
        for (var i = 0; i < _panels.Count; i++)
        {
            var panel = _panels[i];
            var selected = SelectedIndex == i;
            panel.Update(selected || !UnmountOnHide || ForceMount.Contains(i), GetSlot($"panel-{i}"));
            Region(panel.Parent, t);
            Show(panel.Parent, selected);
        }
    }
}

public sealed class RadioGroup : ShadChoiceGroup
{
    public RadioGroup() => Vertical = true;
    public bool Buttons { get; set; }
    public Action<int>? ItemSelected { get; set; }
    protected override void Select(int index)
    {
        base.Select(index);
        ItemSelected?.Invoke(index);
    }
    private NodeId[] _circles = [], _labels = [];
    private ConditionalSlot?[] _indicators = [];

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables)
    {
        base.Compose(ref ctx, root, ref disposables);
        _circles = new NodeId[Options.Length];
        _labels = new NodeId[Options.Length];
        _indicators = new ConditionalSlot?[Options.Length];
        for (var i = 0; i < Options.Length; i++)
        {
            if (!Buttons)
            {
                _circles[i] = Child(ref ctx, Options[i], "shad-radio-indicator");
                if (HasSlot($"indicator-{i}") || HasSlot("indicator"))
                    _indicators[i] = Branch(_circles[i], ref disposables);
            }
            _labels[i] = Part(ref ctx, Options[i], ref disposables, $"label-{i}", Items[i], "shad-radio-label");
        }
    }

    protected override void UpdateChoices(ShadTheme t)
    {
        Style(RootNode, s => s.FlexColumn());
        Style(ListNode, s => (Vertical ? s.FlexColumn() : s.FlexRow().AlignCenter())
            .Gap(Buttons ? 4 : t.Style is ShadStyle.Nova or ShadStyle.Lyra ? 8 : 12));
        SemanticsTree.SetSemantics(Arena, ListNode, new SemanticsOverride(SemanticsRole.Group, AriaLabel));
        for (var i = 0; i < Options.Length; i++)
        {
            var item = Options[i];
            var selected = i == SelectedIndex;
            SetControlState(item, SemanticsRole.RadioButton, Items[i], selected);
            UpdateText(_labels[i], t.Caption(Items[i]));
            if (Buttons)
            {
                Style(item, s =>
                {
                    s.FlexRow().AlignCenter().JustifyCenter().Padding(0, t.Metrics.Padding.Default)
                        .Height(t.Metrics.Heights.Default).BorderRadius(t.ControlRadius).Border(1, t.Input)
                        .FontSize(t.LabelSize).FontWeight(t.LabelWeight)
                        .Background(selected || Hovered(item) ? t.Accent : default)
                        .Color(selected ? t.AccentForeground : t.Foreground);
                    FocusRing(s, t, item);
                });
                continue;
            }
            Style(item, s => s.FlexRow().AlignCenter().Height(22).Gap(8).Color(t.Foreground)
                .FontSize(t.LabelSize).FontWeight(t.LabelWeight).Opacity(IsDisabled(item) ? 0.5f : 1f));
            _indicators[i]?.Update(selected, GetSlot($"indicator-{i}") ?? GetSlot("indicator"));
            Style(_circles[i], s =>
            {
                var size = t.Editorial ? 18 : 16;
                s.Width(size).Height(size).BorderRadius(size / 2).AlignCenter().JustifyCenter().Color(t.Primary)
                    .Background(selected ? t.PrimaryForeground : t.Filled ? t.TintInput(0.9f) : default)
                    .Border(selected && _indicators[i] == null ? (size - 8) / 2 : 1, selected ? t.Primary : Hovered(item) ? t.Ring : t.Input);
                if (!IsDisabled(item)) FocusRing(s, t, item);
            });
        }
    }
}

public sealed class Collapsible : ShadControl
{
    public string Title { get; set; } = "";
    public PartAttributes ContentAttributes { get; } = new();
    public Action<WowUI.Controls.InlineStyleBuilder>? ContentStyle { get; set; }
    protected override void CustomizePart(NodeId node, WowUI.Controls.InlineStyleBuilder style)
    {
        if (_content?.Parent == node) { ContentStyle?.Invoke(style); ContentAttributes.Customize(style); }
    }
    public bool UnmountOnHide { get; set; } = true;
    public string? Content { get; set; }
    public bool Open { get; set; }
    public Action<bool>? OpenChanged { get; set; }

    protected override ElementTag Tag => ElementTag.Div;
    private NodeId _trigger, _text;
    private LucideIcon? _mark;
    private ConditionalSlot _content = null!;

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables)
    {
        _trigger = Child(ref ctx, root, $"{Id ?? GetType().Name}-trigger", ElementTag.Button);
        if (!MountSlot("trigger", ref ctx, _trigger, ref disposables))
        {
            _text = ctx.CreateText(_trigger, Title);
            _mark = MountIcon(ref ctx, _trigger, ref disposables, "mark", LucidePlus.Data);
        }
        _content = new ConditionalSlot(Arena, Child(ref ctx, root, ContentAttributes.Id ?? Key("content-root")));
        ContentAttributes.Attach(Arena, _content.Parent, ref disposables);
        disposables.Add(_content);
        Activate(_trigger, () =>
        {
            Open = !Open;
            OnParametersUpdated();
            OpenChanged?.Invoke(Open);
        });
    }

    protected override void Update(ShadTheme t)
    {
        SetControlState(_trigger, SemanticsRole.Button, AriaLabel ?? Title, value: Open ? "expanded" : "collapsed");
        if (_mark != null)
        {
            Arena.SetText(_text, t.Caption(Title));
            _mark.Icon = Open ? LucideMinus.Data : LucidePlus.Data;
            _mark.Color = t.MutedForeground;
            Style(_text, s => s.FlexGrow(1));
        }
        Style(RootNode, s => s.FlexColumn().Gap(12));
        Style(_trigger, s =>
        {
            s.FlexRow().AlignCenter().Height(t.Metrics.Heights.Default).Gap(8).BorderRadius(t.ControlRadius)
                .FontSize(t.LabelSize).FontWeight(t.LabelWeight).Color(t.Foreground);
            if (Hovered(_trigger)) s.Background(t.Accent);
            FocusRing(s, t, _trigger);
        });
        var mount = Open || !UnmountOnHide;
        Region(_content.Parent, t);
        Show(_content.Parent, Open);
        var slot = GetSlot("content") ?? DefaultSlot;
        if (slot == null && Content != null)
        {
            _content.Update(mount, PlainContent);
            if (Open) UpdateText(_content.FirstLiveNode, Content);
        }
        else _content.Update(mount, slot);
    }

    private void PlainContent(ref ComponentMountContext ctx, NodeId parent, NodeId before, ref DisposableBag disposables)
    {
        ctx.CreateTextBefore(parent, before, Content, "shad-collapsible-content");
    }
}
