package shadcn.impl

import System.Math
import WowUI.Controls.InlineStyleBuilder
import WowUI.Core.*
import WowUI.Lucide.Icons.LucideIcon
import WowUI.Lucide.Icons.LucideLoaderCircle
import WowUI.Platform.Abstractions.InputServicesAmbient
import WowUI.Rendering.Abstractions.ImageFit
import WowUI.Rendering.Abstractions.NodeImageBinding
import WowUI.Style.ColorRgba
import WowUI.Style.CssWhiteSpace
import WowUI.Style.Optional
import kotlin.clr.ClrRef
import shadcn.*

fun Typography.typographyUpdate(t: ShadTheme) {
    if (!HasSlot()) HostArena.SetText(RootNode, Text)
    val (size, weight) =
        when {
            Variant == shadcn.TypographyVariant.H1 -> Pair(36, 800)
            Variant == shadcn.TypographyVariant.H2 -> Pair(30, 600)
            Variant == shadcn.TypographyVariant.H3 -> Pair(24, 600)
            Variant == shadcn.TypographyVariant.H4 -> Pair(20, 600)
            Variant == shadcn.TypographyVariant.Lead -> Pair(20, 400)
            Variant == shadcn.TypographyVariant.Large -> Pair(18, 600)
            Variant == shadcn.TypographyVariant.Small -> Pair(13, 500)
            Variant == shadcn.TypographyVariant.Code -> Pair(13, 600)
            else -> Pair(14, 400)
        }
    StyleNode(
        RootNode,
        handler@{ s ->
            s.FontWeight(weight)
                .FontSize(size.toFloat())
                .LineHeight(1.45f)
                .Color(
                    if ((Variant == shadcn.TypographyVariant.Muted || Variant == shadcn.TypographyVariant.Lead))
                        t.MutedForeground
                    else t.Foreground
                )
            if (Token != null) {
                s.FontFamily("Menlo, Consolas, monospace").FontSize(t.metrics.text)
                Token!!.Apply(s, t.IsDark)
                return@handler
            }
            if (Variant == shadcn.TypographyVariant.Code)
                s.FontFamily("Menlo, Consolas, monospace").Padding(3f, 6f).BorderRadius(4f).Background(t.Muted)
            if (Variant == shadcn.TypographyVariant.Blockquote) {
                s.Padding(4f, 12f).BorderColor(t.Border)
                s.Declaration.Border = Optional<EdgeInsets>(true, EdgeInsets(0f, 0f, 0f, 3f))
            }
        },
    )
}

fun Typography.typographyTag(): ElementTag = if (HasSlot()) ElementTag.Div else ElementTag.Text

class AvatarState {
    fun Avatar.sourceFor(scale: Float): String? {
        val fallback = Src
        val set = SrcSet?.takeIf { it.isNotBlank() } ?: return fallback
        val candidates = mutableListOf<Pair<Float, String>>()
        var widths = false
        for (part in set.split(',')) {
            val fields = part.trim().split(' ').filter { it.isNotEmpty() }
            if (fields.isEmpty()) continue
            val descriptor = if (fields.size == 1) "1x" else fields.last()
            val unit = descriptor.last()
            if (unit != 'x' && unit != 'w') continue
            var density = descriptor.dropLast(1).toFloatOrNull() ?: continue
            if (!density.isFinite() || density <= 0f) continue
            if (unit == 'w') {
                density /= maxOf(1f, DisplayWidth)
                widths = true
            }
            candidates.add(density to fields.first())
        }
        if (!widths && fallback != null && candidates.none { it.first == 1f }) candidates.add(1f to fallback)
        val sorted = candidates.sortedBy { it.first }
        return sorted.firstOrNull { it.first >= scale }?.second ?: sorted.lastOrNull()?.second ?: fallback
    }

