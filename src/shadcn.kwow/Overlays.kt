package shadcn.kwow

import WowUI.Controls.UiComponentNode
import wowui.kotlin.UiScope
import wowui.kotlin.children
import wowui.kotlin.slot
import kotlin.reflect.KMutableProperty0

typealias Side = shadcn.Side
typealias ToastPlacement = shadcn.ToastPlacement
typealias ToastPriority = shadcn.ToastPriority
typealias ToastManager = shadcn.ToastManager
typealias ToastMessage = shadcn.ToastMessage

data class ToastData(val title: String, val description: String? = null, val variant: Variant = Variant.Default,
                     val duration: Int = 3500, val action: String? = null, val onAction: (() -> Unit)? = null)

internal fun <C : shadcn.Popup> UiComponentNode<C>.openState(
    open: KMutableProperty0<Boolean>?, defaultOpen: Boolean, onUpdateOpen: ((Boolean) -> Unit)?
) = model(open, defaultOpen, onUpdateOpen, { c, v -> c.Open = v }, { c, send -> c.OpenChanged = { send(it) } })

private fun <C : shadcn.Popover> UiComponentNode<C>.popup(
    trigger: String, title: String?, description: String?, open: KMutableProperty0<Boolean>?,
    defaultOpen: Boolean, onUpdateOpen: ((Boolean) -> Unit)?
) = Configure {
    it.Trigger = trigger
    it.Title = title
    it.Description = description
}.openState(open, defaultOpen, onUpdateOpen)

fun UiScope.Dialog(trigger: String = "", title: String? = null, description: String? = null,
                   dismissOnOutside: Boolean = true, dismissOnEscape: Boolean = true, modal: Boolean = true,
                   unmountOnHide: Boolean = true, scrollable: Boolean = true, width: Int = 480, maxWidth: Int = 640,
                   centered: Boolean = true, showCloseButton: Boolean = true, content: String? = null, footer: String? = null,
                   onClosed: (() -> Unit)? = null, open: KMutableProperty0<Boolean>? = null, defaultOpen: Boolean = false,
                   onUpdateOpen: ((Boolean) -> Unit)? = null, contentProps: (shadcn.Dialog.() -> Unit)? = null,
    body: UiScope.() -> Unit = {}) =
    component(shadcn.Dialog()).Configure {
        it.DismissOnOutside = dismissOnOutside
        it.DismissOnEscape = dismissOnEscape
        it.Modal = modal
        it.UnmountOnHide = unmountOnHide
        it.Scrollable = scrollable
        it.Width = width.toFloat()
        it.MaxWidth = maxWidth.toFloat()
        it.Centered = centered
        it.ShowCloseButton = showCloseButton
        it.Content = content
        it.Footer = footer
        if (onClosed != null) it.OnClosed = { _ -> onClosed() }
    }.popup(trigger, title, description, open, defaultOpen, onUpdateOpen).contentProps(contentProps).children(body)

fun UiScope.AlertDialog(trigger: String = "", title: String? = null, description: String? = null,
                        content: String? = null, footer: String? = null, showCancel: Boolean = true, unmountOnHide: Boolean = true,
                        confirmLabel: String? = null, cancelLabel: String? = null,
                        onConfirm: () -> Unit, onCancel: (() -> Unit)? = null,
                        open: KMutableProperty0<Boolean>? = null, defaultOpen: Boolean = false,
                        onUpdateOpen: ((Boolean) -> Unit)? = null, contentProps: (shadcn.AlertDialog.() -> Unit)? = null,
    body: UiScope.() -> Unit = {}) =
    component(shadcn.AlertDialog()).Configure {
        it.Content = content
        it.Footer = footer
        it.ShowCancel = showCancel
        it.UnmountOnHide = unmountOnHide
        it.ConfirmLabel = confirmLabel
        it.CancelLabel = cancelLabel
        it.OnConfirm = { onConfirm() }
        if (onCancel != null) it.OnCancel = { onCancel() }
    }.popup(trigger, title, description, open, defaultOpen, onUpdateOpen).contentProps(contentProps).children(body)

