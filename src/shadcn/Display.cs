using WowUI.Core;
using WowUI.Style;

namespace shadcn;

public sealed class Card : ShadComponent
{
    public string? Header { get; set; }
    public string? Title { get; set; }
    public string? Description { get; set; }
    public string? Actions { get; set; }
    public string? Content { get; set; }
    public string? Footer { get; set; }
    public bool Compact { get; set; }

    private NodeId _header, _heading, _headerText, _title, _description, _actions, _content, _footer, _footerText;

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables)
    {
        var customHeader = HasSlot("header") || Header != null;
        var actions = HasSlot("actions") || !HasSlot("action") ? "actions" : "action";
        if (customHeader || HasSlot("title") || HasSlot("description") || HasSlot(actions)
            || Title != null || Description != null || Actions != null)
        {
            _header = Child(ref ctx, root, "shad-card-header");
            _heading = Child(ref ctx, _header, "shad-card-heading");
            if (customHeader)
                _headerText = Part(ref ctx, _heading, ref disposables, "header", Header, "shad-card-header-text");
            else
            {
                _title = Part(ref ctx, _heading, ref disposables, "title", Title, "shad-card-title");
                _description = Part(ref ctx, _heading, ref disposables, "description", Description, "shad-card-description");
            }
            if (!MountSlot(actions, ref ctx, _header, ref disposables) && Actions != null)
                _actions = ctx.CreateText(_header, Actions, "shad-card-actions");
        }
        if (!MountSlot(HasSlot("content") ? "content" : null, ref ctx, root, ref disposables) && Content != null)
            _content = ctx.CreateText(root, Content, "shad-card-content");
        if (HasSlot("footer") || Footer != null)
        {
            _footer = Child(ref ctx, root, "shad-card-footer");
            if (!MountSlot("footer", ref ctx, _footer, ref disposables))
                _footerText = ctx.CreateText(_footer, Footer, "shad-card-footer-text");
        }
    }

    protected override void Update(ShadTheme t)
    {
        var m = t.Metrics;
        var space = Compact ? m.CompactPadding : m.CardPadding;
        var radius = t.Radius * m.CardRadius;
        var divided = !_footer.IsNone && t.Style is ShadStyle.Nova or ShadStyle.Lyra;
        Style(RootNode, s =>
        {
            s.FlexColumn().Padding(space).Gap(space).BorderRadius(radius)
                .Border(1, t.Border).Background(t.Card).Color(t.CardForeground).FontSize(m.Text);
            if (divided) s.Declaration.Padding = new EdgeInsets(space, space, 0, space);
            if (t.Style == ShadStyle.Luma) s.BoxShadow(new BoxShadowLayer(0, 4, 8, 0, new ColorRgba(0, 0, 0, 30)));
            else if (t.Style is ShadStyle.Vega or ShadStyle.Sera or ShadStyle.Rhea) s.BoxShadow(Shadow);
        });
        UpdateText(_headerText, Header);
        UpdateText(_actions, Actions);
        UpdateText(_content, Content);
        UpdateText(_footerText, Footer);
        if (!_header.IsNone)
        {
            Style(_header, s => s.FlexRow().AlignCenter().Gap(12));
            Style(_heading, s => s.FlexColumn().Gap(m.HeadingGap).FlexGrow(1));
        }
        if (!_title.IsNone)
        {
            UpdateText(_title, t.Caption(Title ?? ""));
            Style(_title, s =>
            {
                s.FontSize(t.Editorial ? 18 : Compact || m.Text == 12 ? 14 : 16)
                    .FontWeight(t.LabelWeight).Color(t.CardForeground);
                if (t.Editorial) s.Declaration.LetterSpacing = 0.9f;
            });
        }
        if (!_description.IsNone)
        {
            UpdateText(_description, Description);
            Style(_description, s => s.FontSize(m.Text).Color(t.MutedForeground));
        }
        if (!_footer.IsNone) Style(_footer, s =>
        {
            s.FlexRow().Gap(8).AlignCenter();
            if (!divided) return;
            s.Margin(0, -space).Padding(space).BorderColor(t.Border);
            s.Declaration.Border = new EdgeInsets(1, 0, 0, 0);
            s.Declaration.BorderBottomLeftRadius = radius;
            s.Declaration.BorderBottomRightRadius = radius;
            if (t.Style == ShadStyle.Nova) s.Background(t.Muted.WithAlpha(0.5f));
        });
    }
}