    private var _lastScale = 0f
    private var _lastWidth = 0f
    private var _remaining = 0.0
    private var _fallback = NodeId.None
    private var _image = NodeId.None
    private var _source: String? = null
    private var _fit = ImageFit.Cover

    fun Avatar.compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        _fallback = MountPart(ctx, root, d, "fallback", Fallback, PartId("fallback"), true)
        _image = CreateChild(ctx, root, ImageAttributes.Id ?: PartId("image"), ElementTag.Image)
        ImageAttributes.Attach(HostArena, _image, d)
        _source = null
        ShowNode(_image, false)
    }

    fun Avatar.onMounted() {
        BaseAvatarOnMounted()
        WatchAnimationFrames({ ms ->
            _remaining -= ms
            if (_remaining <= 0.0) ShowNode(_fallback, true)
        }) {
            _remaining > 0.0
        }
        WatchAnimationFrames({ _ -> OnParametersUpdated() }) {
            !SrcSet.isNullOrBlank() && (_lastScale != Window?.ScaleFactor || Math.Abs(DisplayWidth - _lastWidth) > 0.1f)
        }
    }

    private fun Avatar.loaded(loaded: Boolean) {
        if (RootNode.IsNone) return
        _remaining = 0.0
        ShowNode(_fallback, !loaded)
        ShowNode(_image, loaded)
        if (loaded) LoadedImage?.invoke() else ImageError?.invoke()
        LoadingStatusChange?.invoke(if (loaded) "loaded" else "error")
    }

    fun Avatar.update(t: ShadTheme) {
        StyleNode(RootNode) { s ->
            s.Width(Size)
                .Height(Size)
                .AlignCenter()
                .JustifyCenter()
                .Background(t.Muted)
                .Color(t.Foreground)
                .BorderRadius(Size / 2f)
                .FontSize(Size * 0.39f)
                .FontWeight(500)
        }
        StyleNode(_image) { s ->
            s.Width(Size).Height(Size).BorderRadius(Size / 2f)
            ImageStyle?.invoke(s)
            ImageAttributes.Customize(s)
        }
        SetPartText(_fallback, Fallback)
        Interop.Semantics(HostArena, RootNode, SemanticsOverride(SemanticsRole.Text, Alt ?: Fallback))
        _lastScale = Window?.ScaleFactor ?: 1f
        _lastWidth = DisplayWidth
        var source = SourceFor(_lastScale)
        if (source != null && ResolveSource != null) source = ResolveSource!!.invoke(source)
        if (_source == source && _fit == Fit) return
        _fit = Fit
        _source = source
        _remaining = if (source.isNullOrEmpty()) 0.0 else DelayMs.toDouble()
        ShowNode(_image, false)
        ShowNode(_fallback, _remaining <= 0.0)
        LoadingStatusChange?.invoke(if (source.isNullOrEmpty()) "idle" else "loading")
        NodeImageBinding.BindSource(
            HostArena,
            _image,
            source,
            Fit,
            null,
            { _, _ -> if (source == _source) loaded(true) },
            { if (source == _source) loaded(false) },
        )
    }

    fun Avatar.onUnmounting() {
        NodeImageBinding.Unbind(HostArena, _image)
        BaseAvatarOnUnmounting()
    }

    fun Avatar.displayWidth(): Float =
        if (SourceWidth > 0f) SourceWidth
        else if (RootNode.IsNone) Size else HostArena.GetBoxModel(RootNode).ContentBox.Width.takeIf { it > 0f } ?: Size
}

class SkeletonState {
    private var _time = 0.0

    fun Skeleton.onMounted() {
        BaseSkeletonOnMounted()
        WatchAnimationFrames({ ms ->
            _time += ms
            OnParametersUpdated()
        }) {
            Animate
        }
    }

    fun Skeleton.update(t: ShadTheme) {
        StyleNode(RootNode) { s ->
            s.Height(Height)
                .BorderRadius(if (Circle) Height / 2f else t.controlRadius)
                .Background(t.Muted)
                .Opacity(if (Animate) 0.75f + 0.25f * (Math.Cos(_time / 280.0)).toFloat() else 1f)
            if (Circle) s.Width(Height)
        }
    }
}

