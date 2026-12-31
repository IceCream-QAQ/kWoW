package shadcn

import System.Math
import WowUI.Controls.OverlayKind
import WowUI.Controls.OverlayPlacement
import WowUI.Core.*
import WowUI.Layout.AlignItems
import WowUI.Layout.AlignSelf
import WowUI.Layout.OverflowMode
import WowUI.Lucide.Icons.*
import WowUI.Style.BoxShadowLayer
import WowUI.Style.ColorRgba
import WowUI.Style.CssTextOverflow
import WowUI.Style.CssWhiteSpace
import WowUI.Style.Optional
import kotlin.clr.ClrRef

@kotlin.clr.ClrEnum
enum class SelectionBehavior(value: Int) {
    Toggle(0),
    Replace(1),
}

open class Select : Popup() {
    var Horizontal: Boolean = false
    var SelectionBehavior: SelectionBehavior = shadcn.SelectionBehavior.Toggle
    var Invalid: Boolean = false
    var Title: String? = null
    var NullableValue: String = ""
    var FormValues: Array<String> = emptyArray()
    val SubmittedValues: Array<String>
        get() = submittedValues()

    var Separators: IntArray = intArrayOf()
    var Dividers: IntArray = intArrayOf()
    var ActiveIndices: IntArray = intArrayOf()
    var DestructiveIndices: IntArray = intArrayOf()
    var Parents: IntArray = intArrayOf()
    var Expanded: IntArray = intArrayOf()
    var ExpandedChanged: System.Action2<Int, Boolean>? = null
    var RadioGroups: IntArray = intArrayOf()
    var BeforeSelect: System.Func2<Int, Boolean>? = null
    var OnFocus: System.Action? = null
    var OnBlur: System.Action? = null
    var Items: Array<String> = emptyArray()
    var DisabledIndices: IntArray = intArrayOf()
    var SelectedIndex: Int = -1
    var Multiple: Boolean = false
    var SelectedIndices: IntArray = intArrayOf()
    var Max: Int = Int.MAX_VALUE
    var SelectionsChanged: System.Action1<IntArray>? = null
    var Placeholder: String? = null
    var SearchPlaceholder: String? = null
    var Search: String = ""
    var SearchTerms: Array<String> = emptyArray()
    var GroupKeys: Array<String> = emptyArray()
    var GroupLabels: Array<String> = emptyArray()
    var Shortcuts: Array<String> = emptyArray()
    var Clearable: Boolean = false
    var Loop: Boolean = true
    var OpenOnFocus: Boolean = false
    var OpenOnClick: Boolean = true
    var HighlightOnHover: Boolean = true
    var IgnoreFilter: Boolean = false
    var ResetSearchTermOnBlur: Boolean = false
    var ResetSearchTermOnSelect: Boolean = false
    var ResetModelValueOnClear: Boolean = true
    var KeepFocusOnValueChange: Boolean = true
    var InvalidSelection: System.Action1<Int>? = null
    var ItemSelected: System.Action1<Int>? = null
    var CheckedIndices: IntArray = intArrayOf()
    var CheckedChanged: System.Action2<Int, Boolean>? = null
    var CheckableIndices: IntArray = intArrayOf()
    var IndeterminateIndices: IntArray = intArrayOf()
    var Links: Array<String> = emptyArray()
    var Navigate: System.Action1<String>? = null
    var ClearLabel: String? = null
    var Size: Size = shadcn.Size.Default
    var BeforeClear: System.Func1<Boolean>? = null
    var OnClear: System.Action? = null
    var Highlight: System.Action1<Int>? = null
    var EntryFocus: System.Action? = null
    var Leave: System.Action? = null
    protected override val ClickOpens: Boolean
        get() = OpenOnClick

    protected override val Placement: OverlayPlacement
        get() = placement()

    var SearchChanged: System.Action1<String>? = null
    var SelectionChanged: System.Action1<Int>? = null
    protected open val Searchable: Boolean
        get() = false

    protected override val Kind: OverlayKind
        get() = OverlayKind.Dropdown

    protected override val PopupHeight: Float
        get() = popupHeight()

    protected override val ShowTrigger: Boolean
        get() = !Inline

    protected override val Caption: String
        get() = caption()

    private var _branches: Array<LucideIcon?> = emptyArray()
    private var _indicators: Array<LucideIcon?> = emptyArray()
    private var _clear = NodeId.None
    private var _caption = NodeId.None
    private var _chevron: LucideIcon? = null
    private var _groups: Array<NodeId> = emptyArray()
    private var _checks: Array<NodeId> = emptyArray()
    private var _shortcuts: Array<NodeId> = emptyArray()
    private var _contents: Array<NodeId> = emptyArray()
    private var _rows: Array<NodeId> = emptyArray()
    private var _empty = NodeId.None
    private var _query: shadcn.Input? = null
    private var _active = 0

