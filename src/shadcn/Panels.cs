using WowUI.Controls;
using WowUI.Core;

namespace shadcn;

public sealed class PanelSpec
{
    public float Min { get; set; }
    public float Max { get; set; } = float.MaxValue;
    public float Initial { get; set; }
    public bool Pixels { get; set; }
    public bool Collapsible { get; set; }
    public float CollapsedSize { get; set; }
    public bool Collapsed { get; set; }
    public bool CollapseControlled { get; set; }
    public Action<bool>? Changed { get; set; }
    public float HitMargin { get; set; }
    public int TabIndex { get; set; }
    public Action<InlineStyleBuilder>? HandleStyle { get; set; }
    internal float Handle => 8 + Math.Max(0, HitMargin) * 2;
    internal float Saved;
    internal bool WasCollapsed;
}

public sealed partial class ResizablePanelGroup
{
    // The public vector uses each pane's declared unit. All constraints and drag distances
    // are resolved in one coordinate system, excluding the space occupied by handles.
    public PanelSpec[] Panes { get; set; } = [];
    public float[] RequestedLayout { get; set; } = [];

    internal void ComposePanes(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.composePanes(this, ref ctx, root, ref d);

    protected override void OnMounted() =>
        logic.onMounted(this);

    public void SetCollapsed(int index, bool collapsed) =>
        logic.setCollapsed(this, index, collapsed);

    public void MoveHandle(int index, float delta) =>
        logic.moveHandle(this, index, delta);

    internal void UpdatePanes(ShadTheme t) =>
        logic.updatePanes(this, t);
}
