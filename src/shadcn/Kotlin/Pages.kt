package shadcn

import System.Math
import WowUI.Core.*
import WowUI.Layout.JustifyContent
import WowUI.Layout.OverflowMode
import WowUI.Lucide.Icons.LucideArrowDown
import WowUI.Lucide.Icons.LucideArrowLeft
import WowUI.Lucide.Icons.LucideArrowRight
import WowUI.Lucide.Icons.LucideArrowUp
import WowUI.Lucide.Icons.LucideIcon
import WowUI.Reactive.ReactiveScheduler
import WowUI.Style.CssLength
import WowUI.Style.Optional
import kotlin.clr.ClrRef

@kotlin.clr.ClrEnum
enum class SlideAlign(value: Int) {
    Start(0),
    Center(1),
    End(2),
}

open class Carousel : ShadControl() {
    var Index: Int = 0
    var Count: Int = 0
    var Loop: Boolean = false
    var Vertical: Boolean = false
    var Controls: Boolean = true
    var WatchDrag: Boolean = true
    var DragThreshold: Float = 48f
    var SlidesToScroll: Int = 1
    var SlidesInView: Int = 1
    var Align: SlideAlign = shadcn.SlideAlign.Center
    var ContainScroll: Boolean = true
    var DragFree: Boolean = false
    var SkipSnaps: Boolean = false
    var RightToLeft: Boolean = false
    var Active: Boolean = true
    var Duration: Float = 25f
    var WatchFocus: Boolean = true
    var VisibleIndices: IntArray = intArrayOf()
        internal set

    val SlidePosition: Float
        get() = if (DragFree) _freeOrigin else Index.toFloat()

    internal val DirectionSign: Int
        get() = if (!Vertical && RightToLeft) -1 else 1

    var PreviousLabel: String? = null
    var NextLabel: String? = null
    var InitApi: System.Action1<Carousel>? = null

    var IndexChanged: System.Action1<Int>? = null
    protected override val Tag: ElementTag
        get() = ElementTag.Div

    protected var Panel: NodeId = NodeId.None
    protected var Previous: NodeId = NodeId.None
    protected var Indicator: NodeId = NodeId.None
    protected var Next: NodeId = NodeId.None
    protected var Bar: NodeId = NodeId.None

    internal val Capacity: Int
        get() = Math.Min(SlidesInView, Count)

    internal val Alignment: Float
        get() = alignment()

    internal val Stride: Float
        get() {
            val box = HostArena.GetBoxModel(Panel).ContentBox
            return maxOf(1f, (if (Vertical) box.Height else box.Width) / Capacity)
        }

    fun ScrollTo(next: Int) = scrollTo(next)

    private val _slides = System.Collections.Generic.List<ConditionalSlot>()
    private var _released = 0.0
    private var _elapsed = 0.0
    private var _displacement = 0f
    private var _freeOrigin = 0f
    private var _dragOrigin = 0f
    private var _freeStride = 0f
    private var _freeIndex = -1
    private var _started = 0L
    private var _pointer: Int? = null
    private lateinit var _page: ConditionalSlot
    private var _backIcon: LucideIcon? = null
    private var _forwardIcon: LucideIcon? = null
    private var _start = 0f

    fun Forward() {
        Move(1)
    }

