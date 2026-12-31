package shadcn

import WowUI.Core.*

internal fun NodeArena.mounted(): List<WowComponent> {
    val components = MountedComponents
    return (0 until components.Count).map { components[it] }
}

internal fun <T> System.Collections.Generic.List<T>.asItems(): List<T> = (0 until Count).map { this[it] }