    internal fun FormValue(index: Int): String = if (index < FormValues.size) FormValues[index] else Items[index]

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        super.Compose(ctx, root, d)
        if (Inline) return
        if (!Title.isNullOrBlank()) {
            val help =
                ctx.value.MountChild(
                    shadcn.Tooltip().also {
                        it.Content = Title
                        it.AnchorNode = root
                        it.Side = shadcn.Side.Top
                    },
                    root,
                    d,
                )
            HostArena.AddEventListener(
                root,
                EventKind.PointerEnter,
                { _ -> if (!Open && !Disabled) help.SetOpen(true) },
            )
            HostArena.AddEventListener(root, EventKind.PointerLeave, { _ -> help.Close() })
            HostArena.AddEventListener(root, EventKind.PointerDown, { _ -> help.Close() }, true)
            HostArena.AddEventListener(root, EventKind.KeyDown, { _ -> help.Close() }, true)
        }
        if (
            this !is shadcn.DropdownMenu && this !is shadcn.Command && !HasSlot("trigger") && !HasSlot("trigger-label")
        ) {
            Interop.Align(HostArena, root, AlignSelf.Start)
            _caption = MountPart(ctx, root, d, "value", Caption, PartId("value"))
            Interop.Overflow(HostArena, _caption, OverflowMode.Hidden, OverflowMode.Hidden)
            if (Clearable) {
                _clear = CreateIconAction(ctx, root, d, "clear", LucideX.Data, { Clear() }, null, 14f)
                Interop.NoShrink(HostArena, _clear)
                HostArena.AddEventListener(_clear, EventKind.Click, { e -> e.StopPropagation() })
            }
            _chevron = MountPartIcon(ctx, root, d, "chevron", LucideChevronDown.Data)
        }
        HostArena.AddEventListener(
            root,
            EventKind.Focus,
            { e ->
                OnFocus?.invoke()
                if (OpenOnFocus && Entry == null) SetOpen(true)
            },
        )
        HostArena.AddEventListener(
            root,
            EventKind.Blur,
            { e ->
                if (ResetSearchTermOnBlur && !Open) resetSearch()
                OnBlur?.invoke()
            },
        )
        HostArena.AddEventListener(
            root,
            EventKind.KeyDown,
            handler@{ e ->
                if (
                    Disabled ||
                        !((Interop.Key(e.KeyCode) == VirtualKey.Up || Interop.Key(e.KeyCode) == VirtualKey.Down))
                )
                    return@handler
                ConsumeEvent(e)
                SetOpen(true)
            },
        )
    }

    protected override fun DrawTrigger(theme: ShadTheme) {
        if (_chevron == null) return
        HostArena.SetText(RootNode, null)
        SetPartText(_caption, Caption)
        StyleNode(_caption) { s ->
            s.FlexRow().AlignCenter().FlexGrow(1f)
            s.Declaration.WhiteSpace = Optional<CssWhiteSpace>(true, CssWhiteSpace.NoWrap)
            s.Declaration.TextOverflow = Optional<CssTextOverflow>(true, CssTextOverflow.Ellipsis)
        }
        _chevron!!.Color = theme.MutedForeground
        StyleNode(RootNode) { s ->
            s.FlexRow()
                .AlignCenter()
                .Gap(6f)
                .Height(if (Size == shadcn.Size.Sm) theme.metrics.heights.sm else theme.metrics.heights.normal)
                .Border(1f, if (Invalid) theme.Destructive else theme.Input)
                .BorderRadius(theme.controlRadius)
                .FontSize(theme.labelSize)
                .Color(theme.Foreground)
            s.Declaration.Padding =
                Optional<EdgeInsets>(true, EdgeInsets(0f, if (this is shadcn.NativeSelect) 10f else 8f, 0f, 10f))
            if (this is shadcn.Combobox) s.Width(200f)
            focusRing(s, theme, RootNode)
        }
        if (!_clear.IsNone) {
            ShowNode(_clear, SelectedIndex >= 0 || SelectedIndices.size != 0 || Search.length > 0)
            ApplyControlState(_clear, SemanticsRole.Button, ClearLabel ?: local("清空", "Clear"))
            StyleNode(_clear) { s -> s.Width(18f).Height(18f).AlignCenter().JustifyCenter() }
        }
    }

    private fun resetSearch() {
        if (Search.length == 0) return
        Search = ""
        SearchChanged?.invoke("")
    }

    fun Clear() {
        if (Disabled || BeforeClear?.invoke() == false) return
        resetSearch()
        if (ResetModelValueOnClear) {
            SelectedIndex = -1
            SelectedIndices = intArrayOf()
            if (Multiple) SelectionsChanged?.invoke(intArrayOf()) else SelectionChanged?.invoke(-1)
        }
        OnParametersUpdated()
        OnClear?.invoke()
    }

    protected fun Pick(i: Int) {
        if (Disabled || DisabledIndices.contains(i) || !match(i)) return
        if (Parents.contains(i)) {
            val expand = !Expanded.contains(i)
            Expanded = if (expand) intArrayOf(*Expanded, i) else Expanded.filter { v -> v != i }.toIntArray()
            OnParametersUpdated()
            ExpandedChanged?.invoke(i, expand)
            return
        }
        if (BeforeSelect?.invoke(i) == false) return
        if (blocked(i)) {
            InvalidSelection?.invoke(i)
            return
        }
        if (ResetSearchTermOnSelect) resetSearch()
        if (i < Links.size && Links[i].length > 0) Navigate?.invoke(Links[i])
        if (CheckableIndices.contains(i)) {
            val radio = if (i < RadioGroups.size) RadioGroups[i] else -1
            val check = radio >= 0 || IndeterminateIndices.contains(i) || !CheckedIndices.contains(i)
            IndeterminateIndices = IndeterminateIndices.filter { c -> c != i }.toIntArray()
            CheckedIndices =
                CheckedIndices.filter { c -> c != i && (radio < 0 || c >= RadioGroups.size || RadioGroups[c] != radio) }
                    .toIntArray()
            if (check) CheckedIndices = intArrayOf(*CheckedIndices, i)
            CheckedChanged?.invoke(i, check)
            ItemSelected?.invoke(i)
            OnParametersUpdated()
            return
        }
        if (Multiple) {
            if (SelectionBehavior == shadcn.SelectionBehavior.Replace) SelectedIndices = intArrayOf(i)
            else if (SelectedIndices.contains(i))
                SelectedIndices = SelectedIndices.filter { index -> index != i }.toIntArray()
            else if (SelectedIndices.size < Max) SelectedIndices = intArrayOf(*SelectedIndices, i)
            else {
                InvalidSelection?.invoke(i)
                return
            }
            OnParametersUpdated()
            if (KeepFocusOnValueChange && _query != null) Window?.Focus?.Focus(_query!!.InputNode)
            SelectionsChanged?.invoke(SelectedIndices)
            ItemSelected?.invoke(i)
            return
        }
        SelectedIndex = i
        if (!Inline) Close() else if (KeepFocusOnValueChange && _query != null) Window?.Focus?.Focus(_query!!.InputNode)
        OnParametersUpdated()
        SelectionChanged?.invoke(i)
        ItemSelected?.invoke(i)
    }

    private fun match(i: Int): Boolean {
        var j = i
        while (j < Parents.size && Parents[j] >= 0) {
            if (Parents[j] >= j) throw System.ArgumentException("Menu parents must precede their children.")
            if (!Expanded.contains(Parents[j])) return false
            j = Parents[j]
        }
        return !Searchable ||
            IgnoreFilter ||
            (if (i < SearchTerms.size && SearchTerms[i].length != 0) SearchTerms[i] else Items[i]).contains(
                Search.trim(),
                ignoreCase = true,
            )
    }

    private fun find(startInput: Int, delta: Int): Int {
        var start = startInput
        for (count in 0 until Items.size) {
            if (!Loop && (start + delta < 0 || start + delta >= Items.size)) return -1
            start = (start + delta + Items.size) % Items.size
            if (!blocked(start) && match(start)) return start
        }
        return -1
    }

    private fun blocked(index: Int): Boolean =
        Separators.contains(index) ||
            DisabledIndices.contains(index) ||
            (Multiple &&
                SelectionBehavior == shadcn.SelectionBehavior.Toggle &&
                SelectedIndices.size >= Max &&
                !SelectedIndices.contains(index))

    protected override fun BuildPanel(ctx: ClrRef<ComponentMountContext>, panel: NodeId, d: ClrRef<DisposableBag>) {
        _active = find(Math.Max(0, SelectedIndex) - 1, 1)
        MountSlot("options", ctx, panel, d)
        fun inside(nodeInput: NodeId): Boolean {
            var node = nodeInput
            while (!node.IsNone && HostArena.IsAlive(node)) {
                if (node == panel) return true
                node = HostArena.GetTopology(node).Parent
            }
            return false
        }
        HostArena.AddEventListener(
            panel,
            EventKind.Focus,
            { e -> if (!inside(e.RelatedTarget)) EntryFocus?.invoke() },
            true,
        )
        HostArena.AddEventListener(
            panel,
            EventKind.Blur,
            handler@{ e ->
                if (inside(e.RelatedTarget)) return@handler
                if (ResetSearchTermOnBlur) resetSearch()
                Leave?.invoke()
            },
            true,
        )
        if (Searchable) {
            _query =
                ctx.value.MountChild(
                    shadcn.Input().also {
                        it.Id = PartId("query")
                        it.Value = Search
                        it.Placeholder = SearchPlaceholder ?: local("搜索…", "Search…")
                        it.ValueChanged = { query ->
                            Search = query
                            _active = find(-1, 1)
                            Highlight?.invoke(_active)
                            DrawPanel(CurrentTheme)
                            SearchChanged?.invoke(query)
                        }
                        it.OnSubmit = { if (_active >= 0) Pick(_active) }
                    },
                    panel,
                    d,
                )
        }
        var list = panel
        if (Horizontal) {
            list = CreateChild(ctx, panel, PartId("list"))
            StyleNode(list) { s -> s.FlexRow().AlignCenter().Gap(4f) }
            MakeScrollable(list, true)
        }
        _rows = Array<NodeId>(Items.size) { NodeId.None }
        _branches = Array<LucideIcon?>(Items.size) { null }
        _checks = Array<NodeId>(Items.size) { NodeId.None }
        _indicators = Array<LucideIcon?>(Items.size) { null }
        _shortcuts = Array<NodeId>(Items.size) { NodeId.None }
        _contents = Array<NodeId>(Items.size) { NodeId.None }
        _groups = Array<NodeId>(Items.size) { NodeId.None }
        for (i in 0 until Items.size) {
            val index = i
            if (Separators.contains(i)) {
                _rows[i] = CreateChild(ctx, list, PartId("separator-${i}"))
                continue
            }
            if (i < GroupLabels.size && (GroupLabels[i].length > 0 || HasSlot("group-label-${i}"))) {
                val key = GroupKeys.getOrNull(i)
                _groups[i] =
                    MountPart(
                        ctx,
                        list,
                        d,
                        "group-label-${i}",
                        GroupLabels[i],
                        PartId(if (key.isNullOrEmpty()) "group-${i}" else "group-${key}"),
                    )
            }
            _rows[i] = CreateAction(ctx, list, "option-${i}", "") { Pick(index) }
            val row = _rows[i]
            if (!MountSlot("label-${i}", ctx, row, d)) {
                val label = ctx.value.CreateText(row, Items[i], PartId("label-${i}"))
                StyleNode(label) { s -> s.FlexGrow(1f).FontSize(14f) }
            }
            if (this !is shadcn.DropdownMenu || CheckableIndices.contains(i)) {
                _indicators[i] = MountPartIcon(ctx, row, d, "check-${i}", LucideCheck.Data)
                val mark = _indicators[i]
                _checks[i] = mark!!.RootNode
            }
            if (Parents.contains(i))
                _branches[i] = MountPartIcon(ctx, row, d, "expand-${i}", LucideChevronRight.Data, 14f)
            _shortcuts[i] =
                MountPart(
                    ctx,
                    row,
                    d,
                    "shortcut-${i}",
                    if (i < Shortcuts.size && Shortcuts[i].length > 0) Shortcuts[i] else null,
                    PartId("shortcut-${i}"),
                )
            _contents[i] =
                MountPart(ctx, if (Parents.contains(i)) list else row, d, "content-${i}", null, PartId("content-${i}"))
            HostArena.AddEventListener(
                row,
                EventKind.Click,
                { e ->
                    if (!Disabled && blocked(index) && !DisabledIndices.contains(index)) InvalidSelection?.invoke(index)
                },
                true,
            )
            HostArena.AddEventListener(
                row,
                EventKind.PointerEnter,
                handler@{ e ->
                    if (!HighlightOnHover || blocked(index) || _active == index) return@handler
                    _active = index
                    Highlight?.invoke(index)
                    DrawPanel(CurrentTheme)
                },
            )
        }
        _empty = MountPart(ctx, panel, d, "empty", local("没有匹配项", "No results"), PartId("empty"))
        HostArena.AddEventListener(
            panel,
            EventKind.KeyDown,
            handler@{ e ->
                val key = Interop.Key(e.KeyCode)
                if (this is shadcn.DropdownMenu && (key == VirtualKey.Left || key == VirtualKey.Right)) {
                    var item = _rows.indexOf(e.Target)
                    if (item < 0) item = _active
                    if (item >= 0 && key == VirtualKey.Right && Parents.contains(item)) {
                        ConsumeEvent(e)
                        if (!Expanded.contains(item)) Pick(item)
                        val child = find(item, 1)
                        if (child >= 0 && Parents[child] == item) {
                            _active = child
                            Window?.Focus?.Focus(_rows[child], FocusOrigin.Keyboard)
                        }
                    } else if (item.toUInt() < Parents.size.toUInt() && key == VirtualKey.Left && Parents[item] >= 0) {
                        ConsumeEvent(e)
                        val parent = Parents[item]
                        if (Expanded.contains(parent)) Pick(parent)
                        _active = parent
                        Window?.Focus?.Focus(_rows[parent], FocusOrigin.Keyboard)
                    } else
                        FindAncestor<shadcn.Menubar>()?.let { bar ->
                            ConsumeEvent(e)
                            bar.Switch(this, if (key == VirtualKey.Left) -1 else 1)
                        }
                    return@handler
                }
                if (
                    if (Horizontal) !((key == VirtualKey.Left || key == VirtualKey.Right))
                    else !((key == VirtualKey.Up || key == VirtualKey.Down))
                )
                    return@handler
                ConsumeEvent(e)
                val from = _rows.indexOf(e.Target)
                val next =
                    find(
                        if (from < 0) _active else from,
                        if ((key == VirtualKey.Up || key == VirtualKey.Left)) -1 else 1,
                    )
                if (next < 0) return@handler
                _active = next
                Highlight?.invoke(next)
                if (_active >= 0 && !Searchable) Window?.Focus?.Focus(_rows[_active], FocusOrigin.Keyboard)
                DrawPanel(CurrentTheme)
            },
            true,
        )
    }

    protected override fun DrawPanel(t: ShadTheme) {
        StyleNode(Panel) { s ->
            s.FlexColumn()
                .Padding(4f)
                .Color(t.PopoverForeground)
                .FontSize(14f)
                .Background(t.Popover)
                .BorderRadius(t.Radius)
            if (!Inline) FillPanel(s)
            if (!Inline) s.Border(1f, t.Border).BoxShadow(BoxShadowLayer(0f, 3f, 7f, 0f, ColorRgba(0u, 0u, 0u, 28u)))
        }
        MakeScrollable(Panel)
        if (_query != null && _query!!.Value != Search) {
            _query!!.Value = Search
            _query!!.OnParametersUpdated()
            _active = find(-1, 1)
        }
        var any = false
        for (i in 0 until _rows.size) {
            val match = match(i)
            ShowNode(_rows[i], match)
            if (Separators.contains(i)) {
                StyleNode(_rows[i]) { s -> s.Height(1f).Margin(4f, 0f).Background(t.Border) }
                continue
            }
            any = any or match
            val checkedItem = CheckableIndices.contains(i)
            val selected =
                if (checkedItem) CheckedIndices.contains(i)
                else if (Multiple) SelectedIndices.contains(i) else i == SelectedIndex
            if (!_groups[i].IsNone) {
                var groupVisible = match
                var j = i + 1
                while (j < _rows.size && _groups[j].IsNone && !groupVisible) {
                    groupVisible = groupVisible or match(j)
                    j++
                }
                ShowNode(_groups[i], groupVisible)
                StyleNode(_groups[i]) { s ->
                    s.FlexRow()
                        .AlignCenter()
                        .Padding(0f, 6f)
                        .Height(24f)
                        .Color(t.MutedForeground)
                        .FontSize(12f)
                        .FontWeight(500)
                    if (Dividers.contains(i)) {
                        s.BorderColor(t.Border)
                        s.Declaration.Border = Optional<EdgeInsets>(true, EdgeInsets(1f, 0f, 0f, 0f))
                    }
                }
            }
            val arrow = _branches[i]
            if (arrow != null) {
                val expanded = Expanded.contains(i)
                arrow.Icon = if (expanded) LucideChevronDown.Data else LucideChevronRight.Data
                if (!_contents[i].IsNone) ShowNode(_contents[i], match && expanded)
            }
            val mixed = checkedItem && IndeterminateIndices.contains(i)
            val mark = _indicators[i]
            if (mark != null) mark.Icon = if (mixed) LucideMinus.Data else LucideCheck.Data
            val showCheck = (selected || mixed) && !_checks[i].IsNone
            if (!_checks[i].IsNone) ShowNode(_checks[i], showCheck)
            if (!_shortcuts[i].IsNone) {
                ShowNode(_shortcuts[i], !showCheck)
                SetPartText(_shortcuts[i], Shortcuts.getOrNull(i))
                textStyle(_shortcuts[i], t.MutedForeground, 12f)
            }
            ApplyControlState(
                _rows[i],
                if (checkedItem) SemanticsRole.CheckBox else SemanticsRole.Button,
                Items[i],
                if (mixed) null else selected,
                if (mixed) local("部分选中", "Mixed") else null,
            )
            HostArena.SetStateFlag(_rows[i], ElementStateFlags.Disabled, Disabled || blocked(i) || !match)
            StyleNode(_rows[i]) { s ->
                s.FlexRow()
                    .Gap(8f)
                    .AlignCenter()
                    .Padding(0f, 6f)
                    .Height(28f)
                    .Color(if (DestructiveIndices.contains(i)) t.Destructive else t.PopoverForeground)
                    .BorderRadius(t.controlRadius * 0.75f)
                    .Opacity(if (blocked(i)) 0.5f else 1f)
                    .Background(
                        if (_active == i || ActiveIndices.contains(i) || IsNodeFocused(_rows[i])) t.Accent
                        else ColorRgba(0u, 0u, 0u, 0u)
                    )
            }
        }
        ShowNode(_empty, !any)
        textStyle(_empty, t.MutedForeground, 13f)
    }

    private fun submittedValues(): Array<String> =
        if (Multiple) SelectedIndices.map { p0 -> FormValue(p0) }.toTypedArray()
        else arrayOf<String>(if (SelectedIndex in Items.indices) FormValue(SelectedIndex) else NullableValue)

    private fun placement(): OverlayPlacement =
        if (Side == shadcn.Side.Bottom) OverlayPlacement.BottomLeft else super.Placement

    private fun initializeDefaults() {
        Width = 144f
    }

    private fun popupHeight(): Float =
        Math.Min(
                320,
                10 +
                    Math.Max(1, if (Horizontal) 1 else Items.size) * 28 +
                    (if (Searchable) 36 else 0) +
                    GroupLabels.count { g -> g.length > 0 } * 24,
            )
            .toFloat()

    private fun caption(): String =
        if (Trigger.length > 0) Trigger
        else if (Multiple && SelectedIndices.size > 0) SelectedIndices.joinToString(" · ") { Items[it] }
        else if (SelectedIndex in Items.indices) Items[SelectedIndex] else Placeholder ?: local("请选择", "Select")

    init {
        initializeDefaults()
    }
}

