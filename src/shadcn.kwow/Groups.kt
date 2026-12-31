package shadcn.kwow

import WowUI.Controls.UiComponentNode
import WowUI.Lucide.Icons.LucideEllipsis
import shadcn.MultiChoice
import wowui.kotlin.UiScope
import wowui.kotlin.UiDsl
import wowui.kotlin.slot
import wowui.kotlin.view
import kotlin.reflect.KMutableProperty0

enum class MenuItemType { Item, Checkbox, Separator }
enum class MenuGroupType { Group, RadioGroup }
enum class GroupType { Single, Multiple }
enum class CheckboxType { Checkbox, Button }

internal class RadioSection<T : Any>(val value: KMutableProperty0<T>?, val initial: T?, val changed: ((T) -> Unit)?)

@UiDsl
class OptionsScope<T : Any> internal constructor() {
    internal val entries = mutableListOf<Option<T>>()
    internal var parentLabel: String? = null
    internal var checkboxButtons = false
    private var sectionDisabled = false
    private var group = ""
    private var parent = -1
    private var radio: RadioSection<T>? = null
    private fun append(item: Option<T>) {
        item.parentIndex = parent
        item.radio = radio
        entries.add(item)
    }
    fun Option(value: T, label: String = value.toString(), disabled: Boolean = false, textValue: String = "",
               shortcut: String = "", content: (UiScope.() -> Unit)? = null) {
        append(shadcn.kwow.Option(value, label, disabled || sectionDisabled, content, textValue, group, shortcut))
    }

    fun OptionGroup(label: String, disabled: Boolean = false, renderLabel: (UiScope.() -> Unit)? = null,
                    content: OptionsScope<T>.() -> Unit) {
        val previous = group
        val wasDisabled = sectionDisabled
        val start = entries.size
        sectionDisabled = sectionDisabled || disabled
        group = label
        try { content() } finally { group = previous; sectionDisabled = wasDisabled }
        if (start < entries.size) entries[start].groupHeader = renderLabel
    }

    fun Checkbox(value: T, label: String, disabled: Boolean = false, parent: Boolean = false,
                 content: (UiScope.() -> Unit)? = null) {
        if (parent) parentLabel = label else Option(value, label, disabled, content = content)
    }
    fun CheckboxButton(value: T, label: String, disabled: Boolean = false, parent: Boolean = false,
                       content: (UiScope.() -> Unit)? = null) {
        checkboxButtons = true
        Checkbox(value, label, disabled, parent, content)
    }

    fun ToggleGroupItem(value: T, label: String, disabled: Boolean = false, variant: Variant? = null,
                        size: Size? = null, content: (UiScope.() -> Unit)? = null) =
        append(shadcn.kwow.Option(value, label, disabled || sectionDisabled, content, variant = variant, size = size))

    fun CommandItem(value: T, label: String, shortcut: String = "", disabled: Boolean = false,
                    textValue: String = "", renderShortcut: (UiScope.() -> Unit)? = null,
                    onSelect: ((T) -> Unit)? = null, beforeSelect: ((T) -> Boolean)? = null,
                    content: (UiScope.() -> Unit)? = null) {
        append(shadcn.kwow.Option(value, label, disabled || sectionDisabled, content, textValue, group, shortcut,
            onSelect = onSelect, renderShortcut = renderShortcut).also { it.beforeSelect = beforeSelect })
    }

    fun CommandGroup(label: String = "", heading: String = label, separator: Boolean = false,
                     disabled: Boolean = false, renderLabel: (UiScope.() -> Unit)? = null,
                     content: OptionsScope<T>.() -> Unit) {
        val start = entries.size
        OptionGroup(heading, disabled, renderLabel, content)
        if (separator && entries.size > start) entries[start].divider = true
    }

