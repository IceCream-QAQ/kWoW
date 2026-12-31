package shadcn

import System.Math
import WowUI.Core.*
import WowUI.Lucide.Icons.LucideX
import WowUI.Style.BoxShadowLayer
import WowUI.Style.ColorRgba
import WowUI.Style.CssLength
import WowUI.Style.Optional
import kotlin.clr.ClrRef

class Card : ShadComponent() {
    var Header: String? = null
    var Title: String? = null
    var Description: String? = null
    var Actions: String? = null
    var Content: String? = null
    var Footer: String? = null
    var Compact: Boolean = false

    private var _header = NodeId.None
    private var _heading = NodeId.None
    private var _headerText = NodeId.None
    private var _title = NodeId.None
    private var _description = NodeId.None
    private var _actions = NodeId.None
    private var _content = NodeId.None
    private var _footer = NodeId.None
    private var _footerText = NodeId.None

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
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
            if (customHeader) _headerText = MountPart(ctx, _heading, d, "header", Header, "shad-card-header-text")
            else {
                _title = MountPart(ctx, _heading, d, "title", Title, "shad-card-title")
                _description = MountPart(ctx, _heading, d, "description", Description, "shad-card-description")
            }
            if (!MountSlot(actions, ctx, _header, d) && Actions != null)
                _actions = ctx.value.CreateText(_header, Actions, "shad-card-actions")
        }
        if (!MountSlot(if (HasSlot("content")) "content" else null, ctx, root, d) && Content != null)
            _content = ctx.value.CreateText(root, Content, "shad-card-content")
        if (HasSlot("footer") || Footer != null) {
            _footer = CreateChild(ctx, root, "shad-card-footer")
            if (!MountSlot("footer", ctx, _footer, d))
                _footerText = ctx.value.CreateText(_footer, Footer, "shad-card-footer-text")
        }
    }

    protected override fun Update(theme: ShadTheme) {
        val m = theme.metrics
        val space = if (Compact) m.compactPadding else m.cardPadding
        val radius = theme.Radius * m.cardRadius
        val divided = !_footer.IsNone && (theme.Style == shadcn.ShadStyle.Nova || theme.Style == shadcn.ShadStyle.Lyra)
        StyleNode(RootNode) { s ->
            s.FlexColumn()
                .Padding(space)
                .Gap(space)
                .BorderRadius(radius)
                .Border(1f, theme.Border)
                .Background(theme.Card)
                .Color(theme.CardForeground)
                .FontSize(m.text)
            if (divided) s.Declaration.Padding = Optional<EdgeInsets>(true, EdgeInsets(space, space, 0f, space))
            if (theme.Style == shadcn.ShadStyle.Luma)
                s.BoxShadow(BoxShadowLayer(0f, 4f, 8f, 0f, ColorRgba(0u, 0u, 0u, 30u)))
            else if (
                ((theme.Style == shadcn.ShadStyle.Vega || theme.Style == shadcn.ShadStyle.Sera) ||
                    theme.Style == shadcn.ShadStyle.Rhea)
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
            SetPartText(_title, theme.caption(Title ?: ""))
            StyleNode(_title) { s ->
                s.FontSize(if (theme.editorial) 18f else (if (Compact || m.text == 12f) 14 else 16).toFloat())
                    .FontWeight(theme.labelWeight)
                    .Color(theme.CardForeground)
                if (theme.editorial) s.Declaration.LetterSpacing = Optional<Float>(true, 0.9f)
            }
        }
        if (!_description.IsNone) {
            SetPartText(_description, Description)
            StyleNode(_description) { s -> s.FontSize(m.text).Color(theme.MutedForeground) }
        }
        if (!_footer.IsNone)
            StyleNode(
                _footer,
                handler@{ s ->
                    s.FlexRow().Gap(8f).AlignCenter()
                    if (!divided) return@handler
                    s.Margin(0f, -space).Padding(space).BorderColor(theme.Border)
                    s.Declaration.Border = Optional<EdgeInsets>(true, EdgeInsets(1f, 0f, 0f, 0f))
                    s.Declaration.BorderBottomLeftRadius = Optional<Float>(true, radius)
                    s.Declaration.BorderBottomRightRadius = Optional<Float>(true, radius)
                    if (theme.Style == shadcn.ShadStyle.Nova) s.Background(theme.Muted.WithAlpha(0.5f))
                },
            )
    }
}