class Combobox : Select() {
    protected override val Searchable: Boolean
        get() = true

    private fun comboboxDefaults() {
        Width = 200f
        ResetSearchTermOnSelect = true
    }

    init {
        comboboxDefaults()
    }
}

class Command : Select() {
    protected override val Inline: Boolean
        get() = Trigger.length == 0 && !HasSlot("trigger")

    protected override val Searchable: Boolean
        get() = true

    protected override val Caption: String
        get() = if (Trigger.length > 0) Trigger else local("搜索命令…", "Search commands…")

    private fun commandDefaults() {
        Width = 380f
    }

    init {
        commandDefaults()
    }
}

class NativeSelect : Select() {
    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        super.Compose(ctx, root, d)
        HostArena.AddEventListener(
            root,
            EventKind.TextInput,
            handler@{ e ->
                if (Disabled || e.Text.isNullOrEmpty()) return@handler
                for (j in 1..Items.size) {
                    val i = (SelectedIndex + j) % Items.size
                    if (!DisabledIndices.contains(i) && Items[i].startsWith(e.Text!!, ignoreCase = true)) {
                        Pick(i)
                        ConsumeEvent(e)
                        return@handler
                    }
                }
            },
        )
    }
}

open class DropdownMenu : Select() {
    protected override val Placement: OverlayPlacement
        get() = dropdownMenuPlacement()

