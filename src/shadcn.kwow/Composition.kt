package shadcn.kwow

import WowUI.Lucide.Icons.LucideArrowDown
import WowUI.Lucide.Icons.LucideDot
import WowUI.Lucide.Icons.LucidePanelLeft
import wowui.kotlin.*
import kotlin.reflect.KMutableProperty0

// Declaration-only helpers stay in the DSL. Each group keeps its own native implementation.
fun UiScope.AttachmentGroup(gap: Int = 8, content: UiScope.() -> Unit) = VStack(gap, content)
fun UiScope.ItemGroup(gap: Int = 8, content: UiScope.() -> Unit) = VStack(gap, content)

fun UiScope.FieldSet(legend: String, actions: (UiScope.() -> Unit)? = null,
                     legendVariant: TypographyVariant = TypographyVariant.Large, labelWidth: Int = 0,
                     orientation: Orientation? = null, responsive: Boolean = orientation == null && labelWidth > 0,
                     renderLegend: (UiScope.() -> Unit)? = null, content: UiScope.() -> Unit) =
    component(shadcn.Field.CreateSet(orientation == Orientation.Horizontal, labelWidth, responsive)).children {
        HStack {
            if (renderLegend != null) renderLegend() else Typography(legend, legendVariant)
            Spacer()
            if (actions != null) actions()
        }
        content()
    }

fun UiScope.FormField(name: String, label: String = name, description: String? = null, error: String? = null,
                      required: Boolean = false, controlId: String = name, standalone: Boolean = false,
                      validateOnMount: Boolean = false, validateOnInput: Boolean = false, validateOnBlur: Boolean = true,
                      bails: Boolean = true, validateOnChange: Boolean = false, rules: (() -> String?)? = null, body: UiScope.() -> Unit) =
    Field(label, description, error, required, controlId, validateOnMount = validateOnMount,
        validateOnInput = validateOnInput, validateOnBlur = validateOnBlur, validate = rules, body = body)
        .Configure { it.Standalone = standalone; it.Name = name; it.Bails = bails; it.ValidateOnChange = validateOnChange }

fun <T> UiScope.FormFieldArray(modelValue: KMutableProperty0<List<T>>, name: String? = null, body: UiScope.(T, Int) -> Unit) =
    Dynamic {
        modelValue.get().forEachIndexed { i, value ->
            if (name == null) body(value, i) else VStack { body(value, i) }.id("$name-$i")
        }
    }

fun <T> UiScope.Form(modelValue: KMutableProperty0<T>, initialValues: T, submitLabel: String? = null,
                     validateOnMount: Boolean = false, validationSchema: (T) -> Boolean = { true },
                     onInvalidSubmit: ((T) -> Unit)? = null, onSubmit: (T) -> Unit, body: UiScope.() -> Unit) =
    Form(submitLabel, validate = { validationSchema(modelValue.get()) }, validateOnMount = validateOnMount,
        onReset = { modelValue.set(initialValues) }, onInvalid = { onInvalidSubmit?.invoke(modelValue.get()) },
        onSubmit = { onSubmit(modelValue.get()) }, body = body)

fun UiScope.QuestionnaireChoice(checked: KMutableProperty0<Boolean>? = null, label: String, description: String? = null,
                       disabled: Boolean = false, defaultChecked: Boolean = false, value: String? = null,
                       content: (UiScope.(Boolean) -> Unit)? = null,
                       renderLabel: (UiScope.() -> Unit)? = null, renderDescription: (UiScope.() -> Unit)? = null,
                       onUpdateChecked: ((Boolean) -> Unit)? = null, onChange: ((Boolean) -> Unit)? = null) =
    FormValue(defaultChecked, checked, onUpdateChecked).let { state ->
    Checkbox(state::value, label, defaultValue = defaultChecked, disabled = disabled, value = value, onUpdateModelValue = {
        onChange?.invoke(it)
    }) {
        if (content != null) Dynamic { content(state.value) }
        else VStack(2) {
            if (renderLabel != null) renderLabel() else Label(label)
            if (renderDescription != null) renderDescription() else if (description != null) Label(description, muted = true)
        }
    }.style { Height(if (description != null || renderDescription != null) 48f else 32f) }
    }

fun UiScope.QuestionnaireInput(modelValue: KMutableProperty0<String>? = null, defaultValue: String = "",
                               placeholder: String = "", disabled: Boolean = false, password: Boolean = false,
                               type: InputType = if (password) InputType.Password else InputType.Text,
                               onUpdateModelValue: ((String) -> Unit)? = null) =
    Input(modelValue, placeholder, defaultValue, disabled, password = password, type = type, onUpdateModelValue = onUpdateModelValue)
        .style { Height(44f).Padding(0f, 16f).FontSize(16f) }

enum class ScrollBehavior { Auto, Instant, Smooth }

