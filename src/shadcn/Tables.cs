using System.Globalization;
using WowUI.Core;
using WowUI.Layout;
using WowUI.Style;

namespace shadcn;

/// <summary>Row-major cell text. Row events retain source indices through filtering and sorting.</summary>
public class Table : ShadControl
{
    public string[] Columns { get; set; } = [];
    public string? Caption { get; set; }
    public string[] RowKeys { get; set; } = [];
    public int[] Widths { get; set; } = [];
    public int[] MinWidths { get; set; } = [];
    public string[] Alignments { get; set; } = [];
    public int[] FixedColumns { get; set; } = [];
    public int[] RightFixedColumns { get; set; } = [];
    public int[] StartColumns { get; set; } = [];
    public int[] EndColumns { get; set; } = [];
    private int[] _left = [], _right = [];
    private readonly List<(int Depth, int Start, int Span, string Title)> _groups = [];
    private readonly List<(NodeId Row, NodeId Cell, int Start, int Span)> _groupCells = [];
    private NodeId _headingArea;
    public void ClearHeaderGroups() => _groups.Clear();
    public void AddHeaderGroup(int depth, int start, int span, string title)
    {
        if (depth < 0 || start < 0 || span < 1 || start + span > Columns.Length) throw new ArgumentOutOfRangeException(nameof(span));
        _groups.Add((depth, start, span, title));
    }
    public int[] OverflowColumns { get; set; } = [];
    public Func<int, int, int>? CellSpan { get; set; }
    public Func<int, int, int>? RowSpan { get; set; }
    public bool StickyHeader { get; set; }
    public float MaxHeight { get; set; }
    public string[] Cells { get; set; } = [];
    public int[] Sortable { get; set; } = [];
    public int SortIndex { get; set; } = -1;
    public bool Descending { get; set; }
    public string? Empty { get; set; }
    public string Query { get; set; } = "";
    public Action<int, bool>? SortChanged { get; set; }
    public Action<int>? RowClicked { get; set; }
    public int[] VisibleRows { get; private set; } = [];
    protected override ElementTag Tag => ElementTag.Div;
    private NodeId[] _headers = [];
    private NodeId[] _headings = [];
    private LucideIcon?[] _sortIcons = [];
    private NodeId _header, _empty, _caption, _table, _footer;
    private ConditionalSlot _body = null!;
    private readonly List<(NodeId Row, NodeId[] Cells)> _rows = [];
    private readonly Dictionary<NodeId, (int Columns, int Rows)> _spans = [];
    private string[]? _last;
    private int _revision;
    private string _query = "";
    private int _sort = -1;
    private bool _descending;

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        if (Columns.Length == 0) throw new ArgumentException("Declare at least one column.");
        _last = null;
        _caption = Part(ref ctx, root, ref d, "caption", Caption, Key("caption"));
        _table = Child(ref ctx, root, Key("table"), ElementTag.ScrollView);
        _groupCells.Clear();
        _headingArea = _groups.Count > 0 ? Child(ref ctx, _table, Key("heading-area")) : _table;
        foreach (var level in _groups.GroupBy(g => g.Depth).OrderBy(g => g.Key))
        {
            var band = Child(ref ctx, _headingArea, Key($"header-level-{level.Key}"));
            for (var index = 0; index < Columns.Length;)
            {
                var group = level.FirstOrDefault(g => g.Start == index);
                int span = Math.Max(1, group.Span);
                var cell = Part(ref ctx, band, ref d, $"group-{level.Key}-{index}", group.Title ?? "", Key($"group-{level.Key}-{index}"));
                _groupCells.Add((band, cell, index, span));
                index += span;
            }
        }
        _header = Child(ref ctx, _headingArea, Key("headers"));
        _headers = new NodeId[Columns.Length];
        _headings = new NodeId[Columns.Length];
        _sortIcons = new LucideIcon?[Columns.Length];
        for (var i = 0; i < Columns.Length; i++)
        {
            var col = i;
            _headers[i] = Sortable.Contains(i)
                ? ActionNode(ref ctx, _header, $"sort-{i}", "", () => Sort(col))
                : Child(ref ctx, _header, Key($"header-{i}"));
            if (!MountSlot($"header-{i}", ref ctx, _headers[i], ref d))
            {
                _headings[i] = ctx.CreateText(_headers[i], Columns[i], Key($"heading-{i}"));
                if (Sortable.Contains(i) || i == SortIndex)
                    _sortIcons[i] = MountIcon(ref ctx, _headers[i], ref d, $"sort-icon-{i}", LucideArrowUp.Data, 14);
            }
        }
        _body = Branch(Child(ref ctx, _table, Key("rows")), ref d);
        _empty = Part(ref ctx, _table, ref d, "empty", "", Key("empty"));
        MountSlot(ref ctx, _table, ref d);
        _footer = Part(ref ctx, _table, ref d, "footer", null, Key("footer"));
    }
    public void Sort(int column)
    {
        if (Disabled || !Sortable.Contains(column)) return;
        Descending = SortIndex == column && !Descending;
        SortIndex = column;
        OnParametersUpdated();
        SortChanged?.Invoke(column, Descending);
    }
    private void Filter()
    {
        var count = Cells.Length / Columns.Length;
        if (RowKeys.Length != 0 && (RowKeys.Length != count || RowKeys.Distinct().Count() != count))
            throw new ArgumentException("Row keys must be unique and match the data length.");
        IEnumerable<int> rows = Enumerable.Range(0, count);
        if (Query.Length > 0)
            rows = rows.Where(row => Enumerable.Range(0, Columns.Length).Any(c =>
                Cells[row * Columns.Length + c].Contains(Query, StringComparison.OrdinalIgnoreCase)));
        if (SortIndex >= 0)
        {
            string Cell(int row) => Cells[row * Columns.Length + SortIndex];
            bool numeric = rows.All(row => decimal.TryParse(Cell(row), NumberStyles.Number, CultureInfo.InvariantCulture, out _));
            decimal Number(int row) => decimal.Parse(Cell(row), CultureInfo.InvariantCulture);
            if (numeric) rows = Descending ? rows.OrderByDescending(Number) : rows.OrderBy(Number);
            else rows = Descending ? rows.OrderByDescending(Cell, StringComparer.OrdinalIgnoreCase) : rows.OrderBy(Cell, StringComparer.OrdinalIgnoreCase);
        }
        VisibleRows = rows.ToArray();
    }
    private void BuildRows(ref ComponentMountContext ctx, NodeId parent, NodeId before, ref DisposableBag d)
    {
        _rows.Clear();
        _spans.Clear();
        var occupiedUntil = new int[Columns.Length];
        for (var r = 0; r < VisibleRows.Length; r++)
        {
            var index = VisibleRows[r];
            var keyName = RowKeys.Length == 0 ? index.ToString() : RowKeys[index];
            var row = RowClicked == null ? Child(ref ctx, parent, Key($"row-{keyName}"))
                : ActionNode(ref ctx, parent, $"row-{keyName}", "", () => RowClicked?.Invoke(index));
            var cells = new NodeId[Columns.Length];
            for (var col = 0; col < Columns.Length; col++)
            {
                var key = $"cell-{index}-{col}";
                if (occupiedUntil[col] > r)
                {
                    // Keep the column's width while the cell from an earlier row covers it.
                    cells[col] = Child(ref ctx, row, Key($"covered-{index}-{col}"));
                    _spans[cells[col]] = (1, 0);
                    continue;
                }
                var span = Span(index, col);
                var rows = Math.Clamp(RowSpan?.Invoke(index, col) ?? 1, 0, VisibleRows.Length - r);
                if (span == 0 || rows == 0) continue;
                for (var k = col; k < col + span; k++)
                {
                    if (occupiedUntil[k] > r) throw new ArgumentException("Cell spans overlap.");
                    occupiedUntil[k] = r + rows;
                }
                var text = Cells[index * Columns.Length + col];
                cells[col] = Part(ref ctx, row, ref d, key, text, Key(key));
                _spans[cells[col]] = (span, rows);
                if (OverflowColumns.Contains(col))
                {
                    var cell = cells[col];
                    var popup = new Tooltip { Trigger = "", Content = text, Width = 260, Height = 72 };
                    popup.AnchorNode = cell;
                    popup.DefaultSlot = GetSlot($"overflow-{index}-{col}");
                    ctx.MountChild(popup, cell, ref d);
                    Arena.AddEventListener(cell, EventKind.PointerEnter, e =>
                    {
                        var measure = WowUI.Platform.Abstractions.InputServicesAmbient.TryGetTextMeasurer(Arena);
                        var needed = measure?.Measure(new TextMeasureRequest(text, Palette.Metrics.Text)).Width
                            ?? text.Length * Palette.Metrics.Text;
                        if (Window != null && needed > Arena.GetBoxModel(cell).ContentBox.Width)
                            popup.SetOpen(true);
                    });
                    Arena.AddEventListener(cell, EventKind.PointerLeave, e => popup.Close());
                }
                col += span - 1;
            }
            _rows.Add((row, cells));
        }
    }
    private int Span(int row, int col) => Math.Clamp(CellSpan?.Invoke(row, col) ?? 1, 0, Columns.Length - col);

    private void ColumnStyle(NodeId node, int index, int span, ShadTheme t, bool header, int rowSpan = 1)
    {
        var width = 0f;
        var grow = 0;
        for (var c = index; c < index + span; c++)
        {
            var w = Widths.ElementAtOrDefault(c);
            if (w <= 0) grow++;
            width += Math.Max(w, MinWidths.ElementAtOrDefault(c));
        }
        Style(node, s =>
        {
            s.FlexRow().AlignCenter().Width(width).FlexGrow(grow).Padding(0, 8)
                .Height(header ? 39 : 36 + 37 * Math.Max(0, rowSpan - 1)).FontSize(t.Metrics.Text).FontWeight(header ? 500 : 400);
            if (header) s.Gap(4);
            var align = Alignments.ElementAtOrDefault(index);
            s.Declaration.JustifyContent = (byte)(align == "right" ? 2 : align == "center" ? 1 : 0);
            if (rowSpan > 1 || (_left.Contains(index) || _right.Contains(index)) && rowSpan != 0) s.Background(t.Card);
            if (OverflowColumns.Contains(index))
            {
                s.Declaration.WhiteSpace = CssWhiteSpace.NoWrap;
                s.Declaration.TextOverflow = CssTextOverflow.Ellipsis;
            }
            if (header) FocusRing(s, t, node);
        });
        if (rowSpan > 1)
        {
            ref var ext = ref LayoutStyleTable.Edit(Arena, node);
            ext.Position = PositionType.Relative;
            ext.SetZIndex(1);
        }
        if ((_left.Contains(index) || _right.Contains(index)) && rowSpan != 0)
        {
            ref var ext = ref LayoutStyleTable.Edit(Arena, node);
            ext.Position = PositionType.Sticky;
            int Extent(int c) => Math.Max(Widths.ElementAtOrDefault(c), MinWidths.ElementAtOrDefault(c));
            if (_right.Contains(index))
                ext.InsetRight = LayoutLength.Px(_right.Where(c => c >= index + span).Sum(Extent));
            else ext.InsetLeft = LayoutLength.Px(_left.Where(c => c < index).Sum(Extent));
            ext.SetZIndex(1);
        }
    }
    protected override void Update(ShadTheme t)
    {
        if (Columns.Length != _headers.Length || Cells.Length % Columns.Length != 0 || SortIndex >= Columns.Length)
            throw new ArgumentException("Row width and sort index must match the declared columns.");
        var rtl = Direction == LayoutDirection.Rtl;
        _left = FixedColumns.Union(rtl ? EndColumns : StartColumns).ToArray();
        _right = RightFixedColumns.Union(rtl ? StartColumns : EndColumns).ToArray();
        Region(RootNode, t, 0);
        UpdateText(_caption, Caption);
        TextStyle(_caption, t.MutedForeground, 13);
        if (!_footer.IsNone) Style(_footer, s => s.FlexRow().Gap(8).Padding(8).Background(t.Muted));
        Style(_table, s =>
        {
            s.FlexColumn().Border(1, t.Border).BorderRadius(t.ControlRadius).Color(t.Foreground);
        });
        LayoutStyleTable.Edit(Arena, _table).MaxHeight = MaxHeight > 0 ? LayoutLength.Px(MaxHeight) : LayoutLength.Auto;
        Scroll(_table, true);
        Style(_header, s =>
        {
            s.FlexRow().Background(t.Card).BorderColor(t.Border);
            s.Declaration.Border = new EdgeInsets(0, 0, 1, 0);
        });
        if (_headingArea != _table) Style(_headingArea, s => s.FlexColumn().Background(t.Card));
        foreach (var (row, cell, start, span) in _groupCells)
        {
            if (start == 0) Style(row, s => s.FlexRow().Background(t.Muted));
            ColumnStyle(cell, start, span, t, true);
        }
        if (StickyHeader)
        {
            ref var header = ref LayoutStyleTable.Edit(Arena, _headingArea == _table ? _header : _headingArea);
            header.Position = PositionType.Sticky;
            header.InsetTop = LayoutLength.Px(0);
            header.SetZIndex(2);
        }
        for (var i = 0; i < Columns.Length; i++)
        {
            var node = _headers[i];
            UpdateText(_headings[i], Columns[i]);
            if (_sortIcons[i] is { } icon)
            {
                Show(icon.RootNode, i == SortIndex);
                icon.Icon = Descending ? LucideArrowDown.Data : LucideArrowUp.Data;
            }
            if (Sortable.Contains(i)) SetControlState(node, SemanticsRole.Button, Columns[i], value: i != SortIndex ? null :
                Descending ? Local("降序", "Descending") : Local("升序", "Ascending"));
            ColumnStyle(node, i, 1, t, true);
        }
        if (_last == null || _query != Query || _sort != SortIndex || Descending != _descending || !_last.SequenceEqual(Cells))
        {
            _query = Query; _sort = SortIndex; _descending = Descending;
            _last = Cells.ToArray();
            Filter();
            _body.Update(++_revision, BuildRows);
        }
        Region(_body.Parent, t, 0);
        UpdateText(_empty, Empty ?? Local("没有记录", "No records"));
        TextStyle(_empty, t.MutedForeground, 14);
        Show(_empty, VisibleRows.Length == 0);
        for (var r = 0; r < _rows.Count; r++)
        {
            var (row, cells) = _rows[r];
            if (RowClicked != null) SetControlState(row, SemanticsRole.Button, cells[0].IsNone ? "" : Arena.GetText(cells[0]) ?? "");
            Style(row, s =>
            {
                s.FlexRow().Height(r == _rows.Count - 1 ? 36 : 37).BorderColor(t.Border);
                s.Declaration.AlignItems = 1;
                if (r != _rows.Count - 1) s.Declaration.Border = new EdgeInsets(0, 0, 1, 0);
                if (Hovered(row)) s.Background(t.Muted);
                if (RowClicked != null) FocusRing(s, t, row);
            });
            for (var col = 0; col < cells.Length; col++)
            {
                if (cells[col].IsNone) continue;
                var span = _spans[cells[col]];
                ColumnStyle(cells[col], col, span.Columns, t, false, span.Rows);
            }
        }
    }
}

public sealed class DataTable : Table
{
    public string? SearchPlaceholder { get; set; }
    public Action<string>? QueryChanged { get; set; }
    private Input _filter = null!;
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        _filter = ctx.MountChild(new Input
        {
            Id = Key("search"), Value = Query, Clearable = true,
            ValueChanged = value => { Query = value; OnParametersUpdated(); QueryChanged?.Invoke(value); }
        }, root, ref d);
        base.Compose(ref ctx, root, ref d);
    }
    protected override void Update(ShadTheme t)
    {
        base.Update(t);
        Region(RootNode, t, 8);
        _filter.Theme = t;
        _filter.Placeholder = SearchPlaceholder ?? Local("筛选记录…", "Filter rows…");
        _filter.Value = Query;
        _filter.OnParametersUpdated();
    }
}
