package wowui.kotlin.antdesign

import WowUI.AntDesign.AntDesignHostingExtensions
import WowUI.AntDesign.AntDesignOptions
import WowUI.AntDesign.AntButton as NativeButton
import WowUI.AntDesign.AntButtonType
import WowUI.AntDesign.AntCheckbox as NativeCheckbox
import WowUI.AntDesign.AntInput as NativeInput
import WowUI.AntDesign.AntRate as NativeRate
import WowUI.AntDesign.AntSlider as NativeSlider
import WowUI.AntDesign.AntSwitch as NativeSwitch
import WowUI.AntDesign.AntLink as NativeLink
import WowUI.Hosting.IWowUIBuilder
import WowUI.Hosting.WowUIBuilderExtensions
import wowui.kotlin.UiScope
import kotlin.reflect.KMutableProperty0

/** Works with WowUI Desktop and other implementations of IWowUIBuilder. */
fun IWowUIBuilder.antDesign(configure: AntDesignOptions.() -> Unit = {}) {
    AntDesignHostingExtensions.UseAntDesign<IWowUIBuilder>(this) { it.configure() }
    WowUIBuilderExtensions.UseDesignSystem<IWowUIBuilder, AntWindowServices>(this)
}

fun UiScope.AntButton(label: String, type: AntButtonType = AntButtonType.Default,
                      action: () -> Unit) =
    component(NativeButton()).Configure {
        it.Text = label
        it.Type = type
        it.OnClick = { action() }
    }

fun UiScope.AntLink(label: String, action: () -> Unit) =
    component(NativeLink()).Configure {
        it.Text = label
        it.OnClick = { action() }
    }

fun UiScope.AntInput(placeholder: String, text: KMutableProperty0<String>, clearable: Boolean = false) =
    component(NativeInput(null)).Configure {
        it.Placeholder = placeholder
        it.AllowClear = clearable
        it.ValueChanged = { next -> text.set(next) }
    }.Bind { it.Value = text.get() }

fun UiScope.AntCheckbox(label: String, checked: KMutableProperty0<Boolean>) =
    component(NativeCheckbox()).Configure {
        it.Label = label
        it.CheckedChanged = { next -> checked.set(next) }
    }.Bind { it.Checked = checked.get() }

fun UiScope.AntSwitch(checked: KMutableProperty0<Boolean>) =
    component(NativeSwitch()).Configure {
        it.CheckedChanged = { next -> checked.set(next) }
    }.Bind { it.Checked = checked.get() }

fun UiScope.AntSlider(value: KMutableProperty0<Float>, min: Float = 0f, max: Float = 100f,
                      step: Float = 1f) = component(NativeSlider()).Configure {
    require(min < max && step > 0f)
    it.Min = min
    it.Max = max
    it.Step = step
    it.OnChange = { next -> value.set(next) }
}.Bind { it.Value = value.get() }

fun UiScope.AntRate(value: KMutableProperty0<Float>, count: Int = 5, allowHalf: Boolean = false) =
    component(NativeRate()).Configure {
        require(count > 0)
        it.Count = count
        it.AllowHalf = allowHalf
        it.OnChange = { next -> value.set(next) }
    }.Bind { it.Value = value.get() }
