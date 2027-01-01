package kwow.build

import System.IO.File
import System.Text.Json.JsonDocument
import System.Text.Json.JsonElement

internal const val reviewDir = "scripts/shadcn"
internal val kinds = listOf("属性", "事件", "插槽")
internal val states = listOf("映射", "部分", "平台差异", "待补")
private val columns = listOf("props", "events", "slots")
private val htmlTypes = setOf("Button", "SidebarTrigger", "CodeBlockCopyButton", "Input", "Textarea", "InputOtp")
private val buttons = setOf("Button", "SidebarTrigger", "CodeBlockCopyButton")
private val shared = setOf("class", "name", "required", "title", "aria-describedby", "lang")
private val nativeInput =
    setOf("accept", "alt", "checked", "list", "indeterminate", "max", "min", "multiple", "step", "src")
private val partialEvents = setOf("copy", "cut", "paste", "auxclick", "scrollend", "reset", "submit", "invalid")

private fun words(s: String) = s.split(' ').filter { it.isNotEmpty() }

private val routed =
    mapOf(
        "click" to "Click",
        "dblclick" to "DoubleClick",
        "keydown" to "KeyDown",
        "keyup" to "KeyUp",
        "focus" to "Focus",
        "blur" to "Blur",
        "compositionstart" to "CompositionStart",
        "compositionupdate" to "CompositionUpdate",
        "compositionend" to "CompositionEnd",
        "contextmenu" to "ContextMenu",
        "dragstart" to "DragStart",
        "dragend" to "DragEnd",
        "dragenter" to "DragEnter",
        "dragleave" to "DragLeave",
        "dragover" to "DragOver",
        "drag" to "DragMove",
        "drop" to "Drop",
        "pointermove" to "PointerMove",
        "pointerdown" to "PointerDown",
        "pointerup" to "PointerUp",
        "pointerenter" to "PointerEnter",
        "pointerleave" to "PointerLeave",
        "pointercancel" to "PointerCancel",
        "gotpointercapture" to "GotPointerCapture",
        "lostpointercapture" to "LostPointerCapture",
        "wheel" to "Scroll",
    )

private val equivalent =
    mapOf(
        "mousedown" to "PointerDown",
        "mouseup" to "PointerUp",
        "mousemove" to "PointerMove",
        "mouseenter" to "PointerEnter",
        "mouseleave" to "PointerLeave",
        "touchstart" to "PointerDown",
        "touchend" to "PointerUp",
        "touchmove" to "PointerMove",
        "touchcancel" to "PointerCancel",
        "mouseover" to "PointerEnter",
        "mouseout" to "PointerLeave",
        "pointerover" to "PointerEnter",
        "pointerout" to "PointerLeave",
        "focusin" to "Focus",
        "focusout" to "Blur",
        "scroll" to "Scroll",
        "keypress" to "KeyDown",
    )

private val attributes =
    mapOf(
        "id" to "id",
        "class" to "classes",
        "style" to "style",
        "dir" to "direction",
        "tabindex" to "tabIndex",
        "autofocus" to "autoFocus",
        "autoFocus" to "autoFocus",
        "locale" to "locale",
        "hidden" to "hidden",
        "role" to "accessibility",
        "ariaLabel" to "accessibility",
        "aria-label" to "accessibility",
        "aria-hidden" to "accessibility",
        "draggable" to "Draggable",
        "name" to "Name",
        "required" to "Required",
        "disabled" to "disabled",
        "title" to "HelpText",
        "aria-describedby" to "HelpText",
        "lang" to "locale",
        "aria-disabled" to "disabled",
        "aria-invalid" to "Invalid",
        "aria-required" to "Required",
        "aria-readonly" to "ReadOnly",
    )

private val web =
    words(
            "contextmenu autosave as asChild innerHTML is nonce accept-charset popovertargetaction accesskey form formaction formenctype formmethod formnovalidate formtarget contenteditable enterkeyhint enterKeyHint translate radiogroup about datatype inlist prefix property resource typeof vocab itemprop itemscope itemtype itemid itemref autocapitalize autocorrect autocomplete autosave spellcheck results security unselectable inputmode exportparts part dirname pushPasswordManagerStrategy noScriptCssFallback capture crossorigin formaction"
        )
        .toSet()

