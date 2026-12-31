using System;
using WowUI.AntDesign;

namespace WowUI.Kotlin.AntDesign.Interop;

// Keep native ValueTuples on the CLR side so that the Kotlin binding receives
// the two nullable endpoints as scalar arguments.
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
