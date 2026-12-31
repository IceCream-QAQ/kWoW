package shadcn

import System.Math
import WowUI.Core.*
import WowUI.Lucide.Icons.*
import WowUI.Style.ColorRgba
import WowUI.Style.Optional
import kotlin.clr.ClrRef

abstract class MultiChoice : ShadControl() {
    var Items: Array<String> = emptyArray()
    var Selected: IntArray = intArrayOf()
    var DisabledIndices: IntArray = intArrayOf()
    var Max: Int = Int.MAX_VALUE
    var Multiple: Boolean = true
    var Collapsible: Boolean = true
    var Vertical: Boolean = false
    var Loop: Boolean = true
    var RovingFocus: Boolean = true
    var Spacing: Float = 6f
    var SelectionChanged: System.Action1<IntArray>? = null
    protected override val Tag: ElementTag
        get() = ElementTag.Div

    protected var Triggers: Array<NodeId> = emptyArray()
        private set

    protected abstract fun DrawItem(t: ShadTheme, index: Int, selected: Boolean)

    protected override fun IsDisabled(node: NodeId): Boolean {
        val index = Triggers.indexOf(node)
        return Disabled ||
            DisabledIndices.contains(index) ||
            (Multiple && Selected.size >= Max && !Selected.contains(index))
    }

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        Triggers = Array<NodeId>(Items.size) { NodeId.None }
        for (i in 0 until Items.size) {
            val index = i
            Triggers[i] = CreateAction(ctx, root, "item-${i}", Items[i]) { toggleIndex(index) }
            val trigger = Triggers[i]
            if (HasSlot("label-${i}")) HostArena.SetText(trigger, null)
            HostArena.AddEventListener(
                trigger,
                EventKind.KeyDown,
                handler@{ e ->
                    val delta =
                        when {
                            (Interop.Key(e.KeyCode) == VirtualKey.Up || Interop.Key(e.KeyCode) == VirtualKey.Left) -> -1
                            (Interop.Key(e.KeyCode) == VirtualKey.Down || Interop.Key(e.KeyCode) == VirtualKey.Right) ->
                                1
                            else -> 0
                        }
                    if (!RovingFocus || delta == 0 || Disabled) return@handler
                    ConsumeEvent(e)
                    for (j in 1..Triggers.size) {
                        var target = index + delta * j
                        if (!Loop && (target < 0 || target >= Triggers.size)) break
                        target = (target + Triggers.size) % Triggers.size
                        if (!IsNodeDisabled(Triggers[target])) {
                            Window?.Focus?.Focus(Triggers[target], FocusOrigin.Keyboard)
                            break
                        }
                    }
                },
            )
            MountSlot("label-${i}", ctx, trigger, d)
            AfterItem(ctx, root, d, i)
        }
    }

    protected open fun AfterItem(
        ctx: ClrRef<ComponentMountContext>,
        parent: NodeId,
        d: ClrRef<DisposableBag>,
        index: Int,
    ) {}

    private fun toggleIndex(index: Int) {
        if (Selected.contains(index)) {
            if (!Collapsible && Selected.size == 1) return
            Selected = Selected.filter { i -> i != index }.toIntArray()
        } else Selected = if (Multiple) intArrayOf(*Selected, index) else intArrayOf(index)
        OnParametersUpdated()
        SelectionChanged?.invoke(Selected)
    }

    protected override fun Update(theme: ShadTheme) {
        if (Items.size != Triggers.size || Max < 1)
            throw System.ArgumentException("Rebuild the group when item count changes. Max must be positive.")
        StyleNode(RootNode) { s -> (if (Vertical) s.FlexColumn() else s.FlexRow().AlignCenter()).Gap(Spacing) }
        var focus = System.Array.FindIndex(Triggers) { n -> !IsNodeDisabled(n) }
        if (
            Selected.size > 0 &&
                (Selected[0]).toUInt() < Triggers.size.toUInt() &&
                !IsNodeDisabled(Triggers[Selected[0]])
        )
            focus = Selected[0]
        for (i in 0 until Triggers.size) {
            HostArena.SetTabIndex(Triggers[i], if (!RovingFocus || i == focus) 0 else -1)
            DrawItem(theme, i, Selected.contains(i))
        }
    }
}

open class CheckboxGroup : MultiChoice() {
    var ParentLabel: String? = null
    var AllValues: IntArray? = null
    internal val Selectable: IntArray
        get() = selectable()

