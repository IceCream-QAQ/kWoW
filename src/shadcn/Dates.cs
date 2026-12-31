using System.Globalization;
using WowUI.Core;
using WowUI.Controls;
using WowUI.Layout;
using WowUI.Style;

namespace shadcn;

public enum CalendarLayout { Label, MonthAndYear, Month, Year }
public enum WeekdayFormat { Narrow, Short, Long }
public enum FixedDate { None, Start, End }

public class Calendar : ShadControl
{
    public DateOnly? Value { get; set; }
    public DateOnly[] Values { get; set; } = [];
    public DateOnly? MinValue { get; set; }
    public DateOnly? MaxValue { get; set; }
    public DateOnly? Placeholder { get; set; }
    // A host may supply the reference day for another time zone or for repeatable captures.
    public DateOnly? Today { get; set; }
    private DateOnly CurrentDay => Today ?? DateOnly.FromDateTime(DateTime.Today);
    public Func<DateOnly, bool>? IsDateDisabled { get; set; }
    public Func<DateOnly, bool>? IsDateUnavailable { get; set; }
    public Func<DateOnly, WowComponent>? RenderDay { get; set; }
    public Func<DateOnly, DateOnly>? NextPage { get; set; }
    public Func<DateOnly, DateOnly>? PrevPage { get; set; }
    public Action<DateOnly>? ValueChanged { get; set; }
    public Action<DateOnly?>? SelectionChanged { get; set; }
    public Action<DateOnly[]>? ValuesChanged { get; set; }
    public Action<DateOnly>? PlaceholderChanged { get; set; }
    public int WeekStartsOn { get; set; } = 1;
    public bool Multiple { get; set; }
    public bool ReadOnly { get; set; }
    public bool PagedNavigation { get; set; }
    public bool PreventDeselect { get; set; }
    public bool InitialFocus { get; set; }
    public bool FixedWeeks { get; set; }
    public bool DisableDaysOutsideCurrentView { get; set; }
    public string? CalendarLabel { get; set; }
    public WeekdayFormat WeekdayFormat { get; set; }
    public CalendarLayout Layout { get; set; }
    public int MinYear { get; set; } = 1;
    public int MaxYear { get; set; } = 9999;
    public int NumberOfMonths { get; set; } = 1;
    public DateOnly Month { get; private set; }
    protected override ElementTag Tag => ElementTag.Div;
    private DateOnly? _lastValue, _lastPlaceholder;
    private Select? _monthSelect;
    private CalendarYears? _yearSelect;
    private NodeId _periodLabel;
    private NodeId _title, _previous, _next, _prevYear, _nextYear;
    private readonly List<Grid> _months = [];
    private sealed class Grid
    {
        public NodeId Root, Label;
        public readonly NodeId[] Headings = new NodeId[7], Days = new NodeId[42], Rows = new NodeId[6];
        public readonly DateOnly?[] Dates = new DateOnly?[42];
        public readonly ConditionalSlot?[] Slots = new ConditionalSlot?[42];
        public readonly NodeId[] Discs = new NodeId[42];
    }

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        _months.Clear();
        ValidateBounds();
        var header = Child(ref ctx, root, Key("header"));
        Style(header, s => s.FlexRow().AlignCenter().Gap(4));
        _prevYear = IconAction(ref ctx, header, ref d, "prev-year", LucideChevronsLeft.Data, () => ChangeMonth(-12));
        _previous = IconAction(ref ctx, header, ref d, "previous", LucideChevronLeft.Data, () => Page(-1), "calendar-prev-icon");
        _title = Child(ref ctx, header, Key("month"));
        if (!MountSlot("calendar-heading", ref ctx, _title, ref d) && Layout != CalendarLayout.Label)
        {
            if (Layout is CalendarLayout.Month or CalendarLayout.MonthAndYear)
                _monthSelect = ctx.MountChild(new Select { Id = Key("month-picker"), Width = 120, Size = Size.Sm,
                    SelectionChanged = i => Go(new DateOnly(Month.Year, i + 1, 1)) }, _title, ref d);
            if (Layout is CalendarLayout.Month or CalendarLayout.Year) _periodLabel = ctx.CreateText(_title);
            if (Layout is CalendarLayout.Year or CalendarLayout.MonthAndYear)
                _yearSelect = ctx.MountChild(new CalendarYears { Id = Key("year-picker"), Width = 110, Size = Size.Sm,
                    SelectionChanged = i => Go(new DateOnly(int.Parse(_yearSelect!.Items[i], CultureInfo.InvariantCulture), Month.Month, 1)) }, _title, ref d);
        }
        _next = IconAction(ref ctx, header, ref d, "next", LucideChevronRight.Data, () => Page(1), "calendar-next-icon");
        _nextYear = IconAction(ref ctx, header, ref d, "next-year", LucideChevronsRight.Data, () => ChangeMonth(12));
        var months = Child(ref ctx, root, Key("months"));
        Style(months, s => s.FlexRow().Gap(16));
        for (var m = 0; m < NumberOfMonths; m++)
        {
            var grid = new Grid { Root = Child(ref ctx, months, Key($"month-{m}")) };
            _months.Add(grid);
            if (NumberOfMonths > 1) grid.Label = ctx.CreateText(grid.Root);
            for (var r = 0; r < 7; r++)
            {
                var row = Child(ref ctx, grid.Root, Key($"week-{m}-{r}"));
                if (r > 0) grid.Rows[r-1] = row;
                Style(row, s => s.FlexRow().AlignCenter());
                for (var col = 0; col < 7; col++)
                {
                    if (r == 0) grid.Headings[col] = Child(ref ctx, row, Key($"weekday-{m}-{col}"));
                    else
                    {
                        var i = (r - 1) * 7 + col;
                        var day = grid.Days[i] = ActionNode(ref ctx, row, $"day-{m * 42 + i}", "", () =>
                        {
                            if (!ReadOnly && grid.Dates[i] is { } date && !Blocked(date)) Pick(date);
                        });
                        var disc = grid.Discs[i] = Child(ref ctx, day, Key($"date-{m * 42 + i}"));
                        if (RenderDay != null) grid.Slots[i] = Branch(disc, ref d);
                        Arena.AddEventListener(day, EventKind.KeyDown, e => Navigate(grid.Dates[i], e));
                    }
                }
            }
        }
        var initial = Placeholder ?? Value ?? (Values.Length > 0 ? Values[0] : MinValue ?? CurrentDay);
        SetMonth(initial);
        _lastValue = Value;
        _lastPlaceholder = Placeholder;
    }
    protected override void OnMounted()
    {
        base.OnMounted();
        if (InitialFocus) FocusDay(Value ?? Placeholder ?? Month);
    }
    private void ValidateBounds()
    {
        if (NumberOfMonths is < 1 or > 12 || WeekStartsOn is < 0 or > 6 || MinValue > MaxValue ||
            MinYear < 1 || MaxYear > 9999 || MinYear > MaxYear || (MaxYear - MinYear + 1) * 12 < NumberOfMonths) throw new ArgumentException("Invalid calendar bounds.");
    }
    private void SetMonth(DateOnly date)
    {
        int n = (date.Year - 1) * 12 + date.Month - 1;
        n = Math.Clamp(n, (MinYear - 1) * 12, MaxYear * 12 - NumberOfMonths);
        Month = new DateOnly(n / 12 + 1, n % 12 + 1, 1);
    }
    private void Page(int delta)
    {
        var next = delta < 0 ? PrevPage : NextPage;
        if (next == null) ChangeMonth(delta * (PagedNavigation ? NumberOfMonths : 1));
        else Go(next(Month));
    }
    private void Go(DateOnly date)
    {
        SetMonth(date);
        _lastPlaceholder = Placeholder = Month;
        OnParametersUpdated();
        PlaceholderChanged?.Invoke(Month);
    }
    public void ChangeMonth(int delta)
    {
        if (Disabled || (Month.Year - 1) * 12L + Month.Month - 1 + delta is < 0 or >= 119988) return;
        Go(Month.AddMonths(delta));
    }
    private void FocusDay(DateOnly day)
    {
        foreach (var grid in _months)
        {
            var index = Array.IndexOf(grid.Dates, day);
            if (index >= 0 && Arena.IsFocusable(grid.Days[index])) { Window?.Focus.Focus(grid.Days[index], FocusOrigin.Keyboard); return; }
        }
    }
    private void Navigate(DateOnly? date, RoutedEvent e)
    {
        if (Disabled || !date.HasValue) return;
        var step = (VirtualKey)e.KeyCode switch
        {
            VirtualKey.Left => -1, VirtualKey.Right => 1, VirtualKey.Up => -7, VirtualKey.Down => 7, _ => 0
        };
        if (step == 0) return;
        Consume(e);
        var day = date.Value.DayNumber + step;
        if (day < 0 || day > DateOnly.MaxValue.DayNumber) return;
        var target = DateOnly.FromDayNumber(day);
        if (Blocked(target)) return;
        if (!InView(target)) Go(target);
        FocusDay(target);
    }
    private bool InView(DateOnly date) => date >= Month && (date.Year - Month.Year) * 12 + date.Month - Month.Month < NumberOfMonths;
    protected virtual bool Blocked(DateOnly date) => date.Year < MinYear || date.Year > MaxYear ||
        date < MinValue || date > MaxValue || IsDateDisabled?.Invoke(date) == true || IsDateUnavailable?.Invoke(date) == true;
    protected virtual bool Selected(DateOnly date) => Multiple ? Values.Contains(date) : date == Value;
    protected virtual bool Interior(DateOnly date) => false;
    protected virtual void Pick(DateOnly date)
    {
        if (Multiple)
        {
            if (PreventDeselect && Values.Contains(date) && Values.Length == 1) return;
            Values = Values.Contains(date) ? Values.Where(v => v != date).ToArray() : [..Values, date];
            OnParametersUpdated();
            ValuesChanged?.Invoke(Values);
            return;
        }
        if (date == Value && PreventDeselect) return;
        Value = Value == date ? null : date;
        OnParametersUpdated();
        SelectionChanged?.Invoke(Value);
        if (Value.HasValue) ValueChanged?.Invoke(date);
    }

    protected override void Update(ShadTheme t)
    {
        ValidateBounds();
        if (_months.Count != NumberOfMonths) throw new InvalidOperationException("Rebuild calendar to change month count.");
        if (Placeholder != _lastPlaceholder && Placeholder.HasValue) SetMonth(Placeholder.Value);
        else if (_lastValue != Value && Value.HasValue && !InView(Value.Value)) SetMonth(Value.Value);
        _lastPlaceholder = Placeholder;
        _lastValue = Value;
        Style(RootNode, s => s.FlexColumn().Gap(this is RangeCalendar ? 12 : 8).Padding(8).Color(t.Foreground).FontSize(14));
        SemanticsTree.SetSemantics(Arena, RootNode, new SemanticsOverride(SemanticsRole.Group, CalendarLabel ?? Local("日历","Calendar")));
        var culture = CultureInfo.GetCultureInfo(Locale ?? Provider?.Locale ?? "zh-CN");
        string Title(DateOnly month) => month.ToString("Y", culture);
        if (_monthSelect != null)
        {
            _monthSelect.Items = culture.DateTimeFormat.MonthNames.Take(12).ToArray();
            _monthSelect.SelectedIndex = Month.Month - 1;
            _monthSelect.Disabled = Disabled;
            _monthSelect.Theme = t;
            _monthSelect.OnParametersUpdated();
        }
        if (_yearSelect != null)
        {
            _yearSelect.SetRange(MinYear, MaxYear);
            _yearSelect.SelectedIndex = Month.Year - MinYear;
            _yearSelect.Disabled = Disabled;
            _yearSelect.Theme = t;
            _yearSelect.OnParametersUpdated();
        }
        if (!_periodLabel.IsNone) Arena.SetText(_periodLabel, Layout == CalendarLayout.Year ?
            culture.DateTimeFormat.GetMonthName(Month.Month) : Month.Year.ToString(culture));
        if (Layout == CalendarLayout.Label && !HasSlot("calendar-heading")) Arena.SetText(_title, NumberOfMonths == 1 ? Title(Month) : $"{Title(Month)} – {Title(Month.AddMonths(NumberOfMonths - 1))}");
        Style(_title, s => { s.FlexGrow(1).FlexRow().Gap(6).AlignCenter().JustifyCenter().FontWeight(600).Color(t.Foreground).FontSize(14); s.Declaration.TextAlign = CssTextAlign.Center; });
        var years = Layout is CalendarLayout.MonthAndYear or CalendarLayout.Year;
        Show(_prevYear, years);
        Show(_nextYear, years);
        if (years)
        {
            ActionStyle(_prevYear, outline: true, name: Local("上一年","Previous year"));
            ActionStyle(_nextYear, outline: true, name: Local("下一年","Next year"));
        }
        ActionStyle(_previous, outline: true, name: Local("上个月", "Previous month"));
        ActionStyle(_next, outline: true, name: Local("下个月", "Next month"));
        foreach (var nav in new[] { _previous, _next, _prevYear, _nextYear })
            Style(nav, s =>
            {
                s.FlexRow().Width(28).Height(28).AlignCenter().JustifyCenter().FontSize(15)
                    .BorderRadius(t.ControlRadius).Border(1,t.Input).Background(Hovered(nav) ? t.Muted : default);
                FocusRing(s, t, nav);
            });
        for (var m = 0; m < NumberOfMonths; m++) DrawMonth(t, culture, _months[m], Month.AddMonths(m));
    }

    private void DrawMonth(ShadTheme t, CultureInfo culture, Grid g, DateOnly month)
    {
        Style(g.Root, s => s.FlexColumn().Gap(8).Width(0).FlexGrow(1));
        if (!g.Label.IsNone) Arena.SetText(g.Label, month.ToString("Y", culture));
        for (var col = 0; col < 7; col++)
        {
            var d = (DayOfWeek)((WeekStartsOn + col) % 7);
            var shortest = culture.DateTimeFormat.GetShortestDayName(d);
            var text = WeekdayFormat switch
            {
                WeekdayFormat.Long => culture.DateTimeFormat.GetDayName(d),
                WeekdayFormat.Short => culture.DateTimeFormat.GetAbbreviatedDayName(d),
                _ => culture.TwoLetterISOLanguageName == "zh" ? shortest[^1..] : StringInfo.GetNextTextElement(shortest)
            };
            Arena.SetText(g.Headings[col], text);
            Style(g.Headings[col], s => s.Width(this is RangeCalendar ? 32 : 0).FlexGrow(this is RangeCalendar ? 0 : 1)
                .Height(19).JustifyCenter().AlignCenter().Color(t.MutedForeground).FontSize(12));
        }
        var offset = ((int)month.DayOfWeek - WeekStartsOn + 7) % 7;
        var days = offset + DateTime.DaysInMonth(month.Year, month.Month);
        for (var i = 0; i < g.Days.Length; i++)
        {
            if (i % 7 == 0) Show(g.Rows[i/7], FixedWeeks || i < days);
            var n = month.DayNumber + i - offset;
            var valid = n >= 0 && n <= DateOnly.MaxValue.DayNumber;
            var day = DateOnly.FromDayNumber(Math.Clamp(n, 0, DateOnly.MaxValue.DayNumber));
            g.Dates[i] = valid ? day : null;
            var node = g.Days[i];
            var selected = valid && Selected(day);
            var blocked = !valid || Blocked(day) || Disabled || DisableDaysOutsideCurrentView && day.Month != month.Month;
            if (g.Slots[i] is { } slot && RenderDay != null)
                slot.Update(n, (ref ComponentMountContext ctx, NodeId parent, NodeId before, ref DisposableBag d) =>
                    ctx.MountChild(RenderDay(day), parent, ref d, before));
            else Arena.SetText(g.Discs[i], valid ? day.Day.ToString() : "");
            SetControlState(node, SemanticsRole.Button, day.ToString("d", culture), selected);
            Arena.SetStateFlag(node, ElementStateFlags.Disabled, blocked);
            Arena.SetTabIndex(node, day == (Value.HasValue && InView(Value.Value) ? Value : Month) && day.Month == month.Month ? 0 : -1);
            var middle = Interior(day);
            var today = day == CurrentDay;
            Style(node, s =>
            {
                s.FlexRow().Width(this is RangeCalendar ? 32 : 0).FlexGrow(this is RangeCalendar ? 0 : 1).Height(32).AlignCenter().JustifyCenter()
                    .Background(middle ? t.Muted : default);
                if (blocked) s.Opacity(0.35f);
            });
            Style(g.Discs[i], s =>
            {
                s.FlexRow().Width(32).Height(32).AlignCenter().JustifyCenter().FontSize(14)
                    .BorderRadius(t.ControlRadius)
                    .Background(selected && !middle ? t.Primary : today || Hovered(node) ? t.Muted : default)
                    .Color(selected && !middle ? t.PrimaryForeground : day.Month == month.Month ? t.Foreground : t.MutedForeground);
                if (!blocked) FocusRing(s, t, node);
            });
        }
    }
}

