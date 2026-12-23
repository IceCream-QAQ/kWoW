package wowui.kotlin.icons

import WowUI.Lucide.Icons.Catalog.LucideIconCatalog
import WowUI.Lucide.Icons.LucideIcon
import WowUI.Lucide.Icons.LucideIconData
import kotlin.clr.byref
import wowui.kotlin.Color
import wowui.kotlin.UiScope

/** Name lookup opts into the full WowUI catalog. Typed icons can skip it. */
object Icons {
    val names: List<String> by lazy {
        val names = LucideIconCatalog.AllIconNames
        List(names.Count) { names[it] }
    }

    fun find(name: String): LucideIconData? {
        var result: LucideIconData? = null
        return if (LucideIconCatalog.TryGet(name, byref(result))) result else null
    }

    operator fun get(name: String): LucideIconData =
        requireNotNull(find(name)) { "Unknown Lucide icon: $name" }
}

fun UiScope.Icon(data: LucideIconData, size: Int = 20, color: Color? = null) =
    component(LucideIcon()).Configure {
        it.Icon = data
        it.Size = size.toFloat()
        it.Color = color?.native
    }

fun UiScope.Icon(name: String, size: Int = 20, color: Color? = null) =
    Icon(Icons[name], size, color)

fun UiScope.Icon(name: () -> String, size: Int = 20, color: Color? = null) =
    component(LucideIcon()).Configure {
        it.Size = size.toFloat()
        it.Color = color?.native
    }.Bind { it.Icon = Icons[name()] }
