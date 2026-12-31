package shadcn

import System.Globalization.CultureInfo
import WowUI.Core.*
import WowUI.Lucide.Icons.LucideAsterisk
import WowUI.Lucide.Icons.LucideIcon
import WowUI.Reactive.ReactiveScheduler
import kotlin.clr.ClrRef

internal fun checkRule(name: String, argument: String, text: String): Boolean {
    val value = text.trim()
    if (name == "required") return value.isNotEmpty()
    if (value.isEmpty()) return true
    val length = argument.trim().toIntOrNull() ?: 0
    return when (name) {
        "email" -> Interop.Email(value)
        "url" -> Interop.AbsoluteUri(value)
        "length" -> text.length == length
        "min" -> text.length >= length
        "max" -> text.length <= length
        "digits" -> value.length == length && value.all { System.Char.IsAsciiDigit(it) }
        "numeric" -> value.all { System.Char.IsAsciiDigit(it) }
        "integer" -> value.toLongOrNull() != null
        "decimal",
        "min_value",
        "max_value" -> {
            val number = Interop.InvariantDouble(value) ?: return false
            if (!number.isFinite()) return false
            if (name == "decimal") return true
            val bound = Interop.InvariantDouble(argument) ?: return false
            if (name == "min_value") number >= bound else number <= bound
        }
        "alpha" -> value.all { System.Char.IsLetter(it) }
        "alpha_num" -> value.all { System.Char.IsLetterOrDigit(it) }
        "is",
        "confirmed" -> value == argument
        "is_not" -> value != argument
        "one_of" -> value in argument.split(',')
        "regex" ->
            System.Text.RegularExpressions.Regex.IsMatch(
                value,
                argument,
                System.Text.RegularExpressions.RegexOptions.None,
                System.TimeSpan.FromMilliseconds(100L),
            )
        else -> throw System.ArgumentException("Unknown validation rule: $name")
    }
}

internal class FieldLayout(horizontal: Boolean, private val labelWidth: Int, private val responsive: Boolean) :
    Container() {
    internal val Responsive: Boolean
        get() = responsive

    internal var Horizontal: Boolean = !responsive && horizontal
    internal val Wide: Boolean
        get() = HostArena.GetBoxModel(RootNode).ContentBox.Width >= 448f

    internal val LabelWidth: Int
        get() = labelWidth

    protected override fun OnMounted() {
        super.OnMounted()
        // Nested components can finish mounting before their parent has a RootNode.
        for (field in HostArena.mounted().filterIsInstance<shadcn.Field>().toTypedArray()) {
            field.AttachLayout(this)
        }
        if (Responsive)
            WatchAnimationFrames({ _ ->
                Horizontal = Wide
                for (field in
                    HostArena.mounted()
                        .filterIsInstance<shadcn.Field>()
                        .filter { f -> f.LayoutGroup == this }
                        .toTypedArray()) {
                    field.OnParametersUpdated()
                }
            }) {
                Horizontal != Wide
            }
    }

    protected override fun Update(theme: ShadTheme) {
        region(RootNode, theme, 12f)
    }
}

class Field : ShadComponent() {
    var ValidateOnModelUpdate: Boolean = false
    var KeepValue: Boolean? = null
    var ModelValue: Any? = null
    var RestoreValue: System.Action1<Any?>? = null
    var ResetValue: System.Action? = null
    internal val LayoutGroup: FieldLayout?
        get() = _layout

    val IsHorizontal: Boolean
        get() = Horizontal || _layout?.Horizontal == true

    var Label: String = ""
    var Description: String? = null
    var Error: String? = null
    var Horizontal: Boolean = false
    var Validator: System.Func1<String?>? = null
    var ControlId: String? = null
    var Errors: Array<String> = emptyArray()
    var ValidateOnBlur: Boolean = false
    var ValidateOnInput: Boolean = false
    var ValidateOnChange: Boolean = false
    var Bails: Boolean = true
    var Rules: Array<System.Func1<String?>> = emptyArray()
    var ValidateOnMount: Boolean = false
    var Standalone: Boolean = false
    var Touched: Boolean = false
    var LabelWidth: Int = 0

    var AsyncRule: System.Action1<ValidationRequest>? = null
    val Pending: Boolean
        get() = _validation != null

    var SchemaErrors: Array<String> = emptyArray()
        internal set

    val Messages: Array<String>
        get() = messages()

    companion object {
        fun CreateSet(horizontal: Boolean, labelWidth: Int, responsive: Boolean): Container =
            FieldLayout(horizontal, labelWidth, responsive)

        fun CheckRule(name: String, argument: String, text: String): Boolean = checkRule(name, argument, text)
    }

