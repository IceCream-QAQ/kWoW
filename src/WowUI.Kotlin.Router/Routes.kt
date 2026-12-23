package wowui.kotlin.router

import WowUI.Core.WowComponent
import WowUI.Hosting.IWowUIBuilder
import WowUI.Router.*
import wowui.kotlin.UiScope

@DslMarker
annotation class RoutesDsl

@RoutesDsl
class Routes internal constructor(private val table: RouteTableBuilder) {
    /** Entry configuration exposes native guards, metadata and child routes. */
    fun route(path: String, configure: RouteEntryBuilder.() -> Unit = {},
              page: (RouteActivationContext) -> WowComponent) {
        table.Map(path, { context: RouteActivationContext -> page(context) }, { it.configure() })
    }

    fun redirect(from: String, to: String) {
        table.MapRedirect(from, to, null)
    }

    fun fallback(page: (RouteActivationContext) -> WowComponent) {
        table.MapFallback { context: RouteActivationContext -> page(context) }
    }
}

fun RouteEntryBuilder.children(content: Routes.() -> Unit) {
    Children { Routes(it).content() }
}

fun routes(content: Routes.() -> Unit): RouteTable {
    val table = RouteTableBuilder()
    Routes(table).content()
    return table.Build()
}

/** The application owns the router. RouterLink and RouterOutlet resolve it in their window. */
fun IWowUIBuilder.router(initial: String = "/", content: Routes.() -> Unit) {
    RouterHostingExtensions.UseRouter<IWowUIBuilder>(this, routes(content)) { it.InitialPath = initial }
}

fun UiScope.RouterLink(label: String, to: String, exact: Boolean = false,
                       replace: Boolean = false, router: WowRouter? = null) =
    node(RouterUi.Link(to, label, exact, replace, router))

fun UiScope.RouterOutlet(router: WowRouter? = null, transitionMs: Int = 0) =
    node(RouterUi.Outlet(router, null, null, transitionMs.toFloat()))