    fun MenuItem(value: T, label: String, shortcut: String = "", disabled: Boolean = false,
                 type: MenuItemType = MenuItemType.Item, checked: KMutableProperty0<Boolean>? = null,
                 defaultChecked: Boolean = false, checkedState: KMutableProperty0<CheckState>? = null,
                 defaultState: CheckState? = null, href: String = "", variant: Variant = Variant.Default,
                 active: Boolean = false, onSelect: ((T) -> Unit)? = null, beforeSelect: ((T) -> Boolean)? = null,
                 onUpdateChecked: ((Boolean) -> Unit)? = null, renderShortcut: (UiScope.() -> Unit)? = null,
                 renderLabel: (UiScope.() -> Unit)? = null, children: (OptionsScope<T>.() -> Unit)? = null,
                 content: (UiScope.() -> Unit)? = null) {
        val item = shadcn.kwow.Option(value, label, disabled || sectionDisabled, renderLabel ?: content,
            group = group, shortcut = shortcut, detail = if (renderLabel != null) content else null,
            href = href, variant = variant, active = active, onSelect = onSelect, renderShortcut = renderShortcut)
        item.separator = type == MenuItemType.Separator
        item.checked = checked
        item.checkState = checkedState
        item.mixed = defaultState == CheckState.Indeterminate
        item.checkChanged = onUpdateChecked
        if (checked != null || checkedState != null || defaultState != null || type == MenuItemType.Checkbox)
            item.initialCheck = if (defaultState == null) defaultChecked else defaultState == CheckState.Checked
        item.beforeSelect = beforeSelect
        append(item)
        if (children != null) descend(children)
    }

    private fun descend(children: OptionsScope<T>.() -> Unit) {
        val previous = parent
        parent = entries.lastIndex
        try { children() } finally { parent = previous }
    }

    fun SubMenu(value: T, label: String, disabled: Boolean = false, open: KMutableProperty0<Boolean>? = null,
                defaultOpen: Boolean = false, onUpdateOpen: ((Boolean) -> Unit)? = null,
                renderLabel: (UiScope.() -> Unit)? = null, content: (UiScope.() -> Unit)? = null,
                children: OptionsScope<T>.() -> Unit) {
        append(shadcn.kwow.Option(value, label, disabled || sectionDisabled, renderLabel, group = group, detail = content).also {
            it.open = open; it.initiallyOpen = defaultOpen; it.openChanged = onUpdateOpen
        })
        descend(children)
    }

    fun MenuGroup(label: String, value: T? = null, type: MenuGroupType = MenuGroupType.Group,
                  modelValue: KMutableProperty0<T>? = null, defaultValue: T? = null, disabled: Boolean = false,
                  onUpdateModelValue: ((T) -> Unit)? = null, renderLabel: (UiScope.() -> Unit)? = null,
                  content: OptionsScope<T>.() -> Unit) {
        val previous = radio
        radio = if (type == MenuGroupType.RadioGroup || modelValue != null)
            RadioSection(modelValue, defaultValue, onUpdateModelValue) else null
        val start = entries.size
        try { OptionGroup(label, disabled, renderLabel, content) } finally { radio = previous }
        for (i in start until entries.size) if (entries[i].groupKey == null) entries[i].groupKey = value
    }
}

internal fun <T : Any> optionsOf(options: List<Option<T>>, body: OptionsScope<T>.() -> Unit): List<Option<T>> {
    val declared = OptionsScope<T>().apply(body).entries
    val items = if (declared.isEmpty()) options else declared
    require(items.map { it.value }.toSet().size == items.size) { "Each option must have a unique value" }
    return items
}

private fun <C : MultiChoice, T : Any> UiComponentNode<C>.selection(
    items: List<Option<T>>, modelValue: KMutableProperty0<List<T>>?, defaultValue: List<T>,
    onUpdate: ((List<T>) -> Unit)?, renderLabel: (UiScope.(Option<T>) -> Unit)? = null
): UiComponentNode<C> {
    val values = items.map { it.value }
    require(values.toSet().size == values.size)
    Configure { group ->
        group.Items = items.map { it.label }.toTypedArray()
        group.DisabledIndices = items.indices.filter { items[it].disabled }.toIntArray()
    }
    for (i in items.indices) {
        val label = items[i].renderLabel
        if (label != null) slot("label-$i", label)
        else if (renderLabel != null) slot("label-$i") { renderLabel(items[i]) }
    }
    return model(modelValue, defaultValue, onUpdate, { c, v ->
        c.Selected = v.distinct().map { values.indexOf(it) }.filter { it >= 0 }.toIntArray()
    }, { c, send -> c.SelectionChanged = { indices -> send(indices.map { values[it] }) } })
}

