package shadcn.impl

import System.Math
import WowUI.Core.*
import WowUI.Lucide.Icons.LucideX
import WowUI.Style.BoxShadowLayer
import WowUI.Style.ColorRgba
import WowUI.Style.CssLength
import WowUI.Style.Optional
import kotlin.clr.ClrRef
import shadcn.*

class CardState {
    private var _header = NodeId.None
    private var _heading = NodeId.None
    private var _headerText = NodeId.None
    private var _title = NodeId.None
    private var _description = NodeId.None
    private var _actions = NodeId.None
    private var _content = NodeId.None
    private var _footer = NodeId.None
    private var _footerText = NodeId.None

    fun Card.compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, disposables: ClrRef<DisposableBag>) {
        val customHeader = HasSlot("header") || Header != null
        val actions = if (HasSlot("actions") || !HasSlot("action")) "actions" else "action"
        if (
            customHeader ||
                HasSlot("title") ||
                HasSlot("description") ||
                HasSlot(actions) ||
                Title != null ||
                Description != null ||
                Actions != null
        ) {
            _header = CreateChild(ctx, root, "shad-card-header")
            _heading = CreateChild(ctx, _header, "shad-card-heading")
            if (customHeader)
                _headerText = MountPart(ctx, _heading, disposables, "header", Header, "shad-card-header-text")
            else {
                _title = MountPart(ctx, _heading, disposables, "title", Title, "shad-card-title")
                _description =
                    MountPart(ctx, _heading, disposables, "description", Description, "shad-card-description")
            }
            if (!MountSlot(actions, ctx, _header, disposables) && Actions != null)
                _actions = ctx.value.CreateText(_header, Actions, "shad-card-actions")
        }
        if (!MountSlot(if (HasSlot("content")) "content" else null, ctx, root, disposables) && Content != null)
            _content = ctx.value.CreateText(root, Content, "shad-card-content")
        if (HasSlot("footer") || Footer != null) {
            _footer = CreateChild(ctx, root, "shad-card-footer")
            if (!MountSlot("footer", ctx, _footer, disposables))
                _footerText = ctx.value.CreateText(_footer, Footer, "shad-card-footer-text")
        }
    }

    fun Card.update(t: ShadTheme) {
        val m = t.metrics
        val space = if (Compact) m.compactPadding else m.cardPadding
        val radius = t.Radius * m.cardRadius
        val divided = !_footer.IsNone && (t.Style == shadcn.ShadStyle.Nova || t.Style == shadcn.ShadStyle.Lyra)
        StyleNode(RootNode) { s ->
            s.FlexColumn()
                .Padding(space)
                .Gap(space)
                .BorderRadius(radius)
                .Border(1f, t.Border)
                .Background(t.Card)
                .Color(t.CardForeground)
                .FontSize(m.text)
            if (divided) s.Declaration.Padding = Optional<EdgeInsets>(true, EdgeInsets(space, space, 0f, space))
            if (t.Style == shadcn.ShadStyle.Luma)
                s.BoxShadow(BoxShadowLayer(0f, 4f, 8f, 0f, ColorRgba(0u, 0u, 0u, 30u)))
            else if (
                ((t.Style == shadcn.ShadStyle.Vega || t.Style == shadcn.ShadStyle.Sera) ||
                    t.Style == shadcn.ShadStyle.Rhea)
            )
                s.BoxShadow(DefaultShadow)
        }
        SetPartText(_headerText, Header)
        SetPartText(_actions, Actions)
        SetPartText(_content, Content)
        SetPartText(_footerText, Footer)
        if (!_header.IsNone) {
            StyleNode(_header) { s -> s.FlexRow().AlignCenter().Gap(12f) }
            StyleNode(_heading) { s -> s.FlexColumn().Gap(m.headingGap).FlexGrow(1f) }
        }
        if (!_title.IsNone) {
            SetPartText(_title, t.caption(Title ?: ""))
            StyleNode(_title) { s ->
                s.FontSize(if (t.editorial) 18f else (if (Compact || m.text == 12f) 14 else 16).toFloat())
                    .FontWeight(t.labelWeight)
                    .Color(t.CardForeground)
                if (t.editorial) s.Declaration.LetterSpacing = Optional<Float>(true, 0.9f)
            }
        }
        if (!_description.IsNone) {
            SetPartText(_description, Description)
            StyleNode(_description) { s -> s.FontSize(m.text).Color(t.MutedForeground) }
        }
        if (!_footer.IsNone)
            StyleNode(
                _footer,
                handler@{ s ->
                    s.FlexRow().Gap(8f).AlignCenter()
                    if (!divided) return@handler
                    s.Margin(0f, -space).Padding(space).BorderColor(t.Border)
                    s.Declaration.Border = Optional<EdgeInsets>(true, EdgeInsets(1f, 0f, 0f, 0f))
                    s.Declaration.BorderBottomLeftRadius = Optional<Float>(true, radius)
                    s.Declaration.BorderBottomRightRadius = Optional<Float>(true, radius)
                    if (t.Style == shadcn.ShadStyle.Nova) s.Background(t.Muted.WithAlpha(0.5f))
                },
            )
    }
}

