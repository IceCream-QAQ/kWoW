package samples.catalog

import WowUI.AntDesign.AntSelectOption
import WowUI.AntDesign.AntTagColor
import samples.coast
import wowui.kotlin.*
import wowui.kotlin.antdesign.*

internal class Studio : Demo(
    "/studio", "sliders-horizontal", "海岸工作室", "Coastal studio",
    "调整右侧控件，看看灯塔、帆船和海面的变化。", "Use the controls to change the light and scenery.",
    "Switch Checkbox Slider Select Tag Divider",
    """
    AntSwitch(::sunset)
    AntCheckbox("显示帆船", ::boat)
    AntSlider(::altitude)
    AntSelect(options, ::weather)
    """
) {
    var sunset by state(false)
    var boat by state(true)
    var altitude by state(70f)
    var weather by state<String?>("clear")

    override fun UiScope.render(p: Look) {
        val clear = p.t("晴朗", "Clear")
        val fog = p.t("薄雾", "Misty")
        val options = listOf(AntSelectOption("clear", clear, false), AntSelectOption("fog", fog, false))
        HStack(spacing = 16) {
            VStack(spacing = 16) {
                HStack {
                    Text(p.t("实时预览", "Live preview")).fontSize(17).bold().foregroundColor(p.ink)
                    Spacer()
                    AntTag("", AntTagColor.Processing).Bind {
                        it.Text = if (sunset) p.t("暮色", "Dusk") else p.t("白昼", "Daylight")
                    }
                }
                ZStack {
                    Dynamic {
                        Svg(coast(sunset, altitude.toInt(), boat, weather == "fog"), 460).id("coast")
                    }
                    VStack {
                        Spacer()
                        If({ weather == "fog" }) {
                            Text(p.t("薄雾 · 注意低能见度", "Mist · Low visibility"))
                                .id("fog-banner").padding(16, 12).fontWeight(600)
                                .foregroundColor(Color.white).background(Color("#15344880"))
                                .backdropBlur(10f)
                        }
                    }
                }.size(460, 249)
            }.width(498).padding(18).background(p.panel).border(p.edge).cornerRadius(12)
            panel(p, p.t("场景设置", "Scene controls")) {
                HStack(spacing = 10) {
                    AntSwitch(::sunset)
                    Text(p.t("落日", "Sunset")).font(Font.body).foregroundColor(p.ink)
                    Spacer()
                    AntCheckbox(p.t("显示帆船", "Sailboat"), ::boat)
                }
                AntDivider()
                HStack {
                    Text(p.t("太阳高度", "Sun height")).font(Font.body).foregroundColor(p.ink)
                    Spacer()
                    Text { "${altitude.toInt()}%" }.id("altitude").fontSize(13).foregroundColor(p.accent)
                        .padding(8, 4).background(p.tint).cornerRadius(6)
                }
                AntSlider(::altitude).Configure { it.TrackLengthPx = null }
                Text(p.t("天气", "Weather")).font(Font.body).foregroundColor(p.ink)
                AntSelect(options, ::weather)
                Spacer()
            }.width(0).expanded().height(326)
        }
    }
}
