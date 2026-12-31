package shadcn.kwow

import System.DateOnly
import WowUI.Controls.UiComponentNode
import WowUI.Platform.Abstractions.SelectedFileInfo
import wowui.kotlin.UiDsl
import wowui.kotlin.UiScope
import wowui.kotlin.batch
import wowui.kotlin.children
import wowui.kotlin.slot
import kotlin.reflect.KMutableProperty0

import wowui.kotlin.view

typealias CalendarLayout = shadcn.CalendarLayout
typealias WeekdayFormat = shadcn.WeekdayFormat
typealias FixedDate = shadcn.FixedDate

private fun <C : shadcn.Calendar> UiComponentNode<C>.calendarProps(
    minValue: DateOnly?, maxValue: DateOnly?,
    placeholder: KMutableProperty0<DateOnly>?, defaultPlaceholder: DateOnly?,
    weekStartsOn: Int, fixedWeeks: Boolean, numberOfMonths: Int, pagedNavigation: Boolean,
    readOnly: Boolean, disabled: Boolean, initialFocus: Boolean, calendarLabel: String?,
    weekdayFormat: WeekdayFormat, layout: CalendarLayout,
    yearRange: IntRange, disableDaysOutsideCurrentView: Boolean,
    isDateDisabled: ((DateOnly) -> Boolean)?, isDateUnavailable: ((DateOnly) -> Boolean)?,
    renderDay: (UiScope.(DateOnly) -> Unit)?, onUpdatePlaceholder: ((DateOnly) -> Unit)?
): UiComponentNode<C> {
    Configure {
        it.MinValue = minValue
        it.MaxValue = maxValue
        it.WeekStartsOn = weekStartsOn
        it.Placeholder = defaultPlaceholder
        it.NumberOfMonths = numberOfMonths
        it.FixedWeeks = fixedWeeks
        it.PagedNavigation = pagedNavigation
        it.WeekdayFormat = weekdayFormat
        it.ReadOnly = readOnly
        it.Disabled = disabled
        it.InitialFocus = initialFocus
        it.CalendarLabel = calendarLabel
        it.Layout = layout
        it.MinYear = yearRange.first
        it.MaxYear = yearRange.last
        it.DisableDaysOutsideCurrentView = disableDaysOutsideCurrentView
        if (isDateDisabled != null) it.IsDateDisabled = { day -> isDateDisabled(day) }
        if (isDateUnavailable != null) it.IsDateUnavailable = { day -> isDateUnavailable(day) }
        if (renderDay != null) it.RenderDay = { day -> view { renderDay(day) } }
        it.PlaceholderChanged = { day -> placeholder?.set(day); onUpdatePlaceholder?.invoke(day) }
    }
    if (placeholder != null) Bind { it.Placeholder = placeholder.get() }
    return this
}

fun UiScope.Calendar(modelValue: KMutableProperty0<DateOnly>? = null, defaultValue: DateOnly? = null,
    minValue: DateOnly? = null, maxValue: DateOnly? = null,
    placeholder: KMutableProperty0<DateOnly>? = null, defaultPlaceholder: DateOnly? = null,
    weekStartsOn: Int = 1, fixedWeeks: Boolean = false, numberOfMonths: Int = 1, pagedNavigation: Boolean = false,
    readOnly: Boolean = false, disabled: Boolean = false, initialFocus: Boolean = false, calendarLabel: String? = null,
    weekdayFormat: WeekdayFormat = WeekdayFormat.Narrow, layout: CalendarLayout = CalendarLayout.Label,
    yearRange: IntRange = 1..9999, disableDaysOutsideCurrentView: Boolean = false,
    isDateDisabled: ((DateOnly) -> Boolean)? = null, isDateUnavailable: ((DateOnly) -> Boolean)? = null,
    renderHeading: (UiScope.(DateOnly) -> Unit)? = null,
    renderDay: (UiScope.(DateOnly) -> Unit)? = null, onUpdatePlaceholder: ((DateOnly) -> Unit)? = null,
    preventDeselect: Boolean = true, onUpdateModelValue: ((DateOnly) -> Unit)? = null) =
    component(shadcn.Calendar()).calendarProps(minValue, maxValue, placeholder, defaultPlaceholder, weekStartsOn, fixedWeeks,
        numberOfMonths, pagedNavigation, readOnly, disabled, initialFocus, calendarLabel, weekdayFormat,
        layout, yearRange, disableDaysOutsideCurrentView, isDateDisabled, isDateUnavailable, renderDay, onUpdatePlaceholder)
    .also { node -> if (renderHeading != null) node.scopedSlot("calendar-heading", { it.Month }, renderHeading) }
    .Configure {
        it.Value = defaultValue
        it.PreventDeselect = preventDeselect
        it.ValueChanged = { day -> modelValue?.set(day); onUpdateModelValue?.invoke(day) }
    }.also { node -> if (modelValue != null) node.Bind { it.Value = modelValue.get() } }

