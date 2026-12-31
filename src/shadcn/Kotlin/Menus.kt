package shadcn.impl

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
import shadcn.*

class SelectState {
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

    fun Select.formValue(index: Int): String = if (index < FormValues.size) FormValues[index] else Items[index]

    fun Select.compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        BaseSelectCompose(ctx, root, d)
        if (InlineCore) return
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
            _caption = MountPart(ctx, root, d, "value", CaptionCore, PartId("value"))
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

    fun Select.drawTrigger(t: ShadTheme) {
        if (_chevron == null) return
        HostArena.SetText(RootNode, null)
        SetPartText(_caption, CaptionCore)
        StyleNode(_caption) { s ->
            s.FlexRow().AlignCenter().FlexGrow(1f)
            s.Declaration.WhiteSpace = Optional<CssWhiteSpace>(true, CssWhiteSpace.NoWrap)
            s.Declaration.TextOverflow = Optional<CssTextOverflow>(true, CssTextOverflow.Ellipsis)
        }
        _chevron!!.Color = t.MutedForeground
        StyleNode(RootNode) { s ->
            s.FlexRow()
                .AlignCenter()
                .Gap(6f)
                .Height(if (Size == shadcn.Size.Sm) t.metrics.heights.sm else t.metrics.heights.normal)
                .Border(1f, if (Invalid) t.Destructive else t.Input)
                .BorderRadius(t.controlRadius)
                .FontSize(t.labelSize)
                .Color(t.Foreground)
            s.Declaration.Padding =
                Optional<EdgeInsets>(true, EdgeInsets(0f, if (this is shadcn.NativeSelect) 10f else 8f, 0f, 10f))
            if (this is shadcn.Combobox) s.Width(200f)
            focusRing(s, t, RootNode)
        }
        if (!_clear.IsNone) {
            ShowNode(_clear, SelectedIndex >= 0 || SelectedIndices.size != 0 || Search.length > 0)
            ApplyControlState(_clear, SemanticsRole.Button, ClearLabel ?: local("清空", "Clear"))
            StyleNode(_clear) { s -> s.Width(18f).Height(18f).AlignCenter().JustifyCenter() }
        }
    }

    private fun Select.resetSearch() {
        if (Search.length == 0) return
        Search = ""
        SearchChanged?.invoke("")
    }