    protected override val Caption: String
        get() = if (Trigger.length > 0) Trigger else local("操作", "Actions")

    private fun dropdownMenuDefaults() {
        Width = 128f
    }

    private fun dropdownMenuPlacement(): OverlayPlacement =
        if (Side == shadcn.Side.Bottom) OverlayPlacement.Bottom else super.Placement

    init {
        dropdownMenuDefaults()
    }
}

class ContextMenu : DropdownMenu() {
    protected override val ContextOnly: Boolean
        get() = true
}

open class Menu : ShadChoiceGroup() {
    var Parents: IntArray = intArrayOf()
    var Expanded: IntArray = intArrayOf()
    var ExpandedChanged: System.Action1<IntArray>? = null
    var Links: Array<String> = emptyArray()
    var Navigate: System.Action1<String>? = null
    var ItemSelected: System.Action1<Int>? = null
    var UnmountOnHide: Boolean = true
    var ViewportContent: Boolean = true
    var Tooltips: Array<String> = emptyArray()
    protected open val AllowClick: Boolean
        get() = true

    protected open val Collapsed: Boolean
        get() = false

    protected open val Indicate: Boolean
        get() = false

    private data class MenuContent(val index: Int, val slot: ConditionalSlot)

    private var _arrows: Array<LucideIcon?> = emptyArray()
    private var _labels: Array<NodeId> = emptyArray()
    private val _contents = mutableListOf<MenuContent>()

