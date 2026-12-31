package shadcn

import System.Math
import WowUI.Controls.InlineStyleBuilder
import WowUI.Core.*
import WowUI.Layout.AlignSelf
import WowUI.Lucide.Icons.LucideIcon
import WowUI.Lucide.Icons.LucideMinus
import WowUI.Lucide.Icons.LucidePlus
import WowUI.Style.ColorRgba
import kotlin.clr.ClrRef

abstract class ShadChoiceGroup : ShadControl() {
    var Items: Array<String> = emptyArray()
    var SelectedIndex: Int = 0
    var DisabledIndices: IntArray = intArrayOf()
    var Vertical: Boolean = false
    var Loop: Boolean = true
    var ManualActivation: Boolean = false
    var RovingFocus: Boolean = true
    var SelectionChanged: System.Action1<Int>? = null
    protected override val Tag: ElementTag
        get() = ElementTag.Div

    protected var ListNode: NodeId = NodeId.None
        private set

    protected var Options: Array<NodeId> = emptyArray()
        private set

    protected abstract fun UpdateChoices(theme: ShadTheme)

    protected override fun IsDisabled(node: NodeId): Boolean =
        Disabled || (DisabledIndices.size > 0 && DisabledIndices.contains(Options.indexOf(node)))

    private fun nextEnabled(startInput: Int, step: Int): Int {
        var start = startInput
        for (n in 0 until Options.size) {
            if (!Loop && (start + step < 0 || start + step >= Options.size)) return -1
            start = (start + step + Options.size) % Options.size
            if (!IsNodeDisabled(Options[start])) return start
        }
        return -1
    }

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        ListNode = CreateChild(ctx, root, "shad-options")
        Options = Array<NodeId>(Items.size) { NodeId.None }
        for (i in 0 until Items.size) {
            val index = i
            Options[i] = CreateChild(ctx, ListNode, "${Id ?: GetDebugTypeName()}-${i}", ElementTag.Button)
            val item = Options[i]
            activate(item) { Select(index) }
            HostArena.AddEventListener(
                item,
                EventKind.KeyDown,
                handler@{ e ->
                    if (IsNodeDisabled(item)) return@handler
                    val target =
                        when {
                            (Interop.Key(e.KeyCode) == VirtualKey.Right || Interop.Key(e.KeyCode) == VirtualKey.Down) ->
                                nextEnabled(index, 1)
                            (Interop.Key(e.KeyCode) == VirtualKey.Left || Interop.Key(e.KeyCode) == VirtualKey.Up) ->
                                nextEnabled(index, -1)
                            Interop.Key(e.KeyCode) == VirtualKey.Home -> nextEnabled(-1, 1)
                            Interop.Key(e.KeyCode) == VirtualKey.End -> nextEnabled(Options.size, -1)
                            else -> -1
                        }
                    if (target < 0) return@handler
                    ConsumeEvent(e)
                    Window?.Focus?.Focus(Options[target], FocusOrigin.Keyboard)
                    if (!ManualActivation) Select(target)
                },
            )
        }
    }

    protected open fun Select(index: Int) {
        if (index == SelectedIndex) return
        SelectedIndex = index
        OnParametersUpdated()
        SelectionChanged?.invoke(index)
    }

    protected final override fun Update(theme: ShadTheme) {
        if (Items.size != Options.size)
            throw System.InvalidOperationException("Rebuild the group to change its item count.")
        if (SelectedIndex < -1 || SelectedIndex >= Options.size)
            throw System.ArgumentOutOfRangeException("SelectedIndex")
        val tabbable =
            if (SelectedIndex < 0 || DisabledIndices.contains(SelectedIndex)) nextEnabled(-1, 1) else SelectedIndex
        for (i in 0 until Options.size) {
            HostArena.SetTabIndex(Options[i], if (!RovingFocus || i == tabbable) 0 else -1)
            HostArena.SetStateFlag(Options[i], ElementStateFlags.Selected, i == SelectedIndex)
        }
        UpdateChoices(theme)
    }
}

class Tabs : ShadChoiceGroup() {
    var UnmountOnHide: Boolean = true
    var ForceMount: IntArray = intArrayOf()
    var Stretch: Boolean = false