fun UiScope.Calendar(values: KMutableProperty0<List<DateOnly>>, multiple: Boolean, preventDeselect: Boolean = false,
                     numberOfMonths: Int = 1) =
    component(shadcn.Calendar()).Configure {
        require(multiple)
        it.Multiple = true
        it.NumberOfMonths = numberOfMonths
        it.PreventDeselect = preventDeselect
    }.model(values, emptyList(), null, { c, v -> c.Values = v.toTypedArray() },
        { c, send -> c.ValuesChanged = { send(it.toList()) } })

fun UiScope.DatePicker(modelValue: KMutableProperty0<DateOnly?>? = null, placeholder: String? = null,
                       minValue: DateOnly? = null, maxValue: DateOnly? = null, open: KMutableProperty0<Boolean>? = null,
                       defaultValue: DateOnly? = null, defaultOpen: Boolean = false, disabled: Boolean = false,
                       onUpdateOpen: ((Boolean) -> Unit)? = null, onUpdateModelValue: ((DateOnly) -> Unit)? = null) =
    component(shadcn.DatePicker()).Configure {
        it.Value = defaultValue
        it.MinValue = minValue
        it.MaxValue = maxValue
        it.Disabled = disabled
        it.Placeholder = placeholder
        it.ValueChanged = { day -> modelValue?.set(day); onUpdateModelValue?.invoke(day) }
    }.openState(open, defaultOpen, onUpdateOpen).also { node -> if (modelValue != null) node.Bind { it.Value = modelValue.get() } }

data class DateShortcut(val label: String, val start: DateOnly, val end: DateOnly)

fun UiScope.DateRangePicker(start: KMutableProperty0<DateOnly?>? = null, end: KMutableProperty0<DateOnly?>? = null,
    placeholder: String? = null, minValue: DateOnly? = null, maxValue: DateOnly? = null, open: KMutableProperty0<Boolean>? = null,
    defaultOpen: Boolean = false, clearable: Boolean = false, clearLabel: String? = null, shortcuts: List<DateShortcut> = emptyList(),
    defaultValue: Pair<DateOnly?, DateOnly?>? = null, renderShortcut: (UiScope.(DateShortcut) -> Unit)? = null,
    onUpdateModelValue: ((DateOnly?, DateOnly?) -> Unit)? = null, onUpdateOpen: ((Boolean) -> Unit)? = null) =
    component(shadcn.DatePicker()).Configure { picker ->
        picker.Range = true
        picker.Value = defaultValue?.first
        picker.End = defaultValue?.second
        picker.Placeholder = placeholder
        picker.MinValue = minValue
        picker.MaxValue = maxValue
        picker.Clearable = clearable
        picker.ClearLabel = clearLabel
        picker.Shortcuts = shortcuts.map { it.label }.toTypedArray()
        picker.Starts = shortcuts.map { it.start }.toTypedArray()
        picker.Ends = shortcuts.map { it.end }.toTypedArray()
        picker.RangeChanged = { a, b -> batch { start?.set(a); end?.set(b) }; onUpdateModelValue?.invoke(a, b) }
    }.openState(open, defaultOpen, onUpdateOpen).also { node ->
        if (renderShortcut != null) shortcuts.forEachIndexed { i, item -> node.slot("shortcut-$i") { renderShortcut(item) } }
        if (start != null || end != null) node.Bind {
            if (start != null) it.Value = start.get()
            if (end != null) it.End = end.get()
        }
    }

