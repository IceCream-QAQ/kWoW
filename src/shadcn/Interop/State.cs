// The metadata-only build excludes these fields so that Kotlin can compile against
// the host types before its per-instance state classes are available.
namespace shadcn;

partial class Alert { private readonly impl.AlertState logic = new(); }
partial class Attachment { private readonly impl.AttachmentState logic = new(); }
partial class Avatar { private readonly impl.AvatarState logic = new(); }
partial class Button { private readonly impl.ButtonState logic = new(); }
partial class Card { private readonly impl.CardState logic = new(); }
partial class Checkbox { private readonly impl.CheckboxState logic = new(); }
partial class CodeBlock { private readonly impl.CodeBlockState logic = new(); }
partial class ConfigProvider { private readonly impl.ConfigProviderState logic = new(); }
partial class MessageScroller { private readonly impl.MessageScrollerState logic = new(); }
partial class Progress { private readonly impl.ProgressState logic = new(); }
partial class ResizablePanelGroup { private readonly impl.ResizablePanelGroupState logic = new(); }
partial class ScrollArea { private readonly impl.ScrollAreaState logic = new(); }
partial class ShadComponent { private readonly impl.ComponentState lifecycle = new(); }
partial class Skeleton { private readonly impl.SkeletonState logic = new(); }
partial class Spinner { private readonly impl.SpinnerState logic = new(); }
partial class SummaryRow { private readonly impl.ItemState logic = new(); }
partial class Switch { private readonly impl.SwitchState logic = new(); }
partial class TokenStyle { private readonly impl.TokenStyleState logic = new(); }
partial class Watermark { private readonly impl.WatermarkState logic = new(); }
