package shadcn.impl

import WowUI.Controls.InlineStyleBuilder
import WowUI.Style.ColorRgba
import shadcn.ShadStyle
import shadcn.ShadTheme
import shadcn.Size
import shadcn.Variant

// Logical pixels at a 16px root. Radius values are multiples of the theme radius.
// Source: shadcn-ui/ui apps/v4/registry/styles/style-*.css (see SHADCN-LICENSE.txt).
internal class Sizes(val xs: Float, val sm: Float, val normal: Float, val lg: Float) {
    fun forSize(size: Size): Float =
        when (size) {
            Size.Xs,
            Size.IconXs -> xs
            Size.Sm,
            Size.IconSm -> sm
            Size.Lg,
            Size.IconLg -> lg
            else -> normal
        }
}

internal data class Metrics(
    val heights: Sizes = Sizes(24f, 28f, 32f, 36f),
    val padding: Sizes = Sizes(8f, 10f, 10f, 10f),
    val text: Float = 14f,
    val controlRadius: Float = 1f,
    val focusWidth: Float = 3f,
    val cardRadius: Float = 1.4f,
    val cardPadding: Float = 16f,
    val compactPadding: Float = 12f,
    val headingGap: Float = 4f,
    val checkRadius: Float = 4f,
    val progressHeight: Float = 4f,
    val trackHeight: Float = 4f,
    val thumbSize: Float = 12f,
    val switchWidth: Float = 32f,
    val switchHeight: Float = 18.4f,
    val switchThumb: Float = 16f,
    val tabRadius: Float = 1f,
    val tabHeight: Float = 32f,
    val alertX: Float = 10f,
    val alertY: Float = 8f,
)

private val nova = Metrics()
private val vega =
    Metrics(
        heights = Sizes(24f, 32f, 36f, 40f),
        controlRadius = 0.8f,
        cardPadding = 24f,
        compactPadding = 16f,
        progressHeight = 6f,
        trackHeight = 6f,
        thumbSize = 16f,
        tabHeight = 36f,
        alertX = 16f,
        alertY = 12f,
    )
private val maia =
    vega.copy(
        padding = Sizes(10f, 12f, 12f, 16f),
        controlRadius = 2.6f,
        cardRadius = 1.8f,
        headingGap = 8f,
        checkRadius = 6f,
        trackHeight = 12f,
        progressHeight = 12f,
        tabRadius = 2.6f,
    )
private val lyra =
    Metrics(text = 12f, controlRadius = 0f, cardRadius = 0f, tabRadius = 0f, checkRadius = 0f, focusWidth = 1f)
private val mira =
    Metrics(
        heights = Sizes(20f, 24f, 28f, 32f),
        padding = Sizes(8f, 8f, 8f, 10f),
        text = 12f,
        controlRadius = 0.8f,
        cardRadius = 1f,
        focusWidth = 2f,
        switchWidth = 28f,
        switchHeight = 16.6f,
        switchThumb = 14f,
        alertX = 8f,
        alertY = 6f,
    )
private val luma =
    maia.copy(
        cardRadius = 2.6f,
        headingGap = 6f,
        checkRadius = 5f,
        trackHeight = 8f,
        switchHeight = 20f,
        switchWidth = 44f,
    )
private val sera =
    Metrics(
        heights = Sizes(28f, 36f, 40f, 44f),
        padding = Sizes(12f, 16f, 24f, 32f),
        controlRadius = 0f,
        focusWidth = 2f,
        cardRadius = 0f,
        cardPadding = 32f,
        compactPadding = 20f,
        headingGap = 6f,
        checkRadius = 0f,
        progressHeight = 2f,
        trackHeight = 2f,
        switchWidth = 33f,
        switchHeight = 18f,
        switchThumb = 14f,
        tabRadius = 0f,
        tabHeight = 40f,
        alertX = 16f,
        alertY = 12f,
    )
private val rhea =
    Metrics(
        padding = Sizes(10f, 12f, 12f, 16f),
        controlRadius = 1.8f,
        cardRadius = 2.4f,
        cardPadding = 20f,
        compactPadding = 16f,
        headingGap = 6f,
        checkRadius = 5f,
        progressHeight = 8f,
        thumbSize = 16f,
        switchHeight = 20f,
        tabRadius = 1.8f,
        alertX = 16f,
        alertY = 12f,
    )

internal val ShadTheme.metrics: Metrics
    get() =
        when (Style) {
            ShadStyle.Nova -> nova
            ShadStyle.Vega -> vega
            ShadStyle.Maia -> maia
            ShadStyle.Lyra -> lyra
            ShadStyle.Mira -> mira
            ShadStyle.Luma -> luma
            ShadStyle.Sera -> sera
            ShadStyle.Rhea -> rhea
        }

internal val ShadTheme.sharp
    get() = Style == ShadStyle.Lyra || Style == ShadStyle.Sera
internal val ShadTheme.filled
    get() = Style == ShadStyle.Luma || Style == ShadStyle.Rhea
internal val ShadTheme.editorial
    get() = Style == ShadStyle.Sera
internal val ShadTheme.controlRadius
    get() = Radius * metrics.controlRadius
internal val ShadTheme.captionSize
    get() = if (editorial || Style == ShadStyle.Mira) 10f else 12f
internal val ShadTheme.labelSize
    get() = if (editorial) 12f else metrics.text
internal val ShadTheme.labelWeight
    get() = if (editorial) 600 else 500

internal fun ShadTheme.caption(text: String) = if (editorial) text.uppercase() else text

internal fun ShadTheme.tintInput(opacity: Float) = Input.WithAlpha(opacity * Input.A.toFloat() / 255f)

fun ShadTheme.status(variant: Variant): ColorRgba =
    when (variant) {
        Variant.Success -> ColorRgba(22u, 135u, 79u, 255u)
        Variant.Warning -> ColorRgba(184u, 103u, 4u, 255u)
        Variant.Info -> ColorRgba(36u, 99u, 216u, 255u)
        Variant.Destructive,
        Variant.Exception -> Destructive
        else -> Primary
    }

fun ShadTheme.font(style: InlineStyleBuilder) {
    if (Style == ShadStyle.Lyra) style.FontFamily("JetBrains Mono, Menlo, Consolas, monospace")
}
