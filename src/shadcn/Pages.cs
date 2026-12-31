using WowUI.Core;
using WowUI.Layout;
using WowUI.Style;

namespace shadcn;

public enum SlideAlign { Start, Center, End }

public class Carousel : ShadControl
{
    public int Index { get; set; }
    public int Count { get; set; }
    public bool Loop { get; set; }
    public bool Vertical { get; set; }
    public bool Controls { get; set; } = true;
    public bool WatchDrag { get; set; } = true;
    public float DragThreshold { get; set; } = 48;
    public int SlidesToScroll { get; set; } = 1;
    public int SlidesInView { get; set; } = 1;
    public SlideAlign Align { get; set; } = SlideAlign.Center;
    public bool ContainScroll { get; set; } = true;
    public bool DragFree { get; set; }
    public bool SkipSnaps { get; set; }
    public bool RightToLeft { get; set; }
    public bool Active { get; set; } = true;
    public float Duration { get; set; } = 25;
    public bool WatchFocus { get; set; } = true;
    public int[] VisibleIndices { get; private set; } = [];
    private readonly List<ConditionalSlot> _slides = [];
    private double _released, _elapsed;
    private float _displacement;
    private float _freeOrigin, _dragOrigin, _freeStride;
    private int _freeIndex = -1;
    public float SlidePosition => DragFree ? _freeOrigin : Index;
    private long _started;
    private int? _pointer;
    private int DirectionSign => !Vertical && RightToLeft ? -1 : 1;
    public string? PreviousLabel { get; set; }
    public string? NextLabel { get; set; }
    public Action<Carousel>? InitApi { get; set; }
    public void Forward() => Move(1);
    public void Back() => Move(-1);
    public Action<int>? IndexChanged { get; set; }
    protected override ElementTag Tag => ElementTag.Div;
    protected NodeId Panel, Previous, Indicator, Next, Bar;
    private ConditionalSlot _page = null!;
    private LucideIcon? _backIcon, _forwardIcon;
    private float _start;

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        Panel = Child(ref ctx, root, Key("panel"));
        ComposePages(ref ctx, ref d);
        var bar = Bar = Child(ref ctx, root, Key("controls"));
        Previous = ActionNode(ref ctx, bar, "previous", "", () => Move(-1));
        Indicator = Part(ref ctx, bar, ref d, "progress", "", Key("indicator"));
        Next = ActionNode(ref ctx, bar, "next", "", () => Move(1));
        if (this is not Questionnaire)
        {
            if (!MountSlot("prev", ref ctx, Previous, ref d))
                _backIcon = MountIcon(ref ctx, Previous, ref d, "previous-icon", LucideArrowLeft.Data);
            if (!MountSlot("next", ref ctx, Next, ref d))
                _forwardIcon = MountIcon(ref ctx, Next, ref d, "next-icon", LucideArrowRight.Data);
        }
        Arena.AddEventListener(root, EventKind.KeyDown, e =>
        {
            var key = (VirtualKey)e.KeyCode;
            if (this is Questionnaire || Disabled || e.IsDefaultPrevented || (Vertical ? key is not (VirtualKey.Up or VirtualKey.Down) : key is not (VirtualKey.Left or VirtualKey.Right))) return;
            Consume(e);
            Move((key is VirtualKey.Left or VirtualKey.Up ? -1 : 1) * DirectionSign);
        });
        if (this is Questionnaire) return;
        float Axis(RoutedEvent e) => Vertical ? e.PointerY : e.PointerX;
        Arena.AddEventListener(Panel, EventKind.PointerDown, e =>
        {
            if (!WatchDrag || Disabled || !Active || e.PointerButton != 0) return;
            _dragOrigin = _freeOrigin;
            _pointer = e.PointerId;
            _started = Environment.TickCount64;
            _start = Axis(e);
        });
        Arena.AddEventListener(Panel, EventKind.PointerMove, e =>
        {
            if (_pointer != e.PointerId || Math.Abs(Axis(e) - _start) < DragThreshold) return;
            Arena.SetPointerCapture(Panel, e.PointerId);
            _displacement = Axis(e) - _start;
            _released = 0;
            PaintSlides();
        });
        void Release(RoutedEvent e)
        {
            if (_pointer != e.PointerId) return;
            _pointer = null;
            Arena.ReleasePointerCapture(Panel, e.PointerId);
            var distance = (_start - Axis(e)) * DirectionSign;
            if (e.Kind != EventKind.PointerCancel && Math.Abs(distance) >= DragThreshold && distance != 0)
            {
                var step = Stride;
                var speed = distance / Math.Max(32, Environment.TickCount64 - _started);
                var travel = distance + Math.Clamp(speed, -3, 3) * Math.Max(0, Duration) * 5;
                if (DragFree)
                {
                    var next = ConstrainOrigin(_dragOrigin + travel / step);
                    _displacement = ((next - _dragOrigin) * step - distance) * DirectionSign;
                    _freeOrigin = Loop ? (next % Count + Count) % Count : next;
                    var nearest = (int)Math.Round(_freeOrigin + Alignment);
                    _freeIndex = Loop ? nearest % Count : Math.Clamp(nearest, 0, Count - 1);
                    if (_freeIndex != Index)
                    {
                        Index = _freeIndex;
                        OnParametersUpdated();
                        IndexChanged?.Invoke(Index);
                    }
                }
                else
                {
                    var jump = SkipSnaps ? Math.Max(1, (int)Math.Round(Math.Abs(travel) / (step * Math.Max(1, SlidesToScroll)))) : 1;
                    var before = Index;
                    Move(Math.Sign(distance) * jump);
                    if (before != Index) _displacement = (Math.Sign(distance) * step - distance) * DirectionSign;
                }
            }
            _released = Duration > 0 ? Duration * 8 : 0;
            _elapsed = 0;
            if (_released == 0) _displacement = 0;
            PaintSlides();
        }
        Arena.AddEventListener(Panel, EventKind.PointerUp, Release);
        Arena.AddEventListener(Panel, EventKind.PointerCancel, Release);
    }

    protected override void OnMounted()
    {
        base.OnMounted();
        if (this is not Questionnaire) WatchFrames(ms =>
        {
            _elapsed += ms;
            if (_elapsed >= _released) { _released = 0; _displacement = 0; }
            PaintSlides();
        }, () => _released > 0 || DragFree && Math.Abs(Stride - _freeStride) > 0.05f);
        InitApi?.Invoke(this);
    }
    protected virtual void ComposePages(ref ComponentMountContext ctx, ref DisposableBag d)
    {
        _slides.Clear();
        if (SlidesInView < 1) throw new ArgumentOutOfRangeException(nameof(SlidesInView));
        if (DragFree)
        {
            _freeIndex = -1;
            LayoutStyleTable.Edit(Arena, Panel).SetOverflow(OverflowMode.Hidden, OverflowMode.Hidden);
            for (var i = 0; i < Count; i++)
            {
                var index = i;
                var slide = Child(ref ctx, Panel, Key($"slide-{i}"));
                Arena.GetLayoutSpec(slide).FlexShrink = 0;
                var content = Branch(slide, ref d);
                _slides.Add(content);
                content.Update(i, GetSlot($"page-{i}"));
                Arena.AddEventListener(slide, EventKind.Focus, _ =>
                {
                    if (WatchFocus && !VisibleIndices.Contains(index)) ScrollTo(index);
                }, true);
            }
            return;
        }
        _page = Branch(Panel, ref d);
        if (SlidesInView == 1) return;
        for (var i = 0; i < Math.Min(SlidesInView, Count); i++)
        {
            var index = i;
            var slide = Child(ref ctx, Panel, Key($"slide-{i}"));
            _slides.Add(Branch(slide, ref d));
            Arena.AddEventListener(slide, EventKind.Focus, _ =>
            {
                if (WatchFocus && Active && !Disabled && index < VisibleIndices.Length && VisibleIndices[index] >= 0)
                    ScrollTo(VisibleIndices[index]);
            }, true);
        }
    }

    private int Capacity => Math.Min(SlidesInView, Count);
    private float Alignment => Align == SlideAlign.End ? Capacity - 1 : Align == SlideAlign.Center ? (Capacity - 1) / 2f : 0;
    private float Stride
    {
        get
        {
            var box = Arena.GetBoxModel(Panel).ContentBox;
            return Math.Max(1, (Vertical ? box.Height : box.Width) / Capacity);
        }
    }
    private float ConstrainOrigin(float start) => Loop && Count > Capacity ? start : ContainScroll
        ? Math.Clamp(start, 0, Count - Capacity) : Math.Clamp(start, -Alignment, Count - 1 - Alignment);

    // Keep slide identity and focus while the viewport settles between two snaps.
    private void PaintFreeSlides(float offset)
    {
        if (Index != _freeIndex)
        {
            _freeIndex = Index;
            _freeOrigin = ConstrainOrigin(Index - Alignment);
        }
        Style(Panel, s => (Vertical ? s.FlexColumn().Height(180) : s.FlexRow().Width(0)).FlexGrow(1).Color(Palette.Foreground));
        var stride = _freeStride = Stride;
        var start = ConstrainOrigin(_freeOrigin - offset * DirectionSign / stride);
        var visible = new List<(float Position, int Index)>();
        for (var i = 0; i < _slides.Count; i++)
        {
            var pos = i - start;
            if (Loop && Count > Capacity) pos -= Count * MathF.Floor((pos + 1) / Count);
            if (DirectionSign < 0) pos = Capacity - 1 - pos;
            if (pos > -1 && pos < Capacity) visible.Add((pos, i));
            var shift = (pos - i) * stride;
            Style(_slides[i].Parent, s =>
            {
                var size = CssLength.Percent(100f / Capacity);
                s.FlexColumn();
                if (Vertical) s.Height(size).Declaration.TranslateY = shift;
                else s.Width(size).Declaration.TranslateX = shift;
            });
        }
        VisibleIndices = visible.OrderBy(v => v.Position).Select(v => v.Index).ToArray();
    }

    private void PaintSlides()
    {
        var offset = (float)(_displacement * (_released > 0 ? Math.Pow(1 - _elapsed / _released, 3) : 1));
        if (DragFree) { PaintFreeSlides(offset); return; }
        Style(Panel, s =>
        {
            (Vertical || _slides.Count == 0 ? s.FlexColumn() : s.FlexRow()).Gap(8).FlexGrow(1).Color(Palette.Foreground);
            if (Vertical) s.Declaration.TranslateY = offset;
            else s.Declaration.TranslateX = offset;
        });
    }

    protected virtual void ShowPage(ShadTheme t)
    {
        PaintSlides();
        if (DragFree) return;
        if (_slides.Count == 0)
        {
            VisibleIndices = [Index];
            _page.Update(Index, GetSlot($"page-{Index}"));
            return;
        }
        var n = _slides.Count;
        var start = Index - (Align == SlideAlign.End ? n - 1 : Align == SlideAlign.Center ? (n - 1) / 2 : 0);
        if (ContainScroll && !Loop) start = Math.Clamp(start, 0, Count - n);
        VisibleIndices = new int[n];
        for (var j = 0; j < n; j++)
        {
            var number = start + (DirectionSign == 1 ? j : n - 1 - j);
            if (Loop) number = (number + Count) % Count;
            var valid = (uint)number < Count;
            VisibleIndices[j] = valid ? number : -1;
            var slot = _slides[j];
            slot.Update(valid ? number : ConditionalSlot.NoBranch, valid ? GetSlot($"page-{number}") : null);
            Style(slot.Parent, s => (Vertical ? s.Height(0) : s.Width(0)).FlexColumn().FlexGrow(1));
        }
    }
    public void ScrollTo(int next)
    {
        if (!Active || Disabled || Count < 1) return;
        if (Loop) next = ((next % Count) + Count) % Count;
        else next = Math.Clamp(next, 0, Count - 1);
        if (next == Index && !DragFree) return;
        var changed = Index != next;
        _freeIndex = -1;
        _released = _displacement = 0;
        Index = next;
        OnParametersUpdated();
        if (changed) IndexChanged?.Invoke(next);
    }

    protected virtual void Move(int delta) => ScrollTo(Index + delta * Math.Max(1, SlidesToScroll));

    protected override void Update(ShadTheme t)
    {
        if (Count <= 0 || Index < 0 || Index >= Count) throw new ArgumentOutOfRangeException(nameof(Index));
        if (this is Questionnaire) Region(RootNode, t, 16);
        else
        {
            Style(RootNode, s => (Vertical ? s.FlexColumn() : s.FlexRow()).AlignCenter().Gap(8));
            if (Controls && Arena.GetTopology(Previous).Parent == Bar)
            {
                Arena.DetachFromParent(Previous);
                Arena.InsertBefore(RootNode, Previous, Panel);
                Arena.DetachFromParent(Next);
                Arena.AppendChild(RootNode, Next);
            }
            Show(Bar, false);
        }
        if (this is Questionnaire) Style(Panel, s => s.FlexColumn().Gap(8).FlexGrow(1).Color(t.Foreground));
        Show(Previous, Controls);
        Show(Next, Controls);
        if (_backIcon != null) _backIcon.Icon = Vertical ? LucideArrowUp.Data : LucideArrowLeft.Data;
        if (_forwardIcon != null) _forwardIcon.Icon = Vertical ? LucideArrowDown.Data : LucideArrowRight.Data;
        ShowPage(t);
        UpdateText(Indicator, $"{Index + 1} / {Count}");
        TextStyle(Indicator, t.MutedForeground, 13);
        ActionStyle(Previous, outline: true, disabled: !Active || !Loop && Index == 0, name: PreviousLabel ?? Local("上一项", "Previous"));
        ActionStyle(Next, outline: true, disabled: !Active || !Loop && Index == Count - 1, name: NextLabel ?? Local("下一项", "Next"));
    }
}

