package samples

import shadcn.kwow.*
import shadcn.kwow.Button
import wowui.kotlin.*
import wowui.kotlin.icons.Icon

private data class Invitation(
    val title: String = "城市漫步 · 河岸光影",
    val note: String = "周六下午三点，在旧码头集合。带上相机，一起沿河寻找适合拍照的角落。",
    val remind: Boolean = true,
    val access: Int = 0,
    val capacity: Float = 30f,
    val waitlist: Boolean = false
)

class ShadcnDemo(initialDark: Boolean = false, showPicker: Boolean = false) : View() {
    private var saved by state(Invitation())
    private var title by state(saved.title)
    private var note by state(saved.note)
    private var remind by state(saved.remind)
    private var access by state(saved.access)
    private var capacity by state(saved.capacity)
    private var waitlist by state(saved.waitlist)
    private var more by state(false)
    private var tab by state("edit")
    private var dark by state(initialDark)
    private var showThemes by state(showPicker)
    private var style by state(ShadStyle.Nova)
    private var color by state(ShadColor.Neutral)
    private var base by state(ShadColor.Neutral)
    private val theme by computed { shadTheme(style, color, dark, base) }
    private val accessOptions = listOf("持邀请链接的访客", "仅限社团成员")
    private val draft by computed { Invitation(title, note, remind, access, capacity, waitlist) }
    private val changed by computed { draft != saved }

    fun palette(): ShadTheme = theme

    private fun save() {
        if (title.isNotBlank()) saved = draft
    }

    private fun undo() = batch {
        title = saved.title
        note = saved.note
        remind = saved.remind
        access = saved.access
        capacity = saved.capacity
        waitlist = saved.waitlist
    }

    override fun body() = ui {
        ScrollView(spacing = 24) {
            HStack(spacing = 12) {
                Icon("calendar-days", 25).Bind { it.Color = palette().Foreground }
                Text("活动邀请").fontSize(26).fontWeight(650)
                Badge("shadcn / kWoW", Variant.Secondary)
                Spacer()
                Button("风格与配色", Variant.Outline, Size.Sm, onClick = { showThemes = !showThemes }) {
                    Icon("palette", 15).Bind { it.Color = theme.Foreground }
                    Text { "$style · $color" }.fontSize(13).id("palette-name")
                    Icon({ if (showThemes) "chevron-up" else "chevron-down" }, 14).Bind { it.Color = theme.Foreground }
                }.id("palette")
                Icon({ if (dark) "moon" else "sun" }, 17).Bind { it.Color = palette().Foreground }
                Switch(::dark).Configure { it.AriaLabel = "深色模式" }.id("theme")
            }
            If({ showThemes }) { themePicker() }
            Grid(2, spacing = 20) {
                VStack(spacing = 16) {
                    editor()
                }
                VStack(spacing = 16) {
                    registration()
                    Alert("本地预览", "草稿仅在当前窗口保留，不会发送邀请。").slot("icon") {
                        Icon("info", 17).Bind { it.Color = palette().Foreground }
                    }
                }
            }
        }.padding(32).fillWidth().fillHeight()
            .background { Color(palette().Background) }.foregroundColor { Color(palette().Foreground) }
    }

    private fun UiScope.themePicker() {
        Card(compact = true) {
            Grid(8, spacing = 8) {
                for (choice in ShadTheme.Styles) {
                    Button(choice.toString(), size = Size.Sm) { style = choice }
                        .id("style-$choice").Bind {
                            it.Theme = shadTheme(choice, color, dark, base)
                            it.Variant = if (style == choice) Variant.Default else Variant.Outline
                        }
                }
            }
            Separator()
            Grid(8, spacing = 8) {
                for (choice in ShadTheme.Colors) {
                    Button(choice.toString(), size = Size.Sm, onClick = {
                        if (ShadTheme.IsBase(choice)) base = choice
                        color = choice
                    }) {
                        If({ color == choice }) { Icon("check", 14) }
                        Text(choice.toString())
                    }.id("color-$choice").Bind {
                        it.Theme = shadTheme(color = choice, dark = dark, baseColor = base)
                    }
                }
            }
            HStack {
                Text { "基础色  $base" }.fontSize(13).foregroundColor { Color(theme.MutedForeground) }
                Spacer()
                Button("恢复默认", Variant.Ghost, Size.Sm) {
                    batch {
                        style = ShadStyle.Nova
                        color = ShadColor.Neutral
                        base = ShadColor.Neutral
                    }
                }.id("reset-palette")
            }
        }
    }

    private fun UiScope.editor() {
        Card("邀请函", "填写活动信息，切换到预览查看效果。") {
            Tabs(::tab) {
                TabPane("edit", "编辑") {
                    VStack(spacing = 16) {
                        VStack(spacing = 8) {
                            HStack {
                                Label("活动名称")
                                Spacer()
                                Kbd("Enter 保存")
                            }
                            Input(::title, placeholder = "输入活动名称") { save() }.id("name")
                                .Bind { it.Invalid = title.isBlank() }
                        }
                        VStack(spacing = 8) {
                            Label("活动介绍")
                            Textarea(::note, placeholder = "在哪里集合？需要准备什么？").id("note").style { Height(96f) }
                        }
                        Checkbox(::remind, label = "开始前一天提醒参与者").id("remind")
                    }
                }
                TabPane("preview", "预览") {
                    VStack(spacing = 14) {
                        Text { title.ifBlank { "未命名活动" } }.fontSize(21).bold().id("preview-title")
                        Text { note }.fontSize(15).lineHeight(1.6f)
                        Separator()
                        Label("报名方式", muted = true)
                        Text { "${accessOptions[access]} · 限 ${capacity.toInt()} 人" }.fontSize(14)
                        If({ remind }) { Label("活动前一天发送提醒", muted = true) }
                        If({ waitlist }) { Label("满员后可候补", muted = true) }
                    }
                }
            }.id("invite")
        }.slot("actions") {
            Badge("已保存").Bind {
                it.Text = if (changed) "未保存" else "已保存"
                it.Variant = if (changed) Variant.Default else Variant.Outline
            }.id("status")
        }.slot("footer") {
            Button("撤销更改", Variant.Outline) { undo() }.disabled { !changed }.id("undo")
            Spacer()
            Button("保存草稿") { save() }.disabled { title.isBlank() || !changed }.id("save")
        }.id("editor")
    }

    private fun UiScope.registration() {
        Card("报名设置", "选择报名范围和人数上限。") {
            RadioGroup(::access, options = accessOptions.mapIndexed { index, text -> Option(index, text) }).id("access")
            Separator()
            VStack(spacing = 12) {
                HStack {
                    Label("人数上限")
                    Spacer()
                    Text { "${capacity.toInt()} 人" }.fontSize(14).fontWeight(600).id("capacity")
                }
                Slider(::capacity, min = 20f, max = 60f, step = 5f)
                    .Configure { it.AriaLabel = "人数上限" }.id("limit")
                Progress { 18f / capacity * 100f }.id("signups")
                Label("", muted = true).Bind { it.Text = "已报名 18 人，还剩 ${capacity.toInt() - 18} 个名额" }
            }
            Collapsible(::more, trigger = "候补设置") {
                HStack { Toggle(::waitlist, "满员后允许候补", variant = Variant.Outline).id("waitlist") }
            }.id("more")
        }.id("registration")
    }
}
