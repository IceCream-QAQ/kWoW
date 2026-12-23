package wowui.kotlin

import WowUI.Controls.NodeRef
import WowUI.Core.ElementStateFlags
import WowUI.Core.EventKind
import WowUI.Core.RoutedEvent

fun ref() = NodeRef()
fun <N : Stylable> N.ref(target: NodeRef): N = modify { Ref(target) }
fun <N : Stylable> N.tabIndex(index: Int): N = modify { TabIndex(index) }

fun <N : Stylable> N.on(kind: EventKind, capture: Boolean = false, handler: (RoutedEvent) -> Unit): N =
    modify { On(kind, { event -> handler(event) }, capture) }

fun <N : Stylable> N.onTapGesture(action: () -> Unit): N = on(EventKind.Click) { action() }
fun <N : Stylable> N.onDoubleTapGesture(action: () -> Unit): N = on(EventKind.DoubleClick) { action() }
fun <N : Stylable> N.onHover(action: (Boolean) -> Unit): N =
    on(EventKind.PointerEnter) { action(true) }.on(EventKind.PointerLeave) { action(false) }

fun <N : Stylable> N.onFocusChange(action: (Boolean) -> Unit): N =
    on(EventKind.Focus) { action(true) }.on(EventKind.Blur) { action(false) }

fun <N : Stylable> N.onSubmit(action: () -> Unit): N = on(EventKind.KeyDown) { event ->
    if (event.KeyCode.toInt() == 13) {
        event.PreventDefault()
        action()
    }
}

fun <N : Stylable> N.disabled(disabled: () -> Boolean): N = modify {
    StateWhen(ElementStateFlags.Disabled) { disabled() }
    On(EventKind.Click, { event ->
        if (disabled()) {
            event.PreventDefault()
            event.StopImmediatePropagation()
        }
    }, true)
}

fun <N : Stylable> N.disabled(value: Boolean = true): N = disabled { value }
