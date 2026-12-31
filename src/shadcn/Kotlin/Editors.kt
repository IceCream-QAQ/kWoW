package shadcn

import System.Globalization.CultureInfo
import System.Globalization.NumberStyles
import System.Math
import WowUI.Core.*
import WowUI.Hosting.WowUIContext
import WowUI.Layout.JustifyContent
import WowUI.Lucide.Icons.LucideLoaderCircle
import WowUI.Lucide.Icons.LucideMinus
import WowUI.Lucide.Icons.LucidePlus
import WowUI.Lucide.Icons.LucideX
import WowUI.Platform.Abstractions.FileDialogFilter
import WowUI.Platform.Abstractions.InputServicesAmbient
import WowUI.Platform.Abstractions.OpenFileDialogOptions
import WowUI.Platform.Abstractions.SelectedFileInfo
import WowUI.Reactive.ReactiveScheduler
import WowUI.Style.ColorRgba
import WowUI.Style.Optional
import kotlin.clr.ClrRef
import kotlin.clr.byref

private val mimeTypes =
    mapOf(
        "jpg" to "image/jpeg",
        "jpeg" to "image/jpeg",
        "svg" to "image/svg+xml",
        "png" to "image/png",
        "gif" to "image/gif",
        "webp" to "image/webp",
        "bmp" to "image/bmp",
        "avif" to "image/avif",
        "heic" to "image/heic",
        "tif" to "image/tiff",
        "tiff" to "image/tiff",
        "pdf" to "application/pdf",
        "json" to "application/json",
        "csv" to "text/csv",
        "txt" to "text/plain",
        "md" to "text/markdown",
        "mp4" to "video/mp4",
        "mp3" to "audio/mpeg",
        "m4a" to "audio/mp4",
        "wav" to "audio/wav",
        "webm" to "video/webm",
        "mov" to "video/quicktime",
        "ogg" to "audio/ogg",
        "flac" to "audio/flac",
        "mkv" to "video/x-matroska",
        "zip" to "application/zip",
        "html" to "text/html",
        "htm" to "text/html",
        "docx" to "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "xlsx" to "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    )

open class InputOtp : ShadControl() {
    var Placeholder: String = ""
    var MinLength: Int = 0
    val Valid: Boolean
        get() = valid()

    var Selected: System.Action1<Int>? = null
    var OnChange: System.Action1<String>? = null
    var OnPaste: System.Action1<String>? = null
    var MaxLength: Int = 6
    var TextAlign: String = "center"
    var CellWidth: Float = 0f
    var CellHeight: Float = 0f
    val ActiveCell: Int
        get() = System.Array.FindIndex(_cells) { p0 -> IsNodeFocused(p0) }

    var Mask: Boolean = false
    var ReadOnly: Boolean = false
    var RequireComplete: Boolean = false
    var Type: InputType = shadcn.InputType.Number
    var Numeric: Boolean
        get() = Type == InputType.Number
        set(value) {
            if (value) Type = InputType.Number else if (Numeric) Type = InputType.Text
        }

    internal val Masked: Boolean
        get() = Mask || Type == shadcn.InputType.Password

    var Groups: IntArray = intArrayOf()
    var PasteTransformer: System.Func2<String, String>? = null
    var InputChanged: System.Action1<String>? = null
    var Invalid: System.Action? = null
    var Pattern: String? = null
    var Value: String = ""
    var ValueChanged: System.Action1<String>? = null
    var Completed: System.Action1<String>? = null
    protected open val Separate: Boolean
        get() = false

    protected override val Tag: ElementTag
        get() = ElementTag.Div

