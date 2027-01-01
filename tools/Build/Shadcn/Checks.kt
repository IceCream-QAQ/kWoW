package kwow.build

import System.Text.Json.JsonDocument

// Always runnable on a headless checkout, without Vue, a display or local captures.
internal fun checkShadcnTools() {
    val audit = Audit()
    audit.generate(checkOnly = true)
    check(packed("oklch(1 0 0)") == "C(0xFFFFFFFFu)")
    check(packed("oklch(0 0 0 / 50%)") == "C(0x80000000u)")

    for (flag in listOf(true, false)) {
        val row = Member("Switch", 0, "checked", 0, "", flag)
        val doc = JsonDocument.Parse(row.render())
        try {
            check(doc.RootElement.GetProperty("specific").GetBoolean() == flag)
        } finally {
            doc.Dispose()
        }
    }
    val frame = UByteArray(width * height * 3)
    frame[1] = 191u
    frame[width * 3] = 128u
    frame[frame.lastIndex] = 255u
    check(decodePng(encodePng(frame)).contentEquals(frame)) { "PNG round trip changed pixels" }
    println("shadcn palette, report JSON and PNG checks passed")
}
