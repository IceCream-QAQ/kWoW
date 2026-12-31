using WowUI.Core;

namespace shadcn;

public enum CalendarLayout { Label, MonthAndYear, Month, Year }
public enum WeekdayFormat { Narrow, Short, Long }
public enum FixedDate { None, Start, End }

public partial class Calendar : ShadControl
{
    internal bool BlockedCore(DateOnly date) => Blocked(date);
    internal bool InteriorCore(DateOnly date) => Interior(date);
    internal void PickCore(DateOnly date) => Pick(date);
    internal bool SelectedCore(DateOnly date) => Selected(date);
    internal void BaseCalendarOnMounted() => base.OnMounted();

    public DateOnly? Value { get; set; }
    public DateOnly[] Values { get; set; } = [];
    public DateOnly? MinValue { get; set; }
    public DateOnly? MaxValue { get; set; }
    public DateOnly? Placeholder { get; set; }
    // A host may supply the reference day for another time zone or for repeatable captures.
    public DateOnly? Today { get; set; }
    internal DateOnly CurrentDay => logic.currentDay(this);
    public Func<DateOnly, bool>? IsDateDisabled { get; set; }
    public Func<DateOnly, bool>? IsDateUnavailable { get; set; }
    public Func<DateOnly, WowComponent>? RenderDay { get; set; }
    public Func<DateOnly, DateOnly>? NextPage { get; set; }
    public Func<DateOnly, DateOnly>? PrevPage { get; set; }
    public Action<DateOnly>? ValueChanged { get; set; }
    internal void NotifySelection(DateOnly? date) => SelectionChanged?.Invoke(date);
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
    public DateOnly Month { get; internal set; }

    protected override ElementTag Tag => logic.tag(this);
    internal sealed class Grid
    {
        public NodeId Root, Label;
        public readonly NodeId[] Headings = new NodeId[7], Days = new NodeId[42], Rows = new NodeId[6];
        private readonly DateOnly?[] dates = new DateOnly?[42];
        public DateOnly? Day(int index) => dates[index];
        public void SetDay(int index, DateOnly? value) => dates[index] = value;
        public int IndexOf(DateOnly value) => Array.IndexOf(dates, value);
        public readonly ConditionalSlot?[] Slots = new ConditionalSlot?[42];
        public readonly NodeId[] Discs = new NodeId[42];
    }

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);
    protected override void OnMounted() =>
        logic.onMounted(this);

    public void ChangeMonth(int delta) =>
        logic.changeMonth(this, delta);

    protected virtual bool Blocked(DateOnly date) =>
        logic.blocked(this, date);
    protected virtual bool Selected(DateOnly date) =>
        logic.selected(this, date);
    protected virtual bool Interior(DateOnly date) =>
        logic.interior(this, date);
    protected virtual void Pick(DateOnly date) =>
        logic.pick(this, date);

    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
}

public sealed class RangeCalendar : Calendar
{
    internal bool BaseRangeCalendarBlocked(DateOnly date) => base.Blocked(date);

    public DateOnly? End { get; set; }
    public int MaximumDays { get; set; } = int.MaxValue;
    public bool AllowNonContiguousRanges { get; set; }
    public FixedDate FixedDate { get; set; }
    public Func<DateOnly, bool>? IsDateHighlightable { get; set; }
    internal void NotifyRange(DateOnly? start, DateOnly? end) => RangeChanged?.Invoke(start, end);
    public Action<DateOnly?, DateOnly?>? RangeChanged { get; set; }
    public Action<DateOnly, DateOnly>? ValidRangeChanged { get; set; }
    internal void NotifyStart(DateOnly? date) => StartChanged?.Invoke(date);
    public Action<DateOnly?>? StartChanged { get; set; }

    protected override bool Selected(DateOnly date) =>
        impl.DatesKt.rangeCalendarSelected(this, date);
    protected override bool Interior(DateOnly date) =>
        impl.DatesKt.rangeCalendarInterior(this, date);
    protected override bool Blocked(DateOnly date) =>
        impl.DatesKt.rangeCalendarBlocked(this, date);
    protected override void Pick(DateOnly date) =>
        impl.DatesKt.rangeCalendarPick(this, date);
}

public sealed partial class DatePicker : Popup
{
    internal void BindRange(RangeCalendar range) =>
        range.RangeChanged = (start, end) => logic.pickRange(this, start, end);
    internal void BaseDatePickerCompose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        base.Compose(ref ctx, root, ref d);
    internal void BaseDatePickerDrawPanel(ShadTheme t) => base.DrawPanel(t);

    public DateOnly? Value { get; set; }
    public DateOnly? MinValue { get; set; }
    public DateOnly? MaxValue { get; set; }
    public string? Placeholder { get; set; }
    public Action<DateOnly>? ValueChanged { get; set; }
    public bool Range { get; set; }
    public DateOnly? End { get; set; }
    internal void NotifyRange(DateOnly? start, DateOnly? end) => RangeChanged?.Invoke(start, end);
    public Action<DateOnly?, DateOnly?>? RangeChanged { get; set; }
    public bool Clearable { get; set; }
    public string? ClearLabel { get; set; }
    public string[] Shortcuts { get; set; } = [];
    public DateOnly[] Starts { get; set; } = [];
    public DateOnly[] Ends { get; set; } = [];
    public DatePicker() => logic.initializeDefaults(this);
    protected override string Caption => logic.caption(this);
    protected override float PopupHeight => logic.popupHeight(this);
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);
    protected override void DrawTrigger(ShadTheme t) =>
        logic.drawTrigger(this, t);

    protected override void BuildPanel(ref ComponentMountContext ctx, NodeId panel, ref DisposableBag d) =>
        logic.buildPanel(this, ref ctx, panel, ref d);
    protected override void DrawPanel(ShadTheme t) =>
        logic.drawPanel(this, t);
}
