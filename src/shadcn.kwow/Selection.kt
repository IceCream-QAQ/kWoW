package shadcn.kwow

import WowUI.Controls.UiComponentNode
import shadcn.ShadChoiceGroup
import wowui.kotlin.UiDsl
import wowui.kotlin.UiScope
import wowui.kotlin.children
import wowui.kotlin.slot
import kotlin.reflect.KMutableProperty0

data class MenuOptions<T : Any>(val type: MenuItemType = MenuItemType.Item,
    val group: MenuGroupType? = null, val checked: KMutableProperty0<Boolean>? = null,
    val defaultChecked: Boolean = false, val checkedState: KMutableProperty0<CheckState>? = null,
    val onUpdateChecked: ((Boolean) -> Unit)? = null, val modelValue: KMutableProperty0<T>? = null,
    val defaultValue: T? = null, val onUpdateValue: ((T) -> Unit)? = null,
    val open: KMutableProperty0<Boolean>? = null, val defaultOpen: Boolean = false,
    val onUpdateOpen: ((Boolean) -> Unit)? = null, val beforeSelect: ((T) -> Boolean)? = null)

/** Values are stable application keys. Only the adapter exposes positions to WowUI. */
open class Option<T : Any>(val value: T, val label: String = value.toString(), val disabled: Boolean = false,
                           val renderLabel: (UiScope.() -> Unit)? = null,
                           val textValue: String = "", val group: String = "", val shortcut: String = "",
                           val icon: (UiScope.() -> Unit)? = null, val action: (UiScope.() -> Unit)? = null,
                           val detail: (UiScope.() -> Unit)? = null, val href: String = "",
                           val children: List<Option<T>> = emptyList(), val onSelect: ((T) -> Unit)? = null,
                           val renderShortcut: (UiScope.() -> Unit)? = null, val active: Boolean = false,
                           val variant: Variant? = null, val size: Size? = null, val menu: MenuOptions<T>? = null) {
    internal var groupKey: T? = null
    internal var groupHeader: (UiScope.() -> Unit)? = null
    internal var divider = false
    internal var separator = false
    internal var checked: KMutableProperty0<Boolean>? = null
    internal var initialCheck: Boolean? = null
    internal var checkState: KMutableProperty0<CheckState>? = null
    internal var mixed = false
    internal var checkChanged: ((Boolean) -> Unit)? = null
    internal var radio: RadioSection<T>? = null
    internal var parentIndex = -1
    internal var open: KMutableProperty0<Boolean>? = null
    internal var initiallyOpen = false
    internal var openChanged: ((Boolean) -> Unit)? = null
    internal var beforeSelect: ((T) -> Boolean)? = null
    internal var hint: (UiScope.() -> Unit)? = null
}

class TabItem<T : Any>(value: T, label: String = value.toString(), disabled: Boolean = false,
                       val content: String? = null, renderLabel: (UiScope.() -> Unit)? = null,
                       val body: (UiScope.() -> Unit)? = null, val forceMount: Boolean = false,
                       icon: (UiScope.() -> Unit)? = null, val unmountOnHide: Boolean? = null) : Option<T>(value, label, disabled, renderLabel, icon = icon)

internal fun <C : ShadChoiceGroup, T : Any> UiComponentNode<C>.choices(
    items: List<Option<T>>, modelValue: KMutableProperty0<T>?, defaultValue: T?, disabled: Boolean,
    orientation: Orientation, onUpdateModelValue: ((T) -> Unit)?, renderLabel: (UiScope.(Option<T>) -> Unit)?
): UiComponentNode<C> {
    val values = items.map { it.value }
    require(values.toSet().size == values.size) { "Each option must have a unique value" }
    Configure { group ->
        group.Items = items.map { it.label }.toTypedArray()
        group.DisabledIndices = items.indices.filter { items[it].disabled }.toIntArray()
        group.Disabled = disabled
        group.Vertical = orientation == Orientation.Vertical
        if (modelValue == null) group.SelectedIndex = if (defaultValue == null) -1 else values.indexOf(defaultValue)
        group.SelectionChanged = { index ->
            val next = values[index]
            modelValue?.set(next)
            onUpdateModelValue?.invoke(next)
            if (modelValue != null) {
                val actual = values.indexOf(modelValue.get())
                if (actual != index) {
                    group.SelectedIndex = actual
                    group.OnParametersUpdated()
                }
            }
        }
    }
    if (modelValue != null) Bind { it.SelectedIndex = values.indexOf(modelValue.get()) }
    for (i in items.indices) {
        val item = items[i]
        val label = item.renderLabel
        if (label != null) slot("label-$i", label)
        else if (renderLabel != null) slot("label-$i") { renderLabel(item) }
    }
    return this
}

@UiDsl
class TabsScope<T : Any> internal constructor() {
    internal val panes = mutableListOf<TabItem<T>>()

    fun TabPane(value: T, label: String = value.toString(), disabled: Boolean = false,
                content: String? = null, forceMount: Boolean = false, renderLabel: (UiScope.() -> Unit)? = null,
                body: (UiScope.() -> Unit)? = null) {
        panes.add(TabItem(value, label, disabled, content, renderLabel, body, forceMount))
    }
}

