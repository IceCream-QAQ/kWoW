package shadcn.kwow

import wowui.kotlin.UiScope
import wowui.kotlin.view
import wowui.kotlin.children
import wowui.kotlin.slot
import kotlin.reflect.KMutableProperty0

typealias TypographyVariant = shadcn.TypographyVariant
typealias ScrollPosition = shadcn.ScrollPosition
typealias PartAttributes = shadcn.PartAttributes
fun part(configure: PartAttributes.() -> Unit) = PartAttributes().apply(configure)
typealias ScrollOrigin = shadcn.ScrollOrigin
typealias ScrollbarMode = shadcn.ScrollbarMode
typealias MediaVariant = shadcn.MediaVariant
enum class PanelUnit { Percent, Pixels }
interface PanelStorage {
    fun restore(id: String): List<Float>?
    fun save(id: String, layout: List<Float>)
}
enum class MessageAlign { Start, End }
enum class MarkerVariant { Default, Separator, Border }
enum class LineVariant { Default, Added, Removed, Highlighted }
data class CodeToken(val text: String, val color: wowui.kotlin.Color? = null, val bold: Boolean = false,
                     val style: (WowUI.Controls.InlineStyleBuilder.() -> Unit)? = null,
                     val htmlStyle: Map<String, String> = emptyMap())
data class CodeLine(val tokens: List<CodeToken>, val variant: LineVariant = LineVariant.Default) {
    val text get() = tokens.joinToString("") { it.text }
}
data class LineScope(val line: CodeLine, val index: Int, val number: Int)

fun UiScope.ConfigProvider(locale: String = "zh-CN", translations: Map<String,Any?> = emptyMap(),
                          translate: ((String) -> String?)? = null, body: UiScope.() -> Unit) =
    component(shadcn.ConfigProvider()).Configure {
        it.Locale = locale
        for ((key, value) in translations) {
            if (value is String) it.SetTranslation(key, value)
            else if (value is Map<*, *>) {
                for ((name, text) in value) if (name is String && text is String) it.SetTranslation(key + "." + name, text)
            }
        }
        if (translate != null) it.Translate = { key -> translate(key) }
    }.children(body)

fun UiScope.AspectRatio(ratio: Float = 16f / 9f, body: UiScope.() -> Unit) =
    component(shadcn.AspectRatio()).Configure { it.Ratio = ratio }.children(body)

fun UiScope.ButtonGroup(orientation: Orientation = Orientation.Horizontal, separated: Boolean = false,
                        renderSeparator: (UiScope.(Int) -> Unit)? = null,
                        body: UiScope.() -> Unit) =
    component(shadcn.ButtonGroup()).Configure {
        it.Vertical = orientation == Orientation.Vertical
        it.Separated = separated || renderSeparator != null
        if (renderSeparator != null) it.RenderSeparator = { index -> view { renderSeparator(index) } }
    }.children(body)

fun UiScope.ScrollArea(height: Int = 180, horizontal: Boolean = false, gap: Int = 8, vertical: Boolean = true,
                       type: ScrollbarMode = ScrollbarMode.Hover, scrollHideDelay: Int = 600, body: UiScope.() -> Unit) =
    component(shadcn.ScrollArea()).Configure {
        it.Height = height.toFloat()
        it.Type = type
        it.ScrollHideDelay = scrollHideDelay
        it.Horizontal = horizontal
        it.Vertical = vertical
        it.Gap = gap.toFloat()
    }.children(body)