fun UiScope.RangeCalendar(start: KMutableProperty0<DateOnly?>, end: KMutableProperty0<DateOnly?>,
    minValue: DateOnly? = null, maxValue: DateOnly? = null,
    placeholder: KMutableProperty0<DateOnly>? = null, defaultPlaceholder: DateOnly? = null,
    weekStartsOn: Int = 1, fixedWeeks: Boolean = false, numberOfMonths: Int = 1, pagedNavigation: Boolean = false,
    readOnly: Boolean = false, disabled: Boolean = false, initialFocus: Boolean = false, calendarLabel: String? = null,
    weekdayFormat: WeekdayFormat = WeekdayFormat.Narrow, layout: CalendarLayout = CalendarLayout.Label,
    yearRange: IntRange = 1..9999, disableDaysOutsideCurrentView: Boolean = false,
    isDateDisabled: ((DateOnly) -> Boolean)? = null, isDateUnavailable: ((DateOnly) -> Boolean)? = null,
    preventDeselect: Boolean = false, renderHeading: (UiScope.(DateOnly) -> Unit)? = null,
    renderDay: (UiScope.(DateOnly) -> Unit)? = null, onUpdatePlaceholder: ((DateOnly) -> Unit)? = null,
    maximumDays: Int = Int.MAX_VALUE, allowNonContiguousRanges: Boolean = false, fixedDate: FixedDate = FixedDate.None,
    isDateHighlightable: ((DateOnly) -> Boolean)? = null, onUpdateStartValue: ((DateOnly?) -> Unit)? = null,
    onUpdateValidModelValue: ((DateOnly, DateOnly) -> Unit)? = null) =
    component(shadcn.RangeCalendar()).calendarProps(minValue, maxValue, placeholder, defaultPlaceholder, weekStartsOn, fixedWeeks,
        numberOfMonths, pagedNavigation, readOnly, disabled, initialFocus, calendarLabel, weekdayFormat,
        layout, yearRange, disableDaysOutsideCurrentView, isDateDisabled, isDateUnavailable, renderDay, onUpdatePlaceholder)
    .also { node -> if (renderHeading != null) node.scopedSlot("calendar-heading", { it.Month }, renderHeading) }
    .Configure {
        it.PreventDeselect = preventDeselect
        require(maximumDays > 0)
        it.MaximumDays = maximumDays
        it.AllowNonContiguousRanges = allowNonContiguousRanges
        it.FixedDate = fixedDate
        if (isDateHighlightable != null) it.IsDateHighlightable = { day -> isDateHighlightable(day) }
        if (onUpdateStartValue != null) it.StartChanged = { day -> onUpdateStartValue(day) }
        if (onUpdateValidModelValue != null) it.ValidRangeChanged = { a, b -> onUpdateValidModelValue(a, b) }
        it.RangeChanged = { a, b -> batch { start.set(a); end.set(b) } }
    }.Bind { it.Value = start.get(); it.End = end.get() }

private fun <C : shadcn.InputOtp> UiComponentNode<C>.digits(value: KMutableProperty0<String>?, initial: String,
    length: Int, mask: Boolean, groups: List<Int>, disabled: Boolean, type: PinType, readOnly: Boolean,
    onComplete: ((String) -> Unit)?) = Configure {
    it.MaxLength = length
    it.Groups = groups.toIntArray()
    it.Type = type
    it.Disabled = disabled
    it.ReadOnly = readOnly
    it.Mask = mask
    if (onComplete != null) it.Completed = { code -> onComplete(code) }
}.model(value, initial, null, { c, v -> c.Value = v }, { c, send -> c.ValueChanged = { send(it) } })

typealias PinType = shadcn.InputType
data class DigitCell(val index: Int, val char: String?, val placeholderChar: String?, val active: Boolean, val masked: Boolean)
private fun <C : shadcn.InputOtp> UiComponentNode<C>.digitSlots(
    length: Int, groups: List<Int>, renderCell: (UiScope.(DigitCell) -> Unit)?, renderSeparator: (UiScope.(Int) -> Unit)?
): UiComponentNode<C> {
    if (renderSeparator != null) {
        var offset = 0
        for (i in 0 until groups.size - 1) {
            offset += groups[i]
            slot("separator-$offset") { renderSeparator(i) }
        }
    }
    if (renderCell != null) for (i in 0 until length) {
        scopedSlot("cell-$i", { c ->
            val text = c.Value.getOrNull(i)?.toString()
            val placeholder = if (c.Placeholder.isEmpty()) null else c.Placeholder[i % c.Placeholder.length].toString()
            DigitCell(i, if (c.Mask && text != null) "•" else text, placeholder, c.ActiveCell == i, c.Mask)
        }, renderCell)
    }
    return this
}

