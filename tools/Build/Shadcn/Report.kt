package kwow.build

import System.Globalization.CultureInfo
import System.IO.File
import System.Text.Json.JsonElement
import System.Text.Json.JsonSerializer

// CLR Boolean.ToString and current-culture decimal formatting are not JSON literals.
private fun jsonNumber(number: Double?): String =
    if (number == null) "null" else JsonSerializer.Serialize<Double>(number)

internal fun Member.render(): String =
    """{"part":${quote(part)},"kind":${quote(kinds[kind])},"key":${quote(key)},"state":$state,"api":${quote(api)},"specific":${JsonSerializer.Serialize<Boolean>(specific)}}"""

private fun List<String>.array() = joinToString(",", "[", "]")

private class Frame(val data: JsonElement, val before: Double?) {
    val mae = data.GetProperty("mae").GetDouble()

    fun render(): String {
        val body = data.GetRawText()
        return if (before == null) body else body.dropLast(1) + ""","before":${jsonNumber(before)}}"""
    }
}

private class Component(val name: String, val slug: String, val note: String, val light: Frame, val dark: Frame) {
    fun render(audit: Audit): String {
        val parts =
            audit.groups.getValue(slug).map { part ->
                val rows = audit.rows.getValue(part).map { it.render() }.array()
                """{"name":${quote(part)},"note":${quote(audit.note(part))},"rows":$rows}"""
            }
        return """{"slug":${quote(slug)},"name":${quote(name)},"parts":${parts.array()},"note":${quote(note)},"light":${light.render()},"dark":${dark.render()}}"""
    }

    fun row(): String {
        val scores = listOf(light.before, light.mae, dark.before, dark.mae).joinToString(" | ") { number(it) }
        return "| [$name](shadcn-api.md#$slug) | $scores | $note |"
    }
}

private fun number(n: Double?): String =
    if (n == null) "—" else System.String.Format(CultureInfo.InvariantCulture, "{0:F2}", n)

private class Comparison(private val audit: Audit) {
    private val version = audit.version
    private val current = json("$renderDir/wow.json").fields()
    private val previous =
        if (File.Exists(path("$renderDir/before.json"))) json("$renderDir/before.json").fields() else null
    private val notes = json("$reviewDir/render-notes.json").fields()
    private val images = linkedMapOf<String, String>()

    private fun frame(mode: String, name: String): Frame {
        val key = "$mode-$name"
        val data = current[key] ?: error("Missing capture $key")
        for (engine in listOf("vue", "wow")) {
            check(data.GetProperty(engine).GetProperty("pixels").GetInt32() > 0) { "Blank $engine capture $key" }
        }
        val baseline = previous?.getValue(key)?.GetProperty("mae")?.GetDouble()
        for (folder in if (baseline == null) listOf("vue", "wow") else listOf("vue", "wow", "before")) {
            val image = File.ReadAllBytes(path("$renderDir/$folder/$key.png"))
            images["$folder-$key"] = System.Convert.ToBase64String(image)
        }
        return Frame(data, baseline)
    }

    fun generate() {
        val components =
            audit.groups
                .map { (slug, parts) ->
                    val name = parts.first()
                    Component(
                        name,
                        slug,
                        notes[name]?.GetString().orEmpty(),
                        frame("light", name),
                        frame("dark", name),
                    )
                }
                .sortedBy { it.name.lowercase() }
        val frames = components.flatMap { listOf(it.light, it.dark) }
        val old = if (previous != null) frames.map { checkNotNull(it.before) }.average() else null
        val now = frames.map { it.mae }.average()
        val list = components.map { it.render(audit) }.array()
        val pictures = images.entries.joinToString(",", "{", "}") { """${quote(it.key)}:"${it.value}"""" }
        val counts = audit.counts()
        val summary = states.mapIndexed { i, name -> "[${quote(name)},${counts[i]}]" }.array()
        val info =
            """{"list":$list,"images":$pictures,"old":${jsonNumber(old)},"now":${jsonNumber(now)},"summary":$summary,"states":${states.map { quote(it) }.array()}}"""
        val template = read("$reviewDir/viewer.html")
        check("/*DATA*/null" in template)
        write("artifacts/shadcn-comparison.html", template.replace("/*DATA*/null", info.replace("<", "\\u003c")))
        val result =
            if (old == null) {
                "平均通道差为 ${number(now)}。本次没有初版基线。"
            } else {
                val improved = frames.count { it.mae < checkNotNull(it.before) }
                val worse = frames.count { it.mae > checkNotNull(it.before) }
                val same = frames.size - improved - worse
                "平均通道差从 ${number(old)} 变为 ${number(now)}。按小数点后三位比较，$improved 对降低，$worse 对增大，$same 对不变。"
            }
        val header =
            """# Vue 与 WowUI 渲染对比

[组件索引](shadcn-components.md) · [属性、事件和插槽](shadcn-api.md) · [复测说明](../scripts/shadcn/README.md)

本次对照使用本地 @icecreamqaq/shadcn $version 的真实 Vue 组件和 WowUI.Gpu 的 Metal 取帧，默认 Nova、Neutral，视口 480 × 420，像素比 2。每组各测浅色和深色。页面按相同数据与尽可能接近的交互状态构建，没有经过裁剪、重排或按像素对齐。

表中为所有像素的 RGB 通道绝对差均值，范围 0–255。数值会受字体、动画时刻、焦点、边缘抗锯齿和留白影响，只用于定位差异。初版为本轮修复开始时的画面。Command、HoverCard、ChartContainer、Dialog、Questionnaire 等用例在复测时同时校准了内容，不能将变化全部归因于样式。

"""
        val table = components.joinToString("\n") { it.row() }
        write(
            "docs/shadcn-render.md",
            header +
                """共 ${frames.size} 对。${result}运行对比脚本后可在 artifacts/shadcn-comparison.html 搜索成员、叠图和切换主题。

| 组件 | 浅色初版 | 浅色复测 | 深色初版 | 深色复测 | 说明 |
|---|---:|---:|---:|---:|---|
$table
""",
        )
        println("${components.size} groups, ${images.size} frames, mean difference: $now")
    }
}

internal fun renderReport() = Comparison(Audit()).generate()