    fun Select.clear() {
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

    fun Select.pick(i: Int) {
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
        if (!InlineCore) Close()
        else if (KeepFocusOnValueChange && _query != null) Window?.Focus?.Focus(_query!!.InputNode)
        OnParametersUpdated()
        SelectionChanged?.invoke(i)
        ItemSelected?.invoke(i)
    }

    private fun Select.match(i: Int): Boolean {
        var j = i
        while (j < Parents.size && Parents[j] >= 0) {
            if (Parents[j] >= j) throw System.ArgumentException("Menu parents must precede their children.")
            if (!Expanded.contains(Parents[j])) return false
            j = Parents[j]
        }
        return !SearchableCore ||
            IgnoreFilter ||
            (if (i < SearchTerms.size && SearchTerms[i].length != 0) SearchTerms[i] else Items[i]).contains(
                Search.trim(),
                ignoreCase = true,
            )
    }

    private fun Select.find(startInput: Int, delta: Int): Int {
        var start = startInput
        for (count in 0 until Items.size) {
            if (!Loop && (start + delta < 0 || start + delta >= Items.size)) return -1
            start = (start + delta + Items.size) % Items.size
            if (!blocked(start) && match(start)) return start
        }
        return -1
    }

    private fun Select.blocked(index: Int): Boolean =
        Separators.contains(index) ||
            DisabledIndices.contains(index) ||
            (Multiple &&
                SelectionBehavior == shadcn.SelectionBehavior.Toggle &&
                SelectedIndices.size >= Max &&
                !SelectedIndices.contains(index))

    fun Select.buildPanel(ctx: ClrRef<ComponentMountContext>, panel: NodeId, d: ClrRef<DisposableBag>) {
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
        if (SearchableCore) {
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
                            DrawPanelCore(CurrentTheme)
                            SearchChanged?.invoke(query)
                        }
                        it.OnSubmit = { if (_active >= 0) PickCore(_active) }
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
            _rows[i] = CreateAction(ctx, list, "option-${i}", "") { PickCore(index) }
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
                    DrawPanelCore(CurrentTheme)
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
                        if (!Expanded.contains(item)) PickCore(item)
                        val child = find(item, 1)
                        if (child >= 0 && Parents[child] == item) {
                            _active = child
                            Window?.Focus?.Focus(_rows[child], FocusOrigin.Keyboard)
                        }
                    } else if (item.toUInt() < Parents.size.toUInt() && key == VirtualKey.Left && Parents[item] >= 0) {
                        ConsumeEvent(e)
                        val parent = Parents[item]
                        if (Expanded.contains(parent)) PickCore(parent)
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
                if (_active >= 0 && !SearchableCore) Window?.Focus?.Focus(_rows[_active], FocusOrigin.Keyboard)
                DrawPanelCore(CurrentTheme)
            },
            true,
        )
    }

    fun Select.drawPanel(t: ShadTheme) {
        StyleNode(PanelCore) { s ->
            s.FlexColumn()
                .Padding(4f)
                .Color(t.PopoverForeground)
                .FontSize(14f)
                .Background(t.Popover)
                .BorderRadius(t.Radius)
            if (!InlineCore) FillPanelCore(s)
            if (!InlineCore)
                s.Border(1f, t.Border).BoxShadow(BoxShadowLayer(0f, 3f, 7f, 0f, ColorRgba(0u, 0u, 0u, 28u)))
        }
        MakeScrollable(PanelCore)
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

    fun Select.submittedValues(): Array<String> =
        if (Multiple) SelectedIndices.map { p0 -> FormValue(p0) }.toTypedArray()
        else arrayOf<String>(if (SelectedIndex in Items.indices) FormValue(SelectedIndex) else NullableValue)

    fun Select.clickOpens(): Boolean = OpenOnClick

    fun Select.placement(): OverlayPlacement =
        if (Side == shadcn.Side.Bottom) OverlayPlacement.BottomLeft else BaseSelectPlacement

    fun Select.initializeDefaults() {
        Width = 144f
    }

    fun Select.searchable(): Boolean = false

    fun Select.kind(): OverlayKind = OverlayKind.Dropdown

    fun Select.popupHeight(): Float =
        Math.Min(
                320,
                10 +
                    Math.Max(1, if (Horizontal) 1 else Items.size) * 28 +
                    (if (SearchableCore) 36 else 0) +
                    GroupLabels.count { g -> g.length > 0 } * 24,
            )
            .toFloat()

    fun Select.showTrigger(): Boolean = !InlineCore

    fun Select.caption(): String =
        if (Trigger.length > 0) Trigger
        else if (Multiple && SelectedIndices.size > 0) SelectedIndices.joinToString(" · ") { Items[it] }
        else if (SelectedIndex in Items.indices) Items[SelectedIndex] else Placeholder ?: local("请选择", "Select")
}

fun NativeSelect.nativeSelectCompose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
    BaseNativeSelectCompose(ctx, root, d)
    HostArena.AddEventListener(
        root,
        EventKind.TextInput,
        handler@{ e ->
            if (Disabled || e.Text.isNullOrEmpty()) return@handler
            for (j in 1..Items.size) {
                val i = (SelectedIndex + j) % Items.size
                if (!DisabledIndices.contains(i) && Items[i].startsWith(e.Text!!, ignoreCase = true)) {
                    PickCore(i)
                    ConsumeEvent(e)
                    return@handler
                }
            }
        },
    )
}

class MenuState {
    private data class MenuContent(val index: Int, val slot: ConditionalSlot)

    private var _arrows: Array<LucideIcon?> = emptyArray()
    private var _labels: Array<NodeId> = emptyArray()
    private val _contents = mutableListOf<MenuContent>()

    private fun Menu.parent(index: Int): Int = if (index >= 0 && index < Parents.size) Parents[index] else -1

    private fun Menu.visible(indexInput: Int): Boolean {
        var index = indexInput
        while (parent(index) >= 0) {
            if (parent(index) >= index) throw System.ArgumentException("A parent must precede its children.")
            index = parent(index)
            if (!Expanded.contains(index) || CollapsedCore) return false
        }
        return true
    }

