package wowui.kotlin.antdesign

import System.DateOnly
import System.TimeOnly
import WowUI.Kotlin.AntDesign.Interop.RangeBinding
import wowui.kotlin.UiScope
import wowui.kotlin.batch
import kotlin.reflect.KMutableProperty0

fun UiScope.AntCalendar(date: KMutableProperty0<DateOnly>, fullscreen: Boolean = false) =
    component(WowUI.AntDesign.AntCalendar()).Configure { calendar ->
        calendar.Fullscreen = fullscreen
        calendar.OnSelect = { date.set(it) }
    }.Bind { it.Value = date.get() }

fun UiScope.AntDatePicker(date: KMutableProperty0<DateOnly?>, placeholder: String = "") =
    component(WowUI.AntDesign.AntDatePicker()).Configure { picker ->
        antWindow()?.let { picker.OverlayManager = it.Overlays; picker.ViewportRect = it.viewport() }
        picker.Placeholder = placeholder
        picker.OnChange = { next, _ -> date.set(next) }
    }.Bind { it.Value = date.get() }

fun UiScope.AntTimePicker(time: KMutableProperty0<TimeOnly?>, placeholder: String = "") =
    component(WowUI.AntDesign.AntTimePicker()).Configure { picker ->
        antWindow()?.let { picker.OverlayManager = it.Overlays; picker.ViewportRect = it.viewport() }
        picker.Placeholder = placeholder
        picker.OnChange = { next, _ -> time.set(next) }
    }.Bind { it.Value = time.get() }

// SetRange also fires OnChange. Avoid echoing edits back through the two native child pickers.
fun UiScope.AntRangePicker(start: KMutableProperty0<DateOnly?>, end: KMutableProperty0<DateOnly?>) =
    component(WowUI.AntDesign.AntRangePicker()).Configure { picker ->
        antWindow()?.let { picker.OverlayManager = it.Overlays; picker.ViewportRect = it.viewport() }
    }.Ref { picker ->
        // The inner pickers are created by WowUI at mount time.
        RangeBinding.BindDates(picker) { first, last -> batch { start.set(first); end.set(last) } }
        picker.SetRange(start.get(), end.get())
    }.Bind { RangeBinding.SetDates(it, start.get(), end.get()) }

fun UiScope.AntTimeRangePicker(start: KMutableProperty0<TimeOnly?>, end: KMutableProperty0<TimeOnly?>) =
    component(WowUI.AntDesign.AntTimeRangePicker()).Configure { picker ->
        antWindow()?.let { picker.OverlayManager = it.Overlays; picker.ViewportRect = it.viewport() }
    }.Ref { picker ->
        RangeBinding.BindTimes(picker) { first, last -> batch { start.set(first); end.set(last) } }
        picker.SetRange(start.get(), end.get())
    }.Bind { RangeBinding.SetTimes(it, start.get(), end.get()) }