class SpinnerState {
    private lateinit var _arc: LucideIcon
    private var _label = NodeId.None

    fun Spinner.compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        _arc = MountPartIcon(ctx, root, d, "loader", LucideLoaderCircle.Data, Size)
        _label = MountPart(ctx, root, d, "text", if (Label.length == 0) null else Label, PartId("label"))
    }

    fun Spinner.update(t: ShadTheme) {
        StyleNode(RootNode) { s -> s.FlexRow().AlignCenter().Gap(7f).Color(t.Foreground).FontSize(14f) }
        SetPartText(_label, Label)
        _arc.Size = Size
        _arc.Spin = !Hidden
        Interop.Semantics(
            HostArena,
            RootNode,
            SemanticsOverride(SemanticsRole.Text, if (Label.length == 0) local("加载中", "Loading") else Label),
        )
    }
}

class CodeBlockState {
    private var _footer = NodeId.None
    private var _actions = NodeId.None
    private var _lines: Array<NodeId>? = null
    private var _header = NodeId.None
    private var _title = NodeId.None
    private var _copy = NodeId.None
    private var _body = NodeId.None
    private var _copied = 0.0

    fun CodeBlock.compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        _header = CreateChild(ctx, root, PartId("header"))
        _title =
            MountPart(ctx, _header, d, if (HasSlot("header")) "header" else "title", Header ?: Title, PartId("title"))
        _actions = MountPart(ctx, _header, d, "actions", Actions, PartId("actions"))
        if (_actions.IsNone && CopyButton)
            _copy =
                CreateAction(
                    ctx,
                    _header,
                    "copy",
                    "",
                    handler@{
                        if (InputServicesAmbient.TryGetClipboard(HostArena)?.SetText(Source) != true) return@handler
                        _copied = 1500.0
                        OnParametersUpdated()
                        OnCopy?.invoke()
                    },
                )
        if (HasSlot()) _body = MountPart(ctx, root, d, "default", null, PartId("code"))
        else if (Lines != null) {
            _body = CreateChild(ctx, root, PartId("code"))
            _lines = Array<NodeId>(Lines!!.size) { NodeId.None }
            for (i in 0 until Lines!!.size) {
                _lines!![i] = MountPart(ctx, _body, d, "line-${i}", Lines!![i], PartId("line-${i}"))
            }
        } else _body = ctx.value.CreateText(root, Code, PartId("code"))
        _footer = MountPart(ctx, root, d, "footer", Footer, PartId("footer"))
    }

    fun CodeBlock.onMounted() {
        BaseCodeBlockOnMounted()
        WatchAnimationFrames({ ms ->
            _copied -= ms
            if (_copied <= 0.0) OnParametersUpdated()
        }) {
            _copied > 0.0
        }
    }

    fun CodeBlock.update(t: ShadTheme) {
        StyleNode(RootNode) { s ->
            s.FlexColumn()
                .Gap(8f)
                .Padding(12f)
                .BorderRadius(t.Radius)
                .Border(1f, if (Destructive) t.Destructive else t.Border)
                .Background(if (Muted) t.Muted else t.Card)
                .Color(t.CardForeground)
        }
        StyleNode(_header) { s -> s.FlexRow().AlignCenter().Gap(8f) }
        SetPartText(_title, Header ?: Title)
        SetPartText(_footer, Footer)
        SetPartText(_actions, Actions)
        ShowNode(
            _header,
            !_copy.IsNone ||
                HasSlot("title") ||
                HasSlot("header") ||
                Title.length > 0 ||
                Header != null ||
                !_actions.IsNone,
        )
        StyleNode(_title) { s -> s.FlexGrow(1f).FontSize(13f).Color(t.MutedForeground) }
        if (!_copy.IsNone) {
            HostArena.SetText(_copy, if (_copied > 0.0) local("已复制", "Copied") else local("复制", "Copy"))
            actionStyle(_copy, false, true)
        }
        fun line(line: String, i: Int): String = if (LineNumbers) "${i + StartLine}    ${line}" else line
        if (_lines != null && Lines != null) {
            for (i in 0 until _lines!!.size) {
                SetPartText(_lines!![i], line(Lines!![i], i))
                if (i < LineVariants.size) {
                    val color =
                        when {
                            LineVariants[i] == "added" -> t.Status(shadcn.Variant.Success).WithAlpha(0.12f)
                            LineVariants[i] == "removed" -> t.Destructive.WithAlpha(0.12f)
                            LineVariants[i] == "highlighted" -> t.Accent
                            else -> ColorRgba(0u, 0u, 0u, 0u)
                        }
                    StyleNode(_lines!![i]) { s -> s.FlexRow().AlignCenter().Background(color) }
                }
            }
        } else SetPartText(_body, Code.split('\n').mapIndexed { i, value -> line(value, i) }.joinToString("\n"))
        StyleNode(_body) { s ->
            s.FlexColumn()
                .FontFamily("Menlo, Consolas, monospace")
                .FontSize(if (Size == shadcn.Size.Sm) 12f else 14f)
                .LineHeight(1.55f)
            s.Declaration.WhiteSpace =
                Optional<CssWhiteSpace>(true, if (Wrap) CssWhiteSpace.PreWrap else CssWhiteSpace.Pre)
        }
        if (!Wrap) MakeScrollable(_body, true)
    }

    fun CodeBlock.source(): String = if (Lines == null) Code else Lines!!.joinToString("\n")

    fun CodeBlock.tag(): ElementTag = ElementTag.Div
}

