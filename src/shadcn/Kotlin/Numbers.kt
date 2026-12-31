package shadcn

import System.Globalization.CultureInfo
import System.Globalization.NumberStyles
import System.Math
import System.MidpointRounding
import kotlin.clr.byref

private val compactSuffixes = listOf("", "K", "M", "B", "T")
private val chineseSuffixes = listOf("", "万", "亿", "万亿")

private fun CultureInfo.suffixes() = if (TwoLetterISOLanguageName == "zh") chineseSuffixes else compactSuffixes

private fun CultureInfo.compactDigits() = if (TwoLetterISOLanguageName == "zh") 4 else 3

@kotlin.clr.ClrEnum
enum class SignDisplay(value: Int) {
    Auto(0),
    Always(1),
    ExceptZero(2),
    Negative(3),
    Never(4),
}

@kotlin.clr.ClrEnum
enum class NumberNotation(value: Int) {
    Standard(0),
    Scientific(1),
    Engineering(2),
    Compact(3),
}

@kotlin.clr.ClrEnum
enum class NumberRounding(value: Int) {
    HalfExpand(0),
    HalfEven(1),
    Ceil(2),
    Floor(3),
    Trunc(4),
    Expand(5),
    HalfTrunc(6),
    HalfCeil(7),
    HalfFloor(8),
}

class NumberFormat {
    var MinimumIntegerDigits: Int = 1
    var MinimumFractionDigits: Int = -1
    var MaximumFractionDigits: Int = -1
    var MinimumSignificantDigits: Int = -1
    var MaximumSignificantDigits: Int = -1
    var RoundingIncrement: Int = 1
    var RoundingMode: NumberRounding = shadcn.NumberRounding.HalfExpand
    var Sign: SignDisplay = shadcn.SignDisplay.Auto
    var Notation: NumberNotation = shadcn.NumberNotation.Standard
    var Unit: String? = null
    var Currency: String? = null
    var Accounting: Boolean = false
    var StripIfInteger: Boolean = false
    var Grouping: Boolean = true
    var Percent: Boolean = false
    var Monetary: Boolean = false

    private fun roundToIncrement(value: Double, places: Int): Double {
        val increment = RoundingIncrement * Math.Pow(10.0, -places.toDouble())
        if (!increment.isFinite() || increment <= 0) return value
        var n = value / increment
        val magnitude = Math.Abs(n)
        if (magnitude >= 1e15) return value

        // Compensate for binary roundoff around decimal half steps.
        val half = Math.Abs(magnitude - Math.Floor(magnitude) - 0.5) <= minOf(1e-7, 2e-15 * magnitude)
        if (half) n = Math.CopySign(Math.Floor(magnitude) + 0.5, n)
        return increment *
            when {
                RoundingMode == NumberRounding.Floor -> Math.Floor(n)
                RoundingMode == NumberRounding.Ceil -> Math.Ceiling(n)
                RoundingMode == NumberRounding.Trunc -> Math.Truncate(n)
                RoundingMode == NumberRounding.Expand -> Math.CopySign(Math.Ceiling(magnitude), n)
                RoundingMode == NumberRounding.HalfEven -> Math.Round(n, MidpointRounding.ToEven)
                half && RoundingMode == NumberRounding.HalfTrunc -> Math.Truncate(n)
                half && RoundingMode == NumberRounding.HalfCeil -> Math.Ceiling(n)
                half && RoundingMode == NumberRounding.HalfFloor -> Math.Floor(n)
                else -> Math.Round(n, MidpointRounding.AwayFromZero)
            }
    }

    private fun currencySymbol(culture: CultureInfo): String {
        val currency = Currency ?: return culture.NumberFormat.CurrencySymbol
        return when (currency.uppercase()) {
            "USD" -> "$"
            "EUR" -> "€"
            "GBP" -> "£"
            "CNY",
            "JPY" -> "¥"
            "KRW" -> "₩"
            "INR" -> "₹"
            else -> currency
        }
    }

