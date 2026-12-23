package wowui.kotlin

import WowUI.Controls.DeclarativeComponent
import WowUI.Controls.UiElement
import WowUI.Controls.UiNode
import WowUI.Core.ActionDisposable
import WowUI.Reactive.ReactiveEffect
import WowUI.Reactive.ReactiveScheduler

/** Styles apply to the actual element, including the root of a custom view. */
interface Stylable {
    fun configureElement(edit: UiElement.() -> Unit)
}

class Element(val native: UiElement) : Stylable {
    override fun configureElement(edit: UiElement.() -> Unit) = native.edit()
}

abstract class View : DeclarativeComponent(), Stylable {
    private val edits = mutableListOf<UiElement.() -> Unit>()

    init {
        currentScope.Value?.node(this)
    }

    protected abstract fun body(): UiElement

    final override fun configureElement(edit: UiElement.() -> Unit) {
        edits.add(edit)
    }

    final override fun Render(): UiNode {
        val root = body()
        for (edit in edits) root.edit()
        return root
    }

    protected open fun onAppear() {}
    protected open fun onDisappear() {}

    final override fun OnMounted() = onAppear()
    final override fun OnUnmounting() = onDisappear()

    /** Register while building or mounting. WowUI releases subscriptions on unmount. */
    protected fun effect(action: () -> Unit) {
        AddDisposable(ReactiveEffect({ action() }, ReactiveScheduler.Current, true))
    }

    protected fun onDispose(cleanup: () -> Unit) {
        AddDisposable(ActionDisposable { cleanup() })
    }
}

abstract class KComponent<P>(val props: P) : View()

/** A lightweight page or window root when no custom lifecycle hooks are needed. */
fun view(content: UiScope.() -> Unit): View = object : View() {
    override fun body() = ui(content)
}
