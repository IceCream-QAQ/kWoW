package shadcn

import System.Math
import WowUI.Controls.InlineStyleBuilder
import WowUI.Controls.OverlayKind
import WowUI.Core.*
import kotlin.clr.ClrRef

open class Toast : Popover() {
    var PlacementOverride: ToastPlacement? = null
    var Priority: ToastPriority = shadcn.ToastPriority.Foreground
    var CloseOnLeft: Boolean = false
    var SwipeDirections: Array<Side> = arrayOf(shadcn.Side.Left, shadcn.Side.Right)
    var ContainerAriaLabel: String? = null
    var Loading: Boolean = false
    var Duration: Double = 3500.0
    var Variant: Variant = shadcn.Variant.Default
    var PauseOnHover: Boolean = true
    var Swipe: Boolean = true
    var SwipeThreshold: Float = 48f
    var Margin: Float = 16f
    internal var StackOffset: Float = 0f
    var ActionLabel: String? = null
    var OnAction: System.Action? = null
    var OnPause: System.Action? = null
    var OnResume: System.Action? = null
    var SwipeStart: System.Action? = null
    var SwipeMove: System.Action1<Float>? = null
    var SwipeCancel: System.Action? = null
    var SwipeEnd: System.Action? = null
    var Message: ToastMessage? = null
    var CancelLabel: String? = null
    var OnCancel: System.Action? = null
    var TitleStyle: System.Action1<InlineStyleBuilder>? = null
    var DescriptionStyle: System.Action1<InlineStyleBuilder>? = null
    var ActionStyleOverride: System.Action1<InlineStyleBuilder>? = null
    var CancelStyle: System.Action1<InlineStyleBuilder>? = null

    internal var StackChanged: System.Action? = null

    internal val Extent: Float
        get() = PopupHeight

    protected override val PopupHeight: Float
        get() = popupHeight()

    protected override val PopupWidth: Float
        get() = Math.Min(Width, Viewport.Width - 32f)

    protected override val Kind: OverlayKind
        get() = OverlayKind.Toast

    private var _paused = false
    private var _action = NodeId.None
    private var _cancel = NodeId.None
    private var _icon: ConditionalSlot? = null
    private var _remaining = 0.0
    private var _key = 0
    private var _detach: System.Action? = null
    private var _restore: System.Action? = null

    protected override fun CustomizePart(node: NodeId, style: InlineStyleBuilder) {
        super.CustomizePart(node, style)
        if (node == Panel) Message?.Style?.invoke(style)
        if (node == _action) {
            ActionStyleOverride?.invoke(style)
            Message?.ActionStyle?.invoke(style)
        }
        if (node == _cancel) {
            CancelStyle?.invoke(style)
            Message?.CancelStyle?.invoke(style)
        }
    }

    internal fun AttachMessage(item: ToastMessage, rich: Boolean = true) {
        _detach?.invoke()
        Message = item
        val duration = Duration
        val showClose = ShowCloseButton
        val swipe = Swipe
        val action = ActionLabel
        val cancel = CancelLabel
        val variant = Variant
        val loading = Loading
        _restore = {
            Duration = duration
            ShowCloseButton = showClose
            Swipe = swipe
            ActionLabel = action
            CancelLabel = cancel
            Variant = variant
            Loading = loading
        }
        fun apply() {
            Duration = item.Duration ?: duration
            Variant = if (rich) item.Variant ?: variant else shadcn.Variant.Default
            Loading = item.Loading
            Swipe = item.Swipe ?: swipe
            ShowCloseButton = item.CloseButton ?: showClose
            Title = item.Title
            Description = item.Description
            ActionLabel = item.ActionLabel ?: action
            CancelLabel = item.CancelLabel ?: cancel
            _key = item.UpdateKey
            RestartTimer()
            item.Remaining = _remaining
        }
        fun updateNotification() {
            if (!item.Open) {
                Close()
                return
            }
            if (_key != item.UpdateKey) apply()
            if (_paused != item.Paused) {
                _paused = item.Paused
                if (_paused) OnPause?.invoke() else OnResume?.invoke()
            }
            OnParametersUpdated()
            if (Entry != null) Reposition()
            StackChanged?.invoke()
        }
        apply()
        val listener = item.listen { updateNotification() }
        _detach = { listener() }
    }

    internal fun Finish() {
        val item = Message
        if (item == null) return
        _detach?.invoke()
        _detach = null
        _restore?.invoke()
        _restore = null
        Message = null
        item.Remove()
        StackChanged?.invoke()
    }