class Alert : ShadControl() {
    protected override val Tag: ElementTag
        get() = ElementTag.Div

    var Closable: Boolean = false
    var Visible: Boolean = true
    var CloseLabel: String? = null
    var VisibleChanged: System.Action1<Boolean>? = null
    var OnClose: System.Action? = null
    var Title: String? = null
    var Description: String? = null
    var Icon: String? = null
    var Destructive: Boolean = false

    private var _close = NodeId.None
    private var _body = NodeId.None
    private var _title = NodeId.None
    private var _description = NodeId.None
    private var _icon = NodeId.None

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        _icon = MountPart(ctx, root, d, "icon", Icon, "shad-alert-icon")
        _body = CreateChild(ctx, root, "shad-alert-body")
        _title = MountPart(ctx, _body, d, "title", Title, "shad-alert-title")
        _description = MountPart(ctx, _body, d, "description", Description, "shad-alert-description", true)
        _close =
            CreateIconAction(
                ctx,
                root,
                d,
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

    protected override fun Update(theme: ShadTheme) {
        val color = if (Destructive) theme.Destructive else theme.CardForeground
        ShowNode(RootNode, Visible)
        ShowNode(_close, Closable)
        ApplyControlState(_close, SemanticsRole.Button, CloseLabel ?: local("关闭", "Close"))
        StyleNode(_close) { s -> s.Width(20f).Height(20f).AlignCenter().JustifyCenter().Color(color).FontSize(16f) }
        StyleNode(RootNode) { s ->
            s.FlexRow()
                .Gap(8f)
                .Padding(theme.metrics.alertY, theme.metrics.alertX)
                .BorderRadius(if (theme.sharp) 0f else if (theme.filled) theme.Radius * 1.8f else theme.Radius)
                .Background(theme.Card)
                .Border(1f, theme.Border)
                .Color(color)
        }
        StyleNode(_body) { s -> s.FlexColumn().Gap(if (theme.editorial) 4f else 2f).FlexGrow(1f) }
        SetPartText(_icon, Icon)
        SetPartText(_title, Title)
        if (!_title.IsNone)
            StyleNode(_title) { s -> s.FontSize(theme.metrics.text).FontWeight(theme.labelWeight).Color(color) }
        if (!_description.IsNone) {
            SetPartText(_description, Description)
            StyleNode(_description) { s ->
                s.FontSize(theme.metrics.text).Color(if (Destructive) color else theme.MutedForeground)
            }
        }
    }
}

abstract class ShadTextContent : ShadComponent() {
    var Text: String = ""

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        MountSlot(ctx, root, d)
    }
}

class Badge : ShadTextContent() {
    var Variant: Variant = shadcn.Variant.Default

    protected override fun Update(theme: ShadTheme) {
        val parts = theme.buttonColors(Variant, false)
        val background = parts.background
        val color = parts.foreground
        val border = parts.outlined
        if (!HasSlot()) HostArena.SetText(RootNode, theme.caption(Text))
        StyleNode(
            RootNode,
            handler@{ s ->
                s.FlexRow()
                    .JustifyCenter()
                    .AlignCenter()
                    .Height(20f)
                    .FontSize(theme.captionSize)
                    .FontWeight(theme.labelWeight)
                if (theme.editorial) {
                    s.Color(if (Variant == shadcn.Variant.Destructive) theme.Destructive else theme.Foreground)
                    s.Declaration.LetterSpacing = Optional<Float>(true, 1f)
                    return@handler
                }
                s.Padding(0f, 8f).BorderRadius(if (theme.sharp) 0f else 10f).Background(background).Color(color)
                if (border) s.Border(1f, theme.Border)
            },
        )
    }
}

