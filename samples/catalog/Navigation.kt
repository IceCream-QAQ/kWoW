package samples.catalog

import WowUI.AntDesign.AntAnchorItem
import WowUI.AntDesign.AntAnchorDirection
import WowUI.AntDesign.AntBreadcrumbItem
import WowUI.AntDesign.AntIconName
import WowUI.AntDesign.AntMenuItem
import WowUI.AntDesign.AntMenuItemKind
import WowUI.AntDesign.AntMenuMode
import WowUI.AntDesign.AntStepItem
import wowui.kotlin.*
import wowui.kotlin.antdesign.*

internal class Navigation : Demo(
    "/navigation", "waypoints", "导航与步骤", "Navigation",
    "点击菜单或锚点切换站点，体验不同的操作入口。", "Choose a station with the menu or anchors and try the action menus.",
    "Anchor Breadcrumb Menu Dropdown DropdownButton Steps Tabs",
    """
    AntMenu(items, ::selection, AntMenuMode.Horizontal)
    AntSteps(steps, ::step)
    AntTabs(tabs, ::active)
    """
) {
    var selected by state(listOf("north"))
    var anchor: String
        get() = selected.firstOrNull() ?: "north"
        set(value) { selected = listOf(value) }
    private var action by state("—")
    private var step by state(1)
    private var active by state("wind")

    override fun UiScope.render(p: Look) {
        val names = listOf("north" to p.t("北岬", "North Cape"), "bay" to p.t("月湾", "Moon Bay"), "east" to p.t("东屿", "East Island"))
        val choices = names.map { (key, name) ->
            AntMenuItem(key, name, AntIconName.Home, false, false, AntMenuItemKind.Item, null)
        }
        panel(p, p.t("站点导航", "Stations")) {
            AntBreadcrumb(listOf(
                AntBreadcrumbItem(p.t("首页", "Home"), "/", AntIconName.Home, null, null),
                AntBreadcrumbItem(p.t("海岸", "Coast"), "/coast", AntIconName.None, null, null)
            )) { action = it.Title }
            AntMenu(choices, ::selected, AntMenuMode.Horizontal)
            AntAnchor(names.map { (key, name) -> AntAnchorItem(key, "#$key", name, null) }, ::anchor)
                .Configure { it.Direction = AntAnchorDirection.Horizontal }
            HStack(spacing = 18) {
                AntDropdown(choices, { anchor = it.Key; action = it.Key }) {
                    Text(p.t("切换站点  ▾", "Choose site  ▾")).foregroundColor(p.accent).padding(12, 7)
                }
                AntDropdownButton(p.t("定位", "Locate"), choices, { anchor = it.Key; action = it.Key }) { action = anchor }
                note(p) { p.t("最近操作", "Last action") + "  " + action }
            }
        }
        panel(p, p.t("巡检流程", "Inspection workflow")) {
            val steps = listOf(p.t("准备", "Prepare"), p.t("巡检", "Inspect"), p.t("归档", "Archive"))
            AntSteps(steps.map { AntStepItem(it, null, null, AntIconName.None, null, false) }, ::step)
            AntSpace {
                AntButton(p.t("上一步", "Previous")) { step-- }.Bind { it.Disabled = step == 0 }
                AntButton(p.t("下一步", "Next")) { step++ }.Bind { it.Disabled = step == 2 }
            }
            AntTabs(listOf(
                tab("wind", p.t("风速", "Wind"), "12 km/h"),
                tab("water", p.t("水温", "Water"), "21 °C"),
                tab("air", p.t("湿度", "Humidity"), "64%")
            ), ::active)
        }
    }
}
