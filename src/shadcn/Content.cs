using WowUI.Core;
using WowUI.Controls;
using WowUI.Layout;
using WowUI.Platform.Abstractions;
using WowUI.Rendering.Abstractions;
using WowUI.Style;

namespace shadcn;

public enum TypographyVariant { P, H1, H2, H3, H4, Lead, Large, Small, Muted, Code, Blockquote }

public sealed class Typography : ShadTextContent
{
    public TokenStyle? Token { get; set; }
    public TypographyVariant Variant { get; set; }
    protected override ElementTag Tag => HasSlot() ? ElementTag.Div : ElementTag.Text;
    protected override void Update(ShadTheme t)
    {
        if (!HasSlot()) Arena.SetText(RootNode, Text);
        var (size, weight) = Variant switch
        {
            TypographyVariant.H1 => (36, 800), TypographyVariant.H2 => (30, 600),
            TypographyVariant.H3 => (24, 600), TypographyVariant.H4 => (20, 600),
            TypographyVariant.Lead => (20, 400), TypographyVariant.Large => (18, 600),
            TypographyVariant.Small => (13, 500), TypographyVariant.Code => (13, 600), _ => (14, 400)
        };
        Style(RootNode, s =>
        {
            s.FontWeight(weight).FontSize(size).LineHeight(1.45f)
                .Color(Variant is TypographyVariant.Muted or TypographyVariant.Lead ? t.MutedForeground : t.Foreground);
            if (Token != null)
            {
                s.FontFamily("Menlo, Consolas, monospace").FontSize(t.Metrics.Text);
                Token.Apply(s, t.IsDark);
                return;
            }
            if (Variant == TypographyVariant.Code)
                s.FontFamily("Menlo, Consolas, monospace").Padding(3, 6).BorderRadius(4).Background(t.Muted);
            if (Variant == TypographyVariant.Blockquote)
            {
                s.Padding(4, 12).BorderColor(t.Border);
                s.Declaration.Border = new EdgeInsets(0, 0, 0, 3);
            }
        });
    }
}

public sealed class Avatar : ShadComponent
{
    public string? Src { get; set; }
    public string Fallback { get; set; } = "";
    public float Size { get; set; } = 36;
    public string? Alt { get; set; }
    public int DelayMs { get; set; }
    public ImageFit Fit { get; set; } = ImageFit.Cover;
    public PartAttributes ImageAttributes { get; } = new();
    public string? SrcSet { get; set; }
    public float SourceWidth { get; set; }
    public Func<string, string?>? ResolveSource { get; set; }
    public Action? LoadedImage { get; set; }
    public Action? ImageError { get; set; }
    private float _lastScale, _lastWidth;
    private float DisplayWidth => SourceWidth > 0 ? SourceWidth :
        !RootNode.IsNone && Arena != null && Arena.GetBoxModel(RootNode).ContentBox.Width is > 0 and var actual ? actual : Size;
    public string? SourceFor(float scale)
    {
        var fallback = Src;
        if (string.IsNullOrWhiteSpace(SrcSet)) return fallback;
        var candidates = new List<(float Density, string Source)>();
        var widths = false;
        foreach (var part in SrcSet.Split(',', StringSplitOptions.TrimEntries | StringSplitOptions.RemoveEmptyEntries))
        {
            var fields = part.Split(' ', StringSplitOptions.RemoveEmptyEntries);
            var descriptor = fields.Length == 1 ? "1x" : fields[^1];
            if (descriptor[^1] is not ('x' or 'w') || !float.TryParse(descriptor[..^1], System.Globalization.NumberStyles.Float,
                System.Globalization.CultureInfo.InvariantCulture, out var density) || !float.IsFinite(density) || density <= 0) continue;
            if (descriptor[^1] == 'w') { density /= Math.Max(1, DisplayWidth); widths = true; }
            candidates.Add((density, fields[0]));
        }
        if (!widths && fallback != null && candidates.All(v => v.Density != 1)) candidates.Add((1, fallback));
        var sorted = candidates.OrderBy(c => c.Density).ToArray();
        return sorted.FirstOrDefault(c => c.Density >= scale).Source ?? sorted.LastOrDefault().Source ?? fallback;
    }
    public Action<InlineStyleBuilder>? ImageStyle { get; set; }
    public Action<string>? LoadingStatusChange { get; set; }
    private double _remaining;
    private NodeId _fallback, _image;
    private string? _source;
    private ImageFit _fit = ImageFit.Cover;
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        _fallback = Part(ref ctx, root, ref d, "fallback", Fallback, Key("fallback"), true);
        _image = Child(ref ctx, root, ImageAttributes.Id ?? Key("image"), ElementTag.Image);
        ImageAttributes.Attach(Arena, _image, ref d);
        _source = null;
        Show(_image, false);
    }
    protected override void OnMounted()
    {
        base.OnMounted();
        WatchFrames(ms => { _remaining -= ms; if (_remaining <= 0) Show(_fallback, true); }, () => _remaining > 0);
        WatchFrames(_ => OnParametersUpdated(), () => !string.IsNullOrWhiteSpace(SrcSet) &&
            (_lastScale != Window?.ScaleFactor || Math.Abs(DisplayWidth - _lastWidth) > 0.1f));
    }
    private void Loaded(bool loaded)
    {
        if (RootNode.IsNone) return;
        _remaining = 0;
        Show(_fallback, !loaded);
        Show(_image, loaded);
        if (loaded) LoadedImage?.Invoke(); else ImageError?.Invoke();
        LoadingStatusChange?.Invoke(loaded ? "loaded" : "error");
    }
    protected override void Update(ShadTheme t)
    {
        Style(RootNode, s => s.Width(Size).Height(Size).AlignCenter().JustifyCenter()
            .Background(t.Muted).Color(t.Foreground).BorderRadius(Size / 2).FontSize(Size * 0.39f).FontWeight(500));
        Style(_image, s => { s.Width(Size).Height(Size).BorderRadius(Size / 2); ImageStyle?.Invoke(s); ImageAttributes.Customize(s); });
        UpdateText(_fallback, Fallback);
        SemanticsTree.SetSemantics(Arena, RootNode, new SemanticsOverride(SemanticsRole.Text, Alt ?? Fallback));
        _lastScale = Window?.ScaleFactor ?? 1;
        _lastWidth = DisplayWidth;
        var source = SourceFor(_lastScale);
        if (source != null && ResolveSource != null) source = ResolveSource(source);
        if (_source == source && _fit == Fit) return;
        _fit = Fit;
        _source = source;
        _remaining = string.IsNullOrEmpty(source) ? 0 : DelayMs;
        Show(_image, false);
        Show(_fallback, _remaining <= 0);
        LoadingStatusChange?.Invoke(string.IsNullOrEmpty(source) ? "idle" : "loading");
        NodeImageBinding.BindSource(Arena, _image, source, Fit, onLoaded: (_, _) => { if (source == _source) Loaded(true); }, onError: () => { if (source == _source) Loaded(false); });
    }
    protected override void OnUnmounting()
    {
        NodeImageBinding.Unbind(Arena, _image);
        base.OnUnmounting();
    }
}

