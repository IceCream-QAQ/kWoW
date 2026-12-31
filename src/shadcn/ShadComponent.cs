using WowUI.Controls;
using WowUI.Core;
using WowUI.Hosting;
using WowUI.Layout;
using WowUI.Style;

namespace shadcn;

public abstract partial class ShadComponent : WowComponent
{
    public string? Id { get; set; }
    public string? ClassName { get; set; }
    public string? Name { get; set; }
    public string? Locale { get; set; }
    public string? AriaLabel { get; set; }
    public string? HelpText { get; set; }
    public string? LabelledBy { get; set; }
    public string? DescribedBy { get; set; }
    public string? ErrorMessageId { get; set; }
    private string? ReferencedText(string? ids)
    {
        if (Window == null || string.IsNullOrWhiteSpace(ids)) return null;
        var names = ids.Split(' ', StringSplitOptions.RemoveEmptyEntries);
        var found = new List<string>();
        void Visit(NodeId node, bool collect)
        {
            collect |= names.Contains(Arena.GetDebugName(node));
            if (collect && Arena.GetText(node) is { Length: > 0 } text) found.Add(text);
            for (var child = Arena.GetTopology(node).FirstChild; !child.IsNone; child = Arena.GetTopology(child).NextSibling)
                Visit(child, collect);
        }
        Visit(Window.Root, false);
        return found.Count == 0 ? null : string.Join(" ", found);
    }
    public SemanticsRole? Role { get; set; }
    public bool AriaHidden { get; set; }
    public bool Required { get; set; }
    public bool Hidden { get; set; }
    public bool AutoFocus { get; set; }
    public bool Draggable { get; set; }
    public bool Inert { get; set; }
    public ColorRgba? Foreground { get; set; }
    public Action? CopyRequested { get; set; }
    public Action? CutRequested { get; set; }
    public Action? PasteRequested { get; set; }
    public Action<RoutedEvent>? AuxiliaryClick { get; set; }
    public int? TabIndex { get; set; }
    public LayoutDirection? Direction { get; set; }
    private List<(EventKind Kind, Action<RoutedEvent> Handler, bool Capture)>? _listeners;
    private LayoutDisplayMode? _display;
    private Dictionary<NodeId, (bool Width, bool Height)>? _viewportSizes;
    private string? _classes;
    public void On(EventKind kind, Action<RoutedEvent> handler, bool capture = false) =>
        (_listeners ??= []).Add((kind, handler, capture));
    protected virtual NodeId EventTarget => RootNode;
    public ShadTheme? Theme { get; set; }
    private Action<InlineStyleBuilder>? _customize;
    private Action? _updated;
    public void ObserveParameters(Action updated) => _updated += updated;
    public void Customize(Action<InlineStyleBuilder> configure) => _customize += configure;

    internal WowUIContext? Window { get; set; }
    internal ShadTheme WindowTheme { get; set; } = ShadTheme.Light;
    protected NodeArena Arena { get; private set; } = null!;
    protected virtual PartAttributes? RootAttributes => null;
    protected virtual ElementTag Tag => ElementTag.Div;

    protected sealed override NodeId Build(ref ComponentMountContext ctx, ref DisposableBag disposables)
    {
        Arena = ctx.Arena;
        var root = ctx.CreateElement(Tag, Id ?? RootAttributes?.Id ?? GetType().Name);
        Compose(ref ctx, root, ref disposables);
        return root;
    }

