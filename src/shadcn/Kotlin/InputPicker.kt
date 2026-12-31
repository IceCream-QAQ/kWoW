package shadcn

import System.DateOnly
import System.Globalization.ISOWeek
import WowUI.Core.*
import WowUI.Lucide.Icons.LucideCalendar
import WowUI.Lucide.Icons.LucideClock
import WowUI.Lucide.Icons.LucidePalette
import WowUI.Style.ColorRgba
import kotlin.clr.ClrRef

internal class InputPicker(internal val owner: ShadTextField) : Popup() {
    internal val DatePart: Boolean
        get() = inputPickerDatePart()

    internal val Clock: Boolean
        get() = inputPickerClock()

    protected override val ShowTrigger: Boolean
        get() = true

    protected override val PopupWidth: Float
        get() = if (DatePart) 326f else 238f

    protected override val PopupHeight: Float
        get() = inputPickerPopupHeight()

    companion object {
        internal val Invariant = System.Globalization.CultureInfo.InvariantCulture
    }

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        super.Compose(ctx, root, d)
        MountPartIcon(
            ctx,
            root,
            d,
            "icon",
            if (DatePart) LucideCalendar.Data else if (Clock) LucideClock.Data else LucidePalette.Data,
        )
    }

    protected override fun DrawTrigger(theme: ShadTheme) {
        HostArena.SetText(RootNode, null)
        ApplyControlState(
            RootNode,
            SemanticsRole.Button,
            if (DatePart) local("选择日期", "Pick a date")
            else if (Clock) local("选择时间", "Pick a time") else local("选择颜色", "Pick a color"),
        )
        StyleNode(RootNode) { s ->
            s.Width(22f).Height(22f).AlignCenter().JustifyCenter().Color(theme.MutedForeground).BorderRadius(4f)
            if (IsNodeHovered(RootNode)) s.Background(theme.Accent)
            focusRing(s, theme, RootNode)
        }
    }

    private fun set(next: String) {
        if (owner.BeforeInput?.invoke(next) == false || owner.Value == next) return
        owner.SetControlValue(next)
        owner.Committed?.invoke(owner.Value)
    }

    protected override fun BuildPanel(ctx: ClrRef<ComponentMountContext>, panel: NodeId, d: ClrRef<DisposableBag>) {
        val text = owner.Value
        var date = DateOnly.FromDateTime(System.DateTime.Today)
        var time = System.TimeOnly.MinValue
        if (owner.Valid && text.length > 0) {
            if (DatePart)
                date =
                    if (owner.Type == shadcn.InputType.Week)
                        DateOnly.FromDateTime(
                            ISOWeek.ToDateTime(
                                System.Int32.Parse(text.substring(0, 4), shadcn.InputPicker.Invariant),
                                System.Int32.Parse(text.substring(6), shadcn.InputPicker.Invariant),
                                System.DayOfWeek.Monday,
                            )
                        )
                    else
                        DateOnly.Parse(
                            if (owner.Type == shadcn.InputType.Month) text + "-01" else text.substring(0, 10),
                            shadcn.InputPicker.Invariant,
                        )
            if (Clock)
                time = System.TimeOnly.Parse(text.split('T')[text.split('T').size - 1], shadcn.InputPicker.Invariant)
        }
        val clockFormat =
            if (text.contains('.')) "HH:mm:ss.fff" else if (text.count { c -> c == ':' } > 1) "HH:mm:ss" else "HH:mm"
        fun format(): String =
            when {
                owner.Type == shadcn.InputType.DateTimeLocal ->
                    date.ToString("yyyy-MM-dd", shadcn.InputPicker.Invariant) +
                        "T" +
                        time.ToString(clockFormat, shadcn.InputPicker.Invariant)
                owner.Type == shadcn.InputType.Time -> time.ToString(clockFormat, shadcn.InputPicker.Invariant)
                owner.Type == shadcn.InputType.Month -> date.ToString("yyyy-MM", shadcn.InputPicker.Invariant)
                owner.Type == shadcn.InputType.Week -> Interop.Week(ISOWeek.GetYear(date), ISOWeek.GetWeekOfYear(date))
                else -> date.ToString("yyyy-MM-dd", shadcn.InputPicker.Invariant)
            }
        if (DatePart)
            ctx.value.MountChild(
                shadcn.Calendar().also {
                    it.Id = PartId("calendar")
                    it.Value = date
                    it.Locale = owner.Locale ?: owner.Provider?.Locale
                    it.PreventDeselect = true
                    it.ValueChanged = { value ->
                        date = value
                        set(format())
                        if (!Clock) Close()
                    }
                },
                panel,
                d,
            )
        if (Clock) {
            val row = CreateChild(ctx, panel, PartId("time"))
            StyleNode(row) { s -> s.FlexRow().Gap(4f).AlignCenter() }
            val units = intArrayOf(time.Hour, time.Minute, time.Second)
            for (i in 0 until (if (clockFormat == "HH:mm") 2 else 3)) {
                val index = i
                val selector =
                    shadcn.Select().also {
                        it.Id = PartId("time-${i}")
                        it.SelectedIndex = units[i]
                        it.Width = 66f
                        it.AriaLabel =
                            if (i == 0) local("小时", "Hour")
                            else if (i == 1) local("分钟", "Minute") else local("秒", "Second")
                        it.Items =
                            (0 until if (i == 0) 24 else 60).map { n -> n.toString().padStart(2, '0') }.toTypedArray()
                        it.SelectionChanged = { n ->
                            units[index] = n
                            time = System.TimeOnly(units[0], units[1], units[2], time.Millisecond)
                            set(format())
                        }
                    }
                ctx.value.MountChild(selector, row, d)
            }
        }
        if (owner.Type != shadcn.InputType.Color) return
        var rgb = UByteArray(3)
        if (owner.Valid && text.length == 7) rgb = System.Convert.FromHexString(text.substring(1))
        val swatch = CreateChild(ctx, panel, PartId("sample"))
        fun paint() =
            StyleNode(swatch) { s -> s.Height(22f).BorderRadius(4f).Background(ColorRgba(rgb[0], rgb[1], rgb[2])) }
        paint()
        for (i in 0 until rgb.size) {
            val index = i
            ctx.value.MountChild(
                shadcn.Slider().also {
                    it.Id = PartId("channel-${index}")
                    it.AriaLabel = "RGB"[index].toString()
                    it.Max = 255f
                    it.Value = rgb[index].toFloat()
                    it.ValueChanged = { v ->
                        rgb[index] = v.toInt().toUByte()
                        paint()
                        set("#" + System.Convert.ToHexStringLower(rgb))
                    }
                },
                panel,
                d,
            )
        }
    }

    private fun inputPickerDatePart(): Boolean =
        (((owner.Type == shadcn.InputType.Date || owner.Type == shadcn.InputType.DateTimeLocal) ||
            owner.Type == shadcn.InputType.Month) || owner.Type == shadcn.InputType.Week)

    private fun inputPickerClock(): Boolean =
        (owner.Type == shadcn.InputType.Time || owner.Type == shadcn.InputType.DateTimeLocal)

    private fun inputPickerPopupHeight(): Float =
        if (DatePart) (if (Clock) 432 else 368).toFloat() else (if (Clock) 64 else 148).toFloat()
}