fun UiScope.InputOtp(modelValue: KMutableProperty0<String>? = null, maxlength: Int = 6, mask: Boolean = false,
                     groups: List<Int> = emptyList(), disabled: Boolean = false, numeric: Boolean = true,
                     placeholder: String = "", minlength: Int = 0, readOnly: Boolean = false, pattern: String? = null, pasteTransformer: ((String) -> String)? = null,
                     onInput: ((String) -> Unit)? = null,
                     defaultValue: String = "", type: PinType = if (numeric) PinType.Number else PinType.Text,
                     renderSeparator: (UiScope.(Int) -> Unit)? = null, renderCell: (UiScope.(DigitCell) -> Unit)? = null,
                     textAlign: String = "center", containerClass: String? = null, size: Int = 0, value: String? = null,
                     width: Int = size, height: Int = size,
                     onComplete: ((String) -> Unit)? = null) =
    component(shadcn.InputOtp()).digits(modelValue, value ?: defaultValue, maxlength,
            mask || type == PinType.Password, groups, disabled, type, readOnly, onComplete)
        .digitSlots(maxlength, groups, renderCell, renderSeparator)
        .Configure {
            it.Placeholder = placeholder
            it.TextAlign = textAlign
            it.ClassName = containerClass
            it.CellWidth = width.toFloat()
            it.CellHeight = height.toFloat()
            it.MinLength = minlength
            it.Pattern = pattern
            if (pasteTransformer != null) it.PasteTransformer = { text -> pasteTransformer(text) }
            if (onInput != null) it.InputChanged = { text -> onInput(text) }
        }

fun UiScope.PinInput(modelValue: KMutableProperty0<String>? = null, length: Int = 4, mask: Boolean = true,
                     groups: List<Int> = emptyList(), disabled: Boolean = false, numeric: Boolean = true, readOnly: Boolean = false,
                     placeholder: String = "", requireComplete: Boolean = false,
                     defaultValue: String = "", type: PinType = if (numeric) PinType.Number else PinType.Text,
                     renderSeparator: (UiScope.(Int) -> Unit)? = null, renderCell: (UiScope.(DigitCell) -> Unit)? = null,
                     onComplete: ((String) -> Unit)? = null) =
    component(shadcn.PinInput()).Configure { it.Placeholder = placeholder; it.RequireComplete = requireComplete }.digits(modelValue, defaultValue, length,
            mask || type == PinType.Password, groups, disabled, type, readOnly, onComplete)
        .digitSlots(length, groups, renderCell, renderSeparator)

