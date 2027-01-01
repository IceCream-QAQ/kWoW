package kwow.build

import System.IO.Compression.CompressionLevel
import System.IO.Compression.CompressionMode
import System.IO.Compression.ZLibStream
import System.IO.MemoryStream
import kotlin.math.abs

// Both fixtures capture 480 x 420 logical pixels at 2x. Only keep the three
// channels measured by the comparison, in top-to-bottom scanline order.
internal const val width = 960
internal const val height = 840

private fun UByteArray.byte(offset: Int) = this[offset].toInt()

private fun UByteArray.little(offset: Int) =
    byte(offset) or (byte(offset + 1) shl 8) or (byte(offset + 2) shl 16) or (byte(offset + 3) shl 24)

private fun UByteArray.big(offset: Int) =
    (byte(offset) shl 24) or (byte(offset + 1) shl 16) or (byte(offset + 2) shl 8) or byte(offset + 3)

private fun UByteArray.setBig(offset: Int, value: Int) {
    for (index in 0..3) this[offset + index] = (value ushr (24 - index * 8)).toUByte()
}

internal fun decodeBmp(src: UByteArray): UByteArray {
    require(
        src.size >= 54 &&
            src.byte(0) == 66 &&
            src.byte(1) == 77 &&
            src.byte(28) == 24 &&
            src.byte(29) == 0 &&
            src.little(30) == 0
    ) {
        "Expected an uncompressed BMP24"
    }
    val h = src.little(22)
    val start = src.little(10)
    val stride = (3 * width + 3) and -4
    require(src.little(18) == width && abs(h) == height && start in 54..(src.size - stride * height)) {
        "Invalid BMP dimensions"
    }
    val rgb = UByteArray(width * height * 3)
    var target = 0
    for (y in 0 until height) {
        var offset = start + stride * (if (h < 0) y else height - 1 - y)
        for (x in 0 until width) {
            rgb[target++] = src[offset + 2]
            rgb[target++] = src[offset + 1]
            rgb[target++] = src[offset]
            offset += 3
        }
    }
    return rgb
}

private val signature = ubyteArrayOf(137u, 80u, 78u, 71u, 13u, 10u, 26u, 10u)
private const val header = 0x49484452 // IHDR
private const val pixels = 0x49444154 // IDAT
private const val end = 0x49454E44 // IEND

private val crcTable =
    IntArray(256) { index ->
        var c = index
        repeat(8) { c = (c ushr 1) xor (if (c and 1 == 0) 0 else 0xEDB88320.toInt()) }
        c
    }

private fun crc(data: UByteArray, begin: Int, size: Int): Int {
    var value = -1
    val table = crcTable
    for (i in begin until begin + size) value = table[(value xor data.byte(i)) and 255] xor (value ushr 8)
    return value.inv()
}

private fun paeth(left: Int, above: Int, corner: Int): Int {
    val p = left + above - corner
    val a = abs(p - left)
    val b = abs(p - above)
    val c = abs(p - corner)
    return if (a <= b && a <= c) left else if (b <= c) above else corner
}

// Playwright screenshots are non-interlaced 8-bit RGB or RGBA PNGs.
// Reject unsupported headers and bound the decompression to the fixed frame size.
internal fun decodePng(src: UByteArray): UByteArray {
    require(src.size >= 45 && signature.indices.all { src[it] == signature[it] }) { "Invalid PNG signature" }
    val data = MemoryStream()
    var channels = 0
    var pos = signature.size
    val raw: UByteArray
    try {
        while (true) {
            require(pos <= src.size - 12) { "Truncated PNG chunk" }
            val count = src.big(pos)
            require(count in 0..(src.size - pos - 12)) { "Bad PNG chunk length" }
            val kind = src.big(pos + 4)
            require(crc(src, pos + 4, count + 4) == src.big(pos + 8 + count)) { "PNG checksum mismatch" }
            pos += 8
            when (kind) {
                header -> {
                    require(pos == 16 && count == 13 && src.big(pos) == width && src.big(pos + 4) == height) {
                        "Invalid PNG dimensions"
                    }
                    require(
                        src.byte(pos + 8) == 8 &&
                            src.byte(pos + 10) == 0 &&
                            src.byte(pos + 11) == 0 &&
                            src.byte(pos + 12) == 0
                    )
                    channels =
                        when (src.byte(pos + 9)) {
                            2 -> 3
                            6 -> 4
                            else -> error("Expected RGB or RGBA PNG")
                        }
                }
                pixels -> {
                    require(channels > 0)
                    data.Write(src, pos, count)
                }
                end -> break
            }
            pos += count + 4
        }
        check(channels > 0)
        data.Position = 0L
        raw = UByteArray((width * channels + 1) * height)
        val inflate = ZLibStream(data, CompressionMode.Decompress)
        try {
            inflate.ReadExactly(raw, 0, raw.size)
            check(inflate.ReadByte() == -1) { "Too much image data" }
        } finally {
            inflate.close()
        }
    } finally {
        data.close()
    }
    val stride = width * channels + 1
    val rgb = UByteArray(width * height * 3)
    var dest = 0
    for (y in 0 until height) {
        val filter = raw.byte(y * stride)
        val first = y * stride + 1
        for (i in first until first + stride - 1) {
            val left = if (i >= first + channels) raw.byte(i - channels) else 0
            val up = if (y > 0) raw.byte(i - stride) else 0
            val predictor =
                when (filter) {
                    0 -> 0
                    1 -> left
                    2 -> up
                    3 -> (left + up) / 2
                    4 ->
                        paeth(left, up, if (y > 0 && i >= first + channels) raw.byte(i - stride - channels) else 0)
                    else -> error("Invalid scanline filter $filter")
                }
            val value = (raw.byte(i) + predictor).toUByte()
            raw[i] = value
            if ((i - first) % channels < 3) rgb[dest++] = value
        }
    }
    return rgb
}

private fun MemoryStream.chunk(type: Int, data: UByteArray) {
    val chunk = UByteArray(12 + data.size)
    chunk.setBig(0, data.size)
    chunk.setBig(4, type)
    data.copyInto(chunk, 8)
    chunk.setBig(chunk.size - 4, crc(chunk, 4, data.size + 4))
    Write(chunk, 0, chunk.size)
}

internal fun encodePng(rgb: UByteArray): UByteArray {
    val info = UByteArray(13)
    info.setBig(0, width)
    info.setBig(4, height)
    info[8] = 8u
    info[9] = 2u
    val output = MemoryStream()
    val data = MemoryStream()
    try {
        val deflate = ZLibStream(data, CompressionLevel.Optimal, true)
        try {
            for (line in 0 until height) {
                deflate.WriteByte(0u)
                deflate.Write(rgb, line * width * 3, width * 3)
            }
        } finally {
            deflate.close()
        }
        output.Write(signature, 0, signature.size)
        output.chunk(header, info)
        output.chunk(pixels, data.ToArray())
        output.chunk(end, UByteArray(0))
        return output.ToArray()
    } finally {
        data.close()
        output.close()
    }
}
