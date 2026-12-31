using WowUI.Controls;
using WowUI.Core;
using WowUI.Layout;
using WowUI.Style;

namespace shadcn;

/// <summary>Attributes for a named native element. Bind once per element, including each portal reopening.</summary>
public sealed class PartAttributes
{
    public string? Id { get; set; }
    public string? ClassName { get; set; }
    public int? TabIndex { get; set; }
    public LayoutDirection? Direction { get; set; }
    public string? Label { get; set; }
    public string? HelpText { get; set; }
    public SemanticsRole? Role { get; set; }
    public bool HiddenFromAccessibility { get; set; }
    public bool Inert { get; set; }
    public Action<InlineStyleBuilder>? Style { get; set; }
    public Action<NodeArena, NodeId>? Mounted { get; set; }
    public Action? Unmounted { get; set; }
    private readonly List<(EventKind Kind, Action<RoutedEvent> Handler, bool Capture)> _events = [];
    public void On(EventKind kind, Action<RoutedEvent> handler, bool capture = false) => _events.Add((kind, handler, capture));
    internal void Attach(NodeArena arena, NodeId node, ref DisposableBag bag)
    {
        foreach (var name in (ClassName ?? "").Split(' ', StringSplitOptions.RemoveEmptyEntries))
            arena.ToggleClass(node, CssAtomRegistry.Intern(name), true);
        foreach (var (kind, handler, capture) in _events) arena.AddEventListener(node, kind, handler, capture);
        Apply(arena, node);
        if (Unmounted != null) bag.Add(new ActionDisposable(Unmounted));
        Mounted?.Invoke(arena, node);
    }
    internal void Apply(NodeArena arena, NodeId node)
    {
        if (TabIndex.HasValue) arena.SetTabIndex(node, TabIndex);
        if (Inert) arena.SetBoundaries(node, arena.GetBoundaries(node) | NodeBoundaryFlags.IgnoreHitTest);
        if (Label == null && HelpText == null && Role == null && !HiddenFromAccessibility) return;
        SemanticsTree.TryGetOverride(arena, node, out var a);
        SemanticsTree.SetSemantics(arena, node, a with { Role = Role ?? a.Role, Name = Label ?? a.Name,
            HelpText = HelpText ?? a.HelpText, IsHidden = HiddenFromAccessibility });
    }
    internal void Customize(InlineStyleBuilder style)
    {
        if (Direction.HasValue) style.Direction(Direction.Value);
        Style?.Invoke(style);
    }
}

public abstract partial class ShadComponent
{
    protected T? Ancestor<T>() where T : ShadComponent
    {
        if (RootNode.IsNone) return null;
        var node = Arena.GetTopology(RootNode).Parent;
        while (!node.IsNone)
        {
            foreach (var component in Arena.MountedComponents)
                if (component is T match && match.RootNode == node) return match;
            node = Arena.GetTopology(node).Parent;
        }
        return null;
    }
    internal ConfigProvider? Provider { get; set; }
    protected ShadTheme Palette => Theme ?? WindowTheme;
    protected string Key(string part) => $"{Id ?? GetType().Name}-{part}";
    protected void FocusControl(string id)
    {
        if (Window == null) return;
        foreach (var child in Arena.MountedComponents.OfType<ShadComponent>())
        {
            if (child.Id != id || child.RootNode.IsNone) continue;
            var target = child.EventTarget;
            if (!Window.Focus.Focus(target, FocusOrigin.PointerInput)) return;
            if (child is ShadCheckable) Arena.DispatchEvent(target, EventKind.Click);
            return;
        }
    }
    protected string Local(string zh, string en, string? key = null) => Provider?.Resolve(key ?? TranslationKey(en), en) ??
        ((Locale ?? Provider?.Locale)?.StartsWith("en", StringComparison.OrdinalIgnoreCase) == true ? en : zh);

    private string TranslationKey(string en) => en switch
    {
        "Next month" => "calendarNext", "Previous month" => "calendarPrev", "Calendar" => "calendarLabel",
        "Previous year" => "monthPickerPrev", "Next year" => "monthPickerNext",
        "Increase" => "numberFieldIncrement", "Decrease" => "numberFieldDecrement",
        "Next page" => "paginationNext", "Previous page" => "paginationPrev",
        "First page" => "paginationFirst", "Last page" => "paginationLast", "Page size" => "itemsPerPage",
        "Choose file" => "chooseFiles", "Clear" => this is Select ? "clearSelection" : "clearInput",
        "Notification" => "toastLabel", "Scroll to bottom" => "scrollEnd", "Pick a date" => "pickDate",
        "Next" when this is Questionnaire => "nextQuestion", "Back" when this is Questionnaire => "previousQuestion",
        "Previous" when this is Carousel => "carouselPrev", "Next" when this is Carousel => "carouselNext",
        "Rotate clockwise" => "rotateRight", "Please answer this question" => "answerRequired",
        _ => string.Concat(en.TrimEnd('…', '.').Split(' ', StringSplitOptions.RemoveEmptyEntries)
            .Select((word,i) => (i == 0 ? char.ToLowerInvariant(word[0]) : char.ToUpperInvariant(word[0])) + word[1..]))
    };

