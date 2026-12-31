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

    public string Format(double value, CultureInfo culture) => impl.NumbersKt.format(this, value, culture);
    public double Parse(string input, CultureInfo culture) => impl.NumbersKt.parse(this, input, culture);
}