fun UiScope.MessageScrollerItem(messageId: String, scrollAnchor: Boolean = false, body: UiScope.() -> Unit) =
    VStack(content = body).id(messageId).classes(if (scrollAnchor) "shad-message shad-message-anchor" else "shad-message")

fun UiScope.MessageScrollerButton(scroller: () -> shadcn.MessageScroller, label: String? = null,
                                  variant: Variant = Variant.Outline, size: Size = Size.IconSm,
                                  direction: MessageAlign = MessageAlign.End, behavior: ScrollBehavior = ScrollBehavior.Auto,
                                  content: (UiScope.() -> Unit)? = null) =
    Button(label ?: if (direction == MessageAlign.End) "滚动到底部" else "滚动到顶部", variant, size,
        onClick = { scroller().ScrollToEdge(direction == MessageAlign.End, behavior == ScrollBehavior.Smooth) }) {
        when {
            content != null -> content()
            label != null -> Text(label)
            direction == MessageAlign.Start -> component(WowUI.Lucide.Icons.LucideArrowUp()).Configure { it.Size = 16f }
            else -> component(LucideArrowDown()).Configure { it.Size = 16f }
        }
    }

fun UiScope.LoadingMask(loading: () -> Boolean, text: String = "", renderText: (UiScope.() -> Unit)? = null,
                        body: UiScope.() -> Unit) =
    ZStack {
        VStack(content = body).disabled(loading)
        VStack {
            If(loading) {
                val spinner = Spinner(text)
                if (renderText != null) spinner.slot("text", renderText)
            }
        }.centered()
    }

fun UiScope.SidebarGroup(label: String = "", renderLabel: (UiScope.() -> Unit)? = null, action: (UiScope.() -> Unit)? = null, body: UiScope.() -> Unit) =
    VStack(6) {
        HStack { if (renderLabel != null) renderLabel() else Label(label, muted = true); Spacer(); if (action != null) action() }
        body()
    }

fun UiScope.SidebarInset(content: UiScope.() -> Unit) = VStack(content = content).expanded()
fun UiScope.SidebarTrigger(open: KMutableProperty0<Boolean>, label: String? = null,
                           type: ButtonType = ButtonType.Button, value: String? = null) =
    Button(label ?: "切换侧栏", Variant.Ghost, Size.IconSm, onClick = { open.set(!open.get()) }) {
        if (label == null) component(LucidePanelLeft()).Configure { it.Size = 16f } else Text(label)
    }.Configure { it.Type = type; it.Value = value }

private class SidebarState(initial: Boolean) { var open by state(initial) }
fun UiScope.SidebarProvider(defaultOpen: Boolean = true, sidebar: UiScope.() -> Unit,
                            main: UiScope.(KMutableProperty0<Boolean>) -> Unit) {
    val settings = SidebarState(defaultOpen)
    SidebarProvider(settings::open, sidebar) { main(settings::open) }
}

fun UiScope.SidebarProvider(open: KMutableProperty0<Boolean>, sidebar: UiScope.() -> Unit, main: UiScope.() -> Unit) =
    HStack { If({ open.get() }, sidebar); SidebarInset(main) }

fun <T : Any> UiScope.CommandDialog(open: KMutableProperty0<Boolean>? = null, title: String, description: String? = null,
    trigger: String = "", options: List<Option<T>>, modelValue: KMutableProperty0<T>? = null,
    search: KMutableProperty0<String>? = null, placeholder: String? = null, modal: Boolean = true,
    orientation: Orientation = Orientation.Vertical, selectionBehavior: SelectionBehavior = SelectionBehavior.Toggle,
    by: ((T, T) -> Boolean)? = null, keepFocusOnValueChange: Boolean = true,
    onEntryFocus: (() -> Unit)? = null, onLeave: (() -> Unit)? = null, onInvalid: ((T) -> Unit)? = null,
    renderEmpty: (UiScope.() -> Unit)? = null,
    defaultOpen: Boolean = false, unmountOnHide: Boolean = true, defaultSearch: String = "",
    ariaLabel: String? = null, autoFocus: Boolean = true, disabled: Boolean = false, highlightOnHover: Boolean = true,
    loop: Boolean = true, renderOption: (UiScope.(Option<T>) -> Unit)? = null, onHighlight: ((T) -> Unit)? = null,
    onUpdateOpen: ((Boolean) -> Unit)? = null, onUpdateSearch: ((String) -> Unit)? = null,
    defaultValue: T? = null, onSelect: ((T) -> Unit)? = null) =
    shadcn.Dialog().let { dialog ->
        component(dialog).Configure {
            it.Title = title
            it.Description = description
            it.Modal = modal
            it.Trigger = trigger
            it.Height = 300f
            it.AriaLabel = ariaLabel
            it.Disabled = disabled
            it.AutoFocusFirst = autoFocus
            it.UnmountOnHide = unmountOnHide
        }.openState(open, defaultOpen, onUpdateOpen).children {
            Command(options = options, modelValue = modelValue, defaultValue = defaultValue, search = search,
                searchPlaceholder = placeholder, disabled = disabled, loop = loop, highlightOnHover = highlightOnHover,
                defaultSearch = defaultSearch, orientation = orientation, selectionBehavior = selectionBehavior,
                by = by, keepFocusOnValueChange = keepFocusOnValueChange, renderOption = renderOption, renderEmpty = renderEmpty,
                onInvalid = onInvalid, onHighlight = onHighlight, onEntryFocus = onEntryFocus, onLeave = onLeave,
                onUpdateSearch = onUpdateSearch, onSelect = { key -> dialog.Close(); onSelect?.invoke(key) })
        }
    }

