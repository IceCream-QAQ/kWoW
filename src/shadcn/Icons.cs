global using WowUI.Lucide.Icons;
using WowUI.Core;

namespace shadcn;

public abstract partial class ShadComponent
{
    // The parent owns hit testing, focus and the accessible name. Keep the path
    // at its intended size even if a long caption has to shrink.
    protected LucideIcon MountIcon(ref ComponentMountContext ctx, NodeId parent, ref DisposableBag d,
        string part, LucideIconData data, float size = 16, NodeId before = default)
    {
        var icon = ctx.MountChild(new LucideIcon { Icon = data, Size = size }, parent, ref d, before);
        var node = icon.RootNode;
        Arena.SetDebugName(node, Key(part));
        Arena.GetLayoutSpec(node).FlexShrink = 0;
        Arena.SetBoundaries(node, NodeBoundaryFlags.IgnoreHitTest);
        SemanticsTree.SetSemantics(Arena, node, new SemanticsOverride(IsHidden: true));
        return icon;
    }
}

public abstract partial class ShadControl
{
    protected NodeId IconAction(ref ComponentMountContext ctx, NodeId parent, ref DisposableBag d,
        string part, LucideIconData data, Action click, string? slot = null, float size = 16)
    {
        var button = ActionNode(ref ctx, parent, part, "", click);
        if (slot == null || !MountSlot(slot, ref ctx, button, ref d))
            MountIcon(ref ctx, button, ref d, $"{part}-icon", data, size);
        return button;
    }
}