    private val _breaks = System.Collections.Generic.HashSet<Int>()
    private var _cells: Array<NodeId> = emptyArray()
    private var _cursor = 0

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        if ((MaxLength < 1 || MaxLength > 64)) throw System.ArgumentOutOfRangeException("MaxLength")
        _breaks.Clear()
        if (Groups.size > 0 && (Groups.any { n -> n <= 0 } || Groups.sum() != MaxLength))
            throw System.ArgumentException("Group sizes must add up to the input length.")
        var split = 0
        for (length in Groups) {
            split += length
            _breaks.Add(split)
        }
        _cells = Array<NodeId>(MaxLength) { NodeId.None }
        for (i in 0 until MaxLength) {
            val index = i
            if (_breaks.Contains(i) && !MountSlot("separator-${i}", ctx, root, d))
                MountPartIcon(ctx, root, d, "separator-${i}", LucideMinus.Data)
            _cells[i] = CreateChild(ctx, root, PartId("digit-${i}"), ElementTag.Input)
            val cell = _cells[i]
            MountSlot("cell-${i}", ctx, cell, d)
            HostArena.SetTabIndex(cell, if (i == 0) 0 else -1)
            watchInteraction(cell)
            HostArena.AddEventListener(
                cell,
                EventKind.Focus,
                { e ->
                    _cursor = Math.Min(index, Value.length)
                    Selected?.invoke(index)
                },
            )
            HostArena.AddEventListener(
                cell,
                EventKind.Blur,
                handler@{ e ->
                    if (_cells.contains(e.RelatedTarget)) return@handler
                    if (!Valid) Invalid?.invoke() else OnChange?.invoke(Value)
                },
            )
            HostArena.AddEventListener(
                cell,
                EventKind.PointerDown,
                { e -> move(if (Separate) index else Value.length) },
            )
            HostArena.AddEventListener(
                cell,
                EventKind.TextInput,
                { e ->
                    if (!Disabled && !ReadOnly && !e.Text.isNullOrEmpty()) insert(e.Text!!)
                    ConsumeEvent(e)
                },
            )
            HostArena.AddEventListener(
                cell,
                EventKind.KeyDown,
                handler@{ e ->
                    if (Disabled || ReadOnly) return@handler
                    when {
                        Interop.Key(e.KeyCode) == VirtualKey.Left -> {
                            move(_cursor - 1)
                        }
                        Interop.Key(e.KeyCode) == VirtualKey.Right -> {
                            move(_cursor + 1)
                        }
                        Interop.Key(e.KeyCode) == VirtualKey.Backspace -> {
                            change(Value.removeRange(_cursor - 1, _cursor), _cursor - 1)
                        }
                        Interop.Key(e.KeyCode) == VirtualKey.Delete -> {
                            change(Value.removeRange(_cursor, _cursor + 1), _cursor)
                        }
                        Interop.Key(e.KeyCode) == VirtualKey.V -> {
                            var paste = ""
                            if (InputServicesAmbient.TryGetClipboard(HostArena)?.TryGetText(byref(paste)) == true) {
                                OnPaste?.invoke(paste)
                                insert(PasteTransformer?.invoke(paste) ?: paste)
                            }
                        }
                        else -> {
                            return@handler
                        }
                    }
                    ConsumeEvent(e)
                },
            )
        }
    }

    private fun move(index: Int) {
        _cursor = Math.Clamp(index, 0, Value.length)
        Window?.Focus?.Focus(_cells[Math.Min(_cursor, MaxLength - 1)])
    }

    private fun insert(text: String) {
        val digits =
            text
                .filter { c ->
                    if (Numeric) System.Char.IsAsciiDigit(c)
                    else !System.Char.IsControl(c) && !System.Char.IsSurrogate(c)
                }
                .take(MaxLength)
        if (digits.length == 0) return
        val at = if (digits.length == MaxLength) 0 else _cursor
        val end = Math.Min(MaxLength, at + digits.length)
        change(
            Value.substring(0, at) + digits.substring(0, (end - at)) + Value.substring(Math.Min(Value.length, end)),
            end,
        )
    }

    private fun change(next: String, cursor: Int) {
        if (
            Pattern != null &&
                !System.Text.RegularExpressions.Regex.IsMatch(
                    next,
                    Pattern!!,
                    System.Text.RegularExpressions.RegexOptions.None,
                    System.TimeSpan.FromMilliseconds(50L),
                )
        ) {
            Invalid?.invoke()
            return
        }
        val changed = Value != next
        Value = next
        OnParametersUpdated()
        move(cursor)
        if (!changed) return
        InputChanged?.invoke(next)
        ValueChanged?.invoke(next)
        if (next.length == MaxLength) Completed?.invoke(next)
    }

    protected override fun Update(theme: ShadTheme) {
        if (Value.length > _cells.size || Numeric && Value.any { c -> !System.Char.IsAsciiDigit(c) })
            throw System.ArgumentException("Expected digits within the configured length.")
        _cursor = Math.Min(_cursor, Value.length)
        StyleNode(RootNode) { s -> s.FlexRow().Gap(0f).AlignCenter() }
        for (i in 0 until _cells.size) {
            val cell = _cells[i]
            Interop.Options(HostArena, cell, inputHints(Type, Masked, false, ReadOnly || Disabled, true))
            if (!HasSlot("cell-${i}"))
                HostArena.SetText(
                    cell,
                    if (i >= Value.length)
                        if (Placeholder.length == 0) "" else Placeholder[i % Placeholder.length].toString()
                    else if (Masked) "•" else Value[i].toString(),
                )
            ApplyControlState(
                cell,
                SemanticsRole.TextBox,
                local("${AriaLabel ?: "PIN"} ${i + 1}", "${AriaLabel ?: "PIN"} ${i + 1}", "pinInputLabelIndexed")
                    .replace("{index}", (i + 1).toString())
                    .replace("{total}", MaxLength.toString()),
            )
            StyleNode(cell) { s ->
                val size = if (Separate) 36f else theme.metrics.heights.normal
                val first = i == 0 || _breaks.Contains(i)
                val last = i == MaxLength - 1 || _breaks.Contains(i + 1)
                s.FlexRow()
                    .AlignCenter()
                    .Width(if (CellWidth > 0f) CellWidth else size)
                    .Height(if (CellHeight > 0f) CellHeight else size)
                    .FontSize(14f)
                    .Color(theme.Foreground)
                    .Border(1f, if (IsNodeFocused(cell)) theme.Ring else theme.Input)
                s.Declaration.JustifyContent =
                    Optional<UByte>(
                        true,
                        ((if (TextAlign == "left") 0 else if (TextAlign == "right") 2 else 1)).toUByte(),
                    )
                s.Declaration.Border = Optional<EdgeInsets>(true, EdgeInsets(1f, 1f, 1f, if (first) 1f else 0f))
                s.Declaration.BorderBottomLeftRadius = Optional<Float>(true, if (first) theme.controlRadius else 0f)
                s.Declaration.BorderTopLeftRadius = s.Declaration.BorderBottomLeftRadius
                s.Declaration.BorderBottomRightRadius = Optional<Float>(true, if (last) theme.controlRadius else 0f)
                s.Declaration.BorderTopRightRadius = s.Declaration.BorderBottomRightRadius
                focusRing(s, theme, cell)
            }
        }
    }

    private fun valid(): Boolean =
        Value.length >= MinLength && (!Required || Value.length != 0) && (!RequireComplete || Value.length == MaxLength)
}

