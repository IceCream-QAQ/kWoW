package samples.catalog

import WowUI.AntDesign.AntButtonType
import WowUI.AntDesign.AntControlSize
import WowUI.AntDesign.AntFloatButtonGroupTrigger
import WowUI.AntDesign.AntIconName
import WowUI.AntDesign.AntLocale
import WowUI.AntDesign.AntTypographyType
import wowui.kotlin.*
import wowui.kotlin.antdesign.*

internal class Basics : Demo(
    "/basics", "type", "按钮与排版", "Buttons and type",
    "试用不同层级的文字与操作，点击任一按钮可查看响应。", "Compare text styles and try each action.",
    "Title Text Paragraph Icon Button Link FloatButton FloatButtonGroup BackTop",
    """
    AntTitle("Cape Light", 3)
    AntText("35° 42′ N", AntTypographyType.Secondary)
    AntButton("Save", AntButtonType.Primary) { saved++ }
    """
) {
    private var action by state("—")
    private var saved by state(0)

    override fun UiScope.render(p: Look) {
        panel(p, p.t("文字层次", "Typography")) {
            AntTitle(p.t("灯塔巡检手记", "Lighthouse logbook"), 3)
            AntText("CAPE LIGHT   /   35° 42′ N", AntTypographyType.Secondary)
            AntParagraph(p.t("出发前检查电池、镜头与航标灯，沿海岸线记录今天的能见度。",
                "Check the batteries, lenses and beacons before recording visibility along the coast."))
            AntLink(p.t("阅读巡检说明", "Read instructions")) { action = p.t("记录日期、站点与风速", "Record date, site and wind") }
        }
        panel(p, p.t("主要与次要操作", "Actions")) {
            AntSpace(12) {
                AntButton(p.t("保存", "Save"), AntButtonType.Primary) { saved++; action = "Save" }
                    .Configure { it.Icon = AntIconName.Check }
                AntButton(p.t("预览", "Preview")) { action = "Preview" }
                AntButton(p.t("新建", "Create"), AntButtonType.Dashed) { action = "Create" }
                AntButton(p.t("删除", "Delete")) { action = "Delete" }.Configure { it.Danger = true }
                AntButton(p.t("禁用", "Disabled")) { action = "Disabled" }.Configure { it.Disabled = true }
            }
            HStack(spacing = 8) {
                AntIcon(AntIconName.CheckCircle, 18, Color.green)
                note(p) { p.t("最近操作", "Last action") + "  $action      " + p.t("保存次数", "Saves") + "  $saved" }
            }
        }
        panel(p, p.t("悬浮操作", "Floating actions")) {
            HStack(spacing = 24) {
                AntFloatButton(AntIconName.Heart) { action = "Favorite" }
                AntFloatButtonGroup(AntFloatButtonGroupTrigger.None) {
                    AntFloatButton(AntIconName.Edit) { action = "Edit" }
                    AntFloatButton(AntIconName.ShareAlt) { action = "Share" }
                }
                AntBackTop(threshold = 0) {
                    action = "Back to top"
                    p.scrollToTop()
                }
            }
        }
    }
}

