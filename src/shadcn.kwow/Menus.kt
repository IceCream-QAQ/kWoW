package shadcn.kwow

import WowUI.Controls.UiComponentNode
import wowui.kotlin.UiDsl
import wowui.kotlin.UiScope
import wowui.kotlin.children
import wowui.kotlin.untracked
import wowui.kotlin.state
import wowui.kotlin.Dynamic
import wowui.kotlin.slot
import kotlin.reflect.KMutableProperty0

typealias SelectionBehavior = shadcn.SelectionBehavior

private fun <T : Any> List<T>.choiceIndex(value: T?, by: ((T, T) -> Boolean)?): Int =
    if (value == null) -1 else if (by == null) indexOf(value) else indexOfFirst { by(it, value) }

private fun <T : Any> syncMenuModels(control: shadcn.Select, options: List<Option<T>>) {
    val expanded = mutableListOf<Int>()
    val checked = mutableListOf<Int>()
    val mixed = mutableListOf<Int>()
    for (i in options.indices) {
        val item = options[i]
        val open = item.open
        val radio = item.radio?.value
        val value = item.checked
        val tri = item.checkState
        if (if (open != null) open.get() else i in control.Expanded) expanded.add(i)
        val selected = when {
            radio != null -> radio.get() == item.value
            tri != null -> tri.get() == CheckState.Checked
            value != null -> value.get()
            else -> i in control.CheckedIndices
        }
        if (selected) checked.add(i)
        if (if (tri != null) tri.get() == CheckState.Indeterminate else i in control.IndeterminateIndices) mixed.add(i)
    }
    control.Expanded = expanded.toIntArray()
    control.CheckedIndices = checked.toIntArray()
    control.IndeterminateIndices = mixed.toIntArray()
}

private fun <C : shadcn.Select, T : Any> UiComponentNode<C>.menuBehavior(options: List<Option<T>>) {
    val groups = options.mapNotNull { it.radio }.distinct()
    Configure { control ->
        control.GroupKeys = options.map { it.groupKey?.toString() ?: "" }.toTypedArray()
        control.FormValues = options.map { it.value.toString() }.toTypedArray()
        control.Separators = options.indices.filter { options[it].separator }.toIntArray()
        control.Parents = options.map { it.parentIndex }.toIntArray()
        control.Expanded = options.indices.filter { options[it].initiallyOpen }.toIntArray()
        control.Dividers = options.indices.filter { options[it].divider }.toIntArray()
        control.ActiveIndices = options.indices.filter { options[it].active }.toIntArray()
        control.DestructiveIndices = options.indices.filter { options[it].variant == Variant.Destructive }.toIntArray()
        control.Links = options.map { it.href }.toTypedArray()
        control.CheckableIndices = options.indices.filter { options[it].radio != null || options[it].initialCheck != null }.toIntArray()
        control.RadioGroups = options.map { item -> item.radio?.let { groups.indexOf(it) } ?: -1 }.toIntArray()
        control.IndeterminateIndices = options.indices.filter { options[it].mixed }.toIntArray()
        control.CheckedIndices = options.indices.filter { options[it].initialCheck == true || options[it].radio?.initial == options[it].value }.toIntArray()
        control.BeforeSelect = { i -> options[i].beforeSelect?.invoke(options[i].value) ?: true }
        control.ItemSelected = { i -> options[i].onSelect?.invoke(options[i].value) }
        control.ExpandedChanged = { i, expanded ->
            options[i].open?.set(expanded)
            options[i].openChanged?.invoke(expanded)
            if (options[i].open != null) {
                syncMenuModels(control, options)
                control.OnParametersUpdated()
            }
        }
        control.CheckedChanged = { i, checked ->
            val item = options[i]
            item.checked?.set(checked)
            item.checkState?.set(if (checked) CheckState.Checked else CheckState.Unchecked)
            item.checkChanged?.invoke(checked)
            item.radio?.value?.set(item.value)
            item.radio?.changed?.invoke(item.value)
            syncMenuModels(control, options)
        }
    }
    if (options.any { it.checked != null || it.checkState != null || it.open != null || it.radio?.value != null })
        Bind { control -> syncMenuModels(control, options) }
}

