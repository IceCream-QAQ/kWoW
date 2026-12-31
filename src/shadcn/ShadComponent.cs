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
    private Dictionary<NodeId, (bool Width, bool Height)>? _viewportSizes;
    public void On(EventKind kind, Action<RoutedEvent> handler, bool capture = false) =>
        lifecycle.on(kind, handler, capture);
    internal NodeId InputTarget => EventTarget;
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

    protected override void OnMounted() => lifecycle.attach(this);

    protected override void OnUnmounting()
    {
        // A slot can mount the same descriptor again and replay its Configure callbacks.
        _customize = null;
        _updated = null;
        lifecycle.detach();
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
        lifecycle.applyAttributes(this);
        _updated?.Invoke();
    }

    // Editing a ref-return and copying an immutable CLR record stay on the .NET side.
    internal LayoutDisplayMode PreviousDisplay() => LayoutStyleTable.Edit(Arena, RootNode).Display;

    internal void MergeSemantics(string? label, string? help)
    {
        SemanticsTree.TryGetOverride(Arena, EventTarget, out var a);
        SemanticsTree.SetSemantics(Arena, EventTarget, a with
        {
            Role = Role ?? a.Role, Name = label ?? a.Name,
            HelpText = help ?? a.HelpText, IsHidden = AriaHidden
        });
    }

    protected abstract void Update(ShadTheme theme);

    protected virtual void CustomizePart(NodeId node, InlineStyleBuilder style) { }

    private void ForgetSize(NodeId node) => _viewportSizes?.Remove(node);

    protected void Style(NodeId node, Action<InlineStyleBuilder> configure)
    {
        var style = new InlineStyleBuilder(new StyleDeclaration());
        if (node == RootNode && Direction is { } direction) style.Direction(direction);
        impl.StylesKt.font(Palette, style);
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

    protected void WatchInteraction(NodeId node) => impl.PrimitivesKt.watchInteraction(this, node);
    protected void Activate(NodeId node, Action action) => impl.PrimitivesKt.activate(this, node, action);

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

    protected void FocusRing(InlineStyleBuilder style, ShadTheme theme, NodeId node) =>
        impl.PrimitivesKt.focusRing(this, style, theme, node);
}
