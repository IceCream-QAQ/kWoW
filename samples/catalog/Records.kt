package samples.catalog

import wowui.kotlin.*
import wowui.kotlin.antdesign.*

internal class Records : Demo(
    "/table", "table-2", "表格与列表", "Tables and lists",
    "点击 ID 或气温排序，点击行选择站点。", "Sort by ID or temperature and select a station.",
    "Table List Pagination Empty",
    """
    AntTable({ stations }, key = { it.id }) {
        column("id", "ID", compare = { a, b -> a.id - b.id }) { it.id.toString() }
    }
    AntPagination(stations.size, ::page, 4)
    """
) {
    data class Station(val id: Int, val name: String, val temp: Int)
    private val stations by lazy { (1..10000).map { Station(it, "Lighthouse ${it.toString().padStart(4, '0')}", 15 + it * 7 % 18) } }
    private var page by state(1)
    private var picked by state(0)
    private var empty by state(false)
    override fun UiScope.render(p: Look) {
        panel(p, p.t("观测站 · 10,000 条记录", "Observatories · 10,000 rows")) {
            AntTable({ stations }, key = { it.id }, height = 200) {
                column("id", "ID", 132, compare = { a, b -> a.id.compareTo(b.id) }) { it.id.toString() }
                column("name", p.t("站点", "Station"), 258) { it.name }
                column("temp", p.t("气温", "Temperature"), 208, compare = { a, b -> a.temp - b.temp }) { "${it.temp} °C" }
                column("status", p.t("状态", "Status"), 196) { if (it.temp > 29) p.t("高温", "Warm") else p.t("正常", "Normal") }
            }.Configure { table ->
                table.Zebra = true
                table.OnRowClick = { row, _ -> picked = row.id }
            }
            note(p) { p.t("当前选择", "Selection") + "   " + (if (picked == 0) "—" else "#$picked") }.id("row-selection")
        }
        panel(p, p.t("分页列表", "Paged list")) {
            AntCheckbox(p.t("空数据", "No data"), ::empty)
            If({ empty }, {
                AntEmpty(p.t("暂无记录", "No observations"))
            }, {
                AntList({ stations.subList((page - 1) * 4, page * 4) }, { it.id }) { "${it.name}     ${it.temp} °C" }
                AntPagination(stations.size, ::page, 4)
            })
        }
    }
}