fun <T : Any> UiScope.CheckboxGroup(modelValue: KMutableProperty0<List<T>>? = null, options: List<Option<T>> = emptyList(),
                                    defaultValue: List<T> = emptyList(), max: Int = Int.MAX_VALUE, buttons: Boolean = false,
                                    type: CheckboxType = if (buttons) CheckboxType.Button else CheckboxType.Checkbox,
                                    orientation: Orientation = if (type == CheckboxType.Button) Orientation.Horizontal else Orientation.Vertical,
                                    rovingFocus: Boolean = true, loop: Boolean = true, disabled: Boolean = false,
                                    required: Boolean = false, parentLabel: String? = null, allValues: List<T>? = null,
                                    renderLabel: (UiScope.(Option<T>) -> Unit)? = null,
                                    onUpdateModelValue: ((List<T>) -> Unit)? = null, body: OptionsScope<T>.() -> Unit = {}) =
    component(shadcn.CheckboxGroup()).also { node ->
        val spec = OptionsScope<T>().apply(body)
        val choices = spec.entries.ifEmpty { options }
        node.Configure { group ->
            group.Max = max
            group.Buttons = type == CheckboxType.Button || spec.checkboxButtons
            group.RovingFocus = rovingFocus
            group.Loop = loop
            group.Disabled = disabled
            group.Required = required
            group.Vertical = orientation == Orientation.Vertical
            group.ParentLabel = parentLabel ?: spec.parentLabel
            if (allValues != null)
                group.AllValues = choices.indices.filter { choices[it].value in allValues }.toIntArray()
        }.selection(choices, modelValue, defaultValue, onUpdateModelValue, renderLabel)
    }

fun <T : Any> UiScope.ToggleGroup(modelValue: KMutableProperty0<List<T>>? = null, options: List<Option<T>> = emptyList(),
                                  defaultValue: List<T> = emptyList(), multiple: Boolean = true,
                                  type: GroupType = if (multiple) GroupType.Multiple else GroupType.Single,
                                  rovingFocus: Boolean = true, loop: Boolean = true, disabled: Boolean = false,
                                  variant: Variant = Variant.Default, size: Size = Size.Default, spacing: Int = 0,
                                  renderLabel: (UiScope.(Option<T>) -> Unit)? = null,
                                  orientation: Orientation = Orientation.Horizontal, onUpdateModelValue: ((List<T>) -> Unit)? = null, body: OptionsScope<T>.() -> Unit = {}) =
    optionsOf(options, body).let { entries -> component(shadcn.ToggleGroup()).Configure {
        it.Multiple = type == GroupType.Multiple
        it.ItemSizes = entries.map { item -> item.size ?: size }.toTypedArray()
        it.ItemVariants = entries.map { item -> item.variant ?: variant }.toTypedArray()
        it.RovingFocus = rovingFocus
        it.Loop = loop
        it.Disabled = disabled
        it.Variant = variant
        it.Size = size
        it.Spacing = spacing.toFloat()
        it.Vertical = orientation == Orientation.Vertical
    }
        .selection(entries, modelValue, defaultValue, onUpdateModelValue, renderLabel) }

