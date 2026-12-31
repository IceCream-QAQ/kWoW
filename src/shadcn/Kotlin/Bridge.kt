package shadcn.impl

import WowUI.Core.NodeArena
import WowUI.Core.WowComponent

internal fun NodeArena.mounted(): List<WowComponent> {
    val components = MountedComponents
    return (0 until components.Count).map { components[it] }
}

internal fun <T> System.Collections.Generic.List<T>.asItems(): List<T> = (0 until Count).map { this[it] }
