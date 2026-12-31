using Microsoft.Extensions.DependencyInjection;
using Microsoft.Extensions.DependencyInjection.Extensions;
using WowUI.Core;
using WowUI.Hosting;
using WowUI.Reactive;
using WowUI.Style;

namespace shadcn;

public enum ShadStyle { Nova, Vega, Maia, Lyra, Mira, Luma, Sera, Rhea }

public readonly record struct ShadChartColors(ColorRgba Chart1, ColorRgba Chart2, ColorRgba Chart3,
                                               ColorRgba Chart4, ColorRgba Chart5);

/// <summary>Built-in shadcn palettes. Use a record copy to override individual tokens.</summary>
public sealed partial record ShadTheme
{
    private ShadTheme() { }

    public ShadStyle Style { get; private init; }
    public ShadColor BaseColor { get; private init; }
    public ShadColor Color { get; private init; }
    public bool IsDark { get; private init; }
    public float Radius { get; init; } = 10;
    public ShadChartColors Charts { get; init; }
    public ColorRgba Background { get; init; }
    public ColorRgba Foreground { get; init; }
    public ColorRgba Card { get; init; }
    public ColorRgba CardForeground { get; init; }
    public ColorRgba Popover { get; init; }
    public ColorRgba PopoverForeground { get; init; }
    public ColorRgba Primary { get; init; }
    public ColorRgba PrimaryForeground { get; init; }
    public ColorRgba Secondary { get; init; }
    public ColorRgba SecondaryForeground { get; init; }
    public ColorRgba Muted { get; init; }
    public ColorRgba MutedForeground { get; init; }
    public ColorRgba Accent { get; init; }
    public ColorRgba AccentForeground { get; init; }
    public ColorRgba Destructive { get; init; }
    public ColorRgba Border { get; init; }
    public ColorRgba Input { get; init; }
    public ColorRgba Ring { get; init; }
    public ColorRgba Sidebar { get; init; }
    public ColorRgba SidebarForeground { get; init; }
    public ColorRgba SidebarPrimary { get; init; }
    public ColorRgba SidebarPrimaryForeground { get; init; }
    public ColorRgba SidebarAccent { get; init; }
    public ColorRgba SidebarAccentForeground { get; init; }
    public ColorRgba SidebarBorder { get; init; }
    public ColorRgba SidebarRing { get; init; }

    public static ShadTheme Light { get; } = Create();
    public static ShadTheme Dark { get; } = Create(dark: true);
    public static ShadStyle[] Styles => Enum.GetValues<ShadStyle>();
    public static ShadColor[] Colors => Enum.GetValues<ShadColor>();
    public static ShadColor[] BaseColors => Colors.Where(IsBase).ToArray();

    /// <summary>Full palettes supply their own surfaces. Colored themes overlay the specified base.</summary>
    public static ShadTheme Create(ShadStyle style = ShadStyle.Nova, ShadColor color = ShadColor.Neutral,
                                   bool dark = false, ShadColor baseColor = ShadColor.Neutral)
    {
        if (!Enum.IsDefined(style)) throw new ArgumentOutOfRangeException(nameof(style));
        if (!IsBase(baseColor)) throw new ArgumentOutOfRangeException(nameof(baseColor));
        if (color == ShadColor.Neutral) color = baseColor;
        if (IsBase(color)) baseColor = color;
        var theme = Surface(baseColor, dark);
        if (color != baseColor) theme = theme.ApplyColor(color, dark);
        return theme with
        {
            Style = style, Color = color, BaseColor = baseColor, IsDark = dark, Charts = ChartPalette(color)
        };
    }

    public ShadTheme WithCharts(ShadColor color) => this with { Charts = ChartPalette(color) };

    public ColorRgba Status(Variant variant) => variant switch
    {
        Variant.Success => new(22, 135, 79),
        Variant.Warning => new(184, 103, 4),
        Variant.Info => new(36, 99, 216),
        Variant.Destructive or Variant.Exception => Destructive,
        _ => Primary
    };
}

public static class ShadHosting
{
    public static IWowUIBuilder UseShadcn(this IWowUIBuilder builder, Func<ShadTheme>? theme = null)
    {
        builder.Services.TryAddEnumerable(ServiceDescriptor.Singleton<IWowUIDesignSystem>(
            new ShadDesignSystem(theme ?? (() => ShadTheme.Light))));
        return builder;
    }

    private sealed class ShadDesignSystem(Func<ShadTheme> theme) : IWowUIDesignSystem
    {
        public string Name => "shadcn";

        public IDisposable Attach(WowUIContext context)
        {
            // Each window owns its subscription. Later slot, list and branch mounts get the same palette.
            var current = ShadTheme.Light;
            var watcher = new ReactiveEffect(() =>
            {
                current = theme();
                context.InvalidateTheme();
            }, context.Scheduler);

            void Mounted(NodeArena arena, WowComponent component)
            {
                if (component is ShadComponent control)
                {
                    control.Window = context;
                    control.WindowTheme = current;
                }
            }

            context.Arena.ComponentMounted += Mounted;
            return new ActionDisposable(() =>
            {
                context.Arena.ComponentMounted -= Mounted;
                watcher.Dispose();
            });
        }

        public void ApplyTheme(WowUIContext context, WowComponent? rootComponent)
        {
            var palette = ReactiveScheduler.RunUntracked(theme);
            // Keep the host from falling back to its default foreground and clear color.
            context.ActiveTheme ??= ThemeEngine.Resolve();
            context.ActiveStyleCache ??= new StyleSheetCache();
            context.Background = palette.Background;
            context.Foreground = palette.Foreground;
            context.ClearColorRgba = palette.Background.Packed;
            foreach (var component in context.Arena.MountedComponents.ToArray())
            {
                if (component is ShadComponent control && control.WindowTheme != palette)
                {
                    control.WindowTheme = palette;
                    if (control.Theme is null) control.OnParametersUpdated();
                }
            }
        }
    }
}
