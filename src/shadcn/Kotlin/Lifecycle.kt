package shadcn

import WowUI.Controls.*
import WowUI.Core.*
import WowUI.Hosting.WowUIContext
import WowUI.Layout.*
import WowUI.Lucide.Icons.LucideIcon
import WowUI.Lucide.Icons.LucideIconData
import WowUI.Style.*
import kotlin.clr.ClrRef
import kotlin.clr.byref

private class Listener(val kind: EventKind, val handler: System.Action1<RoutedEvent>, val capture: Boolean)

/** Attributes applied when a slot or portal is mounted. */
class PartAttributes {
    var Id: String? = null
    var ClassName: String? = null
    var TabIndex: Int? = null
    var Direction: LayoutDirection? = null
    var Label: String? = null
    var HelpText: String? = null
    var Role: SemanticsRole? = null
    var HiddenFromAccessibility: Boolean = false
    var Inert: Boolean = false
    var Style: System.Action1<InlineStyleBuilder>? = null
    var Mounted: System.Action2<NodeArena, NodeId>? = null
    var Unmounted: System.Action? = null

    private val events = mutableListOf<Listener>()

    fun On(kind: EventKind, handler: System.Action1<RoutedEvent>, capture: Boolean = false) {
        events.add(Listener(kind, handler, capture))
    }

    internal fun Attach(arena: NodeArena, node: NodeId, bag: ClrRef<DisposableBag>) {
        for (name in ClassName.orEmpty().split(' ')) {
            if (name.isNotEmpty()) arena.ToggleClass(node, CssAtomRegistry.Intern(name), true)
        }
        for (event in events) arena.AddEventListener(node, event.kind, event.handler, event.capture)
        Apply(arena, node)
        Unmounted?.let { bag.value.Add(ActionDisposable(it)) }
        Mounted?.invoke(arena, node)
    }

    internal fun Apply(arena: NodeArena, node: NodeId) {
        TabIndex?.let { arena.SetTabIndex(node, it) }
        if (Inert) arena.SetBoundaries(node, arena.GetBoundaries(node) or NodeBoundaryFlags.IgnoreHitTest)
        if (Label != null || HelpText != null || Role != null || HiddenFromAccessibility)
            Clr.MergeSemantics(arena, node, Role, Label, HelpText, HiddenFromAccessibility)
    }

    internal fun Customize(style: InlineStyleBuilder) {
        Direction?.let { style.Direction(it) }
        Style?.invoke(style)
    }
}

abstract class ShadComponent : WowComponent() {
    var Id: String? = null
    var ClassName: String? = null
    var Name: String? = null
    var Locale: String? = null
    var AriaLabel: String? = null
    var HelpText: String? = null
    var LabelledBy: String? = null
    var DescribedBy: String? = null
    var ErrorMessageId: String? = null
    var Role: SemanticsRole? = null
    var AriaHidden: Boolean = false
    var Required: Boolean = false
    var Hidden: Boolean = false
    var AutoFocus: Boolean = false
    var Draggable: Boolean = false
    var Inert: Boolean = false
    var Foreground: ColorRgba? = null
    var CopyRequested: System.Action? = null
    var CutRequested: System.Action? = null
    var PasteRequested: System.Action? = null
    var AuxiliaryClick: System.Action1<RoutedEvent>? = null
    var TabIndex: Int? = null
    var Direction: LayoutDirection? = null
    var Theme: ShadTheme? = null

    private var arena: NodeArena? = null
    private var customizations: List<System.Action1<InlineStyleBuilder>> = emptyList()
    private var observers: List<System.Action> = emptyList()
    private var viewportSizes: MutableMap<NodeId, Pair<Boolean, Boolean>>? = null
    internal val HostArena: NodeArena
        get() = checkNotNull(arena)

    internal var Window: WowUIContext? = null
    internal var Provider: ConfigProvider? = null
    internal var WindowTheme: ShadTheme = ShadTheme.Light
    internal val CurrentTheme: ShadTheme
        get() = Theme ?: WindowTheme

    internal val InputTarget: NodeId
        get() = EventTarget

    protected open val EventTarget: NodeId
        get() = RootNode

    protected open val RootAttributes: PartAttributes?
        get() = null

    protected open val Tag: ElementTag
        get() = ElementTag.Div

    fun ObserveParameters(updated: System.Action) {
        observers = observers + updated
    }

    fun Customize(configure: System.Action1<InlineStyleBuilder>) {
        customizations = customizations + configure
    }