@UiDsl
class DisclosureScope<T : Any> internal constructor() {
    internal val entries = mutableListOf<TabItem<T>>()
    internal val initiallyOpen = mutableListOf<T>()
    internal val changes = mutableMapOf<T, (Boolean) -> Unit>()
    internal val controlled = mutableMapOf<T, KMutableProperty0<Boolean>>()
    fun AccordionItem(value: T, label: String, disabled: Boolean = false, forceMount: Boolean = false,
                      renderLabel: (UiScope.() -> Unit)? = null, icon: (UiScope.() -> Unit)? = null,
                      unmountOnHide: Boolean? = null, body: UiScope.() -> Unit) {
        entries.add(TabItem(value, label, disabled, renderLabel = renderLabel, body = body, forceMount = forceMount, icon = icon, unmountOnHide = unmountOnHide))
    }
    fun TraceLine(value: T, title: String, description: String = "", details: String? = null,
                  status: String? = null, disabled: Boolean = false, defaultOpen: Boolean = false,
                  open: KMutableProperty0<Boolean>? = null, renderTitle: (UiScope.() -> Unit)? = null,
                  renderDescription: (UiScope.() -> Unit)? = null,
                  icon: (UiScope.() -> Unit)? = null, onUpdateOpen: ((Boolean) -> Unit)? = null,
                  body: UiScope.() -> Unit = {}) {
        if (open != null) controlled[value] = open
        if (defaultOpen) initiallyOpen.add(value)
        if (onUpdateOpen != null) changes[value] = onUpdateOpen
        val statusIcon: (UiScope.() -> Unit)? = when (status) {
            "running" -> { { Spinner(size = 14) } }
            "error" -> { { component(WowUI.Lucide.Icons.LucideCircleAlert()).Configure { it.Size = 14f } } }
            "pending" -> { { component(WowUI.Lucide.Icons.LucideClock()).Configure { it.Size = 14f } } }
            else -> null
        }
        AccordionItem(value, title, disabled, renderLabel = renderTitle, icon = icon ?: statusIcon) {
            if (renderDescription != null) renderDescription() else if (description.isNotEmpty()) Label(description, muted = true)
            if (details != null) Label(details)
            body()
        }
    }
}

private fun <C : shadcn.Accordion, T : Any> UiComponentNode<C>.disclosures(
    items: List<TabItem<T>>, model: KMutableProperty0<List<T>>?, initial: List<T>, onUpdate: ((List<T>) -> Unit)?,
    body: DisclosureScope<T>.() -> Unit,
    renderLabel: (UiScope.(TabItem<T>) -> Unit)? = null, renderContent: (UiScope.(TabItem<T>) -> Unit)? = null
): UiComponentNode<C> {
    val spec = DisclosureScope<T>().apply(body)
    val declared = spec.entries
    val rows = if (declared.isEmpty()) items else declared
    var before = wowui.kotlin.untracked { model?.get() } ?: (initial + spec.initiallyOpen).distinct()
    selection(rows, model, before, { next ->
        for ((key, reference) in spec.controlled) if ((key in before) != (key in next)) reference.set(key in next)
        for ((key, update) in spec.changes) if ((key in before) != (key in next)) update(key in next)
        before = next
        onUpdate?.invoke(next)
    })
    Configure { group ->
        group.ForceMount = rows.indices.filter { rows[it].forceMount || rows[it].unmountOnHide == false }.toIntArray()
        group.UnmountItems = rows.indices.filter { rows[it].unmountOnHide == true }.toIntArray()
    }
    if (spec.controlled.isNotEmpty()) Bind { c ->
        c.Selected = rows.indices.filter { i -> spec.controlled[rows[i].value]?.get() ?: (i in c.Selected) }.toIntArray()
        before = c.Selected.map { rows[it].value }
    }
    for (i in rows.indices) {
        val item = rows[i]
        if (item.renderLabel == null && renderLabel != null) slot("label-$i") { renderLabel(item) }
        if (item.icon != null) slot("icon-$i", item.icon)
        slot("content-$i") {
            if (item.body != null) item.body.invoke(this)
            else if (renderContent != null) renderContent(item)
            else if (item.content != null) Text(item.content)
        }
    }
    return this
}

fun <T : Any> UiScope.Accordion(modelValue: KMutableProperty0<List<T>>? = null, items: List<TabItem<T>> = emptyList(),
                                defaultValue: List<T> = emptyList(), multiple: Boolean = false, collapsible: Boolean = true,
                                orientation: Orientation = Orientation.Vertical, disabled: Boolean = false, unmountOnHide: Boolean = true,
                                type: GroupType = if (multiple) GroupType.Multiple else GroupType.Single,
                                renderLabel: (UiScope.(TabItem<T>) -> Unit)? = null,
                                renderContent: (UiScope.(TabItem<T>) -> Unit)? = null,
                                onUpdateModelValue: ((List<T>) -> Unit)? = null, body: DisclosureScope<T>.() -> Unit = {}) =
    component(shadcn.Accordion()).Configure {
        it.Multiple = type == GroupType.Multiple
        it.Collapsible = collapsible
        it.Vertical = orientation == Orientation.Vertical
        it.Disabled = disabled
        it.UnmountOnHide = unmountOnHide
    }
        .disclosures(items, modelValue, defaultValue, onUpdateModelValue, body, renderLabel, renderContent)