    internal fun Reposition() {
        if (Entry != null) Window?.Overlays?.SetOverlayRect(Entry!!, ToastBounds(Viewport, PopupWidth, PopupHeight))
    }

    internal fun RestartTimer() {
        _paused = Message?.Paused == true
        _remaining = Duration
    }

    protected override fun ToastBounds(view: LayoutRect, width: Float, height: Float): LayoutRect {
        val corner =
            PlacementOverride
                ?: (if (Side == shadcn.Side.Top) shadcn.ToastPlacement.TopRight
                else if (Side == shadcn.Side.Left) shadcn.ToastPlacement.BottomLeft
                else shadcn.ToastPlacement.BottomRight)
        val top =
            ((corner == shadcn.ToastPlacement.TopLeft || corner == shadcn.ToastPlacement.TopCenter) ||
                corner == shadcn.ToastPlacement.TopRight)
        val x =
            when {
                (corner == shadcn.ToastPlacement.TopLeft || corner == shadcn.ToastPlacement.BottomLeft) -> Margin
                (corner == shadcn.ToastPlacement.TopCenter || corner == shadcn.ToastPlacement.BottomCenter) ->
                    (view.Width - width) / 2f
                else -> view.Width - width - Margin
            }
        return LayoutRect(
            Math.Clamp(x, 0f, Math.Max(0f, view.Width - width)),
            Math.Clamp(
                if (top) Margin + StackOffset else view.Height - height - Margin - StackOffset,
                0f,
                Math.Max(0f, view.Height - height),
            ),
            width,
            height,
        )
    }

    protected override fun DrawPanel(t: ShadTheme) {
        super.DrawPanel(t)
        _icon?.Update(
            if (Loading) -10 else Interop.Ordinal(Variant),
            GetSlot(
                if (Loading) "loading-icon"
                else
                    when {
                        Variant == shadcn.Variant.Success -> "success-icon"
                        Variant == shadcn.Variant.Warning -> "warning-icon"
                        Variant == shadcn.Variant.Destructive -> "error-icon"
                        else -> "info-icon"
                    }
            ),
        )
        if (!_action.IsNone) {
            HostArena.SetText(_action, ActionLabel)
            ShowNode(_action, ActionLabel != null)
            actionStyle(_action, false, true, false, false, Message?.ActionAlt ?: ActionLabel)
        }
        if (!_cancel.IsNone) {
            HostArena.SetText(_cancel, CancelLabel)
            ShowNode(_cancel, CancelLabel != null)
            actionStyle(_cancel)
        }
        Interop.Semantics(
            HostArena,
            Panel,
            SemanticsOverride(
                SemanticsRole.Group,
                ContainerAriaLabel ?: Title,
                Description,
                if (Priority == shadcn.ToastPriority.Foreground) local("通知", "Notification")
                else local("后台通知", "Background notification"),
            ),
        )
        if (Variant != shadcn.Variant.Default) {
            StyleNode(Panel) { s ->
                s.FlexColumn()
                    .Gap(8f)
                    .FlexGrow(1f)
                    .Padding(12f)
                    .BorderRadius(t.Radius)
                    .Color(t.Foreground)
                    .Background(t.Popover)
                    .Border(1f, t.Status(Variant))
                    .BoxShadow(DefaultShadow)
            }
        }
    }

