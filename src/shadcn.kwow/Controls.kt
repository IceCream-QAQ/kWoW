package shadcn.kwow

import WowUI.Controls.InlineStyleBuilder
import WowUI.Controls.UiComponentNode
import WowUI.Hosting.IWowUIBuilder
import shadcn.ShadCheckable
import shadcn.ShadComponent
import shadcn.ShadControl
import shadcn.ShadHosting
import shadcn.ShadTextField
import wowui.kotlin.UiScope
import wowui.kotlin.children
import kotlin.reflect.KMutableProperty0

typealias ShadTheme = shadcn.ShadTheme
typealias ShadStyle = shadcn.ShadStyle
typealias ShadColor = shadcn.ShadColor
typealias Variant = shadcn.Variant
typealias Size = shadcn.Size
typealias ButtonType = shadcn.ButtonType
typealias InputType = shadcn.InputType
enum class CheckState { Unchecked, Checked, Indeterminate }
enum class ThumbAlignment { Contain, Overflow }

class ControlBinding internal constructor(val control: ShadTextField) {
    val value get() = control.Value
    val disabled get() = control.Disabled
    val readOnly get() = control.ReadOnly
    val placeholder get() = control.Placeholder
    fun update(value: String) = control.SetControlValue(value)
}

private fun <C : ShadTextField> UiComponentNode<C>.customControl(render: (UiScope.(ControlBinding) -> Unit)?): UiComponentNode<C> {
    if (render != null) {
        lateinit var control: ControlBinding
        Configure { control = ControlBinding(it) }
        scopedSlot("control", { listOf(it.Value, it.Placeholder, it.Disabled.toString(), it.ReadOnly.toString()) }) {
            render(control)
        }
    }
    return this
}

fun shadTheme(style: ShadStyle = ShadStyle.Nova, color: ShadColor = ShadColor.Neutral,
              dark: Boolean = false, baseColor: ShadColor = ShadColor.Neutral) =
    ShadTheme.Create(style, color, dark, baseColor)

/** The host observes the supplied palette for the lifetime of each window. */
fun IWowUIBuilder.shadcn(theme: () -> ShadTheme = { ShadTheme.Light }) {
    ShadHosting.UseShadcn(this) { theme() }
}

fun <T : ShadComponent> UiComponentNode<T>.id(name: String) = Configure { it.Id = name }

fun <T : ShadComponent> UiComponentNode<T>.style(edit: InlineStyleBuilder.() -> Unit) =
    Configure { control -> control.Customize { it.edit() } }

fun <T : ShadControl> UiComponentNode<T>.disabled(value: Boolean = true) = Configure { it.Disabled = value }
fun <T : ShadControl> UiComponentNode<T>.disabled(value: () -> Boolean) = Bind { it.Disabled = value() }

/**
 * A default is applied at mount only. A model stays authoritative, including when a
 * property setter normalizes or rejects the proposed value without changing a signal.
 */
internal fun <C : ShadComponent, V> UiComponentNode<C>.model(
    model: KMutableProperty0<V>?, defaultValue: V, notify: ((V) -> Unit)?,
    write: (C, V) -> Unit, listen: (C, (V) -> Unit) -> Unit
): UiComponentNode<C> {
    Configure { control ->
        if (model == null) write(control, defaultValue)
        listen(control) { next ->
            model?.set(next)
            notify?.invoke(next)
            if (model != null) {
                val actual = model.get()
                if (actual != next) {
                    write(control, actual)
                    control.OnParametersUpdated()
                }
            }
        }
    }
    if (model != null) Bind { write(it, model.get()) }
    return this
}

fun UiScope.Button(label: String, variant: Variant = Variant.Default,
                    size: Size = Size.Default, disabled: Boolean = false,
                    loading: Boolean = false, type: ButtonType = ButtonType.Button, value: String? = null, onClick: () -> Unit = {}) =
    component(shadcn.Button()).Configure {
        it.Text = label
        it.Variant = variant
        it.Size = size
        it.Disabled = disabled
        it.Loading = loading
        it.Type = type
        it.Value = value
        it.OnClick = { onClick() }
    }

