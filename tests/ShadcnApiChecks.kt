package checks

import WowUI.Core.EventKind
import WowUI.Core.KeyModifiers
import WowUI.Core.SemanticsTree
import WowUI.Core.VirtualKey
import WowUI.Reactive.ReactiveScheduler
import shadcn.kwow.*
import shadcn.kwow.Button
import wowui.kotlin.*
import wowui.kotlin.Button as CoreButton
import wowui.kotlin.hosting.headless

private class SlotsAndValues : View() {
    var title by state("Ada")
    var changes = 0
    var clears = 0
    var clicks = 0
    var locked: Boolean
        get() = false
        set(value) { if (value) changes++ }
    lateinit var submit: shadcn.Button

    override fun body() = ui {
        VStack(spacing = 8) {
            Card(title = "unused", description = "Details", content = "unused", footer = "Saved") {
                Text("unused").id("unused-body")
            }.slot("title") { Text("Custom").id("custom-title") }
                .slot("actions") { Badge("Active").id("actions") }
                .slot("content") { Text("Slot").id("custom-body") }
            Card(title = "unused", description = "unused", header = "Header", content = "Plain").id("plain-card")
            Alert(title = "Notice", description = "unused") { Text("Default").id("default-alert") }
            Input(::title, prefix = "unused", suffix = "ID", bottom = "Required",
                showCount = true, clearable = true, onClear = { clears++ }).id("account")
                .slot("prefix") { Text("@").id("custom-prefix") }
            HStack(spacing = 12) {
                Button("Save") { clicks++ }.id("plain-button").Ref { submit = it }
                Button("Busy", loading = true) { clicks++ }.id("busy")
                CoreButton("Core") { clicks += 2 }.height(34).id("core")
            }
            Switch(defaultValue = true, label = "Updates", beforeChange = { _, current -> !current }).id("guarded")
            Checkbox(::locked, label = "Locked").id("locked")
            Checkbox(defaultValue = true, onUpdateModelValue = { changes++ }).id("local")
                .slot("label") { Text("Optional").id("custom-label") }
            Progress(35f, showText = true)
            Collapsible(defaultOpen = true, content = "Details").id("fold")
                .slot("trigger") { Text("Show").id("custom-trigger") }
        }.padding(12).fillWidth()
    }
}

private class Collections : View() {
    var selected by state("team")
    var plan by state(30)
    var changes = 0

    override fun body() = ui {
        VStack(spacing = 12) {
            Tabs(::selected, items = listOf(
                TabItem("team", "Team", content = "Team panel"),
                TabItem("hidden", "Hidden", disabled = true),
                TabItem("me", "Me", content = "My panel")
            ), renderLabel = { item -> Text(item.label).id("label-${item.value}") },
                renderContent = { item -> Text(item.content ?: "").id("panel-${item.value}") }).id("tabs")
            RadioGroup(::plan, onUpdateModelValue = { changes++ }) {
                RadioButton(10, "Free")
                RadioButton(20, "Disabled", disabled = true)
                RadioButton(30, "Pro")
            }.id("plans")
            Tabs(defaultValue = 2) {
                TabPane(1, "A") { Text("A").id("first") }
                TabPane(2, "B") { Text("B").id("second") }
            }.id("local-tabs")
        }.padding(12).fillWidth()
    }
}

fun shadcnApiChecks() {
    val baseline = ReactiveScheduler.Current.ActiveEffectsCount
    val form = SlotsAndValues()
    headless(form, 580, 820, configure = { shadcn() }) {
        check(Arena.GetText(element("custom-title")) == "Custom")
        check(Arena.GetText(element("shad-card-description")) == "Details")
        check(Arena.GetText(element("shad-card-footer-text")) == "Saved")
        check(!element("actions").IsNone && !element("custom-body").IsNone)
        check(Arena.find(Context.Root, "unused-body").IsNone)
        check(Arena.find(element("plain-card"), "shad-card-title").IsNone)
        check(Arena.GetText(element("shad-card-header-text")) == "Header")
        check(Arena.GetText(element("shad-card-content")) == "Plain")
        check(Arena.GetText(element("default-alert")) == "Default")
        check(Arena.GetText(element("custom-prefix")) == "@")
        check(Arena.GetText(element("shad-input-bottom")) == "Required")
        check(Arena.GetText(element("shad-input-count")) == "3")
        checkLucide("account-clear-icon", "x")
        checkLucide("busy-loader", "loader-circle")
        checkLucide("local-mark", "check")
        check(Arena.find(element("fold"), "fold-mark").IsNone)
        click("account-clear-icon")
        check(form.title == "" && form.clears == 1 && Context.Focus.FocusedNode == element("account-control"))
        Input.OnTextInput("name")
        RenderFrame(16.0)
        check(form.title == "name" && Arena.GetText(element("shad-input-count")) == "4")
        check(form.submit.RootNode == element("plain-button"))
        click("plain-button")
        click("core")
        Arena.DispatchEvent(element("busy"), EventKind.Click)
        check(form.clicks == 3 && !Arena.IsFocusable(element("busy")))
        click("guarded")
        check(SemanticsTree.ResolveNode(Arena, element("guarded"), null).IsChecked == true)
        click("locked")
        check(SemanticsTree.ResolveNode(Arena, element("locked"), null).IsChecked == false)
        click("custom-label")
        check(SemanticsTree.ResolveNode(Arena, element("local"), null).IsChecked == false && form.changes == 2)
        check(Arena.GetText(element("shad-progress-text")) == "35%")
        val content = element("shad-collapsible-content")
        click("custom-trigger")
        check(!Arena.IsAlive(content))
    }
    val groups = Collections()
    headless(groups, configure = { shadcn() }) {
        check(Arena.GetText(element("panel-team")) == "Team panel")
        click("label-team")
        Input.OnVirtualKeyDown(VirtualKey.Right, KeyModifiers.None)
        RenderFrame(16.0)
        check(groups.selected == "me" && Arena.GetText(element("panel-me")) == "My panel")
        check(!Arena.IsFocusable(element("tabs-1")))
        Arena.DispatchEvent(element("tabs-1"), EventKind.Click)
        check(groups.selected == "me")
        groups.selected = "team"
        RenderFrame(16.0)
        check(!element("panel-team").IsNone)
        click("plans-0")
        check(groups.plan == 10 && groups.changes == 1)
        Input.OnVirtualKeyDown(VirtualKey.Right, KeyModifiers.None)
        RenderFrame(16.0)
        check(groups.plan == 30 && groups.changes == 2)
        val second = element("second")
        click("local-tabs-0")
        check(!Arena.IsAlive(second) && !element("first").IsNone)
    }
    check(ReactiveScheduler.Current.ActiveEffectsCount == baseline)
}
