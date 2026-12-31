package samples.catalog

import System.Threading.CancellationToken
import System.Type
import WowUI.AntDesign.AntLocale
import WowUI.Controls.UiElement
import WowUI.Style.CssLength
import WowUI.Hosting.IWowUIBuilder
import WowUI.Layout.LayoutStyleTable
import WowUI.Router.WowRouter
import wowui.kotlin.*
import wowui.kotlin.antdesign.*
import wowui.kotlin.icons.Icon
import wowui.kotlin.router.*

internal class Look(val english: Boolean, val dark: Boolean, val scrollToTop: () -> Unit) {
    fun t(zh: String, en: String) = if (english) en else zh
    val canvas = Color(if (dark) "#111820" else "#f6f8fb")
    val panel = Color(if (dark) "#1b2530" else "#ffffff")
    val nav = Color(if (dark) "#162029" else "#ffffff")
    val ink = Color(if (dark) "#edf2f8" else "#182539")
    val muted = Color(if (dark) "#a3b3c5" else "#617189")
    val edge = Color(if (dark) "#303d4d" else "#e1e7ee")
    val tint = Color(if (dark) "#193851" else "#e8f2ff")
    val accent = Color(if (dark) "#82c5ff" else "#1264c8")
    val code = Color(if (dark) "#141e2a" else "#f1f5fa")
}

internal abstract class Demo(
    val path: String, val icon: String, val zh: String, val en: String,
    val intro: String, val englishIntro: String, names: String, val example: String
) {
    val controls = names.split(" ").map { "Ant$it" }
    abstract fun UiScope.render(p: Look)
    fun show(scope: UiScope, p: Look) = scope.render(p)
}

internal class Section(val zh: String, val en: String, val factories: List<() -> Demo>) {
    val pages = factories.map { it() }.toMutableList()
    fun reset(page: Demo) {
        val index = pages.indexOf(page)
        if (index >= 0) pages[index] = factories[index]()
    }
}

internal fun UiScope.panel(p: Look, title: String, content: UiScope.() -> Unit): Element =
    VStack(spacing = 14) {
        Text(title).fontSize(16).bold().foregroundColor(p.ink)
        content()
    }.padding(18).background(p.panel).border(p.edge).cornerRadius(12)

internal fun UiScope.note(p: Look, read: () -> String) =
    Text(read).font(Font.caption).foregroundColor(p.muted)

internal fun UiScope.pill(p: Look, text: String) =
    Text(text).fontSize(12).foregroundColor(p.accent).padding(9, 4).background(p.tint).cornerRadius(6)

internal fun UiScope.tool(p: Look, icon: String, label: String, id: String, action: () -> Unit) =
    Button(action = action) {
        HStack(spacing = 7) {
            Icon(icon, 15, p.ink)
            Text(label).fontSize(13).foregroundColor(p.ink)
        }
    }.id(id).centered().padding(12, 7).cornerRadius(8).border(p.edge).background(p.panel)

private val wowVersion = (UiElement::class as Type).Assembly.GetName().Version!!.ToString(3)
private const val codeFonts = "Menlo, Consolas, DejaVu Sans Mono, monospace"