fun <T : Any> UiScope.CommandDialog(open: KMutableProperty0<Boolean>? = null, title: String, description: String? = null,
    trigger: String = "", options: List<Option<T>>, modelValue: KMutableProperty0<List<T>>? = null,
    search: KMutableProperty0<String>? = null, placeholder: String? = null, modal: Boolean = true,
    orientation: Orientation = Orientation.Vertical, selectionBehavior: SelectionBehavior = SelectionBehavior.Toggle,
    by: ((T, T) -> Boolean)? = null, keepFocusOnValueChange: Boolean = true,
    onEntryFocus: (() -> Unit)? = null, onLeave: (() -> Unit)? = null, onInvalid: ((T) -> Unit)? = null,
    renderEmpty: (UiScope.() -> Unit)? = null,
    defaultOpen: Boolean = false, unmountOnHide: Boolean = true, defaultSearch: String = "",
    ariaLabel: String? = null, autoFocus: Boolean = true, disabled: Boolean = false, highlightOnHover: Boolean = true,
    loop: Boolean = true, renderOption: (UiScope.(Option<T>) -> Unit)? = null, onHighlight: ((T) -> Unit)? = null,
    onUpdateOpen: ((Boolean) -> Unit)? = null, onUpdateSearch: ((String) -> Unit)? = null,
    multiple: Boolean, max: Int = Int.MAX_VALUE, defaultValue: List<T> = emptyList(), onSelect: ((List<T>) -> Unit)? = null) =
    shadcn.Dialog().let { dialog ->
        component(dialog).Configure {
            it.Title = title
            it.Description = description
            it.Modal = modal
            it.Trigger = trigger
            it.Height = 300f
            it.AriaLabel = ariaLabel
            it.Disabled = disabled
            it.AutoFocusFirst = autoFocus
            it.UnmountOnHide = unmountOnHide
        }.openState(open, defaultOpen, onUpdateOpen).children {
            Command(options = options, modelValue = modelValue, defaultValue = defaultValue, search = search,
                searchPlaceholder = placeholder, disabled = disabled, loop = loop, highlightOnHover = highlightOnHover,
                defaultSearch = defaultSearch, orientation = orientation, selectionBehavior = selectionBehavior,
                by = by, keepFocusOnValueChange = keepFocusOnValueChange, renderOption = renderOption, renderEmpty = renderEmpty,
                onInvalid = onInvalid, onHighlight = onHighlight, onEntryFocus = onEntryFocus, onLeave = onLeave,
                onUpdateSearch = onUpdateSearch, multiple = multiple, max = max, onUpdateModelValue = onSelect)
        }
    }

fun UiScope.ToastToaster(duration: Int = 3500, disableSwipe: Boolean = false, swipeThreshold: Float = 48f,
                          disableHoverPause: Boolean = false, label: String? = null, limit: Int = 1,
                          swipeDirection: Side = Side.Right, toastManager: ToastManager? = null,
                          body: UiScope.() -> Unit = {}) =
    Toaster(duration, position = Side.Top, visibleToasts = limit, swipeDirections = listOf(swipeDirection),
        containerAriaLabel = label, toastManager = toastManager).children(body).Configure {
        it.Swipe = !disableSwipe
        it.SwipeThreshold = swipeThreshold
        it.PauseOnHover = !disableHoverPause
    }

/** Supply the same service to the parent and to actions that open its dialog. */
class DialogService {
    var open by state(false)
    var title by state("")
    var description by state("")
    fun show(title: String, description: String = "") {
        batch { this.title = title; this.description = description; open = true }
    }
    fun close() { open = false }
}

fun UiScope.DialogProvider(service: DialogService, body: UiScope.() -> Unit) = VStack {
    body()
    Dialog(open = service::open, title = "", description = "").Bind {
        it.Title = service.title
        it.Description = service.description
    }
}