    protected virtual void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables) { }

    protected override void OnMounted()
    {
        Provider ??= Ancestor<ConfigProvider>();
        if (CopyRequested != null || CutRequested != null || PasteRequested != null)
            Arena.AddEventListener(EventTarget, EventKind.KeyDown, e =>
            {
                if ((e.Modifiers & (KeyModifiers.Control | KeyModifiers.Meta)) == 0) return;
                var command = (VirtualKey)e.KeyCode switch
                {
                    VirtualKey.C => CopyRequested, VirtualKey.V => PasteRequested, VirtualKey.X => CutRequested, _ => null
                };
                if (command != null) { e.PreventDefault(); command(); }
            });
        if (AuxiliaryClick != null) Arena.AddEventListener(EventTarget, EventKind.PointerUp, e =>
        {
            if (e.PointerButton != 0) AuxiliaryClick(e);
        });
        if (_listeners != null)
            foreach (var (kind, handler, capture) in _listeners)
                Arena.AddEventListener(EventTarget, kind, handler, capture);
        OnParametersUpdated();
        if (AutoFocus && !Hidden) Window?.Focus.Focus(EventTarget);
    }

    protected override void OnUnmounting()
    {
        // A slot can mount the same descriptor again and replay its Configure callbacks.
        _customize = null;
        _updated = null;
        _listeners = null;
        _classes = null;
        _display = null;
        if (_viewportSizes != null) Arena.NodeDestroyed -= ForgetSize;
        _viewportSizes = null;
        Window = null;
        Provider = null;
        WindowTheme = ShadTheme.Light;
        Arena = null!;
    }

    // UiComponentNode.Bind invokes this after changing parameters. Keep the node tree and focus intact.
    public sealed override void OnParametersUpdated()
    {
        if (RootNode.IsNone || Arena == null || !Arena.IsAlive(RootNode)) return;
        Update(Theme ?? WindowTheme);
        if (_classes != ClassName)
        {
            foreach (var name in (_classes ?? "").Split(' ', StringSplitOptions.RemoveEmptyEntries))
                Arena.ToggleClass(RootNode, CssAtomRegistry.Intern(name), false);
            foreach (var name in (ClassName ?? "").Split(' ', StringSplitOptions.RemoveEmptyEntries))
                Arena.ToggleClass(RootNode, CssAtomRegistry.Intern(name), true);
            _classes = ClassName;
        }
        if (TabIndex.HasValue) Arena.SetTabIndex(EventTarget, TabIndex);
        if (Draggable) Arena.SetBoundaries(RootNode, Arena.GetBoundaries(RootNode) | NodeBoundaryFlags.Draggable);
        if (Inert)
        {
            Arena.SetBoundaries(RootNode, Arena.GetBoundaries(RootNode) | NodeBoundaryFlags.IgnoreHitTest);
            Arena.SetStateFlag(EventTarget, ElementStateFlags.Disabled, true);
        }
        if (Role != null || AriaLabel != null || HelpText != null || AriaHidden ||
            LabelledBy != null || DescribedBy != null || ErrorMessageId != null)
        {
            SemanticsTree.TryGetOverride(Arena, EventTarget, out var a);
            SemanticsTree.SetSemantics(Arena, EventTarget, a with { Role = Role ?? a.Role, Name = ReferencedText(LabelledBy) ?? AriaLabel ?? a.Name,
                HelpText = (this is Select { Invalid: true } ? ReferencedText(ErrorMessageId) : null)
                    ?? ReferencedText(DescribedBy) ?? HelpText ?? a.HelpText, IsHidden = AriaHidden });
        }
        if (Hidden || _display.HasValue)
        {
            ref var spec = ref LayoutStyleTable.Edit(Arena, RootNode);
            if (Hidden) { _display ??= spec.Display; spec.Display = LayoutDisplayMode.None; }
            else { spec.Display = _display.GetValueOrDefault(); _display = null; }
            Arena.MarkDirty(RootNode, DirtyFlags.Layout);
        }
        _updated?.Invoke();
    }

    protected abstract void Update(ShadTheme theme);

    protected virtual void CustomizePart(NodeId node, InlineStyleBuilder style) { }

    private void ForgetSize(NodeId node) => _viewportSizes?.Remove(node);

    protected void Style(NodeId node, Action<InlineStyleBuilder> configure)
    {
        var style = new InlineStyleBuilder(new StyleDeclaration());
        if (node == RootNode && Direction is { } direction) style.Direction(direction);
        if ((Theme ?? WindowTheme).Style == ShadStyle.Lyra) style.FontFamily("JetBrains Mono, Menlo, Consolas, monospace");
        configure(style);
        CustomizePart(node, style);
        if (node == RootNode)
        {
            if (Foreground.HasValue) style.Color(Foreground.Value);
            _customize?.Invoke(style);
        }
        // The inline resolver may not have a viewport yet. As in kWoW's width/height
        // helpers, leave viewport-dependent lengths for the actual layout pass.
        var declaration = style.Declaration;
        var width = declaration.WidthLength;
        var height = declaration.HeightLength;
        var useWidth = width.HasValue && width.Value.UsesViewport;
        var useHeight = height.HasValue && height.Value.UsesViewport;
        if (useWidth || useHeight || _viewportSizes?.ContainsKey(node) == true)
        {
            var previous = _viewportSizes?.GetValueOrDefault(node) ?? default;
            ref var layout = ref LayoutStyleTable.Edit(Arena, node);
            if (useWidth || previous.Width) layout.Width = useWidth ? LayoutLength.FromCss(width.Value) : LayoutLength.Auto;
            if (useHeight || previous.Height) layout.Height = useHeight ? LayoutLength.FromCss(height.Value) : LayoutLength.Auto;
            if (useWidth) declaration.WidthLength = default;
            if (useHeight) declaration.HeightLength = default;
            if (_viewportSizes == null)
            {
                _viewportSizes = [];
                Arena.NodeDestroyed += ForgetSize;
            }
            if (useWidth || useHeight) _viewportSizes[node] = (useWidth, useHeight);
            else _viewportSizes.Remove(node);
            Arena.MarkDirty(node, DirtyFlags.Layout);
        }
        StyleResolver.SetInlineStyle(Arena, node, declaration);
    }

    protected static NodeId Child(ref ComponentMountContext ctx, NodeId parent, string name,
                                  ElementTag tag = ElementTag.Div)
    {
        var node = ctx.CreateElement(tag, name);
        ctx.AttachChild(parent, node);
        return node;
    }

    // A named slot wins over the default slot (where supported), then plain text.
    // Only create wrappers for rich content, leaving absent parts out of flex layout.
    protected NodeId Part(ref ComponentMountContext ctx, NodeId parent, ref DisposableBag disposables,
                          string name, string? text, string debugName, bool useDefault = false)
    {
        var slot = GetSlot(name) ?? (useDefault ? DefaultSlot : null);
        if (slot is null) return text is null ? NodeId.None : ctx.CreateText(parent, text, debugName);
        var wrapper = Child(ref ctx, parent, debugName);
        slot(ref ctx, wrapper, NodeId.None, ref disposables);
        return wrapper;
    }

    protected void UpdateText(NodeId node, string? text)
    {
        if (!node.IsNone && Arena.GetTag(node) == ElementTag.Text) Arena.SetText(node, text);
    }

    protected static readonly BoxShadowLayer Shadow = new(0, 1, 3, 0, new ColorRgba(0, 0, 0, 20));
}

