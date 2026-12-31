package shadcn.kwow

import WowUI.Controls.UiComponentNode
import WowUI.Core.EventKind
import WowUI.Core.LayoutDirection
import WowUI.Core.RoutedEvent
import WowUI.Core.SemanticsRole
import shadcn.ShadComponent
import wowui.kotlin.*

/** Only refresh the slot when the selected part of the native state changes. */
internal fun <C : ShadComponent, V : Any> UiComponentNode<C>.scopedSlot(
    name: String, read: (C) -> V, render: UiScope.(V) -> Unit
): UiComponentNode<C> {
    val current = state<V?>(null)
    Configure { control ->
        control.ObserveParameters {
            val next = read(control)
            if (untracked { current.Value } != next) current.Value = next
        }
    }
    return slot(name) { Dynamic { current.Value?.let { render(it) } } }
}

fun <C : ShadComponent> UiComponentNode<C>.on(kind: EventKind, capture: Boolean = false, handler: (RoutedEvent) -> Unit) =
    Configure { it.On(kind, { event -> handler(event) }, capture) }

fun <C : ShadComponent> UiComponentNode<C>.onFocusChange(handler: (Boolean) -> Unit) =
    on(EventKind.Focus) { handler(true) }.on(EventKind.Blur) { handler(false) }

fun <C : ShadComponent> UiComponentNode<C>.classes(names: String) = Configure { it.ClassName = names }
fun <C : ShadComponent> UiComponentNode<C>.tabIndex(index: Int) = Configure { it.TabIndex = index }
fun <C : ShadComponent> UiComponentNode<C>.autoFocus(value: Boolean = true) = Configure { it.AutoFocus = value }
fun <C : ShadComponent> UiComponentNode<C>.direction(dir: LayoutDirection) = Configure { it.Direction = dir }
fun <C : ShadComponent> UiComponentNode<C>.locale(language: String) = Configure { it.Locale = language }
fun <C : ShadComponent> UiComponentNode<C>.hidden(read: () -> Boolean) = Bind { it.Hidden = read() }
fun <C : ShadComponent> UiComponentNode<C>.accessibility(label: String, help: String? = null,
    role: SemanticsRole? = null, hidden: Boolean = false) = Configure {
    it.AriaLabel = label
    it.HelpText = help
    it.Role = role
    it.AriaHidden = hidden
}