fun UiScope.CodeBlockCopyButton(value: String, copied: KMutableProperty0<Boolean>? = null, defaultCopied: Boolean = false,
                               variant: Variant = Variant.Outline, size: Size = Size.Sm, label: String = "复制",
                               onUpdateCopied: ((Boolean) -> Unit)? = null, type: ButtonType = ButtonType.Button,
                               renderContent: (UiScope.(Boolean) -> Unit)? = null, content: UiScope.() -> Unit = {}) =
    Button(label, variant, size, type = type, value = value).Configure { it.CopyValue = value }
        .also { node ->
            if (renderContent == null) node.children(content)
            else {
                val visible = state(defaultCopied)
                node.Configure { c -> c.ObserveParameters { visible.Value = c.Copied } }
                node.children { Dynamic { renderContent(visible.Value) } }
            }
        }
        .model(copied, defaultCopied, onUpdateCopied, { c, v -> c.Copied = v }, { c, send -> c.CopiedChanged = { send(it) } })

fun UiScope.CodeBlockLine(variant: LineVariant = LineVariant.Default, content: UiScope.() -> Unit) =
    HStack(0, content).also { node ->
        when (variant) {
            LineVariant.Added -> node.background(Color("#16a34a").opacity(0.15f))
            LineVariant.Removed -> node.background(Color("#dc2626").opacity(0.15f))
            LineVariant.Highlighted -> node.background(Color("#2563eb").opacity(0.15f))
            else -> Unit
        }
    }
fun UiScope.CodeBlockToken(token: CodeToken) =
    component(shadcn.Typography()).Configure { text ->
        text.Text = token.text
        val properties = shadcn.TokenStyle()
        for ((key, value) in token.htmlStyle) properties.Set(key, value)
        text.Token = properties
        text.Foreground = token.color?.native
        if (token.bold) text.Customize { it.FontWeight(700) }
        if (token.style != null) text.Customize { it.apply(token.style) }
    }
fun UiScope.CodeBlockToken(text: String, color: Color? = null) =
    Text(text).fontFamily("Menlo, Consolas, monospace").also { if (color != null) it.foregroundColor(color) }

fun UiScope.MessageScrollerProvider(scrollPosition: KMutableProperty0<ScrollPosition>, height: Int = 180,
    autoScroll: Boolean = true, scrollMargin: Float = 0f, scrollEdgeThreshold: Float = 1f,
    scrollPreviousItemPeek: Float = 0f, onVisibilityChange: ((String?, List<String>) -> Unit)? = null,
    onUpdateScrollPosition: ((ScrollPosition) -> Unit)? = null, body: UiScope.() -> Unit) =
    MessageScroller(height = height, autoScroll = autoScroll, scrollMargin = scrollMargin,
        scrollEdgeThreshold = scrollEdgeThreshold, scrollPreviousItemPeek = scrollPreviousItemPeek,
        onVisibilityChange = onVisibilityChange, body = body).Configure { c ->
        c.PositionChanged = { next -> scrollPosition.set(next); onUpdateScrollPosition?.invoke(next) }
    }.Bind { it.Position = scrollPosition.get() }

fun UiScope.MessageScrollerProvider(scrollPosition: KMutableProperty0<Float>? = null, autoScroll: Boolean = true,
    scrollMargin: Float = 0f, scrollEdgeThreshold: Float = 1f, defaultScrollPosition: Float? = null,
    scrollPreviousItemPeek: Float = 0f, initialPosition: ScrollOrigin? = null, onVisibilityChange: ((String?, List<String>) -> Unit)? = null,
    onUpdateScrollPosition: ((Float) -> Unit)? = null, body: UiScope.() -> Unit) =
    MessageScroller(autoScroll = autoScroll, scrollPosition = scrollPosition, scrollMargin = scrollMargin,
        scrollEdgeThreshold = scrollEdgeThreshold, defaultScrollPosition = defaultScrollPosition,
        scrollPreviousItemPeek = scrollPreviousItemPeek, onVisibilityChange = onVisibilityChange, initialPosition = initialPosition,
        onUpdateScrollPosition = onUpdateScrollPosition, body = body)

fun UiScope.ChartTooltipContent(label: String, value: String, hideLabel: Boolean = false,
    hideIndicator: Boolean = false, indicator: String? = null, content: (UiScope.() -> Unit)? = null) =
    HStack(6) {
        if (!hideIndicator) {
            if (indicator == null) component(LucideDot()).Configure { it.Size = 12f; it.StrokeWidth = 12f }
            else Text(indicator)
        }
        if (!hideLabel) Text(label)
        if (content != null) content() else Text(value).fontWeight(600)
    }

fun UiScope.ChartCrosshair(edit: shadcn.ChartCrosshair.() -> Unit) = shadcn.ChartCrosshair().apply(edit)
fun UiScope.ChartTooltip(edit: shadcn.ChartTooltip.() -> Unit) = shadcn.ChartTooltip().apply(edit)
