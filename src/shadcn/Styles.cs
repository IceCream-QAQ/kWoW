using WowUI.Style;

namespace shadcn;

// Logical pixels at a 16px root. Radius values are multiples of the theme's radius.
// Source: shadcn-ui/ui apps/v4/registry/styles/style-*.css (see SHADCN-LICENSE.txt).
internal sealed record ShadMetrics
{
    internal readonly record struct Sizes(float Xs, float Sm, float Default, float Lg)
    {
        public float For(Size size) => size switch
        {
            Size.Xs or Size.IconXs => Xs,
            Size.Sm or Size.IconSm => Sm,
            Size.Lg or Size.IconLg => Lg,
            _ => Default
        };
    }

    public Sizes Heights { get; init; } = new(24, 28, 32, 36);
    public Sizes Padding { get; init; } = new(8, 10, 10, 10);
    public float Text { get; init; } = 14;
    public float ControlRadius { get; init; } = 1;
    public float FocusWidth { get; init; } = 3;
    public float CardRadius { get; init; } = 1.4f;
    public float CardPadding { get; init; } = 16;
    public float CompactPadding { get; init; } = 12;
    public float HeadingGap { get; init; } = 4;
    public float CheckRadius { get; init; } = 4;
    public float ProgressHeight { get; init; } = 4;
    public float TrackHeight { get; init; } = 4;
    public float ThumbSize { get; init; } = 12;
    public float SwitchWidth { get; init; } = 32;
    public float SwitchHeight { get; init; } = 18.4f;
    public float SwitchThumb { get; init; } = 16;
    public float TabRadius { get; init; } = 1;
    public float TabHeight { get; init; } = 32;
    public float AlertX { get; init; } = 10;
    public float AlertY { get; init; } = 8;

    private static readonly ShadMetrics Nova = new();
    private static readonly ShadMetrics Vega = new()
    {
        Heights = new(24, 32, 36, 40), ControlRadius = 0.8f, CardPadding = 24, CompactPadding = 16,
        ProgressHeight = 6, TrackHeight = 6, ThumbSize = 16, TabHeight = 36, AlertX = 16, AlertY = 12
    };
    private static readonly ShadMetrics Maia = Vega with
    {
        Padding = new(10, 12, 12, 16), ControlRadius = 2.6f, CardRadius = 1.8f, HeadingGap = 8,
        CheckRadius = 6, TrackHeight = 12, ProgressHeight = 12, TabRadius = 2.6f
    };
    private static readonly ShadMetrics Lyra = new()
    {
        Text = 12, ControlRadius = 0, CardRadius = 0, TabRadius = 0, CheckRadius = 0, FocusWidth = 1
    };
    private static readonly ShadMetrics Mira = new()
    {
        Heights = new(20, 24, 28, 32), Padding = new(8, 8, 8, 10), Text = 12, ControlRadius = 0.8f,
        CardRadius = 1, FocusWidth = 2, SwitchWidth = 28, SwitchHeight = 16.6f, SwitchThumb = 14,
        AlertX = 8, AlertY = 6
    };
    private static readonly ShadMetrics Luma = Maia with
    {
        CardRadius = 2.6f, HeadingGap = 6, CheckRadius = 5, TrackHeight = 8, SwitchHeight = 20, SwitchWidth = 44
    };
    private static readonly ShadMetrics Sera = new()
    {
        Heights = new(28, 36, 40, 44), Padding = new(12, 16, 24, 32), ControlRadius = 0, FocusWidth = 2,
        CardRadius = 0, CardPadding = 32, CompactPadding = 20, HeadingGap = 6, CheckRadius = 0,
        ProgressHeight = 2, TrackHeight = 2, SwitchWidth = 33, SwitchHeight = 18, SwitchThumb = 14,
        TabRadius = 0, TabHeight = 40, AlertX = 16, AlertY = 12
    };
    private static readonly ShadMetrics Rhea = new()
    {
        Padding = new(10, 12, 12, 16), ControlRadius = 1.8f, CardRadius = 2.4f, CardPadding = 20,
        CompactPadding = 16, HeadingGap = 6, CheckRadius = 5, ProgressHeight = 8, ThumbSize = 16,
        SwitchHeight = 20, TabRadius = 1.8f, AlertX = 16, AlertY = 12
    };

    public static ShadMetrics For(ShadStyle style) => style switch
    {
        ShadStyle.Nova => Nova, ShadStyle.Vega => Vega, ShadStyle.Maia => Maia, ShadStyle.Lyra => Lyra,
        ShadStyle.Mira => Mira, ShadStyle.Luma => Luma, ShadStyle.Sera => Sera, ShadStyle.Rhea => Rhea,
        _ => throw new ArgumentOutOfRangeException(nameof(style))
    };
}

public sealed partial record ShadTheme
{
    internal ShadMetrics Metrics => ShadMetrics.For(Style);
    internal bool Sharp => Style is ShadStyle.Lyra or ShadStyle.Sera;
    internal bool Filled => Style is ShadStyle.Luma or ShadStyle.Rhea;
    internal bool Editorial => Style == ShadStyle.Sera;
    internal float ControlRadius => Radius * Metrics.ControlRadius;
    internal float CaptionSize => Editorial || Style == ShadStyle.Mira ? 10 : 12;
    internal float LabelSize => Editorial ? 12 : Metrics.Text;
    internal int LabelWeight => Editorial ? 600 : 500;
    internal string Caption(string text) => Editorial ? text.ToUpperInvariant() : text;
    internal ColorRgba TintInput(float opacity) => Input.WithAlpha(opacity * Input.A / 255f);
}