fun UiScope.MessageScroller(height: Int = 180, autoScroll: Boolean = true, scrollPosition: KMutableProperty0<Float>? = null,
    defaultScrollPosition: Float? = null, scrollEdgeThreshold: Float = 1f, scrollMargin: Float = 0f,
    preserveScrollOnPrepend: Boolean = false, showScrollButton: Boolean = false,
    scrollPreviousItemPeek: Float = 0f, initialPosition: ScrollOrigin? = null,
    viewportProps: (WowUI.Controls.InlineStyleBuilder.() -> Unit)? = null,
    contentProps: (WowUI.Controls.InlineStyleBuilder.() -> Unit)? = null,
    onVisibilityChange: ((String?, List<String>) -> Unit)? = null,
    onUpdateScrollPosition: ((Float) -> Unit)? = null, viewportAttributes: PartAttributes? = null,
    contentAttributes: PartAttributes? = null, spacerAttributes: PartAttributes? = null, body: UiScope.() -> Unit) =
    component(shadcn.MessageScroller()).Configure {
        it.Height = height.toFloat()
        it.AutoScroll = autoScroll
        it.ScrollPosition = defaultScrollPosition
        it.EdgeThreshold = scrollEdgeThreshold
        it.ScrollMargin = scrollMargin
        it.ScrollPreviousItemPeek = scrollPreviousItemPeek
        it.InitialPosition = initialPosition
        it.ViewportAttributes = viewportAttributes
        it.ContentAttributes = contentAttributes
        it.SpacerAttributes = spacerAttributes
        if (viewportProps != null) it.ViewportStyle = { style -> style.viewportProps() }
        if (contentProps != null) it.ContentStyle = { style -> style.contentProps() }
        if (onVisibilityChange != null) it.VisibilityChanged = { id, ids -> onVisibilityChange(id, ids.toList()) }
        it.PreserveScrollOnPrepend = preserveScrollOnPrepend
        it.ShowScrollButton = showScrollButton
        it.ScrollPositionChanged = { y -> scrollPosition?.set(y); onUpdateScrollPosition?.invoke(y) }
    }.children(body).also { node -> if (scrollPosition != null) node.Bind { it.ScrollPosition = scrollPosition.get() } }

fun UiScope.Watermark(text: String, visible: Boolean = true, fullscreen: Boolean = false, rotate: Float = -24f,
                      tileWidth: Int = 0, tileHeight: Int = 0, body: UiScope.() -> Unit) =
    component(shadcn.Watermark()).Configure {
        it.Text = text
        it.Visible = visible
        it.Fullscreen = fullscreen
        it.Rotate = rotate
        it.TileWidth = tileWidth
        it.TileHeight = tileHeight
    }.children(body)

fun UiScope.ResizablePanelGroup(size: KMutableProperty0<Float>? = null, defaultSize: Float = 50f,
                                minSize: Float = 10f, maxSize: Float = 90f,
                                direction: Orientation = Orientation.Horizontal,
                                keyboardResizeBy: Float = 5f, withHandle: Boolean = false, collapsible: Boolean = false,
                                collapsed: KMutableProperty0<Boolean>? = null, defaultCollapsed: Boolean = false,
                                collapsedSize: Float = 0f, onDragging: ((Boolean) -> Unit)? = null,
                                onLayout: ((List<Float>) -> Unit)? = null, onResize: ((Float, Float) -> Unit)? = null,
                                onUpdateCollapsed: ((Boolean) -> Unit)? = null,
                                onUpdateSize: ((Float) -> Unit)? = null,
                                layout: KMutableProperty0<List<Float>>? = null, defaultLayout: List<Float>? = null,
                                autoSaveId: String? = null, storage: PanelStorage? = null, sizeUnit: PanelUnit = PanelUnit.Percent,
                                firstOrder: Int = 0, secondOrder: Int = 1, tabIndex: Int = 0, hitAreaMargins: Float = 0f,
                                handleProps: (WowUI.Controls.InlineStyleBuilder.() -> Unit)? = null,
                                onCollapse: (() -> Unit)? = null, onExpand: (() -> Unit)? = null,
                                onUpdateLayout: ((List<Float>) -> Unit)? = null, renderHandle: (UiScope.(List<Float>) -> Unit)? = null,
                                first: UiScope.() -> Unit, second: UiScope.() -> Unit) =
    component(shadcn.ResizablePanelGroup()).Configure {
        it.Vertical = direction == Orientation.Vertical
        it.Pixels = sizeUnit == PanelUnit.Pixels
        it.ReverseOrder = firstOrder > secondOrder
        it.HandleTabIndex = tabIndex
        it.HitAreaMargin = hitAreaMargins
        it.AutoSaveId = autoSaveId
        if (handleProps != null) it.HandleStyle = { style -> style.handleProps() }
        it.MinSize = minSize
        it.MaxSize = maxSize
        it.KeyboardResizeBy = keyboardResizeBy
        it.Collapsible = collapsible
        it.CollapsedSize = collapsedSize
        it.WithHandle = withHandle
        it.LayoutChanged = { sizes ->
            val next = sizes.toList()
            layout?.set(next)
            onLayout?.invoke(next)
            onUpdateLayout?.invoke(next)
            if (storage != null && autoSaveId != null) storage.save(autoSaveId, next)
        }
        if (onResize != null) it.ResizeChanged = { next, old -> onResize(next, old) }
        if (onDragging != null) it.Dragging = { active -> onDragging(active) }
    }.model(collapsed, defaultCollapsed, { next ->
        if (next) onCollapse?.invoke() else onExpand?.invoke()
        onUpdateCollapsed?.invoke(next)
    }, { c, v -> c.Collapsed = v },
        { c, send -> c.CollapsedChanged = { send(it) } }).model(size, defaultSize, onUpdateSize, { c, v -> c.Size = v },
        { c, send -> c.SizeChanged = { send(it) } }).slot("first", first).slot("second", second).also { node ->
            if (layout != null) node.Bind { control ->
                val pair = layout.get()
                require(pair.size == 2)
                if (!control.Collapsed) control.Size = pair.first()
            }
            else if (size == null) node.Configure { control ->
                val saved = if (autoSaveId != null) storage?.restore(autoSaveId) else null
                val initial = saved ?: defaultLayout
                if (initial != null) { require(initial.size == 2); control.Size = initial.first() }
            }
            if (renderHandle != null) node.scopedSlot("handle", { it.Layout.toList() }, renderHandle)
        }