    fun Menu.isDisabled(node: NodeId): Boolean = BaseMenuIsDisabled(node) || !visible(OptionsCore.indexOf(node))

    fun Menu.select(index: Int) {
        if (!AllowClickCore) return
        if (!Parents.contains(index)) {
            BaseMenuSelect(index)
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

    fun Menu.compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        MountSlot("header", ctx, root, d)
        BaseMenuCompose(ctx, root, d)
        _contents.clear()
        _arrows = Array<LucideIcon?>(OptionsCore.size) { null }
        _labels = Array<NodeId>(OptionsCore.size) { NodeId.None }
        for (i in 0 until OptionsCore.size) {
            val row = OptionsCore[i]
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
                val host = CreateChild(ctx, if (ViewportContent) root else ListNodeCore, PartId("content-${i}"))
                if (!ViewportContent && i + 1 < OptionsCore.size)
                    HostArena.MoveBefore(ListNodeCore, host, OptionsCore[i + 1])
                _contents.add(MenuContent(i, NewBranch(host, d)))
            }
        }
        if (HasSlot("content")) _contents.add(MenuContent(-1, NewBranch(CreateChild(ctx, root, PartId("content")), d)))
        MountSlot("footer", ctx, root, d)
    }

    fun Menu.updateChoices(t: ShadTheme) {
        region(RootNode, t)
        StyleNode(ListNodeCore) { s -> (if (Vertical) s.FlexColumn() else s.FlexRow().AlignCenter()).Gap(4f) }
        for (part in _contents) {
            val index = part.index
            val content = part.slot
            val active =
                !CollapsedCore &&
                    (if (index == -1)
                        this is shadcn.Sidebar || SelectedIndex >= 0 && !HasSlot("content-${SelectedIndex}")
                    else if (Parents.contains(index)) Expanded.contains(index) else SelectedIndex == index)
            content.Update(active || !UnmountOnHide, GetSlot(if (index == -1) "content" else "content-${index}"))
            region(content.Parent, t)
            ShowNode(content.Parent, active)
        }
        for (i in 0 until Items.size) {
            val row = OptionsCore[i]
            val visible = visible(i)
            ShowNode(row, visible)
            if (!visible) continue
            val active = SelectedIndex == i
            SetPartText(
                _labels[i],
                if (CollapsedCore) System.Globalization.StringInfo.GetNextTextElement(Items[i]) else Items[i],
            )
            val arrow = _arrows[i]
            if (arrow != null) {
                ShowNode(arrow.RootNode, !CollapsedCore)
                arrow.Icon = if (Expanded.contains(i)) LucideChevronDown.Data else LucideChevronRight.Data
                StyleNode(_labels[i]) { s -> s.FlexRow().AlignCenter().FlexGrow(if (Vertical) 1f else 0f) }
            }
            ApplyControlState(row, SemanticsRole.Button, Items[i])
            StyleNode(row) { s ->
                s.FlexRow()
                    .AlignCenter()
                    .Gap(6f)
                    .Height(t.metrics.heights.normal)
                    .Padding(0f, 10f)
                    .FontSize(t.labelSize)
                    .BorderRadius(t.controlRadius)
                    .Background(if (active || IsNodeHovered(row)) t.Accent else ColorRgba(0u, 0u, 0u, 0u))
                    .Color(if (active) t.Primary else t.Foreground)
                    .FontWeight(if (active) 600 else 400)
                if (parent(i) >= 0 && Vertical)
                    s.Declaration.Margin = Optional<EdgeInsets>(true, EdgeInsets(0f, 0f, 0f, 16f))
                if (IndicateCore && active) {
                    s.Declaration.Border = Optional<EdgeInsets>(true, EdgeInsets(0f, 0f, 2f, 0f))
                    s.BorderColor(t.Primary)
                }
                focusRing(s, t, row)
            }
        }
    }

    fun Menu.allowClick(): Boolean = true

    fun Menu.collapsed(): Boolean = false

    fun Menu.indicate(): Boolean = false

    fun Menu.initializeDefaults() {
        Vertical = true
    }
}

class NavigationMenuState {
    private var _next = -1
    private var _wait = 0.0
    private var _grace = 0.0