fun UiScope.Button(ariaLabel: String = "", variant: Variant = Variant.Default,
                    size: Size = Size.Default, disabled: Boolean = false, loading: Boolean = false,
                    onClick: () -> Unit, content: UiScope.() -> Unit) =
    Button(ariaLabel, variant, size, disabled, loading, onClick = onClick).children(content)

private fun <C : ShadCheckable> UiComponentNode<C>.checkable(
    modelValue: KMutableProperty0<Boolean>?, defaultValue: Boolean, label: String, disabled: Boolean,
    onUpdateModelValue: ((Boolean) -> Unit)?
) = Configure {
    it.Label = label
    it.Disabled = disabled
}.model(modelValue, defaultValue, onUpdateModelValue,
    { c, value -> c.Checked = value }, { c, send -> c.CheckedChanged = { send(it) } })

fun UiScope.Checkbox(modelValue: KMutableProperty0<Boolean>? = null, label: String = "",
                      defaultValue: Boolean = false, disabled: Boolean = false, indeterminate: Boolean = false, value: String? = null,
                      onUpdateModelValue: ((Boolean) -> Unit)? = null, content: UiScope.() -> Unit = {}) =
    component(shadcn.Checkbox()).Configure { it.Indeterminate = indeterminate; it.Value = value }.checkable(modelValue, defaultValue, label, disabled, onUpdateModelValue)
        .children(content)

fun UiScope.CheckboxButton(modelValue: KMutableProperty0<Boolean>? = null, label: String = "",
        defaultValue: Boolean? = null, trueValue: Boolean = true, falseValue: Boolean = false,
        disabled: Boolean = false, indeterminate: Boolean = false,
        onUpdateModelValue: ((Boolean) -> Unit)? = null, content: UiScope.() -> Unit = {}) =
    component(shadcn.Checkbox()).Configure {
        it.ButtonAppearance = true
        it.Label = label
        it.Indeterminate = indeterminate
        it.Disabled = disabled
    }.model(modelValue, defaultValue ?: falseValue, onUpdateModelValue,
        { c, v -> c.Checked = v == trueValue },
        { c, send -> c.CheckedChanged = { send(if (it) trueValue else falseValue) } }).children(content)

fun UiScope.CheckboxButton(modelValue: KMutableProperty0<CheckState>?, label: String = "",
        defaultValue: CheckState = CheckState.Unchecked, disabled: Boolean = false,
        onUpdateModelValue: ((CheckState) -> Unit)? = null, content: UiScope.() -> Unit = {}) =
    component(shadcn.Checkbox()).Configure {
        it.ButtonAppearance = true
        it.Label = label
        it.Disabled = disabled
    }.model(modelValue, defaultValue, onUpdateModelValue, { c, v ->
        c.Indeterminate = v == CheckState.Indeterminate
        c.Checked = v == CheckState.Checked
    }, { c, send -> c.CheckedChanged = { send(if (it) CheckState.Checked else CheckState.Unchecked) } }).children(content)

fun UiScope.Switch(modelValue: KMutableProperty0<Boolean>? = null, label: String = "",
                    leftLabel: String? = null, size: Size = Size.Default,
                    defaultValue: Boolean = false, disabled: Boolean = false,
                    value: String? = null, beforeChange: ((Boolean, Boolean) -> Boolean)? = null,
                    beforeChangeAsync: ((Boolean, Boolean, (Boolean) -> Unit) -> Unit)? = null, onChangeError: ((String) -> Unit)? = null,
                    onUpdateModelValue: ((Boolean) -> Unit)? = null, content: UiScope.() -> Unit = {}) =
    component(shadcn.Switch()).checkable(modelValue, defaultValue, label, disabled, onUpdateModelValue)
        .Configure { control ->
            require(size == Size.Default || size == Size.Sm)
            control.Size = size
            control.Value = value
            if (beforeChangeAsync != null) control.SetChangeGuard { next, previous, done -> beforeChangeAsync(next, previous) { done.Complete(it) } }
            if (onChangeError != null) control.ChangeError = { error -> onChangeError(error.Message) }
            control.LeftLabel = leftLabel
            if (beforeChange != null) control.BeforeChange = { next, current -> beforeChange(next, current) }
        }.children(content)