    private var _lastModel: Any? = null
    private var _hasModel = false
    private var _layout: shadcn.FieldLayout? = null
    private lateinit var _required: LucideIcon
    private var _labelRow = NodeId.None
    private var _label = NodeId.None
    private var _body = NodeId.None
    private var _description = NodeId.None
    private var _error = NodeId.None
    private var _validation: shadcn.ValidationRequest? = null
    private var _aborted: System.Action? = null

    internal fun CancelValidation() {
        _validation?.Cancel()
        _validation = null
        val aborted = _aborted
        _aborted = null
        aborted?.invoke()
    }

    protected override fun OnUnmounting() {
        CancelValidation()
        super.OnUnmounting()
    }

    fun Validate(): Boolean = Validate(null, null)

    internal fun Validate(completed: System.Action1<Boolean>?, aborted: System.Action?): Boolean {
        CancelValidation()
        if (AsyncRule != null) Errors = emptyArray<String>()
        var valid = ValidateRules()
        if (AsyncRule == null || !valid && Bails) {
            completed?.invoke(valid)
            return valid
        }
        _aborted = aborted
        _validation =
            shadcn.ValidationRequest(
                Window?.Scheduler ?: ReactiveScheduler.Current,
                { result ->
                    _validation = null
                    _aborted = null
                    Errors = arrayOf<String>(*Errors, *result.All)
                    valid = valid and result.Valid
                    OnParametersUpdated()
                    completed?.invoke(valid)
                },
            )
        val request = checkNotNull(_validation)
        try {
            AsyncRule?.invoke(request)
        } catch (ex: System.Exception) {
            request.Reject(ex.Message)
        }
        return !Pending && valid
    }

    private fun messages(): Array<String> =
        (listOfNotNull(Error) + Errors.toList() + SchemaErrors.toList())
            .filter { it.isNotEmpty() }
            .distinct()
            .toTypedArray()

    internal fun AttachLayout(layout: FieldLayout) {
        if (_layout == layout || FindAncestor<shadcn.FieldLayout>() != layout) return
        _layout = layout
        OnParametersUpdated()
    }

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        _labelRow = CreateChild(ctx, root, PartId("label-row"))
        _required = MountPartIcon(ctx, _labelRow, d, "required", LucideAsterisk.Data, 12f)
        _label = MountPart(ctx, _labelRow, d, "label", Label, PartId("label"))
        HostArena.AddEventListener(
            _labelRow,
            EventKind.Click,
            { e -> if (ControlId != null) focusControl(ControlId!!) },
        )
        _body = CreateChild(ctx, root, PartId("body"))
        if (!MountSlot("control", ctx, _body, d)) MountSlot(ctx, _body, d)
        HostArena.AddEventListener(
            _body,
            EventKind.Blur,
            { e ->
                Touched = true
                if (ValidateOnBlur) Validate()
            },
            true,
        )
        fun afterChange(e: RoutedEvent) {
            if (!(if (e.Kind == EventKind.TextInput) ValidateOnInput else ValidateOnChange)) return
            val held = RootNode
            (Window?.Scheduler ?: ReactiveScheduler.Current).PostToFrame({
                if (!held.IsNone && held == RootNode) Validate()
            })
        }
        HostArena.AddEventListener(_body, EventKind.TextInput, { p0 -> afterChange(p0) }, true)
        HostArena.AddEventListener(_body, EventKind.Click, { p0 -> afterChange(p0) }, true)
        _description = MountPart(ctx, _body, d, "description", Description, PartId("description"))
        _error = MountPart(ctx, _body, d, "error", "", PartId("error"))
    }

    protected override fun OnMounted() {
        _layout = FindAncestor<shadcn.FieldLayout>()
        _hasModel = false
        super.OnMounted()
        if (ValidateOnMount) Validate()
    }

    internal fun ValidateRules(): Boolean {
        if (Validator != null) Error = Validator!!.invoke()
        if (Rules.size != 0) {
            val errors = System.Collections.Generic.List<String>()
            for (rule in Rules) {
                val message = rule()
                if (message.isNullOrEmpty()) continue
                errors.Add(message)
                if (Bails) break
            }
            Errors = errors.ToArray()
        }
        OnParametersUpdated()
        return Error.isNullOrEmpty() && Errors.size == 0
    }

    protected override fun Update(theme: ShadTheme) {
        val changed = _hasModel && _lastModel != ModelValue
        _hasModel = true
        _lastModel = ModelValue
        if (changed) {
            CancelValidation()
            SchemaErrors = emptyArray<String>()
            if (!Standalone) FindAncestor<shadcn.Form>()?.InvalidateValidation()
        }
        if (changed && ValidateOnModelUpdate) {
            Validate()
            return
        }
        val horizontal = IsHorizontal
        val labelWidth = if (LabelWidth != 0) LabelWidth else _layout?.LabelWidth ?: 0
        StyleNode(RootNode) { s -> (if (horizontal) s.FlexRow() else s.FlexColumn()).Gap(8f) }
        StyleNode(_body) { s -> s.FlexColumn().Gap(6f).FlexGrow(if (horizontal) 1f else 0f) }
        StyleNode(_labelRow) { s ->
            s.FlexRow().AlignCenter().Gap(4f)
            if (horizontal && labelWidth > 0) s.Width(labelWidth.toFloat())
        }
        ShowNode(_required.RootNode, Required)
        _required.Color = theme.Destructive
        SetPartText(_label, Label)
        textStyle(_label, theme.Foreground, theme.labelSize, theme.labelWeight)
        SetPartText(_description, Description)
        textStyle(_description, theme.MutedForeground, 13f)
        val displayed = Messages
        SetPartText(_error, displayed.joinToString("\n"))
        textStyle(_error, theme.Destructive, 13f)
        ShowNode(_error, displayed.size > 0 || HasSlot("error") && Error == null)
    }
}