class PinInput : InputOtp() {
    protected override val Separate: Boolean
        get() = true

    private fun pinInputDefaults() {
        MaxLength = 4
    }

    init {
        pinInputDefaults()
    }
}

class NumberField : ShadControl() {
    var Value: Double = 0.0
    var Min: Double = -Double.MAX_VALUE
    var Max: Double = Double.MAX_VALUE
    var Step: Double = 1.0
    var ValueChanged: System.Action1<Double>? = null
    var Unit: String? = null
    var ReadOnly: Boolean = false
    var StepSnapping: Boolean = false
    var AllowInvalid: Boolean = false
    var KeepValueOnUnparsableInput: Boolean = false
    var FocusOnChange: Boolean = false
    var DisableWheelChange: Boolean = false
    var InvertWheelChange: Boolean = false
    var Format: String = "G15"
    var FormatLocale: String? = null
    var FormatOptions: NumberFormat? = null
    var CurrencySymbol: String? = null
    var UseGrouping: Boolean = true
    var AlwaysSign: Boolean = false
    var InputProps: System.Action1<Input>? = null
    var FormatValue: System.Func2<Double, String>? = null
    var ParseValue: System.Func2<String, Double>? = null
    internal val Culture: System.Globalization.CultureInfo
        get() {
            val base = FormatLocale?.let { CultureInfo.GetCultureInfo(it) } ?: CultureInfo.InvariantCulture
            if (UseGrouping && CurrencySymbol == null) return base
            val copy = base.Clone() as CultureInfo
            CurrencySymbol?.let { copy.NumberFormat.CurrencySymbol = it }
            if (!UseGrouping) {
                copy.NumberFormat.NumberGroupSizes = intArrayOf(0)
                copy.NumberFormat.PercentGroupSizes = intArrayOf(0)
                copy.NumberFormat.CurrencyGroupSizes = intArrayOf(0)
            }
            return copy
        }

    var StartingValue: Double? = null

    protected override val Tag: ElementTag
        get() = ElementTag.Div

    private lateinit var _input: shadcn.Input
    private var _minus = NodeId.None
    private var _plus = NodeId.None
    private var _unit = NodeId.None

