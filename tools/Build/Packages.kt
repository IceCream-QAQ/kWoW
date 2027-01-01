package kwow.build

import System.IO.Compression.ZipArchive
import System.IO.Compression.ZipFile
import System.IO.Directory
import System.IO.File
import System.IO.FileInfo
import System.IO.MemoryStream
import System.IO.Path
import System.Net.Http.HttpClient
import System.Security.Cryptography.SHA256
import System.Text.Encoding
import System.Text.Json.JsonDocument
import System.Text.Json.JsonValueKind
import System.Xml.Linq.XDocument
import System.Xml.Linq.XElement
import System.Xml.Linq.XName

// Iteration order is the dependency order in SHA256SUMS and in the isolated delivery job.
internal val packages =
    linkedMapOf(
        "WowUI.Kotlin" to "WowUI.Kotlin",
        "WowUI.Shadcn" to "shadcn",
        "WowUI.Kotlin.Hosting" to "WowUI.Kotlin.Hosting",
        "WowUI.Kotlin.Icons" to "WowUI.Kotlin.Icons",
        "WowUI.Kotlin.Localization" to "WowUI.Kotlin.Localization",
        "WowUI.Kotlin.Router" to "WowUI.Kotlin.Router",
        "WowUI.Kotlin.AntDesign" to "WowUI.Kotlin.AntDesign",
        "WowUI.Kotlin.Shadcn" to "shadcn.kwow",
    )

internal const val nugetSource = "https://api.nuget.org/v3/index.json"

private fun XElement.element(name: String): XElement =
    Element(XName.Get(name, Name.NamespaceName)) ?: error("Missing <$name> in ${Name.LocalName}")

private fun XElement.attribute(name: String) = Attribute(XName.Get(name))?.Value

private val props by lazy { XDocument.Load(path("Directory.Build.props")).Root!!.element("PropertyGroup") }

private fun property(name: String) = props.element(name).Value

internal val framework by lazy { property("TargetFramework") }
internal val dotktVersion by lazy {
    val doc = JsonDocument.Parse(read("global.json"))
    try {
        doc.RootElement.GetProperty("msbuild-sdks").GetProperty("DotKt.Sdk").GetString()!!
    } finally {
        doc.Dispose()
    }
}

internal fun version(value: String? = null, tag: String? = null): String {
    require(tag == null || value == null) { "Specify either --tag or --version" }
    val text =
        when {
            tag != null -> {
                require(tag.startsWith('v')) { "Release tags must start with v" }
                tag.drop(1)
            }
            value != null -> value
            else ->
                listOf(property("VersionPrefix"), property("VersionSuffix"))
                    .filter { it.isNotEmpty() }
                    .joinToString("-")
        }
    val number = "(?:0|[1-9][0-9]*)"
    val pattern = Regex("$number\\.$number\\.$number(?:-([a-z0-9-]+(?:\\.[a-z0-9-]+)*))?")
    require(text.length in 1..64 && pattern.matches(text)) {
        "Expected a version such as 0.1.0 or 0.1.0-preview.2"
    }
    val suffix = text.substringAfter('-', "")
    for (part in suffix.split('.')) {
        require(!(part.length > 1 && part.startsWith('0') && part.all { it.isDigit() })) {
            "Numeric prerelease components cannot have leading zeroes"
        }
    }
    if (tag != null)
        require(suffix != "dev" && !suffix.startsWith("dev.") && !suffix.startsWith("dev-")) {
            "Development versions cannot be released"
        }
    return text
}

internal fun checkAvailability(version: String, verbose: Boolean = true, lookup: (String) -> Pair<Int, String>) {
    val collisions = mutableListOf<String>()
    for (name in packages.keys) {
        val (status, body) = lookup(name)
        if (status == 404) {
            if (verbose) println("$name: no versions found")
            continue
        }
        check(status == 200) { "NuGet.org returned HTTP $status for $name" }
        val json = JsonDocument.Parse(body)
        try {
            val versions = json.RootElement.GetProperty("versions")
            check(versions.ValueKind == JsonValueKind.Array) { "Invalid NuGet.org response for $name" }
            for (entry in versions.EnumerateArray()) {
                if (version == entry.GetString()) collisions.add(name)
            }
            if (verbose) println("$name: ${versions.GetArrayLength()} known versions")
        } finally {
            json.Dispose()
        }
    }
    check(collisions.isEmpty()) { "Version $version is already published for ${collisions.joinToString()}" }
}