public sealed class Alert : ShadControl
{
    protected override ElementTag Tag => ElementTag.Div;
    public bool Closable { get; set; }
    public bool Visible { get; set; } = true;
    public string? CloseLabel { get; set; }
    public Action<bool>? VisibleChanged { get; set; }
    public Action? OnClose { get; set; }
    private NodeId _close;
    public string? Title { get; set; }
    public string? Description { get; set; }
    public string? Icon { get; set; }
    public bool Destructive { get; set; }

    private NodeId _body, _title, _description, _icon;

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables)
    {
        _icon = Part(ref ctx, root, ref disposables, "icon", Icon, "shad-alert-icon");
        _body = Child(ref ctx, root, "shad-alert-body");
        _title = Part(ref ctx, _body, ref disposables, "title", Title, "shad-alert-title");
        _description = Part(ref ctx, _body, ref disposables, "description", Description, "shad-alert-description", true);
        _close = IconAction(ref ctx, root, ref disposables, "close", LucideX.Data, () =>
        {
            if (!Visible || !Closable) return;
            Visible = false;
            OnParametersUpdated();
            VisibleChanged?.Invoke(false);
            OnClose?.Invoke();
        });
    }

    protected override void Update(ShadTheme t)
    {
        var color = Destructive ? t.Destructive : t.CardForeground;
        Show(RootNode, Visible);
        Show(_close, Closable);
        SetControlState(_close, SemanticsRole.Button, CloseLabel ?? Local("关闭", "Close"));
        Style(_close, s => s.Width(20).Height(20).AlignCenter().JustifyCenter().Color(color).FontSize(16));
        Style(RootNode, s => s.FlexRow().Gap(8).Padding(t.Metrics.AlertY, t.Metrics.AlertX)
            .BorderRadius(t.Sharp ? 0 : t.Filled ? t.Radius * 1.8f : t.Radius)
            .Background(t.Card).Border(1, t.Border).Color(color));
        Style(_body, s => s.FlexColumn().Gap(t.Editorial ? 4 : 2).FlexGrow(1));
        UpdateText(_icon, Icon);
        UpdateText(_title, Title);
        if (!_title.IsNone) Style(_title, s => s.FontSize(t.Metrics.Text).FontWeight(t.LabelWeight).Color(color));
        if (!_description.IsNone)
        {
            UpdateText(_description, Description);
            Style(_description, s => s.FontSize(t.Metrics.Text).Color(Destructive ? color : t.MutedForeground));
        }
    }
}

public abstract class ShadTextContent : ShadComponent
{
    public string Text { get; set; } = "";

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables) =>
        MountSlot(ref ctx, root, ref disposables);
}

public sealed class Badge : ShadTextContent
{
    public Variant Variant { get; set; }

    protected override void Update(ShadTheme t)
    {
        var (background, color, border) = Button.VariantColors(t, Variant, false);
        if (!HasSlot()) Arena.SetText(RootNode, t.Caption(Text));
        Style(RootNode, s =>
        {
            s.FlexRow().JustifyCenter().AlignCenter().Height(20).FontSize(t.CaptionSize).FontWeight(t.LabelWeight);
            if (t.Editorial)
            {
                s.Color(Variant == Variant.Destructive ? t.Destructive : t.Foreground);
                s.Declaration.LetterSpacing = 1;
                return;
            }
            s.Padding(0, 8).BorderRadius(t.Sharp ? 0 : 10).Background(background).Color(color);
            if (border) s.Border(1, t.Border);
        });
    }
}