    protected override fun IsDisabled(node: NodeId): Boolean = Disabled || ReadOnly

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        _minus = CreateIconAction(ctx, root, d, "minus", LucideMinus.Data, { change(Value - Step) }, "decrement")
        if (StartingValue != null) Value = StartingValue!!
        _input =
            shadcn.Input().also {
                it.Id = PartId("value")
                it.OnSubmit = { commit() }
                it.Borderless = true
            }
        InputProps?.invoke(_input)
        _input.Customize { s ->
            s.FlexGrow(1f).Width(0f).JustifyCenter().Height(CurrentTheme.metrics.heights.normal - 2f)
        }
        ctx.value.MountChild(_input, root, d)
        HostArena.AddEventListener(_input.RootNode, EventKind.Blur, { e -> commit() })
        _unit = MountPart(ctx, root, d, "unit", Unit, PartId("unit"))
        _plus = CreateIconAction(ctx, root, d, "plus", LucidePlus.Data, { change(Value + Step) }, "increment")
        HostArena.AddEventListener(
            root,
            EventKind.Scroll,
            handler@{ e ->
                if (DisableWheelChange || Disabled || ReadOnly || !IsNodeFocused(_input.RootNode) || e.DeltaY == 0f)
                    return@handler
                change(Value + Math.Sign(e.DeltaY) * Step * (if (InvertWheelChange) (-1).toDouble() else 1.0))
                ConsumeEvent(e)
            },
        )
        HostArena.AddEventListener(
            root,
            EventKind.KeyDown,
            handler@{ e ->
                val key = Interop.Key(e.KeyCode)
                if (Disabled || ReadOnly || !((key == VirtualKey.Up || key == VirtualKey.Down))) return@handler
                ConsumeEvent(e)
                change(Value + (if (key == VirtualKey.Up) Step else -Step))
            },
        )
    }

    private fun commit() {
        if (Disabled || ReadOnly || _input.Value == DisplayValue()) return
        var text = _input.Value
        val percent = Format.startsWith("P", ignoreCase = true)
        if (percent) text = text.replace(Culture.NumberFormat.PercentSymbol, "").trim()
        var parsed: Double = 0.0
        val normalized =
            if (ParseValue != null) ParseValue!!.invoke(_input.Value)
            else if (FormatOptions != null) FormatOptions!!.Parse(_input.Value, Culture)
            else if (
                System.Double.TryParse(
                    text,
                    NumberStyles.Currency or NumberStyles.AllowExponent,
                    Culture,
                    byref(parsed),
                )
            )
                parsed / (if (percent) 100.0 else 1.0)
            else null
        if (normalized != null && normalized.isFinite()) change(normalized)
        else if (!KeepValueOnUnparsableInput) OnParametersUpdated()
    }

    private fun change(input: Double) {
        var next = input
        val previous = Value
        val start = if (Min == System.Double.MinValue) 0.0 else Min
        if (StepSnapping) next = start + Math.Round((next - start) / Step, System.MidpointRounding.AwayFromZero) * Step
        Value = if (AllowInvalid) next else Math.Clamp(next, Min, Max)
        OnParametersUpdated()
        if (Value != previous) {
            ValueChanged?.invoke(Value)
            if (FocusOnChange) Window?.Focus?.Focus(_input.RootNode)
        }
    }

    protected override fun Update(theme: ShadTheme) {
        if (Min > Max || !(Step).isFinite() || Step <= 0.0 || !(Value).isFinite())
            throw System.ArgumentOutOfRangeException("Value")
        if (!AllowInvalid) Value = Math.Clamp(Value, Min, Max)
        StyleNode(RootNode) { s ->
            s.FlexRow()
                .AlignCenter()
                .Border(1f, theme.Input)
                .BorderRadius(theme.controlRadius)
                .Background(if (theme.IsDark) theme.tintInput(0.3f) else ColorRgba(0u, 0u, 0u, 0u))
                .Color(theme.Foreground)
                .FontSize(theme.labelSize)
        }
        fun stepButton(node: NodeId, limit: Boolean) {
            ApplyControlState(
                node,
                SemanticsRole.Button,
                if (node == _minus) local("减少", "Decrease") else local("增加", "Increase"),
            )
            HostArena.SetStateFlag(node, ElementStateFlags.Disabled, limit || Disabled || ReadOnly)
            StyleNode(node) { s ->
                s.FlexRow()
                    .AlignCenter()
                    .JustifyCenter()
                    .Width(32f)
                    .Height(theme.metrics.heights.normal - 2f)
                    .Opacity(if (limit || Disabled || ReadOnly) 0.5f else 1f)
                    .Background(if (IsNodeHovered(node)) theme.Muted else ColorRgba(0u, 0u, 0u, 0u))
            }
        }
        stepButton(_minus, Value <= Min)
        stepButton(_plus, Value >= Max)
        SetPartText(_unit, Unit)
        _input.Disabled = Disabled
        _input.ReadOnly = ReadOnly
        _input.Value = DisplayValue()
        _input.Theme = theme
        _input.OnParametersUpdated()
    }

    internal fun DisplayValue(): String =
        FormatValue?.invoke(Value)
            ?: (FormatOptions?.Format(Value, Culture)
                ?: ((if (AlwaysSign && Value >= 0.0) Culture.NumberFormat.PositiveSign else "") +
                    Interop.FormatDouble(Value, Format, Culture)))
}

