package shadcn.kwow

import wowui.kotlin.*

typealias ChartSnapMode = shadcn.ChartSnapMode
typealias ChartCircle = shadcn.ChartCircle
typealias ChartPoint = shadcn.ChartPoint

data class ChartConfig(val label: String, val color: Color? = null, val darkColor: Color? = null,
    val icon: (UiScope.() -> Unit)? = null)
data class ChartItem(val key: String, val value: Any?, val config: ChartConfig)
data class ChartSeries<T>(val key: String, val label: String = key, val color: Color? = null,
    val darkColor: Color? = null, val icon: (UiScope.() -> Unit)? = null,
    val renderLabel: (UiScope.() -> Unit)? = null, val style: (WowUI.Controls.InlineStyleBuilder.(T) -> Unit)? = null,
    val value: (T) -> Float)

fun <T> UiScope.ChartContainer(data: List<T>, config: List<ChartSeries<T>>, label: (T) -> String,
    height: Int = 132, legend: Boolean = true, legendProps: (shadcn.ChartLegend.() -> Unit)? = null,
    cursor: Boolean = true, crosshair: shadcn.ChartCrosshair? = null, tooltip: shadcn.ChartTooltip? = null,
    renderLegend: (UiScope.(List<ChartSeries<T>>) -> Unit)? = null,
    renderLegendItem: (UiScope.(ChartSeries<T>) -> Unit)? = null,
    renderTooltip: (UiScope.(T, List<ChartItem>) -> Unit)? = null,
    onSelect: ((T) -> Unit)? = null) =
    component(shadcn.ChartContainer()).also { node ->
        require(config.isNotEmpty() && config.map { it.key }.distinct().size == config.size)
        node.Configure { chart ->
            chart.Labels = data.map(label).toTypedArray()
            chart.Config = config.map { series ->
                shadcn.ChartSeries().also {
                    it.Key = series.key
                    it.Label = series.label
                    it.Color = series.color?.native
                    it.DarkColor = series.darkColor?.native
                    if (series.style != null) it.Style = { i, style -> series.style.invoke(style, data[i]) }
                    it.Values = data.map(series.value).toFloatArray()
                }
            }.toTypedArray()
            chart.Height = height.toFloat()
            chart.Legend = legend
            chart.Cursor = cursor
            if (legendProps != null) chart.LegendProps = shadcn.ChartLegend().apply(legendProps)
            if (crosshair != null) chart.Crosshair = crosshair
            if (tooltip != null) chart.Tooltip = tooltip
            if (onSelect != null) chart.OnSelect = { i -> onSelect(data[i]) }
        }
        for (i in config.indices) {
            val icon = config[i].icon
            if (icon != null) node.slot("legend-icon-$i", icon)
            val draw = config[i].renderLabel
            if (draw != null && renderLegendItem == null) node.slot("legend-label-$i", draw)
        }
        if (renderLegend != null) node.slot("legend") { renderLegend(config) }
        else if (renderLegendItem != null) config.forEachIndexed { i, series ->
            node.slot("legend-item-$i") { renderLegendItem(series) }
        }
        if (renderTooltip != null) data.forEachIndexed { i, datum ->
            node.slot("tooltip-$i") {
                renderTooltip(datum, config.map { ChartItem(it.key, it.value(datum), ChartConfig(it.label, it.color, it.darkColor, it.icon)) })
            }
        }
    }

fun <T> UiScope.ChartCrosshair(data: List<T>, x: ((T) -> Float)? = null, y: List<(T) -> Float> = emptyList(),
    color: ((T, Int) -> Color)? = null, id: ((T) -> String)? = null, colorKeys: List<String> = emptyList(),
    snapMode: ChartSnapMode = ChartSnapMode.X, tooltip: shadcn.ChartTooltip? = null,
    template: ((T) -> String)? = null, getCircles: ((T, Int) -> ChartCircle)? = null,
    scaleX: ((Float) -> Float)? = null, scaleY: ((Float) -> Float)? = null,
    circles: ((T, ChartPoint) -> List<ChartCircle>)? = null,
    edit: shadcn.ChartCrosshair.() -> Unit = {}) =
    shadcn.ChartCrosshair().also { guide ->
        guide.SnapMode = snapMode
        if (scaleX != null) guide.ScaleX = { value -> scaleX(value) }
        if (scaleY != null) guide.ScaleY = { value -> scaleY(value) }
        if (circles != null) guide.Circles = { point -> circles(data[point.Index], point).toTypedArray() }
        guide.Tooltip = tooltip
        guide.ColorKeys = colorKeys.toTypedArray()
        if (x != null) guide.X = { i -> x(data[i]) }
        guide.YCount = y.size
        if (y.isNotEmpty()) guide.Y = { i, k -> y[k](data[i]) }
        if (color != null) guide.Color = { i, k -> color(data[i], k).native }
        if (id != null) guide.Id = { i -> id(data[i]) }
        if (template != null) guide.Template = { i -> template(data[i]) }
        if (getCircles != null) guide.GetCircles = { i, k -> getCircles(data[i], k) }
        guide.edit()
    }

fun <T> UiScope.ChartTooltip(data: List<T>, triggers: ((T, Int) -> Boolean)? = null,
    text: ((T, Int) -> String)? = null, triggerMap: Map<String, (T, Int) -> String?> = emptyMap(),
    event: WowUI.Core.EventKind = WowUI.Core.EventKind.PointerMove, edit: shadcn.ChartTooltip.() -> Unit = {}) =
    shadcn.ChartTooltip().also { tip ->
        for ((key, render) in triggerMap) tip.On(key, event, { row, series -> render(data[row], series) })
        if (triggers != null) tip.Trigger = { i -> triggers(data[i], i) }
        if (text != null) tip.Content = { i -> text(data[i], i) }
        tip.edit()
    }

fun UiScope.ChartTooltipContent(payload: Map<String, Any?>, config: Map<String, ChartConfig> = emptyMap(),
    nameKey: String? = null, labelKey: String? = null, x: Any? = null, color: Color? = null,
    hideLabel: Boolean = false, hideIndicator: Boolean = false, labelFormatter: ((Any?) -> String)? = null,
    renderItem: (UiScope.(ChartItem) -> Unit)? = null, content: (UiScope.(List<ChartItem>) -> Unit)? = null) =
    VStack(4) {
        val label = if (labelKey != null) payload[labelKey] else x
        val items = payload.filterKeys { it != labelKey && it != nameKey }.map { (key, value) ->
            val name = if (nameKey == null) key else payload[nameKey]?.toString() ?: key
            ChartItem(key, value, config[name] ?: config[key] ?: ChartConfig(name, color))
        }
        if (content != null) content(items) else {
            if (!hideLabel && label != null) Label(labelFormatter?.invoke(label) ?: label.toString())
            for (item in items) {
                if (renderItem != null) renderItem(item)
                else HStack(6) {
                    if (!hideIndicator) component(WowUI.Lucide.Icons.LucideDot()).Configure {
                        it.Size = 14f
                        it.Color = (color ?: item.config.color)?.native
                        it.StrokeWidth = 10f
                    }
                    Text(item.config.label)
                    Spacer()
                    Text(item.value.toString()).fontWeight(600)
                }
            }
        }
    }