/** Item is the default SummaryRow layout. Empty and Attachment override its slots and presentation. */
class ItemState {
    private var _imageMedia = false
    private var _source: String? = null
    private var _header = NodeId.None
    private var _content = NodeId.None
    private var _footer = NodeId.None
    private var _media = NodeId.None
    private var _body = NodeId.None
    private var _title = NodeId.None
    private var _description = NodeId.None
    private var _actions = NodeId.None

    fun SummaryRow.compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        _imageMedia = MediaVariant == shadcn.MediaVariant.Image && !HasSlot(MediaSlotCore)
        _source = null
        _media =
            if (_imageMedia) CreateChild(ctx, root, PartId("media"), ElementTag.Image)
            else MountPart(ctx, root, d, MediaSlotCore, Media, PartId("media"))
        _body = CreateChild(ctx, root, PartId("body"))
        _header = MountPart(ctx, _body, d, "header", Header, PartId("header"))
        _title = MountPart(ctx, _body, d, "title", Title, PartId("title"))
        _description = MountPart(ctx, _body, d, "description", Description, PartId("description"))
        _content = MountPart(ctx, _body, d, "content", Content, PartId("content"), true)
        _footer = MountPart(ctx, _body, d, "footer", Footer, PartId("footer"))
        _actions = MountPart(ctx, root, d, ActionSlotCore, Actions, PartId("actions"))
    }

    fun SummaryRow.update(t: ShadTheme) {
        StyleNode(RootNode) { s ->
            if (CenteredCore) s.FlexColumn().JustifyCenter().Padding(24f)
            else (if (Vertical) s.FlexColumn() else s.FlexRow()).Padding(if (Size == shadcn.Size.Sm) 8f else 12f)
            if (Muted) s.Background(t.Muted)
            s.AlignCenter().Gap(12f).Color(t.Foreground).BorderRadius(t.Radius)
            if (Outline) s.Border(1f, t.Border)
        }
        StyleNode(_body) { s ->
            s.FlexColumn().Gap(4f)
            if (CenteredCore) s.AlignCenter() else s.FlexGrow(1f)
        }
        SetPartText(_header, Header)
        SetPartText(_content, Content)
        SetPartText(_footer, Footer)
        if (_imageMedia) {
            val dimension = if (Size == shadcn.Size.Sm) 32 else 44
            StyleNode(_media) { s ->
                s.Width(dimension.toFloat()).Height(dimension.toFloat()).BorderRadius(t.controlRadius)
            }
            if (_source != Media) {
                _source = Media
                NodeImageBinding.BindSource(HostArena, _media, Media, ImageFit.Cover)
            }
        } else if ((IconMedia || MediaVariant == shadcn.MediaVariant.Icon) && !_media.IsNone)
            StyleNode(_media) { s ->
                s.FlexRow()
                    .AlignCenter()
                    .JustifyCenter()
                    .Width(36f)
                    .Height(36f)
                    .Background(t.Muted)
                    .BorderRadius(t.controlRadius)
            }
        SetPartText(_title, Title)
        SetPartText(_description, Description)
        if (!_imageMedia) SetPartText(_media, Media)
        SetPartText(_actions, Actions)
        textStyle(_title, t.Foreground, if (CenteredCore) 17f else 14f, 600)
        textStyle(_description, t.MutedForeground, 13f)
    }

    fun SummaryRow.onUnmounting() {
        if (_imageMedia) NodeImageBinding.Unbind(HostArena, _media)
        BaseSummaryRowOnUnmounting()
    }

    fun SummaryRow.centered(): Boolean = false

    fun SummaryRow.mediaSlot(): String = "media"

    fun SummaryRow.actionSlot(): String = "actions"
}

