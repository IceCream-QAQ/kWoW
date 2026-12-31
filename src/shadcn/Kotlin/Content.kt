package shadcn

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

/** Item is the default SummaryRow layout. Empty and Attachment override its slots and presentation. */
@kotlin.clr.ClrEnum
enum class TypographyVariant(value: Int) {
    P(0),
    H1(1),
    H2(2),
    H3(3),
    H4(4),
    Lead(5),
    Large(6),
    Small(7),
    Muted(8),
    Code(9),
    Blockquote(10),
}

@kotlin.clr.ClrEnum
enum class MediaVariant(value: Int) {
    Default(0),
    Icon(1),
    Image(2),
}

class Typography : ShadTextContent() {
    var Token: TokenStyle? = null
    var Variant: TypographyVariant = shadcn.TypographyVariant.P
    protected override val Tag: ElementTag
        get() = if (HasSlot()) ElementTag.Div else ElementTag.Text

    protected override fun Update(theme: ShadTheme) {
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
                            theme.MutedForeground
                        else theme.Foreground
                    )
                if (Token != null) {
                    s.FontFamily("Menlo, Consolas, monospace").FontSize(theme.metrics.text)
                    Token!!.Apply(s, theme.IsDark)
                    return@handler
                }
                if (Variant == shadcn.TypographyVariant.Code)
                    s.FontFamily("Menlo, Consolas, monospace").Padding(3f, 6f).BorderRadius(4f).Background(theme.Muted)
                if (Variant == shadcn.TypographyVariant.Blockquote) {
                    s.Padding(4f, 12f).BorderColor(theme.Border)
                    s.Declaration.Border = Optional<EdgeInsets>(true, EdgeInsets(0f, 0f, 0f, 3f))
                }
            },
        )
    }
}

class Avatar : ShadComponent() {
    var Src: String? = null
    var Fallback: String = ""
    var Size: Float = 36f
    var Alt: String? = null
    var DelayMs: Int = 0
    var Fit: ImageFit = ImageFit.Cover
    val ImageAttributes: PartAttributes = PartAttributes()
    var SrcSet: String? = null
    var SourceWidth: Float = 0f
    var ResolveSource: System.Func2<String, String?>? = null
    var LoadedImage: System.Action? = null
    var ImageError: System.Action? = null
    internal val DisplayWidth: Float
        get() = displayWidth()

    var ImageStyle: System.Action1<InlineStyleBuilder>? = null
    var LoadingStatusChange: System.Action1<String>? = null

    fun SourceFor(scale: Float): String? {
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

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        _fallback = MountPart(ctx, root, d, "fallback", Fallback, PartId("fallback"), true)
        _image = CreateChild(ctx, root, ImageAttributes.Id ?: PartId("image"), ElementTag.Image)
        ImageAttributes.Attach(HostArena, _image, d)
        _source = null
        ShowNode(_image, false)
    }

