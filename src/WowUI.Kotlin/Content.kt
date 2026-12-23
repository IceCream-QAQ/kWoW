package wowui.kotlin

import System.Collections.Generic.List as ClrList
import WowUI.Controls.Ui
import WowUI.Controls.UiComponentNode
import WowUI.Controls.UiNode
import WowUI.Core.WowComponent
import WowUI.Reactive.IReadOnlySignal

private fun fragment(content: UiScope.() -> Unit): UiNode {
    val nodes = collect(content)
    return when (nodes.size) {
        0 -> Ui.Empty
        1 -> nodes[0]
        else -> Ui.Fragment { builder -> for (child in nodes) builder.Add(child) }
    }
}

fun UiScope.If(condition: () -> Boolean, content: UiScope.() -> Unit) =
    node(Ui.If({ condition() }, { -> fragment(content) }, null))

fun UiScope.If(condition: () -> Boolean, whenTrue: UiScope.() -> Unit, whenFalse: UiScope.() -> Unit) =
    node(Ui.If({ condition() }, { -> fragment(whenTrue) }, { -> fragment(whenFalse) }))

/** Only this subtree is recreated when a signal is read directly during construction. */
fun UiScope.Dynamic(content: UiScope.() -> Unit) =
    node(Ui.Dynamic { -> fragment(content) })

private fun <T> Iterable<T>.asNativeList(): ClrList<T> {
    val result = ClrList<T>()
    for (item in this) result.Add(item)
    return result
}

/** Retain component identity by key. Use this overload for items with their own state. */
fun <T, K : Any> UiScope.ForEach(items: () -> Iterable<T>, key: (T) -> K,
                                content: UiScope.(T) -> Unit) =
    node(Ui.For<T, K>({ items().asNativeList() }, { key(it) },
        { item: T -> fragment { content(item) } }, null))

fun <T, K : Any> UiScope.ForEach(items: Iterable<T>, key: (T) -> K, content: UiScope.(T) -> Unit) =
    ForEach({ items }, key, content)

/** Also tracks new values for an existing key, and moves, without rebuilding each row. */
fun <T, K : Any> UiScope.ForEachReactive(items: () -> Iterable<T>, key: (T) -> K,
    content: UiScope.(IReadOnlySignal<T>, IReadOnlySignal<Int>) -> Unit) =
    node(Ui.ForReactive<T, K>({ items().asNativeList() }, { key(it) },
        { item, index -> fragment { content(item, index) } }, null))

fun UiScope.Slot(name: String? = null) = node(if (name == null) Ui.Slot() else Ui.Slot(name))

fun <T : WowComponent> UiComponentNode<T>.children(content: UiScope.() -> Unit): UiComponentNode<T> =
    Children { builder -> for (child in collect(content)) builder.Add(child) }

fun <T : WowComponent> UiComponentNode<T>.slot(name: String, content: UiScope.() -> Unit): UiComponentNode<T> =
    Slot(name) { builder -> for (child in collect(content)) builder.Add(child) }
