using System.Globalization;
using WowUI.Core;
using WowUI.Style;

namespace shadcn;

/// <summary>Shortcut editor for structured text inputs. The editable value stays in ISO/hex form.</summary>
internal sealed class InputPicker(ShadTextField owner) : Popup
{
    private static readonly CultureInfo Invariant = CultureInfo.InvariantCulture;
    private bool DatePart => owner.Type is InputType.Date or InputType.DateTimeLocal or InputType.Month or InputType.Week;
    private bool Clock => owner.Type is InputType.Time or InputType.DateTimeLocal;
    protected override bool ShowTrigger => true;
    protected override float PopupWidth => DatePart ? 326 : 238;
    protected override float PopupHeight => DatePart ? Clock ? 432 : 368 : Clock ? 64 : 148;
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        base.Compose(ref ctx, root, ref d);
        MountIcon(ref ctx, root, ref d, "icon", DatePart ? LucideCalendar.Data : Clock ? LucideClock.Data : LucidePalette.Data);
    }
    protected override void DrawTrigger(ShadTheme theme)
    {
        Arena.SetText(RootNode, null);
        SetControlState(RootNode, SemanticsRole.Button, DatePart ? Local("选择日期", "Pick a date") :
            Clock ? Local("选择时间", "Pick a time") : Local("选择颜色", "Pick a color"));
        Style(RootNode, s =>
        {
            s.Width(22).Height(22).AlignCenter().JustifyCenter().Color(theme.MutedForeground).BorderRadius(4);
            if (Hovered(RootNode)) s.Background(theme.Accent);
            FocusRing(s, theme, RootNode);
        });
    }
    private void Set(string next)
    {
        if (owner.BeforeInput?.Invoke(next) == false || owner.Value == next) return;
        owner.SetControlValue(next);
        owner.Committed?.Invoke(owner.Value);
    }
    protected override void BuildPanel(ref ComponentMountContext ctx, NodeId panel, ref DisposableBag d)
    {
        var text = owner.Value;
        var date = DateOnly.FromDateTime(DateTime.Today);
        var time = TimeOnly.MinValue;
        if (owner.Valid && text.Length > 0)
        {
            if (DatePart)
                date = owner.Type == InputType.Week ? DateOnly.FromDateTime(ISOWeek.ToDateTime(int.Parse(text[..4], Invariant),
                    int.Parse(text[6..], Invariant), DayOfWeek.Monday)) :
                    DateOnly.Parse(owner.Type == InputType.Month ? text + "-01" : text[..10], Invariant);
            if (Clock) time = TimeOnly.Parse(text.Split('T')[^1], Invariant);
        }
        var clockFormat = text.Contains('.') ? "HH:mm:ss.fff" : text.Count(c => c == ':') > 1 ? "HH:mm:ss" : "HH:mm";
        string Format() => owner.Type switch
        {
            InputType.DateTimeLocal => date.ToString("yyyy-MM-dd", Invariant) + "T" + time.ToString(clockFormat, Invariant),
            InputType.Time => time.ToString(clockFormat, Invariant),
            InputType.Month => date.ToString("yyyy-MM", Invariant),
            InputType.Week => FormattableString.Invariant($"{ISOWeek.GetYear(date):0000}-W{ISOWeek.GetWeekOfYear(date):00}"),
            _ => date.ToString("yyyy-MM-dd", Invariant)
        };
        if (DatePart) ctx.MountChild(new Calendar
        {
            Id = Key("calendar"), Value = date, Locale = owner.Locale ?? owner.Provider?.Locale, PreventDeselect = true,
            ValueChanged = value => { date = value; Set(Format()); if (!Clock) Close(); }
        }, panel, ref d);
        if (Clock)
        {
            var row = Child(ref ctx, panel, Key("time"));
            Style(row, s => s.FlexRow().Gap(4).AlignCenter());
            var units = new[] { time.Hour, time.Minute, time.Second };
            for (var i = 0; i < (clockFormat == "HH:mm" ? 2 : 3); i++)
            {
                var index = i;
                var selector = new Select
                {
                    Id = Key($"time-{i}"), SelectedIndex = units[i], Width = 66,
                    AriaLabel = i == 0 ? Local("小时", "Hour") : i == 1 ? Local("分钟", "Minute") : Local("秒", "Second"),
                    Items = Enumerable.Range(0, i == 0 ? 24 : 60).Select(n => n.ToString("00", Invariant)).ToArray(),
                    SelectionChanged = n =>
                    {
                        units[index] = n;
                        time = new TimeOnly(units[0], units[1], units[2], time.Millisecond);
                        Set(Format());
                    }
                };
                ctx.MountChild(selector, row, ref d);
            }
        }
        if (owner.Type != InputType.Color) return;
        var rgb = new byte[3];
        if (owner.Valid && text.Length == 7) rgb = Convert.FromHexString(text[1..]);
        var swatch = Child(ref ctx, panel, Key("sample"));
        void Paint() => Style(swatch, s => s.Height(22).BorderRadius(4).Background(new ColorRgba(rgb[0], rgb[1], rgb[2])));
        Paint();
        for (var i = 0; i < rgb.Length; i++)
        {
            var index = i;
            ctx.MountChild(new Slider
            {
                Id = Key($"channel-{index}"), AriaLabel = "RGB"[index].ToString(), Max = 255, Value = rgb[index],
                ValueChanged = v => { rgb[index] = (byte)v; Paint(); Set("#" + Convert.ToHexStringLower(rgb)); }
            }, panel, ref d);
        }
    }
}