private fun <C : shadcn.Select, T : Any> UiComponentNode<C>.picker(
    options: List<Option<T>>, modelValue: KMutableProperty0<T>?, defaultValue: T?, disabled: Boolean,
    open: KMutableProperty0<Boolean>?, search: KMutableProperty0<String>?, onUpdate: ((T) -> Unit)?,
    defaultOpen: Boolean = false, onUpdateOpen: ((Boolean) -> Unit)? = null, onHighlight: ((T) -> Unit)? = null,
    renderOption: (UiScope.(Option<T>) -> Unit)? = null, renderGroupLabel: (UiScope.(String) -> Unit)? = null,
    clearValue: T? = null, onUpdateSearch: ((String) -> Unit)? = null,
    by: ((T, T) -> Boolean)? = null, renderValue: (UiScope.(List<Option<T>>) -> Unit)? = null,
    onInvalid: ((T) -> Unit)? = null
): UiComponentNode<C> {
    val values = options.map { it.value }
    menuBehavior(options)
    if (renderValue != null) scopedSlot("value", { c ->
        if (c.Multiple) c.SelectedIndices.map { options[it] }
        else listOfNotNull(options.getOrNull(c.SelectedIndex))
    }, renderValue)
    Configure { control ->
        control.Items = options.map { it.label }.toTypedArray()
        control.DisabledIndices = options.indices.filter { options[it].disabled }.toIntArray()
        control.Disabled = disabled
        if (onInvalid != null) control.InvalidSelection = { i -> if (i in values.indices) onInvalid(values[i]) }
        control.GroupLabels = options.mapIndexed { i, item -> if (item.groupHeader != null && item.group.isEmpty()) " "
            else if (i == 0 || options[i - 1].group != item.group || options[i - 1].groupKey != item.groupKey) item.group else "" }.toTypedArray()
        control.Shortcuts = options.map { it.shortcut }.toTypedArray()
        control.SearchTerms = options.map { it.textValue }.toTypedArray()
        if (onHighlight != null) control.Highlight = { i -> if (i in values.indices) onHighlight(values[i]) }
        if (modelValue == null) control.SelectedIndex = values.choiceIndex(defaultValue, by)
        control.SelectionChanged = { index ->
            val next = if (index < 0) clearValue else values[index]
            if (next != null) { modelValue?.set(next); onUpdate?.invoke(next) }
            if (modelValue != null) {
                control.SelectedIndex = values.choiceIndex(modelValue.get(), by)
                control.OnParametersUpdated()
            }
        }
    }
    if (modelValue != null) Bind { it.SelectedIndex = values.choiceIndex(modelValue.get(), by) }
    for (i in options.indices) {
        val label = options[i].renderLabel
        if (label != null) slot("label-$i", label)
        else if (renderOption != null) slot("label-$i") { renderOption(options[i]) }
        options[i].renderShortcut?.let { slot("shortcut-$i", it) }
        options[i].detail?.let { slot("content-$i", it) }
        val header = options[i].groupHeader
        if (header != null) slot("group-label-$i", header)
        else if (renderGroupLabel != null && options[i].group.isNotBlank())
            slot("group-label-$i") { renderGroupLabel(options[i].group) }
    }
    if (search == null && onUpdateSearch != null) Configure { c -> c.SearchChanged = { value -> onUpdateSearch(value) } }
    if (search != null) model(search, "", onUpdateSearch, { c, v -> c.Search = v }, { c, send -> c.SearchChanged = { send(it) } })
    return openState(open, defaultOpen, onUpdateOpen)
}

fun <T : Any> UiScope.Select(modelValue: KMutableProperty0<T>? = null,
    options: List<Option<T>> = emptyList(), defaultValue: T? = null, placeholder: String? = null,
    open: KMutableProperty0<Boolean>? = null, defaultOpen: Boolean = false, disabled: Boolean = false,
    loop: Boolean = true, highlightOnHover: Boolean = true,
    size: Size = Size.Default, clearable: Boolean = false, clearLabel: String? = null, clearValue: T? = null,
    onBeforeClear: (() -> Boolean)? = null, onClear: (() -> Unit)? = null,
    onUpdateOpen: ((Boolean) -> Unit)? = null, onHighlight: ((T) -> Unit)? = null,
    renderOption: (UiScope.(Option<T>) -> Unit)? = null, renderGroupLabel: (UiScope.(String) -> Unit)? = null,
    by: ((T, T) -> Boolean)? = null, renderValue: (UiScope.(List<Option<T>>) -> Unit)? = null,
    title: String? = null, ariaLabel: String? = null, ariaLabelledBy: String? = null, ariaDescribedBy: String? = null,
    ariaErrorMessage: String? = null, ariaInvalid: Boolean = false,
    onFocus: (() -> Unit)? = null, onBlur: (() -> Unit)? = null,
    nullableValue: String = "",
    onUpdateModelValue: ((T) -> Unit)? = null, contentProps: (shadcn.Select.() -> Unit)? = null,
    body: OptionsScope<T>.() -> Unit = {}) =
    component(shadcn.Select()).Configure {
        it.Disabled = disabled
        it.Placeholder = placeholder
        it.Size = size
        it.Loop = loop
        it.HighlightOnHover = highlightOnHover

        it.Invalid = ariaInvalid
        it.AriaLabel = ariaLabel
        it.Title = title
        it.HelpText = title
        it.LabelledBy = ariaLabelledBy
        it.DescribedBy = ariaDescribedBy
        it.ErrorMessageId = ariaErrorMessage
        if (onFocus != null) it.OnFocus = { onFocus() }
        if (onBlur != null) it.OnBlur = { onBlur() }
        it.NullableValue = nullableValue
        it.Clearable = clearable
        it.ClearLabel = clearLabel
        if (onBeforeClear != null) it.BeforeClear = { onBeforeClear() }
        if (onClear != null) it.OnClear = { onClear() }
    }.picker(optionsOf(options, body), modelValue, defaultValue, disabled, open, null, onUpdateModelValue,
        defaultOpen, onUpdateOpen, onHighlight, renderOption, renderGroupLabel, clearValue, by = by, renderValue = renderValue).contentProps(contentProps)


