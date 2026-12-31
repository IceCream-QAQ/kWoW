using WowUI.Core;

namespace shadcn;

public sealed partial class Slider : ShadControl
{
    public float Value { get; set; }
    public float Min { get; set; }
    public float Max { get; set; } = 100;
    public float Step { get; set; } = 1;
    public Action<float>? ValueChanged { get; set; }

    public float[]? Values { get; set; }
    public Action<float[]>? ValuesChanged { get; set; }
    public Action<float[]>? ValuesCommitted { get; set; }
    public Action<float>? ValueCommitted { get; set; }
    public bool Vertical { get; set; }
    public bool Inverted { get; set; }
    public int MinStepsBetweenThumbs { get; set; }
    public bool EdgeAlignment { get; set; }

    protected override ElementTag Tag => logic.tag(this);
    internal bool Reversed => logic.reversed(this);

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);

    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
}