public sealed class RangeCalendar : Calendar
{
    public DateOnly? End { get; set; }
    public int MaximumDays { get; set; } = int.MaxValue;
    public bool AllowNonContiguousRanges { get; set; }
    public FixedDate FixedDate { get; set; }
    public Func<DateOnly, bool>? IsDateHighlightable { get; set; }
    public Action<DateOnly?, DateOnly?>? RangeChanged { get; set; }
    public Action<DateOnly, DateOnly>? ValidRangeChanged { get; set; }
    public Action<DateOnly?>? StartChanged { get; set; }
    protected override bool Selected(DateOnly date) => date == Value || date == End || Interior(date);
    protected override bool Interior(DateOnly date) => date > Value && date < End && (IsDateHighlightable?.Invoke(date) ?? true);
    protected override bool Blocked(DateOnly date)
    {
        if (base.Blocked(date)) return true;
        if (FixedDate == FixedDate.End && End.HasValue) return date > End || End.Value.DayNumber - date.DayNumber >= MaximumDays;
        if (Value is not { } start) return false;
        return (FixedDate == FixedDate.Start && date < start) ||
               (!End.HasValue || FixedDate == FixedDate.Start) && Math.Abs(date.DayNumber - start.DayNumber) >= MaximumDays;
    }
    protected override void Pick(DateOnly date)
    {
        var start = Value;
        var end = End;
        if (FixedDate == FixedDate.None && date == start && end.HasValue && date == end)
        {
            if (PreventDeselect) return;
            start = end = null;
        }
        else if (FixedDate == FixedDate.End && end.HasValue) start = date;
        else if (FixedDate == FixedDate.Start && start.HasValue) end = date;
        else if (end.HasValue || !start.HasValue) { start = date; end = null; }
        else if (date < start) { end = start; start = date; }
        else end = date;
        if (!AllowNonContiguousRanges && start.HasValue && end.HasValue && (IsDateDisabled != null || IsDateUnavailable != null))
            for (var n = start.Value.DayNumber + 1; n < end.Value.DayNumber; n++)
                if (base.Blocked(DateOnly.FromDayNumber(n))) return;
        var changed = start != Value;
        Value = start; End = end;
        OnParametersUpdated();
        if (changed) StartChanged?.Invoke(start);
        RangeChanged?.Invoke(start, end);
        if (start.HasValue && end.HasValue) ValidRangeChanged?.Invoke(start.Value, end.Value);
    }
}

