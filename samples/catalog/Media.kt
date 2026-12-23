package samples.catalog

import System.Convert
import System.IO.BinaryWriter
import System.IO.MemoryStream
import WowUI.AntDesign.AntCarouselSlide
import wowui.kotlin.*
import wowui.kotlin.antdesign.*
import kotlin.math.abs

// Produce offline BMP swatches for the real WowUI decoder, including the preview lightbox.
private fun seascape(sky: Int, sea: Int, ridge: Int, sun: Int): String {
    val image = MemoryStream()
    val writer = BinaryWriter(image)
    try {
        val width = 240
        val height = 132
        val length = width * height * 4
        writer.Write(0x4d42.toShort())
        writer.Write(54 + length)
        writer.Write(0)
        writer.Write(54)
        writer.Write(40)
        writer.Write(width)
        writer.Write(height)
        writer.Write(1.toShort())
        writer.Write(32.toShort())
        writer.Write(0)
        writer.Write(length)
        repeat(4) { writer.Write(0) }
        for (y in 0 until height) {
            for (x in 0 until width) {
                val dx = x - sun
                val dy = y - 84
                val color = when {
                    y < 46 - x / 2 || y < (x - 186) / 2 -> ridge
                    y < 58 -> if (y % 7 == 0 && abs(dx + (y % 3) * 7 - 6) < y / 3) 0xffe4a0 else sea
                    y < 85 - abs(x - 42) / 3 || y < 79 - abs(x - 236) / 2 -> ridge
                    dx * dx + dy * dy < 420 -> 0xffefc1
                    else -> sky
                }
                writer.Write(color or -0x1000000)
            }
        }
        writer.Flush()
        return "data:image/bmp;base64," + Convert.ToBase64String(image.ToArray())
    } finally {
        writer.Dispose()
    }
}

internal class Media : Demo(
    "/media", "images", "图片与媒体", "Images and media",
    "点击图片打开预览，使用轮播箭头切换海岸时刻。", "Open a preview or use the carousel arrows to explore the coast.",
    "Carousel Image ImagePreviewGroup QRCode Watermark",
    """
    AntImage(source, "Cape Light", 240, 132)
    AntImagePreviewGroup(images)
    AntQRCode("https://github.com/joesdu/wow-ui")
    """
) {
    private val images by lazy {
        listOf(seascape(0x95dbe5, 0x168993, 0x176572, 152),
            seascape(0xf7ad7c, 0xa57284, 0x653e66, 112),
            seascape(0x7c91bc, 0x455978, 0x223753, 173))
    }
    private var slide by state(0)
    override fun UiScope.render(p: Look) {
        val names = listOf(p.t("清晨", "Morning"), p.t("黄昏", "Sunset"), p.t("入夜", "Night"))
        val colors = listOf("#227d91", "#b36350", "#374b71")
        panel(p, p.t("图片预览", "Image preview")) {
            HStack(spacing = 32) {
                AntImage(images[0], names[0], 240, 132)
                AntImagePreviewGroup(images, 124, 78)
                AntQRCode("https://github.com/joesdu/wow-ui", 126)
            }
        }
        panel(p, p.t("轮播与水印", "Carousel and watermark")) {
            AntCarousel(names.mapIndexed { i, name ->
                AntCarouselSlide("scene-$i", name, "Cape Light  0${i + 1}", Color(colors[i]).native)
            }, 130).Configure { carousel ->
                carousel.Arrows = true
                carousel.AfterChange = { slide = it }
            }
            AntWatermark("kWoW") {
                VStack { Text { names[slide] }.font(Font.headline).foregroundColor(p.ink) }
                    .height(90).centered().background(p.canvas)
            }
        }
    }
}