fun <T : Any> UiScope.NativeSelect(modelValue: KMutableProperty0<T>? = null,
    options: List<Option<T>> = emptyList(), defaultValue: T? = null, placeholder: String? = null,
    open: KMutableProperty0<Boolean>? = null, defaultOpen: Boolean = false, disabled: Boolean = false,
    loop: Boolean = true, highlightOnHover: Boolean = true,
    size: Size = Size.Default, clearable: Boolean = false, clearLabel: String? = null, clearValue: T? = null,
    onBeforeClear: (() -> Boolean)? = null, onClear: (() -> Unit)? = null,
    onUpdateOpen: ((Boolean) -> Unit)? = null, onHighlight: ((T) -> Unit)? = null,
    renderOption: (UiScope.(Option<T>) -> Unit)? = null, renderGroupLabel: (UiScope.(String) -> Unit)? = null,
    onUpdateModelValue: ((T) -> Unit)? = null, body: OptionsScope<T>.() -> Unit = {}) =
    component(shadcn.NativeSelect()).Configure {
        it.Disabled = disabled
        it.Placeholder = placeholder
        it.Size = size
        it.Loop = loop
        it.HighlightOnHover = highlightOnHover

        it.Clearable = clearable
        it.ClearLabel = clearLabel
        if (onBeforeClear != null) it.BeforeClear = { onBeforeClear() }
        if (onClear != null) it.OnClear = { onClear() }
    }.picker(optionsOf(options, body), modelValue, defaultValue, disabled, open, null, onUpdateModelValue,
        defaultOpen, onUpdateOpen, onHighlight, renderOption, renderGroupLabel, clearValue)

fun <T : Any> UiScope.Combobox(modelValue: KMutableProperty0<T>? = null,
    options: List<Option<T>> = emptyList(), defaultValue: T? = null, placeholder: String? = null,
    open: KMutableProperty0<Boolean>? = null, defaultOpen: Boolean = false, disabled: Boolean = false,
    loop: Boolean = true, highlightOnHover: Boolean = true,
    search: KMutableProperty0<String>? = null, searchPlaceholder: String? = null, defaultSearch: String = "",
    ignoreFilter: Boolean = false, openOnFocus: Boolean = false, openOnClick: Boolean = true,
    resetSearchTermOnBlur: Boolean = false, resetSearchTermOnSelect: Boolean = true,
    onUpdateSearch: ((String) -> Unit)? = null,
    size: Size = Size.Default, clearable: Boolean = false, clearLabel: String? = null, clearValue: T? = null,
    onBeforeClear: (() -> Boolean)? = null, onClear: (() -> Unit)? = null,
    onUpdateOpen: ((Boolean) -> Unit)? = null, onHighlight: ((T) -> Unit)? = null,
    renderOption: (UiScope.(Option<T>) -> Unit)? = null, renderGroupLabel: (UiScope.(String) -> Unit)? = null,
    by: ((T, T) -> Boolean)? = null, renderValue: (UiScope.(List<Option<T>>) -> Unit)? = null,
    title: String? = null, ariaLabel: String? = null, ariaLabelledBy: String? = null, ariaDescribedBy: String? = null,
    ariaErrorMessage: String? = null, ariaInvalid: Boolean = false,
    onFocus: (() -> Unit)? = null, onBlur: (() -> Unit)? = null,
    resetModelValueOnClear: Boolean = true,
    onUpdateModelValue: ((T) -> Unit)? = null, body: OptionsScope<T>.() -> Unit = {}) =
    component(shadcn.Combobox()).Configure {
        it.Disabled = disabled
        it.Placeholder = placeholder
        it.Size = size
        it.Loop = loop
        it.HighlightOnHover = highlightOnHover
        it.SearchPlaceholder = searchPlaceholder
        it.Search = defaultSearch
        it.IgnoreFilter = ignoreFilter
        it.ResetSearchTermOnBlur = resetSearchTermOnBlur
        it.ResetSearchTermOnSelect = resetSearchTermOnSelect
        it.OpenOnFocus = openOnFocus
        it.OpenOnClick = openOnClick
        if (onUpdateSearch != null) it.SearchChanged = { text -> onUpdateSearch(text) }
        it.Invalid = ariaInvalid
        it.AriaLabel = ariaLabel
        it.Title = title
        it.HelpText = title
        it.LabelledBy = ariaLabelledBy
        it.DescribedBy = ariaDescribedBy
        it.ErrorMessageId = ariaErrorMessage
        if (onFocus != null) it.OnFocus = { onFocus() }
        if (onBlur != null) it.OnBlur = { onBlur() }
        it.ResetModelValueOnClear = resetModelValueOnClear
        it.Clearable = clearable
        it.ClearLabel = clearLabel
        if (onBeforeClear != null) it.BeforeClear = { onBeforeClear() }
        if (onClear != null) it.OnClear = { onClear() }
    }.picker(optionsOf(options, body), modelValue, defaultValue, disabled, open, search, onUpdateModelValue,
        defaultOpen, onUpdateOpen, onHighlight, renderOption, renderGroupLabel, clearValue, onUpdateSearch, by, renderValue)