fun <T : Any> UiScope.Trace(modelValue: KMutableProperty0<List<T>>? = null, defaultValue: List<T> = emptyList(),
                            body: DisclosureScope<T>.() -> Unit) =
    component(shadcn.Trace()).disclosures(emptyList(), modelValue, defaultValue, null, body)

@UiDsl
class PathScope<T : Any> internal constructor() {
    internal val items = mutableListOf<Option<T>>()
    internal val links = mutableListOf<String>()
    internal var current: T? = null
    fun BreadcrumbItem(value: T, label: String, href: String = "", current: Boolean = false,
                       disabled: Boolean = false, ellipsis: Boolean = false, renderLabel: (UiScope.() -> Unit)? = null, body: (UiScope.() -> Unit)? = null) {
        val content: (UiScope.() -> Unit)? = if (ellipsis && body == null) {
            { component(LucideEllipsis()).Configure { it.Size = 16f } }
        } else renderLabel ?: body
        items.add(Option(value, label, disabled, content))
        links.add(href)
        if (current) this.current = value
    }
}

fun <T : Any> UiScope.Breadcrumb(items: List<Option<T>> = emptyList(), modelValue: KMutableProperty0<T>? = null,
    separator: String? = null, renderLabel: (UiScope.(Option<T>) -> Unit)? = null,
    renderSeparator: (UiScope.(Int) -> Unit)? = null, onNavigate: ((String) -> Unit)? = null,
    onSelect: ((T) -> Unit)? = null, body: PathScope<T>.() -> Unit = {}) =
    component(shadcn.Breadcrumb()).also { node ->
        val path = PathScope<T>().apply(body)
        val entries = if (path.items.isEmpty()) items else path.items
        node.Configure {
            it.Hrefs = path.links.toTypedArray()
            it.Separator = separator
            if (onNavigate != null) it.Navigate = { href -> onNavigate(href) }
        }
        node.choices(entries, modelValue, path.current ?: entries.lastOrNull()?.value, false,
            Orientation.Horizontal, onSelect, renderLabel)
        if (renderSeparator != null) for (i in 1 until entries.size) node.slot("separator-$i") { renderSeparator(i) }
    }

data class StepScope<T : Any>(val option: Option<T>, val index: Int, val active: Boolean, val completed: Boolean)

@UiDsl
class StepsScope<T : Any> internal constructor() {
    internal val items = mutableListOf<Option<T>>()
    internal val completed = mutableListOf<T>()
    internal val slots = mutableMapOf<Int, UiScope.(StepScope<T>) -> Unit>()
    fun StepperItem(step: T, title: String = step.toString(), description: String? = null,
                    disabled: Boolean = false, completed: Boolean = false,
                    icon: (UiScope.() -> Unit)? = null, renderTitle: (UiScope.() -> Unit)? = null,
                    content: (UiScope.(StepScope<T>) -> Unit)? = null) {
        if (completed) this.completed.add(step)
        if (content != null) slots[items.size] = content
        val hint: (UiScope.() -> Unit)? = if (description == null) null else { { Label(description, muted = true) } }
        items.add(Option(step, title, disabled, renderTitle, icon = icon, detail = hint))
    }
}