    fun Back() {
        Move(-1)
    }

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        Panel = CreateChild(ctx, root, PartId("panel"))
        ComposePages(ctx, d)
        Bar = CreateChild(ctx, root, PartId("controls"))
        val bar = Bar
        Previous = CreateAction(ctx, bar, "previous", "") { Move(-1) }
        Indicator = MountPart(ctx, bar, d, "progress", "", PartId("indicator"))
        Next = CreateAction(ctx, bar, "next", "") { Move(1) }
        if (this !is shadcn.Questionnaire) {
            if (!MountSlot("prev", ctx, Previous, d))
                _backIcon = MountPartIcon(ctx, Previous, d, "previous-icon", LucideArrowLeft.Data)
            if (!MountSlot("next", ctx, Next, d))
                _forwardIcon = MountPartIcon(ctx, Next, d, "next-icon", LucideArrowRight.Data)
        }
        HostArena.AddEventListener(
            root,
            EventKind.KeyDown,
            handler@{ e ->
                val key = Interop.Key(e.KeyCode)
                if (
                    this is shadcn.Questionnaire ||
                        Disabled ||
                        e.IsDefaultPrevented ||
                        (if (Vertical) !((key == VirtualKey.Up || key == VirtualKey.Down))
                        else !((key == VirtualKey.Left || key == VirtualKey.Right)))
                )
                    return@handler
                ConsumeEvent(e)
                Move((if ((key == VirtualKey.Left || key == VirtualKey.Up)) -1 else 1) * DirectionSign)
            },
        )
        if (this is shadcn.Questionnaire) return
        fun axis(e: RoutedEvent): Float = if (Vertical) e.PointerY else e.PointerX
        HostArena.AddEventListener(
            Panel,
            EventKind.PointerDown,
            handler@{ e ->
                if (!WatchDrag || Disabled || !Active || e.PointerButton != 0) return@handler
                _dragOrigin = _freeOrigin
                _pointer = e.PointerId
                _started = System.Environment.TickCount64
                _start = axis(e)
            },
        )
        HostArena.AddEventListener(
            Panel,
            EventKind.PointerMove,
            handler@{ e ->
                if (_pointer != e.PointerId || Math.Abs(axis(e) - _start) < DragThreshold) return@handler
                HostArena.SetPointerCapture(Panel, e.PointerId)
                _displacement = axis(e) - _start
                _released = 0.0
                paintSlides()
            },
        )
        fun release(e: RoutedEvent) {
            if (_pointer != e.PointerId) return
            _pointer = null
            HostArena.ReleasePointerCapture(Panel, e.PointerId)
            val distance = (_start - axis(e)) * DirectionSign
            if (e.Kind != EventKind.PointerCancel && Math.Abs(distance) >= DragThreshold && distance != 0f) {
                val step = Stride
                val speed = distance / Math.Max(32L, System.Environment.TickCount64 - _started)
                val travel = distance + Math.Clamp(speed, (-3).toFloat(), 3f) * Math.Max(0f, Duration) * 5f
                if (DragFree) {
                    val next = constrainOrigin(_dragOrigin + travel / step)
                    _displacement = ((next - _dragOrigin) * step - distance) * DirectionSign
                    _freeOrigin = if (Loop) (next % Count + Count) % Count else next
                    val nearest = (Math.Round((_freeOrigin + Alignment).toDouble())).toInt()
                    _freeIndex = if (Loop) nearest % Count else Math.Clamp(nearest, 0, Count - 1)
                    if (_freeIndex != Index) {
                        Index = _freeIndex
                        OnParametersUpdated()
                        IndexChanged?.invoke(Index)
                    }
                } else {
                    val jump =
                        if (SkipSnaps)
                            Math.Max(
                                1,
                                (Math.Round((Math.Abs(travel) / (step * Math.Max(1, SlidesToScroll))).toDouble()))
                                    .toInt(),
                            )
                        else 1
                    val before = Index
                    Move(Math.Sign(distance) * jump)
                    if (before != Index) _displacement = (Math.Sign(distance) * step - distance) * DirectionSign
                }
            }
            _released = if (Duration > 0f) Duration * 8.0 else 0.0
            _elapsed = 0.0
            if (_released == 0.0) _displacement = 0f
            paintSlides()
        }
        HostArena.AddEventListener(Panel, EventKind.PointerUp, { p0 -> release(p0) })
        HostArena.AddEventListener(Panel, EventKind.PointerCancel, { p0 -> release(p0) })
    }

    protected override fun OnMounted() {
        super.OnMounted()
        if (this !is shadcn.Questionnaire)
            WatchAnimationFrames({ ms ->
                _elapsed += ms
                if (_elapsed >= _released) {
                    _released = 0.0
                    _displacement = 0f
                }
                paintSlides()
            }) {
                _released > 0.0 || DragFree && Math.Abs(Stride - _freeStride) > 0.05f
            }
        InitApi?.invoke(this)
    }

    protected open fun ComposePages(ctx: ClrRef<ComponentMountContext>, d: ClrRef<DisposableBag>) {
        _slides.Clear()
        if (SlidesInView < 1) throw System.ArgumentOutOfRangeException("SlidesInView")
        if (DragFree) {
            _freeIndex = -1
            Interop.Overflow(HostArena, Panel, OverflowMode.Hidden, OverflowMode.Hidden)
            for (i in 0 until Count) {
                val index = i
                val slide = CreateChild(ctx, Panel, PartId("slide-${i}"))
                Interop.NoShrink(HostArena, slide)
                val content = NewBranch(slide, d)
                _slides.Add(content)
                content.Update(i, GetSlot("page-${i}"))
                HostArena.AddEventListener(
                    slide,
                    EventKind.Focus,
                    { _ -> if (WatchFocus && !VisibleIndices.contains(index)) ScrollTo(index) },
                    true,
                )
            }
            return
        }
        _page = NewBranch(Panel, d)
        if (SlidesInView == 1) return
        for (i in 0 until Math.Min(SlidesInView, Count)) {
            val index = i
            val slide = CreateChild(ctx, Panel, PartId("slide-${i}"))
            _slides.Add(NewBranch(slide, d))
            HostArena.AddEventListener(
                slide,
                EventKind.Focus,
                { _ ->
                    if (WatchFocus && Active && !Disabled && index < VisibleIndices.size && VisibleIndices[index] >= 0)
                        ScrollTo(VisibleIndices[index])
                },
                true,
            )
        }
    }

    private fun constrainOrigin(start: Float): Float =
        if (Loop && Count > Capacity) start
        else if (ContainScroll) Math.Clamp(start, 0f, (Count - Capacity).toFloat())
        else Math.Clamp(start, -Alignment, Count - 1 - Alignment)

    private fun paintFreeSlides(offset: Float) {
        if (Index != _freeIndex) {
            _freeIndex = Index
            _freeOrigin = constrainOrigin(Index - Alignment)
        }
        StyleNode(Panel) { s ->
            (if (Vertical) s.FlexColumn().Height(180f) else s.FlexRow().Width(0f))
                .FlexGrow(1f)
                .Color(CurrentTheme.Foreground)
        }
        _freeStride = Stride
        val stride = _freeStride
        val start = constrainOrigin(_freeOrigin - offset * DirectionSign / stride)
        val visible = mutableListOf<Pair<Float, Int>>()
        for (i in 0 until _slides.Count) {
            var pos = i - start
            if (Loop && Count > Capacity) pos -= Count * System.MathF.Floor((pos + 1f) / Count)
            if (DirectionSign < 0) pos = Capacity - 1 - pos
            if (pos > -1 && pos < Capacity) visible.add(pos to i)
            val shift = (pos - i) * stride
            StyleNode(_slides[i].Parent) { s ->
                val size = CssLength.Percent(100f / Capacity)
                s.FlexColumn()
                if (Vertical) s.Height(size).Declaration.TranslateY = Optional<Float>(true, shift)
                else s.Width(size).Declaration.TranslateX = Optional<Float>(true, shift)
            }
        }
        VisibleIndices = visible.sortedBy { it.first }.map { it.second }.toIntArray()
    }

    private fun paintSlides() {
        val offset =
            ((_displacement * (if (_released > 0.0) Math.Pow(1.0 - _elapsed / _released, 3.0) else 1.0))).toFloat()
        if (DragFree) {
            paintFreeSlides(offset)
            return
        }
        StyleNode(Panel) { s ->
            (if (Vertical || _slides.Count == 0) s.FlexColumn() else s.FlexRow())
                .Gap(8f)
                .FlexGrow(1f)
                .Color(CurrentTheme.Foreground)
            if (Vertical) s.Declaration.TranslateY = Optional<Float>(true, offset)
            else s.Declaration.TranslateX = Optional<Float>(true, offset)
        }
    }

    protected open fun ShowPage(t: ShadTheme) {
        paintSlides()
        if (DragFree) return
        if (_slides.Count == 0) {
            VisibleIndices = intArrayOf(Index)
            _page.Update(Index, GetSlot("page-${Index}"))
            return
        }
        val n = _slides.Count
        var start =
            Index -
                (if (Align == shadcn.SlideAlign.End) n - 1
                else if (Align == shadcn.SlideAlign.Center) (n - 1) / 2 else 0)
        if (ContainScroll && !Loop) start = Math.Clamp(start, 0, Count - n)
        VisibleIndices = IntArray(n)
        for (j in 0 until n) {
            var number = start + (if (DirectionSign == 1) j else n - 1 - j)
            if (Loop) number = (number + Count) % Count
            val valid = number.toUInt() < Count.toUInt()
            VisibleIndices[j] = if (valid) number else -1
            val slot = _slides[j]
            slot.Update(if (valid) number else ConditionalSlot.NoBranch, if (valid) GetSlot("page-${number}") else null)
            StyleNode(slot.Parent) { s -> (if (Vertical) s.Height(0f) else s.Width(0f)).FlexColumn().FlexGrow(1f) }
        }
    }

    private fun scrollTo(nextInput: Int) {
        var next = nextInput
        if (!Active || Disabled || Count < 1) return
        if (Loop) next = ((next % Count) + Count) % Count else next = Math.Clamp(next, 0, Count - 1)
        if (next == Index && !DragFree) return
        val changed = Index != next
        _freeIndex = -1
        _displacement = 0f
        _released = _displacement.toDouble()
        Index = next
        OnParametersUpdated()
        if (changed) IndexChanged?.invoke(next)
    }

    protected open fun Move(delta: Int) {
        ScrollTo(Index + delta * Math.Max(1, SlidesToScroll))
    }

    protected override fun Update(theme: ShadTheme) {
        if (Count <= 0 || Index < 0 || Index >= Count) throw System.ArgumentOutOfRangeException("Index")
        if (this is shadcn.Questionnaire) region(RootNode, theme, 16f)
        else {
            StyleNode(RootNode) { s -> (if (Vertical) s.FlexColumn() else s.FlexRow()).AlignCenter().Gap(8f) }
            if (Controls && HostArena.GetTopology(Previous).Parent == Bar) {
                HostArena.DetachFromParent(Previous)
                HostArena.InsertBefore(RootNode, Previous, Panel)
                HostArena.DetachFromParent(Next)
                HostArena.AppendChild(RootNode, Next)
            }
            ShowNode(Bar, false)
        }
        if (this is shadcn.Questionnaire)
            StyleNode(Panel) { s -> s.FlexColumn().Gap(8f).FlexGrow(1f).Color(theme.Foreground) }
        ShowNode(Previous, Controls)
        ShowNode(Next, Controls)
        if (_backIcon != null) _backIcon!!.Icon = if (Vertical) LucideArrowUp.Data else LucideArrowLeft.Data
        if (_forwardIcon != null) _forwardIcon!!.Icon = if (Vertical) LucideArrowDown.Data else LucideArrowRight.Data
        ShowPage(theme)
        SetPartText(Indicator, "${Index + 1} / ${Count}")
        textStyle(Indicator, theme.MutedForeground, 13f)
        actionStyle(
            Previous,
            false,
            true,
            false,
            !Active || !Loop && Index == 0,
            PreviousLabel ?: local("上一项", "Previous"),
        )
        actionStyle(Next, false, true, false, !Active || !Loop && Index == Count - 1, NextLabel ?: local("下一项", "Next"))
    }

    private fun alignment(): Float =
        if (Align == shadcn.SlideAlign.End) (Capacity - 1).toFloat()
        else if (Align == shadcn.SlideAlign.Center) (Capacity - 1) / 2f else 0f
}

