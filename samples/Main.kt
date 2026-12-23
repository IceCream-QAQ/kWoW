package samples

import wowui.kotlin.hosting.*
import samples.catalog.AntCatalog

fun main(args: Array<String>) {
    val demo = args.firstOrNull()?.takeUnless { it.startsWith("--") }
    val route = args.firstOrNull { it.startsWith("--route=") }?.substringAfter('=')
    val options = args.drop(if (demo == null) 0 else 1).filterNot { it.startsWith("--route=") }.toTypedArray()
    check(application(options) {
        when (demo ?: "counter") {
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
            "catalog" -> {
                val catalog = AntCatalog(route ?: "/studio")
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
            else -> error("用法：Samples [counter|todo|catalog|postcard] [--route=/studio] [--headless]")
        }
    } == 0)
}