public sealed class Questionnaire : Carousel
{
    public Func<int, bool>? Validate { get; set; }
    public bool NoValidate { get; set; }
    public bool ShowProgress { get; set; } = true;
    public bool Shortcuts { get; set; }
    public bool LetterShortcuts { get; set; }
    public string? SubmitLabel { get; set; }
    public string? SkipLabel { get; set; }
    public int[] RequiredItems { get; set; } = [];
    public int[] DisabledItems { get; set; } = [];
    public int[] DefaultSkipped { get; set; } = [];
    public string[] Errors { get; set; } = [];
    public Action? OnSubmit { get; set; }
    public Action? OnReset { get; set; }
    public Action<int>? OnInvalid { get; set; }
    public Action<int, bool>? SkippedChanged { get; set; }
    public Action<int, bool>? StatusChanged { get; set; }
    private NodeId _error, _skip, _actions;
    private int _invalid = -1;
    private readonly HashSet<int> _skipped = [];
    private readonly List<ConditionalSlot> _questions = [];
    private ConditionalSlot? _nextLabel;
    public bool IsSkipped(int index) => _skipped.Contains(index);
    public int[] InvalidItems { get; set; } = [];
    public void SetSkipped(int index, bool skipped)
    {
        if (skipped) _skipped.Add(index);
        else _skipped.Remove(index);
    }

