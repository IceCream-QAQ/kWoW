package samples

import samples.catalog.AntCatalog
import shadcn.kwow.shadcn
import wowui.kotlin.hosting.*

// Consume the gallery switches before passing host options (FPS, smoke test, etc.) to WowUI.
private class SampleOptions(args: Array<String>) {
    val demo = args.firstOrNull()?.takeUnless { it.startsWith("--") }
    val host = mutableListOf<String>()
    var renderer: String? = null
    var route: String? = null
    var dark = false
    var compact = false

    init {
        var index = if (demo == null) 0 else 1
        while (index < args.size) {
            val arg = args[index++]
            val key = arg.substringBefore('=')
            if (arg == "--dark") {
                dark = true
                continue
            }
            if (key != "--renderer" && key != "--engine" && key != "--route" && key != "--theme") {
                host.add(arg)
                continue
            }
            val value = if ('=' in arg) arg.substringAfter('=') else args.getOrNull(index++)
            require(!value.isNullOrBlank() && !value.startsWith("--")) { "Missing value for $key" }
            when (key) {
                "--renderer", "--engine" -> renderer = when (value.lowercase()) {
                    "gpu", "default" -> "gpu"
                    "impeller", "nimpeller" -> "impeller"
                    else -> error("Unknown renderer '$value'. Use gpu or impeller.")
                }
                "--route" -> route = value
                "--theme" -> {
                    val theme = value.lowercase()
                    compact = theme == "compact" || theme == "dark-compact"
                    require(compact || theme == "light" || theme == "dark") {
                        "Unknown theme '$value'. Use light, dark or dark-compact."
                    }
                    dark = theme == "dark" || compact
                }
            }
        }
    }
}

fun main(args: Array<String>) {
    val options = SampleOptions(args)
    check(application(options.host.toTypedArray()) {
        when (options.renderer) {
            "gpu" -> gpu()
            "impeller" -> impeller()
        }
        when (options.demo ?: "counter") {
            "counter" -> window("kWoW · 计数器") {
                size(380, 320)
                minSize(300, 280)
                content { Counter() }
            }
            "todo" -> window("kWoW · 今日清单") {
                size(600, 440)
                minSize(440, 340)
                content { Todo() }
            }
            "shadcn" -> if (options.route?.startsWith("/components") == true) {
                val gallery = ShadcnGallery(options.dark, options.route?.substringAfter("/components/", "") ?: "")
                builder.shadcn { gallery.palette() }
                window("kWoW · shadcn 组件图鉴") {
                    size(1120, 800)
                    minSize(1024, 680)
                    content { gallery }
                }
            } else {
                val picker = options.route == "/themes"
                val demo = ShadcnDemo(options.dark, picker)
                builder.shadcn { demo.palette() }
                window("kWoW · shadcn") {
                    size(980, if (picker) 896 else 584)
                    minSize(880, 500)
                    content { demo }
                }
            }
            "catalog" -> {
                val route = options.route
                val catalog = AntCatalog(route ?: "/studio", initialDark = options.dark, compact = options.compact)
                require(route == null || route in catalog.destinations) { "Routes: ${catalog.destinations}" }
                catalog.install(builder)
                window("kWoW · Ant Design 控件图鉴") {
                    size(1184, 824)
                    minSize(1120, 720)
                    content { catalog }
                }
            }
            "postcard" -> {
                val catalog = Catalog()
                catalog.install(builder)
                window("kWoW · 海岸来信") {
                    size(932, 508)
                    minSize(924, 508)
                    content { catalog }
                }
            }
            else -> error("用法：Samples [counter|todo|catalog|postcard|shadcn] [--renderer gpu|impeller] [--route=/studio] [--dark] [--headless]")
        }
    } == 0)
}