typealias SignDisplay = shadcn.SignDisplay
typealias NumberRounding = shadcn.NumberRounding
typealias NumberNotation = shadcn.NumberNotation
enum class NumberStyle { Decimal, Currency, Percent, Scientific }
data class NumberFormatOptions(val locale: String? = null, val style: NumberStyle = NumberStyle.Decimal,
    val fractionDigits: Int? = null, val useGrouping: Boolean = true, val currencySymbol: String? = null,
    val alwaysSign: Boolean = false, val minimumIntegerDigits: Int = 1,
    val minimumFractionDigits: Int? = fractionDigits, val maximumFractionDigits: Int? = fractionDigits,
    val minimumSignificantDigits: Int? = null, val maximumSignificantDigits: Int? = null,
    val roundingMode: NumberRounding = NumberRounding.HalfExpand, val roundingIncrement: Int = 1,
    val signDisplay: SignDisplay = if (alwaysSign) SignDisplay.Always else SignDisplay.Auto,
    val notation: NumberNotation = if (style == NumberStyle.Scientific) NumberNotation.Scientific else NumberNotation.Standard,
    val unit: String? = null, val currency: String? = null, val accounting: Boolean = false,
    val stripIfInteger: Boolean = false) {
    internal fun nativeFormat() = shadcn.NumberFormat().also {
        require(minimumIntegerDigits in 1..21 && roundingIncrement > 0)
        require((minimumFractionDigits ?: 0) in 0..(maximumFractionDigits ?: 100) && (maximumFractionDigits ?: 100) in 0..100)
        require((minimumSignificantDigits ?: 1) in 1..(maximumSignificantDigits ?: 21) && (maximumSignificantDigits ?: 21) in 1..21)
        it.Monetary = style == NumberStyle.Currency
        it.Percent = style == NumberStyle.Percent
        it.Currency = if (currencySymbol != null) null else currency
        it.Sign = signDisplay
        it.Grouping = useGrouping
        it.Notation = notation
        it.MinimumIntegerDigits = minimumIntegerDigits
        it.MinimumFractionDigits = minimumFractionDigits ?: -1
        it.MaximumFractionDigits = maximumFractionDigits ?: -1
        it.MinimumSignificantDigits = minimumSignificantDigits ?: -1
        it.MaximumSignificantDigits = maximumSignificantDigits ?: -1
        it.StripIfInteger = stripIfInteger
        it.RoundingIncrement = roundingIncrement
        it.RoundingMode = roundingMode
        it.Accounting = accounting
        it.Unit = unit
    }
    internal fun pattern(): String {
        val kind = when (style) {
            NumberStyle.Currency -> "C"
            NumberStyle.Percent -> "P"
            NumberStyle.Scientific -> "E"
            NumberStyle.Decimal -> if (useGrouping) "N" else "F"
        }
        if (fractionDigits != null) require(fractionDigits in 0..20)
        return kind + (fractionDigits?.toString() ?: "")
    }
}

fun UiScope.NumberField(modelValue: KMutableProperty0<Double>? = null, min: Double = -Double.MAX_VALUE,
                        max: Double = Double.MAX_VALUE, step: Double = 1.0, defaultValue: Double = 0.0,
                        unit: String? = null, readOnly: Boolean = false, disabled: Boolean = false,
                        stepSnapping: Boolean = false, allowInvalid: Boolean = false, keepValueOnUnparsableInput: Boolean = false,
                        focusOnChange: Boolean = false, disableWheelChange: Boolean = false, invertWheelChange: Boolean = false,
                        format: String = "G15", formatLocale: String? = null, formatValue: ((Double) -> String)? = null,
                        parseValue: ((String) -> Double?)? = null, formatOptions: NumberFormatOptions? = null,
                        inputProps: (shadcn.Input.() -> Unit)? = null,
                         onUpdateModelValue: ((Double) -> Unit)? = null) =
    component(shadcn.NumberField()).Configure {
        it.Min = min
        it.Max = max
        it.Step = step
        it.Unit = unit
        it.ReadOnly = readOnly
        it.Disabled = disabled
        it.StepSnapping = stepSnapping
        it.AllowInvalid = allowInvalid
        it.KeepValueOnUnparsableInput = keepValueOnUnparsableInput
        it.FocusOnChange = focusOnChange
        it.DisableWheelChange = disableWheelChange
        it.InvertWheelChange = invertWheelChange
        it.Format = formatOptions?.pattern() ?: format
        it.FormatLocale = formatOptions?.locale ?: formatLocale
        if (formatOptions != null) {
            it.FormatOptions = formatOptions.nativeFormat()
            it.UseGrouping = formatOptions.useGrouping
            it.CurrencySymbol = formatOptions.currencySymbol
            it.AlwaysSign = formatOptions.alwaysSign
        }
        if (inputProps != null) it.InputProps = { input -> input.inputProps() }
        if (formatValue != null) it.FormatValue = { value -> formatValue(value) }
        if (parseValue != null) it.ParseValue = { text -> parseValue(text) ?: Double.NaN }
    }.model(modelValue, defaultValue, onUpdateModelValue, { c, v -> c.Value = v },
        { c, send -> c.ValueChanged = { send(it) } })