private val browserEvents =
    words(
            "fullscreenchange fullscreenerror abort canplay canplaythrough durationchange emptied encrypted ended loadeddata loadedmetadata loadstart pause play playing progress ratechange seeked seeking stalled suspend timeupdate volumechange waiting formdata securitypolicyviolation animationcancel animationstart animationend animationiteration transitioncancel transitionend transitionrun transitionstart"
        )
        .toSet()

internal fun json(file: String): JsonElement {
    val document = JsonDocument.Parse(read(file))
    try {
        return document.RootElement.Clone()
    } finally {
        document.Dispose()
    }
}

internal fun JsonElement.fields(): Map<String, JsonElement> {
    val map = linkedMapOf<String, JsonElement>()
    for (property in EnumerateObject()) {
        check(map.put(property.Name, property.Value) == null) { "Duplicate JSON key ${property.Name}" }
    }
    return map
}

private fun JsonElement.strings(): List<String> {
    val strings = mutableListOf<String>()
    for (item in EnumerateArray()) strings.add(item.GetString()!!)
    return strings
}

internal data class Member(
    val part: String,
    val kind: Int,
    val key: String,
    val state: Int,
    val api: String,
    val specific: Boolean,
)

private fun classify(part: String, kind: Int, key: String, rootPart: Boolean): Pair<Int, String> {
    val button = part in buttons
    var state = 3
    var api = ""
    if (kind == 0) {
        if (key in web) state = 2
        val property = attributes[key]
        if (property != null) {
            state = if (!rootPart || key in shared) 1 else 0
            api = property
        }
        if (part in htmlTypes) {
            if (key.startsWith("aria-") && property == null) state = 2
            if (key == "color" || key == "inert") {
                state = 1
                api = if (key == "color") "Foreground" else "Inert"
            }
            if ((button && key == "placeholder") || (!button && key in nativeInput)) state = 2
        }
    }
    if (kind == 1 && part in htmlTypes) {
        if (key in browserEvents || key in listOf("dragexit", "beforetoggle", "toggle", "load", "error")) state = 2
        if (button && key in listOf("input", "select", "change", "beforeinput")) state = 2
        if (key in partialEvents) state = 1
        val event = routed[key] ?: equivalent[key]
        if (event != null) {
            state = if (key in routed) 0 else 1
            api = ".on(EventKind.$event)"
        }
    }
    return state to api
}

private fun groupTable(members: List<Member>): String {
    val rows = mutableListOf("| 类别 | ${states.joinToString(" | ")} |", "| --- | --- | --- | --- | --- |")
    for (kind in kinds.indices) {
        val group = members.filter { it.kind == kind }
        if (group.isEmpty()) continue
        val cells =
            states.indices.map { state ->
                group.filter { it.state == state }.joinToString(" ") { "<code>${it.key}</code>" }.ifEmpty { "—" }
            }
        rows.add("| ${kinds[kind]} | ${cells.joinToString(" | ")} |")
    }
    return rows.joinToString("\n")
}

private fun totalTable(members: List<Member>): String {
    val rows =
        mutableListOf("| 类别 | ${states.joinToString(" | ")} | 总计 |", "| --- | ---: | ---: | ---: | ---: | ---: |")
    for ((index, kind) in (kinds + "合计").withIndex()) {
        val items = if (index == kinds.size) members else members.filter { it.kind == index }
        val counts = states.indices.map { state -> items.count { it.state == state } }
        rows.add("| $kind | ${counts.joinToString(" | ")} | ${items.size} |")
    }
    return rows.joinToString("\n")
}

internal class Audit {
    private val reference = json("$reviewDir/reference.json")
    val version = reference.GetProperty("version").GetString()!!
    val groups = reference.GetProperty("groups").fields().mapValues { it.value.strings() }
    private val parts = reference.GetProperty("parts").fields().mapValues { it.value.strings() }
    private val notes = json("$reviewDir/review.json").fields().mapValues { it.value.fields() }
    private val specific = json("$reviewDir/component-members.json").fields().mapValues { it.value.strings() }
    private val roots = groups.values.map { it.first() }.toSet()
    val rows = parts.mapValues { (part, fields) -> review(part, fields) }
    private val all = rows.values.flatten()