    protected override void ComposePages(ref ComponentMountContext ctx, ref DisposableBag d)
    {
        _questions.Clear();
        for (var i = 0; i < Count; i++)
            _questions.Add(Branch(Child(ref ctx, Panel, Key($"question-{i}")), ref d));
    }

    protected override void ShowPage(ShadTheme t)
    {
        // A visited page owns its local answers until the form is reset.
        for (var i = 0; i < _questions.Count; i++)
        {
            var page = _questions[i];
            if (i == Index) page.Update(true, GetSlot($"page-{i}"));
            Region(page.Parent, t, 16);
            Show(page.Parent, i == Index);
        }
    }

    public Action<int, bool>? AnswerChanged { get; set; }
    protected override void OnMounted()
    {
        base.OnMounted();
        if (AnswerChanged == null) return;
        var arena = Arena;
        var root = RootNode;
        var pending = new HashSet<int>();
        void Refresh(int index)
        {
            if (!pending.Add(index)) return;
            (Window?.Scheduler ?? WowUI.Reactive.ReactiveScheduler.Current).PostToFrame(() =>
            {
                pending.Remove(index);
                if (RootNode == root && arena.IsAlive(root)) AnswerChanged?.Invoke(index, ReadAnswer(index) == true);
            });
        }
        void Observe(NodeArena owner, WowComponent component)
        {
            if (component is not ShadControl field) return;
            for (var node = field.RootNode; !node.IsNone && node != root; node = owner.GetTopology(node).Parent)
            {
                var i = _questions.FindIndex(page => page.Parent == node);
                if (i < 0) continue;
                field.ObserveParameters(() => Refresh(i));
                Refresh(i);
                break;
            }
        }
        foreach (var child in arena.MountedComponents.ToArray()) Observe(arena, child);
        arena.ComponentMounted += Observe;
        void Removed(NodeArena owner, WowComponent component)
        {
            if (component is not ShadControl) return;
            for (var node = component.RootNode; !node.IsNone && node != root; node = owner.GetTopology(node).Parent)
            {
                var i = _questions.FindIndex(page => page.Parent == node);
                if (i >= 0) { Refresh(i); break; }
            }
        }
        arena.ComponentUnmounting += Removed;
        AddDisposable(new ActionDisposable(() => { arena.ComponentMounted -= Observe; arena.ComponentUnmounting -= Removed; }));
    }

