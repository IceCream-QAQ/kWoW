package shadcn.impl

import System.Globalization.CultureInfo
import System.Globalization.NumberStyles
import System.Math
import WowUI.Controls.InlineStyleBuilder
import WowUI.Style.ColorRgba
import WowUI.Style.CssFontStyle
import WowUI.Style.CssTextDecorationLine
import WowUI.Style.Optional
import kotlin.clr.byref

/** Token-level CSS values only. Shiki's HTML and JavaScript are never evaluated. */
class TokenStyleState {
    private val properties = mutableMapOf<String, String>()

    fun set(name: String, value: String) {
        properties[name.trim().lowercase()] = value.trim()
    }

    private fun color(value: String): ColorRgba? {
        if (value == "transparent") return ColorRgba(0u, 0u, 0u, 0u)
        if (value.startsWith("rgb(") || value.startsWith("rgba(")) {
            val parts = value.substringAfter('(').trimEnd(')').split(',', ' ', '/').filter { it.isNotEmpty() }
            if (parts.size !in 3..4) return null
            val r = parts[0].toIntOrNull()?.takeIf { it in 0..255 } ?: return null
            val g = parts[1].toIntOrNull()?.takeIf { it in 0..255 } ?: return null
            val b = parts[2].toIntOrNull()?.takeIf { it in 0..255 } ?: return null
            val alpha = parts.getOrNull(3)?.toFloatOrNull()?.coerceIn(0f, 1f) ?: 1f
            return ColorRgba(
                r.toUByte(),
                g.toUByte(),
                b.toUByte(),
                Math.Round((alpha * 255).toDouble()).toInt().toUByte(),
            )
        }
        if (!value.startsWith('#')) return null
        var hex = value.drop(1)
        if (hex.length == 3 || hex.length == 4) hex = hex.map { "$it$it" }.joinToString("")
        if (hex.length == 6) hex += "ff"
        if (hex.length != 8) return null
        var c = 0u
        if (!System.UInt32.TryParse(hex, NumberStyles.HexNumber, CultureInfo.InvariantCulture, byref(c))) return null
        return ColorRgba((c shr 24).toUByte(), (c shr 16).toUByte(), (c shr 8).toUByte(), c.toUByte())
    }

    fun apply(style: InlineStyleBuilder, dark: Boolean) {
        val prefix = if (dark) "--shiki-dark" else "--shiki-light"
        fun read(name: String, suffix: String): String {
            val value = properties[prefix + suffix] ?: properties[name].orEmpty()
            return if (value.startsWith("var(")) properties[value.drop(4).trimEnd(')').lowercase()].orEmpty() else value
        }
        color(read("color", ""))?.let { style.Color(it) }
        val background = color(read("background-color", "-bg")) ?: color(read("background", "-bg"))
        if (background != null) style.Background(background)
        when (val weight = read("font-weight", "-font-weight")) {
            "bold" -> style.FontWeight(700)
            "normal" -> style.FontWeight(400)
            else -> weight.toIntOrNull()?.let { style.FontWeight(it.coerceIn(1, 1000)) }
        }
        when (read("font-style", "-font-style")) {
            "italic",
            "oblique" -> style.Declaration.FontStyle = Optional<CssFontStyle>(true, CssFontStyle.Italic)
        }
        val decoration = read("text-decoration", "-text-decoration")
        if (decoration.isNotEmpty()) {
            var lines = CssTextDecorationLine.None
            if (decoration.contains("underline")) lines = lines or CssTextDecorationLine.Underline
            if (decoration.contains("line-through")) lines = lines or CssTextDecorationLine.LineThrough
            if (decoration.contains("overline")) lines = lines or CssTextDecorationLine.Overline
            style.Declaration.TextDecorationLine = Optional<CssTextDecorationLine>(true, lines)
        }
        read("opacity", "-opacity").toFloatOrNull()?.let { style.Opacity(it.coerceIn(0f, 1f)) }
        val family = read("font-family", "-font-family")
        if (family.isNotEmpty()) style.FontFamily(family)
        val size = read("font-size", "-font-size").replace("px", "").toFloatOrNull()
        if (size != null && size > 0f) style.FontSize(size)
    }
}