fun <T : Any> UiScope.Command(trigger: String = "", modelValue: KMutableProperty0<T>? = null,
    options: List<Option<T>> = emptyList(), defaultValue: T? = null,
    open: KMutableProperty0<Boolean>? = null, defaultOpen: Boolean = false, disabled: Boolean = false,
    loop: Boolean = true, highlightOnHover: Boolean = true,
    search: KMutableProperty0<String>? = null, searchPlaceholder: String? = null, defaultSearch: String = "",
    ignoreFilter: Boolean = false, openOnFocus: Boolean = false, openOnClick: Boolean = true,
    resetSearchTermOnBlur: Boolean = false, resetSearchTermOnSelect: Boolean = false,
    onUpdateSearch: ((String) -> Unit)? = null,
    onUpdateOpen: ((Boolean) -> Unit)? = null, onHighlight: ((T) -> Unit)? = null,
    renderOption: (UiScope.(Option<T>) -> Unit)? = null, renderGroupLabel: (UiScope.(String) -> Unit)? = null,
    orientation: Orientation = Orientation.Vertical, selectionBehavior: SelectionBehavior = SelectionBehavior.Toggle,
    by: ((T, T) -> Boolean)? = null, keepFocusOnValueChange: Boolean = true,
    onEntryFocus: (() -> Unit)? = null, onLeave: (() -> Unit)? = null, onInvalid: ((T) -> Unit)? = null,
    renderEmpty: (UiScope.() -> Unit)? = null,
    onSelect: ((T) -> Unit)? = null, body: OptionsScope<T>.() -> Unit = {}) =
    component(shadcn.Command()).Configure {
        it.Horizontal = orientation == Orientation.Horizontal
        it.SelectionBehavior = selectionBehavior
        it.KeepFocusOnValueChange = keepFocusOnValueChange
        if (onEntryFocus != null) it.EntryFocus = { onEntryFocus() }
        if (onLeave != null) it.Leave = { onLeave() }
        it.Disabled = disabled
        it.Trigger = trigger
        it.Loop = loop
        it.HighlightOnHover = highlightOnHover
        it.SearchPlaceholder = searchPlaceholder
        it.Search = defaultSearch
        it.IgnoreFilter = ignoreFilter
        it.ResetSearchTermOnBlur = resetSearchTermOnBlur
        it.ResetSearchTermOnSelect = resetSearchTermOnSelect
        it.OpenOnFocus = openOnFocus
        it.OpenOnClick = openOnClick
        if (onUpdateSearch != null) it.SearchChanged = { text -> onUpdateSearch(text) }
    }.picker(optionsOf(options, body), modelValue, defaultValue, disabled, open, search, onSelect,
        defaultOpen, onUpdateOpen, onHighlight, renderOption, renderGroupLabel, null, onUpdateSearch, by, onInvalid = onInvalid)
        .also { node -> if (renderEmpty != null) node.slot("empty", renderEmpty) }

fun <T : Any> UiScope.DropdownMenu(trigger: String = "", modelValue: KMutableProperty0<T>? = null,
    options: List<Option<T>> = emptyList(), defaultValue: T? = null,
    open: KMutableProperty0<Boolean>? = null, defaultOpen: Boolean = false, disabled: Boolean = false,
    loop: Boolean = true, highlightOnHover: Boolean = true,
    onUpdateOpen: ((Boolean) -> Unit)? = null, onHighlight: ((T) -> Unit)? = null,
    renderOption: (UiScope.(Option<T>) -> Unit)? = null, renderGroupLabel: (UiScope.(String) -> Unit)? = null,
    renderLabel: (UiScope.(Option<T>) -> Unit)? = null, renderTrigger: (UiScope.(Boolean) -> Unit)? = null,
    onNavigate: ((String) -> Unit)? = null,
    onSelect: ((T) -> Unit)? = null, contentProps: (shadcn.DropdownMenu.() -> Unit)? = null,
    body: OptionsScope<T>.() -> Unit = {}) =
    component(shadcn.DropdownMenu()).Configure {
        it.Disabled = disabled
        if (onNavigate != null) it.Navigate = { href -> onNavigate(href) }
        it.Trigger = trigger
        it.Loop = loop
        it.HighlightOnHover = highlightOnHover
    }.picker(optionsOf(options, body), modelValue, defaultValue, disabled, open, null, onSelect,
        defaultOpen, onUpdateOpen, onHighlight, renderOption ?: renderLabel, renderGroupLabel, null)
        .also { node -> if (renderTrigger != null) node.scopedSlot("trigger", { it.Open }, renderTrigger) }.contentProps(contentProps)


fun <T : Any> UiScope.ContextMenu(trigger: String = "", modelValue: KMutableProperty0<T>? = null,
    options: List<Option<T>> = emptyList(), defaultValue: T? = null,
    open: KMutableProperty0<Boolean>? = null, defaultOpen: Boolean = false, disabled: Boolean = false,
    loop: Boolean = true, highlightOnHover: Boolean = true,
    onUpdateOpen: ((Boolean) -> Unit)? = null, onHighlight: ((T) -> Unit)? = null,
    renderOption: (UiScope.(Option<T>) -> Unit)? = null, renderGroupLabel: (UiScope.(String) -> Unit)? = null,
    renderLabel: (UiScope.(Option<T>) -> Unit)? = null, renderTrigger: (UiScope.(Boolean) -> Unit)? = null,
    onNavigate: ((String) -> Unit)? = null,
    onSelect: ((T) -> Unit)? = null, contentProps: (shadcn.ContextMenu.() -> Unit)? = null,
    body: OptionsScope<T>.() -> Unit = {}) =
    component(shadcn.ContextMenu()).Configure {
        it.Disabled = disabled
        if (onNavigate != null) it.Navigate = { href -> onNavigate(href) }
        it.Trigger = trigger
        it.Loop = loop
        it.HighlightOnHover = highlightOnHover
    }.picker(optionsOf(options, body), modelValue, defaultValue, disabled, open, null, onSelect,
        defaultOpen, onUpdateOpen, onHighlight, renderOption ?: renderLabel, renderGroupLabel, null)
        .also { node -> if (renderTrigger != null) node.scopedSlot("trigger", { it.Open }, renderTrigger) }.contentProps(contentProps)


