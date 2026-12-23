package wowui.kotlin.antdesign

import WowUI.AntDesign.AntCascaderOption
import WowUI.AntDesign.AntCheckboxOption
import WowUI.AntDesign.AntRadioOption
import WowUI.AntDesign.AntSegmentedOption
import WowUI.AntDesign.AntSelectOption
import WowUI.AntDesign.AntTransferItem
import WowUI.AntDesign.AntTreeNode
import WowUI.Style.ColorRgba
import wowui.kotlin.UiScope
import kotlin.reflect.KMutableProperty0

fun UiScope.AntRadio(label: String, checked: KMutableProperty0<Boolean>) =
    component(WowUI.AntDesign.AntRadio()).Configure { radio ->
        radio.Label = label
        radio.CheckedChanged = { checked.set(it) }
    }.Bind { it.Checked = checked.get() }

fun <T> UiScope.AntRadioGroup(options: List<AntRadioOption<T>>, value: KMutableProperty0<T>) =
    component(WowUI.AntDesign.AntRadioGroup<T>()).Configure { radio ->
        radio.Options = options.antItems()
        radio.ValueChanged = { value.set(it) }
    }.Bind { it.Value = value.get() }

fun UiScope.AntCheckboxGroup(options: List<AntCheckboxOption>, selected: KMutableProperty0<List<String>>) =
    component(WowUI.AntDesign.AntCheckboxGroup()).Configure { group ->
        group.Options = options.antItems()
        group.ValueChanged = { selected.set(it.values()) }
    }.Bind { it.SelectedValues = selected.get().antItems() }

fun <T> UiScope.AntSelect(options: List<AntSelectOption<T>>, value: KMutableProperty0<T?>,
                          placeholder: String = "", search: Boolean = false) =
    component(WowUI.AntDesign.AntSelect<T>()).Configure { select ->
        antWindow()?.let { window ->
            select.OverlayManager = window.Overlays
            select.ViewportRectProvider = { window.viewport() }
        }
        select.Options = options.antItems()
        select.Placeholder = placeholder
        select.ShowSearch = search
        select.ValueChanged = { value.set(it) }
    }.Bind { it.Value = value.get() }

fun UiScope.AntSegmented(options: List<AntSegmentedOption>, value: KMutableProperty0<String>) =
    component(WowUI.AntDesign.AntSegmented()).Configure { control ->
        control.Options = options.antItems()
        control.OnChange = { value.set(it) }
    }.Bind { it.Value = value.get() }

fun UiScope.AntCascader(options: List<AntCascaderOption>, path: KMutableProperty0<List<String>>,
                        placeholder: String = "") =
    component(WowUI.AntDesign.AntCascader()).Configure { control ->
        antWindow()?.let { control.OverlayManager = it.Overlays; control.ViewportRect = it.viewport() }
        control.Options = options.antItems()
        control.Placeholder = placeholder
        control.OnChange = { path.set(it.values()) }
    }.Bind { it.SelectedPath = path.get().antItems() }

fun UiScope.AntTreeSelect(nodes: List<AntTreeNode>, selected: KMutableProperty0<List<String>>,
                          multiple: Boolean = false) =
    component(WowUI.AntDesign.AntTreeSelect()).Configure { tree ->
        antWindow()?.let { tree.OverlayManager = it.Overlays; tree.ViewportRect = it.viewport() }
        tree.TreeData = nodes.antItems()
        tree.Multiple = multiple
        tree.OnChange = { selected.set(it.values()) }
    }.Bind { it.SelectedKeys = selected.get().antItems() }

fun UiScope.AntTransfer(items: List<AntTransferItem>, target: KMutableProperty0<List<String>>,
                        search: Boolean = true) =
    component(WowUI.AntDesign.AntTransfer()).Configure { transfer ->
        transfer.DataSource = items.antItems()
        transfer.ShowSearch = search
        transfer.OnChange = { keys, _, _ -> target.set(keys.values()) }
    }.Bind { it.TargetKeys = target.get().antItems() }

fun UiScope.AntColorPicker(value: KMutableProperty0<ColorRgba?>, showText: Boolean = true) =
    component(WowUI.AntDesign.AntColorPicker()).Configure { picker ->
        antWindow()?.let { picker.OverlayManager = it.Overlays; picker.ViewportRect = it.viewport() }
        picker.ShowText = showText
        picker.OnChange = { color, _ -> value.set(color) }
        picker.OnClear = { value.set(null) }
    }.Bind { it.Value = value.get() }