public sealed class Skeleton : ShadComponent
{
    public float Height { get; set; } = 20;
    public bool Circle { get; set; }
    public bool Animate { get; set; } = true;
    private double _time;
    protected override void OnMounted()
    {
        base.OnMounted();
        WatchFrames(ms => { _time += ms; OnParametersUpdated(); }, () => Animate);
    }
    protected override void Update(ShadTheme t) => Style(RootNode, s =>
    {
        s.Height(Height).BorderRadius(Circle ? Height / 2 : t.ControlRadius).Background(t.Muted)
            .Opacity(Animate ? 0.75f + 0.25f * (float)Math.Cos(_time / 280) : 1);
        if (Circle) s.Width(Height);
    });
}

public sealed class Spinner : ShadComponent
{
    public float Size { get; set; } = 18;
    public string Label { get; set; } = "";
    private LucideIcon _arc = null!;
    private NodeId _label;
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        _arc = MountIcon(ref ctx, root, ref d, "loader", LucideLoaderCircle.Data, Size);
        _label = Part(ref ctx, root, ref d, "text", Label.Length == 0 ? null : Label, Key("label"));
    }
    protected override void Update(ShadTheme t)
    {
        Style(RootNode, s => s.FlexRow().AlignCenter().Gap(7).Color(t.Foreground).FontSize(14));
        UpdateText(_label, Label);
        _arc.Size = Size;
        _arc.Spin = !Hidden;
        SemanticsTree.SetSemantics(Arena, RootNode, new SemanticsOverride(SemanticsRole.Text,
            Label.Length == 0 ? Local("加载中", "Loading") : Label));
    }
}

