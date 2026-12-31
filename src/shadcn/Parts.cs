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
    public void On(EventKind kind, Action<RoutedEvent> handler, bool capture = false) =>
        _events.Add((kind, handler, capture));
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
    protected void FocusControl(string id) => impl.PrimitivesKt.focusControl(this, id);
    protected string Local(string zh, string en, string? key = null) => impl.PrimitivesKt.local(this, zh, en, key);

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
        impl.PrimitivesKt.region(this, node, t, gap);
    protected void TextStyle(NodeId node, ColorRgba foreground, float size, int weight = 400) =>
        impl.PrimitivesKt.textStyle(this, node, foreground, size, weight);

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
    protected void CheckBoxStyle(NodeId box, NodeId trigger, ShadTheme theme, bool selected) =>
        impl.PrimitivesKt.checkBoxStyle(this, box, trigger, theme, selected);

    protected NodeId ActionNode(ref ComponentMountContext ctx, NodeId parent, string part, string text, Action click)
    {
        var button = Child(ref ctx, parent, Key(part), ElementTag.Button);
        Arena.SetText(button, text);
        Activate(button, click);
        return button;
    }

    protected void ActionStyle(NodeId node, bool selected = false, bool outline = false, bool grow = false,
                               bool disabled = false, string? name = null, SemanticsRole role = SemanticsRole.Button) =>
        impl.PrimitivesKt.actionStyle(this, node, selected, outline, grow, disabled, name, role);
}