    private fun parent(index: Int): Int = if (index >= 0 && index < Parents.size) Parents[index] else -1

    private fun visible(indexInput: Int): Boolean {
        var index = indexInput
        while (parent(index) >= 0) {
            if (parent(index) >= index) throw System.ArgumentException("A parent must precede its children.")
            index = parent(index)
            if (!Expanded.contains(index) || Collapsed) return false
        }
        return true
    }

    protected override fun IsDisabled(node: NodeId): Boolean = super.IsDisabled(node) || !visible(Options.indexOf(node))

    protected override fun Select(index: Int) {
        if (!AllowClick) return
        if (!Parents.contains(index)) {
            super.Select(index)
            ItemSelected?.invoke(index)
            if (index < Links.size && Links[index].length > 0) Navigate?.invoke(Links[index])
            return
        }
        Expanded =
            if (Expanded.contains(index)) Expanded.filter { i -> i != index }.toIntArray()
            else intArrayOf(*Expanded, index)
        OnParametersUpdated()
        ExpandedChanged?.invoke(Expanded)
    }

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        MountSlot("header", ctx, root, d)
        super.Compose(ctx, root, d)
        _contents.clear()
        _arrows = Array<LucideIcon?>(Options.size) { null }
        _labels = Array<NodeId>(Options.size) { NodeId.None }
        for (i in 0 until Options.size) {
            val row = Options[i]
            MountSlot("icon-${i}", ctx, row, d)
            _labels[i] = MountPart(ctx, row, d, "label-${i}", Items[i], PartId("label-${i}"))
            MountSlot("badge-${i}", ctx, row, d)
            MountSlot("action-${i}", ctx, row, d)
            if (Parents.contains(i))
                _arrows[i] = MountPartIcon(ctx, row, d, "expand-${i}", LucideChevronRight.Data, 15f)
            if (i < Tooltips.size && Tooltips[i].length > 0 || HasSlot("tooltip-${i}")) {
                val tip =
                    shadcn.Tooltip().also {
                        it.AnchorNode = row
                        it.Content = Tooltips.getOrNull(i)
                        it.Side = shadcn.Side.Right
                    }
                if (HasSlot("tooltip-${i}")) {
                    tip.SetSlot("content", GetSlot("tooltip-${i}"))
                    tip.Width = 180f
                }
                ctx.value.MountChild(tip, root, d)
                HostArena.AddEventListener(row, EventKind.PointerEnter, { _ -> tip.SetOpen(true) })
                HostArena.AddEventListener(row, EventKind.PointerLeave, { _ -> tip.Close() })
                HostArena.AddEventListener(row, EventKind.Focus, { _ -> tip.SetOpen(true) })
                HostArena.AddEventListener(row, EventKind.Blur, { _ -> tip.Close() })
            }
            if (HasSlot("content-${i}")) {
                val host = CreateChild(ctx, if (ViewportContent) root else ListNode, PartId("content-${i}"))
                if (!ViewportContent && i + 1 < Options.size) HostArena.MoveBefore(ListNode, host, Options[i + 1])
                _contents.add(MenuContent(i, NewBranch(host, d)))
            }
        }
        if (HasSlot("content")) _contents.add(MenuContent(-1, NewBranch(CreateChild(ctx, root, PartId("content")), d)))
        MountSlot("footer", ctx, root, d)
    }

    protected override fun UpdateChoices(theme: ShadTheme) {
        region(RootNode, theme)
        StyleNode(ListNode) { s -> (if (Vertical) s.FlexColumn() else s.FlexRow().AlignCenter()).Gap(4f) }
        for (part in _contents) {
            val index = part.index
            val content = part.slot
            val active =
                !Collapsed &&
                    (if (index == -1)
                        this is shadcn.Sidebar || SelectedIndex >= 0 && !HasSlot("content-${SelectedIndex}")
                    else if (Parents.contains(index)) Expanded.contains(index) else SelectedIndex == index)
            content.Update(active || !UnmountOnHide, GetSlot(if (index == -1) "content" else "content-${index}"))
            region(content.Parent, theme)
            ShowNode(content.Parent, active)
        }
        for (i in 0 until Items.size) {
            val row = Options[i]
            val visible = visible(i)
            ShowNode(row, visible)
            if (!visible) continue
            val active = SelectedIndex == i
            SetPartText(
                _labels[i],
                if (Collapsed) System.Globalization.StringInfo.GetNextTextElement(Items[i]) else Items[i],
            )
            val arrow = _arrows[i]
            if (arrow != null) {
                ShowNode(arrow.RootNode, !Collapsed)
                arrow.Icon = if (Expanded.contains(i)) LucideChevronDown.Data else LucideChevronRight.Data
                StyleNode(_labels[i]) { s -> s.FlexRow().AlignCenter().FlexGrow(if (Vertical) 1f else 0f) }
            }
            ApplyControlState(row, SemanticsRole.Button, Items[i])
            StyleNode(row) { s ->
                s.FlexRow()
                    .AlignCenter()
                    .Gap(6f)
                    .Height(theme.metrics.heights.normal)
                    .Padding(0f, 10f)
                    .FontSize(theme.labelSize)
                    .BorderRadius(theme.controlRadius)
                    .Background(if (active || IsNodeHovered(row)) theme.Accent else ColorRgba(0u, 0u, 0u, 0u))
                    .Color(if (active) theme.Primary else theme.Foreground)
                    .FontWeight(if (active) 600 else 400)
                if (parent(i) >= 0 && Vertical)
                    s.Declaration.Margin = Optional<EdgeInsets>(true, EdgeInsets(0f, 0f, 0f, 16f))
                if (Indicate && active) {
                    s.Declaration.Border = Optional<EdgeInsets>(true, EdgeInsets(0f, 0f, 2f, 0f))
                    s.BorderColor(theme.Primary)
                }
                focusRing(s, theme, row)
            }
        }
    }

    private fun initializeDefaults() {
        Vertical = true
    }

    init {
        initializeDefaults()
    }
}

