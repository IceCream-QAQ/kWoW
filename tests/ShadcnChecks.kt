package checks

import WowUI.Core.EventKind
import WowUI.Core.KeyModifiers
import WowUI.Core.SemanticsRole
import WowUI.Core.SemanticsTree
import WowUI.Core.VirtualKey
import WowUI.Desktop.WowUIDesktopSession
import WowUI.Lucide.Icons.LucideIcon
import WowUI.Lucide.Icons.LucidePlus
import WowUI.Platform.Abstractions.InMemoryImeBridge
import WowUI.Platform.Abstractions.InputServicesAmbient
import WowUI.Reactive.ReactiveScheduler
import WowUI.Style.NodeVectorPathSpec
import WowUI.Style.VectorPathTable
import kotlin.clr.byref
import samples.ShadcnDemo
import shadcn.Button as NativeButton
import shadcn.Input as NativeInput
import shadcn.kwow.*
import shadcn.kwow.Button
import wowui.kotlin.*
import wowui.kotlin.hosting.headless

internal fun WowUIDesktopSession.checkLucide(id: String, name: String) {
    val node = element(id)
    val mounted = Arena.MountedComponents
    val component = (0 until mounted.Count).map { mounted[it] }.filterIsInstance<LucideIcon>()
        .firstOrNull { it.RootNode == node }
    check(component?.Icon?.Name == name) { "$id should use Lucide $name" }
    var spec: NodeVectorPathSpec? = null
    check(checkNotNull(VectorPathTable.TryGetFor(Arena)).TryGet(Arena, node, byref(spec)))
    check(checkNotNull(spec).Layers.isNotEmpty() && Arena.GetText(node).isNullOrEmpty())
}

private fun WowUIDesktopSession.key(value: VirtualKey, modifiers: KeyModifiers = KeyModifiers.None) {
    Input.OnVirtualKeyDown(value, modifiers)
    RenderFrame(16.0)
}

private fun WowUIDesktopSession.shadThemeChecks() {
    check(ShadTheme.Light.Style == ShadStyle.Nova && ShadTheme.Dark.Style == ShadStyle.Nova)
    check(ShadTheme.Light.Color == ShadColor.Neutral && ShadTheme.Dark.BaseColor == ShadColor.Neutral)
    check(ShadTheme.Colors.size == 24 && ShadTheme.BaseColors.size == 7)
    val height = mapOf(
        ShadStyle.Nova to 32f, ShadStyle.Vega to 36f, ShadStyle.Maia to 36f, ShadStyle.Lyra to 32f,
        ShadStyle.Mira to 28f, ShadStyle.Luma to 36f, ShadStyle.Sera to 40f, ShadStyle.Rhea to 32f
    )
    check(ShadTheme.Styles.size == height.size)
    for (style in ShadTheme.Styles) {
        for (color in ShadTheme.Colors) {
            for (dark in listOf(false, true)) {
                val theme = shadTheme(style, color, dark)
                check(theme.Style == style && theme.Color == color && theme.IsDark == dark)
                check(theme.Primary.Packed != theme.PrimaryForeground.Packed)
                check(theme.Card.Packed != theme.CardForeground.Packed)
                check(theme.Charts.Chart1.Packed != theme.Charts.Chart5.Packed)
            }
        }
    }
    val editor = element("editor")
    val field = element("name")
    val save = element("save")
    click("name")
    key(VirtualKey.A, KeyModifiers.Control)
    Input.OnTextInput("春日散步")
    RenderFrame(16.0)
    click("palette")
    for (style in ShadTheme.Styles) {
        click("style-$style")
        check(Arena.GetBoxModel(save).BorderBox.Height == height.getValue(style)) { "Button height for $style" }
        check(element("editor") == editor && element("name") == field && Arena.GetText(field) == "春日散步")
    }
    click("style-Lyra")
    check(Arena.GetVisualStyle(editor).BorderRadius == 0f)
    click("color-Mist")
    click("color-Blue")
    val blue = shadTheme(ShadStyle.Lyra, ShadColor.Blue, false, ShadColor.Mist)
    check(blue.Primary.ToHex() == "#1447E6" && blue.BaseColor == ShadColor.Mist)
    check(Arena.GetVisualStyle(save).BackgroundRgba == blue.Primary.Packed)
    check(Arena.GetVisualStyle(editor).BorderColorRgba == blue.Border.Packed)
    click("theme")
    check(Arena.GetVisualStyle(save).BackgroundRgba == shadTheme(color = ShadColor.Blue, dark = true).Primary.Packed)
    click("reset-palette")
    click("palette")
    check(Arena.GetText(element("palette-name")) == "Nova · Neutral")
    check(Arena.GetVisualStyle(save).BackgroundRgba == ShadTheme.Dark.Primary.Packed)
    check(Arena.GetText(field) == "春日散步")
}