private fun <C : shadcn.Select, T : Any> UiComponentNode<C>.multiplePicker(
    options: List<Option<T>>, modelValue: KMutableProperty0<List<T>>?, multiple: Boolean, max: Int,
    open: KMutableProperty0<Boolean>?, search: KMutableProperty0<String>?, onUpdate: ((List<T>) -> Unit)?,
    by: ((T, T) -> Boolean)? = null, renderValue: (UiScope.(List<Option<T>>) -> Unit)? = null,
    defaultValue: List<T> = emptyList(), disabled: Boolean = false,
    renderOption: (UiScope.(Option<T>) -> Unit)? = null, onInvalid: ((T) -> Unit)? = null,
    onHighlight: ((T) -> Unit)? = null, onUpdateSearch: ((String) -> Unit)? = null
): UiComponentNode<C> {
    require(multiple && max > 0) { "A list model requires multiple = true and max > 0" }
    val keys = options.map { it.value }
    picker(options, null, null, disabled, open, search, null, onHighlight = onHighlight,
        renderOption = renderOption, by = by, renderValue = renderValue, onInvalid = onInvalid, onUpdateSearch = onUpdateSearch)
    Configure { it.Multiple = true; it.Max = max }
    return model(modelValue, defaultValue, onUpdate, { c, v ->
        c.SelectedIndices = v.map { keys.choiceIndex(it, by) }.distinct().filter { it >= 0 }.toIntArray()
    }, { c, send -> c.SelectionsChanged = { indices -> send(indices.map { keys[it] }) } })
}

fun <T : Any> UiScope.Select(modelValue: KMutableProperty0<List<T>>, multiple: Boolean,
    options: List<Option<T>> = emptyList(), max: Int = Int.MAX_VALUE, placeholder: String? = null,
    open: KMutableProperty0<Boolean>? = null,
    by: ((T, T) -> Boolean)? = null, renderValue: (UiScope.(List<Option<T>>) -> Unit)? = null,
    title: String? = null, ariaLabel: String? = null, ariaLabelledBy: String? = null, ariaDescribedBy: String? = null,
    ariaErrorMessage: String? = null, ariaInvalid: Boolean = false,
    onFocus: (() -> Unit)? = null, onBlur: (() -> Unit)? = null,
    clearable: Boolean = false, resetModelValueOnClear: Boolean = true,
    onUpdateModelValue: ((List<T>) -> Unit)? = null, contentProps: (shadcn.Select.() -> Unit)? = null,
    body: OptionsScope<T>.() -> Unit = {}) =
    component(shadcn.Select()).Configure {
        it.Placeholder = placeholder
        it.Clearable = clearable
        it.Invalid = ariaInvalid
        it.AriaLabel = ariaLabel
        it.Title = title
        it.HelpText = title
        it.LabelledBy = ariaLabelledBy
        it.DescribedBy = ariaDescribedBy
        it.ErrorMessageId = ariaErrorMessage
        if (onFocus != null) it.OnFocus = { onFocus() }
        if (onBlur != null) it.OnBlur = { onBlur() }
        it.ResetModelValueOnClear = resetModelValueOnClear
    }
        .multiplePicker(optionsOf(options, body), modelValue, multiple, max, open, null, onUpdateModelValue, by, renderValue).contentProps(contentProps)


fun <T : Any> UiScope.Combobox(modelValue: KMutableProperty0<List<T>>, multiple: Boolean,
    options: List<Option<T>> = emptyList(), max: Int = Int.MAX_VALUE, placeholder: String? = null,
    search: KMutableProperty0<String>? = null, open: KMutableProperty0<Boolean>? = null,
    by: ((T, T) -> Boolean)? = null, renderValue: (UiScope.(List<Option<T>>) -> Unit)? = null,
    title: String? = null, ariaLabel: String? = null, ariaLabelledBy: String? = null, ariaDescribedBy: String? = null,
    ariaErrorMessage: String? = null, ariaInvalid: Boolean = false,
    onFocus: (() -> Unit)? = null, onBlur: (() -> Unit)? = null,
    clearable: Boolean = false, resetModelValueOnClear: Boolean = true,
    onUpdateModelValue: ((List<T>) -> Unit)? = null, body: OptionsScope<T>.() -> Unit = {}) =
    component(shadcn.Combobox()).Configure {
        it.Placeholder = placeholder
        it.Clearable = clearable
        it.Invalid = ariaInvalid
        it.AriaLabel = ariaLabel
        it.Title = title
        it.HelpText = title
        it.LabelledBy = ariaLabelledBy
        it.DescribedBy = ariaDescribedBy
        it.ErrorMessageId = ariaErrorMessage
        if (onFocus != null) it.OnFocus = { onFocus() }
        if (onBlur != null) it.OnBlur = { onBlur() }
        it.ResetModelValueOnClear = resetModelValueOnClear
    }
        .multiplePicker(optionsOf(options, body), modelValue, multiple, max, open, search, onUpdateModelValue, by, renderValue)