    var Buttons: Boolean = false
    var ItemSizes: Array<Size> = emptyArray()
    var ItemVariants: Array<Variant> = emptyArray()
    var Size: Size = shadcn.Size.Default
    var Variant: Variant = shadcn.Variant.Outline

    private var _parent: shadcn.Checkbox? = null
    private var _boxes: Array<NodeId> = emptyArray()
    private var _checks: Array<NodeId> = emptyArray()
    private var _labels: Array<NodeId> = emptyArray()

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        if (ParentLabel != null) {
            _parent =
                ctx.value.MountChild(
                    shadcn.Checkbox().also {
                        it.Label = ParentLabel ?: ""
                        it.Id = PartId("parent")
                        it.ButtonAppearance = Buttons
                        it.CheckedChanged = { all ->
                            val enabled = Selectable
                            val keep = Selected.filterNot { enabled.contains(it) }.distinct()
                            Selected = (if (all) keep + enabled.toList() else keep).take(Max).toIntArray()
                            OnParametersUpdated()
                            SelectionChanged?.invoke(Selected)
                        }
                    },
                    root,
                    d,
                )
        }
        _boxes = Array<NodeId>(Items.size) { NodeId.None }
        _checks = Array<NodeId>(Items.size) { NodeId.None }
        _labels = Array<NodeId>(Items.size) { NodeId.None }
        super.Compose(ctx, root, d)
    }

    protected override fun AfterItem(
        ctx: ClrRef<ComponentMountContext>,
        parent: NodeId,
        d: ClrRef<DisposableBag>,
        index: Int,
    ) {
        if (Buttons) return
        val row = Triggers[index]
        val first = HostArena.GetTopology(row).FirstChild
        HostArena.SetText(row, null)
        _boxes[index] = CreateChild(ctx, row, PartId("box-${index}"))
        val box = _boxes[index]
        if (!first.IsNone) HostArena.MoveBefore(row, box, first)
        _checks[index] = MountPartIcon(ctx, box, d, "check-${index}", LucideCheck.Data, 13f).RootNode
        if (!HasSlot("label-${index}"))
            _labels[index] = ctx.value.CreateText(row, Items[index], PartId("label-${index}"))
    }

    protected override fun Update(theme: ShadTheme) {
        super.Update(theme)
        if (_parent == null) return
        val options = Selectable
        val count = options.count { i -> Selected.contains(i) }
        _parent!!.Theme = theme
        _parent!!.Disabled = Disabled || options.size == 0
        _parent!!.Checked = count > 0 && count == options.size
        _parent!!.Indeterminate = count > 0 && count < options.size
        _parent!!.OnParametersUpdated()
    }

    protected override fun DrawItem(t: ShadTheme, index: Int, selected: Boolean) {
        val node = Triggers[index]
        if (!_boxes[index].IsNone) {
            checkBoxStyle(_boxes[index], node, t, selected)
            ShowNode(_checks[index], selected)
            SetPartText(_labels[index], Items[index])
        } else if (!HasSlot("label-${index}")) HostArena.SetText(node, Items[index])
        ApplyControlState(node, SemanticsRole.CheckBox, Items[index], selected)
        val size = if (index < ItemSizes.size) ItemSizes[index] else Size
        val variant = if (index < ItemVariants.size) ItemVariants[index] else Variant
        if (Buttons)
            StyleNode(node) { s ->
                s.FlexRow()
                    .AlignCenter()
                    .JustifyCenter()
                    .Height(t.metrics.heights.forSize(size))
                    .Padding(0f, t.metrics.padding.forSize(size))
                    .Color(if (selected) t.PrimaryForeground else t.Foreground)
                    .FontSize(t.labelSize)
                    .FontWeight(500)
                    .Background(
                        if (selected) t.Primary else if (IsNodeHovered(node)) t.Muted else ColorRgba(0u, 0u, 0u, 0u)
                    )
                    .BorderRadius(t.controlRadius)
                if (variant == shadcn.Variant.Outline) s.Border(1f, t.Input)
                focusRing(s, t, node)
            }
        else
            StyleNode(node) { s ->
                s.FlexRow()
                    .AlignCenter()
                    .Height(26f)
                    .Gap(8f)
                    .FontSize(t.labelSize)
                    .Color(t.Foreground)
                    .BorderRadius(t.controlRadius)
                    .Opacity(if (IsNodeDisabled(node)) 0.5f else 1f)
            }
    }

    private fun selectable(): IntArray =
        (AllValues ?: IntArray(Items.size) { it })
            .filter { i -> i >= 0 && i < Items.size && !DisabledIndices.contains(i) }
            .distinct()
            .toIntArray()

    private fun initializeDefaults() {
        Vertical = true
    }

    init {
        initializeDefaults()
    }
}