class TagsInput : ShadControl() {
    var Value: Array<String> = emptyArray()
    var Max: Int = 20
    var Placeholder: String? = null
    var ValueChanged: System.Action1<Array<String>>? = null
    var AddOnPaste: Boolean = false
    var AddOnTab: Boolean = false
    var AddOnBlur: Boolean = false
    var Duplicate: Boolean = false
    var Delimiter: String = ","
    var ConvertValue: System.Func2<String, String>? = null
    var DisplayValue: System.Func2<String, String>? = null
    var RemoveLabel: System.Func2<String, String>? = null
    var Invalid: System.Action1<String>? = null
    var AddTag: System.Action1<String>? = null
    var RemoveTag: System.Action1<String>? = null
    var InputProps: System.Action1<Input>? = null
    var RenderTag: System.Func3<String, Int, WowComponent>? = null
    var RenderRemove: System.Func3<String, Int, WowComponent>? = null
    protected override val Tag: ElementTag
        get() = ElementTag.Div

    private lateinit var _input: shadcn.Input
    private lateinit var _tags: ConditionalSlot
    private var _previous: Array<String>? = null
    private var _revision = 0

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        val tags = CreateChild(ctx, root, PartId("tags"))
        StyleNode(tags) { s -> s.FlexRow().AlignCenter().Gap(4f) }
        _tags = NewBranch(tags, d)
        _previous = null
        _input =
            shadcn.Input().also {
                it.Id = PartId("editor")
                it.OnSubmit = { add() }
                it.Borderless = true
            }
        InputProps?.invoke(_input)
        _input.Customize { s -> s.FlexGrow(1f).Width(0f).Height(28f).Padding(0f, 4f) }
        ctx.value.MountChild(_input, root, d)
        HostArena.AddEventListener(
            root,
            EventKind.KeyDown,
            handler@{ e ->
                if (e.Target != _input.InputNode || Disabled) return@handler
                if (AddOnTab && Interop.Key(e.KeyCode) == VirtualKey.Tab) add()
                var clipboard = ""
                if (
                    AddOnPaste &&
                        Interop.Key(e.KeyCode) == VirtualKey.V &&
                        (e.Modifiers and (KeyModifiers.Control or KeyModifiers.Meta)) != KeyModifiers.None &&
                        InputServicesAmbient.TryGetClipboard(HostArena)?.TryGetText(byref(clipboard)) == true
                ) {
                    e.StopImmediatePropagation()
                    Paste(clipboard)
                }
                if (_input.Value.length == 0 && Value.size > 0 && Interop.Key(e.KeyCode) == VirtualKey.Backspace) {
                    ConsumeEvent(e)
                    remove(Value.size - 1)
                }
            },
            true,
        )
        HostArena.AddEventListener(
            _input.InputNode,
            EventKind.Blur,
            { e -> if (AddOnBlur || AddOnTab && Window?.Focus?.LastFocusOrigin == FocusOrigin.Keyboard) add() },
        )
        HostArena.AddEventListener(
            root,
            EventKind.TextInput,
            handler@{ e ->
                if (Disabled || e.Text.isNullOrEmpty() || Delimiter.length == 0 || !e.Text!!.contains(Delimiter))
                    return@handler
                e.StopImmediatePropagation()
                Paste(_input.Value + e.Text)
            },
            true,
        )
    }

    fun Paste(text: String) {
        if (Disabled) return
        for (tag in text.split(Delimiter, "\n", "\r").filter { it.isNotEmpty() }) {
            tryAdd(tag)
        }
    }

    private fun add() {
        tryAdd(_input.Value)
    }

    private fun tryAdd(raw: String) {
        val next = ConvertValue?.invoke(raw.trim()) ?: raw.trim()
        if (Disabled || next.length == 0) return
        if (Value.size >= Max || !Duplicate && Value.contains(next)) {
            Invalid?.invoke(next)
            return
        }
        _input.Value = ""
        Value = arrayOf<String>(*Value, next)
        OnParametersUpdated()
        ValueChanged?.invoke(Value)
        AddTag?.invoke(next)
    }

    private fun remove(index: Int) {
        if (Disabled) return
        val removed = Value[index]
        Value = Value.filterIndexed { i, _ -> i != index }.toTypedArray()
        RemoveTag?.invoke(removed)
        OnParametersUpdated()
        ValueChanged?.invoke(Value)
    }

    private fun buildTags(
        ctx: ClrRef<ComponentMountContext>,
        parent: NodeId,
        before: NodeId,
        d: ClrRef<DisposableBag>,
    ) {
        for (i in 0 until Value.size) {
            val index = i
            val text = DisplayValue?.invoke(Value[i]) ?: Value[i]
            val tag = CreateAction(ctx, parent, "remove-${i}", "") { remove(index) }
            if (!MountSlot("tag-${i}", ctx, tag, d)) {
                if (RenderTag != null) ctx.value.MountChild(RenderTag!!.invoke(Value[i], i), tag, d)
                else ctx.value.CreateText(tag, text)
            }
            if (!MountSlot("remove-${i}", ctx, tag, d)) {
                if (RenderRemove != null) ctx.value.MountChild(RenderRemove!!.invoke(Value[i], i), tag, d)
                else MountPartIcon(ctx, tag, d, "remove-${i}-icon", LucideX.Data, 12f)
            }
        }
    }

    protected override fun Update(theme: ShadTheme) {
        StyleNode(RootNode) { s ->
            s.FlexRow().Gap(4f).AlignCenter().Padding(2f, 7f).BorderRadius(theme.controlRadius).Border(1f, theme.Input)
        }
        if (_previous == null || !_previous.contentEquals(Value)) {
            _previous = Value.copyOf()
            _tags.Update(++_revision, WowSlot { p0, p1, p2, p3 -> buildTags(p0, p1, p2, p3) })
        }
        for (i in 0 until _tags.ActiveNodes.Count) {
            val tag = _tags.ActiveNodes[i]
            ApplyControlState(
                tag,
                SemanticsRole.Button,
                RemoveLabel?.invoke(Value[i]) ?: local("移除 ${Value[i]}", "Remove ${Value[i]}"),
            )
            StyleNode(tag) { s ->
                s.FlexRow()
                    .Height(20f)
                    .AlignCenter()
                    .Gap(5f)
                    .Padding(0f, 8f)
                    .Background(theme.Secondary)
                    .Color(theme.SecondaryForeground)
                    .BorderRadius(10f)
                    .FontSize(12f)
                focusRing(s, theme, tag)
            }
        }
        _input.Placeholder = Placeholder ?: local("输入后按回车", "Press Enter to add")
        _input.Disabled = Disabled
        _input.Theme = theme
        _input.OnParametersUpdated()
    }
}