fun UiScope.Typography(text: String = "", variant: TypographyVariant = TypographyVariant.P,
                       body: UiScope.() -> Unit = {}) =
    component(shadcn.Typography()).Configure { it.Text = text; it.Variant = variant }.children(body)

fun UiScope.Avatar(fallback: String = "", src: String? = null, size: Int = 32, alt: String? = null,
                   delayMs: Int = 0, imageProps: (shadcn.Avatar.() -> Unit)? = null, onLoadingStatusChange: ((String) -> Unit)? = null) =
    component(shadcn.Avatar()).Configure {
        it.Fallback = fallback
        it.Src = src
        it.Alt = alt
        it.DelayMs = delayMs
        if (imageProps != null) it.imageProps()
        if (onLoadingStatusChange != null) it.LoadingStatusChange = { state -> onLoadingStatusChange(state) }
        it.Size = size.toFloat()
    }

fun UiScope.Skeleton(height: Int = 20, circle: Boolean = false, animate: Boolean = true) =
    component(shadcn.Skeleton()).Configure {
        it.Height = height.toFloat()
        it.Circle = circle
        it.Animate = animate
    }

fun UiScope.Spinner(label: String = "", size: Int = 18) =
    component(shadcn.Spinner()).Configure { it.Label = label; it.Size = size.toFloat() }

fun UiScope.CodeBlock(lines: List<CodeLine>, title: String = "", lineNumbers: Boolean = false,
    startLine: Int = 1, wrap: Boolean = false, copyButton: Boolean = false, variant: Variant = Variant.Default,
    renderLine: (UiScope.(LineScope) -> Unit)? = null, renderToken: (UiScope.(CodeToken, Int, Int) -> Unit)? = null,
    onCopy: (() -> Unit)? = null) =
    CodeBlock("", title, lineNumbers, lines.map { it.text }, startLine, wrap, copyButton = copyButton,
        variant = variant, onCopy = onCopy).Configure { block ->
            block.LineVariants = lines.map { it.variant.name.lowercase() }.toTypedArray()
        }.also { node ->
            lines.forEachIndexed { i, line ->
                node.slot("line-$i") {
                    if (renderLine != null) renderLine(LineScope(line, i, startLine + i))
                    else HStack(0) {
                        if (lineNumbers) Text((startLine + i).toString().padStart(3) + "    ")
                        line.tokens.forEachIndexed { j, token ->
                            if (renderToken != null) renderToken(token, j, i) else CodeBlockToken(token)
                        }
                    }
                }
            }
        }

