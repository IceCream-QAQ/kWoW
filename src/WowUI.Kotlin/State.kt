package wowui.kotlin

import WowUI.Reactive.Computed
import WowUI.Reactive.IReadOnlySignal
import WowUI.Reactive.ReactiveScheduler
import WowUI.Reactive.Signal
import kotlin.reflect.KProperty

fun <T> state(initial: T): Signal<T> = Signal<T>(initial, ReactiveScheduler.Current)

fun <T> computed(calculate: () -> T): Computed<T> =
    Computed<T>({ calculate() }, ReactiveScheduler.Current)

operator fun <T> IReadOnlySignal<T>.getValue(owner: Any?, property: KProperty<*>): T = Value

operator fun <T> Signal<T>.setValue(owner: Any?, property: KProperty<*>, value: T) {
    Value = value
}

fun batch(action: () -> Unit) {
    ReactiveScheduler.Current.Batch { action() }
}

fun <T> untracked(read: () -> T): T = ReactiveScheduler.RunUntracked<T> { read() }