private fun HttpClient.versions(name: String): Pair<Int, String> {
    val url = "https://api.nuget.org/v3-flatcontainer/${name.lowercase()}/index.json"
    for (attempt in 0..2) {
        try {
            val response = GetAsync(url).GetAwaiter().GetResult()
            try {
                val status = System.Convert.ToInt32(response.StatusCode)
                if (attempt == 2 || (status < 500 && status != 429 && status != 408))
                    return status to response.Content.ReadAsStringAsync().GetAwaiter().GetResult()
            } finally {
                response.Dispose()
            }
        } catch (failure: System.Exception) {
            if (attempt == 2) throw failure
        }
        System.Threading.Thread.Sleep(1000 shl attempt)
    }
    error("Cannot query $name")
}

internal fun availability(version: String) {
    val client = HttpClient()
    try {
        client.Timeout = System.TimeSpan.FromSeconds(30.0)
        checkAvailability(version) { client.versions(it) }
    } finally {
        client.Dispose()
    }
}

internal fun revision(): String? {
    if (!Path.Exists(path(".git"))) {
        check(env("GITHUB_ACTIONS") == null) { "CI requires a Git checkout" }
        return null
    }
    return execute("git", listOf("rev-parse", "HEAD"), capture = true)
}

internal fun sha256(file: String) = System.Convert.ToHexStringLower(SHA256.HashData(File.ReadAllBytes(file)))

private fun expectedDependencies(id: String, project: String, version: String): Map<String, String> {
    val xml = XDocument.Load(path("src/$project/$project.csproj")).Root!!
    check(xml.element("PropertyGroup").element("PackageId").Value == id) { "PackageId mismatch in $project" }
    val deps = mutableMapOf("DotKt.Stdlib" to dotktVersion)
    for (ref in xml.Descendants(XName.Get("PackageReference"))) {
        check(ref.attribute("Version") == "$(WowUIVersion)") { "Unexpected reference in $project" }
        deps[ref.attribute("Include")!!] = property("WowUIVersion")
    }
    if (id != "WowUI.Kotlin" && id != "WowUI.Shadcn") deps["WowUI.Kotlin"] = version
    if (id == "WowUI.Kotlin.Shadcn") deps["WowUI.Shadcn"] = version
    return deps
}

internal fun ZipArchive.bytes(name: String): UByteArray {
    val entry = GetEntry(name) ?: error("Missing ZIP entry $name")
    val stream = entry.Open()
    val buffer = MemoryStream()
    try {
        stream.CopyTo(buffer)
        return buffer.ToArray()
    } finally {
        buffer.close()
        stream.close()
    }
}

internal fun <T> archive(file: String, action: (ZipArchive) -> T): T {
    val zip = ZipFile.OpenRead(file)
    try {
        return action(zip)
    } finally {
        zip.Dispose()
    }
}

private fun verifyManifest(meta: XElement, id: String, project: String, version: String, commit: String?) {
    val website = property("PackageProjectUrl")
    val fields =
        mapOf(
            "id" to id,
            "version" to version,
            "authors" to property("Authors"),
            "license" to "Apache-2.0",
            "readme" to "README.md",
            "icon" to "kwow.png",
            "projectUrl" to website,
            "releaseNotes" to read("packaging/RELEASE_NOTES.md").trim(),
        )
    for ((key, expected) in fields) check(meta.element(key).Value == expected) { "Unexpected $key in $id" }
    for (key in listOf("title", "description", "tags", "copyright")) check(meta.element(key).Value.isNotBlank()) {
        "Missing $key in $id"
    }
    val repo = meta.element("repository")
    check(repo.attribute("type") == "git" && repo.attribute("url") == "$website.git") {
        "Incorrect repository in $id"
    }
    if (commit != null) check(repo.attribute("commit") == commit) { "$id was not built at $commit" }
    val ns = meta.Name.NamespaceName
    val groups = mutableListOf<XElement>()
    for (group in meta.element("dependencies").Elements(XName.Get("group", ns))) groups.add(group)
    check(groups.size == 1 && groups[0].attribute("targetFramework") == framework) { "Unexpected TFM in $id" }
    val actual = mutableMapOf<String, String>()
    for (dependency in groups[0].Elements(XName.Get("dependency", ns))) {
        val dep = dependency.attribute("id")!!
        check(actual.put(dep, dependency.attribute("version")!!) == null) { "Duplicate dependency $dep in $id" }
    }
    val expected = expectedDependencies(id, project, version)
    check(actual == expected) { "Unexpected dependencies in $id: $actual, expected $expected" }
}

