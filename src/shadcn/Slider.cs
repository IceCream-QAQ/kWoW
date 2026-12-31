using WowUI.Controls;
using WowUI.Core;

namespace shadcn;

public sealed class Slider : ShadControl
{
    public float Value { get; set; }
    public float Min { get; set; }
    public float Max { get; set; } = 100;
    public float Step { get; set; } = 1;
    public Action<float>? ValueChanged { get; set; }

    public float[]? Values { get; set; }
    public Action<float[]>? ValuesChanged { get; set; }
    public Action<float[]>? ValuesCommitted { get; set; }
    public Action<float>? ValueCommitted { get; set; }
    public bool Vertical { get; set; }
    public bool Inverted { get; set; }
    public int MinStepsBetweenThumbs { get; set; }
    public bool EdgeAlignment { get; set; }
    private NodeId[] _thumbs = [], _segments = [];
    private int _active;
    private bool _changed;
    protected override ElementTag Tag => ElementTag.Div;
    private bool Reversed => Inverted ^ Vertical ^ (!Vertical && Direction == LayoutDirection.Rtl);
    private float At(int index) => Math.Clamp(Values?[index] ?? Value, Min, Max);

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        var count = Values?.Length ?? 1;
        if (count == 0) throw new ArgumentException("A slider requires at least one thumb.");
        _active = 0;
        _thumbs = new NodeId[count];
        _segments = new NodeId[count + 1];
        for (var i = 0; i <= count; i++)
        {
            _segments[i] = Child(ref ctx, root, i == 0 ? "shad-slider-fill" : Key($"segment-{i}"));
            if (i == count) break;
            var index = i;
            var thumb = _thumbs[i] = Child(ref ctx, root, i == 0 ? "shad-slider-thumb" : Key($"thumb-{i}"));
            Arena.SetTabIndex(thumb, 0);
            WatchInteraction(thumb);
            Arena.AddEventListener(thumb, EventKind.Focus, e => _active = Reversed ? count - 1 - index : index);
        }
        Arena.SetTabIndex(root, -1);
        Arena.AddEventListener(root, EventKind.PointerDown, e =>
        {
            if (Disabled || e.PointerButton != 0) return;
            var target = Position(e);
            _active = Enumerable.Range(0, count).MinBy(i => Math.Abs(At(i) - target));
            Window?.Focus.Focus(_thumbs[Reversed ? count - 1 - _active : _active], FocusOrigin.PointerInput);
            Arena.SetPointerCapture(root, e.PointerId);
            Change(target);
        });
        Arena.AddEventListener(root, EventKind.PointerMove, e =>
        {
            if (!Disabled && Arena.HasPointerCapture(root, e.PointerId)) Change(Position(e));
        });
        Arena.AddEventListener(root, EventKind.PointerUp, e =>
        {
            if (Arena.ReleasePointerCapture(root, e.PointerId)) Commit();
        });
        Arena.AddEventListener(root, EventKind.PointerCancel, e =>
        {
            Arena.ReleasePointerCapture(root, e.PointerId);
            _changed = false;
        });
        Arena.AddEventListener(root, EventKind.KeyDown, e =>
        {
            if (Disabled) return;
            var value = At(_active);
            var step = Inverted ? -Step : Step;
            switch ((VirtualKey)e.KeyCode)
            {
                case VirtualKey.Home: value = Min; break;
                case VirtualKey.End: value = Max; break;
                case VirtualKey.Left or VirtualKey.Down: value -= step; break;
                case VirtualKey.Right or VirtualKey.Up: value += step; break;
                case VirtualKey.PageUp: value += 10 * step; break;
                case VirtualKey.PageDown: value -= 10 * step; break;
                default: return;
            }
            Consume(e);
            Change(value);
            Commit();
        });
    }

    private float Position(RoutedEvent e)
    {
        var box = OverlayPositioner.ComputeNodeViewportRect(Arena, RootNode);
        var inset = EdgeAlignment ? 0 : Palette.Metrics.ThumbSize / 2;
        var position = Vertical ? e.PointerY - box.Y : e.PointerX - box.X;
        var ratio = Math.Clamp((position - inset) / Math.Max(1, (Vertical ? box.Height : box.Width) - 2 * inset), 0, 1);
        return Min + (Reversed ? 1 - ratio : ratio) * (Max - Min);
    }

    private void Change(float value)
    {
        var gap = Step * MinStepsBetweenThumbs;
        var lo = _active > 0 ? At(_active - 1) + gap : Min;
        var hi = _active + 1 < _thumbs.Length ? At(_active + 1) - gap : Max;
        var next = Math.Clamp(value >= Max ? Max : Min + MathF.Round((value - Min) / Step) * Step, lo, hi);
        if (next == At(_active)) return;
        _changed = true;
        if (Values == null) Value = next;
        else { Values = Values.ToArray(); Values[_active] = next; }
        OnParametersUpdated();
        if (Values == null) ValueChanged?.Invoke(next); else ValuesChanged?.Invoke(Values);
    }

    private void Commit()
    {
        if (!_changed) return;
        _changed = false;
        if (Values == null) ValueCommitted?.Invoke(Value); else ValuesCommitted?.Invoke(Values);
    }

    protected override void Update(ShadTheme t)
    {
        if (!float.IsFinite(Max - Min) || Min >= Max || !float.IsFinite(Step) || Step <= 0 ||
            MinStepsBetweenThumbs < 0 || !float.IsFinite(Value) || (Values?.Length ?? 1) != _thumbs.Length)
            throw new ArgumentOutOfRangeException(nameof(Values));
        for (var i = 0; i < _thumbs.Length; i++)
            if (!float.IsFinite(At(i)) || i > 0 && At(i) < At(i - 1) + Step * MinStepsBetweenThumbs)
                throw new ArgumentException("Values must be ordered and respect the configured step gap.");
        SetControlState(RootNode, SemanticsRole.Group, AriaLabel ?? "Slider", value: At(_active).ToString());
        var height = t.Metrics.TrackHeight;
        var size = t.Metrics.ThumbSize;
        Style(RootNode, s => (Vertical ? s.FlexColumn().Width(size).Height(160) : s.FlexRow().Height(height))
            .AlignCenter().Opacity(Disabled ? 0.5f : 1f));
        var prev = 0f;
        for (var i = 0; i < _segments.Length; i++)
        {
            var idx = Reversed ? _thumbs.Length - 1 - i : i;
            var ratio = i == _thumbs.Length ? 1 : (At(idx) - Min) / (Max - Min);
            if (Reversed && i < _thumbs.Length) ratio = 1 - ratio;
            var fill = _thumbs.Length == 1 ? i == (Reversed ? 1 : 0) : i > 0 && i < _thumbs.Length;
            Style(_segments[i], s => (Vertical ? s.Height(0).Width(height) : s.Width(0).Height(height))
                .FlexGrow(Math.Max(0, ratio - prev)).BorderRadius(t.Sharp ? 0 : height / 2)
                .Background(fill ? t.Primary : t.Muted));
            prev = ratio;
            if (i == _thumbs.Length) continue;
            var thumb = _thumbs[i];
            SetControlState(thumb, SemanticsRole.Button, AriaLabel ?? "Slider", value: At(idx).ToString());
            Style(thumb, s =>
            {
                s.Width(!Vertical && t.Style == ShadStyle.Luma ? 24 : size).Height(size)
                    .BorderRadius(t.Sharp ? 0 : size / 2).Background(t.Editorial ? t.Primary : new(255, 255, 255));
                var margin = EdgeAlignment ? -size / 2 : 0;
                s.Margin(Vertical ? margin : 0, Vertical ? 0 : margin);
                if (!t.Editorial) s.Border(1, t.Style is ShadStyle.Vega or ShadStyle.Maia ? t.Primary : t.Ring);
                if (size > 12) s.BoxShadow(Shadow);
                if (!Disabled) FocusRing(s, t, thumb);
            });
        }
    }
}
