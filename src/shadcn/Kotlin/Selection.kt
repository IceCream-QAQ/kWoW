package shadcn.impl

import System.Math
import WowUI.Controls.InlineStyleBuilder
import WowUI.Core.*
import WowUI.Layout.AlignSelf
import WowUI.Lucide.Icons.LucideIcon
import WowUI.Lucide.Icons.LucideMinus
import WowUI.Lucide.Icons.LucidePlus
import WowUI.Style.ColorRgba
import kotlin.clr.ClrRef
import shadcn.*

fun ShadChoiceGroup.shadChoiceGroupIsDisabled(node: NodeId): Boolean =
    Disabled || (DisabledIndices.size > 0 && DisabledIndices.contains(OptionsCore.indexOf(node)))

private fun ShadChoiceGroup.nextEnabled(startInput: Int, step: Int): Int {
    var start = startInput
    for (n in 0 until OptionsCore.size) {
        if (!Loop && (start + step < 0 || start + step >= OptionsCore.size)) return -1
        start = (start + step + OptionsCore.size) % OptionsCore.size
        if (!IsNodeDisabled(OptionsCore[start])) return start
    }
    return -1
}

fun ShadChoiceGroup.shadChoiceGroupCompose(
    ctx: ClrRef<ComponentMountContext>,
    root: NodeId,
    disposables: ClrRef<DisposableBag>,
) {
    ListNodeCore = CreateChild(ctx, root, "shad-options")
    OptionsCore = Array<NodeId>(Items.size) { NodeId.None }
    for (i in 0 until Items.size) {
        val index = i
        OptionsCore[i] = CreateChild(ctx, ListNodeCore, "${Id ?: GetDebugTypeName()}-${i}", ElementTag.Button)
        val item = OptionsCore[i]
        activate(item) { SelectCore(index) }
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
                        Interop.Key(e.KeyCode) == VirtualKey.End -> nextEnabled(OptionsCore.size, -1)
                        else -> -1
                    }
                if (target < 0) return@handler
                ConsumeEvent(e)
                Window?.Focus?.Focus(OptionsCore[target], FocusOrigin.Keyboard)
                if (!ManualActivation) SelectCore(target)
            },
        )
    }
}

fun ShadChoiceGroup.shadChoiceGroupSelect(index: Int) {
    if (index == SelectedIndex) return
    SelectedIndex = index
    OnParametersUpdated()
    SelectionChanged?.invoke(index)
}

fun ShadChoiceGroup.shadChoiceGroupUpdate(theme: ShadTheme) {
    if (Items.size != OptionsCore.size)
        throw System.InvalidOperationException("Rebuild the group to change its item count.")
    if (SelectedIndex < -1 || SelectedIndex >= OptionsCore.size)
        throw System.ArgumentOutOfRangeException("SelectedIndex")
    val tabbable =
        if (SelectedIndex < 0 || DisabledIndices.contains(SelectedIndex)) nextEnabled(-1, 1) else SelectedIndex
    for (i in 0 until OptionsCore.size) {
        HostArena.SetTabIndex(OptionsCore[i], if (!RovingFocus || i == tabbable) 0 else -1)
        HostArena.SetStateFlag(OptionsCore[i], ElementStateFlags.Selected, i == SelectedIndex)
    }
    UpdateChoicesCore(theme)
}

fun ShadChoiceGroup.shadChoiceGroupTag(): ElementTag = ElementTag.Div

class TabsState {
    private val _panels = System.Collections.Generic.List<ConditionalSlot>()

