package wowui.kotlin

import System.MemoryExtensions
import WowUI.Controls.InlineStyleBuilder
import WowUI.Controls.UiElement
import WowUI.Layout.LayoutLength
import WowUI.Style.ColorRgba
import WowUI.Style.CssLength
import WowUI.Style.Optional

class Color(val native: ColorRgba) {
    constructor(css: String) : this(ColorRgba.Parse(MemoryExtensions.AsSpan(css)))

    fun opacity(alpha: Float) = Color(native.WithAlpha(alpha))

    companion object {
        val white = Color("#ffffff")
        val black = Color("#000000")
        val gray = Color("#667085")
        val green = Color("#16825d")
        val blue = Color("#1677ff")
        val red = Color("#cf344b")
    }
}

enum class Font(val size: Int) {
    largeTitle(34), title(25), headline(18), body(15), caption(13)
}

/** Escape hatch for native UiElement APIs, also available on custom view roots. */
fun <N : Stylable> N.modify(edit: UiElement.() -> Unit): N {
    configureElement(edit)
    return this
}

fun <N : Stylable> N.style(edit: InlineStyleBuilder.() -> Unit): N =
    modify { Style { it.edit() } }

fun <N : Stylable> N.styleWhen(edit: InlineStyleBuilder.() -> Unit): N =
    modify { StyleWhen { it.edit() } }

fun <N : Stylable> N.id(name: String): N = modify { DebugName(name) }
fun <N : Stylable> N.classes(names: String): N = modify { Class(names) }
fun <N : Stylable> N.classWhen(name: String, enabled: () -> Boolean): N =
    modify { ClassWhen(name) { enabled() } }

fun <N : Stylable> N.width(px: Int): N = style { Width(px.toFloat()) }
fun <N : Stylable> N.height(px: Int): N = style { Height(px.toFloat()) }

// Inline style recomputation can resolve viewport units against a zero viewport.
// LayoutLength defers them to the actual layout pass, including resizes.
fun <N : Stylable> N.width(length: CssLength): N =
    if (length.UsesViewport) layout { style ->
        style.Width = LayoutLength.FromCss(length)
        style
    }
    else style { Width(length) }

fun <N : Stylable> N.height(length: CssLength): N =
    if (length.UsesViewport) layout { style ->
        style.Height = LayoutLength.FromCss(length)
        style
    }
    else style { Height(length) }

fun <N : Stylable> N.size(width: Int, height: Int = width): N = width(width).height(height)
fun <N : Stylable> N.fillWidth(): N = width(CssLength.Percent(100f))
fun <N : Stylable> N.fillHeight(): N = height(CssLength.Percent(100f))
fun <N : Stylable> N.expanded(weight: Int = 1): N = style { FlexGrow(weight.toFloat()) }
fun <N : Stylable> N.padding(all: Int = 16): N = style { Padding(all.toFloat()) }
fun <N : Stylable> N.padding(horizontal: Int, vertical: Int): N =
    style { Padding(vertical.toFloat(), horizontal.toFloat()) }
fun <N : Stylable> N.margin(all: Int): N = style { Margin(all.toFloat()) }
fun <N : Stylable> N.centered(): N = style { JustifyCenter().AlignCenter() }
fun <N : Stylable> N.font(font: Font): N = fontSize(font.size)
fun <N : Stylable> N.fontSize(px: Int): N = style { FontSize(px.toFloat()) }
fun <N : Stylable> N.fontFamily(stack: String): N = style { FontFamily(stack) }
fun <N : Stylable> N.fontWeight(weight: Int): N = style { FontWeight(weight) }
fun <N : Stylable> N.lineHeight(multiplier: Float): N = style { LineHeight(multiplier) }
fun <N : Stylable> N.bold(): N = fontWeight(700)
fun <N : Stylable> N.foregroundColor(color: Color): N = style { Color(color.native) }
fun <N : Stylable> N.foregroundColor(color: () -> Color): N = styleWhen { Color(color().native) }
fun <N : Stylable> N.background(color: Color): N = style { Background(color.native) }
fun <N : Stylable> N.background(color: () -> Color): N = styleWhen { Background(color().native) }
fun <N : Stylable> N.cornerRadius(px: Int): N = style { BorderRadius(px.toFloat()) }
fun <N : Stylable> N.border(color: Color, width: Int = 1): N = style { Border(width.toFloat(), color.native) }
fun <N : Stylable> N.opacity(value: Double): N = style { Opacity(value.toFloat()) }
fun <N : Stylable> N.opacity(value: () -> Double): N = styleWhen { Opacity(value().toFloat()) }

// WowUI clones only a subset of static properties when a binding runs.
// Apply blur in the reactive pass so it survives other bindings on the same node.
fun <N : Stylable> N.backdropBlur(radius: () -> Float): N = styleWhen {
    val px = radius()
    require(px.isFinite() && px >= 0f) { "Backdrop blur must be finite and non-negative" }
    Declaration.BackdropBlurRadius = Optional<Float>(true, px)
}

fun <N : Stylable> N.backdropBlur(radius: Float): N = backdropBlur { radius }