fun UiScope.Toggle(modelValue: KMutableProperty0<Boolean>? = null, label: String = "",
                    variant: Variant = Variant.Default, size: Size = Size.Default,
                    defaultValue: Boolean = false, disabled: Boolean = false,
                    onUpdateModelValue: ((Boolean) -> Unit)? = null, content: UiScope.() -> Unit = {}) =
    component(shadcn.Toggle()).checkable(modelValue, defaultValue, label, disabled, onUpdateModelValue)
        .Configure {
            require(variant == Variant.Default || variant == Variant.Outline)
            it.Outline = variant == Variant.Outline
            it.Size = size
        }.children(content)

private fun <C : ShadTextField> UiComponentNode<C>.textField(
    modelValue: KMutableProperty0<String>?, defaultValue: String, placeholder: String,
    disabled: Boolean, readOnly: Boolean, prefix: String?, suffix: String?, top: String?, bottom: String?,
    clearable: Boolean, showCount: Boolean, onClear: (() -> Unit)?, onUpdateModelValue: ((String) -> Unit)?
) = Configure {
    it.Placeholder = placeholder
    it.Disabled = disabled
    it.ReadOnly = readOnly
    it.Prefix = prefix
    it.Suffix = suffix
    it.Top = top
    it.Bottom = bottom
    it.Clearable = clearable
    it.ShowCount = showCount
    if (onClear != null) it.OnClear = { onClear() }
}.model(modelValue, defaultValue, onUpdateModelValue,
    { c, value -> c.Value = value }, { c, send -> c.ValueChanged = { send(it) } })

fun UiScope.Input(modelValue: KMutableProperty0<String>? = null, placeholder: String = "",
                  defaultValue: String = "", disabled: Boolean = false, readOnly: Boolean = false,
                  prefix: String? = null, suffix: String? = null, top: String? = null, bottom: String? = null,
                  clearable: Boolean = false, showCount: Boolean = false, onClear: (() -> Unit)? = null,
                  clearLabel: String? = null, onBeforeClear: (() -> Boolean)? = null,
                  maxlength: Int? = null, minlength: Int = 0, required: Boolean = false, password: Boolean = false,
                  pattern: String? = null, onChange: ((String) -> Unit)? = null, onCancel: (() -> Unit)? = null,
                  type: InputType = if (password) InputType.Password else InputType.Text,
                  value: String? = null, width: Int = 0, height: Int = 0, size: Int = 0,
                  renderControl: (UiScope.(ControlBinding) -> Unit)? = null, onUpdateModelValue: ((String) -> Unit)? = null, onSubmit: (() -> Unit)? = null) =
    component(shadcn.Input()).textField(modelValue, value ?: defaultValue, placeholder, disabled, readOnly,
        prefix, suffix, top, bottom, clearable, showCount, onClear, onUpdateModelValue)
        .Configure {
            it.Columns = size
            it.Type = type
            it.Width = width.toFloat()
            it.Height = height.toFloat()
            it.MaxLength = maxlength
            it.MinLength = minlength
            it.Required = required
            it.Password = password
            it.Pattern = pattern
            it.ClearLabel = clearLabel
            if (onBeforeClear != null) it.BeforeClear = { onBeforeClear() }
            if (onChange != null) it.Committed = { value -> onChange(value) }
            if (onCancel != null) it.Cancelled = { onCancel() }
            if (onSubmit != null) it.OnSubmit = { onSubmit() }
        }.customControl(renderControl)