    fun Format(value: Double, culture: System.Globalization.CultureInfo): String {
        if (!value.isFinite()) return Interop.FormatDouble(value, null, culture)
        val info = culture.NumberFormat
        var amount = if (Percent) value * 100 else value
        var suffix = ""
        val power = if (amount == 0.0) 0 else Math.Floor(Math.Log10(Math.Abs(amount))).toInt()
        if (Notation == NumberNotation.Compact) {
            val suffixes = culture.suffixes()
            val digits = culture.compactDigits()
            val index = (power / digits).coerceIn(0, suffixes.lastIndex)
            amount /= Math.Pow(10.0, (index * digits).toDouble())
            suffix = suffixes[index]
        } else if (Notation == NumberNotation.Engineering || Notation == NumberNotation.Scientific) {
            val exponent = if (Notation == NumberNotation.Engineering) Math.Floor(power / 3.0).toInt() * 3 else power
            amount /= Math.Pow(10.0, maxOf(-323, exponent).toDouble())
            suffix = "E" + Interop.FormatInt(exponent, CultureInfo.InvariantCulture)
        }
        val digits = if (Currency == "JPY" || Currency == "KRW") 0 else info.CurrencyDecimalDigits
        var min = if (MinimumFractionDigits >= 0) MinimumFractionDigits else if (Monetary) digits else 0
        var max =
            if (MaximumFractionDigits >= 0) MaximumFractionDigits
            else maxOf(min, if (Monetary) digits else if (Percent) 0 else 3)
        if (MinimumSignificantDigits > 0 || MaximumSignificantDigits > 0) {
            val magnitude = if (amount == 0.0) 1 else 1 + Math.Floor(Math.Log10(Math.Abs(amount))).toInt()
            min = maxOf(0, maxOf(1, MinimumSignificantDigits) - magnitude)
            max = (if (MaximumSignificantDigits > 0) MaximumSignificantDigits else 21) - magnitude
        }
        amount = roundToIncrement(amount, max)
        if (StripIfInteger && amount == Math.Truncate(amount)) {
            min = 0
            max = 0
        }
        max = max.coerceIn(0, 100)
        min = min.coerceIn(0, max)
        val integer = (if (Grouping) "#,##" else "") + "0".repeat(MinimumIntegerDigits.coerceIn(1, 21))
        val pattern = integer + if (max == 0) "" else "." + "0".repeat(min) + "#".repeat(max - min)
        var text = Interop.FormatDouble(Math.Abs(amount), pattern, culture) + suffix
        if (Monetary) {
            val symbol = currencySymbol(culture)
            text =
                when (info.CurrencyPositivePattern) {
                    1 -> text + symbol
                    2 -> "$symbol $text"
                    3 -> "$text $symbol"
                    else -> symbol + text
                }
        }
        if (Percent) {
            val symbol = info.PercentSymbol
            text =
                when (info.PercentPositivePattern) {
                    0 -> "$text $symbol"
                    2 -> symbol + text
                    3 -> "$symbol $text"
                    else -> text + symbol
                }
        }
        val unit = this.Unit
        if (!unit.isNullOrEmpty()) text += " $unit"
        if (
            Sign == SignDisplay.Never ||
                (Sign == SignDisplay.Negative || Sign == SignDisplay.ExceptZero) && amount == 0.0
        )
            return text
        if (System.Double.IsNegative(amount)) return if (Monetary && Accounting) "($text)" else info.NegativeSign + text
        return if (Sign == SignDisplay.Always || Sign == SignDisplay.ExceptZero) info.PositiveSign + text else text
    }

    fun Parse(input: String, culture: System.Globalization.CultureInfo): Double {
        var text = input.trim()
        var multiplier = if (Percent) 0.01 else 1.0
        if (Accounting && text.startsWith('(') && text.endsWith(')')) {
            multiplier *= -1.0
            text = text.substring(1, text.length - 1).trim()
        }
        val unit = this.Unit
        if (!unit.isNullOrEmpty() && text.endsWith(unit)) text = text.dropLast(unit.length).trim()
        if (Monetary) {
            val symbol = currencySymbol(culture)
            if (symbol.isNotEmpty()) text = text.replace(symbol, "").trim()
        }
        if (Percent) text = text.replace(culture.NumberFormat.PercentSymbol, "").trim()
        if (Notation == NumberNotation.Compact) {
            val suffixes = culture.suffixes()
            for (i in suffixes.lastIndex downTo 1) {
                if (!text.endsWith(suffixes[i])) continue
                text = text.dropLast(suffixes[i].length)
                multiplier *= Math.Pow(10.0, (culture.compactDigits() * i).toDouble())
                break
            }
        }
        var parsed = 0.0
        return if (
            System.Double.TryParse(text, NumberStyles.Float or NumberStyles.AllowThousands, culture, byref(parsed))
        )
            parsed * multiplier
        else Double.NaN
    }
}
