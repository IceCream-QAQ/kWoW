package shadcn.impl

import System.DateOnly
import System.Globalization.CultureInfo
import System.Math
import WowUI.Core.*
import WowUI.Lucide.Icons.LucideCalendar
import WowUI.Lucide.Icons.LucideChevronLeft
import WowUI.Lucide.Icons.LucideChevronRight
import WowUI.Lucide.Icons.LucideChevronsLeft
import WowUI.Lucide.Icons.LucideChevronsRight
import WowUI.Style.ColorRgba
import WowUI.Style.CssTextAlign
import WowUI.Style.Optional
import kotlin.clr.ClrRef
import shadcn.*

class CalendarState {
    private var _lastValue: DateOnly? = null
    private var _lastPlaceholder: DateOnly? = null
    private var _monthSelect: shadcn.Select? = null
    private var _yearSelect: shadcn.CalendarYears? = null
    private var _periodLabel = NodeId.None
    private var _title = NodeId.None
    private var _previous = NodeId.None
    private var _next = NodeId.None
    private var _prevYear = NodeId.None
    private var _nextYear = NodeId.None
    private val _months = System.Collections.Generic.List<shadcn.Calendar.Grid>()

    fun Calendar.compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        _months.Clear()
        validateBounds()
        val header = CreateChild(ctx, root, PartId("header"))
        StyleNode(header) { s -> s.FlexRow().AlignCenter().Gap(4f) }
        _prevYear = CreateIconAction(ctx, header, d, "prev-year", LucideChevronsLeft.Data, { ChangeMonth(-12) })
        _previous =
            CreateIconAction(ctx, header, d, "previous", LucideChevronLeft.Data, { page(-1) }, "calendar-prev-icon")
        _title = CreateChild(ctx, header, PartId("month"))
        if (!MountSlot("calendar-heading", ctx, _title, d) && Layout != shadcn.CalendarLayout.Label) {
            if ((Layout == shadcn.CalendarLayout.Month || Layout == shadcn.CalendarLayout.MonthAndYear))
                _monthSelect =
                    ctx.value.MountChild(
                        shadcn.Select().also {
                            it.Id = PartId("month-picker")
                            it.Width = 120f
                            it.Size = shadcn.Size.Sm
                            it.SelectionChanged = { i -> go(DateOnly(Month.Year, i + 1, 1)) }
                        },
                        _title,
                        d,
                    )
            if ((Layout == shadcn.CalendarLayout.Month || Layout == shadcn.CalendarLayout.Year))
                _periodLabel = ctx.value.CreateText(_title)
            if ((Layout == shadcn.CalendarLayout.Year || Layout == shadcn.CalendarLayout.MonthAndYear))
                _yearSelect =
                    ctx.value.MountChild(
                        shadcn.CalendarYears().also {
                            it.Id = PartId("year-picker")
                            it.Width = 110f
                            it.Size = shadcn.Size.Sm
                            it.SelectionChanged = { i ->
                                go(
                                    DateOnly(
                                        System.Int32.Parse(_yearSelect!!.Items[i], CultureInfo.InvariantCulture),
                                        Month.Month,
                                        1,
                                    )
                                )
                            }
                        },
                        _title,
                        d,
                    )
        }
        _next = CreateIconAction(ctx, header, d, "next", LucideChevronRight.Data, { page(1) }, "calendar-next-icon")
        _nextYear = CreateIconAction(ctx, header, d, "next-year", LucideChevronsRight.Data, { ChangeMonth(12) })
        val months = CreateChild(ctx, root, PartId("months"))
        StyleNode(months) { s -> s.FlexRow().Gap(16f) }
        for (m in 0 until NumberOfMonths) {
            val grid = shadcn.Calendar.Grid().also { it.Root = CreateChild(ctx, months, PartId("month-${m}")) }
            _months.Add(grid)
            if (NumberOfMonths > 1) grid.Label = ctx.value.CreateText(grid.Root)
            for (r in 0 until 7) {
                val row = CreateChild(ctx, grid.Root, PartId("week-${m}-${r}"))
                if (r > 0) grid.Rows[r - 1] = row
                StyleNode(row) { s -> s.FlexRow().AlignCenter() }
                for (col in 0 until 7) {
                    if (r == 0) grid.Headings[col] = CreateChild(ctx, row, PartId("weekday-${m}-${col}"))
                    else {
                        val i = (r - 1) * 7 + col
                        grid.Days[i] =
                            CreateAction(
                                ctx,
                                row,
                                "day-${m * 42 + i}",
                                "",
                                {
                                    val date = grid.Day(i)
                                    if (!ReadOnly && (date != null) && !BlockedCore(date)) PickCore(date)
                                },
                            )
                        val day = grid.Days[i]
                        grid.Discs[i] = CreateChild(ctx, day, PartId("date-${m * 42 + i}"))
                        val disc = grid.Discs[i]
                        if (RenderDay != null) grid.Slots[i] = NewBranch(disc, d)
                        HostArena.AddEventListener(day, EventKind.KeyDown, { e -> navigate(grid.Day(i), e) })
                    }
                }
            }
        }
        val initial = Placeholder ?: (Value ?: (if (Values.size > 0) Values[0] else MinValue ?: CurrentDay))
        setMonth(initial)
        _lastValue = Value
        _lastPlaceholder = Placeholder
    }

    fun Calendar.onMounted() {
        BaseCalendarOnMounted()
        if (InitialFocus) focusDay(Value ?: (Placeholder ?: Month))
    }

    private fun Calendar.validateBounds() {
        if (
            (NumberOfMonths < 1 || NumberOfMonths > 12) ||
                (WeekStartsOn < 0 || WeekStartsOn > 6) ||
                (MinValue != null && MaxValue != null && MinValue!! > MaxValue!!) ||
                MinYear < 1 ||
                MaxYear > 9999 ||
                MinYear > MaxYear ||
                (MaxYear - MinYear + 1) * 12 < NumberOfMonths
        )
            throw System.ArgumentException("Invalid calendar bounds.")
    }

    private fun Calendar.setMonth(date: DateOnly) {
        var n = (date.Year - 1) * 12 + date.Month - 1
        n = Math.Clamp(n, (MinYear - 1) * 12, MaxYear * 12 - NumberOfMonths)
        Month = DateOnly(n / 12 + 1, n % 12 + 1, 1)
    }

    private fun Calendar.page(delta: Int) {
        val next = if (delta < 0) PrevPage else NextPage
        if (next == null) ChangeMonth(delta * (if (PagedNavigation) NumberOfMonths else 1)) else go(next(Month))
    }

    private fun Calendar.go(date: DateOnly) {
        setMonth(date)
        Placeholder = Month
        _lastPlaceholder = Placeholder
        OnParametersUpdated()
        PlaceholderChanged?.invoke(Month)
    }

    fun Calendar.changeMonth(delta: Int) {
        if (
            Disabled ||
                ((Month.Year - 1) * 12L + Month.Month - 1L + delta < 0L ||
                    (Month.Year - 1) * 12L + Month.Month - 1L + delta >= 119988L)
        )
            return
        go(Month.AddMonths(delta))
    }

    private fun Calendar.focusDay(day: DateOnly) {
        for (grid in _months) {
            val index = grid.IndexOf(day)
            if (index >= 0 && HostArena.IsFocusable(grid.Days[index])) {
                Window?.Focus?.Focus(grid.Days[index], FocusOrigin.Keyboard)
                return
            }
        }
    }

    private fun Calendar.navigate(date: DateOnly?, e: RoutedEvent) {
        if (Disabled || !(date != null)) return
        val step =
            when {
                Interop.Key(e.KeyCode) == VirtualKey.Left -> -1
                Interop.Key(e.KeyCode) == VirtualKey.Right -> 1
                Interop.Key(e.KeyCode) == VirtualKey.Up -> -7
                Interop.Key(e.KeyCode) == VirtualKey.Down -> 7
                else -> 0
            }
        if (step == 0) return
        ConsumeEvent(e)
        val day = date.DayNumber + step
        if (day < 0 || day > DateOnly.MaxValue.DayNumber) return
        val target = DateOnly.FromDayNumber(day)
        if (BlockedCore(target)) return
        if (!inView(target)) go(target)
        focusDay(target)
    }

    private fun Calendar.inView(date: DateOnly): Boolean =
        date >= Month && (date.Year - Month.Year) * 12 + date.Month - Month.Month < NumberOfMonths

    fun Calendar.blocked(date: DateOnly): Boolean =
        date.Year < MinYear ||
            date.Year > MaxYear ||
            (MinValue != null && date < MinValue!!) ||
            (MaxValue != null && date > MaxValue!!) ||
            IsDateDisabled?.invoke(date) == true ||
            IsDateUnavailable?.invoke(date) == true

    fun Calendar.selected(date: DateOnly): Boolean = if (Multiple) Values.contains(date) else date == Value

    fun Calendar.interior(date: DateOnly): Boolean = false

    fun Calendar.pick(date: DateOnly) {
        if (Multiple) {
            if (PreventDeselect && Values.contains(date) && Values.size == 1) return
            Values =
                if (Values.contains(date)) Values.filter { v -> v != date }.toTypedArray()
                else arrayOf<DateOnly>(*Values, date)
            OnParametersUpdated()
            ValuesChanged?.invoke(Values)
            return
        }
        if (date == Value && PreventDeselect) return
        Value = if (Value == date) null else date
        OnParametersUpdated()
        NotifySelection(Value)
        if (Value != null) ValueChanged?.invoke(date)
    }

    fun Calendar.update(t: ShadTheme) {
        validateBounds()
        if (_months.Count != NumberOfMonths)
            throw System.InvalidOperationException("Rebuild calendar to change month count.")
        if (Placeholder != _lastPlaceholder && (Placeholder != null)) setMonth(Placeholder!!)
        else if (_lastValue != Value && (Value != null) && !inView(Value!!)) setMonth(Value!!)
        _lastPlaceholder = Placeholder
        _lastValue = Value
        StyleNode(RootNode) { s ->
            s.FlexColumn()
                .Gap(if (this is shadcn.RangeCalendar) 12f else 8f)
                .Padding(8f)
                .Color(t.Foreground)
                .FontSize(14f)
        }
        Interop.Semantics(
            HostArena,
            RootNode,
            SemanticsOverride(SemanticsRole.Group, CalendarLabel ?: local("日历", "Calendar")),
        )
        val culture = CultureInfo.GetCultureInfo(Locale ?: (Provider?.Locale ?: "zh-CN"))
        fun title(month: DateOnly): String = month.ToString("Y", culture)
        if (_monthSelect != null) {
            _monthSelect!!.Items = culture.DateTimeFormat.MonthNames.take(12).toTypedArray()
            _monthSelect!!.SelectedIndex = Month.Month - 1
            _monthSelect!!.Disabled = Disabled
            _monthSelect!!.Theme = t
            _monthSelect!!.OnParametersUpdated()
        }
        if (_yearSelect != null) {
            _yearSelect!!.SetRange(MinYear, MaxYear)
            _yearSelect!!.SelectedIndex = Month.Year - MinYear
            _yearSelect!!.Disabled = Disabled
            _yearSelect!!.Theme = t
            _yearSelect!!.OnParametersUpdated()
        }
        if (!_periodLabel.IsNone)
            HostArena.SetText(
                _periodLabel,
                if (Layout == shadcn.CalendarLayout.Year) culture.DateTimeFormat.GetMonthName(Month.Month)
                else Interop.FormatInt(Month.Year, culture),
            )
        if (Layout == shadcn.CalendarLayout.Label && !HasSlot("calendar-heading"))
            HostArena.SetText(
                _title,
                if (NumberOfMonths == 1) title(Month)
                else "${title(Month)} – ${title(Month.AddMonths(NumberOfMonths - 1))}",
            )
        StyleNode(_title) { s ->
            s.FlexGrow(1f)
                .FlexRow()
                .Gap(6f)
                .AlignCenter()
                .JustifyCenter()
                .FontWeight(600)
                .Color(t.Foreground)
                .FontSize(14f)
            s.Declaration.TextAlign = Optional<CssTextAlign>(true, CssTextAlign.Center)
        }
        val years = (Layout == shadcn.CalendarLayout.MonthAndYear || Layout == shadcn.CalendarLayout.Year)
        ShowNode(_prevYear, years)
        ShowNode(_nextYear, years)
        if (years) {
            actionStyle(_prevYear, false, true, false, false, local("上一年", "Previous year"))
            actionStyle(_nextYear, false, true, false, false, local("下一年", "Next year"))
        }
        actionStyle(_previous, false, true, false, false, local("上个月", "Previous month"))
        actionStyle(_next, false, true, false, false, local("下个月", "Next month"))
        for (nav in arrayOf<NodeId>(_previous, _next, _prevYear, _nextYear)) {
            StyleNode(nav) { s ->
                s.FlexRow()
                    .Width(28f)
                    .Height(28f)
                    .AlignCenter()
                    .JustifyCenter()
                    .FontSize(15f)
                    .BorderRadius(t.controlRadius)
                    .Border(1f, t.Input)
                    .Background(if (IsNodeHovered(nav)) t.Muted else ColorRgba(0u, 0u, 0u, 0u))
                focusRing(s, t, nav)
            }
        }
        for (m in 0 until NumberOfMonths) {
            drawMonth(t, culture, _months[m], Month.AddMonths(m))
        }
    }

    private fun Calendar.drawMonth(t: ShadTheme, culture: CultureInfo, g: shadcn.Calendar.Grid, month: DateOnly) {
        StyleNode(g.Root) { s -> s.FlexColumn().Gap(8f).Width(0f).FlexGrow(1f) }
        if (!g.Label.IsNone) HostArena.SetText(g.Label, month.ToString("Y", culture))
        for (col in 0 until 7) {
            val d = Interop.DayOfWeek(((WeekStartsOn + col) % 7))
            val shortest = culture.DateTimeFormat.GetShortestDayName(d)
            val text =
                when {
                    WeekdayFormat == shadcn.WeekdayFormat.Long -> culture.DateTimeFormat.GetDayName(d)
                    WeekdayFormat == shadcn.WeekdayFormat.Short -> culture.DateTimeFormat.GetAbbreviatedDayName(d)
                    else ->
                        if (culture.TwoLetterISOLanguageName == "zh") shortest.substring(shortest.length - 1)
                        else System.Globalization.StringInfo.GetNextTextElement(shortest)
                }
            HostArena.SetText(g.Headings[col], text)
            StyleNode(g.Headings[col]) { s ->
                s.Width(if (this is shadcn.RangeCalendar) 32f else 0f)
                    .FlexGrow(if (this is shadcn.RangeCalendar) 0f else 1f)
                    .Height(19f)
                    .JustifyCenter()
                    .AlignCenter()
                    .Color(t.MutedForeground)
                    .FontSize(12f)
            }
        }
        val offset = (Interop.Day(month.DayOfWeek) - WeekStartsOn + 7) % 7
        val days = offset + System.DateTime.DaysInMonth(month.Year, month.Month)
        for (i in 0 until g.Days.size) {
            if (i % 7 == 0) ShowNode(g.Rows[i / 7], FixedWeeks || i < days)
            val n = month.DayNumber + i - offset
            val valid = n >= 0 && n <= DateOnly.MaxValue.DayNumber
            val day = DateOnly.FromDayNumber(Math.Clamp(n, 0, DateOnly.MaxValue.DayNumber))
            g.SetDay(i, if (valid) day else null)
            val node = g.Days[i]
            val selected = valid && SelectedCore(day)
            val blocked =
                !valid || BlockedCore(day) || Disabled || DisableDaysOutsideCurrentView && day.Month != month.Month
            val slot = g.Slots[i]
            if (slot != null && RenderDay != null)
                slot.Update(n) { ctx, parent, before, d ->
                    ctx.value.MountChild(RenderDay!!.invoke(day), parent, d, before)
                }
            else HostArena.SetText(g.Discs[i], if (valid) day.Day.toString() else "")
            ApplyControlState(node, SemanticsRole.Button, day.ToString("d", culture), selected)
            HostArena.SetStateFlag(node, ElementStateFlags.Disabled, blocked)
            HostArena.SetTabIndex(
                node,
                if (day == (if (Value != null && inView(Value!!)) Value else Month) && day.Month == month.Month) 0
                else -1,
            )
            val middle = InteriorCore(day)
            val today = day == CurrentDay
            StyleNode(node) { s ->
                s.FlexRow()
                    .Width(if (this is shadcn.RangeCalendar) 32f else 0f)
                    .FlexGrow(if (this is shadcn.RangeCalendar) 0f else 1f)
                    .Height(32f)
                    .AlignCenter()
                    .JustifyCenter()
                    .Background(if (middle) t.Muted else ColorRgba(0u, 0u, 0u, 0u))
                if (blocked) s.Opacity(0.35f)
            }
            StyleNode(g.Discs[i]) { s ->
                s.FlexRow()
                    .Width(32f)
                    .Height(32f)
                    .AlignCenter()
                    .JustifyCenter()
                    .FontSize(14f)
                    .BorderRadius(t.controlRadius)
                    .Background(
                        if (selected && !middle) t.Primary
                        else if (today || IsNodeHovered(node)) t.Muted else ColorRgba(0u, 0u, 0u, 0u)
                    )
                    .Color(
                        if (selected && !middle) t.PrimaryForeground
                        else if (day.Month == month.Month) t.Foreground else t.MutedForeground
                    )
                if (!blocked) focusRing(s, t, node)
            }
        }
    }

    fun Calendar.currentDay(): DateOnly = Today ?: DateOnly.FromDateTime(System.DateTime.Today)

    fun Calendar.tag(): ElementTag = ElementTag.Div
}

