package samples.catalog

import WowUI.AntDesign.AntAvatarItem
import WowUI.AntDesign.AntCollapseItem
import WowUI.AntDesign.AntDescriptionItem
import WowUI.AntDesign.AntIconName
import WowUI.AntDesign.AntTimelineItem
import WowUI.AntDesign.AntTagColor
import wowui.kotlin.*
import wowui.kotlin.antdesign.*

internal class Cards : Demo(
    "/cards", "panels-right-bottom", "卡片与标签", "Cards and tags",
    "点击关注标签、展开折叠面板，查看站点信息。", "Toggle the tag and expand panels to inspect the station.",
    "Card CardGrid CardMeta Avatar AvatarGroup Badge BadgeRibbon CheckableTag Descriptions Collapse Timeline",
    """
    AntCard("Cape Light") {
        AntCardMeta("Team", "North sector", "CL")
        AntCheckableTag("Follow", ::following)
    }
    """
) {
    private var following by state(true)
    private var active by state(listOf("first"))
    private var visits by state(5)

    override fun UiScope.render(p: Look) {
        val team = listOf("AL", "KY", "MO", "SN", "KC")
        val colors = listOf("#2668bc", "#458473", "#bd6c43", "#53638c", "#82489c")
        HStack(spacing = 16) {
            panel(p, p.t("巡检小组", "Inspection team")) {
                AntSpace(24) {
                    AntBadge(visits) {
                        AntAvatar("CL", background = p.accent).Configure { it.OnClick = { visits++ } }
                    }.Bind { it.Count = visits }
                    AntAvatarGroup(team.mapIndexed { i, name ->
                        AntAvatarItem(name, name, AntIconName.None, Color(colors[i]).native)
                    }, 3)
                }
                AntCardMeta(p.t("北岬灯塔", "Cape Light"), "35° 42′ N   /   CL–01", "N")
                AntSpace {
                    AntTag(p.t("运行中", "Online"), AntTagColor.Success)
                    AntCheckableTag(p.t("关注", "Follow"), ::following)
                }
            }.width(0).expanded().height(230)
            VStack {
                AntBadgeRibbon(p.t("已巡检", "Checked")) {
                    AntCard(p.t("设备档案", "Equipment")) {
                        AntCardGrid {
                            AntDescriptions(listOf(
                                AntDescriptionItem("lens", p.t("镜头", "Lens"), "Fresnel", 1),
                                AntDescriptionItem("range", p.t("射程", "Range"), "18 nmi", 1),
                                AntDescriptionItem("cycle", p.t("周期", "Period"), "12 s", 1),
                                AntDescriptionItem("power", p.t("功率", "Power"), "120 W", 1)
                            ))
                        }
                    }
                }
            }.width(0).expanded()
        }
        panel(p, p.t("详情与时间线", "Details and timeline")) {
            AntCollapse(listOf(
                AntCollapseItem("first", p.t("值班记录", "Watch log"), p.t("航标灯运转正常。", "Beacon operating normally."), null, false, true),
                AntCollapseItem("next", p.t("维护计划", "Maintenance"), p.t("下周清理镜面。", "Clean the lens next week."), null, false, true)
            ), ::active)
            AntTimeline(listOf(
                AntTimelineItem("a", p.t("出发", "Departed"), "07:20", "blue", AntIconName.None),
                AntTimelineItem("b", p.t("完成巡检", "Completed inspection"), "08:45", "green", AntIconName.None)
            ))
        }
    }
}