class AlertState {
    private var _close = NodeId.None
    private var _body = NodeId.None
    private var _title = NodeId.None
    private var _description = NodeId.None
    private var _icon = NodeId.None

    fun Alert.compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, disposables: ClrRef<DisposableBag>) {
        _icon = MountPart(ctx, root, disposables, "icon", Icon, "shad-alert-icon")
        _body = CreateChild(ctx, root, "shad-alert-body")
        _title = MountPart(ctx, _body, disposables, "title", Title, "shad-alert-title")
        _description = MountPart(ctx, _body, disposables, "description", Description, "shad-alert-description", true)
        _close =
            CreateIconAction(
                ctx,
                root,
                disposables,
                "close",
                LucideX.Data,
                handler@{
                    if (!Visible || !Closable) return@handler
                    Visible = false
                    OnParametersUpdated()
                    VisibleChanged?.invoke(false)
                    OnClose?.invoke()
                },
            )
    }

    fun Alert.update(t: ShadTheme) {
        val color = if (Destructive) t.Destructive else t.CardForeground
        ShowNode(RootNode, Visible)
        ShowNode(_close, Closable)
        ApplyControlState(_close, SemanticsRole.Button, CloseLabel ?: local("关闭", "Close"))
        StyleNode(_close) { s -> s.Width(20f).Height(20f).AlignCenter().JustifyCenter().Color(color).FontSize(16f) }
        StyleNode(RootNode) { s ->
            s.FlexRow()
                .Gap(8f)
                .Padding(t.metrics.alertY, t.metrics.alertX)
                .BorderRadius(if (t.sharp) 0f else if (t.filled) t.Radius * 1.8f else t.Radius)
                .Background(t.Card)
                .Border(1f, t.Border)
                .Color(color)
        }
        StyleNode(_body) { s -> s.FlexColumn().Gap(if (t.editorial) 4f else 2f).FlexGrow(1f) }
        SetPartText(_icon, Icon)
        SetPartText(_title, Title)
        if (!_title.IsNone) StyleNode(_title) { s -> s.FontSize(t.metrics.text).FontWeight(t.labelWeight).Color(color) }
        if (!_description.IsNone) {
            SetPartText(_description, Description)
            StyleNode(_description) { s ->
                s.FontSize(t.metrics.text).Color(if (Destructive) color else t.MutedForeground)
            }
        }
    }

    fun Alert.tag(): ElementTag = ElementTag.Div
}

fun ShadTextContent.shadTextContentCompose(
    ctx: ClrRef<ComponentMountContext>,
    root: NodeId,
    disposables: ClrRef<DisposableBag>,
) {
    MountSlot(ctx, root, disposables)
}

fun Badge.badgeUpdate(t: ShadTheme) {
    val parts = t.buttonColors(Variant, false)
    val background = parts.background
    val color = parts.foreground
    val border = parts.outlined
    if (!HasSlot()) HostArena.SetText(RootNode, t.caption(Text))
    StyleNode(
        RootNode,
        handler@{ s ->
            s.FlexRow().JustifyCenter().AlignCenter().Height(20f).FontSize(t.captionSize).FontWeight(t.labelWeight)
            if (t.editorial) {
                s.Color(if (Variant == shadcn.Variant.Destructive) t.Destructive else t.Foreground)
                s.Declaration.LetterSpacing = Optional<Float>(true, 1f)
                return@handler
            }
            s.Padding(0f, 8f).BorderRadius(if (t.sharp) 0f else 10f).Background(background).Color(color)
            if (border) s.Border(1f, t.Border)
        },
    )
}