    internal fun GetDebugTypeName(): String = (this::class as System.Type).Name

    internal fun PartId(part: String): String = (Id ?: GetDebugTypeName()) + "-" + part

    protected final override fun Build(ctx: ClrRef<ComponentMountContext>, disposables: ClrRef<DisposableBag>): NodeId {
        arena = ctx.value.Arena
        val root = ctx.value.CreateElement(Tag, Id ?: RootAttributes?.Id ?: GetDebugTypeName())
        Compose(ctx, root, disposables)
        return root
    }

    protected open fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {}

    protected abstract fun Update(theme: ShadTheme)

    protected open fun CustomizePart(node: NodeId, style: InlineStyleBuilder) {}

    protected override fun OnMounted() = attach()

    protected override fun OnUnmounting() {
        customizations = emptyList()
        observers = emptyList()
        detach()
        viewportSizes = null
        Window = null
        Provider = null
        WindowTheme = ShadTheme.Light
        arena = null
    }

    final override fun OnParametersUpdated() {
        val host = arena ?: return
        if (RootNode.IsNone || !host.IsAlive(RootNode)) return
        Update(CurrentTheme)
        applyAttributes()
        for (callback in observers) callback()
    }

    private fun MergeSemantics(label: String?, help: String?) =
        Clr.MergeSemantics(HostArena, EventTarget, Role, label, help, AriaHidden)

    private fun PreviousDisplay() = LayoutStyleTable.Edit(HostArena, RootNode).Display

    private var listeners: MutableList<Listener>? = null
    private var classes: String? = null
    private var display: LayoutDisplayMode? = null

    fun On(kind: EventKind, handler: System.Action1<RoutedEvent>, capture: Boolean = false) {
        val pending = listeners ?: mutableListOf<Listener>().also { listeners = it }
        pending.add(Listener(kind, handler, capture))
    }

    private fun attach() {
        Provider = Provider ?: FindAncestor<ConfigProvider>()
        val node = InputTarget
        if (CopyRequested != null || CutRequested != null || PasteRequested != null) {
            HostArena.AddEventListener(
                node,
                EventKind.KeyDown,
                { e ->
                    if ((e.Modifiers and (KeyModifiers.Control or KeyModifiers.Meta)) != KeyModifiers.None) {
                        val command =
                            when (Interop.Key(e.KeyCode)) {
                                VirtualKey.C -> CopyRequested
                                VirtualKey.V -> PasteRequested
                                VirtualKey.X -> CutRequested
                                else -> null
                            }
                        if (command != null) {
                            e.PreventDefault()
                            command()
                        }
                    }
                },
            )
        }
        if (AuxiliaryClick != null) {
            HostArena.AddEventListener(
                node,
                EventKind.PointerUp,
                { e -> if (e.PointerButton != 0) AuxiliaryClick?.invoke(e) },
            )
        }
        listeners?.forEach { HostArena.AddEventListener(node, it.kind, it.handler, it.capture) }
        OnParametersUpdated()
        if (AutoFocus && !Hidden) Window?.Focus?.Focus(InputTarget)
    }

    private fun detach() {
        listeners = null
        classes = null
        display = null
    }

    private fun referencedText(ids: String?): String? {
        val root = Window?.Root ?: return null
        if (ids.isNullOrBlank()) return null
        val names = ids.split(' ').filter { it.isNotEmpty() }.toSet()
        val found = mutableListOf<String>()
        fun visit(node: NodeId, inherited: Boolean) {
            val collect = inherited || names.contains(HostArena.GetDebugName(node))
            if (collect) {
                val text = HostArena.GetText(node)
                if (!text.isNullOrEmpty()) found.add(text)
            }
            var child = HostArena.GetTopology(node).FirstChild
            while (!child.IsNone) {
                visit(child, collect)
                child = HostArena.GetTopology(child).NextSibling
            }
        }
        visit(root, false)
        return found.takeIf { it.isNotEmpty() }?.joinToString(" ")
    }

    private fun toggleClasses(names: String?, enable: Boolean) {
        if (names == null) return
        for (name in names.split(' ')) {
            if (name.isNotEmpty()) HostArena.ToggleClass(RootNode, CssAtomRegistry.Intern(name), enable)
        }
    }