fun <T : Any> UiScope.NativeSelect(modelValue: KMutableProperty0<List<T>>, multiple: Boolean,
    options: List<Option<T>> = emptyList(), max: Int = Int.MAX_VALUE, placeholder: String? = null,
    open: KMutableProperty0<Boolean>? = null,
    onUpdateModelValue: ((List<T>) -> Unit)? = null, body: OptionsScope<T>.() -> Unit = {}) =
    component(shadcn.NativeSelect()).Configure { it.Placeholder = placeholder }
        .multiplePicker(optionsOf(options, body), modelValue, multiple, max, open, null, onUpdateModelValue)

fun <T : Any> UiScope.Command(modelValue: KMutableProperty0<List<T>>?, multiple: Boolean,
    options: List<Option<T>> = emptyList(), max: Int = Int.MAX_VALUE, trigger: String = "",
    search: KMutableProperty0<String>? = null, open: KMutableProperty0<Boolean>? = null,
    orientation: Orientation = Orientation.Vertical, selectionBehavior: SelectionBehavior = SelectionBehavior.Toggle,
    by: ((T, T) -> Boolean)? = null, keepFocusOnValueChange: Boolean = true,
    onEntryFocus: (() -> Unit)? = null, onLeave: (() -> Unit)? = null, onInvalid: ((T) -> Unit)? = null,
    renderEmpty: (UiScope.() -> Unit)? = null,
    defaultValue: List<T> = emptyList(), disabled: Boolean = false, defaultSearch: String = "",
    searchPlaceholder: String? = null, highlightOnHover: Boolean = true, loop: Boolean = true,
    renderOption: (UiScope.(Option<T>) -> Unit)? = null, onHighlight: ((T) -> Unit)? = null,
    onUpdateSearch: ((String) -> Unit)? = null,
    onUpdateModelValue: ((List<T>) -> Unit)? = null, body: OptionsScope<T>.() -> Unit = {}) =
    component(shadcn.Command()).Configure {
        it.Trigger = trigger
        it.Search = defaultSearch
        it.SearchPlaceholder = searchPlaceholder
        it.Loop = loop
        it.HighlightOnHover = highlightOnHover
        it.Horizontal = orientation == Orientation.Horizontal
        it.SelectionBehavior = selectionBehavior
        it.KeepFocusOnValueChange = keepFocusOnValueChange
        if (onEntryFocus != null) it.EntryFocus = { onEntryFocus() }
        if (onLeave != null) it.Leave = { onLeave() }
    }
        .multiplePicker(optionsOf(options, body), modelValue, multiple, max, open, search, onUpdateModelValue, by,
            defaultValue = defaultValue, disabled = disabled, renderOption = renderOption, onInvalid = onInvalid,
            onHighlight = onHighlight, onUpdateSearch = onUpdateSearch)
        .also { node -> if (renderEmpty != null) node.slot("empty", renderEmpty) }

enum class SidebarVariant { Sidebar, Floating, Inset }

@UiDsl
class MenuScope<T : Any> internal constructor() {
    internal val items = mutableListOf<Option<T>>()
    internal val parents = mutableListOf<Int>()
    internal val links = mutableListOf<String>()
    internal val badges = mutableListOf<String?>()
    internal val details = mutableListOf<Pair<Int,UiScope.() -> Unit>>()
    private var parent = -1
    internal val tips = mutableListOf<String>()
    private fun add(item: Option<T>, badge: String?, hint: String) {
        item.detail?.let { details.add(Pair(items.size, it)) }
        parents.add(parent)
        links.add(item.href)
        tips.add(hint)
        badges.add(badge)
        items.add(item)
    }
    internal fun append(option: Option<T>) {
        add(option, null, "")
        if (option.children.isNotEmpty()) descend { for (child in option.children) append(child) }
    }
    private fun descend(body: MenuScope<T>.() -> Unit) {
        val previous = parent
        parent = items.lastIndex
        try { body() } finally { parent = previous }
    }
    fun MenuItem(value: T, label: String, disabled: Boolean = false, href: String = "", badge: String? = null,
                 content: (UiScope.() -> Unit)? = null, onSelect: ((T) -> Unit)? = null,
                 icon: (UiScope.() -> Unit)? = null, action: (UiScope.() -> Unit)? = null,
                 body: (UiScope.() -> Unit)? = null) =
        add(Option(value, label, disabled, body, href = href, detail = content, onSelect = onSelect,
            icon = icon, action = action), badge, "")

    fun SidebarMenuItem(option: Option<T>) = append(option)
    fun SidebarMenuItem(value: T, label: String, href: String = "", disabled: Boolean = false,
                        badge: String? = null, tooltip: String = "", renderTooltip: (UiScope.() -> Unit)? = null,
                        icon: (UiScope.() -> Unit)? = null, action: (UiScope.() -> Unit)? = null,
                        onSelect: ((T) -> Unit)? = null, children: (MenuScope<T>.() -> Unit)? = null,
                        renderLabel: (UiScope.() -> Unit)? = null, body: (UiScope.() -> Unit)? = null) {
        val item = Option(value, label, disabled, renderLabel ?: body, href = href, icon = icon, action = action, onSelect = onSelect)
        item.hint = renderTooltip
        add(item, badge, tooltip)
        if (children != null) descend(children)
    }