    protected void Show(NodeId node, bool visible)
    {
        ref var spec = ref LayoutStyleTable.Edit(Arena, node);
        var display = visible ? LayoutDisplayMode.Flex : LayoutDisplayMode.None;
        if (spec.Display == display) return;
        spec.Display = display;
        Arena.MarkDirty(node, DirtyFlags.Layout | DirtyFlags.Paint);
    }

    protected void Scroll(NodeId node, bool horizontal = false)
    {
        ref var spec = ref LayoutStyleTable.Edit(Arena, node);
        spec.SetOverflow(horizontal ? OverflowMode.Scroll : OverflowMode.Hidden, OverflowMode.Scroll);
    }

    protected void Region(NodeId node, ShadTheme t, float gap = 8) =>
        Style(node, s => s.FlexColumn().Gap(gap).FontSize(t.Metrics.Text).Color(t.Foreground));

    protected void TextStyle(NodeId node, ColorRgba foreground, float size, int weight = 400)
    {
        if (!node.IsNone) Style(node, s => s.FontSize(size).FontWeight(weight).Color(foreground));
    }

    protected void WatchFrames(Action<double> tick, Func<bool>? active = null)
    {
        if (Window != null) AddDisposable(Window.RegisterFrameDriver(ms =>
        {
            if (active == null || active()) tick(ms);
        }, active));
    }

    protected ConditionalSlot Branch(NodeId parent, ref DisposableBag disposables)
    {
        var branch = new ConditionalSlot(Arena, parent);
        disposables.Add(branch);
        return branch;
    }
}

public abstract partial class ShadControl
{
    protected void CheckBoxStyle(NodeId box, NodeId trigger, ShadTheme theme, bool selected)
    {
        var size = theme.Editorial ? 18 : 16;
        Style(box, s =>
        {
            s.Width(size).Height(size).FlexRow().AlignCenter().JustifyCenter().BorderRadius(theme.Metrics.CheckRadius)
                .Border(1, selected ? theme.Primary : Hovered(trigger) ? theme.Ring : theme.Input)
                .Background(selected ? theme.Primary : theme.TintInput(theme.Filled ? 0.9f : theme.IsDark ? 0.3f : 0))
                .Color(theme.PrimaryForeground).FontWeight(700).FontSize(12);
            if (!IsDisabled(trigger)) FocusRing(s, theme, trigger);
        });
    }

    protected NodeId ActionNode(ref ComponentMountContext ctx, NodeId parent, string part, string text, Action click)
    {
        var button = Child(ref ctx, parent, Key(part), ElementTag.Button);
        Arena.SetText(button, text);
        Activate(button, click);
        return button;
    }

    protected void ActionStyle(NodeId node, bool selected = false, bool outline = false, bool grow = false,
                               bool disabled = false, string? name = null, SemanticsRole role = SemanticsRole.Button)
    {
        var t = Palette;
        var blocked = disabled || IsDisabled(node);
        Arena.SetStateFlag(node, ElementStateFlags.Disabled, blocked);
        Arena.SetStateFlag(node, ElementStateFlags.Selected, selected);
        SemanticsTree.SetSemantics(Arena, node, new SemanticsOverride(role, name ?? Arena.GetText(node)));
        Style(node, s =>
        {
            s.FlexRow().AlignCenter().JustifyCenter().Gap(6).Padding(0, 9).Height(t.Metrics.Heights.Default)
                .FontSize(t.LabelSize).FontWeight(t.LabelWeight).BorderRadius(t.ControlRadius)
                .Background(selected ? t.Primary : Hovered(node) && !blocked ? t.Accent : default)
                .Color(selected ? t.PrimaryForeground : t.Foreground);
            if (grow) s.FlexGrow(1);
            if (outline) s.Border(1, selected ? t.Primary : t.Border);
            if (blocked) s.Opacity(0.5f);
            else FocusRing(s, t, node);
        });
    }
}