fun UiScope.Drawer(trigger: String = "", title: String? = null, description: String? = null,
                   side: Side = Side.Bottom, snapPoints: List<Any> = emptyList(), snapPoint: KMutableProperty0<Float>? = null,
                   activeSnapLength: KMutableProperty0<String>? = null, defaultSnapLength: String? = null,
                   onUpdateSnapLength: ((String) -> Unit)? = null, defaultSnapPoint: Float = 1f, snapToSequentialPoints: Boolean = false, onUpdateSnapPoint: ((Float) -> Unit)? = null,
                   onOpenComplete: ((Boolean) -> Unit)? = null, modal: Boolean = true, content: String? = null, footer: String? = null,
                   open: KMutableProperty0<Boolean>? = null, defaultOpen: Boolean = false,
                   onUpdateOpen: ((Boolean) -> Unit)? = null, contentProps: (shadcn.Drawer.() -> Unit)? = null,
    body: UiScope.() -> Unit = {}) =
    component(shadcn.Drawer()).Configure {
        it.Side = side
        it.Modal = modal
        it.Content = content
        it.Footer = footer
        require(snapPoint == null || activeSnapLength == null)
        val lengths = mutableListOf<String>()
        val numbers = mutableListOf<Float>()
        for (point in snapPoints) when (point) {
            is String -> if (point.trim().endsWith("px") || point.trim().endsWith("rem")) lengths.add(point.trim())
            is Number -> numbers.add(point.toFloat())
        }
        it.SnapPoints = numbers.toFloatArray()
        it.SnapLengths = lengths.toTypedArray()
        it.ActiveSnapLength = defaultSnapLength
        it.SnapLengthChanged = { key -> activeSnapLength?.set(key); onUpdateSnapLength?.invoke(key) }
        it.SnapToSequentialPoints = snapToSequentialPoints
        if (onOpenComplete != null) it.OpenComplete = { value -> onOpenComplete(value) }
    }.also { node -> if (activeSnapLength != null) node.Bind { it.ActiveSnapLength = activeSnapLength.get() } }
    .model(snapPoint, defaultSnapPoint, onUpdateSnapPoint, { c, v ->
        if (snapPoint != null && c.SnapPoint != v) c.ActiveSnapLength = null
        c.SnapPoint = v
    },
        { c, send -> c.SnapPointChanged = { send(it) } }).popup(trigger, title, description, open, defaultOpen, onUpdateOpen).contentProps(contentProps).children(body)

fun UiScope.Sheet(trigger: String = "", title: String? = null, description: String? = null,
                  side: Side = Side.Right, content: String? = null, footer: String? = null, modal: Boolean = true,
                  unmountOnHide: Boolean = true, open: KMutableProperty0<Boolean>? = null, defaultOpen: Boolean = false,
                  onUpdateOpen: ((Boolean) -> Unit)? = null, contentProps: (shadcn.Sheet.() -> Unit)? = null,
    body: UiScope.() -> Unit = {}) =
    component(shadcn.Sheet()).Configure {
        it.Side = side
        it.Modal = modal
        it.UnmountOnHide = unmountOnHide
        it.Content = content
        it.Footer = footer
    }.popup(trigger, title, description, open, defaultOpen, onUpdateOpen).contentProps(contentProps).children(body)

fun UiScope.Popover(trigger: String = "", title: String? = null, description: String? = null,
                    side: Side = Side.Bottom, content: String? = null, modal: Boolean = false,
                    unmountOnHide: Boolean = true, open: KMutableProperty0<Boolean>? = null, defaultOpen: Boolean = false,
                    onUpdateOpen: ((Boolean) -> Unit)? = null, contentProps: (shadcn.Popover.() -> Unit)? = null,
    body: UiScope.() -> Unit = {}) =
    component(shadcn.Popover()).Configure {
        it.Side = side
        it.Modal = modal
        it.Content = content
        it.UnmountOnHide = unmountOnHide
    }.popup(trigger, title, description, open, defaultOpen, onUpdateOpen).contentProps(contentProps).children(body)

fun UiScope.HoverCard(trigger: String = "", title: String? = null, description: String? = null,
                      openDelay: Int = 0, closeDelay: Int = 140, enableTouch: Boolean = false, content: String? = null,
                      open: KMutableProperty0<Boolean>? = null, defaultOpen: Boolean = false,
                      onUpdateOpen: ((Boolean) -> Unit)? = null, contentProps: (shadcn.HoverCard.() -> Unit)? = null,
    body: UiScope.() -> Unit = {}) =
    component(shadcn.HoverCard()).Configure {
        it.Content = content
        it.OpenDelay = openDelay
        it.CloseDelay = closeDelay
        it.EnableTouch = enableTouch
    }.popup(trigger, title, description, open, defaultOpen, onUpdateOpen).contentProps(contentProps).children(body)

fun UiScope.Tooltip(content: String = "", trigger: String = "", side: Side = Side.Top, delayDuration: Int = 0, closeDelay: Int = 140,
                    disableHoverableContent: Boolean = false, disableClosingTrigger: Boolean = false,
                    ignoreNonKeyboardFocus: Boolean = false, disabled: Boolean = false,
                    open: KMutableProperty0<Boolean>? = null, defaultOpen: Boolean = false, onUpdateOpen: ((Boolean) -> Unit)? = null,
                    contentProps: (shadcn.Tooltip.() -> Unit)? = null) =
    component(shadcn.Tooltip()).Configure {
        it.Trigger = trigger
        it.Content = content
        it.Side = side
        it.OpenDelay = delayDuration
        it.CloseDelay = closeDelay
        it.Disabled = disabled
        it.DisableHoverableContent = disableHoverableContent
        it.DisableClosingTrigger = disableClosingTrigger
        it.IgnoreNonKeyboardFocus = ignoreNonKeyboardFocus
    }.openState(open, defaultOpen, onUpdateOpen).contentProps(contentProps)