    private val _panels = System.Collections.Generic.List<ConditionalSlot>()

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        super.Compose(ctx, root, d)
        for (i in 0 until Options.size) {
            MountSlot("label-${i}", ctx, Options[i], d)
        }
        _panels.Clear()
        for (i in 0 until Items.size) {
            _panels.Add(NewBranch(CreateChild(ctx, root, PartId("panel-${i}")), d))
        }
    }

    protected override fun UpdateChoices(theme: ShadTheme) {
        val height = theme.metrics.tabHeight
        val padding = if (theme.editorial || theme.Style == shadcn.ShadStyle.Luma) 4 else 3
        val radius = Math.Min(height / 2f, theme.Radius * theme.metrics.tabRadius)
        Interop.Align(HostArena, ListNode, if (Stretch) AlignSelf.Stretch else AlignSelf.Start)
        StyleNode(RootNode) { s -> (if (Vertical) s.FlexRow() else s.FlexColumn()).Gap(8f) }
        StyleNode(ListNode) { s ->
            if (Vertical) s.FlexColumn() else s.FlexRow().AlignCenter().Height(height)
            s.Gap(3f).Padding(padding.toFloat()).Background(theme.Muted).BorderRadius(radius)
        }
        Interop.Semantics(HostArena, ListNode, SemanticsOverride(SemanticsRole.Tab, AriaLabel))
        for (i in 0 until Options.size) {
            val item = Options[i]
            val selected = i == SelectedIndex
            if (!HasSlot("label-${i}")) HostArena.SetText(item, theme.caption(Items[i]))
            ApplyControlState(item, SemanticsRole.TabItem, Items[i], selected)
            StyleNode(item) { s ->
                s.FlexRow()
                    .AlignCenter()
                    .JustifyCenter()
                    .FlexGrow(if (Vertical || !Stretch) 0f else 1f)
                    .Height(height - padding * 2)
                    .Padding(0f, 6f)
                    .BorderRadius(Math.Max(0f, radius - 2f))
                    .FontSize(theme.labelSize)
                    .FontWeight(theme.labelWeight)
                    .Color(if (selected || IsNodeHovered(item)) theme.Foreground else theme.MutedForeground)
                if (selected) s.Background(theme.Card).BoxShadow(DefaultShadow)
                focusRing(s, theme, item)
            }
        }
        for (i in 0 until _panels.Count) {
            val panel = _panels[i]
            val selected = SelectedIndex == i
            panel.Update(selected || !UnmountOnHide || ForceMount.contains(i), GetSlot("panel-${i}"))
            region(panel.Parent, theme)
            ShowNode(panel.Parent, selected)
        }
    }
}

class RadioGroup : ShadChoiceGroup() {
    var Buttons: Boolean = false
    var ItemSelected: System.Action1<Int>? = null

    private var _circles: Array<NodeId> = emptyArray()
    private var _labels: Array<NodeId> = emptyArray()
    private var _indicators: Array<ConditionalSlot?> = emptyArray()