public sealed class CodeBlock : ShadControl
{
    public string Code { get; set; } = "";
    public string Title { get; set; } = "";
    public bool LineNumbers { get; set; }
    public int StartLine { get; set; } = 1;
    public bool Wrap { get; set; }
    public bool CopyButton { get; set; } = true;
    public bool Muted { get; set; }
    public Size Size { get; set; }
    public string? Header { get; set; }
    public string? Footer { get; set; }
    public string? Actions { get; set; }
    public string[]? Lines { get; set; }
    public bool Destructive { get; set; }
    public string[] LineVariants { get; set; } = [];
    private string Source => Lines == null ? Code : string.Join("\n", Lines);
    private NodeId _footer, _actions;
    private NodeId[]? _lines;
    public Action? OnCopy { get; set; }
    private NodeId _header, _title, _copy, _body;
    private double _copied;
    protected override ElementTag Tag => ElementTag.Div;
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        _header = Child(ref ctx, root, Key("header"));
        _title = Part(ref ctx, _header, ref d, HasSlot("header") ? "header" : "title", Header ?? Title, Key("title"));
        _actions = Part(ref ctx, _header, ref d, "actions", Actions, Key("actions"));
        if (_actions.IsNone && CopyButton)
            _copy = ActionNode(ref ctx, _header, "copy", "", () =>
            {
                if (InputServicesAmbient.TryGetClipboard(Arena)?.SetText(Source) != true) return;
                _copied = 1500;
                OnParametersUpdated();
                OnCopy?.Invoke();
            });
        if (HasSlot()) _body = Part(ref ctx, root, ref d, "default", null, Key("code"));
        else if (Lines != null)
        {
            _body = Child(ref ctx, root, Key("code"));
            _lines = new NodeId[Lines.Length];
            for (var i = 0; i < Lines.Length; i++)
                _lines[i] = Part(ref ctx, _body, ref d, $"line-{i}", Lines[i], Key($"line-{i}"));
        }
        else _body = ctx.CreateText(root, Code, Key("code"));
        _footer = Part(ref ctx, root, ref d, "footer", Footer, Key("footer"));
    }
    protected override void OnMounted()
    {
        base.OnMounted();
        WatchFrames(ms => { _copied -= ms; if (_copied <= 0) OnParametersUpdated(); }, () => _copied > 0);
    }
    protected override void Update(ShadTheme t)
    {
        Style(RootNode, s => s.FlexColumn().Gap(8).Padding(12).BorderRadius(t.Radius).Border(1, Destructive ? t.Destructive : t.Border)
            .Background(Muted ? t.Muted : t.Card).Color(t.CardForeground));
        Style(_header, s => s.FlexRow().AlignCenter().Gap(8));
        UpdateText(_title, Header ?? Title);
        UpdateText(_footer, Footer);
        UpdateText(_actions, Actions);
        Show(_header, !_copy.IsNone || HasSlot("title") || HasSlot("header") || Title.Length > 0 || Header != null || !_actions.IsNone);
        Style(_title, s => s.FlexGrow(1).FontSize(13).Color(t.MutedForeground));
        if (!_copy.IsNone)
        {
            Arena.SetText(_copy, _copied > 0 ? Local("已复制", "Copied") : Local("复制", "Copy"));
            ActionStyle(_copy, outline: true);
        }
        string Line(string line, int i) => LineNumbers ? $"{i + StartLine,3}    {line}" : line;
        if (_lines != null && Lines != null)
        {
            for (var i = 0; i < _lines.Length; i++)
            {
                UpdateText(_lines[i], Line(Lines[i], i));
                if (i < LineVariants.Length)
                {
                    var color = LineVariants[i] switch
                    {
                        "added" => t.Status(Variant.Success).WithAlpha(0.12f),
                        "removed" => t.Destructive.WithAlpha(0.12f),
                        "highlighted" => t.Accent,
                        _ => default
                    };
                    Style(_lines[i], s => s.FlexRow().AlignCenter().Background(color));
                }
            }
        }
        else UpdateText(_body, string.Join("\n", Code.Split('\n').Select(Line)));
        Style(_body, s =>
        {
            s.FlexColumn().FontFamily("Menlo, Consolas, monospace").FontSize(Size == Size.Sm ? 12 : 14).LineHeight(1.55f);
            s.Declaration.WhiteSpace = Wrap ? CssWhiteSpace.PreWrap : CssWhiteSpace.Pre;
        });
        if (!Wrap) Scroll(_body, true);
    }
}

public enum MediaVariant { Default, Icon, Image }

