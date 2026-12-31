package shadcn.kwow

import wowui.kotlin.*
import kotlin.reflect.KMutableProperty0

enum class QuestionStatus { Unanswered, Answered, Skipped }
enum class QuestionShortcuts { None, Numbers, Letters }

data class QuestionInput(val modelValue: KMutableProperty0<String>? = null, val defaultValue: String = "",
    val type: InputType = InputType.Text, val placeholder: String = "", val disabled: Boolean = false,
    val onUpdateModelValue: ((String) -> Unit)? = null, val configure: (shadcn.Input.() -> Unit)? = null)

data class QuestionChoice(val value: String, val label: String = value, val description: String? = null,
    val defaultChecked: Boolean = false, val disabled: Boolean = false,
    val checked: KMutableProperty0<Boolean>? = null, val onUpdateChecked: ((Boolean) -> Unit)? = null)

data class QuestionItem(val name: String, val title: String = name, val description: String? = null,
    val label: String? = null, val error: String = "请填写此题", val required: Boolean = false,
    val disabled: Boolean = false, val multiple: Boolean = false, val choices: List<QuestionChoice> = emptyList(),
    val inputProps: QuestionInput? = null, val invalid: Boolean = false, val skipped: KMutableProperty0<Boolean>? = null,
    val defaultSkipped: Boolean = false, val onUpdateSkipped: ((Boolean) -> Unit)? = null,
    val onUpdateStatus: ((QuestionStatus) -> Unit)? = null, val validate: () -> Boolean = { true })

data class QuestionAnswer(val name: String, val text: String, val selections: List<String>, val status: QuestionStatus)

class QuestionSlots(
    val renderTitle: (UiScope.(QuestionScope) -> Unit)? = null,
    val renderDescription: (UiScope.(QuestionScope) -> Unit)? = null,
    val renderLabel: (UiScope.(QuestionScope) -> Unit)? = null,
    val renderError: (UiScope.(QuestionScope) -> Unit)? = null,
    val renderInput: (UiScope.(QuestionScope) -> Unit)? = null,
    val renderChoice: (UiScope.(ChoiceScope) -> Unit)? = null
)

class ChoiceScope internal constructor(val question: QuestionScope, val choice: QuestionChoice, val index: Int) {
    val checked get() = choice.value in question.selections
    val disabled get() = question.item.disabled || choice.disabled
    val shortcut get() = when (question.shortcuts) {
        QuestionShortcuts.Letters -> if (index < 26) ('A' + index).toString() else null
        QuestionShortcuts.Numbers -> if (index < 9) (index + 1).toString() else null
        else -> null
    }
    fun toggle() {
        if (disabled) return
        question.selections = if (!question.item.multiple) listOf(choice.value)
            else if (checked) question.selections.filter { it != choice.value } else question.selections + choice.value
    }
}

class QuestionScope internal constructor(val item: QuestionItem, val index: Int,
    val shortcuts: QuestionShortcuts, internal val templates: QuestionSlots, internal val overrides: QuestionSlots) {
    private val initial = item.choices.filter { it.defaultChecked }.map { it.value }
    private var localChoices by state(if (item.multiple) initial else initial.take(1))
    private var localText by state(item.inputProps?.defaultValue ?: "")
    private var localSkipped by state(item.defaultSkipped)

    val skipped get() = item.skipped?.get() ?: localSkipped
    internal var custom = false
    internal var customAnswered by state(false)
    val answered: Boolean
        get() {
            if (item.disabled) return false
            if (custom) return customAnswered
            if (item.inputProps?.disabled != true && text.isNotBlank()) return true
            return item.choices.any { !it.disabled && (it.checked?.get() ?: (it.value in localChoices)) }
        }
    val status get() = if (skipped) QuestionStatus.Skipped else if (answered) QuestionStatus.Answered else QuestionStatus.Unanswered
    val answer get() = QuestionAnswer(item.name, text, selections, status)

    private var previous: QuestionStatus? = null
    internal fun observeStatus() {
        val next = status
        val was = previous
        previous = next
        if (!item.disabled && was != null && was != next) untracked { item.onUpdateStatus?.invoke(next) }
    }

    internal fun setSkip(value: Boolean) {
        item.skipped?.set(value)
        localSkipped = value
        item.onUpdateSkipped?.invoke(value)
        observeStatus()
    }
    private fun report() {
        if (skipped) setSkip(false) else observeStatus()
    }
    var text: String
        get() = item.inputProps?.modelValue?.get() ?: localText
        set(value) {
            localText = value
            item.inputProps?.modelValue?.set(value)
            item.inputProps?.onUpdateModelValue?.invoke(text)
            report()
        }
    var selections: List<String>
        get() = item.choices.filter { it.checked?.get() ?: (it.value in localChoices) }.map { it.value }
        set(values) {
            val next = if (item.multiple) values.distinct() else values.take(1)
            val before = selections
            localChoices = next
            for (choice in item.choices) if ((choice.value in next) != (choice.value in before)) {
                choice.checked?.set(choice.value in next)
                choice.onUpdateChecked?.invoke(choice.value in next)
            }
            report()
        }
    var selected: String
        get() = selections.firstOrNull() ?: ""
        set(value) { selections = listOf(value) }
    internal fun reset() {
        localText = item.inputProps?.defaultValue ?: ""
        localChoices = if (item.multiple) initial else initial.take(1)
        setSkip(item.defaultSkipped)
    }
}

internal fun UiScope.questionBody(q: QuestionScope, title: (UiScope.() -> Unit)?,
    description: (UiScope.() -> Unit)?, content: (UiScope.() -> Unit)?) {
    val item = q.item
    val slots = q.templates
    when {
        title != null -> title()
        slots.renderTitle != null -> Dynamic { slots.renderTitle.invoke(this, q) }
        else -> Label(item.title).style { Height(22f).FontSize(16f).FontWeight(600) }
    }
    val label = q.overrides.renderLabel ?: slots.renderLabel
    if (label != null) Dynamic { label(q) } else if (item.label != null) Label(item.label)
    when {
        description != null -> description()
        slots.renderDescription != null -> Dynamic { slots.renderDescription.invoke(this, q) }
        item.description != null -> Label(item.description, muted = true)
    }
    if (content != null) { content(); return }
    val renderChoice = q.overrides.renderChoice ?: slots.renderChoice
    if (item.choices.isNotEmpty()) {
        val options = item.choices.mapIndexed { i, choice ->
            val scope = ChoiceScope(q, choice, i)
            Option(choice.value, choice.label, scope.disabled, renderLabel = {
                if (renderChoice != null) Dynamic { renderChoice(scope) }
                else VStack(2) {
                    Label(choice.label)
                    if (choice.description != null) Label(choice.description, muted = true)
                }
            })
        }
        if (item.multiple) CheckboxGroup(q::selections, options).id(item.name)
        else RadioGroup(q::selected, options).id(item.name)
    }
    if (item.inputProps != null || item.choices.isEmpty()) {
        val draw = q.overrides.renderInput ?: slots.renderInput
        if (draw != null) draw(q) else {
            val props = item.inputProps ?: QuestionInput()
            QuestionnaireInput(q::text, placeholder = props.placeholder, disabled = props.disabled || item.disabled,
                type = props.type).id(if (item.choices.isEmpty()) item.name else item.name + "-input").Configure { field ->
                props.configure?.invoke(field)
            }
        }
    }
}
