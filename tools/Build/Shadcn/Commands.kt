package kwow.build

import System.IO.Directory
import System.IO.File
import System.IO.Path

internal fun generated(file: String, content: String, checkOnly: Boolean) {
    if (checkOnly) {
        check(read(file).replace("\r\n", "\n") == content) { "Out of date: $file" }
        println("Checked $file")
    } else {
        write(file, content)
        println("Wrote $file")
    }
}

private fun captureVue(requested: List<String>) {
    val folder = path("$renderDir/native")
    val names =
        requested.ifEmpty {
            Directory.GetFiles(folder, "light-*.bmp")
                .map { Path.GetFileNameWithoutExtension(it)!!.removePrefix("light-") }
                .sorted()
        }
    require(names.isNotEmpty() && File.Exists("$folder/image.txt")) { "Capture the WowUI reference set first" }
    val components = Audit().groups.values.map { it.first() }.toSet()
    for (name in names) require(name in components) { "Unknown component $name" }
    Directory.CreateDirectory(path("$renderDir/vue"))
    execute("node", listOf("$reviewDir/capture-vue.mjs") + names)
}

private fun captureNative(names: List<String>) {
    Dotnet.run(
        listOf(
            "build",
            "tests/Tests.csproj",
            "-c",
            "Release",
            "-m:1",
            "--disable-build-servers",
            "-p:RestoreLockedMode=true",
        )
    )
    Dotnet.run(listOf("tests/bin/Release/$framework/Tests.dll", "--capture-shadcn", "$renderDir/native") + names)
}

internal fun shadcn(args: List<String>) {
    val command = args.firstOrNull()
    val options = args.drop(1)
    val checkOnly = "--check" in options
    val rest = options.filter { it != "--check" }
    require(!checkOnly || command == "colors" || command == "audit") { "--check is for colors and audit" }
    when (command) {
        "colors" -> {
            require(rest.size == 1) { "Expected a local themes.ts" }
            generateColors(rest.single(), checkOnly)
        }
        "audit" -> {
            require(rest.size <= 1) { "Expected at most one reference directory" }
            val audit = Audit()
            rest.firstOrNull()?.let { audit.validate(it) }
            audit.generate(checkOnly)
        }
        "compare" -> {
            require(rest.size <= 1)
            compareFrames(rest.firstOrNull() ?: "wow")
        }
        "report" -> {
            require(rest.isEmpty())
            renderReport()
        }
        "capture-native" -> captureNative(rest)
        "capture-vue" -> captureVue(rest)
        "check-report" -> {
            require(rest.isEmpty())
            execute("node", listOf("$reviewDir/check-report.mjs", Audit().groups.size.toString()))
        }
        else -> error("Unknown shadcn command: $command")
    }
}