    fun Tabs.compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, disposables: ClrRef<DisposableBag>) {
        BaseTabsCompose(ctx, root, disposables)
        for (i in 0 until OptionsCore.size) {
            MountSlot("label-${i}", ctx, OptionsCore[i], disposables)
        }
        _panels.Clear()
        for (i in 0 until Items.size) {
            _panels.Add(NewBranch(CreateChild(ctx, root, PartId("panel-${i}")), disposables))
        }
    }

    fun Tabs.updateChoices(t: ShadTheme) {
        val height = t.metrics.tabHeight
        val padding = if (t.editorial || t.Style == shadcn.ShadStyle.Luma) 4 else 3
        val radius = Math.Min(height / 2f, t.Radius * t.metrics.tabRadius)
        Interop.Align(HostArena, ListNodeCore, if (Stretch) AlignSelf.Stretch else AlignSelf.Start)
        StyleNode(RootNode) { s -> (if (Vertical) s.FlexRow() else s.FlexColumn()).Gap(8f) }
        StyleNode(ListNodeCore) { s ->
            if (Vertical) s.FlexColumn() else s.FlexRow().AlignCenter().Height(height)
            s.Gap(3f).Padding(padding.toFloat()).Background(t.Muted).BorderRadius(radius)
        }
        Interop.Semantics(HostArena, ListNodeCore, SemanticsOverride(SemanticsRole.Tab, AriaLabel))
        for (i in 0 until OptionsCore.size) {
            val item = OptionsCore[i]
            val selected = i == SelectedIndex
            if (!HasSlot("label-${i}")) HostArena.SetText(item, t.caption(Items[i]))
            ApplyControlState(item, SemanticsRole.TabItem, Items[i], selected)
            StyleNode(item) { s ->
                s.FlexRow()
                    .AlignCenter()
                    .JustifyCenter()
                    .FlexGrow(if (Vertical || !Stretch) 0f else 1f)
                    .Height(height - padding * 2)
                    .Padding(0f, 6f)
                    .BorderRadius(Math.Max(0f, radius - 2f))
                    .FontSize(t.labelSize)
                    .FontWeight(t.labelWeight)
                    .Color(if (selected || IsNodeHovered(item)) t.Foreground else t.MutedForeground)
                if (selected) s.Background(t.Card).BoxShadow(DefaultShadow)
                focusRing(s, t, item)
            }
        }
        for (i in 0 until _panels.Count) {
            val panel = _panels[i]
            val selected = SelectedIndex == i
            panel.Update(selected || !UnmountOnHide || ForceMount.contains(i), GetSlot("panel-${i}"))
            region(panel.Parent, t)
            ShowNode(panel.Parent, selected)
        }
    }
}

class RadioGroupState {
    private var _circles: Array<NodeId> = emptyArray()
    private var _labels: Array<NodeId> = emptyArray()
    private var _indicators: Array<ConditionalSlot?> = emptyArray()

    fun RadioGroup.select(index: Int) {
        BaseRadioGroupSelect(index)
        ItemSelected?.invoke(index)
    }

    fun RadioGroup.compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, disposables: ClrRef<DisposableBag>) {
        BaseRadioGroupCompose(ctx, root, disposables)
        _circles = Array<NodeId>(OptionsCore.size) { NodeId.None }
        _labels = Array<NodeId>(OptionsCore.size) { NodeId.None }
        _indicators = Array<ConditionalSlot?>(OptionsCore.size) { null }
        for (i in 0 until OptionsCore.size) {
            if (!Buttons) {
                _circles[i] = CreateChild(ctx, OptionsCore[i], "shad-radio-indicator")
                if (HasSlot("indicator-${i}") || HasSlot("indicator"))
                    _indicators[i] = NewBranch(_circles[i], disposables)
            }
            _labels[i] = MountPart(ctx, OptionsCore[i], disposables, "label-${i}", Items[i], "shad-radio-label")
        }
    }

    fun RadioGroup.updateChoices(t: ShadTheme) {
        StyleNode(RootNode) { s -> s.FlexColumn() }
        StyleNode(ListNodeCore) { s ->
            (if (Vertical) s.FlexColumn() else s.FlexRow().AlignCenter()).Gap(
                if (Buttons) 4f
                else (if ((t.Style == shadcn.ShadStyle.Nova || t.Style == shadcn.ShadStyle.Lyra)) 8 else 12).toFloat()
            )
        }
        Interop.Semantics(HostArena, ListNodeCore, SemanticsOverride(SemanticsRole.Group, AriaLabel))
        for (i in 0 until OptionsCore.size) {
            val item = OptionsCore[i]
            val selected = i == SelectedIndex
            ApplyControlState(item, SemanticsRole.RadioButton, Items[i], selected)
            SetPartText(_labels[i], t.caption(Items[i]))
            if (Buttons) {
                StyleNode(item) { s ->
                    s.FlexRow()
                        .AlignCenter()
                        .JustifyCenter()
                        .Padding(0f, t.metrics.padding.normal)
                        .Height(t.metrics.heights.normal)
                        .BorderRadius(t.controlRadius)
                        .Border(1f, t.Input)
                        .FontSize(t.labelSize)
                        .FontWeight(t.labelWeight)
                        .Background(if (selected || IsNodeHovered(item)) t.Accent else ColorRgba(0u, 0u, 0u, 0u))
                        .Color(if (selected) t.AccentForeground else t.Foreground)
                    focusRing(s, t, item)
                }
                continue
            }
            StyleNode(item) { s ->
                s.FlexRow()
                    .AlignCenter()
                    .Height(22f)
                    .Gap(8f)
                    .Color(t.Foreground)
                    .FontSize(t.labelSize)
                    .FontWeight(t.labelWeight)
                    .Opacity(if (IsNodeDisabled(item)) 0.5f else 1f)
            }
            _indicators[i]?.Update(selected, GetSlot("indicator-${i}") ?: GetSlot("indicator"))
            StyleNode(_circles[i]) { s ->
                val size = if (t.editorial) 18 else 16
                s.Width(size.toFloat())
                    .Height(size.toFloat())
                    .BorderRadius((size / 2).toFloat())
                    .AlignCenter()
                    .JustifyCenter()
                    .Color(t.Primary)
                    .Background(
                        if (selected) t.PrimaryForeground
                        else if (t.filled) t.tintInput(0.9f) else ColorRgba(0u, 0u, 0u, 0u)
                    )
                    .Border(
                        if (selected && _indicators[i] == null) ((size - 8) / 2).toFloat() else 1f,
                        if (selected) t.Primary else if (IsNodeHovered(item)) t.Ring else t.Input,
                    )
                if (!IsNodeDisabled(item)) focusRing(s, t, item)
            }
        }
    }

    fun RadioGroup.initializeDefaults() {
        Vertical = true
    }
}