class AttachmentState {
    private var _actionsOverride: String? = null

    fun Attachment.customizePart(node: NodeId, style: InlineStyleBuilder) {
        if (node == RootNode) PreviewAttributes.Customize(style)
    }

    fun Attachment.compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        PreviewAttributes.Attach(HostArena, root, d)
        _actionsOverride = Actions
        Actions = Actions ?: StateText ?: ""
        BaseAttachmentCompose(ctx, root, d)
        HostArena.AddEventListener(
            root,
            EventKind.Click,
            { e -> if (CanPreview && !e.IsDefaultPrevented) OnPreview?.invoke() },
        )
        HostArena.AddEventListener(
            root,
            EventKind.KeyDown,
            handler@{ e ->
                if (
                    !CanPreview ||
                        e.IsDefaultPrevented ||
                        !((Interop.Key(e.KeyCode) == VirtualKey.Enter || Interop.Key(e.KeyCode) == VirtualKey.Space))
                )
                    return@handler
                e.PreventDefault()
                OnPreview?.invoke()
            },
        )
    }

    fun Attachment.update(t: ShadTheme) {
        if (!HasSlot("actions")) Actions = _actionsOverride ?: StateText
        BaseAttachmentUpdate(t)
        HostArena.SetTabIndex(RootNode, if (CanPreview) 0 else null)
        if (Previewable)
            Interop.Semantics(
                HostArena,
                RootNode,
                SemanticsOverride(SemanticsRole.Button, AriaLabel ?: Title, StateText, null, CanPreview),
            )
        PreviewAttributes.Apply(HostArena, RootNode)
    }

    fun Attachment.rootAttributes(): shadcn.PartAttributes = PreviewAttributes

    fun Attachment.canPreview(): Boolean = Previewable && !PreviewDisabled && !PreviewAttributes.Inert

    fun Attachment.stateText(): String? =
        when {
            State == "uploading" -> local("上传中", "Uploading")
            State == "processing" -> local("处理中", "Processing")
            State == "done" -> local("已完成", "Done")
            State == "error" -> local("失败", "Failed")
            State == "idle" -> null
            else -> State
        }
}

fun Empty.emptyCentered(): Boolean = true

fun Empty.emptyMediaSlot(): String = "icon"

fun Empty.emptyActionSlot(): String = "action"
