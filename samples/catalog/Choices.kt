package samples.catalog

import System.DateOnly
import System.TimeOnly
import WowUI.AntDesign.AntCascaderOption
import WowUI.AntDesign.AntCheckboxOption
import WowUI.AntDesign.AntIconName
import WowUI.AntDesign.AntRadioOption
import WowUI.AntDesign.AntSegmentedOption
import WowUI.AntDesign.AntTransferItem
import WowUI.AntDesign.AntTreeNode
import WowUI.Style.ColorRgba
import wowui.kotlin.*
import wowui.kotlin.antdesign.*

internal class Choices : Demo(
    "/choices", "list-checks", "选择与评分", "Choices and rating",
    "选择巡检时段、任务与标记颜色，观察下方的绑定值。", "Pick a shift, jobs and marker color. Watch the bound values change.",
    "Radio RadioGroup CheckboxGroup Segmented ColorPicker Rate Cascader TreeSelect",
    """
    AntRadioGroup(shifts, ::shift)
    AntCheckboxGroup(jobs, ::chosen)
    AntRate(::rating, allowHalf = true)
    """
) {
    private var radio by state(false)
    private var shift by state("am")
    private var chosen by state(listOf("light"))
    private var mode by state("sea")
    private var rating by state(3.5f)
    private var color by state<ColorRgba?>(Color.blue.native)
    private var branch by state(listOf("north", "cape"))
    private var trees by state(listOf("bay"))

    override fun UiScope.render(p: Look) {
        val morning = p.t("上午", "Morning")
        val evening = p.t("下午", "Afternoon")
        HStack(spacing = 16) {
            panel(p, p.t("单选与多选", "Single and multiple")) {
                AntRadio(p.t("优先任务", "Priority"), ::radio)
                AntRadioGroup(listOf(AntRadioOption("am", morning, false), AntRadioOption("pm", evening, false)), ::shift)
                AntCheckboxGroup(listOf(
                    AntCheckboxOption("light", p.t("航标", "Beacon"), false),
                    AntCheckboxOption("wind", p.t("风力", "Wind"), false),
                    AntCheckboxOption("tide", p.t("潮汐", "Tide"), false)
                ), ::chosen)
                AntSegmented(listOf(AntSegmentedOption("sea", p.t("海面", "Sea"), AntIconName.None, false),
                    AntSegmentedOption("land", p.t("陆地", "Land"), AntIconName.None, false)), ::mode)
                note(p) { "$shift   ·   $mode   ·   " + chosen.joinToString() }
            }.width(0).expanded().height(266)
            panel(p, p.t("颜色与评分", "Color and rating")) {
                AntColorPicker(::color)
                VStack {}.height(36).cornerRadius(8).background { Color(color ?: Color.gray.native) }
                AntRate(::rating, allowHalf = true)
                note(p) { (color?.ToHex() ?: "—") + "     $rating / 5" }
            }.width(0).expanded().height(266)
        }
        panel(p, p.t("层级选择", "Hierarchical choices")) {
            val sub = listOf(AntCascaderOption("cape", p.t("北岬", "Cape"), null, false),
                AntCascaderOption("beach", p.t("沙滩", "Beach"), null, false))
            AntCascader(listOf(AntCascaderOption("north", p.t("北岸", "North"), sub.antItems(), false),
                AntCascaderOption("bay", p.t("月湾", "Bay"), null, false)), ::branch)
            AntTreeSelect(stations(p), ::trees)
            note(p) { branch.joinToString(" / ") + "      " + trees.joinToString() }
        }
    }
}

internal class Dates : Demo(
    "/dates", "calendar-days", "日期与时间", "Date and time",
    "选择出发时间，再调整日历和巡检范围。", "Set a departure time, choose a day and edit both ranges.",
    "Calendar DatePicker TimePicker RangePicker TimeRangePicker",
    """
    AntDatePicker(::date)
    AntRangePicker(::start, ::end)
    AntTimeRangePicker(::from, ::until)
    """
) {
    var day by state(DateOnly(2026, 6, 12))
    var date by state<DateOnly?>(DateOnly(2026, 6, 12))
    var time by state<TimeOnly?>(TimeOnly(8, 30))
    var start by state<DateOnly?>(DateOnly(2026, 6, 11))
    var end by state<DateOnly?>(DateOnly(2026, 6, 15))
    var from by state<TimeOnly?>(TimeOnly(8, 0))
    var until by state<TimeOnly?>(TimeOnly(17, 30))

    private fun dayLabel(value: DateOnly?) = value?.ToString("yyyy-MM-dd") ?: "…"
    private fun timeLabel(value: TimeOnly?) = value?.ToString("HH:mm") ?: "…"

    override fun UiScope.render(p: Look) {
        HStack(spacing = 16) {
            panel(p, p.t("日期和时刻", "Point in time")) {
                AntDatePicker(::date)
                AntTimePicker(::time)
                note(p) { "${dayLabel(date)}    ${timeLabel(time)}" }
            }.width(0).expanded().height(214)
            panel(p, p.t("日期和时间范围", "Ranges")) {
                AntRangePicker(::start, ::end)
                AntTimeRangePicker(::from, ::until)
                note(p) { "${dayLabel(start)}  —  ${dayLabel(end)}" }.id("date-range")
                note(p) { "${timeLabel(from)}  —  ${timeLabel(until)}" }.id("time-range")
            }.width(0).expanded().height(214)
        }
        panel(p, p.t("日历", "Calendar")) {
            AntCalendar(::day)
            Text { dayLabel(day) }.id("calendar-date").foregroundColor(p.accent)
        }
    }
}

private fun stations(p: Look): List<AntTreeNode> {
    val children = listOf("bay" to p.t("月湾", "Moon Bay"), "cape" to p.t("北岬", "North Cape")).map {
        AntTreeNode(it.first, it.second, null, false, false, true, true, AntIconName.File)
    }
    return listOf(AntTreeNode("area", p.t("沿海站点", "Coastal stations"), children.antItems(),
        false, false, true, false, AntIconName.Folder))
}

internal class Trees : Demo(
    "/tree", "folder-tree", "树形与穿梭", "Trees and transfer",
    "展开目录，选择站点，或把检查项目移动到右侧。", "Expand folders, select a station or move checklist entries to the right.",
    "Tree DirectoryTree Transfer",
    """
    AntTree(nodes, ::selected, expandAll = true)
    AntTransfer(items, ::target)
    """
) {
    private var selected by state(listOf("bay"))
    private var directory by state("—")
    private var keys by state(listOf("A"))
    override fun UiScope.render(p: Look) {
        val nodes = stations(p)
        HStack(spacing = 16) {
            panel(p, p.t("树形控件", "Tree")) {
                AntTree(nodes, ::selected, true).Configure { it.ShowLine = true; it.ShowIcon = true }
                note(p) { selected.joinToString() }
            }.width(0).expanded().height(188)
            panel(p, p.t("目录树", "Directory")) {
                AntDirectoryTree(nodes, true) { directory = it.joinToString() }
                note(p) { directory }
            }.width(0).expanded().height(188)
        }
        panel(p, p.t("穿梭框", "Transfer")) {
            val items = listOf("A", "B", "C", "D", "E").map {
                AntTransferItem(it, p.t("观测点 ", "Station ") + it, null, false)
            }
            AntTransfer(items, ::keys).Configure {
                it.SourceTitle = p.t("可选站点", "Available")
                it.TargetTitle = p.t("已选站点", "Selected")
            }
            note(p) { keys.joinToString() }
        }
    }
}