    protected override fun BuildPanel(ctx: ClrRef<ComponentMountContext>, panel: NodeId, d: ClrRef<DisposableBag>) {
        _remaining = Duration
        _paused = false
        _action = NodeId.None
        super.BuildPanel(ctx, panel, d)
        _icon = NewBranch(panel, d)
        _cancel = NodeId.None
        if (!MountSlot("action", ctx, panel, d) && (ActionLabel != null || Message != null))
            _action =
                CreateAction(
                    ctx,
                    panel,
                    "action",
                    ActionLabel ?: "",
                    {
                        val handler = Message?.OnAction ?: OnAction
                        if (Message?.CloseOnAction != false) Close()
                        handler?.invoke()
                    },
                )
        if (CancelLabel != null || Message != null)
            _cancel =
                CreateAction(
                    ctx,
                    panel,
                    "cancel",
                    CancelLabel ?: "",
                    {
                        val handler = Message?.OnCancel ?: OnCancel
                        Close()
                        handler?.invoke()
                    },
                )
        HostArena.AddEventListener(
            panel,
            EventKind.PointerEnter,
            { e ->
                if (!_paused && PauseOnHover) {
                    if (Message != null) Message!!.Pause()
                    else {
                        _paused = true
                        OnPause?.invoke()
                    }
                }
            },
        )
        HostArena.AddEventListener(
            panel,
            EventKind.PointerLeave,
            { e ->
                if (_paused) {
                    if (Message != null) Message!!.Resume()
                    else {
                        _paused = false
                        OnResume?.invoke()
                    }
                }
            },
        )
        var start = 0f
        var startY = 0f
        fun distance(e: RoutedEvent): Float {
            val dx = e.PointerX - start
            val dy = e.PointerY - startY
            val direction =
                if (Math.Abs(dx) >= Math.Abs(dy)) (if (dx > 0f) shadcn.Side.Right else shadcn.Side.Left)
                else if (dy > 0f) shadcn.Side.Bottom else shadcn.Side.Top
            return if (SwipeDirections.contains(direction))
                (if ((direction == shadcn.Side.Left || direction == shadcn.Side.Right)) dx else dy)
            else 0f
        }
        HostArena.AddEventListener(
            panel,
            EventKind.PointerDown,
            handler@{ e ->
                if (!Swipe || HostArena.GetTag(e.Target) == ElementTag.Button) return@handler
                startY = e.PointerY
                start = e.PointerX
                HostArena.SetPointerCapture(panel, e.PointerId)
                SwipeStart?.invoke()
            },
        )
        HostArena.AddEventListener(
            panel,
            EventKind.PointerMove,
            { e -> if (HostArena.HasPointerCapture(panel, e.PointerId)) SwipeMove?.invoke(distance(e)) },
        )
        HostArena.AddEventListener(
            panel,
            EventKind.PointerCancel,
            { e ->
                HostArena.ReleasePointerCapture(panel, e.PointerId)
                SwipeCancel?.invoke()
            },
        )
        HostArena.AddEventListener(
            panel,
            EventKind.PointerUp,
            handler@{ e ->
                if (!HostArena.ReleasePointerCapture(panel, e.PointerId)) return@handler
                if (Math.Abs(distance(e)) < SwipeThreshold) SwipeCancel?.invoke()
                else {
                    SwipeEnd?.invoke()
                    Close()
                }
            },
        )
    }

    protected override fun OnMounted() {
        if (Message != null && _detach == null) {
            AttachMessage(Message!!)
            Open = Message!!.Open
        }
        super.OnMounted()
        WatchAnimationFrames({ ms ->
            _remaining = Math.Max(0.0, _remaining - ms)
            if (Message != null) Message!!.Remaining = _remaining
            if (_remaining <= 0.0) Close()
        }) {
            Open && !Loading && Duration > 0.0 && (Duration).isFinite() && !_paused
        }
    }

    protected override fun OnUnmounting() {
        Finish()
        super.OnUnmounting()
    }

    private fun initializeDefaults() {
        Width = 448f
        Height = 76f
        Side = shadcn.Side.Top
    }

    private fun popupHeight(): Float =
        Height + (if (ActionLabel != null || HasSlot("action")) 40f else 0f) + (if (CancelLabel != null) 40f else 0f)

    init {
        initializeDefaults()
    }
}

class Toaster : Toast() {
    var RichColors: Boolean = true
    var Manager: ToastManager? = null
    var Invert: Boolean = false
    var Expand: Boolean = false
    var VisibleToasts: Int = 1
    var Gap: Int = 8
    var Hotkey: VirtualKey = VirtualKey.None
    var HotkeyModifiers: KeyModifiers = KeyModifiers.None
    var ToastOptions: System.Action1<Toast>? = null

    fun Notify(title: String, description: String? = null) = notify(title, description)

    fun Notify(title: String, description: String?, variant: Variant) = notify(title, description, variant)

    private data class Defaults(val duration: Double, val closeButton: Boolean, val swipe: Boolean)

    private val _siblings = System.Collections.Generic.List<Toast>()
    private val _queue = System.Collections.Generic.Queue<ToastMessage>()

    private fun messages(): List<ToastMessage> {
        val active = mutableListOf<ToastMessage>()
        for (message in _queue) active.add(message)
        Message?.let { active.add(it) }
        for (toast in _siblings) toast.Message?.let { active.add(it) }
        return active
    }

    private var _serial = 0
    private var _restack = false
    private var _defaults = Defaults(0.0, false, false)

    private fun queueRestack() {
        _restack = true
    }

    private fun notify(title: String, description: String?) {
        Notify(title, description, shadcn.Variant.Default)
    }

    private fun notify(title: String, description: String?, variant: shadcn.Variant) {
        Add(
            shadcn.ToastMessage(title).also {
                it.Description = description
                it.Variant = variant
            }
        )
    }

