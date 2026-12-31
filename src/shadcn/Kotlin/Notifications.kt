package shadcn.impl

import WowUI.Reactive.ReactiveScheduler
import shadcn.*

fun ToastMessage.updateMessage() {
    if (Removed) return
    UpdateKey++
    SignalChanged()
}

fun ToastMessage.pause() {
    if (Paused || !Open) return
    Paused = true
    SignalChanged()
}

fun ToastMessage.resume() {
    if (!Paused || !Open) return
    Paused = false
    SignalChanged()
}

fun ToastMessage.dismiss() {
    if (!Open) return
    Open = false
    OnClose?.invoke()
    SignalChanged()
}

fun ToastMessage.remove() {
    if (Removed) return
    Removed = true
    Dismiss()
    OnRemove?.invoke()
}

fun ToastMessage.merge(next: ToastMessage) {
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

class ToastManagerState {
    private val pending = mutableListOf<ToastMessage>()
    private var host: Toaster? = null

    fun ToastManager.notify(title: String, description: String?, variant: Variant) {
        Add(
            ToastMessage(title).also {
                it.Description = description
                it.Variant = variant
            }
        )
    }

    fun ToastManager.add(message: ToastMessage): ToastMessage {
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

    fun ToastManager.track(
        message: ToastMessage,
        operation: System.Threading.Tasks.Task,
        success: String,
        error: String,
    ): ToastMessage {
        val scheduler = host?.Window?.Scheduler ?: ReactiveScheduler.Current
        message.Loading = true
        val active = Add(message)
        val version = active.UpdateKey
        ToastManager.Observe(operation, scheduler) { canceled, succeeded ->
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

    fun ToastManager.dismiss(id: String?) {
        for (message in pending.filter { id == null || it.Id == id }) {
            pending.remove(message)
            message.Remove()
        }
        host?.Dismiss(id)
    }

    fun ToastManager.attach(target: Toaster) {
        host = target
        for (message in pending.toList()) target.Add(message)
        pending.clear()
    }

    fun ToastManager.detach(target: Toaster) {
        if (host === target) host = null
    }
}