fun RangeCalendar.rangeCalendarSelected(date: DateOnly): Boolean = date == Value || date == End || InteriorCore(date)

fun RangeCalendar.rangeCalendarInterior(date: DateOnly): Boolean =
    Value != null && End != null && date > Value!! && date < End!! && (IsDateHighlightable?.invoke(date) ?: true)

fun RangeCalendar.rangeCalendarBlocked(date: DateOnly): Boolean {
    if (BaseRangeCalendarBlocked(date)) return true
    if (FixedDate == shadcn.FixedDate.End && (End != null))
        return date > End!! || End!!.DayNumber - date.DayNumber >= MaximumDays
    val start = Value
    if (start == null) return false
    return (FixedDate == shadcn.FixedDate.Start && date < start) ||
        (!(End != null) || FixedDate == shadcn.FixedDate.Start) &&
            Math.Abs(date.DayNumber - start.DayNumber) >= MaximumDays
}

fun RangeCalendar.rangeCalendarPick(date: DateOnly) {
    var start = Value
    var end = End
    if (FixedDate == shadcn.FixedDate.None && date == start && (end != null) && date == end) {
        if (PreventDeselect) return
        end = null
        start = end
    } else if (FixedDate == shadcn.FixedDate.End && (end != null)) start = date
    else if (FixedDate == shadcn.FixedDate.Start && (start != null)) end = date
    else if ((end != null) || !(start != null)) {
        start = date
        end = null
    } else if (date < start) {
        end = start
        start = date
    } else end = date
    if (
        !AllowNonContiguousRanges &&
            (start != null) &&
            (end != null) &&
            (IsDateDisabled != null || IsDateUnavailable != null)
    ) {
        for (n in start.DayNumber + 1 until end.DayNumber) {
            if (BaseRangeCalendarBlocked(DateOnly.FromDayNumber(n))) return
        }
    }
    val changed = start != Value
    Value = start
    End = end
    OnParametersUpdated()
    if (changed) NotifyStart(start)
    NotifyRange(start, end)
    if (start != null && (end != null)) ValidRangeChanged?.invoke(start, end)
}

