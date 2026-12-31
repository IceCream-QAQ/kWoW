package shadcn

import System.Math
import WowUI.Controls.OverlayKind
import WowUI.Controls.OverlayPositioner
import WowUI.Core.*
import WowUI.Layout.LayoutLength
import WowUI.Layout.LayoutStyleTable
import WowUI.Layout.OverflowMode
import WowUI.Layout.PositionType
import WowUI.Lucide.Icons.*
import WowUI.Rendering.Abstractions.ImageFit
import WowUI.Rendering.Abstractions.NodeImageBinding
import WowUI.Style.ColorRgba
import WowUI.Style.CssLength
import WowUI.Style.CssTextAlign
import WowUI.Style.Optional
import kotlin.clr.ClrRef
import kotlin.clr.byref

class Tour : Popup() {
    protected override val ShowBackdrop: Boolean
        get() = true

    protected override val BackdropAlpha: UByte
        get() = 0u

    var OnFinish: System.Action? = null
    var Targets: Array<String> = emptyArray()
    var Steps: Array<String> = emptyArray()
    var Step: Int = 0
    var StepChanged: System.Action1<Int>? = null
    var Titles: Array<String> = emptyArray()
    var Sides: Array<Side> = emptyArray()
    protected override val Anchor: NodeId
        get() {
            val window = Window ?: return RootNode
            if (Step >= Targets.size) return RootNode
            fun find(parent: NodeId): NodeId {
                if (HostArena.GetDebugName(parent) == Targets[Step]) return parent
                var child = HostArena.GetTopology(parent).FirstChild
                while (!child.IsNone) {
                    val match = find(child)
                    if (!match.IsNone) return match
                    child = HostArena.GetTopology(child).NextSibling
                }
                return NodeId.None
            }
            val target = find(window.Root)
            return if (target.IsNone) RootNode else target
        }

    private lateinit var _titleContent: ConditionalSlot
    private lateinit var _stepContent: ConditionalSlot
    private var _heading = NodeId.None
    private var _instructions = NodeId.None
    private var _prev = NodeId.None
    private var _next = NodeId.None
    private var _progress = NodeId.None
    private val _shades = Array(4) { NodeId.None }
    private var _backdrop = NodeId.None
    private var _targetBox = LayoutRect(0f, 0f, 0f, 0f)
    private var _viewport = LayoutRect(0f, 0f, 0f, 0f)
    private var _displayed = -1

    private fun advance(next: Int) {
        if (next >= Steps.size) {
            Close()
            OnFinish?.invoke()
            return
        }
        if (next < 0) return
        Step = next
        OnParametersUpdated()
        StepChanged?.invoke(next)
    }

    protected override fun BuildPanel(ctx: ClrRef<ComponentMountContext>, panel: NodeId, d: ClrRef<DisposableBag>) {
        _displayed = Step
        _heading = CreateChild(ctx, panel, PartId("heading"))
        _titleContent = NewBranch(_heading, d)
        _instructions = CreateChild(ctx, panel, PartId("step"))
        _stepContent = NewBranch(_instructions, d)
        val bar = CreateChild(ctx, panel, PartId("bar"))
        StyleNode(bar) { s -> s.FlexRow().AlignCenter().Gap(8f) }
        _progress = ctx.value.CreateText(bar, "", PartId("progress"))
        _prev = CreateAction(ctx, bar, "previous", "", { if (Step == 0) Close() else advance(Step - 1) })
        _next = CreateAction(ctx, bar, "next", "") { advance(Step + 1) }
    }

    protected override fun Update(theme: ShadTheme) {
        if (Step.toUInt() >= Steps.size.toUInt()) throw System.ArgumentOutOfRangeException("Step")
        if (Step < Sides.size) Side = Sides[Step]
        super.Update(theme)
        if ((Entry != null && Entry!!.IsOpen == true)) highlight()
    }

    protected override fun OnMounted() {
        super.OnMounted()
        WatchAnimationFrames({ _ -> highlight() }) {
            val entry = Entry
            entry != null &&
                entry.IsOpen &&
                (Viewport != _viewport ||
                    HostArena.IsAlive(entry.AnchorNode) &&
                        OverlayPositioner.ComputeNodeViewportRect(HostArena, entry.AnchorNode) != _targetBox)
        }
    }

