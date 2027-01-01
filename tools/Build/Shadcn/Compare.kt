package kwow.build

import System.IO.Directory
import System.IO.File
import System.IO.Path
import System.Text.Json.JsonSerializer
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

internal const val renderDir = "artifacts/shadcn-render"

internal fun quote(value: String): String = JsonSerializer.Serialize<String>(value)

private class Bounds(private val rgb: UByteArray) {
    private var left = width
    private var top = height
    private var right = -1
    private var bottom = -1
    private var pixels = 0

    fun include(i: Int, x: Int, y: Int): Boolean {
        if (
            abs(rgb[i].toInt() - rgb[0].toInt()) <= 6 &&
                abs(rgb[i + 1].toInt() - rgb[1].toInt()) <= 6 &&
                abs(rgb[i + 2].toInt() - rgb[2].toInt()) <= 6
        )
            return false
        pixels++
        left = min(left, x)
        right = max(right, x)
        top = min(top, y)
        bottom = max(bottom, y)
        return true
    }

    fun json(): String {
        val rect =
            if (pixels == 0) "0,0,0,0"
            else
                listOf(left, top, right - left + 1, bottom - top + 1).joinToString(",") {
                    if (it % 2 == 0) (it / 2).toString() else "${it/2}.5"
                }
        val bg = (0..2).joinToString(",") { rgb[it].toInt().toString() }
        return """{"pixels":$pixels,"rect":[$rect],"bg":[$bg]}"""
    }
}

private fun difference(a: UByteArray, b: UByteArray): String {
    val vue = Bounds(a)
    val wow = Bounds(b)
    var union = 0
    var changed = 0
    var sum = 0L
    var i = 0
    for (y in 0 until height) for (x in 0 until width) {
        // Evaluate both bounds even when the first image already has foreground here.
        val left = vue.include(i, x, y)
        val right = wow.include(i, x, y)
        if (left || right) union++
        val r = abs(a[i].toInt() - b[i].toInt())
        val g = abs(a[i + 1].toInt() - b[i + 1].toInt())
        val blue = abs(a[i + 2].toInt() - b[i + 2].toInt())
        if (max(r, max(g, blue)) > 16) changed++
        sum += r + g + blue
        i += 3
    }
    val mae =
        System.String.Format(System.Globalization.CultureInfo.InvariantCulture, "{0:F3}", sum.toDouble() / a.size)
    return """{"vue":${vue.json()},"wow":${wow.json()},"changed":$changed,"union":$union,"mae":$mae}"""
}

internal fun compareFrames(target: String) {
    require(target == "before" || target == "wow") { "Expected before or wow" }
    val folder = path(renderDir)
    val files = Directory.GetFiles("$folder/native", "*.bmp").sorted()
    check(files.isNotEmpty()) { "Capture the native frames first" }
    Directory.CreateDirectory("$folder/$target")
    val results =
        files.map { file ->
            val id = Path.GetFileNameWithoutExtension(file)!!
            val native = decodeBmp(File.ReadAllBytes(file))
            val vue = decodePng(File.ReadAllBytes("$folder/vue/$id.png"))
            File.WriteAllBytes("$folder/$target/$id.png", encodePng(native))
            "  ${quote(id)}: ${difference(vue,native)}"
        }
    val file = "$renderDir/$target.json"
    write(file, results.joinToString(",\n", "{\n", "\n}\n"))
    val stats = json(file).fields()
    val blank =
        stats.filterValues { stat ->
            listOf("vue", "wow").any { stat.GetProperty(it).GetProperty("pixels").GetInt32() == 0 }
        }
    println("${results.size} pairs, blank frames: ${blank.keys}")
    println("Average channel difference: " + stats.values.map { it.GetProperty("mae").GetDouble() }.average())
}
