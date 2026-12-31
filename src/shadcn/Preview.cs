using WowUI.Controls;
using WowUI.Core;
using WowUI.Rendering.Abstractions;

namespace shadcn;

public sealed partial class Tour : Popup
{
    internal void BaseTourDrawPanel(ShadTheme t) => base.DrawPanel(t);
    internal void BaseTourOnMounted() => base.OnMounted();
    internal void BaseTourUpdate(ShadTheme t) => base.Update(t);

    public Tour() => logic.initializeDefaults(this);
    protected override bool ShowBackdrop => logic.showBackdrop(this);
    protected override byte BackdropAlpha => logic.backdropAlpha(this);
    public Action? OnFinish { get; set; }
    public string[] Targets { get; set; } = [];
    public string[] Steps { get; set; } = [];
    public int Step { get; set; }
    public Action<int>? StepChanged { get; set; }
    public string[] Titles { get; set; } = [];
    public Side[] Sides { get; set; } = [];

    protected override NodeId Anchor => logic.anchor(this);

    protected override void BuildPanel(ref ComponentMountContext ctx, NodeId panel, ref DisposableBag d) =>
        logic.buildPanel(this, ref ctx, panel, ref d);
    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
    protected override void OnMounted() =>
        logic.onMounted(this);

    protected override void DrawPanel(ShadTheme t) =>
        logic.drawPanel(this, t);
}

public sealed partial class ImageViewer : Popup
{
    internal bool BaseImageViewerShowTrigger => base.ShowTrigger;
    internal void BaseImageViewerCompose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        base.Compose(ref ctx, root, ref d);
    internal void BaseImageViewerDrawPanel(ShadTheme t) => base.DrawPanel(t);

    public string[] Images { get; set; } = [];
    public string[] ImageKeys { get; set; } = [];
    public string[] AltTexts { get; set; } = [];
    public int Index { get; set; }
    public Action<int>? IndexChanged { get; set; }
    public Action<string[]>? ImagesChanged { get; set; }
    public Action<string, int>? Removed { get; set; }
    public bool Editable { get; set; }
    public bool IsLoaded { get; internal set; }
    public bool LoadFailed { get; internal set; }
    public ImageFit Fit { get; set; } = ImageFit.None;

    protected override bool ShowTrigger => logic.showTrigger(this);
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);
    public void OpenAt(int index) =>
        logic.openAt(this, index);
    public bool ThumbnailButtons { get; set; }

    protected override bool ClickOpens => logic.clickOpens(this);
    public void RemoveCurrent() =>
        logic.removeCurrent(this);
    public float Zoom { get; internal set; } = 1;
    public int Rotation { get; internal set; }

    protected override OverlayKind Kind => logic.kind(this);
    public ImageViewer() => logic.initializeDefaults(this);

    public void Reset() =>
        logic.reset(this);
    protected override void BuildPanel(ref ComponentMountContext ctx, NodeId panel, ref DisposableBag d) =>
        logic.buildPanel(this, ref ctx, panel, ref d);

    protected override void DrawPanel(ShadTheme t) =>
        logic.drawPanel(this, t);
}
