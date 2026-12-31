package shadcn

import System.Globalization.CultureInfo
import System.Globalization.ISOWeek
import System.Globalization.NumberStyles
import System.Math
import WowUI.Controls.OverlayPositioner
import WowUI.Controls.TextEditModel
import WowUI.Core.*
import WowUI.Layout.TextMeasureRequest
import WowUI.Lucide.Icons.LucideX
import WowUI.Platform.Abstractions.InputServicesAmbient
import WowUI.Platform.Abstractions.TextInputActionKind
import WowUI.Platform.Abstractions.TextInputKeyboardType
import WowUI.Platform.Abstractions.TextInputOptions
import WowUI.Style.ColorRgba
import WowUI.Style.CssOverflowWrap
import WowUI.Style.CssWhiteSpace
import WowUI.Style.CssWordBreak
import WowUI.Style.Optional
import kotlin.clr.ClrRef

internal fun inputHints(
    type: InputType,
    masked: Boolean,
    multiline: Boolean,
    readOnly: Boolean,
    otp: Boolean = false,
): TextInputOptions {
    val keyboard =
        when {
            masked -> TextInputKeyboardType.Password
            multiline -> TextInputKeyboardType.Multiline
            else ->
                when (type) {
                    InputType.Email -> TextInputKeyboardType.Email
                    InputType.Tel -> TextInputKeyboardType.Phone
                    InputType.Url -> TextInputKeyboardType.Url
                    InputType.Search -> TextInputKeyboardType.Search
                    InputType.Number -> if (otp) TextInputKeyboardType.Number else TextInputKeyboardType.Decimal
                    InputType.Time,
                    InputType.Date,
                    InputType.DateTimeLocal,
                    InputType.Month,
                    InputType.Week -> TextInputKeyboardType.Number
                    else -> TextInputKeyboardType.Text
                }
        }
    val action =
        when (keyboard) {
            TextInputKeyboardType.Search -> TextInputActionKind.Search
            TextInputKeyboardType.Url -> TextInputActionKind.Go
            TextInputKeyboardType.Multiline -> TextInputActionKind.NewLine
            else -> TextInputActionKind.Done
        }
    val natural = !otp && (keyboard == TextInputKeyboardType.Text || keyboard == TextInputKeyboardType.Multiline)
    return TextInputOptions(keyboard, action, natural, natural, readOnly)
}

@kotlin.clr.ClrEnum
enum class InputType(value: Int) {
    Text(0),
    Password(1),
    Search(2),
    Email(3),
    Url(4),
    Tel(5),
    Number(6),
    Date(7),
    DateTimeLocal(8),
    Month(9),
    Week(10),
    Time(11),
    Color(12),
}

class Input : ShadTextField() {
    var OnSubmit: System.Action? = null

    protected override fun Submit() {
        OnSubmit?.invoke()
    }
}

class Textarea : ShadTextField() {
    protected override val Multiline: Boolean
        get() = true
}

abstract class ShadTextField : ShadControl() {
    var Value: String = ""
    var Placeholder: String = ""
    var ReadOnly: Boolean = false
    var Invalid: Boolean = false
    var ValueChanged: System.Action1<String>? = null
    var Prefix: String? = null
    var Suffix: String? = null
    var Top: String? = null
    var Bottom: String? = null
    var ShowCount: Boolean = false
    var Clearable: Boolean = false
    var OnClear: System.Action? = null
    var BeforeClear: System.Func1<Boolean>? = null
    var BeforeInput: System.Func2<String, Boolean>? = null
    var ClearLabel: String? = null
    var MaxLength: Int? = null
    var MinLength: Int = 0
    var Rows: Int = 3
    var Autosize: Boolean = false
    var MaxRows: Int = 10
    var Wrap: Boolean = true
    var Password: Boolean = false
    var Borderless: Boolean = false
    var Pattern: String? = null
    var Columns: Int = 0
    var Width: Float = 0f
    var Height: Float = 0f
    var Type: InputType = shadcn.InputType.Text
    val Masked: Boolean
        get() = Password || Type == shadcn.InputType.Password

