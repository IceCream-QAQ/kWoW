package shadcn

import WowUI.Core.*
import WowUI.Hosting.*
import WowUI.Reactive.*
import WowUI.Style.*

@kotlin.clr.ClrEnum
enum class ShadStyle(value: Int) {
    Nova(0),
    Vega(1),
    Maia(2),
    Lyra(3),
    Mira(4),
    Luma(5),
    Sera(6),
    Rhea(7),
}

data class ShadChartColors(
    val Chart1: ColorRgba,
    val Chart2: ColorRgba,
    val Chart3: ColorRgba,
    val Chart4: ColorRgba,
    val Chart5: ColorRgba,
)

class ShadTheme
private constructor(
    val Style: ShadStyle,
    val Color: ShadColor,
    val BaseColor: ShadColor,
    val IsDark: Boolean,
    val Charts: ShadChartColors,
    private val palette: Palette,
    val Radius: Float = 10f,
) {
    val Background: ColorRgba
        get() = palette.Background

    val Foreground: ColorRgba
        get() = palette.Foreground

    val Card: ColorRgba
        get() = palette.Card

    val CardForeground: ColorRgba
        get() = palette.CardForeground

    val Popover: ColorRgba
        get() = palette.Popover

    val PopoverForeground: ColorRgba
        get() = palette.PopoverForeground

    val Primary: ColorRgba
        get() = palette.Primary

    val PrimaryForeground: ColorRgba
        get() = palette.PrimaryForeground

    val Secondary: ColorRgba
        get() = palette.Secondary

    val SecondaryForeground: ColorRgba
        get() = palette.SecondaryForeground

    val Muted: ColorRgba
        get() = palette.Muted

    val MutedForeground: ColorRgba
        get() = palette.MutedForeground

    val Accent: ColorRgba
        get() = palette.Accent

    val AccentForeground: ColorRgba
        get() = palette.AccentForeground

    val Destructive: ColorRgba
        get() = palette.Destructive

    val Border: ColorRgba
        get() = palette.Border

    val Input: ColorRgba
        get() = palette.Input

    val Ring: ColorRgba
        get() = palette.Ring

    val Sidebar: ColorRgba
        get() = palette.Sidebar

    val SidebarForeground: ColorRgba
        get() = palette.SidebarForeground

    val SidebarPrimary: ColorRgba
        get() = palette.SidebarPrimary

    val SidebarPrimaryForeground: ColorRgba
        get() = palette.SidebarPrimaryForeground

    val SidebarAccent: ColorRgba
        get() = palette.SidebarAccent

    val SidebarAccentForeground: ColorRgba
        get() = palette.SidebarAccentForeground

    val SidebarBorder: ColorRgba
        get() = palette.SidebarBorder

    val SidebarRing: ColorRgba
        get() = palette.SidebarRing

    fun Status(variant: Variant) = status(variant)

    fun WithCharts(color: ShadColor) = ShadTheme(Style, Color, BaseColor, IsDark, chartPalette(color), palette, Radius)

    fun WithCharts(charts: ShadChartColors) = ShadTheme(Style, Color, BaseColor, IsDark, charts, palette, Radius)

    fun WithColor(token: ColorToken, value: ColorRgba) =
        ShadTheme(Style, Color, BaseColor, IsDark, Charts, palette.withColor(token, value), Radius)

    fun WithRadius(radius: Float) = ShadTheme(Style, Color, BaseColor, IsDark, Charts, palette, radius)

    companion object {
        val Light: ShadTheme = Create()
        val Dark: ShadTheme = Create(dark = true)
        val Styles
            get() = ShadStyle.values()

        val Colors
            get() = ShadColor.values()

        val BaseColors
            get() = Colors.filter { IsBase(it) }.toTypedArray()

        fun IsBase(color: ShadColor) = isBaseColor(color)

        fun Create(
            style: ShadStyle = ShadStyle.Nova,
            color: ShadColor = ShadColor.Neutral,
            dark: Boolean = false,
            baseColor: ShadColor = ShadColor.Neutral,
        ): ShadTheme {
            if (!IsBase(baseColor)) throw System.ArgumentOutOfRangeException("baseColor")
            val selected = if (color == ShadColor.Neutral) baseColor else color
            val base = if (IsBase(selected)) selected else baseColor
            val colors = surface(base, dark)
            return ShadTheme(
                style,
                selected,
                base,
                dark,
                chartPalette(selected),
                if (base == selected) colors else colors.accent(selected, dark),
            )
        }
    }
}

object ShadHosting {
    fun UseShadcn(builder: IWowUIBuilder, theme: System.Func1<ShadTheme>? = null): IWowUIBuilder {
        Clr.Register(builder, DesignSystem(theme ?: System.Func1<ShadTheme> { ShadTheme.Light }))
        return builder
    }
}

private class DesignSystem(private val theme: System.Func1<ShadTheme>) : IWowUIDesignSystem {
    override val Name: String
        get() = "shadcn"

    override fun Attach(context: WowUIContext): System.IDisposable {
        var current = ShadTheme.Light
        val watcher =
            ReactiveEffect(
                {
                    current = theme()
                    context.InvalidateTheme()
                },
                context.Scheduler,
            )
        val subscription =
            context.Arena.ComponentMounted.subscribe { _, component ->
                if (component is ShadComponent) {
                    component.Window = context
                    component.WindowTheme = current
                }
            }
        return ActionDisposable {
            subscription.close()
            watcher.Dispose()
        }
    }

    override fun ApplyTheme(context: WowUIContext, rootComponent: WowComponent?) {
        val palette = ReactiveScheduler.RunUntracked(theme)
        if (context.ActiveTheme == null) context.ActiveTheme = ThemeEngine.Resolve()
        if (context.ActiveStyleCache == null) context.ActiveStyleCache = StyleSheetCache()
        context.Background = palette.Background
        context.Foreground = palette.Foreground
        context.ClearColorRgba = palette.Background.Packed
        for (component in context.Arena.mounted()) {
            if (component is ShadComponent && component.WindowTheme != palette) {
                component.WindowTheme = palette
                if (component.Theme == null) component.OnParametersUpdated()
            }
        }
    }
}