fun UiScope.TagsInput(modelValue: KMutableProperty0<List<String>>? = null, defaultValue: List<String> = emptyList(),
                      max: Int = 20, placeholder: String? = null, duplicate: Boolean = false, delimiter: String = ",",
                      addOnPaste: Boolean = false, addOnTab: Boolean = false, addOnBlur: Boolean = false,
                      inputProps: (shadcn.Input.() -> Unit)? = null,
                      convertValue: ((String) -> String)? = null, displayValue: ((String) -> String)? = null,
                      renderTag: (UiScope.(String, Int) -> Unit)? = null, renderRemove: (UiScope.(String, Int) -> Unit)? = null,
                      removeLabel: ((String) -> String)? = null, onInvalid: ((String) -> Unit)? = null,
                      onAddTag: ((String) -> Unit)? = null, onRemoveTag: ((String) -> Unit)? = null,
                      onUpdateModelValue: ((List<String>) -> Unit)? = null) =
    component(shadcn.TagsInput()).Configure {
        it.Max = max
        it.Placeholder = placeholder
        it.Duplicate = duplicate
        it.Delimiter = delimiter
        it.AddOnPaste = addOnPaste
        it.AddOnTab = addOnTab
        it.AddOnBlur = addOnBlur
        if (inputProps != null) it.InputProps = { input -> input.inputProps() }
        if (renderTag != null) it.RenderTag = { tag, i -> view { renderTag(tag, i) } }
        if (renderRemove != null) it.RenderRemove = { tag, i -> view { renderRemove(tag, i) } }
        if (convertValue != null) it.ConvertValue = { v -> convertValue(v) }
        if (displayValue != null) it.DisplayValue = { v -> displayValue(v) }
        if (removeLabel != null) it.RemoveLabel = { v -> removeLabel(v) }
        if (onInvalid != null) it.Invalid = { v -> onInvalid(v) }
        if (onAddTag != null) it.AddTag = { v -> onAddTag(v) }
        if (onRemoveTag != null) it.RemoveTag = { v -> onRemoveTag(v) }
    }
        .model(modelValue, defaultValue, onUpdateModelValue, { c, v -> c.Value = v.toTypedArray() },
            { c, send -> c.ValueChanged = { send(it.toList()) } })

fun UiScope.Upload(trigger: String? = null, multiple: Boolean = false, limit: Int = if (multiple) 9 else 1,
                   onRemove: ((SelectedFileInfo) -> Unit)? = null, onError: ((String) -> Unit)? = null,
                   accept: String? = null, contentType: ((SelectedFileInfo) -> String?)? = null, readOnly: Boolean = false, defaultValue: List<SelectedFileInfo> = emptyList(),
                   modelValue: KMutableProperty0<List<SelectedFileInfo>>? = null,
                   renderFile: (UiScope.(SelectedFileInfo, Int) -> Unit)? = null,
                   onUpdateModelValue: ((List<SelectedFileInfo>) -> Unit)? = null,
                   onReject: ((SelectedFileInfo, String) -> Unit)? = null, onSuccess: ((SelectedFileInfo) -> Unit)? = null,
                   onPendingChange: ((Int) -> Unit)? = null, request: (SelectedFileInfo) -> Unit = {}) =
    component(shadcn.Upload()).Configure {
        require(limit > 0)
        it.Trigger = trigger
        it.Multiple = multiple
        it.Limit = limit
        it.InitialFiles = defaultValue.toTypedArray()
        it.Accept = accept
        if (contentType != null) it.ContentType = { file -> contentType(file) }
        it.ReadOnly = readOnly
        it.FilesChanged = { files ->
            val value = files.toList()
            modelValue?.set(value)
            onUpdateModelValue?.invoke(value)
        }
        if (renderFile != null) it.RenderFile = { file, i -> view { renderFile(file, i) } }
        if (onReject != null) it.OnReject = { file, reason -> onReject(file, reason) }
        if (onSuccess != null) it.OnSuccess = { file -> onSuccess(file) }
        if (onPendingChange != null) it.PendingChanged = { n -> onPendingChange(n) }
        it.OnSelect = { file -> request(file) }
        if (onRemove != null) it.OnRemove = { file -> onRemove(file) }
        if (onError != null) it.OnError = { message -> onError(message) }
    }.also { node -> if (modelValue != null) node.Bind { it.SetFiles(modelValue.get().toTypedArray()) } }

enum class FixedColumn { None, Left, Right, Start, End }
data class TableCell<T>(val row: T, val column: Column<T>, val rowIndex: Int, val columnIndex: Int, val value: String)
private class Heading<T>(val column: Column<T>, val depth: Int, val start: Int, val span: Int)

