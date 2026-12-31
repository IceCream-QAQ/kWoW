import shadcn.kwow.*
import wowui.kotlin.*
import wowui.kotlin.hosting.application

private data class Reading(val day: String, val web: Int, val desktop: Int)

private class WeeklyReport : View() {
    private val records = listOf(
        Reading("周一", 82, 44), Reading("周二", 66, 59), Reading("周三", 134, 78),
        Reading("周四", 98, 75), Reading("周五", 146, 109), Reading("周六", 119, 61), Reading("周日", 92, 52)
    )
    private var range by state("week")
    private var saved by state(false)
    private var step by state(2)

    override fun body() = ui {
        VStack(16) {
            HStack(10) {
                Text("观测站周报").fontSize(23).fontWeight(650)
                Badge("示例数据", Variant.Secondary)
                Spacer()
                Select(::range, listOf(Option("week", "本周"), Option("weekday", "工作日")),
                    renderValue = { chosen -> Text(chosen.single().label) }, contentProps = { Width = 136f })
                    .style { Width(112f) }
            }
            Separator()
            VStack(16) {
                VStack(14) {
                    Dynamic {
                        val rows = if (range == "week") records else records.take(5)
                        Card("访问量", "按平台统计每日访问次数") {
                            ChartContainer(rows, listOf(
                                ChartSeries<Reading>("web", "网页", Color("#292929")) { it.web.toFloat() },
                                ChartSeries<Reading>("desktop", "桌面", Color("#a3a3a3")) { it.desktop.toFloat() }
                            ), label = { it.day }, height = 114, legendProps = { Gap = 18f })
                        }
                        Table(rows, stickyHeader = true, maxHeight = 350) {
                            TableColumnGroup("日期") {
                                TableColumn("星期", width = 110, fixedSide = FixedColumn.Left) { it.day }
                            }
                            TableColumnGroup("访问次数") {
                                TableColumn("网页", sortable = true) { it.web.toString() }
                                TableColumn("桌面", sortable = true) { it.desktop.toString() }
                                TableColumn("总计", sortable = true) { (it.web + it.desktop).toString() }
                            }
                        }
                    }
                }.width(480)
                VStack(14) {
                    Card("生成进度") {
                        Stepper(::step) {
                            StepperItem(1, "汇总")
                            StepperItem(2, "核对")
                            StepperItem(3, "完成")
                        }
                        Progress(if (step == 3) 100f else step * 33f, renderValue = { p -> Text(p.percent.toInt().toString() + "%") })
                    }
                    Card("导出设置") {
                        Questionnaire(items = listOf(
                            QuestionItem("formats", "需要哪些格式？", multiple = true,
                                choices = listOf(QuestionChoice("csv", "CSV 表格", defaultChecked = true),
                                    QuestionChoice("pdf", "PDF 报告"), QuestionChoice("png", "PNG 图片"))),
                            QuestionItem("note", "备注", inputProps = QuestionInput(placeholder = "填写说明"))
                        ), onSubmit = { step = 3; saved = true })
                    }
                    Card("筛选示例") {
                        CodeBlock(lines = listOf(
                            CodeLine(listOf(CodeToken("val ", Color("#2563eb")), CodeToken("rows = records"))),
                            CodeLine(listOf(CodeToken("    .filter { it.web > 100 }")), LineVariant.Added)
                        ), lineNumbers = true)
                    }
                    Label("", muted = true).Bind { it.Text = if (saved) "已保存本次导出偏好" else "仅供本地预览，提交不会创建文件。" }
                }.expanded()
            }.style { FlexRow() }
        }.fillWidth().fillHeight().padding(24).background(Color.white)
    }
}
fun main(args: Array<String>) {
    application(args) {
        builder.shadcn()
        window("周报") {
            size(900, 772)
            content { WeeklyReport() }
        }
    }
}
