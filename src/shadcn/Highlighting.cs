using WowUI.Controls;

namespace shadcn;

/// <summary>Applies token-level declarations from a Shiki highlighter without evaluating markup.</summary>
public sealed partial class TokenStyle
{
    public void Set(string name, string value) => logic.set(name, value);
    internal void Apply(InlineStyleBuilder style, bool dark) => logic.apply(style, dark);
}
