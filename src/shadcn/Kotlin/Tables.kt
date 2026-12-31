package shadcn

import System.Math
import WowUI.Core.*
import WowUI.Layout.*
import WowUI.Lucide.Icons.LucideArrowDown
import WowUI.Lucide.Icons.LucideArrowUp
import WowUI.Lucide.Icons.LucideIcon
import WowUI.Platform.Abstractions.InputServicesAmbient
import WowUI.Style.CssTextOverflow
import WowUI.Style.CssWhiteSpace
import WowUI.Style.Optional
import kotlin.clr.ClrRef
import kotlin.clr.byref

open class Table : ShadControl() {
    var Columns: Array<String> = emptyArray()
    var Caption: String? = null
    var RowKeys: Array<String> = emptyArray()
    var Widths: IntArray = intArrayOf()
    var MinWidths: IntArray = intArrayOf()
    var Alignments: Array<String> = emptyArray()
    var FixedColumns: IntArray = intArrayOf()
    var RightFixedColumns: IntArray = intArrayOf()
    var StartColumns: IntArray = intArrayOf()
    var EndColumns: IntArray = intArrayOf()

    var OverflowColumns: IntArray = intArrayOf()
    var CellSpan: System.Func3<Int, Int, Int>? = null
    var RowSpan: System.Func3<Int, Int, Int>? = null
    var StickyHeader: Boolean = false
    var MaxHeight: Float = 0f
    var Cells: Array<String> = emptyArray()
    var Sortable: IntArray = intArrayOf()
    var SortIndex: Int = -1
    var Descending: Boolean = false
    var Empty: String? = null
    var Query: String = ""
    var SortChanged: System.Action2<Int, Boolean>? = null
    var RowClicked: System.Action1<Int>? = null
    var VisibleRows: IntArray = intArrayOf()
        internal set

    protected override val Tag: ElementTag
        get() = ElementTag.Div

    private data class Group(val depth: Int, val start: Int, val span: Int, val title: String)

    private data class Heading(val row: NodeId, val cell: NodeId, val start: Int, val span: Int)

    private data class Row(val node: NodeId, val cells: Array<NodeId>)

    private data class SpanSize(val columns: Int, val rows: Int)

    private var _left = intArrayOf()
    private var _right = intArrayOf()
    private val _groups = mutableListOf<Group>()
    private val _groupCells = mutableListOf<Heading>()
    private var _headingArea = NodeId.None
    private var _headers: Array<NodeId> = emptyArray()
    private var _headings: Array<NodeId> = emptyArray()
    private var _sortIcons: Array<LucideIcon?> = emptyArray()
    private var _header = NodeId.None
    private var _empty = NodeId.None
    private var _caption = NodeId.None
    private var _table = NodeId.None
    private var _footer = NodeId.None
    private lateinit var _body: ConditionalSlot
    private val _rows = mutableListOf<Row>()
    private val _spans = mutableMapOf<NodeId, SpanSize>()
    private var _last: Array<String>? = null
    private var _revision = 0
    private var _query = ""
    private var _sort = -1
    private var _descending = false

    fun ClearHeaderGroups() {
        _groups.clear()
    }