class NavigationMenu : Menu() {
    var Indicator: Boolean = true
    var DisableClickTrigger: Boolean = false
    var DisableHoverTrigger: Boolean = false
    var DisablePointerLeaveClose: Boolean = false
    var DelayDuration: Int = 180
    var SkipDelayDuration: Int = 300
    protected override val Indicate: Boolean
        get() = Indicator

    protected override val AllowClick: Boolean
        get() = !DisableClickTrigger

    private var _next = -1
    private var _wait = 0.0
    private var _grace = 0.0

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        super.Compose(ctx, root, d)
        for (i in 0 until Options.size) {
            val index = i
            HostArena.AddEventListener(
                Options[i],
                EventKind.PointerEnter,
                handler@{ e ->
                    if (DisableHoverTrigger || IsNodeDisabled(Options[index])) return@handler
                    _next = index
                    _wait = if (_grace > 0.0) 0.0 else DelayDuration.toDouble()
                },
            )
        }
        HostArena.AddEventListener(
            root,
            EventKind.PointerLeave,
            handler@{ e ->
                _next = -1
                if (DisablePointerLeaveClose || DisableHoverTrigger) return@handler
                _grace = SkipDelayDuration.toDouble()
                if (Expanded.size > 0) {
                    Expanded = intArrayOf()
                    ExpandedChanged?.invoke(Expanded)
                }
                if (SelectedIndex >= 0 && HasSlot("content-${SelectedIndex}")) SelectedIndex = -1
                OnParametersUpdated()
            },
        )
    }

    protected override fun OnMounted() {
        super.OnMounted()
        WatchAnimationFrames(
            handler@{ ms ->
                _grace -= ms
                if (_next < 0) return@handler
                _wait -= ms
                if (_wait > 0.0) return@handler
                val i = _next
                _next = -1
                if (Parents.contains(i)) {
                    if (!Expanded.contains(i)) {
                        Expanded = intArrayOf(*Expanded, i)
                        ExpandedChanged?.invoke(Expanded)
                        OnParametersUpdated()
                    }
                } else if (HasSlot("content-${i}")) {
                    SelectedIndex = i
                    OnParametersUpdated()
                    SelectionChanged?.invoke(i)
                }
            }
        ) {
            _next >= 0 || _grace > 0.0
        }
    }

    private fun initializeDefaults() {
        Vertical = false
    }

    init {
        initializeDefaults()
    }
}

