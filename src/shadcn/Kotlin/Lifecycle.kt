package shadcn.impl

import WowUI.Core.*
import WowUI.Layout.LayoutDisplayMode
import WowUI.Style.CssAtomRegistry
import shadcn.*

/** Shared state on a mounted descriptor. Clear listeners before a slot reuses that descriptor. */
class ComponentState {
    private class Listener(val kind: EventKind, val handler: System.Action1<RoutedEvent>, val capture: Boolean)

    private var listeners: MutableList<Listener>? = null
    private var classes: String? = null
    private var display: LayoutDisplayMode? = null

    fun on(kind: EventKind, handler: System.Action1<RoutedEvent>, capture: Boolean) {
        val pending = listeners ?: mutableListOf<Listener>().also { listeners = it }
        pending.add(Listener(kind, handler, capture))
    }

    fun ShadComponent.attach() {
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

    fun detach() {
        listeners = null
        classes = null
        display = null
    }

    private fun ShadComponent.referencedText(ids: String?): String? {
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

    private fun ShadComponent.toggleClasses(names: String?, enable: Boolean) {
        if (names == null) return
        for (name in names.split(' ')) {
            if (name.isNotEmpty()) HostArena.ToggleClass(RootNode, CssAtomRegistry.Intern(name), enable)
        }
    }

    fun ShadComponent.applyAttributes() {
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
}
