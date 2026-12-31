package shadcn

import System.Globalization.CultureInfo
import System.Globalization.DateTimeStyles
import System.Globalization.NumberStyles
import WowUI.Core.*
import WowUI.Layout.*
import WowUI.Platform.Abstractions.*
import kotlin.clr.byref

/** CLR value-type writes and culture-sensitive conversions shared by the controls. */
internal object Interop {
    fun Own(bag: kotlin.clr.ClrRef<DisposableBag>, item: System.IDisposable) {
        bag.value.Add(item)
    }

    val NoShadow
        get() = System.Activator.CreateInstance<WowUI.Style.BoxShadowToken>()

    fun Key(c: UShort): VirtualKey = Clr.Key(c)

    fun Code(v: VirtualKey) = Clr.Code(v)

    fun Day(v: System.DayOfWeek) = System.Convert.ToInt32(v)

    fun DayOfWeek(code: Int) = System.Enum.ToObject(System.DayOfWeek::class as System.Type, code) as System.DayOfWeek

    fun Ordinal(v: Variant) = System.Convert.ToInt32(v)

    fun Token(x: Float) = System.Convert.ToString(x, CultureInfo.InvariantCulture)

    fun NoShrink(a: NodeArena, id: NodeId) {
        var spec by byref(a.GetLayoutSpec(id))
        spec.FlexShrink = 0f
    }

    fun Overflow(a: NodeArena, id: NodeId, x: OverflowMode, y: OverflowMode) {
        var spec by byref(LayoutStyleTable.Edit(a, id))
        spec.SetOverflow(x, y)
    }

    fun Position(a: NodeArena, id: NodeId, value: PositionType) {
        var spec by byref(LayoutStyleTable.Edit(a, id))
        spec.Position = value
    }

    fun Align(a: NodeArena, id: NodeId, value: AlignSelf) {
        var spec by byref(LayoutStyleTable.Edit(a, id))
        spec.AlignSelf = value
    }

    fun Ratio(a: NodeArena, id: NodeId, value: Float) {
        var spec by byref(LayoutStyleTable.Edit(a, id))
        spec.AspectRatio = value
    }

    fun MaxHeight(a: NodeArena, id: NodeId, value: LayoutLength) {
        var spec by byref(LayoutStyleTable.Edit(a, id))
        spec.MaxHeight = value
    }

    fun Display(a: NodeArena, id: NodeId, value: LayoutDisplayMode) {
        var spec by byref(LayoutStyleTable.Edit(a, id))
        spec.Display = value
    }

    fun InvariantDouble(text: String): Double? {
        var num = 0.0
        return if (System.Double.TryParse(text, NumberStyles.Float, CultureInfo.InvariantCulture, byref(num))) num
        else null
    }

    fun Date(text: String): Boolean {
        var tmp = System.DateOnly.MinValue
        return System.DateOnly.TryParseExact(
            text,
            "yyyy-MM-dd",
            CultureInfo.InvariantCulture,
            DateTimeStyles.None,
            byref(tmp),
        )
    }

    fun Clock(text: String): Boolean {
        var tmp = System.TimeOnly.MinValue
        return System.TimeOnly.TryParseExact(
            text,
            arrayOf("HH:mm", "HH:mm:ss", "HH:mm:ss.FFF"),
            CultureInfo.InvariantCulture,
            DateTimeStyles.None,
            byref(tmp),
        )
    }

    fun LocalDateTime(text: String): Boolean {
        var tmp = System.DateTime.MinValue
        return System.DateTime.TryParseExact(
            text,
            arrayOf("yyyy-MM-dd'T'HH:mm", "yyyy-MM-dd'T'HH:mm:ss", "yyyy-MM-dd'T'HH:mm:ss.FFF"),
            CultureInfo.InvariantCulture,
            DateTimeStyles.None,
            byref(tmp),
        )
    }

    fun FormatDouble(value: Double, pattern: String?, culture: System.IFormatProvider): String =
        Clr.Format(value, pattern, culture)

    fun Format(value: Float, pattern: String): String = Clr.FormatSingle(value, pattern)

    fun FormatInt(value: Int, culture: System.IFormatProvider): String = System.Convert.ToString(value, culture)

    fun Week(year: Int, week: Int): String =
        System.String.Format(CultureInfo.InvariantCulture, "{0:0000}-W{1:00}", year, week)

    fun Hex(value: Long): String = System.String.Format(CultureInfo.InvariantCulture, "{0:x2}", value)

    fun DecimalStep(text: String, delta: Int, culture: System.IFormatProvider): String {
        var n = System.Decimal.Zero
        System.Decimal.TryParse(text, NumberStyles.Float, culture, byref(n))
        return System.Decimal.Add(n, System.Decimal(delta)).ToString(culture)
    }

    fun IsNumber(text: String): Boolean {
        var n = System.Decimal.Zero
        return System.Decimal.TryParse(text, NumberStyles.Number, CultureInfo.InvariantCulture, byref(n))
    }

    fun CompareNumbers(a: String, b: String) =
        System.Decimal.Compare(
            System.Decimal.Parse(a, CultureInfo.InvariantCulture),
            System.Decimal.Parse(b, CultureInfo.InvariantCulture),
        )

    fun Measure(m: ITextMeasurer, r: TextMeasureRequest): TextMetrics {
        var q = r
        return m.Measure(byref(q))
    }

    fun Semantics(a: NodeArena, id: NodeId, value: SemanticsOverride) {
        var s = value
        SemanticsTree.SetSemantics(a, id, byref(s))
    }

    fun Options(a: NodeArena, id: NodeId, value: TextInputOptions) {
        var o = value
        NodeTextInputOptionsTable.SetOptions(a, id, byref(o))
    }

    fun Email(text: String): Boolean {
        var mail: System.Net.Mail.MailAddress? = null
        return System.Net.Mail.MailAddress.TryCreate(text, byref(mail)) && mail?.Address == text
    }

    fun AbsoluteUri(text: String): Boolean {
        var uri: System.Uri? = null
        return System.Uri.TryCreate(text, System.UriKind.Absolute, byref(uri))
    }
}