class Sidebar : Menu() {
    var Open: Boolean = true
    var OpenChanged: System.Action1<Boolean>? = null
    var Collapsible: Boolean = true
    var Rail: Boolean = true
    var Right: Boolean = false
    var Floating: Boolean = false
    var Inset: Boolean = false
    var Width: Float = 220f
    protected override val Collapsed: Boolean
        get() = Collapsible && !Open

    private var _toggle = NodeId.None
    private lateinit var _toggleIcon: LucideIcon

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        _toggle =
            CreateAction(
                ctx,
                root,
                "toggle",
                "",
                {
                    Open = !Open
                    OnParametersUpdated()
                    OpenChanged?.invoke(Open)
                },
            )
        _toggleIcon = MountPartIcon(ctx, _toggle, d, "toggle-icon", LucideChevronLeft.Data)
        super.Compose(ctx, root, d)
    }

    protected override fun UpdateChoices(theme: ShadTheme) {
        super.UpdateChoices(theme)
        StyleNode(RootNode) { s ->
            s.FlexColumn()
                .Width(if (Collapsed) 52f else Width)
                .Gap(6f)
                .Padding(6f)
                .Background(theme.Sidebar)
                .Color(theme.SidebarForeground)
            if (Floating) s.Border(1f, theme.SidebarBorder).BorderRadius(theme.Radius).BoxShadow(DefaultShadow)
            if (Inset) s.Margin(8f, 8f).BorderRadius(theme.Radius).Background(theme.Card).BoxShadow(DefaultShadow)
            if (Right) s.Declaration.AlignItems = Optional<UByte>(true, 3u)
        }
        Interop.Align(HostArena, RootNode, if (Right) AlignSelf.End else AlignSelf.Start)
        ShowNode(_toggle, Rail && Collapsible)
        _toggleIcon.Icon = if (Open != Right) LucideChevronLeft.Data else LucideChevronRight.Data
        actionStyle(_toggle, false, false, false, false, local("切换侧栏", "Toggle sidebar"))
    }
}

