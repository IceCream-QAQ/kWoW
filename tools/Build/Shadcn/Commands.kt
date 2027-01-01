package kwow.build

internal fun generated(file: String, content: String, checkOnly: Boolean) {
    if (checkOnly) {
        check(read(file).replace("\r\n", "\n") == content) { "Out of date: $file" }
        println("Checked $file")
    } else {
        write(file, content)
        println("Wrote $file")
    }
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
        else -> error("Unknown shadcn command: $command")
    }
}