internal class Layouts : Demo(
    "/layout", "panels-top-left", "布局与栅格", "Layout and grid",
    "拖动分隔条调整面板宽度，对比 24 栅格和瀑布流。", "Drag the splitter and compare grid and masonry layouts.",
    "Space SpaceCompact Flex Row Col Splitter SplitterPanel Masonry",
    """
    AntRow(gutter = 12) {
        AntCol(8) { Text("8 / 24") }
        AntCol(16) { Text("16 / 24") }
    }
    """
) {
    private var scale by state(100)
    private var split by state(300)

    private fun UiScope.block(p: Look, label: String, high: Boolean = false) =
        VStack { Text(label).foregroundColor(if (high) Color.white else p.accent).bold() }
            .height(42).centered().background(if (high) Color("#1969cc") else p.tint).cornerRadius(6)

    override fun UiScope.render(p: Look) {
        panel(p, p.t("间距与紧凑排列", "Space and compact groups")) {
            AntFlex(18) {
                AntSpaceCompact {
                    AntButton("−") { scale = maxOf(25, scale - 25) }
                    AntButton("100%") { scale = 100 }
                    AntButton("+") { scale = minOf(400, scale + 25) }
                }
                AntSpace { AntText(p.t("缩放", "Zoom")); Text { "$scale%" }.foregroundColor(p.accent) }
            }
            AntRow(10) {
                AntCol(6) { block(p, "6") }
                AntCol(8) { block(p, "8", true) }
                AntCol(10) { block(p, "10") }
            }
        }
        panel(p, p.t("分隔面板", "Resizable panels")) {
            VStack {
                AntSplitter(720) {
                    AntSplitterPanel(300, 100, true) { block(p, p.t("目录", "Contents")) }
                    AntSplitterPanel(min = 160) { block(p, p.t("工作区", "Workspace"), true) }
                }.Configure { it.OnResize = { sizes -> split = sizes[0].toInt() } }
            }.width(720).height(66)
            note(p) { p.t("左侧宽度", "Left panel") + "  $split px" }
        }
        panel(p, p.t("瀑布流", "Masonry")) {
            AntMasonry(listOf(84, 48, 66, 76, 58, 42), height = { it }) { h ->
                block(p, "$h px", h > 70).height(h)
            }
        }
    }
}

internal class Shell : Demo(
    "/window", "app-window", "窗口与页面", "App layout",
    "在嵌入式窗口中收起侧栏，切换局部控件尺寸。", "Collapse the sidebar and change the local control size.",
    "Layout LayoutSider LayoutHeader LayoutContent LayoutFooter WindowTitleBar Affix ConfigProvider",
    """
    AntLayout(hasSider = true) {
        AntLayoutSider(180, collapsible = true) { Text("Menu") }
        AntLayoutContent { Text("Workspace") }
    }
    """
) {
    private var small by state(true)
    private var collapsed by state(false)

    override fun UiScope.render(p: Look) {
        panel(p, p.t("窗口预览", "Window preview")) {
            AntWindowTitleBar("kWoW / Cape Light", AntIconName.Appstore).Configure {
                it.ShowClose = false
                it.ShowMaximize = false
                it.ShowMinimize = false
            }
            VStack {
                AntLayout(hasSider = true) {
                    AntLayoutSider(160, collapsible = true) {
                        VStack(spacing = 18) {
                            Text(p.t("工作台", "Home")).foregroundColor(Color.white)
                            Text(p.t("站点", "Sites")).foregroundColor(Color.white)
                        }.padding(14)
                    }.Configure { it.OnCollapse = { value, _ -> collapsed = value } }
                        .Bind { it.Collapsed = collapsed }
                    AntLayout {
                        AntLayoutHeader { Text(p.t("灯塔管理", "Beacon manager")).foregroundColor(Color.white) }
                        AntLayoutContent {
                            VStack(spacing = 8) {
                                Text(p.t("巡检计划", "Inspection plan")).font(Font.headline).bold().foregroundColor(p.ink)
                                Text("07:30   ·   Cape Light").foregroundColor(p.muted)
                            }.padding(20)
                        }
                        AntLayoutFooter { Text("kWoW   /   WowUI").foregroundColor(p.muted) }
                    }
                }
            }.height(246)
        }
        panel(p, p.t("局部配置与固钉", "Local settings and affix")) {
            HStack(spacing = 24) {
                AntSwitch(::small)
                Text(p.t("紧凑尺寸", "Small controls")).foregroundColor(p.ink)
                Dynamic {
                    AntConfigProvider(locale = AntLocale.FromCulture(p.t("zh-CN", "en-US")),
                        size = if (small) AntControlSize.Small else AntControlSize.Large) {
                        AntButton(p.t("切换尺寸", "Resize")) { small = !small }
                    }
                }
                AntAffix(4) { AntTag(p.t("固定标签", "Affixed tag")) }
            }
        }
    }
}