fun <T : Any> UiScope.Tabs(modelValue: KMutableProperty0<T>? = null, items: List<TabItem<T>> = emptyList(),
                           defaultValue: T? = null, disabled: Boolean = false,
                           orientation: Orientation = Orientation.Horizontal, unmountOnHide: Boolean = true,
                           manualActivation: Boolean = false, stretch: Boolean = false, ariaLabel: String? = null,
                           onUpdateModelValue: ((T) -> Unit)? = null,
                           renderLabel: (UiScope.(Option<T>) -> Unit)? = null,
                           renderContent: (UiScope.(TabItem<T>) -> Unit)? = null,
                           content: TabsScope<T>.() -> Unit = {}) =
    component(shadcn.Tabs()).also { node ->
        val declared = TabsScope<T>().apply(content).panes
        val panes = if (declared.isEmpty()) items else declared
        val initial = defaultValue ?: panes.firstOrNull { !it.disabled }?.value
        node.Configure { tabs ->
            tabs.UnmountOnHide = unmountOnHide
            tabs.ForceMount = panes.indices.filter { panes[it].forceMount }.toIntArray()
            tabs.ManualActivation = manualActivation
            tabs.Stretch = stretch
            tabs.AriaLabel = ariaLabel
        }
        node.choices(panes, modelValue, initial, disabled, orientation, onUpdateModelValue, renderLabel)
        for (i in panes.indices) {
            val item = panes[i]
            val body = item.body
            node.slot("panel-$i") {
                when {
                    body != null -> body()
                    renderContent != null -> renderContent(item)
                    item.content != null -> Text(item.content)
                }
            }
        }
    }

enum class RadioType { Radio, Button }

@UiDsl
class RadioGroupScope<T : Any> internal constructor() {
    internal val entries = mutableListOf<Option<T>>()
    internal val indicators = mutableMapOf<Int, UiScope.() -> Unit>()
    internal var buttons = false

    fun RadioGroupItem(value: T, label: String = value.toString(), disabled: Boolean = false,
                       indicator: (UiScope.() -> Unit)? = null,
                       content: (UiScope.() -> Unit)? = null) {
        if (indicator != null) indicators[entries.size] = indicator
        entries.add(Option(value, label, disabled, content))
    }

    fun RadioButton(value: T, label: String = value.toString(), disabled: Boolean = false,
                    onSelect: ((T) -> Unit)? = null,
                    content: (UiScope.() -> Unit)? = null) {
        buttons = true
        entries.add(Option(value, label, disabled, content, onSelect = onSelect))
    }
}

fun <T : Any> UiScope.RadioGroup(modelValue: KMutableProperty0<T>? = null, options: List<Option<T>> = emptyList(),
                                 defaultValue: T? = null, type: RadioType = RadioType.Radio,
                                 orientation: Orientation? = null, disabled: Boolean = false, loop: Boolean = true,
                                 required: Boolean = false,
                                 onUpdateModelValue: ((T) -> Unit)? = null,
                                 renderLabel: (UiScope.(Option<T>) -> Unit)? = null,
                                 content: RadioGroupScope<T>.() -> Unit = {}) =
    component(shadcn.RadioGroup()).also { node ->
        val spec = RadioGroupScope<T>().apply(content)
        val entries = if (spec.entries.isEmpty()) options else spec.entries
        val buttons = spec.buttons || type == RadioType.Button
        val direction = orientation ?: if (buttons) Orientation.Horizontal else Orientation.Vertical
        node.Configure {
            it.Buttons = buttons
            it.Loop = loop
            it.Required = required
            it.ItemSelected = { i -> entries[i].onSelect?.invoke(entries[i].value) }
        }
        for (i in entries.indices) spec.indicators[i]?.let { node.slot("indicator-$i", it) }
        node.choices(entries, modelValue, defaultValue, disabled, direction, onUpdateModelValue, renderLabel)
    }

fun UiScope.Collapsible(open: KMutableProperty0<Boolean>? = null, trigger: String = "",
                        content: String? = null, defaultOpen: Boolean = false, disabled: Boolean = false,
                        unmountOnHide: Boolean = true, contentProps: (WowUI.Controls.InlineStyleBuilder.() -> Unit)? = null,
                        contentAttributes: (PartAttributes.() -> Unit)? = null,
                        onUpdateOpen: ((Boolean) -> Unit)? = null, body: UiScope.() -> Unit = {}) =
    component(shadcn.Collapsible()).Configure {
        it.Title = trigger
        contentAttributes?.invoke(it.ContentAttributes)
        if (contentProps != null) it.ContentStyle = { style -> style.contentProps() }
        it.UnmountOnHide = unmountOnHide
        it.Content = content
        it.Disabled = disabled
    }.model(open, defaultOpen, onUpdateOpen, { c, value -> c.Open = value },
        { c, send -> c.OpenChanged = { send(it) } }).children(body)
