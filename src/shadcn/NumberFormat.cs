using System.Globalization;

namespace shadcn;

public enum SignDisplay { Auto, Always, ExceptZero, Negative, Never }
public enum NumberNotation { Standard, Scientific, Engineering, Compact }
public enum NumberRounding { HalfExpand, HalfEven, Ceil, Floor, Trunc, Expand, HalfTrunc, HalfCeil, HalfFloor }

/// <summary>NumberField display and edit use the same symbols, scaling and unit suffixes.</summary>
public sealed class NumberFormat
{
    public int MinimumIntegerDigits { get; set; } = 1;
    public int MinimumFractionDigits { get; set; } = -1;
    public int MaximumFractionDigits { get; set; } = -1;
    public int MinimumSignificantDigits { get; set; } = -1;
    public int MaximumSignificantDigits { get; set; } = -1;
    public int RoundingIncrement { get; set; } = 1;
    public NumberRounding RoundingMode { get; set; }
    public SignDisplay Sign { get; set; }
    public NumberNotation Notation { get; set; }
    public string? Unit { get; set; }
    public string? Currency { get; set; }
    public bool Accounting { get; set; }
    public bool StripIfInteger { get; set; }
    public bool Grouping { get; set; } = true;
    public bool Percent { get; set; }
    public bool Monetary { get; set; }
    private static readonly string[] Compact = ["", "K", "M", "B", "T"];
    private static readonly string[] EastAsian = ["", "万", "亿", "万亿"];
    private static string[] Suffixes(CultureInfo culture) => culture.TwoLetterISOLanguageName == "zh" ? EastAsian : Compact;

    private double Round(double value, int places)
    {
        var increment = RoundingIncrement * Math.Pow(10, -places);
        if (!double.IsFinite(increment) || increment <= 0) return value;
        var n = value / increment;
        if (Math.Abs(n) >= 1e15) return value;
        // Compensate for binary roundoff around decimal half steps.
        var abs = Math.Abs(n);
        var almostHalf = Math.Abs(abs - Math.Floor(abs) - 0.5) <= Math.Min(1e-7, 2e-15 * abs);
        if (almostHalf) n = Math.CopySign(Math.Floor(abs) + 0.5, n);
        return increment * (RoundingMode switch
        {
            NumberRounding.Floor => Math.Floor(n), NumberRounding.Ceil => Math.Ceiling(n),
            NumberRounding.Trunc => Math.Truncate(n), NumberRounding.Expand => Math.CopySign(Math.Ceiling(abs), n),
            NumberRounding.HalfEven => Math.Round(n, MidpointRounding.ToEven),
            NumberRounding.HalfTrunc when almostHalf => Math.Truncate(n),
            NumberRounding.HalfCeil when almostHalf => Math.Ceiling(n),
            NumberRounding.HalfFloor when almostHalf => Math.Floor(n),
            _ => Math.Round(n, MidpointRounding.AwayFromZero)
        });
    }

