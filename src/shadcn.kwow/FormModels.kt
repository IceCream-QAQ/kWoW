package shadcn.kwow

import wowui.kotlin.*
import kotlin.reflect.KMutableProperty0

typealias ValidationRequest = shadcn.ValidationRequest

/** Convert declarative rules to the same ordered validators used by FormField. */
fun <T> rules(spec: Map<String, Any?>, messages: Map<String, String> = emptyMap()): List<(T) -> String?> {
    val result = mutableListOf<(T) -> String?>()
    for ((key, arg) in spec) {
        if (arg == false || arg == null) continue
        val parameter = if (arg == true) "" else arg.toString()
        result.add { value ->
            if (shadcn.Field.CheckRule(key, parameter, value?.toString() ?: "")) null
            else messages[key] ?: when (key) {
                "required" -> "此项为必填项"
                "min" -> "至少输入 $parameter 个字符"
                "max" -> "最多输入 $parameter 个字符"
                "email" -> "请输入有效的电子邮箱"
                else -> "未通过校验（$key）"
            }
        }
    }
    return result
}

fun <T> rules(spec: String, messages: Map<String, String> = emptyMap()): List<(T) -> String?> =
    spec.split('|').filter { it.isNotBlank() }.flatMap {
        rules<T>(mapOf(it.substringBefore(':').trim() to it.substringAfter(':', "")), messages)
    }

/** Scoped bindings work with an external property or a value owned by this declaration. */
class FormValue<T> internal constructor(private val initial: T, private val model: KMutableProperty0<T>?,
                                        private val changed: ((T) -> Unit)?) {
    private var local by state(initial)
    var value: T
        get() = if (model == null) local else model.get()
        set(newValue) {
            if (model != null) model.set(newValue) else local = newValue
            changed?.invoke(value)
        }

    fun reset() { value = initial }
}

fun <T> UiScope.Form(defaultValue: T, modelValue: KMutableProperty0<T>? = null, submitLabel: String? = null,
                     keepValues: Boolean = true, validateOnMount: Boolean = false,
                     asyncSchema: ((T, ValidationRequest) -> Unit)? = null,
                     fieldErrors: ((T) -> Map<String, String>)? = null,
                     validationSchema: (T) -> Boolean = { true }, onUpdateModelValue: ((T) -> Unit)? = null,
                     onInvalidSubmit: ((T) -> Unit)? = null, onSubmit: (T) -> Unit,
                     content: UiScope.(FormValue<T>) -> Unit) =
    FormValue(defaultValue, modelValue, onUpdateModelValue).let { values ->
        Form(submitLabel, validate = { validationSchema(values.value) }, validateOnMount = validateOnMount,
            keepValues = keepValues, onReset = { values.reset() },
            onInvalid = { onInvalidSubmit?.invoke(values.value) }, onSubmit = { onSubmit(values.value) }) {
            content(values)
        }.Configure { form ->
            if (fieldErrors != null || asyncSchema != null) form.ValidationSchema = { request ->
                val value = values.value
                if (fieldErrors != null) for ((key, error) in fieldErrors(value)) request.AddError(key, error)
                if (asyncSchema != null) asyncSchema(value, request) else request.Complete()
            }
        }.Bind { form -> form.SchemaValue = values.value }
    }

fun <T> UiScope.FormField(name: String, defaultValue: T, modelValue: KMutableProperty0<T>? = null,
    label: String = name, description: String? = null, required: Boolean = false,
    validateOnModelUpdate: Boolean = true, validateOnBlur: Boolean = true, validateOnMount: Boolean = false,
    keepValue: Boolean? = null, bails: Boolean = true, standalone: Boolean = false,
    asyncRule: ((T, ValidationRequest) -> Unit)? = null,
    rules: List<(T) -> String?> = emptyList(), onUpdateModelValue: ((T) -> Unit)? = null,
    content: UiScope.(FormValue<T>) -> Unit) =
    FormValue(defaultValue, modelValue, onUpdateModelValue).let { binding ->
        Field(label, description = description, required = required, controlId = name,
            validateOnMount = validateOnMount, validateOnBlur = validateOnBlur) { content(binding) }
            .Configure { field ->
                field.Name = name
                field.Standalone = standalone
                field.Bails = bails
                field.ValidateOnModelUpdate = validateOnModelUpdate
                field.KeepValue = keepValue
                field.ResetValue = { binding.reset() }
                if (modelValue == null) field.RestoreValue = { v ->
                    @Suppress("UNCHECKED_CAST")
                    binding.value = v as T
                }
                if (asyncRule != null) field.AsyncRule = { request -> asyncRule(binding.value, request) }
                field.Validator = {
                    val messages = mutableListOf<String>()
                    for (rule in rules) {
                        val message = rule(binding.value)
                        if (!message.isNullOrBlank()) {
                            messages.add(message)
                            if (bails) break
                        }
                    }
                    if (messages.isEmpty()) null else messages.joinToString("\n")
                }
            }.Bind { it.ModelValue = binding.value }
    }

fun <T : Any> UiScope.FormField(name: String, modelValue: KMutableProperty0<T>, checkedValue: T,
    uncheckedValue: T, label: String = name, keepValue: Boolean? = null,
    onUpdateModelValue: ((T) -> Unit)? = null) =
    FormField(name, uncheckedValue, modelValue, label, keepValue = keepValue, onUpdateModelValue = onUpdateModelValue) { binding ->
        Checkbox(binding::value, checkedValue, uncheckedValue, label).id(name)
    }

class FieldArray<T>(val name: String, private val model: KMutableProperty0<List<T>>) {
    val values get() = model.get()
    fun append(item: T) = model.set(values + item)
    fun remove(index: Int) = model.set(values.filterIndexed { i, _ -> index != i })
    fun move(from: Int, to: Int) {
        val items = values.toMutableList()
        val item = items.removeAt(from)
        items.add(to, item)
        model.set(items)
    }
    fun update(index: Int, value: T) = model.set(values.mapIndexed { i, old -> if (i == index) value else old })
}

fun <T> UiScope.FormFieldArray(name: String, modelValue: KMutableProperty0<List<T>>, content: UiScope.(FieldArray<T>) -> Unit) =
    FieldArray(name, modelValue).let { array -> Dynamic { content(array) } }