class ToggleGroup : CheckboxGroup() {
    private fun toggleGroupDefaults() {
        Buttons = true
        Vertical = false
        Spacing = 0f
        Variant = shadcn.Variant.Default
    }

    init {
        toggleGroupDefaults()
    }
}

open class Accordion : MultiChoice() {
    var UnmountOnHide: Boolean = true
    var ForceMount: IntArray = intArrayOf()
    var UnmountItems: IntArray = intArrayOf()

    private val _panels = System.Collections.Generic.List<ConditionalSlot>()
    private val _icons = System.Collections.Generic.List<LucideIcon?>()

    protected override fun AfterItem(
        ctx: ClrRef<ComponentMountContext>,
        parent: NodeId,
        d: ClrRef<DisposableBag>,
        index: Int,
    ) {
        val trigger = Triggers[index]
        if (!HasSlot("label-${index}")) {
            HostArena.SetText(trigger, null)
            val label = ctx.value.CreateText(trigger, Items[index], PartId("label-${index}"))
            StyleNode(label) { s -> s.FlexGrow(1f) }
        }
        _icons.Add(
            if (MountSlot("icon-${index}", ctx, trigger, d)) null
            else MountPartIcon(ctx, trigger, d, "icon-${index}", LucideChevronDown.Data)
        )
        val container = CreateChild(ctx, parent, PartId("panel-${index}"))
        _panels.Add(NewBranch(container, d))
    }

    protected override fun DrawItem(t: ShadTheme, index: Int, selected: Boolean) {
        val node = Triggers[index]
        ApplyControlState(node, SemanticsRole.Button, Items[index], null, if (selected) "expanded" else "collapsed")
        val icon = _icons[index]
        if (icon != null) {
            icon.Icon = if (selected) LucideChevronUp.Data else LucideChevronDown.Data
            icon.Color = t.MutedForeground
        }
        StyleNode(node) { s ->
            s.FlexRow()
                .AlignCenter()
                .Height(t.metrics.heights.normal)
                .Padding(0f, 6f)
                .Color(t.Foreground)
                .FontWeight(500)
                .FontSize(t.labelSize)
                .BorderColor(t.Border)
            s.Declaration.Border = Optional<EdgeInsets>(true, EdgeInsets(0f, 0f, 1f, 0f))
            if (IsNodeHovered(node)) s.Background(t.Accent)
            focusRing(s, t, node)
        }
        val panel = _panels[index]
        panel.Update(
            selected || !UnmountOnHide && !UnmountItems.contains(index) || ForceMount.contains(index),
            GetSlot("content-${index}"),
        )
        region(panel.Parent, t)
        ShowNode(panel.Parent, selected)
    }

    protected override fun OnUnmounting() {
        _panels.Clear()
        _icons.Clear()
        super.OnUnmounting()
    }

    private fun initializeDefaults() {
        Vertical = true
        Multiple = false
        RovingFocus = false
    }

    init {
        initializeDefaults()
    }
}

class Trace : Accordion() {
    private fun traceDefaults() {
        Multiple = true
    }

    init {
        traceDefaults()
    }
}

class Breadcrumb : ShadChoiceGroup() {
    var Separator: String? = null
    var Hrefs: Array<String> = emptyArray()
    var Navigate: System.Action1<String>? = null