class Questionnaire : Carousel() {
    var Validate: System.Func2<Int, Boolean>? = null
    var NoValidate: Boolean = false
    var ShowProgress: Boolean = true
    var Shortcuts: Boolean = false
    var LetterShortcuts: Boolean = false
    var SubmitLabel: String? = null
    var SkipLabel: String? = null
    var RequiredItems: IntArray = intArrayOf()
    var DisabledItems: IntArray = intArrayOf()
    var DefaultSkipped: IntArray = intArrayOf()
    var Errors: Array<String> = emptyArray()
    var OnSubmit: System.Action? = null
    var OnReset: System.Action? = null
    var OnInvalid: System.Action1<Int>? = null
    var SkippedChanged: System.Action2<Int, Boolean>? = null
    var StatusChanged: System.Action2<Int, Boolean>? = null

    var InvalidItems: IntArray = intArrayOf()

    var AnswerChanged: System.Action2<Int, Boolean>? = null

    private var _error = NodeId.None
    private var _skip = NodeId.None
    private var _actions = NodeId.None
    private var _invalid = -1
    private val _skipped = System.Collections.Generic.HashSet<Int>()
    private val _questions = System.Collections.Generic.List<ConditionalSlot>()
    private var _nextLabel: ConditionalSlot? = null

    fun IsSkipped(index: Int): Boolean = _skipped.Contains(index)

