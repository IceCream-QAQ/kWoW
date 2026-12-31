using System.Globalization;
using WowUI.Core;

namespace shadcn;

/// <summary>Shortcut editor for structured text inputs. The editable value stays in ISO/hex form.</summary>
internal sealed class InputPicker(ShadTextField field) : Popup
{
    internal readonly ShadTextField owner = field;
    internal void BaseInputPickerCompose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        base.Compose(ref ctx, root, ref d);

    internal static readonly CultureInfo Invariant = CultureInfo.InvariantCulture;
    internal bool DatePart => impl.InputPickerKt.inputPickerDatePart(this);
    internal bool Clock => impl.InputPickerKt.inputPickerClock(this);
    protected override bool ShowTrigger => impl.InputPickerKt.inputPickerShowTrigger(this);
    protected override float PopupWidth => impl.InputPickerKt.inputPickerPopupWidth(this);
    protected override float PopupHeight => impl.InputPickerKt.inputPickerPopupHeight(this);
    protected override void Compose(ref ComponentMountContext ctx, NodeId root, ref DisposableBag d) =>
        impl.InputPickerKt.inputPickerCompose(this, ref ctx, root, ref d);
    protected override void DrawTrigger(ShadTheme theme) =>
        impl.InputPickerKt.inputPickerDrawTrigger(this, theme);

    protected override void BuildPanel(ref ComponentMountContext ctx, NodeId panel, ref DisposableBag d) =>
        impl.InputPickerKt.inputPickerBuildPanel(this, ref ctx, panel, ref d);
}
