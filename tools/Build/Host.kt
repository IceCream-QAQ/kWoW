package kwow.build

import System.Diagnostics.Process
import System.Diagnostics.ProcessStartInfo
import System.Environment
import System.IO.Directory
import System.IO.File
import System.IO.Path

internal fun env(name: String): String? = Environment.GetEnvironmentVariable(name)?.takeIf { it.isNotEmpty() }

private fun findRoot(start: String): String? {
    var path = Path.GetFullPath(start)
    while (true) {
        if (File.Exists(Path.Combine(path, "kWoW.slnx"))) return path
        path = Directory.GetParent(path)?.FullName ?: return null
    }
}

internal val root =
    findRoot(Directory.GetCurrentDirectory())
        ?: findRoot(System.AppContext.BaseDirectory)
        ?: error("Run the build tool in a kWoW checkout")

internal fun path(relative: String): String = Path.GetFullPath(relative, root)

internal fun read(relative: String): String = File.ReadAllText(path(relative))

internal fun write(relative: String, text: String) {
    val file = path(relative)
    Directory.CreateDirectory(Path.GetDirectoryName(file)!!)
    File.WriteAllText(file, text)
}

internal fun <T> temporaryDirectory(block: (String) -> T): T {
    val directory = Directory.CreateTempSubdirectory("kwow-").FullName
    try {
        return block(directory)
    } finally {
        Directory.Delete(directory, true)
    }
}

// Pass paths and user-supplied arguments as separate values on every platform.
internal fun execute(
    command: String,
    args: List<String>,
    dir: String = root,
    variables: Map<String, String> = emptyMap(),
    capture: Boolean = false,
): String {
    val info = ProcessStartInfo(command)
    info.WorkingDirectory = dir
    info.UseShellExecute = false
    info.RedirectStandardOutput = capture
    for (arg in args) info.ArgumentList.Add(arg)
    for ((name, value) in variables) info.Environment[name] = value

    val child = Process.Start(info) ?: error("Cannot start $command")
    try {
        val output = if (capture) child.StandardOutput.ReadToEnd() else ""
        child.WaitForExit()
        check(child.ExitCode == 0) { "$command failed with exit code ${child.ExitCode} in $dir\n$output" }
        return output.trim()
    } finally {
        child.Dispose()
    }
}

internal object Dotnet {
    private val home =
        env("HOME") ?: env("USERPROFILE") ?: Environment.GetFolderPath(Environment.SpecialFolder.UserProfile)
    private val executable = if (System.OperatingSystem.IsWindows()) "dotnet.exe" else "dotnet"
    private val local = path(".tools/dotnet")
    private val searchPath = env("PATH").orEmpty()
    private val sdk = when {
        File.Exists("$local/$executable") -> local
        !env("DOTNET_ROOT").isNullOrEmpty() -> env("DOTNET_ROOT")
        searchPath.split(Path.PathSeparator).any { File.Exists(Path.Combine(it, executable)) } -> null
        File.Exists("$home/.dotnet/$executable") -> "$home/.dotnet"
        else -> null
    }
    val packages = env("NUGET_PACKAGES") ?: "$home/.nuget/packages"

    private val environment =
        buildMap<String, String> {
            put("DOTNET_CLI_USE_MSBUILD_SERVER", "0")
            put("NUGET_PACKAGES", packages)
            // DotKt also invokes dotnet by name during reference projection.
            if (sdk != null && File.Exists("$sdk/$executable")) {
                put("DOTNET_ROOT", sdk)
                put("PATH", sdk + Path.PathSeparator + searchPath)
            }
            if (sdk == local && env("DOTNET_CLI_HOME") == null) put("DOTNET_CLI_HOME", path(".tools/home"))
            if (env("JAVA_HOME") == null && File.Exists("/usr/libexec/java_home")) {
                put("JAVA_HOME", execute("/usr/libexec/java_home", listOf("-v", "21"), capture = true))
            }
        }

    fun run(args: List<String>, dir: String = root, variables: Map<String, String> = emptyMap()) {
        val command = if (sdk != null && File.Exists("$sdk/$executable")) "$sdk/$executable" else executable
        execute(command, args, dir, environment + variables)
    }
}
