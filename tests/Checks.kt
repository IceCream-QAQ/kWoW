package checks

import WowUI.Core.EventKind
import WowUI.Core.NodeArena
import WowUI.Core.NodeId
import WowUI.Core.KeyModifiers
import WowUI.Core.VirtualKey
import WowUI.Desktop.WowUIDesktopSession
import WowUI.Layout.LayoutStyleTable
import samples.Counter
import samples.Todo
import wowui.kotlin.*
import wowui.kotlin.hosting.headless

fun NodeArena.find(root: NodeId, id: String): NodeId {
    if (GetDebugName(root) == id) return root
    var child = GetTopology(root).FirstChild
    while (!child.IsNone) {
        val match = find(child, id)
        if (!match.IsNone) return match
        child = GetTopology(child).NextSibling
    }
    return NodeId.None
}

fun WowUIDesktopSession.element(id: String): NodeId {
    val result = Arena.find(Context.Root, id)
    check(!result.IsNone) { "Missing node #$id" }
    return result
}

fun WowUIDesktopSession.click(id: String) {
    val box = Arena.GetBoxModel(element(id)).BorderBox
    check(box.Width > 0 && box.Height > 0) { "No hit area for #$id" }
    val x = box.X + box.Width / 2f
    val y = box.Y + box.Height / 2f
    Input.OnPointerDown(x, y)
    Input.OnPointerUp(x, y)
    RenderFrame(16.0)
}

private fun counter() {
    val screen = Counter()
    headless(screen, 380, 320) {
        val value = element("value")
        check(Arena.GetText(value) == "0")
        check(Arena.GetBoxModel(screen.RootNode).Padding.Top == 26f)
        click("plus")
        check(Arena.GetText(value) == "1")
        Arena.DispatchEvent(Arena.find(screen.RootNode, "minus"), EventKind.Click)
        Arena.DispatchEvent(Arena.find(screen.RootNode, "minus"), EventKind.Click)
        RenderFrame(16.0)
        check(Arena.GetText(value) == "-1")
        check(Arena.GetVisualStyle(value).TextColorRgba == Color.red.native.Packed)
        Arena.DispatchEvent(Arena.find(screen.RootNode, "reset"), EventKind.Click)
        RenderFrame(16.0)
        check(Arena.GetText(value) == "0" && screen.builds == 1)
    }
    check(screen.RootNode.IsNone)
}

private fun todo() {
    headless(Todo(), 600, 440) {
        val summary = element("summary")
        check(Arena.GetText(summary) == "已完成 1 / 3")
        check(LayoutStyleTable.GetStyle(Arena, element("tasks")).IsScrollableY)
        check(!Arena.IsFocusable(element("add")))
        click("draft")
        Input.OnTextInput("  装好相机  ")
        RenderFrame(16.0)
        check(Arena.GetText(element("draft")) == "  装好相机  ")
        check(Arena.IsFocusable(element("add")))
        Input.OnVirtualKeyDown(VirtualKey.Enter, KeyModifiers.None)
        RenderFrame(16.0)
        check(Arena.GetText(element("title-4")) == "装好相机")
        check(Arena.GetText(element("draft")) == "")
        val first = element("task-1")
        val y = Arena.GetBoxModel(first).BorderBox.Y
        click("toggle-1")
        check(Arena.GetText(summary) == "已完成 2 / 4")
        click("remove-1")
        val confirm = element("delete-1")
        click("reverse")
        check(first == element("task-1") && confirm == element("delete-1"))
        check(Arena.GetBoxModel(first).BorderBox.Y > y)
        click("delete-1")
        check(!Arena.IsAlive(first) && !Arena.IsAlive(confirm))
        check(Arena.GetText(summary) == "已完成 1 / 3")
        for (i in 2..4) {
            click("remove-$i")
            click("delete-$i")
        }
        check(Arena.GetText(element("empty")) == "清单已空")
    }
}

fun main(args: Array<String>) {
    if (args.firstOrNull() == "--capture-shadcn") {
        require(args.size >= 2) { "Usage: Tests --capture-shadcn <directory> [component ...]" }
        captureShadcn(args[1], args.drop(2))
        return
    }
    if (args.firstOrNull() == "--desktop") {
        require(args.size == 1 || (args.size == 3 && args[1] == "--renderer"))
        desktopGalleryChecks(args.getOrNull(2))
        desktopShadcnChecks(args.getOrNull(2))
        return
    }
    require(args.isEmpty()) { "Usage: Tests [--desktop [--renderer gpu|impeller] | --capture-shadcn <directory> [component ...]]" }
    counter()
    todo()
    componentChecks()
    layoutChecks()
    windowChecks()
    catalogChecks()
    moduleChecks()
    shadcnChecks()
    antDesignChecks()
    println("kWoW checks passed")
}
