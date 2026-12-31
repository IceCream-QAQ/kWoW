package shadcn

import WowUI.Controls.InlineStyleBuilder
import WowUI.Core.*
import WowUI.Style.BoxShadowLayer
import WowUI.Style.ColorRgba

private fun ShadComponent.translationKey(en: String): String =
    when (en) {
        "Next month" -> "calendarNext"
        "Previous month" -> "calendarPrev"
        "Calendar" -> "calendarLabel"
        "Previous year" -> "monthPickerPrev"
        "Next year" -> "monthPickerNext"
        "Increase" -> "numberFieldIncrement"
        "Decrease" -> "numberFieldDecrement"
        "Next page" -> "paginationNext"
        "Previous page" -> "paginationPrev"
        "First page" -> "paginationFirst"
        "Last page" -> "paginationLast"
        "Page size" -> "itemsPerPage"
        "Choose file" -> "chooseFiles"
        "Clear" -> if (this is Select) "clearSelection" else "clearInput"
        "Notification" -> "toastLabel"
        "Scroll to bottom" -> "scrollEnd"
        "Pick a date" -> "pickDate"
        "Next" ->
            when (this) {
                is Questionnaire -> "nextQuestion"
                is Carousel -> "carouselNext"
                else -> "next"
            }
        "Back" -> if (this is Questionnaire) "previousQuestion" else "back"
        "Previous" -> if (this is Carousel) "carouselPrev" else "previous"
        "Rotate clockwise" -> "rotateRight"
        "Please answer this question" -> "answerRequired"
        else ->
            en.trimEnd('…', '.')
                .split(' ')
                .filter { it.isNotEmpty() }
                .mapIndexed { i, word ->
                    val initial = if (i == 0) word.first().lowercaseChar() else word.first().uppercaseChar()
                    initial.toString() + word.drop(1)
                }
                .joinToString("")
    }

internal fun ShadComponent.local(zh: String, en: String, key: String? = null): String {
    val custom = Provider?.Resolve(key ?: translationKey(en), en)
    return custom ?: if ((Locale ?: Provider?.Locale)?.startsWith("en", ignoreCase = true) == true) en else zh
}

internal fun ShadComponent.focusControl(id: String) {
    val focus = Window?.Focus ?: return
    for (child in HostArena.mounted()) {
        if (child !is ShadComponent || child.Id != id || child.RootNode.IsNone) continue
        val target = child.InputTarget
        if (focus.Focus(target, FocusOrigin.PointerInput) && child is ShadCheckable)
            HostArena.DispatchEvent(target, EventKind.Click)
        return
    }
}

internal fun ShadComponent.region(node: NodeId, theme: ShadTheme, gap: Float = 8f) {
    StyleNode(node) { it.FlexColumn().Gap(gap).FontSize(theme.metrics.text).Color(theme.Foreground) }
}

internal fun ShadComponent.textStyle(node: NodeId, foreground: ColorRgba, size: Float, weight: Int = 400) {
    if (!node.IsNone) StyleNode(node) { it.FontSize(size).FontWeight(weight).Color(foreground) }
}

internal fun ShadControl.watchInteraction(node: NodeId) {
    val refresh = System.Action1<RoutedEvent> { OnParametersUpdated() }
    HostArena.AddEventListener(node, EventKind.PointerEnter, refresh)
    HostArena.AddEventListener(node, EventKind.PointerLeave, refresh)
    HostArena.AddEventListener(node, EventKind.Focus, refresh)
    HostArena.AddEventListener(node, EventKind.Blur, refresh)
}

internal fun ShadControl.activate(node: NodeId, action: System.Action) {
    watchInteraction(node)
    fun blocked() =
        IsNodeDisabled(node) || (HostArena.GetState(node) and ElementStateFlags.Disabled) != ElementStateFlags.None
    HostArena.AddEventListener(
        node,
        EventKind.Click,
        { e -> if (blocked()) ConsumeEvent(e) else if (!e.IsDefaultPrevented) action() },
    )
    HostArena.AddEventListener(
        node,
        EventKind.KeyDown,
        { e ->
            val key = Interop.Key(e.KeyCode)
            if (!e.IsDefaultPrevented && (key == VirtualKey.Enter || key == VirtualKey.Space)) {
                ConsumeEvent(e)
                if (!blocked()) action()
            }
        },
    )
}

internal fun ShadControl.focusRing(style: InlineStyleBuilder, theme: ShadTheme, node: NodeId) {
    if (IsNodeDisabled(node)) style.Opacity(0.5f)
    else if (IsNodeFocused(node)) {
        style.BoxShadow(BoxShadowLayer(0f, 0f, 0f, theme.metrics.focusWidth, theme.Ring.WithAlpha(0.5f)))
    }
}

internal fun ShadControl.checkBoxStyle(box: NodeId, trigger: NodeId, theme: ShadTheme, selected: Boolean) {
    val size = if (theme.editorial) 18f else 16f
    StyleNode(box) { s ->
        val border =
            when {
                selected -> theme.Primary
                IsNodeHovered(trigger) -> theme.Ring
                else -> theme.Input
            }
        val tint = if (theme.filled) 0.9f else if (theme.IsDark) 0.3f else 0f
        s.Width(size)
            .Height(size)
            .FlexRow()
            .AlignCenter()
            .JustifyCenter()
            .BorderRadius(theme.metrics.checkRadius)
            .Border(1f, border)
            .Background(if (selected) theme.Primary else theme.tintInput(tint))
            .Color(theme.PrimaryForeground)
            .FontWeight(700)
            .FontSize(12f)
        if (!IsNodeDisabled(trigger)) focusRing(s, theme, trigger)
    }
}

internal fun ShadControl.actionStyle(
    node: NodeId,
    selected: Boolean = false,
    outline: Boolean = false,
    grow: Boolean = false,
    disabled: Boolean = false,
    name: String? = null,
    role: SemanticsRole = SemanticsRole.Button,
) {
    val t = CurrentTheme
    val blocked = disabled || IsNodeDisabled(node)
    HostArena.SetStateFlag(node, ElementStateFlags.Disabled, blocked)
    HostArena.SetStateFlag(node, ElementStateFlags.Selected, selected)
    Interop.Semantics(HostArena, node, SemanticsOverride(role, name ?: HostArena.GetText(node)))
    StyleNode(node) { s ->
        val fill =
            when {
                selected -> t.Primary
                !blocked && IsNodeHovered(node) -> t.Accent
                else -> ColorRgba(0u, 0u, 0u, 0u)
            }
        s.FlexRow()
            .AlignCenter()
            .JustifyCenter()
            .Gap(6f)
            .Padding(0f, 9f)
            .Height(t.metrics.heights.normal)
            .FontSize(t.labelSize)
            .FontWeight(t.labelWeight)
            .BorderRadius(t.controlRadius)
            .Background(fill)
            .Color(if (selected) t.PrimaryForeground else t.Foreground)
        if (grow) s.FlexGrow(1f)
        if (outline) s.Border(1f, if (selected) t.Primary else t.Border)
        if (blocked) s.Opacity(0.5f) else focusRing(s, t, node)
    }
}