fun UiScope.Toast(toast: ToastMessage, body: UiScope.() -> Unit = {}) =
    component(shadcn.Toast()).Configure { it.Message = toast }.children(body)

fun UiScope.Toast(trigger: String = "", title: String? = null, description: String? = null,
                  duration: Int = 3500, variant: Variant = Variant.Default, action: String? = null,
                  onAction: (() -> Unit)? = null, onPause: (() -> Unit)? = null, onResume: (() -> Unit)? = null,
                  onEscapeKeyDown: (() -> Unit)? = null, open: KMutableProperty0<Boolean>? = null, defaultOpen: Boolean = false,
                  onUpdateOpen: ((Boolean) -> Unit)? = null, forceMount: Boolean = false,
                  type: ToastPriority = ToastPriority.Foreground, toast: ToastData? = null,
                  body: UiScope.() -> Unit = {}) =
    component(shadcn.Toast()).Configure {
        it.Duration = (toast?.duration ?: duration).toDouble()
        it.Priority = type
        it.UnmountOnHide = !forceMount
        it.Variant = toast?.variant ?: variant
        it.ActionLabel = toast?.action ?: action
        val handler = toast?.onAction ?: onAction
        if (handler != null) it.OnAction = { handler() }
        if (onPause != null) it.OnPause = { onPause() }
        if (onResume != null) it.OnResume = { onResume() }
        if (onEscapeKeyDown != null) it.EscapeKeyDown = { onEscapeKeyDown() }
    }.popup(trigger, toast?.title ?: title, toast?.description ?: description, open, defaultOpen, onUpdateOpen).children(body)

fun UiScope.Toaster(duration: Int = 3500, position: Side = Side.Bottom, richColors: Boolean = true,
                    offset: Int = 16, closeButton: Boolean = true, invert: Boolean = false, expand: Boolean = false,
                    visibleToasts: Int = 1, gap: Int = 8, hotkey: WowUI.Core.VirtualKey = WowUI.Core.VirtualKey.None,
                    theme: ShadTheme? = null, placement: ToastPlacement? = null, closeButtonPosition: Side = Side.Right,
                    containerAriaLabel: String? = null, swipeDirections: List<Side> = listOf(Side.Left, Side.Right),
                    icons: Map<String, UiScope.() -> Unit> = emptyMap(), toastManager: ToastManager? = null,
                    toastOptions: (shadcn.Toast.() -> Unit)? = null) =
    component(shadcn.Toaster()).Configure {
        require(visibleToasts > 0)
        it.Theme = theme
        it.Manager = toastManager
        it.CloseOnLeft = closeButtonPosition == Side.Left
        it.ContainerAriaLabel = containerAriaLabel
        it.PlacementOverride = placement
        it.SwipeDirections = swipeDirections.toTypedArray()
        it.Duration = duration.toDouble()
        it.Side = position
        it.Margin = offset.toFloat()
        it.RichColors = richColors
        it.ShowCloseButton = closeButton
        it.Invert = invert
        it.Expand = expand
        it.VisibleToasts = visibleToasts
        it.Gap = gap
        it.Hotkey = hotkey
        if (toastOptions != null) it.ToastOptions = { toast -> toast.toastOptions() }
    }.also { node ->
        for ((name, draw) in icons) node.slot(if (name.endsWith("-icon")) name else "$name-icon", draw)
    }

fun UiScope.Popconfirm(trigger: String = "", title: String, description: String? = null,
                       confirmLabel: String? = null, cancelLabel: String? = null, open: KMutableProperty0<Boolean>? = null,
                       defaultOpen: Boolean = false, onCancel: (() -> Unit)? = null, contentProps: (shadcn.AlertDialog.() -> Unit)? = null, onConfirm: () -> Unit) =
    AlertDialog(trigger, title, description, confirmLabel = confirmLabel, cancelLabel = cancelLabel, open = open,
        defaultOpen = defaultOpen, onCancel = onCancel, onConfirm = onConfirm).Configure {
        it.Anchored = true
        it.Modal = false
        it.DismissOnOutside = true
    }.contentProps(contentProps)

fun <C : shadcn.Popup> UiComponentNode<C>.contentProps(edit: (C.() -> Unit)?) = Configure { if (edit != null) it.edit() }

data class TourStep(val target: String, val text: String, val title: String = "", val side: Side = Side.Bottom,
                    val renderTitle: (UiScope.() -> Unit)? = null, val content: (UiScope.() -> Unit)? = null)