private fun WowUIDesktopSession.invitationChecks() {
    val editor = element("editor")
    val name = element("name")
    check(Arena.find(element("registration"), "shad-card-footer").IsNone)
    check(!Arena.find(editor, "shad-card-footer").IsNone)
    check(Arena.GetVisualStyle(editor).BackgroundRgba == ShadTheme.Light.Card.Packed)
    check(!Arena.IsFocusable(element("save")))
    click("theme")
    check(Arena.GetVisualStyle(editor).BackgroundRgba == ShadTheme.Dark.Card.Packed)
    check(Arena.GetVisualStyle(name).TextColorRgba == ShadTheme.Dark.Foreground.Packed)
    check(element("editor") == editor && element("name") == name)
    click("more-trigger")
    val toggle = element("waitlist")
    click("waitlist")
    check(SemanticsTree.ResolveNode(Arena, toggle, null).IsChecked == true)
    click("more-trigger")
    check(!Arena.IsAlive(toggle))
    click("more-trigger")
    check(SemanticsTree.ResolveNode(Arena, element("waitlist"), null).IsChecked == true)
    click("remind")
    check(SemanticsTree.ResolveNode(Arena, element("remind"), null).IsChecked == false)
    key(VirtualKey.Space)
    check(SemanticsTree.ResolveNode(Arena, element("remind"), null).IsChecked == true)
    check(Arena.IsFocusable(element("save")) && Arena.GetText(element("status")) == "未保存")
    click("undo")
    check(SemanticsTree.ResolveNode(Arena, element("waitlist"), null).IsChecked == false)
    check(!Arena.IsFocusable(element("undo")))

    click("name")
    key(VirtualKey.A, KeyModifiers.Control)
    val ime = InputServicesAmbient.TryGetImeBridge(Arena) as InMemoryImeBridge
    check(ime.IsTextInputActive)
    ime.SimulateCompositionStart()
    ime.SimulateCompositionUpdate("chun", 4)
    RenderFrame(16.0)
    check(Arena.GetText(name) == "chun" && !Arena.IsFocusable(element("save")))
    ime.SimulateCompositionCommit("春")
    ime.SimulateCompositionEnd()
    Input.OnTextInput("游🌳")
    key(VirtualKey.Backspace)
    check(Arena.GetText(name) == "春游")
    key(VirtualKey.Enter)
    check(Arena.GetText(element("status")) == "已保存")
    click("note")
    key(VirtualKey.A, KeyModifiers.Control)
    Input.OnTextInput("集合")
    key(VirtualKey.Enter)
    Input.OnTextInput("出发")
    RenderFrame(16.0)
    check(Arena.GetText(element("note")) == "集合\n出发")
    click("invite-1")
    check(!Arena.IsAlive(name) && !ime.IsTextInputActive)
    check(Arena.GetText(element("preview-title")) == "春游")
    key(VirtualKey.Left)
    check(Context.Focus.FocusedNode == element("invite-0"))
    check(Arena.GetText(element("note")) == "集合\n出发" && Arena.GetText(element("name")) == "春游")

    click("access-1")
    key(VirtualKey.Home)
    check(Context.Focus.FocusedNode == element("access-0"))
    check(SemanticsTree.ResolveNode(Arena, element("access-0"), null).IsChecked == true)
    val bar = Arena.GetBoxModel(element("signups")).BorderBox
    val fill = element("shad-progress-indicator")
    check(kotlin.math.abs(Arena.GetBoxModel(fill).BorderBox.Width / bar.Width - 0.6f) < 0.01f)
    val slider = Arena.GetBoxModel(element("limit")).BorderBox
    val y = slider.Y + slider.Height / 2f
    Input.OnPointerDown(slider.X + 4, y)
    Input.OnPointerMoved(slider.X + slider.Width * 0.52f, y)
    Input.OnPointerUp(slider.X + slider.Width * 0.52f, y)
    RenderFrame(16.0)
    check(Arena.GetText(element("capacity")) == "40 人")
    check(kotlin.math.abs(Arena.GetBoxModel(fill).BorderBox.Width / bar.Width - 0.45f) < 0.01f)
    key(VirtualKey.Right)
    check(Arena.GetText(element("capacity")) == "45 人")
    key(VirtualKey.End)
    check(Arena.GetText(element("capacity")) == "60 人")
    click("undo")
    check(Arena.GetText(element("capacity")) == "30 人")
}

private class BoundControls : View() {
    var disabled by state(true)
    var draft by state("")
    var count = 0
    lateinit var field: NativeInput
    lateinit var button: NativeButton

    override fun body() = ui {
        Input(::draft, placeholder = "Name").id("draft").disabled { disabled }.Ref { field = it }
        Button("Add", Variant.Destructive, onClick = { count++ }) {
            component(LucidePlus()).Configure { it.Size = 16f }
        }.id("submit").style { Height(42f) }.disabled { disabled }.Ref { button = it }
    }
}

fun shadcnChecks() {
    shadcnParityChecks()
    shadcnAdapterChecks()
    shadcnMemberChecks()
    shadcnApiChecks()
    shadcnGalleryChecks()
    val effects = ReactiveScheduler.Current.ActiveEffectsCount
    val demo = ShadcnDemo()
    headless(demo, 980, 676, configure = { shadcn { demo.palette() } }) { invitationChecks() }
    val themes = ShadcnDemo()
    headless(themes, 980, 920, configure = { shadcn { themes.palette() } }) { shadThemeChecks() }
    val probe = BoundControls()
    headless(probe) {
        check(Arena.GetText(probe.field.RootNode) == "Name")
        val submit = probe.button.RootNode
        check(Arena.GetBoxModel(submit).BorderBox.Height == 42f)
        check(SemanticsTree.ResolveNode(Arena, submit, null).Role == SemanticsRole.Button)
        Arena.DispatchEvent(submit, EventKind.Click)
        check(probe.count == 0 && !Arena.IsFocusable(submit))
        probe.disabled = false
        probe.draft = "Ada"
        RenderFrame(16.0)
        check(Arena.GetText(probe.field.RootNode) == "Ada" && Arena.IsFocusable(submit))
        click("submit")
        key(VirtualKey.Enter)
        check(probe.count == 2)
        click("draft")
        probe.disabled = true
        RenderFrame(16.0)
        check(InputServicesAmbient.TryGetImeBridge(Arena)?.IsTextInputActive == false)
        Input.OnTextInput("!")
        key(VirtualKey.Backspace)
        check(probe.draft == "Ada")
    }
    check(probe.field.RootNode.IsNone && probe.button.RootNode.IsNone)
    check(ReactiveScheduler.Current.ActiveEffectsCount == effects)
}