    protected override fun Select(index: Int) {
        super.Select(index)
        ItemSelected?.invoke(index)
    }

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        super.Compose(ctx, root, d)
        _circles = Array<NodeId>(Options.size) { NodeId.None }
        _labels = Array<NodeId>(Options.size) { NodeId.None }
        _indicators = Array<ConditionalSlot?>(Options.size) { null }
        for (i in 0 until Options.size) {
            if (!Buttons) {
                _circles[i] = CreateChild(ctx, Options[i], "shad-radio-indicator")
                if (HasSlot("indicator-${i}") || HasSlot("indicator")) _indicators[i] = NewBranch(_circles[i], d)
            }
            _labels[i] = MountPart(ctx, Options[i], d, "label-${i}", Items[i], "shad-radio-label")
        }
    }

    protected override fun UpdateChoices(theme: ShadTheme) {
        StyleNode(RootNode) { s -> s.FlexColumn() }
        StyleNode(ListNode) { s ->
            (if (Vertical) s.FlexColumn() else s.FlexRow().AlignCenter()).Gap(
                if (Buttons) 4f
                else
                    (if ((theme.Style == shadcn.ShadStyle.Nova || theme.Style == shadcn.ShadStyle.Lyra)) 8 else 12)
                        .toFloat()
            )
        }
        Interop.Semantics(HostArena, ListNode, SemanticsOverride(SemanticsRole.Group, AriaLabel))
        for (i in 0 until Options.size) {
            val item = Options[i]
            val selected = i == SelectedIndex
            ApplyControlState(item, SemanticsRole.RadioButton, Items[i], selected)
            SetPartText(_labels[i], theme.caption(Items[i]))
            if (Buttons) {
                StyleNode(item) { s ->
                    s.FlexRow()
                        .AlignCenter()
                        .JustifyCenter()
                        .Padding(0f, theme.metrics.padding.normal)
                        .Height(theme.metrics.heights.normal)
                        .BorderRadius(theme.controlRadius)
                        .Border(1f, theme.Input)
                        .FontSize(theme.labelSize)
                        .FontWeight(theme.labelWeight)
                        .Background(if (selected || IsNodeHovered(item)) theme.Accent else ColorRgba(0u, 0u, 0u, 0u))
                        .Color(if (selected) theme.AccentForeground else theme.Foreground)
                    focusRing(s, theme, item)
                }
                continue
            }
            StyleNode(item) { s ->
                s.FlexRow()
                    .AlignCenter()
                    .Height(22f)
                    .Gap(8f)
                    .Color(theme.Foreground)
                    .FontSize(theme.labelSize)
                    .FontWeight(theme.labelWeight)
                    .Opacity(if (IsNodeDisabled(item)) 0.5f else 1f)
            }
            _indicators[i]?.Update(selected, GetSlot("indicator-${i}") ?: GetSlot("indicator"))
            StyleNode(_circles[i]) { s ->
                val size = if (theme.editorial) 18 else 16
                s.Width(size.toFloat())
                    .Height(size.toFloat())
                    .BorderRadius((size / 2).toFloat())
                    .AlignCenter()
                    .JustifyCenter()
                    .Color(theme.Primary)
                    .Background(
                        if (selected) theme.PrimaryForeground
                        else if (theme.filled) theme.tintInput(0.9f) else ColorRgba(0u, 0u, 0u, 0u)
                    )
                    .Border(
                        if (selected && _indicators[i] == null) ((size - 8) / 2).toFloat() else 1f,
                        if (selected) theme.Primary else if (IsNodeHovered(item)) theme.Ring else theme.Input,
                    )
                if (!IsNodeDisabled(item)) focusRing(s, theme, item)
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

class Collapsible : ShadControl() {
    var Title: String = ""
    val ContentAttributes: PartAttributes = PartAttributes()
    var ContentStyle: System.Action1<InlineStyleBuilder>? = null

    var UnmountOnHide: Boolean = true
    var Content: String? = null
    var Open: Boolean = false
    var OpenChanged: System.Action1<Boolean>? = null
    protected override val Tag: ElementTag
        get() = ElementTag.Div

    private var _trigger = NodeId.None
    private var _text = NodeId.None
    private var _mark: LucideIcon? = null
    private lateinit var _content: ConditionalSlot

    protected override fun CustomizePart(node: NodeId, style: InlineStyleBuilder) {
        if (_content.Parent == node) {
            ContentStyle?.invoke(style)
            ContentAttributes.Customize(style)
        }
    }

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        _trigger = CreateChild(ctx, root, "${Id ?: GetDebugTypeName()}-trigger", ElementTag.Button)
        if (!MountSlot("trigger", ctx, _trigger, d)) {
            _text = ctx.value.CreateText(_trigger, Title)
            _mark = MountPartIcon(ctx, _trigger, d, "mark", LucidePlus.Data)
        }
        _content = ConditionalSlot(HostArena, CreateChild(ctx, root, ContentAttributes.Id ?: PartId("content-root")))
        ContentAttributes.Attach(HostArena, _content.Parent, d)
        Interop.Own(d, _content)
        activate(
            _trigger,
            {
                Open = !Open
                OnParametersUpdated()
                OpenChanged?.invoke(Open)
            },
        )
    }

    protected override fun Update(theme: ShadTheme) {
        ApplyControlState(
            _trigger,
            SemanticsRole.Button,
            AriaLabel ?: Title,
            null,
            if (Open) "expanded" else "collapsed",
        )
        if (_mark != null) {
            HostArena.SetText(_text, theme.caption(Title))
            _mark!!.Icon = if (Open) LucideMinus.Data else LucidePlus.Data
            _mark!!.Color = theme.MutedForeground
            StyleNode(_text) { s -> s.FlexGrow(1f) }
        }
        StyleNode(RootNode) { s -> s.FlexColumn().Gap(12f) }
        StyleNode(_trigger) { s ->
            s.FlexRow()
                .AlignCenter()
                .Height(theme.metrics.heights.normal)
                .Gap(8f)
                .BorderRadius(theme.controlRadius)
                .FontSize(theme.labelSize)
                .FontWeight(theme.labelWeight)
                .Color(theme.Foreground)
            if (IsNodeHovered(_trigger)) s.Background(theme.Accent)
            focusRing(s, theme, _trigger)
        }
        val mount = Open || !UnmountOnHide
        region(_content.Parent, theme)
        ShowNode(_content.Parent, Open)
        val slot = GetSlot("content") ?: DefaultSlot
        if (slot == null && Content != null) {
            _content.Update(mount, WowSlot { p0, p1, p2, p3 -> plainContent(p0, p1, p2, p3) })
            if (Open) SetPartText(_content.FirstLiveNode, Content)
        } else _content.Update(mount, slot)
    }

    private fun plainContent(
        ctx: ClrRef<ComponentMountContext>,
        parent: NodeId,
        before: NodeId,
        disposables: ClrRef<DisposableBag>,
    ) {
        ctx.value.CreateTextBefore(parent, before, Content, "shad-collapsible-content")
    }
}