fun <T : Any> UiScope.Stepper(modelValue: KMutableProperty0<T>? = null, items: List<Option<T>> = emptyList(),
                              defaultValue: T? = null, linear: Boolean = false,
                              orientation: Orientation = Orientation.Horizontal, completed: List<T> = emptyList(),
                              announce: Boolean = true, renderIcon: (UiScope.(Option<T>) -> Unit)? = null,
                              renderDescription: (UiScope.(Option<T>) -> Unit)? = null, renderLabel: (UiScope.(Option<T>) -> Unit)? = null,
                              onUpdateModelValue: ((T) -> Unit)? = null, renderTitle: (UiScope.(Option<T>) -> Unit)? = null,
                              body: StepsScope<T>.() -> Unit = {}) =
    component(shadcn.Stepper()).also { node ->
        val spec = StepsScope<T>().apply(body)
        val steps = spec.items.ifEmpty { items }
        val done = completed + spec.completed
        node.Configure { group ->
            group.Linear = linear
            group.Announce = announce
            group.Completed = steps.indices.filter { steps[it].value in done }.toIntArray()
        }
        for (i in steps.indices) {
            val item = steps[i]
            val draw = spec.slots[i]
            if (draw != null) node.scopedSlot("step-$i", { c ->
                StepScope(item, i, c.SelectedIndex == i, c.SelectedIndex > i || item.value in done)
            }, draw)
            if (item.icon != null) node.slot("icon-$i", item.icon)
            else if (renderIcon != null) node.slot("icon-$i") { renderIcon(item) }
            if (item.detail != null) node.slot("description-$i", item.detail)
            else if (renderDescription != null) node.slot("description-$i") { renderDescription(item) }
        }
        node.choices(steps, modelValue, defaultValue ?: steps.firstOrNull { !it.disabled }?.value, false,
            orientation, onUpdateModelValue, renderLabel ?: renderTitle)
    }

fun UiScope.Pagination(total: Int, page: KMutableProperty0<Int>? = null, itemsPerPage: Int = 10, defaultPage: Int = 1,
                       siblingCount: Int = 2, showEdges: Boolean = false, showFirstLast: Boolean = false,
                       showTotal: Boolean = false, pageSizes: List<Int> = emptyList(), pageSizeLabel: String? = null,
                       pageSize: KMutableProperty0<Int>? = null, clampPage: Boolean = true,
                       renderPage: (UiScope.(Int, Boolean) -> Unit)? = null, renderEllipsis: (UiScope.(Int) -> Unit)? = null,
                       onUpdateItemsPerPage: ((Int) -> Unit)? = null, onUpdatePage: ((Int) -> Unit)? = null) =
    component(shadcn.Pagination()).Configure {
        it.Total = total
        if (renderPage != null) it.RenderPage = { n, active -> view { renderPage(n, active) } }
        if (renderEllipsis != null) it.RenderEllipsis = { i -> view { renderEllipsis(i) } }
        it.SiblingCount = siblingCount
        it.ShowEdges = showEdges
        it.ShowFirstLast = showFirstLast
        it.ShowTotal = showTotal
        it.PageSizes = pageSizes.toIntArray()
        it.PageSizeLabel = pageSizeLabel
        it.ClampPage = clampPage
    }.model(pageSize, itemsPerPage, onUpdateItemsPerPage, { c, value -> c.ItemsPerPage = value },
        { c, send -> c.ItemsPerPageChanged = { send(it) } })
        .model(page, defaultPage, onUpdatePage, { c, value -> c.Page = value },
            { c, send -> c.PageChanged = { send(it) } })

@UiDsl
class PagesScope internal constructor() {
    internal val pages = mutableListOf<UiScope.() -> Unit>()
    internal val validators = mutableListOf<() -> Boolean>()
    internal val requiredItems = mutableListOf<Int>()
    internal val disabledItems = mutableListOf<Int>()
    internal val skippedItems = mutableListOf<Int>()
    internal val errors = mutableListOf<String>()
    internal val questions = mutableListOf<QuestionScope>()
    internal var templates = QuestionSlots()
    internal var shortcuts = QuestionShortcuts.None
    fun CarouselItem(body: UiScope.() -> Unit) { pages.add(body) }
    fun CarouselItem(content: String) { pages.add { Text(content) } }
    fun QuestionnaireItem(title: String, description: String? = null, required: Boolean = false, disabled: Boolean = false,
                          error: String = "请填写此题", validate: () -> Boolean = { true }, defaultSkipped: Boolean = false,
                          renderTitle: (UiScope.() -> Unit)? = null, renderDescription: (UiScope.() -> Unit)? = null,
                          name: String = pages.size.toString(), label: String? = null,
                          choices: List<QuestionChoice> = emptyList(), inputProps: QuestionInput? = null,
                          multiple: Boolean = false, invalid: Boolean = false, skipped: KMutableProperty0<Boolean>? = null,
                          onUpdateSkipped: ((Boolean) -> Unit)? = null, onUpdateStatus: ((QuestionStatus) -> Unit)? = null,
                          renderLabel: (UiScope.(QuestionScope) -> Unit)? = null, renderError: (UiScope.(QuestionScope) -> Unit)? = null,
                          renderInput: (UiScope.(QuestionScope) -> Unit)? = null, renderChoice: (UiScope.(ChoiceScope) -> Unit)? = null,
                          body: (UiScope.() -> Unit)? = null) {
        val item = QuestionItem(name, title, description, label, error, required, disabled, multiple, choices, inputProps,
            invalid, skipped, defaultSkipped, onUpdateSkipped, onUpdateStatus, validate)
        declare(item, QuestionSlots(renderLabel = renderLabel, renderError = renderError,
            renderInput = renderInput, renderChoice = renderChoice), renderTitle, renderDescription, body)
    }