    fun SetSkipped(index: Int, skipped: Boolean) {
        if (skipped) _skipped.Add(index) else _skipped.Remove(index)
    }

    protected override fun ComposePages(ctx: ClrRef<ComponentMountContext>, d: ClrRef<DisposableBag>) {
        _questions.Clear()
        for (i in 0 until Count) {
            _questions.Add(NewBranch(CreateChild(ctx, Panel, PartId("question-${i}")), d))
        }
    }

    protected override fun ShowPage(t: ShadTheme) {
        // A visited page owns its local answers until the form is reset.
        for (i in 0 until _questions.Count) {
            val page = _questions[i]
            if (i == Index) page.Update(true, GetSlot("page-${i}"))
            region(page.Parent, t, 16f)
            ShowNode(page.Parent, i == Index)
        }
    }

    protected override fun OnMounted() {
        super.OnMounted()
        if (AnswerChanged == null) return
        val arena = HostArena
        val root = RootNode
        val pending = System.Collections.Generic.HashSet<Int>()
        fun refresh(index: Int) {
            if (!pending.Add(index)) return
            (Window?.Scheduler ?: ReactiveScheduler.Current).PostToFrame({
                pending.Remove(index)
                if (RootNode == root && arena.IsAlive(root)) AnswerChanged?.invoke(index, readAnswer(index) == true)
            })
        }
        fun observe(owner: NodeArena, component: WowComponent) {
            val field = component as? shadcn.ShadControl
            if (field == null) return
            var node = field.RootNode
            while (!node.IsNone && node != root) {
                val i = _questions.FindIndex { page -> page.Parent == node }
                if (i < 0) {
                    node = owner.GetTopology(node).Parent
                    continue
                }
                field.ObserveParameters { refresh(i) }
                refresh(i)
                break
            }
        }
        for (child in arena.mounted().toTypedArray()) {
            observe(arena, child)
        }
        val mounting = arena.ComponentMounted.subscribe { p0, p1 -> observe(p0, p1) }
        fun removed(owner: NodeArena, component: WowComponent) {
            if (component !is shadcn.ShadControl) return
            var node = component.RootNode
            while (!node.IsNone && node != root) {
                val i = _questions.FindIndex { page -> page.Parent == node }
                if (i >= 0) {
                    refresh(i)
                    break
                }
                node = owner.GetTopology(node).Parent
            }
        }
        val unmounting = arena.ComponentUnmounting.subscribe { p0, p1 -> removed(p0, p1) }
        AddDisposable(
            ActionDisposable({
                mounting.close()
                unmounting.close()
            })
        )
    }

