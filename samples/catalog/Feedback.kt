package samples.catalog

import WowUI.AntDesign.AntAlertType
import WowUI.AntDesign.AntApp as NativeApp
import WowUI.AntDesign.AntButtonType
import WowUI.AntDesign.AntMessageHost as NativeMessages
import WowUI.AntDesign.AntNotificationHost as NativeNotices
import WowUI.AntDesign.AntNotificationPlacement
import WowUI.AntDesign.AntResultStatus
import WowUI.AntDesign.AntTourStep
import WowUI.Controls.OverlayPlacement
import wowui.kotlin.*
import wowui.kotlin.antdesign.*

internal class Status : Demo(
    "/status", "activity", "统计与加载", "Status and loading",
    "拖动滑块改变进度，切换加载状态对比内容和骨架屏。", "Adjust progress and switch between a skeleton and its content.",
    "Statistic StatisticCountdown Progress Skeleton Spin Alert Result",
    """
    AntProgress { percent }
    AntSpin({ loading }) { Text("Report") }
    AntStatisticCountdown("Next check", 300)
    """
) {
    private var percent by state(64f)
    private var loading by state(true)

    override fun UiScope.render(p: Look) {
        panel(p, p.t("采集进度", "Collection progress")) {
            HStack(spacing = 56) {
                AntStatistic(p.t("已采集", "Collected"), "64", "%").Bind { it.TextValue = percent.toInt().toString() }
                AntStatisticCountdown(p.t("下次采集", "Next reading"), 300)
                AntSlider(::percent)
            }
            AntProgress { percent }
        }
        HStack(spacing = 16) {
            panel(p, p.t("加载占位", "Loading states")) {
                AntCheckbox(p.t("模拟加载", "Simulate loading"), ::loading)
                AntSkeleton({ loading }, rows = 2, avatar = true) {
                    AntCardMeta("Cape Light", p.t("已生成最新报告", "Latest report ready"), "CL")
                }
                AntSpin({ loading }) {
                    Text(p.t("传感器在线", "Sensors online")).foregroundColor(p.ink).padding(16)
                }
            }.width(0).expanded().height(314)
            VStack(spacing = 10) {
                AntAlert(p.t("采集服务已连接", "Connected to sensors"), AntAlertType.Info).Configure { it.ShowIcon = true }
                AntResult(p.t("检测通过", "Checks passed"), p.t("所有站点工作正常", "All stations online"), AntResultStatus.Success)
            }.width(0).expanded()
        }
    }
}