public sealed class DatePicker : Popup
{
    public DateOnly? Value { get; set; }
    public DateOnly? MinValue { get; set; }
    public DateOnly? MaxValue { get; set; }
    public string? Placeholder { get; set; }
    public Action<DateOnly>? ValueChanged { get; set; }
    public bool Range { get; set; }
    public DateOnly? End { get; set; }
    public Action<DateOnly?, DateOnly?>? RangeChanged { get; set; }
    public bool Clearable { get; set; }
    public string? ClearLabel { get; set; }
    public string[] Shortcuts { get; set; } = [];
    public DateOnly[] Starts { get; set; } = [];
    public DateOnly[] Ends { get; set; } = [];
    private NodeId _displayText;
    private Calendar? _calendar;
    public DatePicker() { Width = 310; Height = 344; }
    protected override string Caption => Value == null ? Placeholder ?? Local("选择日期", "Pick a date")
        : Range ? $"{Value:yyyy-MM-dd} — {End:yyyy-MM-dd}" : Value.Value.ToString(Local("yyyy年M月d日", "MMM d, yyyy"), CultureInfo.InvariantCulture);
    protected override float PopupHeight => Height + (Clearable || Shortcuts.Length != 0 ? 42 : 0);
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        if (!HasSlot("trigger") && HasSlot()) SetSlot("trigger", DefaultSlot);
        base.Compose(ref ctx, root, ref d);
        if (!HasSlot("trigger"))
        {
            MountIcon(ref ctx, root, ref d, "calendar-icon", LucideCalendar.Data);
            _displayText = ctx.CreateText(root, Caption);
        }
    }
    protected override void DrawTrigger(ShadTheme t)
    {
        if (_displayText.IsNone) return;
        Arena.SetText(RootNode, null);
        Arena.SetText(_displayText, Caption);
        Style(RootNode, s =>
        {
            s.FlexRow().AlignCenter().Gap(7).Height(t.Metrics.Heights.Default).Padding(0, 10).BorderRadius(t.ControlRadius)
                .Border(1, t.Input).Color(Value.HasValue ? t.Foreground : t.MutedForeground).FontSize(t.LabelSize);
            if (Hovered(RootNode)) s.Background(t.Accent);
            FocusRing(s, t, RootNode);
        });
    }
    private void PickRange(DateOnly? start, DateOnly? end)
    {
        Value = start;
        End = end;
        if (end.HasValue || !start.HasValue) Close();
        else OnParametersUpdated();
        RangeChanged?.Invoke(start, end);
    }
    protected override void BuildPanel(ref ComponentMountContext ctx, NodeId panel, ref DisposableBag d)
    {
        _calendar = Range ? new RangeCalendar { End = End, RangeChanged = PickRange } :
            new Calendar { ValueChanged = date => { Value = date; Close(); ValueChanged?.Invoke(date); } };
        _calendar.Id = Key("calendar");
        _calendar.Value = Value;
        _calendar.PreventDeselect = true;
        _calendar.Locale = Locale;
        _calendar.Provider = Provider;
        _calendar.MinValue = MinValue;
        _calendar.MaxValue = MaxValue;
        ctx.MountChild(_calendar, panel, ref d);
        if (!Clearable && Shortcuts.Length == 0) return;
        var bar = Child(ref ctx, panel, Key("shortcuts"));
        Style(bar, s => s.FlexRow().Gap(6));
        if (Clearable)
        {
            var clear = ActionNode(ref ctx, bar, "clear", ClearLabel ?? Local("清空", "Clear"), () => PickRange(null, null));
            ActionStyle(clear, outline: true);
        }
        if (Starts.Length != Shortcuts.Length || Ends.Length != Starts.Length) throw new ArgumentException("Each shortcut needs start and end dates.");
        for (var i = 0; i < Shortcuts.Length; i++)
        {
            var n = i;
            var button = ActionNode(ref ctx, bar, $"shortcut-{i}", Shortcuts[i], () => PickRange(Starts[n], Ends[n]));
            if (MountSlot($"shortcut-{i}", ref ctx, button, ref d)) Arena.SetText(button, null);
            ActionStyle(button, name: Shortcuts[i], outline: true, disabled: Starts[i] > Ends[i] || Starts[i] < MinValue || Ends[i] > MaxValue);
        }
    }
    protected override void DrawPanel(ShadTheme t)
    {
        base.DrawPanel(t);
        if (_calendar == null) return;
        _calendar.Value = Value;
        if (_calendar is RangeCalendar range) range.End = End;
        _calendar.MinValue = MinValue;
        _calendar.MaxValue = MaxValue;
        _calendar.Theme = t;
        _calendar.OnParametersUpdated();
    }
}