class Column<T>(val title: String, val sortable: Boolean = false, val value: (T) -> String,
                val renderCell: (UiScope.(T) -> Unit)? = null,
                val width: Int = 0, val minWidth: Int = 0, val align: String = "left", val fixed: Boolean = false,
                val showOverflowTooltip: Boolean = false, val renderHeader: (UiScope.() -> Unit)? = null,
                val renderOverflow: (UiScope.(T) -> Unit)? = null,
                val fixedSide: FixedColumn = if (fixed) FixedColumn.Left else FixedColumn.None,
                val children: List<Column<T>> = emptyList())

private fun <T> flattenColumns(source: List<Column<T>>, leaves: MutableList<Column<T>>,
                               groups: MutableList<Heading<T>>, depth: Int) {
    for (column in source) {
        if (column.children.isEmpty()) leaves.add(column)
        else {
            val start = leaves.size
            flattenColumns(column.children, leaves, groups, depth + 1)
            groups.add(Heading(column, depth, start, leaves.size - start))
        }
    }
}

@UiDsl
class TableScope<T> internal constructor() {
    internal val columns = mutableListOf<Column<T>>()
    fun TableColumn(title: String, sortable: Boolean = false, renderCell: (UiScope.(T) -> Unit)? = null,
                    width: Int = 0, minWidth: Int = 0, align: String = "left", fixed: Boolean = false,
                    showOverflowTooltip: Boolean = false, renderHeader: (UiScope.() -> Unit)? = null,
                    renderOverflow: (UiScope.(T) -> Unit)? = null,
                    fixedSide: FixedColumn = if (fixed) FixedColumn.Left else FixedColumn.None,
                    prop: ((T) -> Any?)? = null, value: (T) -> String = { prop?.invoke(it)?.toString() ?: "" }) {
        columns.add(Column(title, sortable, value, renderCell, width, minWidth, align, fixed, showOverflowTooltip, renderHeader, renderOverflow, fixedSide))
    }

    fun TableColumn(title: String, children: List<Column<T>>, renderHeader: (UiScope.() -> Unit)? = null) {
        require(children.isNotEmpty())
        columns.add(Column(title, value = { "" }, children = children, renderHeader = renderHeader))
    }

    fun TableColumnGroup(title: String, renderHeader: (UiScope.() -> Unit)? = null, columns: TableScope<T>.() -> Unit) =
        TableColumn(title, TableScope<T>().apply(columns).columns, renderHeader)
}

data class TableSort(val index: Int = -1, val descending: Boolean = false)