    fun SubMenu(value: T, label: String, disabled: Boolean = false, open: KMutableProperty0<Boolean>? = null,
                defaultOpen: Boolean = false, onUpdateOpen: ((Boolean) -> Unit)? = null,
                renderLabel: (UiScope.() -> Unit)? = null, content: (UiScope.() -> Unit)? = null,
                body: MenuScope<T>.() -> Unit) {
        MenuItem(value, label, disabled, content = content, body = renderLabel)
        items.last().also { it.open = open; it.initiallyOpen = defaultOpen; it.openChanged = onUpdateOpen }
        descend(body)
    }
}

private fun <C : shadcn.Menu, T : Any> UiComponentNode<C>.menu(
    modelValue: KMutableProperty0<T>?, options: List<Option<T>>, expandedKeys: KMutableProperty0<List<T>>?,
    orientation: Orientation, onSelect: ((T) -> Unit)?, body: MenuScope<T>.() -> Unit,
    defaultValue: T? = null, defaultExpandedKeys: List<T> = emptyList(),
    renderLabel: (UiScope.(Option<T>) -> Unit)? = null, onUpdateExpandedKeys: ((List<T>) -> Unit)? = null
): UiComponentNode<C> {
    val spec = MenuScope<T>().apply(body)
    if (spec.items.isEmpty()) for (option in options) spec.append(option)
    val items = spec.items
    val values = items.map { it.value }
    Configure {
        it.Parents = spec.parents.toIntArray()
        it.Links = spec.links.toTypedArray()
        it.Tooltips = spec.tips.toTypedArray()
        it.ItemSelected = { i -> items[i].onSelect?.invoke(items[i].value) }
    }
    for (i in spec.badges.indices) {
        items[i].icon?.let { slot("icon-$i", it) }
        items[i].action?.let { slot("action-$i", it) }
        items[i].hint?.let { slot("tooltip-$i", it) }
        val text = spec.badges[i] ?: continue
        slot("badge-$i") { Badge(text, Variant.Secondary) }
    }
    for ((i, detail) in spec.details) slot("content-$i", detail)
    choices(items, modelValue, defaultValue, false, orientation, onSelect, renderLabel)
    val initialKeys = (defaultExpandedKeys + items.filter { it.initiallyOpen }.map { it.value }).distinct()
    var previous = untracked { expandedKeys?.get() } ?: initialKeys
    model(expandedKeys, initialKeys, { keys ->
        items.forEach { item ->
            val expanded = item.value in keys
            if (expanded != (item.value in previous)) {
                item.open?.set(expanded)
                item.openChanged?.invoke(expanded)
            }
        }
        previous = keys
        onUpdateExpandedKeys?.invoke(keys)
    }, { c, v -> c.Expanded = v.map { values.indexOf(it) }.filter { it >= 0 }.toIntArray() },
        { c, send -> c.ExpandedChanged = { keys -> send(keys.map { values[it] }) } })
    if (items.any { it.open != null }) Bind { c ->
        c.Expanded = items.indices.filter { i -> items[i].open?.get() ?: (i in c.Expanded) }.toIntArray()
        previous = c.Expanded.map { values[it] }
    }
    return this
}

fun <T : Any> UiScope.Menu(modelValue: KMutableProperty0<T>? = null, options: List<Option<T>> = emptyList(),
    expandedKeys: KMutableProperty0<List<T>>? = null, defaultValue: T? = null, defaultExpandedKeys: List<T> = emptyList(),
    renderLabel: (UiScope.(Option<T>) -> Unit)? = null, onUpdateExpandedKeys: ((List<T>) -> Unit)? = null,
    onSelect: ((T) -> Unit)? = null, body: MenuScope<T>.() -> Unit = {}) =
    component(shadcn.Menu()).menu(modelValue, options, expandedKeys, Orientation.Vertical, onSelect, body,
        defaultValue, defaultExpandedKeys, renderLabel, onUpdateExpandedKeys)

fun <T : Any> UiScope.NavigationMenu(modelValue: KMutableProperty0<T>? = null, options: List<Option<T>> = emptyList(),
    orientation: Orientation = Orientation.Horizontal, defaultValue: T? = null, indicator: Boolean = true,
    viewport: Boolean = true, renderContent: (UiScope.(Option<T>) -> Unit)? = null,
    delayDuration: Int = 180, skipDelayDuration: Int = 300, disableClickTrigger: Boolean = false,
    disableHoverTrigger: Boolean = false, disablePointerLeaveClose: Boolean = false, unmountOnHide: Boolean = true,
    renderLabel: (UiScope.(Option<T>) -> Unit)? = null, onSelect: ((T) -> Unit)? = null, body: MenuScope<T>.() -> Unit = {}) =
    component(shadcn.NavigationMenu()).Configure {
        it.ViewportContent = viewport
        it.Indicator = indicator
        it.DelayDuration = delayDuration
        it.SkipDelayDuration = skipDelayDuration
        it.DisableClickTrigger = disableClickTrigger
        it.DisableHoverTrigger = disableHoverTrigger
        it.DisablePointerLeaveClose = disablePointerLeaveClose
        it.UnmountOnHide = unmountOnHide
    }.menu(modelValue, options, null, orientation, onSelect, body, defaultValue, renderLabel = renderLabel)
        .also { node ->
            if (renderContent != null) for (i in options.indices) {
                if (options[i].detail == null) node.slot("content-$i") { renderContent(options[i]) }
            }
        }