    fun AddHeaderGroup(depth: Int, start: Int, span: Int, title: String) {
        if (depth < 0 || start < 0 || span < 1 || start + span > Columns.size)
            throw System.ArgumentOutOfRangeException("span")
        _groups.add(Group(depth, start, span, title))
    }

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        if (Columns.size == 0) throw System.ArgumentException("Declare at least one column.")
        _last = null
        _caption = MountPart(ctx, root, d, "caption", Caption, PartId("caption"))
        _table = CreateChild(ctx, root, PartId("table"), ElementTag.ScrollView)
        _groupCells.clear()
        _headingArea = if (_groups.isNotEmpty()) CreateChild(ctx, _table, PartId("heading-area")) else _table
        for (depth in _groups.map { it.depth }.distinct().sorted()) {
            val band = CreateChild(ctx, _headingArea, PartId("header-level-${depth}"))
            var index = 0
            while (index < Columns.size) {
                val group = _groups.firstOrNull { it.depth == depth && it.start == index }
                val span = group?.span ?: 1
                val cell =
                    MountPart(
                        ctx,
                        band,
                        d,
                        "group-${depth}-${index}",
                        group?.title ?: "",
                        PartId("group-${depth}-${index}"),
                    )
                _groupCells.add(Heading(band, cell, index, span))
                index += span
            }
        }
        _header = CreateChild(ctx, _headingArea, PartId("headers"))
        _headers = Array<NodeId>(Columns.size) { NodeId.None }
        _headings = Array<NodeId>(Columns.size) { NodeId.None }
        _sortIcons = Array<LucideIcon?>(Columns.size) { null }
        for (i in 0 until Columns.size) {
            val col = i
            _headers[i] =
                if (Sortable.contains(i)) CreateAction(ctx, _header, "sort-${i}", "") { Sort(col) }
                else CreateChild(ctx, _header, PartId("header-${i}"))
            if (!MountSlot("header-${i}", ctx, _headers[i], d)) {
                _headings[i] = ctx.value.CreateText(_headers[i], Columns[i], PartId("heading-${i}"))
                if (Sortable.contains(i) || i == SortIndex)
                    _sortIcons[i] = MountPartIcon(ctx, _headers[i], d, "sort-icon-${i}", LucideArrowUp.Data, 14f)
            }
        }
        _body = NewBranch(CreateChild(ctx, _table, PartId("rows")), d)
        _empty = MountPart(ctx, _table, d, "empty", "", PartId("empty"))
        MountSlot(ctx, _table, d)
        _footer = MountPart(ctx, _table, d, "footer", null, PartId("footer"))
    }

    fun Sort(column: Int) {
        if (Disabled || !Sortable.contains(column)) return
        Descending = SortIndex == column && !Descending
        SortIndex = column
        OnParametersUpdated()
        SortChanged?.invoke(column, Descending)
    }

    private fun filter() {
        val count = Cells.size / Columns.size
        if (RowKeys.size != 0 && (RowKeys.size != count || RowKeys.distinct().count() != count))
            throw System.ArgumentException("Row keys must be unique and match the data length.")
        var rows = (0 until count).toList()
        if (Query.length > 0)
            rows =
                rows.filter { row ->
                    (0 until Columns.size).any { c -> Cells[row * Columns.size + c].contains(Query, ignoreCase = true) }
                }
        if (SortIndex >= 0) {
            fun cell(row: Int): String = Cells[row * Columns.size + SortIndex]
            val numeric = rows.all { Interop.IsNumber(cell(it)) }
            rows =
                rows.sortedWith(
                    Comparator { a, b ->
                        val order =
                            if (numeric) Interop.CompareNumbers(cell(a), cell(b))
                            else System.StringComparer.OrdinalIgnoreCase.Compare(cell(a), cell(b))
                        if (Descending) -order else order
                    }
                )
        }
        VisibleRows = rows.toIntArray()
    }

    private fun buildRows(
        ctx: ClrRef<ComponentMountContext>,
        parent: NodeId,
        before: NodeId,
        d: ClrRef<DisposableBag>,
    ) {
        _rows.clear()
        _spans.clear()
        val occupiedUntil = IntArray(Columns.size)
        for (r in 0 until VisibleRows.size) {
            val index = VisibleRows[r]
            val keyName = if (RowKeys.size == 0) index.toString() else RowKeys[index]
            val row =
                if (RowClicked == null) CreateChild(ctx, parent, PartId("row-${keyName}"))
                else CreateAction(ctx, parent, "row-${keyName}", "") { RowClicked?.invoke(index) }
            val cells = Array<NodeId>(Columns.size) { NodeId.None }
            var col = -1
            while (++col < Columns.size) {
                val key = "cell-${index}-${col}"
                if (occupiedUntil[col] > r) {
                    // Keep the column's width while the cell from an earlier row covers it.
                    cells[col] = CreateChild(ctx, row, PartId("covered-${index}-${col}"))
                    _spans[cells[col]] = SpanSize(1, 0)
                    continue
                }
                val span = Span(index, col)
                val rows = Math.Clamp(RowSpan?.invoke(index, col) ?: 1, 0, VisibleRows.size - r)
                if (span == 0 || rows == 0) continue
                for (k in col until col + span) {
                    if (occupiedUntil[k] > r) throw System.ArgumentException("Cell spans overlap.")
                    occupiedUntil[k] = r + rows
                }
                val text = Cells[index * Columns.size + col]
                cells[col] = MountPart(ctx, row, d, key, text, PartId(key))
                _spans[cells[col]] = SpanSize(span, rows)
                if (OverflowColumns.contains(col)) {
                    val cell = cells[col]
                    val popup =
                        shadcn.Tooltip().also {
                            it.Trigger = ""
                            it.Content = text
                            it.Width = 260f
                            it.Height = 72f
                        }
                    popup.AnchorNode = cell
                    popup.DefaultSlot = GetSlot("overflow-${index}-${col}")
                    ctx.value.MountChild(popup, cell, d)
                    HostArena.AddEventListener(
                        cell,
                        EventKind.PointerEnter,
                        { e ->
                            val measure = InputServicesAmbient.TryGetTextMeasurer(HostArena)
                            val needed =
                                measure?.let {
                                    Interop.Measure(it, TextMeasureRequest(text, CurrentTheme.metrics.text)).Width
                                } ?: text.length * CurrentTheme.metrics.text
                            if (Window != null && needed > HostArena.GetBoxModel(cell).ContentBox.Width)
                                popup.SetOpen(true)
                        },
                    )
                    HostArena.AddEventListener(cell, EventKind.PointerLeave, { e -> popup.Close() })
                }
                col += span - 1
            }
            _rows.add(Row(row, cells))
        }
    }

    private fun columnStyle(node: NodeId, index: Int, span: Int, t: ShadTheme, header: Boolean, rowSpan: Int = 1) {
        var width = 0f
        var grow = 0
        for (c in index until index + span) {
            val w = (Widths.getOrNull(c) ?: 0)
            if (w <= 0) grow++
            width += Math.Max(w, (MinWidths.getOrNull(c) ?: 0))
        }
        StyleNode(node) { s ->
            s.FlexRow()
                .AlignCenter()
                .Width(width)
                .FlexGrow(grow.toFloat())
                .Padding(0f, 8f)
                .Height(if (header) 39f else (36 + 37 * Math.Max(0, rowSpan - 1)).toFloat())
                .FontSize(t.metrics.text)
                .FontWeight(if (header) 500 else 400)
            if (header) s.Gap(4f)
            val align = Alignments.getOrNull(index)
            s.Declaration.JustifyContent =
                Optional<UByte>(true, ((if (align == "right") 2 else if (align == "center") 1 else 0)).toUByte())
            if (rowSpan > 1 || (_left.contains(index) || _right.contains(index)) && rowSpan != 0) s.Background(t.Card)
            if (OverflowColumns.contains(index)) {
                s.Declaration.WhiteSpace = Optional<CssWhiteSpace>(true, CssWhiteSpace.NoWrap)
                s.Declaration.TextOverflow = Optional<CssTextOverflow>(true, CssTextOverflow.Ellipsis)
            }
            if (header) focusRing(s, t, node)
        }
        if (rowSpan > 1) {
            var ext by byref(LayoutStyleTable.Edit(HostArena, node))
            ext.Position = PositionType.Relative
            ext.SetZIndex(1)
        }
        if ((_left.contains(index) || _right.contains(index)) && rowSpan != 0) {
            var ext by byref(LayoutStyleTable.Edit(HostArena, node))
            ext.Position = PositionType.Sticky
            fun extent(c: Int): Int = Math.Max((Widths.getOrNull(c) ?: 0), (MinWidths.getOrNull(c) ?: 0))
            if (_right.contains(index))
                ext.InsetRight =
                    LayoutLength.Px((_right.filter { c -> c >= index + span }.map { p0 -> extent(p0) }.sum()).toFloat())
            else
                ext.InsetLeft =
                    LayoutLength.Px((_left.filter { c -> c < index }.map { p0 -> extent(p0) }.sum()).toFloat())
            ext.SetZIndex(1)
        }
    }

    protected override fun Update(theme: ShadTheme) {
        if (Columns.size != _headers.size || Cells.size % Columns.size != 0 || SortIndex >= Columns.size)
            throw System.ArgumentException("Row width and sort index must match the declared columns.")
        val rtl = Direction == LayoutDirection.Rtl
        _left = (FixedColumns + if (rtl) EndColumns else StartColumns).distinct().toIntArray()
        _right = (RightFixedColumns + if (rtl) StartColumns else EndColumns).distinct().toIntArray()
        region(RootNode, theme, 0f)
        SetPartText(_caption, Caption)
        textStyle(_caption, theme.MutedForeground, 13f)
        if (!_footer.IsNone) StyleNode(_footer) { s -> s.FlexRow().Gap(8f).Padding(8f).Background(theme.Muted) }
        StyleNode(_table) { s ->
            s.FlexColumn().Border(1f, theme.Border).BorderRadius(theme.controlRadius).Color(theme.Foreground)
        }
        Interop.MaxHeight(HostArena, _table, if (MaxHeight > 0f) LayoutLength.Px(MaxHeight) else LayoutLength.Auto)
        MakeScrollable(_table, true)
        StyleNode(_header) { s ->
            s.FlexRow().Background(theme.Card).BorderColor(theme.Border)
            s.Declaration.Border = Optional<EdgeInsets>(true, EdgeInsets(0f, 0f, 1f, 0f))
        }
        if (_headingArea != _table) StyleNode(_headingArea) { s -> s.FlexColumn().Background(theme.Card) }
        for (part in _groupCells) {
            val row = part.row
            val cell = part.cell
            val start = part.start
            val span = part.span
            if (start == 0) StyleNode(row) { s -> s.FlexRow().Background(theme.Muted) }
            columnStyle(cell, start, span, theme, true)
        }
        if (StickyHeader) {
            var header by byref(LayoutStyleTable.Edit(HostArena, if (_headingArea == _table) _header else _headingArea))
            header.Position = PositionType.Sticky
            header.InsetTop = LayoutLength.Px(0f)
            header.SetZIndex(2)
        }
        for (i in 0 until Columns.size) {
            val node = _headers[i]
            SetPartText(_headings[i], Columns[i])
            val icon = _sortIcons[i]
            if (icon != null) {
                ShowNode(icon.RootNode, i == SortIndex)
                icon.Icon = if (Descending) LucideArrowDown.Data else LucideArrowUp.Data
            }
            if (Sortable.contains(i))
                ApplyControlState(
                    node,
                    SemanticsRole.Button,
                    Columns[i],
                    null,
                    if (i != SortIndex) null
                    else if (Descending) local("降序", "Descending") else local("升序", "Ascending"),
                )
            columnStyle(node, i, 1, theme, true)
        }
        if (
            _last == null ||
                _query != Query ||
                _sort != SortIndex ||
                Descending != _descending ||
                !_last.contentEquals(Cells)
        ) {
            _query = Query
            _sort = SortIndex
            _descending = Descending
            _last = Cells.copyOf()
            filter()
            _body.Update(++_revision, WowSlot { p0, p1, p2, p3 -> buildRows(p0, p1, p2, p3) })
        }
        region(_body.Parent, theme, 0f)
        SetPartText(_empty, Empty ?: local("没有记录", "No records"))
        textStyle(_empty, theme.MutedForeground, 14f)
        ShowNode(_empty, VisibleRows.size == 0)
        for (r in 0 until _rows.size) {
            val parts = _rows[r]
            val row = parts.node
            val cells = parts.cells
            if (RowClicked != null)
                ApplyControlState(
                    row,
                    SemanticsRole.Button,
                    if (cells[0].IsNone) "" else HostArena.GetText(cells[0]) ?: "",
                )
            StyleNode(row) { s ->
                s.FlexRow().Height(if (r == _rows.size - 1) 36f else 37f).BorderColor(theme.Border)
                s.Declaration.AlignItems = Optional<UByte>(true, 1u)
                if (r != _rows.size - 1) s.Declaration.Border = Optional<EdgeInsets>(true, EdgeInsets(0f, 0f, 1f, 0f))
                if (IsNodeHovered(row)) s.Background(theme.Muted)
                if (RowClicked != null) focusRing(s, theme, row)
            }
            for (col in 0 until cells.size) {
                if (cells[col].IsNone) continue
                val span = _spans.getValue(cells[col])
                columnStyle(cells[col], col, span.columns, theme, false, span.rows)
            }
        }
    }

    internal fun Span(row: Int, col: Int): Int = Math.Clamp(CellSpan?.invoke(row, col) ?: 1, 0, Columns.size - col)
}

class DataTable : Table() {
    var SearchPlaceholder: String? = null
    var QueryChanged: System.Action1<String>? = null

    private lateinit var _filter: shadcn.Input

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        _filter =
            ctx.value.MountChild(
                shadcn.Input().also {
                    it.Id = PartId("search")
                    it.Value = Query
                    it.Clearable = true
                    it.ValueChanged = { value ->
                        Query = value
                        OnParametersUpdated()
                        QueryChanged?.invoke(value)
                    }
                },
                root,
                d,
            )
        super.Compose(ctx, root, d)
    }

    protected override fun Update(theme: ShadTheme) {
        super.Update(theme)
        region(RootNode, theme, 8f)
        _filter.Theme = theme
        _filter.Placeholder = SearchPlaceholder ?: local("筛选记录…", "Filter rows…")
        _filter.Value = Query
        _filter.OnParametersUpdated()
    }
}