    protected override fun Select(index: Int) {
        super.Select(index)
        if (index < Hrefs.size && !Hrefs[index].isNullOrEmpty()) Navigate?.invoke(Hrefs[index])
    }

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        super.Compose(ctx, root, d)
        for (i in 0 until Options.size) {
            if (i > 0 && !MountSlot("separator-${i}", ctx, ListNode, d, Options[i])) {
                if (Separator == null)
                    MountPartIcon(ctx, ListNode, d, "separator-${i}", LucideChevronRight.Data, 14f, Options[i])
                else ctx.value.CreateTextBefore(ListNode, Options[i], Separator)
            }
            MountSlot("label-${i}", ctx, Options[i], d)
        }
    }

    protected override fun UpdateChoices(theme: ShadTheme) {
        region(RootNode, theme)
        StyleNode(ListNode) { s -> s.FlexRow().AlignCenter().Gap(6f) }
        for (i in 0 until Options.size) {
            val node = Options[i]
            val current = SelectedIndex == i
            if (!HasSlot("label-${i}")) HostArena.SetText(node, Items[i])
            ApplyControlState(node, SemanticsRole.Button, Items[i])
            StyleNode(node) { s ->
                val link = i < Hrefs.size && Hrefs[i].length > 0
                s.FlexRow()
                    .AlignCenter()
                    .Height(20f)
                    .FontSize(theme.labelSize)
                    .Color(if (!link || current || IsNodeHovered(node)) theme.Foreground else theme.MutedForeground)
                focusRing(s, theme, node)
            }
        }
    }
}

class Stepper : ShadChoiceGroup() {
    var Linear: Boolean = false
    var Announce: Boolean = true
    var Completed: IntArray = intArrayOf()
    var Descriptions: Array<String> = emptyArray()

    private var _marks: Array<NodeId> = emptyArray()
    private var _titles: Array<NodeId> = emptyArray()
    private var _hints: Array<NodeId> = emptyArray()
    private var _lines: Array<NodeId> = emptyArray()
    private var _numbers: Array<NodeId> = emptyArray()
    private var _checks: Array<NodeId> = emptyArray()

    protected override fun IsDisabled(node: NodeId): Boolean =
        super.IsDisabled(node) || (Linear && Options.indexOf(node) > SelectedIndex + 1)

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        super.Compose(ctx, root, d)
        _marks = Array<NodeId>(Items.size) { NodeId.None }
        _titles = Array<NodeId>(Items.size) { NodeId.None }
        _numbers = Array<NodeId>(Items.size) { NodeId.None }
        _checks = Array<NodeId>(Items.size) { NodeId.None }
        _hints = Array<NodeId>(Items.size) { NodeId.None }
        _lines = Array<NodeId>(Items.size) { NodeId.None }
        for (i in 0 until Items.size) {
            val item = Options[i]
            if (!MountSlot("step-${i}", ctx, item, d)) {
                _marks[i] = CreateChild(ctx, item, PartId("indicator-${i}"))
                if (!MountSlot("icon-${i}", ctx, _marks[i], d)) {
                    _numbers[i] = ctx.value.CreateText(_marks[i], (i + 1).toString())
                    _checks[i] = MountPartIcon(ctx, _marks[i], d, "check-${i}", LucideCheck.Data).RootNode
                }
                _titles[i] =
                    MountPart(
                        ctx,
                        item,
                        d,
                        if (HasSlot("label-${i}")) "label-${i}" else "title-${i}",
                        Items[i],
                        PartId("title-${i}"),
                    )
                _hints[i] =
                    MountPart(ctx, item, d, "description-${i}", Descriptions.getOrNull(i), PartId("description-${i}"))
            }
            if (i + 1 < Items.size) {
                _lines[i] = CreateChild(ctx, ListNode, PartId("line-${i}"))
                HostArena.MoveBefore(ListNode, _lines[i], Options[i + 1])
            }
        }
    }

    protected override fun UpdateChoices(theme: ShadTheme) {
        region(RootNode, theme)
        if (Announce)
            Interop.Semantics(
                HostArena,
                RootNode,
                SemanticsOverride(SemanticsRole.Group, AriaLabel, "${SelectedIndex + 1} / ${Items.size}"),
            )
        StyleNode(ListNode) { s -> (if (Vertical) s.FlexColumn() else s.FlexRow().AlignCenter()).Gap(8f) }
        for (i in 0 until Options.size) {
            val selected = i == SelectedIndex
            val done = Completed.contains(i) || i < SelectedIndex
            val node = Options[i]
            ApplyControlState(node, SemanticsRole.Button, Items[i], selected)
            StyleNode(node) { s ->
                (if (Vertical) s.FlexRow() else s.FlexColumn())
                    .AlignCenter()
                    .Padding(4f)
                    .Gap(4f)
                    .BorderRadius(theme.controlRadius)
                focusRing(s, theme, node)
            }
            if (!_checks[i].IsNone) {
                ShowNode(_numbers[i], !done)
                ShowNode(_checks[i], done)
            }
            if (!_marks[i].IsNone)
                StyleNode(_marks[i]) { s ->
                    s.Width(32f)
                        .Height(32f)
                        .FlexRow()
                        .AlignCenter()
                        .JustifyCenter()
                        .BorderRadius(16f)
                        .FontSize(14f)
                        .Background(if (selected || done) theme.Primary else theme.Muted)
                        .Color(if (selected || done) theme.PrimaryForeground else theme.MutedForeground)
                }
            SetPartText(_titles[i], Items[i])
            textStyle(_titles[i], if (selected) theme.Foreground else theme.MutedForeground, theme.labelSize, 500)
            textStyle(_hints[i], theme.MutedForeground, 12f)
            if (!_lines[i].IsNone)
                StyleNode(_lines[i]) { s ->
                    (if (Vertical) s.Width(1f).Height(18f) else s.Width(24f).Height(1f)).Background(
                        if (done) theme.Primary else theme.Border
                    )
                }
        }
    }
}