    fun Add(item: ToastMessage): ToastMessage {
        val found = messages().firstOrNull { m -> m.Id == item.Id && m.Open }
        if (found != null) {
            found.Merge(item)
            return found
        }
        _queue.Enqueue(item)
        if (!Open || _siblings.Count + 1 < VisibleToasts) next()
        return item
    }

    fun Dismiss(id: String? = null) {
        for (item in messages().filter { m -> id == null || m.Id == id }.toTypedArray()) {
            if (_queue.Contains(item)) item.Remove() else item.Dismiss()
        }
    }

    private fun next() {
        if (RootNode.IsNone) return
        while (_queue.Count > 0 && !_queue.Peek().Open) {
            _queue.Dequeue().Remove()
        }
        if (_queue.Count == 0) return
        val message = _queue.Dequeue()
        if (Open) {
            val child =
                shadcn.Toast().also {
                    it.Title = message.Title
                    it.Description = message.Description
                    it.Side = Side
                    it.Id = PartId("toast-${_serial++}")
                    it.Theme = Theme
                    it.Duration = _defaults.duration
                    it.ShowCloseButton = _defaults.closeButton
                    it.StackChanged = { queueRestack() }
                    it.StackOffset = (_siblings.Count + 1) * (if (Expand) Height + Gap else 14f)
                    it.Margin = Margin
                    it.PauseOnHover = PauseOnHover
                    it.Swipe = _defaults.swipe
                    it.SwipeThreshold = SwipeThreshold
                    it.SwipeDirections = SwipeDirections
                    it.Priority = Priority
                    it.CloseOnLeft = CloseOnLeft
                    it.ContainerAriaLabel = ContainerAriaLabel
                    it.PlacementOverride = PlacementOverride
                }
            for (part in
                arrayOf<String>(
                    "success-icon",
                    "warning-icon",
                    "error-icon",
                    "info-icon",
                    "loading-icon",
                    "close-icon",
                )) {
                if (HasSlot(part)) child.SetSlot(part, GetSlot(part))
            }
            ToastOptions?.invoke(child)
            child.AttachMessage(message, RichColors)
            _siblings.Add(child)
            MountChild(child, HostArena, RootNode)
            child.SetOpen(true)
            restack()
            return
        }
        AttachMessage(message, RichColors)
        SetOpen(true)
        restack()
    }

    private fun restack() {
        _restack = false
        var offset = if (Open) if (Expand) Extent + Gap else 14f else 0f
        for (child in _siblings.asItems().filter { t -> t.Open }) {
            child.StackOffset = offset
            child.Reposition()
            offset += if (Expand) child.Extent + Gap else 14f
        }
    }

    protected override fun OnMounted() {
        if (Invert) Theme = if (CurrentTheme.IsDark) ShadTheme.Light else ShadTheme.Dark
        StackChanged = { queueRestack() }
        _defaults = Defaults(Duration, ShowCloseButton, Swipe)
        ToastOptions?.invoke(this)
        super.OnMounted()
        Manager?.Attach(this)
        val window = Window
        if (window != null) {
            val arena = HostArena
            fun onKey(e: RoutedEvent) {
                if (
                    !Open ||
                        Hotkey == VirtualKey.None ||
                        Interop.Key(e.KeyCode) != Hotkey ||
                        e.Modifiers != HotkeyModifiers
                )
                    return
                val order = window.Focus.GetTabOrder(Panel)
                if (order.size > 0) {
                    ConsumeEvent(e)
                    window.Focus.Focus(order[0], FocusOrigin.Keyboard)
                }
            }
            val listener = System.Action1<RoutedEvent> { onKey(it) }
            arena.AddEventListener(window.Root, EventKind.KeyDown, listener, true)
            AddDisposable(
                ActionDisposable({ arena.RemoveEventListener(window.Root, EventKind.KeyDown, listener, true) })
            )
        }
        WatchAnimationFrames({ ms ->
            for (child in _siblings.asItems().filter { x -> !x.Open }.toTypedArray()) {
                _siblings.Remove(child)
                UnmountChild(child, HostArena)
            }
            restack()
            if (!Open || _siblings.Count + 1 < VisibleToasts) next()
        }) {
            _restack ||
                _siblings.asItems().any { x -> !x.Open } ||
                _queue.Count > 0 && (!Open || _siblings.Count + 1 < VisibleToasts)
        }
    }

    protected override fun OnUnmounting() {
        Manager?.Detach(this)
        _siblings.Clear()
        while (_queue.Count > 0) {
            _queue.Dequeue().Remove()
        }
        super.OnUnmounting()
    }

    private fun initializeDefaults() {
        Side = shadcn.Side.Bottom
    }

    init {
        initializeDefaults()
    }
}