fun UiScope.Textarea(modelValue: KMutableProperty0<String>? = null, placeholder: String = "",
                     defaultValue: String = "", disabled: Boolean = false, readOnly: Boolean = false,
                     prefix: String? = null, suffix: String? = null, top: String? = null, bottom: String? = null,
                     clearable: Boolean = false, showCount: Boolean = false, onClear: (() -> Unit)? = null,
                     clearLabel: String? = null, onBeforeClear: (() -> Boolean)? = null, maxlength: Int? = null, minlength: Int = 0,
                     required: Boolean = false, rows: Int = 3, autosize: Boolean = false, maxRows: Int = 10, wrap: Boolean = true,
                     cols: Int = 0, minRows: Int = rows, value: String? = null,
                     renderControl: (UiScope.(ControlBinding) -> Unit)? = null, onUpdateModelValue: ((String) -> Unit)? = null) =
    component(shadcn.Textarea()).textField(modelValue, value ?: defaultValue, placeholder, disabled, readOnly,
        prefix, suffix, top, bottom, clearable, showCount, onClear, onUpdateModelValue)
        .Configure {
            it.Columns = cols
            it.MaxLength = maxlength
            it.MinLength = minlength
            it.ClearLabel = clearLabel
            it.Required = required
            it.Rows = if (autosize) minRows else rows
            it.MaxRows = maxRows
            it.Autosize = autosize
            it.Wrap = wrap
            if (onBeforeClear != null) it.BeforeClear = { onBeforeClear() }
        }.customControl(renderControl)


fun UiScope.Slider(modelValue: KMutableProperty0<Float>? = null, min: Float = 0f, max: Float = 100f,
                    step: Float = 1f, defaultValue: Float = min, disabled: Boolean = false,
                    orientation: Orientation = Orientation.Horizontal, inverted: Boolean = false, edgeAlignment: Boolean = false,
                    thumbAlignment: ThumbAlignment = if (edgeAlignment) ThumbAlignment.Overflow else ThumbAlignment.Contain,
                    onValueCommit: ((Float) -> Unit)? = null, onUpdateModelValue: ((Float) -> Unit)? = null) =
    component(shadcn.Slider()).Configure {
        it.Min = min
        it.Max = max
        it.Step = step
        it.Vertical = orientation == Orientation.Vertical
        it.Inverted = inverted
        it.EdgeAlignment = thumbAlignment == ThumbAlignment.Overflow
        if (onValueCommit != null) it.ValueCommitted = { v -> onValueCommit(v) }
        it.Disabled = disabled
    }.model(modelValue, defaultValue, onUpdateModelValue,
        { c, value -> c.Value = value }, { c, send -> c.ValueChanged = { send(it) } })

fun UiScope.Slider(values: KMutableProperty0<List<Float>>, minStepsBetweenThumbs: Int,
                   min: Float = 0f, max: Float = 100f, step: Float = 1f,
                   orientation: Orientation = Orientation.Horizontal, inverted: Boolean = false,
                   edgeAlignment: Boolean = false,
                    thumbAlignment: ThumbAlignment = if (edgeAlignment) ThumbAlignment.Overflow else ThumbAlignment.Contain, onValueCommit: ((List<Float>) -> Unit)? = null) =
    component(shadcn.Slider()).Configure {
        it.Min = min
        it.Max = max
        it.Step = step
        it.Vertical = orientation == Orientation.Vertical
        it.Inverted = inverted
        it.EdgeAlignment = thumbAlignment == ThumbAlignment.Overflow
        it.MinStepsBetweenThumbs = minStepsBetweenThumbs
        if (onValueCommit != null) it.ValuesCommitted = { v -> onValueCommit(v.toList()) }
    }.model(values, emptyList(), null, { c, v -> c.Values = v.toFloatArray() },
        { c, send -> c.ValuesChanged = { send(it.toList()) } })

fun <T : Any> UiScope.Switch(modelValue: KMutableProperty0<T>, trueValue: T, falseValue: T, label: String = "") =
    component(shadcn.Switch()).Configure { it.Label = label }
        .model(modelValue, falseValue, null, { c, v -> c.Checked = v == trueValue },
            { c, send -> c.CheckedChanged = { send(if (it) trueValue else falseValue) } })

fun <T : Any> UiScope.Checkbox(modelValue: KMutableProperty0<T>, trueValue: T, falseValue: T, label: String = "") =
    component(shadcn.Checkbox()).Configure { it.Label = label }
        .model(modelValue, falseValue, null, { c, v -> c.Checked = v == trueValue },
            { c, send -> c.CheckedChanged = { send(if (it) trueValue else falseValue) } })