public sealed class Kbd : ShadTextContent
{
    protected override void Update(ShadTheme t)
    {
        if (!HasSlot()) Arena.SetText(RootNode, Text);
        Style(RootNode, s => s.FlexRow().JustifyCenter().AlignCenter()
            .Height(t.Editorial || t.Style == ShadStyle.Luma ? 22 : 20).Padding(0, 5)
            .BorderRadius(t.Sharp ? 0 : t.Filled ? t.Radius : t.Radius * 0.6f)
            .Background(t.Muted).Color(t.MutedForeground).FontSize(t.Style == ShadStyle.Mira ? 10 : 12).FontWeight(500));
    }
}

public sealed class Label : ShadTextContent
{
    public string? For { get; set; }
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        base.Compose(ref ctx, root, ref d);
        Arena.AddEventListener(root, EventKind.Click, e =>
        {
            if (For != null) FocusControl(For);
        });
    }
    public bool Muted { get; set; }
    protected override ElementTag Tag => HasSlot() ? ElementTag.Div : ElementTag.Text;

    protected override void Update(ShadTheme t)
    {
        if (!HasSlot()) Arena.SetText(RootNode, Muted ? Text : t.Caption(Text));
        Style(RootNode, s => s.FontSize(Muted ? t.Metrics.Text : t.LabelSize)
            .FontWeight(Muted ? 400 : t.LabelWeight).Color(Muted ? t.MutedForeground : t.Foreground));
    }
}

public sealed class Separator : ShadComponent
{
    public bool Vertical { get; set; }

    protected override void Update(ShadTheme t) => Style(RootNode, s =>
    {
        s.Background(t.Border);
        if (Vertical) s.Width(1).Height(CssLength.Percent(100));
        else s.Height(1).Width(CssLength.Percent(100));
    });
}

public sealed class Progress : ShadComponent
{
    public Variant Status { get; set; }
    public Func<float, float, string>? GetValueLabel { get; set; }
    public Func<float, float, string>? GetValueText { get; set; }
    public float Value { get; set; }
    public float Max { get; set; } = 100;
    public bool ShowText { get; set; }
    private NodeId _track, _indicator, _label;

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag disposables)
    {
        var labeled = ShowText || HasSlot("text") || HasSlot("value");
        _track = labeled ? Child(ref ctx, root, "shad-progress-track") : root;
        _indicator = Child(ref ctx, _track, "shad-progress-indicator");
        MountSlot(ref ctx, _indicator, ref disposables);
        _label = Part(ref ctx, root, ref disposables, HasSlot("value") ? "value" : "text", ShowText ? "" : null, "shad-progress-text");
    }

    protected override void Update(ShadTheme t)
    {
        if (!float.IsFinite(Max) || Max <= 0) throw new ArgumentOutOfRangeException(nameof(Max));
        if (!float.IsFinite(Value)) throw new ArgumentOutOfRangeException(nameof(Value));
        var percent = Math.Clamp(Value / Max, 0, 1) * 100;
        var height = t.Metrics.ProgressHeight;
        var radius = t.Sharp ? 0 : height / 2;
        if (!_label.IsNone)
        {
            Style(RootNode, s => s.FlexRow().AlignCenter().Gap(8).FontSize(t.Metrics.Text).Color(t.Foreground));
            UpdateText(_label, GetValueLabel?.Invoke(Value, Max) ?? $"{percent:0}%");
        }
        Style(_track, s => s.FlexRow().FlexGrow(_label.IsNone ? 0 : 1).Height(height).BorderRadius(radius).Background(t.Muted));
        Style(_indicator, s => s.Height(height).Width(CssLength.Percent(percent)).BorderRadius(radius).Background(t.Status(Status)));
        SemanticsTree.SetSemantics(Arena, RootNode, new SemanticsOverride(SemanticsRole.Group, Value: GetValueText?.Invoke(Value, Max) ?? $"{percent:0.#}%"));
    }
}
