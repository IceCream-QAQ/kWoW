package wowui.kotlin.antdesign

import System.TimeSpan
import WowUI.AntDesign.AntDrawerPlacement
import WowUI.AntDesign.AntResultStatus
import WowUI.AntDesign.AntTourStep
import wowui.kotlin.UiScope
import wowui.kotlin.children
import kotlin.reflect.KMutableProperty0

fun UiScope.AntMessageHost(maxCount: Int = 5) =
    component(WowUI.AntDesign.AntMessageHost()).Configure { host ->
        host.MaxCount = maxCount
        host.OverlayManager = antWindow()?.Overlays
    }

fun UiScope.AntNotificationHost() =
    component(WowUI.AntDesign.AntNotificationHost()).Configure { host ->
        host.OverlayManager = antWindow()?.Overlays
    }

fun UiScope.AntModal(title: String, open: KMutableProperty0<Boolean>, onOk: () -> Unit = {},
                     onCancel: () -> Unit = {}, content: UiScope.() -> Unit) =
    component(WowUI.AntDesign.AntModal()).Configure {
        it.Title = title
        it.OverlayManager = antWindow()?.Overlays
        it.OnOk = { open.set(false); onOk() }
        it.OnCancel = { open.set(false); onCancel() }
    }.Bind { it.Open = open.get() }.children(content)

fun UiScope.AntDrawer(title: String, open: KMutableProperty0<Boolean>,
                      placement: AntDrawerPlacement = AntDrawerPlacement.Right,
                      content: UiScope.() -> Unit) =
    component(WowUI.AntDesign.AntDrawer()).Configure { drawer ->
        drawer.OverlayManager = antWindow()?.Overlays
        drawer.Title = title
        drawer.Placement = placement
        drawer.OnClose = { open.set(false) }
    }.Bind { it.Open = open.get() }.children(content)

fun UiScope.AntPopconfirm(title: String, confirm: () -> Unit,
                          content: UiScope.() -> Unit) =
    component(WowUI.AntDesign.AntPopconfirm()).Configure { pop ->
        pop.OverlayManager = antWindow()?.Overlays
        pop.Title = title
        pop.OnConfirm = { confirm() }
    }.children(content)

fun UiScope.AntPopover(title: String, text: String, content: UiScope.() -> Unit) =
    component(WowUI.AntDesign.AntPopover()).Configure { pop ->
        pop.OverlayManager = antWindow()?.Overlays
        pop.Title = title
        pop.ContentText = text
    }.children(content)

fun UiScope.AntTooltip(title: String, delayMs: Int = 100, content: UiScope.() -> Unit) =
    AntTooltip(title, delayMs, maxWidth = null, content = content)

/** A width cap lets WowUI measure and wrap the title with the trigger's font. */
fun UiScope.AntTooltip(title: String, delayMs: Int = 100, maxWidth: Int?, content: UiScope.() -> Unit) =
    component(WowUI.AntDesign.AntTooltip()).Configure { tip ->
        require(maxWidth == null || maxWidth > 0) { "Tooltip maxWidth must be positive" }
        tip.OverlayManager = antWindow()?.Overlays
        tip.Title = title
        tip.MaxWidth = maxWidth?.toFloat()
        tip.MouseEnterDelay = TimeSpan.FromMilliseconds(delayMs.toDouble())
    }.children(content)

fun UiScope.AntResult(title: String, subtitle: String = "", status: AntResultStatus = AntResultStatus.Info,
                      content: UiScope.() -> Unit = {}) =
    component(WowUI.AntDesign.AntResult()).Configure {
        it.Title = title
        it.SubTitle = subtitle
        it.Status = status
    }.children(content)

fun UiScope.AntSkeleton(loading: () -> Boolean, rows: Int = 3, avatar: Boolean = false,
                        content: UiScope.() -> Unit = {}) =
    component(WowUI.AntDesign.AntSkeleton()).Configure {
        it.ParagraphRows = rows
        it.Avatar = avatar
        it.Animations = antWindow()?.Animations
    }.Bind { it.Loading = loading() }.children(content)

fun UiScope.AntSpin(spinning: () -> Boolean, tip: String = "", content: UiScope.() -> Unit = {}) =
    component(WowUI.AntDesign.AntSpin()).Configure {
        it.Tip = tip
        it.AnimationController = antWindow()?.Animations
    }.Bind { it.Spinning = spinning() }.children(content)

fun UiScope.AntTour(steps: List<AntTourStep>, open: KMutableProperty0<Boolean>) =
    component(WowUI.AntDesign.AntTour()).Configure { tour ->
        tour.OverlayManager = antWindow()?.Overlays
        tour.Steps = steps.antItems()
        tour.OnClose = { open.set(false) }
        tour.OnFinish = { open.set(false) }
    }.Bind { it.Open = open.get() }

fun UiScope.AntWatermark(text: String, content: UiScope.() -> Unit) =
    component(WowUI.AntDesign.AntWatermark()).Configure { it.Content = text }.children(content)
