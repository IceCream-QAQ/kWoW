using WowUI.Core;

namespace shadcn;

// A fixed row pool keeps the 1..9999 year picker as cheap to mount as a short list.
internal sealed partial class CalendarYears : Select
{

    internal const int RowHeight = 28;
    internal const int PoolSize = 16;
    internal void SetRange(int min, int max) =>
        logic.setRange(this, min, max);

    protected override void BuildPanel(ref ComponentMountContext ctx, NodeId panel, ref DisposableBag d) =>
        logic.buildPanel(this, ref ctx, panel, ref d);
    protected override void DrawPanel(ShadTheme t) =>
        logic.drawPanel(this, t);
}
