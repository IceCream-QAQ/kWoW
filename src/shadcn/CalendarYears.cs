using System.Globalization;
using WowUI.Core;
using WowUI.Layout;

namespace shadcn;

// A fixed row pool keeps the 1..9999 year picker as cheap to mount as a short list.
internal sealed class CalendarYears : Select
{
    private const int RowHeight = 28;
    private const int PoolSize = 16;
    private int _min, _first, _active;
    private NodeId _above, _below;
    private NodeId[] _rows = [];
    internal void SetRange(int min, int max)
    {
        if (_min == min && Items.Length == max - min + 1) return;
        if (Open) Close();
        _min = min;
        Items = Enumerable.Range(min, max - min + 1).Select(y => y.ToString(CultureInfo.InvariantCulture)).ToArray();
    }
    private void Choose(int index)
    {
        if (Disabled || (uint)index >= Items.Length) return;
        SelectedIndex = index;
        Close();
        SelectionChanged?.Invoke(index);
    }
    protected override void BuildPanel(ref ComponentMountContext ctx, NodeId panel, ref DisposableBag d)
    {
        _active = Math.Clamp(SelectedIndex, 0, Items.Length - 1);
        _first = Math.Clamp(_active - 6, 0, Math.Max(0, Items.Length - PoolSize));
        _above = Child(ref ctx, panel, Key("above"));
        _rows = new NodeId[Math.Min(PoolSize, Items.Length)];
        for (var i = 0; i < _rows.Length; i++)
        {
            var j = i;
            var row = _rows[i] = ActionNode(ref ctx, panel, $"option-{i}", "", () => Choose(_first + j));
            Arena.GetLayoutSpec(row).FlexShrink = 0;
        }
        _below = Child(ref ctx, panel, Key("below"));
        Arena.GetLayoutSpec(_above).FlexShrink = Arena.GetLayoutSpec(_below).FlexShrink = 0;
        var arena = Arena;
        var initial = true;
        int WindowStart(float y) => Math.Clamp((int)(y / RowHeight) - 2, 0, Items.Length - _rows.Length);
        void Sync(ScrollBounds bounds, bool clamped)
        {
            if (bounds.ViewportHeight <= 0) return;
            var offset = initial ? Math.Clamp(_active * RowHeight - bounds.ViewportHeight / 2, 0, bounds.MaxScrollY) : bounds.ScrollOffsetY;
            if (initial) { initial = false; LayoutStyleTable.SetScrollOffset(arena, panel, 0, offset); }
            var start = WindowStart(offset);
            if (_first == start) return;
            _first = start;
            DrawPanel(Palette);
            if (Window != null && _rows.Contains(Window.Focus.FocusedNode) && (uint)(_active - start) < _rows.Length)
                Window.Focus.Focus(_rows[_active - start], FocusOrigin.Keyboard);
        }
        LayoutStyleTable.AddScrollBoundsListener(arena, panel, Sync);
        d.Add(new ActionDisposable(() => LayoutStyleTable.RemoveScrollBoundsListener(arena, panel, Sync)));
        if (Window != null) d.Add(Window.RegisterFrameDriver(_ => Sync(LayoutStyleTable.GetScrollBounds(arena, panel), false),
            () => Open && arena.IsAlive(panel) && (initial || WindowStart(LayoutStyleTable.GetScrollBounds(arena, panel).ScrollOffsetY) != _first)));
        Arena.AddEventListener(panel, EventKind.KeyDown, e =>
        {
            var key = (VirtualKey)e.KeyCode;
            var next = key switch
            {
                VirtualKey.Up => _active - 1, VirtualKey.Down => _active + 1,
                VirtualKey.PageUp => _active - 10, VirtualKey.PageDown => _active + 10,
                VirtualKey.Home => 0, VirtualKey.End => Items.Length - 1, _ => -2
            };
            if (next == -2) return;
            Consume(e);
            _active = Math.Clamp(next, 0, Items.Length - 1);
            var bounds = LayoutStyleTable.GetScrollBounds(arena, panel);
            var top = _active * RowHeight;
            var offset = Math.Clamp(bounds.ScrollOffsetY, Math.Max(0, top + RowHeight - Math.Max(RowHeight, bounds.ViewportHeight)), top);
            LayoutStyleTable.SetScrollOffset(arena, panel, 0, offset);
            Sync(LayoutStyleTable.GetScrollBounds(arena, panel), false);
            DrawPanel(Palette);
            if ((uint)(_active - _first) < _rows.Length) Window?.Focus.Focus(_rows[_active - _first], FocusOrigin.Keyboard);
        }, true);
    }
    protected override void DrawPanel(ShadTheme t)
    {
        Style(Panel, s => s.FlexColumn().Padding(4).Border(1, t.Border).BorderRadius(t.Radius).Background(t.Popover).FlexGrow(1));
        Scroll(Panel);
        Style(_above, s => s.Height(_first * RowHeight));
        Style(_below, s => s.Height((Items.Length - _first - _rows.Length) * RowHeight));
        for (var i = 0; i < _rows.Length; i++)
        {
            var index = i + _first;
            var row = _rows[i];
            Arena.SetTabIndex(row, index == _active ? 0 : -1);
            Arena.SetText(row, Items[index]);
            SetControlState(row, SemanticsRole.Button, Items[index]);
            Style(row, s => s.Height(RowHeight).AlignCenter().JustifyCenter().FontSize(14).BorderRadius(t.ControlRadius)
                .Color(t.Foreground).Background(index == SelectedIndex || Hovered(row) || Focused(row) ? t.Accent : default));
        }
    }
}