fun UiScope.Tour(steps: List<TourStep>, trigger: String = "", step: KMutableProperty0<Int>? = null,
                 defaultStep: Int = 0, onUpdateStep: ((Int) -> Unit)? = null, onFinish: (() -> Unit)? = null,
                 open: KMutableProperty0<Boolean>? = null, defaultOpen: Boolean = false,
                 onUpdateOpen: ((Boolean) -> Unit)? = null) =
    component(shadcn.Tour()).Configure {
        require(steps.isNotEmpty())
        it.Trigger = trigger
        it.Steps = steps.map { item -> item.text }.toTypedArray()
        it.Targets = steps.map { item -> item.target }.toTypedArray()
        it.Titles = steps.map { item -> item.title }.toTypedArray()
        it.Sides = steps.map { item -> item.side }.toTypedArray()
        if (onFinish != null) it.OnFinish = { onFinish() }
    }.also { tour ->
        steps.forEachIndexed { i, item ->
            item.renderTitle?.let { tour.slot("title-$i", it) }
            item.content?.let { tour.slot("description-$i", it) }
        }
    }.openState(open, defaultOpen, onUpdateOpen).model(step, defaultStep, onUpdateStep,
        { c, v -> c.Step = v }, { c, send -> c.StepChanged = { send(it) } })

data class ViewerImage(val src: String, val alt: String = "", val key: String = src)

fun UiScope.ImageViewer(images: List<String> = emptyList(), trigger: String = "", index: KMutableProperty0<Int>? = null,
                        open: KMutableProperty0<Boolean>? = null, defaultOpen: Boolean = false, defaultIndex: Int = 0,
                        editable: Boolean = false, onRemove: ((String, Int) -> Unit)? = null,
                        onUpdateImages: ((List<String>) -> Unit)? = null, onUpdateIndex: ((Int) -> Unit)? = null,
                        onUpdateOpen: ((Boolean) -> Unit)? = null,
                        defaultImages: List<String> = emptyList(), imageItems: List<ViewerImage> = emptyList(),
                        renderImage: (UiScope.(ViewerImage, Int) -> Unit)? = null, renderThumbnail: (UiScope.(String, Int) -> Unit)? = null) =
    shadcn.ImageViewer().let { viewer ->
    component(viewer).Configure {
        val initial = if (imageItems.isEmpty()) images.ifEmpty { defaultImages } else imageItems.map { image -> image.src }
        require(initial.isNotEmpty())
        it.ImageKeys = imageItems.map { image -> image.key }.toTypedArray()
        it.AltTexts = imageItems.map { image -> image.alt }.toTypedArray()
        it.ThumbnailButtons = renderThumbnail != null || renderImage != null
        it.Trigger = trigger
        it.Images = initial.toTypedArray()
        it.Editable = editable
        if (onRemove != null) it.Removed = { image, i -> onRemove(image, i) }
        if (onUpdateImages != null) it.ImagesChanged = { list -> onUpdateImages(list.toList()) }
    }.openState(open, defaultOpen, onUpdateOpen).model(index, defaultIndex, onUpdateIndex,
        { c, v -> c.Index = v }, { c, send -> c.IndexChanged = { send(it) } }).also { node ->
            if (renderThumbnail != null || renderImage != null) node.scopedSlot("thumbnail", { model ->
                model.Images.mapIndexed { i, src -> ViewerImage(src, model.AltTexts.getOrNull(i) ?: "", model.ImageKeys.getOrNull(i) ?: src) }
            }) { current ->
                HStack(6) {
                    current.forEachIndexed { i, image ->
                        Button(image.alt.ifEmpty { "查看图片 ${i + 1}" }, Variant.Ghost, onClick = { viewer.OpenAt(i) }) {
                            if (renderImage != null) renderImage(image, i) else renderThumbnail?.invoke(this, image.src, i)
                        }
                    }
                }
            }
        }
    }

fun UiScope.TooltipProvider(delayDuration: Int = 0, skipDelayDuration: Int = 300,
    disableHoverableContent: Boolean = false, disableClosingTrigger: Boolean = false,
    disabled: Boolean = false, ignoreNonKeyboardFocus: Boolean = false,
    content: String? = null, body: UiScope.() -> Unit) =
    component(shadcn.ConfigProvider()).Configure { provider ->
        provider.TooltipDefaults = shadcn.TooltipSettings().also { opts ->
            opts.DelayDuration = delayDuration
            opts.SkipDelayDuration = skipDelayDuration
            opts.DisableHoverableContent = disableHoverableContent
            opts.DisableClosingTrigger = disableClosingTrigger
            opts.Disabled = disabled
            opts.IgnoreNonKeyboardFocus = ignoreNonKeyboardFocus
            opts.Content = content
        }
    }.children(body)