public abstract class SummaryRow : ShadComponent
{
    public string? Title { get; set; }
    public string? Description { get; set; }
    public string? Media { get; set; }
    public string? Header { get; set; }
    public string? Content { get; set; }
    public string? Footer { get; set; }
    public Size Size { get; set; }
    public bool Vertical { get; set; }
    public bool Muted { get; set; }
    public bool IconMedia { get; set; }
    public MediaVariant MediaVariant { get; set; }
    private bool _imageMedia;
    private string? _source;
    private NodeId _header, _content, _footer;
    public string? Actions { get; set; }
    public bool Outline { get; set; }
    protected virtual bool Centered => false;
    protected virtual string MediaSlot => "media";
    protected virtual string ActionSlot => "actions";
    private NodeId _media, _body, _title, _description, _actions;

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        _imageMedia = MediaVariant == MediaVariant.Image && !HasSlot(MediaSlot);
        _source = null;
        _media = _imageMedia ? Child(ref ctx, root, Key("media"), ElementTag.Image)
            : Part(ref ctx, root, ref d, MediaSlot, Media, Key("media"));
        _body = Child(ref ctx, root, Key("body"));
        _header = Part(ref ctx, _body, ref d, "header", Header, Key("header"));
        _title = Part(ref ctx, _body, ref d, "title", Title, Key("title"));
        _description = Part(ref ctx, _body, ref d, "description", Description, Key("description"));
        _content = Part(ref ctx, _body, ref d, "content", Content, Key("content"), true);
        _footer = Part(ref ctx, _body, ref d, "footer", Footer, Key("footer"));
        _actions = Part(ref ctx, root, ref d, ActionSlot, Actions, Key("actions"));
    }

    protected override void Update(ShadTheme t)
    {
        Style(RootNode, s =>
        {
            if (Centered) s.FlexColumn().JustifyCenter().Padding(24);
            else (Vertical ? s.FlexColumn() : s.FlexRow()).Padding(Size == Size.Sm ? 8 : 12);
            if (Muted) s.Background(t.Muted);
            s.AlignCenter().Gap(12).Color(t.Foreground).BorderRadius(t.Radius);
            if (Outline) s.Border(1, t.Border);
        });
        Style(_body, s =>
        {
            s.FlexColumn().Gap(4);
            if (Centered) s.AlignCenter(); else s.FlexGrow(1);
        });
        UpdateText(_header, Header);
        UpdateText(_content, Content);
        UpdateText(_footer, Footer);
        if (_imageMedia)
        {
            var dimension = Size == Size.Sm ? 32 : 44;
            Style(_media, s => s.Width(dimension).Height(dimension).BorderRadius(t.ControlRadius));
            if (_source != Media)
            {
                _source = Media;
                NodeImageBinding.BindSource(Arena, _media, Media, ImageFit.Cover);
            }
        }
        else if ((IconMedia || MediaVariant == MediaVariant.Icon) && !_media.IsNone) Style(_media, s => s.FlexRow().AlignCenter().JustifyCenter().Width(36).Height(36).Background(t.Muted).BorderRadius(t.ControlRadius));
        UpdateText(_title, Title);
        UpdateText(_description, Description);
        if (!_imageMedia) UpdateText(_media, Media);
        UpdateText(_actions, Actions);
        TextStyle(_title, t.Foreground, Centered ? 17 : 14, 600);
        TextStyle(_description, t.MutedForeground, 13);
    }
    protected override void OnUnmounting()
    {
        if (_imageMedia) NodeImageBinding.Unbind(Arena, _media);
        base.OnUnmounting();
    }
}

public sealed class Empty : SummaryRow
{
    protected override bool Centered => true;
    protected override string MediaSlot => "icon";
    protected override string ActionSlot => "action";
}

public sealed class Item : SummaryRow { }

public sealed class Attachment : SummaryRow
{
    protected override PartAttributes RootAttributes => PreviewAttributes;
    public PartAttributes PreviewAttributes { get; } = new();
    protected override void CustomizePart(NodeId node, InlineStyleBuilder style)
    {
        if (node == RootNode) PreviewAttributes.Customize(style);
    }
    public bool Previewable { get; set; }
    public bool PreviewDisabled { get; set; }
    private bool CanPreview => Previewable && !PreviewDisabled && !PreviewAttributes.Inert;
    private string? _actionsOverride;
    private string? StateText => State switch
    {
        "uploading" => Local("上传中", "Uploading"),
        "processing" => Local("处理中", "Processing"),
        "done" => Local("已完成", "Done"),
        "error" => Local("失败", "Failed"),
        "idle" => null, _ => State
    };
    public Action? OnPreview { get; set; }
    public string? State { get; set; }
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d)
    {
        PreviewAttributes.Attach(Arena, root, ref d);
        _actionsOverride = Actions;
        Actions ??= StateText ?? "";
        base.Compose(ref ctx, root, ref d);
        Arena.AddEventListener(root, EventKind.Click, e => { if (CanPreview && !e.IsDefaultPrevented) OnPreview?.Invoke(); });
        Arena.AddEventListener(root, EventKind.KeyDown, e =>
        {
            if (!CanPreview || e.IsDefaultPrevented || (VirtualKey)e.KeyCode is not (VirtualKey.Enter or VirtualKey.Space)) return;
            e.PreventDefault();
            OnPreview?.Invoke();
        });
    }
    protected override void Update(ShadTheme t)
    {
        if (!HasSlot("actions")) Actions = _actionsOverride ?? StateText;
        base.Update(t);
        Arena.SetTabIndex(RootNode, CanPreview ? 0 : null);
        if (Previewable) SemanticsTree.SetSemantics(Arena, RootNode, new SemanticsOverride(SemanticsRole.Button,
            AriaLabel ?? Title, StateText, IsEnabled: CanPreview));
        PreviewAttributes.Apply(Arena, RootNode);
    }
}
