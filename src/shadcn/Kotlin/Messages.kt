package shadcn.impl

import WowUI.Core.ComponentMountContext
import WowUI.Core.DisposableBag
import WowUI.Core.NodeId
import WowUI.Layout.AlignItems
import WowUI.Layout.AlignSelf
import WowUI.Layout.JustifyContent
import WowUI.Style.ColorRgba
import WowUI.Style.Optional
import kotlin.clr.ClrRef
import shadcn.*

class MessageState {
    private var _avatar = NodeId.None
    private var _body = NodeId.None
    private var _header = NodeId.None
    private var _content = NodeId.None
    private var _time = NodeId.None

    fun Message.compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        if (!End) _avatar = MountPart(ctx, root, d, "avatar", Avatar, PartId("avatar"))
        _body = CreateChild(ctx, root, PartId("body"))
        _header = MountPart(ctx, _body, d, "header", Header, PartId("header"))
        _content = MountPart(ctx, _body, d, "content", Content, PartId("content"), true)
        _time = MountPart(ctx, _body, d, if (HasSlot("footer")) "footer" else "time", Footer ?: Time, PartId("time"))
        MountSlot("actions", ctx, _body, d)
        if (End) _avatar = MountPart(ctx, root, d, "avatar", Avatar, PartId("avatar"))
    }

    fun Message.update(t: ShadTheme) {
        StyleNode(RootNode) { s ->
            s.FlexRow().Gap(10f).Color(t.Foreground)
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
        textStyle(_header, t.Foreground, 13f, 600)
        textStyle(_time, t.MutedForeground, 12f)
    }
}

class BubbleState {
    private var _surface = NodeId.None
    private var _content = NodeId.None
    private var _reactions = NodeId.None

    fun Bubble.compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        _surface = CreateChild(ctx, root, PartId("surface"))
        _content = MountPart(ctx, _surface, d, "content", Content, PartId("content"), true)
        _reactions = MountPart(ctx, root, d, "reactions", Reactions, PartId("reactions"))
        if (!_reactions.IsNone && (ReactionsSide == shadcn.Side.Left || ReactionsSide == shadcn.Side.Top))
            HostArena.MoveBefore(root, _reactions, _surface)
    }

    fun Bubble.update(t: ShadTheme) {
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
                s.FlexRow().Gap(4f).FontSize(12f).Color(t.MutedForeground)
                if (ReactionsEnd) s.Declaration.JustifyContent = Optional<UByte>(true, 2u)
                Interop.Align(HostArena, _reactions, if (ReactionsEnd) AlignSelf.End else AlignSelf.Start)
            }
        StyleNode(_surface) { s ->
            val neutral = Muted || (Variant == shadcn.Variant.Muted || Variant == shadcn.Variant.Secondary)
            val plain = (Variant == shadcn.Variant.Outline || Variant == shadcn.Variant.Ghost)
            s.FlexColumn()
                .Padding(12f, 13f)
                .BorderRadius(t.Radius * 1.5f)
                .Background(
                    if (plain) ColorRgba(0u, 0u, 0u, 0u)
                    else if (neutral) t.Muted
                    else if (Variant == shadcn.Variant.Tinted) t.Primary.WithAlpha(0.12f)
                    else if (Variant == shadcn.Variant.Destructive) t.Destructive else t.Primary
                )
                .Color(
                    if (plain || neutral || Variant == shadcn.Variant.Tinted) t.Foreground
                    else if (Variant == shadcn.Variant.Destructive) ColorRgba(255u, 255u, 255u) else t.PrimaryForeground
                )
                .FontSize(t.metrics.text)
            if (Variant == shadcn.Variant.Outline) s.Border(1f, t.Border)
        }
        SetPartText(_content, Content)
    }
}

class MarkerState {
    private var _left = NodeId.None
    private var _label = NodeId.None
    private var _right = NodeId.None
    private var _icon = NodeId.None

    fun Marker.compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        _left = CreateChild(ctx, root, PartId("left"))
        _icon = MountPart(ctx, root, d, "icon", Icon, PartId("icon"))
        _label = MountPart(ctx, root, d, "label", Text, PartId("label"), true)
        _right = CreateChild(ctx, root, PartId("right"))
    }

    fun Marker.update(t: ShadTheme) {
        StyleNode(RootNode) { s -> s.FlexRow().AlignCenter().Gap(10f).FontSize(12f).Color(t.MutedForeground) }
        if (Bordered)
            StyleNode(_label) { s ->
                s.FlexRow().AlignCenter().Padding(3f, 8f).Border(1f, t.Border).BorderRadius(t.Radius)
            }
        ShowNode(_left, Separator)
        ShowNode(_right, Separator)
        SetPartText(_icon, Icon)
        for (rule in arrayOf<NodeId>(_left, _right)) {
            StyleNode(rule) { s -> s.FlexGrow(1f).Height(1f).Background(t.Border) }
        }
        SetPartText(_label, Text)
    }
}
