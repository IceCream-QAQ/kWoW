package kwow.build

import System.Environment
import System.IO.File
import System.IO.Path

private val usage =
    """
        dotnet run --project tools/Build -- <command>
          run <sample> [arguments...]      Start a sample, e.g. run shadcn --route=/components --headless
          build                            Locked Release build
          test [--desktop]                 Tests and six headless sample runs
          pack                             Build, pack and write verified SHA256SUMS
          verify [--desktop] [--nuget-org] Full build, tests, pack, negative tests and isolated consumers
          verify-package [--nuget-org]     Test the existing batch in isolated C# and Kotlin apps
          check [directory] [--write-checksums]   Validate a package directory
          test-packages                    Offline checks including deliberate package corruption
          version [--tag vX.Y.Z] | ids | availability --version X.Y.Z
          shadcn colors <themes.ts> [--check] | audit [reference directory] [--check]
          shadcn compare [before|wow] | report
          shadcn capture-native | capture-vue [components...] | check-report
        Use --version X.Y.Z for an explicit build version and --packages DIR to select the package directory.
        Only the GitHub Actions delivery job can upload packages.
    """
        .trimIndent()

internal data class Options(
    val version: String,
    val feed: String,
    val desktop: Boolean = false,
    val online: Boolean = false,
    val writeChecksums: Boolean = false,
)

private fun options(command: String, args: List<String>): Options {
    var tag: String? = null
    var requested: String? = null
    var directory: String? = null
    var desktop = false
    var online = false
    var sums = false
    var i = 0
    fun next(flag: String): String {
        val value = args.getOrNull(i++)
        require(value != null && value.isNotBlank() && !value.startsWith("--")) { "Missing value for $flag" }
        return value
    }
    while (i < args.size) {
        val arg = args[i++]
        when {
            arg == "--version" && requested == null -> requested = next(arg)
            arg == "--tag" && command == "version" && tag == null -> tag = next(arg)
            arg == "--packages" &&
                directory == null &&
                command in listOf("pack", "verify", "verify-package", "check", "test-packages") ->
                directory = next(arg)
            arg == "--desktop" && command in listOf("test", "verify") -> desktop = true
            arg == "--nuget-org" && command in listOf("verify-package", "verify") -> online = true
            arg == "--write-checksums" && command == "check" -> sums = true
            command == "check" && !arg.startsWith("-") && directory == null -> directory = arg
            else -> error("Unexpected argument for $command: $arg")
        }
    }
    require(command != "availability" || requested != null) { "availability requires --version" }
    val resolved = version(requested, tag)
    val feed = directory ?: if (requested == null) "artifacts/packages" else "artifacts/releases/$resolved"
    return Options(resolved, path(feed), desktop, online, sums)
}

private val msbuild = listOf("--disable-build-servers", "-m:1")

private fun sample(arguments: List<String>) {
    Dotnet.run(listOf("build", "samples/Samples.csproj", "-c", "Release", "-p:RestoreLockedMode=true") + msbuild)
    Dotnet.run(listOf("samples/bin/Release/$framework/Samples.dll") + arguments)
}

private fun pipeline(command: String, plan: Options) {
    val common = msbuild + listOf("-p:Version=${plan.version}", "-p:ContinuousIntegrationBuild=true")
    println("kWoW $command ${plan.version}")
    Dotnet.run(listOf("restore", "kWoW.slnx", "--locked-mode") + common)
    Dotnet.run(listOf("build", "kWoW.slnx", "-c", "Release", "--no-restore") + common)
    if (command == "build") return
    if (command != "pack") {
        checkShadcnTools()
        val tests = "tests/bin/Release/$framework/Tests.dll"
        val samples = "samples/bin/Release/$framework/Samples.dll"
        Dotnet.run(listOf(tests))
        if (plan.desktop) Dotnet.run(listOf(tests, "--desktop"))
        for (demo in listOf("counter", "todo", "postcard", "catalog", "shadcn")) Dotnet.run(
            listOf(samples, demo, "--headless")
        )
        Dotnet.run(listOf(samples, "shadcn", "--route=/components", "--headless"))
        if (command == "test") return
    }
    Dotnet.run(listOf("pack", "kWoW.slnx", "-c", "Release", "--no-build", "-o", plan.feed) + common)
    verifyPackages(plan.feed, plan.version, true)
    if (command == "verify") {
        testPackages(plan)
        verifyConsumers(plan)
    }
}

internal fun releaseMode(event: String, requested: String): String {
    if (event == "workflow_dispatch") return "check"
    require(event == "push" && requested in listOf("", "check", "stage", "publish")) {
        "Unexpected CI event or NUGET_MODE"
    }
    return requested.ifEmpty { "check" }
}

private fun github() {
    val event = env("GITHUB_EVENT_NAME") ?: error("Missing GitHub event")
    val mode = releaseMode(event, env("REQUESTED_MODE").orEmpty())
    val number =
        if (event == "push") {
            check(env("GITHUB_REF_TYPE") == "tag") { "Expected a release tag" }
            execute("git", listOf("merge-base", "--is-ancestor", "HEAD", "refs/remotes/origin/master"))
            version(tag = env("GITHUB_REF_NAME") ?: error("Missing tag"))
        } else version(env("INPUT_VERSION"))
    val runner = env("RUNNER_TEMP") ?: error("Missing runner directory")
    val output = env("GITHUB_OUTPUT") ?: error("Missing output path")
    val summary = env("GITHUB_STEP_SUMMARY") ?: error("Missing GitHub summary")
    val plan = Options(number, Path.Combine(runner, "packages"), online = true)
    val commit = revision() ?: error("Missing revision")
    File.AppendAllText(summary, "### kWoW $number\n\nMode: **$mode**\n\nCommit: $commit\n\n")
    if (mode != "check") availability(number)
    pipeline("verify", plan)
    execute("git", listOf("diff", "--exit-code", "HEAD", "--"))
    verifyPackages(plan.feed, number)
    val manifest = Path.Combine(plan.feed, "SHA256SUMS")
    File.AppendAllText(output, "version=$number\nmode=$mode\nsums=${sha256(manifest)}\n")
    File.AppendAllText(summary, File.ReadAllText(manifest).prependIndent("    ") + "\n")
}

private fun dispatch(args: List<String>) {
    when (val command = args.firstOrNull() ?: "help") {
        "help",
        "-h",
        "--help" -> println(usage)
        "run" -> sample(args.drop(1))
        "ci" -> {
            require(args.size == 1)
            github()
        }
        "ids" -> {
            require(args.size == 1)
            println(packages.keys.joinToString("\n"))
        }
        "shadcn" -> shadcn(args.drop(1))
        else -> {
            val plan = options(command, args.drop(1))
            when (command) {
                "version" -> println(plan.version)
                "availability" -> availability(plan.version)
                "check" -> verifyPackages(plan.feed, plan.version, plan.writeChecksums)
                "test-packages" -> testPackages(plan)
                "verify-package" -> {
                    verifyPackages(plan.feed, plan.version)
                    verifyConsumers(plan)
                }
                "build",
                "test",
                "pack",
                "verify" -> pipeline(command, plan)
                else -> error("Unknown command: $command\n$usage")
            }
        }
    }
}

fun main(args: Array<String>) {
    try {
        dispatch(args.toList())
    } catch (failure: System.Exception) {
        System.Console.Error.WriteLine("kWoW: " + failure.Message)
        if (env("KWOW_TRACE") == "1") System.Console.Error.WriteLine(failure.ToString())
        Environment.Exit(1)
    }
}