    init {
        check(groups.size == 78 && groups.values.flatten().toSet() == parts.keys) {
            "Inconsistent component index"
        }
        check(roots.size == groups.size && parts.keys.containsAll(specific.keys))
        check(all.count { it.specific } == 341) { "Expected 341 component-specific members" }
    }

    fun note(part: String) = notes[part]?.get("note")?.GetString().orEmpty()

    fun counts() = states.indices.map { index -> all.count { it.state == index } }

    private fun review(part: String, fields: List<String>): List<Member> {
        val result = mutableListOf<Member>()
        val focus = specific[part]
        check(fields.size == 3 && (focus == null || focus.size == 3))
        for ((index, column) in columns.withIndex()) {
            val keys = words(fields[index])
            val selected = words(focus?.get(index).orEmpty())
            check(selected.distinct().size == selected.size && keys.containsAll(selected)) {
                "Invalid 341 list for $part.$column"
            }
            val marked = mutableMapOf<String, Int>()
            val overrides = notes[part]?.get(column)?.fields().orEmpty()
            for ((flag, values) in overrides) {
                val state = flag.toInt()
                check(state in states.indices)
                for (key in words(values.GetString()!!)) {
                    check(key in keys && marked.put(key, state) == null) {
                        "Invalid review for $part.$column.$key"
                    }
                }
            }
            for (key in keys) {
                val state = marked[key]
                val (value, api) = if (state == null) classify(part, index, key, part in roots) else state to ""
                result.add(Member(part, index, key, value, api, key in selected))
            }
        }
        return result
    }

    // Check the order and counts of declarations against either the HTML export or VitePress sources.
    fun validate(folder: String) {
        val details = Regex("""<details [^>]*data-part="S(\w+)"[^>]*>([\s\S]*?)</details>""")
        val section = Regex("""<section data-kind="(\w+)">([\s\S]*?)</section>""")
        val cell = Regex("""<tr(?: [^>]*)?><td>(?:<a [^>]+>)?<code>([^<]+)</code>""")
        val count = Regex("""(\d+) 个成员""")
        for ((slug, names) in groups) {
            val base = path("$folder/$slug")
            val text = read(if (File.Exists("$base.html")) "$base.html" else "$base.md")
            val extracted = mutableListOf<String>()
            for (part in details.findAll(text)) {
                val name = part.groupValues[1]
                val body = part.groupValues[2]
                val fields = MutableList(3) { "" }
                for (item in section.findAll(body)) {
                    val index = columns.indexOf(item.groupValues[1])
                    require(index >= 0) { "Unexpected API section in $slug/$name" }
                    fields[index] = cell.findAll(item.groupValues[2]).joinToString(" ") { it.groupValues[1] }
                }
                val expected = count.find(body)?.groupValues?.get(1)?.toInt()
                check(fields.sumOf { words(it).size } == expected && parts[name] == fields) {
                    "API mismatch: $slug/$name"
                }
                extracted.add(name)
            }
            check(extracted == names) { "Declaration order mismatch: $slug" }
        }
    }

    private fun api(): String {
        val numbers =
            kinds
                .mapIndexed { i, kind ->
                    val n = all.count { it.kind == i }
                    val text = n.toString().reversed().chunked(3).joinToString(",").reversed()
                    "$text 个$kind"
                }
                .joinToString("、")
        val header =
            """# Vue $version 与 WowUI 成员核对表

[组件索引](shadcn-components.md) · [341 项复核](shadcn-341.md) · [渲染对比](shadcn-render.md) · [接入说明](shadcn.md) · [原站](https://shadcn.icecreamqaq.com/components/)

按 ${groups.size} 页完整 API 表的原始成员名核对。跨页复用的子组件会在各自页面列出，汇总时按组件名称去重。共 ${parts.size} 个组件或子组件、$numbers。

“映射”表示存在对应行为或组合写法，包括 Kotlin 参数、C# 属性、命名插槽和原生事件。“部分”表示类型、作用范围或可选行为有差异。“平台差异”限于 DOM、Vue、浏览器或特定第三方运行时。“待补”为尚无对应实现的成员。这是源码核对结果，未对每个参数组合做穷举测试。

共用接口见 [Attributes.kt](../src/shadcn.kwow/Attributes.kt)。使用 .Configure 设置未展开为 Kotlin 参数的 CLR 属性，用 .Bind 跟踪变化。Vue 的 update 事件对应属性引用回写和更新回调，子项的作用域插槽可通过渲染函数或按索引命名的槽提供。

"""
        val lines = mutableListOf(header + totalTable(all), "", "| 组件页 | 公开声明 |", "| --- | --- |")
        for ((slug, names) in groups) lines.add("| [$slug](#$slug) | ${names.joinToString(" · ")} |")
        for ((slug, names) in groups) {
            lines.addAll(
                listOf(
                    "",
                    "## $slug",
                    "",
                    "[Vue API](https://shadcn.icecreamqaq.com/components/$slug.html#signatures)",
                    "",
                )
            )
            for (name in names) {
                lines.addAll(listOf("### $name", "", note(name), "", groupTable(rows.getValue(name)), ""))
            }
        }
        return lines.joinToString("\n")
    }