private fun verifyArchive(file: String, id: String, project: String, version: String, commit: String?) {
    val files =
        mutableMapOf(
            "README.md" to "src/$project/README.md",
            "LICENSE" to "LICENSE",
            "kwow.png" to "packaging/kwow.png",
        )
    val assemblies = mutableListOf("$project.dll")
    when (id) {
        "WowUI.Kotlin" -> {
            val target = "buildTransitive/WowUI.Kotlin.targets"
            files[target] = "src/$project/$target"
        }
        "WowUI.Shadcn" -> {
            files["SHADCN-LICENSE.txt"] = "src/$project/SHADCN-LICENSE.txt"
            assemblies.add("shadcn.interop.dll")
        }
        "WowUI.Kotlin.AntDesign" -> assemblies.add("WowUI.Kotlin.AntDesign.Interop.dll")
    }
    archive(file) { zip ->
        val nuspec = "$id.nuspec"
        val allowed =
            files.keys +
                listOf(nuspec, "_rels/.rels", "[Content_Types].xml") +
                assemblies.map { "lib/$framework/$it" }
        val metadata = Regex("package/services/metadata/core-properties/[a-zA-Z0-9]+\\.psmdcp")
        val seen = mutableSetOf<String>()
        for (entry in zip.Entries) {
            val name = entry.FullName
            check(seen.add(name)) { "Duplicate ZIP entry in $id: $name" }
            check(name in allowed || metadata.matches(name)) { "Unexpected package content in $id: $name" }
        }
        for (dll in assemblies) {
            val name = "lib/$framework/$dll"
            check(name in seen) { "Missing assembly in $id: $name" }
            val info = version + if (commit != null) "+$commit" else ""
            check(Encoding.UTF8.GetString(zip.bytes(name)).contains(info)) { "Rebuild $dll with version $info" }
        }
        for ((name, source) in files) {
            check(zip.bytes(name).contentEquals(File.ReadAllBytes(path(source)))) { "Stale $name in $id" }
        }
        val stream = zip.GetEntry(nuspec)?.Open() ?: error("Missing $nuspec")
        try {
            verifyManifest(XDocument.Load(stream).Root!!.element("metadata"), id, project, version, commit)
        } finally {
            stream.close()
        }
    }
}

internal fun verifyPackages(feed: String, version: String, writeChecksums: Boolean = false) {
    val expected = packages.keys.map { "$it.$version.nupkg" }
    val found =
        Directory.GetFileSystemEntries(feed)
            .map { Path.GetFileName(it)!! }
            .filter { it.lowercase().endsWith(".nupkg") || it.lowercase().endsWith(".snupkg") }
            .toSet()
    check(found == expected.toSet()) {
        "Package set mismatch. Missing ${expected - found}, extra ${found - expected.toSet()}"
    }
    val commit = revision()
    val sums = StringBuilder()
    for ((id, project) in packages) {
        val name = "$id.$version.nupkg"
        val file = Path.Combine(feed, name)
        check(File.Exists(file) && FileInfo(file).LinkTarget == null) { "Not a regular package: $file" }
        verifyArchive(file, id, project, version, commit)
        sums.append(sha256(file)).append("  ").append(name).append('\n')
    }
    val manifest = Path.Combine(feed, "SHA256SUMS")
    check(FileInfo(manifest).LinkTarget == null) { "Refusing to use symlink $manifest" }
    val bytes = Encoding.UTF8.GetBytes(sums.toString())
    if (writeChecksums) File.WriteAllBytes(manifest, bytes)
    else check(File.ReadAllBytes(manifest).contentEquals(bytes)) { "Package checksums do not match $manifest" }
    println("Verified ${packages.size} NuGet packages, version $version, revision ${commit ?: "unavailable"}")
}