    fun NavigationMenu.compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        BaseNavigationMenuCompose(ctx, root, d)
        for (i in 0 until OptionsCore.size) {
            val index = i
            HostArena.AddEventListener(
                OptionsCore[i],
                EventKind.PointerEnter,
                handler@{ e ->
                    if (DisableHoverTrigger || IsNodeDisabled(OptionsCore[index])) return@handler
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

    fun NavigationMenu.onMounted() {
        BaseNavigationMenuOnMounted()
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

    fun NavigationMenu.initializeDefaults() {
        Vertical = false
    }

    fun NavigationMenu.indicate(): Boolean = Indicator

    fun NavigationMenu.allowClick(): Boolean = !DisableClickTrigger
}

class SidebarState {
    private var _toggle = NodeId.None
    private lateinit var _toggleIcon: LucideIcon

    fun Sidebar.compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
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
        BaseSidebarCompose(ctx, root, d)
    }

    fun Sidebar.updateChoices(t: ShadTheme) {
        BaseSidebarUpdateChoices(t)
        StyleNode(RootNode) { s ->
            s.FlexColumn()
                .Width(if (CollapsedCore) 52f else Width)
                .Gap(6f)
                .Padding(6f)
                .Background(t.Sidebar)
                .Color(t.SidebarForeground)
            if (Floating) s.Border(1f, t.SidebarBorder).BorderRadius(t.Radius).BoxShadow(DefaultShadow)
            if (Inset) s.Margin(8f, 8f).BorderRadius(t.Radius).Background(t.Card).BoxShadow(DefaultShadow)
            if (Right) s.Declaration.AlignItems = Optional<UByte>(true, 3u)
        }
        Interop.Align(HostArena, RootNode, if (Right) AlignSelf.End else AlignSelf.Start)
        ShowNode(_toggle, Rail && Collapsible)
        _toggleIcon.Icon = if (Open != Right) LucideChevronLeft.Data else LucideChevronRight.Data
        actionStyle(_toggle, false, false, false, false, local("切换侧栏", "Toggle sidebar"))
    }

    fun Sidebar.collapsed(): Boolean = Collapsible && !Open
}

private fun Menubar.menus(): Array<shadcn.DropdownMenu> =
    HostArena.mounted()
        .filterIsInstance<shadcn.DropdownMenu>()
        .filter { m -> !m.Disabled && !m.RootNode.IsNone && HostArena.GetTopology(m.RootNode).Parent == RootNode }
        .toTypedArray()

fun Menubar.menubarSwitch(current: shadcn.Select, step: Int) {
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

fun Menubar.menubarOnMounted() {
    BaseMenubarOnMounted()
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

fun Menubar.menubarCompose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
    BaseMenubarCompose(ctx, root, d)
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
                items.indexOf(Window!!.Focus.FocusedNode) + (if (Interop.Key(e.KeyCode) == VirtualKey.Left) -1 else 1)
            if (!Loop && (next < 0 || next >= items.size)) return@handler
            Window!!.Focus.Focus(items[(next + items.size) % items.size], FocusOrigin.Keyboard)
            e.PreventDefault()
        },
    )
}

fun Menubar.menubarUpdate(t: ShadTheme) {
    StyleNode(RootNode) { s ->
        s.FlexRow().Gap(3f).AlignCenter().Border(1f, t.Border).Padding(3f).BorderRadius(t.controlRadius)
    }
}

fun Combobox.comboboxDefaults() {
    Width = 200f
    ResetSearchTermOnSelect = true
}

fun Combobox.comboboxSearchable(): Boolean = true

fun Command.commandInline(): Boolean = Trigger.length == 0 && !HasSlot("trigger")

fun Command.commandSearchable(): Boolean = true

fun Command.commandCaption(): String = if (Trigger.length > 0) Trigger else local("搜索命令…", "Search commands…")

fun Command.commandDefaults() {
    Width = 380f
}

fun DropdownMenu.dropdownMenuDefaults() {
    Width = 128f
}

fun DropdownMenu.dropdownMenuPlacement(): OverlayPlacement =
    if (Side == shadcn.Side.Bottom) OverlayPlacement.Bottom else BaseDropdownMenuPlacement

fun DropdownMenu.dropdownMenuCaption(): String = if (Trigger.length > 0) Trigger else local("操作", "Actions")

fun ContextMenu.contextMenuContextOnly(): Boolean = true
