package shadcn.impl

import System.Math
import WowUI.Controls.OverlayPositioner
import WowUI.Core.*
import WowUI.Style.ColorRgba
import kotlin.clr.ClrRef
import shadcn.*

class SliderState {
    private var _thumbs: Array<NodeId> = emptyArray()
    private var _segments: Array<NodeId> = emptyArray()
    private var _active = 0
    private var _changed = false

    private fun Slider.at(index: Int): Float = Math.Clamp(Values?.get(index) ?: Value, Min, Max)

    fun Slider.compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        val count = Values?.size ?: 1
        if (count == 0) throw System.ArgumentException("A slider requires at least one thumb.")
        _active = 0
        _thumbs = Array<NodeId>(count) { NodeId.None }
        _segments = Array<NodeId>(count + 1) { NodeId.None }
        for (i in 0..count) {
            _segments[i] = CreateChild(ctx, root, if (i == 0) "shad-slider-fill" else PartId("segment-${i}"))
            if (i == count) break
            val index = i
            _thumbs[i] = CreateChild(ctx, root, if (i == 0) "shad-slider-thumb" else PartId("thumb-${i}"))
            val thumb = _thumbs[i]
            HostArena.SetTabIndex(thumb, 0)
            watchInteraction(thumb)
            HostArena.AddEventListener(
                thumb,
                EventKind.Focus,
                { e -> _active = if (Reversed) count - 1 - index else index },
            )
        }
        HostArena.SetTabIndex(root, -1)
        HostArena.AddEventListener(
            root,
            EventKind.PointerDown,
            handler@{ e ->
                if (Disabled || e.PointerButton != 0) return@handler
                val target = position(e)
                _active = (0 until count).minBy { i -> Math.Abs(at(i) - target) }
                Window?.Focus?.Focus(_thumbs[if (Reversed) count - 1 - _active else _active], FocusOrigin.PointerInput)
                HostArena.SetPointerCapture(root, e.PointerId)
                change(target)
            },
        )
        HostArena.AddEventListener(
            root,
            EventKind.PointerMove,
            { e -> if (!Disabled && HostArena.HasPointerCapture(root, e.PointerId)) change(position(e)) },
        )
        HostArena.AddEventListener(
            root,
            EventKind.PointerUp,
            { e -> if (HostArena.ReleasePointerCapture(root, e.PointerId)) commit() },
        )
        HostArena.AddEventListener(
            root,
            EventKind.PointerCancel,
            { e ->
                HostArena.ReleasePointerCapture(root, e.PointerId)
                _changed = false
            },
        )
        HostArena.AddEventListener(
            root,
            EventKind.KeyDown,
            handler@{ e ->
                if (Disabled) return@handler
                var value = at(_active)
                val step = if (Inverted) -Step else Step
                when {
                    Interop.Key(e.KeyCode) == VirtualKey.Home -> {
                        value = Min
                    }
                    Interop.Key(e.KeyCode) == VirtualKey.End -> {
                        value = Max
                    }
                    (Interop.Key(e.KeyCode) == VirtualKey.Left || Interop.Key(e.KeyCode) == VirtualKey.Down) -> {
                        value -= step
                    }
                    (Interop.Key(e.KeyCode) == VirtualKey.Right || Interop.Key(e.KeyCode) == VirtualKey.Up) -> {
                        value += step
                    }
                    Interop.Key(e.KeyCode) == VirtualKey.PageUp -> {
                        value += 10f * step
                    }
                    Interop.Key(e.KeyCode) == VirtualKey.PageDown -> {
                        value -= 10f * step
                    }
                    else -> {
                        return@handler
                    }
                }
                ConsumeEvent(e)
                change(value)
                commit()
            },
        )
    }

    private fun Slider.position(e: RoutedEvent): Float {
        val box = OverlayPositioner.ComputeNodeViewportRect(HostArena, RootNode)
        val inset = if (EdgeAlignment) 0f else CurrentTheme.metrics.thumbSize / 2f
        val position = if (Vertical) e.PointerY - box.Y else e.PointerX - box.X
        val ratio =
            Math.Clamp(
                (position - inset) / Math.Max(1f, (if (Vertical) box.Height else box.Width) - 2f * inset),
                0f,
                1f,
            )
        return Min + (if (Reversed) 1f - ratio else ratio) * (Max - Min)
    }

    private fun Slider.change(value: Float) {
        val gap = Step * MinStepsBetweenThumbs
        val lo = if (_active > 0) at(_active - 1) + gap else Min
        val hi = if (_active + 1 < _thumbs.size) at(_active + 1) - gap else Max
        val next = Math.Clamp(if (value >= Max) Max else Min + System.MathF.Round((value - Min) / Step) * Step, lo, hi)
        if (next == at(_active)) return
        _changed = true
        if (Values == null) Value = next
        else {
            Values = Values!!.copyOf()
            Values!![_active] = next
        }
        OnParametersUpdated()
        if (Values == null) ValueChanged?.invoke(next) else ValuesChanged?.invoke(Values!!)
    }

    private fun Slider.commit() {
        if (!_changed) return
        _changed = false
        if (Values == null) ValueCommitted?.invoke(Value) else ValuesCommitted?.invoke(Values!!)
    }

    fun Slider.update(t: ShadTheme) {
        if (
            !(Max - Min).isFinite() ||
                Min >= Max ||
                !(Step).isFinite() ||
                Step <= 0f ||
                MinStepsBetweenThumbs < 0 ||
                !(Value).isFinite() ||
                (Values?.size ?: 1) != _thumbs.size
        )
            throw System.ArgumentOutOfRangeException("Values")
        for (i in 0 until _thumbs.size) {
            if (!(at(i)).isFinite() || i > 0 && at(i) < at(i - 1) + Step * MinStepsBetweenThumbs)
                throw System.ArgumentException("Values must be ordered and respect the configured step gap.")
        }
        ApplyControlState(RootNode, SemanticsRole.Group, AriaLabel ?: "Slider", null, at(_active).toString())
        val height = t.metrics.trackHeight
        val size = t.metrics.thumbSize
        StyleNode(RootNode) { s ->
            (if (Vertical) s.FlexColumn().Width(size).Height(160f) else s.FlexRow().Height(height))
                .AlignCenter()
                .Opacity(if (Disabled) 0.5f else 1f)
        }
        var prev = 0f
        for (i in 0 until _segments.size) {
            val idx = if (Reversed) _thumbs.size - 1 - i else i
            var ratio = if (i == _thumbs.size) 1f else (at(idx) - Min) / (Max - Min)
            if (Reversed && i < _thumbs.size) ratio = 1f - ratio
            val fill = if (_thumbs.size == 1) i == (if (Reversed) 1 else 0) else i > 0 && i < _thumbs.size
            StyleNode(_segments[i]) { s ->
                (if (Vertical) s.Height(0f).Width(height) else s.Width(0f).Height(height))
                    .FlexGrow(Math.Max(0f, ratio - prev))
                    .BorderRadius(if (t.sharp) 0f else height / 2f)
                    .Background(if (fill) t.Primary else t.Muted)
            }
            prev = ratio
            if (i == _thumbs.size) continue
            val thumb = _thumbs[i]
            ApplyControlState(thumb, SemanticsRole.Button, AriaLabel ?: "Slider", null, at(idx).toString())
            StyleNode(thumb) { s ->
                s.Width(if (!Vertical && t.Style == shadcn.ShadStyle.Luma) 24f else size)
                    .Height(size)
                    .BorderRadius(if (t.sharp) 0f else size / 2f)
                    .Background(if (t.editorial) t.Primary else ColorRgba(255u, 255u, 255u))
                val margin = if (EdgeAlignment) -size / 2f else 0f
                s.Margin(if (Vertical) margin else 0f, if (Vertical) 0f else margin)
                if (!t.editorial)
                    s.Border(
                        1f,
                        if ((t.Style == shadcn.ShadStyle.Vega || t.Style == shadcn.ShadStyle.Maia)) t.Primary
                        else t.Ring,
                    )
                if (size > 12f) s.BoxShadow(DefaultShadow)
                if (!Disabled) focusRing(s, t, thumb)
            }
        }
    }

    fun Slider.tag(): ElementTag = ElementTag.Div

    fun Slider.reversed(): Boolean = Inverted xor Vertical xor (!Vertical && Direction == LayoutDirection.Rtl)
}