    private fun applyAttributes() {
        if (classes != ClassName) {
            toggleClasses(classes, false)
            toggleClasses(ClassName, true)
            classes = ClassName
        }
        val target = InputTarget
        if (TabIndex != null) HostArena.SetTabIndex(target, TabIndex)
        if (Draggable)
            HostArena.SetBoundaries(RootNode, HostArena.GetBoundaries(RootNode) or NodeBoundaryFlags.Draggable)
        if (Inert) {
            HostArena.SetBoundaries(RootNode, HostArena.GetBoundaries(RootNode) or NodeBoundaryFlags.IgnoreHitTest)
            HostArena.SetStateFlag(target, ElementStateFlags.Disabled, true)
        }
        if (
            Role != null ||
                AriaLabel != null ||
                HelpText != null ||
                AriaHidden ||
                LabelledBy != null ||
                DescribedBy != null ||
                ErrorMessageId != null
        ) {
            val error = if (this is Select && Invalid) referencedText(ErrorMessageId) else null
            MergeSemantics(referencedText(LabelledBy) ?: AriaLabel, error ?: referencedText(DescribedBy) ?: HelpText)
        }
        if (Hidden || display != null) {
            if (Hidden) {
                display = display ?: PreviousDisplay()
                Interop.Display(HostArena, RootNode, LayoutDisplayMode.None)
            } else {
                Interop.Display(HostArena, RootNode, checkNotNull(display))
                display = null
            }
            HostArena.MarkDirty(RootNode, DirtyFlags.Layout)
        }
    }

    internal fun StyleNode(node: NodeId, configure: (InlineStyleBuilder) -> Unit) {
        val style = InlineStyleBuilder(StyleDeclaration())
        if (node == RootNode) Direction?.let { style.Direction(it) }
        CurrentTheme.font(style)
        configure(style)
        CustomizePart(node, style)
        if (node == RootNode) {
            Foreground?.let { style.Color(it) }
            for (callback in customizations) callback(style)
        }
        val declaration = style.Declaration
        val width = declaration.WidthLength
        val height = declaration.HeightLength
        val useWidth = width.HasValue && width.Value.UsesViewport
        val useHeight = height.HasValue && height.Value.UsesViewport
        val previous = viewportSizes?.get(node)
        // Defer viewport lengths to layout. Clear only axes previously owned by this descriptor.
        if (useWidth || useHeight || previous != null) {
            var layout by byref(LayoutStyleTable.Edit(HostArena, node))
            if (useWidth || previous?.first == true)
                layout.Width = if (useWidth) LayoutLength.FromCss(width.Value) else LayoutLength.Auto
            if (useHeight || previous?.second == true)
                layout.Height = if (useHeight) LayoutLength.FromCss(height.Value) else LayoutLength.Auto
            if (useWidth) declaration.WidthLength = Optional<CssLength>(false, width.Value)
            if (useHeight) declaration.HeightLength = Optional<CssLength>(false, height.Value)
            if (viewportSizes == null) {
                viewportSizes = mutableMapOf()
                val subscription = HostArena.NodeDestroyed.subscribe { viewportSizes?.remove(it) }
                AddDisposable(ActionDisposable { subscription.close() })
            }
            if (useWidth || useHeight) viewportSizes?.put(node, useWidth to useHeight) else viewportSizes?.remove(node)
            HostArena.MarkDirty(node, DirtyFlags.Layout)
        }
        StyleResolver.SetInlineStyle(HostArena, node, declaration)
    }

    internal fun CreateChild(
        ctx: ClrRef<ComponentMountContext>,
        parent: NodeId,
        name: String,
        tag: ElementTag = ElementTag.Div,
    ): NodeId {
        val node = ctx.value.CreateElement(tag, name)
        ctx.value.AttachChild(parent, node)
        return node
    }

    internal fun MountPart(
        ctx: ClrRef<ComponentMountContext>,
        parent: NodeId,
        d: ClrRef<DisposableBag>,
        name: String,
        text: String?,
        debugName: String,
        useDefault: Boolean = false,
    ): NodeId {
        val slot = GetSlot(name) ?: if (useDefault) DefaultSlot else null
        if (slot == null) return if (text == null) NodeId.None else ctx.value.CreateText(parent, text, debugName)
        val wrapper = CreateChild(ctx, parent, debugName)
        slot(ctx, wrapper, NodeId.None, d)
        return wrapper
    }

    internal fun SetPartText(node: NodeId, text: String?) {
        if (!node.IsNone && HostArena.GetTag(node) == ElementTag.Text) HostArena.SetText(node, text)
    }