    private fun componentReport(): String {
        // Freeze the original subset. Reclassification must never change its denominator or ordering.
        val header =
            """# 341 项组件专属差异复核

[全部 78 组](shadcn-components.md) · [完整核对表](shadcn-api.md) · [交互测试](../tests/ShadcnParityChecks.kt) · [原生适配测试](../tests/ShadcnAdapterChecks.kt) · [复测步骤](../scripts/shadcn/README.md)

以首次统计的 [341 项清单](../scripts/shadcn/component-members.json) 为固定基线，涉及 ${specific.size} 个组件或子组件。最初的 677 项部分支持中排除了 219 项通用属性、87 项事件转换及 30 项通用输入和按钮事件。原先单独统计的 755 项平台差异不在这里。

映射包含直接参数、命名插槽、类型化回调和原生组合写法。部分支持保留了可用的桌面行为，仍有作用范围、外部库、平台或类型约束。表中为逐项源码核对，测试选择了代表性路径。

"""
        val intro =
            """## 原生接口的对应方式

上一轮的 56 项中，17 项补充了组件行为，29 项通过原生参数、事件和回调适配 Web 或第三方接口。映射只计入原生可表达的用法。DOM 选择器、浏览器图片请求策略、JavaScript 插件以及完整的 Intl 和 CSS 运行时均不随包提供。[用法和限制](shadcn.md#组件层可选配置)。

仍需框架或宿主提供信息的 10 项包括 Select 和 Combobox 各自的 aria-labelledby、aria-describedby、aria-errormessage、aria-invalid，以及 Toast.type 的辅助技术播报优先级和 ResizableHandle.hitAreaMargins 的指针精度分类。

- 浮层的 contentProps 接收对应原生控件的配置块。可用 ContentAttributes、MatchAnchorWidth、MinPopupWidth、AutoSizeWidth、AutoSizeHeight、InitialFocusNode、OnContent、OnDismissing 和 OverlayClosed 等配置面板。浏览器 HTMLAttributes、DOM 事件对象及 Reka 专属处理器没有一一对应的 CLR 类型。
- 模型由 Kotlin 可变属性引用持有。需要局部状态时可传默认值。renderValue、renderCell、renderPage 等渲染函数把作用域参数交给插槽，内部状态变化时仅更新该插槽。
- 网络传输、持久化、翻译、格式化以及复杂校验由应用注入处理函数。内置实现不会发起网络传输或写入用户配置。

"""
        val selected = all.filter { it.specific }
        val sections =
            specific.map { (part, fields) ->
                val slug = groups.entries.first { part in it.value }.key
                val ordered =
                    fields.flatMapIndexed { kind, keys ->
                        words(keys).map { key -> rows.getValue(part).single { it.kind == kind && it.key == key } }
                    }
                val link =
                    "[Vue 文档](https://shadcn.icecreamqaq.com/components/$slug.html#signatures) · [完整成员](shadcn-api.md#$slug)"
                "## $part\n\n$link\n\n${note(part)}\n\n${groupTable(ordered)}\n"
            }
        return header + totalTable(selected) + "\n\n" + intro + sections.joinToString("\n")
    }

    fun generate(checkOnly: Boolean) {
        generated("docs/shadcn-341.md", componentReport(), checkOnly)
        generated("docs/shadcn-api.md", api(), checkOnly)
        println("${groups.size} groups, ${all.size} members: ${states.zip(counts())}")
    }
}
