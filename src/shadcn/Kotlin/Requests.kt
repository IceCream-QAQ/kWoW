package shadcn

import System.Threading.Monitor
import System.Threading.Tasks.TaskCompletionSource1
import System.Threading.Tasks.TaskCreationOptions
import WowUI.Reactive.ReactiveScheduler

class ChangeRequest {
    private val result = TaskCompletionSource1<Boolean>(TaskCreationOptions.RunContinuationsAsynchronously)
    internal val Result
        get() = result.Task

    fun Complete(allow: Boolean) {
        result.TrySetResult(allow)
    }

    fun Fail(reason: System.Exception) {
        result.TrySetException(reason)
    }
}

/** Validation can finish synchronously or from a worker. Deliver exactly one result on the frame thread. */
class ValidationRequest
internal constructor(private val scheduler: ReactiveScheduler, private var finish: System.Action1<ValidationRequest>?) {
    private val errors = mutableMapOf<String, MutableList<String>>()
    private var done = false
    private val thread = System.Environment.CurrentManagedThreadId
    var Cancelled = false
        private set

    val Valid: Boolean
        get() = locked { errors.isEmpty() }

    internal val All: Array<String>
        get() = locked { errors.values.flatten().toTypedArray() }

    internal fun For(name: String): Array<String> = locked { errors[name]?.toTypedArray() ?: emptyArray() }

    private fun <T> locked(action: () -> T): T {
        Monitor.Enter(errors)
        try {
            return action()
        } finally {
            Monitor.Exit(errors)
        }
    }

    fun AddError(field: String, message: String) {
        if (message.isBlank()) return
        locked { if (!done) errors.getOrPut(field) { mutableListOf() }.add(message) }
    }

    internal fun Cancel() {
        locked {
            Cancelled = true
            finish = null
            done = true
        }
    }

    fun Reject(message: String) {
        AddError("", message)
        Complete()
    }

    fun Complete() {
        val first = locked {
            val previous = done
            done = true
            !previous
        }
        if (!first) return
        fun deliver() {
            val callback = locked {
                val current = finish
                finish = null
                current
            }
            callback?.invoke(this)
        }
        if (thread == System.Environment.CurrentManagedThreadId) deliver() else scheduler.PostToFrame { deliver() }
    }
}