class Form : ShadControl() {
    var InitialError: System.Func2<String, String?>? = null
    var InitiallyTouched: System.Func2<String, Boolean>? = null
    var KeepValues: Boolean = true
    var SubmitLabel: String? = null
    var ValidateOnMount: Boolean = false
    var OnReset: System.Action? = null

    var Validate: System.Func1<Boolean>? = null
    var OnSubmit: System.Action? = null
    var OnInvalid: System.Action? = null
    protected override val Tag: ElementTag
        get() = ElementTag.Div

    var SchemaValue: Any? = null
        set(value) {
            if (field != value) {
                field = value
                InvalidateValidation()
            }
        }

    var ValidationSchema: System.Action1<ValidationRequest>? = null
    var Pending: Boolean = false
        internal set

    var SchemaErrors: Array<String> = emptyArray()
        internal set

    private data class SavedField(val error: String?, val touched: Boolean, val value: Any?)

    private fun containsNode(node: NodeId): Boolean {
        var parent = node
        while (!parent.IsNone && parent != RootNode) parent = HostArena.GetTopology(parent).Parent
        return !parent.IsNone
    }

    private fun fields(): List<Field> =
        HostArena.mounted().filterIsInstance<Field>().filter { !it.Standalone && containsNode(it.RootNode) }

    fun SubmittedValues(): System.Collections.Generic.IReadOnlyDictionary<String, Array<String>> {
        val values = System.Collections.Generic.Dictionary<String, Array<String>>()
        for (control in HostArena.mounted().filterIsInstance<ShadControl>()) {
            val key = control.Name
            if (key.isNullOrEmpty() || control.Disabled || !containsNode(control.RootNode)) continue
            val field =
                when (control) {
                    is Select -> control.SubmittedValues
                    is ShadTextField -> arrayOf(control.Value)
                    is ShadCheckable -> if (control.Checked) arrayOf(control.Value ?: "on") else emptyArray()
                    is InputOtp -> arrayOf(control.Value)
                    is TagsInput -> control.Value
                    is NumberField -> arrayOf(Interop.FormatDouble(control.Value, null, CultureInfo.InvariantCulture))
                    else -> emptyArray()
                }
            if (field.isEmpty()) continue
            values[key] = if (values.ContainsKey(key)) values[key] + field else field.copyOf()
        }
        return values
    }

    private val _remembered = mutableMapOf<String, SavedField>()
    private var _submit = NodeId.None
    private var _schema: shadcn.ValidationRequest? = null
    private var _pass = 0
    private var _validating: Array<shadcn.Field> = emptyArray()

    fun InvalidateValidation() {
        ++_pass
        val fields = _validating
        _validating = emptyArray<shadcn.Field>()
        for (field in fields) {
            field.CancelValidation()
        }
        _schema?.Cancel()
        _schema = null
        SchemaErrors = emptyArray<String>()
        Pending = false
    }

    protected override fun OnUnmounting() {
        InvalidateValidation()
        super.OnUnmounting()
    }

    fun ValidateAll(): Boolean = runValidation(null)

    fun Submit(): Boolean = Submit(null)

    fun Submit(completed: System.Action1<Boolean>?): Boolean {
        if (Disabled || RootNode.IsNone) return false
        return runValidation { valid ->
            if (valid) OnSubmit?.invoke() else OnInvalid?.invoke()
            completed?.invoke(valid)
        }
    }