class CollapsibleState {
    private var _trigger = NodeId.None
    private var _text = NodeId.None
    private var _mark: LucideIcon? = null
    private lateinit var _content: ConditionalSlot

    fun Collapsible.customizePart(node: NodeId, style: InlineStyleBuilder) {
        if (_content.Parent == node) {
            ContentStyle?.invoke(style)
            ContentAttributes.Customize(style)
        }
    }

    fun Collapsible.compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, disposables: ClrRef<DisposableBag>) {
        _trigger = CreateChild(ctx, root, "${Id ?: GetDebugTypeName()}-trigger", ElementTag.Button)
        if (!MountSlot("trigger", ctx, _trigger, disposables)) {
            _text = ctx.value.CreateText(_trigger, Title)
            _mark = MountPartIcon(ctx, _trigger, disposables, "mark", LucidePlus.Data)
        }
        _content = ConditionalSlot(HostArena, CreateChild(ctx, root, ContentAttributes.Id ?: PartId("content-root")))
        ContentAttributes.Attach(HostArena, _content.Parent, disposables)
        Interop.Own(disposables, _content)
        activate(
            _trigger,
            {
                Open = !Open
                OnParametersUpdated()
                OpenChanged?.invoke(Open)
            },
        )
    }

    fun Collapsible.update(t: ShadTheme) {
        ApplyControlState(
            _trigger,
            SemanticsRole.Button,
            AriaLabel ?: Title,
            null,
            if (Open) "expanded" else "collapsed",
        )
        if (_mark != null) {
            HostArena.SetText(_text, t.caption(Title))
            _mark!!.Icon = if (Open) LucideMinus.Data else LucidePlus.Data
            _mark!!.Color = t.MutedForeground
            StyleNode(_text) { s -> s.FlexGrow(1f) }
        }
        StyleNode(RootNode) { s -> s.FlexColumn().Gap(12f) }
        StyleNode(_trigger) { s ->
            s.FlexRow()
                .AlignCenter()
                .Height(t.metrics.heights.normal)
                .Gap(8f)
                .BorderRadius(t.controlRadius)
                .FontSize(t.labelSize)
                .FontWeight(t.labelWeight)
                .Color(t.Foreground)
            if (IsNodeHovered(_trigger)) s.Background(t.Accent)
            focusRing(s, t, _trigger)
        }
        val mount = Open || !UnmountOnHide
        region(_content.Parent, t)
        ShowNode(_content.Parent, Open)
        val slot = GetSlot("content") ?: DefaultSlot
        if (slot == null && Content != null) {
            _content.Update(mount, WowSlot { p0, p1, p2, p3 -> plainContent(p0, p1, p2, p3) })
            if (Open) SetPartText(_content.FirstLiveNode, Content)
        } else _content.Update(mount, slot)
    }

    private fun Collapsible.plainContent(
        ctx: ClrRef<ComponentMountContext>,
        parent: NodeId,
        before: NodeId,
        disposables: ClrRef<DisposableBag>,
    ) {
        ctx.value.CreateTextBefore(parent, before, Content, "shad-collapsible-content")
    }

    fun Collapsible.tag(): ElementTag = ElementTag.Div
}
