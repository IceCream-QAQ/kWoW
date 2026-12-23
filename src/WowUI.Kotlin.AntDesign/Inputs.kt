package wowui.kotlin.antdesign

import WowUI.AntDesign.AntAutoCompleteOption
import WowUI.AntDesign.AntFormController
import WowUI.AntDesign.AntFormLayout
import WowUI.AntDesign.AntMentionOption
import WowUI.AntDesign.AntUploadFile
import WowUI.AntDesign.FormRule
import WowUI.AntDesign.FormRules
import wowui.kotlin.UiScope
import wowui.kotlin.children
import kotlin.reflect.KMutableProperty0

fun UiScope.AntInputNumber(value: KMutableProperty0<Double?>, min: Double = -Double.MAX_VALUE,
                           max: Double = Double.MAX_VALUE, step: Double = 1.0) =
    component(WowUI.AntDesign.AntInputNumber(null)).Configure { field ->
        require(min <= max && step > 0)
        field.Min = min
        field.Max = max
        field.Step = step
        field.ValueChanged = { value.set(it) }
    }.Bind { it.Value = value.get() }

fun UiScope.AntInputPassword(placeholder: String, text: KMutableProperty0<String>) =
    component(WowUI.AntDesign.AntInputPassword()).Configure { field ->
        field.Placeholder = placeholder
        field.OnChange = { text.set(it) }
    }.Bind { it.Value = text.get() }

fun UiScope.AntInputSearch(placeholder: String, text: KMutableProperty0<String>,
                           search: (String) -> Unit) =
    component(WowUI.AntDesign.AntInputSearch()).Configure { field ->
        field.Placeholder = placeholder
        field.OnChange = { text.set(it) }
        field.OnSearch = { search(it) }
    }.Bind { it.Value = text.get() }

fun UiScope.AntInputOtp(code: KMutableProperty0<String>, length: Int = 6, masked: Boolean = false) =
    component(WowUI.AntDesign.AntInputOtp()).Configure { field ->
        require(length > 0)
        field.Length = length
        field.Mask = masked
        field.OnChange = { code.set(it) }
    }.Bind { it.Value = code.get() }

fun UiScope.AntTextArea(placeholder: String, text: KMutableProperty0<String>, rows: Int = 3,
                       maxLength: Int? = null) =
    component(WowUI.AntDesign.AntTextArea()).Configure { field ->
        field.Placeholder = placeholder
        field.Rows = rows
        field.MaxLength = maxLength
        field.OnChange = { text.set(it) }
    }.Bind { it.Value = text.get() }

fun UiScope.AntAutoComplete(text: KMutableProperty0<String>, options: List<AntAutoCompleteOption>,
                            placeholder: String = "") =
    component(WowUI.AntDesign.AntAutoComplete()).Configure { field ->
        antWindow()?.let { field.OverlayManager = it.Overlays; field.ViewportRect = it.viewport() }
        field.Placeholder = placeholder
        field.Options = options.antItems()
        field.OnChange = { text.set(it) }
    }.Bind { it.Value = text.get() }

fun UiScope.AntMentions(text: KMutableProperty0<String>, options: List<AntMentionOption>,
                        placeholder: String = "") =
    component(WowUI.AntDesign.AntMentions()).Configure { field ->
        antWindow()?.let { field.OverlayManager = it.Overlays; field.ViewportRect = it.viewport() }
        field.Placeholder = placeholder
        field.Options = options.antItems()
        field.OnChange = { text.set(it) }
    }.Bind { it.Value = text.get() }

fun UiScope.AntForm(controller: AntFormController = AntFormController(),
                    layout: AntFormLayout = AntFormLayout.Horizontal,
                    content: UiScope.() -> Unit) =
    component(WowUI.AntDesign.AntForm(controller)).Configure { it.Layout = layout }.children(content)

fun <T> UiScope.AntFormItem(name: String, label: String, field: KMutableProperty0<T>,
                            rules: List<FormRule<T>> = emptyList(), required: Boolean = false,
                            content: UiScope.() -> Unit) =
    component(WowUI.AntDesign.AntFormItem<T>()).Configure { item ->
        item.Name = name
        item.Label = label
        item.Required = required
        item.InitialValue = field.get()
        item.ValueGetter = { field.get() }
        item.ValueSetter = { field.set(it) }
        item.Rules = if (required && rules.none { it.IsRequired }) {
            (listOf(FormRules.Required<T>(null)) + rules).antItems()
        } else rules.antItems()
    }.children(content)

fun UiScope.AntUpload(accept: String = "", multiple: Boolean = false,
                      onChange: (List<AntUploadFile>) -> Unit = {}) =
    component(WowUI.AntDesign.AntUpload()).Configure { upload ->
        upload.Accept = accept
        upload.Multiple = multiple
        upload.OnChange = { _, files -> onChange(files.values()) }
    }

fun UiScope.AntUploadDragger(title: String, hint: String = "", accept: String = "",
                             onChange: (List<AntUploadFile>) -> Unit = {}) =
    component(WowUI.AntDesign.AntUploadDragger()).Configure { upload ->
        upload.Title = title
        upload.Hint = hint
        upload.Accept = accept
        upload.OnChange = { _, files -> onChange(files.values()) }
    }