class Upload : ShadControl() {
    var Trigger: String? = null
    var Limit: Int = 1
    var Multiple: Boolean = false
    var Accept: String? = null
    var ReadOnly: Boolean = false
    var OnSelect: System.Action1<SelectedFileInfo>? = null
    var OnReject: System.Action2<SelectedFileInfo, String>? = null
    var OnSuccess: System.Action1<SelectedFileInfo>? = null
    var PendingChanged: System.Action1<Int>? = null
    var FilesChanged: System.Action1<Array<SelectedFileInfo>>? = null
    var Request: System.Func3<SelectedFileInfo, System.Threading.CancellationToken, System.Threading.Tasks.Task>? = null
    var InitialFiles: Array<SelectedFileInfo> = emptyArray()
    var RenderFile: System.Func3<SelectedFileInfo, Int, WowComponent>? = null

    val Pending: Int
        get() = _pending.Count

    var OnRemove: System.Action1<SelectedFileInfo>? = null
    var OnError: System.Action1<String>? = null
    val Files: System.Collections.Generic.IReadOnlyList<SelectedFileInfo>
        get() = _files

    protected override val Tag: ElementTag
        get() = ElementTag.Div

    var ContentType: System.Func2<SelectedFileInfo, String?>? = null

    private fun PickFiles(window: WowUIContext, complete: System.Action2<Array<SelectedFileInfo>?, String?>) {
        RunAsync(Clr.Pick(window, DialogOptions(), complete))
    }

    internal fun LinkCancellation(): System.Threading.CancellationTokenSource =
        System.Threading.CancellationTokenSource.CreateLinkedTokenSource(UnmountToken)