    private fun highlight() {
        val entry = Entry
        if (!((entry != null && entry.IsOpen == true)) || entry.BackdropNode.IsNone) return
        val anchor = entry.AnchorNode
        val box =
            if (HostArena.IsAlive(anchor)) OverlayPositioner.ComputeNodeViewportRect(HostArena, anchor)
            else LayoutRect(0f, 0f, 0f, 0f)
        val view = Viewport
        if (entry.BackdropNode != _backdrop) {
            // Keep the portal's hit testing and lifetime, but leave its target visible.
            _backdrop = entry.BackdropNode
            for (i in 0 until _shades.size) {
                _shades[i] = HostArena.CreateNode(ElementTag.Div, PartId("shade-${i}"))
                val node = _shades[i]
                HostArena.AppendChild(_backdrop, node)
                HostArena.SetBoundaries(node, NodeBoundaryFlags.IgnoreHitTest)
                Interop.Position(HostArena, node, PositionType.Absolute)
                StyleNode(node) { s -> s.Background(ColorRgba(0u, 0u, 0u, 115u)) }
            }
        } else if (_viewport == view && _targetBox == box) return
        _targetBox = box
        _viewport = view
        val left = Math.Clamp(box.X - 4f, 0f, view.Width)
        val right = Math.Clamp(box.X + box.Width + 4f, left, view.Width)
        val top = Math.Clamp(box.Y - 4f, 0f, view.Height)
        val bottom = Math.Clamp(box.Y + box.Height + 4f, top, view.Height)
        shade(0, 0f, 0f, view.Width, top)
        shade(1, 0f, bottom, view.Width, view.Height - bottom)
        shade(2, 0f, top, left, bottom - top)
        shade(3, right, top, view.Width - right, bottom - top)
    }

    private fun shade(index: Int, x: Float, y: Float, width: Float, height: Float) {
        val node = _shades[index]
        var layout by byref(LayoutStyleTable.Edit(HostArena, node))
        layout.InsetLeft = LayoutLength.Px(x)
        layout.InsetTop = LayoutLength.Px(y)
        layout.Width = LayoutLength.Px(width)
        layout.Height = LayoutLength.Px(height)
        HostArena.MarkDirty(node, DirtyFlags.Layout or DirtyFlags.Paint)
    }

    protected override fun DrawPanel(t: ShadTheme) {
        super.DrawPanel(t)
        val title = GetSlot("title-${Step}") ?: GetSlot("title")
        val description = GetSlot("description-${Step}") ?: (GetSlot("description") ?: DefaultSlot)
        _titleContent.Update(Step, title)
        _stepContent.Update(Step, description)
        HostArena.SetText(
            _heading,
            if (title != null) null
            else if (Step < Titles.size && Titles[Step].length > 0) Titles[Step]
            else local("第 ${Step + 1} 步", "Step ${Step + 1}"),
        )
        textStyle(_heading, t.Foreground, 14f, 600)
        HostArena.SetText(_instructions, if (description == null) Steps[Step] else null)
        textStyle(_instructions, t.MutedForeground, 14f)
        HostArena.SetText(_progress, "${Step + 1} / ${Steps.size}")
        StyleNode(_progress) { s -> s.FlexGrow(1f).FontSize(12f).Color(t.MutedForeground) }
        HostArena.SetText(_prev, if (Step == 0) local("关闭", "Close") else local("上一步", "Back"))
        HostArena.SetText(_next, if (Step == Steps.size - 1) local("完成", "Done") else local("下一步", "Next"))
        actionStyle(_prev, false, true)
        actionStyle(_next, true)
        if (Entry != null && _displayed != Step) {
            _displayed = Step
            Entry!!.AnchorNode = Anchor
            Window?.Overlays?.RepositionToAnchor(Entry!!, Viewport, Placement)
        }
    }

    private fun initializeDefaults() {
        Width = 288f
        Height = 108f
        Offset = 10f
    }

    init {
        initializeDefaults()
    }
}

class ImageViewer : Popup() {
    var Images: Array<String> = emptyArray()
    var ImageKeys: Array<String> = emptyArray()
    var AltTexts: Array<String> = emptyArray()
    var Index: Int = 0
    var IndexChanged: System.Action1<Int>? = null
    var ImagesChanged: System.Action1<Array<String>>? = null
    var Removed: System.Action2<String, Int>? = null
    var Editable: Boolean = false
    var IsLoaded: Boolean = false
        internal set

    var LoadFailed: Boolean = false
        internal set

    var Fit: ImageFit = ImageFit.None
    protected override val ShowTrigger: Boolean
        get() = HasSlot("thumbnail") || super.ShowTrigger

