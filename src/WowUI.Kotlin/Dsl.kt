package wowui.kotlin

import System.Threading.ThreadLocal
import WowUI.Controls.Ui
import WowUI.Controls.UiComponentNode
import WowUI.Controls.UiElement
import WowUI.Controls.UiNode
import WowUI.Core.WowComponent
import kotlin.reflect.KMutableProperty0

@DslMarker
annotation class UiDsl

// A constructor such as Counter() participates only in the enclosing synchronous builder.
internal val currentScope = ThreadLocal<UiScope?>()

@UiDsl
class UiScope internal constructor() {
    internal val children = mutableListOf<UiNode>()
    private var lastView: View? = null

    fun <N : UiNode> node(child: N): N {
        children.add(child)
        lastView = null
        return child
    }

    fun <V : View> node(view: V): V {
        if (view !== lastView) {
            node(Ui.Component<View>(view))
            lastView = view
        }
        return view
    }

    fun <T : WowComponent> component(instance: T): UiComponentNode<T> {
        // component(Child()) upgrades the constructor's implicit insertion to a typed slot.
        if (instance === lastView) children.removeAt(children.lastIndex)
        return node(Ui.Component<T>(instance))
    }

    fun element(native: UiElement) = Element(node(native))

    internal fun container(parent: UiElement, content: UiScope.() -> Unit): Element {
        for (child in collect(content)) parent.Child(child)
        return element(parent)
    }

    fun VStack(spacing: Int = 0, content: UiScope.() -> Unit): Element =
        container(Ui.Div().Style { it.FlexColumn().Gap(spacing.toFloat()) }, content)

    fun HStack(spacing: Int = 0, content: UiScope.() -> Unit): Element =
        container(Ui.Div().Style { it.FlexRow().AlignCenter().Gap(spacing.toFloat()) }, content)

    fun ScrollView(spacing: Int = 0, content: UiScope.() -> Unit): Element =
        container(Ui.ScrollView().Style { it.FlexColumn().Gap(spacing.toFloat()) }, content)
            .verticalScroll()

    fun Spacer(): Element = element(Ui.Div().Style { it.FlexGrow(1f) })

    fun Text(value: String): Element = element(Ui.Text(value))
    fun Text(value: () -> String): Element = element(Ui.Text { value() })
    fun Text(value: WowUI.Reactive.IReadOnlySignal<String>): Element = element(Ui.Text<String>(value))

    fun TextField(value: () -> String, onInput: (String) -> Unit): Element =
        element(Ui.Input({ value() }, { onInput(it) }))

    fun TextField(text: KMutableProperty0<String>): Element =
        TextField({ text.get() }) { text.set(it) }

    fun Svg(markup: String, size: Int = 24, color: Color? = null): Element =
        element(Ui.Svg(markup, size.toFloat(), color?.native))
}

// Keep these as extensions so an explicit design-system import can select its own Button.
fun UiScope.Button(label: String, action: () -> Unit): Element =
    element(Ui.Button(label).OnClick { action() }).centered()

fun UiScope.Button(label: () -> String, action: () -> Unit): Element =
    element(Ui.Button { -> label() }.OnClick { action() }).centered()

fun UiScope.Button(action: () -> Unit, content: UiScope.() -> Unit): Element =
    container(Ui.Button().OnClick { action() }, content)

internal fun collect(content: UiScope.() -> Unit): List<UiNode> {
    val previous = currentScope.Value
    val scope = UiScope()
    currentScope.Value = scope
    try {
        scope.content()
        return scope.children
    } finally {
        currentScope.Value = previous
    }
}

/** WowUI mounts one root per component. Fragments and slots need a stable parent. */
fun ui(content: UiScope.() -> Unit): UiElement {
    val children = collect(content)
    val only = children.singleOrNull()
    if (only is UiElement) return only
    val root = Ui.Div().Style { it.FlexColumn() }
    for (child in children) root.Child(child)
    return root
}