fun UiScope.CodeBlock(code: String = "", title: String = "", lineNumbers: Boolean = false,
    lines: List<String>? = null, startLine: Int = 1, wrap: Boolean = false, header: String? = null,
    actions: String? = null, footer: String? = null, copyButton: Boolean = false, muted: Boolean = false,
    size: Size = Size.Default, variant: Variant = Variant.Default, renderLine: (UiScope.(String, Int) -> Unit)? = null, onCopy: (() -> Unit)? = null) =
    component(shadcn.CodeBlock()).Configure {
        it.Code = code
        it.Destructive = variant == Variant.Destructive
        it.Title = title
        it.LineNumbers = lineNumbers
        it.Lines = (lines ?: if (renderLine != null) code.split('\n') else null)?.toTypedArray()
        it.StartLine = startLine
        it.Wrap = wrap
        it.Header = header
        it.Footer = footer
        it.Actions = actions
        it.CopyButton = copyButton || onCopy != null
        it.Size = size
        it.Muted = muted
        if (onCopy != null) it.OnCopy = { onCopy() }
    }.also { node ->
        if (renderLine != null) (lines ?: code.split('\n')).forEachIndexed { i, line ->
            node.slot("line-$i") { renderLine(line, startLine + i) }
        }
    }

fun UiScope.Empty(title: String? = null, description: String? = null, icon: String? = null,
                  action: String? = null, iconMedia: Boolean = false,
                  mediaVariant: MediaVariant = if (iconMedia) MediaVariant.Icon else MediaVariant.Default,
                  body: UiScope.() -> Unit = {}) =
    component(shadcn.Empty()).Configure {
        it.Title = title
        it.Description = description
        it.Media = icon
        it.Actions = action
        it.MediaVariant = mediaVariant
    }.children(body)

fun UiScope.Item(title: String? = null, description: String? = null, media: String? = null,
                 actions: String? = null, outline: Boolean = false, header: String? = null, content: String? = null,
                 footer: String? = null, size: Size = Size.Default, muted: Boolean = false,
                 iconMedia: Boolean = false,
                  mediaVariant: MediaVariant = if (iconMedia) MediaVariant.Icon else MediaVariant.Default,
                  variant: Variant = Variant.Default, body: UiScope.() -> Unit = {}) =
    component(shadcn.Item()).Configure {
        it.Title = title
        it.Description = description
        it.Media = media
        it.Actions = actions
        it.MediaVariant = mediaVariant
        it.Header = header
        it.Content = content
        it.Footer = footer
        it.Size = size
        it.Muted = muted || variant == Variant.Muted
        it.Outline = outline || variant == Variant.Outline
    }.children(body)

fun UiScope.Attachment(title: String, description: String? = null, state: String? = null,
                       previewable: Boolean = true, media: String? = null, actions: String? = null,
                       orientation: Orientation = Orientation.Horizontal, size: Size = Size.Default,
                       iconMedia: Boolean = false,
                  mediaVariant: MediaVariant = if (iconMedia) MediaVariant.Icon else MediaVariant.Default,
                  previewProps: (shadcn.Attachment.() -> Unit)? = null, onPreview: (() -> Unit)? = null) =
    component(shadcn.Attachment()).Configure {
        it.Title = title
        it.Description = description
        it.State = state
        it.Media = media
        it.Actions = actions
        it.Size = size
        it.MediaVariant = mediaVariant
        it.Vertical = orientation == Orientation.Vertical
        it.Outline = true
        it.Previewable = previewable && onPreview != null
        if (previewProps != null) it.previewProps()
        if (onPreview != null) it.OnPreview = { onPreview() }
    }

fun UiScope.Field(label: String, description: String? = null, error: String? = null, required: Boolean = false,
                  controlId: String? = null, errors: List<String> = emptyList(), labelWidth: Int = 0,
                  validateOnBlur: Boolean = false, validateOnInput: Boolean = false, validateOnMount: Boolean = false,
                  orientation: Orientation = Orientation.Vertical, validate: (() -> String?)? = null,
                  body: UiScope.() -> Unit) =
    component(shadcn.Field()).Configure {
        it.Label = label
        it.Description = description
        it.Required = required
        it.Error = error
        it.ControlId = controlId
        it.Errors = errors.toTypedArray()
        it.LabelWidth = labelWidth
        it.ValidateOnBlur = validateOnBlur
        it.ValidateOnInput = validateOnInput
        it.ValidateOnMount = validateOnMount
        it.Horizontal = orientation == Orientation.Horizontal
        if (validate != null) it.Validator = { validate() }
    }.children(body)