fun <T : Any> UiScope.Sidebar(modelValue: KMutableProperty0<T>? = null, options: List<Option<T>> = emptyList(),
    open: KMutableProperty0<Boolean>? = null, expandedKeys: KMutableProperty0<List<T>>? = null,
    defaultValue: T? = null, defaultExpandedKeys: List<T> = emptyList(), rail: Boolean = true,
    collapsible: Boolean = true, side: Side = Side.Left, floating: Boolean = false,
    variant: SidebarVariant = if (floating) SidebarVariant.Floating else SidebarVariant.Sidebar,
    content: (UiScope.() -> Unit)? = null,
    renderLabel: (UiScope.(Option<T>) -> Unit)? = null, onUpdateExpandedKeys: ((List<T>) -> Unit)? = null,
    onSelect: ((T) -> Unit)? = null, body: MenuScope<T>.() -> Unit = {}) =
    component(shadcn.Sidebar()).Configure {
        it.Rail = rail
        it.Collapsible = collapsible
        it.Right = side == Side.Right
        it.Floating = variant == SidebarVariant.Floating
        it.Inset = variant == SidebarVariant.Inset
    }.menu(modelValue, options, expandedKeys, Orientation.Vertical, onSelect, body,
        defaultValue, defaultExpandedKeys, renderLabel, onUpdateExpandedKeys)
        .also { node -> if (content != null) node.slot("content", content) }
        .model(open, true, null, { c, v -> c.Open = v }, { c, send -> c.OpenChanged = { send(it) } })

fun UiScope.Menubar(loop: Boolean = true, body: UiScope.() -> Unit) =
    component(shadcn.Menubar()).Configure { it.Loop = loop }.children(body)

private fun <T : Any> OptionsScope<T>.menuEntries(items: List<Option<T>>, render: (UiScope.(Option<T>) -> Unit)?) {
    for (entry in items) {
        val config = entry.menu ?: MenuOptions<T>()
        val draw: UiScope.() -> Unit = {
            val label = entry.renderLabel
            if (label != null) label() else if (render != null) render(entry) else Text(entry.label)
        }
        val group = config.group
        when {
            group != null -> MenuGroup(entry.label, entry.value, group, config.modelValue, config.defaultValue,
                entry.disabled, config.onUpdateValue, draw) { menuEntries(entry.children, render) }
            entry.children.isNotEmpty() -> SubMenu(entry.value, entry.label, entry.disabled, config.open,
                config.defaultOpen, config.onUpdateOpen, draw, entry.detail) { menuEntries(entry.children, render) }
            else -> MenuItem(entry.value, entry.label, entry.shortcut, entry.disabled, config.type, config.checked,
                config.defaultChecked, config.checkedState, href = entry.href, variant = entry.variant ?: Variant.Default,
                active = entry.active, onSelect = entry.onSelect, beforeSelect = config.beforeSelect,
                onUpdateChecked = config.onUpdateChecked, renderShortcut = entry.renderShortcut,
                renderLabel = draw, content = entry.detail)
        }
    }
}

fun <T : Any> UiScope.Menubar(options: List<Option<T>>, modelValue: KMutableProperty0<T>? = null,
    defaultValue: T? = null, loop: Boolean = true, unmountOnHide: Boolean = true,
    onUpdateModelValue: ((T) -> Unit)? = null, renderLabel: (UiScope.(Option<T>) -> Unit)? = null,
    onNavigate: ((String) -> Unit)? = null, onSelect: ((T) -> Unit)? = null): UiComponentNode<shadcn.Menubar> {
    require(options.map { it.value }.distinct().size == options.size)
    val active = state<T?>(modelValue?.get() ?: defaultValue)
    val owner = Menubar(loop) {
        for (entry in options) {
            val list = OptionsScope<T>()
            list.menuEntries(entry.children.ifEmpty { listOf(entry) }, renderLabel)
            val items = list.entries
            val popup = DropdownMenu<T>(entry.label, options = items, disabled = entry.disabled, loop = loop,
                onUpdateOpen = { opened ->
                    if (opened) {
                        active.Value = entry.value
                        modelValue?.set(entry.value)
                        onUpdateModelValue?.invoke(entry.value)
                    } else if (active.Value == entry.value) active.Value = null
                }, onNavigate = onNavigate).id("menubar-" + entry.value)
            val label = entry.renderLabel
            if (label != null) popup.slot("trigger", label)
            else if (renderLabel != null) popup.slot("trigger") { renderLabel(entry) }
            popup.Configure { menu ->
                menu.UnmountOnHide = unmountOnHide
                menu.TabIndex = if (entry.disabled) -1 else 0
                menu.ItemSelected = { i ->
                    items[i].onSelect?.invoke(items[i].value)
                    onSelect?.invoke(items[i].value)
                }
            }.Bind { menu -> menu.Open = !entry.disabled && active.Value == entry.value }
        }
    }
    if (modelValue != null) owner.Bind { active.Value = modelValue.get() }
    return owner
}