internal class Popups : Demo(
    "/overlays", "layers", "弹窗与引导", "Overlays and tour",
    "试试悬停、点击和确认。按 Esc 可关闭最上层浮窗。", "Hover or click a trigger. Press Esc to dismiss the top overlay.",
    "Modal Drawer Popconfirm Popover Tooltip Tour",
    """
    AntModal("Review", ::review, onOk = { saved++ }) { Text("Save?") }
    AntDrawer("Details", ::details) { Text("Cape Light") }
    """
) {
    var review by state(false)
    var details by state(false)
    private var tour by state(false)
    private var saved by state(0)
    private var removed by state(0)

    override fun UiScope.render(p: Look) {
        val first = ref()
        val second = ref()
        panel(p, p.t("对话框与抽屉", "Dialogs and drawers")) {
            HStack(spacing = 14) {
                VStack { AntButton(p.t("提交报告", "Review"), AntButtonType.Primary) { review = true } }
                    .ref(first).id("open-modal")
                VStack { AntButton(p.t("查看详情", "Details")) { details = true } }.ref(second).id("open-drawer")
                VStack { AntButton(p.t("开始引导", "Take a tour")) { tour = true } }.id("open-tour")
            }
            Text { p.t("已提交", "Saved") + "  $saved    ·    " + p.t("已移除", "Removed") + "  $removed" }
                .id("overlay-status").foregroundColor(p.muted)
        }
        panel(p, p.t("气泡提示", "Anchored overlays")) {
            AntSpace(24) {
                AntTooltip(p.t("北岬灯塔每十二秒闪烁一次，晴天能见距离约为十八海里。",
                    "The beacon flashes every twelve seconds and is visible up to eighteen nautical miles."), maxWidth = 192) {
                    Text(p.t("悬停提示", "Hover me")).id("tooltip-trigger").padding(10).foregroundColor(p.accent)
                }
                AntPopover(p.t("位置", "Location"), "35° 42′ N") {
                    Text(p.t("查看位置", "Show coordinates")).padding(10).foregroundColor(p.accent)
                }.Configure { it.Trigger = WowUI.AntDesign.AntPopoverTrigger.Click }
                AntPopconfirm(p.t("确认移除记录？", "Remove record?"), { removed++ }) {
                    Text(p.t("移除", "Remove")).padding(10).foregroundColor(Color.red)
                }
            }
        }
        AntModal(p.t("提交报告", "Review"), ::review, onOk = { saved++ }) {
            Text(p.t("提交北岬灯塔的巡检报告？", "Save this inspection report?")).id("modal-body").foregroundColor(p.ink)
        }
        AntDrawer(p.t("站点详情", "Station details"), ::details) {
            VStack(spacing = 16) {
                Text("Cape Light   ·   CL–01").id("drawer-body").font(Font.headline).foregroundColor(p.ink)
                AntButton(p.t("关闭", "Close")) { details = false }
            }
        }
        AntTour(emptyList(), ::tour).Configure { control ->
            control.Steps = listOf(
                AntTourStep(p.t("提交", "Review"), p.t("在这里确认报告", "Confirm the report here"), first.Current, OverlayPlacement.Bottom, null, null),
                AntTourStep(p.t("详情", "Details"), p.t("在抽屉中查看站点", "Inspect a station in the drawer"), second.Current, OverlayPlacement.Bottom, null, null)
            ).antItems()
        }
    }
}

internal class MessagesDemo : Demo(
    "/messages", "bell", "消息与通知", "Messages",
    "触发短消息、角落通知或应用级对话框。", "Send a local toast, corner notification or app-level dialog.",
    "MessageHost NotificationHost App",
    """
    AntMessageHost().Ref { messages = it }
    AntButton("Done") { messages.Success("Saved", null, null) }
    """
) {
    override fun UiScope.render(p: Look) {
        lateinit var messages: NativeMessages
        lateinit var notices: NativeNotices
        lateinit var app: NativeApp
        AntMessageHost().Ref { messages = it }
        AntNotificationHost().Ref { notices = it }
        panel(p, p.t("短消息", "Messages")) {
            AntSpace {
                AntButton(p.t("成功", "Success")) { messages.Success(p.t("已保存", "Saved"), null, null) }
                AntButton(p.t("警告", "Warning")) { messages.Warning(p.t("风速升高", "Wind increasing"), null, null) }
                AntButton(p.t("清除消息", "Clear")) { messages.Clear() }
            }
        }
        panel(p, p.t("通知", "Notifications")) {
            AntSpace {
                AntButton(p.t("显示通知", "Notify")) {
                    notices.Info("Cape Light", p.t("新巡检报告已生成", "Inspection report ready"), AntNotificationPlacement.TopRight, null)
                }
                AntButton(p.t("清除通知", "Dismiss all")) { notices.Clear() }
            }
        }
        panel(p, p.t("应用上下文", "App context")) {
            AntApp {
                AntSpace {
                    AntButton(p.t("应用消息", "App message")) {
                        app.Context?.Message?.Info("kWoW", null, null)
                    }
                    AntButton(p.t("应用对话框", "App dialog")) {
                        app.Context?.Modal?.Info("Cape Light", p.t("报告已归档", "Report archived"), null)
                    }
                }
            }.Ref { app = it }
        }
    }
}