class DatePickerState {
    fun DatePicker.caption(): String {
        val start = Value ?: return Placeholder ?: local("选择日期", "Pick a date")
        val culture = CultureInfo.InvariantCulture
        if (!Range) return start.ToString(local("yyyy年M月d日", "MMM d, yyyy"), culture)
        val finish = End?.ToString("yyyy-MM-dd", culture) ?: ""
        return start.ToString("yyyy-MM-dd", culture) + " — " + finish
    }

    private var _displayText = NodeId.None
    private var _calendar: shadcn.Calendar? = null

    fun DatePicker.compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        if (!HasSlot("trigger") && HasSlot()) SetSlot("trigger", DefaultSlot)
        BaseDatePickerCompose(ctx, root, d)
        if (!HasSlot("trigger")) {
            MountPartIcon(ctx, root, d, "calendar-icon", LucideCalendar.Data)
            _displayText = ctx.value.CreateText(root, CaptionCore)
        }
    }

    fun DatePicker.drawTrigger(t: ShadTheme) {
        if (_displayText.IsNone) return
        HostArena.SetText(RootNode, null)
        HostArena.SetText(_displayText, CaptionCore)
        StyleNode(RootNode) { s ->
            s.FlexRow()
                .AlignCenter()
                .Gap(7f)
                .Height(t.metrics.heights.normal)
                .Padding(0f, 10f)
                .BorderRadius(t.controlRadius)
                .Border(1f, t.Input)
                .Color(if (Value != null) t.Foreground else t.MutedForeground)
                .FontSize(t.labelSize)
            if (IsNodeHovered(RootNode)) s.Background(t.Accent)
            focusRing(s, t, RootNode)
        }
    }

    fun DatePicker.pickRange(start: DateOnly?, end: DateOnly?) {
        Value = start
        End = end
        if ((end != null) || !(start != null)) Close() else OnParametersUpdated()
        NotifyRange(start, end)
    }

    fun DatePicker.buildPanel(ctx: ClrRef<ComponentMountContext>, panel: NodeId, d: ClrRef<DisposableBag>) {
        val calendar =
            if (Range)
                shadcn.RangeCalendar().also {
                    it.End = End
                    BindRange(it)
                }
            else
                shadcn.Calendar().also {
                    it.ValueChanged = { date ->
                        Value = date
                        Close()
                        ValueChanged?.invoke(date)
                    }
                }
        _calendar = calendar
        calendar.Id = PartId("calendar")
        calendar.Value = Value
        calendar.PreventDeselect = true
        calendar.Locale = Locale
        calendar.Provider = Provider
        calendar.MinValue = MinValue
        calendar.MaxValue = MaxValue
        ctx.value.MountChild(calendar, panel, d)
        if (!Clearable && Shortcuts.size == 0) return
        val bar = CreateChild(ctx, panel, PartId("shortcuts"))
        StyleNode(bar) { s -> s.FlexRow().Gap(6f) }
        if (Clearable) {
            val clear = CreateAction(ctx, bar, "clear", ClearLabel ?: local("清空", "Clear")) { pickRange(null, null) }
            actionStyle(clear, false, true)
        }
        if (Starts.size != Shortcuts.size || Ends.size != Starts.size)
            throw System.ArgumentException("Each shortcut needs start and end dates.")
        for (i in 0 until Shortcuts.size) {
            val n = i
            val button = CreateAction(ctx, bar, "shortcut-${i}", Shortcuts[i]) { pickRange(Starts[n], Ends[n]) }
            if (MountSlot("shortcut-${i}", ctx, button, d)) HostArena.SetText(button, null)
            actionStyle(
                button,
                false,
                true,
                false,
                Starts[i] > Ends[i] ||
                    (MinValue != null && Starts[i] < MinValue!!) ||
                    (MaxValue != null && Ends[i] > MaxValue!!),
                Shortcuts[i],
            )
        }
    }

    fun DatePicker.drawPanel(t: ShadTheme) {
        BaseDatePickerDrawPanel(t)
        if (_calendar == null) return
        _calendar!!.Value = Value
        val range = _calendar as? shadcn.RangeCalendar
        if (range != null) range.End = End
        _calendar!!.MinValue = MinValue
        _calendar!!.MaxValue = MaxValue
        _calendar!!.Theme = t
        _calendar!!.OnParametersUpdated()
    }

    fun DatePicker.initializeDefaults() {
        Width = 310f
        Height = 344f
    }

    fun DatePicker.popupHeight(): Float = Height + (if (Clearable || Shortcuts.size != 0) 42f else 0f)
}
