using WowUI.Core;

namespace shadcn;

/// <summary>Row-major cell text. Row events retain source indices through filtering and sorting.</summary>
public partial class Table : ShadControl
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
    public void ClearHeaderGroups() =>
        logic.clearHeaderGroups(this);
    public void AddHeaderGroup(int depth, int start, int span, string title) =>
        logic.addHeaderGroup(this, depth, start, span, title);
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
    public int[] VisibleRows { get; internal set; } = [];

    protected override ElementTag Tag => logic.tag(this);

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);
    public void Sort(int column) =>
        logic.sort(this, column);

    internal int Span(int row, int col) => logic.span(this, row, col);

    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
}

public sealed partial class DataTable : Table
{
    internal void BaseDataTableCompose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        base.Compose(ref ctx, root, ref d);
    internal void BaseDataTableUpdate(ShadTheme t) => base.Update(t);

    public string? SearchPlaceholder { get; set; }
    public Action<string>? QueryChanged { get; set; }

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);
    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
}
