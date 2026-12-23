package wowui.kotlin.antdesign

import System.Collections.Generic.List as ClrList
import System.Collections.Generic.IReadOnlyList
import System.IDisposable
import System.Threading.ThreadLocal
import WowUI.AntDesign.AntConfigContext
import WowUI.AntDesign.ConfigProvider
import WowUI.Core.ActionDisposable
import WowUI.Core.LayoutRect
import WowUI.Core.WowComponent
import WowUI.Hosting.IWowUIDesignSystem
import WowUI.Hosting.WowUIContext
import WowUI.Reactive.ReactiveScheduler
import WowUI.Style.IThemeAlgorithm
import WowUI.Style.ThemeAlgorithm
import WowUI.Style.ThemeConfig

/** Convert Kotlin collections to the CLR list contract used by Ant Design. */
fun <T> Iterable<T>.antItems(): ClrList<T> {
    val result = ClrList<T>()
    for (item in this) result.Add(item)
    return result
}

internal fun <T> IReadOnlyList<T>.values(): List<T> = List(Count) { this[it] }

private val windows = ThreadLocal<MutableList<WowUIContext>?>()

/** Each secondary window has its own scheduler. Detach releases the window and its overlays. */
class AntWindowServices : IWowUIDesignSystem {
    override val Name: String get() = "kWoW"
    override fun Attach(context: WowUIContext): IDisposable {
        val active = windows.Value ?: mutableListOf<WowUIContext>().also { windows.Value = it }
        active.add(context)
        return ActionDisposable { active.remove(context) }
    }
    override fun ApplyTheme(context: WowUIContext, rootComponent: WowComponent?) {}
}

fun antWindow(): WowUIContext? =
    windows.Value?.lastOrNull { it.Scheduler === ReactiveScheduler.Current }

internal fun WowUIContext.viewport() = LayoutRect(0f, 0f, ViewportWidth, ViewportHeight)

fun antProvider(): ConfigProvider? {
    val window = antWindow() ?: return null
    return AntConfigContext.TryGetCurrent(window.Arena)?.Provider
}

fun antTheme(dark: Boolean = false, compact: Boolean = false): ThemeConfig {
    val algorithms = ClrList<IThemeAlgorithm>()
    algorithms.Add(if (dark) ThemeAlgorithm.Dark else ThemeAlgorithm.Default)
    if (compact) algorithms.Add(ThemeAlgorithm.Compact)
    val config = ThemeConfig()
    config.Algorithms = algorithms
    return config
}