class Pagination : ShadControl() {
    var Total: Int = 0
    var ItemsPerPage: Int = 10
    var Page: Int = 1
    var SiblingCount: Int = 2
    var ShowFirstLast: Boolean = false
    var ShowEdges: Boolean = false
    var ShowTotal: Boolean = false
    var ClampPage: Boolean = true
    var PageSizes: IntArray = intArrayOf()
    var PageSizeLabel: String? = null
    var ItemsPerPageChanged: System.Action1<Int>? = null
    var PageChanged: System.Action1<Int>? = null
    val PageCount: Int
        get() = Math.Max(1, (Math.Ceiling(Total / ItemsPerPage.toDouble())).toInt())

    var RenderPage: System.Func3<Int, Boolean, WowComponent>? = null
    var RenderEllipsis: System.Func2<Int, WowComponent>? = null
    protected override val Tag: ElementTag
        get() = ElementTag.Div

    private data class PageButton(val node: NodeId, val slot: String, val page: Int)

    private data class PageLayout(
        val count: Int,
        val page: Int,
        val siblings: Int,
        val firstLast: Boolean,
        val edges: Boolean,
    )

    private var _total = NodeId.None
    private var _sizes: shadcn.Select? = null
    private var _ellipsis = 0
    private val _buttons = mutableListOf<PageButton>()
    private lateinit var _pages: ConditionalSlot
    private var _layout = PageLayout(0, 0, 0, false, false)
    private var _revision = 0