public abstract partial class ShadControl : ShadComponent
{
    public bool Disabled { get; set; }

    protected override ElementTag Tag => ElementTag.Button;

    protected virtual bool IsDisabled(NodeId node) => Disabled;
    protected bool Hovered(NodeId node) => !IsDisabled(node) && (Arena.GetState(node) & ElementStateFlags.Hover) != 0;
    protected bool Focused(NodeId node) => !IsDisabled(node) && (Arena.GetState(node) & ElementStateFlags.Focus) != 0;

    protected void WatchInteraction(NodeId node)
    {
        void Refresh(RoutedEvent e) => OnParametersUpdated();
        Arena.AddEventListener(node, EventKind.PointerEnter, Refresh);
        Arena.AddEventListener(node, EventKind.PointerLeave, Refresh);
        Arena.AddEventListener(node, EventKind.Focus, Refresh);
        Arena.AddEventListener(node, EventKind.Blur, Refresh);
    }

    protected void Activate(NodeId node, Action action)
    {
        WatchInteraction(node);
        Arena.AddEventListener(node, EventKind.Click, e =>
        {
            if (IsDisabled(node) || (Arena.GetState(node) & ElementStateFlags.Disabled) != 0) Consume(e);
            else if (!e.IsDefaultPrevented) action();
        });
        Arena.AddEventListener(node, EventKind.KeyDown, e =>
        {
            if (e.IsDefaultPrevented || (VirtualKey)e.KeyCode is not (VirtualKey.Enter or VirtualKey.Space)) return;
            Consume(e);
            if (!IsDisabled(node) && (Arena.GetState(node) & ElementStateFlags.Disabled) == 0) action();
        });
    }

    protected static void Consume(RoutedEvent e)
    {
        e.PreventDefault();
        e.StopPropagation();
    }

    protected void SetControlState(NodeId node, SemanticsRole role, string name, bool? check = null, string? value = null)
    {
        Arena.SetStateFlag(node, ElementStateFlags.Disabled, IsDisabled(node));
        if (check.HasValue) Arena.SetStateFlag(node, ElementStateFlags.Checked, check.Value);
        SemanticsTree.SetSemantics(Arena, node, new SemanticsOverride(role, name, value, IsChecked: check));
    }

    protected void FocusRing(InlineStyleBuilder style, ShadTheme theme, NodeId node)
    {
        if (IsDisabled(node)) style.Opacity(0.5f);
        else if (Focused(node)) style.BoxShadow(new BoxShadowLayer(0, 0, 0, theme.Metrics.FocusWidth, theme.Ring.WithAlpha(0.5f)));
    }
}