private fun <C : shadcn.Table, T> UiComponentNode<C>.rows(data: List<T>, columns: List<Column<T>>, empty: String?,
    caption: String?, rowKey: ((T) -> String)?, stickyHeader: Boolean, maxHeight: Int, cellSpan: ((T, Int) -> Int)?, rowSpan: ((T, Int) -> Int)?,
    sort: KMutableProperty0<TableSort>?, defaultSort: TableSort,
    onRowClick: ((T) -> Unit)?, onSort: ((Int, Boolean) -> Unit)?, body: TableScope<T>.() -> Unit,
    renderOverflow: (UiScope.(TableCell<T>) -> Unit)?, content: (UiScope.() -> Unit)?): UiComponentNode<C> {
    val all = mutableListOf<Column<T>>()
    val groups = mutableListOf<Heading<T>>()
    flattenColumns(columns + TableScope<T>().apply(body).columns, all, groups, 0)
    for (group in groups) {
        val header = group.column.renderHeader
        if (header != null) slot("group-${group.depth}-${group.start}", header)
    }
    if (content != null) children(content)
    val rows = data.toList()
    require(all.isNotEmpty())
    Configure { table ->
        table.Columns = all.map { it.title }.toTypedArray()
        table.ClearHeaderGroups()
        for (group in groups) table.AddHeaderGroup(group.depth, group.start, group.span, group.column.title)
        table.Cells = rows.flatMap { row -> all.map { it.value(row) } }.toTypedArray()
        table.Sortable = all.indices.filter { all[it].sortable }.toIntArray()
        table.Empty = empty
        table.Caption = caption
        table.MaxHeight = maxHeight.toFloat()
        table.StickyHeader = stickyHeader
        if (rowKey != null) table.RowKeys = rows.map { rowKey(it) }.toTypedArray()
        if (cellSpan != null) table.CellSpan = { i, c -> cellSpan(rows[i], c) }
        if (rowSpan != null) table.RowSpan = { i, c -> rowSpan(rows[i], c) }
        table.Widths = all.map { it.width }.toIntArray()
        table.MinWidths = all.map { it.minWidth }.toIntArray()
        table.Alignments = all.map { it.align }.toTypedArray()
        table.FixedColumns = all.indices.filter { all[it].fixedSide == FixedColumn.Left }.toIntArray()
        table.RightFixedColumns = all.indices.filter { all[it].fixedSide == FixedColumn.Right }.toIntArray()
        table.StartColumns = all.indices.filter { all[it].fixedSide == FixedColumn.Start }.toIntArray()
        table.EndColumns = all.indices.filter { all[it].fixedSide == FixedColumn.End }.toIntArray()
        table.OverflowColumns = all.indices.filter { all[it].showOverflowTooltip }.toIntArray()
        table.SortIndex = defaultSort.index
        table.Descending = defaultSort.descending
        if (onRowClick != null) table.RowClicked = { i -> onRowClick(rows[i]) }
        table.SortChanged = { i, desc -> sort?.set(TableSort(i, desc)); onSort?.invoke(i, desc) }
    }
    if (sort != null) Bind { it.SortIndex = sort.get().index; it.Descending = sort.get().descending }
    for (col in all.indices) {
        val header = all[col].renderHeader
        if (header != null) slot("header-$col", header)
        val overflow = all[col].renderOverflow
        if (overflow != null) for (row in rows.indices) slot("overflow-$row-$col") { overflow(rows[row]) }
        else if (renderOverflow != null && all[col].showOverflowTooltip) for (row in rows.indices) slot("overflow-$row-$col") {
            renderOverflow(TableCell(rows[row], all[col], row, col, all[col].value(rows[row])))
        }
        val cell = all[col].renderCell ?: continue
        for (row in rows.indices) slot("cell-$row-$col") { cell(rows[row]) }
    }
    return this
}

fun <T> UiScope.Table(data: List<T>, columns: List<Column<T>> = emptyList(), empty: String? = null,
                      caption: String? = null, rowKey: ((T) -> String)? = null, stickyHeader: Boolean = false,
                      maxHeight: Int = 0, cellSpan: ((T, Int) -> Int)? = null, rowSpan: ((T, Int) -> Int)? = null,
                      sort: KMutableProperty0<TableSort>? = null, defaultSort: TableSort = TableSort(),
                      onRowClick: ((T) -> Unit)? = null, onSort: ((Int, Boolean) -> Unit)? = null,
                      renderOverflow: (UiScope.(TableCell<T>) -> Unit)? = null, content: (UiScope.() -> Unit)? = null,
                      body: TableScope<T>.() -> Unit = {}) =
    component(shadcn.Table()).rows(data, columns, empty, caption, rowKey, stickyHeader, maxHeight, cellSpan, rowSpan, sort, defaultSort, onRowClick, onSort, body, renderOverflow, content)

fun <T> UiScope.DataTable(data: List<T>, columns: List<Column<T>> = emptyList(), empty: String? = null,
                          query: KMutableProperty0<String>? = null, searchPlaceholder: String? = null,
                          caption: String? = null, rowKey: ((T) -> String)? = null, stickyHeader: Boolean = false,
                          maxHeight: Int = 0, cellSpan: ((T, Int) -> Int)? = null, rowSpan: ((T, Int) -> Int)? = null,
                          sort: KMutableProperty0<TableSort>? = null, defaultSort: TableSort = TableSort(),
                          onRowClick: ((T) -> Unit)? = null, onSort: ((Int, Boolean) -> Unit)? = null,
                          renderOverflow: (UiScope.(TableCell<T>) -> Unit)? = null, content: (UiScope.() -> Unit)? = null,
                      body: TableScope<T>.() -> Unit = {}) =
    component(shadcn.DataTable()).Configure { it.SearchPlaceholder = searchPlaceholder }
        .model(query, "", null, { c, v -> c.Query = v }, { c, send -> c.QueryChanged = { send(it) } })
        .rows(data, columns, empty, caption, rowKey, stickyHeader, maxHeight, cellSpan, rowSpan, sort, defaultSort, onRowClick, onSort, body, renderOverflow, content)