class AntCatalog(private val start: String = "/studio", initialDark: Boolean = false,
                 private val compact: Boolean = false) : View() {
    private val groups = sections()
    internal val pages: List<Demo> get() = groups.flatMap { it.pages }
    val destinations: List<String> get() = pages.map { it.path }
    val inventory: List<String> get() = pages.flatMap { it.controls }.distinct().sorted()
    fun controlsFor(path: String) = pages.first { it.path == path }.controls

    init {
        check(inventory.toSet() == references.keys) { "Ant Design gallery index is out of date" }
    }
    private var english by state(false)
    private var dark by state(initialDark)
    private var search by state("")
    private var revision by state(0)
    private var focused by state("")
    private var codeVisible by state(true)
    private val scroll = ref()
    private lateinit var router: WowRouter

    fun install(builder: IWowUIBuilder) {
        builder.antDesign {
            Locale = AntLocale.FromCulture("zh-CN")
            Theme = antTheme(dark, compact)
        }
        builder.router(start) {
            redirect("/", "/studio")
            for (page in pages) {
                val path = page.path
                route(path) { view { pageBody(path) } }
            }
            fallback { view { Text("404").padding(24) } }
        }
    }

    val path: String get() = router.CurrentLocation.Value.Path

    fun go(to: String, control: String = "") {
        focused = control
        if (path != to) router.NavigateAsync(to, null, CancellationToken.None)
        toTop()
    }

    private fun toTop() {
        val id = scroll.Current
        val context = antWindow() ?: return
        if (context.Arena.IsAlive(id)) LayoutStyleTable.SetScrollOffset(context.Arena, id, 0f, 0f)
    }

    private fun UiScope.navItem(p: Look, page: Demo, title: String, name: String) {
        val hot = state(false)
        val match = name.startsWith("find-")
        Button(action = { go(page.path, if (match) title else "") }) {
            HStack(spacing = 10) {
                Icon(page.icon, 16, p.muted)
                Text(title).fontSize(if (match) 12 else 14).foregroundColor { if (path == page.path) p.accent else p.ink }
                Spacer()
                if (name.startsWith("nav-")) Text(page.controls.size.toString()).fontSize(11).foregroundColor(p.muted)
            }.fillWidth()
        }.id(name).height(32).padding(9, 5).cornerRadius(7).onHover { hot.Value = it }
            .background { if (path == page.path && (!match || focused == title)) p.tint else if (hot.Value) p.canvas else p.nav }
    }

    private fun UiScope.sidebar(p: Look) {
        VStack(spacing = 10) {
            HStack(spacing = 10) {
                VStack { Icon("layers", 20, Color.white) }.size(34).centered()
                    .background(Color("#1768d7")).cornerRadius(10)
                Text("kWoW").bold().fontSize(23).foregroundColor(p.ink)
                Spacer()
                pill(p, inventory.size.toString())
            }.height(52).padding(8, 6)
            AntInput(p.t("搜索控件", "Find a control"), ::search, clearable = true)
                .Configure { it.PrefixText = "⌕" }
            ScrollView(spacing = 1) {
                Dynamic {
                    val term = search.trim().lowercase()
                    var hits = 0
                    for (section in groups) {
                        var heading = false
                        for (page in section.pages) {
                            val found = page.controls.filter {
                                it.lowercase().contains(term) || references.getValue(it).label.contains(term)
                            }
                            val match = term.isEmpty() || (found.isEmpty() &&
                                (page.zh.contains(term) || page.en.lowercase().contains(term)))
                            if (!match && found.isEmpty()) continue
                            if (!heading) {
                                heading = true
                                Text(p.t(section.zh, section.en)).fontSize(12).foregroundColor(p.muted).padding(10, 5)
                            }
                            hits++
                            if (match) navItem(p, page, p.t(page.zh, page.en), "nav-" + page.path.drop(1))
                            else for (name in found) navItem(p, page, name, "find-$name")
                        }
                    }
                    if (hits == 0) Text(p.t("未找到控件", "No matches")).foregroundColor(p.muted).padding(14)
                }
            }.height(0).expanded().id("sidebar-pages")
            HStack(spacing = 8) {
                VStack {}.size(7).cornerRadius(4).background(Color("#22a67c"))
                Text("WowUI  $wowVersion").id("engine-version").font(Font.caption).foregroundColor(p.muted)
            }.height(28).padding(10, 4)
        }.width(224).padding(14, 12).background(p.nav).fillHeight()
    }

    private fun UiScope.toolbar(p: Look) {
        HStack(spacing = 12) {
            Button(action = { focused = ""; router.BackAsync(CancellationToken.None); toTop() }) {
                Icon("arrow-left", 18, p.ink)
            }.id("back").centered().size(32).disabled { !router.CanGoBack.Value }
                .opacity { if (router.CanGoBack.Value) 1.0 else 0.32 }
            Text(p.t("控件图鉴", "Component gallery")).fontSize(17).bold().foregroundColor(p.ink)
            Icon("chevron-right", 15, p.muted)
            Text("Ant Design").fontSize(15).foregroundColor(p.muted)
            Spacer()
            tool(p, if (dark) "sun" else "moon", if (dark) p.t("浅色", "Light") else p.t("深色", "Dark"), "theme") {
                dark = !dark
                val provider = antProvider()
                if (provider != null) provider.UpdateTheme(antTheme(dark, compact), provider.ButtonOverride)
            }
            tool(p, "languages", p.t("English", "简体中文"), "language") { english = !english }
        }.height(62).padding(22, 12).background(p.panel)
    }

    private fun UiScope.details(page: Demo, p: Look) {
        Dynamic {
            val name = focused
            if (name in page.controls) {
                val item = references.getValue(name)
                VStack(spacing = 8) {
                    HStack {
                        Text(if (p.english) name else "$name   ·   ${item.label}").id("selected-name")
                            .fontSize(15).bold().foregroundColor(p.accent)
                        Spacer()
                        Button(action = { focused = "" }) { Icon("x", 16, p.ink) }.id("dismiss-api").size(24).centered()
                    }
                    Text(item.code).id("selected-code").fontFamily(codeFonts).fontSize(13).foregroundColor(p.ink)
                }.padding(16, 10).cornerRadius(10).background(p.tint)
            }
        }
    }

    private fun UiScope.pageBody(key: String) {
        Dynamic {
            val p = Look(english, dark, ::toTop)
            val page = pages.first { it.path == key }
            val cycle = revision
            view {
                VStack(spacing = 16) {
                    HStack {
                        VStack(spacing = 5) {
                            Text(p.t(page.zh, page.en)).id("page-title").fontSize(26).bold().foregroundColor(p.ink)
                            Text(p.t(page.intro, page.englishIntro)).id("page-intro").fontSize(14).foregroundColor(p.muted)
                        }
                        Spacer()
                        tool(p, "rotate-ccw", p.t("重置", "Reset"), "reset") {
                            groups.forEach { it.reset(page) }
                            revision = cycle + 1
                            toTop()
                        }
                    }
                    details(page, p)
                    page.show(this, p)
                    VStack(spacing = 10) {
                        Button(action = { codeVisible = !codeVisible }) {
                            HStack(spacing = 8) {
                                Icon("code-xml", 16, p.muted)
                                Text(p.t("示例代码", "Example")).font(Font.caption).bold().foregroundColor(p.muted)
                                Spacer()
                                Text("Kotlin").font(Font.caption).foregroundColor(p.muted)
                                Icon({ if (codeVisible) "chevron-up" else "chevron-down" }, 14, p.muted)
                            }.fillWidth()
                        }.id("show-code")
                        If({ codeVisible }) {
                            VStack(spacing = 4) {
                                for (line in page.example.trimIndent().lines()) {
                                    Text(line).fontFamily(codeFonts).fontSize(13).lineHeight(1.45f).foregroundColor(p.ink)
                                }
                            }.id("code")
                        }
                    }.padding(16).background(p.code).border(p.edge).cornerRadius(10)
                    VStack(spacing = 10) {
                        Text(p.t("本页控件 · 点击查看用法", "On this page · select a control for usage"))
                            .font(Font.caption).bold().foregroundColor(p.muted)
                        Grid(columns = 3, spacing = 7) {
                            for (name in page.controls) {
                                Button(action = { focused = name; toTop() }) {
                                    HStack(spacing = 6) {
                                        Text(name).fontSize(13).foregroundColor(p.accent)
                                        Spacer()
                                        if (!p.english) {
                                            Text(references.getValue(name).label).fontSize(12).foregroundColor(p.muted)
                                        }
                                    }.fillWidth()
                                }.id("api-$name").height(34).padding(10, 6).cornerRadius(7)
                                    .border(p.edge).background { if (focused == name) p.tint else p.panel }
                            }
                        }
                    }
                }.padding(26, 22).id("demo-" + key.drop(1))
            }
        }
    }

    override fun body() = ui {
        router = checkNotNull(WowRouter.TryGetCurrent(checkNotNull(antWindow()).Arena))
        Dynamic {
            val p = Look(english, dark, ::toTop)
            view {
                HStack {
                    sidebar(p)
                    VStack {}.width(1).fillHeight().background(p.edge)
                    VStack {
                        toolbar(p)
                        VStack {}.height(1).background(p.edge)
                        ScrollView { RouterOutlet(router) }.ref(scroll).id("content-scroll").height(0).expanded()
                    }.width(0).expanded().fillHeight()
                }.background(p.canvas).fillWidth().fillHeight()
            }
        }
    }.also { root -> root.Style { it.Width(CssLength.Percent(100f)).Height(CssLength.Percent(100f)) } }
}