    val Valid: Boolean
        get() = valid()

    var InputChanged: System.Action1<String>? = null
    var Committed: System.Action1<String>? = null
    var Cancelled: System.Action? = null
    var InvalidInput: System.Action? = null
    var Copied: System.Action? = null
    var Cut: System.Action? = null
    var Pasted: System.Action? = null
    var SelectionChanged: System.Action? = null
    var InputNode: NodeId = NodeId.None
        internal set

    protected override val EventTarget: NodeId
        get() = InputNode

    internal val HasPicker: Boolean
        get() = hasPicker()

    val KeyboardOptions: TextInputOptions
        get() = keyboardOptions()

    protected override val Tag: ElementTag
        get() = tag()

    protected open val Multiline: Boolean
        get() = false

    private fun validType(): Boolean {
        val text = Value
        if (text.isEmpty()) return true
        return when (Type) {
            InputType.Number -> Interop.InvariantDouble(text)?.isFinite() == true
            InputType.Email -> Interop.Email(text)
            InputType.Url -> Interop.AbsoluteUri(text)
            InputType.Date -> Interop.Date(text)
            InputType.Month -> Interop.Date("$text-01")
            InputType.Time -> Interop.Clock(text)
            InputType.DateTimeLocal -> Interop.LocalDateTime(text)
            InputType.Color -> text.length == 7 && text[0] == '#' && text.drop(1).all { System.Uri.IsHexDigit(it) }
            InputType.Week -> {
                if (text.length != 8 || text.substring(4, 6) != "-W") return false
                val year = text.take(4).toIntOrNull() ?: return false
                val week = text.takeLast(2).toIntOrNull() ?: return false
                year in 1..9999 && week in 1..ISOWeek.GetWeeksInYear(year)
            }
            else -> true
        }
    }

    private lateinit var _edit: TextEditModel
    private var _settingValue = false
    private var _editing = false
    private var _focusedValue = ""
    private var _top = NodeId.None
    private var _bottom = NodeId.None
    private var _prefix = NodeId.None
    private var _suffix = NodeId.None
    private var _count = NodeId.None
    private var _row = NodeId.None
    private var _clear: ConditionalSlot? = null
    private var _picker: shadcn.InputPicker? = null
    private var _measuredWidth = 0f

    fun SetControlValue(value: String) {
        if (Disabled || ReadOnly || RootNode.IsNone) return
        _edit.SetText(value, true)
    }

