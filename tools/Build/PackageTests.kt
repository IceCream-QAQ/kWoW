package kwow.build

import System.IO.Compression.ZipArchiveMode
import System.IO.Compression.ZipFile
import System.IO.File
import System.IO.Path

private fun expectFailure(message: String, action: () -> Unit) {
    try {
        action()
    } catch (e: System.Exception) {
        check(e.Message.contains(message)) { "Expected '$message', got '${e.Message}'" }
        return
    }
    error("Expected failure: $message")
}

private fun checkVersionRules() {
    for (number in listOf("0.1.0-preview.2", "0.1.0-rc.2", "1.0.0", "2.10.31")) check(
        version(tag = "v$number") == number
    )
    check(version("0.1.0-dev") == "0.1.0-dev")
    for (tag in
        listOf(
            "1.0.0",
            "v",
            "v1.0",
            "v1.2.3.0",
            "v0.1.0-dev",
            "v0.1.0-dev.1",
            "v01.2.3",
            "v1.2.3+other",
            "v1.2.3-rc.01",
            "v1.2.3\nmode=publish",
            "v1.2.3-",
            "v1.2.3-../x",
        )) {
        expectFailure("") { version(tag = tag) }
    }
    for (mode in listOf("", "stage", "publish", "invalid")) check(
        releaseMode("workflow_dispatch", mode) == "check"
    )
    for (mode in listOf("check", "stage", "publish")) check(releaseMode("push", mode) == mode)
    check(releaseMode("push", "") == "check")
    expectFailure("NUGET_MODE") { releaseMode("push", "invalid") }

    var calls = 0
    checkAvailability("0.1.0", verbose = false) {
        calls++
        404 to ""
    }
    check(calls == 8)
    expectFailure("already published for WowUI.Kotlin") {
        checkAvailability("0.1.0", verbose = false) { id ->
            200 to if (id == "WowUI.Kotlin") """{"versions":["0.1.0"]}""" else """{"versions":["0.0.1"]}"""
        }
    }
    expectFailure("HTTP 503") { checkAvailability("0.1.0", verbose = false) { 503 to "busy" } }
    expectFailure("Invalid NuGet.org response") {
        checkAvailability("0.1.0", verbose = false) { 200 to """{"versions":"not a list"}""" }
    }
}

internal fun testPackages(plan: Options) {
    checkVersionRules()
    verifyPackages(plan.feed, plan.version)
    var tested = 0
    fun reject(message: String, change: (String, String) -> Unit) {
        temporaryDirectory { dir ->
            for (name in packages.keys.map { "$it.${plan.version}.nupkg" } + "SHA256SUMS") {
                File.Copy(Path.Combine(plan.feed, name), Path.Combine(dir, name))
            }
            change(dir, "$dir/WowUI.Kotlin.${plan.version}.nupkg")
            expectFailure(message) { verifyPackages(dir, plan.version) }
            tested++
        }
    }
    reject("Package set mismatch") { _, core -> File.Delete(core) }
    reject("Package set mismatch") { dir, _ -> File.WriteAllText("$dir/extra.0.0.1.nupkg", "") }
    reject("checksums") { dir, _ -> File.WriteAllText("$dir/SHA256SUMS", "wrong manifest") }
    reject("checksums") { _, core -> File.AppendAllText(core, "changed after verification") }
    reject("Missing assembly in WowUI.Shadcn: lib/$framework/shadcn.interop.dll") { dir, _ ->
        val zip = ZipFile.Open("$dir/WowUI.Shadcn.${plan.version}.nupkg", ZipArchiveMode.Update)
        try {
            zip.GetEntry("lib/$framework/shadcn.interop.dll")!!.Delete()
        } finally {
            zip.Dispose()
        }
    }
    reject("Unexpected package content") { _, core ->
        val zip = ZipFile.Open(core, ZipArchiveMode.Update)
        try {
            zip.CreateEntry("lib/$framework/unexpected.pdb")
        } finally {
            zip.Dispose()
        }
    }
    reject("Duplicate ZIP entry") { _, core ->
        val zip = ZipFile.Open(core, ZipArchiveMode.Update)
        try {
            zip.CreateEntry("README.md")
        } finally {
            zip.Dispose()
        }
    }
    println("Version, delivery mode, availability and batch checks passed ($tested corrupt batches rejected)")
}