    internal fun declare(item: QuestionItem, overrides: QuestionSlots = QuestionSlots(),
                        title: (UiScope.() -> Unit)? = null, description: (UiScope.() -> Unit)? = null,
                        content: (UiScope.() -> Unit)? = null) {
        require(questions.none { it.item.name == item.name })
        val scope = QuestionScope(item, pages.size, shortcuts, templates, overrides)
        scope.custom = content != null
        questions.add(scope)
        if (item.required) requiredItems.add(pages.size)
        if (item.disabled) disabledItems.add(pages.size)
        if (scope.skipped) skippedItems.add(pages.size)
        errors.add(item.error)
        validators.add { item.validate() && (!item.required || content != null || scope.answered) }
        pages.add { questionBody(scope, title, description, content) }
    }
}

private fun <C : shadcn.Carousel> UiComponentNode<C>.pages(spec: PagesScope, index: KMutableProperty0<Int>?,
    initial: Int, onUpdate: ((Int) -> Unit)?): UiComponentNode<C> {
    require(spec.pages.isNotEmpty())
    Configure { it.Count = spec.pages.size }
    for (i in spec.pages.indices) slot("page-$i", spec.pages[i])
    return model(index, initial, onUpdate, { c, value -> c.Index = value },
        { c, send -> c.IndexChanged = { send(it) } })
}

typealias SlideAlign = shadcn.SlideAlign
data class CarouselOptions(val startIndex: Int = 0, val loop: Boolean = false, val watchDrag: Boolean = true,
    val dragThreshold: Float = 48f, val slidesToScroll: Int = 1, val axis: Orientation = Orientation.Horizontal,
    val slidesInView: Int = 1, val align: SlideAlign = SlideAlign.Center, val containScroll: Boolean = true,
    val dragFree: Boolean = false, val skipSnaps: Boolean = false, val rtl: Boolean = false,
    val active: Boolean = true, val watchFocus: Boolean = true, val duration: Float = 25f)

fun UiScope.Carousel(index: KMutableProperty0<Int>? = null, defaultIndex: Int = 0, loop: Boolean = false,
                     items: List<String> = emptyList(), renderItem: (UiScope.(String, Int) -> Unit)? = null,
                     orientation: Orientation = Orientation.Horizontal, controls: Boolean = true, previousLabel: String? = null,
                     nextLabel: String? = null, onInitApi: ((shadcn.Carousel) -> Unit)? = null,
                     opts: CarouselOptions? = null, onUpdateIndex: ((Int) -> Unit)? = null, body: PagesScope.() -> Unit = {}) =
    component(shadcn.Carousel()).Configure {
        it.Loop = opts?.loop ?: loop
        it.Vertical = (opts?.axis ?: orientation) == Orientation.Vertical
        if (opts != null) {
            require(opts.slidesToScroll > 0 && opts.dragThreshold >= 0)
            it.SlidesToScroll = opts.slidesToScroll
            it.DragThreshold = opts.dragThreshold
            it.WatchDrag = opts.watchDrag
            it.SlidesInView = opts.slidesInView
            it.Align = opts.align
            it.ContainScroll = opts.containScroll
            it.DragFree = opts.dragFree
            it.SkipSnaps = opts.skipSnaps
            it.RightToLeft = opts.rtl
            it.Active = opts.active
            it.WatchFocus = opts.watchFocus
            it.Duration = opts.duration
        }
        it.Controls = controls
        it.PreviousLabel = previousLabel
        it.NextLabel = nextLabel
        if (onInitApi != null) it.InitApi = { api -> onInitApi(api) }
    }
        .pages(PagesScope().apply(body).also { spec ->
            if (spec.pages.isEmpty()) items.forEachIndexed { i, item ->
                spec.CarouselItem { if (renderItem != null) renderItem(item, i) else Text(item) }
            }
        }, index, opts?.startIndex ?: defaultIndex, onUpdateIndex)

