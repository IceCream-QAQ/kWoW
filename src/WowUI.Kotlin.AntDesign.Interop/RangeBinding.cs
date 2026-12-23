using System;
using WowUI.AntDesign;

namespace WowUI.Kotlin.AntDesign.Interop;

// DotKt 0.9.37 erases Nullable<T> nested in ValueTuple to object. Keep the
// native tuples on the CLR side and expose their endpoints as scalar arguments.
public static class RangeBinding
{
    public static void BindDates(AntRangePicker picker, Action<DateOnly?, DateOnly?> write) =>
        picker.OnChange = pair => write(pair.Item1, pair.Item2);

    public static void BindTimes(AntTimeRangePicker picker, Action<TimeOnly?, TimeOnly?> write) =>
        picker.OnChange = pair => write(pair.Item1, pair.Item2);

    public static void SetDates(AntRangePicker picker, DateOnly? start, DateOnly? end)
    {
        if (picker.CurrentRange != (start, end)) picker.SetRange(start, end);
    }

    public static void SetTimes(AntTimeRangePicker picker, TimeOnly? start, TimeOnly? end)
    {
        if (picker.CurrentRange != (start, end)) picker.SetRange(start, end);
    }
}