    private fun BeginRequest(
        file: SelectedFileInfo,
        cancellation: System.Threading.CancellationTokenSource,
        complete: System.Action1<System.Exception?>,
    ) {
        RunAsync(
            Clr.Upload(
                checkNotNull(Request),
                file,
                cancellation,
                Window?.Scheduler ?: ReactiveScheduler.Current,
                complete,
            )
        )
    }

    private val _files = System.Collections.Generic.List<SelectedFileInfo>()
    private val _pending =
        System.Collections.Generic.Dictionary<SelectedFileInfo, System.Threading.CancellationTokenSource>()
    private val _failed = System.Collections.Generic.HashSet<SelectedFileInfo>()
    private var _busy = false
    private var _revision = 0
    private var _message: String? = null

    private fun pick() {
        if (_busy || Disabled || ReadOnly) return
        val window = Window
        if (window == null || !window.FileDialogs.IsSupported) {
            error(local("文件选择不可用", "File picker unavailable"))
            return
        }
        _busy = true
        OnParametersUpdated()
        PickFiles(window) { files, failure ->
            _busy = false
            if (failure != null) error(failure)
            else {
                if (files != null) for (file in files) AddFile(file)
                OnParametersUpdated()
            }
        }
    }

    private fun start(file: SelectedFileInfo) {
        _message = null
        _failed.Remove(file)
        _revision++
        if (Request == null) {
            OnParametersUpdated()
            try {
                OnSelect?.invoke(file)
                OnSuccess?.invoke(file)
            } catch (failure: System.Exception) {
                _failed.Add(file)
                _revision++
                error(failure.Message)
            }
            return
        }
        val cancellation = LinkCancellation()
        _pending.Add(file, cancellation)
        PendingChanged?.invoke(Pending)
        OnParametersUpdated()
        BeginRequest(file, cancellation) { failure ->
            if (!_pending.ContainsKey(file) || _pending[file] !== cancellation) return@BeginRequest
            _pending.Remove(file)
            cancellation.Dispose()
            PendingChanged?.invoke(Pending)
            _revision++
            if (failure != null) {
                _failed.Add(file)
                error(failure.Message)
            } else {
                OnParametersUpdated()
                OnSuccess?.invoke(file)
            }
        }
    }

    private fun accepted() = Accept.orEmpty().lowercase().split(',').map { it.trim() }.filter { it.isNotEmpty() }

    private fun String.wildcard() = this == "*" || this == "*/*" || this == "*.*"

    private fun matches(token: String, mime: String) =
        token.equals(mime, ignoreCase = true) ||
            token.endsWith("/*") && mime.startsWith(token.dropLast(1), ignoreCase = true)

    fun DialogOptions(): OpenFileDialogOptions {
        val options = OpenFileDialogOptions()
        options.AllowMultiple = Multiple
        val extensions = mutableListOf<String>()
        for (token in accepted()) {
            if (token.wildcard()) return options
            val known = mimeTypes.filter { matches(token, it.value) }.keys
            if (known.isNotEmpty()) extensions.addAll(known.map { ".$it" })
            else if ('/' in token) return options else extensions.add(token)
        }
        options.Filters = FileDialogFilter.FromAcceptString(extensions.joinToString(","))
        return options
    }

    private fun accepts(file: SelectedFileInfo): Boolean {
        val tokens = accepted()
        if (tokens.isEmpty()) return true
        val extension = System.IO.Path.GetExtension(file.Name).orEmpty().trimStart('.').lowercase()
        val mime = (ContentType?.invoke(file) ?: mimeTypes[extension].orEmpty()).substringBefore(';').trim()
        return tokens.any { token ->
            token.wildcard() ||
                '/' !in token && file.Name.endsWith("." + token.trimStart('*', '.'), ignoreCase = true) ||
                mime.isNotEmpty() && matches(token, mime)
        }
    }

    private var _pick = NodeId.None
    private var _error = NodeId.None
    private lateinit var _list: ConditionalSlot