    private bool Answered() => ReadAnswer(Index) ?? Validate != null;
    private bool? ReadAnswer(int index)
    {
        var page = _questions[index].Parent;
        var found = false;
        foreach (var field in Arena.MountedComponents.OfType<ShadControl>())
        {
            if (field.Disabled || field.RootNode.IsNone) continue;
            var node = field.RootNode;
            while (!node.IsNone && node != page) node = Arena.GetTopology(node).Parent;
            if (node.IsNone) continue;
            bool? answered = field switch
            {
                ShadTextField text => !string.IsNullOrWhiteSpace(text.Value),
                ShadCheckable check => check.Checked,
                ShadChoiceGroup group => group.SelectedIndex >= 0,
                MultiChoice multi => multi.Selected.Except(multi.DisabledIndices).Any(),
                Select select => select.Multiple ? select.SelectedIndices.Length > 0 : select.SelectedIndex >= 0,
                InputOtp otp => otp.Value.Length != 0,
                TagsInput tags => tags.Value.Length != 0,
                _ => null
            };
            if (answered == true) return true;
            found |= answered.HasValue;
        }
        // A custom answer control can supply its own validator.
        return found ? false : null;
    }

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        _skipped.Clear();
        _skipped.UnionWith(DefaultSkipped);
        _invalid = -1;
        base.Compose(ref ctx, root, ref d);
        Arena.DetachFromParent(Indicator);
        Arena.InsertBefore(root, Indicator, Panel);
        _error = Part(ref ctx, root, ref d, "error", "", Key("error"));
        Arena.MoveBefore(root, _error, Bar);
        _actions = Part(ref ctx, root, ref d, "actions", null, Key("actions"));
        _skip = ActionNode(ref ctx, Bar, "skip", "", Skip);
        Arena.MoveBefore(Bar, _skip, Next);
        MountSlot("previous-label", ref ctx, Previous, ref d);
        MountSlot("skip-label", ref ctx, _skip, ref d);
        _nextLabel = HasSlot("next-label") || HasSlot("submit-label") ? Branch(Next, ref d) : null;
        Arena.AddEventListener(root, EventKind.KeyDown, e =>
        {
            if ((!Shortcuts && !LetterShortcuts) || Disabled || e.IsDefaultPrevented || Arena.GetTag(e.Target) == ElementTag.Input) return;
            var n = e.KeyCode - (ushort)(LetterShortcuts ? VirtualKey.A : VirtualKey.D1);
            if (n < 0 || n >= (LetterShortcuts ? 26 : 9) || Window == null) return;
            var choices = Window.Focus.GetTabOrder(_questions[Index].Parent);
            if (n < choices.Length) { Consume(e); Arena.DispatchEvent(choices[n], EventKind.Click); }
        });
    }

    public void Reset()
    {
        _skipped.Clear();
        _skipped.UnionWith(DefaultSkipped);
        foreach (var page in _questions) page.Update(ConditionalSlot.NoBranch, null);
        _invalid = -1;
        Index = 0;
        OnParametersUpdated();
        IndexChanged?.Invoke(Index);
        OnReset?.Invoke();
    }

    public void Skip()
    {
        if (Disabled || RequiredItems.Contains(Index)) return;
        _skipped.Add(Index);
        SkippedChanged?.Invoke(Index, true);
        Advance(1);
    }
    protected override void Move(int delta)
    {
        if (Disabled) return;
        if (delta > 0)
        {
            var valid = NoValidate || !InvalidItems.Contains(Index) && (!RequiredItems.Contains(Index) || Answered()) && (Validate?.Invoke(Index) ?? true);
            StatusChanged?.Invoke(Index, valid);
            if (!valid)
            {
                _invalid = Index;
                OnParametersUpdated();
                OnInvalid?.Invoke(Index);
                return;
            }
            if (_skipped.Remove(Index)) SkippedChanged?.Invoke(Index, false);
        }
        Advance(delta);
    }
    private void Advance(int delta)
    {
        _invalid = -1;
        var next = Index + delta;
        while (next >= 0 && next < Count && DisabledItems.Contains(next)) next += delta;
        if (next >= Count) { OnParametersUpdated(); OnSubmit?.Invoke(); }
        else if (next >= 0) base.Move(next - Index);
    }
    protected override void Update(ShadTheme t)
    {
        if (DisabledItems.Contains(Index) && Enumerable.Range(0, Count).Any(i => !DisabledItems.Contains(i)))
            Index = Enumerable.Range(0, Count).First(i => !DisabledItems.Contains(i));
        base.Update(t);
        Show(Indicator, ShowProgress);
        UpdateText(Indicator, Local($"第 {Index + 1} 题，共 {Count} 题", $"Question {Index + 1} of {Count}"));
        Style(Indicator, s => s.Height(16).FontSize(12).FontWeight(600).Color(t.MutedForeground));
        Show(_error, _invalid == Index || InvalidItems.Contains(Index));
        UpdateText(_error, Errors.ElementAtOrDefault(Index) ?? Local("请填写此题", "Please answer this question"));
        TextStyle(_error, t.Destructive, 13);
        Show(Bar, _actions.IsNone);
        Style(Bar, s => { s.FlexRow().Gap(8).AlignCenter(); s.Declaration.JustifyContent = 2; });
        Show(Previous, Enumerable.Range(0, Index).Any(i => !DisabledItems.Contains(i)));
        Show(_skip, !RequiredItems.Contains(Index));
        Arena.SetText(Previous, HasSlot("previous-label") ? null : PreviousLabel ?? Local("上一步", "Back"));
        Arena.SetText(_skip, HasSlot("skip-label") ? null : SkipLabel ?? Local("跳过", "Skip"));
        var last = Enumerable.Range(Index + 1, Count - Index - 1).All(DisabledItems.Contains);
        var label = GetSlot(last ? "submit-label" : "next-label");
        _nextLabel?.Update(last ? 1 : 0, label);
        Arena.SetText(Next, label != null ? null : last ? SubmitLabel ?? Local("提交", "Submit") : NextLabel ?? Local("下一题", "Next"));
        ActionStyle(_skip, outline: true);
        ActionStyle(Next, selected: true);
        foreach (var button in new[] { Previous, _skip, Next })
        {
            var main = button == Next;
            Style(button, s =>
            {
                s.FlexRow().AlignCenter().JustifyCenter().Height(44).Padding(0, 15).FontSize(15).FontWeight(500)
                    .BorderRadius(t.ControlRadius).Border(1, main ? t.Primary : t.Border)
                    .Background(main ? t.Primary : Hovered(button) ? t.Accent : t.Background)
                    .Color(main ? t.PrimaryForeground : t.Foreground);
                FocusRing(s, t, button);
            });
        }
    }
}