    private fun runValidation(done: System.Action1<Boolean>?): Boolean {
        InvalidateValidation()
        val pass = _pass
        _validating = fields().toTypedArray()
        val fields = _validating
        var remaining = fields.size + 1
        var valid = true
        Pending = true
        fun collect(ok: Boolean) {
            if (_pass != pass) return
            valid = valid and ok
            if (--remaining > 0) return
            Pending = false
            _validating = emptyArray<shadcn.Field>()
            done?.invoke(valid)
        }
        for (field in fields) {
            field.SchemaErrors = emptyArray<String>()
            field.Validate({ p0 -> collect(p0) }, { if (_pass == pass) InvalidateValidation() })
        }
        valid = valid and (Validate?.invoke() ?: true)
        if (ValidationSchema == null) collect(true)
        else {
            _schema =
                shadcn.ValidationRequest(
                    Window?.Scheduler ?: ReactiveScheduler.Current,
                    handler@{ result ->
                        if (_pass != pass) return@handler
                        _schema = null
                        SchemaErrors = result.All
                        for (field in fields) {
                            if (field.RootNode.IsNone) continue
                            field.SchemaErrors = result.For(field.Name ?: (field.ControlId ?: ""))
                            field.OnParametersUpdated()
                        }
                        collect(result.Valid)
                    },
                )
            val request = checkNotNull(_schema)
            try {
                ValidationSchema?.invoke(request)
            } catch (ex: System.Exception) {
                request.Reject(ex.Message)
            }
        }
        return _pass == pass && !Pending && valid
    }

    fun Reset() {
        InvalidateValidation()
        _remembered.clear()
        OnReset?.invoke()
        for (field in fields()) {
            field.CancelValidation()
            field.SchemaErrors = emptyArray<String>()
            field.ResetValue?.invoke()
            field.Touched = false
            field.Error = null
            field.Errors = emptyArray<String>()
            field.OnParametersUpdated()
        }
    }

    protected override fun OnMounted() {
        super.OnMounted()
        val arena = HostArena
        fun register(owner: NodeArena, component: WowComponent) {
            val field = component as? shadcn.Field
            if (field != null && field.Name != null && fields().contains(field)) initialize(field)
        }
        fun remember(owner: NodeArena, component: WowComponent) {
            val field = component as? shadcn.Field
            if (field != null && !field.Standalone && field.Name != null && !field.RootNode.IsNone) {
                var node = field.RootNode
                while (!node.IsNone && node != RootNode) {
                    node = owner.GetTopology(node).Parent
                }
                if (node != RootNode) return
                if (Pending) InvalidateValidation()
                val name = field.Name ?: return
                if (field.KeepValue ?: KeepValues) {
                    _remembered[name] = SavedField(field.Error, field.Touched, field.ModelValue)
                } else {
                    _remembered.remove(name)
                }
            }
        }
        for (field in fields()) {
            initialize(field)
        }
        val mounting = arena.ComponentMounted.subscribe { p0, p1 -> register(p0, p1) }
        val unmounting = arena.ComponentUnmounting.subscribe { p0, p1 -> remember(p0, p1) }
        AddDisposable(
            ActionDisposable({
                mounting.close()
                unmounting.close()
            })
        )
        if (ValidateOnMount) ValidateAll()
    }

    private fun initialize(field: shadcn.Field) {
        val name = field.Name ?: field.Id
        if (name == null) return
        val saved = if (field.KeepValue ?: KeepValues) _remembered[name] else null
        if (saved != null) {
            field.RestoreValue?.invoke(saved.value)
            field.Error = saved.error
            field.Touched = saved.touched
        } else {
            field.Error = field.Error ?: InitialError?.invoke(name)
            field.Touched = InitiallyTouched?.invoke(name) == true
        }
        field.OnParametersUpdated()
    }

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        MountSlot(ctx, root, d)
        if (SubmitLabel != null) _submit = CreateAction(ctx, root, "submit", SubmitLabel!!) { Submit() }
        HostArena.AddEventListener(
            root,
            EventKind.KeyDown,
            { e ->
                if (
                    !e.IsDefaultPrevented &&
                        Interop.Key(e.KeyCode) == VirtualKey.Enter &&
                        HostArena.GetTag(e.Target) == ElementTag.Input
                ) {
                    ConsumeEvent(e)
                    Submit()
                }
            },
        )
    }

    protected override fun Update(theme: ShadTheme) {
        region(RootNode, theme, 14f)
        if (_submit.IsNone) return
        HostArena.SetText(_submit, SubmitLabel)
        actionStyle(_submit, true)
    }
}