fun UiScope.Form(submitLabel: String? = null, validate: (() -> Boolean)? = null,
                 initialErrors: Map<String,String> = emptyMap(), initialTouched: Set<String> = emptySet(),
                 keepValues: Boolean = true, validateOnMount: Boolean = false, onReset: (() -> Unit)? = null,
                 onInvalid: (() -> Unit)? = null, onSubmit: () -> Unit, body: UiScope.() -> Unit) =
    component(shadcn.Form()).Configure {
        it.SubmitLabel = submitLabel
        it.InitialError = { key -> initialErrors[key] }
        it.InitiallyTouched = { key -> key in initialTouched }
        it.KeepValues = keepValues
        it.ValidateOnMount = validateOnMount
        if (onReset != null) it.OnReset = { onReset() }
        if (validate != null) it.Validate = { validate() }
        if (onInvalid != null) it.OnInvalid = { onInvalid() }
        it.OnSubmit = { onSubmit() }
    }.children(body)

fun UiScope.Message(header: String? = null, content: String? = null, avatar: String? = null,
                    time: String? = null, end: Boolean = false, footer: String? = null, align: MessageAlign = if (end) MessageAlign.End else MessageAlign.Start,
                    body: UiScope.() -> Unit = {}) =
    component(shadcn.Message()).Configure {
        it.Header = header
        it.Content = content
        it.Avatar = avatar
        it.Time = time
        it.Footer = footer
        it.End = align == MessageAlign.End
    }.children(body)

fun UiScope.Bubble(content: String? = null, end: Boolean = false, muted: Boolean = false,
                   variant: Variant = Variant.Default, reactions: String? = null,
                   reactionsSide: Side = Side.Bottom, reactionsEnd: Boolean = false, reactionsAlign: MessageAlign = if (reactionsEnd) MessageAlign.End else MessageAlign.Start,
                   body: UiScope.() -> Unit = {}) =
    component(shadcn.Bubble()).Configure {
        it.Content = content
        it.Variant = variant
        it.Reactions = reactions
        it.ReactionsSide = reactionsSide
        it.ReactionsEnd = reactionsAlign == MessageAlign.End
        it.End = end
        it.Muted = muted
    }.children(body)

fun UiScope.Marker(text: String = "", icon: String? = null, separator: Boolean = false, variant: MarkerVariant = if (separator) MarkerVariant.Separator else MarkerVariant.Default,
                   body: UiScope.() -> Unit = {}) =
    component(shadcn.Marker()).Configure { it.Text = text; it.Icon = icon; it.Separator = variant == MarkerVariant.Separator; it.Bordered = variant == MarkerVariant.Border }.children(body)

fun UiScope.ChartContainer(labels: List<String> = emptyList(), values: List<Float> = emptyList(), height: Int = 132,
                           legend: Boolean = true, series: String? = null, showValues: Boolean = true,
                           color: wowui.kotlin.Color? = null, cursor: Boolean = true, onHighlight: ((Int) -> Unit)? = null,
                           crosshair: (shadcn.ChartCrosshair.() -> Unit)? = null,
                           tooltip: (shadcn.ChartTooltip.() -> Unit)? = null, onSelect: ((Int) -> Unit)? = null) =
    component(shadcn.ChartContainer()).Configure {
        it.Labels = labels.toTypedArray()
        it.Values = values.toFloatArray()
        it.Height = height.toFloat()
        it.Legend = legend
        it.Series = series
        it.SeriesColor = color?.native
        it.Cursor = cursor
        if (crosshair != null) it.Crosshair = shadcn.ChartCrosshair().apply(crosshair)
        if (tooltip != null) it.Tooltip = shadcn.ChartTooltip().apply(tooltip)
        it.ShowValues = showValues
        if (onHighlight != null) it.HighlightChanged = { i -> onHighlight(i) }
        if (onSelect != null) it.OnSelect = { i -> onSelect(i) }
    }