    var ThumbnailButtons: Boolean = false
    protected override val ClickOpens: Boolean
        get() = !ThumbnailButtons

    var Zoom: Float = 1f
        internal set

    var Rotation: Int = 0
        internal set

    protected override val Kind: OverlayKind
        get() = OverlayKind.Modal

    private var _caption = NodeId.None
    private var _remove = NodeId.None
    private var _loading = NodeId.None
    private var _x = 0f
    private var _y = 0f
    private var _image = NodeId.None
    private var _buttons: Array<NodeId> = emptyArray()
    private var _src: String? = null

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        if (!HasSlot("trigger") && HasSlot("thumbnail")) SetSlot("trigger", GetSlot("thumbnail"))
        super.Compose(ctx, root, d)
    }

    fun OpenAt(index: Int) {
        if (Disabled || index.toUInt() >= Images.size.toUInt()) return
        val changed = Index != index
        Index = index
        Reset()
        SetOpen(true)
        if (changed) IndexChanged?.invoke(index)
    }

    fun RemoveCurrent() {
        if (!Editable || Index.toUInt() >= Images.size.toUInt()) return
        val index = Index
        val item = Images[index]
        Images = Images.filterIndexed { i, _ -> i != index }.toTypedArray()
        AltTexts = AltTexts.filterIndexed { i, _ -> i != index }.toTypedArray()
        ImageKeys = ImageKeys.filterIndexed { i, _ -> i != index }.toTypedArray()
        Index = Math.Min(Index, Math.Max(0, Images.size - 1))
        if (Images.size == 0) {
            Close()
            OnParametersUpdated()
        } else Reset()
        Removed?.invoke(item, index)
        ImagesChanged?.invoke(Images)
        if (Index != index) IndexChanged?.invoke(Index)
    }

    private fun move(delta: Int) {
        Index = (Index + delta + Images.size) % Images.size
        Reset()
        IndexChanged?.invoke(Index)
    }

    fun Reset() {
        Zoom = 1f
        Rotation = 0
        _y = 0f
        _x = _y
        OnParametersUpdated()
    }

    protected override fun BuildPanel(ctx: ClrRef<ComponentMountContext>, panel: NodeId, d: ClrRef<DisposableBag>) {
        val heading = ctx.value.CreateText(panel, local("图片查看器", "Image viewer"), PartId("heading"))
        StyleNode(heading) { s ->
            s.FlexRow().AlignCenter().JustifyCenter().FontSize(16f).FontWeight(600)
            s.Declaration.TextAlign = Optional<CssTextAlign>(true, CssTextAlign.Center)
        }
        val frame = CreateChild(ctx, panel, PartId("frame"))
        StyleNode(frame) { s -> s.FlexColumn().FlexGrow(1f).Height(0f).Background(CurrentTheme.Muted) }
        Interop.Overflow(HostArena, frame, OverflowMode.Hidden, OverflowMode.Hidden)
        _image = CreateChild(ctx, frame, PartId("image"), ElementTag.Image)
        val image = _image
        _loading = ctx.value.CreateText(frame, "", PartId("loading"))
        val arena = HostArena
        _src = null
        Interop.Own(d, ActionDisposable({ NodeImageBinding.Unbind(arena, image) }))
        var startX = 0f
        var startY = 0f
        HostArena.AddEventListener(
            frame,
            EventKind.PointerDown,
            { e ->
                startX = e.PointerX - _x
                startY = e.PointerY - _y
                HostArena.SetPointerCapture(frame, e.PointerId)
            },
        )
        HostArena.AddEventListener(
            frame,
            EventKind.PointerMove,
            handler@{ e ->
                if (!HostArena.HasPointerCapture(frame, e.PointerId)) return@handler
                _x = e.PointerX - startX
                _y = e.PointerY - startY
                transform()
            },
        )
        HostArena.AddEventListener(
            frame,
            EventKind.PointerUp,
            { e -> HostArena.ReleasePointerCapture(frame, e.PointerId) },
        )
        val bar = CreateChild(ctx, panel, PartId("controls"))
        StyleNode(bar) { s -> s.FlexRow().AlignCenter().JustifyCenter().Gap(6f) }
        _caption = ctx.value.CreateText(bar, "", PartId("caption"))
        _remove = CreateIconAction(ctx, bar, d, "remove", LucideTrash2.Data, { RemoveCurrent() })
        _buttons =
            arrayOf<NodeId>(
                CreateIconAction(ctx, bar, d, "prev", LucideChevronLeft.Data, { move(-1) }),
                CreateIconAction(
                    ctx,
                    bar,
                    d,
                    "zoom-out",
                    LucideZoomOut.Data,
                    {
                        Zoom = Math.Max(0.25f, Zoom / 1.25f)
                        transform()
                    },
                ),
                CreateAction(ctx, bar, "reset", "100%") { Reset() },
                CreateIconAction(
                    ctx,
                    bar,
                    d,
                    "zoom-in",
                    LucideZoomIn.Data,
                    {
                        Zoom = Math.Min(5f, Zoom * 1.25f)
                        transform()
                    },
                ),
                CreateIconAction(
                    ctx,
                    bar,
                    d,
                    "rotate",
                    LucideRotateCw.Data,
                    {
                        Rotation = (Rotation + 90) % 360
                        transform()
                    },
                ),
                CreateIconAction(ctx, bar, d, "next", LucideChevronRight.Data, { move(1) }),
                CreateIconAction(ctx, bar, d, "close", LucideX.Data, { Close() }),
            )
    }

    private fun transform() {
        StyleNode(_image) { s ->
            s.Width(CssLength.Percent(100f)).Height(CssLength.Percent(100f)).Translate(_x, _y)
            s.Declaration.ScaleY = Optional<Float>(true, Zoom)
            s.Declaration.ScaleX = s.Declaration.ScaleY
            s.Declaration.RotationDeg = Optional<Float>(true, Rotation.toFloat())
        }
        HostArena.SetText(_buttons[2], Interop.Format(Zoom * 100f, "0") + "%")
    }

    protected override fun DrawPanel(t: ShadTheme) {
        super.DrawPanel(t)
        if (Index.toUInt() >= Images.size.toUInt()) throw System.ArgumentOutOfRangeException("Index")
        HostArena.SetText(_caption, "${Index + 1} / ${Images.size}")
        val alt = AltTexts.getOrNull(Index)
        Interop.Semantics(
            HostArena,
            _image,
            SemanticsOverride(
                SemanticsRole.Text,
                if (alt.isNullOrEmpty()) local("图片 ${Index + 1}", "Image ${Index + 1}") else alt,
            ),
        )
        textStyle(_caption, t.MutedForeground, 12f)
        for (i in 0 until _buttons.size) {
            val button = _buttons[i]
            ApplyControlState(
                button,
                SemanticsRole.Button,
                when {
                    i == 0 -> local("上一张", "Previous image")
                    i == 1 -> local("缩小", "Zoom out")
                    i == 2 -> local("重置视图", "Reset view")
                    i == 3 -> local("放大", "Zoom in")
                    i == 4 -> local("顺时针旋转", "Rotate clockwise")
                    i == 5 -> local("下一张", "Next image")
                    else -> local("关闭", "Close")
                },
            )
            StyleNode(button) { s ->
                s.FlexRow()
                    .AlignCenter()
                    .JustifyCenter()
                    .Padding(0f, 6f)
                    .Height(28f)
                    .FontSize(13f)
                    .BorderRadius(t.controlRadius)
                    .Background(if (IsNodeHovered(button)) t.Muted else ColorRgba(0u, 0u, 0u, 0u))
                focusRing(s, t, button)
            }
        }
        ShowNode(_buttons[0], Images.size > 1)
        ShowNode(_buttons[5], Images.size > 1)
        ShowNode(_remove, Editable)
        if (Editable) actionStyle(_remove, false, true, false, false, local("移除", "Remove"))
        if (_src != Images[Index]) {
            _src = Images[Index]
            LoadFailed = false
            IsLoaded = LoadFailed
            HostArena.SetText(_loading, local("加载中…", "Loading…"))
            ShowNode(_loading, true)
            ShowNode(_image, false)
            val source = _src
            val image = _image
            fun loaded(success: Boolean) {
                if (RootNode.IsNone || image != _image || source != _src || !HostArena.IsAlive(image)) return
                IsLoaded = success
                LoadFailed = !success
                if (!success) HostArena.SetText(_loading, local("图片加载失败", "Image unavailable"))
                ShowNode(_loading, !success)
                ShowNode(_image, success)
            }
            NodeImageBinding.BindSource(HostArena, _image, _src, Fit, null, { _, _ -> loaded(true) }, { loaded(false) })
        }
        transform()
    }

    private fun initializeDefaults() {
        Modal = true
        Width = 600f
        Height = 340f
    }

    init {
        initializeDefaults()
    }
}