    protected open fun Submit() {}

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        InputNode = root
        if (HostArena.GetTag(root) == ElementTag.Div) {
            _top = MountPart(ctx, root, d, "top", Top, "shad-input-top")
            _row = CreateChild(ctx, root, "shad-input-row")
            _bottom = MountPart(ctx, root, d, "bottom", Bottom, "shad-input-bottom")
            _prefix = MountPart(ctx, _row, d, "prefix", Prefix, "shad-input-prefix")
            InputNode =
                CreateChild(
                    ctx,
                    _row,
                    "${Id ?: GetDebugTypeName()}-control",
                    if (HasSlot("control")) ElementTag.Div else ElementTag.Input,
                )
            MountSlot("control", ctx, InputNode, d)
            _suffix = MountPart(ctx, _row, d, "suffix", Suffix, "shad-input-suffix")
            _count = MountPart(ctx, _row, d, "count", if (ShowCount) "" else null, "shad-input-count")
            if (HasPicker)
                _picker = ctx.value.MountChild(shadcn.InputPicker(this).also { it.Id = PartId("picker") }, _row, d)
            if (Clearable) {
                _clear = ConditionalSlot(HostArena, _row)
                Interop.Own(d, _clear!!)
            }
        }
        _edit = TextEditModel(Value, Multiline).also { it.MaxLength = MaxLength }
        HostArena.AddEventListener(InputNode, EventKind.Focus, { e -> _focusedValue = Value })
        HostArena.AddEventListener(
            InputNode,
            EventKind.Blur,
            { e ->
                if (_focusedValue != Value) Committed?.invoke(Value)
                if (!Valid) InvalidInput?.invoke()
            },
        )
        watchInteraction(InputNode)
        _edit.TextChanged.subscribe handler@{
            if (_settingValue) return@handler
            Value = _edit.Text
            OnParametersUpdated()
            InputChanged?.invoke(Value)
            ValueChanged?.invoke(Value)
        }
        _edit.SelectionChanged.subscribe handler@{
            if (RootNode.IsNone || InputNode.IsNone) return@handler
            syncCaret()
            if (!_settingValue) SelectionChanged?.invoke()
        }
        _edit.CompositionChanged.subscribe { OnParametersUpdated() }
        if (HasSlot("control")) return
        val ime = InputServicesAmbient.TryGetImeBridge(HostArena)
        if (ime != null) Interop.Own(d, _edit.AttachImeBridge(ime, { CaretRect() }) { _editing })
        HostArena.AddEventListener(
            InputNode,
            EventKind.TextInput,
            handler@{ e ->
                if (Disabled || ReadOnly || e.IsDefaultPrevented) return@handler
                if (BeforeInput?.invoke(e.Text ?: "") == false) {
                    ConsumeEvent(e)
                    return@handler
                }
                if (e.IsIncrementalTextInput) _edit.HandleTextInput(e.Text ?: "") else _edit.SetText(e.Text, true)
                ConsumeEvent(e)
            },
        )
        HostArena.AddEventListener(
            InputNode,
            EventKind.KeyDown,
            handler@{ e ->
                if (Disabled || _edit.IsComposing || e.IsDefaultPrevented) return@handler
                val key = Interop.Key(e.KeyCode)
                if (
                    _picker != null && key == VirtualKey.Down && (e.Modifiers and KeyModifiers.Alt) != KeyModifiers.None
                ) {
                    ConsumeEvent(e)
                    _picker!!.SetOpen(true)
                    return@handler
                }
                if (key == VirtualKey.Escape && Cancelled != null) {
                    ConsumeEvent(e)
                    Cancelled!!.invoke()
                    return@handler
                }
                if (
                    !ReadOnly &&
                        (key == VirtualKey.Up || key == VirtualKey.Down) &&
                        Step(if (key == VirtualKey.Up) 1 else -1)
                ) {
                    ConsumeEvent(e)
                    return@handler
                }
                if (!Multiline && key == VirtualKey.Enter) {
                    if ((this is shadcn.Input && this.OnSubmit == null)) return@handler
                    ConsumeEvent(e)
                    Submit()
                    return@handler
                }
                val shortcut = (e.Modifiers and (KeyModifiers.Control or KeyModifiers.Meta)) != KeyModifiers.None
                if (shortcut && Masked && (key == VirtualKey.C || key == VirtualKey.X)) {
                    ConsumeEvent(e)
                    return@handler
                }
                if (_edit.HandleKeyDown(key, e.Modifiers, InputServicesAmbient.TryGetClipboard(HostArena))) {
                    ConsumeEvent(e)
                    if (shortcut && key == VirtualKey.C) Copied?.invoke()
                    if (shortcut && key == VirtualKey.X) Cut?.invoke()
                    if (shortcut && key == VirtualKey.V) Pasted?.invoke()
                }
            },
        )
        HostArena.AddEventListener(
            InputNode,
            EventKind.PointerDown,
            handler@{ e ->
                val measurer = InputServicesAmbient.TryGetTextMeasurer(HostArena)
                if (Disabled || measurer == null) return@handler
                val box = HostArena.GetBoxModel(InputNode)
                val rect = OverlayPositioner.ComputeNodeViewportRect(HostArena, InputNode)
                val x = e.PointerX - rect.X - box.Border.Left - box.Padding.Left
                val y = e.PointerY - rect.Y - box.Border.Top - box.Padding.Top
                val size = HostArena.GetVisualStyle(InputNode).FontSize
                val extend = (e.Modifiers and KeyModifiers.Shift) != KeyModifiers.None
                if (Multiline && _edit.Text.contains('\n')) {
                    val lines = _edit.Text.split('\n')
                    val line = Math.Clamp(((y / (size * 1.4f))).toInt(), 0, lines.size - 1)
                    var index = TextEditModel(lines[line]).HitTestCaretIndex(measurer, x, size)
                    for (i in 0 until line) {
                        index += lines[i].length + 1
                    }
                    _edit.SetSelection(if (extend) _edit.SelectionAnchor else index, index)
                } else _edit.MoveCaretToX(measurer, x, size, extend)
            },
        )
    }

    fun Step(delta: Int): Boolean {
        if (ReadOnly || Disabled || RootNode.IsNone || Masked || delta == 0) return false
        val caret = _edit.CaretIndex
        val culture = CultureInfo.InvariantCulture
        var date = System.DateTime.Today
        val valid = Value.length > 0 && validType()
        var next: String
        try {
            when {
                Type == shadcn.InputType.Number -> {
                    next = Interop.DecimalStep(Value, delta, culture)
                }
                Type == shadcn.InputType.Week -> {
                    if (valid)
                        date =
                            ISOWeek.ToDateTime(
                                System.Int32.Parse(Value.substring(0, 4), culture),
                                System.Int32.Parse(Value.substring(6), culture),
                                System.DayOfWeek.Monday,
                            )
                    date = date.AddDays(7.0 * delta)
                    next = Interop.Week(ISOWeek.GetYear(date), ISOWeek.GetWeekOfYear(date))
                }
                Type == shadcn.InputType.Month ||
                    Type == shadcn.InputType.Date ||
                    Type == shadcn.InputType.DateTimeLocal ||
                    Type == shadcn.InputType.Time -> {
                    if (valid)
                        date =
                            System.DateTime.Parse(if (Type == shadcn.InputType.Month) Value + "-01" else Value, culture)
                    val time = if (Type == shadcn.InputType.Time) caret else caret - 11
                    date =
                        if (Type == shadcn.InputType.Time || Type == shadcn.InputType.DateTimeLocal && time >= 0)
                            if (time <= 2) date.AddHours(delta.toDouble())
                            else if (time <= 5) date.AddMinutes(delta.toDouble()) else date.AddSeconds(delta.toDouble())
                        else if (caret <= 4 && valid) date.AddYears(delta)
                        else if (Type == shadcn.InputType.Month || caret <= 7 && valid) date.AddMonths(delta)
                        else date.AddDays(delta.toDouble())
                    val clock =
                        if (Value.contains('.')) "HH:mm:ss.fff"
                        else if (Value.count { ch -> ch == ':' } > 1) "HH:mm:ss" else "HH:mm"
                    next =
                        date.ToString(
                            when {
                                Type == shadcn.InputType.Month -> "yyyy-MM"
                                Type == shadcn.InputType.Date -> "yyyy-MM-dd"
                                Type == shadcn.InputType.Time -> clock
                                else -> "yyyy-MM-dd'T'" + clock
                            },
                            culture,
                        )
                }
                Type == shadcn.InputType.Color -> {
                    val color = if (valid) Value else "#000000"
                    val start = 1 + 2 * Math.Clamp((caret - 2) / 2, 0, 2)
                    val channel = System.Int32.Parse(color.substring(start, start + 2), NumberStyles.HexNumber, culture)
                    next =
                        color.substring(0, start) +
                            Interop.Hex(Math.Clamp(channel.toLong() + delta, 0L, 255L)) +
                            color.substring((start + 2))
                }
                else -> {
                    return false
                }
            }
        } catch (_: System.ArgumentOutOfRangeException) {
            return true
        } catch (_: System.OverflowException) {
            return true
        }
        if (BeforeInput?.invoke(next) == false) return true
        _edit.SetText(next, true)
        if (valid) _edit.SetSelection(Math.Min(caret, _edit.Text.length), Math.Min(caret, _edit.Text.length))
        return true
    }

    private fun clearButton(
        ctx: ClrRef<ComponentMountContext>,
        parent: NodeId,
        before: NodeId,
        disposables: ClrRef<DisposableBag>,
    ) {
        val button = ctx.value.CreateElement(ElementTag.Button, "${Id ?: GetDebugTypeName()}-clear")
        ctx.value.AttachChild(parent, button, before)
        MountPartIcon(ctx, button, disposables, "clear-icon", LucideX.Data, 14f)
        ApplyControlState(button, SemanticsRole.Button, ClearLabel ?: local("清空", "Clear"))
        StyleNode(button) { s -> s.FlexRow().JustifyCenter().AlignCenter().Width(20f).Height(20f).FontSize(16f) }
        activate(
            button,
            handler@{
                if (ReadOnly || BeforeClear?.invoke() == false) return@handler
                Window?.Focus?.Focus(InputNode)
                _edit.SetText("", true)
                OnClear?.invoke()
            },
        )
    }

    private fun syncCaret() {
        val caret = _edit.DisplayCaretIndex
        TextInputStateTable.For(HostArena)
            .UpdateCaretAndSelection(
                HostArena,
                InputNode,
                caret,
                if (_edit.IsComposing) caret else _edit.SelectionStart,
                if (_edit.IsComposing) caret else _edit.SelectionEnd,
                _edit.DisplayText.length == 0 && Placeholder.length != 0,
                ReadOnly || Disabled,
            )
    }

    protected override fun Update(theme: ShadTheme) {
        _edit.IsReadOnly = ReadOnly || Disabled
        _edit.MaxLength = MaxLength
        Interop.Options(HostArena, InputNode, KeyboardOptions)
        if (_picker != null) {
            _picker!!.Disabled = Disabled || ReadOnly
            _picker!!.Theme = theme
            _picker!!.OnParametersUpdated()
        }
        var columnWidth =
            if (Columns > 0)
                InputServicesAmbient.TryGetTextMeasurer(HostArena)?.let {
                    Interop.Measure(it, TextMeasureRequest("0", theme.metrics.text)).Width
                } ?: 0f
            else 0f
        if (columnWidth <= 0f) columnWidth = theme.metrics.text * 0.56f
        var lineCount = Math.Max(1, Rows)
        if (Multiline && Autosize) {
            val width = if (Width > 0f) Width else HostArena.GetBoxModel(RootNode).BorderBox.Width
            var available = Math.Max(1f, width - 2f * (theme.metrics.padding.normal + 1f))
            if (width <= 0f && Columns > 0) available = Columns * columnWidth
            val measure = InputServicesAmbient.TryGetTextMeasurer(HostArena)
            var lines = 0
            for (line in Value.split('\n')) {
                val request =
                    TextMeasureRequest(
                        line,
                        theme.metrics.text,
                        available,
                        400,
                        1.4f,
                        null,
                        0f,
                        CssWordBreak.Normal,
                        CssOverflowWrap.Anywhere,
                    )
                lines +=
                    if (Wrap && available > 1f && measure != null)
                        Math.Max(1, Interop.Measure(measure, request).LineCount)
                    else 1
            }
            lineCount = Math.Clamp(lines, lineCount, Math.Max(lineCount, MaxRows))
        }
        val textHeight = Math.Max(32f, System.MathF.Ceiling(lineCount * theme.metrics.text * 1.4f) + 5f)
        val editing = !_edit.IsReadOnly && IsNodeFocused(InputNode)
        val ime = InputServicesAmbient.TryGetImeBridge(HostArena)
        if (_editing != editing && (ime != null)) {
            _editing = editing
            if (editing) ime.BeginTextInput(CaretRect())
            else {
                _edit.EndComposition()
                ime.EndTextInput()
            }
        }
        if (_edit.Text != Value) {
            _settingValue = true
            try {
                _edit.SetText(Value)
            } finally {
                _settingValue = false
            }
        }
        val empty = _edit.DisplayText.length == 0
        val display = if (Masked) "•".repeat(_edit.DisplayText.length) else _edit.DisplayText
        if (!HasSlot("control")) HostArena.SetText(InputNode, if (empty) Placeholder else display)
        ApplyControlState(
            InputNode,
            SemanticsRole.TextBox,
            AriaLabel ?: Placeholder,
            null,
            if (Masked) display else _edit.Text,
        )
        val decorated = RootNode != InputNode
        if (decorated) {
            SetPartText(_top, Top)
            SetPartText(_prefix, Prefix)
            SetPartText(_suffix, Suffix)
            SetPartText(_bottom, Bottom)
            SetPartText(
                _count,
                if (MaxLength == null) _edit.Text.length.toString() else "${_edit.Text.length}/${MaxLength}",
            )
            _clear?.Update(!Disabled && !ReadOnly && !empty, WowSlot { p0, p1, p2, p3 -> clearButton(p0, p1, p2, p3) })
            StyleNode(_row) { s ->
                s.FlexRow()
                    .AlignCenter()
                    .Gap(8f)
                    .Height(if (Multiline) textHeight else theme.metrics.heights.normal - 2f)
            }
            StyleNode(InputNode) { s ->
                s.Width(0f)
                    .FlexGrow(1f)
                    .Height(if (Multiline) textHeight else theme.metrics.heights.normal - 2f)
                    .FontSize(theme.metrics.text)
                    .LineHeight(1.4f)
                    .Color(if (empty) theme.MutedForeground else theme.Foreground)
                if (!Multiline) s.FlexRow().AlignCenter()
            }
        }
        StyleNode(RootNode) { s ->
            val horizontal =
                if (theme.editorial) 0f
                else if (theme.Style == shadcn.ShadStyle.Rhea) 10f else theme.metrics.padding.normal
            val radius =
                if (Multiline && theme.Style == shadcn.ShadStyle.Maia) theme.Radius * 1.4f
                else if (Multiline && theme.filled) theme.Radius * 1.8f else theme.controlRadius
            val fill =
                if (theme.filled) 0.5f
                else if (theme.IsDark || theme.Style == shadcn.ShadStyle.Maia) 0.3f
                else if (theme.Style == shadcn.ShadStyle.Mira) 0.2f else 0f
            if (decorated) s.FlexColumn().Gap(6f).Color(theme.MutedForeground)
            else {
                s.Height(if (Multiline) textHeight else theme.metrics.heights.normal)
                    .Color(if (empty) theme.MutedForeground else theme.Foreground)
                if (!Multiline) s.FlexRow().AlignCenter()
            }
            val vertical =
                if (
                    ((theme.Style == shadcn.ShadStyle.Maia || theme.Style == shadcn.ShadStyle.Luma) ||
                        theme.Style == shadcn.ShadStyle.Sera)
                )
                    12
                else 8
            s.Padding(if (Multiline || !_top.IsNone || !_bottom.IsNone) vertical.toFloat() else 0f, horizontal)
                .FontSize(theme.metrics.text)
                .LineHeight(1.4f)
                .BorderRadius(radius)
                .Background(theme.tintInput(fill))
                .Border(
                    1f,
                    if (Invalid) theme.Destructive
                    else if (IsNodeFocused(InputNode)) theme.Ring
                    else if (theme.filled) ColorRgba(0u, 0u, 0u, 0u) else theme.Input,
                )
            if (Width > 0f) s.Width(Width) else if (Columns > 0) s.Width(Columns * columnWidth + 2f * horizontal + 2f)
            if (Height > 0f) s.Height(Height)
            if (!Wrap) s.Declaration.WhiteSpace = Optional<CssWhiteSpace>(true, CssWhiteSpace.NoWrap)
            if (theme.editorial) s.Declaration.Border = Optional<EdgeInsets>(true, EdgeInsets(0f, 0f, 1f, 0f))
            if (theme.Style == shadcn.ShadStyle.Vega) s.BoxShadow(DefaultShadow)
            if (Borderless)
                s.Border(0f, ColorRgba(0u, 0u, 0u, 0u))
                    .Background(ColorRgba(0u, 0u, 0u, 0u))
                    .BoxShadow(Interop.NoShadow)
            else focusRing(s, theme, InputNode)
        }
        if (!HasSlot("control")) syncCaret()
    }

    protected override fun OnMounted() {
        super.OnMounted()
        if (Multiline && Autosize && Wrap && Width <= 0f)
            WatchAnimationFrames({ _ ->
                _measuredWidth = HostArena.GetBoxModel(RootNode).BorderBox.Width
                OnParametersUpdated()
            }) {
                Math.Abs(HostArena.GetBoxModel(RootNode).BorderBox.Width - _measuredWidth) > 0.1f
            }
    }

    protected override fun OnUnmounting() {
        if (_editing) InputServicesAmbient.TryGetImeBridge(HostArena)?.EndTextInput()
        _editing = false
        TextInputStateTable.For(HostArena).Clear(HostArena, InputNode)
        InputNode = NodeId.None
        _clear = null
        _picker = null
        super.OnUnmounting()
    }

    private fun valid(): Boolean =
        validType() &&
            (!Required || Value.length > 0) &&
            (Value.length == 0 || Value.length >= MinLength) &&
            (MaxLength == null || Value.length <= MaxLength!!) &&
            (Pattern == null ||
                Value.length == 0 ||
                System.Text.RegularExpressions.Regex.IsMatch(
                    Value,
                    "^(?:" + Pattern + ")\$",
                    System.Text.RegularExpressions.RegexOptions.None,
                    System.TimeSpan.FromMilliseconds(50L),
                ))

    private fun hasPicker(): Boolean =
        !Masked &&
            !Multiline &&
            !HasSlot("control") &&
            (((((Type == shadcn.InputType.Date || Type == shadcn.InputType.DateTimeLocal) ||
                Type == shadcn.InputType.Month) || Type == shadcn.InputType.Week) || Type == shadcn.InputType.Time) ||
                Type == shadcn.InputType.Color)

    private fun keyboardOptions(): TextInputOptions = inputHints(Type, Masked, Multiline, Disabled || ReadOnly)

    private fun tag(): ElementTag =
        if (
            HasPicker ||
                HasSlot("control") ||
                Clearable ||
                ShowCount ||
                HasSlot("count") ||
                Prefix != null ||
                Suffix != null ||
                Top != null ||
                Bottom != null ||
                HasSlot("prefix") ||
                HasSlot("suffix") ||
                HasSlot("top") ||
                HasSlot("bottom")
        )
            ElementTag.Div
        else ElementTag.Input

    internal fun CaretRect(): LayoutRect {
        val rect = OverlayPositioner.ComputeNodeViewportRect(HostArena, InputNode)
        val box = HostArena.GetBoxModel(InputNode)
        val size = HostArena.GetVisualStyle(InputNode).FontSize
        val measurer = InputServicesAmbient.TryGetTextMeasurer(HostArena)
        val offset = if (measurer != null) _edit.GetDisplayCaretX(measurer, size) else 0f
        return LayoutRect(
            rect.X + box.Padding.Left + box.Border.Left + offset,
            rect.Y + box.Padding.Top + box.Border.Top + _edit.GetDisplayCaretLineIndex() * size * 1.4f,
            1f,
            size * 1.4f,
        )
    }
}
