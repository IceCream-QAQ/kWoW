package shadcn.impl

import System.Math
import WowUI.Controls.InlineStyleBuilder
import WowUI.Controls.OverlayKind
import WowUI.Core.*
import kotlin.clr.ClrRef
import shadcn.*

class ToastState {
    private var _paused = false
    private var _action = NodeId.None
    private var _cancel = NodeId.None
    private var _icon: ConditionalSlot? = null
    private var _remaining = 0.0
    private var _key = 0
    private var _detach: System.Action? = null
    private var _restore: System.Action? = null

    fun Toast.customizePart(node: NodeId, style: InlineStyleBuilder) {
        BaseToastCustomizePart(node, style)
        if (node == PanelCore) Message?.Style?.invoke(style)
        if (node == _action) {
            ActionStyleOverride?.invoke(style)
            Message?.ActionStyle?.invoke(style)
        }
        if (node == _cancel) {
            CancelStyle?.invoke(style)
            Message?.CancelStyle?.invoke(style)
        }
    }

    fun Toast.attachMessage(item: shadcn.ToastMessage, rich: Boolean) {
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
        val listener = item.Changed.subscribe { updateNotification() }
        _detach = { listener.close() }
    }

    fun Toast.finish() {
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

    fun Toast.reposition() {
        if (Entry != null)
            Window?.Overlays?.SetOverlayRect(Entry!!, ToastBoundsCore(ViewportCore, PopupWidthCore, PopupHeightCore))
    }

    fun Toast.restartTimer() {
        _paused = Message?.Paused == true
        _remaining = Duration
    }

    fun Toast.toastBounds(view: LayoutRect, width: Float, height: Float): LayoutRect {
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

    fun Toast.drawPanel(t: ShadTheme) {
        BaseToastDrawPanel(t)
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
            PanelCore,
            SemanticsOverride(
                SemanticsRole.Group,
                ContainerAriaLabel ?: Title,
                Description,
                if (Priority == shadcn.ToastPriority.Foreground) local("通知", "Notification")
                else local("后台通知", "Background notification"),
            ),
        )
        if (Variant != shadcn.Variant.Default) {
            StyleNode(PanelCore) { s ->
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

    fun Toast.buildPanel(ctx: ClrRef<ComponentMountContext>, panel: NodeId, d: ClrRef<DisposableBag>) {
        _remaining = Duration
        _paused = false
        _action = NodeId.None
        BaseToastBuildPanel(ctx, panel, d)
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

    fun Toast.onMounted() {
        if (Message != null && _detach == null) {
            AttachMessage(Message!!)
            Open = Message!!.Open
        }
        BaseToastOnMounted()
        WatchAnimationFrames({ ms ->
            _remaining = Math.Max(0.0, _remaining - ms)
            if (Message != null) Message!!.Remaining = _remaining
            if (_remaining <= 0.0) Close()
        }) {
            Open && !Loading && Duration > 0.0 && (Duration).isFinite() && !_paused
        }
    }

    fun Toast.onUnmounting() {
        Finish()
        BaseToastOnUnmounting()
    }

    fun Toast.extent(): Float = PopupHeightCore

    fun Toast.initializeDefaults() {
        Width = 448f
        Height = 76f
        Side = shadcn.Side.Top
    }

    fun Toast.popupHeight(): Float =
        Height + (if (ActionLabel != null || HasSlot("action")) 40f else 0f) + (if (CancelLabel != null) 40f else 0f)

    fun Toast.popupWidth(): Float = Math.Min(Width, ViewportCore.Width - 32f)

    fun Toast.kind(): OverlayKind = OverlayKind.Toast
}

class ToasterState {
    private data class Defaults(val duration: Double, val closeButton: Boolean, val swipe: Boolean)

    private val _siblings = System.Collections.Generic.List<Toast>()
    private val _queue = System.Collections.Generic.Queue<ToastMessage>()

    private fun Toaster.messages(): List<ToastMessage> {
        val active = mutableListOf<ToastMessage>()
        for (message in _queue) active.add(message)
        Message?.let { active.add(it) }
        for (toast in _siblings) toast.Message?.let { active.add(it) }
        return active
    }

    private var _serial = 0
    private var _restack = false
    private var _defaults = Defaults(0.0, false, false)

    private fun Toaster.queueRestack() {
        _restack = true
    }

    fun Toaster.notify(title: String, description: String?) {
        Notify(title, description, shadcn.Variant.Default)
    }

    fun Toaster.notify(title: String, description: String?, variant: shadcn.Variant) {
        Add(
            shadcn.ToastMessage(title).also {
                it.Description = description
                it.Variant = variant
            }
        )
    }

    fun Toaster.add(item: shadcn.ToastMessage): shadcn.ToastMessage {
        val found = messages().firstOrNull { m -> m.Id == item.Id && m.Open }
        if (found != null) {
            found.Merge(item)
            return found
        }
        _queue.Enqueue(item)
        if (!Open || _siblings.Count + 1 < VisibleToasts) next()
        return item
    }

    fun Toaster.dismiss(id: String?) {
        for (item in messages().filter { m -> id == null || m.Id == id }.toTypedArray()) {
            if (_queue.Contains(item)) item.Remove() else item.Dismiss()
        }
    }

    private fun Toaster.next() {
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

    private fun Toaster.restack() {
        _restack = false
        var offset = if (Open) if (Expand) Extent + Gap else 14f else 0f
        for (child in _siblings.asItems().filter { t -> t.Open }) {
            child.StackOffset = offset
            child.Reposition()
            offset += if (Expand) child.Extent + Gap else 14f
        }
    }

    fun Toaster.onMounted() {
        if (Invert) Theme = if (CurrentTheme.IsDark) ShadTheme.Light else ShadTheme.Dark
        StackChanged = { queueRestack() }
        _defaults = Defaults(Duration, ShowCloseButton, Swipe)
        ToastOptions?.invoke(this)
        BaseToasterOnMounted()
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
                val order = window.Focus.GetTabOrder(PanelCore)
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

    fun Toaster.onUnmounting() {
        Manager?.Detach(this)
        _siblings.Clear()
        while (_queue.Count > 0) {
            _queue.Dequeue().Remove()
        }
        BaseToasterOnUnmounting()
    }

    fun Toaster.initializeDefaults() {
        Side = shadcn.Side.Bottom
    }
}
