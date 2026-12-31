package shadcn.impl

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
import shadcn.*

class CarouselState {
    fun Carousel.stride(): Float {
        val box = HostArena.GetBoxModel(PanelCore).ContentBox
        return maxOf(1f, (if (Vertical) box.Height else box.Width) / Capacity)
    }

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

    fun Carousel.forward() {
        MoveCore(1)
    }

    fun Carousel.back() {
        MoveCore(-1)
    }

    fun Carousel.compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        PanelCore = CreateChild(ctx, root, PartId("panel"))
        ComposePagesCore(ctx, d)
        BarCore = CreateChild(ctx, root, PartId("controls"))
        val bar = BarCore
        PreviousCore = CreateAction(ctx, bar, "previous", "") { MoveCore(-1) }
        IndicatorCore = MountPart(ctx, bar, d, "progress", "", PartId("indicator"))
        NextCore = CreateAction(ctx, bar, "next", "") { MoveCore(1) }
        if (this !is shadcn.Questionnaire) {
            if (!MountSlot("prev", ctx, PreviousCore, d))
                _backIcon = MountPartIcon(ctx, PreviousCore, d, "previous-icon", LucideArrowLeft.Data)
            if (!MountSlot("next", ctx, NextCore, d))
                _forwardIcon = MountPartIcon(ctx, NextCore, d, "next-icon", LucideArrowRight.Data)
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
                MoveCore((if ((key == VirtualKey.Left || key == VirtualKey.Up)) -1 else 1) * DirectionSign)
            },
        )
        if (this is shadcn.Questionnaire) return
        fun axis(e: RoutedEvent): Float = if (Vertical) e.PointerY else e.PointerX
        HostArena.AddEventListener(
            PanelCore,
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
            PanelCore,
            EventKind.PointerMove,
            handler@{ e ->
                if (_pointer != e.PointerId || Math.Abs(axis(e) - _start) < DragThreshold) return@handler
                HostArena.SetPointerCapture(PanelCore, e.PointerId)
                _displacement = axis(e) - _start
                _released = 0.0
                paintSlides()
            },
        )
        fun release(e: RoutedEvent) {
            if (_pointer != e.PointerId) return
            _pointer = null
            HostArena.ReleasePointerCapture(PanelCore, e.PointerId)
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
                    MoveCore(Math.Sign(distance) * jump)
                    if (before != Index) _displacement = (Math.Sign(distance) * step - distance) * DirectionSign
                }
            }
            _released = if (Duration > 0f) Duration * 8.0 else 0.0
            _elapsed = 0.0
            if (_released == 0.0) _displacement = 0f
            paintSlides()
        }
        HostArena.AddEventListener(PanelCore, EventKind.PointerUp, { p0 -> release(p0) })
        HostArena.AddEventListener(PanelCore, EventKind.PointerCancel, { p0 -> release(p0) })
    }

    fun Carousel.onMounted() {
        BaseCarouselOnMounted()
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

    fun Carousel.composePages(ctx: ClrRef<ComponentMountContext>, d: ClrRef<DisposableBag>) {
        _slides.Clear()
        if (SlidesInView < 1) throw System.ArgumentOutOfRangeException("SlidesInView")
        if (DragFree) {
            _freeIndex = -1
            Interop.Overflow(HostArena, PanelCore, OverflowMode.Hidden, OverflowMode.Hidden)
            for (i in 0 until Count) {
                val index = i
                val slide = CreateChild(ctx, PanelCore, PartId("slide-${i}"))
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
        _page = NewBranch(PanelCore, d)
        if (SlidesInView == 1) return
        for (i in 0 until Math.Min(SlidesInView, Count)) {
            val index = i
            val slide = CreateChild(ctx, PanelCore, PartId("slide-${i}"))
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

    private fun Carousel.constrainOrigin(start: Float): Float =
        if (Loop && Count > Capacity) start
        else if (ContainScroll) Math.Clamp(start, 0f, (Count - Capacity).toFloat())
        else Math.Clamp(start, -Alignment, Count - 1 - Alignment)

    private fun Carousel.paintFreeSlides(offset: Float) {
        if (Index != _freeIndex) {
            _freeIndex = Index
            _freeOrigin = constrainOrigin(Index - Alignment)
        }
        StyleNode(PanelCore) { s ->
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

    private fun Carousel.paintSlides() {
        val offset =
            ((_displacement * (if (_released > 0.0) Math.Pow(1.0 - _elapsed / _released, 3.0) else 1.0))).toFloat()
        if (DragFree) {
            paintFreeSlides(offset)
            return
        }
        StyleNode(PanelCore) { s ->
            (if (Vertical || _slides.Count == 0) s.FlexColumn() else s.FlexRow())
                .Gap(8f)
                .FlexGrow(1f)
                .Color(CurrentTheme.Foreground)
            if (Vertical) s.Declaration.TranslateY = Optional<Float>(true, offset)
            else s.Declaration.TranslateX = Optional<Float>(true, offset)
        }
    }

    fun Carousel.showPage(t: ShadTheme) {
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

    fun Carousel.scrollTo(nextInput: Int) {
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

    fun Carousel.move(delta: Int) {
        ScrollTo(Index + delta * Math.Max(1, SlidesToScroll))
    }

    fun Carousel.update(t: ShadTheme) {
        if (Count <= 0 || Index < 0 || Index >= Count) throw System.ArgumentOutOfRangeException("Index")
        if (this is shadcn.Questionnaire) region(RootNode, t, 16f)
        else {
            StyleNode(RootNode) { s -> (if (Vertical) s.FlexColumn() else s.FlexRow()).AlignCenter().Gap(8f) }
            if (Controls && HostArena.GetTopology(PreviousCore).Parent == BarCore) {
                HostArena.DetachFromParent(PreviousCore)
                HostArena.InsertBefore(RootNode, PreviousCore, PanelCore)
                HostArena.DetachFromParent(NextCore)
                HostArena.AppendChild(RootNode, NextCore)
            }
            ShowNode(BarCore, false)
        }
        if (this is shadcn.Questionnaire)
            StyleNode(PanelCore) { s -> s.FlexColumn().Gap(8f).FlexGrow(1f).Color(t.Foreground) }
        ShowNode(PreviousCore, Controls)
        ShowNode(NextCore, Controls)
        if (_backIcon != null) _backIcon!!.Icon = if (Vertical) LucideArrowUp.Data else LucideArrowLeft.Data
        if (_forwardIcon != null) _forwardIcon!!.Icon = if (Vertical) LucideArrowDown.Data else LucideArrowRight.Data
        ShowPageCore(t)
        SetPartText(IndicatorCore, "${Index + 1} / ${Count}")
        textStyle(IndicatorCore, t.MutedForeground, 13f)
        actionStyle(
            PreviousCore,
            false,
            true,
            false,
            !Active || !Loop && Index == 0,
            PreviousLabel ?: local("上一项", "Previous"),
        )
        actionStyle(
            NextCore,
            false,
            true,
            false,
            !Active || !Loop && Index == Count - 1,
            NextLabel ?: local("下一项", "Next"),
        )
    }

    fun Carousel.slidePosition(): Float = if (DragFree) _freeOrigin else Index.toFloat()

    fun Carousel.directionSign(): Int = if (!Vertical && RightToLeft) -1 else 1

    fun Carousel.tag(): ElementTag = ElementTag.Div

    fun Carousel.capacity(): Int = Math.Min(SlidesInView, Count)

    fun Carousel.alignment(): Float =
        if (Align == shadcn.SlideAlign.End) (Capacity - 1).toFloat()
        else if (Align == shadcn.SlideAlign.Center) (Capacity - 1) / 2f else 0f
}

class QuestionnaireState {
    private var _error = NodeId.None
    private var _skip = NodeId.None
    private var _actions = NodeId.None
    private var _invalid = -1
    private val _skipped = System.Collections.Generic.HashSet<Int>()
    private val _questions = System.Collections.Generic.List<ConditionalSlot>()
    private var _nextLabel: ConditionalSlot? = null

    fun Questionnaire.isSkipped(index: Int): Boolean = _skipped.Contains(index)

    fun Questionnaire.setSkipped(index: Int, skipped: Boolean) {
        if (skipped) _skipped.Add(index) else _skipped.Remove(index)
    }

    fun Questionnaire.composePages(ctx: ClrRef<ComponentMountContext>, d: ClrRef<DisposableBag>) {
        _questions.Clear()
        for (i in 0 until Count) {
            _questions.Add(NewBranch(CreateChild(ctx, PanelCore, PartId("question-${i}")), d))
        }
    }

    fun Questionnaire.showPage(t: ShadTheme) {
        // A visited page owns its local answers until the form is reset.
        for (i in 0 until _questions.Count) {
            val page = _questions[i]
            if (i == Index) page.Update(true, GetSlot("page-${i}"))
            region(page.Parent, t, 16f)
            ShowNode(page.Parent, i == Index)
        }
    }

    fun Questionnaire.onMounted() {
        BaseQuestionnaireOnMounted()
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

    private fun Questionnaire.answered(): Boolean = readAnswer(Index) ?: (Validate != null)

    private fun Questionnaire.readAnswer(index: Int): Boolean? {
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

    fun Questionnaire.compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        _skipped.Clear()
        for (i in DefaultSkipped) _skipped.Add(i)
        _invalid = -1
        BaseQuestionnaireCompose(ctx, root, d)
        HostArena.DetachFromParent(IndicatorCore)
        HostArena.InsertBefore(root, IndicatorCore, PanelCore)
        _error = MountPart(ctx, root, d, "error", "", PartId("error"))
        HostArena.MoveBefore(root, _error, BarCore)
        _actions = MountPart(ctx, root, d, "actions", null, PartId("actions"))
        _skip = CreateAction(ctx, BarCore, "skip", "") { Skip() }
        HostArena.MoveBefore(BarCore, _skip, NextCore)
        MountSlot("previous-label", ctx, PreviousCore, d)
        MountSlot("skip-label", ctx, _skip, d)
        _nextLabel = if (HasSlot("next-label") || HasSlot("submit-label")) NewBranch(NextCore, d) else null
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

    fun Questionnaire.reset() {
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

    fun Questionnaire.skip() {
        if (Disabled || RequiredItems.contains(Index)) return
        _skipped.Add(Index)
        SkippedChanged?.invoke(Index, true)
        advance(1)
    }

    fun Questionnaire.move(delta: Int) {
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

    private fun Questionnaire.advance(delta: Int) {
        _invalid = -1
        var next = Index + delta
        while (next >= 0 && next < Count && DisabledItems.contains(next)) {
            next += delta
        }
        if (next >= Count) {
            OnParametersUpdated()
            OnSubmit?.invoke()
        } else if (next >= 0) BaseQuestionnaireMove(next - Index)
    }

    fun Questionnaire.update(t: ShadTheme) {
        if (DisabledItems.contains(Index) && (0 until Count).any { i -> !DisabledItems.contains(i) })
            Index = (0 until Count).first { i -> !DisabledItems.contains(i) }
        BaseQuestionnaireUpdate(t)
        ShowNode(IndicatorCore, ShowProgress)
        SetPartText(IndicatorCore, local("第 ${Index + 1} 题，共 ${Count} 题", "Question ${Index + 1} of ${Count}"))
        StyleNode(IndicatorCore) { s -> s.Height(16f).FontSize(12f).FontWeight(600).Color(t.MutedForeground) }
        ShowNode(_error, _invalid == Index || InvalidItems.contains(Index))
        SetPartText(_error, Errors.getOrNull(Index) ?: local("请填写此题", "Please answer this question"))
        textStyle(_error, t.Destructive, 13f)
        ShowNode(BarCore, _actions.IsNone)
        StyleNode(BarCore) { s ->
            s.FlexRow().Gap(8f).AlignCenter()
            s.Declaration.JustifyContent = Optional<UByte>(true, 2u)
        }
        ShowNode(PreviousCore, (0 until Index).any { i -> !DisabledItems.contains(i) })
        ShowNode(_skip, !RequiredItems.contains(Index))
        HostArena.SetText(PreviousCore, if (HasSlot("previous-label")) null else PreviousLabel ?: local("上一步", "Back"))
        HostArena.SetText(_skip, if (HasSlot("skip-label")) null else SkipLabel ?: local("跳过", "Skip"))
        val last = (Index + 1 until Index + 1 + Count - Index - 1).all { p0 -> DisabledItems.contains(p0) }
        val label = GetSlot(if (last) "submit-label" else "next-label")
        _nextLabel?.Update(if (last) 1 else 0, label)
        HostArena.SetText(
            NextCore,
            if (label != null) null
            else if (last) SubmitLabel ?: local("提交", "Submit") else NextLabel ?: local("下一题", "Next"),
        )
        actionStyle(_skip, false, true)
        actionStyle(NextCore, true)
        for (button in arrayOf<NodeId>(PreviousCore, _skip, NextCore)) {
            val main = button == NextCore
            StyleNode(button) { s ->
                s.FlexRow()
                    .AlignCenter()
                    .JustifyCenter()
                    .Height(44f)
                    .Padding(0f, 15f)
                    .FontSize(15f)
                    .FontWeight(500)
                    .BorderRadius(t.controlRadius)
                    .Border(1f, if (main) t.Primary else t.Border)
                    .Background(if (main) t.Primary else if (IsNodeHovered(button)) t.Accent else t.Background)
                    .Color(if (main) t.PrimaryForeground else t.Foreground)
                focusRing(s, t, button)
            }
        }
    }
}