class Kbd : ShadTextContent() {
    protected override fun Update(theme: ShadTheme) {
        if (!HasSlot()) HostArena.SetText(RootNode, Text)
        StyleNode(RootNode) { s ->
            s.FlexRow()
                .JustifyCenter()
                .AlignCenter()
                .Height(if (theme.editorial || theme.Style == shadcn.ShadStyle.Luma) 22f else 20f)
                .Padding(0f, 5f)
                .BorderRadius(if (theme.sharp) 0f else if (theme.filled) theme.Radius else theme.Radius * 0.6f)
                .Background(theme.Muted)
                .Color(theme.MutedForeground)
                .FontSize(if (theme.Style == shadcn.ShadStyle.Mira) 10f else 12f)
                .FontWeight(500)
        }
    }
}

class Label : ShadTextContent() {
    var For: String? = null

    var Muted: Boolean = false
    protected override val Tag: ElementTag
        get() = if (HasSlot()) ElementTag.Div else ElementTag.Text

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        super.Compose(ctx, root, d)
        HostArena.AddEventListener(root, EventKind.Click, { e -> if (For != null) focusControl(For!!) })
    }

    protected override fun Update(theme: ShadTheme) {
        if (!HasSlot()) HostArena.SetText(RootNode, if (Muted) Text else theme.caption(Text))
        StyleNode(RootNode) { s ->
            s.FontSize(if (Muted) theme.metrics.text else theme.labelSize)
                .FontWeight(if (Muted) 400 else theme.labelWeight)
                .Color(if (Muted) theme.MutedForeground else theme.Foreground)
        }
    }
}

class Separator : ShadComponent() {
    var Vertical: Boolean = false

    protected override fun Update(theme: ShadTheme) {
        StyleNode(RootNode) { s ->
            s.Background(theme.Border)
            if (Vertical) s.Width(1f).Height(CssLength.Percent(100f)) else s.Height(1f).Width(CssLength.Percent(100f))
        }
    }
}

class Progress : ShadComponent() {
    var Status: Variant = shadcn.Variant.Default
    var GetValueLabel: System.Func3<Float, Float, String>? = null
    var GetValueText: System.Func3<Float, Float, String>? = null
    var Value: Float = 0f
    var Max: Float = 100f
    var ShowText: Boolean = false

    private var _track = NodeId.None
    private var _indicator = NodeId.None
    private var _label = NodeId.None

    protected override fun Compose(ctx: ClrRef<ComponentMountContext>, root: NodeId, d: ClrRef<DisposableBag>) {
        val labeled = ShowText || HasSlot("text") || HasSlot("value")
        _track = if (labeled) CreateChild(ctx, root, "shad-progress-track") else root
        _indicator = CreateChild(ctx, _track, "shad-progress-indicator")
        MountSlot(ctx, _indicator, d)
        _label =
            MountPart(
                ctx,
                root,
                d,
                if (HasSlot("value")) "value" else "text",
                if (ShowText) "" else null,
                "shad-progress-text",
            )
    }

    protected override fun Update(theme: ShadTheme) {
        if (!(Max).isFinite() || Max <= 0f) throw System.ArgumentOutOfRangeException("Max")
        if (!(Value).isFinite()) throw System.ArgumentOutOfRangeException("Value")
        val percent = Math.Clamp(Value / Max, 0f, 1f) * 100f
        val height = theme.metrics.progressHeight
        val radius = if (theme.sharp) 0f else height / 2f
        if (!_label.IsNone) {
            StyleNode(RootNode) { s ->
                s.FlexRow().AlignCenter().Gap(8f).FontSize(theme.metrics.text).Color(theme.Foreground)
            }
            SetPartText(_label, GetValueLabel?.invoke(Value, Max) ?: Interop.Format(percent, "0") + "%")
        }
        StyleNode(_track) { s ->
            s.FlexRow()
                .FlexGrow(if (_label.IsNone) 0f else 1f)
                .Height(height)
                .BorderRadius(radius)
                .Background(theme.Muted)
        }
        StyleNode(_indicator) { s ->
            s.Height(height).Width(CssLength.Percent(percent)).BorderRadius(radius).Background(theme.Status(Status))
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