    private string CurrencySymbol(CultureInfo culture) => Currency?.ToUpperInvariant() switch
    {
        null => culture.NumberFormat.CurrencySymbol, "USD" => "$", "EUR" => "€", "GBP" => "£",
        "CNY" or "JPY" => "¥", "KRW" => "₩", "INR" => "₹", _ => Currency
    };
    public string Format(double value, CultureInfo culture)
    {
        if (!double.IsFinite(value)) return value.ToString(culture);
        var info = culture.NumberFormat;
        var amount = Percent ? value * 100 : value;
        var suffix = "";
        var power = amount == 0 ? 0 : (int)Math.Floor(Math.Log10(Math.Abs(amount)));
        if (Notation == NumberNotation.Compact)
        {
            var suffixes = Suffixes(culture);
            var digits = suffixes == EastAsian ? 4 : 3;
            var index = Math.Clamp(power / digits, 0, suffixes.Length - 1);
            amount /= Math.Pow(10, index * digits);
            suffix = suffixes[index];
        }
        else if (Notation is NumberNotation.Engineering or NumberNotation.Scientific)
        {
            var exponent = Notation == NumberNotation.Engineering ? (int)Math.Floor(power / 3d) * 3 : power;
            amount /= Math.Pow(10, Math.Max(-323, exponent));
            suffix = "E" + exponent.ToString(CultureInfo.InvariantCulture);
        }
        var currencyDigits = Currency is "JPY" or "KRW" ? 0 : info.CurrencyDecimalDigits;
        var min = MinimumFractionDigits >= 0 ? MinimumFractionDigits : Monetary ? currencyDigits : 0;
        var max = MaximumFractionDigits >= 0 ? MaximumFractionDigits : Math.Max(min, Monetary ? currencyDigits : Percent ? 0 : 3);
        if (MinimumSignificantDigits > 0 || MaximumSignificantDigits > 0)
        {
            var magnitude = amount == 0 ? 1 : 1 + (int)Math.Floor(Math.Log10(Math.Abs(amount)));
            min = Math.Max(0, Math.Max(1, MinimumSignificantDigits) - magnitude);
            max = (MaximumSignificantDigits > 0 ? MaximumSignificantDigits : 21) - magnitude;
        }
        amount = Round(amount, max);
        if (StripIfInteger && amount == Math.Truncate(amount)) min = max = 0;
        max = Math.Clamp(max, 0, 100);
        min = Math.Clamp(min, 0, max);
        var integer = (Grouping ? "#,##" : "") + new string('0', Math.Clamp(MinimumIntegerDigits,1,21));
        var pattern = integer + (max == 0 ? "" : "." + new string('0', min) + new string('#', max - min));
        var text = Math.Abs(amount).ToString(pattern, culture) + suffix;
        if (Monetary)
        {
            var symbol = CurrencySymbol(culture);
            text = info.CurrencyPositivePattern switch
            {
                1 => text + symbol, 2 => symbol + " " + text, 3 => text + " " + symbol, _ => symbol + text
            };
        }
        if (Percent) text = info.PercentPositivePattern switch
        {
            0 => text + " " + info.PercentSymbol, 2 => info.PercentSymbol + text, 3 => info.PercentSymbol + " " + text,
            _ => text + info.PercentSymbol
        };
        if (Unit is { Length: > 0 }) text += " " + Unit;
        if (Sign == SignDisplay.Never || (Sign is SignDisplay.Negative or SignDisplay.ExceptZero && amount == 0)) return text;
        if (double.IsNegative(amount)) return Monetary && Accounting ? "(" + text + ")" : info.NegativeSign + text;
        return Sign is SignDisplay.Always or SignDisplay.ExceptZero ? info.PositiveSign + text : text;
    }
    public double Parse(string input, CultureInfo culture)
    {
        var text = input.Trim();
        var multiplier = Percent ? 0.01 : 1d;
        if (Accounting && text.StartsWith('(') && text.EndsWith(')')) { multiplier *= -1; text = text[1..^1].Trim(); }
        if (Unit is { Length: > 0 } && text.EndsWith(Unit, StringComparison.Ordinal)) text = text[..^Unit.Length].Trim();
        if (Monetary && CurrencySymbol(culture) is { Length: > 0 } symbol) text = text.Replace(symbol, "").Trim();
        if (Percent) text = text.Replace(culture.NumberFormat.PercentSymbol, "").Trim();
        if (Notation == NumberNotation.Compact)
        {
            var suffixes = Suffixes(culture);
            for (var i = suffixes.Length - 1; i > 0; i--)
            {
                if (!text.EndsWith(suffixes[i], StringComparison.Ordinal)) continue;
                text = text[..^suffixes[i].Length];
                multiplier *= Math.Pow(10, (suffixes == EastAsian ? 4 : 3) * i);
                break;
            }
        }
        return double.TryParse(text, NumberStyles.Float | NumberStyles.AllowThousands, culture, out var parsed)
            ? parsed * multiplier : double.NaN;
    }
}