    fun SetFiles(files: Array<SelectedFileInfo>) {
        if (RootNode.IsNone) {
            InitialFiles = files
            return
        }
        if (_files.ToArray().contentEquals(files)) return
        val before = Pending
        for (file in _files.asItems().filterNot { files.contains(it) }.distinct()) {
            if (_pending.ContainsKey(file)) {
                val job = _pending[file]
                _pending.Remove(file)
                job.Cancel()
                job.Dispose()
            }
            _failed.Remove(file)
        }
        _files.Clear()
        for (file in files) _files.Add(file)
        _revision++
        if (before != Pending) PendingChanged?.invoke(Pending)
        OnParametersUpdated()
    }

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        _files.Clear()
        for (file in InitialFiles) _files.Add(file)
        _failed.Clear()
        _busy = false
        _pick = CreateAction(ctx, root, "pick", "") { pick() }
        MountSlot("trigger", ctx, _pick, d)
        _list = NewBranch(CreateChild(ctx, root, PartId("files")), d)
        _error = ctx.value.CreateText(root, "", PartId("error"))
    }

    private fun error(message: String) {
        _message = message
        OnParametersUpdated()
        OnError?.invoke(message)
    }

    fun AddFile(file: SelectedFileInfo): Boolean {
        if (Disabled || ReadOnly || RootNode.IsNone) return false
        val rejection =
            if (_files.Count >= Limit) local("文件数量已达上限", "File limit reached")
            else if (_files.Contains(file)) local("文件重复", "Duplicate file")
            else if (!accepts(file)) local("文件类型不支持", "Unsupported file type") else null
        if (rejection != null) {
            OnReject?.invoke(file, rejection)
            error(rejection)
            return false
        }
        _files.Add(file)
        FilesChanged?.invoke(_files.ToArray())
        start(file)
        return true
    }

    fun Retry(index: Int): Boolean {
        if (Disabled || ReadOnly || index.toUInt() >= _files.Count.toUInt() || !_failed.Contains(_files[index]))
            return false
        start(_files[index])
        return true
    }

    fun Remove(index: Int) {
        if (ReadOnly || Disabled || index.toUInt() >= _files.Count.toUInt()) return
        val file = _files[index]
        _files.RemoveAt(index)
        _failed.Remove(file)
        if (_pending.ContainsKey(file)) {
            val request = _pending[file]
            _pending.Remove(file)
            request.Cancel()
            request.Dispose()
            PendingChanged?.invoke(Pending)
        }
        _message = null
        _revision++
        OnParametersUpdated()
        FilesChanged?.invoke(_files.ToArray())
        OnRemove?.invoke(file)
    }

    protected override fun OnUnmounting() {
        for (job in _pending.Values) {
            job.Cancel()
            job.Dispose()
        }
        _pending.Clear()
        super.OnUnmounting()
    }

    private fun buildFiles(
        ctx: ClrRef<ComponentMountContext>,
        parent: NodeId,
        before: NodeId,
        d: ClrRef<DisposableBag>,
    ) {
        for (i in 0 until _files.Count) {
            val index = i
            val file = _files[i]
            val remove = CreateAction(ctx, parent, "remove-${index}", "") { Remove(index) }
            if (!MountSlot("file-${index}", ctx, remove, d)) {
                if (RenderFile != null) ctx.value.MountChild(RenderFile!!.invoke(file, index), remove, d)
                else {
                    ctx.value.CreateText(remove, file.Name)
                    if (_pending.ContainsKey(file))
                        MountPartIcon(ctx, remove, d, "pending-${index}", LucideLoaderCircle.Data, 14f).Spin = true
                    if (!ReadOnly) MountPartIcon(ctx, remove, d, "remove-${index}-icon", LucideX.Data, 14f)
                }
            }
            Interop.Semantics(
                HostArena,
                remove,
                SemanticsOverride(
                    SemanticsRole.Button,
                    if (ReadOnly) file.Name else local("移除 ${file.Name}", "Remove ${file.Name}"),
                ),
            )
            if (_failed.Contains(file))
                CreateAction(ctx, parent, "retry-${index}", local("重试", "Retry")) { Retry(index) }
        }
    }

    protected override fun Update(theme: ShadTheme) {
        region(RootNode, theme)
        if (!HasSlot("trigger")) HostArena.SetText(_pick, Trigger ?: local("选择文件", "Choose file"))
        actionStyle(_pick, false, true, false, ReadOnly || _busy || _files.Count >= Limit)
        _list.Update(_revision, WowSlot { p0, p1, p2, p3 -> buildFiles(p0, p1, p2, p3) })
        for (node in _list.ActiveNodes) {
            var semantics: SemanticsOverride = SemanticsOverride()
            SemanticsTree.TryGetOverride(HostArena, node, byref(semantics))
            actionStyle(node, false, false, false, ReadOnly, semantics.Name)
        }
        HostArena.SetText(_error, _message)
        ShowNode(_error, _message != null)
        textStyle(_error, theme.Destructive, 13f)
    }
}