fun UiScope.Questionnaire(index: KMutableProperty0<Int>? = null, onInvalid: ((Int) -> Unit)? = null,
                          defaultItem: Int = 0, noValidate: Boolean = false, showProgress: Boolean = true, shortcuts: Boolean = false,
                          previousLabel: String? = null, nextLabel: String? = null, skipLabel: String? = null, submitLabel: String? = null,
                          onReset: (() -> Unit)? = null, onUpdateItem: ((Int) -> Unit)? = null, onSkipped: ((Int, Boolean) -> Unit)? = null,
                          letterShortcuts: Boolean = false, onStatus: ((Int, Boolean) -> Unit)? = null,
                          items: List<QuestionItem> = emptyList(), slots: QuestionSlots = QuestionSlots(),
                          shortcutMode: QuestionShortcuts = if (letterShortcuts) QuestionShortcuts.Letters else
                              if (shortcuts) QuestionShortcuts.Numbers else QuestionShortcuts.None,
                          onAnswers: ((List<QuestionAnswer>) -> Unit)? = null,
                          onSubmit: () -> Unit, body: PagesScope.() -> Unit = {}) =
    component(shadcn.Questionnaire()).also { node ->
        val spec = PagesScope()
        spec.templates = slots
        spec.shortcuts = shortcutMode
        spec.body()
        if (spec.pages.isEmpty()) for (item in items) spec.declare(item)
        require(spec.validators.size == spec.pages.size) { "Use QuestionnaireItem for each step" }
        node.Configure { form ->
            form.RequiredItems = spec.requiredItems.toIntArray()
            form.DisabledItems = spec.disabledItems.toIntArray()
            form.DefaultSkipped = spec.skippedItems.toIntArray()
            form.Errors = spec.errors.toTypedArray()
            form.NoValidate = noValidate
            form.ShowProgress = showProgress
            form.Shortcuts = shortcutMode == QuestionShortcuts.Numbers
            form.LetterShortcuts = shortcutMode == QuestionShortcuts.Letters
            form.InvalidItems = spec.questions.indices.filter { spec.questions[it].item.invalid }.toIntArray()
            form.PreviousLabel = previousLabel
            form.NextLabel = nextLabel
            form.SkipLabel = skipLabel
            form.SubmitLabel = submitLabel
            form.OnReset = { spec.questions.forEach { it.reset() }; onReset?.invoke() }
            form.SkippedChanged = { i, v -> spec.questions[i].setSkip(v); onSkipped?.invoke(i, v) }
            if (onStatus != null) form.StatusChanged = { i, v -> onStatus(i, v) }
            if (spec.questions.any { it.custom }) form.AnswerChanged = { i, answered ->
                val q = spec.questions[i]
                if (q.custom) {
                    q.customAnswered = answered
                    q.observeStatus()
                }
            }
            form.Validate = { i -> spec.validators[i]() }
            form.OnSubmit = { onAnswers?.invoke(spec.questions.map { it.answer }); onSubmit() }
            if (onInvalid != null) form.OnInvalid = { i -> onInvalid(i) }
        }.pages(spec, index, defaultItem, onUpdateItem)
        node.Bind { c ->
            for (question in spec.questions) {
                c.SetSkipped(question.index, question.skipped)
                question.observeStatus()
            }
        }
        if (slots.renderError != null || spec.questions.any { it.overrides.renderError != null }) {
            node.scopedSlot("error", { it.Index }) { i ->
                val q = spec.questions[i]
                val draw = q.overrides.renderError ?: slots.renderError
                if (draw == null) Text(q.item.error) else draw(q)
            }
        }
    }