fun Kbd.kbdUpdate(t: ShadTheme) {
    if (!HasSlot()) HostArena.SetText(RootNode, Text)
    StyleNode(RootNode) { s ->
        s.FlexRow()
            .JustifyCenter()
            .AlignCenter()
            .Height(if (t.editorial || t.Style == shadcn.ShadStyle.Luma) 22f else 20f)
            .Padding(0f, 5f)
            .BorderRadius(if (t.sharp) 0f else if (t.filled) t.Radius else t.Radius * 0.6f)
            .Background(t.Muted)
            .Color(t.MutedForeground)
            .FontSize(if (t.Style == shadcn.ShadStyle.Mira) 10f else 12f)
            .FontWeight(500)
    }
}

fun Label.labelCompose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
    BaseLabelCompose(ctx, root, d)
    HostArena.AddEventListener(root, EventKind.Click, { e -> if (For != null) focusControl(For!!) })
}

fun Label.labelUpdate(t: ShadTheme) {
    if (!HasSlot()) HostArena.SetText(RootNode, if (Muted) Text else t.caption(Text))
    StyleNode(RootNode) { s ->
        s.FontSize(if (Muted) t.metrics.text else t.labelSize)
            .FontWeight(if (Muted) 400 else t.labelWeight)
            .Color(if (Muted) t.MutedForeground else t.Foreground)
    }
}

fun Label.labelTag(): ElementTag = if (HasSlot()) ElementTag.Div else ElementTag.Text

fun Separator.separatorUpdate(t: ShadTheme) {
    StyleNode(RootNode) { s ->
        s.Background(t.Border)
        if (Vertical) s.Width(1f).Height(CssLength.Percent(100f)) else s.Height(1f).Width(CssLength.Percent(100f))
    }
}

class ProgressState {
    private var _track = NodeId.None
    private var _indicator = NodeId.None
    private var _label = NodeId.None

    fun Progress.compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, disposables: ClrRef<DisposableBag>) {
        val labeled = ShowText || HasSlot("text") || HasSlot("value")
        _track = if (labeled) CreateChild(ctx, root, "shad-progress-track") else root
        _indicator = CreateChild(ctx, _track, "shad-progress-indicator")
        MountSlot(ctx, _indicator, disposables)
        _label =
            MountPart(
                ctx,
                root,
                disposables,
                if (HasSlot("value")) "value" else "text",
                if (ShowText) "" else null,
                "shad-progress-text",
            )
    }

    fun Progress.update(t: ShadTheme) {
        if (!(Max).isFinite() || Max <= 0f) throw System.ArgumentOutOfRangeException("Max")
        if (!(Value).isFinite()) throw System.ArgumentOutOfRangeException("Value")
        val percent = Math.Clamp(Value / Max, 0f, 1f) * 100f
        val height = t.metrics.progressHeight
        val radius = if (t.sharp) 0f else height / 2f
        if (!_label.IsNone) {
            StyleNode(RootNode) { s -> s.FlexRow().AlignCenter().Gap(8f).FontSize(t.metrics.text).Color(t.Foreground) }
            SetPartText(_label, GetValueLabel?.invoke(Value, Max) ?: Interop.Format(percent, "0") + "%")
        }
        StyleNode(_track) { s ->
            s.FlexRow().FlexGrow(if (_label.IsNone) 0f else 1f).Height(height).BorderRadius(radius).Background(t.Muted)
        }
        StyleNode(_indicator) { s ->
            s.Height(height).Width(CssLength.Percent(percent)).BorderRadius(radius).Background(t.Status(Status))
        }
        Interop.Semantics(
            HostArena,
            RootNode,
            SemanticsOverride(
                SemanticsRole.Group,
                null,
                GetValueText?.invoke(Value, Max) ?: Interop.Format(percent, "0.#") + "%",
            ),
        )
    }
}