class Menubar : Container() {
    var Loop: Boolean = true

    private fun menus(): Array<shadcn.DropdownMenu> =
        HostArena.mounted()
            .filterIsInstance<shadcn.DropdownMenu>()
            .filter { m -> !m.Disabled && !m.RootNode.IsNone && HostArena.GetTopology(m.RootNode).Parent == RootNode }
            .toTypedArray()

    internal fun Switch(current: Select, step: Int) {
        val menus = menus()
        val index = System.Array.FindIndex(menus) { m -> m == current }
        if (index < 0 || menus.size < 2) return
        val next = index + step
        if (!Loop && next.toUInt() >= menus.size.toUInt()) return
        val target = menus[(next + menus.size) % menus.size]
        current.Close()
        Window?.Focus?.Focus(target.RootNode, FocusOrigin.Keyboard)
        target.SetOpen(true)
    }

    protected override fun OnMounted() {
        super.OnMounted()
        for (menu in menus()) {
            HostArena.AddEventListener(
                menu.RootNode,
                EventKind.PointerEnter,
                handler@{ e ->
                    val active = menus().firstOrNull { m -> m.Open }
                    if (active == null || active == menu) return@handler
                    active.Close()
                    menu.SetOpen(true)
                },
            )
        }
    }

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        super.Compose(ctx, root, d)
        HostArena.AddEventListener(
            root,
            EventKind.KeyDown,
            handler@{ e ->
                if (
                    Window == null ||
                        !((Interop.Key(e.KeyCode) == VirtualKey.Left || Interop.Key(e.KeyCode) == VirtualKey.Right))
                )
                    return@handler
                val items = Window!!.Focus.GetTabOrder(root)
                if (items.size == 0) return@handler
                val next =
                    items.indexOf(Window!!.Focus.FocusedNode) +
                        (if (Interop.Key(e.KeyCode) == VirtualKey.Left) -1 else 1)
                if (!Loop && (next < 0 || next >= items.size)) return@handler
                Window!!.Focus.Focus(items[(next + items.size) % items.size], FocusOrigin.Keyboard)
                e.PreventDefault()
            },
        )
    }

    protected override fun Update(theme: ShadTheme) {
        StyleNode(RootNode) { s ->
            s.FlexRow().Gap(3f).AlignCenter().Border(1f, theme.Border).Padding(3f).BorderRadius(theme.controlRadius)
        }
    }
}
