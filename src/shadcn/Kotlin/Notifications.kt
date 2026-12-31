package shadcn

import WowUI.Controls.InlineStyleBuilder
import WowUI.Reactive.ReactiveScheduler

class ToastMessage(title: String, id: String? = null) {
    val Id: String = id ?: System.Guid.NewGuid().ToString("N")
    var Title: String = title
    var Description: String? = null
    var Variant: Variant? = null
    var Duration: Double? = null
    var CloseButton: Boolean? = null
    var Swipe: Boolean? = null
    var Loading: Boolean = false
    var CloseOnAction: Boolean = true
    var ActionLabel: String? = null
    var ActionAlt: String? = null
    var CancelLabel: String? = null
    var OnAction: System.Action? = null
    var OnCancel: System.Action? = null
    var OnClose: System.Action? = null
    var OnRemove: System.Action? = null
    var Style: System.Action1<InlineStyleBuilder>? = null
    var ActionStyle: System.Action1<InlineStyleBuilder>? = null
    var CancelStyle: System.Action1<InlineStyleBuilder>? = null
    var TitleStyle: System.Action1<InlineStyleBuilder>? = null
    var DescriptionStyle: System.Action1<InlineStyleBuilder>? = null
    var Data: Any? = null
    var Open: Boolean = true
        internal set

    var Paused: Boolean = false
        internal set

    var Remaining: Double = 0.0
        internal set

    var UpdateKey: Int = 0
        internal set

    private val listeners = mutableListOf<() -> Unit>()

    internal fun listen(handler: () -> Unit): () -> Unit {
        listeners.add(handler)
        return { listeners.remove(handler) }
    }

    internal var Removed: Boolean = false

    internal fun SignalChanged() {
        listeners.toList().forEach { it() }
    }

    fun Update() {
        if (Removed) return
        UpdateKey++
        SignalChanged()
    }

    fun Pause() {
        if (Paused || !Open) return
        Paused = true
        SignalChanged()
    }

    fun Resume() {
        if (!Paused || !Open) return
        Paused = false
        SignalChanged()
    }

    fun Dismiss() {
        if (!Open) return
        Open = false
        OnClose?.invoke()
        SignalChanged()
    }

    internal fun Remove() {
        if (Removed) return
        Removed = true
        Dismiss()
        OnRemove?.invoke()
    }

    internal fun Merge(next: ToastMessage) {
        if (this !== next) {
            Title = next.Title
            Description = next.Description
            Loading = next.Loading
            Variant = next.Variant ?: Variant
            Duration = next.Duration ?: Duration
            CloseButton = next.CloseButton ?: CloseButton
            Swipe = next.Swipe ?: Swipe
            ActionLabel = next.ActionLabel ?: ActionLabel
            ActionAlt = next.ActionAlt ?: ActionAlt
            CancelLabel = next.CancelLabel ?: CancelLabel
            CloseOnAction = next.CloseOnAction
            OnAction = next.OnAction ?: OnAction
            OnCancel = next.OnCancel ?: OnCancel
            OnClose = next.OnClose ?: OnClose
            OnRemove = next.OnRemove ?: OnRemove
            Style = next.Style ?: Style
            TitleStyle = next.TitleStyle ?: TitleStyle
            DescriptionStyle = next.DescriptionStyle ?: DescriptionStyle
            ActionStyle = next.ActionStyle ?: ActionStyle
            CancelStyle = next.CancelStyle ?: CancelStyle
            Data = next.Data ?: Data
        }
        Update()
    }
}

class ToastManager {
    internal fun Attach(host: Toaster) = attach(host)

    internal fun Detach(host: Toaster) = detach(host)

    private val pending = mutableListOf<ToastMessage>()
    private var host: Toaster? = null

    fun Notify(title: String, description: String? = null, variant: Variant = shadcn.Variant.Default) {
        Add(
            ToastMessage(title).also {
                it.Description = description
                it.Variant = variant
            }
        )
    }

    fun Add(message: ToastMessage): ToastMessage {
        val attached = host
        if (attached != null) return attached.Add(message)
        val existing = pending.firstOrNull { it.Id == message.Id && it.Open }
        if (existing != null) {
            existing.Merge(message)
            return existing
        }
        pending.add(message)
        return message
    }

    fun Track(
        message: ToastMessage,
        operation: System.Threading.Tasks.Task,
        success: String,
        error: String,
    ): ToastMessage {
        val scheduler = host?.Window?.Scheduler ?: ReactiveScheduler.Current
        message.Loading = true
        val active = Add(message)
        val version = active.UpdateKey
        Clr.Observe(operation, scheduler) { canceled, succeeded ->
            if (active.Open && active.UpdateKey == version) {
                if (canceled) active.Dismiss()
                else {
                    active.Loading = false
                    active.Variant = if (succeeded) Variant.Success else Variant.Destructive
                    active.Title = if (succeeded) success else error
                    active.Update()
                }
            }
        }
        return active
    }

    fun Dismiss(id: String? = null) {
        for (message in pending.filter { id == null || it.Id == id }) {
            pending.remove(message)
            message.Remove()
        }
        host?.Dismiss(id)
    }

    private fun attach(target: Toaster) {
        host = target
        for (message in pending.toList()) target.Add(message)
        pending.clear()
    }

    private fun detach(target: Toaster) {
        if (host === target) host = null
    }
}
