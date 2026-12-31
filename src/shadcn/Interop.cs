using System.Globalization;
using System.Runtime.CompilerServices;
using WowUI.Controls;
using WowUI.Core;
using WowUI.Layout;
using WowUI.Platform.Abstractions;
using WowUI.Style;

[assembly: InternalsVisibleTo("shadcn.impl")]

namespace shadcn;

internal static class Interop
{
    // DotKt copies unconstrained ref returns. Keep mutations on the original CLR storage.
    public static void Own(ref DisposableBag bag, IDisposable item) => bag.Add(item);
    public static void NoShrink(NodeArena arena, NodeId id) => arena.GetLayoutSpec(id).FlexShrink = 0;
    public static void Overflow(NodeArena arena, NodeId id, OverflowMode x, OverflowMode y) =>
        LayoutStyleTable.Edit(arena, id).SetOverflow(x, y);
    public static void Position(NodeArena arena, NodeId id, PositionType value) =>
        LayoutStyleTable.Edit(arena, id).Position = value;
    public static void Align(NodeArena arena, NodeId id, AlignSelf value) =>
        LayoutStyleTable.Edit(arena, id).AlignSelf = value;
    public static void Ratio(NodeArena arena, NodeId id, float value) =>
        LayoutStyleTable.Edit(arena, id).AspectRatio = value;
    public static void MaxHeight(NodeArena arena, NodeId id, LayoutLength value) =>
        LayoutStyleTable.Edit(arena, id).MaxHeight = value;
    public static void Display(NodeArena arena, NodeId id, LayoutDisplayMode value) =>
        LayoutStyleTable.Edit(arena, id).Display = value;

    // CLR parsers with out parameters, culture-sensitive numeric formatting and enum conversions.
    public static bool Email(string text) =>
        System.Net.Mail.MailAddress.TryCreate(text, out var mail) && mail.Address == text;
    public static bool AbsoluteUri(string text) => Uri.TryCreate(text, UriKind.Absolute, out _);
    public static double? InvariantDouble(string text) =>
        double.TryParse(text, NumberStyles.Float,
            CultureInfo.InvariantCulture, out var value) ? value : null;
    public static bool Date(string text) => DateOnly.TryParseExact(text, "yyyy-MM-dd",
        CultureInfo.InvariantCulture, DateTimeStyles.None, out _);
    public static bool Clock(string text) => TimeOnly.TryParseExact(text, ["HH:mm", "HH:mm:ss", "HH:mm:ss.FFF"],
        CultureInfo.InvariantCulture, DateTimeStyles.None, out _);
    public static bool LocalDateTime(string text) => DateTime.TryParseExact(text,
        ["yyyy-MM-dd'T'HH:mm", "yyyy-MM-dd'T'HH:mm:ss", "yyyy-MM-dd'T'HH:mm:ss.FFF"],
        CultureInfo.InvariantCulture, DateTimeStyles.None, out _);

    public static DayOfWeek DayOfWeek(int n) => (DayOfWeek)n;
    public static string FormatDouble(double value, string? format, IFormatProvider culture) =>
        value.ToString(format, culture);
    public static string Format(float value, string format) => value.ToString(format);
    public static string FormatInt(int value, IFormatProvider culture) => value.ToString(culture);
    public static string Week(int year, int week) => FormattableString.Invariant($"{year:0000}-W{week:00}");
    public static string Hex(long value) => value.ToString("x2", CultureInfo.InvariantCulture);
    public static string DecimalStep(string value, int delta, IFormatProvider culture)
    {
        decimal.TryParse(value, NumberStyles.Float, culture, out var n);
        return (n + delta).ToString(culture);
    }
    public static bool IsNumber(string value) =>
        decimal.TryParse(value, NumberStyles.Number, CultureInfo.InvariantCulture, out _);
    public static int CompareNumbers(string left, string right) =>
        decimal.Compare(decimal.Parse(left, CultureInfo.InvariantCulture), decimal.Parse(right, CultureInfo.InvariantCulture));
    public static BoxShadowToken NoShadow => default;
    public static TextMetrics Measure(ITextMeasurer measurer, TextMeasureRequest request) => measurer.Measure(request);

    public static VirtualKey Key(ushort value) => (VirtualKey)value;
    public static int Code(VirtualKey key) => (int)key;
    public static int Day(DayOfWeek d) => (int)d;
    public static int Ordinal(Variant value) => (int)value;
    public static void Semantics(NodeArena arena, NodeId id, SemanticsOverride value) =>
        SemanticsTree.SetSemantics(arena, id, value);
    public static void Options(NodeArena arena, NodeId id, TextInputOptions value) =>
        NodeTextInputOptionsTable.SetOptions(arena, id, value);
}

// Kotlin extension methods use these internal entry points to dispatch protected virtual
// hooks on the original C# instance. This also preserves overrides in consumer subclasses.
public abstract partial class ShadComponent
{
    internal T? FindAncestor<T>() where T : ShadComponent => Ancestor<T>();
    internal NodeArena HostArena => Arena;
    internal ConditionalSlot NewBranch(NodeId parent, ref DisposableBag disposables) => Branch(parent, ref disposables);
    internal NodeId CreateChild(ref ComponentMountContext ctx, NodeId parent, string name,
        ElementTag tag = ElementTag.Div) => Child(ref ctx, parent, name, tag);
    internal string PartId(string part) => Key(part);
    internal LucideIcon MountPartIcon(ref ComponentMountContext ctx, NodeId parent, ref DisposableBag d,
        string part, LucideIconData data, float size = 16, NodeId before = default) =>
        MountIcon(ref ctx, parent, ref d, part, data, size, before);
    internal ShadTheme CurrentTheme => Palette;
    internal NodeId MountPart(ref ComponentMountContext ctx, NodeId parent, ref DisposableBag disposables,
        string name, string? text, string debugName, bool useDefault = false) =>
        Part(ref ctx, parent, ref disposables, name, text, debugName, useDefault);
    internal void MakeScrollable(NodeId node, bool horizontal = false) => Scroll(node, horizontal);
    internal BoxShadowLayer DefaultShadow => Shadow;
    internal void ShowNode(NodeId node, bool visible) => Show(node, visible);
    internal void StyleNode(NodeId node, Action<InlineStyleBuilder> configure) => Style(node, configure);
    internal void SetPartText(NodeId node, string? text) => UpdateText(node, text);
    internal void WatchAnimationFrames(Action<double> tick, Func<bool>? active = null) => WatchFrames(tick, active);
    internal string GetDebugTypeName() => GetType().Name;
}

public abstract partial class ShadControl
{
    internal NodeId CreateAction(ref ComponentMountContext ctx, NodeId parent, string part, string text, Action click) =>
        ActionNode(ref ctx, parent, part, text, click);
    internal void ConsumeEvent(RoutedEvent e) => Consume(e);
    internal bool IsNodeFocused(NodeId node) => Focused(node);
    internal bool IsNodeHovered(NodeId node) => Hovered(node);
    internal NodeId CreateIconAction(ref ComponentMountContext ctx, NodeId parent, ref DisposableBag d,
        string part, LucideIconData data, Action click,
        string? slot = null, float size = 16) => IconAction(ref ctx, parent, ref d, part, data, click, slot, size);
    internal void ApplyControlState(NodeId node, SemanticsRole role, string name, bool? check = null, string? value = null) =>
        SetControlState(node, role, name, check, value);
    internal bool IsNodeDisabled(NodeId node) => IsDisabled(node);
}
