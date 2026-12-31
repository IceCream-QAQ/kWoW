package shadcn

import WowUI.Core.*
import WowUI.Layout.AlignItems
import WowUI.Layout.AlignSelf
import WowUI.Layout.JustifyContent
import WowUI.Style.ColorRgba
import WowUI.Style.Optional
import kotlin.clr.ClrRef

class Message : ShadComponent() {
    var Header: String? = null
    var Avatar: String? = null
    var Content: String? = null
    var Time: String? = null
    var Footer: String? = null
    var End: Boolean = false

    private var _avatar = NodeId.None
    private var _body = NodeId.None
    private var _header = NodeId.None
    private var _content = NodeId.None
    private var _time = NodeId.None

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        if (!End) _avatar = MountPart(ctx, root, d, "avatar", Avatar, PartId("avatar"))
        _body = CreateChild(ctx, root, PartId("body"))
        _header = MountPart(ctx, _body, d, "header", Header, PartId("header"))
        _content = MountPart(ctx, _body, d, "content", Content, PartId("content"), true)
        _time = MountPart(ctx, _body, d, if (HasSlot("footer")) "footer" else "time", Footer ?: Time, PartId("time"))
        MountSlot("actions", ctx, _body, d)
        if (End) _avatar = MountPart(ctx, root, d, "avatar", Avatar, PartId("avatar"))
    }

    protected override fun Update(theme: ShadTheme) {
        StyleNode(RootNode) { s ->
            s.FlexRow().Gap(10f).Color(theme.Foreground)
            s.Declaration.JustifyContent = Optional<UByte>(true, ((if (End) 2 else 0)).toUByte())
        }
        StyleNode(_body) { s ->
            s.FlexColumn().Gap(4f)
            s.Declaration.AlignItems = Optional<UByte>(true, ((if (End) 3 else 1)).toUByte())
        }
        SetPartText(_avatar, Avatar)
        SetPartText(_header, Header)
        SetPartText(_time, Footer ?: Time)
        SetPartText(_content, Content)
        textStyle(_header, theme.Foreground, 13f, 600)
        textStyle(_time, theme.MutedForeground, 12f)
    }
}

class Bubble : ShadComponent() {
    var Content: String? = null
    var End: Boolean = false
    var Muted: Boolean = false
    var Reactions: String? = null
    var ReactionsSide: Side = shadcn.Side.Bottom
    var ReactionsEnd: Boolean = false
    var Variant: Variant = shadcn.Variant.Default

    private var _surface = NodeId.None
    private var _content = NodeId.None
    private var _reactions = NodeId.None

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        _surface = CreateChild(ctx, root, PartId("surface"))
        _content = MountPart(ctx, _surface, d, "content", Content, PartId("content"), true)
        _reactions = MountPart(ctx, root, d, "reactions", Reactions, PartId("reactions"))
        if (!_reactions.IsNone && (ReactionsSide == shadcn.Side.Left || ReactionsSide == shadcn.Side.Top))
            HostArena.MoveBefore(root, _reactions, _surface)
    }

    protected override fun Update(theme: ShadTheme) {
        StyleNode(RootNode) { s ->
            if ((ReactionsSide == shadcn.Side.Left || ReactionsSide == shadcn.Side.Right)) {
                s.FlexRow().AlignCenter().Gap(4f)
                s.Declaration.JustifyContent = Optional<UByte>(true, ((if (End) 2 else 0)).toUByte())
            } else {
                s.FlexColumn().Gap(4f)
                s.Declaration.AlignItems = Optional<UByte>(true, ((if (End) 3 else 1)).toUByte())
            }
        }
        SetPartText(_reactions, Reactions)
        if (!_reactions.IsNone)
            StyleNode(_reactions) { s ->
                s.FlexRow().Gap(4f).FontSize(12f).Color(theme.MutedForeground)
                if (ReactionsEnd) s.Declaration.JustifyContent = Optional<UByte>(true, 2u)
                Interop.Align(HostArena, _reactions, if (ReactionsEnd) AlignSelf.End else AlignSelf.Start)
            }
        StyleNode(_surface) { s ->
            val neutral = Muted || (Variant == shadcn.Variant.Muted || Variant == shadcn.Variant.Secondary)
            val plain = (Variant == shadcn.Variant.Outline || Variant == shadcn.Variant.Ghost)
            s.FlexColumn()
                .Padding(12f, 13f)
                .BorderRadius(theme.Radius * 1.5f)
                .Background(
                    if (plain) ColorRgba(0u, 0u, 0u, 0u)
                    else if (neutral) theme.Muted
                    else if (Variant == shadcn.Variant.Tinted) theme.Primary.WithAlpha(0.12f)
                    else if (Variant == shadcn.Variant.Destructive) theme.Destructive else theme.Primary
                )
                .Color(
                    if (plain || neutral || Variant == shadcn.Variant.Tinted) theme.Foreground
                    else if (Variant == shadcn.Variant.Destructive) ColorRgba(255u, 255u, 255u)
                    else theme.PrimaryForeground
                )
                .FontSize(theme.metrics.text)
            if (Variant == shadcn.Variant.Outline) s.Border(1f, theme.Border)
        }
        SetPartText(_content, Content)
    }
}

class Marker : ShadComponent() {
    var Text: String = ""
    var Icon: String? = null
    var Separator: Boolean = false
    var Bordered: Boolean = false

    private var _left = NodeId.None
    private var _label = NodeId.None
    private var _right = NodeId.None
    private var _icon = NodeId.None

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        _left = CreateChild(ctx, root, PartId("left"))
        _icon = MountPart(ctx, root, d, "icon", Icon, PartId("icon"))
        _label = MountPart(ctx, root, d, "label", Text, PartId("label"), true)
        _right = CreateChild(ctx, root, PartId("right"))
    }

    protected override fun Update(theme: ShadTheme) {
        StyleNode(RootNode) { s -> s.FlexRow().AlignCenter().Gap(10f).FontSize(12f).Color(theme.MutedForeground) }
        if (Bordered)
            StyleNode(_label) { s ->
                s.FlexRow().AlignCenter().Padding(3f, 8f).Border(1f, theme.Border).BorderRadius(theme.Radius)
            }
        ShowNode(_left, Separator)
        ShowNode(_right, Separator)
        SetPartText(_icon, Icon)
        for (rule in arrayOf<NodeId>(_left, _right)) {
            StyleNode(rule) { s -> s.FlexGrow(1f).Height(1f).Background(theme.Border) }
        }
        SetPartText(_label, Text)
    }
}
