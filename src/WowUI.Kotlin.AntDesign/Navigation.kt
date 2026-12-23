package wowui.kotlin.antdesign

import WowUI.AntDesign.AntAnchorItem
import WowUI.AntDesign.AntBreadcrumbItem
import WowUI.AntDesign.AntDropdownTrigger
import WowUI.AntDesign.AntMenuClickInfo
import WowUI.AntDesign.AntMenuItem
import WowUI.AntDesign.AntMenuMode
import WowUI.AntDesign.AntStepItem
import WowUI.Controls.ScrollViewController
import wowui.kotlin.UiScope
import wowui.kotlin.children
import kotlin.reflect.KMutableProperty0

fun UiScope.AntAnchor(items: List<AntAnchorItem>, selected: KMutableProperty0<String>) =
    component(WowUI.AntDesign.AntAnchor()).Configure { anchor ->
        anchor.Items = items.antItems()
        anchor.OnChange = { selected.set(it) }
    }.Bind { it.ActiveKey = selected.get() }

fun UiScope.AntBreadcrumb(items: List<AntBreadcrumbItem>, onClick: (AntBreadcrumbItem) -> Unit = {}) =
    component(WowUI.AntDesign.AntBreadcrumb()).Configure { crumb ->
        crumb.OverlayManager = antWindow()?.Overlays
        crumb.Items = items.antItems()
        crumb.OnItemClick = { onClick(it) }
    }

fun UiScope.AntMenu(items: List<AntMenuItem>, selected: KMutableProperty0<List<String>>,
                    mode: AntMenuMode = AntMenuMode.Vertical) =
    component(WowUI.AntDesign.AntMenu()).Configure { menu ->
        menu.Mode = mode
        menu.Items = items.antItems()
        menu.OnSelect = { selected.set(it.values()) }
    }.Bind { it.SelectedKeys = selected.get().antItems() }

fun UiScope.AntDropdown(items: List<AntMenuItem>, onSelect: (AntMenuClickInfo) -> Unit,
                        content: UiScope.() -> Unit) =
    component(WowUI.AntDesign.AntDropdown()).Configure { drop ->
        antWindow()?.let { drop.OverlayManager = it.Overlays; drop.ViewportRect = it.viewport() }
        drop.Trigger = AntDropdownTrigger.Click
        drop.MenuItems = items.antItems()
        drop.OnMenuClick = { onSelect(it) }
    }.children(content)

fun UiScope.AntDropdownButton(label: String, items: List<AntMenuItem>, onSelect: (AntMenuClickInfo) -> Unit,
                              action: () -> Unit) =
    component(WowUI.AntDesign.AntDropdownButton()).Configure { button ->
        antWindow()?.let { button.OverlayManager = it.Overlays; button.ViewportRect = it.viewport() }
        button.MenuItems = items.antItems()
        button.Text = label
        button.OnMenuClick = { onSelect(it) }
        button.OnClick = { action() }
    }

fun UiScope.AntPagination(total: Int, page: KMutableProperty0<Int>, pageSize: Int = 10) =
    component(WowUI.AntDesign.AntPagination()).Configure { pages ->
        require(pageSize > 0 && total >= 0)
        pages.Total = total
        pages.PageSize = pageSize
        pages.ShowSizeChanger = false
        pages.OnChange = { next, _ -> page.set(next) }
    }.Bind { it.Current = page.get() }

fun UiScope.AntSteps(items: List<AntStepItem>, current: KMutableProperty0<Int>) =
    component(WowUI.AntDesign.AntSteps()).Configure { steps ->
        steps.Items = items.antItems()
        steps.OnChange = { current.set(it) }
    }.Bind { it.Current = current.get() }

fun UiScope.AntBackTop(target: ScrollViewController? = null, threshold: Int = 400, action: () -> Unit = {}) =
    component(WowUI.AntDesign.AntBackTop()).Configure {
        it.TargetScrollView = target
        it.VisibilityHeight = threshold.toFloat()
        it.OnClick = { action() }
    }