    protected override fun OnMounted() {
        super.OnMounted()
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

    private fun loaded(loaded: Boolean) {
        if (RootNode.IsNone) return
        _remaining = 0.0
        ShowNode(_fallback, !loaded)
        ShowNode(_image, loaded)
        if (loaded) LoadedImage?.invoke() else ImageError?.invoke()
        LoadingStatusChange?.invoke(if (loaded) "loaded" else "error")
    }

    protected override fun Update(theme: ShadTheme) {
        StyleNode(RootNode) { s ->
            s.Width(Size)
                .Height(Size)
                .AlignCenter()
                .JustifyCenter()
                .Background(theme.Muted)
                .Color(theme.Foreground)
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

    protected override fun OnUnmounting() {
        NodeImageBinding.Unbind(HostArena, _image)
        super.OnUnmounting()
    }

    private fun displayWidth(): Float =
        if (SourceWidth > 0f) SourceWidth
        else if (RootNode.IsNone) Size else HostArena.GetBoxModel(RootNode).ContentBox.Width.takeIf { it > 0f } ?: Size
}

class Skeleton : ShadComponent() {
    var Height: Float = 20f
    var Circle: Boolean = false
    var Animate: Boolean = true

    private var _time = 0.0

    protected override fun OnMounted() {
        super.OnMounted()
        WatchAnimationFrames({ ms ->
            _time += ms
            OnParametersUpdated()
        }) {
            Animate
        }
    }

    protected override fun Update(theme: ShadTheme) {
        StyleNode(RootNode) { s ->
            s.Height(Height)
                .BorderRadius(if (Circle) Height / 2f else theme.controlRadius)
                .Background(theme.Muted)
                .Opacity(if (Animate) 0.75f + 0.25f * (Math.Cos(_time / 280.0)).toFloat() else 1f)
            if (Circle) s.Width(Height)
        }
    }
}

class Spinner : ShadComponent() {
    var Size: Float = 18f
    var Label: String = ""

    private lateinit var _arc: LucideIcon
    private var _label = NodeId.None

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        _arc = MountPartIcon(ctx, root, d, "loader", LucideLoaderCircle.Data, Size)
        _label = MountPart(ctx, root, d, "text", if (Label.length == 0) null else Label, PartId("label"))
    }

    protected override fun Update(theme: ShadTheme) {
        StyleNode(RootNode) { s -> s.FlexRow().AlignCenter().Gap(7f).Color(theme.Foreground).FontSize(14f) }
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

class CodeBlock : ShadControl() {
    var Code: String = ""
    var Title: String = ""
    var LineNumbers: Boolean = false
    var StartLine: Int = 1
    var Wrap: Boolean = false
    var CopyButton: Boolean = true
    var Muted: Boolean = false
    var Size: Size = shadcn.Size.Default
    var Header: String? = null
    var Footer: String? = null
    var Actions: String? = null
    var Lines: Array<String>? = null
    var Destructive: Boolean = false
    var LineVariants: Array<String> = emptyArray()
    internal val Source: String
        get() = if (Lines == null) Code else Lines!!.joinToString("\n")

    var OnCopy: System.Action? = null
    protected override val Tag: ElementTag
        get() = ElementTag.Div

    private var _footer = NodeId.None
    private var _actions = NodeId.None
    private var _lines: Array<NodeId>? = null
    private var _header = NodeId.None
    private var _title = NodeId.None
    private var _copy = NodeId.None
    private var _body = NodeId.None
    private var _copied = 0.0

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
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

    protected override fun OnMounted() {
        super.OnMounted()
        WatchAnimationFrames({ ms ->
            _copied -= ms
            if (_copied <= 0.0) OnParametersUpdated()
        }) {
            _copied > 0.0
        }
    }

    protected override fun Update(theme: ShadTheme) {
        StyleNode(RootNode) { s ->
            s.FlexColumn()
                .Gap(8f)
                .Padding(12f)
                .BorderRadius(theme.Radius)
                .Border(1f, if (Destructive) theme.Destructive else theme.Border)
                .Background(if (Muted) theme.Muted else theme.Card)
                .Color(theme.CardForeground)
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
        StyleNode(_title) { s -> s.FlexGrow(1f).FontSize(13f).Color(theme.MutedForeground) }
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
                            LineVariants[i] == "added" -> theme.Status(shadcn.Variant.Success).WithAlpha(0.12f)
                            LineVariants[i] == "removed" -> theme.Destructive.WithAlpha(0.12f)
                            LineVariants[i] == "highlighted" -> theme.Accent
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
}

abstract class SummaryRow : ShadComponent() {
    var Title: String? = null
    var Description: String? = null
    var Media: String? = null
    var Header: String? = null
    var Content: String? = null
    var Footer: String? = null
    var Size: Size = shadcn.Size.Default
    var Vertical: Boolean = false
    var Muted: Boolean = false
    var IconMedia: Boolean = false
    var MediaVariant: MediaVariant = shadcn.MediaVariant.Default
    var Actions: String? = null
    var Outline: Boolean = false
    protected open val Centered: Boolean
        get() = false

    protected open val MediaSlot: String
        get() = "media"

    protected open val ActionSlot: String
        get() = "actions"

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

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        _imageMedia = MediaVariant == shadcn.MediaVariant.Image && !HasSlot(MediaSlot)
        _source = null
        _media =
            if (_imageMedia) CreateChild(ctx, root, PartId("media"), ElementTag.Image)
            else MountPart(ctx, root, d, MediaSlot, Media, PartId("media"))
        _body = CreateChild(ctx, root, PartId("body"))
        _header = MountPart(ctx, _body, d, "header", Header, PartId("header"))
        _title = MountPart(ctx, _body, d, "title", Title, PartId("title"))
        _description = MountPart(ctx, _body, d, "description", Description, PartId("description"))
        _content = MountPart(ctx, _body, d, "content", Content, PartId("content"), true)
        _footer = MountPart(ctx, _body, d, "footer", Footer, PartId("footer"))
        _actions = MountPart(ctx, root, d, ActionSlot, Actions, PartId("actions"))
    }

    protected override fun Update(theme: ShadTheme) {
        StyleNode(RootNode) { s ->
            if (Centered) s.FlexColumn().JustifyCenter().Padding(24f)
            else (if (Vertical) s.FlexColumn() else s.FlexRow()).Padding(if (Size == shadcn.Size.Sm) 8f else 12f)
            if (Muted) s.Background(theme.Muted)
            s.AlignCenter().Gap(12f).Color(theme.Foreground).BorderRadius(theme.Radius)
            if (Outline) s.Border(1f, theme.Border)
        }
        StyleNode(_body) { s ->
            s.FlexColumn().Gap(4f)
            if (Centered) s.AlignCenter() else s.FlexGrow(1f)
        }
        SetPartText(_header, Header)
        SetPartText(_content, Content)
        SetPartText(_footer, Footer)
        if (_imageMedia) {
            val dimension = if (Size == shadcn.Size.Sm) 32 else 44
            StyleNode(_media) { s ->
                s.Width(dimension.toFloat()).Height(dimension.toFloat()).BorderRadius(theme.controlRadius)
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
                    .Background(theme.Muted)
                    .BorderRadius(theme.controlRadius)
            }
        SetPartText(_title, Title)
        SetPartText(_description, Description)
        if (!_imageMedia) SetPartText(_media, Media)
        SetPartText(_actions, Actions)
        textStyle(_title, theme.Foreground, if (Centered) 17f else 14f, 600)
        textStyle(_description, theme.MutedForeground, 13f)
    }

    protected override fun OnUnmounting() {
        if (_imageMedia) NodeImageBinding.Unbind(HostArena, _media)
        super.OnUnmounting()
    }
}

class Empty : SummaryRow() {
    protected override val Centered: Boolean
        get() = true

    protected override val MediaSlot: String
        get() = "icon"

    protected override val ActionSlot: String
        get() = "action"
}

class Item : SummaryRow()

class Attachment : SummaryRow() {
    protected override val RootAttributes: PartAttributes
        get() = PreviewAttributes

    val PreviewAttributes: PartAttributes = PartAttributes()

    var Previewable: Boolean = false
    var PreviewDisabled: Boolean = false
    internal val CanPreview: Boolean
        get() = Previewable && !PreviewDisabled && !PreviewAttributes.Inert

    internal val StateText: String?
        get() = stateText()

    var OnPreview: System.Action? = null
    var State: String? = null

    private var _actionsOverride: String? = null

    protected override fun CustomizePart(node: NodeId, style: InlineStyleBuilder) {
        if (node == RootNode) PreviewAttributes.Customize(style)
    }

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        PreviewAttributes.Attach(HostArena, root, d)
        _actionsOverride = Actions
        Actions = Actions ?: StateText ?: ""
        super.Compose(ctx, root, d)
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

    protected override fun Update(theme: ShadTheme) {
        if (!HasSlot("actions")) Actions = _actionsOverride ?: StateText
        super.Update(theme)
        HostArena.SetTabIndex(RootNode, if (CanPreview) 0 else null)
        if (Previewable)
            Interop.Semantics(
                HostArena,
                RootNode,
                SemanticsOverride(SemanticsRole.Button, AriaLabel ?: Title, StateText, null, CanPreview),
            )
        PreviewAttributes.Apply(HostArena, RootNode)
    }

    private fun stateText(): String? =
        when {
            State == "uploading" -> local("上传中", "Uploading")
            State == "processing" -> local("处理中", "Processing")
            State == "done" -> local("已完成", "Done")
            State == "error" -> local("失败", "Failed")
            State == "idle" -> null
            else -> State
        }
}
