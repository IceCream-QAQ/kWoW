package wowui.kotlin.antdesign

import System.Collections.Generic.IComparer
import WowUI.AntDesign.AntTableColumn
import WowUI.AntDesign.AntTabItem
import wowui.kotlin.UiScope
import kotlin.reflect.KMutableProperty0

fun tab(key: String, label: String, content: String, disabled: Boolean = false): AntTabItem {
    val tab = AntTabItem()
    tab.Key = key
    tab.Label = label
    tab.ContentText = content
    tab.Disabled = disabled
    return tab
}

fun UiScope.AntTabs(items: List<AntTabItem>, selected: KMutableProperty0<String>) =
    component(WowUI.AntDesign.AntTabs()).Configure {
        it.Items = items.antItems()
        it.OnChange = { key -> selected.set(key) }
    }.Bind { it.ActiveKey = selected.get() }

private class ColumnComparer<T>(val order: (T, T) -> Int) : IComparer<T> {
    override fun Compare(x: T?, y: T?): Int = when {
        x == null -> if (y == null) 0 else -1
        y == null -> 1
        else -> order(x, y)
    }
}

class TableColumns<T> internal constructor() {
    internal val columns = mutableListOf<AntTableColumn<T>>()

    fun column(key: String, title: String, width: Int = 160, compare: ((T, T) -> Int)? = null,
               text: (T) -> String) {
        require(key.isNotBlank() && columns.none { it.Key == key }) { "Column keys must be unique and non-blank" }
        val item = AntTableColumn<T>()
        item.Key = key
        item.Title = title
        item.Width = width.toFloat()
        item.TextSelector = { text(it) }
        if (compare != null) item.Comparer = ColumnComparer(compare)
        columns.add(item)
    }
}

fun <T, K : Any> UiScope.AntTable(rows: () -> List<T>, key: (T) -> K, height: Int = 240,
                                 columns: TableColumns<T>.() -> Unit) =
    component(WowUI.AntDesign.AntTable<T, K>()).Configure { table ->
        table.Columns = TableColumns<T>().apply(columns).columns.antItems()
        table.KeySelector = { key(it) }
        table.BodyHeight = height.toFloat()
    }.Bind { it.DataSource = rows().antItems() }

fun <T, K : Any> UiScope.AntList(items: () -> List<T>, key: (T) -> K, text: (T) -> String) =
    component(WowUI.AntDesign.AntList<T, K>()).Configure { list ->
        list.KeySelector = { key(it) }
        list.TextSelector = { text(it) }
    }.Bind { it.Items = items().antItems() }
