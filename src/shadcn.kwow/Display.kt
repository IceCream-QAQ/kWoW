package shadcn.kwow

import WowUI.Lucide.Icons.LucidePlus
import wowui.kotlin.UiScope
import wowui.kotlin.children
import kotlin.reflect.KMutableProperty0

/** Plain properties are fallbacks for the corresponding named slots. */
fun UiScope.Card(title: String? = null, description: String? = null, header: String? = null,
                  actions: String? = null, content: String? = null, footer: String? = null,
                  compact: Boolean = false, body: UiScope.() -> Unit = {}) =
    component(shadcn.Card()).Configure {
        it.Header = header
        it.Title = title
        it.Description = description
        it.Actions = actions
        it.Content = content
        it.Footer = footer
        it.Compact = compact
    }.children(body)

fun UiScope.Alert(title: String? = null, description: String? = null, icon: String? = null,
                   variant: Variant = Variant.Default, closable: Boolean = false, closeLabel: String? = null,
                  visible: KMutableProperty0<Boolean>? = null, defaultVisible: Boolean = true,
                  onUpdateVisible: ((Boolean) -> Unit)? = null, onClose: (() -> Unit)? = null,
                  body: UiScope.() -> Unit = {}) =
    component(shadcn.Alert()).Configure {
        require(variant == Variant.Default || variant == Variant.Destructive)
        it.Title = title
        it.Description = description
        it.Icon = icon
        it.Destructive = variant == Variant.Destructive
        it.Closable = closable
        it.CloseLabel = closeLabel
        if (onClose != null) it.OnClose = { onClose() }
    }.model(visible, defaultVisible, onUpdateVisible, { c, value -> c.Visible = value },
        { c, send -> c.VisibleChanged = { send(it) } }).children(body)

fun UiScope.Badge(text: String = "", variant: Variant = Variant.Default,
                   content: UiScope.() -> Unit = {}) =
    component(shadcn.Badge()).Configure {
        it.Text = text
        it.Variant = variant
    }.children(content)

fun UiScope.Kbd(text: String = "", content: UiScope.() -> Unit = {}) =
    component(shadcn.Kbd()).Configure { it.Text = text }.children(content)

fun UiScope.Kbd(keys: List<String>, separator: String? = null, renderKey: (UiScope.(String, Int) -> Unit)? = null,
                renderSeparator: (UiScope.(Int) -> Unit)? = null) = HStack(spacing = 4) {
    for (i in keys.indices) {
        if (i > 0) {
            if (renderSeparator != null) renderSeparator(i)
            else if (separator != null) Text(separator)
            else component(LucidePlus()).Configure { it.Size = 12f }
        }
        if (renderKey != null) Kbd { renderKey(keys[i], i) } else Kbd(keys[i])
    }
}

fun UiScope.Label(text: String = "", muted: Boolean = false, forId: String? = null, content: UiScope.() -> Unit = {}) =
    component(shadcn.Label()).Configure {
        it.Text = text
        it.Muted = muted
        it.For = forId
    }.children(content)

enum class Orientation { Horizontal, Vertical }

fun UiScope.Separator(orientation: Orientation = Orientation.Horizontal, decorative: Boolean = true) =
    component(shadcn.Separator()).Configure { it.Vertical = orientation == Orientation.Vertical; it.AriaHidden = decorative }

data class ProgressScope(val value: Float, val max: Float, val status: Variant) {
    val percent get() = (value * 100f / max).coerceIn(0f, 100f)
}
fun UiScope.Progress(max: Float = 100f, showText: Boolean = false, status: Variant = Variant.Default,
                     getValueLabel: ((Float, Float) -> String)? = null, getValueText: ((Float, Float) -> String)? = null,
                     renderValue: (UiScope.(ProgressScope) -> Unit)? = null, modelValue: () -> Float) =
    component(shadcn.Progress()).Configure {
        it.Max = max
        it.ShowText = showText
        it.Status = status
        if (getValueLabel != null) it.GetValueLabel = { v, m -> getValueLabel(v, m) }
        if (getValueText != null) it.GetValueText = { v, m -> getValueText(v, m) }
    }.Bind { it.Value = modelValue() }.also { node ->
        if (renderValue != null) node.scopedSlot("value", { ProgressScope(it.Value, it.Max, it.Status) }, renderValue)
    }

fun UiScope.Progress(modelValue: Float, max: Float = 100f, showText: Boolean = false, status: Variant = Variant.Default,
                     renderValue: (UiScope.(ProgressScope) -> Unit)? = null) =
    Progress(max, showText, status, renderValue = renderValue) { modelValue }