    internal inline fun <reified T : ShadComponent> FindAncestor(): T? {
        if (RootNode.IsNone) return null
        val components = HostArena.mounted()
        var node = HostArena.GetTopology(RootNode).Parent
        while (!node.IsNone) {
            for (component in components) if (component is T && component.RootNode == node) return component
            node = HostArena.GetTopology(node).Parent
        }
        return null
    }

    internal fun NewBranch(parent: NodeId, d: ClrRef<DisposableBag>): ConditionalSlot {
        val branch = ConditionalSlot(HostArena, parent)
        d.value.Add(branch)
        return branch
    }

    internal fun WatchAnimationFrames(tick: System.Action1<Double>, active: System.Func1<Boolean>? = null) {
        val window = Window ?: return
        AddDisposable(window.RegisterFrameDriver({ ms -> if (active?.invoke() != false) tick(ms) }, active))
    }

    internal fun MountPartIcon(
        ctx: ClrRef<ComponentMountContext>,
        parent: NodeId,
        d: ClrRef<DisposableBag>,
        part: String,
        data: LucideIconData,
        size: Float = 16f,
        before: NodeId = NodeId.None,
    ): LucideIcon {
        val icon =
            LucideIcon().also {
                it.Icon = data
                it.Size = size
            }
        ctx.value.MountChild(icon, parent, d, before)
        val node = icon.RootNode
        HostArena.SetDebugName(node, PartId(part))
        Interop.NoShrink(HostArena, node)
        HostArena.SetBoundaries(node, NodeBoundaryFlags.IgnoreHitTest)
        Interop.Semantics(HostArena, node, SemanticsOverride(IsHidden = true))
        return icon
    }

    internal fun ShowNode(node: NodeId, visible: Boolean) {
        var spec by byref(LayoutStyleTable.Edit(HostArena, node))
        val display = if (visible) LayoutDisplayMode.Flex else LayoutDisplayMode.None
        if (spec.Display == display) return
        spec.Display = display
        HostArena.MarkDirty(node, DirtyFlags.Layout or DirtyFlags.Paint)
    }

    internal fun MakeScrollable(node: NodeId, horizontal: Boolean = false) {
        Interop.Overflow(
            HostArena,
            node,
            if (horizontal) OverflowMode.Scroll else OverflowMode.Hidden,
            OverflowMode.Scroll,
        )
    }

    internal val DefaultShadow
        get() = BoxShadowLayer(0f, 1f, 3f, 0f, ColorRgba(0u, 0u, 0u, 20u))
}

abstract class ShadControl : ShadComponent() {
    var Disabled: Boolean = false
    protected override val Tag: ElementTag
        get() = ElementTag.Button

    protected open fun IsDisabled(node: NodeId): Boolean = Disabled

    internal fun IsNodeDisabled(node: NodeId) = IsDisabled(node)

    internal fun IsNodeHovered(node: NodeId) =
        !IsDisabled(node) && (HostArena.GetState(node) and ElementStateFlags.Hover) != ElementStateFlags.None

    internal fun IsNodeFocused(node: NodeId) =
        !IsDisabled(node) && (HostArena.GetState(node) and ElementStateFlags.Focus) != ElementStateFlags.None

    internal fun ConsumeEvent(e: RoutedEvent) {
        e.PreventDefault()
        e.StopPropagation()
    }

    internal fun ApplyControlState(
        node: NodeId,
        role: SemanticsRole,
        name: String,
        check: Boolean? = null,
        value: String? = null,
    ) {
        HostArena.SetStateFlag(node, ElementStateFlags.Disabled, IsDisabled(node))
        if (check != null) HostArena.SetStateFlag(node, ElementStateFlags.Checked, check)
        Interop.Semantics(HostArena, node, SemanticsOverride(role, name, value, IsChecked = check))
    }

    internal fun CreateAction(
        ctx: ClrRef<ComponentMountContext>,
        parent: NodeId,
        part: String,
        text: String,
        click: System.Action,
    ): NodeId {
        val button = CreateChild(ctx, parent, PartId(part), ElementTag.Button)
        HostArena.SetText(button, text)
        activate(button, click)
        return button
    }

    internal fun CreateIconAction(
        ctx: ClrRef<ComponentMountContext>,
        parent: NodeId,
        d: ClrRef<DisposableBag>,
        part: String,
        data: LucideIconData,
        click: System.Action,
        slot: String? = null,
        size: Float = 16f,
    ): NodeId {
        val button = CreateAction(ctx, parent, part, "", click)
        if (slot == null || !MountSlot(slot, ctx, button, d)) MountPartIcon(ctx, button, d, part + "-icon", data, size)
        return button
    }
}