    fun Go(page: Int) {
        if (Disabled || page < 1 || page > PageCount || Page == page) return
        Page = page
        OnParametersUpdated()
        PageChanged?.invoke(page)
    }

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        _layout = PageLayout(0, 0, 0, false, false)
        _total = MountPart(ctx, root, d, "total", if (ShowTotal) "" else null, PartId("total"))
        _pages = NewBranch(CreateChild(ctx, root, PartId("list")), d)
        if (PageSizes.size > 0) {
            if (PageSizes.any { v -> v <= 0 }) throw System.ArgumentException("Page sizes must be positive.")
            _sizes =
                ctx.value.MountChild(
                    shadcn.Select().also {
                        it.Id = PartId("sizes")
                        it.Items = PageSizes.map { n -> n.toString() }.toTypedArray()
                        it.SelectionChanged = { index ->
                            val before = Page
                            ItemsPerPage = PageSizes[index]
                            OnParametersUpdated()
                            ItemsPerPageChanged?.invoke(ItemsPerPage)
                            if (before != Page) PageChanged?.invoke(Page)
                        }
                    },
                    root,
                    d,
                )
        }
    }

    private fun add(
        ctx: ClrRef<ComponentMountContext>,
        parent: NodeId,
        d: ClrRef<DisposableBag>,
        slot: String,
        target: Int,
        name: String,
        icon: LucideIconData? = null,
    ) {
        val part = if (HasSlot("${slot}-${target}")) "${slot}-${target}" else slot
        val node = CreateAction(ctx, parent, name, "") { Go(target) }
        if (!MountSlot(part, ctx, node, d)) {
            if (slot == "page" && RenderPage != null)
                ctx.value.MountChild(RenderPage!!.invoke(target, target == Page), node, d)
            else if (slot == "ellipsis" && RenderEllipsis != null)
                ctx.value.MountChild(RenderEllipsis!!.invoke(_ellipsis++), node, d)
            else if (icon != null) MountPartIcon(ctx, node, d, "${name}-icon", icon)
            else HostArena.SetText(node, target.toString())
        }
        _buttons.add(PageButton(node, slot, target))
    }

    private fun buildPages(
        ctx: ClrRef<ComponentMountContext>,
        parent: NodeId,
        before: NodeId,
        d: ClrRef<DisposableBag>,
    ) {
        _buttons.clear()
        _ellipsis = 0
        val count = Math.Min(PageCount, 1 + SiblingCount * 2)
        val start = Math.Clamp(Page - SiblingCount, 1, PageCount - count + 1)
        val end = start + count - 1
        if (ShowFirstLast) add(ctx, parent, d, "first", 1, "page-0", LucideChevronsLeft.Data)
        add(ctx, parent, d, "prev", Page - 1, "page-1", LucideChevronLeft.Data)
        if (ShowEdges && start > 1) add(ctx, parent, d, "page", 1, "edge-first")
        if (ShowEdges && start > 2) add(ctx, parent, d, "ellipsis", start - 1, "ellipsis-left", LucideEllipsis.Data)
        for (page in start..end) {
            add(ctx, parent, d, "page", page, "number-${page}")
            if (page == System.Int32.MaxValue) break
        }
        if (ShowEdges && end < PageCount - 1)
            add(ctx, parent, d, "ellipsis", end + 1, "ellipsis-right", LucideEllipsis.Data)
        if (ShowEdges && end < PageCount) add(ctx, parent, d, "page", PageCount, "edge-last")
        add(ctx, parent, d, "next", Page + 1, "page-5", LucideChevronRight.Data)
        if (ShowFirstLast) add(ctx, parent, d, "last", PageCount, "page-6", LucideChevronsRight.Data)
    }

    protected override fun Update(theme: ShadTheme) {
        if (ItemsPerPage <= 0 || Total < 0 || (SiblingCount < 0 || SiblingCount > 100))
            throw System.ArgumentOutOfRangeException("ItemsPerPage")
        if (ClampPage) Page = Math.Clamp(Page, 1, PageCount)
        StyleNode(RootNode) { s -> s.FlexRow().AlignCenter().JustifyCenter().Gap(8f) }
        SetPartText(_total, local("共 ${Total} 条", "${Total} items", "total").replace("{count}", Total.toString()))
        textStyle(_total, theme.MutedForeground, 13f)
        StyleNode(_pages.Parent) { s -> s.FlexRow().AlignCenter().Gap(2f) }
        val next = PageLayout(PageCount, Page, SiblingCount, ShowFirstLast, ShowEdges)
        if (_layout != next) {
            _layout = next
            _pages.Update(++_revision, WowSlot { p0, p1, p2, p3 -> buildPages(p0, p1, p2, p3) })
        }
        for (part in _buttons) {
            val node = part.node
            val slot = part.slot
            val page = part.page
            val current = slot == "page" && page == Page
            val blocked =
                Disabled || page < 1 || page > PageCount || ((slot == "first" || slot == "last") && page == Page)
            ApplyControlState(
                node,
                SemanticsRole.Button,
                when {
                    slot == "first" -> local("首页", "First page")
                    slot == "prev" -> local("上一页", "Previous page")
                    slot == "next" -> local("下一页", "Next page")
                    slot == "last" -> local("末页", "Last page")
                    else -> local("第 ${page} 页", "Page ${page}", "paginationPage").replace("{page}", page.toString())
                },
            )
            HostArena.SetStateFlag(node, ElementStateFlags.Disabled, blocked)
            HostArena.SetStateFlag(node, ElementStateFlags.Selected, current)
            StyleNode(node) { s ->
                s.FlexRow()
                    .AlignCenter()
                    .JustifyCenter()
                    .Width(36f)
                    .Height(36f)
                    .FontSize(14f)
                    .Color(theme.Foreground)
                    .BorderRadius(theme.controlRadius)
                    .Opacity(if (blocked) 0.45f else 1f)
                if (current) s.Border(1f, theme.Border).BoxShadow(DefaultShadow)
                if (IsNodeHovered(node) && !blocked) s.Background(theme.Accent)
            }
        }
        if (_sizes != null) {
            _sizes!!.SelectedIndex = PageSizes.indexOf(ItemsPerPage)
            _sizes!!.AriaLabel = PageSizeLabel ?: local("每页条数", "Page size")
            _sizes!!.Theme = theme
            _sizes!!.Disabled = Disabled
            _sizes!!.OnParametersUpdated()
        }
    }
}
