using WowUI.Core;

namespace shadcn;

public enum SlideAlign { Start, Center, End }

public partial class Carousel : ShadControl
{
    internal NodeId BarCore { get => Bar; set => Bar = value; }
    internal void ComposePagesCore(ref ComponentMountContext ctx, ref DisposableBag d) => ComposePages(ref ctx, ref d);
    internal NodeId IndicatorCore { get => Indicator; set => Indicator = value; }
    internal void MoveCore(int delta) => Move(delta);
    internal NodeId NextCore { get => Next; set => Next = value; }
    internal NodeId PanelCore { get => Panel; set => Panel = value; }
    internal NodeId PreviousCore { get => Previous; set => Previous = value; }
    internal void ShowPageCore(ShadTheme t) => ShowPage(t);
    internal void BaseCarouselOnMounted() => base.OnMounted();

    public int Index { get; set; }
    public int Count { get; set; }
    public bool Loop { get; set; }
    public bool Vertical { get; set; }
    public bool Controls { get; set; } = true;
    public bool WatchDrag { get; set; } = true;
    public float DragThreshold { get; set; } = 48;
    public int SlidesToScroll { get; set; } = 1;
    public int SlidesInView { get; set; } = 1;
    public SlideAlign Align { get; set; } = SlideAlign.Center;
    public bool ContainScroll { get; set; } = true;
    public bool DragFree { get; set; }
    public bool SkipSnaps { get; set; }
    public bool RightToLeft { get; set; }
    public bool Active { get; set; } = true;
    public float Duration { get; set; } = 25;
    public bool WatchFocus { get; set; } = true;
    public int[] VisibleIndices { get; internal set; } = [];
    public float SlidePosition => logic.slidePosition(this);
    internal int DirectionSign => logic.directionSign(this);
    public string? PreviousLabel { get; set; }
    public string? NextLabel { get; set; }
    public Action<Carousel>? InitApi { get; set; }
    public void Forward() =>
        logic.forward(this);
    public void Back() =>
        logic.back(this);
    public Action<int>? IndexChanged { get; set; }

    protected override ElementTag Tag => logic.tag(this);
    protected NodeId Panel, Previous, Indicator, Next, Bar;

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);

    protected override void OnMounted() =>
        logic.onMounted(this);
    protected virtual void ComposePages(ref ComponentMountContext ctx, ref DisposableBag d) =>
        logic.composePages(this, ref ctx, ref d);

    internal int Capacity => logic.capacity(this);
    internal float Alignment => logic.alignment(this);
    internal float Stride => logic.stride(this);

    protected virtual void ShowPage(ShadTheme t) =>
        logic.showPage(this, t);
    public void ScrollTo(int next) =>
        logic.scrollTo(this, next);

    protected virtual void Move(int delta) =>
        logic.move(this, delta);

    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
}

public sealed partial class Questionnaire : Carousel
{
    internal void BaseQuestionnaireCompose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        base.Compose(ref ctx, root, ref d);
    internal void BaseQuestionnaireMove(int delta) => base.Move(delta);
    internal void BaseQuestionnaireOnMounted() => base.OnMounted();
    internal void BaseQuestionnaireUpdate(ShadTheme t) => base.Update(t);

    public Func<int, bool>? Validate { get; set; }
    public bool NoValidate { get; set; }
    public bool ShowProgress { get; set; } = true;
    public bool Shortcuts { get; set; }
    public bool LetterShortcuts { get; set; }
    public string? SubmitLabel { get; set; }
    public string? SkipLabel { get; set; }
    public int[] RequiredItems { get; set; } = [];
    public int[] DisabledItems { get; set; } = [];
    public int[] DefaultSkipped { get; set; } = [];
    public string[] Errors { get; set; } = [];
    public Action? OnSubmit { get; set; }
    public Action? OnReset { get; set; }
    public Action<int>? OnInvalid { get; set; }
    public Action<int, bool>? SkippedChanged { get; set; }
    public Action<int, bool>? StatusChanged { get; set; }
    public bool IsSkipped(int index) =>
        logic.isSkipped(this, index);
    public int[] InvalidItems { get; set; } = [];
    public void SetSkipped(int index, bool skipped) =>
        logic.setSkipped(this, index, skipped);

    protected override void ComposePages(ref ComponentMountContext ctx, ref DisposableBag d) =>
        logic.composePages(this, ref ctx, ref d);

    protected override void ShowPage(ShadTheme t) =>
        logic.showPage(this, t);

    public Action<int, bool>? AnswerChanged { get; set; }

    protected override void OnMounted() =>
        logic.onMounted(this);

    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        logic.compose(this, ref ctx, root, ref d);

    public void Reset() =>
        logic.reset(this);

    public void Skip() =>
        logic.skip(this);
    protected override void Move(int delta) =>
        logic.move(this, delta);

    protected override void Update(ShadTheme t) =>
        logic.update(this, t);
}
