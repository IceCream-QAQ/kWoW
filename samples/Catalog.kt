package samples

import WowUI.AntDesign.AntButtonType
import WowUI.Hosting.IWowUIBuilder
import wowui.kotlin.*
import wowui.kotlin.antdesign.*
import wowui.kotlin.icons.*
import wowui.kotlin.localization.*
import wowui.kotlin.router.*

private val ocean = Color("#105f70")
private val slate = Color("#1e3642")
private val pale = Color("#eaf0f1")

private fun labels() = translations("zh-CN") {
    language("zh-CN") {
        this["compose"] = "明信片"
        this["icons"] = "邮戳图标"
        this["title"] = "海岸来信"
        this["greeting"] = "寄语"
        this["size"] = "字号"
        this["sunset"] = "日落"
        this["stamp"] = "显示邮戳"
        this["reset"] = "恢复默认"
        this["gallery"] = "为明信片挑选邮戳"
        this["results"] = "个匹配图标"
        this["empty"] = "没有找到图标，试试 cloud 或 sun"
    }
    language("en-US") {
        this["compose"] = "Postcard"
        this["icons"] = "Stamps"
        this["title"] = "Coastal post"
        this["greeting"] = "Greeting"
        this["size"] = "Text size"
        this["sunset"] = "Sunset"
        this["stamp"] = "Show stamp"
        this["reset"] = "Reset"
        this["gallery"] = "Choose a stamp"
        this["results"] = "matching icons"
        this["empty"] = "No icons found. Try cloud or sun."
    }
}

/** State lives above the outlet so that navigation can unmount either page. */
class Catalog : View() {
    val messages = labels()
    var greeting by state("把海风寄给你")
    var size by state(24f)
    var sunset by state(false)
    var stamp by state("sailboat")
    var showStamp by state(true)
    var search by state("sun")

    fun install(builder: IWowUIBuilder) {
        builder.antDesign()
        builder.router {
            route("/") { Postcard(this@Catalog) }
            route("/icons") { Gallery(this@Catalog) }
        }
    }

    fun reset() = batch {
        greeting = "把海风寄给你"
        size = 24f
        sunset = false
        stamp = "sailboat"
        showStamp = true
    }

    override fun body() = ui {
        VStack(spacing = 24) {
            HStack(spacing = 14) {
                Icon("mail", 26, ocean)
                LocalizedText(messages, "title").id("heading").bold().font(Font.title).foregroundColor(slate)
                Spacer()
                RouterLink("", "/", exact = true).children {
                    LocalizedText(messages, "compose").id("compose").padding(10, 6)
                }
                RouterLink("", "/icons").children {
                    LocalizedText(messages, "icons").id("icons").padding(10, 6)
                }
                Button(action = {
                    messages.language = if (messages.language == "zh-CN") "en-US" else "zh-CN"
                }) {
                    Text { if (messages.language == "zh-CN") "English" else "中文" }
                        .foregroundColor(ocean).font(Font.caption).bold()
                }.id("language").width(78).height(32).background(Color.white).cornerRadius(16).centered()
            }
            RouterOutlet()
        }.padding(32).background(pale).fillWidth().fillHeight()
    }
}

private class Postcard(private val model: Catalog) : View() {
    private val messages = model.messages

    override fun body() = ui {
        HStack(spacing = 24) {
            VStack(spacing = 18) {
                If({ model.sunset }, {
                    Svg(coast(true), 480).id("evening")
                }, {
                    Svg(coast(false), 480).id("day")
                })
                HStack(spacing = 8) {
                    VStack(spacing = 8) {
                        Text { model.greeting }.id("greeting").foregroundColor(slate).bold()
                            .styleWhen { FontSize(model.size) }
                        Text("CAPE LIGHT    /    35° 42′ N").fontSize(11).foregroundColor(ocean)
                    }.expanded()
                    If({ model.showStamp }) {
                        VStack {
                            Icon({ model.stamp }, 24, ocean)
                        }.id("stamp").size(52).centered().border(ocean).cornerRadius(26)
                    }
                }.height(64)
            }.padding(20).width(520).background(Color.white).cornerRadius(16)
            VStack(spacing = 16) {
                LocalizedText(messages, "greeting").bold().foregroundColor(slate)
                AntInput("", model::greeting, clearable = true).Configure { it.MaxLength = 12 }
                HStack {
                    LocalizedText(messages, "size").bold().foregroundColor(slate)
                    Spacer()
                    Text { "${model.size.toInt()} px" }.font(Font.caption).foregroundColor(ocean)
                }
                AntSlider(model::size, 16f, 32f)
                HStack {
                    LocalizedText(messages, "sunset").bold().foregroundColor(slate)
                    Spacer()
                    AntSwitch(model::sunset)
                }
                HStack {
                    LocalizedText(messages, "stamp").bold().foregroundColor(slate)
                    Spacer()
                    AntCheckbox("", model::showStamp)
                }
                Spacer()
                AntButton("", AntButtonType.Primary) { model.reset() }
                    .Bind { it.Text = messages["reset"] }
            }.padding(24).expanded().height(382).background(Color.white).cornerRadius(16)
        }.fillWidth()
    }
}

private class Gallery(private val model: Catalog) : View() {
    private val pageSize = 24
    private var page by state(0)
    private var query: String
        get() = model.search
        set(value) {
            page = 0
            model.search = value
        }
    private val matches by computed {
        val term = query.trim().lowercase()
        Icons.names.filter { it.contains(term) }
    }
    private val pages by computed { maxOf(1, (matches.size + pageSize - 1) / pageSize) }

    override fun body() = ui {
        VStack(spacing = 16) {
            HStack(spacing = 12) {
                LocalizedText(model.messages, "gallery").font(Font.headline).bold().foregroundColor(slate)
                Spacer()
                Text { "${matches.size} ${model.messages["results"]}" }.id("results").foregroundColor(ocean)
                VStack { AntInput("Lucide", ::query, clearable = true) }.width(200)
                Button("‹") { page-- }.id("previous").size(32).background(Color.white)
                    .cornerRadius(8).disabled { page == 0 }.opacity { if (page == 0) 0.4 else 1.0 }
                Text { "${page + 1} / $pages" }.id("page").font(Font.caption)
                Button("›") { page++ }.id("next").size(32).background(Color.white)
                    .cornerRadius(8).disabled { page + 1 >= pages }.opacity { if (page + 1 >= pages) 0.4 else 1.0 }
            }
            ScrollView {
                If({ matches.isEmpty() }) {
                    LocalizedText(model.messages, "empty").id("no-results").foregroundColor(ocean).padding(24)
                }
                Grid(columns = 6, spacing = 10) {
                    ForEach({ matches.drop(page * pageSize).take(pageSize) }, key = { it }) { name ->
                        Button(action = {
                            model.stamp = name
                            model.showStamp = true
                        }) {
                            VStack(spacing = 6) {
                                Icon(name, 22, ocean)
                                Text(if (name.length > 19) name.take(18) + "…" else name)
                                    .fontSize(11).foregroundColor(slate)
                            }.centered()
                        }.id("icon-$name").centered().height(74).cornerRadius(10)
                            .background { if (model.stamp == name) Color("#c8ece8") else Color.white }
                    }
                }.id("icon-grid")
            }.id("icon-scroll").height(332)
        }.fillWidth()
    }
}