    private fun answered(): Boolean = readAnswer(Index) ?: (Validate != null)

    private fun readAnswer(index: Int): Boolean? {
        val page = _questions[index].Parent
        var found = false
        for (field in HostArena.mounted().filterIsInstance<shadcn.ShadControl>()) {
            if (field.Disabled || field.RootNode.IsNone) continue
            var node = field.RootNode
            while (!node.IsNone && node != page) {
                node = HostArena.GetTopology(node).Parent
            }
            if (node.IsNone) continue
            val answered =
                when {
                    field is shadcn.ShadTextField -> !field.Value.isNullOrBlank()
                    field is shadcn.ShadCheckable -> field.Checked
                    field is shadcn.ShadChoiceGroup -> field.SelectedIndex >= 0
                    field is shadcn.MultiChoice -> field.Selected.any { !field.DisabledIndices.contains(it) }
                    field is shadcn.Select ->
                        if (field.Multiple) field.SelectedIndices.size > 0 else field.SelectedIndex >= 0
                    field is shadcn.InputOtp -> field.Value.length != 0
                    field is shadcn.TagsInput -> field.Value.size != 0
                    else -> null
                }
            if (answered == true) return true
            found = found or (answered != null)
        }
        // A custom answer control can supply its own validator.
        return if (found) false else null
    }

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        _skipped.Clear()
        for (i in DefaultSkipped) _skipped.Add(i)
        _invalid = -1
        super.Compose(ctx, root, d)
        HostArena.DetachFromParent(Indicator)
        HostArena.InsertBefore(root, Indicator, Panel)
        _error = MountPart(ctx, root, d, "error", "", PartId("error"))
        HostArena.MoveBefore(root, _error, Bar)
        _actions = MountPart(ctx, root, d, "actions", null, PartId("actions"))
        _skip = CreateAction(ctx, Bar, "skip", "") { Skip() }
        HostArena.MoveBefore(Bar, _skip, Next)
        MountSlot("previous-label", ctx, Previous, d)
        MountSlot("skip-label", ctx, _skip, d)
        _nextLabel = if (HasSlot("next-label") || HasSlot("submit-label")) NewBranch(Next, d) else null
        HostArena.AddEventListener(
            root,
            EventKind.KeyDown,
            handler@{ e ->
                if (
                    (!Shortcuts && !LetterShortcuts) ||
                        Disabled ||
                        e.IsDefaultPrevented ||
                        HostArena.GetTag(e.Target) == ElementTag.Input
                )
                    return@handler
                val n = e.KeyCode.toInt() - Interop.Code(if (LetterShortcuts) VirtualKey.A else VirtualKey.D1)
                if (n < 0 || n >= (if (LetterShortcuts) 26 else 9) || Window == null) return@handler
                val choices = Window!!.Focus.GetTabOrder(_questions[Index].Parent)
                if (n < choices.size) {
                    ConsumeEvent(e)
                    HostArena.DispatchEvent(choices[n], EventKind.Click)
                }
            },
        )
    }

    fun Reset() {
        _skipped.Clear()
        for (i in DefaultSkipped) _skipped.Add(i)
        for (page in _questions) {
            page.Update(ConditionalSlot.NoBranch, null)
        }
        _invalid = -1
        Index = 0
        OnParametersUpdated()
        IndexChanged?.invoke(Index)
        OnReset?.invoke()
    }

    fun Skip() {
        if (Disabled || RequiredItems.contains(Index)) return
        _skipped.Add(Index)
        SkippedChanged?.invoke(Index, true)
        advance(1)
    }

    protected override fun Move(delta: Int) {
        if (Disabled) return
        if (delta > 0) {
            val valid =
                NoValidate ||
                    !InvalidItems.contains(Index) &&
                        (!RequiredItems.contains(Index) || answered()) &&
                        (Validate?.invoke(Index) ?: true)
            StatusChanged?.invoke(Index, valid)
            if (!valid) {
                _invalid = Index
                OnParametersUpdated()
                OnInvalid?.invoke(Index)
                return
            }
            if (_skipped.Remove(Index)) SkippedChanged?.invoke(Index, false)
        }
        advance(delta)
    }

    private fun advance(delta: Int) {
        _invalid = -1
        var next = Index + delta
        while (next >= 0 && next < Count && DisabledItems.contains(next)) {
            next += delta
        }
        if (next >= Count) {
            OnParametersUpdated()
            OnSubmit?.invoke()
        } else if (next >= 0) super.Move(next - Index)
    }

    protected override fun Update(theme: ShadTheme) {
        if (DisabledItems.contains(Index) && (0 until Count).any { i -> !DisabledItems.contains(i) })
            Index = (0 until Count).first { i -> !DisabledItems.contains(i) }
        super.Update(theme)
        ShowNode(Indicator, ShowProgress)
        SetPartText(Indicator, local("第 ${Index + 1} 题，共 ${Count} 题", "Question ${Index + 1} of ${Count}"))
        StyleNode(Indicator) { s -> s.Height(16f).FontSize(12f).FontWeight(600).Color(theme.MutedForeground) }
        ShowNode(_error, _invalid == Index || InvalidItems.contains(Index))
        SetPartText(_error, Errors.getOrNull(Index) ?: local("请填写此题", "Please answer this question"))
        textStyle(_error, theme.Destructive, 13f)
        ShowNode(Bar, _actions.IsNone)
        StyleNode(Bar) { s ->
            s.FlexRow().Gap(8f).AlignCenter()
            s.Declaration.JustifyContent = Optional<UByte>(true, 2u)
        }
        ShowNode(Previous, (0 until Index).any { i -> !DisabledItems.contains(i) })
        ShowNode(_skip, !RequiredItems.contains(Index))
        HostArena.SetText(Previous, if (HasSlot("previous-label")) null else PreviousLabel ?: local("上一步", "Back"))
        HostArena.SetText(_skip, if (HasSlot("skip-label")) null else SkipLabel ?: local("跳过", "Skip"))
        val last = (Index + 1 until Index + 1 + Count - Index - 1).all { p0 -> DisabledItems.contains(p0) }
        val label = GetSlot(if (last) "submit-label" else "next-label")
        _nextLabel?.Update(if (last) 1 else 0, label)
        HostArena.SetText(
            Next,
            if (label != null) null
            else if (last) SubmitLabel ?: local("提交", "Submit") else NextLabel ?: local("下一题", "Next"),
        )
        actionStyle(_skip, false, true)
        actionStyle(Next, true)
        for (button in arrayOf<NodeId>(Previous, _skip, Next)) {
            val main = button == Next
            StyleNode(button) { s ->
                s.FlexRow()
                    .AlignCenter()
                    .JustifyCenter()
                    .Height(44f)
                    .Padding(0f, 15f)
                    .FontSize(15f)
                    .FontWeight(500)
                    .BorderRadius(theme.controlRadius)
                    .Border(1f, if (main) theme.Primary else theme.Border)
                    .Background(
                        if (main) theme.Primary else if (IsNodeHovered(button)) theme.Accent else theme.Background
                    )
                    .Color(if (main) theme.PrimaryForeground else theme.Foreground)
                focusRing(s, theme, button)
            }
        }
    }
}
