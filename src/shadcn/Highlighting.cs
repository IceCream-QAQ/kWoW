using System.Globalization;
using WowUI.Controls;
using WowUI.Core;
using WowUI.Style;

namespace shadcn;

/// <summary>Applies the token-level declarations produced by a Shiki highlighter, without evaluating markup.</summary>
public sealed class TokenStyle
{
    private readonly Dictionary<string, string> _properties = new(StringComparer.OrdinalIgnoreCase);
    public void Set(string name, string value) => _properties[name.Trim()] = value.Trim();
    private static ColorRgba? Color(string value)
    {
        if (value == "transparent") return default(ColorRgba);
        if (value.StartsWith("rgb(") || value.StartsWith("rgba("))
        {
            var parts = value[(value.IndexOf('(') + 1)..].TrimEnd(')').Split([',',' ','/'], StringSplitOptions.RemoveEmptyEntries);
            if (parts.Length is 3 or 4 && byte.TryParse(parts[0], out var r) && byte.TryParse(parts[1], out var g)
                && byte.TryParse(parts[2], out var b))
                return new(r,g,b,parts.Length == 4 && float.TryParse(parts[3], CultureInfo.InvariantCulture, out var alpha)
                    ? (byte)Math.Round(Math.Clamp(alpha, 0, 1) * 255) : (byte)255);
            return null;
        }
        if (!value.StartsWith('#')) return null;
        var hex = value[1..];
        if (hex.Length is 3 or 4) hex = string.Concat(hex.Select(ch => new string(ch, 2)));
        if (hex.Length == 6) hex += "ff";
        if (hex.Length != 8 || !uint.TryParse(hex, NumberStyles.HexNumber, CultureInfo.InvariantCulture, out var c)) return null;
        return new((byte)(c >> 24), (byte)(c >> 16), (byte)(c >> 8), (byte)c);
    }
    internal void Apply(InlineStyleBuilder style, bool dark)
    {
        var prefix = dark ? "--shiki-dark" : "--shiki-light";
        string Read(string name, string suffix)
        {
            var value = _properties.GetValueOrDefault(prefix + suffix) ?? _properties.GetValueOrDefault(name, "");
            return value.StartsWith("var(") ? _properties.GetValueOrDefault(value[4..].TrimEnd(')'), "") : value;
        }
        if (Color(Read("color","")) is { } foreground) style.Color(foreground);
        if ((Color(Read("background-color","-bg")) ?? Color(Read("background","-bg"))) is { } bg) style.Background(bg);
        var weight = Read("font-weight","-font-weight");
        if (weight == "bold") style.FontWeight(700);
        else if (weight == "normal") style.FontWeight(400);
        else if (int.TryParse(weight, out var n)) style.FontWeight(Math.Clamp(n, 1, 1000));
        if (Read("font-style","-font-style") is "italic" or "oblique") style.Declaration.FontStyle = CssFontStyle.Italic;
        var decoration = Read("text-decoration","-text-decoration");
        if (decoration != "")
        {
            var lines = CssTextDecorationLine.None;
            if (decoration.Contains("underline")) lines |= CssTextDecorationLine.Underline;
            if (decoration.Contains("line-through")) lines |= CssTextDecorationLine.LineThrough;
            if (decoration.Contains("overline")) lines |= CssTextDecorationLine.Overline;
            style.Declaration.TextDecorationLine = lines;
        }
        if (float.TryParse(Read("opacity","-opacity"), CultureInfo.InvariantCulture, out var opacity)) style.Opacity(Math.Clamp(opacity,0,1));
        if (Read("font-family","-font-family") is { Length: > 0 } family) style.FontFamily(family);
        if (float.TryParse(Read("font-size","-font-size").Replace("px",""), CultureInfo.InvariantCulture, out var size) && size > 0) style.FontSize(size);
    }
}
